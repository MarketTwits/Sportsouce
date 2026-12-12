package com.markettwits.sportsouce.auth.cloud.model.sign_in.response

import kotlinx.serialization.Serializable

@Serializable
class VkSessionResponse(val accessToken: String, val refreshToken: String)

@Serializable
class RefreshedSessionResponse(val accessToken: String, val refreshToken: String? = null)
