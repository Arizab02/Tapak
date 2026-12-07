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
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.tapak.app.data.local.entity.HabitPhotoEntity
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TimelapseReelsEncoder(private val context: Context) {

  companion object {
    private const val WIDTH = 1080
    private const val HEIGHT = 1920
    private const val FPS = 30
    private const val BIT_RATE = 8_000_000
    private const val MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC
  }

  suspend fun encodeTimelapseMp4(
    habitTitle: String,
    photos: List<HabitPhotoEntity>,
    baselineEpochDay: Long,
    secondsPerPhoto: Float,
    dayPrefix: String,
    onProgress: (Int) -> Unit,
  ): Result<File> =
    withContext(Dispatchers.Default) {
      runCatching {
        require(photos.isNotEmpty()) { "No photos selected for timelapse" }
        val reelsDir = File(context.cacheDir, "reels").apply { if (!exists()) mkdirs() }
        val outputFile = File(reelsDir, "tapak_reel_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val format =
          MediaFormat.createVideoFormat(MIME_TYPE, WIDTH, HEIGHT).apply {
            setInteger(
              MediaFormat.KEY_COLOR_FORMAT,
              MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface,
            )
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
          }

        val codec = MediaCodec.createEncoderByType(MIME_TYPE)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
          codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
          val inputSurface = codec.createInputSurface()
          codec.start()

          muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
          val bufferInfo = MediaCodec.BufferInfo()

          val framesPerPhoto = (secondsPerPhoto * FPS).roundToInt().coerceIn(3, 90)
          val totalFrames = photos.size * framesPerPhoto
          var globalFrameIndex = 0
          val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")

          for (photo in photos) {
            val composedFrame =
              composeVerticalFrameBitmap(
                habitTitle = habitTitle,
                photo = photo,
                baselineEpochDay = baselineEpochDay,
                dayPrefix = dayPrefix,
                dateFmt = dateFmt,
              )

            repeat(framesPerPhoto) {
              val canvas = inputSurface.lockCanvas(null)
              try {
                canvas.drawBitmap(composedFrame, 0f, 0f, null)
              } finally {
                inputSurface.unlockCanvasAndPost(canvas)
              }

              drainEncoder(
                codec = codec,
                muxer = muxer,
                bufferInfo = bufferInfo,
                endOfStream = false,
                muxerStarted = muxerStarted,
                trackIndex = trackIndex,
              ) { started, idx ->
                muxerStarted = started
                trackIndex = idx
              }

              globalFrameIndex++
              val pct = ((globalFrameIndex.toFloat() / totalFrames) * 100f).roundToInt().coerceIn(0, 99)
              onProgress(pct)
            }

            composedFrame.recycle()
          }

          codec.signalEndOfInputStream()
          drainEncoder(
            codec = codec,
            muxer = muxer,
            bufferInfo = bufferInfo,
            endOfStream = true,
            muxerStarted = muxerStarted,
            trackIndex = trackIndex,
          ) { started, idx ->
            muxerStarted = started
            trackIndex = idx
          }

          onProgress(100)
          outputFile
        } finally {
          runCatching { codec.stop() }
          runCatching { codec.release() }
          if (muxerStarted) {
            runCatching { muxer?.stop() }
          }
          runCatching { muxer?.release() }
        }
      }
    }

  private inline fun drainEncoder(
    codec: MediaCodec,
    muxer: MediaMuxer,
    bufferInfo: MediaCodec.BufferInfo,
    endOfStream: Boolean,
    muxerStarted: Boolean,
    trackIndex: Int,
    onStateChanged: (Boolean, Int) -> Unit,
  ) {
    var started = muxerStarted
    var track = trackIndex
    val timeoutUs = if (endOfStream) 10_000L else 0L

    while (true) {
      val outputIndex = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
      when {
        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
          if (!endOfStream) break
        }
        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
          if (!started) {
            val newFormat = codec.outputFormat
            track = muxer.addTrack(newFormat)
            muxer.start()
            started = true
            onStateChanged(started, track)
          }
        }
        outputIndex >= 0 -> {
          val encodedData = codec.getOutputBuffer(outputIndex)
          if (encodedData != null) {
            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
              bufferInfo.size = 0
            }
            if (bufferInfo.size > 0 && started) {
              encodedData.position(bufferInfo.offset)
              encodedData.limit(bufferInfo.offset + bufferInfo.size)
              muxer.writeSampleData(track, encodedData, bufferInfo)
            }
          }
          codec.releaseOutputBuffer(outputIndex, false)
          if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
            break
          }
        }
      }
    }
  }

  private fun composeVerticalFrameBitmap(
    habitTitle: String,
    photo: HabitPhotoEntity,
    baselineEpochDay: Long,
    dayPrefix: String,
    dateFmt: DateTimeFormatter,
  ): Bitmap {
    val frame = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(frame)
    canvas.drawColor(Color.parseColor("#0D1017"))

    val src = decodeScaled(photo.localFilePath, WIDTH, HEIGHT)
    if (src != null) {
      val tiny = Bitmap.createScaledBitmap(src, 24, 42, true)
      val bgPaint = Paint(Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(
        tiny,
        Rect(0, 0, tiny.width, tiny.height),
        RectF(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat()),
        bgPaint,
      )
      tiny.recycle()

      canvas.drawColor(Color.argb(135, 10, 12, 18))

      val scale = minOf(WIDTH.toFloat() / src.width, (HEIGHT * 0.78f) / src.height)
      val fgW = src.width * scale
      val fgH = src.height * scale
      val left = (WIDTH - fgW) / 2f
      val top = (HEIGHT - fgH) / 2f
      canvas.drawBitmap(
        src,
        Rect(0, 0, src.width, src.height),
        RectF(left, top, left + fgW, top + fgH),
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
      )
      src.recycle()
    }

    val dayNumber = (photo.dateEpochDay - baselineEpochDay + 1L).coerceAtLeast(1L)
    val dateStr = LocalDate.ofEpochDay(photo.dateEpochDay).format(dateFmt)

    val pillPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(200, 16, 18, 24)
        style = Paint.Style.FILL
      }
    val dayPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 54f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }
    val metaPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D3E3FD")
        textSize = 32f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }

    val badgeRect = RectF(56f, 112f, 520f, 264f)
    canvas.drawRoundRect(badgeRect, 36f, 36f, pillPaint)
    canvas.drawText("$dayPrefix $dayNumber", 90f, 182f, dayPaint)
    canvas.drawText(dateStr, 90f, 234f, metaPaint)

    val bottomRect = RectF(56f, HEIGHT - 168f, WIDTH - 56f, HEIGHT - 84f)
    canvas.drawRoundRect(bottomRect, 28f, 28f, pillPaint)
    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 34f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    canvas.drawText(habitTitle.take(30), WIDTH / 2f, HEIGHT - 114f, titlePaint)

    return frame
  }

  private fun decodeScaled(path: String, reqW: Int, reqH: Int): Bitmap? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, opts)
    if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
    var sample = 1
    while (opts.outWidth / (sample * 2) >= reqW && opts.outHeight / (sample * 2) >= reqH) {
      sample *= 2
    }
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
  }
}
