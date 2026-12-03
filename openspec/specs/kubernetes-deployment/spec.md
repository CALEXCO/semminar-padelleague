# kubernetes-deployment Specification

## Purpose
Lets an operator install, expose, secure and upgrade the whole application on a single-node Kubernetes cluster.

## Requirements

### Requirement: Install the application
The system SHALL install the frontend, backend and database with one Helm command, given a namespace, image references and an existing database Secret.

#### Scenario: First installation
- **WHEN** an operator installs the chart on an empty namespace containing the Secret
- **THEN** all pods become ready and users and matches can be managed through the frontend

#### Scenario: Secret missing
- **WHEN** an operator installs the chart without naming a Secret
- **THEN** the installation fails with a message that says what is missing

### Requirement: Keep secrets out of the chart
The chart MUST NOT contain, generate or accept as values any password.

#### Scenario: Rendered chart
- **WHEN** the chart is rendered with any example values
- **THEN** it contains no Secret object and refers to the password only by Secret name and key

### Requirement: Expose only the frontend
The system SHALL expose only the frontend outside the cluster, through an Ingress that can be disabled. The database SHALL accept connections only from the backend.

#### Scenario: Request through the Ingress
- **WHEN** a client requests `/` and `/api/users` through the Ingress
- **THEN** both respond 200

#### Scenario: Other services
- **WHEN** the services of the chart are listed
- **THEN** all are reachable only inside the cluster

#### Scenario: Database isolation
- **WHEN** a pod other than the backend connects to the database
- **THEN** the connection is refused or times out

### Requirement: Restrict containers
Every container SHALL run as non-root, with a read-only root filesystem, no privilege escalation, no capabilities, the runtime default seccomp profile, resource requests and limits, and no Kubernetes API token.

#### Scenario: Restricted namespace
- **WHEN** the chart is installed in a namespace that enforces the `restricted` pod security standard
- **THEN** all pods are admitted and become ready

### Requirement: Report pod health
Every container SHALL have liveness and readiness probes, and a database outage MUST NOT restart the backend.

#### Scenario: Database unavailable
- **WHEN** the database is unavailable for two minutes
- **THEN** the backend becomes unready without restarting, and becomes ready when the database returns

### Requirement: Keep data
The system SHALL keep users and matches when pods are replaced and when the release is upgraded.

#### Scenario: Pods replaced
- **WHEN** every pod is deleted and recreated
- **THEN** existing users and matches remain

#### Scenario: Release removed and installed again
- **WHEN** the release is uninstalled and installed again with the same Secret
- **THEN** existing users and matches remain

### Requirement: Upgrade safely
The system SHALL return to the previous version when an upgrade does not become ready in time.

#### Scenario: Broken image
- **WHEN** an operator upgrades to an image that cannot start, using the documented command
- **THEN** the upgrade fails, the release is rolled back and the previous version serves requests again
