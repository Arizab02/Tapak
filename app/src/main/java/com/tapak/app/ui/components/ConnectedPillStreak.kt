package com.tapak.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.LocalTapakCornerTokens
import com.tapak.app.ui.theme.M3ColorGenerator
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.viewmodel.WeekDayCell
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * 7-day SUN–SAT Connected Pill Streak Row for Habit Cards.
 * Adjacent completed days merge horizontally into one continuous pill capsule.
 */
@Composable
fun ConnectedPillWeekStrip(
  days: List<WeekDayCell>,
  accentColor: Color,
  onDayClick: (LocalDate) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val haptics = LocalHapticFeedback.current
  val cornerTokens = LocalTapakCornerTokens.current
  val today = LocalDate.now()

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    days.forEachIndexed { index, cell ->
      val isLocked = cell.isFuture || cell.isBeforeStart
      val isDone = cell.isCompleted && !isLocked
      val prevCompleted =
        index > 0 &&
          days[index - 1].isCompleted &&
          !days[index - 1].isFuture &&
          !days[index - 1].isBeforeStart
      val nextCompleted =
        index < days.lastIndex &&
          days[index + 1].isCompleted &&
          !days[index + 1].isFuture &&
          !days[index + 1].isBeforeStart

      val outerCap = cornerTokens.small
      val topStart = if (isDone && prevCompleted) 0.dp else outerCap
      val bottomStart = if (isDone && prevCompleted) 0.dp else outerCap
      val topEnd = if (isDone && nextCompleted) 0.dp else outerCap
      val bottomEnd = if (isDone && nextCompleted) 0.dp else outerCap

      val pillShape =
        RoundedCornerShape(
          topStart = topStart,
          bottomStart = bottomStart,
          topEnd = topEnd,
          bottomEnd = bottomEnd,
        )

      val bgColor by
        animateColorAsState(
          targetValue =
            when {
              isDone -> accentColor
              cell.date == today -> MaterialTheme.colorScheme.surfaceContainerHighest
              else -> Color.Transparent
            },
          label = "pillBg",
        )

      val labelColor =
        when {
          isDone -> M3ColorGenerator.contrastTextOn(accentColor)
          cell.isBeforeStart -> MaterialTheme.colorScheme.onSurfaceVariant
          cell.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
          cell.date == today -> MaterialTheme.colorScheme.onSurface
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

      val gapStart = if (isDone && prevCompleted) 0.dp else 2.dp
      val gapEnd = if (isDone && nextCompleted) 0.dp else 2.dp

      Box(
        modifier =
          Modifier.weight(1f)
            .padding(start = gapStart, end = gapEnd)
            .height(38.dp)
            .alpha(if (cell.isBeforeStart) 0.28f else 1f)
            .clip(pillShape)
            .background(bgColor)
            .clickable(enabled = !isLocked) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onDayClick(cell.date)
            },
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = strings.weekdayShortSundayFirst(cell.dayOfWeek),
          style =
            MaterialTheme.typography.labelMedium.copy(
              fontWeight = if (isDone || cell.date == today) FontWeight.Bold else FontWeight.Medium
            ),
          color = labelColor,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

/**
 * Full interactive Monthly Calendar where adjacent completed days fuse into horizontal connected pill streaks.
 */
@Composable
fun MonthlyCalendarWithConnectedPills(
  month: YearMonth,
  completedEpochDays: Set<Long>,
  accentColor: Color,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onDateClick: (LocalDate) -> Unit,
  modifier: Modifier = Modifier,
  startEpochDay: Long = Long.MIN_VALUE,
) {
  val strings = LocalAppStrings.current
  val haptics = LocalHapticFeedback.current
  val cornerTokens = LocalTapakCornerTokens.current
  val today = LocalDate.now()
  val locale = if (strings.isIndonesian) Locale("in", "ID") else Locale.ENGLISH
  val monthTitle =
    "${month.month.getDisplayName(TextStyle.FULL, locale)} ${month.year}"

  val firstOfMonth = month.atDay(1)
  val leadingEmpty = firstOfMonth.dayOfWeek.value % 7 // Sunday = 0 .. Saturday = 6
  val daysInMonth = month.lengthOfMonth()
  val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7
  val weeks = (0 until totalCells).chunked(7)

  val sunToSat =
    listOf(
      DayOfWeek.SUNDAY,
      DayOfWeek.MONDAY,
      DayOfWeek.TUESDAY,
      DayOfWeek.WEDNESDAY,
      DayOfWeek.THURSDAY,
      DayOfWeek.FRIDAY,
      DayOfWeek.SATURDAY,
    )

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(onClick = onPreviousMonth, modifier = Modifier.size(48.dp)) {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
      }
      Text(
        text = monthTitle,
        style = MaterialTheme.typography.titleMedium,
      )
      IconButton(
        onClick = onNextMonth,
        enabled = month < YearMonth.from(today),
        modifier = Modifier.size(48.dp),
      ) {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
      }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
      sunToSat.forEach { dow ->
        Text(
          text = strings.weekdayShortSundayFirst(dow),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )
      }
    }

    weeks.forEach { weekIndices ->
      val weekDates =
        weekIndices.map { cellIndex ->
          val dayNum = cellIndex - leadingEmpty + 1
          if (dayNum in 1..daysInMonth) month.atDay(dayNum) else null
        }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        weekDates.forEachIndexed { colIndex, date ->
          if (date == null) {
            Spacer(modifier = Modifier.weight(1f).height(40.dp))
          } else {
            val isFuture = date.isAfter(today)
            val isBeforeStart = date.toEpochDay() < startEpochDay
            val isLocked = isFuture || isBeforeStart
            val isDone = !isLocked && date.toEpochDay() in completedEpochDays
            val prevDate = if (colIndex > 0) weekDates[colIndex - 1] else null
            val nextDate = if (colIndex < weekDates.lastIndex) weekDates[colIndex + 1] else null
            val prevDone =
              prevDate != null &&
                !prevDate.isAfter(today) &&
                prevDate.toEpochDay() >= startEpochDay &&
                prevDate.toEpochDay() in completedEpochDays
            val nextDone =
              nextDate != null &&
                !nextDate.isAfter(today) &&
                nextDate.toEpochDay() >= startEpochDay &&
                nextDate.toEpochDay() in completedEpochDays

            val outerCap = cornerTokens.medium
            val shape =
              RoundedCornerShape(
                topStart = if (isDone && prevDone) 0.dp else outerCap,
                bottomStart = if (isDone && prevDone) 0.dp else outerCap,
                topEnd = if (isDone && nextDone) 0.dp else outerCap,
                bottomEnd = if (isDone && nextDone) 0.dp else outerCap,
              )

            val bgColor by
              animateColorAsState(
                targetValue =
                  when {
                    isDone -> accentColor
                    date == today && !isBeforeStart -> MaterialTheme.colorScheme.surfaceContainerHighest
                    else -> Color.Transparent
                  },
                label = "calPillBg",
              )

            val fgColor =
              when {
                isDone -> M3ColorGenerator.contrastTextOn(accentColor)
                isBeforeStart -> MaterialTheme.colorScheme.onSurfaceVariant
                isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
                date == today -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
              }

            Box(
              modifier =
                Modifier.weight(1f)
                  .padding(vertical = 2.dp)
                  .height(38.dp)
                  .alpha(if (isBeforeStart) 0.28f else 1f)
                  .clip(shape)
                  .background(bgColor)
                  .clickable(enabled = !isLocked) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDateClick(date)
                  },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = date.dayOfMonth.toString(),
                style =
                  TabularMetricStyle.copy(
                    fontSize = MaterialTheme.typography.labelLarge.fontSize,
                    fontWeight = if (isDone || date == today) FontWeight.Bold else FontWeight.Medium,
                  ),
                color = fgColor,
              )
            }
          }
        }
      }
    }
  }
}
