package com.markettwits.sportsouce.profile.authorized.authorized.domain

import com.markettwits.core.time.toCalendarDateOrNull
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil

internal data class RegistrationPreview(val order: StartOrderInfo, val countdown: String?)

// Match the calendar dates in mapDateRange. Ongoing starts follow upcoming ones.
internal fun registrationPreviews(orders: List<StartOrderInfo>, today: LocalDate): List<RegistrationPreview> {
    data class Entry(val group: Int, val rank: Int, val preview: RegistrationPreview)
    return orders.map { order ->
        val start = order.dateStartCloud.toCalendarDateOrNull(TimeZone.UTC)
        val end = order.dateEndCloud?.toCalendarDateOrNull(TimeZone.UTC) ?: start
        val days = start?.let(today::daysUntil)
        val group = when {
            order.isRefunded || start == null -> 3
            order.startStatusCode == 1 -> 3
            order.startStatusCode in setOf(6, 7) -> 2
            start >= today -> 0
            end != null && end >= today -> 1
            else -> 2
        }
        val rank = when {
            days == null -> Int.MAX_VALUE
            group == 0 -> days
            else -> -days
        }
        val countdown = if (group != 0) null else when (days ?: -1) {
            0 -> "Сегодня"
            1 -> "Завтра"
            in 2..4 -> "Через $days дня"
            in 5..7 -> "Через $days дней"
            else -> null
        }
        Entry(group, rank, RegistrationPreview(order, countdown))
    }.sortedWith(compareBy({ it.group }, { it.rank })).take(3).map { it.preview }
}
