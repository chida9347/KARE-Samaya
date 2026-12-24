package in_.kare

import org.junit.Assert.assertEquals
import org.junit.Test

class GameTest {
  @Test fun streak() {
    assertEquals(Game(8, 1, 3), guess(Game(5, 0, 3), true, 8))
    assertEquals(Game(2, 0, 3), guess(Game(5, 3, 3), true, 2))
  }
}
