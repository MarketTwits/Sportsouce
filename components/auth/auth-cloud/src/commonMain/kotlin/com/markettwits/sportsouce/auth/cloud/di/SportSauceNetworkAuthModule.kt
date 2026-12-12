package com.markettwits.sportsouce.auth.cloud.di

import com.markettwits.buildkonfig.sportsauceEnvironment
import com.markettwits.core_cloud.provider.HttpClientProviderBase
import com.markettwits.core_cloud.provider.JsonProviderBase
import com.markettwits.sportsouce.auth.cloud.SportSauceNetworkAuthApi
import com.markettwits.sportsouce.auth.cloud.VkIdTokenApi
import org.koin.dsl.module
import org.koin.dsl.onClose

val sportSauceNetworkAuthModule = module {
    single { VkIdTokenApi() } onClose { it?.close() }
    single<SportSauceNetworkAuthApi> {
        SportSauceNetworkAuthApi(
            HttpClientProviderBase(
                json = JsonProviderBase().provide(),
                baseUrl = sportsauceEnvironment.apiBaseUrl
            )
        )
    }
}
