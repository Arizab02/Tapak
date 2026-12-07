package com.tapak.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tapak.app.alarm.TaskAlarmScheduler
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoPriority
import com.tapak.app.domain.todo.RecurrenceRangeEngine
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.theme.tapakBottomSheetShape
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.Year
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoFormSheet(
  existingTodo: TodoEntity?,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    description: String,
    dueDate: LocalDate,
    priority: TodoPriority,
    repeatWeekdaysMask: Int,
    repeatStartEpochDay: Long?,
    repeatEndEpochDay: Long?,
    reminderType: ReminderType,
    reminderHour: Int,
    reminderMinute: Int,
    reminderOffsetMinutes: Int,
  ) -> Unit,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val haptics = LocalHapticFeedback.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val locale = if (strings.isIndonesian) Locale("in", "ID") else Locale.ENGLISH
  val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

  var title by remember(existingTodo) { mutableStateOf(existingTodo?.title ?: "") }
  var description by remember(existingTodo) { mutableStateOf(existingTodo?.description ?: "") }
  var dueDate by remember(existingTodo) {
    mutableStateOf(
      existingTodo?.let { LocalDate.ofEpochDay(it.dueDateEpochDay) } ?: LocalDate.now()
    )
  }
  var priority by remember(existingTodo) {
    mutableStateOf(existingTodo?.priority ?: TodoPriority.MEDIUM)
  }

  var repeatMask by remember(existingTodo) {
    mutableIntStateOf(existingTodo?.repeatWeekdaysMask ?: 0)
  }
  var repeatStartDate by remember(existingTodo) {
    mutableStateOf(
      existingTodo?.repeatStartEpochDay?.let { LocalDate.ofEpochDay(it) } ?: dueDate
    )
  }
  var repeatEndDate by remember(existingTodo) {
    mutableStateOf(existingTodo?.repeatEndEpochDay?.let { LocalDate.ofEpochDay(it) })
  }

  var reminderType by remember(existingTodo) {
    mutableStateOf(existingTodo?.reminderType ?: ReminderType.OFF)
  }
  var reminderHour by remember(existingTodo) {
    mutableIntStateOf(existingTodo?.reminderHour ?: 9)
  }
  var reminderMinute by remember(existingTodo) {
    mutableIntStateOf(existingTodo?.reminderMinute ?: 0)
  }
  var reminderOffset by remember(existingTodo) {
    mutableIntStateOf(existingTodo?.reminderOffsetMinutes ?: 0)
  }

  var showDueCalendarDialog by remember { mutableStateOf(false) }
  var showStartRangePicker by remember { mutableStateOf(false) }
  var showEndRangePicker by remember { mutableStateOf(false) }
  var showTimePickerDialog by remember { mutableStateOf(false) }

  var hasNotificationPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }

  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = tapakBottomSheetShape(),
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = if (existingTodo == null) strings.addTodo else strings.editTodo,
        style = MaterialTheme.typography.headlineSmall,
      )

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(strings.todoNameLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("todo_title_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(strings.todoNotesLabel) },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )

      // 3-Dropdown Synchronized Due Date Selector (Day, Month, Year) + Calendar Icon
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.todoDueDateLabel, style = MaterialTheme.typography.labelLarge)
        ThreeDropdownDateRow(
          selectedDate = dueDate,
          locale = locale,
          onDateChanged = { newDate -> dueDate = newDate },
          onOpenCalendar = { showDueCalendarDialog = true },
        )
      }

      // Priority
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(strings.todoPriorityLabel, style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          TodoPriority.entries.forEachIndexed { idx, prio ->
            SegmentedButton(
              selected = priority == prio,
              onClick = { priority = prio },
              shape = SegmentedButtonDefaults.itemShape(idx, TodoPriority.entries.size),
            ) {
              Text(strings.priorityLabel(prio))
            }
          }
        }
      }

      // Google Clock-style 7 Rounded-Square Weekday Toggles + Active Date Range
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(strings.repeatScheduleLabel, style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          RecurrenceRangeEngine.orderedSundayToSaturday.forEach { dow ->
            val selected = RecurrenceRangeEngine.isDaySelected(repeatMask, dow)
            Box(
              modifier =
                Modifier.weight(1f)
                  .height(44.dp)
                  .clip(MaterialTheme.shapes.small)
                  .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                  )
                  .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    repeatMask = RecurrenceRangeEngine.toggleDayBit(repeatMask, dow)
                  }
                  .testTag("repeat_day_${dow.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = strings.weekdayShortSundayFirst(dow),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color =
                  if (selected) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        AnimatedVisibility(visible = repeatMask != 0) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(strings.repeatActiveRangeLabel, style = MaterialTheme.typography.labelMedium)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                FilledTonalButton(
                  onClick = { showStartRangePicker = true },
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    "${strings.repeatStartDateLabel}: ${repeatStartDate.format(DateTimeFormatter.ofPattern("dd MMM"))}",
                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    maxLines = 1,
                  )
                }
                FilledTonalButton(
                  onClick = { showEndRangePicker = true },
                  modifier = Modifier.weight(1f),
                ) {
                  val endLabel =
                    repeatEndDate?.format(DateTimeFormatter.ofPattern("dd MMM"))
                      ?: strings.repeatForeverOption
                  Text(
                    "${strings.repeatEndDateLabel}: $endLabel",
                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    maxLines = 1,
                  )
                }
              }
              if (repeatEndDate != null) {
                TextButton(
                  onClick = { repeatEndDate = null },
                  modifier = Modifier.align(Alignment.End),
                ) {
                  Text(strings.repeatForeverOption)
                }
              }
            }
          }
        }
      }

      // Reminder & Alert Section
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(strings.reminderSectionLabel, style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ReminderType.entries.forEachIndexed { idx, type ->
            SegmentedButton(
              selected = reminderType == type,
              onClick = {
                reminderType = type
                if (
                  type != ReminderType.OFF &&
                    !hasNotificationPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                  notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              },
              shape = SegmentedButtonDefaults.itemShape(idx, ReminderType.entries.size),
              modifier = Modifier.testTag("reminder_type_${type.name.lowercase()}"),
            ) {
              Text(strings.reminderTypeLabel(type), maxLines = 1)
            }
          }
        }

        AnimatedVisibility(visible = reminderType != ReminderType.OFF) {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(strings.reminderTimeLabel, style = MaterialTheme.typography.labelMedium)
                FilledTonalButton(
                  onClick = { showTimePickerDialog = true },
                  modifier = Modifier.testTag("reminder_time_button"),
                ) {
                  Icon(
                    imageVector =
                      if (reminderType == ReminderType.ALARM) Icons.Rounded.Alarm
                      else Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    String.format("%02d:%02d", reminderHour, reminderMinute),
                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
                  )
                }
              }

              Text(strings.reminderOffsetLabel, style = MaterialTheme.typography.labelMedium)
              val offsets =
                listOf(
                  0 to strings.offsetAtTime,
                  10 to strings.offset10mBefore,
                  30 to strings.offset30mBefore,
                  60 to strings.offset1hBefore,
                )
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                offsets.forEach { (mins, label) ->
                  FilterChip(
                    selected = reminderOffset == mins,
                    onClick = { reminderOffset = mins },
                    label = { Text(label) },
                  )
                }
              }

              if (!TaskAlarmScheduler.canScheduleExactAlarms(context)) {
                Surface(
                  shape = MaterialTheme.shapes.small,
                  color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = strings.exactAlarmFallbackHint,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onTertiaryContainer,
                      modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { TaskAlarmScheduler.openExactAlarmSettings(context) }) {
                      Text(strings.enableExactAlarmAction)
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
      ) {
        TextButton(onClick = onDismiss) { Text(strings.cancel) }
        Button(
          onClick = {
            onSave(
              title,
              description,
              dueDate,
              priority,
              repeatMask,
              if (repeatMask != 0) repeatStartDate.toEpochDay() else null,
              if (repeatMask != 0) repeatEndDate?.toEpochDay() else null,
              reminderType,
              reminderHour,
              reminderMinute,
              reminderOffset,
            )
            onDismiss()
          },
          enabled = title.trim().isNotEmpty(),
          modifier = Modifier.testTag("save_todo_button"),
        ) {
          Text(strings.save)
        }
      }
    }
  }

  if (showDueCalendarDialog) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis = dueDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { showDueCalendarDialog = false },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              dueDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
            }
            showDueCalendarDialog = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDueCalendarDialog = false }) { Text(strings.cancel) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (showStartRangePicker) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          repeatStartDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { showStartRangePicker = false },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              repeatStartDate = picked
              if (repeatEndDate != null && repeatEndDate!!.isBefore(picked)) {
                repeatEndDate = picked
              }
            }
            showStartRangePicker = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showStartRangePicker = false }) { Text(strings.cancel) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (showEndRangePicker) {
    val initialEnd = repeatEndDate ?: repeatStartDate.plusMonths(1)
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          initialEnd.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { showEndRangePicker = false },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              repeatEndDate = if (picked.isBefore(repeatStartDate)) repeatStartDate else picked
            }
            showEndRangePicker = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showEndRangePicker = false }) { Text(strings.cancel) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (showTimePickerDialog) {
    val timePickerState =
      rememberTimePickerState(
        initialHour = reminderHour,
        initialMinute = reminderMinute,
        is24Hour = true,
      )
    AlertDialog(
      onDismissRequest = { showTimePickerDialog = false },
      shape = MaterialTheme.shapes.extraLarge,
      title = { Text(strings.reminderTimeLabel) },
      text = { TimePicker(state = timePickerState) },
      confirmButton = {
        Button(
          onClick = {
            reminderHour = timePickerState.hour
            reminderMinute = timePickerState.minute
            showTimePickerDialog = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePickerDialog = false }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
private fun ThreeDropdownDateRow(
  selectedDate: LocalDate,
  locale: Locale,
  onDateChanged: (LocalDate) -> Unit,
  onOpenCalendar: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var showDayMenu by remember { mutableStateOf(false) }
  var showMonthMenu by remember { mutableStateOf(false) }
  var showYearMenu by remember { mutableStateOf(false) }

  val maxDays = selectedDate.month.length(Year.isLeap(selectedDate.year.toLong()))
  val currentYear = LocalDate.now().year
  val years = (currentYear - 1..currentYear + 10).toList()

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Day Dropdown
    Box(modifier = Modifier.weight(0.9f)) {
      FilledTonalButton(
        onClick = { showDayMenu = true },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("date_day_dropdown"),
      ) {
        Text(
          text = selectedDate.dayOfMonth.toString().padStart(2, '0'),
          style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
          maxLines = 1,
        )
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = strings.dateDayLabel)
      }
      DropdownMenu(expanded = showDayMenu, onDismissRequest = { showDayMenu = false }) {
        (1..maxDays).forEach { d ->
          DropdownMenuItem(
            text = { Text(d.toString().padStart(2, '0')) },
            onClick = {
              onDateChanged(selectedDate.withDayOfMonth(d))
              showDayMenu = false
            },
          )
        }
      }
    }

    // Month Dropdown
    Box(modifier = Modifier.weight(1.3f)) {
      FilledTonalButton(
        onClick = { showMonthMenu = true },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("date_month_dropdown"),
      ) {
        Text(
          text = selectedDate.month.getDisplayName(TextStyle.SHORT, locale),
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
        )
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = strings.dateMonthLabel)
      }
      DropdownMenu(expanded = showMonthMenu, onDismissRequest = { showMonthMenu = false }) {
        Month.entries.forEach { m ->
          DropdownMenuItem(
            text = { Text(m.getDisplayName(TextStyle.FULL, locale)) },
            onClick = {
              val clampedDay =
                selectedDate.dayOfMonth.coerceAtMost(m.length(Year.isLeap(selectedDate.year.toLong())))
              onDateChanged(LocalDate.of(selectedDate.year, m, clampedDay))
              showMonthMenu = false
            },
          )
        }
      }
    }

    // Year Dropdown
    Box(modifier = Modifier.weight(1.1f)) {
      FilledTonalButton(
        onClick = { showYearMenu = true },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("date_year_dropdown"),
      ) {
        Text(
          text = selectedDate.year.toString(),
          style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
          maxLines = 1,
        )
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = strings.dateYearLabel)
      }
      DropdownMenu(expanded = showYearMenu, onDismissRequest = { showYearMenu = false }) {
        years.forEach { y ->
          DropdownMenuItem(
            text = { Text(y.toString()) },
            onClick = {
              val clampedDay =
                selectedDate.dayOfMonth.coerceAtMost(selectedDate.month.length(Year.isLeap(y.toLong())))
              onDateChanged(LocalDate.of(y, selectedDate.month, clampedDay))
              showYearMenu = false
            },
          )
        }
      }
    }

    IconButton(
      onClick = onOpenCalendar,
      modifier =
        Modifier.size(48.dp)
          .clip(MaterialTheme.shapes.small)
          .background(MaterialTheme.colorScheme.secondaryContainer)
          .testTag("date_calendar_icon_button"),
    ) {
      Icon(
        Icons.Rounded.Event,
        contentDescription = strings.todoDueDateLabel,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    }
  }
}
