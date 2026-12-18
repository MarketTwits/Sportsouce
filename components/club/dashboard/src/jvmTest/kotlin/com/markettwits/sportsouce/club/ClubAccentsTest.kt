package com.markettwits.sportsouce.club

import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.club.cloud.api.SportSauceClubsNetworkApi
import com.markettwits.sportsouce.club.cloud.models.club_settings.ClubSettingsRemoteRow
import com.markettwits.sportsouce.club.cloud.models.questions.QuestionRemoteRow
import com.markettwits.sportsouce.club.cloud.models.schedule.KindOfSport as ScheduleSport
import com.markettwits.sportsouce.club.cloud.models.schedule.ScheduleRemoteRow
import com.markettwits.sportsouce.club.cloud.models.schedule.Workout
import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionColor
import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionItemsRemote
import com.markettwits.sportsouce.club.cloud.models.subscription.SubscriptionRemote
import com.markettwits.sportsouce.club.cloud.models.trainer.KindOfSport
import com.markettwits.sportsouce.club.cloud.models.trainer.TrainersRemoteRow
import com.markettwits.sportsouce.club.cloud.models.workout.WorkoutRemoteRow
import com.markettwits.sportsouce.club.common.data.ClubAccents
import com.markettwits.sportsouce.club.common.data.ClubRepositoryBase
import com.markettwits.sportsouce.club.common.data.mapper.club_info.ClubInfoMapperBase
import com.markettwits.sportsouce.club.common.data.mapper.subscription.SubscriptionMapperBase
import com.markettwits.sportsouce.club.info.domain.models.ClubInfo
import java.lang.reflect.Proxy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.*

class ClubAccentsTest {
    private val plan = SubscriptionRemote(
        id = 1, createdAt = "", updatedAt = "", name = "Разовое занятие", type = "", description = "",
        discount = null, isPriseDependsOnCount = false, maxAmount = null, price = 1000,
        color = SubscriptionColor.PURPLE, kindOfSportId = 9,
    )
    private val group = SubscriptionItemsRemote(id = 13, type = "Беговые тренировки", subscriptions = listOf(plan))

    @Test fun usesServerIdsEvenForUnexpectedColorsAndOverlappingSportAndWorkoutIds() = runTest {
        val other = SubscriptionItemsRemote(id = 9, subscription = listOf(
            plan.copy(id = 2, kindOfSportId = 2, color = SubscriptionColor.ORANGE),
        ))
        val repo = repository { listOf(group, other) }
        val info = repo.clubInfo().getOrThrow()
        val training = info.filterIsInstance<ClubInfo.Trainings>().single().training.single()
        val trainer = info.filterIsInstance<ClubInfo.Commands>().single().trainers.single()
        assertEquals(SubscriptionColor.PURPLE, training.accent)
        assertEquals(SubscriptionColor.PURPLE, trainer.accent)
        assertEquals(SubscriptionColor.PURPLE, repo.schedule().getOrThrow().single().accent)
    }

    @Test fun skipsHiddenAndEmptyGroupsAndUsesFirstTariffInDisplayOrder() {
        val hidden = group.copy(id = 1, isHidden = true)
        val empty = group.copy(id = 2, subscriptions = emptyList())
        val missing = group.copy(id = null, subscriptions = listOf(plan.copy(kindOfSportId = null)))
        val palette = ClubAccents(listOf(hidden, empty, missing))
        assertTrue(palette.workouts.isEmpty())
        assertTrue(palette.sports.isEmpty())
        val first = plan.copy(id = 3, kindOfSportId = null, order = 1, color = SubscriptionColor.GREEN)
        val colors = ClubAccents(listOf(group.copy(subscriptions = listOf(plan.copy(order = 3), first))))
        assertEquals(mapOf(13 to SubscriptionColor.GREEN), colors.workouts)
        assertEquals(mapOf(9 to SubscriptionColor.PURPLE), colors.sports)
    }

    @Test fun pricingReadsRefreshOnlyTheAccentsUsedBySchedule() = runTest {
        var requests = 0
        val repo = repository {
            requests++
            listOf(group.copy(subscriptions = listOf(plan.copy(id = requests,
                color = if (requests == 1) SubscriptionColor.GREEN else SubscriptionColor.ORANGE))))
        }
        assertNull(repo.schedule().getOrThrow().single().accent)
        assertEquals(1, repo.subscriptions().first().single().subscription.single().id)
        assertEquals(SubscriptionColor.GREEN, repo.schedule().getOrThrow().single().accent)
        assertEquals(2, repo.subscriptions().first().single().subscription.single().id)
        assertEquals(SubscriptionColor.ORANGE, repo.schedule().getOrThrow().single().accent)
        assertEquals(2, requests)
    }

    @Test fun unavailableOrSlowPaletteDoesNotBlockClubAndCancellationPropagates() = runTest {
        var cancelled = false
        val slow = repository {
            try { awaitCancellation() } finally { cancelled = true }
        }
        val info = withTimeout(1_000L) { slow.clubInfo().getOrThrow() }
        assertTrue(cancelled)
        assertNull(info.filterIsInstance<ClubInfo.Trainings>().single().training.single().accent)
        val failed = repository { error("Unavailable") }.clubInfo().getOrThrow()
        assertNull(failed.filterIsInstance<ClubInfo.Commands>().single().trainers.single().accent)
        assertFailsWith<CancellationException> { repository { throw CancellationException() }.clubInfo() }
    }

    private fun repository(groups: suspend () -> List<SubscriptionItemsRemote>): ClubRepositoryBase {
        val api = object : SportSauceClubsNetworkApi by unused<SportSauceClubsNetworkApi>() {
            override suspend fun subscription() = groups()
            override suspend fun clubSettings() = emptyList<ClubSettingsRemoteRow>()
            override suspend fun questions() = emptyList<QuestionRemoteRow>()
            override suspend fun workout() = listOf(WorkoutRemoteRow("", null, null, 13, "Беговые тренировки"))
            override suspend fun trainers() = listOf(TrainersRemoteRow(
                createdAt = "", updatedAt = "", id = 7, name = "Иван", surname = "Иванов", description = "",
                facebook = null, inst = null, telegram = null, twitter = null, vk = null,
                kindOfSports = listOf(KindOfSport(id = 77, name = "плавание"), KindOfSport(id = 9, name = "бег"),
                    KindOfSport(id = 2, name = "лыжи")),
            ))
            override suspend fun schedule(workoutId: Int?) = listOf(ScheduleRemoteRow(
                id = 2, address = "", createdAt = "", updatedAt = "", description = "", startDate = "09:00",
                trainers = emptyList(), kindOfSport = ScheduleSport(2, "лыжи"), kindOfSportId = 2,
                workout = Workout("", 13, "Беговые тренировки"),
            ))
        }
        return ClubRepositoryBase(api, SubscriptionMapperBase(), ClubInfoMapperBase(), unused<AuthDataSource>())
    }

    private inline fun <reified T> unused(): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            error("Unexpected call: ${method.name}")
        } as T
}
