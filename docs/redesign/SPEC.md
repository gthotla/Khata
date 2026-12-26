# Khata redesign: complete build spec

For the coding agent that implements this. Read all of it before the first edit, then work through section 12 in order.

The app is `com.example.khata` in this repository. Every class, function and file named here exists today unless it is marked **new**.

---

## 1. How to use this folder

| Path | What it is |
|---|---|
| `docs/redesign/SPEC.md` | This file. Behaviour, data, copy, order of work. |
| `docs/redesign/html/<Name>.html` | **Exact markup of every screen.** Every size, gap, radius, weight and colour name is inline. Open in a browser. |
| `docs/redesign/html/tokens.css` | The colour values behind the names, light and dark. |
| `docs/redesign/screens/Light-<Name>.png`, `Dark-<Name>.png` | Picture of every screen, 390 wide at 2x. |
| `docs/redesign/assets/icons/ic_k_*.xml` | All 55 icons as Android vectors. Copy, do not redraw. |
| `docs/redesign/assets/ic_*.xml` | Launcher icon, notification icon, ₹ mark. |

**Units.** The designs are 390 wide. 1 CSS px is 1 dp. For text, 1 px is 1 sp. `letter-spacing: -0.035em` is `(-0.035).em`. `line-height: 1.35` is `lineHeight = 1.35.em`.

**When sources disagree:** for looks, the HTML wins. For behaviour, data and copy rules, this file wins. For money rules, `AGENTS.md` wins.

The Settings markup always shows "Light" selected. In the app, the saved choice is selected.

**Sample data is not app data.** Rahul Sharma, ₹34,850, December 2026 and so on show the layout. Never hard-code them.

### Do not

1. Do not invent a layout, colour, icon, label or animation. If a state has no picture, section 8 tells you which component to reuse.
2. Do not use purple, indigo or any accent colour. The app is black, white and grey. Green and red are for money only.
3. Do not leave any Material default showing: no FAB, no `AlertDialog`, no Material `DatePicker` or `TimePicker`, no `NavigationBar`, no elevation shadows, no tonal tints, no `OutlinedTextField`.
4. Do not store or calculate money as `Float` or `Double`. Paise in `Long`, always.
5. Do not add network calls, analytics, the `INTERNET` permission or any SMS permission.
6. Do not change the database file name `khata.db`, table names, column names or the `applicationId`. People's data must survive the update.
7. Do not delete or weaken an existing test to make a build pass.
8. Do not trust a UPI app's return value. The person confirms every payment.
9. Do not add backup, restore or export of the database. They are not in the current code and not part of this work.
10. Do not touch signing keys, `keystore.properties` or passwords.
11. Do not put an AI tool's name in commits, pull requests or release notes. No co-author lines.

---

## 2. What is changing, in one page

- New look: black header area, white (or near-black) sheet over it, very large numbers, one font.
- The floating + button and all pop-up dialogs go. Adding and editing become full screens. Short choices become bottom sheets.
- Settings stops being one long page. Budget, accounts, categories, monthly entries, widgets and About get their own pages.
- New opening animation: the ₹ draws itself, then becomes a lock.
- New PDF, photo and contact statement.
- New widgets, launcher icon and notification icon.
- Fifteen data and logic fixes (section 9).

---

## 3. Colours

Replace the contents of `ui/theme/Kinetic.kt` with a **new** file `ui/theme/KhataColors.kt`, then delete `Kinetic.kt` once nothing uses it.

| Name | Light | Dark | Used for |
|---|---|---|---|
| `heroBg` | `#000000` | `#000000` | Header area. Black in both themes |
| `onHero` | `#FFFFFF` | `#FFFFFF` | Text and icons on the header |
| `onHeroMuted` | `#B4B4B4` | `#ABABAB` | Secondary text on the header |
| `heroControl` | `#2A2A2A` | `#262626` | Round buttons, pills, search, cards on the header |
| `heroTrack` | `#3D3D3D` | `#3A3A3A` | Empty part of a bar on the header |
| `heroBarSecond` | `#757575` | `#757575` | "Lent" part of the split bar |
| `heroPrimary` | `#FFFFFF` | `#FFFFFF` | Main pill on the header |
| `onHeroPrimary` | `#000000` | `#000000` | Text on that pill |
| `onHeroDebit` | `#FF6B70` | `#FF6B70` | Red on the header (over budget, failed unlock) |
| `onHeroCredit` | `#3DD17F` | `#3DD17F` | Green on the header (exports only) |
| `sheet` | `#FFFFFF` | `#171717` | Sheet, bottom bar, bottom sheets |
| `ink` | `#000000` | `#FFFFFF` | Main text |
| `muted` | `#5E5E5E` | `#ABABAB` | Secondary text |
| `line` | `#E8E8E8` | `#333333` | Hairlines, unselected card outline, empty bars |
| `soft` | `#F3F3F3` | `#292929` | Avatars, chips, secondary buttons |
| `fieldBorder` | `#8A8A8A` | `#7A7A7A` | Text field outline, sheet handle |
| `switchOff` | `#A6A6A6` | `#5C5C5C` | Switch when off, disabled arrow |
| `primary` | `#000000` | `#FFFFFF` | Main button, selected chip |
| `onPrimary` | `#FFFFFF` | `#000000` | Text on those |
| `credit` | `#0A7A3E` | `#3DD17F` | Money coming to you |
| `debit` | `#C8102E` | `#FF6B70` | Money you owe, delete |

Scrim behind bottom sheets: black at 62%, both themes.

```kotlin
@Immutable data class KhataColors(val heroBg: Color, val onHero: Color, /* …all names above… */ val credit: Color, val debit: Color)
val LocalKhataColors = staticCompositionLocalOf<KhataColors> { error("KhataTheme missing") }
object Khata { val colors: KhataColors @Composable @ReadOnlyComposable get() = LocalKhataColors.current }
```

`KhataTheme(dark)` provides these. Also map the Material scheme so nothing falls back to purple: `primary = primary`, `onPrimary = onPrimary`, `background`, `surface` and every `surfaceContainer*` = `sheet`, `onBackground` and `onSurface` = `ink`, `onSurfaceVariant` = `muted`, `outline` = `fieldBorder`, `outlineVariant` = `line`, `error` = `debit`, `surfaceTint` = transparent, `secondaryContainer` and `primaryContainer` = `soft`.

**Colour rules for amounts**

| Where | Money out (expense, gave) | Money in (got) |
|---|---|---|
| Entry rows on Home, History, Ledger | `ink`, with − | `credit`, with + |
| "You'll get" total, "Owes you" text | – | `credit`, no sign |
| "You owe" total and text | `debit`, no sign | – |

Never show meaning by colour alone. A sign or words always go with it.

---

## 4. Type

**Font:** Hanken Grotesk, SIL Open Font License. One variable file, about 130 KB.

1. Get `HankenGrotesk[wght].ttf` and `OFL.txt` from `https://github.com/google/fonts/tree/main/ofl/hankengrotesk`.
2. Save as `app/src/main/res/font/hanken_grotesk.ttf` and `licenses/HankenGrotesk-OFL.txt`.
3. Do **not** use the downloadable Google Fonts provider. The app must work offline from first launch.

```kotlin
@OptIn(ExperimentalTextApi::class)
private fun hg(w: Int) = Font(R.font.hanken_grotesk, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
val Hanken = FontFamily(hg(400), hg(500), hg(600), hg(700))
```

