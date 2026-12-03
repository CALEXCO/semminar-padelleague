# Tasks

## 1. Delivery

- [x] 1.1 Add `frontend/` with a placeholder page, nginx template and pinned non-root Dockerfile; verify the image builds, its user is not root, `BACKEND_ADDRESS` is substituted and `/`, `/healthz` and an unknown path return 200, 200 and 404
- [x] 1.2 Add the frontend to `compose.yaml` on `127.0.0.1:8000` with a read-only root filesystem and temporary storage; verify with `curl` that create, list, update and delete through `/api/` match the backend, including a 400, 404 and 409, and that `/q/health/ready` returns 404
- [x] 1.3 Add protective and cache headers; verify with `curl -I` on `/`, a script and an error response, and that no server version appears
- [x] 1.4 Verify resilience: with the backend stopped, `/` and `/healthz` return 200 and `/api/users` returns 5xx; after recreating the backend with a different address, the API works without restarting the frontend
- [x] 1.5 Document the frontend address and `BACKEND_ADDRESS` in `README.md`; verify the documented commands

## 2. Shared logic

- [x] 2.1 Implement `format.js` (date conversion that keeps unchanged values, team names, score rule, user and match payloads, repeated-player check); verify `node --test` covers each, in more than one time zone
- [x] 2.2 Implement `api.js` (requests, 204 responses, API errors with details, non-JSON and network errors); verify `node --test` covers each with a stubbed `fetch`
- [x] 2.3 Document the test command in `README.md` and `CLAUDE.md`; verify it runs as written

## 3. Users page

- [x] 3.1 Build the page layout, fake-data notice, message area and user list; verify in a browser the empty and filled lists, and the error shown when the API is unavailable
- [x] 3.2 Add user create and edit with duplicate-submission protection; verify in a browser every scenario in "Create and edit users" and "Prevent duplicate submissions", and that a rejected form keeps its values
- [x] 3.3 Add user delete with confirmation; verify in a browser confirm, decline and conflict

## 4. Matches page

- [x] 4.1 Build the match list; verify in a browser the empty list, names, local time, score and the rename scenario
- [x] 4.2 Add match create and edit; verify in a browser every scenario in "Create and edit matches" and "Score only for completed matches"
- [x] 4.3 Add match delete with confirmation; verify in a browser confirm and decline, and that users remain

## 5. Integration checks

- [x] 5.1 Verify in a browser that markup in names and locations is shown literally, and that the console has no errors or policy violations during a full CRUD run
- [x] 5.2 Verify full CRUD with only the keyboard, labels on every control, announced messages and no horizontal page scrolling at 360 pixels
- [x] 5.3 Run the frontend tests and `./mvnw -B verify`; verify both pass
- [x] 5.4 Record the frontend's idle memory in `README.md` from `podman stats`, and update the implementation status in `CLAUDE.md`; verify both match the result
- [x] 5.5 Scan the files to be published with gitleaks; verify no findings
