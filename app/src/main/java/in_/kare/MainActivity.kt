package in_.kare
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*

var revision by mutableIntStateOf(0) // bumps when attendance may have changed

class MainActivity : ComponentActivity() {
  override fun onResume() { super.onResume(); revision++ }
  override fun onCreate(b: Bundle?) { super.onCreate(b)
    val store = Store(this)
    setContent { MaterialTheme(darkColorScheme(primary = Mint, secondary = Cyan, onPrimary = Ink,
      secondaryContainer = Color(0x3322E1F0), onBackground = Color.White)) {
      Backdrop { CompositionLocalProvider(LocalContentColor provides Color.White) { App(store) } } } }
  }
}

@Composable fun Hero(size: Dp) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
  Image(painterResource(R.drawable.logo), "KARE Samaya logo", Modifier.size(size))
  Text("KARE Samaya", fontSize = 30.sp, fontWeight = FontWeight.Bold)
  Text("Your Campus. Your Schedule.", color = Mint)
}
@Composable fun Choices(label: String, items: List<String>, selected: String?, name: (String) -> String = { it.uppercase() }, pick: (String) -> Unit) {
  Text(label, color = Mint)
  Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
    items.forEach { FilterChip(it == selected, { pick(it) }, { Text(name(it)) }) } }
}

@Composable fun Setup(store: Store, done: () -> Unit) {
  val secs = store.ids.filter { "elective" !in it }
  var dept by remember { mutableStateOf<String?>(null) }
  var year by remember { mutableStateOf<String?>(null) }
  var elective by remember { mutableStateOf(store.elective) }
  Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
    Hero(200.dp)
    Choices("Department", secs.map { it.split("-")[0] }.distinct(), dept) { dept = it; year = null }
    dept?.let { d -> Choices("Year", secs.filter { it.startsWith("$d-") }.map { it.split("-")[1] }.distinct(), year) { year = it } }
    if (dept == "ece" && year == "3") Choices("Elective slot (tap again for none)",
      store.ids.filter { "elective" in it }, elective, { it.substringAfter("elective-") }) { elective = if (it == elective) null else it }
    year?.let { y -> val prefix = "$dept-$y-"
      Choices("Section (tap to finish)", secs.filter { it.startsWith(prefix) }, null, { it.removePrefix(prefix).uppercase() }) {
        store.section = it; store.elective = elective; done() } }
    Text("Conceptualised and developed by a Telugu–Kannada-speaking student at KARE. Not an official university app.", fontSize = 12.sp)
  }
}