Digits in this font are already all the same width, so numbers line up. No `tnum` setting is needed.

### The ₹ sign: read this

**Hanken Grotesk has no ₹ glyph.** Left alone, Android picks a fallback, sometimes at the wrong weight. Handle it in one place:

```kotlin
/** Gives every ₹ the system font at the same weight as the digits beside it. */
fun rupeeText(s: String, weight: FontWeight): AnnotatedString = buildAnnotatedString {
    s.forEach { ch -> if (ch == '₹') withStyle(SpanStyle(fontFamily = FontFamily.SansSerif, fontWeight = weight)) { append(ch) } else append(ch) }
}
```

- Every amount goes through a **new** composable `MoneyText(text, style, color)` that calls this. Amount inputs do it inside their `VisualTransformation`.
- The shape will differ slightly from the pictures, which were made on a computer with another fallback font. Size, weight and position must match.
- On `Canvas` (PDF, photo), draw ₹ with `Typeface.create(Typeface.SANS_SERIF, 600, false)` on API 28+, `Typeface.create("sans-serif-medium", Typeface.NORMAL)` below, then advance by its measured width.
- The app mark, launcher icon and opening animation use the drawn ₹ shape from `assets/`, never text.

### Styles

| Style | Size | Weight | Spacing | Line height | Used for |
|---|---|---|---|---|---|
| `hero88` | 88 | 600 | −0.035em | 1.0 | Pay amount |
| `hero80` | 80 | 600 | −0.035em | 1.0 | Home total, entry amount, budget, monthly amount |
| `hero72` | 72 | 600 | −0.035em | 1.0 | Reports, Contacts, Ledger, Accounts totals |
| `title40` | 40 | 700 | −0.02em | 1.1 | Page titles |
| `title36` | 36 | 700 | −0.02em | 1.1 | Name on a ledger, "Did it go through?" |
| `total32` | 32 | 600 | −0.03em | 1.15 | You'll get / You owe on Home |
| `sheet24` | 24 | 700 | −0.02em | 1.2 | Bottom sheet titles, "Pay Amit Verma" |
| `empty22` | 22 | 700 | −0.02em | 1.35 | Empty state titles |
| `bar20` | 20 | 700 | −0.02em | 1.1 | "Khata", month title, "Contacts" |
| `name19` | 19 | 600 | 0 | 1.35 | Names in Contacts, preview card names |
| `row17` | 17 | 500 | 0 | 1.35 | List titles, field text |
| `amount17` | 17 | 600 | 0 | 1.35 | List amounts, button text |
| `body16` | 16 | 400 | 0 | 1.35 | Explanations. 600 for pills |
| `section16` | 16 | 700 | 0 | 1.35 | Section headings |
| `label15` | 15 | 500 | 0 | 1.35 | Links, chips (600), bar captions |
| `label14` | 14 | 400 | 0 | 1.35 | Field labels, second lines |
| `nav13` | 13 | 500, selected 600 | 0 | 1.35 | Bottom bar, chart labels |

Set `includeFontPadding = false` and `LineHeightStyle(Center, Trim.None)`.

**Big numbers must always fit on one line.** Measure with `TextMeasurer`. If the number is wider than the space, step the size down by 2 sp until it fits, minimum 36. Check with ₹99,99,999.99. Never wrap, never cut, never use "…" on an amount.

**Large font setting.** Text follows the phone's font size. For styles 32 and up, cap the font scale at 1.3. Buttons and rows use `heightIn(min = …)`, not a fixed height. Names get one line with an ellipsis. Notes get one line in lists and wrap on their own screen.

---

## 5. Money and date formats

Keep `formatPaise` as it is. Add to `domain/Money.kt`:

```kotlin
/** "+₹3,500", "−₹700" (real minus sign, U+2212), "₹0". For rows. */
fun formatSigned(paise: Long): String = when { paise > 0 -> "+"; paise < 0 -> "−"; else -> "" } + formatPaise(kotlin.math.abs(paise))
```

Never show the "-" that `formatPaise` puts on negative values. Use `formatSigned`, or the absolute value with words.

| Thing | Format | Example |
|---|---|---|
| Entry date pill | Today / Yesterday / `EEE, d MMM`, then `h:mm a` | `Today, 4:51 PM`, `Wed, 23 Dec, 9:10 PM` |
| History group | Today / Yesterday / `EEE, d MMM`, add year if not this year | `Mon, 21 Dec` |
| Ledger row | `d MMM` | `25 Dec` |
| Month title | `MMMM yyyy` | `December 2026` |
| Range, same month | `5 to 25 Dec` | |
| Range, same year | `28 Nov to 25 Dec` | |
| Range, across years | `28 Dec 2026 to 4 Jan 2027` | |
| Chart value | under 1,000 whole; under 1,00,000 `34.9k`; above `1.2L` | |
| Percent | whole number, rounded half up | `69%` |

Use the word "to" in ranges, never a dash. Update `formatRangeLabel`, its callers and its tests. Dates use `java.time` (`LocalDate`, `ZoneId.systemDefault()`) in new code. Time zone and month name language: phone zone, `Locale.US` names, as today.

---

## 6. Layout and shared components

Put these in `ui/components/`, one small file each. Delete the old ones in `Common.kt` as they stop being used.

### Page frame

```
┌──────────────────────┐
│ hero  black          │  padding 20 left/right, 20 top (below status bar), gap 16
│                      │  bottom padding 24 + 28 hidden under the sheet
│╭────────────────────╮│  sheet overlaps the hero by 28
││ sheet              ││  top corners 28, padding 22 top, 20 sides, 24 bottom
││                    ││  gap between sections 26 (22 on form screens, 30 on Reports)
│╰────────────────────╯│
│ bottom bar (4 tabs)  │
└──────────────────────┘
```

- **`HeroPage(hero, sheet, bottomBar?)`**. Hero and sheet scroll together as one column. The bottom bar stays fixed.
- The sheet always reaches the bottom of the screen, even when short. Page background behind the hero is black, behind the sheet is `sheet`, so overscroll never shows a wrong colour.
- When a screen has a main button and the content is short, the button sits at the bottom of the sheet (`margin-top: auto` in the HTML). When the content is long, it comes after the content. Buttons are never hidden by the keyboard: use `imePadding()`.
- `enableEdgeToEdge()` in `MainActivity`. Status bar icons are always light, because the hero is always black. Navigation bar icons follow the theme. Hero gets `statusBarsPadding()`, bottom bar and sheets get `navigationBarsPadding()`.
- On screens wider than 600 dp, keep content at most 560 wide and centred. Backgrounds stay full width.

### Components

