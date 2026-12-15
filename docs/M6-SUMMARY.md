# M6 Summary — UPI Pay + Power Settings (2026-09-20)

## What was built

- `domain/UpiPay.kt`: `installedUpiApps()` (upi-scheme query, manifest `<queries>` already present), `upiPayIntent()` (prefilled `pa/pn/am/cu/tn`), `parseUpiId()` (pastes raw ID or `upi://pay` link).
- `ui/pay/PaySheet.kt`: PRD §5 flow — editable amount (defaults to owed), UPI-ID add via paste/link + save to contact, installed-app picker with per-app **Manual fallback** (copies ID+amount, opens app, shows paste hint), and **confirm-on-return** (`Did ₹X go through? Yes → GAVE entry`), never trusting the app result.
- **Fix 2026-09-20 (UPI detection):** dropped `MATCH_DEFAULT_ONLY` (missed handlers without `CATEGORY_DEFAULT`), added known-package check (GPay/PhonePe/Paytm/BHIM/CRED/Amazon Pay) + matching manifest `<package>` queries entries. Empty state now offers **Copy UPI ID + ₹X** so the flow works even with zero UPI apps (e.g. emulator). Amount field uses the numeric keyboard. Verified on `emulator-5554`: Pay sheet opens from ledger with owed amount prefilled, copy fallback shown.
- **Revision 2026-09-20 (pay-by-mobile):** UPI-ID interrogation removed. Payee defaults to `<10-digit>@upi` derived from the contact's number (`mobileVpa()`); a saved/entered ID still wins as override with `Change` to edit. Quick Add contact row now uses a compact search icon button (recents always visible, picker expands on tap). Verified on `emulator-5554` after installing GPay: sheet lists **GPay** + Manual.
- `ui/ledger/LedgerScreen.kt`: filled `Pay ₹X via UPI` button when `net < 0`.
- `data/KhataData.kt`: `RecurringEntity` + `RecurringDao`, `CategoryDao.setBudget`, `KhataDb v2 → v3`.
- `work/DailyWorker.kt` (daily): posts due recurring rules (`dayOfMonth` + `lastPostedMonth` guard, contact snapshots + `touch`), then a pending-balances notification if `DAILY_REMINDER` is on.
- `ui/settings/`: monthly budget editor, per-category budgets, full-history CSV export, DB backup (WAL checkpoint → FileProvider share) + restore (document picker → copy → guided restart), biometric app lock toggle (hidden when unenrolled), daily-reminder toggle (requests `POST_NOTIFICATIONS` on enable), recurring rules manager, theme System/Light/Dark, About.
- `MainActivity`: FragmentActivity base, theme from DataStore, biometric lock gate on launch.
- `KhataApp`: schedules the daily worker. `Prefs.kt`: single `appSettings` delegate + all keys (`AppModule` unified onto it — duplicate delegates on one file crash).

## Verification

- `:app:assembleDebug` → BUILD SUCCESSFUL; APK 18134057 → 19758654 bytes. Fixed: biometric `1.2.0` doesn't exist (→ `1.1.0`), expression-body `return` in `restoreFrom`.

## Docs updated

- `BACKLOG.md` (all phases done), `AGENTS.md` (module map + v3 + Prefs conventions), this file.
