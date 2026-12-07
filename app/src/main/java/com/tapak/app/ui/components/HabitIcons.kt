package com.tapak.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.ui.graphics.vector.ImageVector

object HabitIcons {

  val availableIcons: List<Pair<String, ImageVector>> =
    listOf(
      "CheckCircle" to Icons.Rounded.CheckCircle,
      "FitnessCenter" to Icons.Rounded.FitnessCenter,
      "DirectionsRun" to Icons.AutoMirrored.Rounded.DirectionsRun,
      "LocalDrink" to Icons.Rounded.LocalDrink,
      "Restaurant" to Icons.Rounded.Restaurant,
      "Bedtime" to Icons.Rounded.Bedtime,
      "SelfImprovement" to Icons.Rounded.SelfImprovement,
      "MenuBook" to Icons.Rounded.MenuBook,
      "Palette" to Icons.Rounded.Palette,
      "Code" to Icons.Rounded.Code,
    )

  val accentHexChoices: List<String> =
    listOf(
      "#0B57D0",
      "#006B5E",
      "#9A4523",
      "#146C43",
      "#4753A7",
      "#8E3A59",
      "#B36B00",
      "#2B5F8A",
    )

  fun iconForName(name: String): ImageVector =
    availableIcons.firstOrNull { it.first == name }?.second ?: Icons.Rounded.CheckCircle
}
