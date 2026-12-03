# Proposal

## Why

The deliverable requires a frontend in its own container, and today users and matches can only be managed with command-line requests.

## What Changes

- Add a single web page to create, list, view, edit and delete users and matches.
- Serve the page and the API from one address, in a new frontend container.
- Show validation, conflict and connection errors returned by the API.
- Add a frontend health check for later Kubernetes use.
- Add the frontend to the local container stack.

**Assumptions**:

- The interface is in English, with no login. A visible notice says to use fake data only.
- Dates are entered and shown in the browser's time zone.
- Current evergreen browsers are supported.

**Out of scope**: backend changes, authentication, search, sorting, pagination, live updates, browser telemetry, Helm, TLS and deployment.

## Capabilities

### New Capabilities

- `web-interface`: managing users and matches from a browser, including feedback and accessibility.
- `web-delivery`: serving the interface and the API from one address, with safe headers and a health check.

### Modified Capabilities

None. The existing API behavior is used as it is.

## Impact

- **Code**: new `frontend/` directory; `compose.yaml`, `README.md` and `CLAUDE.md` change.
- **API**: none. The interface uses the existing `/api/users` and `/api/matches`.
- **Dependencies**: an nginx container image. No JavaScript packages; Node.js is used only to run tests.
- **Cost**: none. Everything runs locally.