| Component | Exact look |
|---|---|
| `RoundIconButton` | 44 circle, `heroControl` on hero or `soft` on sheet, icon 21, stroke 1.8. Always has a content description |
| `HeroPill` | Height 44, min width 84, side padding 13, fully round, icon 18 + gap 6 + 16/600 text. `heroControl`, or `heroPrimary` for the first one |
| `MainButton` | Height 56, fully round, full width, 17/600. `primary`. Optional icon 20, gap 8 |
| `SoftButton` | Same, `soft` background, `ink` text |
| `DangerButton` | Same, `soft` background, `debit` text |
| `TextLink` | 15/500, underlined, underline 3 below the text, 44 high touch area |
| `Chip` | Height 44, fully round, 15/600, side padding 16 (13 when there are 4 filters in one row). Selected `primary`, otherwise `soft`. Gap 8, wraps |
| `Segmented` | Fully round track, padding 4, segments 44 high, 16/600. On hero: track `heroControl`, selected `heroPrimary`. On sheet: track `soft`, selected `primary` |
| `AccountTile` | Height 48 (52 on Pay), radius 14, outline 1 `line`; selected 2 `ink`. Emblem 22, gap 8, 15/600. Three share the width with gap 8. Four or more: a row that scrolls sideways, each at least 108 wide |
| `Avatar` | Circle 42 (46 in Contacts and entry, 56 on ledger), `soft` background, `ink` initials 14/600. Photo when there is one. **No coloured initials.** On hero: `heroPrimary` background, `onHeroPrimary` text |
| `Field` | Label 14 `muted`, gap 6, box 52 high, radius 12, outline 1 `fieldBorder`, padding 16, text 17. Focused: outline 2 `ink`. Error: outline 2 `debit` and 14 `debit` text below |
| `SearchBar` | Height 50, fully round, `heroControl`, icon 20, text 16 `onHero`, hint `onHeroMuted`. Clear X (44 touch) when there is text |
| `Bar` | Height 6, round ends, track `line` or `heroTrack` |
| `Toggle` | 52 × 30, padding 3, knob 24. On: `primary` with `onPrimary` knob. Off: `switchOff` with white knob. Touch area 44 high, 160 ms slide |
| `Stepper` | Minus and plus are 44 circles in `soft`, icon 18 stroke 2.2, value 17/600, min width 40. Disabled at the limits with `switchOff` icon |
| `NavRow` | Min height 48 in Settings, 56 elsewhere. Icon 22 or avatar 42, gap 14, title 17/500, second line 14 `muted`, chevron 18 `muted` |
| `KeyValueRow` | Min height 56, hairline below, key 16 `muted`, value 17/600 |
| `PreviewCard` | On hero, `heroControl`, radius 20, padding 16, emblem or avatar 48, name 19/600, line 15 `onHeroMuted`. Updates live while typing |
| `EmptyState` | Centred, circle 72 `soft` with icon 30, title 22/700, text 16 `muted`, optional button or link |
| `KhataSheet` | `ModalBottomSheet`, top corners 28, `sheet` colour, handle 36 × 4 `fieldBorder`, padding 12 top, 20 sides, 24 bottom, gap 20, `dragHandle = null` (draw our own), `tonalElevation = 0` |
| `Snack` | Replaces every Toast. Height 52, radius 14, background `ink`, text `sheet` 15/600, check icon 18. 20 from the sides, 12 above the bottom bar or button. 3 seconds, polite screen reader announcement |
| `BottomBar` | `sheet`, hairline on top, side padding 8. Tab: padding 10 top, 14 bottom, icon 22 in a pill (padding 4 × 18), gap 4, text 13. Selected: pill `soft`, stroke 2.2, `ink`. Otherwise `muted` |

**Icons:** copy `docs/redesign/assets/icons/*.xml` to `res/drawable/`. Tint with `Icon(tint = …)`. For the bolder stroke cases (2.0 to 3.0 in the HTML), draw the same path with that stroke width through a small `KhataIcon(name, size, stroke, tint)` composable. Remove `material-icons-extended` when nothing uses it.

**Bank emblems:** keep `AccountIcon` and `ACCOUNT_PRESETS` from `AccountIcons.kt` with their real bank colours. Only `AccountEditorContent`, `AccountEditorDialog` and `MonogramBadge` colours change: monogram is `ink` on `soft`.

**Motion:** screen changes fade in 180 ms, out 120 ms. No slides, bounces or number counting. Press feedback is the normal ripple in `ink` at 10%. If animations are turned off on the phone, everything switches instantly.

**Accessibility:** every touch target is at least 44 × 44. Icon-only buttons have labels (the `aria-label` in the HTML is the exact text). Toggles, chips and tiles report selected state. An entry row reads as one item: "Dinner at Toit, Rahul Sharma, Yesterday, you gave ₹3,200".

---

## 7. Navigation

| Route | Screen | HTML |
|---|---|---|
| `home` tab | Home | Home, New, Over |
| `history` tab | History | History, NoHist, NoMatch |
| `reports` tab | Reports | Reports, Range, NoRep |
| `settings` tab | Settings | Settings |
| `settings/contacts` | Contacts | Contacts, NoPeople |
| `ledger/{phone}` | Ledger | Ledger, Owe, Fresh, Settled |
| **new** `entry?type={type}&phone={phone}` | New entry | Add, Spend |
| **new** `entry/{id}` | Edit entry | Edit |
| **new** `contact/pick` | Choose contact | Pick |
| **new** `contact/new?select={bool}&phone={phone}` | New contact | Person |
| **new** `contact/{phone}/edit` | Edit contact | EditP |
| **new** `pay/{phone}` | Pay, then confirm | Pay, NoUpi, Paid |
| **new** `pay/{phone}/upi` | UPI ID | Upi |
| **new** `settings/budget` | Monthly budget | Budget |
| **new** `settings/accounts` | Accounts | Accs |
| **new** `settings/accounts/edit?id={id}` | Add or edit account | Account, EditA |
| **new** `settings/categories` | Categories | Cats |
| **new** `settings/categories/edit?name={name}` | New or edit category | Cat |
| **new** `settings/monthly` | Monthly entries | Rules |
| **new** `settings/monthly/edit?id={id}` | Monthly entry | Rule |
| **new** `settings/widgets` | Home screen widgets | Widgets |
| **new** `settings/about` | About | About |

Bottom sheets, not routes: When, Delete, Month, Dates, Menu, Export, Settle, Manual.

- The bottom bar shows only on the four tabs. Tab switching keeps each tab's scroll and filters: `saveState = true`, `restoreState = true`, `launchSingleTop = true`, `popUpTo("home")`.
- `Uri.encode` every phone and name in a route, as today. `+` breaks otherwise.
- Screens return results through `previousBackStackEntry.savedStateHandle`. `contact/pick` returns `pickedPhone`. The entry form keeps what was typed while picking.
- Back from a form with unsaved changes: open the confirm sheet "Leave without saving?", text "What you typed will be lost.", buttons "Leave" (danger) and "Keep editing". No changes: just go back.
- Widget taps still use the `open_ledger_phone` extra. With app lock on, unlock first, then open the ledger.
- Move the nav host out of `MainActivity.kt` into **new** `ui/KhataNav.kt`.

---

## 8. Screens

For each one: look at the HTML and both pictures, then follow the rules here. Text in quotes is exact.

### 8.1 Opening and lock (`Lock`, `Open`, `Nope`)

Always black, both themes. New file `ui/lock/OpeningScreen.kt`, drawn on a Compose `Canvas`.

**Stop the white flash first.** In `values/themes.xml`: `android:windowBackground` = `@android:color/black`. In **new** `values-v31/themes.xml` also set `android:windowSplashScreenBackground` to black and `android:windowSplashScreenAnimatedIcon` to a transparent drawable. The system splash is then plain black and runs straight into the animation.

**Geometry.** Canvas 190 × 228 dp showing a 200 × 240 drawing space. All white on black.

