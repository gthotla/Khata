# Khata: design prompts and build guide

Contact-first expense tracker for Android. Every contact is a mini ledger. Only the user needs the app.

Three entry types:
- **Expense**: money you spent, optionally tagged to a contact
- **Gave**: you lent or paid for someone
- **Got**: you received money or they paid you back

Balance per contact = gave − got. Positive means they owe you.

---

## 1. Design prompts (paste into your design tool)

### Global style prompt (paste this first)

> Design an Android app called Khata, a personal money ledger where every phone contact is its own account. Material 3, mobile, 360×800 frame. Calm, trustworthy, slightly playful. Indian users, so amounts are in ₹ with lakh grouping (₹12,34,567). Big legible numbers, generous spacing, thumb-reachable actions at the bottom. Money owed to me is green, money I owe is red, plain expenses are neutral ink. Give me light and dark themes. Use a rounded sans-serif. Avatars are colored circles with initials when a contact has no photo.

### Home

> Home screen. Top: "This month" spend as one large number with a small delta vs last month. Below it two side-by-side tiles: "You'll get ₹X" (green) and "You owe ₹Y" (red). Then a "Recent" list of 6 entries, each with contact avatar, note, category chip, amount, and a relative date. Bottom: a floating "+ Add" button. Bottom navigation: Home, Contacts, Reports, Settings.

### Add entry (bottom sheet)

> Add-entry bottom sheet over the Home screen. A three-way segmented control at the top: Expense, I gave, I got. Under it a huge amount field with a custom numeric keypad. Then a contact selector row (search by name or number, recent contacts as avatar chips), category chips in a horizontal scroll, a note field, and a date/time row defaulting to now. A full-width Save button. Show a variant with the contact picker open and an empty state.

### Contacts list

> Contacts screen. Search bar at the top. Filter chips: All, They owe me, I owe them, Settled. List rows show avatar, name, phone number, and on the right the net balance in green or red with a small "you'll get" or "you owe" label. Sort by most recent activity. Include an empty state that asks for contacts permission with a clear one-line reason.

### Contact ledger

> Contact detail screen. Header with large avatar, name, phone number, and the net balance. Two buttons under it: "I gave" and "I got". Below, a chat-style timeline of entries grouped by date, aligned left for "they gave" and right for "I gave", each bubble showing amount, note, and time. Running balance shown after each day group. Top-right menu: Send reminder, Export, Edit contact. Bottom-right: add entry button.

### Reports

> Reports screen. Month selector at the top with previous/next arrows. A donut chart of spend by category with the total in the center. Below it a category list with amounts and a thin budget progress bar per category. Then a bar chart of the last 6 months. Then "Top contacts" ranked by spend. Include an over-budget state in red.

### Onboarding and permission

> Two onboarding screens. First: the value proposition, "Track money by person, not by spreadsheet". Second: a friendly permission screen explaining why the app wants to read contacts (to let you pick people, nothing leaves the phone), with "Allow contacts" as the primary button and "Add people manually" as the secondary.

### Settings

> Settings screen. Sections: Data (Backup and restore, Export CSV), Security (App lock with biometrics), Categories and budgets, Reminders, Appearance (theme), About. Simple grouped list with icons.

---

## 2. Project setup

**Permissions** (`AndroidManifest.xml`):

```xml
<uses-permission android:name="android.permission.READ_CONTACTS" />
```

**Dependencies:** Compose BOM with Material 3, Navigation Compose, Room (`room-runtime`, `room-ktx`, and `room-compiler` via KSP), Hilt, WorkManager, and DataStore for settings. Use latest stable versions.

**Requesting the permission in Compose:**

```kotlin
val launcher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
) { granted -> if (granted) viewModel.importContacts() }

Button(onClick = { launcher.launch(Manifest.permission.READ_CONTACTS) }) {
    Text("Allow contacts")
}
```

`importContacts()` calls `ContactsReader(contentResolver).readAll()` on `Dispatchers.IO`, then `contactDao.insertAll(...)`. Duplicates are ignored because `phone` is a unique index.

**Package layout:**

```
com.example.khata/
  data/          KhataData.kt (split later into entities, dao, KhataDb, ContactsReader)
  domain/        repositories, small use cases
  ui/
    home/  add/  contacts/  ledger/  reports/  settings/
    components/  theme/
  KhataApp.kt    Application class, builds the database
  MainActivity.kt   NavHost
```

---

## 3. Build order

1. New Compose project, add dependencies, drop in `KhataData.kt`, get it compiling.
2. Contacts permission plus import into Room. Show the list on the Contacts screen.
3. Add-entry sheet: amount, type, contact, category, note, date. Save to Room.
4. Contact ledger screen with running balance.
5. Home screen: month total, you'll get / you owe, recent entries.
6. Reports: category totals, monthly trend, budgets.
7. Reminders (WhatsApp/SMS intent), recurring entries via WorkManager, CSV export, app lock.

## 4. Rules worth keeping from day one

- Store money as integer paise. Format only at the UI edge.
- Save the contact's name and number on each entry as a snapshot, so history survives a rename or deletion.
- Identify contacts by normalized phone number, not by Android's contact ID.
- Keep it offline-first. Add cloud backup later, and only if you need it.
- Skip auto-reading bank SMS for now. Google Play restricts the SMS permission, so it would block a Play Store release.

---

## 5. Pay button (UPI)

Shows on a contact's ledger when you owe them (balance below zero).

**Flow**

1. Tap **Pay ₹X**. X is the amount you owe (`amountYouOwePaise(balance)`), editable before paying.
2. First time only: the contact has no UPI ID yet, so ask for it. Let the user paste it, or scan the contact's UPI QR (parse `pa=` from the `upi://pay?...` string) and save it on the contact.
3. Show the UPI apps installed on the phone (`UpiPay.installedApps`) in a small picker, or use the system chooser.
4. Open the chosen app with payee and amount prefilled (`UpiPay.payIntent`).
5. On return, ask "Did the payment go through?" with Yes / No. On Yes, save a **Gave** entry for that amount, which brings the balance back toward zero. Don't rely on the app's response alone (`UpiPay.parseResult` returns null for many apps).
6. If the app refuses the prefilled payment, fall back: copy the UPI ID and amount to the clipboard, open the app (`UpiPay.openAppOnly`), and show a hint to paste.

**Manifest** (needed to detect UPI apps on Android 11+): see the `<queries>` block at the top of `UpiPay.kt`.

**Design prompt**

> Add a "Pay" flow to the Contact ledger screen. When the balance is negative, show a filled "Pay ₹1,250" button under the balance. Tapping it opens a bottom sheet: editable amount, the contact's UPI ID (with an "Add UPI ID" state that offers Paste and Scan QR), and a row of installed payment apps as icon buttons with labels. After the user returns from the payment app, show a confirmation sheet: "Did the payment of ₹1,250 to Rahul go through?" with Yes and No buttons. Include the failure state with "Open app and paste manually".
