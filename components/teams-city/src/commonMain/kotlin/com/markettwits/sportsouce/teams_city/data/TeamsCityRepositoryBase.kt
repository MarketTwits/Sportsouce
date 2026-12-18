package com.markettwits.sportsouce.teams_city.data

import com.markettwits.cahce.Cache
import com.markettwits.cahce.execute.base.ExecuteWithCache
import com.markettwits.sportsouce.teams_city.data.cache.TeamsAndCities
import com.markettwits.sportsouce.teams_city.data.network.SportSauceNetworkTeamsCityApi
import com.markettwits.sportsouce.teams_city.domain.City
import com.markettwits.sportsouce.teams_city.domain.Team
import com.markettwits.sportsouce.teams_city.domain.TeamsCityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch


internal class TeamsCityRepositoryBase(
    private val cloud: SportSauceNetworkTeamsCityApi,
    private val cache: Cache<TeamsAndCities>,
    private val executeWithCache: ExecuteWithCache
) : TeamsCityRepository {

    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    override suspend fun cityFlow(): Flow<List<City>> = flow {
        executeWithCache.executeWithCache(
            cache = cache,
            launch = { combine().getOrThrow() },
            callback = { result ->
                emit(result.cities)
            }
        )
    }

    override suspend fun teamsFlow(): Flow<List<Team>> = flow {
        executeWithCache.executeWithCache(
            cache = cache,
            launch = { combine().getOrThrow() },
            callback = { result ->
                emit(result.teams)
            }
        )
    }

    override suspend fun city(withStarts: Boolean): Result<List<City>> =
        if (withStarts) cityCloud(withStarts = true) else firstCachedValue(TeamsAndCities::cities)

    override suspend fun teams(): Result<List<Team>> = firstCachedValue(TeamsAndCities::teams)

    private suspend fun <T> firstCachedValue(select: (TeamsAndCities) -> T): Result<T> {
        val firstValue = CompletableDeferred<Result<T>>()
        // The cache can emit local data first and continue refreshing after the caller resumes.
        scope.launch {
            try {
                executeWithCache.executeWithCache(
                    cache = cache,
                    launch = { combine().getOrThrow() },
                    callback = { data -> firstValue.complete(Result.success(select(data))) },
                )
                if (!firstValue.isCompleted) {
                    firstValue.complete(Result.failure(IllegalStateException("Cache returned no teams or cities")))
                }
            } catch (cancelled: CancellationException) {
                firstValue.cancel(cancelled)
                throw cancelled
            } catch (error: Exception) {
                firstValue.complete(Result.failure(error))
            }
        }
        return firstValue.await()
    }

    private suspend fun combine(): Result<TeamsAndCities> =
        runCatching {
            val city = cityCloud(withStarts = false).getOrThrow()
            val teams = teamsCloud().getOrThrow()
            TeamsAndCities(teams, city)
        }

    private suspend fun cityCloud(withStarts: Boolean): Result<List<City>> = runCatching {
        cloud.cities(withStarts).rows.map {
            City(id = it.id, name = it.name)
        }
    }.onFailure {
        if (it is CancellationException) throw it
    }

    private suspend fun teamsCloud(): Result<List<Team>> = runCatching {
        cloud.teams().rows.map {
            Team(id = it.id, name = it.name)
        }
    }


}
