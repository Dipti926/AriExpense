# AriExpense — Google Drive Cloud Sync Setup Guide

AriExpense uses **Android Credential Manager** (`GetSignInWithGoogleOption`) and the **Google Drive REST API v3** with the non-restricted `https://www.googleapis.com/auth/drive.file` scope.

All synced data (accounts, transactions, budgets, categories, monthly net worth snapshots, and preferences) is stored in a **visible user-owned folder** on the user's Google Drive:

```text
My Drive / AriExpense Backups / ariexpense_cloud_sync.json
```

If you disconnect or uninstall AriExpense, your backup file stays safely in your Google Drive.

---

## 1. Create / Select a Google Cloud Project
1. Open [Google Cloud Console](https://console.cloud.google.com/).
2. Create a new project (e.g., `AriExpense`) or select an existing one.
3. Go to **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.

## 2. Configure the OAuth Consent Screen
1. Go to **APIs & Services → OAuth consent screen**.
2. Choose **External** (for personal Google accounts) and fill in:
   - App name: `AriExpense`
   - User support email & developer contact email.
3. Under **Scopes**, add:
   - `openid`
   - `email`
   - `profile`
   - `https://www.googleapis.com/auth/drive.file` *(non-restricted — no Google security assessment required!)*
4. While in Testing mode, add your Google email address under **Test users**.

## 3. Release Keystore SHA-1 Fingerprint
GitHub Actions builds from `v1.2.2` onward are signed with the permanent `AriExpense` release keystore stored in repository secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`):

- **SHA-1:** `8B:A5:B8:C7:1B:20:90:FA:D3:73:DB:B5:BC:C7:40:01:8E:F5:C3:04`
- **SHA-256:** `1D:6B:C8:3D:29:78:72:A1:CF:02:12:7F:97:1D:3C:D8:12:4C:51:0B:4C:18:91:83:B7:FE:13:D7:0D:7E:6C:A8`

If building locally with your own keystore, run:

```bash
# Release keystore
keytool -list -v -keystore /path/to/your-release.jks -alias your-alias
```

Copy the **SHA-1** fingerprint value into Google Cloud Console.

## 4. Create OAuth 2.0 Client IDs
Go to **APIs & Services → Credentials → Create Credentials → OAuth client ID**:

1. **Android Client ID** (required for Credential Manager + `drive.file` authorization):
   - Application type: **Android**
   - Package name: `com.ariexpense.app`
   - SHA-1 certificate fingerprint: paste the SHA-1 from Step 3.
2. **Web Client ID** (passed to `GetSignInWithGoogleOption` in Credential Manager):
   - Application type: **Web application**
   - Name: `AriExpense Android Web Client`
   - Copy the generated **Client ID** (ends in `.apps.googleusercontent.com`).

## 5. Pass the Web Client ID to the Build
Set `ARIEXPENSE_WEB_CLIENT_ID` via Gradle property (`gradle.properties` or `-P`) or environment variable:

```bash
# Option A: Build command line
./gradlew assembleRelease -PARIEXPENSE_WEB_CLIENT_ID="YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"

# Option B: Environment variable
export ARIEXPENSE_WEB_CLIENT_ID="YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"
./gradlew assembleRelease
```

Optionally configure your release signing keystore via environment variables:

```bash
export RELEASE_KEYSTORE_PATH="/path/to/ariexpense-release.jks"
export RELEASE_KEYSTORE_PASSWORD="your-store-password"
export RELEASE_KEY_ALIAS="ariexpense"
export RELEASE_KEY_PASSWORD="your-key-password"
./gradlew assembleRelease
```

## 6. How Conflict Resolution Works
- Every local entity (`accounts`, `categories`, `transactions`, `budgets`, `wealth_items`, `wealth_snapshots`, and preferences) carries an `updatedAt` timestamp and a soft-delete flag `isDeleted`.
- When **Sync Now** or automatic **WorkManager** background sync runs:
  1. Downloads `ariexpense_cloud_sync.json` from `AriExpense Backups` (if it exists).
  2. Merges each record by comparing `updatedAt` (**latest timestamp wins**).
  3. Propagates deletions accurately via `isDeleted = true` tombstones.
  4. Uploads the merged JSON snapshot back to Google Drive.
- You can also use **Local Backup & Export** (JSON/CSV) inside the **More** tab at any time without signing in.
