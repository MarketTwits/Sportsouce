package com.markettwits.sportsouce.news.cloud

import com.markettwits.buildkonfig.sportsauceEnvironment
import com.markettwits.core_cloud.provider.HttpClientProviderBase
import com.markettwits.core_cloud.provider.JsonProviderBase
import org.koin.dsl.module

val sportSauceNewsNetworkModule = module {
    single<SportSauceNewsNetworkApi> {
        SportSauceNewsNetworkApi(
            httpClient = HttpClientProviderBase(
                json = JsonProviderBase().provide(),
                baseUrl = sportsauceEnvironment.apiBaseUrl
            ),
        )
    }
}