@Composable fun App(store: Store) {
  var setup by remember { mutableStateOf(store.section == null) }
  if (setup) { Setup(store) { setup = false }; return }
  val table = remember(store.section, store.elective, revision) { store.timetable() }
  var tab by remember { mutableIntStateOf(0) }
  var now by remember { mutableStateOf(LocalDateTime.now()) }
  var date by remember { mutableStateOf(LocalDate.now()) }
  val context = androidx.compose.ui.platform.LocalContext.current
  val scope = rememberCoroutineScope()
  var editingPeriod by remember { mutableStateOf<Period?>(null) }
  var editingSubject by remember { mutableStateOf<String?>(null) }
  fun saved() { revision++; scope.launch { refreshWidget(context) } }
  val dayStore = remember { DayOrderStore(context) }
  val calendar = remember(revision) { dayStore.calendar() }
  fun calendarChanged() { revision++; scope.launch { refreshWidget(context) } }
  LaunchedEffect(Unit) { refreshWidget(context); while (true) { delay(15_000); now = LocalDateTime.now() } }
  Scaffold(containerColor = Color.Transparent, contentColor = Color.White, bottomBar = { NavigationBar(containerColor = Color(0xB3102640)) { listOf("Home", "Week", "Attendance", "Profile").forEachIndexed { i, t ->
    NavigationBarItem(tab == i, { tab = i }, { Text(listOf("⌂", "▦", "✓", "⚙")[i]) }, label = { Text(t) }) } } }) { pad ->
    LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      val r = revision
      when (tab) {
        0 -> {
          val today = now.toLocalDate()
          val s = stateOn(table, calendar, today, hhmm(now.toLocalTime()))
          val upcoming = nextClass(table, calendar, today, hhmm(now.toLocalTime()))
          item { Hero(140.dp) }
          item { Text("${now.toLocalDate().dayName()}, ${now.toLocalDate()} · ${hhmm(now.toLocalTime())}") }
          item { Text(calendar.label(today), color = Mint) }
          item(key = "now$r") { GlassCard { Text(s.message, color = Mint, fontSize = 18.sp)
            s.current?.let { Text(it.title, fontSize = 24.sp); Text("${clock(it.start)} – ${clock(it.end)} · ${it.detail}", color = Soft) }
            upcoming?.let { (d, p) ->
              Text("Next: ${p.title}", fontSize = 22.sp)
              Text("${if (d == today) "Today" else d.toString()} · ${clock(p.start)} · ${p.detail}", color = Soft) } } }
          item { HolidayControl(today, calendar, dayStore) { calendarChanged() } }
          val total = store.summary().values
          item(key = "total$r") { GlassCard { Text(if (total.sumOf { it.second } == 0) "–" else "${100 * total.sumOf { it.first } / total.sumOf { it.second }}%", color = Mint, fontSize = 40.sp)
            Text("Overall attendance", color = Soft) } }
          items(periodsOn(table, calendar, today).filter { it.busy }) { PeriodCard(it) { editingPeriod = it } }
        }
        1 -> table.filter { it.busy }.groupBy { it.day }.forEach { (d, list) ->
          item { Text(d, color = Mint, fontSize = 22.sp) }
          items(list) { PeriodCard(it) { editingPeriod = it } } }
        2 -> {
          item { Row(verticalAlignment = Alignment.CenterVertically) {
            Pill("‹", false) { date = date.minusDays(1) }
            Text("${date.dayName()}\n$date", Modifier.weight(1f).padding(horizontal = 12.dp), color = Mint)
            Pill("›", false) { date = date.plusDays(1) } } }
          item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Today", false) { date = now.toLocalDate() }
            Pill("Next week", false) { date = date.plusWeeks(1) }
          } }
          if (date > now.toLocalDate()) item { Text("Upcoming classes · attendance opens when class starts", color = Soft) }
          item { Text(calendar.label(date), color = Mint) }
          item { HolidayControl(date, calendar, dayStore) { calendarChanged() } }
          val scheduled = periodsOn(table, calendar, date).filter { it.busy }
          val attendance = if (dayStore.isDeclaredHoliday(date)) emptyList()
            else store.attendancePeriods(date, scheduled)
          items(attendance, key = { "$date|${it.start}|${it.subject}|$r" }) { p ->
            val open = date < now.toLocalDate() || (date == now.toLocalDate() && p.start <= hhmm(now.toLocalTime()))
            val m = store.mark(date, p)
            fun set(k: String) { store.setMark(date, p, if (m == k) null else k); revision++; scope.launch { refreshWidget(context) } }
            GlassCard { Text(p.title, color = Mint, fontSize = 18.sp)
              Text("${clock(p.start)} – ${clock(p.end)} · ${p.detail}", color = Soft)
              TextButton(onClick = { editingPeriod = p }) { Text("Edit venue / lecturer") }
              Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Pill("✓ Attended", m == "P", open) { set("P") }
                Pill("✕ Absent", m == "A", open, Coral) { set("A") }
                Pill("Cancelled", m == "C", open, Amber) { set("C") } } } }
          item(key = "undo$r") { Pill("Undo last mark", false, store.canUndo()) { store.undo(); revision++; scope.launch { refreshWidget(context) } } }
          item { Text("By subject", color = Mint, fontSize = 22.sp) }
          items(store.subjectCounts().entries.toList(), key = { "${it.key}$r" }) { (sub, v) -> val (a, c) = v
            GlassCard { Text(sub); Text(if (c == 0) "–" else "%.1f%%".format(100.0 * a / c), color = if (needed(a, c) > 0) Amber else Mint, fontSize = 30.sp)
              Text("$a attended of $c completed", color = Soft)
              if (needed(a, c) > 0) Text("Below 75%: attend the next ${needed(a, c)}", color = Amber)
              TextButton(onClick = { editingSubject = sub }) { Text("Edit counts") } } }
        }
        else -> item { val id = store.section.orEmpty().split("-", limit = 3)
          GlassCard { Text("Department: ${id.getOrElse(0) { "" }.uppercase()}"); Text("Year: ${id.getOrElse(1) { "" }}")
            Text("Section: ${id.getOrElse(2) { "" }.uppercase()}")
            if (id.take(2) == listOf("ece", "3")) Text("Elective: ${store.elective?.substringAfter("elective-") ?: "none"}")
            Pill("Change profile", true) { setup = true }
            Text("KARE Samaya 1.2 · bundled timetable version 1", color = Soft)
            Text("Declared holidays", color = Mint)
            if (dayStore.declaredHolidays().isEmpty()) Text("None", color = Soft)
            dayStore.declaredHolidays().forEach { d ->
              Pill("Undo holiday · $d", false) { dayStore.undoHoliday(d); calendarChanged() }
            }
            Text("Conceptualised and developed by a Telugu–Kannada-speaking student at KARE. Not an official university app.", color = Soft, fontSize = 12.sp) } }
      }
    }
  }
  editingPeriod?.let { p ->
    DetailsDialog(p, dismiss = { editingPeriod = null },
      save = { room, faculty -> store.setDetails(p, room, faculty); editingPeriod = null; saved() },
      reset = { store.resetDetails(p); editingPeriod = null; saved() })
  }
  editingSubject?.let { subject ->
    val counts = store.summary()[subject] ?: (0 to 0)
    CountsDialog(subject, counts, dismiss = { editingSubject = null },
      save = { a, c -> store.setCounts(subject, a, c); editingSubject = null; saved() },
      reset = { store.resetCounts(subject); editingSubject = null; saved() })
  }
}

