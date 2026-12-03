# Design

## Context

The backend exposes `/api/users` and `/api/matches` with JSON errors (`message`, optional `details`). It has no CORS configuration. `compose.yaml` publishes it on `127.0.0.1:8080`, which the README examples use. Node.js 22 is available on the development machine. See proposal.md for motivation and the specs for behavior.

## Goals / Non-Goals

**Goals:**
- No build step and no runtime or development JavaScript packages.
- One image that works in compose and later in Kubernetes, configured by environment variables.

**Non-Goals:**
- A component framework, routing, offline use and server-side rendering.

## Decisions

### Plain HTML, CSS and ES modules
Two lists and two forms do not justify a framework, its build chain and its dependency updates. The files are `index.html`, `style.css`, `app.js` (page behavior), `api.js` (requests and errors) and `format.js` (pure functions for dates, names and payloads).

Elements are created with DOM methods and `textContent`; `innerHTML` is not used. There are no inline scripts or styles, so the content security policy needs no exceptions.

### One page with native dialogs
Users and matches are two sections. Forms use `<dialog>`, which provides focus handling and Escape to cancel; deletes use a confirmation `<dialog>`. Separate pages would need shared state or repeated loading.

Opening an edit form gets that record by id. After every change, and after a 404, both lists are reloaded, which keeps names correct without a client-side store.

### Dates keep their exact value
`datetime-local` inputs have no time zone and are shown with minutes. On save, the local value is converted to UTC ISO 8601. If the person did not change the field, the original string is sent back, so seconds and fractions survive.

### nginx as file server and proxy
Use the `nginxinc/nginx-unprivileged` image, slim Alpine variant, pinned to the latest patch of the stable (even minor) branch. Only `/api/` is proxied; there is no fallback to `index.html`, so unknown paths give 404. Proxying avoids CORS, which would otherwise need a backend change.

`BACKEND_ADDRESS` (host and port) is substituted into the configuration at startup. The upstream is a variable with a resolver taken from the container's `resolv.conf`, so a changed address is picked up without a restart. nginx's resolver ignores search domains, so Kubernetes will need the full service name.

The original URI is passed on unchanged. `Cache-Control: no-cache` makes browsers revalidate. Protective headers are declared once at server level, because nginx drops inherited headers in locations that add their own.

### Ports
The frontend listens on 8080 in its container and is published on `127.0.0.1:8000`. The backend stays on `127.0.0.1:8080` so the documented examples keep working.

### Tests
Pure functions and error handling get `node --test` tests, which need no packages and can run in CI. Page behavior and delivery are checked against the compose stack in a real browser and with `curl` during implementation. Committing a browser test suite would add a package and a browser download for little gain at this size.

## Risks / Trade-offs

- [Browser behavior has no automated regression tests] → Keep logic in tested pure functions; list the manual checks in tasks.md.
- [Two people edit the same record] → The last save wins, as the API has no versioning.
- [Local times around a clock change are ambiguous] → Unchanged dates are sent back exactly; changed ones follow the browser's rules.
- [The slim image might lack template substitution] → Verified first in the delivery tasks; otherwise use the regular Alpine variant.

## Migration Plan

Adds a container; no data changes. Rollback means removing the frontend service from the stack.
