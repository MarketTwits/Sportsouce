package com.markettwits.sportsouce.review.review.di

import com.markettwits.sportsouce.review.review.data.ReviewImageWarmup
import org.koin.core.scope.Scope
import com.markettwits.core_ui.items.image.FeedImageWarmup
internal actual val useWebReview: Boolean = false
internal actual val showFeedBeforeShop: Boolean = true
internal actual val stageFirstReviewFrame: Boolean = true
internal actual val shareReviewBackdrop: Boolean = true

internal actual fun Scope.reviewImages(): ReviewImageWarmup? {
    val images = FeedImageWarmup(get())
    return object : ReviewImageWarmup {
        override fun connect() = images.connect()
        override fun preview(source: String) = images.preview(source)
    }
}
