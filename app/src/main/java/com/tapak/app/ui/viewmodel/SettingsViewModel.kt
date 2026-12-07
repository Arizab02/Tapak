package com.tapak.app.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapak.app.TapakContainer
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.preferences.AppLanguage
import com.tapak.app.data.preferences.AppSettings
import com.tapak.app.data.preferences.CornerStyle
import com.tapak.app.data.preferences.ThemeMode
import com.tapak.app.data.preferences.UiDensity
import com.tapak.app.widget.WidgetRefresher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
  val settings: AppSettings = AppSettings(),
  val activeHabits: List<HabitEntity> = emptyList(),
  val isBusy: Boolean = false,
)

sealed interface BackupFeedbackEvent {
  data object BackupSaved : BackupFeedbackEvent
  data object RestoreCompleted : BackupFeedbackEvent
  data class Error(val detail: String) : BackupFeedbackEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModel(
  private val appContext: Context,
  private val container: TapakContainer,
) : ViewModel() {

  private val isBusy = MutableStateFlow(false)

  val uiState: StateFlow<SettingsUiState> =
    container.databaseEpoch
      .flatMapLatest {
        combine(
          container.settingsRepository.settingsFlow,
          container.habitRepository.observeActiveHabits(),
          isBusy,
        ) { settings, habits, busy ->
          SettingsUiState(
            settings = settings,
            activeHabits = habits.map { it.habit },
            isBusy = busy,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(),
      )

  private val _feedbackEvents = MutableSharedFlow<BackupFeedbackEvent>()
  val feedbackEvents = _feedbackEvents.asSharedFlow()

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch {
      container.settingsRepository.setLanguage(language)
      WidgetRefresher.refreshAll(appContext)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      container.settingsRepository.setThemeMode(mode)
      WidgetRefresher.refreshAll(appContext)
    }
  }

  fun setUseDynamicColor(enabled: Boolean) {
    viewModelScope.launch { container.settingsRepository.setUseDynamicColor(enabled) }
  }

  fun setAmoledDark(enabled: Boolean) {
    viewModelScope.launch {
      container.settingsRepository.setAmoledDark(enabled)
      WidgetRefresher.refreshAll(appContext)
    }
  }

  fun setCustomColors(primaryHex: String, secondaryHex: String, tertiaryHex: String) {
    viewModelScope.launch {
      container.settingsRepository.setCustomColors(primaryHex, secondaryHex, tertiaryHex)
      WidgetRefresher.refreshAll(appContext)
    }
  }

  fun setCornerStyle(style: CornerStyle) {
    viewModelScope.launch {
      container.settingsRepository.setCornerStyle(style)
      WidgetRefresher.refreshAll(appContext)
    }
  }

  fun setUiDensity(density: UiDensity) {
    viewModelScope.launch { container.settingsRepository.setUiDensity(density) }
  }

  fun setPinnedWidgetHabitId(habitId: Long) {
    viewModelScope.launch {
      container.settingsRepository.setPinnedWidgetHabitId(habitId)
      WidgetRefresher.refreshAll(appContext)
    }
  }

  fun exportFullBackupZip(destinationUri: Uri) {
    viewModelScope.launch {
      isBusy.value = true
      val res = container.backupRestoreManager.exportFullBackupZip(destinationUri)
      isBusy.value = false
      res.fold(
        onSuccess = { _feedbackEvents.emit(BackupFeedbackEvent.BackupSaved) },
        onFailure = {
          _feedbackEvents.emit(BackupFeedbackEvent.Error(it.message ?: "Export error"))
        },
      )
    }
  }

  fun exportRawDatabase(destinationUri: Uri) {
    viewModelScope.launch {
      isBusy.value = true
      val res = container.backupRestoreManager.exportRawDatabase(destinationUri)
      isBusy.value = false
      res.fold(
        onSuccess = { _feedbackEvents.emit(BackupFeedbackEvent.BackupSaved) },
        onFailure = {
          _feedbackEvents.emit(BackupFeedbackEvent.Error(it.message ?: "Export error"))
        },
      )
    }
  }

  fun restoreFromZip(sourceUri: Uri) {
    viewModelScope.launch {
      isBusy.value = true
      val res = container.backupRestoreManager.restoreFullBackupZip(sourceUri)
      isBusy.value = false
      res.fold(
        onSuccess = {
          container.notifyDatabaseRestored()
          WidgetRefresher.refreshAll(appContext)
          _feedbackEvents.emit(BackupFeedbackEvent.RestoreCompleted)
        },
        onFailure = {
          _feedbackEvents.emit(BackupFeedbackEvent.Error(it.message ?: "Restore error"))
        },
      )
    }
  }

  class Factory(
    private val appContext: Context,
    private val container: TapakContainer,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      SettingsViewModel(appContext, container) as T
  }
}
