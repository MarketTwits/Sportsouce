package com.markettwits.sportsouce.start.cloud.model.comments.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserComment(
    @SerialName("id")
    val id: Int,
    @SerialName("name")
    val name: String? = null,
    @SerialName("photo")
    val photo: CommentUserPhoto? = null,
    @SerialName("surname")
    val surname: String? = null,
)

@Serializable
data class CommentUserPhoto(val fullPath: String? = null)
