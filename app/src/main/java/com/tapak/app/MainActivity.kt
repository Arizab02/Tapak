package com.tapak.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapak.app.data.preferences.AppSettings
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.i18n.resolveStrings
import com.tapak.app.ui.navigation.TapakAppScaffold
import com.tapak.app.ui.theme.TapakTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val startTab = intent?.getStringExtra("start_tab")
    val app = applicationContext as TapakApplication

    setContent {
      val settings by
        app.container.settingsRepository.settingsFlow.collectAsStateWithLifecycle(
          initialValue = AppSettings()
        )
      val strings = resolveStrings(settings.language)

      CompositionLocalProvider(LocalAppStrings provides strings) {
        TapakTheme(settings = settings) {
          TapakAppScaffold(startTab = startTab)
        }
      }
    }
  }
}
