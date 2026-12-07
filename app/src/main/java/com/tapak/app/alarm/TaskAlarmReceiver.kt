package com.tapak.app.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tapak.app.MainActivity
import com.tapak.app.R
import com.tapak.app.data.local.TapakDatabase
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.data.preferences.SettingsRepository
import com.tapak.app.data.repository.TodoRepository
import com.tapak.app.ui.i18n.resolveStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AlarmAlertController {
  @Volatile private var activeRingtone: Ringtone? = null

  fun startAlarmSoundAndVibrate(context: Context) {
    stopAlarmSound()
    runCatching {
      val uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
      if (ringtone != null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
          ringtone.audioAttributes =
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ALARM)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
        }
        ringtone.play()
        activeRingtone = ringtone
      }
    }
    runCatching {
      val vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          vm?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
      if (vibrator?.hasVibrator() == true) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 450, 250, 450), -1))
        } else {
          @Suppress("DEPRECATION")
          vibrator.vibrate(longArrayOf(0, 450, 250, 450), -1)
        }
      }
    }
  }

  fun stopAlarmSound() {
    runCatching {
      activeRingtone?.stop()
      activeRingtone = null
    }
  }
}

class TaskAlarmReceiver : BroadcastReceiver() {

  companion object {
    const val ACTION_TRIGGER_ALARM = "com.tapak.app.action.TRIGGER_TASK_ALARM"
    const val ACTION_MARK_SUCCESS = "com.tapak.app.action.MARK_TASK_SUCCESS"
    const val ACTION_SNOOZE_10M = "com.tapak.app.action.SNOOZE_TASK_10M"

    private const val CHANNEL_NOTIFICATION = "tapak_task_reminders"
    private const val CHANNEL_ALARM = "tapak_task_alarms"
  }

  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: ACTION_TRIGGER_ALARM
    val todoId = intent?.getLongExtra(TaskAlarmScheduler.EXTRA_TODO_ID, -1L) ?: -1L
    if (todoId <= 0L) return

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val appContext = context.applicationContext
        val db = TapakDatabase.getInstance(appContext)
        val dao = db.todoDao()
        val todo = dao.getTodoById(todoId)

        when (action) {
          ACTION_MARK_SUCCESS -> {
            AlarmAlertController.stopAlarmSound()
            TaskAlarmScheduler.cancelAlarm(appContext, todoId)
            if (todo != null) {
              TodoRepository(appContext, dao).updateStatus(todo, TodoStatus.SUCCESS)
            }
          }
          ACTION_SNOOZE_10M -> {
            AlarmAlertController.stopAlarmSound()
            val nm =
              appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(TaskAlarmScheduler.notificationIdForTodo(todoId))
            if (todo != null && (todo.status == TodoStatus.TO_DO || todo.status == TodoStatus.ON_GOING)) {
              TaskAlarmScheduler.snooze10Minutes(appContext, todo)
            }
          }
          else -> {
            if (
              todo != null &&
                todo.reminderType != ReminderType.OFF &&
                (todo.status == TodoStatus.TO_DO || todo.status == TodoStatus.ON_GOING)
            ) {
              ensureChannels(appContext)
              if (todo.reminderType == ReminderType.ALARM) {
                AlarmAlertController.startAlarmSoundAndVibrate(appContext)
              }
              postTaskNotification(appContext, todo.id, todo.title, todo.description, todo.reminderType)
            }
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    val reminderChannel =
      NotificationChannel(
        CHANNEL_NOTIFICATION,
        context.getString(R.string.channel_task_reminders_name),
        NotificationManager.IMPORTANCE_HIGH,
      )
    nm.createNotificationChannel(reminderChannel)

    val alarmChannel =
      NotificationChannel(
        CHANNEL_ALARM,
        context.getString(R.string.channel_task_alarms_name),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        enableVibration(true)
        setSound(
          RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
          AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
        )
      }
    nm.createNotificationChannel(alarmChannel)
  }

  private suspend fun postTaskNotification(
    context: Context,
    todoId: Long,
    title: String,
    description: String,
    reminderType: ReminderType,
  ) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }

    val settings = SettingsRepository(context).getSettingsOnce()
    val strings = resolveStrings(settings.language)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val notifId = TaskAlarmScheduler.notificationIdForTodo(todoId)

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        putExtra("start_tab", "todos")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val contentPending =
      PendingIntent.getActivity(
        context,
        notifId,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val successIntent =
      Intent(context, TaskAlarmReceiver::class.java).apply {
        action = ACTION_MARK_SUCCESS
        putExtra(TaskAlarmScheduler.EXTRA_TODO_ID, todoId)
      }
    val successPending =
      PendingIntent.getBroadcast(
        context,
        notifId + 1,
        successIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val snoozeIntent =
      Intent(context, TaskAlarmReceiver::class.java).apply {
        action = ACTION_SNOOZE_10M
        putExtra(TaskAlarmScheduler.EXTRA_TODO_ID, todoId)
      }
    val snoozePending =
      PendingIntent.getBroadcast(
        context,
        notifId + 2,
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val channelId = if (reminderType == ReminderType.ALARM) CHANNEL_ALARM else CHANNEL_NOTIFICATION

    val builder =
      NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.drawable.ic_launcher_art)
        .setContentTitle(title)
        .setContentText(description.ifBlank { strings.taskReminderNotificationBody })
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(
          if (reminderType == ReminderType.ALARM) NotificationCompat.CATEGORY_ALARM
          else NotificationCompat.CATEGORY_REMINDER
        )
        .setAutoCancel(true)
        .setContentIntent(contentPending)
        .addAction(0, strings.actionMarkSuccess, successPending)
        .addAction(0, strings.actionSnooze10m, snoozePending)

    nm.notify(notifId, builder.build())
  }
}
