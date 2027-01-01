# AriExpense — Development Progress (`v2.1.0`)

## Glass Interface, Monthly Transactions & Title Suggestions (`v2.1.0`)
- **`Glass.kt`:** one glass system for the app. `GlassBackdrop` paints accent-tinted ambient light at the root; `GlassSurface`, `GlassBottomSheet`, `GlassAlertDialog` and `GlassDropdownMenu` replace the Material versions on every screen. `GlassModalState` blurs the app root while a sheet or dialog is open.
- **`TransactionsScreen.kt` + `MonthNavigator.kt`:** scoped to one month (the current one by default), with a pinned Haze-blurred header, swipe, arrows, month picker and period totals. "All time" reuses `transactionsDateRangeFilter`.
- **`TransactionsEngine.kt` + `TitleSuggestions.kt`:** month filter, totals and title matching as pure functions, used by both the quick-add sheet and the full-screen editor.
- **`MainActivity.kt`:** provides `LocalContentColor` at the root, which fixes black text in dark mode.
- **Release workflow:** release title and notes now come from the matching section of `CHANGELOG.md`.
- **Tests & Versioning:** added `TransactionsEngineTest.kt`; `versionCode = 13`, `versionName = "2.1.0"`.

---

## Complete More Hub, 9 Interactive Screens & Frosted Glass Navigation (`v1.5.0`)
- **`MoreHubScreen.kt` (Re-routed Root of `More` Tab):**
  - Preserves existing `GoogleAccountSyncCard` (extracted into `SettingsComponents.kt`) with working Google Sign-In & `Sync Now`, plus `Settings & Customization` routing to preserved `SettingsHubScreen` (`settings/home` with back arrow), `All Spending Summary`, a 2×4 interactive grid (**Calendar**, **Activity Log**, **Subscriptions**, **Scheduled**, **Goals**, **Loans**, **Accounts**, **Budgets**), and **Edit, Delete, and Reorder Data** — zero Cashew branding/clutter.
- **9 Live Room-Backed Feature Screens (`ui/screens/more/` + upgraded `ScheduledTransactionsScreen` & `BudgetsScreen`):**
  - `CalendarScreen.kt`: scrollable month tabs, summary pill (`▼ Expense`, `▲ Income`, `= Net`), 7-col grid honoring `FirstWeekday`, search & account filter menu, day transaction sheet, and date-seeded quick-add.
  - `ActivityLogScreen.kt`: ordered by `updatedAt DESC` (fallback `createdAt DESC`), relative modification headers, Unicode title rendering, info dialog, and tap-to-edit.
  - `SubscriptionsScreen.kt`: `SubscriptionEntity` CRUD, `Monthly` / `Yearly` / `Total` normalized totals, pause/resume, quick-pay logging, and dark vector `ExpressiveEmptyStateCard`.
  - `ScheduledTransactionsScreen.kt`: upgraded existing `scheduled_transactions` view with centered total, `Averaged monthly upcoming`, period pills, `All` / `Upcoming` / `Overdue` filter + search, empty state, and Settings->Transactions auto-pay/confirm wiring.
  - `GoalsScreen.kt`: `GoalEntity` CRUD, outlined `+` card, starter `Example Goals` (`Trip Savings Jar`, `Car Loan Payment`), progress bars, and contribution/withdrawal dialogs optionally posting to accounts.
  - `LoansScreen.kt`: `LoanEntity` CRUD, `One Time` / `Long Term` toggle, net outstanding balance, `All` / `Lent` / `Borrowed` filter + search, repayment progress, and Record Repayment / Mark Settled actions.
  - `AccountsScreen.kt`: left accent bars, `Primary` pill, live balances, view filtered transactions, edit, adjust balance, set primary, delete, and outlined `+` card.
  - `BudgetsScreen.kt`: supports both root tab and `More -> Budgets` with gradient-header hero card, floating `Today` pill, cycle range, days remaining, and outlined `+` card opening `AddBudgetSheet`.
  - `DataManagerScreen.kt`: 6 scrollable tabs (`Accounts`, `Categories`, `Titles`, `Budgets`, `Goals`, `Loans`), drag-to-reorder persisting `sortOrder` in Room, edit dialogs, and affected-tx delete confirmations.
- **Material You Wallpaper-Tinted Frosted Glass Bottom Navigation Bar (`AriExpenseNav.kt`):**
  - Powered by **Haze** (`hazeEffect` + `HazeMaterials.thin`) with real `RenderEffect` blur on Android 12+ (API 31+) and multi-stop translucent gradient scrim fallback on Android 8–11 (API 26–30).
  - Full-bleed edge-to-edge layering (`hazeSource` in `MainActivity.kt`) with elevated FAB/Snackbar and safe `navigationBars` bottom insets across all root tabs.
- **Non-Destructive Room `v3 → v4` Migration & Cloud Sync v3:**
  - Removed `.fallbackToDestructiveMigration()` from `AriExpenseDatabase.kt` and added `MIGRATION_1_2` and `MIGRATION_3_4` (`accounts.sortOrder`, `budgets.sortOrder`, `transactions.createdAt` + backfill, `subscriptions`+index, `goals`, `loans`).
  - Upgraded `CloudSyncSnapshot` to `schemaVersion = 3` (fully backward-compatible with v1/v2 snapshots) and updated `ExternalExportSummary` counts.
