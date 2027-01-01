<div align="center">

<a href="https://dipti926.github.io/AriExpense/">
  <img src="docs/assets/banner.png" alt="AriExpense — Personal Finance, Budgets & Net Worth Reimagined with Google Cloud Sync" width="100%" />
</a>

<br /><br />

<a href="https://dipti926.github.io/AriExpense/">
  <img src="https://img.shields.io/badge/Live_Landing_Page-dipti926.github.io-8EC18B?style=flat-square&logo=githubpages&logoColor=111311&labelColor=0B1523" alt="Live Landing Page" />
</a>
<a href="https://github.com/Dipti926/AriExpense/releases/tag/v2.1.0">
  <img src="https://img.shields.io/badge/Release-v2.1.0_Universal_APK-38A1F3?style=flat-square&logo=android&logoColor=white&labelColor=0B1523" alt="Release v2.1.0" />
</a>
<img src="https://img.shields.io/badge/Android-8.0%2B_(API_26%E2%80%9335)-8EC18B?style=flat-square&labelColor=0B1523" alt="Android 8.0+" />
<img src="https://img.shields.io/badge/Kotlin_2.0.21-Jetpack_Compose-38A1F3?style=flat-square&logo=kotlin&logoColor=white&labelColor=0B1523" alt="Kotlin 2.0.21 + Jetpack Compose" />
<img src="https://img.shields.io/badge/Material_3-Expressive-F2C17E?style=flat-square&labelColor=0B1523" alt="Material 3 Expressive" />
<img src="https://img.shields.io/badge/Cloud_Sync-Google_Drive_v3-38A1F3?style=flat-square&logo=googledrive&logoColor=white&labelColor=0B1523" alt="Google Drive Cloud Sync" />
<img src="https://img.shields.io/badge/Inspired_by-Cashew-F2C17E?style=flat-square&labelColor=0B1523" alt="Inspired by Cashew" />

<br />

