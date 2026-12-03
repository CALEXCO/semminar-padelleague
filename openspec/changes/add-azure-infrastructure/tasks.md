# Tasks

## 1. Bootstrap

- [ ] 1.1 Write `infra/bootstrap` (provider registration, resource groups, state storage, identity, federated credential, roles) with example variable files; `fmt -check`, `validate` and a secret scan pass
- [ ] 1.2 Show the bootstrap plan summary, without IDs, and get explicit approval; stop if it is not given
- [ ] 1.3 Apply bootstrap; verify anonymous and key access to the state are denied, there is one federated credential, and no role has subscription scope
- [ ] 1.4 Read vCPU quota and size availability in Spain Central; stop and report if two B-series v2 vCPUs are not available

## 2. Main infrastructure

- [ ] 2.1 Write network, firewall rules, public IP, VM, cloud-init, shutdown schedule and budget in `infra/main`; `fmt -check` and `validate` pass
- [ ] 2.2 Test the cloud-init install script locally: correct checksum installs, wrong checksum stops
- [ ] 2.3 Show the main plan summary with its monthly cost and get explicit approval; stop if it is not given
- [ ] 2.4 Apply main with remote state; verify a second plan is empty and a concurrent operation is refused by the lock

## 3. Verification on Azure

- [ ] 3.1 Verify through `az vm run-command`: one Ready node, pinned version, storage class, ingress controller and an enforced NetworkPolicy
- [ ] 3.2 Verify from the internet that 80 responds and 22, 6443, 10250 and 5432 do not
- [ ] 3.3 Deallocate and start; verify the same address, a Ready node and data kept in a test volume
- [ ] 3.4 Verify the shutdown schedule and that it deallocated the VM at the set time, and the budget's thresholds and recipients
- [ ] 3.5 Destroy and recreate main with approval, and verify nothing is left after destroying; leave the VM deallocated or destroyed as the user chooses. Destroying bootstrap is verified at the end of the seminar, so ask the user whether to test it now

## 4. Documentation and checks

- [ ] 4.1 Document apply, start, stop, destroy, cost and the data-loss trade-off in the README, with every command run as written
- [ ] 4.2 Update the status, layout, decisions and commands in `CLAUDE.md`
- [ ] 4.3 Run gitleaks over the files and history, and search for IDs, email addresses, personal IPs and local paths
