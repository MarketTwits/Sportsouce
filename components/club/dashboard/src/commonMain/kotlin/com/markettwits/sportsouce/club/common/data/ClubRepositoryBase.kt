package com.markettwits.sportsouce.club.common.data

import com.markettwits.core_ui.items.extensions.fetchFifth
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.club.cloud.api.ClubPublicApi
import com.markettwits.sportsouce.club.cloud.api.SportSauceClubsNetworkApi
import com.markettwits.sportsouce.club.common.data.mapper.club_info.ClubInfoMapper
import com.markettwits.sportsouce.club.common.data.mapper.subscription.SubscriptionMapper
import com.markettwits.sportsouce.club.common.domain.ClubRepository
import com.markettwits.sportsouce.club.dashboard.domain.SubscriptionItems
import com.markettwits.sportsouce.club.info.domain.models.*
import com.markettwits.sportsouce.club.registration.domain.WorkoutPrice
import com.markettwits.sportsouce.club.registration.domain.WorkoutPriceForm
import com.markettwits.sportsouce.club.registration.domain.WorkoutRegistrationForm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate

class ClubRepositoryBase(
    private val clubService: SportSauceClubsNetworkApi,
    private val subscriptionMapper: SubscriptionMapper,
    private val clubInfoMapper: ClubInfoMapper,
    private val authDataSource: AuthDataSource,
    publicApi: ClubPublicApi? = null,
) : ClubRepository {
    private val publicContent = publicApi?.let(::PublicClubContent)

    override val hasDatedSchedule: Boolean get() = publicContent != null

    override suspend fun schedule(workoutId: Int?): Result<List<Schedule>> = runCatching {
        publicContent?.schedule()?.filter { workoutId == null || it.workoutId == workoutId }
            ?: clubInfoMapper.mapSchedule(clubService.schedule(workoutId))
    }

    override suspend fun scheduleForPeriod(from: LocalDate, to: LocalDate): Result<List<Schedule>> =
        publicContent?.let { runCatching { it.schedule(from, to) } } ?: schedule()

    override suspend fun subscriptions(): Flow<List<SubscriptionItems>> = flow {
        val subscriptions = publicContent?.subscriptions() ?: subscriptionMapper.map(clubService.subscription())
        emit(subscriptions)
    }

    override suspend fun workoutRegistrationUserData(): WorkoutRegistrationForm =
        subscriptionMapper.map(authDataSource.sharedUser())

    override suspend fun workoutRegistration(workoutRegistrationForm: WorkoutRegistrationForm): Result<Unit> =
        runCatching {
            check(publicContent == null) { "Запись на тренировки в Dev пока недоступна" }
            clubService.workoutRequest(subscriptionMapper.map(workoutRegistrationForm))
        }

    override suspend fun workoutRegistrationPrice(
        workoutPriceForm: WorkoutPriceForm
    ): Result<WorkoutPrice> = runCatching {
        check(publicContent == null) { "Расчёт стоимости в Dev пока недоступен" }
        val result = clubService.workoutRequestPrice(subscriptionMapper.map(workoutPriceForm))
        subscriptionMapper.map(result)
    }

    override suspend fun clubInfo(): Result<List<ClubInfo>> = runCatching {
        val clubSettings = clubService.clubSettings()
        val cloud =
            fetchFifth<List<Trainer>, List<Question>, List<Statistic>, List<Training>, List<Schedule>>(
                { clubInfoMapper.mapTrainers(clubService.trainers(), canRegister = publicContent == null) },
                { clubInfoMapper.mapQuestions(clubService.questions()) },
                { clubInfoMapper.mapStatistics(clubSettings) },
                { publicContent?.trainings() ?: clubInfoMapper.mapTraining(clubService.workout()) },
                { schedule().getOrThrow() }
            )

        val result = mutableListOf<ClubInfo>()

        clubInfoMapper.mapMainImage(clubSettings)?.let { mainImage ->
            result.add(ClubInfo.MainImage(mainImage))
        }

        val features = clubInfoMapper.mapFeatures(clubSettings)
        if (features.isNotEmpty()) {
            result.add(ClubInfo.Features(features))
        }
        result.add(ClubInfo.Process(clubSettings.filter { it.key == "process" }.sortedBy { it.order }.map {
            ClubFeature(it.id, it.name.orEmpty(), it.description.orEmpty(), it.image?.url)
        }))

        result.addAll(
            listOf(
            ClubInfo.Commands(cloud.first),
            ClubInfo.Questions(cloud.second),
            ClubInfo.Statistics(cloud.third),
            ClubInfo.Trainings(cloud.fourth),
            ClubInfo.Schedules(cloud.fifth)
            )
        )

        result
    }


}
