package in_.kare

import java.io.File
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class ImportedSchedulesTest {
  private val folder = File("src/main/assets/timetables")

  @Test fun importedSectionsHaveValidSlots() {
    val files = folder.listFiles()!!.filter {
      it.name.startsWith("cse-2-") || it.name.startsWith("it-3-")
    }
    assertEquals(18, files.size)
    for (file in files) {
      val periods = parse(file.readText())
      assertEquals(file.name, 40, periods.size)
      assertEquals(file.name, 40, periods.map { it.day to it.start }.distinct().size)
      for (p in periods) {
        assertTrue(file.name, LocalTime.parse(p.end).isAfter(LocalTime.parse(p.start)))
      }
    }
  }

  @Test fun representativeClasses() {
    val cse = parse(File(folder, "cse-2-25s01.json").readText())
    val first = cse.first { it.day == "Monday" && it.start == "09:00" }
    assertEquals("CSE205", first.code)
    assertEquals("11404", first.room)
    assertEquals("09:50", first.end)
    val it = parse(File(folder, "it-3-a.json").readText()).first()
    assertEquals("212INT2306", it.code)
    assertEquals("Dr.S.Hemaswathi", it.faculty)
    assertEquals("8508", it.room)
    assertEquals("09:50", it.end)
  }
}
