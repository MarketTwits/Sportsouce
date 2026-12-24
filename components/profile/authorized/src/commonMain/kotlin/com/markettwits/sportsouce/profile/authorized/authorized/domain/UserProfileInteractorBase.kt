package com.markettwits.sportsouce.profile.authorized.authorized.domain

import com.markettwits.sportsouce.profile.results.domain.MyResultsRepository
import kotlinx.coroutines.flow.Flow

internal class UserProfileInteractorBase(
    private val sports: (Set<Int>) -> Flow<Map<Int, String>>,
    private val repository: AuthorizedProfileRepository,
    private val results: MyResultsRepository,
) : UserProfileInteractor {
    override fun registrationSports(ids: Set<Int>) = sports(ids)

    override suspend fun resultsSummary() = results.summary()

    override suspend fun userProfile(forced: Boolean): Flow<UserProfile> = repository.profile(forced)
}
