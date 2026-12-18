package com.markettwits.sportsouce.starts.common.domain

import com.markettwits.buildkonfig.SportsauceRuntime

fun startWebsiteUrl(id: Int, slug: String): String {
    val path = slug.ifBlank { id.toString() }
    return SportsauceRuntime.environment.websiteUrl("starts/$path")
}
