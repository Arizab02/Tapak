package com.tapak.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tapak.app.data.local.TapakDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val appContext = context.applicationContext
        val todos = TapakDatabase.getInstance(appContext).todoDao().getTodosWithActiveReminders()
        todos.forEach { todo -> TaskAlarmScheduler.scheduleTodoReminder(appContext, todo) }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
