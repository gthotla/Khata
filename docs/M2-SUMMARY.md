# M2 Summary — Quick-Add Entry (2026-09-19)

## What was built

- `ui/add/AddEntryViewModel.kt` (split from sheet per 250-line convention): exposes `all` contacts + `cats`, seeds `DEFAULT_CATEGORIES` on init, `save()` now takes `timestamp + isSplit`, requires a contact for Gave/Got, touches `lastActivityAt`.
- `ui/add/AddEntrySheet.kt` rewritten to Stitch `quick_add_entry`:
  - Segmented `Expense | You Gave | You Got`, hero amount card with type badge (`YOU LENT TO FRIEND` etc.) + `formatPaise` display.
  - Custom numeric keypad (1–9, `.`, `0`, `⌫`, max 2 decimals) driving paise.
  - **Revision 2026-09-20:** in-app keypad removed per feedback — the Amount field now uses the built-in Android keyboard (`KeyboardType.Decimal`) with a sanitizer (digits, one dot, ≤2 decimals). Verified on emulator: typing `1850` renders `₹1,850` in the hero.
  - `WITH WHOM?` recent avatar chips (last-activity sorted, multi-toggle) + expandable searchable picker with empty state; contact required for Gave/Got.
  - Category chips from Room (seeded), note field, `Split equally` switch, date/time row (`DatePickerDialog` → `TimePicker` chain, defaults to now).
  - Full-width live Save button (`✓ Save Entry • You Gave ₹1,850`) with validation errors.
- Schema: `EntryEntity.isSplit`, `KhataDb v1 → v2` (destructive fallback pre-release, per AGENTS.md).

## Verification

- `kspDebugKotlin` + `compileDebugKotlin` ran fresh; `:app:assembleDebug` → BUILD SUCCESSFUL.

## Docs updated

- `BACKLOG.md` (M2 done, M3 next), this file.
