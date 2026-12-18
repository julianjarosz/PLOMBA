# 7. Docker Images in Nexus Tagged with Commit SHA

Date: 2026-12-17

## Status

Accepted

Amended by [10. Nexus Docker Registry Exposed via Caddy with HTTPS](0010-docker-registry-via-caddy.md).

## Context

Kubernetes runs container images pulled from a registry ([Kubernetes – Images](https://kubernetes.io/docs/concepts/containers/images/)). Images for the API, Photo Service, and AI Service need a build and storage pipeline.

Nexus on the CI VM already stores Maven libraries and `.jar` artifacts. The CI VM is turned off between sessions, and Nexus is otherwise only reachable via SSH tunnel.

Options considered:
1. Hosted Docker repository in Nexus — all artifacts in one place.
2. GitHub Container Registry — always available without exposing the CI VM, but splits artifacts across two systems.
3. Building images on the production server from `.jar` files — rejected: violates build-once-deploy-anywhere ([The Twelve-Factor App](https://12factor.net/build-release-run)), puts build tools on prod, and does not cover the Python AI service.

## Decision

- Jenkins builds each image **once** in CI and pushes it to a **hosted Docker repository in Nexus** ([Sonatype – Hosted Repository for Docker](https://help.sonatype.com/en/hosted-repository-for-docker.html)).
- Images are tagged with the **commit short SHA** (e.g. `plomba-api:3f9c2ab`); production always deploys an explicit tag, never `latest`.
- The Nexus Docker registry is exposed over **HTTPS** and restricted to the production server IP; the CI VM has a static public IP.
- k3s pulls images from Nexus using credentials in `registries.yaml` ([K3s – Private Registry Configuration](https://docs.k3s.io/installation/private-registry)).

## Consequences

- All artifacts (libraries, `.jar`, container images) live in one place with unified permissions and version history.
- Production version is always traceable to an exact commit; rollback means deploying a previous tag.
- With immutable non-`latest` tags and `IfNotPresent`, pod restarts use locally cached images so production keeps running when the CI VM is off.
- Requires exposing the Nexus Docker registry over HTTPS with IP filtering and a static Azure IP.
- Deploying a new release requires the CI VM to be running — acceptable since CI runs the pipeline anyway.
