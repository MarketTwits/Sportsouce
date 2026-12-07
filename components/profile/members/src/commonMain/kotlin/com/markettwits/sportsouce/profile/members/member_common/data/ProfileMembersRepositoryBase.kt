package com.markettwits.sportsouce.profile.members.member_common.data

import com.markettwits.cahce.Cache
import com.markettwits.cahce.execute.list.ExecuteListWithCache
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.profile.cloud.SportSauceNetworkProfileApi
import com.markettwits.sportsouce.profile.members.member_common.data.mapper.MembersMapper
import com.markettwits.sportsouce.profile.members.member_common.domain.ProfileMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class ProfileMembersRepositoryBase(
    private val service: SportSauceNetworkProfileApi,
    private val auth: AuthDataSource,
    private val mapper: MembersMapper,
    private val cache: Cache<List<ProfileMember>>,
    private val executeWithCache: ExecuteListWithCache
) : ProfileMembersRepository {

    override suspend fun observeMembers(
        forced: Boolean,
        withUser: Boolean
    ): Flow<List<ProfileMember>> = flow {
        executeWithCache.executeListWithCache(
            forced = forced,
            cache = cache,
            launch = ::fetchMembers,
            callback = {
                emit(obtainMembersCallback(withUser, it))
            }
        )
    }

    private suspend fun obtainMembersCallback(
        withUser: Boolean,
        items: List<ProfileMember>
    ): List<ProfileMember> =
        if (withUser) items.toMutableList().apply { add(userAsMember().getOrThrow()) } else items

    override suspend fun fetchMembers(withUser: Boolean): List<ProfileMember> {
        val user = auth.auth().getOrThrow()
        val token = auth.updateToken().getOrThrow()
        val members = service.memberTemplate(user.id, token)
        val mapMembers = mapper.mapAll(members).toMutableList()
        if (withUser)
            mapMembers.add(userAsMember().getOrThrow())
        return mapMembers
    }


    override suspend fun memberDetail(memberId: Int): Result<ProfileMember> = runCatching {
        val user = auth.user().getOrThrow()
        val token = auth.updateToken().getOrThrow()
        mapper.mapMember(service.memberTemplateDetail(memberId, token), user.id)
    }

    override suspend fun deleteMember(memberId: Int): Result<Unit> = runCatching {
        val token = auth.updateToken().getOrThrow()
        service.deleteMember(memberId, token)
        val _ = runCatching { cache.get()?.let { cache.set(value = it.filterNot { member -> member.id == memberId }) } }
    }

    override suspend fun updateMember(profileMember: ProfileMember): Result<Unit> = runCatching {
        val token = auth.updateToken().getOrThrow()
        val user = auth.user().getOrThrow()
        val request = mapper.addOrUpdate(profileMember, true, user.id)
        service.updateMember(profileMember.id, request, token)
        val _ = runCatching { cache.clear() }
    }

    override suspend fun addMember(profileMember: ProfileMember): Result<Unit> = runCatching {
        val token = auth.updateToken().getOrThrow()
        val user = auth.user().getOrThrow()
        val request = mapper.addOrUpdate(profileMember, false, user.id)
        service.addMember(request, token)
        val _ = runCatching { cache.clear() }
    }

    override suspend fun userAsMember(): Result<ProfileMember> = runCatching {
        mapper.userToMember(auth.user().getOrThrow())
    }
}