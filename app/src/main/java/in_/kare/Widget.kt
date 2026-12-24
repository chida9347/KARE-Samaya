package in_.kare
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.*
import androidx.glance.action.*
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import java.time.*

private val tick = longPreferencesKey("tick")
private val openKey = booleanPreferencesKey("gameOpen")
private val numberKey = intPreferencesKey("gameNumber")
private val streakKey = intPreferencesKey("gameStreak")
private val bestKey = intPreferencesKey("gameBest")
private val moveKey = ActionParameters.Key<String>("move")
private val dateKey = ActionParameters.Key<String>("date")
private val startKey = ActionParameters.Key<String>("start")
private val markKey = ActionParameters.Key<String>("mark")

suspend fun refreshWidget(context: Context) {
  val ids = GlanceAppWidgetManager(context).getGlanceIds(TodayWidget::class.java)
  ids.forEach { id ->
    updateAppWidgetState(context, id) { it[tick] = System.nanoTime() }
    TodayWidget().update(context, id)
  }
  if (ids.isNotEmpty()) scheduleWidgetRefresh(context)
}

private fun refreshIntent(context: Context) = PendingIntent.getBroadcast(context, 0,
  Intent(context, WidgetRefreshReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

/** Inexact alarms need no exact-alarm permission. The widget's periodic update
 * remains a fallback when the device delays background work. */
private fun scheduleWidgetRefresh(context: Context) {
  val now = LocalDateTime.now()
  val store = Store(context)
  val calendar = DayOrderStore(context).calendar()
  val boundaries = periodsOn(store.timetable(), calendar, now.toLocalDate())
    .filter { it.busy }.flatMap { listOf(it.start, it.end) }
    .map { now.toLocalDate().atTime(LocalTime.parse(it)) }.filter { it.isAfter(now) }
  val hours = (0..23).map { now.toLocalDate().atTime(it, 0) }.filter { it.isAfter(now) }
  val next = (boundaries + hours + now.toLocalDate().plusDays(1).atStartOfDay()).minOrNull()!!
  context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
    AlarmManager.RTC_WAKEUP, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), refreshIntent(context))
}

class WidgetRefreshReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try { refreshWidget(context) } finally { pending.finish() }
    }
  }
}

private fun style(size: Int, color: Color = Color.White) = TextStyle(color = ColorProvider(color), fontSize = size.sp)

