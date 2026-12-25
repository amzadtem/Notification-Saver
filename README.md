# Notification Saver

<p align="center">
  <strong>Privacy-first Android app for archiving authorized notifications, auto-saving media locally, and syncing records to Google Sheets via Apps Script.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-094658?style=flat-square&logo=android&logoColor=white" alt="Android API 24+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20M3-4FD1C5?style=flat-square" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/Backend-Google%20Apps%20Script-0F9D58?style=flat-square&logo=googlesheets&logoColor=white" alt="Google Apps Script" />
  <img src="https://img.shields.io/badge/Language-English%20%7C%20%E0%A6%AC%E0%A6%BE%E0%A6%82%E0%A6%B2%E0%A6%BE-006D6B?style=flat-square" alt="English and Bangla" />
</p>

<p align="center">
  Developed by <strong>Amzad Hossain</strong> · <a href="https://amzadmah.blogspot.com/?m=1">Website</a>
</p>

---

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [App Navigation](#app-navigation)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Google Sheets & Apps Script Setup](#google-sheets--apps-script-setup)
- [Local Media Storage & Auto-Download](#local-media-storage--auto-download)
- [Privacy & Security](#privacy--security)
- [Android Permissions](#android-permissions)
- [Local Database Schema](#local-database-schema)
- [Getting Started & Build](#getting-started--build)
- [Developer](#developer)

---

## Overview

**Notification Saver** automatically captures notifications **only from apps you explicitly authorize**, stores full notification records and available media on your device, syncs notification text to your own **Google Sheets** using a **Google Apps Script Web App URL** (no API token required), and automatically cleans up expired records based on your chosen calendar-aware retention policy.

No Firebase, no paid cloud services, and no third-party tracking servers are used.

---

## Key Features

- **Strict Per-App Authorization** — Only apps toggled ON inside **Setting → App Permissions** have notifications collected or synced.
- **Google Sheets Sync (URL-Only)** — Connect directly using your deployed Google Apps Script Web App URL (`https://script.google.com/macros/s/.../exec`). No shared API token or OAuth setup required in the app.
- **Real-Time Sync Loading Screen** — Animated full-screen loading overlay shows live upload progress (`synced / total` and active app name) whenever sync is running, with a **Run in Background** option so you are never blocked.
- **Automatic Media Download & Local Vault** — Automatically saves notification image/attachment extras, `MessagingStyle` historic messages, and direct HTTPS media links into private local storage (`Images`, `Videos`, `Documents`, `Others`). Supports optional **Wi-Fi only** link downloads and automatic silent export to device Gallery/Downloads (`NotificationSaver` folder).
- **Share-to-Save & Manual Import** — Save images, videos, audio, and PDFs directly via the Android Share sheet (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`) or the document picker.
- **Calendar-Aware Auto-Retention & Cleanup** — Choose from `3 Days`, `7 Days` (default), `15 Days`, `1 Month`, `3 Months`, `6 Months`, or `12 Months`. Expired local records, cached media, and Google Sheets rows are cleaned automatically via WorkManager and an Apps Script daily trigger.
- **Rich Archive & Search** — Search by app name, title, or message text; filter by `All`, `Today`, `Media`, `Starred`, `Archived`, or specific app; sort newest/oldest; view attachments via `FileProvider`; and run bulk archive/delete actions.
- **App Security Lock** — Optional PIN or Password lock stored using salted `PBKDF2-HMAC-SHA256` hashing, plus Android `BiometricPrompt` unlock and configurable lock timeout.
- **Bilingual & Theme-Aware UI** — Instant runtime switching between **English** and **বাংলা (Bangla)**, with **Light**, **Dark**, and **System** Material 3 themes.
- **Animated Splash Screen & About Page** — Branded launch animation with dynamic app version reading (`versionName` / `versionCode`) and clickable developer website.
- **Adaptive Layout** — Bottom `NavigationBar` on phones and `NavigationRail` on wide screens/tablets.

---

## App Navigation

The app intentionally uses **exactly three** main navigation destinations:

| Tab | Purpose |
| :--- | :--- |
| **Dashboard** | Live database KPIs, 7-day notification activity chart, authorized app count, Google Sheets connection status, Pending/Synced/Failed counters, storage summary, and latest notifications. |
| **Message** | Full notification archive with app icons, search, filters, sorting, favorites, archiving, bulk actions, local media previews, and manual media save. |
| **Setting** | All configuration options organized into dedicated drill-in screens (App Permissions, Google Sheets, Data Retention, Auto Sync, Auto Delete, Auto-Download Media, Storage & Logs, Language, Theme, App Security, and About). |

---

## Tech Stack

| Layer | Technology / Library |
| :--- | :--- |
| **Language** | Kotlin `2.4.21` |
| **UI & Design** | Jetpack Compose (BOM `2026.06.01`), Material 3, AndroidX SplashScreen `1.0.1` |
| **Architecture** | MVVM + Repository pattern with manual `AppContainer` dependency injection |
| **Async & State** | Kotlin Coroutines `1.10.2`, Flow, `StateFlow`, `collectAsStateWithLifecycle` |
| **Local Database** | Room `2.7.0` (with KSP) |
| **Preferences** | DataStore Preferences `1.1.7` |
| **Background Work** | WorkManager `2.10.0` (periodic & immediate sync + daily cleanup) |
| **Networking & JSON** | OkHttp `4.10.0`, Retrofit `2.12.0`, Moshi `1.15.2` |
| **Image Loading** | Coil Compose `2.7.0` |
| **Security** | AndroidX Biometric `1.1.0`, `PBKDF2-HMAC-SHA256` (salted hashing) |
| **Cloud Backend** | Google Apps Script Web App + Google Sheets |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, Compose UI Test |

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/
│       │   ├── MainActivity.kt              # Edge-to-edge host, share intents, shell, sync overlay
│       │   ├── NotificationSaverApp.kt      # Application class & manual AppContainer
│       │   ├── cleanup/                     # Retention policy & CleanupWorker
│       │   ├── data/                        # Room DB, DAOs, DataStore prefs, GoogleSheetsApiClient
│       │   ├── domain/                      # Domain models & enums
│       │   ├── media/                       # Media extraction, SSRF-safe downloader, MediaStore export
│       │   ├── notification/                # Notification payload parsing
│       │   ├── security/                    # PBKDF2 hashing & Biometric helper
│       │   ├── service/                     # NotificationCaptureService (NotificationListenerService)
│       │   ├── sync/                        # SyncManager (live progress Flow) & SyncWorker
│       │   ├── ui/                          # MainViewModel, screens, components, theme, EN/BN i18n
│       │   └── util/                        # System & formatting helpers
│       └── res/
│           ├── values/strings.xml           # English strings
│           └── values-bn/strings.xml        # Bangla strings
├── backend/
│   └── google-apps-script/
│       ├── Config.gs                        # Sheet names, headers & optional SPREADSHEET_ID lookup
│       ├── SheetManager.gs                  # Auto-creation of tabs & sync log helper
│       ├── NotificationService.gs           # Save/read/stats handlers
│       ├── CleanupService.gs                # Expiry deletion & daily trigger setup
│       └── Code.gs                          # doPost() Web App entry point
├── gradle/libs.versions.toml
└── README.md
```

---

## Google Sheets & Apps Script Setup

1. Create a new **Google Sheet**.
2. Open **Extensions → Apps Script**.
3. Copy all 5 files from `backend/google-apps-script/` into the Apps Script project:
   - `Config.gs`
   - `SheetManager.gs`
   - `NotificationService.gs`
   - `CleanupService.gs`
   - `Code.gs`
4. Click **Deploy → New deployment** and choose **Web app**:
   - **Execute as:** `Me`
   - **Who has access:** `Anyone`
5. *(Optional)* Run `setupDailyCleanupTrigger()` once from the Apps Script editor to enable automatic daily cloud cleanup.
6. Copy the generated Web App URL (`https://script.google.com/macros/s/.../exec`).
7. In the app, go to **Setting → Google Sheets Configuration**, paste the URL, and tap:
   - **Save Configuration**
   - **Test Connection**
   - **Init 5 Sheets** (automatically initializes sheet tabs and headers from `Config.gs`)

### Google Sheet Tabs Created

| Sheet Tab | Contents |
| :--- | :--- |
| `Notifications` | 18-column record table (`notification_id`, `package_name`, `app_name`, title/text fields, timestamps, media flags, `sync_status`, `delete_at`, `device_id`, `created_at`) |
| `Apps` | Authorized app status, counts, and first/last received timestamps |
| `Settings` | Synced configuration values such as retention policy |
| `SyncLogs` | Upload audit log (`sync_id`, operation, status, error message, timestamp) |
| `CleanupLogs` | Expiry deletion history |
| `Media` | Optional media metadata schema |

> **Upgrading from an older deployment?** If you previously deployed an Apps Script version that required `API_TOKEN`, replace `Code.gs` and `Config.gs` with the latest files in `backend/google-apps-script/` and deploy a new Web App version.

---

## Local Media Storage & Auto-Download

- Captured attachments and imported files are stored in app-private storage organized by type:
  `filesDir/notification_media/{Images, Videos, Documents, Others}/`
- **Auto-Download All Media** saves notification extras, `MessagingStyle.historicMessages`, and direct HTTPS media URLs found in notification text (capped at 50 MB, `Content-Type` allowlist, strict SSRF protection blocking private/loopback/CGNAT IPs and unsafe redirects).
- **Auto-Save to Gallery & Downloads** uses zero-permission `MediaStore` (API 29+) to copy media to device `Pictures/Movies/Downloads/NotificationSaver`.
- **Download Links on Wi-Fi Only** restricts remote HTTPS downloads to unmetered Wi-Fi connections.
- Note: Android only exposes notification media that sending apps attach inside notification extras (`EXTRA_PICTURE` or readable `MessagingStyle` `content://` URIs) or direct media links.

---

## Privacy & Security

- **Opt-In Only** — Notifications from disabled apps are ignored immediately before storage or upload.
- **No Broad Storage Permissions** — Uses app-private storage, `FileProvider`, zero-permission `MediaStore`, and the system document picker.
- **Play-Compliant App Discovery** — Uses `<queries>` for `MAIN`/`LAUNCHER` intents instead of `QUERY_ALL_PACKAGES`.
- **URL Validation** — Only accepts valid HTTPS `script.google.com` / `script.googleusercontent.com` Web App URLs.
- **On-Device App Lock** — PIN/password hashes are derived with salted `PBKDF2-HMAC-SHA256` and never stored in plaintext.

---

## Android Permissions

| Permission | Reason |
| :--- | :--- |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Read notifications from user-authorized apps (enabled manually by the user in Android Settings). |
| `INTERNET` & `ACCESS_NETWORK_STATE` | Sync records to Google Sheets and optionally auto-download HTTPS media links (respecting Wi-Fi-only settings). |
| `USE_BIOMETRIC` | Optional fingerprint/face unlock for App Security lock. |
| `POST_NOTIFICATIONS` | Optional runtime permission used only when sending a local test alert from the Dashboard. |

---

## Local Database Schema

Room database (v3) includes:

- **`saved_notifications`** — Parsed notification records with unique `notificationId`, `syncStatus`, calendar-aware `deleteAt`, `isStarred`, and `isArchived`.
- **`media_attachments`** — Local file path, MIME type, media category, file size, and expiry timestamp.
- **`authorized_apps`** — Per-app collection toggle and statistics.
- **`sync_logs`** — Audit trail of Google Sheets upload attempts.
- **`cleanup_logs`** — History of automatic and manual retention cleanups.

---

## Getting Started & Build

### Prerequisites

- Android Studio (latest stable)
- JDK 11+
- Android SDK (`minSdk 24`, `compileSdk 37`, `targetSdk 37`)

### Build & Run Tests

```bash
# Clone the repository
git clone <your-github-repo-url>
cd <repository-folder>

# Build debug APK
./gradlew assembleDebug

# Run local unit & Robolectric tests
./gradlew :app:testDebugUnitTest
```

> **Note:** Version information shown on the **About** page is read automatically from Android package configuration (`versionName` / `versionCode` in `app/build.gradle.kts`).

---

## Developer

- **Name:** Amzad Hossain
- **Website:** [https://amzadmah.blogspot.com/?m=1](https://amzadmah.blogspot.com/?m=1)
