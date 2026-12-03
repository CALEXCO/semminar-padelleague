# Design

## Context

- The repository is private on the GitHub Free plan: no environments with approval, environment secrets or branch protection there. All three work in public repositories. Making it public first is a precondition.
- Default workflow permissions are already read-only. There are no environments yet.
- The bootstrap was destroyed, so no Azure identity exists. Applying it again creates a new client ID.
- GitHub reports an immutable OIDC subject with owner and repository ids; sign-in with it has never been tested.
- The pipeline identity is Contributor on the `padel-league` group only. AKS creates a second group, which worked with the owner's account; whether this identity is enough to create AKS is unknown.
- Deployment was tested by hand with `az aks command invoke` (`scripts/aks_base.sh`, and an earlier form of `aks_app.sh`).

## Goals / Non-Goals

**Goals:** the smallest set of workflows that checks, publishes and can deploy; safe in a public repository.

**Non-Goals:** preview environments, automatic clusters, caching optimizations, self-hosted runners.

## Decisions

- **Three workflows.** `ci.yml` is reusable (`workflow_call`), so `deploy.yml` runs the same checks before publishing.
- **GHCR with `GITHUB_TOKEN`** (`packages: write` only in the publishing job). Packages become public once, by hand, so AKS needs no pull secret; `aks_app.sh` stops requiring `ghcr.yaml`. Packages are named under the repository (`ghcr.io/<owner>/<repo>/backend`), so GitHub links them by itself; the two pushed by hand before are no longer used.
- **Charts as OCI artifacts** in `ghcr.io/<owner>/<repo>/charts`, version `0.1.0-g<short sha>` (the letter keeps it valid when the SHA has only digits).
- **The deployment job is commented, not switched by a variable**, as the owner asked. Its logic lives in `scripts/`, so it is linted and tested although the YAML block is inactive. Activating it means removing the comment marks and merging.
- **Deployment reaches AKS with `az aks command invoke`**; the API stays private and no kubeconfig exists. Secrets are generated inside the cluster, never in GitHub. Contributor can run commands, so no extra role is needed.
- **`infra.yml` is manual** (`workflow_dispatch` with plan, apply or destroy) on `main`, environment `production` with the owner as reviewer. It prints only the resource counts, never the plan. Backend settings come from environment secrets at init.
- **Concurrency group** for infrastructure and deployment, so that they never overlap; runs are not cancelled halfway.
- **Actions pinned to SHA** with the version in a comment; runners `ubuntu-24.04`.
- **The bootstrap stays local and manual.**

## Risks / Trade-offs

- [The assignment asks for automatic deployment, and it is commented out] → documented; activated for the demonstration with the cluster already created.
- [Inactive YAML can rot] → it is activated once for verification, then commented again.
- [Contributor on one group may not be enough to create AKS] → verified before documenting; a wider role needs the owner's approval.
- [A public repository cannot be made secret again] → review of the full history first; the owner does it.
- [Public images show the code] → so does the repository; they hold no secrets.
- [Anyone can open pull requests] → read-only token, no secrets; require approval for outside contributors' runs.
- [Forgetting the cluster costs money] → manual destroy, budget alert.
