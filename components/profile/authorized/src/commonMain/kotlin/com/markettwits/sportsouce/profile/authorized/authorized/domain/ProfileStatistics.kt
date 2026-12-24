package com.markettwits.sportsouce.profile.authorized.authorized.domain

import com.markettwits.core.time.toCalendarDateOrNull
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderMember
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderType
import com.markettwits.sportsouce.profile.results.domain.ResultCategory
import com.markettwits.sportsouce.profile.results.domain.ResultsSummary
import com.markettwits.sportsouce.profile.results.domain.resultTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlin.math.abs

internal enum class ProfileSport(val title: String, val codes: Set<String>, keywords: String) {
    Running("Бег", setOf("run", "running", "trail"), "бег|забег|пробег|трейл|трэйл|кросс(?!-кантри)|trail run"),
    Skiing("Лыжи", setOf("ski", "skiing", "xc_ski"), "лыж|скиатлон|коньковый ход"),
    Swimming("Плавание", setOf("swim", "swimming"), "плавани|заплыв|открытая вода"),
    Cycling("Вело", setOf("bike", "cycling"), "вело|мтб|mtb|кросс-кантри"),
    Triathlon("Триатлон", setOf("triathlon"), "триатлон"),
    Other("Другие", emptySet(), "акватлон|дуатлон|биатлон|ориентировани|конькобеж|гонка с препятствиями");

    val pattern = Regex("(^|[^а-яёa-z])($keywords)")
}

private fun String.sport(): ProfileSport? {
    val text = lowercase().trim()
    if (text.isEmpty()) return null
    return ProfileSport.entries.firstOrNull { text in it.codes }
        ?: ProfileSport.entries.singleOrNull { it.pattern.containsMatchIn(text) }
}

internal data class SportRegistrations(val sport: ProfileSport, val dates: List<LocalDate?>)

internal data class ProfileStatistics(val groups: List<SportRegistrations>) {
    val total = groups.sumOf { it.dates.size }
    val years = groups.flatMap { it.dates }.mapNotNull { it?.year }.distinct().sortedDescending()

    fun monthly(year: Int, selected: ProfileSport?): List<Int> {
        val counts = MutableList(12) { 0 }
        for (group in groups) {
            if (selected == null || group.sport == selected) {
                for (date in group.dates) if (date?.year == year) counts[date.month.ordinal]++
            }
        }
        return counts
    }
}

private val spaces = Regex("\\s+")
private fun String.normalized() = trim().replace(spaces, " ").lowercase().replace('ё', 'е')

internal data class PersonalRegistration(val startId: Int, val sport: ProfileSport, val date: LocalDate?)

internal fun UserProfile.personalRegistrations(): List<PersonalRegistration> {
    val first = userInfo.name.normalized()
    val last = userInfo.surname.normalized()
    val birth = userInfo.birthday?.take(10)?.toCalendarDateOrNull(TimeZone.UTC)
    fun mine(member: StartOrderMember): Boolean {
        member.participantUserId?.let { return it == id }
        if (first.isEmpty() || last.isEmpty() || member.name.normalized() != first ||
            member.surname.normalized() != last) return false
        // Some historical imports shifted birthdays by up to three days. Display only.
        val date = member.birthday?.take(10)?.toCalendarDateOrNull(TimeZone.UTC)
        return birth == null || date == null || abs(birth.daysUntil(date)) <= 3
    }

    val confirmed = activity.userRegistry.filter { it.payment.isPaid && !it.isRefunded && it.startStatusCode != 1 }
    val replaced = confirmed.mapNotNull { (it.orderType as? StartOrderType.ReRegistration)?.prevGroupId }.toSet()
    return confirmed.distinctBy { it.id }.mapNotNull { order ->
        if (order.id in replaced || order.paymentGroupId in replaced) return@mapNotNull null
        val member = order.members.firstOrNull(::mine) ?: return@mapNotNull null
        val sport = member.formatName.sport() ?: member.distanceName.sport()
            ?: order.name.sport() ?: ProfileSport.Other
        PersonalRegistration(order.startId, sport, order.dateStartCloud.toCalendarDateOrNull(TimeZone.UTC))
    }
}

internal fun UserProfile.statistics(sports: Map<Int, String> = emptyMap()): ProfileStatistics? {
    val entries = personalRegistrations()
    if (entries.isEmpty()) return null
    val groups = entries.groupBy({ sports[it.startId]?.sport() ?: it.sport }, { it.date })
        .map { SportRegistrations(it.key, it.value) }
        .sortedWith(compareByDescending<SportRegistrations> { it.dates.size }.thenBy { it.sport.ordinal })
    return ProfileStatistics(groups)
}

internal fun ResultCategory.profileSport() = (sport ?: key.substringBefore(':')).sport() ?: ProfileSport.Other

// Each distance has its own best. Show the most recently set one, never compare unlike distances.
internal fun ResultsSummary.latestBest(selected: ProfileSport?): ResultCategory? =
    categories.filter { category ->
        val seconds = category.best?.seconds
        seconds != null && seconds > 0 && resultTime(seconds) != "—" &&
            (selected == null || category.profileSport() == selected)
    }.maxByOrNull { it.best?.date.orEmpty() }
