package com.tapak.app.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapak.app.R
import com.tapak.app.alarm.TaskAlarmScheduler
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.data.preferences.AppLanguage
import com.tapak.app.data.preferences.CornerStyle
import com.tapak.app.data.preferences.ThemeMode
import com.tapak.app.data.preferences.UiDensity
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.LocalTapakSpacing
import com.tapak.app.ui.theme.M3ColorGenerator
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.viewmodel.BackupFeedbackEvent
import com.tapak.app.ui.viewmodel.SettingsViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val settings = state.settings
  val strings = LocalAppStrings.current
  val spacing = LocalTapakSpacing.current
  val snackbarHostState = remember { SnackbarHostState() }
  val fileDateSuffix = remember { LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) }

  LaunchedEffect(Unit) {
    viewModel.feedbackEvents.collect { event ->
      val msg =
        when (event) {
          BackupFeedbackEvent.BackupSaved -> strings.backupSuccessMsg
          BackupFeedbackEvent.RestoreCompleted -> strings.restoreSuccessMsg
          is BackupFeedbackEvent.Error -> "${strings.operationFailedPrefix}${event.detail}"
        }
      snackbarHostState.showSnackbar(msg)
    }
  }

  val zipExportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
      if (uri != null) viewModel.exportFullBackupZip(uri)
    }

  val dbExportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
      if (uri != null) viewModel.exportRawDatabase(uri)
    }

  val zipRestoreLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) viewModel.restoreFromZip(uri)
    }

  var showWidgetHabitDropdown by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = { Text(strings.settingsTitle, style = MaterialTheme.typography.headlineSmall) },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.testTag("settings_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
          ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding =
          PaddingValues(
            start = spacing.screenPadding,
            end = spacing.screenPadding,
            top = 8.dp,
            bottom = 48.dp,
          ),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing),
      ) {
        if (state.isBusy) {
          item(key = "busy") { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        // 1. Language Switcher
        item(key = "language_section") {
          SettingsSectionCard(title = strings.languageSection) {
            val langs =
              listOf(
                AppLanguage.SYSTEM to strings.languageSystem,
                AppLanguage.INDONESIAN to strings.languageIndonesian,
                AppLanguage.ENGLISH to strings.languageEnglish,
              )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              langs.forEachIndexed { idx, (lang, label) ->
                SegmentedButton(
                  selected = settings.language == lang,
                  onClick = { viewModel.setLanguage(lang) },
                  shape = SegmentedButtonDefaults.itemShape(idx, langs.size),
                  modifier = Modifier.testTag("lang_${lang.name.lowercase()}"),
                ) {
                  Text(label, maxLines = 1)
                }
              }
            }
          }
        }

        // 2. Theme Mode + Dynamic Color + Primary/Secondary/Tertiary Color Studio
        item(key = "appearance_section") {
          SettingsSectionCard(title = strings.appearanceSection) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
              Text(strings.themeModeLabel, style = MaterialTheme.typography.labelLarge)
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { idx, mode ->
                  SegmentedButton(
                    selected = settings.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                  ) {
                    Text(strings.themeModeLabel(mode))
                  }
                }
              }

              SettingsToggleRow(
                title = strings.amoledDarkLabel,
                subtitle = strings.amoledDarkDesc,
                checked = settings.amoledDark,
                onCheckedChange = viewModel::setAmoledDark,
              )

              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingsToggleRow(
                  title = strings.dynamicColorLabel,
                  subtitle = strings.dynamicColorDesc,
                  checked = settings.useDynamicColor,
                  onCheckedChange = viewModel::setUseDynamicColor,
                )
              }

              Text(strings.curatedPalettesLabel, style = MaterialTheme.typography.labelLarge)
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                M3ColorGenerator.CuratedPresets.forEach { preset ->
                  val active =
                    !settings.useDynamicColor &&
                      settings.customPrimaryHex.equals(preset.primaryHex, true) &&
                      settings.customSecondaryHex.equals(preset.secondaryHex, true) &&
                      settings.customTertiaryHex.equals(preset.tertiaryHex, true)
                  Surface(
                    onClick = {
                      viewModel.setCustomColors(
                        preset.primaryHex,
                        preset.secondaryHex,
                        preset.tertiaryHex,
                      )
                    },
                    shape = MaterialTheme.shapes.medium,
                    color =
                      if (active) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceContainerHigh,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        ColorDot(M3ColorGenerator.parseHexColor(preset.primaryHex))
                        ColorDot(M3ColorGenerator.parseHexColor(preset.secondaryHex))
                        ColorDot(M3ColorGenerator.parseHexColor(preset.tertiaryHex))
                      }
                      Text(
                        text = if (strings.isIndonesian) preset.labelId else preset.labelEn,
                        style = MaterialTheme.typography.labelMedium,
                      )
                    }
                  }
                }
              }

              Text(strings.colorStudioTitle, style = MaterialTheme.typography.titleSmall)

              ColorChannelEditor(
                label = strings.primaryColorLabel,
                hexValue = settings.customPrimaryHex,
                onHexChanged = { newPrimary ->
                  viewModel.setCustomColors(
                    newPrimary,
                    settings.customSecondaryHex,
                    settings.customTertiaryHex,
                  )
                },
              )

              ColorChannelEditor(
                label = strings.secondaryColorLabel,
                hexValue = settings.customSecondaryHex,
                onHexChanged = { newSecondary ->
                  viewModel.setCustomColors(
                    settings.customPrimaryHex,
                    newSecondary,
                    settings.customTertiaryHex,
                  )
                },
              )

              ColorChannelEditor(
                label = strings.tertiaryColorLabel,
                hexValue = settings.customTertiaryHex,
                onHexChanged = { newTertiary ->
                  viewModel.setCustomColors(
                    settings.customPrimaryHex,
                    settings.customSecondaryHex,
                    newTertiary,
                  )
                },
              )

              // Live M3 Preview of all 5 Task Status Badges
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(strings.livePreviewLabel, style = MaterialTheme.typography.labelMedium)
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    TodoStatus.entries.forEach { st ->
                      val pair = M3ColorGenerator.statusColors(st, MaterialTheme.colorScheme)
                      Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = pair.container,
                      ) {
                        Text(
                          text = strings.statusLabel(st),
                          color = pair.content,
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                      }
                    }
                  }
                }
              }

              Text(strings.cornerStyleLabel, style = MaterialTheme.typography.labelLarge)
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CornerStyle.entries.forEachIndexed { idx, style ->
                  SegmentedButton(
                    selected = settings.cornerStyle == style,
                    onClick = { viewModel.setCornerStyle(style) },
                    shape = SegmentedButtonDefaults.itemShape(idx, CornerStyle.entries.size),
                  ) {
                    Text(strings.cornerStyleLabel(style))
                  }
                }
              }

              Text(strings.densityLabel, style = MaterialTheme.typography.labelLarge)
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                UiDensity.entries.forEachIndexed { idx, density ->
                  SegmentedButton(
                    selected = settings.uiDensity == density,
                    onClick = { viewModel.setUiDensity(density) },
                    shape = SegmentedButtonDefaults.itemShape(idx, UiDensity.entries.size),
                  ) {
                    Text(strings.densityLabel(density))
                  }
                }
              }
            }
          }
        }

        // 3. Alarms & Home Screen Widgets
        item(key = "widget_and_alarms_section") {
          SettingsSectionCard(title = strings.widgetSettingsSection) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              val selectedHabitName =
                state.activeHabits.firstOrNull { it.id == settings.pinnedWidgetHabitId }?.title
                  ?: strings.allHabitsCombinedOption

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Rounded.Widgets, contentDescription = null)
                  Text(strings.pinnedWidgetHabitLabel, style = MaterialTheme.typography.bodyMedium)
                }
                Box {
                  FilledTonalButton(onClick = { showWidgetHabitDropdown = true }) {
                    Text(selectedHabitName, maxLines = 1)
                  }
                  DropdownMenu(
                    expanded = showWidgetHabitDropdown,
                    onDismissRequest = { showWidgetHabitDropdown = false },
                  ) {
                    DropdownMenuItem(
                      text = { Text(strings.allHabitsCombinedOption) },
                      onClick = {
                        viewModel.setPinnedWidgetHabitId(-1L)
                        showWidgetHabitDropdown = false
                      },
                    )
                    state.activeHabits.forEach { habit ->
                      DropdownMenuItem(
                        text = { Text(habit.title) },
                        onClick = {
                          viewModel.setPinnedWidgetHabitId(habit.id)
                          showWidgetHabitDropdown = false
                        },
                      )
                    }
                  }
                }
              }

              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val exactGranted = TaskAlarmScheduler.canScheduleExactAlarms(context)
                Surface(
                  onClick = {
                    if (!exactGranted) TaskAlarmScheduler.openExactAlarmSettings(context)
                  },
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      Icons.Rounded.Alarm,
                      contentDescription = null,
                      tint =
                        if (exactGranted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.tertiary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(strings.exactAlarmPermissionTitle, style = MaterialTheme.typography.titleSmall)
                      Text(
                        text =
                          if (exactGranted) strings.exactAlarmStatusGranted
                          else strings.exactAlarmStatusInexact,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // 4. External Backup, Database Export & Restore Vault
        item(key = "backup_section") {
          SettingsSectionCard(title = strings.backupSection) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              val lastBackupText =
                if (settings.lastBackupEpochMillis > 0L) {
                  Instant.ofEpochMilli(settings.lastBackupEpochMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy • HH:mm"))
                } else {
                  strings.neverBackedUp
                }

              Text(
                text = "${strings.lastBackupLabel}: $lastBackupText",
                style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Button(
                onClick = {
                  zipExportLauncher.launch("tapak_backup_$fileDateSuffix.zip")
                },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().testTag("export_full_zip_button"),
              ) {
                Icon(Icons.Rounded.Backup, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.exportFullBackupZip)
              }
              Text(
                text = strings.exportFullBackupDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              FilledTonalButton(
                onClick = {
                  dbExportLauncher.launch("tapak_$fileDateSuffix.db")
                },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().testTag("export_db_button"),
              ) {
                Icon(Icons.Rounded.Storage, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.exportDatabaseOnly)
              }
              Text(
                text = strings.exportDatabaseOnlyDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              OutlinedButton(
                onClick = {
                  zipRestoreLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().testTag("restore_zip_button"),
              ) {
                Icon(Icons.Rounded.Restore, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.restoreFromZip)
              }
              Text(
                text = strings.restoreFromZipDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // 5. Tapak Brand Emblem Card
        item(key = "tapak_brand_footer") {
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(spacing.cardPadding),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.tapak_brand_emblem),
                contentDescription = strings.appBrandTitle,
                modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "${strings.appBrandTitle} v1.0.0",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text =
                    if (strings.isIndonesian) {
                      "Pelacak Kebiasaan, Progres Visual & Tugas Offline-First"
                    } else {
                      "Offline-First Habit, Visual Progress & Task Tracker"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  val spacing = LocalTapakSpacing.current
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(spacing.cardPadding),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium)
      content()
    }
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun ColorDot(color: Color) {
  Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(color))
}

@Composable
private fun ColorChannelEditor(
  label: String,
  hexValue: String,
  onHexChanged: (String) -> Unit,
) {
  val parsed = M3ColorGenerator.parseHexColor(hexValue)
  val initialHsl = remember(hexValue) {
    FloatArray(3).also { ColorUtils.colorToHSL(parsed.toArgb(), it) }
  }
  var hue by remember(hexValue) { mutableFloatStateOf(initialHsl[0]) }
  var sat by remember(hexValue) { mutableFloatStateOf(initialHsl[1]) }
  var hexDraft by remember(hexValue) { mutableStateOf(hexValue) }
  var expanded by remember { mutableStateOf(false) }

  val quickSwatches =
    listOf("#0B57D0", "#146C43", "#9A4523", "#4753A7", "#006B5E", "#8E3A59", "#B36B00", "#1F2937")

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(28.dp)
                .clip(CircleShape)
                .background(parsed)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
          )
          Text(label, style = MaterialTheme.typography.titleSmall)
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            hexValue,
            style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Icon(
            Icons.Rounded.Palette,
            contentDescription = label,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (expanded) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quickSwatches.forEach { swatch ->
            val swatchColor = M3ColorGenerator.parseHexColor(swatch)
            val isSame = swatch.equals(hexValue, ignoreCase = true)
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(swatchColor)
                  .clickable { onHexChanged(swatch) },
              contentAlignment = Alignment.Center,
            ) {
              if (isSame) {
                Icon(
                  Icons.Rounded.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        Column {
          Text("Hue (${hue.toInt()}°)", style = MaterialTheme.typography.labelSmall)
          Slider(
            value = hue,
            onValueChange = { newHue ->
              hue = newHue
              val col = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceIn(0.15f, 0.95f), 0.44f)))
              val hex = M3ColorGenerator.toHexString(col)
              hexDraft = hex
              onHexChanged(hex)
            },
            valueRange = 0f..360f,
          )
        }

        Column {
          Text("Chroma (${(sat * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
          Slider(
            value = sat,
            onValueChange = { newSat ->
              sat = newSat
              val col = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat, 0.44f)))
              val hex = M3ColorGenerator.toHexString(col)
              hexDraft = hex
              onHexChanged(hex)
            },
            valueRange = 0.05f..0.95f,
          )
        }

        OutlinedTextField(
          value = hexDraft,
          onValueChange = { raw ->
            hexDraft = raw
            val cleaned = raw.trim().removePrefix("#")
            if (cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
              onHexChanged("#${cleaned.uppercase()}")
            }
          },
          label = { Text("Hex (#RRGGBB)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}
