# 10. Nexus Docker Registry Exposed via Caddy with HTTPS

Date: 2026-12-18

## Status

Accepted

Amends [7. Docker Images in Nexus Tagged with Commit SHA](0007-docker-registry-in-nexus.md) and [8. Jenkins Deployment via kubectl with Restricted RBAC Account](0008-kubectl-rbac-deployment.md).

## Context

ADR 7 requires k3s on the OVH server to pull Docker images from Nexus over HTTPS. Nexus on the Azure CI VM only listens locally (`127.0.0.1:8081`) without TLS. The CI VM has DNS name `plomba-dev.austriaeast.cloudapp.azure.com` but no reverse proxy.

Additionally, the Jenkins container needs Docker access to build images.

Options considered for HTTPS:
1. **Caddy** as a Docker Compose reverse proxy alongside Nexus — automatically obtains and renews Let's Encrypt certificates.
2. Hosting a registry inside k3s on OVH behind Traefik — avoids a new component, but reverses ADR 7.

Options considered for building images in Jenkins:
1. Mounting the CI VM Docker socket into the Jenkins container.

## Decision

- **Caddy** in a separate Compose stack (`caddy/`) on network `plomba-ci` exposes **only** the Nexus `docker-hosted` repository (port `8083`) at `plomba-dev.austriaeast.cloudapp.azure.com`.
- Azure firewall: port **443** allowed only from the OVH server and the CI VM itself; port **80** open solely for Let's Encrypt ACME challenge and HTTPS redirect. Jenkins and Nexus admin UIs remain SSH-tunnel only.
- Nexus accounts: `jenkins` with `docker-push` role (immutable tags, redeploy disabled), `k3s-pull` with read-only `docker-pull` role (configured in `registries.yaml` on OVH). Anonymous access disabled.
- Jenkins builds images via the **CI VM Docker socket** and includes the `docker` CLI and matching `kubectl` binary.

## Consequences

- Adds Caddy and Azure firewall rules to the C4 deployment view and maintenance surface.
- Mounting the Docker socket effectively grants Jenkins root on the CI VM — acceptable because the VM is dedicated solely to CI and builds run only on reviewed code from `main`.
- New deployments require the CI VM to be running; live production does not (`imagePullPolicy: IfNotPresent`).
- Moving CI to another host only requires updating `REGISTRY_HOST`, `registries.yaml`, and the image registry prefix in `k8s/20-api.yaml`.
