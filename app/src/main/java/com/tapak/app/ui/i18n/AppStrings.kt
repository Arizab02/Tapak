package com.tapak.app.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoPriority
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.data.preferences.AppLanguage
import com.tapak.app.data.preferences.CornerStyle
import com.tapak.app.data.preferences.ThemeMode
import com.tapak.app.data.preferences.UiDensity
import com.tapak.app.domain.habit.InsightRange
import java.time.DayOfWeek
import java.util.Locale

@Immutable
data class AppStrings(
  val isIndonesian: Boolean,
  val appBrandTitle: String,
  val navHabits: String,
  val navTodos: String,
  val navInsight: String,
  val navSettings: String,
  val todayHeader: String,
  val habitsDoneCount: (Int, Int) -> String,
  val currentStreakLabel: String,
  val longestStreakLabel: String,
  val startedOnLabel: String,
  val consistencyScoreLabel: String,
  val monthlyCalendarTitle: String,
  val daysUnit: String,
  val thisWeekLabel: String,
  val visualTrackingBadge: String,
  val addHabit: String,
  val editHabit: String,
  val habitTitleLabel: String,
  val habitDescLabel: String,
  val habitTargetDaysLabel: (Int) -> String,
  val habitVisualSwitchLabel: String,
  val habitVisualSwitchDesc: String,
  val habitColorLabel: String,
  val habitIconLabel: String,
  val save: String,
  val cancel: String,
  val delete: String,
  val archive: String,
  val unarchive: String,
  val archivedHabitsTitle: String,
  val noHabitsTitle: String,
  val noHabitsSubtitle: String,
  val checkInToday: String,
  val checkedInToday: String,
  val combinedHeatmapTitle: String,
  val yearlyHeatmapTitle: String,
  val visualProgressTitle: String,
  val baselineDay1Title: String,
  val baselineBadge: String,
  val setAsBaseline: String,
  val captureCameraX: String,
  val batchImportPicker: String,
  val singlePhotoForDate: String,
  val compareBeforeAfter: String,
  val generateReels: String,
  val noPhotosTitle: String,
  val noPhotosSubtitle: String,
  val confirmPhotoDatesTitle: String,
  val confirmPhotoDatesSubtitle: String,
  val savePhotosCount: (Int) -> String,
  val dateMissingExifHint: String,
  val captionMetricHint: String,
  val dayNLabel: (Long) -> String,
  val compareTitle: String,
  val compareDayVsDay: (Long, Long) -> String,
  val exportComparisonPng: String,
  val needTwoPhotosForCompare: String,
  val reelsTitle: String,
  val reelsStartDate: String,
  val reelsEndDate: String,
  val reelsSpeedLabel: String,
  val reelsStartRender: String,
  val reelsRenderingProgress: (Int) -> String,
  val reelsReadyTitle: String,
  val shareReelsMp4: String,
  val reelsPhotosIncluded: (Int) -> String,
  val cameraPermissionTitle: String,
  val cameraPermissionBody: String,
  val grantPermission: String,
  val ghostOverlayToggle: String,
  val capturePhotoBtn: String,
  // Insight Tab
  val insightTitle: String,
  val insightSubtitle: String,
  val allHabitsScope: String,
  val rangeWeek: String,
  val range30Days: String,
  val rangeAllTime: String,
  val consistencyTrendTitle: String,
  val progressMetricTitle: String,
  val progressMetricParsedSub: String,
  val progressMetricPhotoFallbackSub: String,
  val tapCellBackfillHint: String,
  val backfillConfirmedMsg: (String) -> String,
  val bentoBestStreak: String,
  val bentoCheckIns: String,
  val bentoTasksDone: String,
  val bentoProgressPhotos: String,
  // Tasks Tab & Form
  val todoTitle: String,
  val todoSubtitleCount: (Int) -> String,
  val addTodo: String,
  val editTodo: String,
  val todoNameLabel: String,
  val todoNotesLabel: String,
  val todoDueDateLabel: String,
  val dateDayLabel: String,
  val dateMonthLabel: String,
  val dateYearLabel: String,
  val todoPriorityLabel: String,
  val repeatScheduleLabel: String,
  val repeatActiveRangeLabel: String,
  val repeatStartDateLabel: String,
  val repeatEndDateLabel: String,
  val repeatForeverOption: String,
  val repeatOnceSummary: String,
  val reminderSectionLabel: String,
  val reminderOff: String,
  val reminderNotification: String,
  val reminderAlarm: String,
  val reminderTimeLabel: String,
  val reminderOffsetLabel: String,
  val offsetAtTime: String,
  val offset10mBefore: String,
  val offset30mBefore: String,
  val offset1hBefore: String,
  val exactAlarmFallbackHint: String,
  val enableExactAlarmAction: String,
  val exactAlarmPermissionTitle: String,
  val exactAlarmStatusGranted: String,
  val exactAlarmStatusInexact: String,
  val actionMarkSuccess: String,
  val actionSnooze10m: String,
  val taskReminderNotificationBody: String,
  val filterAll: String,
  val filterActive: String,
  val selectedCount: (Int) -> String,
  val copyMarkdown: String,
  val copyNumbered: String,
  val duplicateToday: String,
  val duplicateToDate: String,
  val batchStatus: String,
  val copiedToClipboard: String,
  val duplicatedTasks: (Int) -> String,
  val noTodosTitle: String,
  val noTodosSubtitle: String,
  // Settings
  val settingsTitle: String,
  val languageSection: String,
  val languageSystem: String,
  val languageIndonesian: String,
  val languageEnglish: String,
  val appearanceSection: String,
  val themeModeLabel: String,
  val themeSystem: String,
  val themeLight: String,
  val themeDark: String,
  val amoledDarkLabel: String,
  val amoledDarkDesc: String,
  val dynamicColorLabel: String,
  val dynamicColorDesc: String,
  val colorStudioTitle: String,
  val primaryColorLabel: String,
  val secondaryColorLabel: String,
  val tertiaryColorLabel: String,
  val curatedPalettesLabel: String,
  val livePreviewLabel: String,
  val cornerStyleLabel: String,
  val densityLabel: String,
  val widgetSettingsSection: String,
  val pinnedWidgetHabitLabel: String,
  val allHabitsCombinedOption: String,
  val backupSection: String,
  val lastBackupLabel: String,
  val neverBackedUp: String,
  val exportFullBackupZip: String,
  val exportFullBackupDesc: String,
  val exportDatabaseOnly: String,
  val exportDatabaseOnlyDesc: String,
  val restoreFromZip: String,
  val restoreFromZipDesc: String,
  val backupSuccessMsg: String,
  val restoreSuccessMsg: String,
  val operationFailedPrefix: String,
) {
  fun statusLabel(status: TodoStatus): String {
    return if (isIndonesian) {
      when (status) {
        TodoStatus.TO_DO -> "To-Do"
        TodoStatus.ON_GOING -> "On Going"
        TodoStatus.SUCCESS -> "Sukses"
        TodoStatus.FAILED -> "Gagal"
        TodoStatus.SKIPPED -> "Dilewati"
      }
    } else {
      when (status) {
        TodoStatus.TO_DO -> "To-Do"
        TodoStatus.ON_GOING -> "On Going"
        TodoStatus.SUCCESS -> "Success"
        TodoStatus.FAILED -> "Failed"
        TodoStatus.SKIPPED -> "Skipped"
      }
    }
  }

  fun priorityLabel(priority: TodoPriority): String {
    return if (isIndonesian) {
      when (priority) {
        TodoPriority.LOW -> "Rendah"
        TodoPriority.MEDIUM -> "Sedang"
        TodoPriority.HIGH -> "Tinggi"
      }
    } else {
      when (priority) {
        TodoPriority.LOW -> "Low"
        TodoPriority.MEDIUM -> "Medium"
        TodoPriority.HIGH -> "High"
      }
    }
  }

  fun reminderTypeLabel(type: ReminderType): String =
    when (type) {
      ReminderType.OFF -> reminderOff
      ReminderType.NOTIFICATION -> reminderNotification
      ReminderType.ALARM -> reminderAlarm
    }

  fun insightRangeLabel(range: InsightRange): String =
    when (range) {
      InsightRange.WEEK -> rangeWeek
      InsightRange.MONTH_30 -> range30Days
      InsightRange.ALL_TIME -> rangeAllTime
    }

  fun weekdayShortSundayFirst(dayOfWeek: DayOfWeek): String {
    return if (isIndonesian) {
      when (dayOfWeek) {
        DayOfWeek.SUNDAY -> "M"
        DayOfWeek.MONDAY -> "S"
        DayOfWeek.TUESDAY -> "S"
        DayOfWeek.WEDNESDAY -> "R"
        DayOfWeek.THURSDAY -> "K"
        DayOfWeek.FRIDAY -> "J"
        DayOfWeek.SATURDAY -> "S"
      }
    } else {
      when (dayOfWeek) {
        DayOfWeek.SUNDAY -> "S"
        DayOfWeek.MONDAY -> "M"
        DayOfWeek.TUESDAY -> "T"
        DayOfWeek.WEDNESDAY -> "W"
        DayOfWeek.THURSDAY -> "T"
        DayOfWeek.FRIDAY -> "F"
        DayOfWeek.SATURDAY -> "S"
      }
    }
  }

  fun weekdayThreeLetter(dayOfWeek: DayOfWeek): String {
    return if (isIndonesian) {
      when (dayOfWeek) {
        DayOfWeek.SUNDAY -> "Min"
        DayOfWeek.MONDAY -> "Sen"
        DayOfWeek.TUESDAY -> "Sel"
        DayOfWeek.WEDNESDAY -> "Rab"
        DayOfWeek.THURSDAY -> "Kam"
        DayOfWeek.FRIDAY -> "Jum"
        DayOfWeek.SATURDAY -> "Sab"
      }
    } else {
      when (dayOfWeek) {
        DayOfWeek.SUNDAY -> "Sun"
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
      }
    }
  }

  fun themeModeLabel(mode: ThemeMode): String =
    when (mode) {
      ThemeMode.SYSTEM -> themeSystem
      ThemeMode.LIGHT -> themeLight
      ThemeMode.DARK -> themeDark
    }

  fun cornerStyleLabel(style: CornerStyle): String =
    if (isIndonesian) {
      when (style) {
        CornerStyle.CRISP -> "Tegas"
        CornerStyle.STANDARD_M3 -> "Standar M3"
        CornerStyle.EXPRESSIVE -> "Ekspresif"
      }
    } else {
      when (style) {
        CornerStyle.CRISP -> "Crisp"
        CornerStyle.STANDARD_M3 -> "Standard M3"
        CornerStyle.EXPRESSIVE -> "Expressive"
      }
    }

  fun densityLabel(density: UiDensity): String =
    if (isIndonesian) {
      when (density) {
        UiDensity.COMFORTABLE -> "Lega"
        UiDensity.COMPACT -> "Padat"
      }
    } else {
      when (density) {
        UiDensity.COMFORTABLE -> "Comfortable"
        UiDensity.COMPACT -> "Compact"
      }
    }
}

