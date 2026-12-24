package com.markettwits.sportsouce.profile.authorized.authorized.di

import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.markettwits.core.time.BaseTimeMapper
import com.markettwits.crashlitics.api.di.crashlyticsModule
import com.markettwits.intentActionModule
import com.markettwits.sportsouce.auth.service.api.authDataSourceModule
import com.markettwits.sportsouce.profile.authorized.authorized.data.AuthorizedProfileRepositoryBase
import com.markettwits.sportsouce.profile.authorized.authorized.data.RegistrationSports
import com.markettwits.sportsouce.profile.authorized.authorized.data.SportIndexCache
import com.markettwits.sportsouce.profile.authorized.authorized.data.cache.UserProfileCache
import com.markettwits.sportsouce.profile.authorized.authorized.data.mapper.AuthorizedProfileMapperBase
import com.markettwits.sportsouce.profile.authorized.authorized.domain.UserProfileInteractorBase
import com.markettwits.sportsouce.profile.authorized.authorized.presentation.store.AuthorizedProfileStoreFactory
import com.markettwits.sportsouce.profile.registrations.presentation.root.di.userStartRegistrationModule
import com.markettwits.sportsouce.profile.results.di.resultHistoryModule
import com.markettwits.sportsouce.starts.common.di.startsCommonModule
import com.markettwits.sportsouce.starts.recent.di.startsRecentModule
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val authorizedProfileModule = module {
    includes(
        authDataSourceModule,
        userStartRegistrationModule,
        resultHistoryModule,
        startsCommonModule,
        startsRecentModule,
        crashlyticsModule,
        intentActionModule
    )
    single<AuthorizedProfileStoreFactory> {
        AuthorizedProfileStoreFactory(
            storeFactory = get(),
            interactor = UserProfileInteractorBase(
                results = get(),
                sports = RegistrationSports(get(), SportIndexCache())::forStarts,
                repository = AuthorizedProfileRepositoryBase(
                    auth = get(),
                    remote = get(),
                    mapper = AuthorizedProfileMapperBase(
                        get(),
                        BaseTimeMapper()
                    ),
                    cache = UserProfileCache(),
                    registrations = get(),
                    identity = get(),
                )
            ),
            recentRepository = get(),
            intentAction = get(),
            exceptionTracker = get()
        )
    }
    singleOf(::DefaultStoreFactory) bind StoreFactory::class
}
