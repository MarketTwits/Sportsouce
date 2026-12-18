package com.markettwits.sportsouce.start.presentation.comments

internal const val MIN_START_COMMENT_LENGTH = 3

internal fun String.hasMinimumCommentLength(): Boolean =
    count { !it.isLowSurrogate() } >= MIN_START_COMMENT_LENGTH
