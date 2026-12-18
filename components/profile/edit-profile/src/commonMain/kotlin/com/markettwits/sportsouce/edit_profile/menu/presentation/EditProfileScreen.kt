package com.markettwits.sportsouce.edit_profile.menu.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll as verticalScroll
import com.markettwits.core_ui.items.components.topbar.SauceScaffold as Scaffold
import com.markettwits.core_ui.items.components.topbar.TopBarWithClip
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.edit_profile.menu.presentation.component.EditProfileMenuComponentComponent
import com.markettwits.sportsouce.edit_profile.menu.presentation.components.EditProfileMenu
import com.markettwits.sportsouce.edit_profile.menu.presentation.components.profileMenu
import com.markettwits.sportsouce.edit_profile.menu.presentation.components.securityMenu

@Composable
fun EditProfileScreen(component: EditProfileMenuComponentComponent) {
    Scaffold(
        topBar = {
            TopBarWithClip(
                title = "Настройки профиля",
                goBack = {
                    component.obtainOutPut(EditProfileMenuComponentComponent.OutPut.GoBack)
                },
            )
        },
        containerColor = SauceTheme.colors.background,
    ) { paddingValues ->
        AdaptivePane(
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(SauceSpacing.large),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraLarge),
            ) {
                EditProfileMenu(
                    menu = profileMenu(),
                    onClickItem = component::obtainOutPut,
                )
                EditProfileMenu(
                    menu = securityMenu(),
                    onClickItem = component::obtainOutPut,
                )
            }
        }
    }
}
