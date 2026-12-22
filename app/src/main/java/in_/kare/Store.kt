package in_.kare
import android.content.Context
import java.time.*
import java.time.format.TextStyle
import java.util.Locale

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
    return if (e == null) read(id) else merge(read(id), read(e))
  }
  private val marks get() = c.getSharedPreferences("att-$section", 0)
  fun mark(date: LocalDate, p: Period) = marks.getString("$date|${p.start}", null)?.substringBefore('|')
  private val last get() = c.getSharedPreferences("undo-$section", 0)
  fun setMark(date: LocalDate, p: Period, m: String?) {
    val key = "$date|${p.start}"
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
  fun summary() = marks.all.values.map { it.toString().split("|", limit = 2) }
    .filter { it[0] != "C" }.groupBy { it[1] }
    .mapValues { (_, v) -> v.count { it[0] == "P" } to v.size }.toSortedMap()
}
fun LocalDate.dayName(): String = dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
fun hhmm(t: LocalTime) = "%02d:%02d".format(t.hour, t.minute)
fun clock(t: String): String = LocalTime.parse(t).format(java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
