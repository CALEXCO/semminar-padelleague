#!/usr/bin/env python3
"""Checks both charts on the local kind cluster. Needs only Python, kubectl and the installed releases.

It creates and deletes data and stops the database and the collector for a while, so it only runs on
the local test cluster: usage: verify_cluster.py [CONTEXT]  (default and only value: kind-padel-league)
"""
import base64
import json
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

ALLOWED = "kind-padel-league"
CONTEXT = sys.argv[1] if len(sys.argv) > 1 else ALLOWED
if CONTEXT != ALLOWED:
    sys.exit(f"Refusing to run on context '{CONTEXT}': only '{ALLOWED}' is allowed")

APP, OBS = "padel-league", "observability"
PROBE_IMAGE = "docker.io/library/postgres:17.12-alpine"
failures = 0
forwards = []


def kubectl(*args, check=True):
    run = subprocess.run(["kubectl", "--context", CONTEXT, *args], capture_output=True, text=True)
    if check and run.returncode:
        raise RuntimeError(run.stderr)
    return run.stdout


def check(name, passed, info=""):
    global failures
    failures += not passed
    print(("PASS " if passed else "FAIL ") + name + ("" if passed else f" :: {info}"), flush=True)


def forward(namespace, service, port, local):
    forwards.append(subprocess.Popen(
        ["kubectl", "--context", CONTEXT, "-n", namespace, "port-forward", f"svc/{service}", f"{local}:{port}"],
        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL))
    return f"http://127.0.0.1:{local}"


def http(url, method="GET", body=None, headers=None):
    data = None if body is None else json.dumps(body).encode()
    headers = {"Content-Type": "application/json", **(headers or {})}
    try:
        with urllib.request.urlopen(urllib.request.Request(url, data, headers, method=method), timeout=30) as response:
            return response.status, response.read().decode()
    except urllib.error.HTTPError as error:
        return error.code, error.read().decode()
    except OSError:
        return 0, ""


def wait(condition, seconds=90):
    end = time.time() + seconds
    while time.time() < end:
        value = condition()
        if value:
            return value
        time.sleep(3)
    return condition()


def reachable(namespace, host, port):
    """Tries a TCP connection from a new pod that meets the restricted standard."""
    name = "probe-" + uuid.uuid4().hex[:8]
    spec = {"apiVersion": "v1", "kind": "Pod", "metadata": {"name": name}, "spec": {
        "restartPolicy": "Never", "automountServiceAccountToken": False,
        "securityContext": {"runAsNonRoot": True, "runAsUser": 70, "seccompProfile": {"type": "RuntimeDefault"}},
        "containers": [{"name": "probe", "image": PROBE_IMAGE,
                        "command": ["sh", "-c", f"nc -z -w 4 {host} {port} && echo OPEN || echo BLOCKED"],
                        "securityContext": {"allowPrivilegeEscalation": False, "capabilities": {"drop": ["ALL"]}}}]}}
    subprocess.run(["kubectl", "--context", CONTEXT, "-n", namespace, "apply", "-f", "-"], input=json.dumps(spec),
                   text=True, check=True, capture_output=True)
    try:
        result = wait(lambda: kubectl("-n", namespace, "logs", name, check=False).strip(), 60)
    finally:
        kubectl("-n", namespace, "delete", "pod", name, "--wait=false")
    if result not in ("OPEN", "BLOCKED"):
        raise RuntimeError(f"Probe gave no result: {result!r}")
    return result == "OPEN"


def secret(namespace, name):
    return base64.b64decode(kubectl("-n", namespace, "get", "secret", name, "-o", "jsonpath={.data.password}")).decode()


def scale(namespace, kind, name, replicas):
    kubectl("-n", namespace, "scale", f"{kind}/{name}", f"--replicas={replicas}")
    if replicas:
        kubectl("-n", namespace, "rollout", "status", f"{kind}/{name}", "--timeout=120s")
    else:
        wait(lambda: name not in kubectl("-n", namespace, "get", "pods", "-o", "name"), 60)


