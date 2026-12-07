package com.tapak.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapak.app.domain.habit.HeatmapCell
import com.tapak.app.domain.habit.InsightRange
import com.tapak.app.domain.habit.SparklinePoint
import com.tapak.app.ui.components.InteractiveContributionHeatmap
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.LocalTapakSpacing
import com.tapak.app.ui.theme.M3ColorGenerator
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.viewmodel.InsightViewModel
import java.time.format.DateTimeFormatter

@Composable
fun InsightScreen(
  viewModel: InsightViewModel,
  bottomContentPadding: Dp,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current
  val spacing = LocalTapakSpacing.current
  val snapshot = uiState.snapshot
  val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM") }

  var tappedCellFeedback by remember { mutableStateOf<HeatmapCell?>(null) }

  val selectedHabit = uiState.activeHabits.firstOrNull { it.id == uiState.selectedHabitId }
  val scopeAccent =
    selectedHabit?.let { M3ColorGenerator.parseHexColor(it.colorHex) }
      ?: MaterialTheme.colorScheme.primary

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("insight_screen"),
    contentPadding =
      PaddingValues(
        start = spacing.screenPadding,
        end = spacing.screenPadding,
        top = 8.dp,
        bottom = bottomContentPadding + 24.dp,
      ),
    verticalArrangement = Arrangement.spacedBy(spacing.itemSpacing),
  ) {
    // Scope Selector + Time Range Selector
    item(key = "insight_controls") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = uiState.selectedHabitId == null,
            onClick = { viewModel.selectHabitScope(null) },
            label = { Text(strings.allHabitsScope) },
            modifier = Modifier.testTag("insight_scope_all"),
          )
          uiState.activeHabits.forEach { habit ->
            FilterChip(
              selected = uiState.selectedHabitId == habit.id,
              onClick = { viewModel.selectHabitScope(habit.id) },
              label = { Text(habit.title, maxLines = 1) },
            )
          }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          InsightRange.entries.forEachIndexed { idx, range ->
            SegmentedButton(
              selected = uiState.range == range,
              onClick = { viewModel.selectRange(range) },
              shape = SegmentedButtonDefaults.itemShape(idx, InsightRange.entries.size),
              modifier = Modifier.testTag("insight_range_${range.name.lowercase()}"),
            ) {
              Text(strings.insightRangeLabel(range), maxLines = 1)
            }
          }
        }
      }
    }

    // Row 1: 2-Column Sparkline Cards
    item(key = "sparkline_row") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SparklineCard(
          title = strings.consistencyTrendTitle,
          headlineValue = "${snapshot.currentConsistencyPct}%",
          subtitle = strings.insightRangeLabel(uiState.range),
          points = snapshot.consistencyPoints,
          lineColor = scopeAccent,
          modifier = Modifier.weight(1f).testTag("consistency_sparkline_card"),
        )

        SparklineCard(
          title = strings.progressMetricTitle,
          headlineValue = snapshot.latestMetricLabel,
          subtitle =
            if (snapshot.metricUsesParsedValue) strings.progressMetricParsedSub
            else strings.progressMetricPhotoFallbackSub,
          points = snapshot.progressMetricPoints,
          lineColor = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.weight(1f).testTag("metric_sparkline_card"),
        )
      }
    }

    // Row 2: Full-Width Interactive Contribution Heatmap
    item(key = "interactive_heatmap_card") {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(spacing.cardPadding),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.combinedHeatmapTitle,
              style = MaterialTheme.typography.titleMedium,
            )
            tappedCellFeedback?.let { cell ->
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Text(
                  text = "${cell.date.format(dateFmt)} • ${cell.completedCount}",
                  style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }

          InteractiveContributionHeatmap(
            cells = snapshot.heatmapCells,
            accentColor = scopeAccent,
            cellSize = 22.dp,
            cellSpacing = 4.dp,
            onCellClick = { cell ->
              val updated = viewModel.toggleBackfillDate(cell.date)
              if (updated != null) {
                tappedCellFeedback = cell
              }
            },
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.tapCellBackfillHint,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "${snapshot.currentStreak} ${strings.daysUnit} • ${snapshot.weeklyCompletedCount}/${strings.thisWeekLabel}",
              style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
              color = scopeAccent,
            )
          }
        }
      }
    }

    // Row 3: 2x2 Bento Summary Grid
    item(key = "bento_summary") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          BentoStatCard(
            label = strings.bentoBestStreak,
            value = "${snapshot.bestStreak}",
            unit = strings.daysUnit,
            icon = Icons.Rounded.LocalFireDepartment,
            accent = scopeAccent,
            modifier = Modifier.weight(1f),
          )
          BentoStatCard(
            label = strings.bentoCheckIns,
            value = "${snapshot.totalCheckIns}",
            unit = "",
            icon = Icons.Rounded.DoneAll,
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          BentoStatCard(
            label = strings.bentoTasksDone,
            value = "${snapshot.completedTasksCount}",
            unit = "",
            icon = Icons.Rounded.TaskAlt,
            accent = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
          )
          BentoStatCard(
            label = strings.bentoProgressPhotos,
            value = "${snapshot.totalProgressPhotos}",
            unit = "",
            icon = Icons.Rounded.CameraAlt,
            accent = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun SparklineCard(
  title: String,
  headlineValue: String,
  subtitle: String,
  points: List<SparklinePoint>,
  lineColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Text(
        text = headlineValue,
        style =
          TabularMetricStyle.copy(
            fontSize = MaterialTheme.typography.headlineSmall.fontSize,
            fontWeight = FontWeight.Bold,
          ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )

      Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
        if (points.size < 2) {
          val y = size.height * 0.65f
          drawLine(
            color = lineColor.copy(alpha = 0.5f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
          )
          return@Canvas
        }

        val minVal = points.minOf { it.value }
        val maxVal = points.maxOf { it.value }
        val range = (maxVal - minVal).takeIf { it > 0.001f } ?: 1f

        val padY = 8.dp.toPx()
        val usableH = (size.height - padY * 2f).coerceAtLeast(4f)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val coords =
          points.mapIndexed { idx, pt ->
            val x = idx * stepX
            val normalized = if (maxVal == minVal) 0.5f else (pt.value - minVal) / range
            val y = size.height - padY - (normalized * usableH)
            Offset(x, y)
          }

        val strokePath = Path()
        val fillPath = Path()
        coords.forEachIndexed { idx, pt ->
          if (idx == 0) {
            strokePath.moveTo(pt.x, pt.y)
            fillPath.moveTo(pt.x, size.height)
            fillPath.lineTo(pt.x, pt.y)
          } else {
            val prev = coords[idx - 1]
            val midX = (prev.x + pt.x) / 2f
            strokePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
            fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
          }
        }
        fillPath.lineTo(coords.last().x, size.height)
        fillPath.close()

        drawPath(
          path = fillPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(lineColor.copy(alpha = 0.24f), lineColor.copy(alpha = 0.0f))
            ),
        )
        drawPath(
          path = strokePath,
          color = lineColor,
          style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val lastPt = coords.last()
        drawCircle(
          color = lineColor.copy(alpha = 0.24f),
          radius = 7.dp.toPx(),
          center = lastPt,
        )
        drawCircle(
          color = lineColor,
          radius = 4.dp.toPx(),
          center = lastPt,
        )
      }

      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun BentoStatCard(
  label: String,
  value: String,
  unit: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(18.dp),
        )
      }
      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = value,
          style =
            TabularMetricStyle.copy(
              fontSize = MaterialTheme.typography.headlineMedium.fontSize,
              fontWeight = FontWeight.Bold,
            ),
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (unit.isNotBlank()) {
          Text(
            text = unit,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
          )
        }
      }
    }
  }
}
