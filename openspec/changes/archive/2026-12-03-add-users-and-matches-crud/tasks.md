# Tasks

## 1. Project setup

- [x] 1.1 Add `.gitignore` (secrets, `.env`, Terraform state and variables, kubeconfigs, keys, build output) and `.env.example` with placeholders; verify with `git check-ignore --no-index` in a temporary repository that `.env` is ignored and `.env.example` is not
- [x] 1.2 Generate the Quarkus 3.40 LTS project in `backend/` with the Maven wrapper, Java 21 and the extensions in design.md, removing sample code; verify `./mvnw -B package -DskipTests` succeeds
- [x] 1.3 Enable the Podman user socket for Dev Services and document the steps in `README.md`; verify a minimal `@QuarkusTest` starts PostgreSQL and passes

## 2. Schema and service health

- [x] 2.1 Add the Flyway migration for `users` and `matches` with the constraints in design.md, plus environment-only production datasource settings; verify tests show Hibernate validation passes and the database rejects repeated players, invalid status or level, and a score on an unfinished match
- [x] 2.2 Configure liveness and readiness; verify a test gets 200 from both endpoints while the database is up

## 3. Users

- [x] 3.1 Add the JSON error mappers; verify tests for malformed JSON, missing body and an unexpected error return a `message` without internal details
- [x] 3.2 Implement user create, list, get and update; verify `@QuarkusTest` tests cover every scenario for these in `user-management`
- [x] 3.3 Implement user delete for users without matches; verify tests cover 204 and 404
- [x] 3.4 Document the users API with `curl` examples in `README.md`; verify each example runs in dev mode

## 4. Matches

- [x] 4.1 Implement match create, list and get with participant, date, status and score validation; verify tests cover every scenario for these in `match-management`
- [x] 4.2 Implement match update and delete; verify tests cover every scenario for these, including that users remain after a match is deleted
- [x] 4.3 Refuse to delete users who are in a match, and map foreign-key violations to 409; verify tests cover each of the four player positions, removing the match first, and the database violation path
- [x] 4.4 Document the matches API with `curl` examples in `README.md`; verify each example runs in dev mode

## 5. Containers

- [x] 5.1 Add the multi-stage non-root backend Dockerfile with pinned base images and heap limits; verify `podman build` succeeds and the container's user is not root
- [x] 5.2 Add `compose.yaml` with the backend, PostgreSQL, a named volume and no published database port; verify both start from a fresh `.env` and that a missing password fails
- [x] 5.3 Document local run, teardown and the fake-data-only warning in `README.md`, and replace the "None exist yet" commands text and the "Nothing is implemented yet" line in `CLAUDE.md`; verify each documented command works

## 6. Integration checks

- [x] 6.1 Run `./mvnw -B verify`; verify all tests pass
- [x] 6.2 Run user and match CRUD against the compose stack; verify data survives restarting both containers
- [x] 6.3 Stop the database container; verify liveness stays 200 and readiness becomes 503, then recovers
- [x] 6.4 Record idle memory of both containers in `README.md`; verify the figures come from `podman stats`
- [x] 6.5 Scan the project for secrets with gitleaks (install it or use its container image); verify no findings
