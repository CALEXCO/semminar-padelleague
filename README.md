# Padel League

Simple CRUD application for a padel league: users and matches. Java 21, Quarkus and PostgreSQL, with a plain
HTML/JavaScript frontend served by nginx.

> **Fake data only.** There is no login: anyone who can reach the API can read and change everything.

## Requirements

- JDK 21
- Podman with podman-compose (Docker also works)
- Node.js 22, only to run the frontend tests

Maven is not needed; the wrapper downloads it.

## Run with containers

```sh
cp .env.example .env               # then replace the placeholder password
podman-compose up -d --build       # page on http://localhost:8000, API on http://localhost:8080
curl -fsS http://localhost:8080/q/health/ready
curl -fsS http://localhost:8000/healthz
podman-compose down                # stop, keeping the data
podman-compose down -v             # stop and delete the data
```

The password is set when the volume is first created; to change it later, delete the data first.
Idle memory, measured with `podman stats`: backend about 185-210 MB, database about 25-35 MB,
frontend about 3 MB.

The frontend passes `/api/` to the backend at `BACKEND_ADDRESS` (host and port, `backend:8080` by default). nginx does
not use DNS search domains, so Kubernetes needs the full service name.

## Develop and test

Frontend tests need no packages: `cd frontend && npm test`.


Tests and dev mode start a disposable PostgreSQL container. With rootless Podman, enable its socket once:

```sh
systemctl --user enable --now podman.socket
```

Then, in each shell:

```sh
export DOCKER_HOST=unix://$XDG_RUNTIME_DIR/podman/podman.sock
cd backend
./mvnw test          # run the tests
./mvnw quarkus:dev   # API on http://localhost:8080
```

## Run on a local Kubernetes cluster

Needs [kind](https://kind.sigs.k8s.io), kubectl and Helm 3. The cluster gets its own kubeconfig, and every command names
its context, so other clusters are not touched. Run everything from the repository root in one shell.

```sh
export KIND_EXPERIMENTAL_PROVIDER=podman KUBECONFIG=$HOME/.kube/padel-league
k() { kubectl --context kind-padel-league "$@"; }
h() { helm --kube-context kind-padel-league "$@"; }

kind create cluster --name padel-league --wait 180s
h upgrade --install traefik traefik --repo https://traefik.github.io/charts --version 43.0.0 -n traefik \
  --create-namespace --set service.spec.type=ClusterIP --set ingressClass.isDefaultClass=false --wait

for part in backend frontend; do
  podman build -t localhost/padel-league-$part:dev $part
  podman save -o /tmp/padel-$part.tar localhost/padel-league-$part:dev
  kind load image-archive /tmp/padel-$part.tar --name padel-league && rm /tmp/padel-$part.tar
done
```

### Install or upgrade the application

```sh
k create namespace padel-league
k label namespace padel-league pod-security.kubernetes.io/enforce=restricted
openssl rand -hex 24 | tr -d '\n' | k -n padel-league create secret generic padel-db --from-file=password=/dev/stdin

# The same command installs and upgrades. It waits, and rolls back if the new version does not become ready.
h upgrade --install padel helm/padel-league -n padel-league --set database.existingSecret=padel-db --atomic --timeout 4m
k -n traefik port-forward svc/traefik 8090:80      # page on http://localhost:8090
```

An upgrade of the backend causes a short outage. The password is read when the database volume is first created;
changing the Secret later does not change it.

### Add observability

The backend sends logs and metrics with OpenTelemetry to a Collector, which passes logs to Loki and metrics to Prometheus.
Data is kept for about three days. Traces are not stored, but logs carry trace ids.

```sh
k create namespace observability
k label namespace observability pod-security.kubernetes.io/enforce=restricted
openssl rand -hex 24 | tr -d '\n' | k -n observability create secret generic grafana-admin --from-file=password=/dev/stdin
h upgrade --install observability helm/observability -n observability --set grafana.existingSecret=grafana-admin \
  --atomic --timeout 5m

# Turn on telemetry in the application.
h upgrade --install padel helm/padel-league -n padel-league --set database.existingSecret=padel-db --atomic --timeout 4m \
  --set telemetry.enabled=true --set telemetry.endpoint=http://observability-collector.observability.svc:4318

k -n observability port-forward svc/observability-grafana 3000:3000      # http://localhost:3000, user admin
k -n observability get secret grafana-admin -o jsonpath='{.data.password}' | base64 -d      # its password
```

`python3 scripts/verify_cluster.py` checks both charts. It stops the database and the collector for a while, so it only
runs on the `kind-padel-league` context.

```sh
h -n observability uninstall observability --wait                        # keeps the data
k -n observability delete pvc data-observability-loki-0 data-observability-prometheus-0
```

Idle memory on kind, after the checks: backend 232 MB, database 24 MB, frontend 3 MB, Collector 28 MB, Loki 77 MB,
Prometheus 32 MB, Grafana 267 MB (about 660 MB in total). Both charts together request 864 MiB.

### Roll back, uninstall and delete

```sh
h -n padel-league history padel
h -n padel-league rollback padel REVISION --wait         # a working revision from the history, not a failed one
h -n padel-league uninstall padel --wait                # keeps the data
k -n padel-league delete pvc data-padel-db-0            # deletes the data
kind delete cluster --name padel-league                 # deletes everything
```

Database files live on the node's disk: losing the node loses the data.

## API

Errors are JSON: `{"message": "...", "details": ["..."]}` (`details` is optional). The examples run in order in one shell.

### Users

`level` is `BEGINNER`, `INTERMEDIATE` or `ADVANCED`. A user who is in any match cannot be deleted (409).

```sh
API=http://localhost:8080/api
JSON='Content-Type: application/json'
new_user() { curl -fsS -X POST $API/users -H "$JSON" -d "{\"name\":\"$1\",\"level\":\"BEGINNER\"}" | sed 's/.*"id":\([0-9]*\).*/\1/'; }

U1=$(new_user Ana); U2=$(new_user Eva); U3=$(new_user Leo); U4=$(new_user Max); U5=$(new_user Temp)
curl -fsS $API/users
curl -fsS $API/users/$U1
curl -fsS -X PUT $API/users/$U1 -H "$JSON" -d '{"name":"Ana","level":"ADVANCED"}'
curl -fsS -X DELETE $API/users/$U5
```

### Matches

`scheduledAt` needs an offset or `Z`. `status` is `SCHEDULED` (the default on create), `COMPLETED` or `CANCELLED`;
only a completed match can have a `score`. `PUT` replaces the whole match and needs a `status`.

```sh
MATCH="\"scheduledAt\":\"2027-01-15T18:00:00Z\",\"location\":\"Court 1\",\"team1\":[$U1,$U2],\"team2\":[$U3,$U4]"
M=$(curl -fsS -X POST $API/matches -H "$JSON" -d "{$MATCH}" | sed 's/{"id":\([0-9]*\).*/\1/')
curl -fsS $API/matches
curl -fsS $API/matches/$M
curl -fsS -X PUT $API/matches/$M -H "$JSON" -d "{$MATCH,\"status\":\"COMPLETED\",\"score\":\"6-4 6-3\"}"
curl -fsS -X DELETE $API/matches/$M
```

Health checks: `/q/health/live` and `/q/health/ready`.