def main():
    web = forward("traefik", "traefik", 80, 18090)
    loki = forward(OBS, "observability-loki", 3100, 18091)
    prometheus = forward(OBS, "observability-prometheus", 9090, 18092)
    grafana = forward(OBS, "observability-grafana", 3000, 18093)
    for url in (web + "/", loki + "/ready", prometheus + "/-/ready", grafana + "/api/health"):
        wait(lambda: http(url)[0] == 200, 60)

    def prom(query):
        result = json.loads(http(prometheus + "/api/v1/query?" + urllib.parse.urlencode({"query": query}))[1])
        return result["data"]["result"]

    def logs(query):
        parameters = urllib.parse.urlencode({"query": query, "limit": 5000, "start": started})
        status, body = http(loki + "/loki/api/v1/query_range?" + parameters)
        return json.loads(body)["data"]["result"] if status == 200 else []

    started = int(time.time() * 1e9)
    marker = "Marker" + uuid.uuid4().hex[:10]
    place = "Place" + uuid.uuid4().hex[:10]

    # Application
    check("page and API through the Ingress", http(web + "/")[0] == 200 and http(web + "/api/users")[0] == 200)
    services = json.loads(kubectl("get", "svc", "-n", APP, "-o", "json"))["items"]
    services += json.loads(kubectl("get", "svc", "-n", OBS, "-o", "json"))["items"]
    check("services are internal", len(services) >= 7 and all(s["spec"]["type"] == "ClusterIP" for s in services))
    check("database is isolated", not reachable(APP, "padel-db", 5432))
    check("backend is isolated", not reachable(APP, "padel-backend", 8080))

    pods = []
    for namespace in (APP, OBS):
        for pod in json.loads(kubectl("-n", namespace, "get", "pods", "-o", "json"))["items"]:
            if pod["metadata"].get("labels", {}).get("app.kubernetes.io/name"):
                pods.append(pod)
    check("seven pods", len(pods) == 7, len(pods))
    total = 0
    for pod in pods:
        spec = pod["spec"]
        for container in spec["containers"]:
            security, resources = container["securityContext"], container["resources"]
            total += int(resources["requests"]["memory"].removesuffix("Mi"))
            check(f"{container['name']} is restricted", spec["securityContext"]["runAsNonRoot"]
                  and spec["securityContext"]["seccompProfile"]["type"] == "RuntimeDefault"
                  and spec["automountServiceAccountToken"] is False and security["readOnlyRootFilesystem"]
                  and not security["allowPrivilegeEscalation"] and security["capabilities"] == {"drop": ["ALL"]}
                  and "memory" in resources["limits"] and "cpu" in resources["requests"]
                  and "livenessProbe" in container and "readinessProbe" in container)
    check("memory requests are at most 1 GiB", total <= 1024, total)

    # Private observability
    for name, port in (("loki", 3100), ("prometheus", 9090), ("grafana", 3000)):
        check(f"{name} is isolated", not reachable(APP, f"observability-{name}.{OBS}.svc", port))
    check("application reaches the collector", reachable(APP, f"observability-collector.{OBS}.svc", 4318))
    check("other namespaces do not", not reachable("default", f"observability-collector.{OBS}.svc", 4318))

    # Retention
    config = http(loki + "/config")[1]
    check("Loki keeps three days", "retention_period: 3d" in config and "retention_enabled: true" in config)
    flags = json.loads(http(prometheus + "/api/v1/status/flags")[1])["data"]
    check("Prometheus keeps three days", flags["storage.tsdb.retention.time"] == "3d", flags["storage.tsdb.retention.time"])

    # Metrics: a known number of requests, counted once, with a shared route.
    def count(selector):
        result = prom(f"sum(http_server_requests_milliseconds_count{{{selector}}})")
        return float(result[0]["value"][1]) if result else 0.0

    ids = []
    for index in range(4):
        status, body = http(web + "/api/users", "POST", {"name": f"{marker}{index}", "level": "BEGINNER"})
        ids.append(json.loads(body)["id"])
    selector = 'method="GET",uri="/api/users/{id}",status="200"'
    for user in ids:
        http(f"{web}/api/users/{user}")
    previous = None

    def settled():
        nonlocal previous
        current = count(selector)
        same, previous = current == previous and current > 0, current
        return same
    time.sleep(40)
    wait(settled)
    before = count(selector)
    for user in ids * 3:
        http(f"{web}/api/users/{user}")
    wait(lambda: count(selector) >= before + 12)
    time.sleep(20)
    check("12 requests are counted once", count(selector) == before + 12, (before, count(selector)))
    routes = {r["metric"]["uri"] for r in prom("http_server_requests_milliseconds_count")}
    check("ids share one route", "/api/users/{id}" in routes and not any(c.isdigit() for r in routes for c in r), routes)
    names = set(json.loads(http(prometheus + "/api/v1/label/__name__/values")[1])["data"])
    check("JVM and pool metrics", {"jvm_memory_used_bytes", "agroal_active_count"} <= names,
          sorted(n for n in names if n.startswith(("jvm_mem", "agroal_a"))))

    # Recognizable data, accepted and rejected.
    match = {"scheduledAt": "2027-01-15T18:00:00Z", "location": place, "team1": ids[:2], "team2": ids[2:]}
    status, body = http(web + "/api/matches", "POST", match)
    match_id = json.loads(body)["id"]
    http(web + "/api/matches", "POST", {**match, "score": "x"})
    http(web + "/api/matches", "POST", {**match, "team1": [ids[0], ids[0]]})
    http(web + "/api/users", "POST", {"name": marker * 20, "level": marker})
    http(web + "/api/users/" + str(ids[0]), "DELETE")
    http(web + "/api/users", "POST", {"name": marker, "level": marker})

    # An error that reaches Loki with its trace id.
    scale(APP, "statefulset", "padel-db", 0)
    errors = [http(web + "/api/users")[0] for _ in range(2)]
    check("API fails cleanly without a database", set(errors) <= {500, 502, 503, 504}, errors)
    scale(APP, "statefulset", "padel-db", 1)
    wait(lambda: http(web + "/api/users")[0] == 200, 120)
    query = '{service_name="padel-league"} | detected_level="error" |= "Unexpected error"'
    found = wait(lambda: logs(query))
    check("error found by service and level", bool(found))
    check("error has a trace id", bool(found) and len(found[0]["stream"].get("trace_id", "")) == 32,
          found[0]["stream"] if found else "")
    labels = set(json.loads(http(loki + f"/loki/api/v1/labels?start={started}")[1]).get("data", []))
    check("only the service is a label", labels <= {"service_name", "__stream_shard__"}, labels)

    # Privacy
    time.sleep(25)
    everything = json.dumps(logs('{service_name=~".+"}'))
    series = http(prometheus + "/api/v1/series?" + urllib.parse.urlencode({"match[]": '{__name__=~".+"}'}))[1]
    check("telemetry is present to search", len(everything) > 1000 and len(series) > 1000)
    for label, text in (("names", marker), ("locations", place), ("database password", secret(APP, "padel-db"))):
        check(f"no {label} in telemetry", text not in everything and text not in series)

    # Grafana
    check("no data without signing in", http(grafana + "/api/dashboards/uid/backend")[0] == 401
          and http(grafana + "/api/ds/query", "POST", {"queries": []})[0] == 401)
    token = base64.b64encode(("admin:" + secret(OBS, "grafana-admin")).encode()).decode()
    auth = {"Authorization": "Basic " + token}
    status, body = http(grafana + "/api/dashboards/uid/backend", headers=auth)
    check("sign-in with the Secret's password", status == 200, status)
    for panel in json.loads(body)["dashboard"]["panels"] if status == 200 else []:
        for target in panel["targets"]:
            query = {**target, "intervalMs": 15000, "maxDataPoints": 500, "range": True, "queryType": "range"}
            request = {"queries": [query], "from": "now-30m", "to": "now"}
            status, body = http(grafana + "/api/ds/query", "POST", request, auth)
            frames = json.loads(body).get("results", {}).get(target["refId"], {}).get("frames", []) if status == 200 else []
            check(f"panel '{panel['title']}' {target['refId']} has data",
                  any(len(f["data"]["values"]) and len(f["data"]["values"][0]) for f in frames), (status, body[:200]))

    # Collector outage
    def restarts():
        return kubectl("-n", APP, "get", "pods", "-l", "app.kubernetes.io/component=backend", "-o",
                       "jsonpath={.items[*].metadata.name} {.items[*].status.containerStatuses[*].restartCount}")
    original = restarts()
    scale(OBS, "deployment", "observability-collector", 0)
    time.sleep(40)
    statuses = [http(web + "/api/users")[0] for _ in range(10)]
    ready = kubectl("-n", APP, "get", "deploy", "padel-backend", "-o", "jsonpath={.status.readyReplicas}")
    check("API and readiness without the collector", set(statuses) == {200} and ready == "1", (statuses, ready))
    scale(OBS, "deployment", "observability-collector", 1)
    resumed = int(time.time())
    selector = 'method="GET",uri="/api/users",status="200"'
    newest = f'max(timestamp(http_server_requests_milliseconds_count{{{selector}}}))'
    check("metrics resume", bool(wait(lambda: (prom(newest) or [{"value": [0, 0]}])[0]["value"][1] and
                                      float((prom(newest) or [{"value": [0, 0]}])[0]["value"][1]) > resumed + 15, 120)))
    time.sleep(15)
    started = int(time.time() * 1e9)
    scale(APP, "statefulset", "padel-db", 0)
    http(web + "/api/users")
    scale(APP, "statefulset", "padel-db", 1)
    check("logs resume", bool(wait(lambda: logs('{service_name="padel-league"}'))))
    check("backend was not restarted", restarts() == original, (original, restarts()))

    # Clean up
    wait(lambda: http(web + "/api/users")[0] == 200, 120)
    http(f"{web}/api/matches/{match_id}", "DELETE")
    for user in ids:
        http(f"{web}/api/users/{user}", "DELETE")
    check("test data removed", marker not in http(web + "/api/users")[1])


try:
    main()
finally:
    for process in forwards:
        process.terminate()
print("FAILED" if failures else "OK", f"({failures} failures)")
sys.exit(bool(failures))