- **Tests & Versioning:** Added `MoreFeaturesEngineTest.kt`, added `more_*` strings in `values`, `values-bn`, and `values-hi`, bumped to `versionCode = 11`, `versionName = "1.5.0"`.

---

## All Spending Summary & Interactive Analytics (`v1.4.0` → `v1.4.1`)
- **v1.4.1 Polish & Correctness Fixes:**
  - **IST / Positive-Timezone `DatePicker` Fix (`TransactionPickers.kt`):** Passes UTC start-of-day millis for the local `LocalDate` into Material 3 `rememberDatePickerState`, preventing a 1-day backward shift in India (`UTC+5:30`) and other positive timezones.
  - **Animated Donut Rotation & Callout Ticks (`SpendingSummaryCharts.kt`):** Smoothly rotates the selected slice and its matching perimeter `CategoryIconBadge` toward the top (`-90°`), animates slice radial/stroke expansion via `Animatable`, adds subtle radial connector ticks from each slice to its callout badge, and keeps tap hit-testing 100% accurate during/after rotation.
  - **Non-Jarring Scroll Behavior (`SpendingSummaryScreen.kt`):** Avoids scrolling if the selected category row is already visible and otherwise scrolls cleanly keeping the donut/header comfortably in view.
  - **Multi-Year Axis Labels & Account Search (`SpendingSummaryEngine.kt`):** Formats `All Time` balance line X-axis labels with year (`MMM 'yy`, e.g., `Jun '25`) when spanning > 180 days, adds cycle-aware X-axis labels to `HistoricalSummaryTrendChart` (`Now`, year, 3-letter month, or `MMM d`), clarifies the line chart scrub hint (`Tap point again to clear`), and includes `AccountEntity.name` in live search.
- **Entry Points:** Prominent tonal **All Spending Summary** card on **More / Settings** (`SettingsHubScreen.kt`) and **Budgets** (`BudgetsScreen.kt`), plus overflow menu shortcut on **Home** (`HomeScreen.kt`).
- **Live Reactive Analytics Engine (`SpendingSummaryEngine.kt`):**
  - Pure, timezone-aware cycle arithmetic supporting `All Time`, `1..12` `day`/`week`/`month`/`year` cycles, custom anchor dates, and reverse-chronological history pagination without month-end drift.
  - Case-insensitive category deduplication (`normalizeCategoryName`) and live DataStore-backed toggles for including **Savings** and **Transfers** in `Outgoing` totals.
  - Multi-filter pipeline (real-time search, accounts, deduplicated categories, transaction types, custom date range, quick Expense/Income row filter) with zero hardcoded data or Pro paywalls.
- **Interactive Charts & Visualizations (`SpendingSummaryCharts.kt`):**
  - Scrubbable **Balance & Cash Flow** area line chart with dashed gridlines, zero baseline, compact currency Y-axis labels, crosshair, and haptic tooltip readout.
  - Dual **Outgoing vs. Incoming** pill-shaped stacked category comparison bars with clickable segments.
  - Thick expressive **Interactive Donut Chart** with collision-separated perimeter `CategoryIconBadge` callouts, center readout, and synchronized category list highlighting/scrolling.
  - Free **Historical Trend Chart** supporting both **Income vs. Expense Bars** and **Net Total Trend** modes.
- **Modal Sheets (`SpendingSummarySheets.kt`):**
  - `SelectPeriodBottomSheet` (`All Time`, `1M`, `3M`, `6M`, `1Y`, inline `Every [N] [unit]` stepper + dropdown, `beginning [date]` honoring `DateTimePickerStyle`, live preview).
  - `SummaryFilterBottomSheet`, `HistoryChartOptionsSheet`, and live-updating `CategoryDrillDownSheet` (tapping any transaction edits/deletes it via `AddEditTransactionSheet`).
- **Transactions Pre-Filter Integration:** Clicking **View All Transactions** on Summary sets a clearable `transactionsDateRangeFilter` banner in `TransactionsScreen.kt` scoped to the active period.
- **Localization & Persistence:** Added `summary_*` strings in English, Bengali (`values-bn`), and Hindi (`values-hi`). Persisted cycle/chart preferences inside DataStore (`SettingsModels.kt` / `SettingsRepository.kt`) with zero Room schema bump required.

---

## Material 3 Expressive Settings System Architecture (`v1.3.0`)

### 1. Typed Jetpack DataStore Persistence
- **Package:** `com.ariexpense.app.data.settings`
- **`SettingsModels.kt`:** Strongly typed enums and `@Serializable data class AppSettings` covering General, Widgets, Theme & Style, Transactions, Localization, Keypad, Currency & Exchange Rates, and Summary cycle preferences.
- **`SettingsRepository.kt`:** Backed by `preferencesDataStore(name = "ariexpense_settings")`, exposing both `Flow<AppSettings>` and eager `StateFlow<AppSettings>`, atomic typed mutators, legacy v1.2.4 theme migration, backup serialization (`exportSettingsJson` / `importSettingsJson`), and automatic Glance widget refresh hooks.

