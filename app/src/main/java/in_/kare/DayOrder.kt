package in_.kare

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The official schedule, with any dates the student marked as declared holidays. */
class DayOrderCalendar(
    official: Map<LocalDate, Int>,
    declared: Set<LocalDate> = emptySet()
) {
    private val dates = official.keys.sorted()
    private val first = dates.firstOrNull()
    private val last = dates.lastOrNull()

    // Remaining working days take the orders in sequence. Orders pushed past the end are dropped.
    private val effective: Map<LocalDate, Int> =
        dates.filterNot { it in declared }
            .zip(dates.map { official.getValue(it) })
            .toMap()

    fun isPublished(date: LocalDate) =
        first != null && last != null && !date.isBefore(first) && !date.isAfter(last)

    /** Day Order 1-5, or null on a holiday or outside the semester. */
    fun orderOn(date: LocalDate): Int? = effective[date]

    /** Which weekday timetable to use: Day 1 = Monday ... Day 5 = Friday. */
    fun timetableDay(date: LocalDate): DayOfWeek? = orderOn(date)?.let { DayOfWeek.of(it) }

    fun nextWorkingDay(from: LocalDate): LocalDate? =
        effective.keys.firstOrNull { !it.isBefore(from) }

    fun label(date: LocalDate): String {
        if (!isPublished(date)) return "No Day Order published"
        orderOn(date)?.let { return format(date, it) }
        val next = nextWorkingDay(date) ?: return "Holiday"
        return "Holiday · Next: " + format(next, effective.getValue(next))
    }

    private fun format(date: LocalDate, order: Int) =
        date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)) + " · Day $order"

    companion object {
        private val entry = Regex("\"(\\d{4}-\\d{2}-\\d{2})\"\\s*:\\s*([1-5])")

        fun parse(json: String): Map<LocalDate, Int> =
            entry.findAll(json).associate {
                LocalDate.parse(it.groupValues[1]) to it.groupValues[2].toInt()
            }
    }
}

/** Loads the schedule asset and remembers declared holidays. */
class DayOrderStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("day_order", Context.MODE_PRIVATE)

    private fun declared(): Set<String> =
        prefs.getStringSet("declared", emptySet()).orEmpty().toSet()

    fun calendar(): DayOrderCalendar {
        val json = context.assets.open("dayorder.json").bufferedReader().use { it.readText() }
        return DayOrderCalendar(
            DayOrderCalendar.parse(json),
            declared().map { LocalDate.parse(it) }.toSet()
        )
    }

    fun isDeclaredHoliday(date: LocalDate) = date.toString() in declared()

    fun declaredHolidays(): List<LocalDate> = declared().map { LocalDate.parse(it) }.sortedDescending()

    fun declareHoliday(date: LocalDate) {
        if (calendar().orderOn(date) == null) return
        prefs.edit().putStringSet("declared", declared() + date.toString()).apply()
    }

    fun undoHoliday(date: LocalDate) {
        prefs.edit().putStringSet("declared", declared() - date.toString()).apply()
    }
}