| Part | Shape |
|---|---|
| Shackle | path `M66 112V74a34 34 0 0 1 68 0v38`, stroke 14, no fill |
| Lock body | rounded rectangle x 38, y 98, 124 × 118, radius 32 |
| ₹ group | move to (100,157), scale .68, move by (−51,−63) |
| ₹ line 1, 2, 3 | rectangles 20,8.5 62×11 · 20,34.5 62×11 · 20,60.5 22×11 |
| ₹ curve | path `M39 14h3c31 0 31 52 0 52h-3`, stroke 11 |
| ₹ leg | path `M22 64l46 49`, stroke 12 |

The ₹ is drawn with `BlendMode.Difference` over the body, inside a layer with `CompositingStrategy.Offscreen` and a black backing. So it is white on black at first and black on the white lock after.

**Timing** in milliseconds from the first frame. Easing is `CubicBezierEasing(.3f, 0f, .1f, 1f)` and applies to each segment between key points, not to the whole track.

| Start | Length | What happens |
|---|---|---|
| 34 / 88 / 143 | 748 each | Lines 1, 2, 3 grow from the middle: width 0 → 1.94× at 30%, hold to 48%, settle to 1×. Line 3 goes to 5.45× and is shifted +20 right until it settles to 0 |
| 646 | 238 | Curve draws itself (ease in-out) |
| 850 | 170 | Leg draws itself (ease out) |
| 1156 | 340 | ₹ shrinks into place: from 37 up and 2× size, around point (100,157) |
| 1156 | 340 | Lock body grows from 0 to 1× from its centre |
| 1394 | 374 | Shackle: hidden and 6 up; at 45% visible and 22 up; at 80% 3 down; ends at 0 |
| 1700 | 204 | Whole lock dips 5 down at 40% and returns (ease out) |
| 1700 | 306 | Title rises 18 and fades in |
| 1782 | 306 | Second line does the same |

Total 2.1 seconds.

| Case | What to do |
|---|---|
| Lock on, cold start | Play it. When it ends, open the fingerprint prompt. Any tap skips to the end and opens the prompt at once |
| Lock on, returning after 30 s | No animation. Show the final frame, open the prompt at once |
| Lock off, cold start | Play only the ₹ drawing (to 1020 ms), then cross-fade to Home in 200 ms (`Open`) |
| Lock off, returning | Nothing. Straight to the app |
| Rotation, theme change | Never replay (`rememberSaveable`) |
| Animations off on the phone | Final frame straight away |

Load Home's data behind the animation, but never delay the app for it. Do not put app content under the lock in the view tree.

Copy: "Khata is locked" / "Confirm it's you to open your ledger" / button "Unlock" (60 high, white, fingerprint icon 24).

| Prompt result | Screen |
|---|---|
| Success | Home |
| Closed by the person | Normal locked screen |
| Closed after one or more failed scans | `Nope`: "That didn't match. Try again." in `onHeroDebit`, button "Try again" |
| Locked out | "Too many tries. Wait 30 seconds." same style |

See B13 for the fallback when fingerprints were removed from the phone.

### 8.2 Home (`Home`, `New`, `Over`)

**Hero:** "Khata" and the contacts button. "Spent in {month}", total of EXPENSE entries this month. Budget bar with "69% of ₹50,000" left, "₹15,150 left" right. Pills "Expense", "You gave", "You got" open `entry` with that type.

- Over budget (`Over`): bar full and red, right text "₹2,400 over" in `onHeroDebit`.
- Budget 0: hide the bar. Show the link "Set a monthly budget", which opens `settings/budget`.

**Sheet, in order**

1. **"You'll get · 3 people"** and **"You owe · 1 person"**. "person" for 1. When it is 0, show "You'll get" and ₹0 in `ink`. Both open Contacts with that filter. Hide this block when there are no entries with people.
2. **First-run card** (`New`) when there are no contacts and no entries with people: "Track money with people", "Bring in your contacts to see who owes who. Khata never uploads them." Buttons "Allow contacts" and "Add one".
3. **Accounts**, link "Add". All accounts, three across, scroll sideways when more. Tap opens that account's edit page. A negative balance shows as "−₹500" in `debit`.
4. **Open balances**, link "See all". Two rows: the person who owes you most, and the person you owe most. If one side is empty, show the top two of the other. Owes you: "Remind". You owe: "Pay". Hide when all are settled.
5. **Recent**, link "See all" → History. Latest 6. Empty: "No entries yet", "Tap Expense above to add your first one".

**Entry row**, shared with History (`EntryRow`):

| Part | Expense | With a person |
|---|---|---|
| Circle | Category icon | Initials or photo |
| Title | Note, or category if there is no note | Note, or "You gave" / "You got" |
| Second line | Category | Person's name |
| Amount | "−₹2,340" `ink` | Gave "−₹700" `ink`, got "+₹2,000" `credit` |
| Tap | Edit entry | That ledger |

On Home the second line adds " · Today", " · Yesterday" or " · 23 Dec". History does not, because the group says it.

### 8.3 New entry (`Add`, `Spend`, `When`)

Replaces `AddEntrySheet`. New file `ui/add/EntryScreen.kt`. Reuse `AddEntryViewModel.save`.

**Hero:** title, close X, type switch, amount, date pill.

- **Amount** is a text field with the phone's decimal keyboard, focused on open for a new entry. Shows "₹0" in `onHeroMuted` when empty. Groups as you type ("₹12,34,567.5"). Filter with `sanitizeAmountInput`, read with `parseRupeesToPaise`.
- **Date pill** opens `When`.

**Sheet**

| Row | Rules |
|---|---|
| Person | Label "With" (gave, got) or "With, optional" (expense). Nobody: person-plus icon, "No one" (expense) or "Choose a person". Link "Choose" or "Change". When an optional person is set, a 44 X clears it |
| Account | "Paid from"; for You got, "Received in". Default: first account |
| Category | One chip per category, label is the text before " & ". Order: the five defaults, then others by name, "General" last. If the entry's category is not in the list (for example "Settlement"), show it first as a chip. Default: Food & Dining for expense, General otherwise. Changing type changes the category only if the person has not picked one |
| Note | Field, one line, 120 characters at most |
| Split equally | "Divide this between people". Hidden for You got. On: stepper "People, including you", 2 to 20, starts at 2, plus the result box |

**Split result box and what is saved.** `a` amount in paise, `n` people, `own = a / n` whole division.

| Case | Saved | Box text |
|---|---|---|
| Expense, no person | EXPENSE `own` | "Only your share, ₹600, will be saved" |
| Expense + person, n = 2 | EXPENSE `own`, GAVE `a − own` | "Your share is ₹600. Rahul owes you ₹600." |
| Expense + person, n > 2 | EXPENSE `own`, GAVE `own` | "Your share is ₹600. Rahul owes you ₹600. The other ₹1,200 is not saved." |
| You gave + person | EXPENSE `own`, GAVE `a − own` | "Your share is ₹600. Rahul owes you ₹1,800." |

These are today's results in `save()`. Keep them, including the "(Split ÷n)" note ending. Only the box, which tells people what happens, is new. If `own` is 0, save is off.

**Save button:** "Save ₹700"; "Save ₹600" when only your share is saved. With no amount it reads "Save", `soft` background, `muted` text, and cannot be tapped. If a person is needed and missing, tapping scrolls to that row and shows "Pick who you gave it to." or "Pick who you got it from." in `debit`. Block double taps while saving. After saving, go back and show "Entry saved".

