# PLOMBA

Urban issue reporting and artistic revitalization platform for Warsaw.

## Roles

* **Citizen (`CITIZEN`)** — reports places (photo, description, location), votes, proposes projects, and tracks status (includes resident and artist/maker views, see [ADR 1](docs/architecture/adrs/0001-system-roles.md)).
* **Administrator (`ADMIN`)** — verifies reports above vote threshold, corrects content, manages users.
* **Space Manager (`MANAGER`)** — issues legal permits for projects and defines allowed actions per location.

## Tech Stack

* **Backend:** Java 25, Spring Boot, PostgreSQL + PostGIS, Flyway, OpenAPI 3.1
* **Mobile (Citizen):** React Native (Expo), TypeScript
* **Web (Admin / Manager):** React, TypeScript, Vite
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
| `web/` | React panel for administrators and space managers ([setup](web/README.md)) |
| `contracts/` | OpenAPI 3.1 specification |
| `docs/architecture/` | Structurizr C4 model (`workspace.dsl`), requirements, and ADRs |
| `k8s/` | k3s production manifests & RBAC ([deploy guide](k8s/README.md)) |
| `jenkins-ci/`, `nexus/`, `caddy/` | CI/CD stack on Azure VM ([setup](docs/CI-SERVER-SETUP.md)) |
| `justfile`, `scripts/dev/` | Local development commands |
| `.githooks/` | Shared Git hooks (Java Spotless formatting + commit message checks) |

## First-Time Setup

**macOS:** install **Docker** (and start it) and [**just**](https://just.systems) with `brew install just`. For the iOS app also install **Xcode**. `just install` adds JDK 25, Node.js and CocoaPods with Homebrew.

**Windows:** install the tools below, start Docker Desktop, then run every command in **Git Bash**. Clone to a short path such as `C:/dev/plomba`, because Android builds can exceed the Windows path limit. If you cloned the repository before `.gitattributes` set LF line endings, clone it again.

```bash
winget install Git.Git Casey.Just Docker.DockerDesktop EclipseAdoptium.Temurin.25.JDK OpenJS.NodeJS.LTS Google.AndroidStudio
```

**Everyone, after cloning:**

```bash
just install    # tools, dependencies, Git hooks, local .env files
just dev        # database + API on http://localhost:8080
just panel      # admin and manager web panel on http://localhost:5173 (second terminal)
just ios        # mobile app in the iOS simulator (second terminal)
just phone      # mobile app on a phone connected by cable (second terminal)
```

Run `just` for all commands and `just doctor` to see what is missing. To call the API without Google sign-in, use a local test user:

```bash
curl -H "Authorization: Bearer $(just token)" http://localhost:8080/api/me
```

### Running on a phone

`just phone` detects the device. To choose it yourself, use `just phone ios` or `just phone android`. Expo Go does not work with this project.

| | iPhone (needs a Mac) | Android (macOS, Windows, Linux) |
|---|---|---|
| Computer | Xcode > Settings > Accounts: add your Apple ID and create an Apple Development certificate | Install Android Studio and open it once to download the SDK |
| Phone | Turn on Settings > Privacy & Security > Developer Mode | Turn on Developer options > USB debugging and accept the computer |
| Network | Phone and Mac on the same Wi-Fi | None, the API goes through the cable |

- **Apple says `pl.warszawa.plomba` is not available:** another Apple account already registered it. Set your own `PLOMBA_IOS_BUNDLE_ID` in `mobile/.env`, e.g. `pl.warszawa.plomba.anna`. Google sign-in may then need its own iOS client.
- **Google sign-in on Android** needs an Android client in Google Cloud, see [mobile/README.md](mobile/README.md#google-cloud-configuration).

Match your Git email to your Jira account (required for `#time` Smart Commits):

```bash
git config user.email "your-jira-email@example.com"
```

## Guides

* **Daily Development, Jira & Git Workflow:** [`DAILY-WORKFLOW.md`](DAILY-WORKFLOW.md)
* **Web Panel Setup:** [`web/README.md`](web/README.md)
* **Mobile App Setup:** [`mobile/README.md`](mobile/README.md)
* **Production k3s Deployment:** [`k8s/README.md`](k8s/README.md)
* **Azure CI/CD Server Provisioning (admin):** [`docs/CI-SERVER-SETUP.md`](docs/CI-SERVER-SETUP.md)
