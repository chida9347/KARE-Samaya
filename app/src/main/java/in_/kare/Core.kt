package in_.kare
import org.json.JSONObject

data class Period(val day: String, val start: String, val end: String, val type: String,
    val code: String?, val faculty: String?, val room: String?, val raw: String) {
  val busy get() = type == "class" || type == "lab" || type == "special"
  val subject get() = code ?: raw
  val title get() = subject + if (type == "lab") " (Lab)" else ""
  val detail get() = listOfNotNull(room, faculty).joinToString(" · ")
}
data class Now(val message: String, val current: Period?, val next: Period?)

fun parse(json: String): List<Period> {
  val a = JSONObject(json).getJSONArray("periods")
  return (0 until a.length()).map { val o = a.getJSONObject(it)
    fun s(k: String) = if (o.isNull(k)) null else o.getString(k)
    Period(s("day")!!, s("start")!!, s("end")!!, s("type")!!, s("code"), s("faculty"), s("room"), s("raw") ?: "") }
}
/** Elective classes fill only the section's free hours. */
fun merge(base: List<Period>, extra: List<Period>) = base.map { b ->
  if (b.type == "free") extra.find { it.busy && it.day == b.day && it.start == b.start } ?: b else b }

fun stateAt(all: List<Period>, day: String, time: String): Now {
  val today = all.filter { it.day == day && it.busy }.sortedBy { it.start }
  val cur = today.find { time >= it.start && time < it.end }
  val next = today.find { it.start > time }
  val msg = when {
    today.isEmpty() -> "No classes today"
    cur != null -> "Now in class"
    next == null -> "You're done for today!"
    time < today.first().start -> "Your day starts soon"
    else -> "Enjoy your break!"
  }
  return Now(msg, cur, next)
}
fun needed(attended: Int, conducted: Int) = maxOf(0, 3 * conducted - 4 * attended)