@Composable fun HolidayControl(date: LocalDate, calendar: DayOrderCalendar, store: DayOrderStore, changed: () -> Unit) {
  var confirm by remember(date) { mutableStateOf(false) }
  if (store.isDeclaredHoliday(date)) {
    Pill("Undo holiday · $date", false) { store.undoHoliday(date); changed() }
  } else if (calendar.orderOn(date) != null) {
    Pill("Declare holiday · $date", false, accent = Amber) { confirm = true }
  }
  if (confirm) AlertDialog(
    onDismissRequest = { confirm = false },
    title = { Text("Declare holiday?") },
    text = { Text("Day Orders after $date will shift. Existing attendance records will be retained.") },
    confirmButton = { TextButton(onClick = { store.declareHoliday(date); confirm = false; changed() }) { Text("Declare") } },
    dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
  )
}

@Composable fun PeriodCard(p: Period, edit: () -> Unit) = GlassCard { Text(p.title, color = Mint, fontSize = 18.sp)
  Text("${clock(p.start)} – ${clock(p.end)} · ${p.detail}", color = Soft)
  TextButton(onClick = edit) { Text("Edit venue / lecturer") } }

@Composable fun DetailsDialog(p: Period, dismiss: () -> Unit, save: (String, String) -> Unit, reset: () -> Unit) {
  var room by remember(p) { mutableStateOf(p.room.orEmpty()) }
  var faculty by remember(p) { mutableStateOf(p.faculty.orEmpty()) }
  AlertDialog(onDismissRequest = dismiss, title = { Text("Edit ${p.title}") },
    text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("${p.day} · ${clock(p.start)}")
      OutlinedTextField(room, { room = it }, label = { Text("Venue") })
      OutlinedTextField(faculty, { faculty = it }, label = { Text("Lecturer") })
      TextButton(onClick = reset) { Text("Restore timetable details") }
    } },
    confirmButton = { TextButton(onClick = { save(room, faculty) }) { Text("Save") } },
    dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}

@Composable fun CountsDialog(subject: String, counts: Pair<Int, Int>, dismiss: () -> Unit,
  save: (Int, Int) -> Unit, reset: () -> Unit) {
  var attended by remember(subject) { mutableStateOf(counts.first.toString()) }
  var completed by remember(subject) { mutableStateOf(counts.second.toString()) }
  val a = attended.toIntOrNull()
  val c = completed.toIntOrNull()
  val valid = a != null && c != null && a >= 0 && c >= a
  AlertDialog(onDismissRequest = dismiss, title = { Text("Edit $subject") },
    text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(attended, { attended = it.filter(Char::isDigit) }, label = { Text("Classes attended") })
      OutlinedTextField(completed, { completed = it.filter(Char::isDigit) }, label = { Text("Classes completed") })
      if (!valid) Text("Completed must be at least attended.", color = Coral)
      TextButton(onClick = reset) { Text("Restore recorded counts") }
    } },
    confirmButton = { TextButton(enabled = valid, onClick = { if (a != null && c != null) save(a, c) }) { Text("Save") } },
    dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}
