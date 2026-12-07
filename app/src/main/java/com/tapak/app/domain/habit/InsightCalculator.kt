package com.tapak.app.domain.habit

import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.local.entity.HabitLogEntity
import com.tapak.app.data.local.entity.HabitPhotoEntity
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.TodoStatus
import java.time.LocalDate
import kotlin.math.roundToInt

enum class InsightRange(val windowDays: Int?) {
  WEEK(7),
  MONTH_30(30),
  ALL_TIME(null),
}

data class SparklinePoint(
  val date: LocalDate,
  val value: Float,
)

data class InsightSnapshot(
  val consistencyPoints: List<SparklinePoint>,
  val currentConsistencyPct: Int,
  val progressMetricPoints: List<SparklinePoint>,
  val latestMetricLabel: String,
  val metricUsesParsedValue: Boolean,
  val heatmapCells: List<HeatmapCell>,
  val minEligibleDate: LocalDate? = null,
  val bestStreak: Int,
  val currentStreak: Int,
  val weeklyCompletedCount: Int,
  val totalCheckIns: Int,
  val completedTasksCount: Int,
  val totalProgressPhotos: Int,
)

object InsightCalculator {

  private val numericRegex = Regex("""[-+]?\d+(?:[.,]\d+)?""")

  fun parseNumericMetric(text: String): Float? {
    if (text.isBlank()) return null
    val match = numericRegex.find(text) ?: return null
    return match.value.replace(',', '.').toFloatOrNull()
  }

