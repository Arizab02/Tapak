<div align="center">

<img src="assets/tapak_logo.png" alt="Tapak Footprint Emblem" width="180" />

# Tapak

**Every step leaves a mark.**  
An offline-first Android **Habit, Visual Progress, Insight Analytics & Task Tracker** crafted with **Kotlin**, **Jetpack Compose**, and **Google Material Design 3 (Material You)**.

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.09-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Material 3](https://img.shields.io/badge/Material%20Design-3-0B57D0?logo=materialdesign&logoColor=white)](https://m3.material.io/)
[![Room](https://img.shields.io/badge/Room-2.7.0-3DDC84?logo=android&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![CameraX](https://img.shields.io/badge/CameraX-1.5.0-146C43)](https://developer.android.com/media/camera/camerax)
[![Glance Widgets](https://img.shields.io/badge/Jetpack%20Glance-1.2.0-9A4523)](https://developer.android.com/develop/ui/compose/glance)

[**Download Tapak v1.0.0 APK (`release/Tapak-v1.0.0.apk`)**](release/Tapak-v1.0.0.apk)

</div>

---

## Philosophy & Visual Identity

**Tapak** (Indonesian for *"footprint / step"*) unites tactile daily discipline with visual proof over time:

- **Hand-Drawn Ink & Paper Roots:** Anchored by Tapak's signature two-footprint cross-hatched ink emblem on warm paper (`#F6F1EB`), seamlessly adapted into Android adaptive launcher icons (`ic_launcher` & `ic_launcher_round`) and in-app identity.
- **Anti-Slop Google Material Design 3:** Zero `BorderStroke` outlines on cards. Visual hierarchy comes purely from borderless **Filled Tonal Surfaces** (`surfaceContainerLow` / `surfaceContainerHigh`), generous `20.dp–24.dp` radii, and tabular numerals (`fontFeatureSettings = "tnum"`).
- **Metrolist-Inspired Chrome & Adaptive Ergonomics:**
  - Bold `28.sp` ExtraBold Top App Bar with live date + summary subtitle and a dedicated Settings gear button—never crowding the bottom bar.
  - Floating capsule bottom navigation bar (`Habits` · `Tasks` · `Insight`) in portrait mode.
  - Vertically centered `NavigationRail` + `840.dp` max-width centered content container in landscape and tablet layouts.

---

## Complete Feature Breakdown

### 1. Habits, Connected Pill Streaks & Pre-Start Date Locking
- **Connected Pill Weekly Strip (`SUN–SAT`):** Adjacent completed days fuse horizontally into continuous colored pill capsules with haptic feedback.
- **Strict Pre-Start Date Locking:** Dates earlier than `habit.createdAtEpochDay` are automatically locked across the weekly card strip, monthly calendar, and Insight heatmap—visually dimmed and non-clickable so history cannot be accidentally inflated.
- **Intentional Start Date Editing:** Adjust `Started on` inside the **New / Edit Habit** modal via an M3 `DatePickerDialog` whenever a habit's true start date needs correction.
- **Accurate Eligible-Days Consistency (`30D` & Detail Ring):**
  - Calculates consistency strictly over eligible days `[max(createdAt, today - 29), today]` (`completedDays / totalEligibleDays * 100`), excluding pre-start dates and future dates.
- **Asymmetric Habit Detail Hero:** Displays a thick `20.dp` circular consistency ring alongside stacked `Started on`, `Best streak`, and `Current streak` metric tiles, plus Archive/Restore and Delete management.

### 2. Visual Progress Suite (Day 1 Baseline, CameraX, EXIF & Reels)
- **Private Scoped Photo Vault:** All captured and imported progress photos are compressed and stored privately in `Context.filesDir/habit_progress/{habitId}/`—never cluttered by gallery cleanups and requiring zero broad media permissions.
- **Day 1 Starting Point (Baseline):** Pin your Day 1 reference photo and compare every milestone (`Day N`) relative to it.
- **In-App CameraX Capture + Ghost Overlay:** Take progress shots right inside Tapak with an optional translucent Day 1 Baseline overlay to align posture, framing, and lighting.
- **Batch EXIF Auto-Sort (`PickMultipleVisualMedia`):** Multi-select up to 30 gallery photos using Android's zero-permission Photo Picker; `ExifInterface` reads original capture timestamps (`TAG_DATETIME_ORIGINAL`) to slot photos onto exact calendar dates, prompting a confirmation sheet when EXIF metadata is missing.
- **Interactive Before & After Compare + PNG Export:** Drag a split-screen slider comparing any two dates with day badges (`Day 1 vs Day N`) and export watermarked side-by-side PNGs via `FileProvider`.
- **Native 9:16 Timelapse Reels Generator:** Encodes crisp `1080x1920` `.mp4` vertical videos directly on-device using native `MediaCodec` + `MediaMuxer` with configurable start/end date filters, per-frame duration, and day watermark overlays.

### 3. Dedicated `Insight` Analytics Tab (GymMane Style)
- **Dual Filter Controls:** Scope metrics to **All Habits** or any single habit across **Week (`7D`)**, **30D**, and **All Time**.
- **2-Column Smooth Sparkline Cards:**
  - **CONSISTENCY TREND:** Percentage over active eligible days with a smooth Bezier `Canvas` gradient sparkline.
  - **PROGRESS METRIC:** Auto-parses numeric measurements from photo captions and habit notes (e.g., `"68.5 kg"` -> `68.5`), cleanly falling back to daily logged progress photo counts when no numbers are recorded.
- **Full-Width Interactive 12-Week Contribution Heatmap:** Color-graded rounded matrix with month headers (`Oct`, `Nov`, `Dec`), left weekday letters, pre-start date locking, and 1-tap backfill on eligible past/today squares.
- **2x2 Bento Summary Grid:** Tracks **Best Streak**, **Check-Ins**, **Tasks Done**, and **Progress Photos**.

### 4. Tasks, 5-State Workflow, Repeat Ranges & Exact Alarms
- **5-State Status Workflow:** `TO_DO` (default on creation) · `ON_GOING` · `SUCCESS` (strikethrough card) · `FAILED` · `SKIPPED`—switched seamlessly via a right-edge status dropdown menu on each `TodoCard`.
- **Left Priority Color Bar & Multi-Select Actions:** Full-height `6.dp` priority accent bar (`High`, `Medium`, `Low`), long-press multi-select batch status updates, Markdown/numbered list clipboard export, and duplicate-to-date actions.
- **Clean Task Form Sheet:** Synchronized `Day / Month / Year` dropdowns + M3 `DatePickerDialog` button, Google Clock-style 7 weekday toggles (`S M T W T F S`) with **Active Start/End Date Range** (`RecurrenceRangeEngine`), and recurring auto-reset back to `TO_DO` on completion.
- **Exact Alarms with Graceful Fallback:** Schedules reminders (`Notification` or full `RingtoneManager.TYPE_ALARM` + vibration) via `AlarmManager.setExactAndAllowWhileIdle()`, falling back cleanly to `setAndAllowWhileIdle()` if `SCHEDULE_EXACT_ALARM` isn't granted, re-syncing after device reboot (`BootCompletedReceiver`), and offering **Mark Success** + **Snooze 10m** actions right on the notification.

### 5. Home Screen Widgets, Localization, Color Studio & Portable Backup
- **Two Jetpack Glance M3 Widgets:**
  - **Tapak Habit Tracker:** 8-week contribution heatmap + 1-tap check-in button (combined or pinned to a favorite habit).
  - **Tapak Task Checker:** Active tasks list with due dates/reminder times and 1-tap **✓** completion (automatically cancels alarms and schedules the next recurring occurrence).
- **Bilingual Localization:** Full **English** and **Bahasa Indonesia** UI strings (`System`, `Bahasa Indonesia`, `English`).
- **Theme & Color Studio:** Light / Dark / System theme, optional **AMOLED Pure Black**, Android 12+ Wallpaper Dynamic Color, or custom **Primary · Secondary · Tertiary** seed color pickers with curated M3 presets, Corner Geometry (`Crisp`, `Standard M3`, `Expressive`), and Layout Density (`Comfortable`, `Compact`).
- **Portable Backup & Restore Vault:** Exports WAL-checkpointed backups (`tapak_backup_YYYYMMDD.zip` containing `tapak.db`, DataStore settings JSON, and all private progress photos) or raw `.db` files via Android Storage Access Framework (`CreateDocument` / `OpenDocument`).

---

## Architecture & Directory Structure

Tapak follows **Clean Architecture + Unidirectional Data Flow (MVVM/MVI)** with explicit separation across `data`, `domain`, `ui`, `alarm`, and `widget` layers:

```
┌─────────────────────────────────────────────────────────────────────────┐
│                            UI & Entry Layer                             │
│  TapakNavGraph (Capsule Nav / NavigationRail) · Screens · ViewModels    │
│  Jetpack Glance Widgets (HeatmapTrackerWidget, TodoReminderWidget)      │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ StateFlow / Intents
┌───────────────────────────────▼─────────────────────────────────────────┐
│                             Domain Layer                                │
│  StreakHeatmapCalculator · InsightCalculator · RecurrenceRangeEngine    │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │ Coroutines / Flow
┌───────────────────────────────▼─────────────────────────────────────────┐
│                              Data Layer                                 │
│  HabitRepository · TodoRepository · TapakDatabase (Room v2 + WAL)       │
│  SettingsRepository (DataStore) · ProgressPhotoStorageManager (EXIF)    │
│  ComparisonImageExporter · TimelapseReelsEncoder (MediaCodec)           │
│  BackupRestoreManager (SAF .zip/.db) · TaskAlarmScheduler               │
└─────────────────────────────────────────────────────────────────────────┘
```

```text
Tapak/
├── assets/
│   └── tapak_logo.png                        # Hand-drawn ink footprint emblem for README & docs
├── release/
│   └── Tapak-v1.0.0.apk                      # Compiled & signed installable Android APK
├── app/
│   ├── build.gradle.kts                      # com.tapak.app configuration (SDK 36, minSdk 24)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml           # App components, receivers, widgets & least-privilege permissions
│       │   ├── res/
│       │   │   ├── drawable/                 # Adaptive icon foreground/background & tapak_brand_emblem.png
│       │   │   ├── mipmap-*/                 # Non-adaptive & round launcher PNGs (mdpi..xxxhdpi)
│       │   │   ├── values/ & values-in/      # English & Indonesian resource strings
│       │   │   └── xml/                      # FileProvider paths & Glance widget metadata
│       │   └── java/com/tapak/app/
│       │       ├── MainActivity.kt
│       │       ├── TapakApplication.kt       # Manual DI container (TapakContainer)
│       │       ├── alarm/
│       │       │   ├── BootCompletedReceiver.kt
│       │       │   ├── TaskAlarmReceiver.kt
│       │       │   └── TaskAlarmScheduler.kt
│       │       ├── data/
│       │       │   ├── backup/               # BackupRestoreManager.kt
│       │       │   ├── local/                # TapakDatabase, DAO, Entities, TypeConverters, Models
│       │       │   ├── media/                # Storage, EXIF parser, Comparison PNG, MediaCodec Reels
│       │       │   ├── preferences/          # SettingsRepository, AppSettingsModels
│       │       │   └── repository/           # HabitRepository, TodoRepository
│       │       ├── domain/
│       │       │   ├── habit/                # StreakHeatmapCalculator, InsightCalculator
│       │       │   └── todo/                 # RecurrenceRangeEngine
│       │       ├── ui/
│       │       │   ├── components/           # ConnectedPillStreak, InteractiveContributionHeatmap, HabitIcons
│       │       │   ├── i18n/                 # AppStrings (EN / ID runtime localization)
│       │       │   ├── navigation/           # TapakNavGraph (Type-safe routes + adaptive layout)
│       │       │   ├── screens/              # Habits, HabitDetail, CameraCapture, Compare, Reels, Insight, Todos, Settings
│       │       │   ├── theme/                # Theme, Type, M3ColorGenerator
│       │       │   └── viewmodel/            # StateFlow ViewModels
│       │       └── widget/
│       │           ├── HeatmapTrackerWidget.kt
│       │           ├── TodoReminderWidget.kt
│       │           └── WidgetRefresher.kt
│       ├── test/java/com/tapak/app/          # Unit tests (Recurrence, Streaks, Consistency, Insight, Converters)
│       └── androidTest/java/com/tapak/app/   # Package verification test
└── gradle/libs.versions.toml
```

---

## Tech Stack

| Layer | Library / API | Version | Purpose |
| :--- | :--- | :--- | :--- |
| **Language & Concurrency** | Kotlin, Coroutines & Flow | `2.4.21` / `1.10.2` | Type-safe reactive state & background I/O |
| **UI & Navigation** | Jetpack Compose BOM, Material 3, Navigation Compose | `2024.09.00` / `2.8.9` | Expressive M3 UI, dynamic theming & type-safe routes |
| **Persistence** | Room Database (KSP) & DataStore Preferences | `2.7.0` / `1.1.7` | Offline-first SQLite entities (`version = 2`) & settings |
| **Camera & Photos** | CameraX, Android Photo Picker, ExifInterface, Coil 3 | `1.5.0` / `1.4.2` / `3.1.0` | In-app capture, zero-permission picker & EXIF date sorting |
| **Video Encoding** | Android `MediaCodec` + `MediaMuxer` | Platform Native | Hardware-accelerated `1080x1920` `.mp4` Timelapse Reels |
| **Home Screen Widgets** | Jetpack Glance (`glance-appwidget`, `glance-material3`) | `1.2.0` | Interactive M3 Heatmap & Task Checker widgets |
| **Serialization** | `kotlinx.serialization-json` | `1.8.0` | Navigation keys & portable backup preferences JSON |

---

## Permissions Justification (Google Play Policy Compliant)

Tapak strictly minimizes permissions and **never requests broad external storage or media read permissions** (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`):

| Permission | Justification |
| :--- | :--- |
| `CAMERA` | Requested at runtime only when opening **CameraX** for aligned visual progress capture (with optional Day 1 Ghost Overlay). |
| `POST_NOTIFICATIONS` | Requested at runtime (Android 13+) to deliver scheduled task reminders with **Mark Success** and **Snooze 10m** actions. |
| `SCHEDULE_EXACT_ALARM` | Optional user-granted permission (Android 12+) for exact-minute task alarms; gracefully falls back to `setAndAllowWhileIdle()` if denied. |
| `RECEIVE_BOOT_COMPLETED` | Re-schedules active task alarms automatically after device restart. |
| `VIBRATE` | Haptic alert feedback when task alarms fire. |

---

## Installation & Building

### Option 1: Install Pre-Built APK Directly
1. Download [`release/Tapak-v1.0.0.apk`](release/Tapak-v1.0.0.apk) onto your Android device (`Android 7.0+` / API `24+`).
2. Tap the downloaded `.apk` file and allow installation from your browser or file manager if prompted.

### Option 2: Build from Source
```bash
# Clone the repository
git clone https://github.com/your-username/tapak.git
cd tapak

# Run unit tests
gradle :app:testDebugUnitTest

# Build debug APK (signed with debug.keystore)
gradle :app:assembleDebug
```
*(In Android Studio, open the project root, let Gradle sync, and click **Run 'app'** targeting an API 24–36 device or emulator.)*
