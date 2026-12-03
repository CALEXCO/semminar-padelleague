# web-interface Specification

## Purpose
Lets people manage the league's users and matches from a web browser without using the API directly.

## Requirements

### Requirement: List users
The interface SHALL list every user with name and level.

#### Scenario: Users exist
- **WHEN** a person opens the page and users exist
- **THEN** each user is shown with name and level

#### Scenario: No users
- **WHEN** a person opens the page and no users exist
- **THEN** the page says that there are no users yet

### Requirement: Create and edit users
The interface SHALL let a person create a user and edit an existing one. Editing SHALL start from the values currently stored.

#### Scenario: Create
- **WHEN** a person submits a valid new user
- **THEN** the user appears in the list without reloading the page

#### Scenario: Edit
- **WHEN** a person opens a user for editing, changes it and saves
- **THEN** the form starts with the currently stored values and the list shows the change

#### Scenario: Cancel
- **WHEN** a person cancels an edit
- **THEN** nothing is changed

#### Scenario: User was deleted elsewhere
- **WHEN** a person opens for editing a user that no longer exists
- **THEN** the page shows an error and the list no longer shows that user

### Requirement: Delete users
The interface SHALL let a person delete a user after confirming.

#### Scenario: Confirmed
- **WHEN** a person confirms deleting a user who is in no match
- **THEN** the user disappears from the list

#### Scenario: Not confirmed
- **WHEN** a person declines the confirmation
- **THEN** nothing is deleted

#### Scenario: User is in a match
- **WHEN** a person confirms deleting a user who is in a match
- **THEN** the page shows the API's conflict message and the user stays in the list

### Requirement: List matches
The interface SHALL list every match with its date and time in the browser's time zone, location, the names of both teams, status and score if any.

#### Scenario: Matches exist
- **WHEN** a person opens the page and matches exist
- **THEN** each match is shown with user names instead of ids

#### Scenario: No matches
- **WHEN** a person opens the page and no matches exist
- **THEN** the page says that there are no matches yet

#### Scenario: User renamed
- **WHEN** a person renames a user who is in a match
- **THEN** the match shows the new name without reloading the page

### Requirement: Create and edit matches
The interface SHALL let a person create a match and edit an existing one, choosing the four users from the existing users. Editing SHALL start from the values currently stored.

#### Scenario: Create
- **WHEN** a person submits a valid new match
- **THEN** the match appears in the list without reloading the page

#### Scenario: Edit without changes
- **WHEN** a person opens a match for editing and saves without changes
- **THEN** every stored value stays the same, including the exact date and time

#### Scenario: Edit
- **WHEN** a person changes any field of a match and saves
- **THEN** the list shows the change

#### Scenario: Fewer than four users
- **WHEN** fewer than four users exist
- **THEN** the page explains that a match needs four users and does not allow creating one

#### Scenario: Same user chosen twice
- **WHEN** a person submits a match in which a user appears more than once
- **THEN** the page shows an error and nothing is stored

### Requirement: Score only for completed matches
The interface SHALL allow a score only while the status is completed.

#### Scenario: Status is not completed
- **WHEN** the chosen status is scheduled or cancelled
- **THEN** the score cannot be entered and is not sent

#### Scenario: Completed match reopened
- **WHEN** a person changes a completed match with a score to scheduled and saves
- **THEN** the match is saved without a score

### Requirement: Delete matches
The interface SHALL let a person delete a match after confirming.

#### Scenario: Confirmed
- **WHEN** a person confirms deleting a match
- **THEN** the match disappears from the list and its users remain

#### Scenario: Not confirmed
- **WHEN** a person declines the confirmation
- **THEN** nothing is deleted

### Requirement: Show errors
The interface SHALL show a readable message when a request fails, and SHALL keep what the person typed.

#### Scenario: Rejected by the API
- **WHEN** the API rejects a submitted form
- **THEN** the page shows the API's message and details, and the form keeps its values

#### Scenario: API unavailable
- **WHEN** the API cannot be reached or returns something that is not JSON
- **THEN** the page shows a general error message and stays usable

### Requirement: Prevent duplicate submissions
The interface SHALL not send the same form again while its previous submission is in progress.

#### Scenario: Double click
- **WHEN** a person activates the save button twice quickly
- **THEN** only one record is created

### Requirement: Show stored text safely
The interface MUST show user-entered text as plain text.

#### Scenario: Markup in a name
- **WHEN** a user's name or a match's location contains HTML or a script
- **THEN** it is shown literally and nothing is executed

### Requirement: Accessible and responsive
The interface SHALL be usable with only a keyboard, label every control, announce messages to assistive technology, and fit a 360-pixel-wide screen without scrolling the page horizontally.

#### Scenario: Keyboard only
- **WHEN** a person uses only the keyboard
- **THEN** they can create, edit and delete users and matches

#### Scenario: Narrow screen
- **WHEN** the page is 360 pixels wide
- **THEN** the page does not scroll horizontally

### Requirement: Warn about public data
The interface SHALL always show a notice that the application has no login and must only hold fake data.

#### Scenario: Page opened
- **WHEN** a person opens the page
- **THEN** the notice is visible
