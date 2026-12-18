# CI/CD Server Setup (Azure VM)

> **ONE-TIME ADMIN SETUP ONLY — ALREADY CONFIGURED ON `plomba-vm`.**
> Do **not** run these steps during daily development. Run this guide **only** if you are provisioning a brand-new CI/CD server from scratch.
> For everyday work (starting/stopping the VM, SSH tunnel, local builds), use [`DAILY-WORKFLOW.md`](../DAILY-WORKFLOW.md).

Architecture references: [ADR 3](architecture/adrs/0003-ci-on-azure-vm.md), [ADR 7](architecture/adrs/0007-docker-registry-in-nexus.md), [ADR 8](architecture/adrs/0008-kubectl-rbac-deployment.md), [ADR 10](architecture/adrs/0010-docker-registry-via-caddy.md).

---

## 1. Shared Docker Network

Nexus, Caddy, and Jenkins communicate over one Docker network:

```bash
docker network create plomba-ci
```

## 2. Nexus (Maven & Docker Registry)

```bash
docker volume create nexus-data
docker compose -f nexus/compose.yaml up -d --wait
```

Initial password:
```bash
docker compose -f nexus/compose.yaml exec nexus cat /nexus-data/admin.password
```

Configure at http://localhost:8081 (via SSH tunnel):
1. Change `admin` password, enable anonymous read for Maven libraries, verify `maven-public` includes `maven-central`, `maven-snapshots`, `maven-releases`.
2. **Maven deploy role:** create role `plomba-deployer` (`nx-repository-view-maven2-maven-{releases,snapshots}-{add,edit,read,browse}`).
3. **Docker registry (`docker-hosted`):** create hosted Docker repo on HTTP port `8083`, disable anonymous access, set deployment policy to *Disable redeploy*, enable *Docker Bearer Token Realm*.
4. **Docker roles & users:**
   * Role `docker-push` (`nx-repository-view-docker-docker-hosted-*`) → assign with `plomba-deployer` to user `jenkins`.
   * Role `docker-pull` (`...-browse`, `...-read`) → assign to read-only user `k3s-pull` (used in `registries.yaml` on OVH k3s).

## 3. Caddy (HTTPS Reverse Proxy for Docker Registry)

Exposes only `nexus:8083` over HTTPS (`plomba-dev.austriaeast.cloudapp.azure.com`) with Let's Encrypt and an IP allowlist (OVH prod + CI VM):

```bash
docker compose -f caddy/compose.yaml up -d
```

Azure firewall: allow port `443` only from OVH VPS and CI VM; port `80` open for Let's Encrypt challenge / HTTPS redirect.

## 4. Jenkins (JCasC + Docker + `kubectl`)

Configuration in `jenkins-ci/`: `plugins.txt`, `casc.yaml` (tools, credentials, `plomba-pipeline`), `Dockerfile` (includes Docker CLI & `kubectl`), `.env` (gitignored).

```bash
cp jenkins-ci/env.example jenkins-ci/.env
# Fill: JENKINS_ADMIN_*, GITHUB_*, NEXUS_JENKINS_PASSWORD, DOCKER_GID, REGISTRY_HOST, K3S_KUBECONFIG_B64
docker compose -f jenkins-ci/docker-compose.yml up -d --build
```

For k3s RBAC (`k8s/50-jenkins-deployer.yaml`) and generating `K3S_KUBECONFIG_B64`, see [`k8s/README.md`](../k8s/README.md).

## 5. CI/CD Pipeline (`Jenkinsfile`)

Triggered automatically on `main` (Poll SCM):
1. **Check formatting** — `spotless:check`
2. **Build and test** — JDK 25 `clean verify` + JUnit + JaCoCo coverage
3. **Deploy to Nexus** — publishes `.jar` to `maven-snapshots`
4. **Build & Push image** — builds Docker image tagged with commit short SHA and pushes to Nexus via Caddy (immutable tags)
5. **Deploy to k3s** — `kubectl set image` + `rollout status` via RBAC account `jenkins-deployer`
6. **Smoke test** — `curl https://139-99-100-8.sslip.io/hello`
