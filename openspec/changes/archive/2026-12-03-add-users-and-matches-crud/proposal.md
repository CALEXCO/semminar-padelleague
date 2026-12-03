# Proposal

## Why

The seminar deliverable needs a working CRUD application, and nothing exists yet. The backend and database come first because the frontend, Helm, observability and CI/CD work all depend on them.

## What Changes

- Add an HTTP API to create, list, get, update and delete padel league users.
- Add an HTTP API to create, list, get, update and delete matches between four users.
- Persist both in PostgreSQL with a versioned schema.
- Add liveness and readiness checks for later Kubernetes use.
- Package the backend as a container and run it locally with a database container.
- Add ignore rules and placeholder configuration so no secrets reach the public repository.

**Assumptions** (stated to the user, who has not objected or explicitly confirmed):

- Users are league members, not login accounts. There is no authentication and no email or password is stored.
- A user has a name and a level. A match has a date and time, a location, two teams of two users, a status and an optional score.
- A user who appears in any match cannot be deleted.

**Out of scope**: frontend, authentication, teams as a resource, rankings, pagination, OpenTelemetry, Helm, Terraform and CI/CD. Observability and deployment follow as separate changes.

## Capabilities

### New Capabilities

- `user-management`: managing the league's users, including validation and protection of users who are in matches.
- `match-management`: managing matches, including participants, status and score rules.
- `service-health`: reporting whether the service is running and ready to serve requests.

### Modified Capabilities

None.

## Impact

- **Code**: new `backend/` project, local container setup, `.gitignore` and `.env.example`. Nothing existing is modified except documentation.
- **API**: new `/api/users`, `/api/matches` and `/q/health` endpoints.
- **Dependencies**: Quarkus 3.40 LTS, PostgreSQL, Flyway.
- **Cost**: none. Everything runs locally and no Azure resources are created.
