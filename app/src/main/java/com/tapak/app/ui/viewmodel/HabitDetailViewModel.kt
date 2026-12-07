package com.tapak.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapak.app.TapakContainer
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.local.entity.HabitPhotoEntity
import com.tapak.app.data.media.ExifInspectionResult
import com.tapak.app.data.repository.PendingPhotoSave
import com.tapak.app.domain.habit.StreakHeatmapCalculator
import com.tapak.app.domain.habit.StreakStats
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitDetailUiState(
  val habit: HabitEntity? = null,
  val stats: StreakStats = StreakStats(0, 0, 0, 0, false),
  val consistencyPercent: Int = 0,
  val completedEpochDays: Set<Long> = emptySet(),
  val photos: List<HabitPhotoEntity> = emptyList(),
  val baselinePhoto: HabitPhotoEntity? = null,
  val isLoading: Boolean = true,
)

data class BatchImportDraftItem(
  val uri: Uri,
  val displayName: String,
  val chosenDate: LocalDate,
  val capturedTimestampMillis: Long,
  val hasReliableDateMetadata: Boolean,
  val caption: String = "",
)

sealed interface ReelsRenderState {
  data object Idle : ReelsRenderState
  data class Rendering(val progressPercent: Int) : ReelsRenderState
  data class Ready(val outputFile: File) : ReelsRenderState
  data class Error(val message: String) : ReelsRenderState
}

