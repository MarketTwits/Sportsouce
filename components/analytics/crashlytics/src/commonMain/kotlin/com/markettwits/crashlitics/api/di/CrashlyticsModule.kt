package com.markettwits.crashlitics.api.di

import com.markettwits.crashlitics.api.tracker.ExceptionTracker
import org.koin.dsl.module

expect val platformExceptionTracker: ExceptionTracker

val crashlyticsModule = module {
    single { platformExceptionTracker }
}
