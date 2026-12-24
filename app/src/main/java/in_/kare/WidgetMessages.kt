package in_.kare

import java.time.DayOfWeek
import java.time.LocalTime

enum class WidgetMode { MORNING, CLASSES, ATTENDANCE, STICKER }

fun widgetMode(time: LocalTime): WidgetMode = when (time.hour) {
  in 0..8 -> WidgetMode.MORNING
  in 9..16 -> WidgetMode.CLASSES
  17, 19, 21, 23 -> WidgetMode.ATTENDANCE
  else -> WidgetMode.STICKER
}

fun lunchMessage(day: DayOfWeek): String = when (day) {
  DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY -> "It's chicken time!"
  DayOfWeek.TUESDAY, DayOfWeek.THURSDAY -> "It's egg time!"
  else -> "Eat something!"
}

fun stickerCaption(hour: Int): String = when (hour) {
  18 -> "Dance break!"
  19 -> "Brain on battery saver"
  20 -> "Study mode activated"
  21 -> "You got this!"
  22 -> "Sleepy scholar"
  else -> "One last stretch!"
}
