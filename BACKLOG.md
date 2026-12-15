# BACKLOG — Khata / LedgerFlow

Updated after every phase. Source plan: `docs/PLAN.md` (Stitch UI + PRD).

Current release: **v1.0.2** (`Khata-v1.0.2.apk`, debug-signed) — History tab,
system-keyboard amounts, hardened UPI detection, pay-by-mobile (`<number>@upi`),
Quick-Add search button.

| Phase | Scope | Status | Notes |
|---|---|---|---|
| M0 | Scaffold: Gradle build, manifest, Room schema, theme tokens, nav shell, money utils, screen skeletons | ✅ Done 2026-09-19 | Compiling target; see `docs/M0-SUMMARY.md` |
| M1 | Contacts permission + import + list/filters/search/sort | ✅ Done 2026-09-19 | Net-balances header, counted chips, Remind/Call, sync footer; see `docs/M1-SUMMARY.md` |
| M2 | Add-entry: system numeric keyboard, contact picker, category chips, note, date/time, split toggle | ✅ Done 2026-09-19, keyboard revision 2026-09-20 | VM split out, KhataDb v2 (+isSplit); custom in-app keypad replaced with Android numeric keyboard + input sanitizer; see `docs/M2-SUMMARY.md` |
| M3 | Ledger polish: hero card, Reminder/Settle/Export row, grouped timeline, twin Gave/Got bar | ✅ Done 2026-09-19 | Rename, share-statement export, settle-all; see `docs/M3-SUMMARY.md` |
| M4 | Home polish: spend hero + delta, Get/Owe tiles, Active Debts carousel, Recent tabs | ✅ Done 2026-09-20 | VM split out, DataStore budget; see `docs/M4-SUMMARY.md` |
| M5 | Reports polish: month pager, donut, budget bars, 6-mo trend, top contacts, export row | ✅ Done 2026-09-20 | Canvas charts, no new deps; see `docs/M5-SUMMARY.md` |
| M6 | UPI Pay flow, WhatsApp/SMS reminders, recurring (WorkManager), CSV/DB export, backup/restore, biometric lock | ✅ Done 2026-09-20 | PaySheet confirm-on-return, DailyWorker, KhataDb v3; see `docs/M6-SUMMARY.md` |
| M7 | Bug fixes, Kinetic UI polish, working split/edit/delete/PDF export/manual contacts | ✅ Done 2026-12-02 | Fixed Sync permission, App Lock lifecycle, WAL-safe restore, month-scoped Reports, Kinetic theme |

## Out of scope (v1)

- Cloud sync, multi-user, bank-SMS auto-read (Play policy), iOS.

## Post-v1 nav change (2026-09-20)

- Contacts tab removed from bottom nav → replaced with **History** tab (all entries, search, All/Expenses/Gave/Got filters, tap → ledger).
- Contacts hub now lives under **Settings → Contacts** (`settings/contacts` route).
- Bottom nav is now Home, History, Reports, Settings. See `docs/NAV-CHANGE.md`.
