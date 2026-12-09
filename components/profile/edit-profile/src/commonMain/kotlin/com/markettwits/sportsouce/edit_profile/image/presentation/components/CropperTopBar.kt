package com.markettwits.sportsouce.edit_profile.image.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.topbar.SauceGlassIconButton
import com.markettwits.core_ui.items.components.topbar.sauceTopBarContainerColor
import com.attafitamim.krop.core.crop.CropState
import com.markettwits.core_ui.items.theme.SauceTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CropperTopBar(state: CropState) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = sauceTopBarContainerColor(),
            scrolledContainerColor = sauceTopBarContainerColor(),
            actionIconContentColor = SauceTheme.colors.textPrimary,
            navigationIconContentColor = SauceTheme.colors.textPrimary
        ),
        title = {
            Text(
                text = "Изменить фото профиля",
                style = MaterialTheme.typography.titleMedium,
                color = SauceTheme.colors.textPrimary
            )
        },
        navigationIcon = {
            SauceGlassIconButton(
                onClick = { state.done(accept = false) },
                contentDescription = "Отмена",
                visualSize = 40.dp,
                shadowElevation = 2.dp,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
        },
        actions = {
            SauceGlassIconButton(
                onClick = { state.reset() },
                contentDescription = "Сбросить кадрирование",
                visualSize = 40.dp,
                shadowElevation = 2.dp,
            ) {
                Icon(Icons.Default.Restore, contentDescription = null)
            }
            SauceGlassIconButton(
                onClick = { state.done(accept = true) },
                enabled = !state.accepted,
                contentDescription = "Применить",
                visualSize = 40.dp,
                shadowElevation = 2.dp,
            ) {
                Icon(Icons.Default.Done, contentDescription = null)
            }
        },
    )
}
