package in_.kare
import android.content.Context
import java.time.*
import java.time.format.TextStyle
import java.util.Locale
import org.json.JSONObject
import org.json.JSONArray

class Store(private val c: Context) {
  private val prefs = c.getSharedPreferences("profile", 0)
  val ids = c.assets.list("timetables")!!.map { it.removeSuffix(".json") }.sorted()
  var section: String? get() = prefs.getString("section", null)?.takeIf { it in ids }
    set(v) = prefs.edit().putString("section", v).apply()
  var elective: String? get() = prefs.getString("elective", null)
    set(v) = prefs.edit().putString("elective", v).apply()
  private fun read(id: String) = parse(c.assets.open("timetables/$id.json").bufferedReader().readText())
  fun timetable(): List<Period> {
    val id = section ?: return emptyList()
    val e = elective?.takeIf { id.startsWith("ece-3") }
    val base = if (e == null) read(id) else merge(read(id), read(e))
    val dbo = prefs.getString("dbo", null)?.split("|")
    return applyEdits(base, edits()).map { q ->
      val p = if (dbo != null && "DESIGN BUILD" in q.raw.uppercase()) q.copy(faculty = dbo[0], room = dbo[1]) else q
      val saved = details.getString(detailKey(p), null)?.let { JSONObject(it) }
      if (saved == null) p else p.copy(room = saved.optString("room").ifBlank { null },
        faculty = saved.optString("faculty").ifBlank { null })
    }
  }
  var dbo: String? get() = prefs.getString("dbo", null)
    set(v) = prefs.edit().putString("dbo", v).apply()
  private val changes get() = c.getSharedPreferences("edits-$section", 0)
  fun edits(): List<Edit> = JSONArray(changes.getString("list", "[]")).let { a ->
    (0 until a.length()).map { val o = a.getJSONObject(it)
      fun s(k: String) = o.optString(k).ifBlank { null }
      Edit(o.getBoolean("add"), s("day")!!, s("start")!!, s("subject")!!, s("date"), o.optInt("hours", 1), s("name"), s("faculty"), s("room")) } }
  fun saveEdits(list: List<Edit>) = changes.edit().putString("list", JSONArray(list.map {
    JSONObject().put("add", it.add).put("day", it.day).put("start", it.start).put("subject", it.subject)
      .putOpt("date", it.date).put("hours", it.hours).putOpt("name", it.name).putOpt("faculty", it.faculty).putOpt("room", it.room) }).toString()).apply()
  fun hide(periods: List<Period>, date: String?) = saveEdits(edits() + periods.map { Edit(false, it.day, it.start, it.subject, date) })
  private val details get() = c.getSharedPreferences("details-$section", 0)
  private fun detailKey(p: Period) = "${p.day}|${p.start}|${p.subject}"
  fun setDetails(p: Period, room: String, faculty: String) {
    val value = JSONObject().put("room", room.trim()).put("faculty", faculty.trim())
    details.edit().putString(detailKey(p), value.toString()).apply()
  }
  fun resetDetails(p: Period) = details.edit().remove(detailKey(p)).apply()
  private val marks get() = c.getSharedPreferences("att-$section", 0)
  // Keep legacy keys. If a holiday shifts a different subject into a recorded
  // slot, keep the original record and store the new one under its subject.
  private fun markKey(date: LocalDate, p: Period): String {
    val base = "$date|${p.start}"
    val alternate = "$base|${p.subject}"
    if (marks.contains(alternate)) return alternate
    val existing = marks.getString(base, null)
    return if (existing == null || existing.substringAfter('|', "") == p.subject) base
      else alternate
  }
  fun mark(date: LocalDate, p: Period) = marks.getString(markKey(date, p), null)?.substringBefore('|')
  /** Include saved classes from before Day Order integration, even if their
   * dates or subjects no longer match the published schedule. */
  fun attendancePeriods(date: LocalDate, scheduled: List<Period>): List<Period> {
    val recorded = marks.all.entries.filter { it.key.substringBefore('|') == date.toString() }
      .mapNotNull { entry ->
        val start = entry.key.split('|').getOrNull(1) ?: return@mapNotNull null
        val subject = entry.value.toString().substringAfter('|', "")
        if (subject.isEmpty()) return@mapNotNull null
        scheduled.find { it.start == start && it.subject == subject }
          ?: timetable().find { it.start == start && it.subject == subject }
          ?: run {
            val end = runCatching { LocalTime.parse(start).plusMinutes(50).toString() }.getOrNull()
              ?: return@mapNotNull null
            Period(date.dayName(), start, end, "class", subject, null, null, subject)
          }
      }
    return (scheduled + recorded).distinctBy { it.start to it.subject }.sortedBy { it.start }
  }
  private val last get() = c.getSharedPreferences("undo-$section", 0)
  fun setMark(date: LocalDate, p: Period, m: String?) {
    val key = markKey(date, p)
    val old = marks.getString(key, null)
    val new = m?.let { "$it|${p.subject}" }
    if (old == new) return
    last.edit().putString("key", key).putString("old", old).apply()
    write(key, new)
  }
  private fun write(key: String, v: String?) = marks.edit().apply { if (v == null) remove(key) else putString(key, v) }.apply()
  fun canUndo() = last.contains("key")
  /** Reverses the latest change, from the app or the widget (one step). */
  fun undo() {
    val key = last.getString("key", null) ?: return
    write(key, last.getString("old", null))
    last.edit().clear().apply()
  }
  /** subject to (attended, conducted); cancelled hours are not conducted */
  private fun recordedSummary(): Map<String, Pair<Int, Int>> {
    val holidays = DayOrderStore(c).declaredHolidays().map { it.toString() }.toSet()
    // Keep both records when a shifted schedule changes a subject. Select the
    // subject currently scheduled for that slot, including after holiday undo.
    val calendar = DayOrderStore(c).calendar()
    val table by lazy { timetable() }
    val slots = marks.all.entries.filter { it.key.substringBefore('|') !in holidays }
      .groupBy { it.key.split('|').take(2).joinToString("|") }
      .map { (slot, entries) ->
        if (entries.size == 1) entries.first()
        else {
          val date = LocalDate.parse(slot.substringBefore('|'))
          val start = slot.substringAfter('|')
          val subject = periodsOn(table, calendar, date).find { it.start == start }?.subject
          entries.firstOrNull { it.value.toString().substringAfter('|', "") == subject }
            ?: entries.firstOrNull { it.key.count { ch -> ch == '|' } == 1 } ?: entries.first()
        }
      }
    return slots.map { it.value.toString().split("|", limit = 2) }
    .filter { it.size == 2 && it[0] != "C" }.groupBy { it[1] }
    .mapValues { (_, v) -> v.count { it[0] == "P" } to v.size }.toSortedMap()
  }
  private val adjustments get() = c.getSharedPreferences("counts-$section", 0)
  fun summary(): Map<String, Pair<Int, Int>> {
    val recorded = recordedSummary()
    return (recorded.keys + adjustments.all.keys).associateWith { subject ->
      val base = recorded[subject] ?: (0 to 0)
      val delta = adjustments.getString(subject, null)?.split('|')
      adjustedCounts(base, (delta?.getOrNull(0)?.toIntOrNull() ?: 0) to
        (delta?.getOrNull(1)?.toIntOrNull() ?: 0))
    }.toSortedMap()
  }
  fun subjectCounts(): Map<String, Pair<Int, Int>> {
    val counts = summary()
    return (timetable().filter { it.busy }.map { it.subject }.toSet() + counts.keys)
      .associateWith { counts[it] ?: (0 to 0) }.toSortedMap()
  }
  fun setCounts(subject: String, attended: Int, completed: Int) {
    require(attended >= 0 && completed >= attended)
    val base = recordedSummary()[subject] ?: (0 to 0)
    adjustments.edit().putString(subject, "${attended - base.first}|${completed - base.second}").apply()
  }
  fun resetCounts(subject: String) = adjustments.edit().remove(subject).apply()
}
fun LocalDate.dayName(): String = dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
fun hhmm(t: LocalTime) = "%02d:%02d".format(t.hour, t.minute)
fun clock(t: String): String = LocalTime.parse(t).format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
