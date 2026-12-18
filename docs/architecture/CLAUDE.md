# Plomba – C4 Model in Structurizr DSL

## Project Context
Plomba (Plomba Warszawska) is a platform for reporting minor urban defects in Warsaw (e.g. missing tiles, chipped poles) and artistically "patching" them.

## Core Scope
- Reporting places with photos and location.
- Community voting; reports exceeding the vote threshold go to Administrator verification.
- Artistic project proposals with 2D photo overlays and completion documentation.
- Multi-step role-based workflow and full audit log of operations and decisions.
- Full-text and spatial search (radius, district) in PostgreSQL + PostGIS.
- Dedicated Photo Service (Spring Boot + MinIO) and AI Service (Python FastAPI) connected asynchronously via RabbitMQ.
- Email and in-app status notifications (push deferred per ADR 2).
- Optional extension: Warsaw 19115 integration via swappable adapter (stub first).

## Roles (ADR 1)
- **Citizen (`CITIZEN`):** reports, votes, proposes projects (resident + artist/maker views), documents completions, tracks status.
- **Administrator (`ADMIN`):** verifies reports above vote threshold, corrects content, manages users. No legal permits.
- **Space Manager (`MANAGER`):** issues legal permits and defines allowed actions per location. No app administration.

## Tech Stack
- **Mobile:** React Native (Expo, TypeScript) — Citizen only.
- **Web:** React SPA (TypeScript) — Administrator & Space Manager.
- **Backend:** Java 25, Spring Boot, REST; Photo Service: Spring Boot.
- **AI Service:** Python, FastAPI.
- **Infra:** PostgreSQL + PostGIS, RabbitMQ, MinIO (S3), k3s on OVH VPS, Jenkins + Nexus + Caddy on Azure CI VM.

## Structurizr Notes
- Views `C2-Kontenery` and `C3-API` use manual layout stored in `workspace.json` — **do not delete `workspace.json`**.
- Export static site via `./export-site.sh` (exports from `workspace.json` to preserve manual layout and injects `site-extras/plomba-zoom.js`). Do not edit `site/` manually.
- GitHub Pages (https://julianjarosz.github.io/PLOMBA/) rebuilds automatically via `.github/workflows/c4-pages.yml` on pushes touching `docs/architecture/`.
- Local Structurizr preview (from `docs/architecture/`):
  ```bash
  docker run -it --rm -p 8080:8080 -v "$PWD":/usr/local/structurizr structurizr/structurizr local
  ```
- Full user stories and functional requirements live in `requirements.txt`.
