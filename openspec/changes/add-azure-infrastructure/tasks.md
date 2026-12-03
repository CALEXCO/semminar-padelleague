# Tasks

## 1. Bootstrap

- [x] 1.1 Write `infra/bootstrap` with example variable files; `fmt -check`, `validate` and a secret scan pass
- [x] 1.2 Show the bootstrap plan summary and get explicit approval
- [x] 1.3 Apply bootstrap; verify anonymous and key access to the state are denied, there is one federated credential, and no role has subscription scope
- [x] 1.4 Read vCPU quota and size availability in Spain Central
- [x] 1.5 Replace the DevTestLab registration with ContainerService and add the subscription budget; show the plan, get approval, apply, and verify the budget thresholds and recipients

## 2. Main infrastructure

- [x] 2.1 Replace the k3s code in `infra/main` with the AKS cluster; `fmt -check` and `validate` pass, and planning with four nodes fails
- [x] 2.2 Show the main plan summary with its cost and get explicit approval; stop if it is not given
- [x] 2.3 Apply main with remote state; stop and ask if Azure rejects the node size. Verify a second plan is empty and a concurrent operation is refused by the lock

## 3. Verification on Azure

- [x] 3.1 Verify with `az aks command invoke`: Ready nodes, pinned version, default storage class, an enforced NetworkPolicy and a volume that keeps its data
- [x] 3.2 Verify from the internet that the API server is not reachable and the nodes have no public address
- [x] 3.3 Destroy main with approval; verify nothing remains, including the node resource group; apply again with approval and verify the nodes; destroy at the end
- [ ] 3.4 Compare actual cost with the estimate when Azure publishes it, including whether the free tier item was charged

## 4. Documentation and checks

- [ ] 4.1 Document apply, access, destroy, cost and the data-loss trade-off in the README, with every command run as written
- [ ] 4.2 Update the status, layout, decisions and commands in `CLAUDE.md`
- [ ] 4.3 Run gitleaks over the files and history, and search for IDs, email addresses, personal IPs and local paths
