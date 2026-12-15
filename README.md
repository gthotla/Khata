# Khata

A contact-first, offline-first Android expense tracker where every contact is a mini ledger.

## Features

- **Contact-Centric Ledgers:** Track what you gave (`You Gave`) and what you borrowed (`You Got`) per contact, with running balances and settle-all support.
- **Quick Add:** Fast entry logging with system numeric keyboard, categories, notes, and group split toggle.
- **UPI Payments:** Pay balances directly using installed UPI apps detected on your device.
- **Reports & Insights:** Monthly spend tracking, category donut charts, budget bars, and 6-month trends.
- **Reminders & Recurring Entries:** Daily WorkManager checks for recurring entries and pending-balance notifications, plus WhatsApp/SMS reminder sharing.
- **Privacy & Offline-First:** All data stays on-device in Room (SQLite). No cloud sync or SMS-reading permissions.
- **Backup & Security:** CSV/PDF statement export, local database backup/restore, and biometric app lock.

## Screenshots

| Home | Quick Add | Contact Ledger |
|---|---|---|
| ![Home](stitch_contact_centric_expense_tracker/ledgerflow_home/screen.png) | ![Quick Add](stitch_contact_centric_expense_tracker/quick_add_entry/screen.png) | ![Contact Ledger](stitch_contact_centric_expense_tracker/rahul_sharma_ledger_history/screen.png) |

| Contacts Hub | Reports |
|---|---|
| ![Contacts Hub](stitch_contact_centric_expense_tracker/contacts_balances_hub/screen.png) | ![Reports](stitch_contact_centric_expense_tracker/financial_insights_reports/screen.png) |

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose (Material 3), Navigation Compose
- **Architecture:** MVVM with `@HiltViewModel`, Room (KSP), DataStore, WorkManager

## Build

Requires Android Studio / Android SDK (`compileSdk 36`) and JDK 17+:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) and our [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) before submitting a pull request.

## License

This project is licensed under the [MIT License](LICENSE).
