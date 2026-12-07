package com.tapak.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapak.app.TapakContainer
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoPriority
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.ui.i18n.AppStrings
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TodoFilterMode {
  ALL,
  ACTIVE,
  BY_STATUS,
}

data class TodosUiState(
  val allTodos: List<TodoEntity> = emptyList(),
  val visibleTodos: List<TodoEntity> = emptyList(),
  val filterMode: TodoFilterMode = TodoFilterMode.ACTIVE,
  val filterStatus: TodoStatus? = null,
  val selectedDateFilter: LocalDate? = null,
  val selectedIds: Set<Long> = emptySet(),
  val statusCounts: Map<TodoStatus, Int> = emptyMap(),
) {
  val isSelectionMode: Boolean
    get() = selectedIds.isNotEmpty()
  val activeCount: Int
    get() = allTodos.count { it.status == TodoStatus.TO_DO || it.status == TodoStatus.ON_GOING }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodosViewModel(private val container: TapakContainer) : ViewModel() {

  private val filterMode = MutableStateFlow(TodoFilterMode.ACTIVE)
  private val filterStatus = MutableStateFlow<TodoStatus?>(null)
  private val selectedDate = MutableStateFlow<LocalDate?>(null)
  private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())

  val uiState: StateFlow<TodosUiState> =
    container.databaseEpoch
      .flatMapLatest {
        combine(
          container.todoRepository.observeAllTodos(),
          filterMode,
          filterStatus,
          selectedDate,
          selectedIds,
        ) { todos, mode, status, date, selIds ->
          val dateFiltered =
            if (date != null) todos.filter { it.dueDateEpochDay == date.toEpochDay() } else todos

          val visible =
            when (mode) {
              TodoFilterMode.ALL -> dateFiltered
              TodoFilterMode.ACTIVE ->
                dateFiltered.filter {
                  it.status == TodoStatus.TO_DO || it.status == TodoStatus.ON_GOING
                }
              TodoFilterMode.BY_STATUS ->
                if (status != null) dateFiltered.filter { it.status == status } else dateFiltered
            }

          val counts = TodoStatus.entries.associateWith { st -> todos.count { it.status == st } }
          val validSelected = selIds.intersect(todos.map { it.id }.toSet())

          TodosUiState(
            allTodos = todos,
            visibleTodos = visible,
            filterMode = mode,
            filterStatus = status,
            selectedDateFilter = date,
            selectedIds = validSelected,
            statusCounts = counts,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodosUiState(),
      )

  fun setFilterAll() {
    filterMode.value = TodoFilterMode.ALL
    filterStatus.value = null
  }

  fun setFilterActive() {
    filterMode.value = TodoFilterMode.ACTIVE
    filterStatus.value = null
  }

  fun setFilterStatus(status: TodoStatus) {
    filterMode.value = TodoFilterMode.BY_STATUS
    filterStatus.value = status
  }

  fun setDateFilter(date: LocalDate?) {
    selectedDate.value = date
  }

  fun toggleSelection(id: Long) {
    val next = selectedIds.value.toMutableSet()
    if (id in next) next.remove(id) else next.add(id)
    selectedIds.value = next
  }

  fun selectAllVisible() {
    selectedIds.value = uiState.value.visibleTodos.map { it.id }.toSet()
  }

  fun clearSelection() {
    selectedIds.value = emptySet()
  }

  fun upsertTodo(
    existing: TodoEntity?,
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
  ) {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      val resolvedStatus = existing?.status ?: TodoStatus.TO_DO
      val entity =
        existing?.copy(
          title = trimmed,
          description = description.trim(),
          dueDateEpochDay = dueDate.toEpochDay(),
          status = resolvedStatus,
          isCompleted = resolvedStatus == TodoStatus.SUCCESS,
          priority = priority,
          recurrenceRule = null,
          repeatWeekdaysMask = repeatWeekdaysMask,
          repeatStartEpochDay = if (repeatWeekdaysMask != 0) repeatStartEpochDay else null,
          repeatEndEpochDay = if (repeatWeekdaysMask != 0) repeatEndEpochDay else null,
          reminderType = reminderType,
          reminderHour = reminderHour,
          reminderMinute = reminderMinute,
          reminderOffsetMinutes = reminderOffsetMinutes,
        )
          ?: TodoEntity(
            title = trimmed,
            description = description.trim(),
            dueDateEpochDay = dueDate.toEpochDay(),
            status = TodoStatus.TO_DO,
            isCompleted = false,
            priority = priority,
            recurrenceRule = null,
            repeatWeekdaysMask = repeatWeekdaysMask,
            repeatStartEpochDay = if (repeatWeekdaysMask != 0) repeatStartEpochDay else null,
            repeatEndEpochDay = if (repeatWeekdaysMask != 0) repeatEndEpochDay else null,
            reminderType = reminderType,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            reminderOffsetMinutes = reminderOffsetMinutes,
          )
      container.todoRepository.upsertTodo(entity)
    }
  }

  fun updateStatus(todo: TodoEntity, status: TodoStatus) {
    viewModelScope.launch { container.todoRepository.updateStatus(todo, status) }
  }

  fun batchUpdateStatus(status: TodoStatus) {
    val ids = uiState.value.selectedIds.toList()
    if (ids.isEmpty()) return
    viewModelScope.launch {
      container.todoRepository.batchUpdateStatus(ids, status)
      selectedIds.value = emptySet()
    }
  }

  fun duplicateSelectedToDate(targetDate: LocalDate) {
    val ids = uiState.value.selectedIds.toList()
    if (ids.isEmpty()) return
    viewModelScope.launch {
      container.todoRepository.duplicateTodosToDate(ids, targetDate)
      selectedIds.value = emptySet()
    }
  }

  fun deleteSelected() {
    val ids = uiState.value.selectedIds.toList()
    if (ids.isEmpty()) return
    viewModelScope.launch {
      container.todoRepository.deleteTodosByIds(ids)
      selectedIds.value = emptySet()
    }
  }

  fun buildMarkdownClipboardText(strings: AppStrings): String {
    val selected = uiState.value.allTodos.filter { it.id in uiState.value.selectedIds }
    return container.todoRepository.formatAsMarkdown(selected, strings)
  }

  fun buildNumberedClipboardText(strings: AppStrings): String {
    val selected = uiState.value.allTodos.filter { it.id in uiState.value.selectedIds }
    return container.todoRepository.formatAsNumberedList(selected, strings)
  }

  class Factory(private val container: TapakContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = TodosViewModel(container) as T
  }
}