@OptIn(ExperimentalCoroutinesApi::class)
class HabitDetailViewModel(
  private val habitId: Long,
  private val container: TapakContainer,
) : ViewModel() {

  val uiState: StateFlow<HabitDetailUiState> =
    container.databaseEpoch
      .flatMapLatest {
        container.habitRepository.observeHabit(habitId).map { details ->
          if (details == null) {
            HabitDetailUiState(isLoading = false)
          } else {
            val today = LocalDate.now()
            val sortedPhotos =
              details.photos.sortedWith(
                compareBy({ it.dateEpochDay }, { it.capturedTimestamp })
              )
            val baseline =
              sortedPhotos.firstOrNull { it.isBaseline } ?: sortedPhotos.firstOrNull()
            HabitDetailUiState(
              habit = details.habit,
              stats = StreakHeatmapCalculator.calculateStreaks(details.logs, today),
              consistencyPercent =
                StreakHeatmapCalculator.calculateConsistencyPercent(
                  logs = details.logs,
                  createdAtEpochDay = details.habit.createdAtEpochDay,
                  targetDaysPerWeek = details.habit.targetDaysPerWeek,
                  today = today,
                ),
              completedEpochDays =
                details.logs.filter { it.isCompleted }.map { it.dateEpochDay }.toSet(),
              photos = sortedPhotos,
              baselinePhoto = baseline,
              isLoading = false,
            )
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HabitDetailUiState(),
      )

  private val _batchDrafts = MutableStateFlow<List<BatchImportDraftItem>>(emptyList())
  val batchDrafts: StateFlow<List<BatchImportDraftItem>> = _batchDrafts.asStateFlow()

  private val _isImporting = MutableStateFlow(false)
  val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

  private val _exportedComparisonUri = MutableStateFlow<Uri?>(null)
  val exportedComparisonUri: StateFlow<Uri?> = _exportedComparisonUri.asStateFlow()

  private val _reelsState = MutableStateFlow<ReelsRenderState>(ReelsRenderState.Idle)
  val reelsState: StateFlow<ReelsRenderState> = _reelsState.asStateFlow()

  fun toggleDateCompletion(date: LocalDate) {
    viewModelScope.launch { container.habitRepository.toggleCheckIn(habitId, date) }
  }

  fun inspectSelectedPhotos(uris: List<Uri>) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      _isImporting.value = true
      val inspected: List<ExifInspectionResult> = container.habitRepository.inspectBatchUris(uris)
      val allReliable = inspected.all { it.hasReliableDateMetadata }
      if (allReliable) {
        container.habitRepository.saveBatchPhotos(
          habitId = habitId,
          items =
            inspected.map {
              PendingPhotoSave(
                sourceUri = it.sourceUri,
                targetDate = it.detectedDate,
                capturedTimestampMillis = it.capturedTimestampMillis,
              )
            },
        )
      } else {
        _batchDrafts.value =
          inspected.map {
            BatchImportDraftItem(
              uri = it.sourceUri,
              displayName = it.displayName,
              chosenDate = it.detectedDate,
              capturedTimestampMillis = it.capturedTimestampMillis,
              hasReliableDateMetadata = it.hasReliableDateMetadata,
            )
          }
      }
      _isImporting.value = false
    }
  }

  fun saveSinglePickedPhotoForDate(uri: Uri, targetDate: LocalDate, caption: String = "") {
    viewModelScope.launch {
      _isImporting.value = true
      container.habitRepository.saveBatchPhotos(
        habitId = habitId,
        items =
          listOf(
            PendingPhotoSave(
              sourceUri = uri,
              targetDate = targetDate,
              capturedTimestampMillis = System.currentTimeMillis(),
              caption = caption,
            )
          ),
      )
      _isImporting.value = false
    }
  }

  fun updateDraftDate(index: Int, newDate: LocalDate) {
    val current = _batchDrafts.value.toMutableList()
    if (index in current.indices) {
      current[index] = current[index].copy(chosenDate = newDate)
      _batchDrafts.value = current
    }
  }

  fun updateDraftCaption(index: Int, caption: String) {
    val current = _batchDrafts.value.toMutableList()
    if (index in current.indices) {
      current[index] = current[index].copy(caption = caption)
      _batchDrafts.value = current
    }
  }

  fun confirmBatchDrafts() {
    val drafts = _batchDrafts.value
    if (drafts.isEmpty()) return
    viewModelScope.launch {
      _isImporting.value = true
      container.habitRepository.saveBatchPhotos(
        habitId = habitId,
        items =
          drafts.map {
            PendingPhotoSave(
              sourceUri = it.uri,
              targetDate = it.chosenDate,
              capturedTimestampMillis = it.capturedTimestampMillis,
              caption = it.caption.trim(),
            )
          },
      )
      _batchDrafts.value = emptyList()
      _isImporting.value = false
    }
  }

  fun dismissBatchDrafts() {
    _batchDrafts.value = emptyList()
  }

  fun saveCameraCapture(tempFile: File, targetDate: LocalDate, caption: String) {
    viewModelScope.launch {
      _isImporting.value = true
      container.habitRepository.saveCapturedFilePhoto(habitId, tempFile, targetDate, caption.trim())
      _isImporting.value = false
    }
  }

  fun setBaselinePhoto(photoId: Long) {
    viewModelScope.launch { container.habitRepository.setBaselinePhoto(habitId, photoId) }
  }

  fun updatePhotoCaption(photo: HabitPhotoEntity, caption: String) {
    viewModelScope.launch { container.habitRepository.updatePhotoCaption(photo, caption.trim()) }
  }

  fun deletePhoto(photo: HabitPhotoEntity) {
    viewModelScope.launch { container.habitRepository.deletePhoto(photo) }
  }

  fun exportComparison(
    beforePhoto: HabitPhotoEntity,
    afterPhoto: HabitPhotoEntity,
    splitFraction: Float,
    watermarkTitle: String,
  ) {
    val state = uiState.value
    val title = state.habit?.title ?: "Tapak"
    val baselineEpoch = state.baselinePhoto?.dateEpochDay ?: beforePhoto.dateEpochDay
    viewModelScope.launch {
      val result =
        container.comparisonExporter.exportSplitComparisonPng(
          habitTitle = title,
          beforePhoto = beforePhoto,
          afterPhoto = afterPhoto,
          baselineEpochDay = baselineEpoch,
          splitFraction = splitFraction,
          watermarkTitle = watermarkTitle,
        )
      result.onSuccess { uri -> _exportedComparisonUri.value = uri }
    }
  }

  fun clearExportedComparison() {
    _exportedComparisonUri.value = null
  }

  fun generateReels(
    startEpochDay: Long,
    endEpochDay: Long,
    secondsPerPhoto: Float,
    dayPrefix: String,
  ) {
    val state = uiState.value
    val title = state.habit?.title ?: "Tapak"
    val baselineEpoch = state.baselinePhoto?.dateEpochDay ?: startEpochDay
    val filtered =
      state.photos.filter { it.dateEpochDay in startEpochDay..endEpochDay }
    if (filtered.isEmpty()) {
      _reelsState.value = ReelsRenderState.Error("No photos in selected date range")
      return
    }
    viewModelScope.launch {
      _reelsState.value = ReelsRenderState.Rendering(0)
      val res =
        container.timelapseReelsEncoder.encodeTimelapseMp4(
          habitTitle = title,
          photos = filtered,
          baselineEpochDay = baselineEpoch,
          secondsPerPhoto = secondsPerPhoto,
          dayPrefix = dayPrefix,
          onProgress = { pct -> _reelsState.value = ReelsRenderState.Rendering(pct) },
        )
      _reelsState.value =
        res.fold(
          onSuccess = { ReelsRenderState.Ready(it) },
          onFailure = { ReelsRenderState.Error(it.message ?: "Encoding failed") },
        )
    }
  }

  fun resetReelsState() {
    _reelsState.value = ReelsRenderState.Idle
  }

  class Factory(
    private val habitId: Long,
    private val container: TapakContainer,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      HabitDetailViewModel(habitId, container) as T
  }
}
