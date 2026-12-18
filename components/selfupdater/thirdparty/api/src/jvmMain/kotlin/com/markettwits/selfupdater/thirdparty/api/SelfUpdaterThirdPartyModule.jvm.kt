package com.markettwits.selfupdater.thirdparty.api

import com.markettwits.buildkonfig.BuildKonfig
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.selfupdater.api.SelfUpdaterSourceApi
import com.markettwits.selfupdater.models.UpdateTarget
import org.koin.core.module.Module
import org.koin.dsl.module

actual val selfUpdaterThirdPartyModule: Module = module {

    single<SelfUpdaterSourceApi> {
        val isDev = SportsauceRuntime.environment.isDev
        val localFeed = if (isDev && BuildKonfig.DEV_UPDATE_PORT > 0) LocalDevUpdateFeed(BuildKonfig.DEV_UPDATE_PORT) else null
        if (isDev && localFeed == null) DevUpdatesDisabled(UpdateTarget.Desktop)
        else SelfUpdaterDesktop(parser = localFeed ?: get(), notifications = get())
    }
}
