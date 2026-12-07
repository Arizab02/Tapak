package com.tapak.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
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
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.tapak.app.MainActivity
import com.tapak.app.data.local.TapakDatabase
import com.tapak.app.data.local.entity.TodoEntity
import com.tapak.app.data.local.model.ReminderType
import com.tapak.app.data.local.model.TodoStatus
import com.tapak.app.data.preferences.SettingsRepository
import com.tapak.app.data.repository.TodoRepository
import com.tapak.app.ui.i18n.AppStrings
import com.tapak.app.ui.i18n.resolveStrings
import com.tapak.app.ui.theme.TapakCornerTokens
import com.tapak.app.ui.theme.cornerTokensFor
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val TODO_ID_PARAM = ActionParameters.Key<Long>("todo_id")

class CompleteTodoWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters,
  ) {
    val todoId = parameters[TODO_ID_PARAM] ?: return
    val dao = TapakDatabase.getInstance(context).todoDao()
    val todo = dao.getTodoById(todoId) ?: return
    val repository = TodoRepository(context.applicationContext, dao)
    repository.updateStatus(todo, TodoStatus.SUCCESS)
  }
}

class TodoReminderWidget : GlanceAppWidget() {

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val settings = SettingsRepository(context).getSettingsOnce()
    val strings = resolveStrings(settings.language)
    val todos = TapakDatabase.getInstance(context).todoDao().getActiveTodosForWidget(limit = 6)
    val colorProviders = buildWidgetColorProviders(settings)
    val openTodoIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("start_tab", "todos")
      }

    val cornerTokens = cornerTokensFor(settings.cornerStyle)

    provideContent {
      GlanceTheme(colors = colorProviders) {
        TodoWidgetContent(
          todos = todos,
          strings = strings,
          cornerTokens = cornerTokens,
          openTodoIntent = openTodoIntent,
        )
      }
    }
  }
}

@Composable
private fun TodoWidgetContent(
  todos: List<TodoEntity>,
  strings: AppStrings,
  cornerTokens: TapakCornerTokens,
  openTodoIntent: Intent,
) {
  val dateFmt = DateTimeFormatter.ofPattern("dd MMM")
  val todayEpoch = LocalDate.now().toEpochDay()

  Column(
    modifier =
      GlanceModifier.fillMaxSize()
        .background(GlanceTheme.colors.surface)
        .cornerRadius(cornerTokens.large)
        .padding(14.dp),
  ) {
    Row(
      modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openTodoIntent)),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = GlanceModifier.defaultWeight()) {
        Text(
          text = strings.todoTitle,
          maxLines = 1,
          style =
            TextStyle(
              color = GlanceTheme.colors.onSurface,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
            ),
        )
        Text(
          text = strings.todoSubtitleCount(todos.size),
          style =
            TextStyle(
              color = GlanceTheme.colors.onSurfaceVariant,
              fontSize = 11.sp,
            ),
        )
      }

      Box(
        modifier =
          GlanceModifier.background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(cornerTokens.small)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clickable(actionStartActivity(openTodoIntent)),
      ) {
        Text(
          text = "+",
          style =
            TextStyle(
              color = GlanceTheme.colors.onPrimaryContainer,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
            ),
        )
      }
    }

    Spacer(GlanceModifier.height(8.dp))

    if (todos.isEmpty()) {
      Box(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity(openTodoIntent)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = strings.noTodosTitle,
          style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
        )
      }
    } else {
      LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
        items(todos, itemId = { it.id }) { todo ->
          val isOverdue = todo.dueDateEpochDay < todayEpoch
          val dateText = LocalDate.ofEpochDay(todo.dueDateEpochDay).format(dateFmt)
          val statusText = strings.statusLabel(todo.status)
          val timeText =
            if (todo.reminderType != ReminderType.OFF) {
              " • %02d:%02d".format(todo.reminderHour, todo.reminderMinute)
            } else {
              ""
            }

          Column(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp)) {
            Row(
              modifier =
                GlanceModifier.fillMaxWidth()
                  .background(GlanceTheme.colors.surfaceVariant)
                  .cornerRadius(cornerTokens.medium)
                  .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  GlanceModifier.size(28.dp)
                    .background(GlanceTheme.colors.primaryContainer)
                    .cornerRadius(cornerTokens.small)
                    .clickable(
                      actionRunCallback<CompleteTodoWidgetAction>(
                        actionParametersOf(TODO_ID_PARAM to todo.id)
                      )
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "✓",
                  style =
                    TextStyle(
                      color = GlanceTheme.colors.onPrimaryContainer,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold,
                    ),
                )
              }

              Spacer(GlanceModifier.width(10.dp))

              Column(
                modifier =
                  GlanceModifier.defaultWeight().clickable(actionStartActivity(openTodoIntent))
              ) {
                Text(
                  text = todo.title,
                  maxLines = 1,
                  style =
                    TextStyle(
                      color = GlanceTheme.colors.onSurface,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Medium,
                    ),
                )
                Text(
                  text = "$statusText • $dateText$timeText",
                  maxLines = 1,
                  style =
                    TextStyle(
                      color =
                        if (isOverdue) GlanceTheme.colors.error
                        else GlanceTheme.colors.onSurfaceVariant,
                      fontSize = 11.sp,
                    ),
                )
              }
            }
          }
        }
      }
    }
  }
}

class TodoReminderWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = TodoReminderWidget()
}
