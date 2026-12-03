# user-management Specification

## Purpose
Lets clients manage the members of the padel league, who can then be assigned to matches.

## Requirements

### Requirement: Create a user
The system SHALL create a user through `POST /api/users` from a `name` and a `level`, assign its `id`, and ignore any `id` supplied by the client.

#### Scenario: Valid user
- **WHEN** a client posts a valid name and level
- **THEN** the system responds 201 with the created user and a `Location` header pointing to it

#### Scenario: Client supplies an id
- **WHEN** a client posts a valid user that includes an `id`
- **THEN** the system responds 201 with an id assigned by the system

### Requirement: Validate users
The system SHALL accept a user on create and update only if `name` is 1 to 100 characters after trimming and `level` is `BEGINNER`, `INTERMEDIATE` or `ADVANCED`. The stored name SHALL be trimmed.

#### Scenario: Blank or missing name
- **WHEN** a client submits a user whose name is missing or only whitespace
- **THEN** the system responds 400 and stores nothing

#### Scenario: Name too long
- **WHEN** a client submits a user whose trimmed name has 101 characters
- **THEN** the system responds 400 and stores nothing

#### Scenario: Missing or unknown level
- **WHEN** a client submits a user whose level is missing or not an allowed value
- **THEN** the system responds 400 and stores nothing

#### Scenario: Malformed body
- **WHEN** a client submits a missing body or invalid JSON
- **THEN** the system responds 400 and stores nothing

### Requirement: List users
The system SHALL return all users, ordered by ascending id, through `GET /api/users`.

#### Scenario: Users exist
- **WHEN** a client lists users
- **THEN** the system responds 200 with an array of users ordered by id

#### Scenario: No users
- **WHEN** a client lists users and none exist
- **THEN** the system responds 200 with an empty array

### Requirement: Get a user
The system SHALL return one user through `GET /api/users/{id}`.

#### Scenario: User exists
- **WHEN** a client requests an existing user
- **THEN** the system responds 200 with its id, name and level

#### Scenario: User does not exist
- **WHEN** a client requests an id that does not exist or is not a number
- **THEN** the system responds 404

### Requirement: Update a user
The system SHALL replace the name and level of an existing user through `PUT /api/users/{id}`.

#### Scenario: Valid update
- **WHEN** a client submits a valid user to an existing id
- **THEN** the system responds 200 with the updated user

#### Scenario: User does not exist
- **WHEN** a client submits a valid user to an id that does not exist
- **THEN** the system responds 404 and creates nothing

### Requirement: Delete a user
The system SHALL delete a user who is in no match through `DELETE /api/users/{id}`.

#### Scenario: User without matches
- **WHEN** a client deletes a user who is in no match
- **THEN** the system responds 204 and the user can no longer be retrieved

#### Scenario: User does not exist
- **WHEN** a client deletes an id that does not exist
- **THEN** the system responds 404

### Requirement: Protect users who are in matches
The system SHALL refuse to delete a user who is in any match, whatever the status of that match.

#### Scenario: User is in a match
- **WHEN** a client deletes a user who is in a match
- **THEN** the system responds 409 and keeps the user and the match

#### Scenario: Match removed first
- **WHEN** a client deletes a user's only match and then deletes the user
- **THEN** the system responds 204 to both requests

### Requirement: Report errors safely
The system SHALL return JSON error bodies with a readable message and MUST NOT expose stack traces, queries or credentials.

#### Scenario: Request rejected
- **WHEN** a request to the users API with a JSON body fails validation, or its user is not found or is in a match
- **THEN** the body is JSON with a `message` and no internal details
