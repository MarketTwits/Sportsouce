package com.markettwits.sportsouce.app

import android.app.Application
import android.content.Context
import com.markettwits.buildkonfig.SportsauceEnvironment
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.activityholder.CurrentActivityHolder
import com.markettwits.cahce.InStorageCacheDirectory
import com.markettwits.cahce.InStorageFileDirectory
import com.markettwits.core.log.configureLogging
import com.markettwits.crashlitics.configuration.AnalyticsConfiguration
import com.markettwits.crashlitics.configuration.AnalyticsConfigurationBase
import com.markettwits.initKoin
import com.markettwits.sportsauce.deeplink.impl.di.deepLinkModule
import com.markettwits.sportsouce.BuildConfig
import com.markettwits.sportsouce.auth.flow.api.VkSignIn
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext

class SportSouceApp : Application(), AnalyticsConfiguration by AnalyticsConfigurationBase(BuildConfig.TRACER_ENABLED) {

    override fun attachBaseContext(base: Context) {
        SportsauceRuntime.initialize(SportsauceEnvironment.named(BuildConfig.FLAVOR_environment))
        super.attachBaseContext(base)
    }

    override fun onCreate() {
        super.onCreate()
        CurrentActivityHolder.register(this)
        if (BuildConfig.VK_ID_SDK_ENABLED) VkSignIn.initialize(this)
        configureLogging()
        InStorageCacheDirectory.path = cacheDir.path
        InStorageFileDirectory.path = filesDir.path

        if (GlobalContext.getOrNull() == null) {
            try {
                initKoin(
                    modules = listOf(deepLinkModule, androidUpdaterFlavorModule)
                ) {
                    androidContext(this@SportSouceApp)
                }
            } catch (_: Exception) {
                // Koin already started, continue
            }
        }
    }
}
