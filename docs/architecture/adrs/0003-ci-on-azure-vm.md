# 3. CI Environment on an Azure Virtual Machine

Date: 2026-12-17

## Status

Accepted

## Context

The team needs a shared continuous integration environment: Jenkins (builds, tests, formatting checks, code coverage) and Nexus (libraries and application artifacts). Configuration for both tools lives in the repository: Docker Compose files and Jenkins Configuration as Code (JCasC), with secrets kept outside the repo in `.env`.

Running Jenkins and Nexus on individual laptops does not provide a shared build history or shared artifact repository.

## Decision

Jenkins and Nexus run on a shared Azure VM via Docker Compose (`docker compose up`):

- Jenkins and Nexus ports bind to `127.0.0.1`; the team connects over an SSH tunnel (each member has their own key).
- The VM is started during team work sessions and deallocated afterward to save Azure credits.

## Consequences

- One shared CI environment for the whole team, reproducible on another machine in a few commands from the repository.
- Jenkins and Nexus admin UIs are not exposed to the public internet.
- The VM must be started/deallocated manually and credit usage monitored.
- No builds or deployments happen while the VM is off. Jenkins uses Poll SCM, so it catches up once started. GitHub webhooks cannot reach Jenkins directly.
- Production does not run on this VM, so stopping it does not affect end users (see ADR 6).