val EnglishStrings =
  AppStrings(
    isIndonesian = false,
    appBrandTitle = "Tapak",
    navHabits = "Habits",
    navTodos = "Tasks",
    navInsight = "Insight",
    navSettings = "Settings",
    todayHeader = "Today",
    habitsDoneCount = { done, total -> "$done of $total completed" },
    currentStreakLabel = "Current streak",
    longestStreakLabel = "Best streak",
    startedOnLabel = "Started on",
    consistencyScoreLabel = "30D consistency",
    monthlyCalendarTitle = "Monthly Calendar",
    daysUnit = "days",
    thisWeekLabel = "This week",
    visualTrackingBadge = "Visual",
    addHabit = "New Habit",
    editHabit = "Edit Habit",
    habitTitleLabel = "Habit Name",
    habitDescLabel = "Goal or cue (optional)",
    habitTargetDaysLabel = { days -> "Weekly target: $days days" },
    habitVisualSwitchLabel = "Visual Progress Photos",
    habitVisualSwitchDesc = "Track Day 1 Baseline, Before/After & Timelapse Reels",
    habitColorLabel = "Accent Color",
    habitIconLabel = "Icon",
    save = "Save",
    cancel = "Cancel",
    delete = "Delete",
    archive = "Archive",
    unarchive = "Restore",
    archivedHabitsTitle = "Archived Habits",
    noHabitsTitle = "No habits yet",
    noHabitsSubtitle = "Add a habit to track daily check-ins, connected streaks, and visual progress.",
    checkInToday = "Check in",
    checkedInToday = "Done today",
    combinedHeatmapTitle = "Contribution Heatmap",
    yearlyHeatmapTitle = "Contribution Heatmap",
    visualProgressTitle = "Visual Progress",
    baselineDay1Title = "Day 1 Starting Point",
    baselineBadge = "Day 1 Baseline",
    setAsBaseline = "Set Baseline",
    captureCameraX = "Camera",
    batchImportPicker = "Batch EXIF Import",
    singlePhotoForDate = "Pick for Date",
    compareBeforeAfter = "Compare",
    generateReels = "Reels",
    noPhotosTitle = "No progress photos yet",
    noPhotosSubtitle = "Capture with CameraX or batch-import gallery photos to auto-slot by EXIF date.",
    confirmPhotoDatesTitle = "Confirm Photo Dates",
    confirmPhotoDatesSubtitle = "Verify or adjust calendar dates before saving.",
    savePhotosCount = { count -> "Save $count photo(s)" },
    dateMissingExifHint = "No EXIF date found — check date",
    captionMetricHint = "Caption or metric (e.g. 68.5 kg)",
    dayNLabel = { day -> "Day $day" },
    compareTitle = "Before & After",
    compareDayVsDay = { d1, d2 -> "Day $d1 vs Day $d2" },
    exportComparisonPng = "Export & Share PNG",
    needTwoPhotosForCompare = "Add at least 2 photos on different dates to compare progress.",
    reelsTitle = "Timelapse Reels Studio",
    reelsStartDate = "Start Date",
    reelsEndDate = "End Date",
    reelsSpeedLabel = "Frame Duration",
    reelsStartRender = "Render 9:16 MP4",
    reelsRenderingProgress = { pct -> "Encoding MP4... $pct%" },
    reelsReadyTitle = "Reel Ready",
    shareReelsMp4 = "Share MP4 Reel",
    reelsPhotosIncluded = { count -> "$count chronological photos selected" },
    cameraPermissionTitle = "Camera access needed",
    cameraPermissionBody = "Grant camera access to capture aligned progress photos inside Tapak.",
    grantPermission = "Allow Camera",
    ghostOverlayToggle = "Day 1 Ghost Overlay",
    capturePhotoBtn = "Capture",
    insightTitle = "Insight",
    insightSubtitle = "Consistency, metrics & heatmap",
    allHabitsScope = "All Habits",
    rangeWeek = "Week",
    range30Days = "30D",
    rangeAllTime = "All Time",
    consistencyTrendTitle = "CONSISTENCY TREND",
    progressMetricTitle = "PROGRESS METRIC",
    progressMetricParsedSub = "Latest caption metric",
    progressMetricPhotoFallbackSub = "Progress photos logged",
    tapCellBackfillHint = "Tap any past cell to toggle missed-day backfill",
    backfillConfirmedMsg = { d -> "Updated check-in for $d" },
    bentoBestStreak = "BEST STREAK",
    bentoCheckIns = "CHECK-INS",
    bentoTasksDone = "TASKS DONE",
    bentoProgressPhotos = "PROGRESS PHOTOS",
    todoTitle = "Tasks",
    todoSubtitleCount = { count -> "$count active" },
    addTodo = "New Task",
    editTodo = "Edit Task",
    todoNameLabel = "Task Title",
    todoNotesLabel = "Details (optional)",
    todoDueDateLabel = "Due Date",
    dateDayLabel = "Day",
    dateMonthLabel = "Month",
    dateYearLabel = "Year",
    todoPriorityLabel = "Priority",
    repeatScheduleLabel = "Repeat Schedule",
    repeatActiveRangeLabel = "Active Repeat Range",
    repeatStartDateLabel = "Start",
    repeatEndDateLabel = "End",
    repeatForeverOption = "Forever",
    repeatOnceSummary = "Once",
    reminderSectionLabel = "Reminder & Alert",
    reminderOff = "Off",
    reminderNotification = "Notification",
    reminderAlarm = "Alarm",
    reminderTimeLabel = "Alert Time",
    reminderOffsetLabel = "Advance Notice",
    offsetAtTime = "At time",
    offset10mBefore = "10m before",
    offset30mBefore = "30m before",
    offset1hBefore = "1h before",
    exactAlarmFallbackHint = "Exact alarm permission is off; Tapak falls back to system inexact scheduling.",
    enableExactAlarmAction = "Allow Exact",
    exactAlarmPermissionTitle = "Exact Task Alarms",
    exactAlarmStatusGranted = "Exact alarm timing enabled",
    exactAlarmStatusInexact = "Using inexact fallback — tap to allow exact timing",
    actionMarkSuccess = "Mark Success",
    actionSnooze10m = "Snooze 10m",
    taskReminderNotificationBody = "Scheduled task reminder",
    filterAll = "All",
    filterActive = "Active",
    selectedCount = { c -> "$c selected" },
    copyMarkdown = "Copy Markdown",
    copyNumbered = "Copy Numbered",
    duplicateToday = "Copy to Today",
    duplicateToDate = "Copy to Date...",
    batchStatus = "Set Status",
    copiedToClipboard = "Copied to clipboard",
    duplicatedTasks = { c -> "Duplicated $c task(s)" },
    noTodosTitle = "No tasks yet",
    noTodosSubtitle = "Create a task with due dates, Google Clock repeats, and reminders.",
    settingsTitle = "Settings",
    languageSection = "Language",
    languageSystem = "System",
    languageIndonesian = "Bahasa Indonesia",
    languageEnglish = "English",
    appearanceSection = "Theme & Appearance",
    themeModeLabel = "Theme Mode",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    amoledDarkLabel = "AMOLED Pure Black",
    amoledDarkDesc = "Use true #000000 surfaces in dark mode",
    dynamicColorLabel = "Material You Dynamic Color",
    dynamicColorDesc = "Adapt palette from Android wallpaper (Android 12+)",
    colorStudioTitle = "Color Studio (Primary · Secondary · Tertiary)",
    primaryColorLabel = "Primary Color",
    secondaryColorLabel = "Secondary Color",
    tertiaryColorLabel = "Tertiary Color",
    curatedPalettesLabel = "M3 Quick Presets",
    livePreviewLabel = "Live Material 3 Preview",
    cornerStyleLabel = "Corner Geometry",
    densityLabel = "Layout Density",
    widgetSettingsSection = "Home Screen Widgets",
    pinnedWidgetHabitLabel = "Heatmap Widget Focus",
    allHabitsCombinedOption = "All Habits Combined",
    backupSection = "External Backup & Restore",
    lastBackupLabel = "Last Backup",
    neverBackedUp = "Never backed up",
    exportFullBackupZip = "Export Full Backup (.zip)",
    exportFullBackupDesc = "Database, private progress photos, and all theme/language settings",
    exportDatabaseOnly = "Export Database Only (.db)",
    exportDatabaseOnlyDesc = "Save raw SQLite database file outside the app",
    restoreFromZip = "Restore from Backup (.zip)",
    restoreFromZipDesc = "Import habits, photos, tasks, and theme settings from external storage",
    backupSuccessMsg = "External backup exported",
    restoreSuccessMsg = "Backup restored",
    operationFailedPrefix = "Failed: ",
  )

