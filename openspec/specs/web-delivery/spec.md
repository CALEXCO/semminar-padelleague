# web-delivery Specification

## Purpose
Serves the web interface and gives it access to the API from the same address, safely and observably.

## Requirements

### Requirement: Serve the interface
The system SHALL serve the interface at `/` without loading anything from third parties.

#### Scenario: Page opened
- **WHEN** a browser requests `/`
- **THEN** the system responds 200 and every resource comes from the same origin

#### Scenario: Unknown path
- **WHEN** a client requests a path that does not exist
- **THEN** the system responds 404

### Requirement: Provide the API on the same origin
The system SHALL pass requests under `/api/` to the backend and return its status and body unchanged. Other backend paths, such as health checks, MUST NOT be reachable through it.

#### Scenario: API request
- **WHEN** a client calls `/api/users` through the frontend
- **THEN** it gets the backend's status and body

#### Scenario: Backend health path
- **WHEN** a client requests `/q/health/ready` through the frontend
- **THEN** the system responds 404

#### Scenario: Backend replaced
- **WHEN** the backend restarts with a different network address
- **THEN** API requests work again without restarting the frontend

#### Scenario: Backend unavailable
- **WHEN** the backend is down
- **THEN** API requests get a 5xx response and `/` still responds 200

### Requirement: Report frontend health
The system SHALL respond 200 at `/healthz` while the frontend is running, independently of the backend.

#### Scenario: Backend unavailable
- **WHEN** the backend is down
- **THEN** `/healthz` responds 200

### Requirement: Send protective headers
The system SHALL send a content security policy that only allows same-origin resources and forbids framing, plus `X-Content-Type-Options: nosniff` and `Referrer-Policy: no-referrer`. It MUST NOT reveal the web server's version.

#### Scenario: Page response
- **WHEN** a client requests `/`
- **THEN** the response has those headers and no server version

#### Scenario: Interface under the policy
- **WHEN** the interface is used in a browser
- **THEN** it works without violating the policy

### Requirement: Deliver updates
The system SHALL make browsers check for a newer version of the interface before using a cached one.

#### Scenario: New version deployed
- **WHEN** a new version is deployed and a person reloads the page
- **THEN** they get the new version

### Requirement: Run with minimal privileges
The frontend container SHALL run as a non-root user and work with a read-only root filesystem apart from temporary storage.

#### Scenario: Restricted container
- **WHEN** the container runs as non-root with a read-only root filesystem and writable temporary storage
- **THEN** the interface and the API are served
