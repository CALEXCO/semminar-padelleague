# Design

## Context

Backend, frontend and database images already run as non-root; the frontend also runs with a read-only root filesystem. The frontend's nginx resolver needs the backend's full service name. Idle memory today is about 210 MB for the backend, 35 MB for the database and 3 MB for the frontend.

The production target is k3s (Traefik, local-path storage, enforced NetworkPolicy) on a 4 GiB node. Locally, kind 0.30, Helm, kubectl and rootless Podman are available. The local kubectl context may point at an unrelated cluster. See proposal.md for motivation and the specs for behavior.

In Quarkus 3.40, OpenTelemetry log export is a preview feature that is off by default, and metrics go through the preview Micrometer bridge. Loki and Prometheus both accept OTLP over HTTP; Prometheus needs its receiver enabled.

## Goals / Non-Goals

**Goals:**
- Charts that run unchanged on kind and k3s, differing only in values.
- The smallest set of components that meets the requirements.

**Non-Goals:**
- High availability, Kubernetes operators, cluster or node metrics, and log collection from pod files.

## Decisions

### Two in-repo charts
`helm/padel-league` and `helm/observability` are separate releases in separate namespaces, so the application does not depend on observability.

Observability uses a small chart of plain manifests rather than the upstream charts. Four upstream charts bring hundreds of values, extra components (gateway, caches, canary) and their own upgrade cycles. `CLAUDE.md` planned "values for" upstream charts, so its layout line changes. The trade-off is that upgrades mean changing image tags here.

### Application chart
- Frontend and backend are Deployments with one replica; PostgreSQL is a StatefulSet with a volume claim template, so uninstalling keeps the data.
- The backend uses the `Recreate` strategy so two versions never migrate the schema together. This means a short outage on upgrade.
- `existingSecret` is required through the values schema and `required`. The same Secret key feeds PostgreSQL and the backend.
- Liveness does not depend on the database; a startup probe covers JVM startup and migration.
- `BACKEND_ADDRESS` is built from the release, namespace and a configurable cluster domain.
- Standard Ingress with a configurable class and optional host.
- NetworkPolicies: default deny for incoming traffic, then frontend from anywhere, backend from frontend, database from backend.

### Telemetry in the backend
Add `quarkus-opentelemetry` and `quarkus-micrometer-opentelemetry`. Logs and metrics are enabled at build time; the SDK is disabled by default at run time and enabled with environment variables by the chart. The trace exporter is `none`: ids still reach the logs without a trace store. OTLP uses HTTP/protobuf. This is the riskiest part because it is preview, so it is proved first, against a plain Collector.

The unused `micrometer-registry-prometheus` is not added, so each metric has one path. Dev mode and tests run with the SDK disabled.

### Collector
One Deployment: OTLP receiver, memory limiter, batch, then `otlphttp` to Loki's `/otlp` and to Prometheus's `/api/v1/otlp`. Use the smallest official distribution that contains these components. Backends stay unaware of Loki and Prometheus.

Loki's default index labels are limited to `service_name`; other attributes are structured metadata. Severity is queried as structured metadata rather than as a label.

### Storage and retention
Loki runs in single-binary mode on the filesystem with the compactor deleting after 72 hours. Prometheus keeps three days with a size cap. Both use small volume claims. Grafana keeps no state: data sources and the dashboard are provisioned from files, and its admin password comes from an existing Secret. Analytics, update checks and anonymous access are off.

Out-of-order samples are accepted by Prometheus for a short window, because the collector may retry.

### Memory budget (requests)
Frontend 16 Mi, backend 256 Mi, database 64 Mi, Collector 64 Mi, Loki 160 Mi, Prometheus 160 Mi, Grafana 128 Mi: 848 Mi in total, below the 1 GiB limit. Limits are higher and are adjusted after measuring.

### Versions
Pin current releases found during planning: Loki 3.7.11, Prometheus 3.16.0, Grafana 13.3.2 and Collector 0.166.0. Check their release notes for breaking changes when applying.

### Local cluster and safety
kind with rootless Podman, named `padel-league`. Every `kubectl` and `helm` command passes `--context kind-padel-league` explicitly (`--kube-context` for Helm), and kind writes to its own kubeconfig file so that the existing contexts are not touched. Traefik is installed in kind from its official chart to test the Ingress as on k3s. Images are loaded into the node, not pushed anywhere.

### Upgrades
The documented command waits for readiness and rolls back on failure. The flag's name depends on the Helm major version, so it is checked against the installed one (Helm 3.19 here: `--atomic`).

### Testing
`helm lint` and `helm template` with schema validation, in CI later. Behavior is verified on kind with a script kept in the repository, so that it can be repeated.

## Risks / Trade-offs

- [Preview telemetry extensions misbehave] → Prove them first; if one cannot meet the specs, stop and revise this design.
- [kind cannot run with rootless Podman here] → Check in the first task; minikube or a k3s container are alternatives to propose.
- [4 GiB is tight with k3s and Traefik] → Memory budget, limits and measurement; retention and Grafana can be reduced.
- [PostgreSQL with a read-only root filesystem] → Provide writable volumes for its socket and temporary files.
- [Changing the Secret does not change the database password] → Document it; the password is set when the volume is created.
- [NetworkPolicy enforcement differs between clusters] → Test on kind now and again on k3s when deployed.

## Migration Plan

New installation; compose stays as the local option. Rollback is `helm rollback` or uninstalling the release; volumes are removed only on purpose.
