---
name: Kinetic Ledger
colors:
  surface: '#faf8ff'
  surface-dim: '#d2d9f4'
  surface-bright: '#faf8ff'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f2f3ff'
  surface-container: '#eaedff'
  surface-container-high: '#e2e7ff'
  surface-container-highest: '#dae2fd'
  on-surface: '#131b2e'
  on-surface-variant: '#464555'
  inverse-surface: '#283044'
  inverse-on-surface: '#eef0ff'
  outline: '#777587'
  outline-variant: '#c7c4d8'
  surface-tint: '#4d44e3'
  primary: '#3525cd'
  on-primary: '#ffffff'
  primary-container: '#4f46e5'
  on-primary-container: '#dad7ff'
  inverse-primary: '#c3c0ff'
  secondary: '#006c4a'
  on-secondary: '#ffffff'
  secondary-container: '#82f5c1'
  on-secondary-container: '#00714e'
  tertiary: '#950029'
  on-tertiary: '#ffffff'
  tertiary-container: '#c20038'
  on-tertiary-container: '#ffd0d2'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#e2dfff'
  primary-fixed-dim: '#c3c0ff'
  on-primary-fixed: '#0f0069'
  on-primary-fixed-variant: '#3323cc'
  secondary-fixed: '#85f8c4'
  secondary-fixed-dim: '#68dba9'
  on-secondary-fixed: '#002114'
  on-secondary-fixed-variant: '#005137'
  tertiary-fixed: '#ffdada'
  tertiary-fixed-dim: '#ffb3b6'
  on-tertiary-fixed: '#40000c'
  on-tertiary-fixed-variant: '#920028'
  background: '#faf8ff'
  on-background: '#131b2e'
  surface-variant: '#dae2fd'
typography:
  display-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 40px
    fontWeight: '800'
    lineHeight: 48px
    letterSpacing: -0.02em
  display-lg-mobile:
    fontFamily: Plus Jakarta Sans
    fontSize: 32px
    fontWeight: '800'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 36px
    letterSpacing: -0.01em
  headline-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
    letterSpacing: -0.01em
  headline-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 24px
  title-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 22px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
  label-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 14px
    fontWeight: '600'
    lineHeight: 20px
    letterSpacing: 0.01em
  label-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 12px
    fontWeight: '600'
    lineHeight: 16px
    letterSpacing: 0.02em
  label-sm:
    fontFamily: Plus Jakarta Sans
    fontSize: 10px
    fontWeight: '700'
    lineHeight: 14px
    letterSpacing: 0.05em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  margin: 1rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

## Brand & Style
The design system powers an agile personal finance and peer-to-peer balance tracker tailored for high-frequency mobile interaction. It merges the directness of digital bookkeeping with the fluid warmth of consumer peer-to-peer payments. The tone is reliable, decisive, and calming, transforming anxiety-inducing debt logs into clean, manageable interactions.

The visual style blends modern Material 3 conventions with soft, tactile surfaces:
- **Surface Depth:** Warm-tinted neutral canvases layered with elevated cards, subtle outer strokes, and ambient directional diffusion.
- **Immediate State Legibility:** Strict color-coded financial polarity—emerald teal for credit/settled amounts and coral crimson for debits/dues—anchored by deep indigo and slate neutrals to maintain institutional weight.
- **Physical Feel:** Micro-radii hierarchy, pill-shaped metric chips, and generous tap targets designed for one-handed mobile portrait usage.

## Colors
The palette balances institutional trust with sharp semantic cues:

- **Primary (`#4F46E5`):** Reserved for forward actions, brand touchpoints, primary buttons, and selected navigation states.
- **Secondary / Credit (`#059669` base, `#10B981` light/accents):** Denotes "You Got", received cashflow, positive net balances, and settled ledgers.
- **Tertiary / Debit (`#E11D48` base, `#EF4444` light/accents):** Denotes "You Gave", pending debits, outstanding dues, and critical warnings.
- **Neutral Core (`#0F172A` to `#F8FAFC`):** Pure black is avoided in favor of slate-tinted darks (`#0F172A`, `#1E293B`) for text and dark-mode containers, paired with warm off-white canvases (`#F8FAFC`, `#F1F5F9`) in light mode.
- **Color Roles & Tokens:**
  - `surface-base`: `#F8FAFC` (Light) / `#0B0F19` (Dark)
  - `surface-card`: `#FFFFFF` (Light) / `#1E293B` (Dark)
  - `surface-card-subtle`: `#F1F5F9` (Light) / `#151E2E` (Dark)
  - `border-subtle`: `#E2E8F0` (Light) / `#334155` (Dark)
  - `text-primary`: `#0F172A` (Light) / `#F8FAFC` (Dark)
  - `text-secondary`: `#64748B` (Light) / `#94A3B8` (Dark)

## Typography
The system utilizes a dual-font structure:

