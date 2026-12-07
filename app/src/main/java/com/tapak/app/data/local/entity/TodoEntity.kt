package com.tapak.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoPriority
import com.tapak.app.data.local.model.TodoStatus

@Entity(
  tableName = "todos",
  indices = [Index(value = ["dueDateEpochDay"]), Index(value = ["status"])],
)
data class TodoEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val description: String = "",
  val dueDateEpochDay: Long,
  val status: TodoStatus = TodoStatus.TO_DO,
  val isCompleted: Boolean = false,
  val priority: TodoPriority = TodoPriority.MEDIUM,
  val recurrenceRule: String? = null,
  val repeatWeekdaysMask: Int = 0,
  val repeatStartEpochDay: Long? = null,
  val repeatEndEpochDay: Long? = null,
  val reminderType: ReminderType = ReminderType.OFF,
  val reminderHour: Int = 9,
  val reminderMinute: Int = 0,
  val reminderOffsetMinutes: Int = 0,
  val seriesParentId: Long? = null,
)
