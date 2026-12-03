# Spec Delta

## Purpose
Checks every change automatically, without access to the cloud or to secrets.

## ADDED Requirements

### Requirement: Check changes
For every pull request and push to `main`, the system SHALL run the backend and frontend tests, build both images, lint and render both charts, check Terraform formatting and validity, and scan the full history for secrets.

#### Scenario: Correct change
- **WHEN** a pull request with a correct change is opened
- **THEN** all checks pass

#### Scenario: Failing test
- **WHEN** a pull request makes a test fail
- **THEN** the checks fail and say which one

#### Scenario: Committed secret
- **WHEN** a commit contains a recognizable secret
- **THEN** the checks fail without printing it

### Requirement: Isolate untrusted changes
Checks MUST NOT receive cloud credentials or secrets, and SHALL have read-only permissions. Workflows MUST NOT use `pull_request_target`.

#### Scenario: Pull request from a fork
- **WHEN** a fork opens a pull request
- **THEN** its checks run with a read-only token and no secrets

### Requirement: Pin dependencies of workflows
Every third-party action SHALL be pinned to a full commit SHA.

#### Scenario: Action references
- **WHEN** the workflow files are listed
- **THEN** every `uses:` of another repository ends in a 40-character SHA
