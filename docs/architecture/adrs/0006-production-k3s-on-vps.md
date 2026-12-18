# 6. Production on Kubernetes (k3s) on a Dedicated VPS

Date: 2026-12-17

## Status

Accepted

## Context

The application needs a production environment available 24/7. The Azure CI VM is deallocated outside team work hours (see ADR 3), so production cannot run on it.

Production requirements:
- zero-downtime API updates,
- automatic service restart on crash,
- isolation of production from CI tooling (security and resources),
- low cost.

Options considered:
1. Docker Compose on a VPS — simple and lightweight, but container restarts cause brief downtime and there is no automatic rollback on a broken release.
2. Full multi-node Kubernetes cluster — high availability, but high cost and operational overhead.
3. Single-node **k3s** cluster (lightweight Kubernetes) on a VPS.

## Decision

Production runs on a **single-node k3s cluster** on an OVHcloud VPS (4 vCPU, 8 GB RAM), separate from CI:
- **Traefik Ingress** (bundled with k3s) + `cert-manager` is the single public entry point: HTTPS (Let's Encrypt), domain routing, upload size limits,
- Plomba services run in namespace `plomba`; **NetworkPolicy** restricts access to the database, queue, and object storage to Plomba services only,
- **API as a 2-replica Deployment** with rolling updates; Photo Service, AI Service, and web panel nginx as Deployments,
- PostgreSQL, RabbitMQ, and MinIO as **StatefulSets with persistent volumes**,
- server firewall (`ufw`, `fail2ban`): ports 22, 80, 443 open, and port 6443 restricted to the CI VM IP.

## Consequences

- Zero-downtime API rollouts, automatic restarts, and readiness checks prevent broken versions from replacing healthy pods.
- Production is isolated from CI: heavy builds or a CI compromise do not directly take down production.
- Reuses Kubernetes knowledge from the course, with a straightforward scale-out path by adding nodes.
- Single node remains a single point of failure for host outages (two API replicas protect against app crashes, not host failure).
- k3s consumes part of server memory, so every workload must define `resources.requests` and `limits`.
- Higher complexity than Docker Compose (manifests, Ingress, NetworkPolicy, persistent volumes); volumes require off-server backups.
