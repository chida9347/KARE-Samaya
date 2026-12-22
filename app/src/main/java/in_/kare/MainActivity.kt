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
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.delay
import java.time.*

val Navy = Color(0xFF0B1F3A); val Teal = Color(0xFF14B8A6); val Amber = Color(0xFFF2A93B)

class MainActivity : ComponentActivity() {
  override fun onCreate(b: Bundle?) { super.onCreate(b)
    val store = Store(this)
    setContent { MaterialTheme(darkColorScheme(primary = Teal, secondary = Amber, background = Navy,
      surface = Navy, surfaceVariant = Color(0xFF142D50), onPrimary = Navy)) { Surface(Modifier.fillMaxSize()) { App(store) } } }
  }
}

@Composable fun Hero(size: Dp) = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
  Image(painterResource(R.drawable.logo), "KARE Samaya logo", Modifier.size(size))
  Text("KARE Samaya", fontSize = 30.sp, fontWeight = FontWeight.Bold)
  Text("Your Campus. Your Schedule.", color = Amber)
}
@Composable fun Box1(content: @Composable ColumnScope.() -> Unit) =
  Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), content = content) }
@Composable fun Choices(label: String, items: List<String>, selected: String?, name: (String) -> String = { it.uppercase() }, pick: (String) -> Unit) {
  Text(label, color = Teal)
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
  LaunchedEffect(Unit) { TodayWidget().updateAll(context); while (true) { delay(15_000); now = LocalDateTime.now() } }
  Scaffold(bottomBar = { NavigationBar { listOf("Home", "Week", "Attendance", "Profile").forEachIndexed { i, t ->
    NavigationBarItem(tab == i, { tab = i }, { Text(listOf("⌂", "▦", "✓", "⚙")[i]) }, label = { Text(t) }) } } }) { pad ->
    LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      when (tab) {
        0 -> {
          val s = stateAt(table, now.toLocalDate().dayName(), hhmm(now.toLocalTime()))
          item { Hero(140.dp) }
          item { Text("${now.toLocalDate().dayName()}, ${now.toLocalDate()} · ${hhmm(now.toLocalTime())}") }
          item { Box1 { Text(s.message, color = Amber, fontSize = 22.sp)
            s.current?.let { Text(it.title, fontSize = 20.sp); Text(it.detail); Text("Ends ${it.end}") }
            s.next?.let { val m = Duration.between(now.toLocalTime(), LocalTime.parse(it.start)).toMinutes()
              Text("Next: ${it.title} at ${it.start} (in $m min)"); Text(it.detail) } } }
          val total = store.summary().values
          item { Text("Overall attendance: " + if (total.isEmpty()) "not marked yet" else "${100 * total.sumOf { it.first } / total.sumOf { it.second }}%") }
          items(table.filter { it.day == now.toLocalDate().dayName() && it.busy }) { Box1 { Text("${it.start}–${it.end}  ${it.title}"); Text(it.detail) } }
        }
        1 -> table.filter { it.busy }.groupBy { it.day }.forEach { (d, list) ->
          item { Text(d, color = Teal, fontSize = 20.sp) }
          items(list) { Box1 { Text("${it.start}–${it.end}  ${it.title}"); Text(it.detail) } } }
        2 -> {
          version.let { }
          item { Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton({ date = date.minusDays(1) }) { Text("‹ Prev") }; Text("${date.dayName()}\n$date", Modifier.weight(1f))
            TextButton({ date = date.plusDays(1) }, enabled = date < now.toLocalDate()) { Text("Next ›") } } }
          items(table.filter { it.day == date.dayName() && it.busy }, key = { "$date${it.start}$version" }) { p ->
            val open = date < now.toLocalDate() || (date == now.toLocalDate() && p.start <= hhmm(now.toLocalTime()))
            val m = store.mark(date, p)
            Box1 { Text("${p.start}  ${p.title}")
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("P" to "Attended", "A" to "Absent", "C" to "Cancelled").forEach { (k, label) ->
                  FilterChip(m == k, { store.setMark(date, p, if (m == k) null else k); version++ }, { Text(label) }, enabled = open) } } } }
          item { Text("By subject", color = Teal, fontSize = 20.sp) }
          items(store.summary().entries.toList()) { (sub, v) -> val (a, c) = v
            Box1 { Text(sub); Text("$a / $c attended · ${"%.1f".format(100.0 * a / c)}%")
              if (needed(a, c) > 0) Text("Below 75%: attend the next ${needed(a, c)}", color = Amber) } }
        }
        else -> item { Box1 { Text("Section: ${store.section?.uppercase()}"); Text("Timetable version 1 (bundled)")
          Button({ setup = true }) { Text("Change profile") }
          Text("Conceptualised and developed by a Telugu–Kannada-speaking student at KARE.") } }
      }
    }
  }
}
