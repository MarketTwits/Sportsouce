package com.markettwits

import com.markettwits.buildkonfig.SportsauceEnvironment
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.buildkonfig.sportsauceEnvironmentModule
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

fun initKoin(
    modules: List<Module> = emptyList(),
    environment: SportsauceEnvironment = SportsauceRuntime.environment,
    appDeclaration: KoinAppDeclaration = {}
) = startKoin {
    appDeclaration()
    modules(listOf(sportsauceEnvironmentModule(environment)) + modules)
}