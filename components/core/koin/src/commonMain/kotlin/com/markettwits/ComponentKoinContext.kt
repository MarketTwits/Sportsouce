package com.markettwits

import com.markettwits.buildkonfig.SportsauceEnvironment
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.buildkonfig.sportsauceEnvironmentModule
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import org.koin.core.KoinApplication
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.koinApplication

class ComponentKoinContext(
    private val retain: Boolean = true,
    private val environment: SportsauceEnvironment = SportsauceRuntime.environment,
) : InstanceKeeper.Instance {
    private var koinApp: KoinApplication? = null
    private val loadedModules = linkedSetOf<Module>()

    @OptIn(KoinInternalApi::class)
    fun getOrCreateKoinScope(modules: List<Module>): Scope {
        if (koinApp == null) {
            koinApp = koinApplication { modules(listOf(sportsauceEnvironmentModule(environment)) + modules) }
            loadedModules += modules
        } else {
            val newModules = modules.filterNot(loadedModules::contains)
            if (newModules.isNotEmpty()) {
                requireNotNull(koinApp).modules(newModules)
                loadedModules += newModules
            }
        }
        requireNotNull(koinApp).createEagerInstances()
        return requireNotNull(koinApp).koin.scopeRegistry.rootScope
    }

    override fun onDestroy() {
        if (retain)
            koinApp?.close()
    }
}

fun ComponentContext.getOrCreateKoinScope(modules: List<Module>): Scope {
    instanceKeeper.getOrCreate(ComponentKoinContext::class) {
        ComponentKoinContext()
    }.also {
        return it.getOrCreateKoinScope(modules)
    }
}
