# Production Deployment (k3s on VPS)

Production runs on a single-node **k3s** cluster on an OVHcloud VPS (see [ADR 6](../docs/architecture/adrs/0006-production-k3s-on-vps.md)).
Automatic deployments run from Jenkins on every merge to `main` (see section below and [ADR 7](../docs/architecture/adrs/0007-docker-registry-in-nexus.md), [ADR 8](../docs/architecture/adrs/0008-kubectl-rbac-deployment.md), [ADR 10](../docs/architecture/adrs/0010-docker-registry-via-caddy.md)).

Placeholders used below:
- `IP` — public server IP address,
- `HOST` — HTTPS hostname (`<IP with dashes>.sslip.io`, e.g. `139-99-100-8.sslip.io`).

---

## Automatic Deployment via Jenkins (Current Production Flow)

On merge to `main`, Jenkins builds the API image tagged with the commit short SHA, pushes it to the Nexus Docker registry (over Caddy HTTPS), updates the `api` Deployment in k3s, and runs a smoke test on `/hello`.

### One-Time CD Setup (Already Configured)
1. **Nexus (CI VM):** hosted Docker repo `docker-hosted` (HTTP `8083`, anonymous disabled, *Disable redeploy*), *Docker Bearer Token Realm*, roles `docker-push` (assigned to `jenkins`) and `docker-pull` (assigned to `k3s-pull`).
2. **Caddy (CI VM):** `docker compose -f caddy/compose.yaml up -d`. Azure firewall: port `443` for OVH VPS & CI VM only, port `80` for Let's Encrypt.
3. **k3s registry auth (OVH VPS):** configure `k3s-pull` credentials for `plomba-dev.austriaeast.cloudapp.azure.com` in `/etc/rancher/k3s/registries.yaml` (`chmod 600`), then `sudo systemctl restart k3s`.
4. **Jenkins RBAC account (OVH VPS):** `kubectl apply -f 50-jenkins-deployer.yaml` and `sudo ufw allow from <CI VM IP> to any port 6443 proto tcp`. Build kubeconfig from `jenkins-deployer-token` secret (never commit to Git).
5. **Jenkins (CI VM):** set `DOCKER_GID`, `REGISTRY_HOST`, and `K3S_KUBECONFIG_B64` in `jenkins-ci/.env` (see `jenkins-ci/env.example`), then `docker compose up -d --build`.

Manual rollback:
```bash
kubectl -n plomba rollout undo deployment/api
```

---

## Initial Server Provisioning (From Scratch)

### 1. Server Hardening (Ubuntu 24.04 LTS)
```bash
ssh ubuntu@IP
sudo apt update && sudo apt -y upgrade
sudo apt -y install fail2ban

sudo ufw allow OpenSSH
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw allow from 10.42.0.0/16 to any   # k3s pod CIDR
sudo ufw allow from 10.43.0.0/16 to any   # k3s service CIDR
sudo ufw enable
```
Verify `PasswordAuthentication no` in `/etc/ssh/sshd_config` (and `/etc/ssh/sshd_config.d/`).

### 2. Install k3s
```bash
curl -sfL https://get.k3s.io | sh -
sudo kubectl get nodes        # status should be Ready
```

### 3. Deploy Database & API Manifests
Copy manifests from repo root: `scp -r k8s ubuntu@IP:~/`. On the server:
```bash
cd ~/k8s
sudo kubectl apply -f 00-namespace.yaml

# Secrets live only on the server, never in Git
sudo kubectl -n plomba create secret generic plomba-secrets \
  --from-literal=DB_PASSWORD="$(openssl rand -base64 24)" \
  --from-literal=JWT_SECRET="$(openssl rand -base64 48)"

sudo kubectl apply -f 10-postgres.yaml
sed -i "s/plomba-api:TAG/plomba-api:<commit-sha>/" 20-api.yaml
sudo kubectl apply -f 20-api.yaml
sudo kubectl apply -f 40-network-policy.yaml

sudo kubectl -n plomba get pods
sudo kubectl -n plomba logs deploy/api
```

### 4. HTTPS (`cert-manager` + Let's Encrypt)
```bash
sudo kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.21.3/cert-manager.yaml
sudo kubectl -n cert-manager get pods

sed -i "s/EMAIL/your@email.com/; s/HOST/139-99-100-8.sslip.io/g" 30-ingress.yaml
sudo kubectl apply -f 30-ingress.yaml
sudo kubectl -n plomba get certificate     # READY = True after ~1 min
```

### 5. Verification
```bash
curl https://HOST/hello
curl -i -X POST https://HOST/api/auth/google \
  -H 'Content-Type: application/json' -d '{"idToken":"bad-token"}'
# Expected: 401 with "code":"INVALID_GOOGLE_TOKEN"
curl -i https://HOST/api/me
# Expected: 401 with "code":"AUTHENTICATION_REQUIRED"
```

### Manual Image Deploy (Emergency Fallback)
From `PLOMBA/plomba/` (use `--platform linux/amd64` on Apple Silicon):
```bash
./mvnw -DskipTests package
TAG=$(git rev-parse --short HEAD)
docker buildx build --platform linux/amd64 -t plomba-api:$TAG --load .
docker save plomba-api:$TAG | ssh ubuntu@IP 'sudo k3s ctr images import -'
```
On the server:
```bash
sudo kubectl -n plomba set image deployment/api api=plomba-api:<TAG>
sudo kubectl -n plomba rollout status deployment/api
```
