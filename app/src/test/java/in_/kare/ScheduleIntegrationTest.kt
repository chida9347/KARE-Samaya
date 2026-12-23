package in_.kare

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ScheduleIntegrationTest {
  private fun date(s: String) = LocalDate.parse(s)
  private val official = DayOrderCalendar.parse(File("src/main/assets/dayorder.json").readText())
  private val table = parse(File("src/main/assets/timetables/cse-3-24s01.json").readText())

  @Test fun dayOrderSelectsTimetableEvenOnAnotherWeekday() {
    val calendar = DayOrderCalendar(official)
    val periods = periodsOn(table, calendar, date("2026-12-28"))
    assertTrue(periods.isNotEmpty())
    assertTrue(periods.all { it.day == "Friday" })
    assertEquals("213CSE4301", stateOn(table, calendar, date("2026-12-28"), "09:49").current?.code)
    assertNull(stateOn(table, calendar, date("2026-12-28"), "09:50").current)
  }

  @Test fun holidayShiftsAndUndoRestores() {
    val holiday = date("2026-12-28")
    val next = date("2026-12-29")
    val shifted = DayOrderCalendar(official, setOf(holiday))
    assertTrue(periodsOn(table, shifted, holiday).isEmpty())
    assertEquals("Holiday", stateOn(table, shifted, holiday, "09:00").message)
    assertTrue(periodsOn(table, shifted, next).all { it.day == "Friday" })
    assertEquals(5, shifted.orderOn(next))
    assertEquals(1, DayOrderCalendar(official).orderOn(next))
    assertEquals(next, nextClass(table, shifted, holiday, "09:00")?.date)
  }

  @Test fun scheduleBoundsAndGaps() {
    val calendar = DayOrderCalendar(official)
    assertNull(calendar.orderOn(date("2026-12-26")))
    assertEquals("Holiday", stateOn(table, calendar, date("2026-12-26"), "09:00").message)
    assertEquals("No Day Order published", stateOn(table, calendar, date("2027-04-24"), "09:00").message)
    assertNull(nextClass(table, calendar, date("2027-04-24"), "09:00"))
  }

  @Test fun lectureEndsAtFiftyAndOtherSlotsRemainUnchanged() {
    assertEquals("09:50", table.first { it.type == "class" && it.start == "09:00" }.end)
    assertEquals("12:00", table.first { it.type == "lab" && it.start == "11:00" }.end)
    assertEquals("13:00", table.first { it.type == "lab" && it.start == "12:00" }.end)
    assertEquals("14:00", table.first { it.type == "lunch" }.end)
    assertEquals("16:00", table.first { it.type == "special" && it.start == "15:00" }.end)
    val multi = """{"periods":[{"day":"Monday","start":"09:00","end":"11:00","type":"class","raw":"X"}]}"""
    assertEquals("11:00", parse(multi).single().end)
  }
}
