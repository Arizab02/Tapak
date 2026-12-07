package com.tapak.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.ui.components.HabitIcons
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.theme.M3ColorGenerator
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitFormSheet(
  existingHabit: HabitEntity?,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    description: String,
    iconName: String,
    colorHex: String,
    hasVisualTracking: Boolean,
    targetDaysPerWeek: Int,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var title by remember(existingHabit) { mutableStateOf(existingHabit?.title ?: "") }
  var description by remember(existingHabit) { mutableStateOf(existingHabit?.description ?: "") }
  var selectedIcon by remember(existingHabit) {
    mutableStateOf(existingHabit?.iconName ?: HabitIcons.availableIcons.first().first)
  }
  var selectedColorHex by remember(existingHabit) {
    mutableStateOf(existingHabit?.colorHex ?: HabitIcons.accentHexChoices.first())
  }
  var hasVisualTracking by remember(existingHabit) {
    mutableStateOf(existingHabit?.hasVisualTracking ?: false)
  }
  var targetDays by remember(existingHabit) {
    mutableIntStateOf(existingHabit?.targetDaysPerWeek ?: 7)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = if (existingHabit == null) strings.addHabit else strings.editHabit,
        style = MaterialTheme.typography.headlineSmall,
      )

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(strings.habitTitleLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("habit_title_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(strings.habitDescLabel) },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("habit_desc_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.habitIconLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HabitIcons.availableIcons.forEach { (name, vector) ->
            val selected = name == selectedIcon
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(MaterialTheme.shapes.medium)
                  .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                  )
                  .clickable { selectedIcon = name },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = vector,
                contentDescription = name,
                tint =
                  if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = strings.habitColorLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HabitIcons.accentHexChoices.forEach { hex ->
            val color = M3ColorGenerator.parseHexColor(hex)
            val selected = hex.equals(selectedColorHex, ignoreCase = true)
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .background(color)
                  .then(
                    if (selected) {
                      Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    } else {
                      Modifier
                    }
                  )
                  .clickable { selectedColorHex = hex },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = hex,
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }

      Column {
        Text(
          text = strings.habitTargetDaysLabel(targetDays),
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = targetDays.toFloat(),
          onValueChange = { targetDays = it.roundToInt().coerceIn(1, 7) },
          valueRange = 1f..7f,
          steps = 5,
        )
      }

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = strings.habitVisualSwitchLabel,
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = strings.habitVisualSwitchDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = hasVisualTracking,
          onCheckedChange = { hasVisualTracking = it },
          modifier = Modifier.testTag("habit_visual_switch"),
        )
      }

      Spacer(Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
      ) {
        TextButton(onClick = onDismiss) { Text(strings.cancel) }
        Button(
          onClick = {
            onSave(title, description, selectedIcon, selectedColorHex, hasVisualTracking, targetDays)
            onDismiss()
          },
          enabled = title.trim().isNotEmpty(),
          modifier = Modifier.testTag("save_habit_button"),
        ) {
          Text(strings.save)
        }
      }
    }
  }
}
