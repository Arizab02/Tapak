package com.tapak.app.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object TaskAlarmScheduler {

  const val EXTRA_TODO_ID = "extra_todo_id"
  const val EXTRA_REMINDER_TYPE = "extra_reminder_type"

  fun notificationIdForTodo(todoId: Long): Int = (todoId and 0x7FFFFFFFL).toInt() + 10_000

  fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    return am.canScheduleExactAlarms()
  }

  fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
          data = Uri.parse("package:${context.packageName}")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(intent) }
    }
  }

  fun computeTriggerAtMillis(todo: TodoEntity): Long {
    val date = LocalDate.ofEpochDay(todo.dueDateEpochDay)
    val time = LocalTime.of(todo.reminderHour.coerceIn(0, 23), todo.reminderMinute.coerceIn(0, 59))
    val targetDateTime =
      LocalDateTime.of(date, time).minusMinutes(todo.reminderOffsetMinutes.toLong().coerceAtLeast(0L))
    return targetDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
  }

  fun scheduleTodoReminder(context: Context, todo: TodoEntity) {
    if (todo.id <= 0L) return
    cancelAlarm(context, todo.id)

    val isEligibleStatus = todo.status == TodoStatus.TO_DO || todo.status == TodoStatus.ON_GOING
    if (!isEligibleStatus || todo.reminderType == ReminderType.OFF) return

    val now = System.currentTimeMillis()
    val rawTrigger = computeTriggerAtMillis(todo)
    if (rawTrigger < now - 60_000L) return
    val triggerAt = maxOf(rawTrigger, now + 3_000L)

    scheduleAtMillis(context, todo, triggerAt)
  }

  fun snooze10Minutes(context: Context, todo: TodoEntity) {
    if (todo.id <= 0L) return
    val triggerAt = System.currentTimeMillis() + 10 * 60_000L
    scheduleAtMillis(context, todo, triggerAt)
  }

  private fun scheduleAtMillis(context: Context, todo: TodoEntity, triggerAtMillis: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = buildAlarmPendingIntent(context, todo.id, todo.reminderType)

    val canExact = canScheduleExactAlarms(context)
    if (canExact) {
      try {
        alarmManager.setExactAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          triggerAtMillis,
          pendingIntent,
        )
        return
      } catch (_: SecurityException) {
        // Fallback below if revoked concurrently
      }
    }
    alarmManager.setAndAllowWhileIdle(
      AlarmManager.RTC_WAKEUP,
      triggerAtMillis,
      pendingIntent,
    )
  }

  fun cancelAlarm(context: Context, todoId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val intent = Intent(context, TaskAlarmReceiver::class.java)
    val existing =
      PendingIntent.getBroadcast(
        context,
        todoId.toInt(),
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (existing != null && alarmManager != null) {
      alarmManager.cancel(existing)
      existing.cancel()
    }
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    nm?.cancel(notificationIdForTodo(todoId))
  }

  private fun buildAlarmPendingIntent(
    context: Context,
    todoId: Long,
    reminderType: ReminderType,
  ): PendingIntent {
    val intent =
      Intent(context, TaskAlarmReceiver::class.java).apply {
        action = TaskAlarmReceiver.ACTION_TRIGGER_ALARM
        putExtra(EXTRA_TODO_ID, todoId)
        putExtra(EXTRA_REMINDER_TYPE, reminderType.name)
      }
    return PendingIntent.getBroadcast(
      context,
      todoId.toInt(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
