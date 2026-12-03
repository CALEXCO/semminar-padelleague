# Padel League

Seminar deliverable: a **super simple** CRUD app in Java/Quarkus, deployed to Kubernetes on Azure.
The application, its Helm charts and observability are implemented and run on kind. Terraform creates AKS (verified, then destroyed); the app is not deployed there and CI/CD is not implemented yet. When in doubt, choose the simplest option that meets the requirements.

## Requirements (from the assignment; do not drop or reinterpret)

1. CI/CD to a public cloud: **Azure**, as free as possible. Infrastructure **must use Terraform**.
2. Deployed on **Kubernetes** using **Helm**.
3. Cluster on **AKS** (mandatory), **at most 3 nodes**, free if possible, otherwise as cheap as possible.
4. Published as a **public GitHub repo**: no sensitive information, ever.
5. **Frontend, backend and database**, each running in a container.
6. **OpenTelemetry**, with **Loki** (logs) and **Prometheus** (metrics).

## Confirmed by the user

- **Domain:** padel league with two resources, **users** and **matches**. Both need create, read (list and by ID),
  update and delete, in the API and the frontend. Nothing else is in scope.
- **Cluster:** **AKS is mandatory** (changed from k3s on one VM), one to three nodes, as cheap as possible. Destroy after each use.
- **Account:** **Azure for Students** (see Cost rules).

Assumptions: "users" are league members, not login accounts (no authentication, so no passwords are stored).
A match has a date, location, four users (two per team), a status and an optional score. Deleting a user who
is in a match returns 409. Without authentication anyone can edit the public deployment: use fake data only.

## Proposed decisions (not yet confirmed by the user)

Treat these as defaults. Ask before replacing one; update this file when one is confirmed or changed.

| Area | Default | Why |
|---|---|---|
| Backend | Java 21, Quarkus LTS (verify current version at project creation), Maven wrapper, REST + Hibernate ORM Panache | |
| Migrations | Flyway; no Hibernate schema generation outside dev/test | Reproducible schema |
| Frontend | Static HTML/JS in an unprivileged nginx container, proxying `/api` to the backend | No build step; same origin, so no CORS |
| Database | PostgreSQL container, one replica, PVC | No managed database cost |
| AKS | 2 x `Standard_D2s_v4`, free tier, private API, `az aks command invoke` | Fits the student quota; see the OpenSpec design |
| Images and chart | GHCR (public; chart as OCI artifact) | Avoids paying for ACR |
| Dashboards | Grafana | Views Loki and Prometheus |

## Planned layout

```
backend/            Quarkus app + Dockerfile
frontend/           static site + nginx config + Dockerfile
helm/padel-league/  app chart (frontend, backend, postgres)
helm/observability/ own chart: OTel Collector, Loki, Prometheus, Grafana
scripts/            checks for the local kind cluster
infra/bootstrap/    one-time: provider registration, resource groups, state storage, GitHub OIDC identity, budget alert
infra/main/         AKS cluster
.github/workflows/  ci.yml, infra.yml, deploy.yml
openspec/           OpenSpec change proposals and specs (spec-driven)
```

## Workflow and skills

The project is planned with **OpenSpec** (`spec-driven` schema; needs the `openspec` CLI). The skills are installed at user
level, not in this repo, so contributors must install their own. Load the matching skill before starting:

| Task | Skill |
|---|---|
| Unsure what is next, or several OpenSpec steps at once | `openspec` |
| Think through an idea; no implementation | `openspec-explore` |
| Plan a feature: proposal, specs, design, tasks | `openspec-propose` |
| Revise an existing plan; no code | `openspec-update-change` |
| Implement a planned change | `openspec-apply-change` |
| Merge spec changes but keep the change open | `openspec-sync-specs` |
| Finish a completed change | `openspec-archive-change` |
| Launch the app and check it works | `run` |
| Review a diff for bugs / for cleanup | `code-review` / `simplify` |
| Before publishing the repo or exposing the app | `security-review` |

- Normal flow: propose -> user reviews -> apply -> review and verify -> archive.
- Propose stops after planning. Start apply only on a **new** user request.
- Create changes with `openspec new change "<kebab-name>"`, never by hand. Take paths and status from the CLI.
- Tick a task only when its behavior is fully implemented. Pause and ask rather than narrowing or expanding scope.
- `openspec-verify-change` is not installed: verify with tests, the running app and the definition of done below.
- `openspec/` is public too: the security rules apply to it. Review skills that diff need a git repo, so run `git init` first.
- Suggested changes, in order: backend and database, frontend, Helm and observability (tested on kind), Terraform, CI/CD.

## Security: the repo is public

- Never commit passwords, tokens, kubeconfigs, SSH private keys, `.env`, `*.tfstate*`, `*.tfvars`, saved
  Terraform plans, or subscription/tenant/client IDs. Commit only `*.example` files with placeholders.
- Also keep personal names, email addresses, personal IPs and local paths out of code, docs and logs.
- Create `.gitignore` before the first commit, and run a secret scanner (gitleaks) locally and in CI.
- Use GitHub Actions -> Azure **OIDC federation**; no client secret. Restrict the trust to this repo and
  the protected `production` environment, and grant only the Azure roles needed.
- Store IDs and secrets in GitHub environment secrets. Workflow logs and artifacts on a public repo are
  public: mask values, and never upload a Terraform plan or print its sensitive values.
- Terraform state can contain secrets: use a private, encrypted Azure Storage backend with locking.
  Pass backend config at init. Prefer not to put secret values through Terraform at all.