private fun stickerResource(hour: Int) = when (hour) {
  19 -> R.drawable.widget_sticker_19
  20 -> R.drawable.widget_sticker_20
  21 -> R.drawable.widget_sticker_21
  22 -> R.drawable.widget_sticker_22
  23 -> R.drawable.widget_sticker_23
  else -> R.drawable.widget_sticker
}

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
      val calendar = DayOrderStore(context).calendar()
      val s = stateOn(table, calendar, today, time)
      val next = nextClass(table, calendar, today, time)
      val mode = widgetMode(LocalTime.now())
      val holiday = calendar.isPublished(today) && calendar.orderOn(today) == null
      val previous = periodsOn(table, calendar, today).filter { it.busy && it.start <= time }.maxByOrNull { it.start }
      val longBreak = s.current == null && previous != null && next?.date == today &&
        Duration.between(LocalTime.parse(previous.end), LocalTime.parse(next.period.start)).toMinutes() >= 60
      val canPlay = store.section != null && (holiday || (longBreak && store.mark(today, previous!!) != null))
      val playing = currentState(key = openKey) == true
      val number = currentState(key = numberKey) ?: 5
      val streak = currentState(key = streakKey) ?: 0
      val best = currentState(key = bestKey) ?: 0
      fun game(move: String) = actionRunCallback<GameAction>(actionParametersOf(moveKey to move))
      if (canPlay && (playing || holiday)) {
        Column(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.glass_panel)).padding(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally) {
          if (playing) {
            Text("Higher or Lower?", style = style(14, Mint))
            Text("$number", style = style(40, Amber))
            Text("Streak $streak · Best $best", style = style(12, Soft))
            Row(GlanceModifier.fillMaxWidth().padding(top = 6.dp)) {
              GlassButton("▲ Higher", GlanceModifier.defaultWeight(), false, game("up"))
              Spacer(GlanceModifier.width(6.dp))
              GlassButton("▼ Lower", GlanceModifier.defaultWeight(), false, game("down"))
              Spacer(GlanceModifier.width(6.dp))
              GlassButton("✕", GlanceModifier.width(44.dp), false, game("close"))
            }
          } else {
            Text("Enjoy the holiday!", style = style(20, Mint))
            Spacer(GlanceModifier.height(12.dp))
            GlassButton("Play game", GlanceModifier.fillMaxWidth(), true, game("open"))
          }
        }
        return@provideContent
      }
      if (mode == WidgetMode.ATTENDANCE) {
        val subjects = store.subjectCounts().entries.toList()
        Column(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.glass_panel)).padding(12.dp)) {
          Text("Attendance · All subjects", GlanceModifier.clickable(actionStartActivity<MainActivity>()), style(16, Mint))
          LazyColumn(GlanceModifier.fillMaxSize()) {
            items(subjects.size) { index ->
              val (subject, counts) = subjects[index]
              val (a, c) = counts
              Text("${table.firstOrNull { it.subject == subject }?.display ?: courseNames[subject] ?: subject} · ${if (c == 0) "—" else "${100 * a / c}%"} ($a/$c)",
                GlanceModifier.padding(vertical = 4.dp), style(13))
            }
          }
        }
        return@provideContent
      }
      if (mode == WidgetMode.STICKER) {
        Column(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.glass_panel))
          .padding(12.dp).clickable(actionStartActivity<MainActivity>()),
          horizontalAlignment = Alignment.CenterHorizontally) {
          Image(ImageProvider(stickerResource(LocalTime.now().hour)), contentDescription = "Smiling sticker",
            modifier = GlanceModifier.size(80.dp))
          Text(stickerCaption(LocalTime.now().hour), style = style(16, Mint))
        }
        return@provideContent
      }
      if (mode == WidgetMode.MORNING) {
        Column(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.glass_panel))
          .padding(16.dp).clickable(actionStartActivity<MainActivity>())) {
          Text("Good morning!", style = style(18, Mint))
          next?.let { (d, p) ->
            Text("Next: ${p.title}", style = style(16))
            Text("${d.dayName()} · ${clock(p.start)} – ${clock(p.end)}", style = style(12, Soft))
            Text(p.detail, style = style(12, Soft))
          } ?: Text("No upcoming class published", style = style(12, Soft))
        }
        return@provideContent
      }
      // The buttons always mark the class named above them
      val target = periodsOn(table, calendar, today).filter { it.busy && it.start <= time }.maxByOrNull { it.start }
      Column(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.glass_panel)).padding(16.dp)
        .clickable(actionStartActivity<MainActivity>())) {
        val onBreak = s.current == null && next?.date == today &&
          periodsOn(table, calendar, today).any { it.busy && it.start < time }
        Text(if (store.section == null) "Tap to set up KARE Samaya"
          else if (onBreak) "Take a break" else s.message, style = style(14, Mint))
        Text(calendar.label(today), style = style(12, Soft), maxLines = 1)
        if (onBreak && time >= "12:00" && time < "14:00") {
          Text(lunchMessage(today.dayOfWeek), style = style(14, Amber))
        }
        s.current?.let { Column {
          Text(it.title, style = style(17), maxLines = 2)
          it.faculty?.let { f -> Text(f, style = style(13), maxLines = 1) }
          Text(listOfNotNull(it.smallCode, it.room, "till ${clock(it.end)}").joinToString(" · "), style = style(11, Soft), maxLines = 1)
        } }
        next?.takeIf { s.current == null }?.let { (d, p) ->
          Text("Next: ${p.title}", style = style(15), maxLines = 2)
          Text("${d.dayName().take(3).uppercase()} ${clock(p.start)} – ${clock(p.end)} · ${p.detail}", style = style(12, Soft), maxLines = 2)
        }
        if (canPlay) {
          Spacer(GlanceModifier.height(8.dp))
          GlassButton("Play game", GlanceModifier.fillMaxWidth(), true, game("open"))
        } else if (target != null) {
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
              Text(target.title, style = style(13), maxLines = 1)
              Text("$a attended of $c completed", style = style(12, Soft))
            }
          }
        }
      }
    }
  }
}

class GameAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val move = parameters[moveKey] ?: return
    updateAppWidgetState(context, glanceId) { p ->
      if (move == "open" || move == "close") p[openKey] = move == "open"
      else {
        val old = Game(p[numberKey] ?: 5, p[streakKey] ?: 0, p[bestKey] ?: 0)
        val g = guess(old, move == "up", ((1..9) - old.number).random())
        p[numberKey] = g.number; p[streakKey] = g.streak; p[bestKey] = g.best
      }
      p[tick] = System.nanoTime()
    }
    TodayWidget().update(context, glanceId)
  }
}
class MarkAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val store = Store(context)
    val date = LocalDate.parse(parameters[dateKey] ?: return)
    if (date != LocalDate.now()) return
    val period = periodsOn(store.timetable(), DayOrderStore(context).calendar(), date)
      .find { it.busy && it.start == parameters[startKey] } ?: return
    if (LocalTime.now().isBefore(LocalTime.parse(period.start))) return
    if (parameters[markKey] !in listOf("P", "A")) return
    store.setMark(date, period, parameters[markKey])
    refreshWidget(context)
  }
}
class UndoAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    Store(context).undo(); refreshWidget(context)
  }
}
class WidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget = TodayWidget()
  override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
    super.onUpdate(context, manager, ids)
    scheduleWidgetRefresh(context)
  }
  override fun onDisabled(context: Context) {
    super.onDisabled(context)
    context.getSystemService(AlarmManager::class.java).cancel(refreshIntent(context))
  }
}
