package com.markettwits.sportsouce.profile.authorized.authorized.domain

import com.markettwits.sportsouce.profile.results.domain.ResultsSummary
import kotlinx.coroutines.flow.Flow

interface UserProfileInteractor {

    fun registrationSports(ids: Set<Int>): Flow<Map<Int, String>>

    suspend fun resultsSummary(): ResultsSummary

    suspend fun userProfile(forced: Boolean): Flow<UserProfile>

}
