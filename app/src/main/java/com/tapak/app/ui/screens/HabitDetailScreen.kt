package com.tapak.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.tapak.app.data.local.entity.HabitPhotoEntity
import com.tapak.app.ui.components.MonthlyCalendarWithConnectedPills
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.LocalTapakSpacing
import com.tapak.app.ui.theme.M3ColorGenerator
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.theme.tapakBottomSheetShape
import com.tapak.app.ui.viewmodel.BatchImportDraftItem
import com.tapak.app.ui.viewmodel.HabitDetailViewModel
import com.tapak.app.ui.viewmodel.HabitsViewModel
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitDetailScreen(
  viewModel: HabitDetailViewModel,
  habitsViewModel: HabitsViewModel,
  onNavigateBack: () -> Unit,
  onOpenCameraCapture: (Long, Long) -> Unit,
  onOpenCompare: (Long) -> Unit,
  onOpenReels: (Long) -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val batchDrafts by viewModel.batchDrafts.collectAsStateWithLifecycle()
  val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()

  val strings = LocalAppStrings.current
  val spacing = LocalTapakSpacing.current
  val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

  var currentMonth by remember { mutableStateOf(YearMonth.now()) }
  var selectedDateForPhoto by remember { mutableStateOf(LocalDate.now()) }
  var showEditHabitSheet by remember { mutableStateOf(false) }
  var showDatePickerForSinglePhoto by remember { mutableStateOf(false) }
  var editingCaptionPhoto by remember { mutableStateOf<HabitPhotoEntity?>(null) }
  var captionDraft by remember { mutableStateOf("") }
  var showDeleteHabitDialog by remember { mutableStateOf(false) }

  val multiPhotoLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
      if (uris.isNotEmpty()) {
        viewModel.inspectSelectedPhotos(uris)
      }
    }

  val singlePhotoLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null) {
        viewModel.saveSinglePickedPhotoForDate(uri, selectedDateForPhoto)
      }
    }

  val habit = state.habit
  val accentColor =
    habit?.let { M3ColorGenerator.parseHexColor(it.colorHex) } ?: MaterialTheme.colorScheme.primary

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(habit?.title ?: "") },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.testTag("detail_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (habit != null) {
            IconButton(onClick = { showEditHabitSheet = true }) {
              Icon(Icons.Rounded.Edit, contentDescription = strings.editHabit)
            }
            IconButton(
              onClick = {
                habitsViewModel.setArchived(habit.id, true)
                onNavigateBack()
              }
            ) {
              Icon(Icons.Rounded.Archive, contentDescription = strings.archive)
            }
            IconButton(onClick = { showDeleteHabitDialog = true }) {
              Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
            }
          }
        },
      )
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (habit != null) {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
          contentPadding = PaddingValues(spacing.screenPadding),
          verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing),
        ) {
          if (isImporting) {
            item(key = "import_progress") {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
          }

          // 1. Asymmetric 2-Column Hero Analytics
          item(key = "asymmetric_hero") {
            Surface(
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                // Left column: Thick 20dp circular consistency ring
                Column(
                  modifier = Modifier.weight(0.44f),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                  Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                      val strokeWidth = 20.dp.toPx()
                      drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                      )
                      val sweep = (state.consistencyPercent / 100f) * 360f
                      drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = sweep.coerceAtLeast(if (state.consistencyPercent > 0) 6f else 0f),
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                      )
                    }
                    Text(
                      text = "${state.consistencyPercent}%",
                      style =
                        TabularMetricStyle.copy(
                          fontSize = MaterialTheme.typography.titleLarge.fontSize,
                          fontWeight = FontWeight.Bold,
                        ),
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  Text(
                    text = strings.consistencyScoreLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                // Right column: 3 stacked metric tiles
                Column(
                  modifier = Modifier.weight(0.56f),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  HeroMetricTile(
                    label = strings.startedOnLabel,
                    value = LocalDate.ofEpochDay(habit.createdAtEpochDay).format(dateFmt),
                    accent = MaterialTheme.colorScheme.onSurface,
                  )
                  HeroMetricTile(
                    label = strings.longestStreakLabel,
                    value = "${state.stats.longestStreak} ${strings.daysUnit}",
                    accent = accentColor,
                  )
                  HeroMetricTile(
                    label = strings.currentStreakLabel,
                    value = "${state.stats.currentStreak} ${strings.daysUnit}",
                    accent = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }

          // 2. Interactive Monthly Progress Calendar with Connected Pill Streaks
          item(key = "monthly_calendar") {
            Surface(
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(spacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = strings.monthlyCalendarTitle,
                  style = MaterialTheme.typography.titleMedium,
                )
                MonthlyCalendarWithConnectedPills(
                  month = currentMonth,
                  completedEpochDays = state.completedEpochDays,
                  accentColor = accentColor,
                  onPreviousMonth = { currentMonth = currentMonth.minusMonths(1) },
                  onNextMonth = { currentMonth = currentMonth.plusMonths(1) },
                  onDateClick = { date -> viewModel.toggleDateCompletion(date) },
                  startEpochDay = habit.createdAtEpochDay,
                )
              }
            }
          }

          // 3. Visual Progress Section
          if (habit.hasVisualTracking) {
            item(key = "visual_actions") {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                  text = strings.visualProgressTitle,
                  style = MaterialTheme.typography.titleLarge,
                )

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = { onOpenCameraCapture(habit.id, LocalDate.now().toEpochDay()) },
                    modifier = Modifier.testTag("open_camerax_button"),
                  ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.captureCameraX)
                  }

                  FilledTonalButton(
                    onClick = {
                      multiPhotoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    modifier = Modifier.testTag("batch_exif_import_button"),
                  ) {
                    Icon(Icons.Rounded.Collections, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.batchImportPicker)
                  }

                  FilledTonalButton(
                    onClick = { showDatePickerForSinglePhoto = true },
                    modifier = Modifier.testTag("single_date_photo_button"),
                  ) {
                    Icon(Icons.Rounded.Event, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.singlePhotoForDate)
                  }

                  if (state.photos.size >= 2) {
                    FilledTonalButton(
                      onClick = { onOpenCompare(habit.id) },
                      modifier = Modifier.testTag("open_compare_button"),
                    ) {
                      Icon(Icons.Rounded.Compare, contentDescription = null)
                      Spacer(Modifier.width(6.dp))
                      Text(strings.compareBeforeAfter)
                    }

                    FilledTonalButton(
                      onClick = { onOpenReels(habit.id) },
                      modifier = Modifier.testTag("open_reels_button"),
                    ) {
                      Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                      Spacer(Modifier.width(6.dp))
                      Text(strings.generateReels)
                    }
                  }
                }
              }
            }

            state.baselinePhoto?.let { baseline ->
              item(key = "baseline_card") {
                Surface(
                  shape = MaterialTheme.shapes.large,
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    AsyncImage(
                      model = File(baseline.localFilePath),
                      contentDescription = strings.baselineDay1Title,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(84.dp).clip(MaterialTheme.shapes.medium),
                    )
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          Icons.Rounded.Flag,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(16.dp),
                        )
                        Text(
                          text = strings.baselineDay1Title,
                          style = MaterialTheme.typography.titleSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                      Text(
                        text = LocalDate.ofEpochDay(baseline.dateEpochDay).format(dateFmt),
                        style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                      )
                      Text(
                        text = baseline.caption.ifBlank { strings.captionMetricHint },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = {
                        editingCaptionPhoto = baseline
                        captionDraft = baseline.caption
                      }
                    ) {
                      Icon(Icons.Rounded.Edit, contentDescription = "Edit note")
                    }
                  }
                }
              }
            }

            if (state.photos.isEmpty()) {
              item(key = "no_photos") {
                Surface(
                  shape = MaterialTheme.shapes.large,
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      Icons.Rounded.PhotoLibrary,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(36.dp),
                    )
                    Text(strings.noPhotosTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                      strings.noPhotosSubtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            } else {
              val baselineEpoch =
                state.baselinePhoto?.dateEpochDay ?: state.photos.first().dateEpochDay
              items(state.photos.reversed(), key = { "photo_${it.id}" }) { photo ->
                val dayNum = (photo.dateEpochDay - baselineEpoch + 1L).coerceAtLeast(1L)
                Surface(
                  shape = MaterialTheme.shapes.large,
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    AsyncImage(
                      model = File(photo.localFilePath),
                      contentDescription = strings.dayNLabel(dayNum),
                      contentScale = ContentScale.Crop,
                      modifier =
                        Modifier.size(88.dp)
                          .aspectRatio(1f)
                          .clip(MaterialTheme.shapes.small),
                    )
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Text(
                          text = strings.dayNLabel(dayNum),
                          style = MaterialTheme.typography.titleSmall,
                        )
                        if (photo.isBaseline) {
                          Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primaryContainer,
                          ) {
                            Text(
                              text = strings.baselineBadge,
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onPrimaryContainer,
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                          }
                        }
                      }
                      Text(
                        text = LocalDate.ofEpochDay(photo.dateEpochDay).format(dateFmt),
                        style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      if (photo.caption.isNotBlank()) {
                        Text(
                          text = photo.caption,
                          style = MaterialTheme.typography.bodySmall,
                        )
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!photo.isBaseline) {
                          TextButton(onClick = { viewModel.setBaselinePhoto(photo.id) }) {
                            Icon(
                              Icons.Rounded.Star,
                              contentDescription = null,
                              modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.setAsBaseline)
                          }
                        }
                        IconButton(
                          onClick = {
                            editingCaptionPhoto = photo
                            captionDraft = photo.caption
                          }
                        ) {
                          Icon(Icons.Rounded.Edit, contentDescription = "Edit caption")
                        }
                        IconButton(onClick = { viewModel.deletePhoto(photo) }) {
                          Icon(Icons.Rounded.Delete, contentDescription = strings.delete)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (batchDrafts.isNotEmpty()) {
    BatchExifConfirmSheet(
      drafts = batchDrafts,
      onUpdateDate = viewModel::updateDraftDate,
      onUpdateCaption = viewModel::updateDraftCaption,
      onDismiss = viewModel::dismissBatchDrafts,
      onConfirm = viewModel::confirmBatchDrafts,
    )
  }

  if (showDatePickerForSinglePhoto) {
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          selectedDateForPhoto.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { showDatePickerForSinglePhoto = false },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              selectedDateForPhoto = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
            }
            showDatePickerForSinglePhoto = false
            singlePhotoLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePickerForSinglePhoto = false }) { Text(strings.cancel) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }

  editingCaptionPhoto?.let { target ->
    AlertDialog(
      onDismissRequest = { editingCaptionPhoto = null },
      shape = MaterialTheme.shapes.extraLarge,
      title = { Text(strings.baselineDay1Title) },
      text = {
        OutlinedTextField(
          value = captionDraft,
          onValueChange = { captionDraft = it },
          label = { Text(strings.captionMetricHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.updatePhotoCaption(target, captionDraft)
            editingCaptionPhoto = null
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { editingCaptionPhoto = null }) { Text(strings.cancel) }
      },
    )
  }

  if (showEditHabitSheet && habit != null) {
    HabitFormSheet(
      existingHabit = habit,
      onDismiss = { showEditHabitSheet = false },
      onSave = { title, desc, icon, colorHex, visual, targetDays, startEpochDay ->
        habitsViewModel.saveHabit(
          habit,
          title,
          desc,
          icon,
          colorHex,
          visual,
          targetDays,
          startEpochDay,
        )
      },
    )
  }

  if (showDeleteHabitDialog && habit != null) {
    AlertDialog(
      onDismissRequest = { showDeleteHabitDialog = false },
      shape = MaterialTheme.shapes.extraLarge,
      title = { Text(strings.delete) },
      text = { Text(habit.title) },
      confirmButton = {
        Button(
          onClick = {
            habitsViewModel.deleteHabit(habit)
            showDeleteHabitDialog = false
            onNavigateBack()
          }
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteHabitDialog = false }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
private fun HeroMetricTile(
  label: String,
  value: String,
  accent: Color,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
        color = accent,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchExifConfirmSheet(
  drafts: List<BatchImportDraftItem>,
  onUpdateDate: (Int, LocalDate) -> Unit,
  onUpdateCaption: (Int, String) -> Unit,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val dateFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }
  var editingDateIndex by remember { mutableIntStateOf(-1) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = tapakBottomSheetShape(),
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(strings.confirmPhotoDatesTitle, style = MaterialTheme.typography.headlineSmall)
      Text(
        strings.confirmPhotoDatesSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(320.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(drafts.indices.toList()) { idx ->
          val item = drafts[idx]
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AsyncImage(
                model = item.uri,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.small),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (!item.hasReliableDateMetadata) {
                  Text(
                    text = strings.dateMissingExifHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier =
                    Modifier.clip(MaterialTheme.shapes.small)
                      .background(MaterialTheme.colorScheme.primaryContainer)
                      .clickable { editingDateIndex = idx }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Icon(
                    Icons.Rounded.Event,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = item.chosenDate.format(dateFmt),
                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                OutlinedTextField(
                  value = item.caption,
                  onValueChange = { onUpdateCaption(idx, it) },
                  placeholder = { Text(strings.captionMetricHint) },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
      ) {
        TextButton(onClick = onDismiss) { Text(strings.cancel) }
        Button(onClick = onConfirm) { Text(strings.savePhotosCount(drafts.size)) }
      }
    }
  }

  if (editingDateIndex in drafts.indices) {
    val current = drafts[editingDateIndex].chosenDate
    val pickerState =
      rememberDatePickerState(
        initialSelectedDateMillis =
          current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      )
    DatePickerDialog(
      onDismissRequest = { editingDateIndex = -1 },
      shape = MaterialTheme.shapes.extraLarge,
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
              onUpdateDate(editingDateIndex, picked)
            }
            editingDateIndex = -1
          }
        ) {
          Text(strings.save)
        }
      },
      dismissButton = {
        TextButton(onClick = { editingDateIndex = -1 }) { Text(strings.cancel) }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}
