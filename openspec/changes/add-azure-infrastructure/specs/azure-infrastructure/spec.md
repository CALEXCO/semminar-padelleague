# Spec Delta

## Purpose
Provides a low-cost AKS cluster that can be created before use and destroyed afterwards with Terraform.

## ADDED Requirements

### Requirement: Create the cluster with Terraform
The system SHALL create a ready AKS cluster of one to three nodes from Terraform, with persistent storage and without manual steps.

#### Scenario: First creation
- **WHEN** an operator applies the infrastructure
- **THEN** within twenty minutes the configured number of nodes is Ready, at the pinned Kubernetes minor version, and a default storage class exists

#### Scenario: Repeated plan
- **WHEN** an operator plans again without changing the configuration
- **THEN** the plan contains no changes

#### Scenario: Network policies
- **WHEN** a NetworkPolicy denies traffic to a pod
- **THEN** the cluster enforces it

#### Scenario: Persistent storage
- **WHEN** a pod with a volume is deleted and recreated
- **THEN** the volume keeps its data

### Requirement: Keep the cluster closed
The Kubernetes API SHALL have no public address, the nodes MUST NOT have public addresses, and SSH MUST NOT be reachable from the internet or accept a key held by the project.

#### Scenario: API from the internet
- **WHEN** a client on the internet resolves or connects to the API server
- **THEN** it cannot reach it

### Requirement: Administer without open ports
An authorized operator SHALL be able to run `kubectl` and `helm` commands through Azure with their Azure account.

#### Scenario: Remote command
- **WHEN** an authorized operator runs `kubectl get nodes` through Azure
- **THEN** the node list is returned

### Requirement: Limit cost
The system SHALL use the free control plane tier and at most three nodes, and alert the subscription owner before the budget is used up. It MUST NOT create a NAT gateway, container registry, managed database or log workspace.

#### Scenario: Budget
- **WHEN** actual spend reaches 50% or 80% of the monthly budget, or forecast spend reaches 100%
- **THEN** the subscription owner is notified

#### Scenario: Region, size and nodes
- **WHEN** an operator sets another region, node size or number of nodes up to three
- **THEN** no code change is needed

#### Scenario: Too many nodes
- **WHEN** an operator sets more than three nodes
- **THEN** planning fails with a clear message

### Requirement: Destroy cleanly
The system SHALL be fully removable with Terraform, including what AKS creates by itself.

#### Scenario: Destroy between uses
- **WHEN** an operator destroys the main configuration
- **THEN** no cluster, node, disk, load balancer or address remains, and applying again creates a working cluster

#### Scenario: Destroy everything
- **WHEN** an operator destroys the main and then the bootstrap configuration
- **THEN** no resource created by them remains in the subscription
