# Quickstart: Validate the Photo Indicator

## Automated checks

```bash
./gradlew :core:test --tests '*PhotoCountTest*' --tests '*MeetingFolderLayoutTest*'
./gradlew :core:test :app:check :app:assembleDebug     # everything must stay green (HardcodedStringsTest, ThemeSourceRulesTest, lint)
```

Expected: `PhotoCountTest` covers the rules in [data-model.md](data-model.md) (listed and present, listed but missing,
duplicates, paths outside `photos/`, fallback with stray files, empty folder).

## Device scenarios

Install the debug APK (do not run `connectedDebugAndroidTest` on a phone with real data; see CLAUDE.md).

| # | Setup | Action | Expected |
|---|---|---|---|
| P1 | Record meeting A with no photo, meeting B with 1 photo, meeting C with 5 photos | Open the list | A: no indicator; B: symbol + "1 photo"; C: symbol + "5 photos" |
| P2 | Same as P1, device language German | Open the list | B: "1 Foto"; C: "5 Fotos" |
| P3 | TalkBack on | Move focus to entry C | The count "5 photos" is announced; no separate announcement for the symbol |
| P4 | Record, take 2 photos, stop | Return to the list | New entry shows "2 photos" |
| P5 | Record, take 1 photo, force-stop the app (`adb shell am force-stop app.meetingrecorder`) | Reopen the app | Recovered entry shows "1 photo" |
| P6 | Delete one photo file of C with a file manager | Return to the app (list reloads on resume) | C shows "4 photos" (may correct itself a moment after the list appears) |
| P7 | Corrupt C's `meeting.json` (e.g. truncate it) | Return to the app | Entry shows "Metadata unreadable" and still "4 photos" (from the files) |
| P8 | Light and dark theme, font size largest | Open the list | Symbol and text readable in both themes; text wraps, title and actions intact |
| P9 | The test meeting of P7 (unreadable `meeting.json`); copy one of its photos 120 times into its `photos/` as `photo-100.jpg` … `photo-219.jpg` | Return to the app, largest font size | Entry shows the full count ("124 photos"), nothing truncated; delete the test meeting afterwards |

## Performance check (SC-003)

**Proof by design**: the list does exactly the same storage reads as before (one folder listing and one
`meeting.json` read per meeting); the photo files are only checked in a second pass after the list is shown. The
instrumented test `MeetingRepositoryPhotoCountTest` proves it: for a meeting with 3 listed photos but only 2 files,
`list()` reports 3 (it did not look at `photos/`) and only `verifyPhotoCounts` reports 2.

**Plausibility check on the phone**: with about 100 meetings in a test storage folder (half of them with photos),
open the app from the background a few times with the old and the new build. The list must not appear noticeably
later; the counts may be corrected shortly after the list is shown.
