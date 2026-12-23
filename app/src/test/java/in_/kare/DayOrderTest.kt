package in_.kare

import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DayOrderTest {
    private val official =
        DayOrderCalendar.parse(File("src/main/assets/dayorder.json").readText())
    private val calendar = DayOrderCalendar(official)

    private fun date(s: String) = LocalDate.parse(s)

    @Test fun officialSchedule() {
        assertEquals(76, official.size)
        mapOf(
            "2026-12-21" to 1, "2026-12-23" to 3, "2026-12-28" to 5,
            "2026-12-29" to 1, "2027-01-04" to 4, "2027-04-23" to 1
        ).forEach { (day, order) -> assertEquals(day, order, calendar.orderOn(date(day))) }
        assertNull(calendar.orderOn(date("2026-12-25")))
    }

    @Test fun declaredHolidayShiftsOrders() {
        val shifted = DayOrderCalendar(official, setOf(date("2026-12-28")))
        assertNull(shifted.orderOn(date("2026-12-28")))
        assertEquals(5, shifted.orderOn(date("2026-12-29")))
        assertEquals(5, shifted.orderOn(date("2027-04-23")))
    }

    @Test fun labels() {
        assertEquals("Mon, 28 Dec · Day 5", calendar.label(date("2026-12-28")))
        assertEquals("Holiday · Next: Mon, 28 Dec · Day 5", calendar.label(date("2026-12-25")))
        assertEquals("No Day Order published", calendar.label(date("2027-04-24")))
    }

    // Example times only, not the real timetable.
    @Test fun hourStates() {
        fun time(s: String) = LocalTime.parse(s)
        val slots = listOf("09:00", "10:00").map { HourSlot(time(it), endOfHour(time(it))) }
        fun at(s: String) = hourStateAt(time(s), slots, false)

        assertTrue(at("08:00") is HourState.BeforeClass)
        assertTrue(at("09:49") is HourState.InClass)
        assertEquals(HourState.Break(slots[1], 10), at("09:50"))
        assertEquals(HourState.Done, at("10:50"))
        assertEquals(HourState.Holiday, hourStateAt(time("09:00"), slots, true))
    }
}
