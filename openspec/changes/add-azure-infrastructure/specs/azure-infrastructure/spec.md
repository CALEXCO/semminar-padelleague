# Spec Delta

## Purpose
Provides a low-cost, single-node Kubernetes cluster on Azure that can be created, stopped and destroyed with Terraform.

## ADDED Requirements

### Requirement: Create the cluster with Terraform
The system SHALL create a ready single-node Kubernetes cluster from Terraform, with an ingress controller and persistent storage, without manual steps on the VM.

#### Scenario: First creation
- **WHEN** an operator applies the infrastructure
- **THEN** within ten minutes the cluster has exactly one Ready node, the pinned k3s version, a default storage class and a running ingress controller

#### Scenario: Repeated plan
- **WHEN** an operator plans again without changing the configuration
- **THEN** the plan contains no changes

#### Scenario: Network policies
- **WHEN** a NetworkPolicy denies traffic to a pod
- **THEN** the cluster enforces it

### Requirement: Expose only web ports
The system MUST accept inbound internet connections only on ports 80 and 443.

#### Scenario: Web port
- **WHEN** a client on the internet requests port 80
- **THEN** the ingress controller responds

#### Scenario: Other ports
- **WHEN** a client on the internet connects to port 22, 6443, 10250 or 5432
- **THEN** the connection is refused or times out

### Requirement: Administer without open ports
An operator SHALL be able to run commands on the VM through Azure with their Azure account. Password login MUST be disabled.

#### Scenario: Remote command
- **WHEN** an authorized operator runs `kubectl get nodes` through Azure
- **THEN** the node list is returned while SSH stays closed

### Requirement: Limit cost
The system SHALL use the cheapest available size that meets the requirements, deallocate the VM automatically every day and alert the subscription owner before the budget is used up. It MUST NOT create a load balancer, NAT gateway, container registry, managed database or log workspace.

#### Scenario: Daily deallocation
- **WHEN** the configured time arrives and the VM is running
- **THEN** the VM is deallocated and no compute is billed

#### Scenario: Budget
- **WHEN** actual spend reaches 50% or 80% of the monthly budget, or forecast spend reaches 100%
- **THEN** the subscription owner is notified

#### Scenario: Region and size
- **WHEN** an operator sets another region or VM size
- **THEN** no code change is needed

### Requirement: Survive a stop
The cluster SHALL become ready again, at the same address and with its stored data, after the VM is deallocated and started.

#### Scenario: Start after deallocation
- **WHEN** the VM is deallocated and started
- **THEN** within ten minutes the node is Ready, the public address is unchanged and existing volumes keep their data

### Requirement: Destroy cleanly
The system SHALL be fully removable with Terraform.

#### Scenario: Destroy
- **WHEN** an operator destroys the main and then the bootstrap configuration
- **THEN** no resource created by them remains in the subscription
