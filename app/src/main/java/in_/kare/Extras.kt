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

data class Sum(val a: Int, val b: Int, val streak: Int, val best: Int) {
  val answer get() = a * b
  val options get() = listOf(answer, answer + a, answer - b).let { l -> val k = (a * 7 + b) % 3; l.drop(k) + l.take(k) }
}
fun reply(s: Sum, pick: Int, nextA: Int, nextB: Int): Sum {
  val streak = if (pick == s.answer) s.streak + 1 else 0
  return Sum(nextA, nextB, streak, maxOf(s.best, streak))
}
