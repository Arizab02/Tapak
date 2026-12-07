package com.tapak.app

import android.app.Application
import com.tapak.app.data.backup.BackupRestoreManager
import com.tapak.app.data.local.TapakDatabase
import com.tapak.app.data.media.ComparisonImageExporter
import com.tapak.app.data.media.ProgressPhotoStorageManager
import com.tapak.app.data.media.TimelapseReelsEncoder
import com.tapak.app.data.preferences.SettingsRepository
import com.tapak.app.data.repository.HabitRepository
import com.tapak.app.data.repository.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TapakContainer(private val application: Application) {

  private val _databaseEpoch = MutableStateFlow(0)
  val databaseEpoch: StateFlow<Int> = _databaseEpoch.asStateFlow()

  val settingsRepository by lazy { SettingsRepository(application) }

  val storageManager by lazy { ProgressPhotoStorageManager(application) }

  val database: TapakDatabase
    get() = TapakDatabase.getInstance(application)

  val habitRepository: HabitRepository
    get() =
      HabitRepository(
        context = application,
        habitDao = database.habitDao(),
        photoDao = database.habitPhotoDao(),
        storageManager = storageManager,
      )

  val todoRepository: TodoRepository
    get() =
      TodoRepository(
        context = application,
        todoDao = database.todoDao(),
      )

  val backupRestoreManager by lazy {
    BackupRestoreManager(
      context = application,
      settingsRepository = settingsRepository,
      storageManager = storageManager,
    )
  }

  val comparisonExporter by lazy { ComparisonImageExporter(application) }

  val timelapseReelsEncoder by lazy { TimelapseReelsEncoder(application) }

  fun notifyDatabaseRestored() {
    _databaseEpoch.value += 1
  }
}

class TapakApplication : Application() {
  lateinit var container: TapakContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = TapakContainer(this)
  }
}
