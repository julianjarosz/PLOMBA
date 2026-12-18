# Wdrożenie PLOMBA na serwer (k3s)

Produkcja: jednowęzłowy klaster k3s na serwerze VPS (zob. ADR 6).
Na Etap 2 obraz API budujemy lokalnie i wgrywamy na serwer ręcznie; automatyzacja (Jenkins → Nexus → kubectl, ADR 7 i 8) jest kolejnym krokiem.

Oznaczenia w poleceniach:
- `IP` – publiczny adres serwera,
- `HOST` – nazwa serwera dla HTTPS: adres IP z kropkami zamienionymi na myślniki + `.sslip.io`, np. `51-75-10-20.sslip.io`.

## 1. Serwer

Serwer VPS z Ubuntu 24.04 LTS, klucz SSH dodany przy zamówieniu.

```bash
ssh ubuntu@IP
sudo apt update && sudo apt -y upgrade
sudo apt -y install fail2ban

sudo ufw allow OpenSSH
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw allow from 10.42.0.0/16 to any   # sieć podów k3s
sudo ufw allow from 10.43.0.0/16 to any   # sieć usług k3s
sudo ufw enable
```

Sprawdź, że logowanie hasłem przez SSH jest wyłączone: w `/etc/ssh/sshd_config` (i plikach w `/etc/ssh/sshd_config.d/`) ma być `PasswordAuthentication no`.

## 2. k3s

```bash
curl -sfL https://get.k3s.io | sh -
sudo kubectl get nodes        # węzeł ma status Ready
```

## 3. Obraz API (na swoim komputerze, w katalogu PLOMBA/plomba)

```bash
./mvnw -DskipTests package
TAG=$(git rev-parse --short HEAD)
docker buildx build --platform linux/amd64 -t plomba-api:$TAG --load .
docker save plomba-api:$TAG | ssh ubuntu@IP 'sudo k3s ctr images import -'
echo $TAG                     # zapamiętaj tag
```

`--platform linux/amd64` jest potrzebne na Macu z procesorem Apple, bo serwer ma procesor x86.

## 4. Baza i API

Skopiuj manifesty na serwer (z katalogu głównego repozytorium):

```bash
scp -r k8s ubuntu@IP:~/
```

Na serwerze:

```bash
cd ~/k8s
sudo kubectl apply -f 00-namespace.yaml

# Sekrety tylko na serwerze, nigdy w repozytorium
sudo kubectl -n plomba create secret generic plomba-secrets \
  --from-literal=DB_PASSWORD="$(openssl rand -base64 24)" \
  --from-literal=JWT_SECRET="$(openssl rand -base64 48)"

sudo kubectl apply -f 10-postgres.yaml
sed -i "s/plomba-api:TAG/plomba-api:<tag z kroku 3>/" 20-api.yaml
sudo kubectl apply -f 20-api.yaml
sudo kubectl apply -f 40-network-policy.yaml

sudo kubectl -n plomba get pods            # postgres-0 i dwa pody api: Running, READY 1/1
sudo kubectl -n plomba logs deploy/api     # logi API
```

## 5. HTTPS (cert-manager + Let's Encrypt)

```bash
sudo kubectl apply -f https://github.com/cert-manager/cert-manager/releases/download/v1.21.3/cert-manager.yaml
sudo kubectl -n cert-manager get pods      # poczekaj, aż wszystkie będą Running

sed -i "s/EMAIL/twoj@email.pl/; s/HOST/51-75-10-20.sslip.io/g" 30-ingress.yaml
sudo kubectl apply -f 30-ingress.yaml
sudo kubectl -n plomba get certificate     # READY = True po ok. minucie
```

## 6. Sprawdzenie

```bash
curl https://HOST/hello
curl -i -X POST https://HOST/api/auth/google \
  -H 'Content-Type: application/json' -d '{"idToken":"zly-token"}'
# oczekiwane: 401 z "code":"INVALID_GOOGLE_TOKEN" – API, bezpieczeństwo i baza działają
curl -i https://HOST/api/me
# oczekiwane: 401 z "code":"AUTHENTICATION_REQUIRED"
```

## Kolejne wdrożenie

Zbuduj i wgraj nowy obraz jak w kroku 3, a potem na serwerze:

```bash
sudo kubectl -n plomba set image deployment/api api=plomba-api:<nowy tag>
sudo kubectl -n plomba rollout status deployment/api
```

Kopie API są podmieniane po kolei, bez przerwy w działaniu. Powrót do poprzedniej wersji: `sudo kubectl -n plomba rollout undo deployment/api`.

## Automatyczne wdrożenie z Jenkinsa

Po merge do `main` Jenkins buduje obraz, wysyła go do rejestru Dockera w Nexusie (przez Caddy, HTTPS), podmienia obraz w Deployment `api` i sprawdza `/hello`.

Jednorazowa konfiguracja:

1. **Nexus** (maszyna CI): repozytorium `docker-hosted` (docker hosted, HTTP 8083, bez dostępu anonimowego, Disable redeploy), realm *Docker Bearer Token Realm*, role `docker-push` (`nx-repository-view-docker-docker-hosted-*`) i `docker-pull` (`…-browse`, `…-read`), użytkownik `jenkins` z rolą `docker-push`, użytkownik `k3s-pull` z rolą `docker-pull`.
2. **Caddy** (maszyna CI): `docker compose -f caddy/compose.yaml up -d`. Zapora Azure: 443 tylko dla serwera OVH i maszyny CI, 80 dla Let's Encrypt.
3. **k3s – logowanie do rejestru** (serwer OVH): w `/etc/rancher/k3s/registries.yaml` login `k3s-pull` dla rejestru `plomba-dev.austriaeast.cloudapp.azure.com` ([K3s – Private Registry](https://docs.k3s.io/installation/private-registry)), `chmod 600`, potem `sudo systemctl restart k3s`.
4. **Konto Jenkinsa w k3s** (serwer OVH): `kubectl apply -f 50-jenkins-deployer.yaml` i `sudo ufw allow from <IP maszyny CI> to any port 6443 proto tcp`. Kubeconfig dla Jenkinsa: token i `ca.crt` z sekretu `jenkins-deployer-token`, serwer `https://139.99.100.8:6443` - nie trafia do repozytorium.
5. **Jenkins** (maszyna CI): w `jenkins-ci/.env` ustaw `DOCKER_GID`, `REGISTRY_HOST`, `K3S_KUBECONFIG_B64` (wzór w `env.example`), potem `docker compose up -d --build` w `jenkins-ci/`.

Ręczne wycofanie wersji: `kubectl -n plomba rollout undo deployment/api`.