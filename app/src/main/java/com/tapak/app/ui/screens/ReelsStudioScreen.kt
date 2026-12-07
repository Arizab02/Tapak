package com.tapak.app.ui.screens

import android.content.Intent
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.viewmodel.HabitDetailViewModel
import com.tapak.app.ui.viewmodel.ReelsRenderState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelsStudioScreen(
  viewModel: HabitDetailViewModel,
  onNavigateBack: () -> Unit,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
  val photos = state.photos
  val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

  var startEpochDay by remember(photos) {
    mutableLongStateOf(photos.firstOrNull()?.dateEpochDay ?: LocalDate.now().toEpochDay())
  }
  var endEpochDay by remember(photos) {
    mutableLongStateOf(photos.lastOrNull()?.dateEpochDay ?: LocalDate.now().toEpochDay())
  }
  var speedSeconds by remember { mutableFloatStateOf(0.5f) }
  var pickingStart by remember { mutableStateOf(false) }
  var pickingEnd by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    onDispose { viewModel.resetReelsState() }
  }

  val selectedCount = photos.count { it.dateEpochDay in startEpochDay..endEpochDay }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(strings.reelsTitle) },
        navigationIcon = {
          IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    }
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.reelsStartDate, style = MaterialTheme.typography.labelMedium)
              Spacer(Modifier.height(4.dp))
              FilledTonalButton(
                onClick = { pickingStart = true },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  LocalDate.ofEpochDay(startEpochDay).format(dateFmt),
                  style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.reelsEndDate, style = MaterialTheme.typography.labelMedium)
              Spacer(Modifier.height(4.dp))
              FilledTonalButton(
                onClick = { pickingEnd = true },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  LocalDate.ofEpochDay(endEpochDay).format(dateFmt),
                  style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                )
              }
            }
          }

          Text(
            text = strings.reelsPhotosIncluded(selectedCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(strings.reelsSpeedLabel, style = MaterialTheme.typography.labelLarge)
            val speeds = listOf(0.2f to "0.2s", 0.5f to "0.5s", 1.0f to "1.0s")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              speeds.forEachIndexed { idx, (value, label) ->
                SegmentedButton(
                  selected = speedSeconds == value,
                  onClick = { speedSeconds = value },
                  shape = SegmentedButtonDefaults.itemShape(index = idx, count = speeds.size),
                ) {
                  Text(label, style = TabularMetricStyle)
                }
              }
            }
          }

          Button(
            onClick = {
              val dayPrefix = if (strings.isIndonesian) "Hari ke-" else "Day"
              viewModel.generateReels(startEpochDay, endEpochDay, speedSeconds, dayPrefix)
            },
            enabled = selectedCount > 0 && reelsState !is ReelsRenderState.Rendering,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("render_reels_button"),
          ) {
            Icon(Icons.Rounded.MovieCreation, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.reelsStartRender)
          }
        }
      }

      when (val current = reelsState) {
        ReelsRenderState.Idle -> Unit
        is ReelsRenderState.Rendering -> {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = strings.reelsRenderingProgress(current.progressPercent),
                style = MaterialTheme.typography.titleSmall,
              )
              LinearProgressIndicator(
                progress = { current.progressPercent / 100f },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
        is ReelsRenderState.Error -> {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.errorContainer,
          ) {
            Text(
              text = current.message,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
          }
        }
        is ReelsRenderState.Ready -> {
          Text(strings.reelsReadyTitle, style = MaterialTheme.typography.titleMedium)
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(9f / 16f)
                .clip(MaterialTheme.shapes.large),
            contentAlignment = Alignment.Center,
          ) {
            AndroidView(
              factory = { ctx ->
                VideoView(ctx).apply {
                  val controller = MediaController(ctx)
                  controller.setAnchorView(this)
                  setMediaController(controller)
                  setVideoPath(current.outputFile.absolutePath)
                  setOnPreparedListener { mp ->
                    mp.isLooping = true
                    start()
                  }
                }
              },
              modifier = Modifier.fillMaxSize(),
            )
          }
          Button(
            onClick = {
              val uri =
                FileProvider.getUriForFile(
                  context,
                  "${context.packageName}.fileprovider",
                  current.outputFile,
                )
              val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "video/mp4"
                  putExtra(Intent.EXTRA_STREAM, uri)
                  addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
              context.startActivity(Intent.createChooser(shareIntent, strings.shareReelsMp4))
            },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_reels_button"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.shareReelsMp4)
          }
        }
      }
    }
  }

  if (pickingStart) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          LocalDate.ofEpochDay(startEpochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { pickingStart = false },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              startEpochDay =
                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
            }
            pickingStart = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = { TextButton(onClick = { pickingStart = false }) { Text(strings.cancel) } },
    ) {
      DatePicker(state = pickerState)
    }
  }

  if (pickingEnd) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          LocalDate.ofEpochDay(endEpochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { pickingEnd = false },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              endEpochDay =
                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
            }
            pickingEnd = false
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = { TextButton(onClick = { pickingEnd = false }) { Text(strings.cancel) } },
    ) {
      DatePicker(state = pickerState)
    }
  }
}
