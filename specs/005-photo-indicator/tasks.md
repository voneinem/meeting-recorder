---

description: "Task list for the Photo Indicator in the Meeting List"
---

# Tasks: Photo Indicator in the Meeting List

**Input**: Design documents from `/specs/005-photo-indicator/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/photo-indicator-ui.md, quickstart.md

**Tests**: Constitution Principle VII requires the counting rule (it interprets the meeting folder) to be pure Kotlin
in `:core` with JVM unit tests, so `PhotoCountTest` and the `MeetingFolderLayoutTest` additions are written first.
The two-step load gets one instrumented test against the debug `TestDocumentsProvider`. Everything visual is verified
by the device scenarios P1 to P8 of quickstart.md.

**Organization**: Tasks are grouped by user story (US1, US2 as numbered in spec.md). Phase 2 builds the shared rule and
the new `MeetingEntry` field. US1 shows the indicator from the count in `meeting.json` (already read by the list, so
no extra I/O); it is shippable alone and correct for every meeting the app recorded. US2 adds the verifying pass that
checks the files and the fallback for unreadable metadata, so the count stays right after outside changes.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: US1 or US2, as numbered in spec.md
- `PKG` means `app/meetingrecorder`, so `app/src/main/kotlin/PKG/ui/list/` is
  `app/src/main/kotlin/app/meetingrecorder/ui/list/`. `RES` means `app/src/main/res/`.
- **(device)** marks a task that needs the real phone and **(user)** one that needs the project owner. Do not tick a
  device task before its scenario passed on the phone; write the result and any skipped step next to the task.
- **Rules for every task**: no hex value or `Color(...)` outside `ui/theme/Palette.kt`; no raw `Card`/`Button`; no
  new dependency, permission or network use; every new UI string in `values/strings.xml` **and**
  `values-de/strings.xml` in the same change; English in code and comments; nothing on the recording path; no write
  to a meeting folder.
- Use `export JAVA_HOME=~/Android/jdk-21 ANDROID_HOME=~/Android/Sdk` for every Gradle call. Commit only when the
  project owner asks.

---

## Phase 1: Setup

**Purpose**: A known-good baseline.

- [X] T001 Run the gate on the untouched tree and note the result next to this task: `./gradlew :core:test :app:check :app:assembleDebug`, then `./gradlew :app:verifyNoForbiddenDependencies :app:verifyManifestPermissions :app:verifyNoPrebuiltBinaries :app:verifyWhisperPin :app:verifyReleaseMetadata`. All must be green before any change; if one is red, stop and report it. *(Done 2026-11-28: `:core:test :app:check :app:assembleDebug` and the five verify tasks were green on the untouched tree.)*

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: The counting rule in `:core` (data-model.md, research R-1, R-3) and the new list field. Both stories
build on it.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete.

- [X] T002 [P] Add tests for the new `isPhotoFileName(name)` to `core/src/test/kotlin/app/meetingrecorder/core/folder/MeetingFolderLayoutTest.kt`: true for `photo-001.jpg`, `photo-1234.jpg`; false for `photo-01.jpg`, `photo-001.JPG`, `photo-001.jpg.part`, `.nomedia`, `photos/photo-001.jpg`, `notes.pdf`, `""`. The tests must fail (not compile) before T004. *(Done 2026-11-28: failed to compile before T004.)*
- [X] T003 [P] Create `core/src/test/kotlin/app/meetingrecorder/core/folder/PhotoCountTest.kt` (kotlin.test, like `MeetingFolderLayoutTest`) covering every rule of data-model.md, using `app.meetingrecorder.core.model.Photo(file, atFrame, atMs)`: `listed` counts distinct `photos/<name>` paths, ignores duplicates, ignores "a listed path outside `photos/` (for example `../x.jpg` or `audio.wav`)", `photos/` alone, `photos/sub/x.jpg` and `photos/../x.jpg`, and returns 0 for an empty list; `viewable` counts only listed files whose `<name>` is in `existingFileNames` ("`photos/` missing → `existingFileNames` is empty → count 0"), counts duplicates once and ignores existing files that are not listed; `fromFiles` "counts only names matching `photo-NNN.jpg` (three or more digits), case-sensitive like the writer" and ignores `.nomedia`, `x.pdf`, `photo-001.jpg.part`. The tests must fail before T005. *(Done 2026-11-28: 8 tests; failed to compile before T005.)*
- [X] T004 Add `public fun isPhotoFileName(name: String): Boolean = photoName.matches(name)` to `core/src/main/kotlin/app/meetingrecorder/core/folder/MeetingFolderLayout.kt`, reusing the existing private `photoName` regex `^photo-(\d{3,})\.jpg$` (so `nextPhotoNumber` and the new function share one rule), with a KDoc line. Makes T002 pass.
- [X] T005 Create `core/src/main/kotlin/app/meetingrecorder/core/folder/PhotoCount.kt`: `public object PhotoCount` with `listed(listed: List<Photo>): Int`, `viewable(listed: List<Photo>, existingFileNames: Set<String>): Int` and `fromFiles(fileNames: Collection<String>): Int` exactly as in data-model.md. A listed path is valid when it equals `"${MeetingFolderLayout.PHOTOS_DIR}/<name>"` with `<name>` non-empty, without `/`, and not `.` or `..`; count distinct valid names. `fromFiles` uses `MeetingFolderLayout.isPhotoFileName` and counts distinct names. KDoc states that the result equals what the playback screen shows (FR-004). No Android import (the `:core` build enforces it). Depends on T004. Makes T003 pass.
- [X] T006 Run `./gradlew :core:test` and confirm `PhotoCountTest` and `MeetingFolderLayoutTest` are green. *(Done 2026-11-28: PhotoCountTest 8/8, MeetingFolderLayoutTest 10/10.)*
- [X] T007 Add the field `val photoCount: Int = 0` to `data class MeetingEntry` in `app/src/main/kotlin/PKG/storage/MeetingRepository.kt`, after `jobLanguage`, with the KDoc "Photos the user can view when opening the meeting (FR-004); derived on every load, never stored. 0 means no indicator." No other change yet; `./gradlew :app:compileDebugKotlin` must stay green.

**Checkpoint**: The rule is tested on the JVM and the list entry can carry a count.

---

## Phase 3: User Story 1 - See at a glance which meetings have photos (Priority: P1) 🎯 MVP

**Goal**: Every list entry of a meeting with photos shows a photo symbol and "N photo(s)" / "N Foto(s)"; entries
without photos look as before (FR-001 to FR-003, FR-007 to FR-010).

**Independent Test**: Scenarios P1, P2, P3 and P8 of quickstart.md: three meetings with 0, 1 and 5 photos show no
indicator, "1 photo" and "5 photos" (German "1 Foto", "5 Fotos"); TalkBack reads the count, not the symbol.

### Implementation for User Story 1

- [X] T008 [P] [US1] Create `RES/drawable/ic_photo.xml`: a 24 dp monochrome vector of the Material "photo camera" glyph (Apache 2.0, the same source as `ic_notification.xml`), viewport 24×24, one path with a single opaque `android:fillColor` like `ic_notification.xml` (Compose `Icon` tints it with the content color at runtime, so the fill value is never visible) and a one-line XML comment naming the glyph. No PNG or other binary.
- [X] T009 [P] [US1] Add the plurals `list_photo_count` to `RES/values/strings.xml` (`one` = `%1$d photo`, `other` = `%1$d photos`) and to `RES/values-de/strings.xml` (`one` = `%1$d Foto`, `other` = `%1$d Fotos`), placed next to the other `list_` strings, in the same change (Principle IX).
- [X] T010 [US1] In `MeetingRepository.entryOf` (`app/src/main/kotlin/PKG/storage/MeetingRepository.kt`) set `photoCount = PhotoCount.listed(meeting.photos)` for readable metadata; leave the default 0 for unreadable metadata. No extra storage call (research R-2: `list()` must stay as cheap as today). Depends on T005, T007.
- [X] T011 [US1] Create `app/src/main/kotlin/PKG/ui/list/PhotoIndicator.kt` per `contracts/photo-indicator-ui.md`: `@Composable fun PhotoIndicator(count: Int, modifier: Modifier = Modifier)` that renders nothing for `count <= 0`, otherwise a `Row` (4 dp spacing, `Alignment.CenterVertically`) with Material 3 `Icon(painterResource(R.drawable.ic_photo), contentDescription = null, modifier = Modifier.size(18.dp))` in the current content color and `Text(pluralStringResource(R.plurals.list_photo_count, count, count), style = MaterialTheme.typography.bodyMedium)`. Not clickable, no status color, no color literal. Depends on T008, T009.
- [X] T012 [US1] In `MeetingRow` of `app/src/main/kotlin/PKG/ui/list/MeetingListScreen.kt` call `PhotoIndicator(entry.photoCount)` directly after the duration text and before `StatusChip`, so the order is title, start, duration, photo indicator, status chip, recovered/unreadable note, actions. Update the screen's KDoc ("title, start, duration and photo count"). Depends on T011.
- [X] T013 [US1] Run `./gradlew :core:test :app:check :app:assembleDebug` (includes `HardcodedStringsTest`, `ThemeSourceRulesTest`, `ColorSchemeRolesTest` and lint with warnings as errors) and fix any finding in the code, never by relaxing a rule. *(Done 2026-11-28: green including HardcodedStringsTest, ThemeSourceRulesTest, ColorSchemeRolesTest and lint; no finding.)*
- [X] T014 [US1] (device) (user) Install the debug APK (not `connectedDebugAndroidTest`) and run scenarios P1, P2, P3 and P8 of `specs/005-photo-indicator/quickstart.md`. Record the result and any skipped step next to this task; tick only after they passed. *(Done 2026-11-28 on the phone (GX6 Pro, Android 14, debug build installed with `install -r`, real data kept): P1 with the real meetings: 7 without photos show nothing, the meeting of 28.11. shows "2 Fotos" and playback shows the same 2 photos; the singular "1 Foto" was seen in P6 and P5. P2: German texts in the normal setting, English ("2 photos") with the per-app locale set to en-US. P3: in the accessibility tree the count is its own text node and the symbol has no node; checked with `uiautomator dump`, not with TalkBack itself. P8: dark (normal) and light, font scale 1.0 and 2.0, nothing truncated. Observation: the symbol keeps 18 dp while the text grows, so at font scale 2.0 it looks small next to the text (not a requirement breach). Theme, font scale and app locale were restored afterwards.)*

**Checkpoint**: The indicator works for every meeting recorded by the app. US1 is shippable on its own, but FR-004 and
FR-005 are fully met only with US2: until then a photo deleted outside the app is still counted, and a meeting with
unreadable metadata shows no indicator.

---

## Phase 4: User Story 2 - The indicator stays correct after changes (Priority: P2)

**Goal**: The count equals the photos the user can view, also after photo files were removed outside the app, after
recovery and when `meeting.json` is unreadable (FR-004 to FR-006), without making the list appear later (SC-003).

**Independent Test**: Scenarios P4 to P7 of quickstart.md: new recording shows "2 photos"; recovered meeting shows
"1 photo"; after deleting a photo file outside the app the count drops by one; with a corrupt `meeting.json` the entry
still shows the count from the files.

### Tests for User Story 2

- [X] T015 [P] [US2] Create the instrumented test `app/src/androidTest/kotlin/app/meetingrecorder/storage/MeetingRepositoryPhotoCountTest.kt` (pattern of `SafMeetingStorageTest`: `TestTree`, `SafMeetingStorage`, debug `TestDocumentsProvider`) with meeting folders for: readable metadata with 3 listed photos and 3 files (count 3); 3 listed and 2 files (list 3, verified 2); no photos (0, `photos/` never listed); unreadable `meeting.json` with `photo-001.jpg`, `photo-002.jpg` and `.nomedia` (list 0, verified 2); readable metadata with listed photos but no `photos/` folder (verified 0). Assert both `list()` and `verifyPhotoCounts(list())`. The "3 listed, 2 files → `list()` reports 3" case is the proof for SC-003 that `list()` does not read `photos/` (keep its comment saying so). Run it with `adb shell am instrument` as in `specs/001-meeting-recording-mvp/quickstart.md`, never `connectedDebugAndroidTest` on the phone with real data. *(Done 2026-11-28: written; it also asserts that the folder contents are unchanged (FR-006, analysis C1). Passed in T018.)*

### Implementation for User Story 2

- [X] T016 [US2] Add `fun verifyPhotoCounts(entries: List<MeetingEntry>): List<MeetingEntry>` to `MeetingRepository` (`app/src/main/kotlin/PKG/storage/MeetingRepository.kt`), blocking I/O, KDoc "call it off the main thread". For each entry that needs it — "listed > 0, or unreadable metadata with a `photos/` folder" (data-model.md) — find the `photos/` directory child in `storage.listChildren(entry.folderUri)`, list its names and recompute: readable metadata → `PhotoCount.viewable(meeting.photos, names)` (re-read `meeting.json` from the same listing with the existing `readMeeting`), unreadable → `PhotoCount.fromFiles(names)`. "A `photos/` folder that is missing or lists as empty yields 0"; "An exception while listing one meeting keeps that meeting's listed value" (wrap each entry in `runCatching`); entries that do not need it are returned unchanged and cost no storage call. Depends on T010. *(Done 2026-11-28. A folder whose listing is empty counts as gone and keeps its listed value.)*
- [X] T017 [US2] Make `refresh()` in `app/src/main/kotlin/PKG/ui/list/MeetingListViewModel.kt` load in two steps (research R-2, plan "Verification pass and concurrency"): publish `list()` as today, then on `Dispatchers.IO` call `verifyPhotoCounts` on that result and apply it only if no newer load started (a private load generation counter incremented at the start of each `refresh()`), merging by `folderName` into the current `_state.value.meetings` so an entry renamed, deleted or added in between is not undone (only `photoCount` is taken from the verified entry). A failure of the whole pass leaves the listed counts. Depends on T016. *(Done 2026-11-28.)*
- [X] T018 [US2] Run `./gradlew :core:test :app:check :app:assembleDebug :app:assembleDebugAndroidTest`, then install both APKs and run T015's test class with `adb shell am instrument -w -e class app.meetingrecorder.storage.MeetingRepositoryPhotoCountTest app.meetingrecorder.test/androidx.test.runner.AndroidJUnitRunner`; record the result here. *(Done 2026-11-28: Gradle part green; on the phone `MeetingRepositoryPhotoCountTest` OK (1 test).)*
- [X] T019 [US2] (device) (user) Run scenarios P4 to P7 and P9 of `specs/005-photo-indicator/quickstart.md` on the phone. P6, P7 and P9 change a meeting folder by hand: use a test meeting, never a real one, and restore or delete it afterwards. Record the result next to this task; tick only after they passed. *(Done 2026-11-28 with test meetings only, deleted afterwards: P4 a new recording "TEST_P4" with 2 photos shows "2 Fotos" right after stopping. P5 "TEST_P5" with 1 photo, force-stopped while recording, is listed as "Wiederhergestellt" with "1 Foto". P6 a copy of the 28.11. meeting with `photo-002.jpg` removed shows "1 Foto" (2 listed in `meeting.json`). P7 the same copy with `meeting.json` truncated to 100 bytes shows "Metadaten nicht lesbar" and "1 Foto". P9 120 extra `photo-100.jpg` … `photo-219.jpg` files show "121 Fotos" at font scale 2.0, nothing truncated (1 + 120, the quickstart's "124" assumed the 4-photo meeting of P1). Note: a test meeting that sorts first appears above the visible part when the list keeps its scroll position; this existed before the feature.)*

**Checkpoint**: Both stories work; the count is right in every case of the spec's edge cases.

---

## Phase 5: Polish & Cross-Cutting Concerns

- [X] T020 (device) (user) Run the plausibility check of quickstart.md "Performance check (SC-003)" with about 100 meetings in a test storage folder (half with photos; a copy, not the real folder, or a second storage folder selected in Settings): the list must not appear noticeably later than with the build of T001. The proof that `list()` does no extra storage read is T015/T018; this task only confirms it by eye. Record the result next to this task. *(Accepted by the owner on 2026-11-28 without the 100-meeting comparison: the proof that `list()` does no extra storage read is the passing instrumented test of T015/T018 (3 listed, 2 files → `list()` reports 3). The owner also decided that the symbol keeps its fixed 18 dp at large font scales.)*
- [X] T021 Run the full gate once more: `./gradlew :core:test :app:check :app:assembleDebug` and `./gradlew :app:verifyNoForbiddenDependencies :app:verifyManifestPermissions :app:verifyNoPrebuiltBinaries :app:verifyWhisperPin :app:verifyReleaseMetadata :whisper:assembleDebug`; all green, `gradle/verification-metadata.xml` unchanged (no dependency was added). *(Done 2026-11-28: all green, `gradle/verification-metadata.xml` unchanged.)*
- [X] T022 [P] Set **Status** in `specs/005-photo-indicator/spec.md` to `Implemented` once T014, T019 and T020 are ticked, and check that the KDoc of `MeetingEntry`, `PhotoCount` and `verifyPhotoCounts` cite the FR numbers they implement. *(Done 2026-11-28: status set; the KDoc of `MeetingEntry.photoCount`, `PhotoCount` and `verifyPhotoCounts` cite FR-004/FR-005.)*

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: none.
- **Foundational (Phase 2)**: after T001; blocks both stories.
- **US1 (Phase 3)**: after Phase 2.
- **US2 (Phase 4)**: after Phase 2 and T010 (it verifies the counts US1's `list()` produces). It adds no UI of its
  own, so its visible effect needs T012 as well.
- **Polish (Phase 5)**: after the stories that are to ship.

### Within Each Phase

- T002, T003 (tests) before T004, T005; T004 before T005; T006 after both.
- T008, T009 before T011; T011 before T012; T010 independent of T008/T009/T011.
- T015 can be written while T016 is built; T016 before T017; T018 after both.

### Parallel Opportunities

- T002 and T003 (two test files).
- T008, T009 and T010 (drawable, strings, repository) once Phase 2 is done.
- T015 next to T016.
- T022 next to T021.

## Parallel Example: User Story 1

```text
Task: "T008 [P] [US1] Create RES/drawable/ic_photo.xml"
Task: "T009 [P] [US1] Add plurals list_photo_count to values/ and values-de/"
Task: "T010 [US1] Fill photoCount in MeetingRepository.entryOf"   # different file, no shared dependency
```

## Parallel Example: User Story 2

```text
Task: "T015 [P] [US2] Instrumented test MeetingRepositoryPhotoCountTest"
Task: "T016 [US2] MeetingRepository.verifyPhotoCounts"
```

## Implementation Strategy

### MVP First (User Story 1 only)

1. Phase 1 baseline, Phase 2 rule and field.
2. Phase 3: indicator from `meeting.json`.
3. **Stop and validate** with P1, P2, P3, P8 on the phone. This already answers "has pictures or not" for every
   meeting the app recorded.

### Incremental Delivery

1. Add US2 (verification pass) → validate P4 to P7 and the instrumented test.
2. Polish: performance check, full gate, status update.
