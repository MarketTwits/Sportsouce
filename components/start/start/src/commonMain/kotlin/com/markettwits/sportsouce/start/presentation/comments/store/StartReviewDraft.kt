package com.markettwits.sportsouce.start.presentation.comments.store

import com.markettwits.sportsouce.start.domain.CRITERIA_REVIEW_SCALE
import com.markettwits.sportsouce.start.domain.MAX_REVIEW_TEXT_LENGTH
import com.markettwits.sportsouce.start.domain.MIN_REVIEW_TEXT_LENGTH
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.StartReviewCriterion
import com.markettwits.sportsouce.start.domain.StartReviewGrade

data class StartReviewDraft(
    val authorId: Int,
    val reviewId: Int?,
    val text: String,
    val criteria: List<StartReviewCriterion>,
    val scores: List<Int?>,
) {
    val isEditing: Boolean get() = reviewId != null
    internal val hasValidText: Boolean
        get() = text.trim().length >= MIN_REVIEW_TEXT_LENGTH && text.length <= MAX_REVIEW_TEXT_LENGTH

    internal fun grades(): List<StartReviewGrade>? =
        criteria.mapIndexed { index, criterion ->
            val score = scores.getOrNull(index)?.takeIf { it in 1..CRITERIA_REVIEW_SCALE } ?: return null
            StartReviewGrade(criterion.title, score)
        }.takeIf { it.isNotEmpty() }

    internal fun withCriteria(updated: List<StartReviewCriterion>): StartReviewDraft {
        if (updated.isEmpty() || updated == criteria) return this
        val previous = criteria.map { it.title.trim() }.zip(scores).toMap()
        return copy(criteria = updated, scores = updated.map { previous[it.title.trim()] })
    }

    companion object {
        internal fun create(
            authorId: Int,
            criteria: List<StartReviewCriterion>,
            existing: StartItem.Comments.Row?,
        ): StartReviewDraft {
            val saved = existing?.reviewCriteria.orEmpty().associateBy { it.title.trim() }
            return StartReviewDraft(authorId, existing?.id, existing?.comment.orEmpty(), criteria, criteria.map {
                val value = saved[it.title.trim()]?.score
                value?.toInt()?.takeIf { score -> score in 1..CRITERIA_REVIEW_SCALE && score.toDouble() == value }
            })
        }
    }
}
