package in_.kare

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import java.time.*

/** Joins back-to-back hours of the same class into one block. */
fun blocks(list: List<Period>): List<List<Period>> = list.fold(mutableListOf<MutableList<Period>>()) { out, p ->
  val last = out.lastOrNull()?.last()
  if (last != null && last.title == p.title && last.detail == p.detail &&
    Duration.between(LocalTime.parse(last.end), LocalTime.parse(p.start)).toMinutes() in 0..10) out.last().add(p)
  else out.add(mutableListOf(p))
  out
}
/** Classes that can be missed while staying at 75% or more. */
fun canMiss(attended: Int, conducted: Int) = maxOf(0, (4 * attended - 3 * conducted) / 3)

private val Box16 = RoundedCornerShape(16.dp)

@Composable private fun Tile(on: Boolean, modifier: Modifier, enabled: Boolean = true, accent: Color = Mint,
  click: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
  Column(modifier.alpha(if (enabled) 1f else 0.4f).clip(Box16).background(if (on) accent else Color(0x1FFFFFFF))
    .clickable(enabled = enabled, onClick = click).heightIn(min = 48.dp).padding(vertical = 10.dp, horizontal = 4.dp),
    Arrangement.Center, Alignment.CenterHorizontally) {
    CompositionLocalProvider(LocalContentColor provides if (on) Ink else Color.White) { content() } }

@Composable fun WeekScreen(store: Store, calendar: DayOrderCalendar, now: LocalDateTime, saved: () -> Unit) {
  val r = revision
  val table = remember(r) { store.timetable() }
  val todayOrder = calendar.orderOn(now.toLocalDate())
  var order by remember { mutableIntStateOf(todayOrder ?: 1) }
  var editing by remember { mutableStateOf<List<Period>?>(null) }
  var removing by remember { mutableStateOf<List<Period>?>(null) }
  var adding by remember { mutableStateOf(false) }
  val day = DayOfWeek.of(order).name.lowercase().replaceFirstChar { it.uppercase() }
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      (1..5).forEach { n -> Tile(n == order, Modifier.weight(1f), click = { order = n }) {
        Text("Day $n", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(if (n == todayOrder) "Today" else DayOfWeek.of(n).name.take(3), fontSize = 11.sp) } }
    }
    val list = table.filter { it.busy && it.day == day && it.only == null }.sortedBy { it.start }
    if (list.isEmpty()) Text("No classes", color = Soft)
    blocks(list).forEach { b ->
      val p = b.first()
      val time = hhmm(now.toLocalTime())
      val live = order == todayOrder && time >= p.start && time < b.last().end
      Row(Modifier.fillMaxWidth().clip(Box16).background(if (live) Color(0x5565D6AD) else Color(0x1FA9C8FF))
        .clickable { editing = b }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(84.dp)) {
          Text(clock(p.start), fontWeight = FontWeight.Bold, fontSize = 14.sp)
          Text(clock(b.last().end), color = Soft, fontSize = 12.sp) }
        Column(Modifier.weight(1f)) {
          Text(p.title, color = Mint, fontSize = 17.sp)
          Text(p.detail, color = Soft, fontSize = 12.sp) }
        if (live) Text("NOW", color = Amber, fontWeight = FontWeight.Bold)
        TextButton({ removing = b }) { Text("✕") }
      }
    }
    Text("Tap a class to edit venue or lecturer", color = Soft, fontSize = 12.sp)
    TextButton({ adding = true }) { Text("＋ Add class") }
    YourChanges(store, saved)
  }
  removing?.let { DeleteDialog(store, it, null, { removing = null }, saved) }
  if (adding) AddDialog(store, day, null, { adding = false }, saved)
  editing?.let { b -> DetailsDialog(b.first(), dismiss = { editing = null },
    save = { room, faculty -> b.forEach { store.setDetails(it, room, faculty) }; editing = null; saved() },
    reset = { b.forEach { store.resetDetails(it) }; editing = null; saved() }) }
}

