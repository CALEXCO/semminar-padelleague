# Spec Delta

## Purpose
Protects the Terraform state and gives the delivery pipeline the minimum Azure access it needs, without stored credentials.

## ADDED Requirements

### Requirement: Protect the state
Terraform state for the main configuration SHALL be stored remotely, encrypted, versioned and locked. It MUST NOT be readable anonymously or with account keys.

#### Scenario: Anonymous read
- **WHEN** an unauthenticated client requests the state
- **THEN** access is denied

#### Scenario: Concurrent changes
- **WHEN** two operations that write the state run at the same time
- **THEN** the second fails because the state is locked

### Requirement: Use federated identity
The pipeline SHALL authenticate to Azure with OIDC. No client secret MUST exist. The trust SHALL accept only this repository's `production` environment.

#### Scenario: Configured trust
- **WHEN** the identity's federated credentials are listed
- **THEN** there is exactly one, whose subject is this repository and the `production` environment

### Requirement: Grant minimum access
The pipeline identity SHALL be able to manage only the application resource group and to read and write only the state container.

#### Scenario: Role assignments
- **WHEN** the role assignments of the identity are listed
- **THEN** none has subscription scope and none allows granting roles

### Requirement: Keep identifiers out of the repository
The repository MUST NOT contain state, plans, variable files, backend settings, keys, email addresses, or subscription, tenant or client IDs.

#### Scenario: Files to publish
- **WHEN** the files to publish and the git history are scanned
- **THEN** none of those values is found, and only example files with placeholders exist
