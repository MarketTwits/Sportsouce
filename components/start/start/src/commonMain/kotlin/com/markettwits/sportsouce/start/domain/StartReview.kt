package com.markettwits.sportsouce.start.domain

import kotlinx.serialization.Serializable

internal const val LEGACY_REVIEW_SCALE = 5
internal const val CRITERIA_REVIEW_SCALE = 10
internal const val MIN_REVIEW_TEXT_LENGTH = 10
internal const val MAX_REVIEW_TEXT_LENGTH = 1000

data class StartReviewCriterion(val title: String, val description: String? = null)
data class StartReviewGrade(val title: String, val score: Int)

@Serializable
data class ReviewCriterionScore(val title: String, val score: Double)

internal fun String?.asReviewScore(scale: Int): Double? =
    this?.trim()?.toDoubleOrNull().asReviewScore(scale)

internal fun Double?.asReviewScore(scale: Int): Double? =
    this?.takeIf { it in 1.0..scale.toDouble() }

internal fun reviewScale(hasCriteria: Boolean, averageScore: String?): Int =
    if (hasCriteria || (averageScore.asReviewScore(CRITERIA_REVIEW_SCALE) ?: 0.0) > LEGACY_REVIEW_SCALE) {
        CRITERIA_REVIEW_SCALE
    } else {
        LEGACY_REVIEW_SCALE
    }
