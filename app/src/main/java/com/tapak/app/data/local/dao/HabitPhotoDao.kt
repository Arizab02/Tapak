package com.tapak.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.tapak.app.data.local.entity.HabitPhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitPhotoDao {

  @Query("SELECT * FROM habit_photos ORDER BY dateEpochDay ASC, capturedTimestamp ASC")
  fun observeAllPhotos(): Flow<List<HabitPhotoEntity>>

  @Query(
    "SELECT * FROM habit_photos WHERE habitId = :habitId ORDER BY dateEpochDay ASC, capturedTimestamp ASC"
  )
  fun observePhotosForHabit(habitId: Long): Flow<List<HabitPhotoEntity>>

  @Query(
    "SELECT * FROM habit_photos WHERE habitId = :habitId ORDER BY dateEpochDay ASC, capturedTimestamp ASC"
  )
  suspend fun getPhotosForHabitOnce(habitId: Long): List<HabitPhotoEntity>

  @Query(
    "SELECT * FROM habit_photos WHERE habitId = :habitId AND isBaseline = 1 LIMIT 1"
  )
  fun observeBaselinePhoto(habitId: Long): Flow<HabitPhotoEntity?>

  @Query("SELECT * FROM habit_photos WHERE habitId = :habitId AND isBaseline = 1 LIMIT 1")
  suspend fun getBaselinePhotoOnce(habitId: Long): HabitPhotoEntity?

  @Query("SELECT COUNT(*) FROM habit_photos WHERE habitId = :habitId")
  suspend fun getPhotoCountForHabit(habitId: Long): Int

  @Query(
    "SELECT * FROM habit_photos WHERE habitId = :habitId AND dateEpochDay >= :startEpochDay AND dateEpochDay <= :endEpochDay ORDER BY dateEpochDay ASC, capturedTimestamp ASC"
  )
  suspend fun getPhotosInRange(
    habitId: Long,
    startEpochDay: Long,
    endEpochDay: Long,
  ): List<HabitPhotoEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPhoto(photo: HabitPhotoEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPhotos(photos: List<HabitPhotoEntity>): List<Long>

  @Update
  suspend fun updatePhoto(photo: HabitPhotoEntity)

  @Delete
  suspend fun deletePhoto(photo: HabitPhotoEntity)

  @Query("UPDATE habit_photos SET isBaseline = 0 WHERE habitId = :habitId")
  suspend fun clearBaselineForHabit(habitId: Long)

  @Query("UPDATE habit_photos SET isBaseline = 1 WHERE id = :photoId")
  suspend fun markAsBaseline(photoId: Long)

  @Transaction
  suspend fun setBaselinePhoto(habitId: Long, photoId: Long) {
    clearBaselineForHabit(habitId)
    markAsBaseline(photoId)
  }
}
