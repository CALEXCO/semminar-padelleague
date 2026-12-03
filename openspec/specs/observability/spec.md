# observability Specification

## Purpose
Lets an operator see the application's logs and metrics, collected through OpenTelemetry, on one small node.

## Requirements

### Requirement: Export telemetry through OpenTelemetry
The backend SHALL send its logs and metrics with OpenTelemetry to a configured collector, and SHALL send nothing when telemetry is not enabled.

#### Scenario: Enabled
- **WHEN** telemetry is enabled and requests are made to the API
- **THEN** the collector receives backend logs and metrics

#### Scenario: Not enabled
- **WHEN** the backend runs without telemetry settings
- **THEN** it works normally and attempts no telemetry connections

### Requirement: Keep serving without the collector
Telemetry problems MUST NOT affect API responses, readiness or liveness.

#### Scenario: Collector unavailable
- **WHEN** the collector is unavailable
- **THEN** the API responds normally and the backend stays ready

#### Scenario: Collector returns
- **WHEN** the collector becomes available again
- **THEN** new logs and metrics are delivered without restarting the backend

### Requirement: Query logs in Loki
The system SHALL make backend logs searchable in Loki by service and level, with the trace id of the request when there is one.

#### Scenario: Unexpected error
- **WHEN** the backend logs an error while handling a request
- **THEN** the log can be found in Loki by service and level, and carries a trace id

#### Scenario: Label cardinality
- **WHEN** many requests with different users and traces are logged
- **THEN** trace, request and user ids are not Loki labels

### Requirement: Query metrics in Prometheus
The system SHALL make backend HTTP request counts and durations, JVM memory and database pool metrics available in Prometheus, each through one path only.

#### Scenario: Requests counted
- **WHEN** a known number of API requests is made
- **THEN** Prometheus reports an increase of that number by method, route and status

#### Scenario: Route labels
- **WHEN** requests are made for different user ids
- **THEN** they share one route label instead of one per id

### Requirement: Protect privacy in telemetry
Telemetry MUST NOT contain credentials, request bodies, user names or match locations.

#### Scenario: Data created and rejected
- **WHEN** users and matches with recognizable names and locations are created, and some are rejected
- **THEN** those names, locations and the database password appear in neither Loki nor Prometheus

### Requirement: View telemetry in Grafana
The system SHALL provide Grafana with both data sources and a backend dashboard already configured, and SHALL require a password from an existing Secret.

#### Scenario: First sign-in
- **WHEN** an operator signs in with the password from the Secret
- **THEN** the dashboard shows request rate, errors, duration, JVM memory and recent logs

#### Scenario: Not signed in
- **WHEN** someone opens Grafana without signing in
- **THEN** no data is shown

### Requirement: Keep observability private
The observability services SHALL be reachable only inside the cluster, and only the collector SHALL accept traffic from other namespaces.

#### Scenario: From another namespace
- **WHEN** a pod in another namespace connects to Loki, Prometheus or Grafana
- **THEN** the connection is refused or times out, while the collector accepts telemetry from the application's namespace

### Requirement: Limit resource use
Logs and metrics SHALL be kept for about three days, and both charts together SHALL request at most 1 GiB of memory.

#### Scenario: Retention settings
- **WHEN** the running Loki and Prometheus configurations are read
- **THEN** both delete data older than three days

#### Scenario: Memory requests
- **WHEN** the memory requests of all pods of both charts are added
- **THEN** the total is at most 1 GiB

### Requirement: Restrict observability containers
Every observability container SHALL run as non-root, with a read-only root filesystem, no privilege escalation, no capabilities, resource requests and limits, probes and no Kubernetes API token.

#### Scenario: Restricted namespace
- **WHEN** the chart is installed in a namespace that enforces the `restricted` pod security standard
- **THEN** all pods are admitted and become ready
