package com.markettwits.selfupdater.thirdparty.api

import com.markettwits.selfupdater.api.SelfUpdaterSourceApi
import com.markettwits.selfupdater.models.SelfUpdateResult
import com.markettwits.selfupdater.models.UpdateTarget
import org.koin.dsl.module

actual val selfUpdaterThirdPartyModule = module {
    single<SelfUpdaterSourceApi> { IosUpdates }
}

internal object IosUpdates : SelfUpdaterSourceApi {
    override suspend fun checkUpdate(manual: Boolean): SelfUpdateResult =
        if (manual) SelfUpdateResult.Unsupported else SelfUpdateResult.NoUpdates

    override fun updateTarget() = UpdateTarget.Ios
    override fun getInstallSourceName() = "iOS"
    override fun isSelfUpdateCanManualCheck() = false
}