### 2. Root Settings Hub & Five Sub-Screens
Removed legacy "About Cashew" / "Tools & Extras" clutter and replaced `MoreScreen` with a modular Material 3 Expressive Settings suite:
- **`SettingsHubScreen.kt`:** Prominent Google Account & Cloud Sync card (avatar, name, email, last synced status, quick Sign In / Sync button), **All Spending Summary** highlight card, 5 grouped `24dp` tonal navigation cards with haptic feedback, and **About AriExpense** footer (`v1.4.1`, Build `10`, `Dipti926/AriExpense`).
- **`GeneralSettingsScreen.kt`:** Biometric Lock (`Off` / `App Open` / `App Open & Resume` via `androidx.biometric`), global Haptic Feedback switch, drag-to-reorder & visibility toggle sheets for **Home Page Cards** and **Navigation Tabs** (`Home` and `More` anchored), plus live configuration dialogs for **Net Worth**, **Income/Expense**, **Budget** Glance widgets, and **Widget Theme**.
- **`ThemeStyleSettingsScreen.kt`:** 6 Accent Color palettes (Sage Green, Warm Amber, Periwinkle Blue, Crimson, Teal, Violet), Material You dynamic color toggle (Android 12+), Theme Mode (`System`, `Dark`, `Light`, `Pitch-Black AMOLED`), Icon Style (`Rounded`, `Outlined`, `Filled`, `Two-Tone`), Category Icon Pack (`Material Expressive`, `Minimal Line`, `Vibrant Filled`), shared **Transactions List & Layout** sheet, Net Total Style (`Colorful`, `Monochrome`, `Badge Pill`), Progress Bar Style (`Simple`, `Thick Expressive Pill`, `Segmented`), and Animations & Motion level (`All`, `Reduced`, `None`).
- **`TransactionsSettingsScreen.kt` + `PinnedTransactionsScreen.kt` + `ScheduledTransactionsScreen.kt`:** Shared Layout sheet link, Receipt Attachments button toggle (`PickVisualMedia` + `TakePicture` via `FileProvider`), Auto-Add Titles toggle, Initial Input Prompts (`Amount Keypad First`, `Category Picker First`, `Title Input First`, `None`), Auto-Pay overdue bills (`ScheduledTransactionWorker`), Paid Date mode, Confirm Amount mode, Android 13+ notification reminders, and full CRUD/reorder/quick-log screens for pinned templates and scheduled bills.
- **`LocalizationSettingsScreen.kt` + `ExchangeRatesScreen.kt`:** Per-app language switching via `AppCompatDelegate.setApplicationLocales()` (`System`, `English (India)`, `বাংলা`, `हिन्दी`) with localized `values-bn`/`values-hi` resources, searchable Primary Currency picker (defaulting to `INR ₹`), Exchange Rates screen with manual editing & optional live refresh (`open.er-api.com`), Date & Time Picker Style (`M3 Expressive`, `Compact Wheel`, `System Default`), Clock Format, Date Format, First Weekday, Number Pad Format (`1-2-3` vs `7-8-9` + inline `+ − × ÷` math evaluator), and global Number Format (`₹1,23,456.78`, `₹1,235`, `₹1.234,56`, `₹1234.56`).
- **`ImportExportSettingsScreen.kt` + `GoogleDriveSyncScreen.kt`:** SAF CSV export with date-range filtering, CSV Import + `Template ⬇` download, Google Sheet URL import + `Template ↗` TSV/guide helper, Cashew `.sql` export & fixed duplicate-aware importer with **Import Summary Dialog**, highlighted Google Drive Cloud Sync screen (`drive.file`), and full `ariexpense_full_export.json` analytics dump.

### 3. Room Database v2 → v3 Migration
- Explicit non-destructive `MIGRATION_2_3`:
  - Adds nullable `attachmentUri` column to `transactions`.
  - Creates `scheduled_transactions` table + `nextDueAt` index.
  - Creates `pinned_transactions` table.
- Schema v2 cloud snapshot DTOs remain backward-compatible with v1 snapshots and sync attachments, scheduled bills, pinned templates, and `app_settings_v2`.

### 4. Jetpack Glance Home-Screen Widgets
- `NetWorthWidget` (`1M` / `6M` / `1Y` / `ALL`, account/item filtering)
- `CashFlowWidget` (`This Week` honoring First Weekday / `This Month` / `Last 30 Days`, account filtering)
- `BudgetWidget` (overall monthly or specific category budget progress)
- `WidgetThemePalette` (`System`, `Dark`, `Light`, `Material You Dynamic`, `AMOLED Black`) refreshed live via `WidgetUpdater.refreshAll(context)`.

### 5. Build & Release Versioning
- `versionCode = 10`, `versionName = "1.4.1"`
- Universal APK (`armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`), signed via permanent release key in GitHub Actions CI.
