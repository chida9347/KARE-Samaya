package in_.kare

import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class WidgetMessagesTest {
  @Test fun modesAtBoundaries() {
    fun mode(t: String) = widgetMode(LocalTime.parse(t))
    assertEquals(WidgetMode.MORNING, mode("00:00"))
    assertEquals(WidgetMode.MORNING, mode("08:59"))
    assertEquals(WidgetMode.CLASSES, mode("09:00"))
    assertEquals(WidgetMode.CLASSES, mode("16:59"))
    assertEquals(WidgetMode.ATTENDANCE, mode("17:00"))
    assertEquals(WidgetMode.STICKER, mode("18:00"))
    assertEquals(WidgetMode.ATTENDANCE, mode("23:59"))
  }
  @Test fun foodAndCaptions() {
    assertEquals("It's chicken time!", lunchMessage(DayOfWeek.MONDAY))
    assertEquals("It's chicken time!", lunchMessage(DayOfWeek.WEDNESDAY))
    assertEquals("It's egg time!", lunchMessage(DayOfWeek.TUESDAY))
    assertEquals("It's egg time!", lunchMessage(DayOfWeek.THURSDAY))
    assertEquals("Eat something!", lunchMessage(DayOfWeek.FRIDAY))
    assertEquals(6, (18..23).map(::stickerCaption).distinct().size)
  }
  @Test fun countCorrectionsFollowMarks() {
    assertEquals(4 to 5, adjustedCounts(1 to 2, 3 to 3))
    assertEquals(5 to 6, adjustedCounts(2 to 3, 3 to 3))
    assertEquals(0 to 0, adjustedCounts(1 to 2, -3 to -4))
  }
}
