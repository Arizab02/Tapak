package com.tapak.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tapak.app.domain.habit.HeatmapCell
import com.tapak.app.ui.i18n.LocalAppStrings
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Interactive 11-12 week Contribution Heatmap with month headers, left weekday letters (M-T-W-T-F-S-S),
 * and tactile rounded cells that support tapping eligible past/today squares for backfill.
 */
@Composable
fun InteractiveContributionHeatmap(
  cells: List<HeatmapCell>,
  accentColor: Color,
  modifier: Modifier = Modifier,
  minEligibleDate: LocalDate? = null,
  cellSize: Dp = 22.dp,
  cellSpacing: Dp = 4.dp,
  onCellClick: ((HeatmapCell) -> Unit)? = null,
) {
  val strings = LocalAppStrings.current
  val haptics = LocalHapticFeedback.current
  val today = LocalDate.now()
  val weeks = cells.chunked(7)
  val locale = if (strings.isIndonesian) Locale("in", "ID") else Locale.ENGLISH

  val weekdayLabels =
    if (strings.isIndonesian) listOf("S", "S", "R", "K", "J", "S", "M")
    else listOf("M", "T", "W", "T", "F", "S", "S")

  val emptyCellColor = MaterialTheme.colorScheme.surfaceContainerHighest
  val futureCellColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)

  val scrollState = rememberScrollState(initial = Int.MAX_VALUE)

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    // Weekday labels column aligned with rows
    Column(
      modifier = Modifier.padding(top = 20.dp, end = 6.dp),
      verticalArrangement = Arrangement.spacedBy(cellSpacing),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      weekdayLabels.forEach { label ->
        Box(
          modifier = Modifier.height(cellSize),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Column(
      modifier = Modifier.weight(1f).horizontalScroll(scrollState),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      // Month headers row aligned with week columns
      Row(horizontalArrangement = Arrangement.spacedBy(cellSpacing)) {
        var lastDisplayedMonth = -1
        weeks.forEach { week ->
          val firstDate = week.firstOrNull()?.date
          val monthNumber = firstDate?.monthValue ?: -1
          val showMonth =
            firstDate != null &&
              monthNumber != lastDisplayedMonth &&
              (firstDate.dayOfMonth <= 10 || lastDisplayedMonth == -1)
          if (showMonth && firstDate != null) {
            lastDisplayedMonth = monthNumber
          }
          Box(
            modifier = Modifier.width(cellSize),
            contentAlignment = Alignment.CenterStart,
          ) {
            if (showMonth && firstDate != null) {
              Text(
                text = firstDate.month.getDisplayName(TextStyle.SHORT, locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Start,
              )
            }
          }
        }
      }

      // Heatmap matrix
      Row(horizontalArrangement = Arrangement.spacedBy(cellSpacing)) {
        weeks.forEach { week ->
          Column(verticalArrangement = Arrangement.spacedBy(cellSpacing)) {
            week.forEach { cell ->
              val isFuture = cell.date.isAfter(today)
              val isBeforeStart = minEligibleDate != null && cell.date.isBefore(minEligibleDate)
              val isLocked = isFuture || isBeforeStart
              val targetColor =
                when {
                  isLocked -> futureCellColor
                  cell.intensity <= 0f -> emptyCellColor
                  cell.intensity < 0.35f -> accentColor.copy(alpha = 0.38f)
                  cell.intensity < 0.7f -> accentColor.copy(alpha = 0.68f)
                  else -> accentColor
                }
              val animatedColor by animateColorAsState(targetValue = targetColor, label = "cell")
              val isClickable = onCellClick != null && !isLocked

              Box(
                modifier =
                  Modifier.size(cellSize)
                    .alpha(if (isBeforeStart) 0.25f else 1f)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(animatedColor)
                    .then(
                      if (isClickable) {
                        Modifier.clickable {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          onCellClick?.invoke(cell)
                        }
                      } else {
                        Modifier
                      }
                    )
              )
            }
          }
        }
      }
    }
  }
}
