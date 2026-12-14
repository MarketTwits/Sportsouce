package com.markettwits.sportsouce.profile.authorized.authorized.data

import kotlinx.coroutines.withTimeoutOrNull

import com.markettwits.sportsouce.profile.cloud.SportSauceNetworkIdentityApi
import kotlinx.coroutines.CancellationException

import com.markettwits.cahce.Cache
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.profile.authorized.authorized.data.mapper.AuthorizedProfileMapper
import com.markettwits.sportsouce.profile.authorized.authorized.domain.AuthorizedProfileRepository
import com.markettwits.sportsouce.profile.authorized.authorized.domain.UserProfile
import com.markettwits.sportsouce.profile.cloud.SportSauceNetworkProfileApi
import com.markettwits.sportsouce.profile.cloud.registrations.UserRegistrationsDataSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerializationException

class AuthorizedProfileRepositoryBase(
    private val auth: AuthDataSource,
    private val remote: SportSauceNetworkProfileApi,
    private val cache: Cache<UserProfile>,
    private val mapper: AuthorizedProfileMapper,
    private val registrations: UserRegistrationsDataSource,
    private val identity: SportSauceNetworkIdentityApi,
) : AuthorizedProfileRepository {

    override suspend fun profile(forced: Boolean): Flow<UserProfile> = flow {
        val userId = auth.userID().getOrThrow()
        val cached = readCache()?.takeIf { it.id == userId }
        if (!forced && cached != null) {
            val orders = registrations.cached(userId)
            emit(if (orders == null) cached else cached.copy(
                activity = cached.activity.copy(userRegistry = mapper.mapRegistrations(orders)),
            ))
        }

        // Commit a complete successful snapshot. A failed registrations request is
        // not an empty list and must never replace the user's registrations in cache.
        val updated = loadProfile()
        cache.set(value = updated)
        emit(updated)
    }

    private suspend fun readCache(): UserProfile? = try {
        cache.get()
    } catch (_: SerializationException) {
        cache.clear()
        null
    }

    private suspend fun loadProfile(): UserProfile = coroutineScope {
        val user = auth.auth().getOrThrow()
        val token = auth.updateToken().getOrThrow()
        val pending = async {
            try {
                withTimeoutOrNull(3_000) {
                    identity.team(token).requests.incoming.any { it.status.equals("pending", ignoreCase = true) }
                } ?: false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false // The optional badge must not turn a valid profile into an error.
            }
        }
        val members = async { remote.memberTemplate(user.id, token).rows }
        val orders = async { registrations.refresh(user.id, token) }
        val activeMembers = members.await()
        val fetchedOrders = orders.await()
        val profile = mapper.map(user, registrations.cached(user.id) ?: fetchedOrders, activeMembers)
        profile.copy(activity = profile.activity.copy(pendingRequests = pending.await()))
    }
}
