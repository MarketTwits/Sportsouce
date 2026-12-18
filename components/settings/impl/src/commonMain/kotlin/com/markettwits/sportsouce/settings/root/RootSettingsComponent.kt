package com.markettwits.sportsouce.settings.root

import com.arkivanov.essenty.backhandler.BackHandlerOwner
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import com.markettwits.selfupdater.components.selft_update.component.SelfUpdateComponent
import com.markettwits.sportsouce.settings.api.api.MutableSettingsRepository
import com.markettwits.sportsouce.settings.internal.change_theme.component.ChangeThemeComponent
import com.markettwits.sportsouce.settings.internal.settings_menu.component.SettingsComponent
import kotlinx.serialization.Serializable

interface RootSettingsComponent : BackHandlerOwner {
    fun popBackStack()

    val childStack: Value<ChildStack<*, StackChild>>

    @Serializable
    sealed class StackConfig {
        @Serializable
        data object SettingsMenu : StackConfig()

        @Serializable
        data object SelfUpdate : StackConfig()

        @Serializable
        data object DataAndCache : StackConfig()

        @Serializable
        data object ChangeTheme : StackConfig()
    }

    sealed class StackChild {
        data class SettingsMenu(val component: SettingsComponent) : StackChild()
        data class SelfUpdate(val component: SelfUpdateComponent) : StackChild()
        data class DataAndCache(val settings: MutableSettingsRepository) : StackChild()
        data class ChangeTheme(val component: ChangeThemeComponent) : StackChild()
    }
}
