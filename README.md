# <img src="docs/screenshots/readme/logo.png" width="32" align="absmiddle" alt="Khata logo" /> Khata

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/gthotla/Khata?include_prereleases&label=Release)](https://github.com/gthotla/Khata/releases)

A contact-first, offline-first Android expense tracker where every contact is a mini ledger.

> **Download:** Get the latest APK from [GitHub Releases](https://github.com/gthotla/Khata/releases).

## Features

- **Contact-Centric Ledgers:** Track what you gave (`You gave`) and what you got (`You got`) per contact, with running balances and settle-all support.
- **Full-Screen Entry Flow:** Add and edit entries on a full screen with categories, notes, custom date and time picker, and live equal-split previews.
- **Multiple Accounts:** Track cash, bank accounts, and other money sources with clear icons and starting balances.
- **UPI Payments:** Pay balances directly using installed UPI apps detected on your device, with a confirmation step when you return.
- **Reports & Exports:** Monthly or custom date-range breakdowns, category limits, 6-month trends, and structured PDF or photo report sharing.
- **Reminders & Monthly Entries:** Daily background checks for monthly entries and pending-balance notifications, plus reminder sharing.
- **Privacy & Offline-First:** All data stays on-device in Android app storage with no account, cloud sync, or SMS-reading permissions. Protected with biometric or device PIN/pattern lock.

## Screenshots

<table>
  <tr>
    <td align="center"><b>Home</b><br/><img src="docs/screenshots/ink-redesign/02_home_light.png" width="160" alt="Home" /></td>
    <td align="center"><b>Home (Dark)</b><br/><img src="docs/screenshots/ink-redesign/03_home_dark.png" width="160" alt="Home Dark" /></td>
    <td align="center"><b>History</b><br/><img src="docs/screenshots/ink-redesign/04_history_light.png" width="160" alt="History" /></td>
    <td align="center"><b>Reports</b><br/><img src="docs/screenshots/ink-redesign/05_reports_light.png" width="160" alt="Reports" /></td>
  </tr>
  <tr>
    <td align="center"><b>Contacts</b><br/><img src="docs/screenshots/ink-redesign/06_contacts_light.png" width="160" alt="Contacts" /></td>
    <td align="center"><b>Ledger</b><br/><img src="docs/screenshots/ink-redesign/07_ledger_light.png" width="160" alt="Ledger" /></td>
    <td align="center"><b>Settings</b><br/><img src="docs/screenshots/ink-redesign/08_settings_light.png" width="160" alt="Settings" /></td>
    <td align="center"><b>Settings (Dark)</b><br/><img src="docs/screenshots/ink-redesign/09_settings_dark.png" width="160" alt="Settings Dark" /></td>
  </tr>
  <tr>
    <td align="center"><b>Accounts</b><br/><img src="docs/screenshots/ink-redesign/10_accounts_light.png" width="160" alt="Accounts" /></td>
    <td align="center"><b>Lock Screen</b><br/><img src="docs/screenshots/ink-redesign/01_opening_lock.png" width="160" alt="Lock Screen" /></td>
    <td align="center"><b>About</b><br/><img src="docs/screenshots/ink-redesign/11_about_light.png" width="160" alt="About" /></td>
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
