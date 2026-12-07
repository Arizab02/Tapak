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
[![Release](https://img.shields.io/badge/Release-v1.0.0-2EA043?logo=android&logoColor=white)](https://github.com/Arizab02/Tapak/releases)

[**Download Tapak v1.0.0 APK] (https://github.com/Arizab02/Tapak/releases/tag/v1.0.0)

</div>

---

## Design & Visual Identity

**Tapak** (*"footprint / step"*) pairs tactile daily tracking with visual proof over time:

- **Hand-Drawn Ink & Paper Identity:** Custom cross-hatched two-footprint emblem on warm paper (`#F6F1EB`), adapted into Android adaptive launcher icons.
- **Borderless Material Design 3:** Zero `BorderStroke` card outlines—relying on **Filled Tonal Surfaces** (`surfaceContainerLow` / `surfaceContainerHigh`), expressive radii, and tabular numerals (`tnum`).
- **Adaptive Navigation:** Bold `28.sp` Top App Bar with a top-right Settings gear, a floating capsule bottom bar (`Habits` · `Tasks` · `Insight`) in portrait, and a vertically centered `NavigationRail` (`840.dp` max-width) in landscape.

---

## Core Features

### 1. Habits & Connected Pill Streaks
- **Connected Pill Strip (`SUN–SAT`):** Adjacent completed days merge horizontally into continuous colored capsules with haptic feedback.
- **Pre-Start Date Locking:** Dates before `createdAtEpochDay` are visually dimmed and locked across cards, calendars, and heatmaps (editable via the **Edit Habit** dialog).
- **Eligible-Day Consistency:** Calculates percentages strictly across `[max(createdAt, today - 29), today]` alongside a `20.dp` consistency ring and streak cards.

### 2. Visual Progress Suite
- **Private Photo Vault:** Stores compressed photos locally in `Context.filesDir/habit_progress/{habitId}/` with zero broad media permissions.
- **Day 1 Baseline & CameraX Ghost Overlay:** Pin a Day 1 reference photo and align new shots using an optional translucent overlay.
- **Batch EXIF Auto-Sort:** Multi-select up to 30 photos via `PickMultipleVisualMedia`; `ExifInterface` (`TAG_DATETIME_ORIGINAL`) slots photos onto exact dates, prompting manual confirmation if metadata is missing.
- **Before & After + 9:16 Reels:** Interactive split-screen comparison slider with watermarked PNG export, plus on-device `1080x1920` `.mp4` timelapse generation via native `MediaCodec` + `MediaMuxer`.

### 3. Dedicated `Insight` Analytics
- **Scoped Filters & Sparklines:** Filter by **All Habits** or a single habit across `7D`, `30D`, and `All Time`, featuring **Consistency Trend** and **Progress Metric** (auto-parsed numbers from photo captions with photo-count fallback) `Canvas` sparklines.
- **Interactive 12-Week Heatmap & Bento Summary:** Tap eligible past cells for 1-tap backfill, paired with a 2x2 summary grid (**Best Streak**, **Check-Ins**, **Tasks Done**, **Progress Photos**).

### 4. Tasks, Date-Range Recurrence & Exact Alarms
- **5-State Workflow & Priority Bar:** `TO_DO` · `ON_GOING` · `SUCCESS` · `FAILED` · `SKIPPED` via a right-edge status dropdown, left `6.dp` priority bar, and long-press multi-select (copy as Markdown/numbered list or duplicate to date).
- **Date-Range Recurrence:** Synchronized `Day / Month / Year` dropdowns + M3 `DatePickerDialog`, 7 weekday toggles (`S M T W T F S`) with active **Start/End Date Range**, and auto-reset to `TO_DO` upon completion.
- **Exact Alarms:** Schedules notifications or `RingtoneManager.TYPE_ALARM` alerts via `AlarmManager.setExactAndAllowWhileIdle()` (with `setAndAllowWhileIdle()` fallback, `BootCompletedReceiver` persistence, and **Mark Success** / **Snooze 10m** actions).

### 5. Widgets, Customization & Backup
- **Jetpack Glance M3 Widgets:** Interactive **Habit Tracker** (8-week heatmap + 1-tap check-in) and **Task Checker** home screen widgets.
- **Bilingual & Color Studio:** English & Bahasa Indonesia switcher, Light/Dark/AMOLED themes, Wallpaper Dynamic Color or custom **Primary · Secondary · Tertiary** seed colors, Corner Geometry (`Crisp`, `Standard M3`, `Expressive`), and Layout Density.
- **Portable Backup Vault:** Exports WAL-checkpointed `.zip` archives (`tapak_backup_YYYYMMDD.zip` with `tapak.db`, settings JSON, and photos) or raw `.db` files via Storage Access Framework.

---

## Tech Stack & Permissions

| Layer | Technology |
| :--- | :--- |
| **Core & UI** | Kotlin `2.4.21`, Coroutines/Flow, Jetpack Compose (`BOM 2024.09.00`), Material Design 3, Navigation Compose `2.8.9` |
| **Data & Backup** | Room `2.7.0` (KSP), DataStore `1.1.7`, `kotlinx.serialization-json` `1.8.0`, SAF `.zip` Vault |
| **Media & Widgets** | CameraX `1.5.0`, Android Photo Picker, ExifInterface `1.4.2`, Coil 3 `3.1.0`, `MediaCodec` + `MediaMuxer`, Jetpack Glance `1.2.0` |
| **Permissions** | `CAMERA` (in-app capture), `POST_NOTIFICATIONS` (Android 13+), `SCHEDULE_EXACT_ALARM` (optional exact alerts), `RECEIVE_BOOT_COMPLETED`, `VIBRATE` *(zero broad media/storage permissions)* |

---

## Installation & Build

### Option 1: Install Pre-Built APK
1. Download `Tapak-v1.0.0.apk` from the [`release/`](release/) directory (Android `7.0+` / API `24+`).
2. Open the `.apk` file on your device and allow installation from unknown sources if prompted.

### Option 2: Build from Source
```bash
git clone [https://github.com/Arizab02/tapak.git](https://github.com/Arizab02/tapak.git)
cd tapak

# Run unit tests & build debug APK
./gradlew testDebugUnitTest assembleDebug
# Build debug APK (signed with debug.keystore)
gradle :app:assembleDebug
```

*(In Android Studio, open the project root, let Gradle sync, and click **Run 'app'** targeting an API 24–36 device or emulator.)*
