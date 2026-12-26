# AGENTS.md — Khata

Contact-first Android expense tracker. Every contact is a mini ledger.
Stack: Kotlin + Compose Material3 + Navigation Compose + Room (KSP) + Hilt + DataStore + WorkManager.

## Money rules (never break)

1. Store money as **integer paise (`Long`)**. Format only at the UI edge via `domain/Money.kt::formatPaise` / `formatSigned` / `formatMinus` (₹ + Indian lakh grouping).
2. `balance(contact) = SUM(gave) − SUM(got)`. Positive = they owe you (green), negative = you owe (red).
3. Identify contacts by **normalized phone** (`ContactsReader.normalizePhone`), never by Android contact id.
4. Snapshot contact `name + number` onto every entry — history must survive rename/deletion.
5. Offline-first. No network calls, no analytics, no `INTERNET` permission, no SMS permission.

## Design tokens

Source of truth: `ui/theme/KhataColors.kt`, `ui/theme/KhataType.kt`, and `docs/redesign/`.
Monochrome palette: black hero header (`#000000`), white (`#FFFFFF`) or near-black (`#171717`) overlapping sheet (28dp top radius). Green (`#0A7A3E` / `#3DD17F`) and red (`#C8102E` / `#FF6B70`) are reserved for money only.
Font: bundled variable `Hanken Grotesk` (`res/font/hanken_grotesk.ttf`), with system font fallback at matched weight for `₹` via `rupeeText`.
Avatars: monochrome initials circle (`ui/components/Rows.kt::KhataAvatar`).

## Module map

```
com.example.khata/
  KhataApp.kt / MainActivity.kt        Hilt app (runs Seeder once) + edge-to-edge host + lock gate (B13)
  data/      KhataData.kt (KhataDb v5, MIGRATION_3_4, MIGRATION_4_5) · Seeder.kt · ContactsReader.kt · Prefs.kt
  domain/    Money.kt · People.kt · PostDueRules.kt · CategoryIcons.kt · UpiPay.kt · ExportUtils.kt
  di/        AppModule.kt (Room, DAOs, DataStore) · ReaderModule.kt (ContactsReader)
  work/      DailyWorker.kt (uses shared DB + postDueRules + ic_stat_khata notification)
  widget/    KhataWidgets.kt (Balances & Who you owe widgets, monochrome)
  ui/KhataNav.kt                       Full NavHost + bottom bar + snackbar host
  ui/theme/      KhataColors.kt, KhataType.kt, Theme.kt
  ui/components/ HeroPage.kt, Buttons.kt, Inputs.kt, Rows.kt, MoneyText.kt, KhataIcons.kt, AccountIcons.kt
  ui/lock/       OpeningScreen.kt      ₹-to-lock Compose Canvas animation
  ui/home|history|reports|contacts|ledger|add|pay|settings/
```

Bottom nav = Home, History, Reports, Settings. Contacts hub is opened from Home or Settings (`settings/contacts?filter={filter}`).

## Conventions

- Keep files under ~250 lines where practical. Screens use `@HiltViewModel` and `collectAsState`.
- DAOs expose `Flow` for lists, `suspend` for one-shots.
- New DB columns = bump `KhataDb` version + migration (current version is **v5** with `MIGRATION_3_4`, `MIGRATION_4_5`, and `fallbackToDestructiveMigrationFrom(1, 2)`).
- DataStore keys live in `data/Prefs.kt` (`appSettings` delegate — single instance, don't create another).
- Never request SMS permission. `POST_NOTIFICATIONS` is requested only when enabling daily reminders.

## Build

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Requires Android SDK (compileSdk 36) + JDK 17+.

## Releases

- How to build, sign and publish: `docs/RELEASING.md`. Pushing a `v*` tag publishes a signed release, so never push one unless the owner asks.
- Before every tag, write its notes in `docs/releases/vX.Y.Z.md`, following `docs/RELEASE-NOTES.md`.
- Never create, read or ask for the signing key or its password.