- **Display, Headings & Numerical Tallies (`Plus Jakarta Sans`):** Selected for its geometric structure and rounded warmth. It lends authority to monetary balances and provides crisp clarity at large sizes. All currency values above 18px use tabular figure alignment (`font-variant-numeric: tabular-nums`) to prevent horizontal jittering during fast scanning.
- **Body & Dense Metadata (`Inter`):** Handles multi-line notes, transaction descriptors, and date timestamps with high legibility at micro scales.
- **Hierarchy Rules:**
  - Net balance summaries render in `display-lg-mobile` with negative tracking (`-0.02em`).
  - Contact names and ledger transaction cards strictly employ `title-md` for names and `body-sm` for relative timestamps.
  - Directional badges ("YOU GAVE" / "YOU GOT") use `label-sm` set in uppercase with `0.05em` letter spacing.

## Layout & Spacing
Designed exclusively for vertical mobile-first consumption with adaptable support for compact tablets:

- **Layout Structure:** 4-column fluid mobile grid (360px–428px standard viewport) bounded by a consistent `1rem` (16px) outer margin and `1rem` column gutters. Large form factors center a maximum container width of 480px.
- **Rhythm & Padding:**
  - Inner card paddings conform strictly to `space-md` (16px) for standard entries and `space-lg` (24px) for hero balance panels.
  - Vertical list gaps adhere to `space-sm` (8px) to keep contact ledgers dense, scannable, and actionable.
  - Floating Action Buttons and persistent bottom payment bars observe an anchor offset of `space-md` above native Android system navigation bars.

## Elevation & Depth
Depth in the system is established through a combination of subtle surface tinting, fine low-contrast borders, and diffused ambient drop shadows:

- **Level 0 (Flat Canvas):** Backdrops utilize `#F8FAFC` without shadows.
- **Level 1 (Feed & List Cards):** Background `#FFFFFF`, wrapped in a 1px border (`#E2E8F0`) with a diffuse ambient shadow: `0px 2px 8px -2px rgba(15, 23, 42, 0.05)`.
- **Level 2 (Active Balance Modules & Sticky Headers):** Background `#FFFFFF`, 1px border (`#E2E8F0`), with: `0px 8px 24px -4px rgba(15, 23, 42, 0.08)`.
- **Level 3 (Modals, Transaction Sheets & FABs):** Elevated interactive overlays: `0px 16px 36px -8px rgba(15, 23, 42, 0.16)`.
- **Dark Mode Elevation:** Shadows are reduced in favor of progressive luminosity steps (`#0B0F19` base -> `#1E293B` card -> `#334155` border highlight).

## Shapes
The shape model is rounded and ergonomic:
- **Small Elements (Badges, Tags, Buttons):** Fully rounded pill shapes (`border-radius: 9999px`) provide touch-friendly indicators.
- **Cards & Inputs (`rounded-lg` - 16px):** Primary ledger transaction cards, input fields, and bottom sheet containers utilize a uniform 16px radius.
- **Hero Containers (`rounded-xl` - 24px):** Top-level aggregate cards and modal sheets implement a 24px curvature to reinforce containment.

## Components

### Buttons
- **Primary:** Full-width or inline rounded pill (`border-radius: 9999px`), minimum height 48px. Solid `#4F46E5` fill with white text (`label-lg`). Press state shifts to `#4338CA` with a slight scale drop (`0.98`).
- **Directional Split Buttons ("You Gave" / "You Got"):** Fixed bottom twin action bar. 
  - "You Gave" (-): `#FFF1F2` background, `#E11D48` text/icon, `#FCA5A5` 1px border.
  - "You Got" (+): `#ECFDF5` background, `#059669` text/icon, `#6EE7B7` 1px border.

### Badges & Chips
- **Amount Status Pills:** Height 24px, padding 4px 10px, pill-shaped.
  - Positive balance: `#ECFDF5` background, `#059669` text (`label-sm`).
  - Negative balance: `#FFF1F2` background, `#E11D48` text (`label-sm`).
  - Neutral/Settled: `#F1F5F9` background, `#475569` text (`label-sm`).

### Transaction List Items
- Container: Level 1 card, 16px border-radius, inner padding `12px 16px`.
- Avatar: 44px rounded-full circle with primary tint `#EEF2FF` or contact image.
- Content: Name in `title-md`, timestamp in `body-sm` (`#64748B`).
- Trailing Amount: Tabular `title-md`, tinted `#059669` or `#E11D48` paired with an arrow indicator (`↓` or `↑`).

### Input Fields
- Height 52px, border-radius 16px, border 1.5px solid `#E2E8F0`. Focus state: border `#4F46E5` with `0 0 0 3px rgba(79, 70, 229, 0.15)`.
- Money Input Variant: Large inline display input, transparent background, font `display-lg-mobile`, prefix currency symbol fixed in slate secondary.

### Checkboxes & Radios
- Size 20px, border-radius 6px (checkbox) or circular (radio). Unchecked: `#CBD5E1` border. Checked: `#4F46E5` solid fill with white icon.

### Cards
- **Ledger Hero Summary Card:** 24px radius, subtle gradient overlay or solid `#FFFFFF`, containing net balance counter, dual split meters for total receivable and payable, and micro-sparklines.