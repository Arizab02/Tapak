package com.tapak.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExifInspectionResult(
  val sourceUri: Uri,
  val displayName: String,
  val detectedDate: LocalDate,
  val capturedTimestampMillis: Long,
  val hasReliableDateMetadata: Boolean,
)

class ProgressPhotoStorageManager(private val context: Context) {

  private val exifFormatters =
    listOf(
      DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss"),
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
      DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm"),
      DateTimeFormatter.ISO_LOCAL_DATE_TIME,
    )

  fun rootProgressDir(): File =
    File(context.filesDir, "habit_progress").apply { if (!exists()) mkdirs() }

  fun habitDir(habitId: Long): File =
    File(rootProgressDir(), habitId.toString()).apply { if (!exists()) mkdirs() }

  suspend fun inspectUriForDate(uri: Uri): ExifInspectionResult =
    withContext(Dispatchers.IO) {
      val displayName = queryDisplayName(uri)
      val exifTimestamp = extractExifTimestampMillis(uri)
      if (exifTimestamp != null) {
        val localDate =
          Instant.ofEpochMilli(exifTimestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        return@withContext ExifInspectionResult(
          sourceUri = uri,
          displayName = displayName,
          detectedDate = localDate,
          capturedTimestampMillis = exifTimestamp,
          hasReliableDateMetadata = true,
        )
      }

      val mediaStoreDateTaken = queryMediaStoreDateTaken(uri)
      if (mediaStoreDateTaken != null && mediaStoreDateTaken > 0L) {
        val localDate =
          Instant.ofEpochMilli(mediaStoreDateTaken).atZone(ZoneId.systemDefault()).toLocalDate()
        return@withContext ExifInspectionResult(
          sourceUri = uri,
          displayName = displayName,
          detectedDate = localDate,
          capturedTimestampMillis = mediaStoreDateTaken,
          hasReliableDateMetadata = true,
        )
      }

      val filenameDate = parseDateFromFilename(displayName)
      if (filenameDate != null) {
        val millis =
          filenameDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return@withContext ExifInspectionResult(
          sourceUri = uri,
          displayName = displayName,
          detectedDate = filenameDate,
          capturedTimestampMillis = millis,
          hasReliableDateMetadata = true,
        )
      }

      ExifInspectionResult(
        sourceUri = uri,
        displayName = displayName,
        detectedDate = LocalDate.now(),
        capturedTimestampMillis = System.currentTimeMillis(),
        hasReliableDateMetadata = false,
      )
    }

  suspend fun saveCompressedPhotoFromUri(
    habitId: Long,
    sourceUri: Uri,
    targetDate: LocalDate,
  ): String =
    withContext(Dispatchers.IO) {
      val orientation =
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
          ExifInterface(input).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
        } ?: ExifInterface.ORIENTATION_NORMAL

      val decoded =
        decodeSampledBitmapFromUri(sourceUri, maxDimension = 1920)
          ?: throw IllegalStateException("Unable to decode selected image")
      val oriented = applyExifOrientation(decoded, orientation)

      val destFile =
        File(
          habitDir(habitId),
          "img_${targetDate.toEpochDay()}_${UUID.randomUUID().toString().take(8)}.jpg",
        )
      FileOutputStream(destFile).use { out ->
        oriented.compress(Bitmap.CompressFormat.JPEG, 88, out)
      }
      if (oriented !== decoded) decoded.recycle()
      oriented.recycle()
      destFile.absolutePath
    }

  suspend fun saveCompressedPhotoFromFile(
    habitId: Long,
    sourceFile: File,
    targetDate: LocalDate,
  ): String =
    withContext(Dispatchers.IO) {
      val orientation =
        ExifInterface(sourceFile.absolutePath).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      val decoded =
        decodeSampledBitmapFromFile(sourceFile, maxDimension = 1920)
          ?: throw IllegalStateException("Unable to decode captured image")
      val oriented = applyExifOrientation(decoded, orientation)
      val destFile =
        File(
          habitDir(habitId),
          "cam_${targetDate.toEpochDay()}_${UUID.randomUUID().toString().take(8)}.jpg",
        )
      FileOutputStream(destFile).use { out ->
        oriented.compress(Bitmap.CompressFormat.JPEG, 90, out)
      }
      if (oriented !== decoded) decoded.recycle()
      oriented.recycle()
      sourceFile.delete()
      destFile.absolutePath
    }

  fun deletePhotoFile(path: String) {
    runCatching { File(path).takeIf { it.exists() }?.delete() }
  }

  private fun extractExifTimestampMillis(uri: Uri): Long? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          val exif = ExifInterface(stream)
          val raw =
            exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
              ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
              ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
          if (raw.isNullOrBlank()) return@use null
          val cleaned = raw.trim()
          for (formatter in exifFormatters) {
            val parsed = runCatching { LocalDateTime.parse(cleaned, formatter) }.getOrNull()
            if (parsed != null) {
              return@use parsed.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
          }
          null
        }
      }
      .getOrNull()
  }

  private fun queryMediaStoreDateTaken(uri: Uri): Long? {
    return runCatching {
        context.contentResolver
          .query(uri, arrayOf(MediaStore.Images.Media.DATE_TAKEN), null, null, null)
          ?.use { cursor ->
            if (cursor.moveToFirst()) {
              val idx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
              if (idx >= 0) cursor.getLong(idx) else null
            } else {
              null
            }
          }
      }
      .getOrNull()
  }

  private fun queryDisplayName(uri: Uri): String {
    return runCatching {
        context.contentResolver
          .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
          ?.use { cursor ->
            if (cursor.moveToFirst()) {
              val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
              if (idx >= 0) cursor.getString(idx) else null
            } else {
              null
            }
          }
      }
      .getOrNull() ?: (uri.lastPathSegment ?: "photo.jpg")
  }

  private fun parseDateFromFilename(name: String): LocalDate? {
    val compactRegex = Regex("""(20\d{2})(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])""")
    val dashedRegex = Regex("""(20\d{2})[-_](0[1-9]|1[0-2])[-_](0[1-9]|[12]\d|3[01])""")
    val match = dashedRegex.find(name) ?: compactRegex.find(name) ?: return null
    val y = match.groupValues[1].toInt()
    val m = match.groupValues[2].toInt()
    val d = match.groupValues[3].toInt()
    return runCatching { LocalDate.of(y, m, d) }.getOrNull()
  }

  private fun decodeSampledBitmapFromUri(uri: Uri, maxDimension: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
      BitmapFactory.decodeStream(it, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use {
      BitmapFactory.decodeStream(it, null, decodeOpts)
    }
  }

  private fun decodeSampledBitmapFromFile(file: File, maxDimension: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
  }

  private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var inSample = 1
    val maxSide = maxOf(width, height)
    while (maxSide / (inSample * 2) >= maxDim) {
      inSample *= 2
    }
    return inSample
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }
}
