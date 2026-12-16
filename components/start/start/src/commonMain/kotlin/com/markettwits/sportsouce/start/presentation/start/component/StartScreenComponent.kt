package com.markettwits.sportsouce.start.presentation.start.component

import com.markettwits.sportsouce.start.domain.LEGACY_REVIEW_SCALE
import com.markettwits.sportsouce.start.domain.ReviewCriterionScore
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.presentation.start.store.StartScreenStore
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

interface StartScreenComponent {

    val start: StateFlow<StartScreenStore.State>

    fun obtainEvent(intent: StartScreenStore.Intent)
}

sealed class StartFavoriteState(val isFavorite: Boolean) {
    class Loading(val value: Boolean = false) : StartFavoriteState(value)
    class Default(value: Boolean) : StartFavoriteState(value)

    fun isLoading(): Boolean = this is Loading
}

sealed class CommentUiState {

    data object Success : CommentUiState()

    data object Loading : CommentUiState()

    data object AuthorizationRequired : CommentUiState()

    class Error(val message: String) : CommentUiState()
}

@Serializable
sealed class CommentMode {

    @Serializable
    data class Reply(val replier: String, val messageId: Int, val parentComment: CommentData, val focusEditor: Boolean = true) : CommentMode()

    @Serializable
    data object Base : CommentMode()
}

@Serializable
data class CommentData(
    val userName: String,
    val userPhoto: String,
    val commentText: String,
    val createdAt: String,
    val replies: List<ReplyData>,
    val isQuestion: Boolean = false,
    val isAnswered: Boolean = false,
    val isReview: Boolean = false,
    val averageScore: Double? = null,
    val reviewScale: Int = LEGACY_REVIEW_SCALE,
    val reviewCriteria: List<ReviewCriterionScore> = emptyList(),
)

@Serializable
data class ReplyData(
    val id: Int = 0,
    val isAdminAnswer: Boolean = false,
    val userName: String,
    val userPhoto: String,
    val commentText: String,
    val createdAt: String,
    val userId: Int = 0,
)


internal fun StartItem.Comments.Row.toCommentData() = CommentData(
    userName = "${user.surname} ${user.name}".trim(),
    userPhoto = user.photo.orEmpty(),
    commentText = comment,
    createdAt = createdAt,
    isQuestion = isQuestion,
    isAnswered = isAnswered,
    isReview = isReview,
    averageScore = averageScore,
    reviewScale = reviewScale,
    reviewCriteria = reviewCriteria,
    replies = replies.map { it.toReplyData() },
)

internal fun StartItem.Comments.Reply.toReplyData() = ReplyData(
    id = id,
    userId = user.id,
    isAdminAnswer = isAdminAnswer,
    userName = "${user.surname} ${user.name}".trim(),
    userPhoto = user.photo.orEmpty(),
    commentText = comment,
    createdAt = createdAt,
)
