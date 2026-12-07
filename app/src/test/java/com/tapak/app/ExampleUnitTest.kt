package com.tapak.app

import com.tapak.app.data.local.converter.TapakTypeConverters
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.local.entity.HabitLogEntity
import com.tapak.app.data.local.entity.HabitPhotoEntity
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.domain.habit.InsightCalculator
import com.tapak.app.domain.habit.InsightRange
import com.tapak.app.domain.habit.StreakHeatmapCalculator
import com.tapak.app.domain.todo.RecurrenceRangeEngine
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun recurrenceRangeEngine_wrapsWeekAndRespectsEndBound() {
    val friday = LocalDate.of(2026, 4, 10) // Friday
    val maskMonFri = RecurrenceRangeEngine.MON_BIT or RecurrenceRangeEngine.FRI_BIT
    val startEpoch = LocalDate.of(2026, 4, 1).toEpochDay()
    val endEpoch = LocalDate.of(2026, 4, 15).toEpochDay()

    val nextMon =
      RecurrenceRangeEngine.computeNextDueDate(
        currentDueDate = friday,
        repeatWeekdaysMask = maskMonFri,
        startEpochDay = startEpoch,
        endEpochDay = endEpoch,
        referenceToday = friday,
      )
    assertEquals(LocalDate.of(2026, 4, 13), nextMon)

    val expiredAfterEnd =
      RecurrenceRangeEngine.computeNextDueDate(
        currentDueDate = LocalDate.of(2026, 4, 13),
        repeatWeekdaysMask = maskMonFri,
        startEpochDay = startEpoch,
        endEpochDay = endEpoch,
        referenceToday = LocalDate.of(2026, 4, 13),
      )
    assertNull(expiredAfterEnd)
  }

  @Test
  fun recurrenceRangeEngine_bitMaskRoundTrip() {
    val days = setOf(DayOfWeek.SUNDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY)
    val mask = RecurrenceRangeEngine.daySetToMask(days)
    assertTrue(RecurrenceRangeEngine.isDaySelected(mask, DayOfWeek.SUNDAY))
    assertFalse(RecurrenceRangeEngine.isDaySelected(mask, DayOfWeek.MONDAY))
    assertEquals(days, RecurrenceRangeEngine.maskToDaySet(mask))
  }

  @Test
  fun streakHeatmapCalculator_computesStreaksAndConsistency() {
    val today = LocalDate.of(2026, 4, 10)
    val logs =
      listOf(
        HabitLogEntity(habitId = 1L, dateEpochDay = today.minusDays(5).toEpochDay(), isCompleted = true),
        HabitLogEntity(habitId = 1L, dateEpochDay = today.minusDays(4).toEpochDay(), isCompleted = true),
        HabitLogEntity(habitId = 1L, dateEpochDay = today.minusDays(2).toEpochDay(), isCompleted = true),
        HabitLogEntity(habitId = 1L, dateEpochDay = today.minusDays(1).toEpochDay(), isCompleted = true),
        HabitLogEntity(habitId = 1L, dateEpochDay = today.toEpochDay(), isCompleted = true),
      )

    val stats = StreakHeatmapCalculator.calculateStreaks(logs, today)
    assertEquals(3, stats.currentStreak)
    assertEquals(3, stats.longestStreak)
    assertTrue(stats.isCompletedToday)
    assertEquals(5, stats.totalCompletions)

    val consistency =
      StreakHeatmapCalculator.calculateConsistencyPercent(
        logs = logs,
        createdAtEpochDay = today.minusDays(6).toEpochDay(),
        targetDaysPerWeek = 5,
        today = today,
      )
    assertEquals(100, consistency)
  }

  @Test
  fun insightCalculator_parsesCaptionMetricAndFallsBackToPhotoCount() {
    val today = LocalDate.of(2026, 4, 10)
    val habit =
      HabitEntity(
        id = 1L,
        title = "Bodyweight",
        hasVisualTracking = true,
        targetDaysPerWeek = 7,
        createdAtEpochDay = today.minusDays(6).toEpochDay(),
      )
    val logs =
      listOf(
        HabitLogEntity(habitId = 1L, dateEpochDay = today.minusDays(1).toEpochDay(), isCompleted = true),
        HabitLogEntity(habitId = 1L, dateEpochDay = today.toEpochDay(), isCompleted = true),
      )
    val photosWithMetric =
      listOf(
        HabitPhotoEntity(
          id = 1L,
          habitId = 1L,
          dateEpochDay = today.minusDays(2).toEpochDay(),
          localFilePath = "/tmp/a.jpg",
          isBaseline = true,
          caption = "Start 70.2 kg",
          capturedTimestamp = 1L,
        ),
        HabitPhotoEntity(
          id = 2L,
          habitId = 1L,
          dateEpochDay = today.toEpochDay(),
          localFilePath = "/tmp/b.jpg",
          isBaseline = false,
          caption = "Today 68.5 kg",
          capturedTimestamp = 2L,
        ),
      )
    val todos =
      listOf(
        TodoEntity(id = 1L, title = "Done", dueDateEpochDay = today.toEpochDay(), status = TodoStatus.SUCCESS),
        TodoEntity(id = 2L, title = "Pending", dueDateEpochDay = today.toEpochDay(), status = TodoStatus.TO_DO),
      )

    val parsedInsight =
      InsightCalculator.compute(
        habits = listOf(habit),
        logs = logs,
        photos = photosWithMetric,
        todos = todos,
        selectedHabitId = 1L,
        range = InsightRange.WEEK,
        today = today,
      )
    assertTrue(parsedInsight.metricUsesParsedValue)
    assertEquals("68.5", parsedInsight.latestMetricLabel)
    assertEquals(1, parsedInsight.completedTasksCount)
    assertEquals(84, parsedInsight.heatmapCells.size)

    val photosWithoutMetric =
      photosWithMetric.map { it.copy(caption = "Morning lighting") }
    val fallbackInsight =
      InsightCalculator.compute(
        habits = listOf(habit),
        logs = logs,
        photos = photosWithoutMetric,
        todos = todos,
        selectedHabitId = 1L,
        range = InsightRange.WEEK,
        today = today,
      )
    assertFalse(fallbackInsight.metricUsesParsedValue)
    assertEquals("2", fallbackInsight.latestMetricLabel)
  }

  @Test
  fun tapakTypeConverters_mapsLegacyStatusesToFiveStateModel() {
    val converters = TapakTypeConverters()
    assertEquals(TodoStatus.TO_DO, converters.toTodoStatus("PLANNING"))
    assertEquals(TodoStatus.TO_DO, converters.toTodoStatus("PENDING"))
    assertEquals(TodoStatus.TO_DO, converters.toTodoStatus("ATTEMPTING"))
    assertEquals(TodoStatus.TO_DO, converters.toTodoStatus("QUEUED"))
    assertEquals(TodoStatus.ON_GOING, converters.toTodoStatus("ON_GOING"))
    assertEquals(TodoStatus.SUCCESS, converters.toTodoStatus("SUCCESS"))
    assertEquals(TodoStatus.FAILED, converters.toTodoStatus("FAILED"))
    assertEquals(TodoStatus.SKIPPED, converters.toTodoStatus("SKIPPED"))
  }
}
