package com.tapak.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class HabitWithDetails(
  @Embedded val habit: HabitEntity,
  @Relation(parentColumn = "id", entityColumn = "habitId") val logs: List<HabitLogEntity>,
  @Relation(parentColumn = "id", entityColumn = "habitId") val photos: List<HabitPhotoEntity>,
)
