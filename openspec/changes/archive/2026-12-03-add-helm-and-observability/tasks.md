# Tasks

## 1. Local cluster and telemetry proof

- [x] 1.1 Create the kind cluster with rootless Podman and a separate kubeconfig, and install Traefik; verify the node is ready, a test Ingress answers, and existing kubectl contexts are unchanged
- [x] 1.2 Add the OpenTelemetry extensions and configuration to the backend, disabled by default; verify all existing tests pass and that no telemetry connection is attempted when disabled
- [x] 1.3 Run the backend against a plain Collector with a debug exporter; verify logs with trace ids, HTTP metrics with route labels, JVM memory and database pool metrics arrive once each, and that the API works with the Collector stopped and delivery resumes afterwards

## 2. Application chart

- [x] 2.1 Add `helm/padel-league` with the database StatefulSet, backend, values schema and required Secret; verify `helm lint`, that rendering without a Secret fails with a clear message, and that no Secret object or password is rendered
- [x] 2.2 Add the frontend, Ingress and NetworkPolicies; verify on kind in a `restricted` namespace that all pods are ready, `/` and `/api/users` answer through the Ingress, and other pods cannot reach the database or backend
- [x] 2.3 Add probes, resources and security contexts; verify each container's settings, and that a two-minute database outage makes the backend unready without a restart
- [x] 2.4 Verify data remains after deleting all pods and after uninstalling and reinstalling, and that an upgrade to a broken image rolls back, after which the previous version serves requests again
- [x] 2.5 Document install, upgrade, rollback, uninstall and data removal in `README.md`; verify each command on kind

## 3. Observability chart

- [x] 3.1 Add `helm/observability` with the Collector, Loki and Prometheus, retention and volumes; verify on kind in a `restricted` namespace that all pods are ready and the running configurations show three-day retention
- [x] 3.2 Add Grafana with provisioned data sources, dashboard and existing Secret; verify that sign-in works with the Secret's password, that requests without sign-in get no data, and that every dashboard panel returns data
- [x] 3.3 Add NetworkPolicies, probes, resources and security contexts; verify that only the Collector accepts traffic from the application namespace, and that memory requests of both charts total at most 1 GiB
- [x] 3.4 Document install, port-forward access and removal in `README.md`; verify each command on kind

## 4. Connecting the application

- [x] 4.1 Add telemetry values to the application chart, disabled by default; verify both settings render correctly and the backend works with each
- [x] 4.2 Verify in Loki that an error can be found by service and level with its trace id, and that the labels contain no trace, request or user ids
- [x] 4.3 Verify in Prometheus that a known number of requests is counted by method, route and status, and that different ids share one route
- [x] 4.4 Create and reject data with recognizable names and locations; verify that they and the password appear in neither Loki nor Prometheus
- [x] 4.5 Stop the Collector; verify the API and readiness are unaffected, and that delivery resumes without restarting the backend

## 5. Integration checks

- [x] 5.1 Add a repeatable verification script for the checks that need a cluster, refusing to run on any context other than `kind-padel-league`; verify it passes on a newly created cluster and refuses another context
- [x] 5.2 Run the backend and frontend tests and the compose stack; verify nothing regressed
- [x] 5.3 Measure idle memory of every pod, adjust limits if needed and record the figures in `README.md`; verify they come from the cluster
- [x] 5.4 Update the layout, status and commands in `CLAUDE.md`; verify they match the repository
- [x] 5.5 Scan the files to be published with gitleaks and search them for local paths and personal data; verify no findings
