package com.tapak.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.viewmodel.HabitDetailViewModel
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeforeAfterCompareScreen(
  viewModel: HabitDetailViewModel,
  onNavigateBack: () -> Unit,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val haptics = LocalHapticFeedback.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val exportedUri by viewModel.exportedComparisonUri.collectAsStateWithLifecycle()

  val photos = state.photos
  val baselineEpoch = state.baselinePhoto?.dateEpochDay ?: photos.firstOrNull()?.dateEpochDay ?: 0L
  val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

  var beforeId by remember(photos) {
    mutableLongStateOf(state.baselinePhoto?.id ?: photos.firstOrNull()?.id ?: -1L)
  }
  var afterId by remember(photos) {
    mutableLongStateOf(photos.lastOrNull()?.id ?: -1L)
  }
  var splitFraction by remember { mutableFloatStateOf(0.5f) }
  var showBeforePicker by remember { mutableStateOf(false) }
  var showAfterPicker by remember { mutableStateOf(false) }

  LaunchedEffect(exportedUri) {
    exportedUri?.let { uri ->
      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "image/png"
          putExtra(Intent.EXTRA_STREAM, uri)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(Intent.createChooser(shareIntent, strings.exportComparisonPng))
      viewModel.clearExportedComparison()
    }
  }

  val beforePhoto = photos.firstOrNull { it.id == beforeId } ?: photos.firstOrNull()
  val afterPhoto = photos.firstOrNull { it.id == afterId } ?: photos.lastOrNull()

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.compareTitle) },
        navigationIcon = {
          IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    }
  ) { innerPadding ->
    if (photos.size < 2 || beforePhoto == null || afterPhoto == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(strings.needTwoPhotosForCompare, style = MaterialTheme.typography.bodyLarge)
      }
    } else {
      val beforeDay = (beforePhoto.dateEpochDay - baselineEpoch + 1L).coerceAtLeast(1L)
      val afterDay = (afterPhoto.dateEpochDay - baselineEpoch + 1L).coerceAtLeast(1L)
      val watermark = strings.compareDayVsDay(beforeDay, afterDay)

      Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(modifier = Modifier.weight(1f)) {
            FilledTonalButton(
              onClick = { showBeforePicker = true },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  "D$beforeDay • ${LocalDate.ofEpochDay(beforePhoto.dateEpochDay).format(dateFmt)}",
                style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                maxLines = 1,
              )
            }
            DropdownMenu(
              expanded = showBeforePicker,
              onDismissRequest = { showBeforePicker = false },
            ) {
              photos.forEach { p ->
                val d = (p.dateEpochDay - baselineEpoch + 1L).coerceAtLeast(1L)
                DropdownMenuItem(
                  text = { Text("D$d • ${LocalDate.ofEpochDay(p.dateEpochDay).format(dateFmt)}") },
                  onClick = {
                    beforeId = p.id
                    showBeforePicker = false
                  },
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f)) {
            FilledTonalButton(
              onClick = { showAfterPicker = true },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  "D$afterDay • ${LocalDate.ofEpochDay(afterPhoto.dateEpochDay).format(dateFmt)}",
                style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                maxLines = 1,
              )
            }
            DropdownMenu(
              expanded = showAfterPicker,
              onDismissRequest = { showAfterPicker = false },
            ) {
              photos.forEach { p ->
                val d = (p.dateEpochDay - baselineEpoch + 1L).coerceAtLeast(1L)
                DropdownMenuItem(
                  text = { Text("D$d • ${LocalDate.ofEpochDay(p.dateEpochDay).format(dateFmt)}") },
                  onClick = {
                    afterId = p.id
                    showAfterPicker = false
                  },
                )
              }
            }
          }
        }

        BoxWithConstraints(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.large)
              .background(Color.Black)
              .testTag("compare_slider_canvas")
              .pointerInput(Unit) {
                detectHorizontalDragGestures(
                  onDragStart = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                ) { change, _ ->
                  change.consume()
                  val next = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                  splitFraction = next
                }
              }
        ) {
          val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
          val splitPx = (widthPx * splitFraction).roundToInt()

          AsyncImage(
            model = File(afterPhoto.localFilePath),
            contentDescription = "After",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )

          Box(
            modifier =
              Modifier.fillMaxSize().drawWithContent {
                clipRect(right = size.width * splitFraction) {
                  this@drawWithContent.drawContent()
                }
              }
          ) {
            AsyncImage(
              model = File(beforePhoto.localFilePath),
              contentDescription = "Before",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }

          Box(
            modifier =
              Modifier.offset { IntOffset(splitPx - 2, 0) }
                .width(3.dp)
                .fillMaxHeight()
                .background(Color.White)
          )

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 6.dp,
            modifier =
              Modifier.offset { IntOffset(splitPx - 22.dp.roundToPx(), 0) }
                .align(Alignment.CenterStart)
                .size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Code,
                contentDescription = "Slide",
                tint = MaterialTheme.colorScheme.onPrimary,
              )
            }
          }

          Surface(
            shape = MaterialTheme.shapes.medium,
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp),
          ) {
            Text(
              text = watermark,
              style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
              color = Color.White,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }

        Button(
          onClick = {
            viewModel.exportComparison(beforePhoto, afterPhoto, splitFraction, watermark)
          },
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("export_comparison_button"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(strings.exportComparisonPng)
        }
      }
    }
  }
}
