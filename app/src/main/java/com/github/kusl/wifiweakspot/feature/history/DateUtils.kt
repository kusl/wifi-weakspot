package com.github.kusl.wifiweakspot.feature.history

import com.github.kusl.wifiweakspot.core.i18n.Strings
import com.github.kusl.wifiweakspot.core.i18n.appStrings
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

private fun toLocal(timestamp: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), zone)

fun formatDate(timestamp: Long): String {
    val local = toLocal(timestamp)
    val hour = local.hour.toString().padStart(2, '0')
    val minute = local.minute.toString().padStart(2, '0')
    return "${local.toLocalDate()} $hour:$minute"
}

/** "14:32" in local time. */
fun timeOfDay(timestamp: Long): String {
    val local = toLocal(timestamp)
    return "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
}

/** "Today", "Yesterday", "Monday" within a week, then "Mon, 12 Oct" (with the year once it differs). */
fun dayLabel(timestamp: Long, now: Long = com.github.kusl.wifiweakspot.core.util.nowMillis(), strings: Strings = appStrings): String {
    val zone = ZoneId.systemDefault()
    val day = toLocal(timestamp, zone).toLocalDate()
    val today = toLocal(now, zone).toLocalDate()
    val daysAgo = today.toEpochDay() - day.toEpochDay()
    val s = strings.history
    // DayOfWeek runs Monday..Sunday and Month January..December, matching the catalog lists.
    val weekdayShort = s.weekdayShortNames[day.dayOfWeek.ordinal]
    val month = s.monthShortNames[day.month.ordinal]
    return when {
        daysAgo == 0L -> s.today
        daysAgo == 1L -> s.yesterday
        daysAgo in 2L..6L -> s.weekdayNames[day.dayOfWeek.ordinal]
        day.year == today.year -> s.dateThisYear(weekdayShort, day.dayOfMonth, month)
        else -> s.dateOtherYear(weekdayShort, day.dayOfMonth, month, day.year)
    }
}

/** "Today at 14:32". */
fun momentLabel(timestamp: Long, strings: Strings = appStrings): String = strings.history.momentAt(dayLabel(timestamp, strings = strings), timeOfDay(timestamp))
