package com.markettwits.sportsauce.deeplink.impl

import com.markettwits.sportsauce.deeplink.model.Deeplink
import platform.Foundation.NSURL

fun iosWebsiteLink(url: String, websiteHost: String): Deeplink.SportSauce? {
    val raw = url.substringBefore('#').substringBefore('?')
    if (!raw.startsWith("https://", ignoreCase = true) || raw.any { it.isISOControl() || it == '\\' }) return null
    // Foundation can collapse empty components or decode a separator before pathComponents.
    val path = raw.substringAfter("://").substringAfter('/', "")
    if (path.startsWith('/') || "//" in path || "%2f" in path.lowercase()) return null
    val link = NSURL.URLWithString(url) ?: return null
    if (link.scheme?.lowercase() != "https" || link.user != null || link.password != null) return null
    if (link.port != null && link.port?.intValue != 443) return null
    val segments = link.pathComponents.orEmpty().filterIsInstance<String>().drop(1)
    if (segments.any { segment ->
            segment.isBlank() || segment == "." || segment == ".." ||
                segment.any { it.isISOControl() || it in "/\\?#" }
        }) return null
    return parseWebsiteLink(link.host, websiteHost, segments) as? Deeplink.SportSauce
}
