package com.markettwits.buildkonfig

import org.koin.core.scope.Scope
import org.koin.dsl.module

fun sportsauceEnvironmentModule(environment: SportsauceEnvironment) = module {
    single { environment }
}

val Scope.sportsauceEnvironment: SportsauceEnvironment
    get() = getOrNull<SportsauceEnvironment>() ?: SportsauceRuntime.environment
