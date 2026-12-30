package in_.kare

import org.junit.Assert.*
import org.junit.Test

class GameTest {
  @Test fun quickMaths() {
    assertEquals(Sum(2, 3, 1, 4), reply(Sum(6, 7, 0, 4), 42, 2, 3))
    assertEquals(0, reply(Sum(6, 7, 3, 4), 1, 2, 3).streak)
    assertEquals(3, Sum(2, 2, 0, 0).options.distinct().size)
  }
  @Test fun edits() {
    val p = Period("Monday", "09:00", "09:50", "class", "A", null, null, "A")
    assertTrue(applyEdits(listOf(p), listOf(Edit(false, "Monday", "09:00", "A"))).isEmpty())
    assertEquals(setOf("2027-01-04"), applyEdits(listOf(p), listOf(Edit(false, "Monday", "09:00", "A", "2027-01-04")))[0].hiddenOn)
    assertEquals("10:50", applyEdits(listOf(p), listOf(Edit(true, "Monday", "10:00", "B")))[1].end)
  }
}
