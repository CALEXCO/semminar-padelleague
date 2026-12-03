# match-management Specification

## Purpose
Lets clients schedule padel matches between four league users and record their outcome.

## Requirements

### Requirement: Create a match
The system SHALL create a match through `POST /api/matches` from `scheduledAt`, `location`, `team1`, `team2`, `status` and an optional `score`, and assign its `id`. Each team is an array of user ids.

#### Scenario: Valid match
- **WHEN** a client posts a valid match
- **THEN** the system responds 201 with the created match and a `Location` header pointing to it

#### Scenario: Status omitted
- **WHEN** a client posts an otherwise valid match without a status or score
- **THEN** the system responds 201 and the status is `SCHEDULED`

### Requirement: Validate match details
The system SHALL accept a match on create and update only if `scheduledAt` is an ISO 8601 date and time with an offset or `Z`, and `location` is 1 to 100 characters after trimming. Past dates are allowed.

#### Scenario: Invalid date
- **WHEN** a client submits a match whose date is missing, malformed or has no offset
- **THEN** the system responds 400 and stores nothing

#### Scenario: Invalid location
- **WHEN** a client submits a match whose location is missing, blank or longer than 100 characters
- **THEN** the system responds 400 and stores nothing

#### Scenario: Equivalent instant
- **WHEN** a client submits a date with a non-UTC offset
- **THEN** the returned date represents the same instant

#### Scenario: Malformed body
- **WHEN** a client submits a missing body or invalid JSON
- **THEN** the system responds 400 and stores nothing

### Requirement: Validate match participants
The system SHALL accept a match only if each team has exactly two users and all four are different existing users.

#### Scenario: Wrong team size
- **WHEN** a client submits a match in which a team is missing or does not have exactly two users
- **THEN** the system responds 400 and stores nothing

#### Scenario: Repeated user
- **WHEN** a client submits a match in which a user appears more than once
- **THEN** the system responds 400 and stores nothing

#### Scenario: Unknown user
- **WHEN** a client submits a match that includes a user id that does not exist
- **THEN** the system responds 400 and stores nothing

### Requirement: Validate status and score
The system SHALL accept the statuses `SCHEDULED`, `COMPLETED` and `CANCELLED`. A score is optional text of 1 to 50 characters after trimming and SHALL be accepted only for a completed match.

#### Scenario: Completed with score
- **WHEN** a client submits a completed match with the score `6-4 6-3`
- **THEN** the system accepts it and returns the score

#### Scenario: Completed without score
- **WHEN** a client submits a completed match without a score
- **THEN** the system accepts it

#### Scenario: Score on an unfinished match
- **WHEN** a client submits a scheduled or cancelled match with a score
- **THEN** the system responds 400 and stores nothing

#### Scenario: Invalid status or score
- **WHEN** a client submits an unknown status, or a score that is blank or longer than 50 characters
- **THEN** the system responds 400 and stores nothing

### Requirement: List matches
The system SHALL return all matches, ordered by ascending id, through `GET /api/matches`.

#### Scenario: Matches exist
- **WHEN** a client lists matches
- **THEN** the system responds 200 with an array of matches ordered by id

#### Scenario: No matches
- **WHEN** a client lists matches and none exist
- **THEN** the system responds 200 with an empty array

### Requirement: Get a match
The system SHALL return one match through `GET /api/matches/{id}`, with the user ids of each team in their submitted order.

#### Scenario: Match exists
- **WHEN** a client requests an existing match
- **THEN** the system responds 200 with all its fields

#### Scenario: Match does not exist
- **WHEN** a client requests an id that does not exist or is not a number
- **THEN** the system responds 404

### Requirement: Update a match
The system SHALL replace all fields of an existing match except its id through `PUT /api/matches/{id}`. The status is required on update, and any status change is allowed.

#### Scenario: Valid update
- **WHEN** a client submits a valid match to an existing id
- **THEN** the system responds 200 with the updated match

#### Scenario: Status missing
- **WHEN** a client submits an update without a status
- **THEN** the system responds 400 and leaves the match unchanged

#### Scenario: Match does not exist
- **WHEN** a client submits a valid match to an id that does not exist
- **THEN** the system responds 404 and creates nothing

### Requirement: Delete a match
The system SHALL delete a match through `DELETE /api/matches/{id}` without deleting its users.

#### Scenario: Match exists
- **WHEN** a client deletes an existing match
- **THEN** the system responds 204, the match can no longer be retrieved and its users remain

#### Scenario: Match does not exist
- **WHEN** a client deletes an id that does not exist
- **THEN** the system responds 404

### Requirement: Report errors safely
The system SHALL return JSON error bodies with a readable message and MUST NOT expose stack traces, queries or credentials.

#### Scenario: Request rejected
- **WHEN** a request to the matches API with a JSON body fails validation or its match is not found
- **THEN** the body is JSON with a `message` and no internal details
