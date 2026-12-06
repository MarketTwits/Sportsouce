package com.markettwits.sportsouce.start.data.start.mapper.review

import com.markettwits.sportsouce.start.cloud.model.start.StartRemoteNew
import com.markettwits.sportsouce.start.domain.ReviewCriterionScore
import com.markettwits.sportsouce.start.domain.StartItem
import com.markettwits.sportsouce.start.domain.asReviewScore
import com.markettwits.sportsouce.start.domain.reviewScale

class StartReviewToUiMapperBase : StartReviewToUiMapper {
    override fun map(start: StartRemoteNew): StartItem.ReviewState {
        val hasCriteria = !start.reviewCriteria.isNullOrEmpty() || !start.averageCriteriaScores.isNullOrEmpty()
        val scale = reviewScale(hasCriteria, start.averageReviewScore)
        val average = start.averageReviewScore.asReviewScore(scale)
        val criteria = if (hasCriteria) {
            start.averageCriteriaScores.orEmpty().mapNotNull { item ->
                val title = item.title.trim()
                item.averageScore.asReviewScore(scale)?.takeIf { title.isNotEmpty() }?.let {
                    ReviewCriterionScore(title, it)
                }
            }
        } else {
            listOf(
                "Локация" to start.averageLocationScore,
                "Трасса" to start.averageRoadScore,
                "Организация" to start.averageTeamScore,
            ).mapNotNull { (title, score) ->
                score.asReviewScore(scale)?.let { ReviewCriterionScore(title, it) }
            }
        }
        if (average == null && criteria.isEmpty()) return StartItem.ReviewState.NoReviews
        return StartItem.ReviewState.Rated(
            StartItem.ReviewScores(average, scale, start.reviewsCount?.takeIf { it > 0 }, criteria)
        )
    }
}
