package com.tapak.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoPriority
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.domain.todo.RecurrenceEngine
import com.tapak.app.domain.todo.RecurrenceRangeEngine
import com.tapak.app.ui.i18n.AppStrings
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.LocalTapakSpacing
import com.tapak.app.ui.theme.M3ColorGenerator
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.viewmodel.TodoFilterMode
import com.tapak.app.ui.viewmodel.TodosViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodosScreen(
  viewModel: TodosViewModel,
  bottomContentPadding: Dp,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current
  val spacing = LocalTapakSpacing.current
  val clipboard = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var showTodoForm by remember { mutableStateOf(false) }
  var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }
  var showDuplicateDatePicker by remember { mutableStateOf(false) }
  var showBatchStatusMenu by remember { mutableStateOf(false) }
  var showFilterDatePicker by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Multi-select Contextual Bar when items selected
      if (uiState.isSelectionMode) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = spacing.screenPadding, vertical = 6.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::clearSelection) {
                  Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                }
                Text(
                  text = strings.selectedCount(uiState.selectedIds.size),
                  style = MaterialTheme.typography.titleMedium,
                )
              }
              Row {
                IconButton(onClick = viewModel::selectAllVisible) {
                  Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
                }
                IconButton(
                  onClick = {
                    val md = viewModel.buildMarkdownClipboardText(strings)
                    clipboard.setText(AnnotatedString(md))
                    scope.launch { snackbarHostState.showSnackbar(strings.copiedToClipboard) }
                  },
                  modifier = Modifier.testTag("copy_markdown_button"),
                ) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyMarkdown)
                }
                IconButton(
                  onClick = {
                    val numbered = viewModel.buildNumberedClipboardText(strings)
                    clipboard.setText(AnnotatedString(numbered))
                    scope.launch { snackbarHostState.showSnackbar(strings.copiedToClipboard) }
                  }
                ) {
                  Icon(Icons.Rounded.FormatListNumbered, contentDescription = strings.copyNumbered)
                }
                IconButton(
                  onClick = viewModel::deleteSelected,
                  modifier = Modifier.testTag("delete_selected_todos_button"),
                ) {
                  Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                }
              }
            }

            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              val selCount = uiState.selectedIds.size
              TextButton(
                onClick = {
                  viewModel.duplicateSelectedToDate(LocalDate.now())
                  scope.launch { snackbarHostState.showSnackbar(strings.duplicatedTasks(selCount)) }
                },
                modifier = Modifier.testTag("duplicate_today_button"),
              ) {
                Text(strings.duplicateToday)
              }
              TextButton(onClick = { showDuplicateDatePicker = true }) {
                Text(strings.duplicateToDate)
              }
              Box {
                TextButton(onClick = { showBatchStatusMenu = true }) {
                  Text(strings.batchStatus)
                }
                DropdownMenu(
                  expanded = showBatchStatusMenu,
                  onDismissRequest = { showBatchStatusMenu = false },
                ) {
                  TodoStatus.entries.forEach { st ->
                    DropdownMenuItem(
                      text = { Text(strings.statusLabel(st)) },
                      leadingIcon = {
                        Icon(statusIconFor(st), contentDescription = null, modifier = Modifier.size(18.dp))
                      },
                      onClick = {
                        viewModel.batchUpdateStatus(st)
                        showBatchStatusMenu = false
                      },
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Filter Chips Bar (Active, All, + 5 Status Chips)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = uiState.filterMode == TodoFilterMode.ACTIVE,
          onClick = viewModel::setFilterActive,
          label = { Text(strings.filterActive) },
        )
        FilterChip(
          selected = uiState.filterMode == TodoFilterMode.ALL,
          onClick = viewModel::setFilterAll,
          label = { Text("${strings.filterAll} (${uiState.allTodos.size})") },
        )
        FilterChip(
          selected = uiState.selectedDateFilter != null,
          onClick = {
            if (uiState.selectedDateFilter != null) viewModel.setDateFilter(null)
            else showFilterDatePicker = true
          },
          leadingIcon = {
            Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = {
            Text(
              uiState.selectedDateFilter?.format(DateTimeFormatter.ofPattern("dd MMM"))
                ?: strings.todoDueDateLabel
            )
          },
        )
        TodoStatus.entries.forEach { st ->
          val count = uiState.statusCounts[st] ?: 0
          FilterChip(
            selected = uiState.filterMode == TodoFilterMode.BY_STATUS && uiState.filterStatus == st,
            onClick = { viewModel.setFilterStatus(st) },
            label = { Text("${strings.statusLabel(st)} ($count)") },
          )
        }
      }

      if (uiState.visibleTodos.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().padding(spacing.screenPadding),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(strings.noTodosTitle, style = MaterialTheme.typography.titleLarge)
              Text(
                text = strings.noTodosSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding =
            PaddingValues(
              start = spacing.screenPadding,
              end = spacing.screenPadding,
              top = 6.dp,
              bottom = bottomContentPadding + 88.dp,
            ),
          verticalArrangement = Arrangement.spacedBy(spacing.itemSpacing),
        ) {
          items(uiState.visibleTodos, key = { it.id }) { todo ->
            val isSelected = todo.id in uiState.selectedIds
            TodoCard(
              todo = todo,
              isSelected = isSelected,
              onClick = {
                if (uiState.isSelectionMode) {
                  viewModel.toggleSelection(todo.id)
                } else {
                  editingTodo = todo
                  showTodoForm = true
                }
              },
              onLongClick = { viewModel.toggleSelection(todo.id) },
              onChangeStatus = { newStatus -> viewModel.updateStatus(todo, newStatus) },
            )
          }
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomContentPadding + 80.dp),
    )

    FloatingActionButton(
      onClick = {
        editingTodo = null
        showTodoForm = true
      },
      containerColor = MaterialTheme.colorScheme.primaryContainer,
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(end = spacing.screenPadding, bottom = bottomContentPadding + 16.dp)
          .testTag("add_todo_fab"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = strings.addTodo)
    }
  }

  if (showTodoForm) {
    TodoFormSheet(
      existingTodo = editingTodo,
      onDismiss = { showTodoForm = false },
      onSave = {
          title,
          desc,
          dueDate,
          priority,
          repeatWeekdaysMask,
          repeatStartEpochDay,
          repeatEndEpochDay,
          reminderType,
          reminderHour,
          reminderMinute,
          reminderOffsetMinutes ->
        viewModel.upsertTodo(
          existing = editingTodo,
          title = title,
          description = desc,
          dueDate = dueDate,
          priority = priority,
          repeatWeekdaysMask = repeatWeekdaysMask,
          repeatStartEpochDay = repeatStartEpochDay,
          repeatEndEpochDay = repeatEndEpochDay,
          reminderType = reminderType,
          reminderHour = reminderHour,
          reminderMinute = reminderMinute,
          reminderOffsetMinutes = reminderOffsetMinutes,
        )
      },
    )
  }

  if (showDuplicateDatePicker) {
    val pickerState = rememberDatePickerState()
    val selCount = uiState.selectedIds.size
    DatePickerDialog(
      onDismissRequest = { showDuplicateDatePicker = false },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              viewModel.duplicateSelectedToDate(picked)
              scope.launch { snackbarHostState.showSnackbar(strings.duplicatedTasks(selCount)) }
            }
            showDuplicateDatePicker = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDuplicateDatePicker = false }) { Text(strings.cancel) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (showFilterDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showFilterDatePicker = false },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              viewModel.setDateFilter(picked)
            }
            showFilterDatePicker = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showFilterDatePicker = false }) { Text(strings.cancel) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodoCard(
  todo: TodoEntity,
  isSelected: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onChangeStatus: (TodoStatus) -> Unit,
) {
  val strings = LocalAppStrings.current
  val haptics = LocalHapticFeedback.current
  val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM") }

  val statusColors = M3ColorGenerator.statusColors(todo.status, MaterialTheme.colorScheme)
  val isDone = todo.status == TodoStatus.SUCCESS
  val isOverdue =
    todo.dueDateEpochDay < LocalDate.now().toEpochDay() &&
      (todo.status == TodoStatus.TO_DO || todo.status == TodoStatus.ON_GOING)

  val priorityColor =
    when (todo.priority) {
      TodoPriority.HIGH -> MaterialTheme.colorScheme.error
      TodoPriority.MEDIUM -> MaterialTheme.colorScheme.primary
      TodoPriority.LOW -> MaterialTheme.colorScheme.tertiary
    }

  var showStatusMenu by remember { mutableStateOf(false) }

  Surface(
    shape = MaterialTheme.shapes.large,
    color =
      if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
      else MaterialTheme.colorScheme.surfaceContainerLow,
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .combinedClickable(
          onClick = onClick,
          onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick()
          },
        )
        .testTag("todo_card_${todo.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Full-height 6.dp left priority bar
      Box(
        modifier = Modifier.width(6.dp).fillMaxHeight().background(priorityColor)
      )

      Column(
        modifier = Modifier.weight(1f).padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = todo.title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
          color =
            if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        if (todo.description.isNotBlank()) {
          Text(
            text = todo.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // Compact metadata row: Date · Alarm Time · Priority · Repeat
        val repeatSummary = buildRepeatSummary(todo, strings)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              Icons.Rounded.Event,
              contentDescription = null,
              modifier = Modifier.size(13.dp),
              tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = LocalDate.ofEpochDay(todo.dueDateEpochDay).format(dateFmt),
              style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
              color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (todo.reminderType != ReminderType.OFF) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector =
                  if (todo.reminderType == ReminderType.ALARM) Icons.Rounded.Alarm
                  else Icons.Rounded.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = String.format("%02d:%02d", todo.reminderHour, todo.reminderMinute),
                style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          Text(
            text = strings.priorityLabel(todo.priority),
            style = MaterialTheme.typography.labelSmall,
            color = priorityColor,
          )

          if (repeatSummary != null) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                Icons.Rounded.Repeat,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.secondary,
              )
              Text(
                text = repeatSummary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Right-edge interactive 5-state Status Dropdown Pill
      Box(modifier = Modifier.padding(end = 12.dp)) {
        Surface(
          onClick = { showStatusMenu = true },
          shape = MaterialTheme.shapes.small,
          color = statusColors.container,
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("todo_status_dropdown_${todo.id}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = statusIconFor(todo.status),
              contentDescription = strings.statusLabel(todo.status),
              tint = statusColors.content,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = strings.statusLabel(todo.status),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = statusColors.content,
              maxLines = 1,
            )
            Icon(
              imageVector = Icons.Rounded.ArrowDropDown,
              contentDescription = null,
              tint = statusColors.content,
              modifier = Modifier.size(16.dp),
            )
          }
        }

        DropdownMenu(
          expanded = showStatusMenu,
          onDismissRequest = { showStatusMenu = false },
        ) {
          TodoStatus.entries.forEach { st ->
            DropdownMenuItem(
              text = { Text(strings.statusLabel(st)) },
              leadingIcon = {
                Icon(statusIconFor(st), contentDescription = null, modifier = Modifier.size(18.dp))
              },
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChangeStatus(st)
                showStatusMenu = false
              },
              modifier = Modifier.testTag("todo_status_option_${st.name.lowercase()}"),
            )
          }
        }
      }
    }
  }
}

private fun statusIconFor(status: TodoStatus) =
  when (status) {
    TodoStatus.TO_DO -> Icons.Rounded.RadioButtonUnchecked
    TodoStatus.ON_GOING -> Icons.Rounded.PlayCircle
    TodoStatus.SUCCESS -> Icons.Rounded.CheckCircle
    TodoStatus.FAILED -> Icons.Rounded.Cancel
    TodoStatus.SKIPPED -> Icons.Rounded.SkipNext
  }

private fun buildRepeatSummary(todo: TodoEntity, strings: AppStrings): String? {
  if (todo.repeatWeekdaysMask != 0) {
    val days = RecurrenceRangeEngine.maskToDaySet(todo.repeatWeekdaysMask)
    return if (days.size == 7) {
      if (strings.isIndonesian) "Setiap Hari" else "Daily"
    } else {
      RecurrenceRangeEngine.orderedSundayToSaturday
        .filter { it in days }
        .joinToString(", ") { strings.weekdayThreeLetter(it) }
    }
  }
  return if (!todo.recurrenceRule.isNullOrBlank()) {
    RecurrenceEngine.parseRRule(todo.recurrenceRule).javaClass.simpleName
  } else {
    null
  }
}
