package com.markettwits.sportsouce.profile.results.di

import com.markettwits.buildkonfig.sportsauceEnvironment
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core_cloud.provider.*
import com.markettwits.sportsouce.auth.service.api.authDataSourceModule
import com.markettwits.sportsouce.auth.service.api.AuthDataSource
import com.markettwits.sportsouce.profile.results.data.*
import com.markettwits.sportsouce.profile.results.domain.MyResultsRepository
import com.markettwits.sportsouce.profile.results.domain.ResultsActionsRepository
import com.markettwits.sportsouce.profile.results.presentation.store.MyResultsStoreFactory
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val resultHistoryModule = module {
    includes(authDataSourceModule)
    single { MyResultsApi(HttpClientProviderBase(JsonProviderBase().provide(), sportsauceEnvironment.apiBaseUrl)) }
    singleOf(::MyResultsRepositoryBase) bind MyResultsRepository::class
}

internal val myResultsModule = module {
    includes(resultHistoryModule)
    single { ResultsActionsApi(HttpClientProviderBase(JsonProviderBase().provide(), sportsauceEnvironment.apiBaseUrl)) }
    single<ResultsActionsRepository> { ResultsActionsRepositoryBase(get(), get<AuthDataSource>()) }
    singleOf(::DefaultStoreFactory) bind StoreFactory::class
    singleOf(::MyResultsStoreFactory)
}
