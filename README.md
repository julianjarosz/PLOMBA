# PLOMBA

Urban issue reporting and artistic revitalization platform for Warsaw.

## Roles

* **Citizen (`CITIZEN`)** — reports places (photo, description, location), votes, proposes projects, and tracks status (includes resident and artist/maker views, see [ADR 1](docs/architecture/adrs/0001-system-roles.md)).
* **Administrator (`ADMIN`)** — verifies reports above vote threshold, corrects content, manages users.
* **Space Manager (`MANAGER`)** — issues legal permits for projects and defines allowed actions per location.

## Tech Stack

* **Backend:** Java 25, Spring Boot, PostgreSQL + PostGIS, Flyway, OpenAPI 3.1
* **Mobile (Citizen):** React Native (Expo), TypeScript
* **Web (Admin / Manager):** React, TypeScript *(planned — Milestone 1)*
* **Async & AI:** RabbitMQ, MinIO (S3), Python FastAPI *(planned — Milestone 2)*
* **CI/CD & Prod:** Jenkins + Nexus + Caddy (Azure VM) → k3s Kubernetes (OVH VPS)

## Documentation & Links

* **C4 Architecture Diagrams (live):** https://julianjarosz.github.io/PLOMBA/ (source: [`docs/architecture/`](docs/architecture/))
* **Architecture Decision Records (ADRs 0001–0010):** [`docs/architecture/adrs/`](docs/architecture/adrs/)
* **API Contract (OpenAPI):** [`contracts/openapi.yaml`](contracts/openapi.yaml)
* **Jira Board (`KAN`):** https://plomba.atlassian.net/jira/software/projects/KAN/boards/2

## Repository Layout

| Path | Description |
| :--- | :--- |
| `PLOMBA/plomba/` | Spring Boot API, Flyway migrations, Dockerfile |
| `mobile/` | Expo / React Native mobile app ([setup](mobile/README.md)) |
| `contracts/` | OpenAPI 3.1 specification |
| `docs/architecture/` | Structurizr C4 model (`workspace.dsl`), requirements, and ADRs |
| `k8s/` | k3s production manifests & RBAC ([deploy guide](k8s/README.md)) |
| `jenkins-ci/`, `nexus/`, `caddy/` | CI/CD stack on Azure VM ([setup](docs/CI-SERVER-SETUP.md)) |
| `.githooks/` | Shared Git hooks (Java Spotless formatting + commit message checks) |

## First-Time Setup

Requirements: **JDK 25**, **Docker + Docker Compose**, **Node.js** (for mobile), **Bash/Zsh** (or Git Bash on Windows).

After cloning, enable shared Git hooks and match your Git email to your Jira account (required for `#time` Smart Commits):

```bash
git config core.hooksPath .githooks
git config user.email "your-jira-email@example.com"
```

## Guides

* **Daily Development, Jira & Git Workflow:** [`DAILY-WORKFLOW.md`](DAILY-WORKFLOW.md)
* **Mobile App Setup:** [`mobile/README.md`](mobile/README.md)
* **Production k3s Deployment:** [`k8s/README.md`](k8s/README.md)
* **Azure CI/CD Server Provisioning (admin):** [`docs/CI-SERVER-SETUP.md`](docs/CI-SERVER-SETUP.md)
