# Proposal

## Why

The charts run only on a local kind cluster. The assignment requires a single-node Kubernetes cluster on Azure, as cheap as possible, created with Terraform.

## What Changes

- Add `infra/bootstrap`, run once by a human: registers the Azure resource providers, and creates the application resource group, the remote state storage and the managed identity that GitHub Actions will use through OIDC.
- Add `infra/main`: network, firewall rules, static public IP, one VM with k3s installed by cloud-init, a daily automatic deallocation and a budget alert.
- Document planning, applying, starting, stopping, destroying and cost in the README, and update `CLAUDE.md`.

Not included: publishing images, deploying the charts to Azure, workflows, HTTPS certificates. Those belong to the CI/CD change, except HTTPS, which is not planned.

Planning creates nothing in Azure. Applying each Terraform configuration needs separate, explicit approval.

## Capabilities

### New Capabilities
- `azure-infrastructure`: the single-node cluster on Azure, its exposure, cost controls and lifecycle.
- `infrastructure-delivery-access`: protected Terraform state and passwordless, restricted access for the delivery pipeline.

### Modified Capabilities

None.

## Impact

- New directory `infra/`; README and `CLAUDE.md` change. Application code and charts do not change.
- New dependencies: Terraform and the azurerm provider.
- Costs money once applied, paid from the student credit (see `design.md`).
- The resource group moves from `infra/main` to `infra/bootstrap` compared with the planned layout, so that the pipeline identity needs no subscription-wide role.
