package com.markettwits.sportsauce.deeplink.impl

import android.content.Context
import android.content.Intent
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.sportsauce.deeplink.api.DeepLinkParserDelegate
import com.markettwits.sportsauce.deeplink.model.DeepLinkParserDelegatePriority
import com.markettwits.sportsauce.deeplink.model.Deeplink

class DeepLinkSportSauce : DeepLinkParserDelegate {
    override fun getPriority(context: Context, intent: Intent): DeepLinkParserDelegatePriority? =
        parse(intent)?.let { DeepLinkParserDelegatePriority.HIGH }

    override suspend fun fromIntent(context: Context, intent: Intent): Deeplink? = parse(intent)

    private fun parse(intent: Intent): Deeplink? {
        val uri = intent.data ?: return null
        return parseWebsiteLink(uri.host, SportsauceRuntime.environment.websiteHost, uri.pathSegments)
    }
}
