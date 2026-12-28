# AriExpense

A Material 3 Expressive **Budget, Expense Tracker & Personal Wealth Tracker** for Android built with **Kotlin**, **Jetpack Compose**, **Room**, and **Google Drive Cloud Sync** — engineered INR-first (`₹`, `en-IN` grouping, `K` / `L` / `Cr`).

## Features
- **Material 3 Expressive Dark Theme:** Deep obsidian/charcoal surfaces with expressive accent palettes (**Sage Green**, **Warm Amber**, **Dynamic Wallpaper Color** on Android 12+), scalloped hero cards, pill-shaped progress bars, and subtle haptic feedback.
- **INR-First Formatting:** Strict Indian numbering system (`₹5,04,710`, `₹1,42,397.65`) and compact suffixes (`₹19.5K`, `₹5.25 L`, `₹1.25 Cr`).
- **Home / Daily Cash Flow & Budget:** Dynamic greeting, quick-access account switching, scalloped hero budget card with `Today` cycle marker, and a smooth 30-day Cash Flow Canvas area chart.
- **Transactions Feed:** Date-grouped chronological feed (`Today`, `Yesterday`, etc.), search bar, type/category filter chips, swipe-to-delete, and modal bottom sheet editor with soft-delete tombstone sync.
- **Budgets & Categories:** Editable overall monthly & per-category INR limits paired with an interactive expense breakdown donut chart.
- **Wealth / Net Worth Tracker:** Warm amber Net Worth hero card with MoM delta pills, Assets vs Liabilities dual-color ratio bar, 2-column Indian asset grid (`Savings & Cash`, `FD / RD`, `Stocks`, `Equity Mutual Funds`, `PPF / EPF / NPS`, `Gold / Real Estate`), liabilities tracking, and a floating month selector pill (`< Dec 2026 ↕ >`).
- **Clean Blank Start:** Launches completely blank like a freshly installed app — zero prefilled accounts, transactions, balances, budgets, or wealth snapshots.
- **Local Backup & Cashew Import (`.json`, `.csv`, `.sql`):** Export full `.json` snapshots or `.csv` ledgers offline; import & restore AriExpense `.json` backups, **Cashew `.csv`** exports, **Cashew `.sql` / SQLite binary** databases, and plain-text **`.sql` dumps**.
- **Google Account Cloud Sync:** Uses **Android Credential Manager** (`GetSignInWithGoogleOption`) and **Google Drive REST API v3** (`https://www.googleapis.com/auth/drive.file`), storing `ariexpense_cloud_sync.json` inside a visible `AriExpense Backups` folder. Includes automatic **WorkManager** background sync, manual **Sync Now** / **Restore**, latest-`updatedAt` conflict resolution, and offline JSON/CSV backup fallback.
- **Universal 32-bit + 64-bit APK:** Single installable APK targeting `armeabi-v7a`, `arm64-v8a`, `x86`, and `x86_64` (`minSdk 26`, `targetSdk 35`, `v1.1.0`).

## Cloud Sync Setup
See [CLOUD_SYNC_SETUP.md](CLOUD_SYNC_SETUP.md) for Google Cloud Console OAuth Client ID and SHA-1 setup instructions.

## Build
```bash
./gradlew assembleRelease
```
The universal APK is generated at `app/build/outputs/apk/release/app-release.apk`.
