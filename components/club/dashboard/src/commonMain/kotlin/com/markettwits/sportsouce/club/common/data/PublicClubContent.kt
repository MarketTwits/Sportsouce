package com.markettwits.sportsouce.club.common.data

import com.markettwits.sportsouce.club.cloud.api.ClubPublicApi
import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import com.markettwits.sportsouce.club.dashboard.domain.Subscription
import com.markettwits.sportsouce.club.dashboard.domain.SubscriptionItems
import com.markettwits.sportsouce.club.info.domain.models.Schedule
import com.markettwits.sportsouce.club.info.domain.models.Training
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToLong
import kotlin.time.Clock
import kotlin.time.Instant

internal class PublicClubContent(private val api: ClubPublicApi) {
    suspend fun trainings(): List<Training> = api.catalog().groups.filterNot { it.paused }.mapIndexed { index, group ->
        Training(
            id = index + 1,
            type = group.name,
            sport = group.sport,
            htmlDescription = listOf(group.sport, group.audience, group.age).filter { it.isNotBlank() }.joinToString(" · "),
            imageUrl = "",
            canRegister = false,
        )
    }

    suspend fun subscriptions(): List<SubscriptionItems> {
        val catalog = api.catalog()
        val offers = catalog.offers.withIndex().groupBy { it.value.groupId }
        return catalog.groups.filterNot { it.paused }.mapNotNull { group ->
            val items = offers[group.id] ?: return@mapNotNull null
            SubscriptionItems(group.name, items.map { (index, offer) ->
                Subscription(
                    id = index + 1,
                    name = offer.title,
                    description = offer.description,
                    price = offer.price.toInt(),
                    discount = 0,
                    priceDependsOnCount = false,
                    maxAmount = 1,
                    type = offer.kind,
                    color = SubscriptionColor.BLUE,
                    canRegister = false,
                    publicPriceInKopecks = (offer.price * 100).roundToLong(),
                    priceNote = offer.priceNote,
                )
            })
        }
    }

    suspend fun schedule(from: LocalDate = today, to: LocalDate = from.plus(30, DateTimeUnit.DAY)): List<Schedule> {
        val sessions = buildList {
            // The public API accepts up to 31 inclusive dates, starting today or later.
            var start = maxOf(from, today)
            while (start <= to) {
                val end = minOf(start.plus(30, DateTimeUnit.DAY), to)
                addAll(api.sessions(start.toString(), end.toString()))
                if (end == to) break
                start = end.plus(1, DateTimeUnit.DAY)
            }
        }.distinctBy { it.id }.sortedBy { it.startsAt }
        val groupIds = sessions.map { it.groupId }.distinct().sorted().withIndex().associate { it.value to it.index + 1 }
        return sessions.mapIndexed { index, session ->
            val start = Instant.parse(session.startsAt).toLocalDateTime(clubTimeZone)
            Schedule(
                id = index + 1,
                workoutId = groupIds.getValue(session.groupId),
                address = session.location?.let { it.address.ifBlank { it.name } }.orEmpty(),
                description = session.title.takeUnless { it == session.groupName }.orEmpty(),
                kindOfSport = session.sport,
                startDate = "${start.hour.toString().padStart(2, '0')}:${start.minute.toString().padStart(2, '0')}",
                trainerFullName = session.coachName,
                weekday = "",
                workoutTitle = session.groupName,
                date = start.date.toString(),
                publicGroupId = session.groupId,
                canRegister = false,
            )
        }
    }

    private companion object {
        val clubTimeZone = TimeZone.of("Asia/Novosibirsk")
        val today: LocalDate get() = Clock.System.now().toLocalDateTime(clubTimeZone).date
    }
}
