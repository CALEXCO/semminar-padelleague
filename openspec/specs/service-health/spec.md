# service-health Specification

## Purpose
Lets the platform running the service detect whether it is alive and ready to receive traffic.

## Requirements

### Requirement: Report liveness
The system SHALL report through `GET /q/health/live` that the process is running, independently of the database.

#### Scenario: Database unavailable
- **WHEN** the process is running and the database is unreachable
- **THEN** the liveness check responds 200

### Requirement: Report readiness
The system SHALL report through `GET /q/health/ready` whether it can reach its database.

#### Scenario: Database available
- **WHEN** the database is reachable
- **THEN** the readiness check responds 200

#### Scenario: Database unavailable
- **WHEN** the database becomes unreachable while the process is running
- **THEN** the readiness check responds 503

### Requirement: Keep data across restarts
The system SHALL keep stored users and matches when the service or its database restarts.

#### Scenario: Service and database restart
- **WHEN** a user is created and both the service and the database are restarted
- **THEN** the user can still be retrieved