- Kubernetes Secrets are created out of band and referenced by name (`existingSecret`); never in values files.
- Pull requests from forks never get cloud credentials. Do not use `pull_request_target` to run PR code.
- Set minimal workflow `permissions`; pin third-party actions to a commit SHA.
- Expose only 80/443. Do not expose the Kubernetes API, PostgreSQL, Prometheus, Loki or Grafana publicly; use port-forward
  or a tunnel. SSH is closed by default.
- If a secret is committed, stop and tell the user: it must be rotated; deleting it is not enough.

## CI/CD

- **Pull request:** backend tests, frontend checks, image builds, `terraform fmt -check` / `validate`,
  `helm lint` / `template`, secret scan. No cloud access.
- **Merge to main:** build and push images tagged with the commit SHA (never deploy `latest`), publish the
  chart, then deploy with `helm upgrade --install --atomic` (or the equivalent flag in the Helm version used)
  and smoke test.
- **Infrastructure:** Terraform plan/apply in the protected `production` environment, with approval.
  Destroy is manual only.
- **Reaching AKS:** the API is private and hosted runners have changing IPs, so run kubectl and Helm with
  `az aks command invoke` through OIDC. No kubeconfig in GitHub. Never pass secrets as command arguments.
- `infra/bootstrap` is run once by a human, because the pipeline cannot create its own identity and backend.

## Observability

- Backend -> OTLP -> **OpenTelemetry Collector** -> Loki (logs) and Prometheus (metrics).
- Check the Quarkus OpenTelemetry guide for the chosen version: log and metric export may need enabling.
  Do not export the same metric by two paths.
- Traces: propagate trace IDs into logs. There is no trace backend (Tempo/Jaeger) unless requested.
- Keep Loki in single-binary mode with short retention (about 3 days), one replica each, and a small Grafana.
  Avoid the full kube-prometheus-stack. Never log credentials or personal data.
- Keep Loki labels low-cardinality: no user, request or trace IDs as labels.

- `helm rollback` without a revision goes to the previous one, which may be a failed upgrade: name the revision.
- Always pass `--context kind-padel-league` (Helm: `--kube-context`); the default context may be another cluster.

## Cost rules

- Azure for Students gives limited credit (verify the balance and expiry in the portal). Credit can run out and
  disable resources, so nothing may run unattended without need.
- Student subscriptions may restrict regions, VM sizes and vCPU quota. Check all three before choosing; keep region
  and VM size as Terraform variables.
- School tenants often block app registrations. Use a **user-assigned managed identity with a federated credential**
  for GitHub OIDC, which needs no app registration (it still needs permission to assign roles).
- The target spend is as close to zero as possible. Check current prices and the account's free offers before adding a
  resource, and tell the user about any that costs money.
- Nodes are not the only cost: load balancer, public IP, private endpoint, disks and egress are also billed.
- The vCPU quota in Spain Central is 6 (4 for `DSv4`) and cannot be raised; B-series is not supported for system nodes.
- Do not add ACR, Azure Database, Log Analytics, Application Gateway, NAT Gateway, or Bastion without approval. The
  Standard Load Balancer that AKS creates is approved.
- Add a budget alert (it notifies; it does not cap spending). Destroy
  `infra/main` after each use: a stopped cluster can keep charging. Destroy everything after the seminar.
- Never run `terraform apply` or `destroy`, or otherwise create cloud resources, without explicit user approval.

## Engineering conventions

- All containers run as non-root with pinned image tags, resource requests/limits and probes. Total requests must
  leave headroom on an 8 GiB node.
- Backend health at `/q/health/live` and `/q/health/ready`.
- CRUD returns proper status codes (200, 201, 204, 400, 404, 409), validates input, and uses DTOs rather than exposing entities.
- Test every CRUD operation, including validation and not-found cases, with `@QuarkusTest` against PostgreSQL.
- Images are amd64, like the nodes.
- The database has one replica and destroying the cluster loses the data. Document this trade-off.
- Keep the README in step: architecture diagram, local run, deploy, teardown, and cost.

## Commands

Verified locally. Tests and dev mode need the Podman user socket (see README).

```sh
export DOCKER_HOST=unix://$XDG_RUNTIME_DIR/podman/podman.sock
cd backend && ./mvnw -B verify                            # build and test
cd backend && ./mvnw -B test -Dtest=UserApiTest           # one test class
cd backend && ./mvnw quarkus:dev                          # dev mode on :8080
cd frontend && npm test                                   # frontend unit tests
helm lint helm/padel-league --set database.existingSecret=x
helm lint helm/observability --set grafana.existingSecret=x
python3 scripts/verify_cluster.py                         # both charts on kind (see README)
podman-compose up -d --build                              # full stack on :8000; needs .env
podman-compose down                                       # stop (-v also deletes the data)
```

Azure (creates or deletes paid resources: only with explicit user approval; see README):

```sh
terraform -chdir=infra/main plan                          # needs ARM_SUBSCRIPTION_ID and backend.hcl
terraform -chdir=infra/main apply
az aks command invoke -g padel-league -n padel-league --command "kubectl get nodes"
terraform -chdir=infra/main destroy
```

Add deploy commands here once they exist and are verified.

## Definition of done

- [ ] Users and matches CRUD works through the frontend, and data survives a pod restart
- [ ] A merge to main deploys automatically to AKS through Helm
- [ ] All Azure resources come from Terraform and can be destroyed cleanly
- [ ] Backend logs are visible in Loki and metrics in Prometheus, sent via OpenTelemetry
- [ ] Secret scan is clean over the full git history
- [ ] Someone new can run the project from the README