  fun compute(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    photos: List<HabitPhotoEntity>,
    todos: List<TodoEntity>,
    selectedHabitId: Long?,
    range: InsightRange,
    today: LocalDate = LocalDate.now(),
  ): InsightSnapshot {
    val activeHabits = habits.filter { !it.isArchived }
    val scopedHabits =
      if (selectedHabitId == null) activeHabits
      else activeHabits.filter { it.id == selectedHabitId }

    val scopedHabitIds = scopedHabits.map { it.id }.toSet()
    val scopedLogs =
      if (selectedHabitId == null) logs.filter { it.habitId in scopedHabitIds }
      else logs.filter { it.habitId == selectedHabitId }

    val scopedPhotos =
      if (selectedHabitId == null) photos.filter { it.habitId in scopedHabitIds }
      else photos.filter { it.habitId == selectedHabitId }

    val todayEpoch = today.toEpochDay()
    val earliestHabitStartEpoch = scopedHabits.minOfOrNull { it.createdAtEpochDay }
    val minEligibleDate = earliestHabitStartEpoch?.let(LocalDate::ofEpochDay)
    val earliestActivity = earliestHabitStartEpoch ?: todayEpoch

    val effectiveDays =
      when (range.windowDays) {
        null -> (todayEpoch - earliestActivity + 1L).coerceIn(7L, 90L).toInt()
        else -> range.windowDays
      }
    val startEpoch = todayEpoch - effectiveDays + 1L

    val completedHabitIdsByDay =
      scopedLogs
        .filter { it.isCompleted && it.dateEpochDay in startEpoch..todayEpoch }
        .groupBy { it.dateEpochDay }
        .mapValues { (_, list) -> list.map { it.habitId }.distinct().toSet() }

    val consistencyPoints =
      (0 until effectiveDays).map { idx ->
        val date = LocalDate.ofEpochDay(startEpoch + idx)
        val dayEpoch = date.toEpochDay()
        val activeOnDay = scopedHabits.filter { it.createdAtEpochDay <= dayEpoch }
        val pct =
          if (activeOnDay.isEmpty()) {
            0f
          } else {
            val doneIds = completedHabitIdsByDay[dayEpoch].orEmpty()
            val doneCount = activeOnDay.count { it.id in doneIds }
            ((doneCount.toFloat() / activeOnDay.size.toFloat()) * 100f).coerceIn(0f, 100f)
          }
        SparklinePoint(date = date, value = pct)
      }

    var totalEligibleHabitDays = 0L
    var totalCompletedHabitDays = 0L
    scopedHabits.forEach { habit ->
      val hStart = maxOf(habit.createdAtEpochDay, startEpoch).coerceAtMost(todayEpoch + 1L)
      if (hStart <= todayEpoch) {
        totalEligibleHabitDays += (todayEpoch - hStart + 1L)
        val doneDaysForHabit =
          scopedLogs
            .filter {
              it.habitId == habit.id && it.isCompleted && it.dateEpochDay in hStart..todayEpoch
            }
            .map { it.dateEpochDay }
            .distinct()
            .size
        totalCompletedHabitDays += doneDaysForHabit
      }
    }
    val avgConsistency =
      if (totalEligibleHabitDays <= 0L) 0
      else ((totalCompletedHabitDays.toFloat() / totalEligibleHabitDays.toFloat()) * 100f)
        .roundToInt()
        .coerceIn(0, 100)

    // Progress metric: try auto-parsing numbers from captions/notes in range, fallback to daily photo counts
    val parsedByDay = linkedMapOf<Long, MutableList<Float>>()
    scopedPhotos
      .filter { it.dateEpochDay in startEpoch..todayEpoch }
      .forEach { photo ->
        parseNumericMetric(photo.caption)?.let { num ->
          parsedByDay.getOrPut(photo.dateEpochDay) { mutableListOf() }.add(num)
        }
      }
    scopedLogs
      .filter { it.dateEpochDay in startEpoch..todayEpoch }
      .forEach { log ->
        parseNumericMetric(log.note)?.let { num ->
          parsedByDay.getOrPut(log.dateEpochDay) { mutableListOf() }.add(num)
        }
      }

    val metricUsesParsed = parsedByDay.isNotEmpty()
    val progressMetricPoints: List<SparklinePoint>
    val latestMetricLabel: String

    if (metricUsesParsed) {
      var lastKnown = parsedByDay.entries.minByOrNull { it.key }?.value?.lastOrNull() ?: 0f
      progressMetricPoints =
        (0 until effectiveDays).map { idx ->
          val date = LocalDate.ofEpochDay(startEpoch + idx)
          val values = parsedByDay[date.toEpochDay()]
          if (!values.isNullOrEmpty()) {
            lastKnown = values.last()
          }
          SparklinePoint(date = date, value = lastKnown)
        }
      val latest = parsedByDay.maxByOrNull { it.key }?.value?.lastOrNull() ?: lastKnown
      latestMetricLabel =
        if (latest % 1f == 0f) latest.toInt().toString()
        else String.format("%.1f", latest)
    } else {
      val photoCountsByDay =
        scopedPhotos
          .filter { it.dateEpochDay in startEpoch..todayEpoch }
          .groupingBy { it.dateEpochDay }
          .eachCount()
      progressMetricPoints =
        (0 until effectiveDays).map { idx ->
          val date = LocalDate.ofEpochDay(startEpoch + idx)
          SparklinePoint(date = date, value = (photoCountsByDay[date.toEpochDay()] ?: 0).toFloat())
        }
      val totalInRange = photoCountsByDay.values.sum()
      latestMetricLabel = "$totalInRange"
    }

    val habitStartMap = scopedHabits.associate { it.id to it.createdAtEpochDay }
    val eligibleHeatmapLogs =
      scopedLogs.filter { log ->
        val start = habitStartMap[log.habitId] ?: Long.MIN_VALUE
        log.dateEpochDay >= start
      }

    val heatmapCells =
      if (selectedHabitId != null) {
        StreakHeatmapCalculator.buildSingleHabitHeatmap(
          logs = eligibleHeatmapLogs,
          weeks = 12,
          today = today,
        )
      } else {
        StreakHeatmapCalculator.buildCombinedHeatmap(
          logs = eligibleHeatmapLogs,
          activeHabitCount = maxOf(scopedHabits.size, 1),
          weeks = 12,
          today = today,
        )
      }

    val perHabitStats =
      if (selectedHabitId != null) {
        listOf(StreakHeatmapCalculator.calculateStreaks(scopedLogs, today))
      } else {
        scopedHabits.map { h ->
          StreakHeatmapCalculator.calculateStreaks(
            scopedLogs.filter { it.habitId == h.id },
            today,
          )
        }
      }

    val bestStreak = perHabitStats.maxOfOrNull { it.longestStreak } ?: 0
    val currentStreak = perHabitStats.maxOfOrNull { it.currentStreak } ?: 0

    val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong()).toEpochDay()
    val weeklyCompletedCount =
      scopedLogs.count { it.isCompleted && it.dateEpochDay in weekStart..todayEpoch }
    val totalCheckIns = scopedLogs.count { it.isCompleted }
    val completedTasksCount = todos.count { it.status == TodoStatus.SUCCESS }

    return InsightSnapshot(
      consistencyPoints = consistencyPoints,
      currentConsistencyPct = avgConsistency,
      progressMetricPoints = progressMetricPoints,
      latestMetricLabel = latestMetricLabel,
      metricUsesParsedValue = metricUsesParsed,
      heatmapCells = heatmapCells,
      minEligibleDate = minEligibleDate,
      bestStreak = bestStreak,
      currentStreak = currentStreak,
      weeklyCompletedCount = weeklyCompletedCount,
      totalCheckIns = totalCheckIns,
      completedTasksCount = completedTasksCount,
      totalProgressPhotos = scopedPhotos.size,
    )
  }
}
