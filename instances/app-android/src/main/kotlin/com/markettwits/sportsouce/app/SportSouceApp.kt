package com.markettwits.sportsouce.app

import android.app.Application
import coil3.SingletonImageLoader
import com.markettwits.core_ui.items.image.asyncImageLoader
import android.util.Log
import com.markettwits.core_ui.items.image.enableBenchmarkImageMetrics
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
        configureLogging()
        if (BuildConfig.BUILD_TYPE == "benchmark" && Log.isLoggable("SauceImages", Log.DEBUG)) {
            enableBenchmarkImageMetrics { Log.d("SauceImages", it) }
        }
        // Cold-feed previews may arrive before the first composition installs the factory.
        SingletonImageLoader.setSafe { it.asyncImageLoader() }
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
