package in_.kare
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.*
import androidx.glance.action.*
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import java.time.*

private val tick = longPreferencesKey("tick")
private val dateKey = ActionParameters.Key<String>("date")
private val startKey = ActionParameters.Key<String>("start")
private val markKey = ActionParameters.Key<String>("mark")

suspend fun refreshWidget(context: Context) {
  GlanceAppWidgetManager(context).getGlanceIds(TodayWidget::class.java).forEach { id ->
    updateAppWidgetState(context, id) { it[tick] = System.nanoTime() }
    TodayWidget().update(context, id)
  }
}

private fun style(size: Int, color: Color = Color.White) = TextStyle(color = ColorProvider(color), fontSize = size.sp)

@Composable private fun GlassButton(label: String, modifier: GlanceModifier, on: Boolean, action: Action) =
  Box(modifier.height(40.dp).background(ImageProvider(if (on) R.drawable.pill_on else R.drawable.pill_off)).clickable(action),
    contentAlignment = Alignment.Center) { Text(label, style = style(13, if (on) Ink else Color.White), maxLines = 1) }

class TodayWidget : GlanceAppWidget() {
  override suspend fun provideGlance(context: Context, id: GlanceId) {
    provideContent {
      currentState(key = tick) // redraw whenever refreshWidget() runs
      val store = Store(context)
      val table = store.timetable()
      val today = LocalDate.now(); val time = hhmm(LocalTime.now())
      val s = stateAt(table, today.dayName(), time)
      val next = (0L..7L).asSequence().map { today.plusDays(it) }.mapNotNull { d ->
        table.filter { it.busy && it.day == d.dayName() && (d != today || it.start > time) }
          .minByOrNull { it.start }?.let { d to it } }.firstOrNull()
      // The buttons always mark the class named above them
      val target = table.filter { it.busy && it.day == today.dayName() && it.start <= time }.maxByOrNull { it.start }
      Column(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.glass_panel)).padding(16.dp)
        .clickable(actionStartActivity<MainActivity>())) {
        Text(if (store.section == null) "Tap to set up KARE Samaya" else s.message, style = style(14, Mint))
        s.current?.let { Text("Now: ${it.title} · till ${clock(it.end)}", style = style(13), maxLines = 1) }
        next?.let { (d, p) ->
          Text("Next: ${p.title}", style = style(18), maxLines = 1)
          Text("${d.dayName().take(3).uppercase()} ${clock(p.start)} – ${clock(p.end)} · ${p.room ?: "-"}", style = style(12, Soft))
        }
        if (target != null) {
          val mark = store.mark(today, target)
          fun act(m: String) = actionRunCallback<MarkAction>(actionParametersOf(
            dateKey to today.toString(), startKey to target.start, markKey to m))
          Text("${clock(target.start)} ${target.title}", GlanceModifier.padding(vertical = 4.dp), style(12, Soft), maxLines = 1)
          Row(GlanceModifier.fillMaxWidth()) {
            GlassButton(if (mark == "P") "✓ Attended ●" else "✓ Attended", GlanceModifier.defaultWeight(), mark == "P", act("P"))
            Spacer(GlanceModifier.width(6.dp))
            GlassButton(if (mark == "A") "✕ Absent ●" else "✕ Absent", GlanceModifier.defaultWeight(), mark == "A", act("A"))
            Spacer(GlanceModifier.width(6.dp))
            GlassButton("Undo", GlanceModifier.width(60.dp), false, actionRunCallback<UndoAction>())
          }
          val (a, c) = store.summary()[target.subject] ?: (0 to 0)
          Spacer(GlanceModifier.height(8.dp))
          Row(GlanceModifier.fillMaxWidth().background(ImageProvider(R.drawable.pill_off)).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(if (c == 0) "–" else "${100 * a / c}%", style = style(26, Mint))
            Column(GlanceModifier.padding(start = 12.dp)) {
              Text(target.subject, style = style(13), maxLines = 1)
              Text("$a attended of $c completed", style = style(12, Soft))
            }
          }
        }
      }
    }
  }
}

class MarkAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val store = Store(context)
    val date = LocalDate.parse(parameters[dateKey] ?: return)
    val period = store.timetable().find { it.busy && it.day == date.dayName() && it.start == parameters[startKey] } ?: return
    store.setMark(date, period, parameters[markKey])
    refreshWidget(context)
  }
}
class UndoAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    Store(context).undo(); refreshWidget(context)
  }
}
class WidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = TodayWidget() }
