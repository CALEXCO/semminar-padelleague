# Proposal

## Why

Tests, images and deployments are run by hand. The assignment requires CI/CD to Azure with Terraform and Helm.

## What Changes

- Add `ci.yml`: checks for every pull request and push to `main`, without cloud access.
- Add `deploy.yml`: on a merge to `main`, publishes the images and the charts to GHCR. The job that deploys to AKS is written but **commented out**, because the cluster exists only while it is used.
- Add `infra.yml`: manual Terraform plan, apply and destroy of `infra/main` through OIDC.
- Document the workflows, the GitHub settings and how to activate the deployment.

Before implementing, the owner makes the repository public, after its history is reviewed. Planning changes nothing on GitHub or Azure.

Not included: HTTPS, automatic creation of the cluster on a merge, deploying other branches.

## Capabilities

### New Capabilities
- `continuous-integration`: automatic checks that need no cloud access.
- `continuous-delivery`: publishing artifacts, and controlled access to Azure for infrastructure and deployment.

### Modified Capabilities

None.

## Impact

- New `.github/workflows/`; `scripts/aks_app.sh`, README and `CLAUDE.md` change.
- Depends on `add-azure-infrastructure` (its bootstrap must be applied again before any workflow can sign in to Azure).
- **Deviation to report to the assignment's reviewer:** with the deployment commented out, a merge does not deploy by itself until the owner activates it.
