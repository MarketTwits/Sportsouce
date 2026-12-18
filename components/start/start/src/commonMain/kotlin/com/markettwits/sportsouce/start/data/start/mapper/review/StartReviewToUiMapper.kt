package com.markettwits.sportsouce.start.data.start.mapper.review

import com.markettwits.sportsouce.start.cloud.model.start.StartRemoteNew
import com.markettwits.sportsouce.start.domain.StartItem

interface StartReviewToUiMapper {
    fun map(start: StartRemoteNew): StartItem.ReviewState
}
