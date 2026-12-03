# Design

## Context

Greenfield: there is no source code and no Git repository yet. The development machine has JDK 21 and Podman with podman-compose, but not Docker or Maven, and the Podman user socket is inactive. The whole system must later fit one 4 GiB node. See proposal.md for motivation and the specs for behavior.

## Goals / Non-Goals

**Goals:**
- As little code as possible, with the database enforcing the rules that concurrent requests could break.
- The same container image can run locally and later on Kubernetes, configured only by environment variables.

**Non-Goals:**
- High availability, backups, optimistic locking, native image builds and API versioning.

## Decisions

### Quarkus 3.40 LTS on Java 21, JVM mode
Use the latest 3.40.x patch. Java 21 is installed locally. Quarkus 4 is newer, but an LTS stream is the safer choice for a deliverable. JVM mode builds faster and more simply than native; native uses less memory, so it stays a fallback if the node is too small. Use the Maven wrapper so contributors do not need Maven.

Extensions: REST with Jackson, Hibernate ORM Panache, Hibernate Validator, PostgreSQL JDBC, Flyway (plus Flyway's PostgreSQL module) and SmallRye Health.

### Layers: resource -> service -> Panache entity
Resources handle HTTP and DTOs (Java records), services hold transactions and cross-field rules, and entities are never serialized. Putting everything in resources would be shorter, but would mix transactions and HTTP. A mapper library is not worth adding for two resources.

### Match participants as four foreign-key columns
`matches` has `team1_player1_id`, `team1_player2_id`, `team2_player1_id` and `team2_player2_id`, all non-null with `ON DELETE RESTRICT`. A join table is more flexible, but cannot simply enforce exactly four participants. The trade-off is that checking whether a user is in a match looks at four columns.

Check constraints enforce that all four differ, that status and level are allowed values, and that a score exists only on completed matches. Table names are `users` and `matches`, which avoids the reserved word `user`. `scheduled_at` is `timestamptz`.

### Validate in the service, enforce in the database
The service checks first to give clear messages. A delete and a match creation can still race, so foreign-key violations are also mapped to 409. Unknown users found by the service check give 400. Deletes flush inside the service so that the violation surfaces there.

### One error format
Exception mappers return `{"message": ..., "details": [...]}` for validation, malformed JSON, not found and conflict. Unexpected errors are logged and return a generic 500. `details` is optional.

### Flyway owns the schema
Flyway migrates at startup and Hibernate only validates the schema. Hibernate generation would be simpler, but is not reproducible or reviewable. With one replica, migrating at startup is safe.

### Tests against real PostgreSQL
`@QuarkusTest` with Dev Services starts PostgreSQL through the Podman socket. H2 is rejected because constraints and types differ. Each test cleans the tables first.

### Local containers and configuration
`compose.yaml` runs the backend and PostgreSQL with a named volume. The database has no published port. The password comes from an ignored `.env`; `.env.example` holds placeholders. Outside dev and test, datasource settings have no defaults, so a missing value fails at startup. The backend image is multi-stage and runs as non-root with pinned base images.

## Risks / Trade-offs

- [No authentication on a public API] → Use fake data only; say so in the README.
- [Dev Services does not work with rootless Podman] → Start the Podman user socket and set `DOCKER_HOST`; document it. Disable the Testcontainers reaper if it blocks rootless runs.
- [JVM memory on a 4 GiB node] → Set container-aware heap limits and measure idle memory.
- [Migration at startup blocks a bad release] → Migrations are forward-only; before real deployment a local database can be recreated.
- [Unbounded lists] → Acceptable for seminar data volumes; add pagination if needed.

## Migration Plan

New system with no data to migrate. Rollback means removing the containers; the named volume is removed only on purpose.
