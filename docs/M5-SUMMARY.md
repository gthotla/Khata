# M5 Summary — Financial Reports (2026-09-20)

## What was built

- `data/KhataData.kt`: `EntryDao.spendByCategoryDetailed` (totals + txn counts), `contactVolumes()` one-shot, `monthEntries()` for CSV, `ContactDao.getAll()`.
- `ui/reports/ReportsViewModel.kt` (split out): `load(offset)` → `MonthReport` (expense/gave/got, category details, budgets, top-3 peers by volume, 6-month trend oldest→newest, month entries).
- `ui/reports/ReportsScreen.kt` rewritten to Stitch `financial_insights_reports`:
  - Month pager `< October 2024 >` (current back to 11 months).
  - `Total Outflow` (Personal + Lent) / `Recovered` cards, `Capital Allocation` bar.
  - Canvas donut (no new dependency) with centered total + empty-state ring.
  - Category rows: txns, amount, budget-aware progress (red `over budget` state, else % of spend).
  - 6-month Canvas bar trend with month labels; `Top Counterparties` (Gave/Got split + volume); `Export Month CSV` (text share).

## Verification

- `:app:assembleDebug` → BUILD SUCCESSFUL (40s); APK → 18134057 bytes. Fixed a `collect`-never-returns hang in `load()` (`first()` instead).

## Docs updated

- `BACKLOG.md` (M5 done, M6 next), this file.
