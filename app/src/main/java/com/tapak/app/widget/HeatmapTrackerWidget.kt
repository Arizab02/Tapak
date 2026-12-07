package com.tapak.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProviders as GlanceColorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.tapak.app.MainActivity
import com.tapak.app.data.local.TapakDatabase
import com.tapak.app.data.preferences.AppSettings
import com.tapak.app.data.preferences.SettingsRepository
import com.tapak.app.domain.habit.HeatmapCell
import com.tapak.app.domain.habit.StreakHeatmapCalculator
import com.tapak.app.ui.i18n.resolveStrings
import com.tapak.app.ui.theme.M3ColorGenerator
import com.tapak.app.ui.theme.TapakCornerTokens
import com.tapak.app.ui.theme.cornerTokensFor
import java.time.LocalDate

private val HABIT_ID_PARAM = ActionParameters.Key<Long>("habit_id")

class ToggleHabitWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val habitId = parameters[HABIT_ID_PARAM] ?: return
    val db = TapakDatabase.getInstance(context)
    db.habitDao().toggleHabitCompletion(habitId, LocalDate.now().toEpochDay())
    WidgetRefresher.refreshAll(context)
  }
}

class HeatmapTrackerWidget : GlanceAppWidget() {

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val settings = SettingsRepository(context).getSettingsOnce()
    val db = TapakDatabase.getInstance(context)
    val dao = db.habitDao()
    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val startEpoch = today.minusWeeks(8).toEpochDay()

    val habits = dao.getActiveHabitsOnce()
    val logs = dao.getLogsInRangeOnce(startEpoch, todayEpoch)

    val pinnedHabit = habits.firstOrNull { it.id == settings.pinnedWidgetHabitId }
    val strings = resolveStrings(settings.language)

    val title: String
    val subtitle: String
    val cells: List<HeatmapCell>
    val accentHex: String
    val toggleTargetId: Long?
    val isDoneToday: Boolean

    if (pinnedHabit != null) {
      val habitLogs = logs.filter { it.habitId == pinnedHabit.id }
      val stats = StreakHeatmapCalculator.calculateStreaks(habitLogs, today)
      title = pinnedHabit.title
      subtitle = "${stats.currentStreak} ${strings.daysUnit}"
      cells = StreakHeatmapCalculator.buildSingleHabitHeatmap(habitLogs, weeks = 8, today = today)
      accentHex = pinnedHabit.colorHex
      toggleTargetId = pinnedHabit.id
      isDoneToday = stats.isCompletedToday
    } else {
      val doneToday =
        habits.count { h ->
          logs.any { it.habitId == h.id && it.dateEpochDay == todayEpoch && it.isCompleted }
        }
      title = strings.combinedHeatmapTitle
      subtitle = strings.habitsDoneCount(doneToday, habits.size)
      cells =
        StreakHeatmapCalculator.buildCombinedHeatmap(
          logs = logs,
          activeHabitCount = habits.size,
          weeks = 8,
          today = today,
        )
      accentHex = settings.customPrimaryHex
      val nextIncomplete =
        habits.firstOrNull { h ->
          logs.none { it.habitId == h.id && it.dateEpochDay == todayEpoch && it.isCompleted }
        }
      toggleTargetId = nextIncomplete?.id ?: habits.firstOrNull()?.id
      isDoneToday = habits.isNotEmpty() && nextIncomplete == null
    }

    val colorProviders = buildWidgetColorProviders(settings)
    val openAppIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }

    val cornerTokens = cornerTokensFor(settings.cornerStyle)

    provideContent {
      GlanceTheme(colors = colorProviders) {
        HeatmapWidgetContent(
          title = title,
          subtitle = subtitle,
          cells = cells,
          accentColor = M3ColorGenerator.parseHexColor(accentHex),
          toggleTargetId = toggleTargetId,
          isDoneToday = isDoneToday,
          checkInLabel = if (isDoneToday) strings.checkedInToday else strings.checkInToday,
          cornerTokens = cornerTokens,
          openAppIntent = openAppIntent,
        )
      }
    }
  }
}

@Composable
private fun HeatmapWidgetContent(
  title: String,
  subtitle: String,
  cells: List<HeatmapCell>,
  accentColor: Color,
  toggleTargetId: Long?,
  isDoneToday: Boolean,
  checkInLabel: String,
  cornerTokens: TapakCornerTokens,
  openAppIntent: Intent,
) {
  val columns = cells.chunked(7)
  val today = LocalDate.now()

  Column(
    modifier =
      GlanceModifier.fillMaxSize()
        .background(GlanceTheme.colors.surface)
        .cornerRadius(cornerTokens.large)
        .padding(14.dp)
        .clickable(actionStartActivity(openAppIntent)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = GlanceModifier.defaultWeight()) {
        Text(
          text = title,
          maxLines = 1,
          style =
            TextStyle(
              color = GlanceTheme.colors.onSurface,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
            ),
        )
        Text(
          text = subtitle,
          maxLines = 1,
          style =
            TextStyle(
              color = GlanceTheme.colors.onSurfaceVariant,
              fontSize = 12.sp,
            ),
        )
      }

      if (toggleTargetId != null) {
        Spacer(GlanceModifier.width(8.dp))
        Box(
          modifier =
            GlanceModifier.background(
                if (isDoneToday) ColorProvider(accentColor)
                else GlanceTheme.colors.primaryContainer
              )
              .cornerRadius(cornerTokens.medium)
              .padding(horizontal = 12.dp, vertical = 7.dp)
              .clickable(
                actionRunCallback<ToggleHabitWidgetAction>(
                  actionParametersOf(HABIT_ID_PARAM to toggleTargetId)
                )
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = checkInLabel,
            style =
              TextStyle(
                color =
                  if (isDoneToday) ColorProvider(M3ColorGenerator.contrastTextOn(accentColor))
                  else GlanceTheme.colors.onPrimaryContainer,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              ),
          )
        }
      }
    }

    Spacer(GlanceModifier.height(8.dp))

    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      columns.forEach { week ->
        Column(modifier = GlanceModifier.padding(horizontal = 2.dp)) {
          week.forEach { cell ->
            val isFuture = cell.date.isAfter(today)
            val boxColor =
              when {
                isFuture -> Color(0x22888888)
                cell.intensity <= 0f -> Color(0x33888888)
                cell.intensity < 0.4f -> accentColor.copy(alpha = 0.4f)
                cell.intensity < 0.75f -> accentColor.copy(alpha = 0.7f)
                else -> accentColor
              }
            Box(
              modifier =
                GlanceModifier.size(11.dp)
                  .background(ColorProvider(boxColor))
                  .cornerRadius(cornerTokens.extraSmall)
            ) {}
            Spacer(GlanceModifier.height(3.dp))
          }
        }
      }
    }
  }
}

class HeatmapTrackerWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = HeatmapTrackerWidget()
}

internal fun buildWidgetColorProviders(settings: AppSettings): GlanceColorProviders {
  val light =
    M3ColorGenerator.buildCustomColorScheme(
      primaryHex = settings.customPrimaryHex,
      secondaryHex = settings.customSecondaryHex,
      tertiaryHex = settings.customTertiaryHex,
      isDark = false,
      amoledDark = false,
    )
  val dark =
    M3ColorGenerator.buildCustomColorScheme(
      primaryHex = settings.customPrimaryHex,
      secondaryHex = settings.customSecondaryHex,
      tertiaryHex = settings.customTertiaryHex,
      isDark = true,
      amoledDark = settings.amoledDark,
    )
  return ColorProviders(light = light, dark = dark)
}
