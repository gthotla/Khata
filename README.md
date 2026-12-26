# <img src="docs/screenshots/readme/logo.png" width="32" align="absmiddle" alt="Khata logo" /> Khata

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/gthotla/Khata?include_prereleases&label=Release)](https://github.com/gthotla/Khata/releases)

A contact-first, offline-first Android expense tracker where every contact is a mini ledger.

> **Download:** Get the latest APK from [GitHub Releases](https://github.com/gthotla/Khata/releases).

## Features

- **Contact-Centric Ledgers:** Track what you gave (`You Gave`) and what you borrowed (`You Got`) per contact, with running balances and settle-all support.
- **Quick Add:** Fast entry logging with system numeric keyboard, categories, notes, and group split toggle.
- **UPI Payments:** Pay balances directly using installed UPI apps detected on your device.
- **Reports & Insights:** Monthly spend tracking, category donut charts, budget bars, and 6-month trends.
- **Reminders & Recurring Entries:** Daily WorkManager checks for recurring entries and pending-balance notifications, plus WhatsApp/SMS reminder sharing.
- **Privacy & Offline-First:** All data stays on-device in Room (SQLite). No cloud sync or SMS-reading permissions.
- **Backup & Security:** CSV/PDF statement export, local database backup/restore, and biometric app lock.

## Screenshots

<table>
  <tr>
    <td align="center"><b>Home</b><br/><img src="docs/screenshots/readme/home.png" width="160" alt="Home" /></td>
    <td align="center"><b>Home (Dark)</b><br/><img src="docs/screenshots/readme/home_dark.png" width="160" alt="Home Dark" /></td>
    <td align="center"><b>History</b><br/><img src="docs/screenshots/readme/history.png" width="160" alt="History" /></td>
    <td align="center"><b>Reports</b><br/><img src="docs/screenshots/readme/reports.png" width="160" alt="Reports" /></td>
  </tr>
  <tr>
    <td align="center"><b>Contact Ledger</b><br/><img src="docs/screenshots/readme/ledger.png" width="160" alt="Contact Ledger" /></td>
    <td align="center"><b>Contacts Hub</b><br/><img src="docs/screenshots/readme/contacts.png" width="160" alt="Contacts Hub" /></td>
    <td align="center"><b>Settings</b><br/><img src="docs/screenshots/readme/settings.png" width="160" alt="Settings" /></td>
    <td></td>
  </tr>
</table>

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