**`When` sheet:** our own month grid, Monday first, 44 cells, today has a thin ring, chosen day filled. Hour (1 to 12) and minute (0 to 59) fields, AM/PM. Out of range input is corrected on leaving the field. Future dates are allowed. Uses `LocalDateTime`. "Done" applies, swiping down cancels.

### 8.4 Edit entry (`Edit`, `Delete`)

Same screen, title "Edit entry", trash button, "Save changes". The amount is not focused on open.

- No split controls. If `isSplit`, show the line "This entry came from a split" and keep `isSplit = true`.
- Type can change. If it becomes You gave or You got, a person is needed.
- `Delete` sheet: "Delete this entry?" / "₹4,800, Birthday dinner split. Balances update straight away and this cannot be undone." / "Delete entry" / "Keep it". After: go back, "Entry deleted".

### 8.5 Choose contact and New contact (`Pick`, `Person`)

- **Recent:** up to 5 with `lastActivityAt > 0`, newest first, with "Owes you / You owe / Settled" and amount. **Phone contacts:** everyone else, by name. The current choice has the 2 outline and check.
- Tapping a card picks it and goes back at once. Search filters both groups by name or digits.
- Sync button asks for the contacts permission if needed. After: "Synced 214 contacts" or "No contacts found on this phone".
- Permission refused: "Contacts are off. You can still add people here." Refused for good: the same with a "Phone settings" action.
- No contacts at all: the `NoPeople` empty state.
- **New contact:** Name and Phone number are required, UPI ID optional. The hero card updates as you type ("New contact" and "Phone number" before that). Button is "Add and select" from an entry, "Add contact" otherwise.
- Errors: "Enter a name." / "Enter a phone number with at least 7 digits." / "This doesn't look like a UPI ID. Example: name@bank". If the number exists: "You already have this number as Rahul Sharma." with a link "Open". Never overwrite that contact.
- From Contacts, adding opens the new ledger with "Nisha Kapoor added" (`Fresh`).

### 8.6 History (`History`, `NoHist`, `NoMatch`)

Hero: title, "Add" pill (opens an expense), search. Filters "All", "Expenses", "Gave", "Got".

- Grouped by day. Right side of each heading: "₹3,040 out", the sum of expense and gave that day. Hide when 0.
- Search looks in note, category, person name and amount digits. Ignore case. Wait 150 ms after typing. Search and filter work together.
- Use a lazy list with entry ids as keys. Must scroll smoothly with 5,000 entries.
- No entries at all: `NoHist`, no search or filters. No match: `NoMatch` with "No matches for “petrol”". A filter with no results and no search: "No entries here", "Try another filter.", link "Show all".

### 8.7 Reports (`Reports`, `Range`, `NoRep`, `Month`, `Dates`)

**Hero:** previous, period title with down arrow, next. "Total outflow" = expense + gave. Split bar: personal white, lent grey, 3 gap, 12 high. If one is 0, one full bar. "Personal ₹34,850", "Lent ₹17,700".

- Next is disabled (`switchOff` icon) on the current month. Back limit is the month of the oldest entry.
- For dates (`Range`): no arrows, and an X "Back to this month".

**Sheet**

1. "Recovered from friends", total of got, `credit`.
2. **Where it went.** Biggest first. In a month, if the category has a limit: "of ₹14,000", bar is spent ÷ limit, `debit` when over. No limit, or a date range: "36%" of personal spending, bar relative to the biggest category.
3. **Six months.** Personal spending. Selected month `ink`, others `line`. Tallest bar 96. Months with 0 get a 4 high bar. Tap a bar to open that month. In a range the last bar is the current month.
4. **By account.** Emblem 36, name, "In ₹5,500", total out on the right.
5. **Top people.** Four by gave + got. "Gave ₹8,400 · Got ₹2,000". Tap opens the ledger.
6. "Share PDF" and "Share photo". While working, that button shows "Preparing…" and both are off.

Sections with nothing in them are hidden. Nothing in the period: `NoRep`.

**Choose period sheet:** Month / Dates. Month: year arrows and 12 months; future months are off (`switchOff` text). Dates: "7 days", "30 days", "This year", From and To tiles, month grid with the range shaded `soft`. First tap sets From and moves to To. If To is before From, swap. Button says what it will show: "Show December 2026", "Show 5 to 25 Dec".

### 8.8 Contacts (`Contacts`, `NoPeople`)

Hero: back, "Contacts", add. "Overall you are owed ₹10,700", or "Overall you owe", or "All settled" with ₹0. Below: "₹14,200 to collect, ₹3,500 to pay". Search.

Filters with counts: "All 5", "Owe me 3", "I owe 1", "Settled 1".

- The list is contacts **plus** people who have entries but no contact row (B5).
- "Settled" means at least one entry and a balance of 0. People with no entries are only under All and read "No entries".
- Order: open balances by size, then settled, then no entries by name.
- Row: avatar 46, name 19/600, status line in its colour, call button, then "Remind" or "Pay". No buttons for settled or no entries.
- Bottom link "Sync phone contacts". Lazy list.

### 8.9 Ledger (`Ledger`, `Owe`, `Fresh`, `Settled`, `Menu`, `Export`, `Settle`)

| Balance | Label | Hero actions |
|---|---|---|
| They owe you | "Owes you" | Pills "Remind", "Settle", "Export" |
| You owe | "You owe" | White button "Settle via UPI", pills "Message", "Mark settled", "Export" |
| 0 with entries | "Settled up" | "Export" |
| No entries | "Nothing between you yet" | None |

- Entries grouped by month, newest first. Each row: arrow up (gave) or down (got), note, "25 Dec · Cash", signed amount, and the balance after it: "Balance ₹6,400", "You owe ₹3,500" or "Settled up". Work it out oldest to newest, by time then id.
- EXPENSE rows for this person show their category icon and "· Your expense". They do not change the balance.
- Tap a row to edit it.
- "You gave" and "You got" stay fixed at the bottom and open `entry` with this person set.
- Call uses `dialPhoneSafe`. Remind and Message use `sendPaymentReminder` with the texts the app has today, first name only.

**Menu:** "Send a reminder" (only when the balance is not 0), "Share statement", "Edit contact", "Remove contact".

**Someone whose contact was removed:** name and number come from the newest entry. The menu shows "Add to contacts" instead of Edit and Remove.

**Settle:** "Mark as settled?" / "Records ₹6,400 received from Rahul Sharma today. The balance becomes zero." When you owe: "Records ₹3,500 paid to Amit Verma today. …". "Received in" or "Paid from" with account tiles. "Record ₹6,400" / "Not now". After: "Settled with Rahul Sharma".

