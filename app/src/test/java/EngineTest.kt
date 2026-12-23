import in_.kare.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class EngineTest {
  private val t = parse(File("src/main/assets/timetables/ece-2-a.json").readText())
  private fun at(time: String, day: String = "Monday") = stateAt(t, day, time)
  @Test fun beforeFirst() = assertEquals("Your day starts soon", at("08:00").message)
  @Test fun firstClass() = assertEquals("ECE201", at("09:30").current?.code)
  @Test fun boundary() {
    assertNull(at("09:50").current)
    assertEquals("Enjoy your break!", at("09:50").message)
    assertEquals("ECE208", at("10:00").current?.code)
  }
  @Test fun breakHasNoCurrent() { val s = at("12:30"); assertNull(s.current); assertEquals("Enjoy your break!", s.message); assertEquals("14:00", s.next?.start) }
  @Test fun done() = assertEquals("You're done for today!", at("17:00").message)
  @Test fun weekend() = assertEquals("No classes today", at("10:00", "Sunday").message)
  @Test fun target() { assertEquals(2, needed(1, 2)); assertEquals(0, needed(0, 0)) }
}
