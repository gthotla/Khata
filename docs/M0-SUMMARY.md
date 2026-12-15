# M0 Summary — Scaffold (2026-09-19)

## What was built

- Gradle project (`settings.gradle.kts`, root + `app/build.gradle.kts`, `gradle.properties`): AGP 8.5.2, Kotlin 2.0.21 + Compose plugin, KSP, Hilt 2.51.1, Compose BOM 2024.10.00, Navigation 2.7.7, Room 2.6.1, DataStore 1.1.1, WorkManager 2.9.0. `compileSdk/targetSdk 36`, `minSdk 26`.
- `AndroidManifest.xml`: `READ_CONTACTS` + `<queries>` for `upi://` (UPI app discovery for M6).
- Data layer: `ContactEntity` (unique `phoneNorm`), `EntryEntity` (paise + contact snapshot), `CategoryEntity`, `ContactDao/EntryDao/CategoryDao` (recent, per-contact, balances, month totals, category totals, 6-month trend), `KhataDb v1`, `DEFAULT_CATEGORIES` seed, `ContactsReader` (IO dispatcher, dedupe by normalized phone).
- Domain: `formatPaise` (₹ lakh grouping), `amountYouOwePaise`, `monthBounds`.
- DI: `AppModule` (Room + DAOs + DataStore), `ReaderModule` (ContactsReader), `KhataApp @HiltAndroidApp`.
- Theme: `Kinetic.kt` tokens from `kinetic_ledger/DESIGN.md` + `KhataTheme` light/dark + `InitialAvatar`.
- Navigation: `MainActivity` NavHost (`home, contacts, ledger/{phone}, reports, settings`) + bottom bar + FAB + add sheet.
- Screens (functional skeletons, Stitch layout in later phases): Home (month spend, Get/Owe, recent), Contacts (search, All/Owes/I owe/Settled filters, permission empty state), Add sheet (type/amount/contact/category/note → Room), Ledger (net card, timeline + running balance), Reports (month category totals), Settings (PRD sections).

## Verification

- `.\gradlew.bat :app:assembleDebug` (first run downloads toolchain/deps).

## Docs updated

- `AGENTS.md` (conventions), `BACKLOG.md` (M0 done, M1 next), this file.
