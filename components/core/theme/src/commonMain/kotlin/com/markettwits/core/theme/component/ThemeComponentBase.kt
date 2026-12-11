package com.markettwits.core.theme.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.markettwits.ComponentKoinContext
import com.markettwits.sportsouce.settings.api.api.settingsModule

class ThemeComponentBase(
    private val componentContext: ComponentContext,
) : ThemeComponent, ComponentContext by componentContext {

    private val koinContext = instanceKeeper.getOrCreate(ComponentKoinContext::class) {
        ComponentKoinContext()
    }
    private val scope = koinContext.getOrCreateKoinScope(
        listOf(settingsModule)
    )

    private val feature = instanceKeeper.getOrCreate(ThemeComponentFeature::class) {
        ThemeComponentFeature(scope.get())
    }
    override val settings get() = feature.settings
}