**[Explore Landing Page](https://dipti926.github.io/AriExpense/)** &nbsp;·&nbsp;
**[Download Universal APK (`v2.1.0`)](https://github.com/Dipti926/AriExpense/releases/download/v2.1.0/AriExpense-v2.1.0-universal.apk)** &nbsp;·&nbsp;
**[Google Cloud Sync Setup](CLOUD_SYNC_SETUP.md)** &nbsp;·&nbsp;
**[Changelog](CHANGELOG.md)** &nbsp;·&nbsp;
**[Development Progress](PROGRESS.md)**

<p>
  <strong>AriExpense</strong> is a modern, INR-first (<code>₹</code>, <code>en-IN</code>) budget, expense, and personal wealth tracker built natively for Android in Kotlin and Jetpack Compose — inspired by the thoughtful craft of <strong>Cashew</strong>, upgraded with <strong>Material 3 Expressive</strong> design, dynamic <strong>Haze</strong> frosted-glass navigation, zero paywalls, and private <strong>Google Drive Cloud Sync</strong>.
</p>

</div>

---

## App Showcase

<p align="center">
  <img src="docs/assets/showcase-strip.png" alt="AriExpense 4-screen flagship showcase — Budgets, Wealth, More Hub, and Settings & Cloud Sync" width="100%" />
</p>

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/assets/mockup-budgets.png" alt="AriExpense Budgets and Expense Breakdown screen" width="100%" />
      <br />
      <strong>Budgets & Analytics</strong>
      <br />
      <sub>Hero budget card, <code>Today</code> marker &amp; interactive donut breakdown</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/mockup-wealth.png" alt="AriExpense Wealth and Net Worth screen" width="100%" />
      <br />
      <strong>Wealth & Net Worth</strong>
      <br />
      <sub>Assets vs liabilities bar, liquid cash, FDs &amp; mutual funds</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/mockup-more-hub.png" alt="AriExpense More Hub with frosted glass navigation bar" width="100%" />
      <br />
      <strong>More Hub & Glass Nav</strong>
      <br />
      <sub>9 live Room-backed screens gliding behind Haze blur nav</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/mockup-settings-sync.png" alt="AriExpense Settings and Google Cloud Sync card" width="100%" />
      <br />
      <strong>Settings & Cloud Sync</strong>
      <br />
      <sub>Signed-in Google card, one-tap Sync Now &amp; 5 sub-screens</sub>
    </td>
  </tr>
</table>

---

## Inspired by Cashew, Built Native for Android

AriExpense began with deep admiration for **Cashew** — one of the cleanest, most expressive personal finance apps ever designed. Rather than cloning screens or locking charts behind subscriptions, AriExpense re-imagines that calm, tactile design philosophy natively from the ground up for Android:

| Principle | How AriExpense Elevates It |
| :--- | :--- |
| **Native Kotlin & Compose** | Written 100% in Kotlin `2.0.21`, Jetpack Compose, Material 3 `1.3.1`, Room `2.6.1`, and Jetpack DataStore — smooth 60/120fps scrolling with system Material You wallpaper colors. |
| **INR-First (`en-IN`) Craft** | Built around Indian rupee numbering (`₹1,23,456.78`), compact `K` / `L` / `Cr` chart labels, IST-safe date picking, and per-app language switching (`English`, `বাংলা`, `हिन्दी`). |
| **Zero Pro Paywalls** | Every historical chart, multi-period comparison, custom cycle, donut breakdown, widget, backup tool, and sync action is unlocked for everyone — no subscriptions, no upsell banners. |
| **Respect for Cashew Data** | Dedicated **Cashew `.sql` Export & Import** with duplicate detection, case-insensitive category deduplication, and original timestamp preservation so migration is effortless. |

---

## Private Google Cloud & Drive Sync

Your financial history belongs to **you** — never on a third-party SaaS database. AriExpense integrates directly with your personal Google Account using **Android Credential Manager** and the **Google Drive REST API v3**:

```text
Android Credential Manager (GetSignInWithGoogleOption)
   └── OAuth scope: https://www.googleapis.com/auth/drive.file (non-restricted)
          └── My Drive / AriExpense Backups / ariexpense_cloud_sync.json
                 ├── Instant "Sync Now" & "Restore from Drive" in the More / Settings card
                 ├── Automatic background sync via WorkManager
                 └── Schema v3 Last-Write-Wins (updatedAt) + isDeleted tombstones
```

- **Visible, user-owned backup file:** Open Google Drive anytime and inspect `ariexpense_cloud_sync.json` inside `AriExpense Backups`. Even if you uninstall AriExpense, your data stays safely in your Drive.
- **Full v3 snapshot coverage:** Syncs accounts, categories, transactions, receipt attachment metadata, budgets, wealth items & snapshots, subscriptions, scheduled bills, pinned templates, goals, loans, `sortOrder` sequences, and typed `AppSettings` — with full backward compatibility for v1/v2 snapshots.
- **Deterministic conflict resolution:** Every record tracks `updatedAt` timestamps and soft-delete `isDeleted` tombstones so syncing across devices merges cleanly without resurrecting deleted items.
- **Offline-first & optional:** Everything works 100% locally in Room without signing in. See [CLOUD_SYNC_SETUP.md](CLOUD_SYNC_SETUP.md) for OAuth Client ID setup and permanent release keystore SHA-1 details.

---

## What's New in v2.1.0

- **Glass interface everywhere:** translucent cards with lit edges over accent-tinted ambient light on every screen, plus real-time blur behind the navigation bar, the Transactions header, sheets and dialogs (Android 12+; near-opaque panels on Android 8–11).
- **Transactions by month:** the tab opens on the current month. Use the arrows, swipe the header, or tap the month to pick another one. **All time** is in the picker.
- **Live title suggestions:** typing a title or merchant lists matching earlier entries straight away; tap one to reuse its title and category.
- **Readable headers:** the Transactions title is now clear in both dark and light mode.

See the [changelog](CHANGELOG.md) for the full list.

---

## Feature Overview

### Monthly Transactions & Smart Entry
- **Month Navigation:** Arrows, header swipe, or a year-by-year month picker that marks months with entries, with Expense, Income, and Net totals for the period on screen.
- **Live Title Suggestions:** Earlier entries appear from the first letter with category, last date, and last amount; entries of the type being added come first.
- **Search & Filters:** Search by merchant, category, notes, or account within the month, and extend to all time in one tap.

### All Spending Summary (`Current` & `History` — Zero Paywalls)
- **Live Reactive Analytics:** Powered by Room + `StateFlow` across customizable recurring cycles (`All Time`, `Every 1–12` days/weeks/months/years, and custom anchor dates) with IST/positive-timezone-safe date picking.
- **Interactive Charts:** Scrubbable Balance & Cash Flow area line chart (compact `₹K`/`₹L` Y-axis & multi-year `MMM 'yy` X-axis labels), dual Outgoing vs. Incoming stacked bars, smoothly rotating donut chart with radial connector ticks & category icon callouts, and free cycle-aware Historical Trend charts.
- **Deep Filtering & Drill-Down:** Real-time search across titles, notes, categories, and accounts; account/category/type/date filters; Savings/Transfers inclusion toggles; tap any category row to edit/delete transactions live; jump to **Transactions** pre-filtered to the active period.

### Complete `More` Hub & 9 Interactive Screens
- **Calendar:** Scrollable month tabs, monthly summary pill (`▼ Expense`, `▲ Income`, `= Net`), 7-column grid honoring `First Weekday`, search & account filters, and day transaction sheet with date-seeded quick-add.
- **Activity Log:** Reverse-chronological creation/modification ledger (`updatedAt DESC`), relative timestamps, full Unicode (English & Bengali) title support, and tap-to-edit.
- **Subscriptions:** Recurring plans with `Monthly` / `Yearly` / `Total` normalized cost pills, renewal dates, pause/resume, quick-pay logging, and expressive empty states.
- **Scheduled:** Bill tracker with `All` / `Upcoming` / `Overdue` filters, search, auto-pay overdue bills via `WorkManager`, `Paid Date` preference, amount confirmation prompt, and Android 13+ reminder notifications.
- **Goals:** Savings jars with target amounts/dates, progress bars, starter `Example Goals` (`Trip Savings Jar`, `Car Loan Payment`), and account-linked contribution/withdrawal actions.
- **Loans:** `One Time` / `Long Term` toggle, net outstanding balance, `All` / `Lent` / `Borrowed` filter, repayment progress bars, and Record Repayment / Mark Settled actions.
- **Accounts:** Colored accent bars, `Primary` badge, live balances, balance adjustment, filtered transaction view, and account creation.
- **Budgets:** Root tab & `More → Budgets` shortcut featuring gradient-header hero card, floating `Today` pill, cycle range, days remaining, and overall/category budget creation.
- **Edit, Delete, and Reorder Data:** Unified manager with 6 tabs (`Accounts`, `Categories`, `Titles`, `Budgets`, `Goals`, `Loans`), drag-to-reorder persisting `sortOrder` in Room, inline editing, and affected-transaction delete confirmations.

### Glass Interface & Material 3 Expressive Settings
- **App-Wide Glass:** Cards, sheets, dialogs, menus, and headers share one glass system that follows the accent color, Material You, and the Light, Dark, and AMOLED themes.
- **Haze Frosted Glass Bottom Bar:** Floating Material You pill powered by **Haze `1.5.4`** — real-time `RenderEffect` backdrop blur on Android 12+ (API 31+) with a multi-stop translucent scrim fallback on Android 8–11, wallpaper-derived tints, specular edge highlight, spring-animated active pill, and full-bleed edge-to-edge scrolling underneath.
- **5 Typed DataStore Sub-Screens:** Zero dead switches across **General** (`BiometricPrompt` lock, global haptics, drag-to-reorder Home cards & Navigation tabs), **Theme & Style** (6 accent palettes, Material You toggle, `System`/`Dark`/`Light`/`AMOLED` modes, 4 icon styles, 3 icon packs, list density, net total & progress bar styles, motion scaling), **Transactions** (receipt attachments, auto-add titles, initial input prompts, auto-pay, pinned templates), **Localization** (`en-IN` / `বাংলা` / `हिन्दी`, primary currency, exchange rates, date/clock/weekday formats, `1-2-3` vs `7-8-9` calculator keypad), and **Import & Export**.
- **Jetpack Glance Home-Screen Widgets:** Live-configurable **Net Worth**, **Income/Expense**, and **Budget** widgets with 5 themes (`System`, `Dark`, `Light`, `Material You Dynamic`, `AMOLED Black`).

### Data Portability & Non-Destructive Room Storage
- **Spreadsheets & Backups:** UTF-8 CSV export/import + ready-to-fill `Template`, Google Sheets URL import + template guide, Cashew `.sql` export/import with import summary dialog, and full `ariexpense_full_export.json` analytics dump.
- **Non-Destructive Migrations:** Explicit `MIGRATION_1_2`, `MIGRATION_2_3`, and `MIGRATION_3_4` scripts with `fallbackToDestructiveMigration()` removed — upgrading preserves every existing transaction, account, budget, and preference intact.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & UI** | Kotlin `2.0.21` · Jetpack Compose (`BOM 2024.10.01`) · Material 3 `1.3.1` · Navigation Compose `2.8.3` |
| **Glass & Widgets** | Haze `1.5.4` (`haze` + `haze-materials`) · Jetpack Glance `1.1.1` |
| **Storage & Prefs** | Room `2.6.1` (non-destructive v1→v4 migrations) · Jetpack DataStore Preferences `1.1.1` · `kotlinx.serialization` `1.7.3` |
| **Cloud & Security** | Android Credential Manager `1.3.0` · Google Identity `1.1.1` · Google Drive REST API v3 (`drive.file`) · BiometricPrompt `1.1.0` |
| **Background & Localization** | WorkManager `2.9.1` · Coroutines `1.9.0` · AppCompat `1.7.0` per-app locales (`en-IN`, `bn`, `hi`) |
| **Platform** | Android `minSdk 26` (8.0 Oreo) → `targetSdk 35` · Universal APK (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) |

---

## Download & Build

### Install the Universal APK
Grab the latest permanently signed universal APK (supports both 32-bit and 64-bit Android devices):

- **Latest Release:** [`AriExpense v2.1.0`](https://github.com/Dipti926/AriExpense/releases/tag/v2.1.0)
- **Direct APK:** [`AriExpense-v2.1.0-universal.apk`](https://github.com/Dipti926/AriExpense/releases/download/v2.1.0/AriExpense-v2.1.0-universal.apk)
- **Permanent Release SHA-1:** `8B:A5:B8:C7:1B:20:90:FA:D3:73:DB:B5:BC:C7:40:01:8E:F5:C3:04`

### Build from Source
```bash
git clone https://github.com/Dipti926/AriExpense.git
cd AriExpense
./gradlew testDebugUnitTest assembleRelease
```

The universal APK is written to `app/build/outputs/apk/release/app-release.apk`. To enable Google Drive Cloud Sync in your own build, follow [CLOUD_SYNC_SETUP.md](CLOUD_SYNC_SETUP.md) and pass `-PARIEXPENSE_WEB_CLIENT_ID="YOUR_CLIENT_ID.apps.googleusercontent.com"`.

---

## Developer

<table>
  <tr>
    <td align="center" width="110">
      <a href="https://github.com/Dipti926">
        <img src="https://avatars.githubusercontent.com/u/251107619?v=4" alt="Aritra Nandy (@Dipti926)" width="84" height="84" />
      </a>
    </td>
    <td>
      <strong>Aritra Nandy</strong> (<a href="https://github.com/Dipti926">@Dipti926</a>)
      <br />
      Creator &amp; Maintainer of AriExpense — designing calm, privacy-first Android software inspired by thoughtful mobile craftsmanship.
      <br /><br />
      <a href="https://github.com/Dipti926">
        <img src="https://img.shields.io/badge/GitHub-@Dipti926-F4F8FC?style=flat-square&logo=github&logoColor=white&labelColor=0B1523" alt="GitHub @Dipti926" />
      </a>
      <a href="https://github.com/Dipti926/AriExpense">
        <img src="https://img.shields.io/badge/Repository-Dipti926/AriExpense-8EC18B?style=flat-square&logo=git&logoColor=111311&labelColor=0B1523" alt="AriExpense Repository" />
      </a>
      <a href="https://dipti926.github.io/AriExpense/">
        <img src="https://img.shields.io/badge/Website-Landing_Page-38A1F3?style=flat-square&labelColor=0B1523" alt="AriExpense Landing Page" />
      </a>
    </td>
  </tr>
</table>

<div align="center">
  <sub>If AriExpense helps you stay on top of your finances, consider leaving a star on <a href="https://github.com/Dipti926/AriExpense">Dipti926/AriExpense</a>.</sub>
</div>
