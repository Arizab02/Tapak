package com.tapak.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.tapak.app.data.local.converter.TapakTypeConverters
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.local.entity.HabitLogEntity
import com.tapak.app.data.local.entity.HabitPhotoEntity
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.data.preferences.CornerStyle
import com.tapak.app.domain.habit.InsightCalculator
import com.tapak.app.domain.habit.InsightRange
import com.tapak.app.domain.habit.StreakHeatmapCalculator
import com.tapak.app.domain.todo.RecurrenceRangeEngine
import com.tapak.app.ui.theme.buildShapes
import com.tapak.app.ui.theme.cornerTokensFor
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

    // Started 6 days ago -> 7 total eligible days, 5 logs completed => 71%
    val consistency7Days =
      StreakHeatmapCalculator.calculateConsistencyPercent(
        logs = logs,
        createdAtEpochDay = today.minusDays(6).toEpochDay(),
        today = today,
      )
    assertEquals(71, consistency7Days)

    // Pre-start logs are ignored if habit starts only 2 days ago (3 eligible days, 3 logs)
    val consistencyStarted2DaysAgo =
      StreakHeatmapCalculator.calculateConsistencyPercent(
        logs = logs,
        createdAtEpochDay = today.minusDays(2).toEpochDay(),
        today = today,
      )
    assertEquals(100, consistencyStarted2DaysAgo)

    // Started 60 days ago caps window at 30 eligible days (5 / 30 = 17%)
    val consistency30DayWindow =
      StreakHeatmapCalculator.calculateConsistencyPercent(
        logs = logs,
        createdAtEpochDay = today.minusDays(60).toEpochDay(),
        today = today,
      )
    assertEquals(17, consistency30DayWindow)

    // Started today without log => 0%, with log => 100%
    assertEquals(
      0,
      StreakHeatmapCalculator.calculateConsistencyPercent(
        logs = emptyList(),
        createdAtEpochDay = today.toEpochDay(),
        today = today,
      ),
    )
  }

  @Test
  fun insightCalculator_parsesCaptionMetricAndFallsBackToPhotoCount() {
    val today = LocalDate.of(2026, 4, 10)
    val startDate = today.minusDays(6)
    val habit =
      HabitEntity(
        id = 1L,
        title = "Bodyweight",
        hasVisualTracking = true,
        targetDaysPerWeek = 7,
        createdAtEpochDay = startDate.toEpochDay(),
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
    assertEquals(startDate, parsedInsight.minEligibleDate)
    assertEquals(29, parsedInsight.currentConsistencyPct) // 2 / 7 = 28.57 -> 29%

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

  @Test
  fun cornerStyle_producesContrastingShapeTokens() {
    val crisp = cornerTokensFor(CornerStyle.CRISP)
    assertEquals(2.dp, crisp.extraSmall)
    assertEquals(4.dp, crisp.small)
    assertEquals(6.dp, crisp.medium)
    assertEquals(8.dp, crisp.large)
    assertEquals(10.dp, crisp.extraLarge)

    val standard = cornerTokensFor(CornerStyle.STANDARD_M3)
    assertEquals(4.dp, standard.extraSmall)
    assertEquals(8.dp, standard.small)
    assertEquals(12.dp, standard.medium)
    assertEquals(16.dp, standard.large)
    assertEquals(20.dp, standard.extraLarge)

    val expressive = cornerTokensFor(CornerStyle.EXPRESSIVE)
    assertEquals(8.dp, expressive.extraSmall)
    assertEquals(14.dp, expressive.small)
    assertEquals(20.dp, expressive.medium)
    assertEquals(28.dp, expressive.large)
    assertEquals(32.dp, expressive.extraLarge)

    val crispShapes = buildShapes(CornerStyle.CRISP)
    assertEquals(RoundedCornerShape(8.dp), crispShapes.large)
    val expressiveShapes = buildShapes(CornerStyle.EXPRESSIVE)
    assertEquals(RoundedCornerShape(32.dp), expressiveShapes.extraLarge)
  }
}
