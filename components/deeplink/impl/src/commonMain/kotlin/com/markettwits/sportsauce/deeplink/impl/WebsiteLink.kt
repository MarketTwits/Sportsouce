package com.markettwits.sportsauce.deeplink.impl

import com.markettwits.sportsauce.deeplink.model.Deeplink

internal fun parseWebsiteLink(host: String?, websiteHost: String, segments: List<String>): Deeplink? {
    if (!websiteHost.equals(host, ignoreCase = true)) return null
    return when (segments.firstOrNull()) {
        "starts" -> when (segments.size) {
            1 -> Deeplink.Starts.StartsList
            2 -> {
                val idOrSlug = segments[1]
                val startId = idOrSlug.toIntOrNull()
                if (idOrSlug.isBlank() || (startId != null && startId <= 0) ||
                    (startId == null && idOrSlug.all(Char::isDigit))) return null
                Deeplink.Starts.StartDetail(startId, startSlug = idOrSlug.takeIf { startId == null })
            }
            else -> null
        }
        "news" -> if (segments.size == 2) segments[1].toIntOrNull()?.takeIf { it > 0 }
            ?.let { Deeplink.News.NewsDetail(it) } else null
        "clubs" -> if (segments.size == 1) Deeplink.Clubs.ClubsList else null
        "shop" -> when {
            segments.size == 1 -> Deeplink.Shop.ShopRoot
            segments.size == 3 && segments[1] == "product" && segments[2].isNotBlank() ->
                Deeplink.Shop.ShopProduct(productId = segments[2])
            else -> null
        }
        else -> null
    }
}
