package com.tapak.app.domain.habit

import com.tapak.app.data.local.entity.HabitLogEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class StreakStats(
  val currentStreak: Int,
  val longestStreak: Int,
  val totalCompletions: Int,
  val completionsThisWeek: Int,
  val isCompletedToday: Boolean,
)

data class HeatmapCell(
  val date: LocalDate,
  val completedCount: Int,
  val intensity: Float,
)

object StreakHeatmapCalculator {

  fun calculateStreaks(
    logs: List<HabitLogEntity>,
    today: LocalDate = LocalDate.now(),
  ): StreakStats {
    val completedDays =
      logs.filter { it.isCompleted }.map { it.dateEpochDay }.toSortedSet()

    val todayEpoch = today.toEpochDay()
    val isCompletedToday = todayEpoch in completedDays

    var currentStreak = 0
    var cursorEpoch = if (isCompletedToday) todayEpoch else todayEpoch - 1L
    while (cursorEpoch in completedDays) {
      currentStreak++
      cursorEpoch--
    }

    var longestStreak = 0
    var running = 0
    var previousDay: Long? = null
    for (day in completedDays) {
      if (previousDay == null || day == previousDay + 1L) {
        running++
      } else {
        running = 1
      }
      if (running > longestStreak) longestStreak = running
      previousDay = day
    }

    val startOfWeek = today.minusDays((today.dayOfWeek.value - 1).toLong()).toEpochDay()
    val completionsThisWeek = completedDays.count { it in startOfWeek..todayEpoch }

    return StreakStats(
      currentStreak = currentStreak,
      longestStreak = longestStreak,
      totalCompletions = completedDays.size,
      completionsThisWeek = completionsThisWeek,
      isCompletedToday = isCompletedToday,
    )
  }

  fun calculateConsistencyPercent(
    logs: List<HabitLogEntity>,
    createdAtEpochDay: Long,
    targetDaysPerWeek: Int = 7,
    today: LocalDate = LocalDate.now(),
  ): Int {
    val todayEpoch = today.toEpochDay()
    val thirtyDaysAgoEpoch = today.minusDays(29).toEpochDay()
    val effectiveStartEpoch = maxOf(createdAtEpochDay, thirtyDaysAgoEpoch).coerceAtMost(todayEpoch)
    val effectiveStartDate = LocalDate.ofEpochDay(effectiveStartEpoch)
    val totalEligibleDays =
      (ChronoUnit.DAYS.between(effectiveStartDate, today).toInt() + 1).coerceAtLeast(1)
    val completedDays =
      logs
        .filter { it.isCompleted && it.dateEpochDay in effectiveStartEpoch..todayEpoch }
        .map { it.dateEpochDay }
        .distinct()
        .size
    return ((completedDays.toFloat() / totalEligibleDays.toFloat()) * 100f)
      .roundToInt()
      .coerceIn(0, 100)
  }

  fun buildSingleHabitHeatmap(
    logs: List<HabitLogEntity>,
    weeks: Int = 12,
    today: LocalDate = LocalDate.now(),
  ): List<HeatmapCell> {
    val completedDays = logs.filter { it.isCompleted }.map { it.dateEpochDay }.toSet()
    val totalDays = weeks * 7
    val endOfGrid = today.plusDays((7 - today.dayOfWeek.value).toLong())
    val startOfGrid = endOfGrid.minusDays((totalDays - 1).toLong())

    return (0 until totalDays).map { index ->
      val date = startOfGrid.plusDays(index.toLong())
      val done = date.toEpochDay() in completedDays && !date.isAfter(today)
      HeatmapCell(
        date = date,
        completedCount = if (done) 1 else 0,
        intensity = if (done) 1f else 0f,
      )
    }
  }

  fun buildCombinedHeatmap(
    logs: List<HabitLogEntity>,
    activeHabitCount: Int,
    weeks: Int = 12,
    today: LocalDate = LocalDate.now(),
  ): List<HeatmapCell> {
    val countsByDay =
      logs.filter { it.isCompleted }.groupingBy { it.dateEpochDay }.eachCount()
    val maxCount = maxOf(activeHabitCount, countsByDay.values.maxOrNull() ?: 1, 1)
    val totalDays = weeks * 7
    val endOfGrid = today.plusDays((7 - today.dayOfWeek.value).toLong())
    val startOfGrid = endOfGrid.minusDays((totalDays - 1).toLong())

    return (0 until totalDays).map { index ->
      val date = startOfGrid.plusDays(index.toLong())
      val count = if (date.isAfter(today)) 0 else countsByDay[date.toEpochDay()] ?: 0
      HeatmapCell(
        date = date,
        completedCount = count,
        intensity = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f),
      )
    }
  }
}