@Composable fun AttendanceScreen(store: Store, days: DayOrderStore, calendar: DayOrderCalendar,
  now: LocalDateTime, saved: () -> Unit) {
  val r = revision
  val today = now.toLocalDate()
  var subjects by remember { mutableStateOf(false) }
  var date by remember { mutableStateOf(today) }
  var editing by remember { mutableStateOf<String?>(null) }
  var removing by remember { mutableStateOf<Period?>(null) }
  var adding by remember { mutableStateOf(false) }
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Tile(!subjects, Modifier.weight(1f), click = { subjects = false }) { Text("Mark") }
      Tile(subjects, Modifier.weight(1f), click = { subjects = true }) { Text("Subjects") }
    }
    if (!subjects) {
      val monday = date.minusDays(date.dayOfWeek.value - 1L)
      Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton({ date = date.minusWeeks(1) }) { Text("‹ Week") }
        TextButton({ date = today }, Modifier.weight(1f)) { Text("$date · Today", textAlign = TextAlign.Center) }
        TextButton({ date = date.plusWeeks(1) }) { Text("Week ›") }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (0L..6L).forEach { i -> val d = monday.plusDays(i)
          Tile(d == date, Modifier.weight(1f), click = { date = d }) {
            Text(d.dayOfWeek.name.take(1), fontSize = 11.sp); Text("${d.dayOfMonth}", fontWeight = FontWeight.Bold) } }
      }
      Text(calendar.label(date), color = Mint)
      val scheduled = periodsOn(store.timetable(), calendar, date).filter { it.busy }
      val list = if (days.isDeclaredHoliday(date)) emptyList() else store.attendancePeriods(date, scheduled)
      fun open(p: Period) = date < today || (date == today && p.start <= hhmm(now.toLocalTime()))
      if (list.isEmpty()) Text("No classes to mark", color = Soft)
      else if (date > today) Text("Marking opens when each class starts", color = Soft)
      val unmarked = list.filter { open(it) && store.mark(date, it) == null }
      if (unmarked.size > 1) Tile(true, Modifier.fillMaxWidth(), accent = Cyan,
        click = { unmarked.forEach { store.setMark(date, it, "P") }; saved() }) {
        Text("✓ Mark ${unmarked.size} unmarked as attended", fontWeight = FontWeight.Bold) }
      val timetableDay = calendar.timetableDay(date)?.let { DayOfWeek.of(it.value).name.lowercase().replaceFirstChar { ch -> ch.uppercase() } }
      if (timetableDay != null && calendar.orderOn(date) != null) {
        TextButton({ adding = true }) { Text("＋ Add class") }
        if (adding) AddDialog(store, timetableDay, date.toString(), { adding = false }, saved)
      }
      removing?.let { DeleteDialog(store, listOf(it), date.toString(), { removing = null }, saved) }
      list.forEach { p ->
        val m = store.mark(date, p)
        GlassCard {
          Text(p.title, color = Mint, fontSize = 18.sp)
          Text(listOfNotNull(clock(p.start), p.faculty, p.smallCode).joinToString(" · "), color = Soft, fontSize = 12.sp)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(Triple("P", "✓ Present", Mint), Triple("A", "✕ Absent", Coral), Triple("C", "⊘ Cancelled", Amber))
              .forEach { (k, label, accent) -> Tile(m == k, Modifier.weight(1f), open(p), accent,
                { store.setMark(date, p, if (m == k) null else k); saved() }) { Text(label, fontSize = 12.sp) } }
          }
        }
      }
      scheduled.forEach { p -> TextButton({ removing = p }) { Text("Delete ${clock(p.start)} ${p.title}", color = Soft, fontSize = 12.sp) } }
      if (store.canUndo()) TextButton({ store.undo(); saved() }) { Text("↶ Undo last mark") }
      HolidayControl(date, calendar, days) { saved() }
    } else {
      val info = store.timetable().filter { it.busy }.groupBy { it.subject }
      store.subjectCounts().forEach { (sub, v) ->
        val first = info[sub]?.first()
        val title = first?.display ?: courseNames[sub] ?: sub
        val small = (info[sub].orEmpty().mapNotNull { it.faculty }.distinct() + listOfNotNull(sub.takeIf { it != title })).joinToString(" · ")
        val (a, c) = v
        val low = needed(a, c) > 0
        Box(Modifier.clickable { editing = sub }) { GlassCard {
          Row { Text(title, Modifier.weight(1f), fontSize = 16.sp)
            Text(if (c == 0) "–" else "${100 * a / c}%", color = if (low) Amber else Mint, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
          if (small.isNotEmpty()) Text(small, color = Soft, fontSize = 12.sp)
          LinearProgressIndicator(progress = { if (c == 0) 0f else a.toFloat() / c },
            modifier = Modifier.fillMaxWidth(), color = if (low) Amber else Mint)
          Text(when { c == 0 -> "Not marked yet"; low -> "$a/$c · attend the next ${needed(a, c)}"
            else -> "$a/$c · can miss ${canMiss(a, c)}" }, color = Soft, fontSize = 13.sp)
        } }
      }
      Text("Tap a subject to edit its counts", color = Soft, fontSize = 12.sp)
    }
  }
  editing?.let { sub -> CountsDialog(courseNames[sub] ?: sub, store.summary()[sub] ?: (0 to 0), dismiss = { editing = null },
    save = { a, c -> store.setCounts(sub, a, c); editing = null; saved() },
    reset = { store.resetCounts(sub); editing = null; saved() }) }
}
