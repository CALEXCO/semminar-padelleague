# Spec Delta

## Purpose
Publishes versioned artifacts on every merge and gives controlled, passwordless access to Azure.

## ADDED Requirements

### Requirement: Publish artifacts
On a push to `main` whose checks pass, the system SHALL publish both images tagged with the full commit SHA and both charts, without using `latest`.

#### Scenario: Merge
- **WHEN** a change is merged to `main`
- **THEN** images with that commit's SHA and charts can be downloaded without signing in

#### Scenario: Failed checks
- **WHEN** the checks of the commit fail
- **THEN** nothing is published

### Requirement: Keep deployment inactive
The deployment job SHALL be present in the workflow but commented out, with instructions to activate it. A merge MUST NOT create or change Azure resources.

#### Scenario: Merge without activation
- **WHEN** a change is merged to `main`
- **THEN** no job signs in to Azure

### Requirement: Deploy when activated
When the owner activates the job, a merge SHALL deploy both charts to the existing cluster with Helm, roll back if they do not become ready, and smoke test the page and the API. If the cluster does not exist, the job SHALL fail with a clear message and change nothing.

#### Scenario: Activated with a cluster
- **WHEN** the job is active, the cluster exists and a change is merged
- **THEN** the pods run the images of that commit and the smoke test passes

#### Scenario: Activated without a cluster
- **WHEN** the job is active and the cluster does not exist
- **THEN** the job fails with a message saying so and no Azure resource changes

### Requirement: Manage infrastructure manually
Terraform plan, apply and destroy SHALL run only when the owner starts them. Apply and destroy SHALL need approval in the `production` environment and only run from `main`.

#### Scenario: Waiting for approval
- **WHEN** apply or destroy is started
- **THEN** nothing changes in Azure until the owner approves

### Requirement: Authenticate without passwords
Access to Azure SHALL use OIDC, with the identifiers stored as secrets of the `production` environment. No Azure password or kubeconfig MUST be stored in GitHub.

#### Scenario: Sign-in
- **WHEN** a job of the `production` environment signs in to Azure
- **THEN** it succeeds without a stored password

#### Scenario: Other contexts
- **WHEN** a workflow outside that environment asks for an Azure token
- **THEN** Azure rejects it

### Requirement: Protect public logs
Workflow logs and artifacts MUST NOT contain secrets, Azure identifiers or Terraform plans with sensitive values.

#### Scenario: Log review
- **WHEN** the logs of each workflow are searched for the identifiers
- **THEN** none is found
