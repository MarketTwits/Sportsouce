package com.markettwits.sportsouce.start.data.start.mapper.comments

import com.markettwits.core.time.TimeMapper
import com.markettwits.core.time.TimePattern
import com.markettwits.sportsouce.start.cloud.model.comments.response.Comment
import com.markettwits.sportsouce.start.cloud.model.comments.response.UserComment
import com.markettwits.sportsouce.start.domain.CRITERIA_REVIEW_SCALE
import com.markettwits.sportsouce.start.domain.ReviewCriterionScore
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.asReviewScore
import com.markettwits.sportsouce.start.domain.reviewScale

internal class StartCommentsToUiMapperBase(
    private val timeMapper: TimeMapper
) : StartCommentsToUiMapper {
    override fun map(commentsRemote: List<Comment>): StartItem.Comments = StartItem.Comments(
        id = commentsRemote.size,
        rows = commentsRemote.map {
            val criteria = it.criteria.orEmpty().mapNotNull { item ->
                val title = item.title.trim()
                item.score.asReviewScore(CRITERIA_REVIEW_SCALE)?.takeIf { title.isNotEmpty() }?.let { score ->
                    ReviewCriterionScore(title, score)
                }
            }
            val scale = reviewScale(!it.criteria.isNullOrEmpty(), it.averageScore)
            StartItem.Comments.Row(
                id = it.id,
                comment = it.comment.orEmpty(),
                countSub = maxOf(it.countSub, it.replies.orEmpty().size),
                isQuestion = it.isQuestion == true,
                isAnswered = it.isAnswered == true,
                isReview = it.isReview == true,
                averageScore = it.averageScore.asReviewScore(scale)
                    ?: criteria.takeIf { it.isNotEmpty() }?.map { it.score }?.average(),
                reviewScale = scale,
                reviewCriteria = criteria,
                createdAt = timeMapper.mapTime(
                    TimePattern.FullWithEmptySpace,
                    it.createdAt
                ),
                personId = it.personId.orEmpty(),
                replies = it.replies?.map { reply ->
                    StartItem.Comments.Reply(
                        id = reply.id,
                        isAdminAnswer = reply.isAdminAnswer == true,
                        comment = reply.comment.orEmpty(),
                        createdAt = timeMapper.mapTime(
                            TimePattern.FullWithEmptySpace,
                            reply.createdAt
                        ),
                        user = reply.user.toDomain(),
                    )
                } ?: emptyList(),
                updatedAt = timeMapper.mapTime(
                    TimePattern.FullWithEmptySpace,
                    it.updatedAt ?: it.createdAt
                ),
                user = it.user.toDomain(),
            )
        }
    )

    private fun UserComment?.toDomain(): StartItem.Comments.User {
        val name = this?.name.orEmpty()
        val surname = this?.surname.orEmpty()
        return StartItem.Comments.User(
            id = this?.id ?: 0,
            name = if (name.isBlank() && surname.isBlank()) "Гость" else name,
            surname = surname,
            photo = this?.photo?.fullPath.orEmpty(),
        )
    }
}
