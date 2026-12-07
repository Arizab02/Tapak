package com.tapak.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tapak.app.TapakContainer
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.local.entity.HabitWithDetails
import com.tapak.app.domain.habit.StreakHeatmapCalculator
import com.tapak.app.domain.habit.StreakStats
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeekDayCell(
  val date: LocalDate,
  val dayOfWeek: DayOfWeek,
  val isCompleted: Boolean,
  val isFuture: Boolean,
  val isBeforeStart: Boolean = false,
)

data class HabitItemUi(
  val entity: HabitEntity,
  val stats: StreakStats,
  val currentWeekDays: List<WeekDayCell>,
  val photoCount: Int,
  val latestPhotoPath: String?,
)

data class HabitsUiState(
  val activeHabits: List<HabitItemUi> = emptyList(),
  val archivedHabits: List<HabitEntity> = emptyList(),
  val completedTodayCount: Int = 0,
  val totalActiveCount: Int = 0,
  val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HabitsViewModel(private val container: TapakContainer) : ViewModel() {

  val uiState: StateFlow<HabitsUiState> =
    container.databaseEpoch
      .flatMapLatest {
        val repo = container.habitRepository
        val today = LocalDate.now()
        combine(
          repo.observeActiveHabits(),
          repo.observeArchivedHabits(),
        ) { active, archived ->
          val todayEpoch = today.toEpochDay()
          val habitItems = active.map { details -> details.toHabitItemUi(today) }
          val doneToday =
            active.count { details ->
              details.logs.any { it.dateEpochDay == todayEpoch && it.isCompleted }
            }
          HabitsUiState(
            activeHabits = habitItems,
            archivedHabits = archived.map { it.habit },
            completedTodayCount = doneToday,
            totalActiveCount = active.size,
            isLoading = false,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HabitsUiState(),
      )

  fun toggleCheckIn(habitId: Long, date: LocalDate = LocalDate.now()) {
    viewModelScope.launch { container.habitRepository.toggleCheckIn(habitId, date) }
  }

  fun saveHabit(
    existingHabit: HabitEntity?,
    title: String,
    description: String,
    iconName: String,
    colorHex: String,
    hasVisualTracking: Boolean,
    targetDaysPerWeek: Int,
    createdAtEpochDay: Long? = null,
  ) {
    val trimmed = title.trim()
    if (trimmed.isEmpty()) return
    val maxTodayEpoch = LocalDate.now().toEpochDay()
    val resolvedStartEpoch =
      (createdAtEpochDay ?: existingHabit?.createdAtEpochDay ?: maxTodayEpoch)
        .coerceAtMost(maxTodayEpoch)
    viewModelScope.launch {
      val entity =
        existingHabit?.copy(
          title = trimmed,
          description = description.trim(),
          iconName = iconName,
          colorHex = colorHex,
          hasVisualTracking = hasVisualTracking,
          targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7),
          createdAtEpochDay = resolvedStartEpoch,
        )
          ?: HabitEntity(
            title = trimmed,
            description = description.trim(),
            iconName = iconName,
            colorHex = colorHex,
            hasVisualTracking = hasVisualTracking,
            targetDaysPerWeek = targetDaysPerWeek.coerceIn(1, 7),
            createdAtEpochDay = resolvedStartEpoch,
            isArchived = false,
          )
      container.habitRepository.saveHabit(entity)
    }
  }

  fun setArchived(habitId: Long, archived: Boolean) {
    viewModelScope.launch { container.habitRepository.setArchived(habitId, archived) }
  }

  fun deleteHabit(habit: HabitEntity) {
    viewModelScope.launch { container.habitRepository.deleteHabit(habit) }
  }

  private fun HabitWithDetails.toHabitItemUi(today: LocalDate): HabitItemUi {
    val stats = StreakHeatmapCalculator.calculateStreaks(logs, today)
    val completedEpochs = logs.filter { it.isCompleted }.map { it.dateEpochDay }.toSet()
    val sundayStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val weekDays =
      (0L..6L).map { offset ->
        val date = sundayStart.plusDays(offset)
        val beforeStart = date.toEpochDay() < habit.createdAtEpochDay
        val isFuture = date.isAfter(today)
        WeekDayCell(
          date = date,
          dayOfWeek = date.dayOfWeek,
          isCompleted = !isFuture && !beforeStart && date.toEpochDay() in completedEpochs,
          isFuture = isFuture,
          isBeforeStart = beforeStart,
        )
      }
    val latestPhoto = photos.maxByOrNull { it.dateEpochDay }?.localFilePath
    return HabitItemUi(
      entity = habit,
      stats = stats,
      currentWeekDays = weekDays,
      photoCount = photos.size,
      latestPhotoPath = latestPhoto,
    )
  }

  class Factory(private val container: TapakContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = HabitsViewModel(container) as T
  }
}
