package in_.kare

import org.junit.Assert.*
import org.junit.Test

class UpdateTest {
  @Test fun versions() {
    assertTrue(isNewer("v1.5", "1.4")); assertTrue(isNewer("v1.10", "1.9"))
    assertFalse(isNewer("v1.4.0", "1.4")); assertFalse(isNewer("v1.0.0", "1.4"))
  }
}
