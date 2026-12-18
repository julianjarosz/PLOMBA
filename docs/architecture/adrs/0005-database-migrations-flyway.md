# 5. Database Migrations with Flyway

Date: 2026-12-17

## Status

Accepted

## Context

The PostgreSQL schema (with PostGIS) will evolve as the application grows. Every schema change must be applied consistently across local, test, and production environments.

Manual SQL scripts applied on servers are error-prone and cause startup or runtime failures when code and schema drift apart.

Because the API runs as two replicas (see ADR 6), migrations must not execute twice concurrently.

Options considered:
1. Hibernate `ddl-auto=update` — automatic changes from entities; no history or control, risky in production.
2. Manual SQL scripts run on the server.
3. Liquibase — XML/YAML/SQL migrations, database-agnostic, automatic rollbacks.
4. Flyway — versioned SQL migration files.

## Decision

We use **Flyway**:
- Migrations are versioned SQL files in `src/main/resources/db/migration` (e.g. `V1__init.sql`, `V2__votes.sql`); PostGIS is enabled via `CREATE EXTENSION IF NOT EXISTS postgis`.
- Migrations run automatically on API startup (Spring Boot integration).
- Hibernate only validates schema compatibility (`spring.jpa.hibernate.ddl-auto=validate`).

Liquibase was rejected because database portability and complex formats add no value for a single PostgreSQL database, and plain SQL is easiest for the team to review.

## Consequences

- The schema always matches the deployed code version with zero manual steps.
- Schema changes are reviewed in pull requests alongside code and tracked in `flyway_schema_history`.
- With two API replicas, Flyway locks the database during migration so the second replica waits instead of duplicating work.
- Applied migrations must never be edited — every fix or rollback requires a new migration file.
- Later, migrations can be moved to a dedicated Kubernetes Job running before API rollout.
