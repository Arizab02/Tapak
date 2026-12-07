package com.tapak.app.ui.navigation

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.tapak.app.TapakApplication
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.screens.BeforeAfterCompareScreen
import com.tapak.app.ui.screens.CameraCaptureScreen
import com.tapak.app.ui.screens.HabitDetailScreen
import com.tapak.app.ui.screens.HabitsScreen
import com.tapak.app.ui.screens.InsightScreen
import com.tapak.app.ui.screens.ReelsStudioScreen
import com.tapak.app.ui.screens.SettingsScreen
import com.tapak.app.ui.screens.TodosScreen
import com.tapak.app.ui.viewmodel.HabitDetailViewModel
import com.tapak.app.ui.viewmodel.HabitsViewModel
import com.tapak.app.ui.viewmodel.InsightViewModel
import com.tapak.app.ui.viewmodel.SettingsViewModel
import com.tapak.app.ui.viewmodel.TodosViewModel
import kotlinx.serialization.Serializable

@Serializable data object HabitsRoute
@Serializable data object TodosRoute
@Serializable data object InsightRoute
@Serializable data object SettingsRoute
@Serializable data class HabitDetailRoute(val habitId: Long)
@Serializable data class CameraCaptureRoute(val habitId: Long, val targetEpochDay: Long)
@Serializable data class CompareRoute(val habitId: Long)
@Serializable data class ReelsRoute(val habitId: Long)

private data class TopDestination(
  val route: Any,
  val label: String,
  val icon: ImageVector,
  val tag: String,
)

