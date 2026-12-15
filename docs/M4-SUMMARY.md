# M4 Summary — Home Dashboard (2026-09-19/20)

## What was built (`ui/home/HomeViewModel.kt` + `HomeScreen.kt`, `domain/Money.kt`, `MainActivity.kt`)

Stitch `ledgerflow_home` screen, wired to Room + DataStore:

- Spend hero: `MONTHLY SPEND ₹X / ₹budget` (budget from DataStore, default ₹50,000), delta pill vs last month (`↓ N%` green / `↑ N%` red via new `monthBoundsShifted(1)`), progress bar, `% of limit • ₹left`.
- `Peer Ledger Balance` tiles with counts: `YOU WILL GET ₹ from N` / `YOU OWE ₹ to M` (joined contacts + balances).
- Quick row: `+ Add Expense` / `Log Peer Split` (open sheet with type preset) / `Sync` (contacts re-import).
- `Active Debts` horizontal carousel (top by |balance|): name, `OWES YOU ₹ / YOU OWE ₹`, `Active Xd ago`, `Remind` (SMS intent).
- `Recent Activity` tabs `All | Expenses | Peer Ledger` (20 loaded, 6 shown): avatar, title, `category • Today, 4:15 PM / Yesterday / Oct 21`, type-colored amount (`−₹ / You Gave ₹ / You Got +₹`) + `Personal / Peer Split` chip; tap opens ledger for peer entries.
- `HomeViewModel` split to its own file (250-line convention); `MainActivity` wires `onOpenLedger`.

## Verification

- `:app:assembleDebug` → BUILD SUCCESSFUL; APK 18036044 → 18063404 bytes.

## Docs updated

- `BACKLOG.md` (M4 done, M5 next), this file.
