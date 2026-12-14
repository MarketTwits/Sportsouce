package com.markettwits.sportsouce.profile.authorized.authorized.domain

import kotlinx.coroutines.flow.Flow

class UserProfileInteractorBase(private val repository: AuthorizedProfileRepository) : UserProfileInteractor {
    override suspend fun userProfile(forced: Boolean): Flow<UserProfile> = repository.profile(forced)
}
