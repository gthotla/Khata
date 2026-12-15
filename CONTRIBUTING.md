# Contributing to Khata

Thank you for your interest in contributing to **Khata**!

## Getting Started

1. **Fork & clone** the repository.
2. **Requirements:**
   - Android Studio (latest stable)
   - JDK 17+
   - Android SDK (`compileSdk 36`)
3. **Build & verify** locally:
   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```

## Core Architecture & Rules

- **Money precision:** Always store amounts as integer paise (`Long`). Format only at the UI edge via `domain/Money.kt::formatPaise`.
- **Balance formula:** `balance(contact) = SUM(gave) - SUM(got)`. Positive = they owe you; negative = you owe.
- **Contact identity:** Key contacts by normalized phone (`ContactsReader.normalizePhone`), never by Android contact ID. Snapshot `name + number` onto every entry.
- **Offline-first & privacy:** No network calls or SMS-reading permissions in v1.

## Pull Request Process

1. Create a feature branch from `main` (e.g., `feat/my-feature` or `fix/issue-description`).
2. Keep changes focused and well-tested.
3. Ensure `.\gradlew.bat :app:assembleDebug` succeeds with no new warnings.
4. Never commit personal data, `local.properties`, `.apk` files, or build logs.
5. Open a Pull Request describing what changed and why.

## Code of Conduct

Please note that this project is released with a [Contributor Code of Conduct](CODE_OF_CONDUCT.md). By participating, you agree to abide by its terms.
