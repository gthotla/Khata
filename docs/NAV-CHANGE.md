# Nav Change — History tab replaces Contacts tab (2026-09-20)

## What changed and why

Per feedback: the bottom-nav Contacts page is gone. People check *what they spent* far
more often than *who they owe*, so the tab now shows expense history; contact management
moved into Settings as an option.

## Changes

- New `ui/history/HistoryScreen.kt` (+ `HistoryViewModel` in the same file): last 300
  entries, newest first, with search (note/category/person) and filter chips
  (All + count, Expenses, Gave, Got). Peer rows tap through to `ledger/{phone}`.
  Amount coloring matches Home (`−₹` ink, `You Gave` red, `You Got` green).
- `MainActivity.kt`: tabs are now Home, History, Reports, Settings (`Icons.Filled.History`).
  `contacts` route removed; `settings/contacts` route added serving the unchanged
  `ContactsScreen` (import/balances/Remind/Call all intact).
- `SettingsScreen.kt`: new `onOpenContacts` param + a `People → Contacts` card at the top.
- Fixed a missing `filled.Lock` import uncovered by the import reshuffle.

## Verification

- `:app:assembleDebug` → BUILD SUCCESSFUL; installed on `emulator-5554`.
- History-tab screenshot verification was interrupted (user signing into Google in the
  Play Store, which was in the foreground) — re-verify on next session.

## Docs updated

- `BACKLOG.md` (change log entry), `AGENTS.md` (module map + nav note), this file.