**Export:** PDF (8.13) or plain text (today's `statement()` text).

**Edit contact (`EditP`):** name, UPI ID. The number is read-only: "The number ties this ledger together, so it stays fixed". Past entries keep the old name on record, but screens show the current name.

### 8.10 Pay with UPI (`Pay`, `Upi`, `NoUpi`, `Manual`, `Paid`)

Replaces `PaySheet`. New folder `ui/pay/`. Keep `installedUpiApps`, `resolveBestUpiIntent`, `parseUpiId`, `suggestedMobileVpas`, `mobileVpa` and the `<queries>` in the manifest.

**Pay**

- Amount can be edited, starts at the full debt. Line under it: "Full amount you owe", "Part of the ₹3,500 you owe", or "₹500 more than you owe".
- UPI ID, first one that exists: saved ("Saved UPI ID"), found in the phone's contact ("UPI ID from contacts"), number@upi ("Guess from the phone number"). None: "Add a UPI ID", link "Add", and the main button becomes "Add a UPI ID".
- "From": every account except cash. First bank is chosen. If there is only cash, show it.
- "Pay with": **the real icons from the phone**, 60 × 60, corners 16, four per row. Selected: 3 gap ring, 2 `ink` ring, check badge. Never ship copied brand logos. The ones in the HTML only stand in for them. Order: apps that open `upi://` first, then the order in `KNOWN_UPI_PACKAGES`. Last tile "Other apps" opens the system chooser.
- Remember the last app used (`Prefs.LAST_UPI_APP`, **new**) and select it next time.
- Button: "Pay ₹3,500 with Google Pay", under it "Opens Google Pay with the details filled in".
- App cannot take the details: `Manual` sheet. Copy the 10-digit number, show the three steps, "Open CRED".
- No UPI apps: `NoUpi`, each value has a copy button. After copying: "Copied".

**UPI ID (`Upi`):** checks with `parseUpiId`, which also reads `upi://` links. Shows IDs found in the phone's contact, then six guesses with "These are guesses. Check that your UPI app shows the right name before you pay." "Use this UPI ID" saves it to the contact.

**Paid:** shown every time the person comes back from the UPI app, whatever it returned. It is a state inside `pay/{phone}`, saved with `rememberSaveable`, because Android may close Khata while the UPI app is open. "Did it go through?" with amount, person, account and "Balance after". "Yes, record it" saves through `recordPayment`, goes to the ledger and shows "₹3,500 to Amit Verma recorded". "No, it did not" goes back to Pay and saves nothing. Back does the same as No.

### 8.11 Settings and its pages

**Settings:** hero card "Contacts and balances", "5 saved". Rows:

| Row | Second line | Opens |
|---|---|---|
| Monthly budget | "₹50,000" or "Not set" | `Budget` |
| Accounts and sources | "3 added" | `Accs` |
| Categories and budgets | "6 categories" | `Cats` |
| Monthly entries | "1 active" or "None yet" | `Rules` |
| Biometric lock | "Fingerprint or face" | Toggle |
| Daily reminder | "Pending balances, once a day" | Toggle |
| Appearance | System / Light / Dark | Applies at once |
| Home screen widgets | "Balances, Who you owe" | `Widgets` |
| About Khata | "Version {name}, stored on this phone" | `About` |

- Turning the lock on asks for a fingerprint first. Not available: stays off, "Set up a fingerprint or face in phone settings first".
- Turning the reminder on asks for the notification permission on Android 13+. Refused: stays off, "Notifications are off for Khata", action "Phone settings".

**Budget:** editable amount, chips ₹25,000, ₹40,000, ₹50,000. Spent this month, left to spend (or "Over by"), last month. 0 means no budget.

**Accounts:** total of all accounts. Row: emblem, name, "Started at ₹64,900", balance. Note at the end as in the HTML.

**Add / edit account (`Account`, `EditA`):** pick a bank (first six presets, "Show all" shows all 21), type, name, starting balance. Picking a bank fills the name and type. Preview updates live. Starting balance may be negative (credit card): allow a leading −. Errors: "Enter a name." and "You already have an account called SBI Bank."

**Categories:** "₹45,000 a month across 5 limits", or "No monthly limits yet". Row: icon, name, "₹14,000 a month" or "No monthly limit".

**Category (`Cat`):** title "New category" or "Edit category". Name, 15 icons, optional limit. General cannot be renamed or deleted: its name field is read-only and there is no trash. Error: "You already have a category called Health."

**Monthly entries:** row with note, "Housing & Rent · Union Bank", amount, "Day 23". Box: "Nothing is due today", "Next one: 23 January", link "Check now". When something is due: "1 entry is due", "Tap to add it now", link "Add now". After: "1 entry added". No rules: empty state with repeat icon, "No monthly entries", "Add rent, salary or bills once and Khata adds them each month."

**Monthly entry (`Rule`):** same form as an entry, plus "Day of the month" 1 to 28. New one titled "New monthly entry", button "Add monthly entry". If today is on or after that day when it is created, ask with the confirm sheet: "Add this month's too?" / "Day 23 has passed for December." / "Add it now" / "Start next month". "Start next month" stores this month in `lastPostedMonth`.

**Widgets page:** live look of both widgets. Buttons call the `requestPinAppWidget` code from today's Settings. Not supported: "Long-press your home screen, tap Widgets, then pick Khata."

**About:** ₹ mark, "Version {versionName}", rows and text as in the HTML. Read the version from `PackageManager`, not a fixed string.

### 8.12 Confirm sheets with no picture

All use the `Delete` layout: title, text, danger button, then the safe button in `primary`.

| Action | Title | Text | Buttons |
|---|---|---|---|
| Remove contact | "Remove Rahul Sharma?" | "Your entries with Rahul are kept and still count. You can add this contact again later." | "Remove contact" / "Keep contact" |
| Delete account | "Delete SBI Bank?" | "Entries that used SBI Bank are kept, but this balance leaves your total. This cannot be undone." | "Delete account" / "Keep it" |
| Account used by a monthly entry | "SBI Bank is in use" | "1 monthly entry uses this account. Change that first." | "Open monthly entries" (primary) / "Not now" (soft) |
| Delete category | "Delete Health?" | "Past entries keep the name Health. You can't pick it for new ones." | "Delete category" / "Keep it" |
| Delete monthly entry | "Stop this monthly entry?" | "₹12,000, Monthly rent. Entries already added stay." | "Delete monthly entry" / "Keep it" |

The trash button is hidden when only one account is left.

### 8.13 Exported files (`Export-Pdf-1`, `Export-Pdf-2`, `Export-Photo`, `Export-Statement`)

Rewrite the drawing in `domain/ExportUtils.kt`. Split it: `ReportPdf.kt`, `ReportPhoto.kt`, `StatementPdf.kt`, `ExportCanvas.kt` (shared text, ₹, bars, emblems). **Exports are always light**, whatever the theme.

- PDF is A4, 595 × 842 points. 1 px in the HTML is 1 point. Photo is 540 wide, drawn at 2x (1080 px), height follows the content.
- Fonts: `ResourcesCompat.getFont(ctx, R.font.hanken_grotesk)` with `paint.fontVariationSettings = "'wght' 600"` and so on. ₹ as in section 4.
- PDF colours: black, white, `#5E5E5E` muted, `#E3E3E3` lines, `#B4B4B4` muted on black, `#0A7A3E` in, `#C8102E` lent.
- **Page 1:** summary, split bar, categories, accounts, people. If something does not fit above the footer, move whole sections to the next page. Never shrink or cut.
- **All entries:** a row's text is one line, cut with "…". Start a new page when the next row would pass 60 above the bottom; repeat the table heading. Totals only on the last page.
- **Footer:** "Khata monthly report, December 2026" and "Page 1 of 2". Count the pages before drawing.
- **Statement:** all entries for that person, running balance, "Owes you, +91…", "You owe, +91…" or "Settled up, +91…".
- Percentages in one list must add up to 100 (give the leftover to the largest).
- Work off the main thread. File names: `khata-report-December-2026.pdf`, `.png`, `khata-statement-Rahul-Sharma.pdf`. Share through the existing `FileProvider`. Clear old exports from the cache folder first.
- Failure: "Couldn't make the file. Try again."

### 8.14 Widgets, icons, notification

- **Widgets:** same two providers and ids where possible. Background `sheet`, corners 24 (`@android:dimen/system_app_widget_background_radius` on API 31+), padding 16. Put the colours in `values/colors.xml` and `values-night/colors.xml`. Widgets cannot use our font: use `sans-serif-medium` for numbers and `sans-serif` for labels.
- **Balances:** "You'll get" and "You owe" totals, a line, first three accounts with emblem 16, name 12, amount 15. **Who you owe:** total, a line, top two people with initials. Nobody: check icon and "All settled. You owe nothing."
- Tapping opens the app; tapping a person opens that ledger, as today. Rename the labels to "Khata Balances" and "Khata Who you owe". Keep the class names, or widgets already on people's phones will vanish.
- **Privacy:** with app lock on, widgets still show amounts, as today. Say so under the buttons on the Widgets page: "Widgets show amounts even when Khata is locked."
- **Launcher icon:** copy `ic_launcher_background.xml` and `ic_launcher_foreground.xml` from `assets/`. Use the same art in `drawable/ic_launcher.xml`. Keep the monochrome layer.
- **Notification:** `ic_stat_khata.xml` from `assets/`, colour black. Text stays as it is. Tapping it opens Contacts.

---

## 9. Data and logic changes

The database stays at **version 5**. Nothing here needs a new column. If you find you do need one, stop and ask.

| # | Problem today | Change |
|---|---|---|
| B1 | Default categories are put back every time the entry form opens, so deleted ones return. Two screens can also add the default accounts twice at the same moment | **New** `data/Seeder.kt`: `suspend fun seedOnce(db, settings)` behind a `Mutex`, inside `withTransaction`. Runs from `KhataApp.onCreate`. If `Prefs.SEEDED` (**new** boolean) is not set: add categories only when the table is empty, add accounts only when there are none, then set it. Remove seeding from `AddEntryViewModel`, `HomeViewModel`, `SettingsViewModel`, `PayViewModel`, `KhataWidgets` and `AppModule.seedCategories` |
| B2 | Two accounts can share a name, and both then count the same entries | Block names that match an existing one, ignoring case and outer spaces, in add and rename. In `seedOnce`, remove extra accounts with the same name only when their starting balance is 0, keeping one |
| B3 | Editing an entry after its contact was removed wipes the saved name and number (breaks money rule 4) | In `save()` for edits: if the person did not change and there is no contact row, keep the old `contactNameSnap` and `contactPhoneSnap` |
| B4 | Home keeps showing last month after midnight on the 1st | Month bounds become a flow that updates on resume and at the next midnight. Use it with `flatMapLatest`. Same for "Today" and "Yesterday" |
| B5 | People whose contact was removed show as a phone number on Home, and are missing from Contacts totals, so the two screens disagree | **New** DAO query for the newest name and number per phone from entries. **New** `domain/People.kt`: `mergePeople(contacts, balances, snapshots): List<PersonRow>`, used by Home, Contacts, Reports, widgets and Ledger. One source for every total |
| B6 | "Settle" always records Cash, and does nothing for a removed contact | `settleAll(accountName)`; fall back to the saved name and number |
| B7 | Room falls back to deleting everything if an update is missing a migration | Replace `fallbackToDestructiveMigration()` with `fallbackToDestructiveMigrationFrom(1, 2)` |
| B8 | `DailyWorker` opens a second copy of the database | Use the shared one through `WidgetEntryPoint`. Do not close it |
| B9 | Posting monthly entries exists twice and could add an entry twice | **New** `domain/PostDueRules.kt`, one function used by the worker and Settings, in one transaction: insert, then `markPosted`. The entry's time is the rule's day this month at 9:00, or now if 9:00 has not come yet, not the moment the worker ran late |
| B10 | Monthly entries cannot be edited | Add `@Update` and `getById` to `RecurringDao` |
| B11 | Categories cannot be renamed safely (the name is the key) | One transaction: insert the new row, update `entries.category` and `recurring.category`, delete the old row |
| B12 | Renaming an account is three separate writes | Wrap in one transaction. Same for a split save |
| B13 | If fingerprints are removed from the phone, the ledger can never be opened | Keep today's prompt. Only when `canAuthenticate` says none are set up or there is no sensor, allow the phone's PIN or pattern (`BIOMETRIC_WEAK or DEVICE_CREDENTIAL`, no negative button). If the phone has no screen lock at all, stay locked and show "Set a screen lock on your phone to open Khata." with a button "Phone settings" |
| B14 | The Material date picker returns UTC, so dates can shift by a day | Gone with the new calendar. All picking uses `LocalDate` |
| B15 | UPI amounts are formatted in the phone's language, which can produce non-Latin digits | `String.format(Locale.US, …)` in `upiPayIntent` |

**Category icons.** `CategoryEntity.icon` stays a string. It now stores a key: `fork house basket car ticket tag bolt heart book plane gift shirt cup work phone`. To draw one: known key → that icon; else a default name (Food & Dining `fork`, Housing & Rent `house`, Groceries `basket`, Transport `car`, Leisure & Subs `ticket`, General `tag`); else, if it is an emoji someone saved, show the emoji at 18; else `tag`. "Settlement" uses `check`. Old data needs no change.

**DAO additions:** `CategoryDao.count()`, `CategoryDao.getByName()`, `EntryDao.getById()`, `EntryDao.renameCategoryInEntries()`, `EntryDao.latestSnapshots()`, `EntryDao.oldestTimestamp()`, `RecurringDao.update()`, `RecurringDao.getById()`, `RecurringDao.renameCategoryInRules()`, `RecurringDao.countForAccount()`.

```sql
-- latestSnapshots
SELECT contactPhoneNorm AS phone, contactNameSnap AS name, contactPhoneSnap AS display, MAX(timestamp) AS at
FROM entries WHERE contactPhoneNorm IS NOT NULL AND contactNameSnap IS NOT NULL GROUP BY contactPhoneNorm
```

**Reports** takes 4 people instead of 3 and reloads when the screen resumes.

**New Prefs keys** in `data/Prefs.kt`: `SEEDED`, `LAST_UPI_APP`. Same DataStore, do not create another.

**Every write** that changes a balance still calls `refreshKhataWidgets`.

---

## 10. Files

**New:** `ui/KhataNav.kt` · `ui/theme/KhataColors.kt` · `ui/theme/KhataType.kt` · `ui/lock/OpeningScreen.kt` · `ui/add/EntryScreen.kt` · `ui/add/WhenSheet.kt` · `ui/contacts/PickContactScreen.kt` · `ui/contacts/ContactFormScreen.kt` · `ui/pay/PayScreen.kt` · `ui/pay/UpiIdScreen.kt` · `ui/pay/PayViewModel.kt` · `ui/reports/PeriodSheet.kt` · `ui/ledger/LedgerSheets.kt` · `ui/ledger/LedgerViewModel.kt` · `ui/settings/` one file per page · `ui/components/` one file per component group · `data/Seeder.kt` · `domain/People.kt` · `domain/PostDueRules.kt` · `domain/export/` four files.

**Deleted when unused:** `ui/add/AddEntrySheet.kt` · `ui/pay/PaySheet.kt` · `ui/theme/Kinetic.kt` · old parts of `Common.kt` · the editor dialog in `AccountIcons.kt` · `widget_pill_green.xml`, `widget_pill_red.xml`.

Keep files under about 250 lines. Each screen has a `@HiltViewModel` with one `StateFlow<…UiState>`, collected with `collectAsStateWithLifecycle`.

---

## 11. Tests

Keep every test in `DomainLogicTest.kt`. Add plain JUnit tests for:

1. `formatSigned`: plus, U+2212 minus, zero, paise.
2. Range labels: same month, same year, across years.
3. Split results: all four cases in 8.3, with amounts that do not divide evenly. Saved parts add up to what the box says.
4. Running balance: order, same timestamps, expense rows ignored.
5. `mergePeople`: contact only, entries only, both, removed contact keeps its name, totals match the sum of rows.
6. Due rules: before the day, on the day, after it, already posted, December to January, run twice adds once.
7. Period maths: month edges, a leap February, 1 January, swapped dates.
8. Category icon lookup: key, default name, emoji, unknown.
9. Percentages add up to 100.
10. Chart labels: 0, 999, 1,000, 99,999, 1,00,000.

---

## 12. Order of work

Branch `feat/ink-redesign` from `main`. One commit or more per phase. After each phase:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Both must pass before the next phase. If something is broken and you cannot fix it, stop and say so. Do not carry on over it.

| Phase | Work | Done when |
|---|---|---|
| 1 | Section 9 (B1 to B12, B15) with tests, old UI still in place | Tests pass. Data from v1.0.2 opens with nothing lost |
| 2 | Colours, type, ₹ handling, icons, components, page frame | A preview shows every component in light and dark |
| 3 | Navigation, bottom bar, Home, History | Match `Home`, `New`, `Over`, `History`, `NoHist`, `NoMatch` |
| 4 | Entry form, date sheet, contact picker and forms, delete | FAB and `AddEntrySheet` are gone |
| 5 | Contacts, Ledger, its sheets | Home and Contacts totals agree |
| 6 | Pay flow | Tested with a UPI app installed and with none |
| 7 | Reports and period sheet, exports | PDF, photo and statement match the pictures |
| 8 | Settings pages, B13 | Nothing left of the old Settings |
| 9 | Opening animation, lock, launcher icon, widgets, notification | No white flash on a cold start |
| 10 | Clean up, docs | Section 13 fully ticked |

In phase 10, update `AGENTS.md` (design tokens now point to `KhataColors.kt` and this folder; module map; database is v5), `BACKLOG.md` and the README pictures. Remove README claims about features the app does not have, such as backup and restore. Follow `docs/RELEASING.md` and `docs/RELEASE-NOTES.md` for any release if they are in the repository. **Do not create a tag or release, or change the version, unless the owner asks.**

---

## 13. Final checklist

Compare each screen with its picture at 390 dp wide, light and dark. Tick only what you have looked at.

**Look**
- [ ] All 47 screens match in light
- [ ] All 47 screens match in dark
- [ ] Search the code: no `4F46E5`, no `Kinetic`, no `AlertDialog`, no `FloatingActionButton`, no `Toast`, no `DatePicker`
- [ ] No purple or indigo anywhere, including the launcher icon, widgets and PDF
- [ ] ₹ has the same weight as its digits at 14, 17, 32 and 80
- [ ] ₹99,99,999.99 fits on every screen that shows an amount
- [ ] Font size at the phone's largest setting: nothing cut, every button reachable
- [ ] 320 dp wide phone: nothing overlaps

**Behaviour**
- [ ] Update over v1.0.2 keeps every entry, contact, account and setting
- [ ] Delete a default category, restart, it stays deleted
- [ ] Remove a contact, edit one of their entries, the name is still there
- [ ] Home, Contacts, Ledger, widget and statement show the same balance for one person
- [ ] A monthly entry is added once, not twice, after "Check now" and the daily job
- [ ] Set an entry to 11:59 PM, reopen it, the date has not moved
- [ ] Close Khata from recents while in the UPI app, come back, "Did it go through?" still shows
- [ ] "No, it did not" saves nothing
- [ ] Lock: right finger, wrong finger, cancel, 30 seconds away, rotation
- [ ] Contacts permission refused: every screen still works
- [ ] Airplane mode: everything works
- [ ] TalkBack can add an entry from start to finish

Report what you checked, on which device or emulator, and anything you could not check.

---

## 14. Screen index

| # | Name | Screen | Section |
|---|---|---|---|
| 1 | `Lock` | Opening animation, ends locked | 8.1 |
| 2 | `Open` | Opening without lock | 8.1 |
| 3 | `Nope` | Fingerprint not recognised | 8.1 |
| 4 | `Home` | Home | 8.2 |
| 5 | `New` | Home on the first day | 8.2 |
| 6 | `Over` | Home, over budget | 8.2 |
| 7 | `Add` | New entry with a person | 8.3 |
| 8 | `Spend` | New expense, split on | 8.3 |
| 9 | `When` | Date and time | 8.3 |
| 10 | `Edit` | Edit entry | 8.4 |
| 11 | `Delete` | Delete entry | 8.4 |
| 12 | `Pick` | Choose contact | 8.5 |
| 13 | `Person` | New contact | 8.5 |
| 14 | `History` | History | 8.6 |
| 15 | `NoHist` | History, empty | 8.6 |
| 16 | `NoMatch` | History, no match | 8.6 |
| 17 | `Reports` | Reports, month | 8.7 |
| 18 | `Range` | Reports, chosen dates | 8.7 |
| 19 | `NoRep` | Reports, empty | 8.7 |
| 20 | `Month` | Choose month | 8.7 |
| 21 | `Dates` | Choose dates | 8.7 |
| 22 | `Contacts` | Contacts | 8.8 |
| 23 | `NoPeople` | Contacts, empty | 8.8 |
| 24 | `Ledger` | Ledger, they owe you | 8.9 |
| 25 | `Owe` | Ledger, you owe | 8.9 |
| 26 | `Fresh` | Ledger, no entries | 8.9 |
| 27 | `Settled` | Ledger, settled | 8.9 |
| 28 | `Menu` | Ledger options | 8.9 |
| 29 | `Export` | Share statement | 8.9 |
| 30 | `Settle` | Mark as settled | 8.9 |
| 31 | `EditP` | Edit contact | 8.9 |
| 32 | `Pay` | Pay with UPI | 8.10 |
| 33 | `Upi` | UPI ID | 8.10 |
| 34 | `NoUpi` | No UPI apps | 8.10 |
| 35 | `Manual` | App needs a manual step | 8.10 |
| 36 | `Paid` | Did it go through? | 8.10 |
| 37 | `Settings` | Settings | 8.11 |
| 38 | `Budget` | Monthly budget | 8.11 |
| 39 | `Accs` | Accounts | 8.11 |
| 40 | `Account` | Add account | 8.11 |
| 41 | `EditA` | Edit account | 8.11 |
| 42 | `Cats` | Categories | 8.11 |
| 43 | `Cat` | Category | 8.11 |
| 44 | `Rules` | Monthly entries | 8.11 |
| 45 | `Rule` | Monthly entry | 8.11 |
| 46 | `Widgets` | Home screen widgets | 8.11, 8.14 |
| 47 | `About` | About | 8.11 |
| E1 | `Export-Pdf-1` | Report PDF, summary | 8.13 |
| E2 | `Export-Pdf-2` | Report PDF, entries | 8.13 |
| E3 | `Export-Photo` | Report photo | 8.13 |
| E4 | `Export-Statement` | Contact statement | 8.13 |
