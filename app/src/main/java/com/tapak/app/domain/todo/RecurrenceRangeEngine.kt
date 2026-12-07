package com.tapak.app.domain.todo

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

sealed interface RecurrencePreset {
  data object None : RecurrencePreset
  data object Daily : RecurrencePreset
  data object Weekdays : RecurrencePreset
  data class WeeklyDays(val days: Set<DayOfWeek>) : RecurrencePreset
  data class MonthlyDate(val dayOfMonth: Int) : RecurrencePreset
  data class CustomInterval(val everyDays: Int) : RecurrencePreset
}

object RecurrenceRangeEngine {

  const val SUN_BIT = 1 shl 0 // 1
  const val MON_BIT = 1 shl 1 // 2
  const val TUE_BIT = 1 shl 2 // 4
  const val WED_BIT = 1 shl 3 // 8
  const val THU_BIT = 1 shl 4 // 16
  const val FRI_BIT = 1 shl 5 // 32
  const val SAT_BIT = 1 shl 6 // 64
  const val ALL_DAYS_MASK = 0b1111111

  val orderedSundayToSaturday =
    listOf(
      DayOfWeek.SUNDAY,
      DayOfWeek.MONDAY,
      DayOfWeek.TUESDAY,
      DayOfWeek.WEDNESDAY,
      DayOfWeek.THURSDAY,
      DayOfWeek.FRIDAY,
      DayOfWeek.SATURDAY,
    )

  fun bitForDayOfWeek(dayOfWeek: DayOfWeek): Int =
    when (dayOfWeek) {
      DayOfWeek.SUNDAY -> SUN_BIT
      DayOfWeek.MONDAY -> MON_BIT
      DayOfWeek.TUESDAY -> TUE_BIT
      DayOfWeek.WEDNESDAY -> WED_BIT
      DayOfWeek.THURSDAY -> THU_BIT
      DayOfWeek.FRIDAY -> FRI_BIT
      DayOfWeek.SATURDAY -> SAT_BIT
    }

  fun isDaySelected(mask: Int, dayOfWeek: DayOfWeek): Boolean =
    (mask and bitForDayOfWeek(dayOfWeek)) != 0

  fun toggleDayBit(mask: Int, dayOfWeek: DayOfWeek): Int =
    mask xor bitForDayOfWeek(dayOfWeek)

  fun maskToDaySet(mask: Int): Set<DayOfWeek> =
    orderedSundayToSaturday.filter { isDaySelected(mask, it) }.toSet()

  fun daySetToMask(days: Set<DayOfWeek>): Int =
    days.fold(0) { acc, day -> acc or bitForDayOfWeek(day) }

  fun computeNextDueDate(
    currentDueDate: LocalDate,
    repeatWeekdaysMask: Int,
    startEpochDay: Long? = null,
    endEpochDay: Long? = null,
    recurrenceRule: String? = null,
    referenceToday: LocalDate = LocalDate.now(),
  ): LocalDate? {
    val nextCandidate: LocalDate? =
      if (repeatWeekdaysMask != 0) {
        val anchor = maxOf(currentDueDate, referenceToday)
        val minAnchor =
          if (startEpochDay != null && startEpochDay - 1L > anchor.toEpochDay()) {
            LocalDate.ofEpochDay(startEpochDay - 1L)
          } else {
            anchor
          }
        var found: LocalDate? = null
        for (offset in 1L..7L) {
          val candidate = minAnchor.plusDays(offset)
          if (isDaySelected(repeatWeekdaysMask, candidate.dayOfWeek)) {
            found = candidate
            break
          }
        }
        found
      } else if (!recurrenceRule.isNullOrBlank()) {
        val legacyNext = RecurrenceEngine.computeNextDueDate(currentDueDate, recurrenceRule, referenceToday)
        if (legacyNext != null && startEpochDay != null && legacyNext.toEpochDay() < startEpochDay) {
          LocalDate.ofEpochDay(startEpochDay)
        } else {
          legacyNext
        }
      } else {
        null
      }

    if (nextCandidate == null) return null
    if (endEpochDay != null && nextCandidate.toEpochDay() > endEpochDay) return null
    return nextCandidate
  }
}

object RecurrenceEngine {

