package com.tapak.app.data.repository

import android.content.Context
import android.net.Uri
import com.tapak.app.data.local.dao.HabitDao
import com.tapak.app.data.local.dao.HabitPhotoDao
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.local.entity.HabitLogEntity
import com.tapak.app.data.local.entity.HabitPhotoEntity
import com.tapak.app.data.local.entity.HabitWithDetails
import com.tapak.app.data.media.ExifInspectionResult
import com.tapak.app.data.media.ProgressPhotoStorageManager
import com.tapak.app.widget.WidgetRefresher
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

data class PendingPhotoSave(
  val sourceUri: Uri,
  val targetDate: LocalDate,
  val capturedTimestampMillis: Long,
  val caption: String = "",
)

class HabitRepository(
  private val context: Context,
  private val habitDao: HabitDao,
  private val photoDao: HabitPhotoDao,
  private val storageManager: ProgressPhotoStorageManager,
) {

  fun observeActiveHabits(): Flow<List<HabitWithDetails>> = habitDao.observeActiveHabitsWithDetails()

  fun observeArchivedHabits(): Flow<List<HabitWithDetails>> =
    habitDao.observeArchivedHabitsWithDetails()

  fun observeHabit(habitId: Long): Flow<HabitWithDetails?> =
    habitDao.observeHabitWithDetails(habitId)

  fun observeAllLogs(): Flow<List<HabitLogEntity>> = habitDao.observeAllLogs()

  fun observeLogsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitLogEntity>> =
    habitDao.observeLogsInRange(startEpochDay, endEpochDay)

  fun observeAllPhotos(): Flow<List<HabitPhotoEntity>> = photoDao.observeAllPhotos()

  fun observePhotosForHabit(habitId: Long): Flow<List<HabitPhotoEntity>> =
    photoDao.observePhotosForHabit(habitId)

  suspend fun saveHabit(habit: HabitEntity): Long {
    val id = habitDao.insertHabit(habit)
    WidgetRefresher.refreshAll(context)
    return id
  }

  suspend fun setArchived(habitId: Long, archived: Boolean) {
    habitDao.setArchived(habitId, archived)
    WidgetRefresher.refreshAll(context)
  }

  suspend fun deleteHabit(habit: HabitEntity) {
    storageManager.habitDir(habit.id).deleteRecursively()
    habitDao.deleteHabit(habit)
    WidgetRefresher.refreshAll(context)
  }

  suspend fun toggleCheckIn(habitId: Long, date: LocalDate = LocalDate.now(), note: String = "") {
    val today = LocalDate.now()
    if (date.isAfter(today)) return
    val habit = habitDao.getHabitById(habitId) ?: return
    if (date.toEpochDay() < habit.createdAtEpochDay) return
    habitDao.toggleHabitCompletion(habitId, date.toEpochDay(), note)
    WidgetRefresher.refreshAll(context)
  }

  suspend fun inspectBatchUris(uris: List<Uri>): List<ExifInspectionResult> {
    return uris.map { storageManager.inspectUriForDate(it) }
  }

  suspend fun saveBatchPhotos(habitId: Long, items: List<PendingPhotoSave>) {
    if (items.isEmpty()) return
    val existingCount = photoDao.getPhotoCountForHabit(habitId)
    val sorted = items.sortedWith(compareBy({ it.targetDate }, { it.capturedTimestampMillis }))

    sorted.forEachIndexed { index, item ->
      val savedPath =
        storageManager.saveCompressedPhotoFromUri(habitId, item.sourceUri, item.targetDate)
      val shouldBeBaseline = existingCount == 0 && index == 0
      photoDao.insertPhoto(
        HabitPhotoEntity(
          habitId = habitId,
          dateEpochDay = item.targetDate.toEpochDay(),
          localFilePath = savedPath,
          isBaseline = shouldBeBaseline,
          caption = item.caption,
          capturedTimestamp = item.capturedTimestampMillis,
        )
      )
      if (habitDao.getLogForDate(habitId, item.targetDate.toEpochDay()) == null) {
        habitDao.upsertLog(
          HabitLogEntity(
            habitId = habitId,
            dateEpochDay = item.targetDate.toEpochDay(),
            isCompleted = true,
          )
        )
      }
    }
    WidgetRefresher.refreshAll(context)
  }

  suspend fun saveCapturedFilePhoto(
    habitId: Long,
    tempFile: File,
    targetDate: LocalDate,
    caption: String,
  ) {
    val existingCount = photoDao.getPhotoCountForHabit(habitId)
    val savedPath = storageManager.saveCompressedPhotoFromFile(habitId, tempFile, targetDate)
    photoDao.insertPhoto(
      HabitPhotoEntity(
        habitId = habitId,
        dateEpochDay = targetDate.toEpochDay(),
        localFilePath = savedPath,
        isBaseline = existingCount == 0,
        caption = caption,
        capturedTimestamp = System.currentTimeMillis(),
      )
    )
    if (habitDao.getLogForDate(habitId, targetDate.toEpochDay()) == null) {
      habitDao.upsertLog(
        HabitLogEntity(
          habitId = habitId,
          dateEpochDay = targetDate.toEpochDay(),
          isCompleted = true,
        )
      )
    }
    WidgetRefresher.refreshAll(context)
  }

  suspend fun setBaselinePhoto(habitId: Long, photoId: Long) {
    photoDao.setBaselinePhoto(habitId, photoId)
  }

  suspend fun updatePhotoCaption(photo: HabitPhotoEntity, caption: String) {
    photoDao.updatePhoto(photo.copy(caption = caption))
  }

  suspend fun deletePhoto(photo: HabitPhotoEntity) {
    storageManager.deletePhotoFile(photo.localFilePath)
    photoDao.deletePhoto(photo)
    if (photo.isBaseline) {
      val remaining = photoDao.getPhotosForHabitOnce(photo.habitId)
      remaining.firstOrNull()?.let { earliest ->
        photoDao.setBaselinePhoto(photo.habitId, earliest.id)
      }
    }
  }
}
