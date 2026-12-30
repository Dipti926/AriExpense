# AriExpense

A Material 3 Expressive **Budget, Expense Tracker & Personal Wealth Tracker** for Android built with **Kotlin**, **Jetpack Compose**, **Room**, and **Google Drive Cloud Sync** — engineered INR-first (`₹`, `en-IN` grouping, `K` / `L` / `Cr`).

## Features
- **All Spending Summary & Interactive Analytics (`v1.4.1`):** Dedicated `Current` & `History` summary screen (zero paywalls!) with scrubbable balance/cash flow area line chart (multi-year `MMM 'yy` labels), dual Outgoing vs. Incoming stacked bars, smoothly rotating interactive donut chart with radial connector ticks and perimeter category icon callouts, live category drill-down & transaction editing, multi-filters (live search across titles/notes/categories/accounts, accounts, deduplicated categories, types, date range), custom recurring cycles (`Select Period` with timezone-safe date picking), and free cycle-aware period-over-period historical trend charts.
- **Material 3 Expressive Settings System (`v1.3.0`):** Typed **Jetpack DataStore** settings exposed via `StateFlow` across 5 dedicated sub-screens (**General**, **Theme & Style**, **Transactions**, **Localization**, **Import & Export**) with zero dead switches.
- **Biometric Lock & App Personalization:** `BiometricPrompt` lock (`Off`, `App Open`, `App Open & Resume`), global haptic feedback toggle, customizable Home Page card ordering/visibility, and customizable Bottom Navigation tabs.
- **Jetpack Glance Home-Screen Widgets:** Live-configurable **Net Worth**, **Income/Expense**, and **Budget** widgets with 5 widget themes (`System`, `Dark`, `Light`, `Material You Dynamic`, `AMOLED Black`).
- **Themes, Style & Motion:** 6 curated accent palettes, Material You toggle, `System`/`Dark`/`Light`/`Pitch-Black AMOLED` theme modes, 4 icon styles, 3 category icon packs, transaction list density/grouping controls, net total styles, progress bar styles, and motion scaling.
- **Multi-Currency, Per-App Language & Keypad:** `AppCompatDelegate` per-app language (`en-IN`, `বাংলা`, `हिन्दी`), searchable primary currency picker (default `INR ₹`), Exchange Rates with optional refresh, customizable date/clock/weekday formats, and inline calculator keypad (`1-2-3` / `7-8-9` + math operators).
- **Receipts, Scheduled Bills & Pinned Templates:** Camera/gallery receipt attachments, auto-add titles, initial input prompts, recurring auto-pay & reminder notifications, and one-tap pinned templates.
- **Spreadsheets, Backups & Cloud Sync:** CSV export/import + template, Google Sheets URL import + template guide, Cashew `.sql` export/import with duplicate detection, full `ariexpense_full_export.json` analytics dump, and Google Drive API v3 (`drive.file`) sync.
- **Universal 32-bit + 64-bit APK:** Single installable APK targeting `armeabi-v7a`, `arm64-v8a`, `x86`, and `x86_64` (`minSdk 26`, `targetSdk 35`, `v1.4.1`).

## Cloud Sync Setup
See [CLOUD_SYNC_SETUP.md](CLOUD_SYNC_SETUP.md) for Google Cloud Console OAuth Client ID and SHA-1 setup instructions.

## Build
```bash
./gradlew assembleRelease
```
The universal APK is generated at `app/build/outputs/apk/release/app-release.apk`.
