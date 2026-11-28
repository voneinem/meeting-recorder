# UI Contract: Photo Indicator

The meeting list entry (`MeetingRow` in `ui/list/MeetingListScreen.kt`) and its photo indicator.

## Visibility

| `photoCount` | Shown |
|---|---|
| 0 | Nothing; the entry looks exactly as before (FR-003) |
| ≥ 1 | One indicator row (FR-001) |

## Content

- Leading symbol: `R.drawable.ic_photo`, 18 dp, `contentDescription = null` (decorative), tinted with the current
  content color (no palette entry, no status color).
- Text: `pluralStringResource(R.plurals.list_photo_count, count, count)`, style `bodyMedium`.

| Locale | one | other |
|---|---|---|
| English (`values/`) | `%1$d photo` | `%1$d photos` |
| German (`values-de/`) | `%1$d Foto` | `%1$d Fotos` |

## Placement

Order inside the entry: title, start, duration, **photo indicator**, transcription status chip, recovered/unreadable
note, actions. Symbol and text are in one `Row` with 4 dp spacing, vertically centered; the text may wrap at large font
scales and is never truncated.

## Behaviour

- Not clickable on its own; a tap on it opens the meeting like any tap on the entry.
- Screen readers read the count text as part of the entry (the card merges its children); the symbol is not read.
- The value may change once shortly after the list appears (verification pass, research R-2); no animation is
  required.

## Theme contract compliance

No hex value, no `Color(...)`, no raw `Card`/`Button`; the indicator uses `Icon` and `Text` from Material 3 only
(`specs/003-fossify-style/contracts/theme-contract.md`).