  private val dayMap =
    mapOf(
      "MO" to DayOfWeek.MONDAY,
      "TU" to DayOfWeek.TUESDAY,
      "WE" to DayOfWeek.WEDNESDAY,
      "TH" to DayOfWeek.THURSDAY,
      "FR" to DayOfWeek.FRIDAY,
      "SA" to DayOfWeek.SATURDAY,
      "SU" to DayOfWeek.SUNDAY,
    )

  private val reverseDayMap = dayMap.entries.associate { (k, v) -> v to k }

  fun toRRule(preset: RecurrencePreset): String? {
    return when (preset) {
      RecurrencePreset.None -> null
      RecurrencePreset.Daily -> "FREQ=DAILY;INTERVAL=1"
      RecurrencePreset.Weekdays -> "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
      is RecurrencePreset.WeeklyDays -> {
        if (preset.days.isEmpty()) return null
        val sorted = preset.days.sortedBy { it.value }.mapNotNull { reverseDayMap[it] }
        "FREQ=WEEKLY;BYDAY=${sorted.joinToString(",")}"
      }
      is RecurrencePreset.MonthlyDate -> {
        val clamped = preset.dayOfMonth.coerceIn(1, 31)
        "FREQ=MONTHLY;BYMONTHDAY=$clamped"
      }
      is RecurrencePreset.CustomInterval -> {
        val interval = preset.everyDays.coerceAtLeast(1)
        "FREQ=DAILY;INTERVAL=$interval"
      }
    }
  }

  fun parseRRule(rrule: String?): RecurrencePreset {
    if (rrule.isNullOrBlank()) return RecurrencePreset.None
    val parts =
      rrule
        .split(";")
        .mapNotNull { token ->
          val idx = token.indexOf('=')
          if (idx > 0) {
            token.substring(0, idx).uppercase() to token.substring(idx + 1).uppercase()
          } else {
            null
          }
        }
        .toMap()

    return when (parts["FREQ"]) {
      "DAILY" -> {
        val interval = parts["INTERVAL"]?.toIntOrNull() ?: 1
        if (interval <= 1) RecurrencePreset.Daily else RecurrencePreset.CustomInterval(interval)
      }
      "WEEKLY" -> {
        val days =
          parts["BYDAY"]?.split(",")?.mapNotNull { dayMap[it.trim()] }?.toSet().orEmpty()
        val weekdays =
          setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
          )
        when {
          days == weekdays -> RecurrencePreset.Weekdays
          days.isNotEmpty() -> RecurrencePreset.WeeklyDays(days)
          else -> RecurrencePreset.WeeklyDays(setOf(LocalDate.now().dayOfWeek))
        }
      }
      "MONTHLY" -> {
        val dom = parts["BYMONTHDAY"]?.toIntOrNull()?.coerceIn(1, 31) ?: 1
        RecurrencePreset.MonthlyDate(dom)
      }
      else -> RecurrencePreset.None
    }
  }

  fun computeNextDueDate(
    currentDueDate: LocalDate,
    rrule: String?,
    referenceToday: LocalDate = LocalDate.now(),
  ): LocalDate? {
    val preset = parseRRule(rrule)
    val base = maxOf(currentDueDate, referenceToday)
    return when (preset) {
      RecurrencePreset.None -> null
      RecurrencePreset.Daily -> base.plusDays(1)
      RecurrencePreset.Weekdays ->
        nextMatchingWeekday(
          base,
          setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
          ),
        )
      is RecurrencePreset.WeeklyDays -> nextMatchingWeekday(base, preset.days)
      is RecurrencePreset.MonthlyDate -> {
        val nextMonth = base.plusMonths(1)
        val day = preset.dayOfMonth.coerceAtMost(nextMonth.lengthOfMonth())
        nextMonth.withDayOfMonth(day)
      }
      is RecurrencePreset.CustomInterval ->
        base.plusDays(preset.everyDays.toLong().coerceAtLeast(1L))
    }
  }

  private fun nextMatchingWeekday(afterDate: LocalDate, days: Set<DayOfWeek>): LocalDate {
    if (days.isEmpty()) return afterDate.plusDays(1)
    for (offset in 1L..7L) {
      val candidate = afterDate.plusDays(offset)
      if (candidate.dayOfWeek in days) return candidate
    }
    return afterDate.with(TemporalAdjusters.next(days.first()))
  }
}
