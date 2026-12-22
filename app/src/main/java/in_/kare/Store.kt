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
  fun setMark(date: LocalDate, p: Period, m: String?) = marks.edit().apply {
    if (m == null) remove("$date|${p.start}") else putString("$date|${p.start}", "$m|${p.subject}") }.apply()
  /** subject to (attended, conducted); cancelled hours are not conducted */
  fun summary() = marks.all.values.map { it.toString().split("|", limit = 2) }
    .filter { it[0] != "C" }.groupBy { it[1] }
    .mapValues { (_, v) -> v.count { it[0] == "P" } to v.size }.toSortedMap()
}
fun LocalDate.dayName(): String = dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
fun hhmm(t: LocalTime) = "%02d:%02d".format(t.hour, t.minute)
