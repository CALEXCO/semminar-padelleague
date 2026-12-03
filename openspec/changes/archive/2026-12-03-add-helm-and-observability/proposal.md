# Proposal

## Why

The deliverable must run on Kubernetes through Helm and use OpenTelemetry with Loki and Prometheus. Today the application only runs with compose and emits no telemetry. Both must work on a local cluster before any Azure credit is spent.

## What Changes

- Add a Helm chart that installs the frontend, backend and database on a single-node cluster.
- Export backend logs and metrics through OpenTelemetry. Export is off unless enabled.
- Add a Helm chart with an OpenTelemetry Collector, Loki, Prometheus and Grafana, sized for one small node.
- Provision a Grafana dashboard for the backend.
- Add a documented local cluster to test both charts.

**Assumptions**:

- Telemetry covers the backend only. Frontend access logs contain client addresses, so they are not collected.
- Trace ids appear in logs, but traces are not stored.
- Logs and metrics are kept for about three days and may be lost with the node.
- Grafana is reached by port-forward and is never published.

**Out of scope**: TLS and domain names, Azure, Terraform, CI/CD, alerting, backups, autoscaling and a trace store.

## Capabilities

### New Capabilities

- `kubernetes-deployment`: installing, exposing, securing and upgrading the application on Kubernetes.
- `observability`: collecting, keeping and viewing the application's logs and metrics.

### Modified Capabilities

None. API and interface behavior does not change.

## Impact

- **Code**: new `helm/padel-league/` and `helm/observability/`; backend dependencies and configuration; `README.md` and `CLAUDE.md`.
- **Dependencies**: Quarkus OpenTelemetry extensions (log and metric export are preview features in 3.40), and container images for the Collector, Loki, Prometheus and Grafana.
- **Resources**: more memory on the node; the plan must fit 4 GiB.
- **Cost**: none. Everything runs on a local cluster.