val IndonesianStrings =
  AppStrings(
    isIndonesian = true,
    appBrandTitle = "Tapak",
    navHabits = "Kebiasaan",
    navTodos = "Tugas",
    navInsight = "Wawasan",
    navSettings = "Setelan",
    todayHeader = "Hari Ini",
    habitsDoneCount = { done, total -> "$done dari $total selesai" },
    currentStreakLabel = "Streak saat ini",
    longestStreakLabel = "Streak terbaik",
    startedOnLabel = "Mulai tanggal",
    consistencyScoreLabel = "Konsistensi 30H",
    monthlyCalendarTitle = "Kalender Bulanan",
    daysUnit = "hari",
    thisWeekLabel = "Minggu ini",
    visualTrackingBadge = "Visual",
    addHabit = "Kebiasaan Baru",
    editHabit = "Ubah Kebiasaan",
    habitTitleLabel = "Nama Kebiasaan",
    habitDescLabel = "Tujuan atau catatan (opsional)",
    habitTargetDaysLabel = { days -> "Target mingguan: $days hari" },
    habitVisualSwitchLabel = "Foto Progres Visual",
    habitVisualSwitchDesc = "Lacak Patokan Hari ke-1, Before/After & Video Reels",
    habitColorLabel = "Warna Aksen",
    habitIconLabel = "Ikon",
    save = "Simpan",
    cancel = "Batal",
    delete = "Hapus",
    archive = "Arsipkan",
    unarchive = "Pulihkan",
    archivedHabitsTitle = "Kebiasaan Diarsipkan",
    noHabitsTitle = "Belum ada kebiasaan",
    noHabitsSubtitle = "Tambahkan kebiasaan untuk melacak check-in, streak terhubung, dan foto progres.",
    checkInToday = "Check-in",
    checkedInToday = "Selesai hari ini",
    combinedHeatmapTitle = "Heatmap Kontribusi",
    yearlyHeatmapTitle = "Heatmap Kontribusi",
    visualProgressTitle = "Progres Visual",
    baselineDay1Title = "Patokan Mulai (Hari ke-1)",
    baselineBadge = "Patokan Hari 1",
    setAsBaseline = "Jadikan Patokan",
    captureCameraX = "Kamera",
    batchImportPicker = "Impor Massal EXIF",
    singlePhotoForDate = "Pilih Tanggal",
    compareBeforeAfter = "Bandingkan",
    generateReels = "Buat Reels",
    noPhotosTitle = "Belum ada foto progres",
    noPhotosSubtitle = "Potret via CameraX atau pilih banyak foto galeri untuk sortir otomatis EXIF.",
    confirmPhotoDatesTitle = "Konfirmasi Tanggal Foto",
    confirmPhotoDatesSubtitle = "Periksa atau sesuaikan tanggal sebelum menyimpan.",
    savePhotosCount = { count -> "Simpan $count foto" },
    dateMissingExifHint = "Tanpa tanggal EXIF — periksa tanggal",
    captionMetricHint = "Keterangan atau metrik (mis. 68.5 kg)",
    dayNLabel = { day -> "Hari ke-$day" },
    compareTitle = "Before & After",
    compareDayVsDay = { d1, d2 -> "Hari ke-$d1 vs Hari ke-$d2" },
    exportComparisonPng = "Ekspor & Bagikan PNG",
    needTwoPhotosForCompare = "Tambahkan minimal 2 foto di tanggal berbeda untuk membandingkan.",
    reelsTitle = "Studio Timelapse Reels",
    reelsStartDate = "Tanggal Mulai",
    reelsEndDate = "Tanggal Akhir",
    reelsSpeedLabel = "Durasi Per Foto",
    reelsStartRender = "Render MP4 9:16",
    reelsRenderingProgress = { pct -> "Merender MP4... $pct%" },
    reelsReadyTitle = "Reels Siap",
    shareReelsMp4 = "Bagikan Video MP4",
    reelsPhotosIncluded = { count -> "$count foto kronologis dipilih" },
    cameraPermissionTitle = "Izin kamera diperlukan",
    cameraPermissionBody = "Izinkan akses kamera untuk memotret progres langsung di dalam Tapak.",
    grantPermission = "Izinkan Kamera",
    ghostOverlayToggle = "Overlay Bayangan Hari 1",
    capturePhotoBtn = "Ambil Foto",
    insightTitle = "Wawasan",
    insightSubtitle = "Konsistensi, metrik & heatmap",
    allHabitsScope = "Semua Kebiasaan",
    rangeWeek = "Minggu",
    range30Days = "30 Hari",
    rangeAllTime = "Semua",
    consistencyTrendTitle = "TREN KONSISTENSI",
    progressMetricTitle = "METRIK PROGRES",
    progressMetricParsedSub = "Metrik keterangan terbaru",
    progressMetricPhotoFallbackSub = "Foto progres tercatat",
    tapCellBackfillHint = "Ketuk kotak tanggal lalu untuk ubah check-in",
    backfillConfirmedMsg = { d -> "Check-in diperbarui untuk $d" },
    bentoBestStreak = "STREAK TERBAIK",
    bentoCheckIns = "TOTAL CHECK-IN",
    bentoTasksDone = "TUGAS SELESAI",
    bentoProgressPhotos = "FOTO PROGRES",
    todoTitle = "Tugas",
    todoSubtitleCount = { count -> "$count aktif" },
    addTodo = "Tugas Baru",
    editTodo = "Ubah Tugas",
    todoNameLabel = "Judul Tugas",
    todoNotesLabel = "Detail (opsional)",
    todoDueDateLabel = "Jatuh Tempo",
    dateDayLabel = "Tgl",
    dateMonthLabel = "Bulan",
    dateYearLabel = "Tahun",
    todoPriorityLabel = "Prioritas",
    repeatScheduleLabel = "Jadwal Pengulangan",
    repeatActiveRangeLabel = "Rentang Aktif Pengulangan",
    repeatStartDateLabel = "Mulai",
    repeatEndDateLabel = "Selesai",
    repeatForeverOption = "Selamanya",
    repeatOnceSummary = "Sekali",
    reminderSectionLabel = "Pengingat & Alarm",
    reminderOff = "Mati",
    reminderNotification = "Notifikasi",
    reminderAlarm = "Alarm",
    reminderTimeLabel = "Jam Pengingat",
    reminderOffsetLabel = "Pengingat Awal",
    offsetAtTime = "Tepat waktu",
    offset10mBefore = "10m sebelum",
    offset30mBefore = "30m sebelum",
    offset1hBefore = "1j sebelum",
    exactAlarmFallbackHint = "Izin alarm tepat nonaktif; Tapak memakai jadwal sistem standar.",
    enableExactAlarmAction = "Izinkan Tepat",
    exactAlarmPermissionTitle = "Alarm Tugas Tepat Waktu",
    exactAlarmStatusGranted = "Alarm tepat waktu aktif",
    exactAlarmStatusInexact = "Mode standar — ketuk untuk izinkan alarm tepat",
    actionMarkSuccess = "Tandai Sukses",
    actionSnooze10m = "Tunda 10m",
    taskReminderNotificationBody = "Pengingat tugas terjadwal",
    filterAll = "Semua",
    filterActive = "Aktif",
    selectedCount = { c -> "$c dipilih" },
    copyMarkdown = "Salin Markdown",
    copyNumbered = "Salin Bernomor",
    duplicateToday = "Salin ke Hari Ini",
    duplicateToDate = "Salin ke Tanggal...",
    batchStatus = "Ubah Status",
    copiedToClipboard = "Disalin ke papan klip",
    duplicatedTasks = { c -> "$c tugas berhasil disalin" },
    noTodosTitle = "Belum ada tugas",
    noTodosSubtitle = "Buat tugas dengan tanggal, pengulangan mingguan, dan pengingat.",
    settingsTitle = "Setelan",
    languageSection = "Bahasa Aplikasi",
    languageSystem = "Ikuti Sistem",
    languageIndonesian = "Bahasa Indonesia",
    languageEnglish = "English",
    appearanceSection = "Tema & Tampilan",
    themeModeLabel = "Mode Tema",
    themeSystem = "Sistem",
    themeLight = "Terang",
    themeDark = "Gelap",
    amoledDarkLabel = "Hitam Pekat AMOLED",
    amoledDarkDesc = "Gunakan permukaan #000000 murni saat mode gelap",
    dynamicColorLabel = "Warna Dinamis Material You",
    dynamicColorDesc = "Ikuti palet wallpaper perangkat (Android 12+)",
    colorStudioTitle = "Studio Warna (Primer · Sekunder · Tersier)",
    primaryColorLabel = "Warna Primer",
    secondaryColorLabel = "Warna Sekunder",
    tertiaryColorLabel = "Warna Tersier",
    curatedPalettesLabel = "Preset Cepat M3",
    livePreviewLabel = "Pratinjau Langsung Material 3",
    cornerStyleLabel = "Bentuk Sudut",
    densityLabel = "Kepadatan Tata Letak",
    widgetSettingsSection = "Widget Layar Beranda",
    pinnedWidgetHabitLabel = "Fokus Widget Heatmap",
    allHabitsCombinedOption = "Semua Kebiasaan Gabungan",
    backupSection = "Backup & Ekspor Eksternal",
    lastBackupLabel = "Backup Terakhir",
    neverBackedUp = "Belum pernah backup",
    exportFullBackupZip = "Ekspor Backup Lengkap (.zip)",
    exportFullBackupDesc = "Database, foto progres privat, dan seluruh setelan tema/bahasa",
    exportDatabaseOnly = "Ekspor Database Saja (.db)",
    exportDatabaseOnlyDesc = "Simpan file database SQLite mentah ke luar aplikasi",
    restoreFromZip = "Pulihkan dari Backup (.zip)",
    restoreFromZipDesc = "Impor kebiasaan, foto, tugas, dan setelan tema dari penyimpanan luar",
    backupSuccessMsg = "Backup eksternal berhasil disimpan",
    restoreSuccessMsg = "Backup berhasil dipulihkan",
    operationFailedPrefix = "Gagal: ",
  )

fun resolveStrings(language: AppLanguage): AppStrings {
  return when (language) {
    AppLanguage.INDONESIAN -> IndonesianStrings
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.SYSTEM -> {
      val code = Locale.getDefault().language.lowercase()
      if (code == "in" || code == "id") IndonesianStrings else EnglishStrings
    }
  }
}

val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }
