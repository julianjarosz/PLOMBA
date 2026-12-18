# 1. System Roles

Date: 2026-12-17

## Status

Accepted

## Context

Plomba connects people who report urban defects and vote, people who propose artistic projects, and decision-makers: technical (managing the application) and legal (issuing permits for interventions in public space).

In the initial project proposal, we assumed a separate verified artist role (e.g. Academy of Fine Arts students verified by student ID or portfolio). However, this restricts most residents from proposing projects and adds a separate verification workflow.

We also need to separate who manages the application from who holds legal authority to approve work at a given location.

Options considered:
1. A separate, verified artist role.
2. Any citizen can propose projects.
3. A single "management" role combining app administration and legal permits.
4. Separate roles: Administrator (application) and Space Manager (permits).

## Decision

The system has three roles:

- **Citizen (`CITIZEN`)** — reports places with photos and location, votes, proposes artistic projects, documents completions, and tracks status. There is no separate artist role: every citizen can propose a project (with dedicated resident and artist/maker views in the mobile app).
- **Administrator (`ADMIN`)** — manages the application: verifies reports above the vote threshold, corrects content, and manages users. Does not issue legal decisions.
- **Space Manager (`MANAGER`)** — holds legal authority: issues permits for projects and defines allowed actions per location. Does not administer the application.

We chose options 2 and 4: maximizing community participation while separating technical responsibility from legal authority.

## Consequences

- Broader community participation: anyone can propose a project, not only verified artists.
- Simpler account model with no artist verification process.
- No upfront guarantee of project author qualifications, balanced by community voting, administrator verification, and space manager approval before execution.
- Clear separation of duties: space managers do not need admin privileges, and administrators do not make legal decisions.
- Highlighting artists can be added later without changing roles (e.g. a profile badge or portfolio).
