package in_.kare

val courseNames: Map<String?, String> = mapOf(
  "213CSE4301" to "Pattern and Anomaly Detection",
  "212CSE1101" to "IT Infrastructure Landscape Overview",
  "212CSE3304" to "Automata and Compiler Design",
  "213ADS4314" to "Business Intelligence",
  "ECE201" to "Probability, Statistics and Random Processes",
  "ECE205" to "Control Systems",
  "ECE206" to "Engineering Electromagnetics",
  "ECE207" to "Electronic Circuit Analysis and Design",
  "ECE208" to "Microcontrollers Programming and Interfacing",
  "212ECE1302" to "Data Communication Networks",
  "212ECE2105" to "Control Systems",
  "212ECE2308" to "Microcontrollers and Interfacing Techniques",
  "212ECE2311" to "Antennas and Radiation",
  "213ECE2328" to "Wireless Communications",
  "213ECE2329" to "RFID Technologies for IoT",
  "213ECE2365" to "RTL Design using HDL",
  "213ECE3313" to "Embedded Linux for IoT Systems")

data class Game(val number: Int, val streak: Int, val best: Int)
/** [next] always differs from the current number, so there are no ties. */
fun guess(g: Game, higher: Boolean, next: Int): Game {
  val streak = if ((next > g.number) == higher) g.streak + 1 else 0
  return Game(next, streak, maxOf(g.best, streak))
}
