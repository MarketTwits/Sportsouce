package com.markettwits.sportsouce.start.cloud.model.comments.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Comment(
    @SerialName("comment")
    val comment: String? = null,
    @SerialName("countSub")
    val countSub: Int = 0,
    @SerialName("createdAt")
    val createdAt: String,
    @SerialName("id")
    val id: Int,
    @SerialName("personId")
    val personId: String? = null,
    @SerialName("isReview")
    val isReview: Boolean? = null,
    val isQuestion: Boolean? = false,
    val isAnswered: Boolean? = false,
    @SerialName("averageScore")
    val averageScore: String? = null,
    @SerialName("replies")
    val replies: List<Reply>? = null,
    @SerialName("startId")
    val startId: Int? = null,
    @SerialName("updatedAt")
    val updatedAt: String? = null,
    @SerialName("user")
    val user: UserComment? = null,
    val criteria: List<CommentCriterionScoreRemote>? = null,
)

@Serializable
data class CommentCriterionScoreRemote(val title: String = "", val score: Double? = null)
