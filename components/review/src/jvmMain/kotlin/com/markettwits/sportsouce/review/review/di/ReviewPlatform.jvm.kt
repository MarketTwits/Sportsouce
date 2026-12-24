package com.markettwits.sportsouce.review.review.di

import com.markettwits.sportsouce.review.review.data.ReviewImageWarmup
import org.koin.core.scope.Scope
internal actual val useWebReview: Boolean = false
internal actual val showFeedBeforeShop: Boolean = false
internal actual val stageFirstReviewFrame: Boolean = false
internal actual val shareReviewBackdrop: Boolean = false

internal actual fun Scope.reviewImages(): ReviewImageWarmup? = null
