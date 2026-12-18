# 8. Jenkins Deployment via kubectl with Restricted RBAC Account

Date: 2026-12-17

## Status

Accepted

Amended by [10. Nexus Docker Registry Exposed via Caddy with HTTPS](0010-docker-registry-via-caddy.md).

## Context

After building and testing a new version, the CI pipeline must deploy it to the k3s production cluster (see ADR 6). Jenkins runs on a separate Azure VM.

The pipeline should deploy automatically and report rollout status, while ensuring a compromised Jenkins cannot take full control of the production server.

Options considered:
1. SSH to the server as a restricted `deploy` user.
2. Exposing the production Docker socket or cluster-admin credentials — effectively root access ([OWASP Docker Security](https://cheatsheetseries.owasp.org/cheatsheets/Docker_Security_Cheat_Sheet.html)).
3. `kubectl` with a least-privilege Kubernetes `ServiceAccount` (RBAC).
4. GitOps (e.g. Argo CD) — cluster pulls changes from Git without CI cluster access.

## Decision

The pipeline pushes deployments via **`kubectl` with a restricted RBAC account**:
- `ServiceAccount` `jenkins-deployer` bound to a Role limited to namespace `plomba` and updating Deployment images only ([Kubernetes RBAC](https://kubernetes.io/docs/reference/access-authn-authz/rbac/)),
- kubeconfig stored in Jenkins Credentials, never in Git,
- deployment runs `kubectl set image` with the commit SHA tag (see ADR 7) followed by `kubectl rollout status` so failed rollouts fail the pipeline,
- Kubernetes API port (`6443`) open in firewall only for the CI VM IP.

## Consequences

- Deployment results appear directly in Jenkins alongside build and test reports.
- Least privilege: Jenkins cannot create/delete resources, read secrets, or act outside namespace `plomba`.
- Port `6443` is exposed to a single static IP (depends on the Azure CI VM static IP).
- Deployments require the CI VM to be running; migrating to GitOps later remains straightforward.
