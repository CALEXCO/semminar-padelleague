# Design

## Context

Read-only checks (December 2026):

- The subscription is Azure for Students with the spending limit on. A policy limits regions to five; Spain Central is one.
- In Spain Central, `Standard_B2ls_v2` and `Standard_B2als_v2` (2 vCPU, 4 GiB, x64) have only a **zone** restriction, so a deployment without a zone should work. `Standard_B2s` is blocked there. No size was found blocked in Denmark East, but it published no price.
- The vCPU quota could not be read, because the Compute provider is not registered. It must be checked before applying.
- The signed-in user is Owner. A policy requires multi-factor sign-in for writes and deletes by people.
- Both charts request 864 MiB of memory and use about 660 MB when idle.

List prices in Spain Central, USD, before tax:

| Item | Price | Always on (730 h) | 4 h a day (122 h) | Deallocated |
|---|---|---|---|---|
| `Standard_B2ls_v2` | 0.0456 / h | 33.29 | 5.56 | 0 |
| Disk S4, 32 GiB standard HDD | 1.54 / month | 1.54 | 1.54 | 1.54 |
| Static public IP | 0.005 / h | 3.65 | 3.65 | 3.65 |
| **Total per month** | | **38.48** | **10.75** | **5.19** |

State storage costs cents. Disk operations and egress over the free allowance are extra.

## Goals / Non-Goals

**Goals:** a reproducible cheap cluster, closed by default, ready for the CI/CD change.

**Non-Goals:** high availability, backups, HTTPS, AKS, workflows, deploying the application.

## Decisions

- **Two configurations.** Bootstrap holds what the pipeline cannot create for itself: provider registration, resource groups, state storage, identity and roles. Its own state stays local and ignored by git, which avoids a circular backend. If it is lost, resources can be imported or deleted by hand. The application resource group is here so that the identity gets Contributor on that group only, not on the subscription.
- **azurerm 5.x, pinned, with the lock file committed.** Main disables automatic provider registration, because the identity may not register providers. Attribute names are checked against the pinned version while implementing.
- **`Standard_B2ls_v2` in Spain Central, no zone.** Cheapest usable x64 size with 4 GiB there. Fallback by variable: `Standard_B2als_v2`, or Denmark East if its price is confirmed. A failed size or quota check stops the work; it does not silently choose a more expensive size.
- **32 GiB standard HDD.** Cheapest. Slow disk is the first suspect if etcd-like latency appears; k3s uses SQLite here. Alternative: E4 standard SSD, +0.86 a month, by variable.
- **Static Standard IP with a free Azure DNS label.** Standard SKU addresses must be static, and the address must survive deallocation.
- **k3s `v1.37.2+k3s1` from cloud-init**, downloaded by version and checked against the release SHA-256, with secrets encryption on, Traefik and local storage kept, kubeconfig mode 600. kind tested Kubernetes 1.34, so the charts are tested again in the CI/CD change, where the Helm version is also chosen. Alternative: the v1.35 channel, if the charts or Helm need it.
- **Firewall rules on the subnet:** allow 80 and 443 from the internet, keep the default deny. Administration uses `az vm run-command`.
- **SSH key only, port closed.** Azure requires a key or a password. The public key is a variable; generating the key in Terraform would put the private key in the state.
- **No identity on the VM**, so pods cannot get Azure tokens from the metadata service. No secret is passed to cloud-init.
- **Automatic daily shutdown** at 22:00 local time with the free schedule resource. Starting is manual, so forgetting to stop costs at most a day.
- **Budget of 15 USD a month on the resource group, notifying the Owner role** instead of an email address, so no address reaches the code or the state. A budget alerts with delay and does not stop spending; the subscription's spending limit does.
- **State:** LRS storage, Entra sign-in only, shared keys and anonymous access off, TLS 1.2, versioning and 7-day soft delete. Backend settings go in an ignored file; the repo has an example.
- **OIDC subject** `repo:<owner>/<repo>:environment:production`, with owner and repo as variables. GitHub may not offer required reviewers on a private repository in the free plan; the CI/CD change must confirm it or wait until the repo is public.

## Risks / Trade-offs

- [Running all the time empties 100 USD in about 2.5 months] → daily deallocation, budget, documented stop and destroy commands.
- [4 h a day costs about 10.75 USD a month] → destroy the main configuration when idle for weeks; that loses the data, which is fake.
- [Deallocated burstable VM may not start if the region has no capacity] → region and size variables; start it well before a presentation.
- [Changing cloud-init replaces the VM and loses its data] → every plan is reviewed for replacements.
- [HTTP is not encrypted and the app has no sign-in] → fake data only, stated in the README.
- [k3s API or kubelet reachable inside the virtual network] → the network has a single VM and no peering.
- [Contributor can run any command on the VM] → needed for delivery without open ports; limited to one environment of one repository.
