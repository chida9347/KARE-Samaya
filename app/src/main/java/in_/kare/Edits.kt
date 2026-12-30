package in_.kare

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A student's own change; date == null means every week. */
data class Edit(val add: Boolean, val day: String, val start: String, val subject: String, val date: String? = null,
  val hours: Int = 1, val name: String? = null, val faculty: String? = null, val room: String? = null)

fun hour(h: Int) = "%02d:00".format(h)

/** Applied in order, so a class added after a delete stays. */
fun applyEdits(base: List<Period>, edits: List<Edit>): List<Period> = edits.fold(base) { list, e ->
  if (e.add) list + (0 until e.hours).map { i -> val h = e.start.take(2).toInt() + i
    Period(e.day, hour(h), "%02d:50".format(h), "class", e.subject, e.faculty, e.room, e.subject, e.name, e.date) }
  else list.mapNotNull { p ->
    if (p.day != e.day || p.start != e.start || p.subject != e.subject) p
    else if (e.date == null) null else p.copy(hiddenOn = p.hiddenOn + e.date) }
}

@Composable private fun Chips(items: List<Pair<Int, String>>, selected: Int, pick: (Int) -> Unit) =
  Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
    items.forEach { (v, label) -> FilterChip(v == selected, { pick(v) }, { Text(label) }) } }

/** date is null when adding from the Week screen. */
@Composable fun AddDialog(store: Store, day: String, date: String?, close: () -> Unit, saved: () -> Unit) {
  var start by remember { mutableIntStateOf(9) }
  var hours by remember { mutableIntStateOf(1) }
  var weekly by remember { mutableIntStateOf(if (date == null) 1 else 0) }
  var code by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var faculty by remember { mutableStateOf("") }
  var room by remember { mutableStateOf("") }
  val table = store.timetable()
  val length = minOf(hours, 17 - start)
  val scope = if (weekly == 1) null else date
  val clash = table.filter { p -> p.busy && p.day == day && (if (scope == null) p.only == null
    else (p.only == null || p.only == scope) && scope !in p.hiddenOn) && p.start.take(2).toInt() in start until start + length }
  AlertDialog(onDismissRequest = close, title = { Text("Add class · $day") },
    text = { Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
      Chips((9..16).map { it to clock(hour(it)) }, start) { start = it }
      Chips((1..3).map { it to "$it hr" }, hours) { hours = it }
      if (date != null) Chips(listOf(0 to "Only this day", 1 to "Every week"), weekly) { weekly = it }
      OutlinedTextField(code, { code = it.uppercase()
        val known = table.find { p -> p.code == code.trim() }
        if (known != null || courseNames[code.trim()] != null) {
          name = known?.display ?: courseNames[code.trim()].orEmpty(); faculty = known?.faculty.orEmpty() } }, label = { Text("Course code") })
      OutlinedTextField(name, { name = it }, label = { Text("Course name") })
      OutlinedTextField(faculty, { faculty = it }, label = { Text("Lecturer") })
      OutlinedTextField(room, { room = it }, label = { Text("Venue") })
      clash.forEach { Text("Clash: ${clock(it.start)} ${it.title}", color = MaterialTheme.colorScheme.error) }
    } },
    confirmButton = { TextButton({
      if (clash.isNotEmpty()) store.hide(clash, scope)
      val subject = code.trim().ifEmpty { name.trim() }
      store.saveEdits(store.edits() + Edit(true, day, hour(start), subject, scope, length,
        name.trim().ifEmpty { null }, faculty.trim().ifEmpty { null }, room.trim().ifEmpty { null }))
      saved(); close()
    }, enabled = code.isNotBlank() || name.isNotBlank()) { Text(if (clash.isEmpty()) "Add" else "Replace") } },
    dismissButton = { TextButton(close) { Text("Cancel") } })
}

@Composable fun DeleteDialog(store: Store, periods: List<Period>, date: String?, close: () -> Unit, saved: () -> Unit) {
  fun remove(on: String?) { store.hide(periods, on); saved(); close() }
  AlertDialog(onDismissRequest = close, title = { Text("Delete ${periods.first().title}?") },
    text = { Text("Past attendance is kept. You can restore it under Week.") },
    confirmButton = { Column {
      if (date != null) TextButton({ remove(date) }) { Text("Only this day") }
      TextButton({ remove(null) }) { Text("Every week") } } },
    dismissButton = { TextButton(close) { Text("Cancel") } })
}

@Composable fun YourChanges(store: Store, saved: () -> Unit) {
  val list = store.edits()
  if (list.isNotEmpty()) Text("Your changes")
  list.forEachIndexed { i, e -> Row {
    Text("${if (e.add) "Added" else "Deleted"} ${courseNames[e.subject] ?: e.subject} · ${e.date ?: e.day} ${clock(e.start)}", Modifier.weight(1f))
    TextButton({ store.saveEdits(list.filterIndexed { j, _ -> j != i }); saved() }) { Text(if (e.add) "Remove" else "Restore") } } }
}

@Composable fun DboPicker(store: Store, saved: () -> Unit) {
  var open by remember { mutableStateOf(false) }
  TextButton({ open = true }) { Text("Design Build faculty: " + (store.dbo?.replace("|", " · Room ") ?: "choose")) }
  if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text("Your DBO faculty") },
    text = { Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
      dboFaculty.forEach { (f, r) -> TextButton({ store.dbo = "$f|$r"; open = false; saved() }) { Text("$f · $r") } } } },
    confirmButton = { TextButton({ store.dbo = null; open = false; saved() }) { Text("Clear") } })
}
