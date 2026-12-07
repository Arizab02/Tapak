package com.tapak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.local.entity.HabitLogEntity
import com.tapak.app.data.local.entity.HabitWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

  @Transaction
  @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY createdAtEpochDay ASC, id ASC")
  fun observeActiveHabitsWithDetails(): Flow<List<HabitWithDetails>>

  @Transaction
  @Query("SELECT * FROM habits WHERE isArchived = 1 ORDER BY createdAtEpochDay DESC, id DESC")
  fun observeArchivedHabitsWithDetails(): Flow<List<HabitWithDetails>>

  @Transaction
  @Query("SELECT * FROM habits WHERE id = :habitId")
  fun observeHabitWithDetails(habitId: Long): Flow<HabitWithDetails?>

  @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY id ASC")
  suspend fun getActiveHabitsOnce(): List<HabitEntity>

  @Query("SELECT * FROM habits WHERE id = :habitId")
  suspend fun getHabitById(habitId: Long): HabitEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHabit(habit: HabitEntity): Long

  @Update
  suspend fun updateHabit(habit: HabitEntity)

  @Delete
  suspend fun deleteHabit(habit: HabitEntity)

  @Query("UPDATE habits SET isArchived = :archived WHERE id = :habitId")
  suspend fun setArchived(habitId: Long, archived: Boolean)

  @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dateEpochDay ASC")
  fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs ORDER BY dateEpochDay ASC")
  fun observeAllLogs(): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs WHERE dateEpochDay >= :startEpochDay AND dateEpochDay <= :endEpochDay")
  fun observeLogsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitLogEntity>>

  @Query("SELECT * FROM habit_logs WHERE dateEpochDay >= :startEpochDay AND dateEpochDay <= :endEpochDay")
  suspend fun getLogsInRangeOnce(startEpochDay: Long, endEpochDay: Long): List<HabitLogEntity>

  @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay LIMIT 1")
  suspend fun getLogForDate(habitId: Long, dateEpochDay: Long): HabitLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLog(log: HabitLogEntity): Long

  @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay")
  suspend fun deleteLogForDate(habitId: Long, dateEpochDay: Long)

  @Transaction
  suspend fun toggleHabitCompletion(habitId: Long, dateEpochDay: Long, note: String = "") {
    val existing = getLogForDate(habitId, dateEpochDay)
    if (existing == null) {
      upsertLog(
        HabitLogEntity(
          habitId = habitId,
          dateEpochDay = dateEpochDay,
          isCompleted = true,
          note = note,
        )
      )
    } else if (existing.isCompleted) {
      deleteLogForDate(habitId, dateEpochDay)
    } else {
      upsertLog(existing.copy(isCompleted = true, note = note.ifBlank { existing.note }))
    }
  }
}
