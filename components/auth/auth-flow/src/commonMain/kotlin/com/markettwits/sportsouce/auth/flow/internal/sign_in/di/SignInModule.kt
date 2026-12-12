package com.markettwits.sportsouce.auth.flow.internal.sign_in.di

import com.markettwits.buildkonfig.sportsauceEnvironment
import com.markettwits.crashlitics.api.di.crashlyticsModule
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.SignInUseCase
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.SignInUseCaseBase
import com.markettwits.sportsouce.auth.flow.internal.sign_in.domain.vkSignInModule
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStoreFactory
import com.markettwits.sportsouce.auth.service.api.authDataSourceModule
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal val signInModule = module {
    includes(authDataSourceModule, crashlyticsModule, vkSignInModule)
    single<SignInUseCase> { SignInUseCaseBase(get(), get(), sportsauceEnvironment) }
    singleOf(::SignInStoreFactory)
}