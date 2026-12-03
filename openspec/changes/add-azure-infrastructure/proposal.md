# Proposal

## Why

The charts run only on a local kind cluster. The application must run on Azure Kubernetes Service (AKS), as cheap as possible, created with Terraform.

## What Changes

- Add `infra/bootstrap`, run once by a human: registers the Azure resource providers, and creates the application resource group, the remote state storage the managed identity that GitHub Actions will use through OIDC, and a budget alert.
- Add `infra/main`: an AKS cluster of two nodes (variable, at most three).
- Document planning, applying, destroying and cost in the README, and update `CLAUDE.md`.

The first version of this plan used k3s on one VM. It was applied, verified and destroyed; its code is replaced. The bootstrap stays and changes only its provider list.

Not included: publishing images, installing the ingress controller and the charts on Azure, workflows, HTTPS certificates. Those belong to the CI/CD change, except HTTPS, which is not planned.

Planning creates nothing in Azure. Applying needs separate, explicit approval.

## Capabilities

### New Capabilities
- `azure-infrastructure`: the AKS cluster, its exposure, cost controls and lifecycle.
- `infrastructure-delivery-access`: protected Terraform state and passwordless, restricted access for the delivery pipeline.

### Modified Capabilities

None. `kubernetes-deployment` says the application runs on a single-node cluster; its purpose text is corrected in the CI/CD change, when the charts are tested on AKS.

## Impact

- `infra/` is rewritten; README and `CLAUDE.md` change. Application code and charts do not change here.
- Volumes become Azure disks instead of local storage.
- Costs money while it exists, paid from the student credit (see `design.md`).
