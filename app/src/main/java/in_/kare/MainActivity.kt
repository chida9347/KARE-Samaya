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
  val table = remember { store.timetable() }
  var tab by remember { mutableIntStateOf(0) }
  var now by remember { mutableStateOf(LocalDateTime.now()) }
  var date by remember { mutableStateOf(LocalDate.now()) }
  var version by remember { mutableIntStateOf(0) }
  val context = androidx.compose.ui.platform.LocalContext.current
  val scope = rememberCoroutineScope()
  LaunchedEffect(Unit) { refreshWidget(context); while (true) { delay(15_000); now = LocalDateTime.now() } }
  Scaffold(containerColor = Color.Transparent, contentColor = Color.White, bottomBar = { NavigationBar(containerColor = Color(0xB3102640)) { listOf("Home", "Week", "Attendance", "Profile").forEachIndexed { i, t ->
    NavigationBarItem(tab == i, { tab = i }, { Text(listOf("⌂", "▦", "✓", "⚙")[i]) }, label = { Text(t) }) } } }) { pad ->
    LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      val r = revision
      when (tab) {
        0 -> {
          val s = stateAt(table, now.toLocalDate().dayName(), hhmm(now.toLocalTime()))
          item { Hero(140.dp) }
          item { Text("${now.toLocalDate().dayName()}, ${now.toLocalDate()} · ${hhmm(now.toLocalTime())}") }
          item(key = "now$r") { GlassCard { Text(s.message, color = Mint, fontSize = 18.sp)
            s.current?.let { Text(it.title, fontSize = 24.sp); Text("${clock(it.start)} – ${clock(it.end)} · ${it.detail}", color = Soft) }
            s.next?.let { val m = Duration.between(now.toLocalTime(), LocalTime.parse(it.start)).toMinutes()
              Text("Next: ${it.title}", fontSize = 22.sp); Text("${clock(it.start)} (in $m min) · ${it.detail}", color = Soft) } } }
          val total = store.summary().values
          item(key = "total$r") { GlassCard { Text(if (total.isEmpty()) "–" else "${100 * total.sumOf { it.first } / total.sumOf { it.second }}%", color = Mint, fontSize = 40.sp)
            Text("Overall attendance", color = Soft) } }
          items(table.filter { it.day == now.toLocalDate().dayName() && it.busy }) { PeriodCard(it) }
        }
        1 -> table.filter { it.busy }.groupBy { it.day }.forEach { (d, list) ->
          item { Text(d, color = Mint, fontSize = 22.sp) }
          items(list) { PeriodCard(it) } }
        2 -> {
          item { Row(verticalAlignment = Alignment.CenterVertically) {
            Pill("‹", false) { date = date.minusDays(1) }
            Text("${date.dayName()}\n$date", Modifier.weight(1f).padding(horizontal = 12.dp), color = Mint)
            Pill("›", false, date < now.toLocalDate()) { date = date.plusDays(1) } } }
          items(table.filter { it.day == date.dayName() && it.busy }, key = { "$date${it.start}$r" }) { p ->
            val open = date < now.toLocalDate() || (date == now.toLocalDate() && p.start <= hhmm(now.toLocalTime()))
            val m = store.mark(date, p)
            fun set(k: String) { store.setMark(date, p, if (m == k) null else k); revision++; scope.launch { refreshWidget(context) } }
            GlassCard { Text(p.title, color = Mint, fontSize = 18.sp)
              Text("${clock(p.start)} – ${clock(p.end)} · ${p.detail}", color = Soft)
              Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Pill("✓ Attended", m == "P", open) { set("P") }
                Pill("✕ Absent", m == "A", open, Coral) { set("A") }
                Pill("Cancelled", m == "C", open, Amber) { set("C") } } } }
          item(key = "undo$r") { Pill("Undo last mark", false, store.canUndo()) { store.undo(); revision++; scope.launch { refreshWidget(context) } } }
          item { Text("By subject", color = Mint, fontSize = 22.sp) }
          items(store.summary().entries.toList(), key = { "${it.key}$r" }) { (sub, v) -> val (a, c) = v
            GlassCard { Text(sub); Text("%.1f%%".format(100.0 * a / c), color = if (needed(a, c) > 0) Amber else Mint, fontSize = 30.sp)
              Text("$a attended of $c completed", color = Soft)
              if (needed(a, c) > 0) Text("Below 75%: attend the next ${needed(a, c)}", color = Amber) } }
        }
        else -> item { val id = store.section.orEmpty().split("-", limit = 3)
          GlassCard { Text("Department: ${id.getOrElse(0) { "" }.uppercase()}"); Text("Year: ${id.getOrElse(1) { "" }}")
            Text("Section: ${id.getOrElse(2) { "" }.uppercase()}")
            if (id.take(2) == listOf("ece", "3")) Text("Elective: ${store.elective?.substringAfter("elective-") ?: "none"}")
            Pill("Change profile", true) { setup = true }
            Text("KARE Samaya 1.0 · bundled timetable version 1", color = Soft)
            Text("Conceptualised and developed by a Telugu–Kannada-speaking student at KARE. Not an official university app.", color = Soft, fontSize = 12.sp) } }
      }
    }
  }
}

@Composable fun PeriodCard(p: Period) = GlassCard { Text(p.title, color = Mint, fontSize = 18.sp)
  Text("${clock(p.start)} – ${clock(p.end)} · ${p.detail}", color = Soft) }
