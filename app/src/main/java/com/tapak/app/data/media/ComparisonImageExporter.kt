package com.tapak.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.tapak.app.data.local.entity.HabitPhotoEntity
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ComparisonImageExporter(private val context: Context) {

  suspend fun exportSplitComparisonPng(
    habitTitle: String,
    beforePhoto: HabitPhotoEntity,
    afterPhoto: HabitPhotoEntity,
    baselineEpochDay: Long,
    splitFraction: Float,
    watermarkTitle: String,
  ): Result<Uri> =
    withContext(Dispatchers.IO) {
      runCatching {
        val width = 1080
        val height = 1440
        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)
        canvas.drawColor(Color.parseColor("#111318"))

        val beforeBmp = loadScaledBitmap(beforePhoto.localFilePath, width, height)
        val afterBmp = loadScaledBitmap(afterPhoto.localFilePath, width, height)

        val splitX = (width * splitFraction.coerceIn(0.08f, 0.92f)).toInt()

        drawCenterCropped(canvas, afterBmp, width, height)

        canvas.save()
        canvas.clipRect(0, 0, splitX, height)
        drawCenterCropped(canvas, beforeBmp, width, height)
        canvas.restore()

        beforeBmp.recycle()
        afterBmp.recycle()

        val dividerPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 6f
          }
        canvas.drawLine(splitX.toFloat(), 0f, splitX.toFloat(), height.toFloat(), dividerPaint)

        val handlePaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
          }
        canvas.drawCircle(splitX.toFloat(), height / 2f, 22f, handlePaint)
        val handleInnerPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B57D0")
            style = Paint.Style.FILL
          }
        canvas.drawCircle(splitX.toFloat(), height / 2f, 10f, handleInnerPaint)

        val pillPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(195, 17, 19, 24)
            style = Paint.Style.FILL
          }
        val titlePaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
          }
        val subPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D3E3FD")
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
          }

        val topPill = RectF(96f, 44f, width - 96f, 164f)
        canvas.drawRoundRect(topPill, 32f, 32f, pillPaint)
        canvas.drawText(habitTitle.take(28), width / 2f, 94f, titlePaint)
        canvas.drawText(watermarkTitle, width / 2f, 138f, subPaint)

        val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")
        val beforeDayNum = (beforePhoto.dateEpochDay - baselineEpochDay + 1L).coerceAtLeast(1L)
        val afterDayNum = (afterPhoto.dateEpochDay - baselineEpochDay + 1L).coerceAtLeast(1L)
        val beforeText =
          "D$beforeDayNum • ${LocalDate.ofEpochDay(beforePhoto.dateEpochDay).format(dateFmt)}"
        val afterText =
          "D$afterDayNum • ${LocalDate.ofEpochDay(afterPhoto.dateEpochDay).format(dateFmt)}"

        val badgePaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
          }

        val leftPill = RectF(32f, height - 104f, 440f, height - 36f)
        canvas.drawRoundRect(leftPill, 24f, 24f, pillPaint)
        badgePaint.textAlign = Paint.Align.LEFT
        canvas.drawText(beforeText, 56f, height - 60f, badgePaint)

        val rightPill = RectF(width - 440f, height - 104f, width - 32f, height - 36f)
        canvas.drawRoundRect(rightPill, 24f, 24f, pillPaint)
        badgePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(afterText, width - 56f, height - 60f, badgePaint)

        val exportsDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
        val outFile = File(exportsDir, "tapak_compare_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { out ->
          outBitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        outBitmap.recycle()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
      }
    }

  private fun loadScaledBitmap(path: String, reqW: Int, reqH: Int): Bitmap {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, opts)
    var sample = 1
    while (opts.outWidth / (sample * 2) >= reqW && opts.outHeight / (sample * 2) >= reqH) {
      sample *= 2
    }
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
      ?: Bitmap.createBitmap(reqW, reqH, Bitmap.Config.ARGB_8888)
  }

  private fun drawCenterCropped(canvas: Canvas, bmp: Bitmap, targetW: Int, targetH: Int) {
    val scale = maxOf(targetW.toFloat() / bmp.width, targetH.toFloat() / bmp.height)
    val drawW = bmp.width * scale
    val drawH = bmp.height * scale
    val left = (targetW - drawW) / 2f
    val top = (targetH - drawH) / 2f
    canvas.drawBitmap(
      bmp,
      Rect(0, 0, bmp.width, bmp.height),
      RectF(left, top, left + drawW, top + drawH),
      Paint(Paint.FILTER_BITMAP_FLAG),
    )
  }
}
