# Research: Photo Indicator in the Meeting List

All Technical Context items were known from the code base; no NEEDS CLARIFICATION remained. The decisions below
settle the design questions the spec leaves to planning.

## R-1: Where the photo count comes from

- **Decision**: For a meeting with readable metadata, the count is the number of distinct `photos[].file` entries of
  `meeting.json` whose file exists in the meeting's `photos/` folder. For a meeting with unreadable metadata, it is the
  number of files in `photos/` whose name follows the photo naming rule (`photo-NNN.jpg`). If `photos/` is missing or
  cannot be listed, the count is 0 (no indicator).
- **Rationale**: This is exactly the set the playback screen shows (`PlaybackViewModel` filters
  `meeting.photos` by `photoUris`), so FR-004 holds by construction. The naming rule for the fallback already exists in
  `MeetingFolderLayout` (`photoName`), so stray files (a `.nomedia`, a copied PDF) are not counted (FR-005).
- **Alternatives considered**: Counting only the `meeting.json` list (no existence check): cheaper, but a photo deleted
  outside the app would still be counted, breaking FR-004. Counting only the files: ignores the metadata, which is the
  documented list of the meeting's photos, and would count a photo whose `meeting.json` entry was never written.

## R-2: Cost of the existence check (SC-003)

- **Decision**: Two-step loading. `MeetingRepository.list()` stays as cheap as today and fills `photoCount` from the
  `meeting.json` that it already reads (no extra I/O). The view model then runs a second, verifying pass on the IO
  dispatcher that lists `photos/` only for meetings that need it (listed photos > 0, or metadata unreadable and a
  `photos/` folder present) and publishes the corrected counts. Meetings without listed photos cost nothing extra.
- **Rationale**: `list()` currently does one SAF child query and one `meeting.json` read per meeting. An extra child
  query for every meeting with photos could add tens of percent to the time until the list appears, which SC-003
  forbids. With two steps the list appears as fast as before, the indicator is right immediately in the normal case
  (metadata and files agree), and the rare mismatch is corrected a moment later.
- **Alternatives considered**: Verifying inside `list()`: simplest, but its cost grows with the number of meetings
  with photos and is not bounded by SC-003. Caching counts in a file or preferences: breaks FR-006 and Principle IV
  (state outside the meeting folder). Parallelising `list()`: changes the existing listing for every caller and does
  not remove the extra I/O.

## R-3: Where the counting rule lives

- **Decision**: A small pure-Kotlin object `PhotoCount` in `:core` (`core/folder/`) with two functions: one for
  readable metadata (listed photos and the existing file names) and one for the fallback (file names only).
  `MeetingFolderLayout` exposes `isPhotoFileName(name)` so the naming rule stays in one place.
- **Rationale**: The rule interprets the meeting folder format, so Principle VII and CLAUDE.md place it in `:core`
  with JVM unit tests. The Android side only lists files and passes names in, like `MeetingEntryStatus` does for the
  transcription status.
- **Alternatives considered**: Logic inside `MeetingRepository`: not unit-testable on the JVM (SAF-bound).

## R-4: The photo symbol

- **Decision**: A new monochrome vector drawable `app/src/main/res/drawable/ic_photo.xml` (the Material "photo camera"
  glyph, Apache 2.0, like the existing `ic_notification.xml`), drawn with Material 3 `Icon(painterResource(...),
  contentDescription = null)` in the current content color. No icon library is added.
- **Rationale**: The project has no `material-icons` dependency; adding one would mean a new dependency, a
  verification-metadata update and a larger APK for one glyph (Principle II asks to keep dependencies minimal). A vector
  drawable is source XML, not a binary. The symbol is decorative (FR-008): the text carries the meaning and screen
  readers skip the icon. Tinting with the content color keeps it inside the palette (theme contract) in light and dark.
- **Alternatives considered**: `androidx.compose.material:material-icons-core`: FOSS and fine for F-Droid, but an extra
  dependency for one icon. An emoji in the string: renders differently per device and font, and would be read aloud.

## R-5: Text and plural forms

- **Decision**: One plurals resource `list_photo_count` in `values/strings.xml` ("%1$d photo" / "%1$d photos") and
  `values-de/strings.xml` ("%1$d Foto" / "%1$d Fotos"), shown with `pluralStringResource`.
- **Rationale**: The project already uses `<plurals>` (`limit_approaching`); Android picks the right form per locale
  (FR-002, FR-007). The hard-coded string test and lint keep working unchanged.

## R-6: Placement and style in the entry

- **Decision**: A small row (symbol + text, `bodyMedium`, the entry's normal text color) directly below the duration
  line and above the transcription status chip, shown only when the count is > 0. It is not a chip and not clickable.
- **Rationale**: It is information about the content of the meeting like the duration, not a status; using a status
  color or a chip would compete with the transcription status. Status colors stay reserved for status (theme
  contract). Being inside the clickable `AppCard`, it is merged into the entry's accessibility node (FR-008), and it
  wraps with large fonts like the existing text lines.

## R-7: Live update during an active recording

- **Decision**: No live update. The entry of the active recording shows the count from the last list load; the list
  reloads on resume (as today), which covers returning from the recording screen.
- **Rationale**: Matches the spec's edge case and avoids any coupling to the recording process (nothing may touch the
  recording path).
