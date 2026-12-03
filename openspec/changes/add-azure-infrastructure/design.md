# Design

## Context

Read-only checks (December 2026):

- The subscription is Azure for Students with the spending limit on. A policy limits regions to five; Spain Central is one. AKS is available there, up to Kubernetes 1.37.
- vCPU quota in Spain Central: 6 in total and 4 for the `DSv4` family. Student quotas cannot be raised. Most newer families have a quota of 0.
- Microsoft documents that system node pools need at least two nodes and do not support B-series. One page asks for 4 vCPU per node, another for 2 vCPU and 4 GB. Two nodes of 4 vCPU (8) do not fit the quota, so whether Azure accepts 2 vCPU nodes is unknown until it is tried.
- `Standard_D2s_v4` (2 vCPU, 8 GiB, x64) is unrestricted in Spain Central. Two nodes use the whole family quota.
- The signed-in user is Owner. A policy requires multi-factor sign-in for writes and deletes by people.

Estimate with list prices in Spain Central, USD, before tax:

| Item | Per hour | 4 h | Always on (730 h) |
|---|---|---|---|
| 2 x `Standard_D2s_v4` (0.107) | 0.214 | 0.86 | 156.22 |
| 2 node disks of 32 GiB, premium SSD (5.81 a month each) | 0.016 | 0.06 | 11.61 |
| Standard load balancer | 0.025 | 0.10 | 18.25 |
| Public IP | 0.005 | 0.02 | 3.65 |
| Private endpoint of the API, assumed price | 0.010 | 0.04 | 7.30 |
| **Total** | **0.270** | **1.08** | **197.03** |

Application volumes and egress are extra. The price list also has an AKS item called `FreeTierInfrastructureCost` (0.05 an hour); the documentation says the free tier does not charge for management, but the first invoice must confirm it. 100 USD last about 370 hours, or 92 sessions of 4 hours.

## Goals / Non-Goals

**Goals:** a reproducible AKS cluster, closed by default, cheap because it exists only while it is used.

**Non-Goals:** high availability guarantees, backups, HTTPS, workflows, deploying the application, keeping data between sessions.

## Decisions

- **Two configurations.** Bootstrap holds what the pipeline cannot create for itself. Its state stays local and ignored by git. Its resource group for the application lets the identity get Contributor on that group only. The bootstrap is already applied; it only replaces the `Microsoft.DevTestLab` registration with `Microsoft.ContainerService`.
- **azurerm 5.x, pinned, with the lock file committed.** Main disables automatic provider registration.
- **Two `Standard_D2s_v4` nodes in Spain Central, no zones, free tier.** Two nodes meet the documented minimum count. If Azure rejects the size, stop and ask: the fallback is one `Standard_D4s_v4`. Alternatives: B-series (documented as unsupported), AKS Automatic (0.16 an hour for the control plane alone).
- **Automatic upgrades off.** The provider cannot set a maximum of unavailable nodes, so an upgrade needs a third node, which exceeds the family quota. The cluster is short-lived and is recreated at the pinned minor version instead of being upgraded.
- **32 GiB managed OS disk**, the smallest practical.
- **AKS-managed network, Azure CNI Overlay with Cilium.** Own networks would need role assignments that the pipeline may not make. Cilium enforces the charts' NetworkPolicies without extra cost.
- **Private API and `az aks command invoke`** for kubectl and helm, for people and for the pipeline. No kubeconfig leaves Azure. Alternative: public API limited to addresses, but hosted runners change address. Private DNS is created by AKS.
- **Load balancer as outbound type**, the AKS default. Traefik will use the same one for 80 and 443 in the CI/CD change; until then nothing is exposed.
- **System-assigned identity** for the cluster, OIDC and workload identity off, no secrets in Terraform.
- **Destroy after use** instead of stopping: a stopped cluster would probably keep charging for the load balancer, address and disks. Data is lost, and it is fake.
- **Budget of 15 a month (billing currency) on the subscription, in bootstrap, notifying the Owner role**, so no address reaches the code. A budget on the resource group would miss the node resource group (`MC_...`). It does not stop spending.
- **State:** LRS storage, Entra sign-in only, shared keys and anonymous access off, TLS 1.2, versioning and 7-day soft delete. Backend settings go in an ignored file.
- **OIDC subject is one variable, matched exactly**, with the repository ids that GitHub reports for this repository.

## Risks / Trade-offs

- [Azure may refuse 2 vCPU system nodes] → stop and ask; nothing else is created silently.
- [Forgetting to destroy costs about 6.50 a day] → budget alert, README warning, manual destroy workflow in the CI/CD change.
- [Two nodes are the whole family quota] → no surge upgrades and no third node of that size.
- [Budget at subscription scope needs subscription rights] → it moves to bootstrap, run by the Owner.
- [Local storage becomes Azure disks; each volume is a separate billed disk] → small volumes, deleted with the cluster.
- [A volume attaches to one node] → single-replica StatefulSets already cope; a pod may wait while the disk moves.
- [The charts were tested on kind 1.34 with one node] → tested again in the CI/CD change.
- [HTTP is not encrypted and the app has no sign-in] → fake data only.
