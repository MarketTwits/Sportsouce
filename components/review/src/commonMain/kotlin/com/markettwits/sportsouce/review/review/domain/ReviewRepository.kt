package com.markettwits.sportsouce.review.review.domain

import com.markettwits.sportsouce.starts.common.domain.StartsListItem
import kotlinx.coroutines.flow.Flow

interface ReviewRepository {
    suspend fun review(forced: Boolean = false): Flow<Review>
}

interface PagedReviewRepository : ReviewRepository {
    suspend fun loadArchive(offset: Int): List<StartsListItem>
}
