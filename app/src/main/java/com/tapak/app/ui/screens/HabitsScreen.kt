package com.tapak.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.ui.components.ConnectedPillWeekStrip
import com.tapak.app.ui.components.HabitIcons
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.LocalTapakSpacing
import com.tapak.app.ui.theme.M3ColorGenerator
import com.tapak.app.ui.theme.TabularMetricStyle
import com.tapak.app.ui.theme.tapakBottomSheetShape
import com.tapak.app.ui.viewmodel.HabitItemUi
import com.tapak.app.ui.viewmodel.HabitsViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
  viewModel: HabitsViewModel,
  bottomContentPadding: androidx.compose.ui.unit.Dp,
  onOpenHabitDetail: (Long) -> Unit,
  onOpenCameraCapture: (Long, Long) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val strings = LocalAppStrings.current
  val spacing = LocalTapakSpacing.current

  var showHabitSheet by remember { mutableStateOf(false) }
  var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
  var showArchivedSheet by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding =
        PaddingValues(
          start = spacing.screenPadding,
          end = spacing.screenPadding,
          top = 8.dp,
          bottom = bottomContentPadding + 88.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(spacing.itemSpacing),
    ) {
      if (uiState.archivedHabits.isNotEmpty()) {
        item(key = "archived_shortcut") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = { showArchivedSheet = true }) {
              Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("${strings.archivedHabitsTitle} (${uiState.archivedHabits.size})")
            }
          }
        }
      }

      if (uiState.activeHabits.isEmpty() && !uiState.isLoading) {
        item(key = "empty_habits") {
          Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(42.dp),
              )
              Text(strings.noHabitsTitle, style = MaterialTheme.typography.titleLarge)
              Text(
                text = strings.noHabitsSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(uiState.activeHabits, key = { it.entity.id }) { item ->
          HabitCard(
            item = item,
            onToggleDate = { date -> viewModel.toggleCheckIn(item.entity.id, date) },
            onOpenDetail = { onOpenHabitDetail(item.entity.id) },
            onQuickCamera = {
              onOpenCameraCapture(item.entity.id, LocalDate.now().toEpochDay())
            },
          )
        }
      }
    }

    FloatingActionButton(
      onClick = {
        editingHabit = null
        showHabitSheet = true
      },
      containerColor = MaterialTheme.colorScheme.primaryContainer,
      contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(end = spacing.screenPadding, bottom = bottomContentPadding + 16.dp)
          .testTag("add_habit_fab"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = strings.addHabit)
    }
  }

  if (showHabitSheet) {
    HabitFormSheet(
      existingHabit = editingHabit,
      onDismiss = { showHabitSheet = false },
      onSave = { title, desc, icon, colorHex, visual, targetDays, startEpochDay ->
        viewModel.saveHabit(
          editingHabit,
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

  if (showArchivedSheet) {
    ModalBottomSheet(
      onDismissRequest = { showArchivedSheet = false },
      shape = tapakBottomSheetShape(),
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(strings.archivedHabitsTitle, style = MaterialTheme.typography.headlineSmall)
        uiState.archivedHabits.forEach { archived ->
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = archived.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = {
                  viewModel.setArchived(archived.id, false)
                  if (uiState.archivedHabits.size <= 1) showArchivedSheet = false
                }
              ) {
                Icon(Icons.Rounded.Restore, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(strings.unarchive)
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun HabitCard(
  item: HabitItemUi,
  onToggleDate: (LocalDate) -> Unit,
  onOpenDetail: () -> Unit,
  onQuickCamera: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val spacing = LocalTapakSpacing.current
  val haptics = LocalHapticFeedback.current
  val accentColor = remember(item.entity.colorHex) { M3ColorGenerator.parseHexColor(item.entity.colorHex) }
  val isDoneToday = item.stats.isCompletedToday

  val checkCircleColor by
    animateColorAsState(
      targetValue =
        if (isDoneToday) accentColor else MaterialTheme.colorScheme.surfaceContainerHighest,
      label = "habitCheckBg",
    )

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .clickable(onClick = onOpenDetail)
        .testTag("habit_card_${item.entity.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(spacing.cardPadding),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(MaterialTheme.shapes.small)
              .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = HabitIcons.iconForName(item.entity.iconName),
            contentDescription = item.entity.title,
            tint = accentColor,
            modifier = Modifier.size(22.dp),
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = item.entity.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (item.entity.description.isNotBlank()) {
            Text(
              text = item.entity.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Flame streak badge
        Surface(
          shape = CircleShape,
          color = accentColor.copy(alpha = 0.14f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocalFireDepartment,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "${item.stats.currentStreak}",
              style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
              color = accentColor,
            )
          }
        }

        if (item.entity.hasVisualTracking) {
          IconButton(
            onClick = onQuickCamera,
            modifier = Modifier.size(48.dp).testTag("habit_camera_${item.entity.id}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CameraAlt,
              contentDescription = strings.captureCameraX,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Large check-in circle button
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(checkCircleColor)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleDate(LocalDate.now())
              }
              .testTag("habit_checkin_${item.entity.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = if (isDoneToday) strings.checkedInToday else strings.checkInToday,
            tint =
              if (isDoneToday) M3ColorGenerator.contrastTextOn(accentColor)
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      // 7-day SUN-SAT Connected Pill Streak Strip
      ConnectedPillWeekStrip(
        days = item.currentWeekDays,
        accentColor = accentColor,
        onDayClick = onToggleDate,
      )
    }
  }
}
