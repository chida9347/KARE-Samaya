package in_.kare

import java.time.Duration
import java.time.LocalTime

data class HourSlot(val start: LocalTime, val end: LocalTime)

sealed interface HourState {
    data class BeforeClass(val next: HourSlot, val minutes: Long) : HourState
    data class InClass(val slot: HourSlot, val minutesLeft: Long) : HourState
    data class Break(val next: HourSlot, val minutes: Long) : HourState
    object Done : HourState
    object Holiday : HourState
}

/** A class that starts in the hour of [lastHourStart] ends at :50. */
fun endOfHour(lastHourStart: LocalTime): LocalTime =
    if (lastHourStart.minute < 50) lastHourStart.withMinute(50)
    else lastHourStart.plusHours(1).withMinute(50)

fun hourStateAt(now: LocalTime, slots: List<HourSlot>, holiday: Boolean): HourState {
    if (holiday) return HourState.Holiday
    val sorted = slots.sortedBy { it.start }

    fun minutesTo(time: LocalTime) = (Duration.between(now, time).seconds + 59) / 60

    sorted.firstOrNull { !now.isBefore(it.start) && now.isBefore(it.end) }
        ?.let { return HourState.InClass(it, minutesTo(it.end)) }

    val next = sorted.firstOrNull { it.start.isAfter(now) } ?: return HourState.Done
    return if (next == sorted.first()) HourState.BeforeClass(next, minutesTo(next.start))
    else HourState.Break(next, minutesTo(next.start))
}
