# M1 Summary — Contacts Hub (2026-09-19)

## What was built (`ui/contacts/ContactsScreen.kt`)

Stitch `contacts_balances_hub` screen, wired to Room:

- Search by name or phone (`+91...`), single-line field.
- Counted filter chips: `All N`, `Owes You N`, `You Owe N` (Settled merged into All=₹0 pill state per row).
- `Net Peer Balances` header card: `TO COLLECT +₹X / N friends` + `TO PAY −₹Y / M friends`, derived from `EntryDao.observeBalances()` (`gave − got` per normalized phone).
- Rows sorted by `|balance|` (active first, settled sinks): avatar, name, phone, status pill (`Owes you ₹ / You owe ₹ / Settled (₹0)`).
- Row actions for non-zero balances: `Remind` (SMS intent `smsto:` with prefilled nudge/settle text) + call button (`ACTION_DIAL`, no CALL_PHONE permission needed).
- Permission empty state (one-line reason + `Allow contacts` → `importContacts()` → `insertAll` IGNORE).
- Sync footer: `Synced with Android Contacts (N contacts) • Tap to refresh` → re-import.
- Tap row → `ledger/{phoneNorm}`.

## Verification

- `.\gradlew.bat :app:assembleDebug` → BUILD SUCCESSFUL (17s incremental), `app-debug.apk` regenerated.

## Docs updated

- `BACKLOG.md` (M1 done, M2 next), this file. `AGENTS.md` unchanged (no new conventions).
