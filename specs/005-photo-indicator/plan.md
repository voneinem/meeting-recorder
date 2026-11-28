# Implementation Plan: Photo Indicator in the Meeting List

**Branch**: `005-photo-indicator` (no git branch is created; work continues on `main`) | **Date**: 2026-11-28 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/005-photo-indicator/spec.md`

## Summary

Each entry of the meeting list shows a photo symbol and the photo count ("3 photos" / "3 Fotos") when the meeting has
photos, and nothing otherwise. The count rule (listed in `meeting.json` and present in `photos/`; fallback to
`photo-NNN.jpg` files when the metadata is unreadable) is a pure function in `:core`. The list loads in two steps so it
appears as fast as today: `MeetingRepository.list()` takes the count from the `meeting.json` it already reads, and a
second pass on the IO dispatcher lists `photos/` where needed and corrects the counts. The UI adds one plurals string
(EN, DE), one vector drawable and one small composable row. No format, permission or dependency change.

## Technical Context

**Language/Version**: Kotlin (JVM 21 toolchain), Android minSdk 30

**Primary Dependencies**: Jetpack Compose with Material 3 (existing BOM); no new dependency

**Storage**: Meeting folders through SAF (`SafMeetingStorage`), read only for this feature

**Testing**: JUnit on the JVM for `:core` (`PhotoCountTest`, `MeetingFolderLayoutTest`); existing app unit tests
(`HardcodedStringsTest`, `ThemeSourceRulesTest`, `ColorSchemeRolesTest`), lint; manual device scenarios in
[quickstart.md](quickstart.md)

**Target Platform**: Android 11+ (API 30+) phones

**Project Type**: Mobile app (Gradle modules `:core`, `:app`, `:whisper`)

**Performance Goals**: The list appears no more than 10% later than before with 100 meetings (SC-003); the verifying
pass adds at most one child query per meeting with photos, off the main thread

**Constraints**: Offline only; no state outside the meeting folder (FR-006); no write to the meeting folder; nothing
on the recording path; theme contract (palette only, no raw colors)

**Scale/Scope**: Up to a few hundred meetings, up to hundreds of photos per meeting; ~6 files touched, 2 new source
files, 1 new drawable

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| # | Principle | Status | Notes |
|---|---|---|---|
| I | Offline & Privacy First | PASS | No network, no telemetry; local folder reads only |
| II | F-Droid Compatibility | PASS | No new dependency; the symbol is a source vector drawable (Apache 2.0 Material glyph), not a binary |
| III | No Data Loss | PASS | Read-only feature; the recording path is not touched |
| IV | Open File Format | PASS | No format change; the count is derived from the folder each load, never stored elsewhere |
| V | Single Timeline | PASS | Not affected (no positions involved) |
| VI | Minimal Permissions | PASS | No new permission |
| VII | Testability | PASS | Counting rule is pure Kotlin in `:core` with JVM tests; the app layer only lists names |
| VIII | Incremental Delivery | PASS | Additive; one independently shippable story (P1) plus correctness hardening (P2) |
| IX | English Everywhere, Localized UI | PASS | Code and specs in English; new text as plurals in `values/` and `values-de/` |

Post-design re-check (after Phase 1): all nine still PASS. The two-step load (research R-2) keeps state in memory
only and does not write anything.

## Project Structure

### Documentation (this feature)

```text
specs/005-photo-indicator/
├── plan.md              # This file
├── research.md          # Phase 0: decisions R-1 to R-7
├── data-model.md        # Phase 1: MeetingEntry.photoCount, PhotoCount rules
├── quickstart.md        # Phase 1: automated checks and device scenarios P1 to P8
├── contracts/
│   └── photo-indicator-ui.md   # Phase 1: visibility, content, placement, accessibility
├── checklists/
│   └── requirements.md
└── tasks.md             # Phase 2 (/speckit-tasks, not created here)
```

### Source Code (repository root)

```text
core/src/main/kotlin/app/meetingrecorder/core/folder/
├── MeetingFolderLayout.kt        # + isPhotoFileName(name)
└── PhotoCount.kt                 # new: listed(listed), viewable(listed, existingFileNames), fromFiles(fileNames)
core/src/test/kotlin/app/meetingrecorder/core/folder/
├── MeetingFolderLayoutTest.kt    # + isPhotoFileName cases
└── PhotoCountTest.kt             # new

app/src/main/kotlin/app/meetingrecorder/storage/
└── MeetingRepository.kt          # MeetingEntry.photoCount; list() fills it from meeting.json;
                                  # new verifyPhotoCounts(entries) lists photos/ where needed
app/src/main/kotlin/app/meetingrecorder/ui/list/
├── MeetingListViewModel.kt       # refresh(): publish list, then verified counts (guarded by a load generation)
├── MeetingListScreen.kt          # MeetingRow shows PhotoIndicator below the duration
└── PhotoIndicator.kt             # new composable: Icon + pluralStringResource
app/src/main/res/
├── drawable/ic_photo.xml         # new monochrome vector glyph
├── values/strings.xml            # + plurals list_photo_count
└── values-de/strings.xml         # + plurals list_photo_count
```

**Structure Decision**: Existing module layout. The rule goes into `:core/folder` next to `MeetingFolderLayout`
(it interprets the folder format); the SAF glue stays in `storage/MeetingRepository.kt`, mirroring how
`MeetingEntryStatus` turns listed names into the transcription status; the composable sits with the list screen in
`ui/list/` (it is not a shared component, so it does not belong in `ui/components/`).

## Implementation Notes

- **Verification pass and concurrency**: `refresh()` can run again (resume, recovery runs, rename, delete) while a
  verification pass is still going. The view model keeps a load generation counter; verified counts are applied only
  if no newer load started, and they are merged by `folderName` into the current list, so a rename or delete in
  between is never undone.
- **Which entries are verified**: readable metadata with at least one listed photo, or unreadable metadata. The
  `photos/` child is found in the meeting folder's listing (one query) and then listed (one more query); meetings
  without listed photos and with readable metadata are skipped entirely.
- **Failures**: a missing or empty `photos/` yields 0 (data-model.md). `verifyPhotoCounts` catches per meeting; an
  exception for one meeting leaves its listed count and does not stop the others. A failing pass as a whole leaves the listed counts in place.
- **Accessibility**: the indicator lives inside the clickable `AppCard`, which merges its children; the icon has
  `contentDescription = null`.

## Complexity Tracking

No constitution violations; nothing to justify.
