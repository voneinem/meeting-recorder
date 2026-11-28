# Data Model: Photo Indicator in the Meeting List

No file format changes. `meeting.json` stays at `schemaVersion` 1; the meeting folder is only read.

## Inputs (existing, unchanged)

| Source | Field | Use |
|---|---|---|
| `meeting.json` | `photos[].file` | The meeting's documented photos, paths like `photos/photo-001.jpg` |
| Meeting folder listing | `photos/` present | Whether a photo folder exists |
| `photos/` listing | child file names | Which photo files exist |

## MeetingEntry (app, one row of the list) — one new field

| Field | Type | Rule |
|---|---|---|
| `photoCount` | `Int`, ≥ 0, default 0 | Derived on every load (FR-006). 0 means no indicator (FR-003). Never stored. |

Lifecycle per list load:

1. **Listed** (`MeetingRepository.list()`): readable metadata → `PhotoCount.listed(meeting.photos)`; unreadable
   metadata → 0.
2. **Verified** (second pass, `MeetingRepository.verifyPhotoCounts`): for entries that need it (listed > 0, or
   unreadable metadata with a `photos/` folder), `photos/` is listed and the count is recomputed with `PhotoCount`.
   Other entries keep their value. A `photos/` folder that is missing or lists as empty yields 0, like the playback
   screen, which then shows no photos either. An exception while listing one meeting keeps that meeting's listed
   value. A meeting folder that disappeared between the two passes keeps its listed value (it vanishes from the list
   on the next load).

## PhotoCount (`:core`, `app.meetingrecorder.core.folder`) — pure rule

| Function | Input | Result |
|---|---|---|
| `listed(listed)` | `listed`: the `photos` of `meeting.json` | Number of distinct listed files whose path is `photos/<name>` with a non-empty `<name>` that contains no `/` (no file check) |
| `viewable(listed, existingFileNames)` | `listed`: the `photos` of `meeting.json`; `existingFileNames`: names in `photos/` | Number of distinct listed files whose path is `photos/<name>` with `<name>` in `existingFileNames` |
| `fromFiles(fileNames)` | names in `photos/` | Number of names for which `MeetingFolderLayout.isPhotoFileName` is true |

Validation rules:

- A listed path outside `photos/` (for example `../x.jpg` or `audio.wav`) is not counted.
- Duplicate listed paths count once.
- `photos/` missing → `existingFileNames` is empty → count 0.
- Fallback counts only names matching `photo-NNN.jpg` (three or more digits), case-sensitive like the writer.

## MeetingFolderLayout (`:core`) — one new function

| Function | Rule |
|---|---|
| `isPhotoFileName(name: String): Boolean` | True when `name` matches the existing `photoName` pattern `^photo-(\d{3,})\.jpg$`; `nextPhotoNumber` keeps using the same pattern. |
