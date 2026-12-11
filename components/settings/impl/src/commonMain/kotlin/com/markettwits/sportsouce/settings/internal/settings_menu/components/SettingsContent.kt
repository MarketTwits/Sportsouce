package com.markettwits.sportsouce.settings.internal.settings_menu.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll as verticalScroll
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceSpacing

@Composable
internal fun SettingsContent(
    modifier: Modifier = Modifier,
    applicationsMenu: List<SettingsMenuElement>,
    socialMenu: List<SettingsMenuElement>,
    versionName: String,
    versionBuildNumber: String,
    themeRowModifier: Modifier,
    onClickMenu: (SettingsMenuElement) -> Unit,
) {
    AdaptivePane(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraLarge),
        ) {
            SettingsMenuList(
                title = "Приложение",
                menuItems = applicationsMenu,
                themeRowModifier = themeRowModifier,
                onClick = onClickMenu,
            )
            SettingsMenuList(
                title = "О приложении",
                menuItems = socialMenu,
                onClick = onClickMenu,
            )
            SettingsApplicationVersionElement(
                versionName = versionName,
                versionBuildNumber = versionBuildNumber,
            )
        }
    }
}
