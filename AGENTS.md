# AGENTS.md — Khata / LedgerFlow

Contact-first Android expense tracker. Every contact is a mini ledger.
Stack: Kotlin + Compose Material3 + Navigation Compose + Room (KSP) + Hilt + DataStore + WorkManager.

## Money rules (never break)

1. Store money as **integer paise (`Long`)**. Format only at the UI edge via `domain/Money.kt::formatPaise` (₹ + Indian lakh grouping).
2. `balance(contact) = SUM(gave) − SUM(got)`. Positive = they owe you (green), negative = you owe (red).
3. Identify contacts by **normalized phone** (`ContactsReader.normalizePhone`), never by Android contact id.
4. Snapshot contact `name + number` onto every entry — history must survive rename/deletion.
5. Offline-first. No network calls in v1 (Drive backup is M6).

## Design tokens

Source of truth: `stitch_contact_centric_expense_tracker/kinetic_ledger/DESIGN.md` + screen PNGs in the same folder.
Implemented in `ui/theme/Kinetic.kt`. Primary `#4F46E5`, credit `#059669`/`#ECFDF5`, debit `#E11D48`/`#FFF1F2`.
Fonts: Plus Jakarta Sans (numbers/headings, tabular-nums) + Inter (body). Pills fully rounded; cards 16dp; hero cards 24dp.
Avatars: colored initials circle when no photo (`ui/components/Common.kt::InitialAvatar`).

## Module map

```
com.example.khata/
  KhataApp.kt / MainActivity.kt        Hilt app + NavHost (home, history, ledger/{phone}, reports, settings, settings/contacts)
  data/      KhataData.kt (entities incl. RecurringEntity, DAOs, KhataDb v3, seed) · ContactsReader.kt · Prefs.kt
  domain/    Money.kt (formatPaise, amountYouOwePaise, monthBounds) · UpiPay.kt
  di/        AppModule.kt (Room, DAOs, DataStore) · ReaderModule.kt (ContactsReader)
  work/      DailyWorker.kt (recurring posting + pending-balance notification, 1/day)
  ui/theme/      Kinetic.kt, Theme.kt
  ui/components/ Common.kt
  ui/home|history|contacts|add|ledger|reports|settings/ (+ pay/PaySheet.kt)
```

Bottom nav = Home, History, Reports, Settings. Contacts hub is opened from
Settings → Contacts (route `settings/contacts`), not from a tab.

## Conventions

- Screens own a `@HiltViewModel` in the same file (M0–M1 pattern); split when a file exceeds ~250 lines.
- DAOs expose `Flow` for lists, `suspend` for one-shots. Collect in `LaunchedEffect`.
- Permission flow: `rememberLauncherForActivityResult(RequestPermission)` → `ContactsViewModel.importContacts()` → `insertAll` (IGNORE on conflict).
- New DB columns = bump `KhataDb` version + migration (current version is **v5** with `MIGRATION_3_4`, `MIGRATION_4_5` — keep real migrations before Play release).
- DataStore keys live in `data/Prefs.kt` (`appSettings` delegate — single instance, don't create another).
- Never request SMS permission (Play policy — see PRD §4). `POST_NOTIFICATIONS` is requested only when enabling daily reminders.

## Build

```powershell
.\gradlew.bat :app:assembleDebug
```

Requires Android SDK (compileSdk 36) + JDK 17+. First build downloads AGP/Kotlin/Compose deps.

## Releases

- How to build, sign and publish: `docs/RELEASING.md`. Pushing a `v*` tag publishes a signed release, so never push one unless the owner asks.
- Before every tag, write its notes in `docs/releases/vX.Y.Z.md`, following `docs/RELEASE-NOTES.md`.
- Never create, read or ask for the signing key or its password.

## Docs

- Plan + per-phase log: `docs/`
- Releasing: `docs/RELEASING.md` · release notes rules: `docs/RELEASE-NOTES.md`
- Work backlog (update after every phase): `BACKLOG.md`
- PRD: `khata-design-and-build-guide.md` · UI refs: `stitch_contact_centric_expense_tracker/`
