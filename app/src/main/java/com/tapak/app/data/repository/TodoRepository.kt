package com.tapak.app.data.repository

import android.content.Context
import com.tapak.app.alarm.TaskAlarmScheduler
import com.tapak.app.data.local.dao.TodoDao
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.domain.todo.RecurrenceRangeEngine
import com.tapak.app.ui.i18n.AppStrings
import com.tapak.app.widget.WidgetRefresher
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

class TodoRepository(
  private val context: Context,
  private val todoDao: TodoDao,
) {

  fun observeAllTodos(): Flow<List<TodoEntity>> = todoDao.observeAllTodos()

  suspend fun upsertTodo(todo: TodoEntity): Long {
    val synced = todo.copy(isCompleted = todo.status.isTerminalDone)
    val id = todoDao.insertTodo(synced)
    val persisted = if (synced.id == 0L) synced.copy(id = id) else synced
    if (persisted.reminderType != ReminderType.OFF &&
      (persisted.status == TodoStatus.TO_DO || persisted.status == TodoStatus.ON_GOING)
    ) {
      TaskAlarmScheduler.scheduleTodoReminder(context, persisted)
    } else {
      TaskAlarmScheduler.cancelAlarm(context, persisted.id)
    }
    WidgetRefresher.refreshAll(context)
    return id
  }

  suspend fun updateStatus(todo: TodoEntity, newStatus: TodoStatus) {
    val wasSuccess = todo.status == TodoStatus.SUCCESS
    val nowSuccess = newStatus == TodoStatus.SUCCESS
    todoDao.updateTodoStatus(
      id = todo.id,
      status = newStatus,
      isCompleted = nowSuccess,
    )

    if (newStatus == TodoStatus.TO_DO || newStatus == TodoStatus.ON_GOING) {
      val updated = todo.copy(status = newStatus, isCompleted = false)
      if (updated.reminderType != ReminderType.OFF) {
        TaskAlarmScheduler.scheduleTodoReminder(context, updated)
      }
    } else {
      TaskAlarmScheduler.cancelAlarm(context, todo.id)
    }

    val hasRepeat = todo.repeatWeekdaysMask != 0 || !todo.recurrenceRule.isNullOrBlank()
    if (!wasSuccess && nowSuccess && hasRepeat) {
      val currentDue = LocalDate.ofEpochDay(todo.dueDateEpochDay)
      val nextDate =
        RecurrenceRangeEngine.computeNextDueDate(
          currentDueDate = currentDue,
          repeatWeekdaysMask = todo.repeatWeekdaysMask,
          startEpochDay = todo.repeatStartEpochDay,
          endEpochDay = todo.repeatEndEpochDay,
          recurrenceRule = todo.recurrenceRule,
        )
      if (nextDate != null) {
        val nextTask =
          TodoEntity(
            title = todo.title,
            description = todo.description,
            dueDateEpochDay = nextDate.toEpochDay(),
            status = TodoStatus.TO_DO,
            isCompleted = false,
            priority = todo.priority,
            recurrenceRule = todo.recurrenceRule,
            repeatWeekdaysMask = todo.repeatWeekdaysMask,
            repeatStartEpochDay = todo.repeatStartEpochDay,
            repeatEndEpochDay = todo.repeatEndEpochDay,
            reminderType = todo.reminderType,
            reminderHour = todo.reminderHour,
            reminderMinute = todo.reminderMinute,
            reminderOffsetMinutes = todo.reminderOffsetMinutes,
            seriesParentId = todo.seriesParentId ?: todo.id,
          )
        val nextId = todoDao.insertTodo(nextTask)
        if (nextTask.reminderType != ReminderType.OFF) {
          TaskAlarmScheduler.scheduleTodoReminder(context, nextTask.copy(id = nextId))
        }
      }
    }
    WidgetRefresher.refreshAll(context)
  }

  suspend fun batchUpdateStatus(ids: List<Long>, status: TodoStatus) {
    if (ids.isEmpty()) return
    if (status == TodoStatus.SUCCESS) {
      val items = todoDao.getTodosByIds(ids)
      items.forEach { updateStatus(it, TodoStatus.SUCCESS) }
    } else {
      todoDao.batchUpdateStatus(ids, status, isCompleted = false)
      val items = todoDao.getTodosByIds(ids)
      items.forEach { item ->
        if (status == TodoStatus.TO_DO || status == TodoStatus.ON_GOING) {
          if (item.reminderType != ReminderType.OFF) {
            TaskAlarmScheduler.scheduleTodoReminder(context, item.copy(status = status))
          }
        } else {
          TaskAlarmScheduler.cancelAlarm(context, item.id)
        }
      }
      WidgetRefresher.refreshAll(context)
    }
  }

  suspend fun duplicateTodosToDate(ids: List<Long>, targetDate: LocalDate) {
    if (ids.isEmpty()) return
    val source = todoDao.getTodosByIds(ids)
    val copies =
      source.map { item ->
        item.copy(
          id = 0L,
          dueDateEpochDay = targetDate.toEpochDay(),
          status = TodoStatus.TO_DO,
          isCompleted = false,
        )
      }
    val insertedIds = todoDao.insertTodos(copies)
    copies.forEachIndexed { index, copy ->
      val newId = insertedIds.getOrNull(index) ?: 0L
      if (newId > 0L && copy.reminderType != ReminderType.OFF) {
        TaskAlarmScheduler.scheduleTodoReminder(context, copy.copy(id = newId))
      }
    }
    WidgetRefresher.refreshAll(context)
  }

  suspend fun deleteTodosByIds(ids: List<Long>) {
    if (ids.isEmpty()) return
    ids.forEach { TaskAlarmScheduler.cancelAlarm(context, it) }
    todoDao.deleteTodosByIds(ids)
    WidgetRefresher.refreshAll(context)
  }

  fun formatAsMarkdown(todos: List<TodoEntity>, strings: AppStrings): String {
    return todos.joinToString("\n") { todo ->
      val mark = if (todo.status == TodoStatus.SUCCESS) "x" else " "
      val statusTag = strings.statusLabel(todo.status)
      val details = if (todo.description.isNotBlank()) " — ${todo.description}" else ""
      "- [$mark] [$statusTag] ${todo.title}$details"
    }
  }

  fun formatAsNumberedList(todos: List<TodoEntity>, strings: AppStrings): String {
    return todos
      .mapIndexed { index, todo ->
        val statusTag = strings.statusLabel(todo.status)
        "${index + 1}. ${todo.title} ($statusTag)"
      }
      .joinToString("\n")
  }
}
