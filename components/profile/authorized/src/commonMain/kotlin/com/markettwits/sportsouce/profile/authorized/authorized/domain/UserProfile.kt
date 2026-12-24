package com.markettwits.sportsouce.profile.authorized.authorized.domain

import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: Int,
    val socialNetwork: SocialNetwork,
    val activity: Activity,
    val userInfo: UserInfo
) {
    @Serializable
    data class UserInfo(
        val name: String,
        val surname: String,
        val phoneNumber: String,
        val createdAt: String,
        val status: String,
        val photo: String,
        val birthday: String? = null,
    )

    @Serializable
    data class SocialNetwork(
        val instagram: String,
        val telegram: String,
        val whatsapp: String,
        val vk: String
    )

    @Serializable
    data class Activity(
        val userRegistry: List<StartOrderInfo>,
        val userMemberCount: Int,
        val pendingRequests: Boolean = false,
    )
}
