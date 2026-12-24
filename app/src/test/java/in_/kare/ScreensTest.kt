package in_.kare

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreensTest {
  private fun p(start: String, end: String, code: String) = Period("Monday", start, end, "class", code, null, null, code)
  @Test fun joinsBackToBackHours() = assertEquals(listOf(2, 1),
    blocks(listOf(p("09:00", "09:50", "A"), p("10:00", "10:50", "A"), p("11:00", "11:50", "B"))).map { it.size })
  @Test fun missAllowance() { assertEquals(1, canMiss(4, 4)); assertEquals(0, canMiss(1, 4)) }
}
