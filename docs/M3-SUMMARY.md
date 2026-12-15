# M3 Summary — Contact Ledger (2026-09-19)

## What was built (`ui/ledger/LedgerScreen.kt`, `ui/add/AddEntrySheet.kt`)

Stitch `rahul_sharma_ledger_history` screen, wired to Room:

- Header: big `InitialAvatar`, name + phone, overflow menu (`Send reminder` via SMS intent, `Export` shares plain-text statement with per-entry running balances, `Edit contact` rename dialog → `upsert`).
- Net-balance hero card: green `X owes you ₹` / red `You owe ₹` / neutral `Settled up` (`secondaryContainer / errorContainer / surfaceVariant` — theme-aware, dark-mode safe).
- Action trio: `Reminder | Settle All | Export`. Settle All confirms then records the balancing entry (`GOT` when they owed, `GAVE` when you owed, note `Full settlement`, category `Settlement`).
- Month-grouped timeline (`OCTOBER 2024` headers): type-tinted cards (`YOU GAVE` / `THEY PAID` / `EXPENSE`) with note, category, timestamp, running balance, and status chip (`Split` / `Settled` / `Open`).
- Sticky bottom twin bar: rose `↑ YOU GAVE ₹` + mint `↓ YOU GOT ₹`, opening the add sheet with contact + type preset (new `initialType` param on `AddEntrySheet`).

## Verification

- `:app:assembleDebug` → BUILD SUCCESSFUL (18s); APK grew 18008826 → 18036044 bytes (new code confirmed in).

## Docs updated

- `BACKLOG.md` (M3 done, M4 next), this file.
