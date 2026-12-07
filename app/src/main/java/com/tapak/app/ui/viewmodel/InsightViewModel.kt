package com.tapak.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapak.app.TapakContainer
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.domain.habit.InsightCalculator
import com.tapak.app.domain.habit.InsightRange
import com.tapak.app.domain.habit.InsightSnapshot
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InsightUiState(
  val activeHabits: List<HabitEntity> = emptyList(),
  val selectedHabitId: Long? = null,
  val range: InsightRange = InsightRange.MONTH_30,
  val snapshot: InsightSnapshot =
    InsightSnapshot(
      consistencyPoints = emptyList(),
      currentConsistencyPct = 0,
      progressMetricPoints = emptyList(),
      latestMetricLabel = "0",
      metricUsesParsedValue = false,
      heatmapCells = emptyList(),
      bestStreak = 0,
      currentStreak = 0,
      weeklyCompletedCount = 0,
      totalCheckIns = 0,
      completedTasksCount = 0,
      totalProgressPhotos = 0,
    ),
)

@OptIn(ExperimentalCoroutinesApi::class)
class InsightViewModel(private val container: TapakContainer) : ViewModel() {

  private val selectedHabitId = MutableStateFlow<Long?>(null)
  private val selectedRange = MutableStateFlow(InsightRange.MONTH_30)

  val uiState: StateFlow<InsightUiState> =
    container.databaseEpoch
      .flatMapLatest {
        val habitsFlow = container.habitRepository.observeActiveHabits()
        val logsFlow = container.habitRepository.observeAllLogs()
        val photosFlow = container.habitRepository.observeAllPhotos()
        val todosFlow = container.todoRepository.observeAllTodos()

        combine(
          combine(habitsFlow, logsFlow, photosFlow, todosFlow) { habits, logs, photos, todos ->
            Tuple4(habits.map { it.habit }, logs, photos, todos)
          },
          selectedHabitId,
          selectedRange,
        ) { data, habitId, range ->
          val validId =
            if (habitId != null && data.habits.any { it.id == habitId }) habitId else null
          val snapshot =
            InsightCalculator.compute(
              habits = data.habits,
              logs = data.logs,
              photos = data.photos,
              todos = data.todos,
              selectedHabitId = validId,
              range = range,
            )
          InsightUiState(
            activeHabits = data.habits,
            selectedHabitId = validId,
            range = range,
            snapshot = snapshot,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InsightUiState(),
      )

  fun selectHabitScope(habitId: Long?) {
    selectedHabitId.value = habitId
  }

  fun selectRange(range: InsightRange) {
    selectedRange.value = range
  }

  fun toggleBackfillDate(date: LocalDate): Long? {
    if (date.isAfter(LocalDate.now())) return null
    val state = uiState.value
    val dateEpoch = date.toEpochDay()
    val targetHabit =
      if (state.selectedHabitId != null) {
        state.activeHabits.firstOrNull {
          it.id == state.selectedHabitId && dateEpoch >= it.createdAtEpochDay
        }
      } else {
        state.activeHabits.firstOrNull { dateEpoch >= it.createdAtEpochDay }
      } ?: return null
    viewModelScope.launch { container.habitRepository.toggleCheckIn(targetHabit.id, date) }
    return targetHabit.id
  }

  private data class Tuple4<A, B, C, D>(
    val habits: A,
    val logs: B,
    val photos: C,
    val todos: D,
  )

  class Factory(private val container: TapakContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = InsightViewModel(container) as T
  }
}