@Composable
fun TapakAppScaffold(startTab: String? = null) {
  val context = LocalContext.current
  val app = context.applicationContext as TapakApplication
  val container = app.container
  val strings = LocalAppStrings.current
  val configuration = LocalConfiguration.current

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = navBackStackEntry?.destination

  val habitsViewModel: HabitsViewModel =
    viewModel(factory = HabitsViewModel.Factory(container))
  val todosViewModel: TodosViewModel =
    viewModel(factory = TodosViewModel.Factory(container))
  val insightViewModel: InsightViewModel =
    viewModel(factory = InsightViewModel.Factory(container))
  val settingsViewModel: SettingsViewModel =
    viewModel(factory = SettingsViewModel.Factory(context.applicationContext, container))

  val habitsState by habitsViewModel.uiState.collectAsStateWithLifecycle()
  val todosState by todosViewModel.uiState.collectAsStateWithLifecycle()

  val startDestination: Any =
    when (startTab) {
      "todos" -> TodosRoute
      "insight" -> InsightRoute
      else -> HabitsRoute
    }

  val topDestinations =
    listOf(
      TopDestination(HabitsRoute, strings.navHabits, Icons.Rounded.LocalFireDepartment, "nav_habits"),
      TopDestination(TodosRoute, strings.navTodos, Icons.Rounded.Checklist, "nav_todos"),
      TopDestination(InsightRoute, strings.navInsight, Icons.Rounded.Insights, "nav_insight"),
    )

  val isTopLevel =
    currentDest == null ||
      currentDest.hasRoute<HabitsRoute>() ||
      currentDest.hasRoute<TodosRoute>() ||
      currentDest.hasRoute<InsightRoute>()

  val todayDateSubtitle =
    remember(strings.isIndonesian) {
      val locale = if (strings.isIndonesian) java.util.Locale("in", "ID") else java.util.Locale.ENGLISH
      java.time.LocalDate.now()
        .format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMM", locale))
    }

  val activeHeaderTitle: String
  val activeHeaderSubtitle: String
  when {
    currentDest?.hasRoute<TodosRoute>() == true -> {
      activeHeaderTitle = strings.todoTitle
      activeHeaderSubtitle = "$todayDateSubtitle • ${strings.todoSubtitleCount(todosState.activeCount)}"
    }
    currentDest?.hasRoute<InsightRoute>() == true -> {
      activeHeaderTitle = strings.insightTitle
      activeHeaderSubtitle = "$todayDateSubtitle • ${strings.insightSubtitle}"
    }
    else -> {
      activeHeaderTitle = strings.navHabits
      activeHeaderSubtitle =
        "$todayDateSubtitle • ${strings.habitsDoneCount(habitsState.completedTodayCount, habitsState.totalActiveCount)}"
    }
  }

  val navigateTopTab: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWideOrLandscape =
      configuration.orientation == Configuration.ORIENTATION_LANDSCAPE || maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      // Landscape Left NavigationRail with Vertically Centered Items
      if (isWideOrLandscape && isTopLevel) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxHeight(),
        ) {
          Column(
            modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            topDestinations.forEach { dest ->
              val selected =
                when (dest.route) {
                  is HabitsRoute -> currentDest?.hasRoute<HabitsRoute>() == true
                  is TodosRoute -> currentDest?.hasRoute<TodosRoute>() == true
                  is InsightRoute -> currentDest?.hasRoute<InsightRoute>() == true
                  else -> false
                }
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopTab(dest.route) },
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label) },
                modifier = Modifier.testTag(dest.tag),
              )
            }
          }
        }
      }

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.surface,
      ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
          Column(modifier = Modifier.fillMaxSize()) {
            // Metrolist-Inspired Top App Bar (for the 3 primary tabs)
            if (isTopLevel) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = activeHeaderTitle,
                    style =
                      MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                      ),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = activeHeaderSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                IconButton(
                  onClick = { navController.navigate(SettingsRoute) },
                  modifier =
                    Modifier.size(48.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                      .testTag("top_settings_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = strings.navSettings,
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }

            // Centered content host (bounded to 840.dp in landscape)
            Box(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentAlignment = Alignment.TopCenter,
            ) {
              val bottomCapsuleAllowance = if (!isWideOrLandscape && isTopLevel) 84.dp else 16.dp
              Box(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
                NavHost(
                  navController = navController,
                  startDestination = startDestination,
                ) {
                  composable<HabitsRoute> {
                    HabitsScreen(
                      viewModel = habitsViewModel,
                      bottomContentPadding = bottomCapsuleAllowance,
                      onOpenHabitDetail = { id -> navController.navigate(HabitDetailRoute(id)) },
                      onOpenCameraCapture = { id, epochDay ->
                        navController.navigate(CameraCaptureRoute(id, epochDay))
                      },
                    )
                  }
                  composable<TodosRoute> {
                    TodosScreen(
                      viewModel = todosViewModel,
                      bottomContentPadding = bottomCapsuleAllowance,
                    )
                  }
                  composable<InsightRoute> {
                    InsightScreen(
                      viewModel = insightViewModel,
                      bottomContentPadding = bottomCapsuleAllowance,
                    )
                  }
                  composable<SettingsRoute> {
                    SettingsScreen(
                      viewModel = settingsViewModel,
                      onNavigateBack = { navController.popBackStack() },
                    )
                  }
                  composable<HabitDetailRoute> { entry ->
                    val route = entry.toRoute<HabitDetailRoute>()
                    val detailVm: HabitDetailViewModel =
                      viewModel(
                        key = "detail_${route.habitId}",
                        factory = HabitDetailViewModel.Factory(route.habitId, container),
                      )
                    HabitDetailScreen(
                      viewModel = detailVm,
                      habitsViewModel = habitsViewModel,
                      onNavigateBack = { navController.popBackStack() },
                      onOpenCameraCapture = { id, epochDay ->
                        navController.navigate(CameraCaptureRoute(id, epochDay))
                      },
                      onOpenCompare = { id -> navController.navigate(CompareRoute(id)) },
                      onOpenReels = { id -> navController.navigate(ReelsRoute(id)) },
                    )
                  }
                  composable<CameraCaptureRoute> { entry ->
                    val route = entry.toRoute<CameraCaptureRoute>()
                    val detailVm: HabitDetailViewModel =
                      viewModel(
                        key = "camera_${route.habitId}",
                        factory = HabitDetailViewModel.Factory(route.habitId, container),
                      )
                    CameraCaptureScreen(
                      viewModel = detailVm,
                      targetEpochDay = route.targetEpochDay,
                      onNavigateBack = { navController.popBackStack() },
                    )
                  }
                  composable<CompareRoute> { entry ->
                    val route = entry.toRoute<CompareRoute>()
                    val detailVm: HabitDetailViewModel =
                      viewModel(
                        key = "compare_${route.habitId}",
                        factory = HabitDetailViewModel.Factory(route.habitId, container),
                      )
                    BeforeAfterCompareScreen(
                      viewModel = detailVm,
                      onNavigateBack = { navController.popBackStack() },
                    )
                  }
                  composable<ReelsRoute> { entry ->
                    val route = entry.toRoute<ReelsRoute>()
                    val detailVm: HabitDetailViewModel =
                      viewModel(
                        key = "reels_${route.habitId}",
                        factory = HabitDetailViewModel.Factory(route.habitId, container),
                      )
                    ReelsStudioScreen(
                      viewModel = detailVm,
                      onNavigateBack = { navController.popBackStack() },
                    )
                  }
                }
              }
            }
          }

          // Portrait Floating Capsule Bottom Navigation (Habits, Tasks, Insight)
          if (!isWideOrLandscape && isTopLevel) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shadowElevation = 6.dp,
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .navigationBarsPadding()
                  .padding(bottom = 16.dp, start = 24.dp, end = 24.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                topDestinations.forEach { dest ->
                  val selected =
                    when (dest.route) {
                      is HabitsRoute -> currentDest?.hasRoute<HabitsRoute>() == true
                      is TodosRoute -> currentDest?.hasRoute<TodosRoute>() == true
                      is InsightRoute -> currentDest?.hasRoute<InsightRoute>() == true
                      else -> false
                    }

                  Box(
                    modifier =
                      Modifier.height(48.dp)
                        .clip(CircleShape)
                        .background(
                          if (selected) MaterialTheme.colorScheme.primaryContainer
                          else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable { navigateTopTab(dest.route) }
                        .padding(horizontal = if (selected) 18.dp else 16.dp)
                        .testTag(dest.tag),
                    contentAlignment = Alignment.Center,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        tint =
                          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                      )
                      AnimatedVisibility(visible = selected) {
                        Text(
                          text = dest.label,
                          style =
                            MaterialTheme.typography.labelLarge.copy(
                              fontWeight = FontWeight.Bold
                            ),
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          maxLines = 1,
                        )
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
