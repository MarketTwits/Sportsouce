package com.markettwits.sportsouce.start.cloud.model.comments.request

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class StartReviewRequest(
    val comment: String,
    val startId: String,
    val criteria: List<Criterion>,
    @EncodeDefault val isReview: Boolean = true,
) {
    @Serializable
    data class Criterion(val title: String, val score: Int)
}
