package com.markettwits.sportsouce.profile

import com.markettwits.sportsouce.profile.authorized.authorized.domain.*
import com.markettwits.sportsouce.profile.registrations.domain.*
import com.markettwits.sportsouce.profile.results.domain.*
import kotlin.test.*

class ProfileStatisticsTest {
    private val member = StartOrderMember(" Иван ", "ИВАНОВ", "", "", "5 км", "", "Лично", emptyList(),
        birthday = "1999-12-29")
    private val order = profileRegistration(10).copy(name = "Забег", members = listOf(member),
        dateStartCloud = "2024-12-31T23:00:00Z")
    private val user = profileSnapshot().let { it.copy(userInfo = it.userInfo.copy(birthday = "2000-01-01")) }

    private fun stats(vararg orders: StartOrderInfo) =
        user.copy(activity = user.activity.copy(userRegistry = orders.toList())).statistics()

    @Test fun onlyConfirmedPersonalOrdersCountOnceRegardlessOfTeamSize() {
        val unrelated = member.copy(participantUserId = 2)
        val mine = member.copy(name = "Новое имя", participantUserId = user.id)
        assertNull(stats())
        assertNull(stats(order.copy(members = emptyList())))
        assertNull(stats(order.copy(members = listOf(unrelated, member.copy(birthday = "1997-12-29")))))
        assertNull(stats(order.copy(isRefunded = true), order.copy(payment = StartOrderPaymentStatus.NotPaid())))
        val chart = assertNotNull(stats(order, order, order.copy(id = 11, members = listOf(unrelated, mine, mine),
            payment = StartOrderPaymentStatus.Free())))
        assertEquals(2, chart.total)
        assertEquals(ProfileSport.Running, chart.groups.single().sport)
        assertEquals(2, chart.monthly(2024, null)[11])
    }

    @Test fun replacedOrdersAndInvalidDatesNeverInventActivity() {
        val replacement = order.copy(id = 13, orderType = StartOrderType.ReRegistration(10), dateStartCloud = "invalid")
        val chart = assertNotNull(stats(order, replacement))
        assertEquals(1, chart.total)
        assertTrue(chart.years.isEmpty())
        assertEquals(1, stats(order, replacement.copy(payment = StartOrderPaymentStatus.NotPaid()))!!.total)
    }

    @Test fun catalogueOverridesNameAndUnknownDistancesRemainUnclassified() {
        val second = order.copy(id = 11, startId = 99, name = "Мемориал", dateStartCloud = "2025-03-02")
        val chart = user.copy(activity = user.activity.copy(userRegistry = listOf(order, second)))
            .statistics(mapOf(order.startId to "лыжные гонки"))!!
        assertEquals(listOf(2025, 2024), chart.years)
        assertEquals(1, chart.monthly(2024, ProfileSport.Skiing)[11])
        assertEquals(0, chart.monthly(2025, ProfileSport.Skiing).sum())
        assertEquals(1, chart.monthly(2025, ProfileSport.Other)[2])
    }

    @Test fun recordsFollowSportAndDateAndIgnoreMissingTimes() {
        fun best(sport: String, time: Double?, year: Int) = ResultCategory("$sport:5000", "5 км",
            best = PersonalBest(time, date = "$year-01-01"))
        val run = best("run", 1200.0, 2024)
        val ski = best("ski", 1800.0, 2025)
        val summary = ResultsSummary(categories = listOf(run, ski, best("run", null, 2026), best("swim", 0.0, 2026)))
        assertEquals(ski, summary.latestBest(null))
        assertEquals(run, summary.latestBest(ProfileSport.Running))
        assertNull(summary.latestBest(ProfileSport.Swimming))
        assertNull(summary.latestBest(ProfileSport.Other))
    }
}
