package in_.kare
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.Duration
import java.time.DayOfWeek

data class Period(val day: String, val start: String, val end: String, val type: String,
    val code: String?, val faculty: String?, val room: String?, val raw: String, val name: String? = null,
    val only: String? = null, val hiddenOn: Set<String> = emptySet()) {
  val busy get() = type == "class" || type == "lab" || type == "special"
  val subject get() = code ?: raw
  val display get() = name ?: courseNames[code] ?: subject
  val smallCode get() = code?.takeIf { it != display }
  val title get() = display + if (type == "lab") " (Lab)" else ""
  val detail get() = listOfNotNull(room, faculty, smallCode).joinToString(" · ")
}
data class Now(val message: String, val current: Period?, val next: Period?)

fun parse(json: String): List<Period> {
  val a = JSONObject(json).getJSONArray("periods")
  return (0 until a.length()).map { val o = a.getJSONObject(it)
    fun s(k: String) = if (o.isNull(k)) null else o.getString(k)
    val start = s("start")!!
    val end = s("end")!!
    val type = s("type")!!
    // The source uses hourly slots. Only a single-hour lecture loses the final
    // ten minutes. Keep labs, special sessions and non-class slots unchanged.
    val correctedEnd = if (type == "class" &&
      Duration.between(LocalTime.parse(start), LocalTime.parse(end)).toMinutes() == 60L &&
      LocalTime.parse(start).minute == 0) endOfHour(LocalTime.parse(start)).toString() else end
    Period(s("day")!!, start, correctedEnd, type, s("code"), s("faculty"), s("room"), s("raw") ?: "", s("name")) }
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

/** Manual count corrections remain offsets as individual marks change. */
fun adjustedCounts(base: Pair<Int, Int>, delta: Pair<Int, Int>): Pair<Int, Int> {
  val completed = (base.second + delta.second).coerceAtLeast(0)
  return (base.first + delta.first).coerceIn(0, completed) to completed
}

/** Resolve every dated view through the same published calendar. */
fun periodsOn(all: List<Period>, calendar: DayOrderCalendar, date: LocalDate): List<Period> {
  val day = calendar.timetableDay(date) ?: return emptyList()
  val name = DayOfWeek.of(day.value).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
  val on = date.toString()
  return all.filter { it.day == name && (it.only == null || it.only == on) && on !in it.hiddenOn }.sortedBy { it.start }
}

data class DatedPeriod(val date: LocalDate, val period: Period)

fun stateOn(all: List<Period>, calendar: DayOrderCalendar, date: LocalDate, time: String): Now {
  if (!calendar.isPublished(date)) return Now("No Day Order published", null, null)
  val periods = periodsOn(all, calendar, date)
  if (calendar.orderOn(date) == null) return Now("Holiday", null, null)
  return stateAt(periods, periods.firstOrNull()?.day ?: date.dayName(), time)
}

fun nextClass(all: List<Period>, calendar: DayOrderCalendar, date: LocalDate, time: String): DatedPeriod? {
  var candidate = calendar.nextWorkingDay(date)
  while (true) {
    val day = candidate ?: return null
    val p = periodsOn(all, calendar, day).firstOrNull { it.busy && (day != date || it.start > time) }
    if (p != null) return DatedPeriod(day, p)
    candidate = calendar.nextWorkingDay(day.plusDays(1))
  }
}
