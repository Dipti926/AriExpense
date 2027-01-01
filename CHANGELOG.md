# Changelog

Release notes on GitHub are generated from this file: the section whose version matches the pushed tag is published as is.

## [2.1.0] — Glass Interface, Monthly Transactions & Title Suggestions

### Added
- **Live title suggestions:** typing in **Title / Merchant** now lists matching earlier entries from the first letter, with category, last date and last amount. Entries of the type you are adding (Expense or Income) come first. Tapping one fills the title and its category.
- **Month navigation in Transactions:** switch month with the arrows, by swiping the header sideways, or by tapping the month to open a year-by-year picker. Months with entries are marked with a dot.
- **Monthly totals:** the Transactions header shows Expense, Income and Net for what is on screen.
- **Glass interface across the app:** translucent cards with lit edges over accent-tinted ambient light on every screen, a blurred Transactions header, and sheets and dialogs that frost the app behind them. It follows your accent color, Material You, Light, Dark and AMOLED themes.

### Changed
- **Transactions opens on the current month** instead of listing everything. Choose **All time** in the month picker for the full history.
- Opening transactions from **Accounts**, or from an all-time **Spending Summary**, still shows the full history.
- Opening Transactions from the navigation bar or Home always returns to the current month with period and account filters cleared.

### Fixed
- **Unreadable Transactions title in dark mode:** it was drawn in black. The default text color is now set for the whole app, which also fixes other text with the same problem.
- Income amounts in Transactions are now readable in light mode.
- The navigation bar no longer covers the add button on Budget Detail or the Save button in the full-screen transaction editor.
- Saving or deleting from the full-screen editor returns to the previous screen instead of going back two.

### Compatibility
- Real-time blur needs Android 12 or later. Android 8–11 use near-opaque panels in its place.
- No database changes: existing data, backups and cloud sync are unaffected.
- Updates in place over earlier releases (same signing key). Universal APK for 32-bit and 64-bit devices, Android 8.0+.

## [2.0.0] — Budget Detail, Spending Limits & Budget History

### Added
- Budget Detail, Spending Limits and Budget History screens, transaction sorting, and a full-screen transaction editor.

### Changed
- Non-destructive Room v4 → v5 migration.

Notes for earlier versions are on the [releases page](https://github.com/Dipti926/AriExpense/releases).
