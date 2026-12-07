package com.tapak.app.data.local.converter

import androidx.room.TypeConverter
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoPriority
import com.tapak.app.data.local.model.TodoStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class TapakTypeConverters {

  @TypeConverter
  fun fromLocalDate(date: LocalDate?): Long? = date?.toEpochDay()

  @TypeConverter
  fun toLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

  @TypeConverter
  fun fromLocalDateTime(dateTime: LocalDateTime?): Long? =
    dateTime?.toInstant(ZoneOffset.UTC)?.toEpochMilli()

  @TypeConverter
  fun toLocalDateTime(epochMillis: Long?): LocalDateTime? =
    epochMillis?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC) }

  @TypeConverter
  fun fromTodoStatus(status: TodoStatus): String = status.name

  @TypeConverter
  fun toTodoStatus(value: String): TodoStatus =
    when (value) {
      "ON_GOING" -> TodoStatus.ON_GOING
      "SUCCESS" -> TodoStatus.SUCCESS
      "FAILED" -> TodoStatus.FAILED
      "SKIPPED" -> TodoStatus.SKIPPED
      else -> TodoStatus.TO_DO
    }

  @TypeConverter
  fun fromTodoPriority(priority: TodoPriority): String = priority.name

  @TypeConverter
  fun toTodoPriority(value: String): TodoPriority =
    runCatching { TodoPriority.valueOf(value) }.getOrDefault(TodoPriority.MEDIUM)

  @TypeConverter
  fun fromReminderType(type: ReminderType): String = type.name

  @TypeConverter
  fun toReminderType(value: String): ReminderType =
    runCatching { ReminderType.valueOf(value) }.getOrDefault(ReminderType.OFF)
}
