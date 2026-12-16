package com.markettwits.sportsouce.club.common.data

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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate

class ClubRepositoryBase(
    private val clubService: SportSauceClubsNetworkApi,
    private val subscriptionMapper: SubscriptionMapper,
    private val clubInfoMapper: ClubInfoMapper,
    private val authDataSource: AuthDataSource,
    publicApi: ClubPublicApi? = null,
) : ClubRepository {
    private val publicContent = publicApi?.let(::PublicClubContent)
    private val accents = MutableStateFlow(ClubAccents())

    override val hasDatedSchedule: Boolean get() = publicContent != null
    override val hasSubscriptionCovers: Boolean get() = publicContent == null

    override suspend fun schedule(workoutId: Int?): Result<List<Schedule>> = readClubData {
        publicContent?.schedule()?.filter { workoutId == null || it.workoutId == workoutId }
            ?: clubInfoMapper.mapSchedule(clubService.schedule(workoutId), accents.value.workouts)
    }

    override suspend fun scheduleForPeriod(from: LocalDate, to: LocalDate): Result<List<Schedule>> =
        publicContent?.let { readClubData { it.schedule(from, to) } } ?: schedule()

    override suspend fun subscriptions(): Flow<List<SubscriptionItems>> = flow {
        if (publicContent != null) {
            emit(publicContent.subscriptions())
        } else {
            val groups = clubService.subscription()
            accents.value = ClubAccents(groups)
            emit(subscriptionMapper.map(groups))
        }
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

    override suspend fun clubInfo(): Result<List<ClubInfo>> = readClubData { loadClubInfo() }

    private suspend fun <T> readClubData(block: suspend () -> T): Result<T> =
        runCatching { block() }.onFailure { if (it is CancellationException) throw it }

    private suspend fun loadClubInfo(): List<ClubInfo> = coroutineScope {
        val settings = async { clubService.clubSettings() }
        val trainers = async { clubService.trainers() }
        val questions = async { clubService.questions() }
        val workouts = if (publicContent == null) async { clubService.workout() } else null
        val previous = accents.value
        val colors = if (publicContent == null) async { optionalAccents() } else null

        val publicTrainings = publicContent?.trainings()
        val clubSettings = settings.await()
        val trainerRows = trainers.await()
        val questionRows = questions.await()
        val workoutRows = workouts?.await().orEmpty()

        // Allow a short grace period only after all required data is ready.
        if (colors != null) {
            val loaded = withTimeoutOrNull(150L) { colors.await() }
            colors.cancel()
            // A newer response from the pricing screen takes precedence.
            if (loaded != null) accents.compareAndSet(previous, loaded)
        }
        val palette = accents.value

        buildList {
            clubInfoMapper.mapMainImage(clubSettings)?.let { add(ClubInfo.MainImage(it)) }
            val features = clubInfoMapper.mapFeatures(clubSettings)
            if (features.isNotEmpty()) add(ClubInfo.Features(features))
            add(ClubInfo.Process(clubSettings.filter { it.key == "process" }.sortedBy { it.order }.map {
                ClubFeature(it.id, it.name.orEmpty(), it.description.orEmpty(), it.image?.url)
            }))
            add(ClubInfo.Commands(clubInfoMapper.mapTrainers(
                trainerRows, canRegister = publicContent == null, sportAccents = palette.sports,
            )))
            add(ClubInfo.Questions(clubInfoMapper.mapQuestions(questionRows)))
            add(ClubInfo.Statistics(clubInfoMapper.mapStatistics(clubSettings)))
            add(ClubInfo.Trainings(publicTrainings ?: clubInfoMapper.mapTraining(workoutRows, palette.workouts)))
        }
    }

    private suspend fun optionalAccents(): ClubAccents? =
        readClubData { ClubAccents(clubService.subscription()) }.getOrNull()
}
