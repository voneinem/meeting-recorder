# Feature Specification: Photo Indicator in the Meeting List

**Feature Branch**: `005-photo-indicator` (no git branch is created; work continues on `main` unless the owner decides otherwise)

**Created**: 2026-11-28

**Status**: Implemented

**Input**: User description: "Show an indication in the meetings overview if a recording has pictures or not."

## Overview

The meeting list (the "Meetings" overview) shows each meeting's title, start, duration and transcription status. It
does not show whether photos were taken during the meeting. To find the meeting with the whiteboard photos, the user
has to open meetings one by one. This feature adds a small indicator to each meeting in the list that tells, at a
glance, whether the meeting has photos and how many.

## Clarifications

### Session 2026-11-28

- Q: For each meeting in the list, how should the overview show whether it has photos? → A: A photo symbol plus the
  count ("3 photos") when the meeting has photos; nothing when it has none.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - See at a glance which meetings have photos (Priority: P1)

The user opens the meeting list and, for every meeting, can tell without opening it whether photos were taken during
that meeting. Meetings with photos show a photo indicator (a photo symbol plus the number of photos, for example
"3 photos"); meetings without photos show no photo indicator.

**Why this priority**: This is the whole feature. It saves the user from opening meetings one by one to find the one
with the slides or whiteboard pictures.

**Independent Test**: With three saved meetings (one with no photos, one with one photo, one with five photos), open
the meeting list and verify that the first shows no photo indicator, the second shows "1 photo" and the third shows
"5 photos", in English and in German.

**Acceptance Scenarios**:

1. **Given** a saved meeting with at least one photo, **When** the user opens the meeting list, **Then** that
   meeting's entry shows a photo indicator with the number of photos (for example "3 photos").
2. **Given** a saved meeting with no photos, **When** the user opens the meeting list, **Then** that meeting's entry
   shows no photo indicator, and the rest of the entry looks as before.
3. **Given** a meeting with exactly one photo, **When** the list is shown, **Then** the indicator uses the singular
   form ("1 photo"), and the correct plural forms are used for other counts in every supported UI language.
4. **Given** the device language is German, **When** the list is shown, **Then** the indicator text is German.
5. **Given** a screen reader is active, **When** the user moves to a meeting entry with photos, **Then** the number of
   photos is announced as text, not only as a symbol.

---

### User Story 2 - The indicator stays correct after changes (Priority: P2)

The indicator always reflects the meeting's current photos: after a recording with photos ends, after a recovered
meeting appears, or after the meeting folder was changed outside the app, the list shows the right state when it is
next displayed.

**Why this priority**: A stale or wrong indicator is worse than none, because the user would trust it. It builds on
User Story 1.

**Independent Test**: Record a meeting, take two photos, stop, and return to the list: the new meeting shows
"2 photos". Then force-stop the app during a recording in which one photo was taken, reopen the app, and verify the
recovered meeting shows "1 photo".

**Acceptance Scenarios**:

1. **Given** a recording with photos has just ended, **When** the user returns to the meeting list, **Then** the new
   meeting shows the indicator with the correct count.
2. **Given** a meeting was recovered after an interruption, **When** the list is shown, **Then** the indicator counts
   the photos that were saved before the interruption.
3. **Given** the meeting list is shown again after the app comes back to the foreground, **When** the folder's photos
   have changed in the meantime, **Then** the indicator shows the current count.

---

### Edge Cases

- **Unreadable meeting data**: when a meeting's metadata cannot be read (the entry already shows "Metadata
  unreadable"), the indicator is based on the photo files present in the meeting's `photos/` folder, so a meeting whose
  photos still exist is not shown as photo-less. If neither can be read, no indicator is shown.
- **Metadata and folder disagree**: a photo listed in the meeting data whose file is missing is not counted; the count
  matches what the user can actually view when opening the meeting.
- **Meeting currently recording**: the entry of the active recording may show the count as of the last list refresh;
  it is not required to update live while the recording runs.
- **Many photos**: counts of three digits and more are shown in full and do not break the entry's layout.
- **Late correction**: the count may be corrected once, a moment after the list appears, when the photo files on disk
  differ from the meeting data (for example a photo deleted outside the app); the list itself does not wait for this
  check.
- **Many meetings**: a storage folder with many meetings is not noticeably slower to list than before.
- **Narrow screens and large font sizes**: the indicator wraps or fits without truncating the title or other entry
  information.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Each entry in the meeting list MUST show a photo indicator when the meeting has one or more photos.
- **FR-002**: The photo indicator MUST consist of a photo symbol followed by the number of photos as text (for example
  "3 photos"), using the correct singular and plural forms of each supported UI language.
- **FR-003**: An entry of a meeting without photos MUST NOT show a photo indicator.
- **FR-004**: When the meeting data is readable, the number of photos MUST equal the number of photos the user can
  view when opening that meeting (photos listed in the meeting data whose files exist). Unreadable meeting data is the
  one exception and follows FR-005.
- **FR-005**: When the meeting data is unreadable, the indicator MUST be based on the photo files present in the
  meeting's photos folder; if that cannot be read either, no indicator is shown.
- **FR-006**: The indicator MUST be derived from the meeting folder each time the list is loaded or refreshed; it MUST
  NOT depend on any state stored outside the meeting folder, and listing MUST NOT write to the meeting folder.
- **FR-007**: The indicator text MUST be localized in English and German; no new UI text may be hard-coded.
- **FR-008**: The indicator MUST be perceivable without color (the count text carries the meaning; the symbol is
  decorative) and MUST be announced by screen readers as part of the entry, without announcing the symbol separately.
- **FR-009**: The indicator MUST follow the app's existing visual style (fixed palette, existing components) and MUST
  NOT displace or hide the entry's existing information or actions.
- **FR-010**: Adding the indicator MUST NOT require new permissions, network access or a change to the meeting
  folder format.

### Key Entities

- **Meeting entry**: one row of the meeting list. Gains one derived attribute: the number of viewable photos of the
  meeting (zero means no indicator).
- **Photo**: as defined in Phase 1, an image in the meeting's `photos/` folder with a position on the audio timeline.
  Unchanged by this feature.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In a list of at least 10 meetings, a user identifies every meeting that has photos without opening any
  meeting, with 100% accuracy.
- **SC-002**: For 100% of test meetings (no photos, one photo, many photos, recovered, unreadable metadata), the shown
  count equals the number of photos viewable in that meeting.
- **SC-003**: With 100 meetings in the storage folder, the list appears no more than 10% slower than without the
  indicator.
- **SC-004**: All indicator texts exist in English and German, and the existing checks for hard-coded UI strings and
  theme rules stay green.

## Assumptions

- "Has pictures or not" is served by showing a symbol and the count when photos exist and nothing when there are none
  (confirmed in Clarifications); an explicit "no photos" label on every photo-less meeting would add noise to the
  list.
- The indicator is informational only; tapping it does nothing beyond what tapping the entry already does (opening the
  meeting).
- No thumbnail preview of the photos is shown in the list; that would be a separate feature.
- No filter or sort by "has photos" is added; that is out of scope.
- The meeting folder format (`meeting.json` schema version 1) already records photos and needs no change.
- The feature is additive, Phase-independent and touches only the meeting list display and the information the list
  reads from each meeting folder.
