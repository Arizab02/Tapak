package com.tapak.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val description: String = "",
  val iconName: String = "CheckCircle",
  val colorHex: String = "#0B57D0",
  val hasVisualTracking: Boolean = false,
  val targetDaysPerWeek: Int = 7,
  val createdAtEpochDay: Long,
  val isArchived: Boolean = false,
)
