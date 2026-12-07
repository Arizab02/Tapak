package com.tapak.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetRefresher {
  fun refreshAll(context: Context) {
    CoroutineScope(Dispatchers.Default).launch {
      runCatching { HeatmapTrackerWidget().updateAll(context) }
      runCatching { TodoReminderWidget().updateAll(context) }
    }
  }
}
