package com.markettwits.core_ui.items.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.menu.SauceActionMenu
import com.markettwits.core_ui.items.components.menu.SauceActionMenuItem
import com.markettwits.core_ui.items.components.progress.SauceLinearProgressIndicator
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarHost
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.core_ui.items.components.status.SauceStatusTone
import com.markettwits.core_ui.items.extensions.showUndoSnackbar
import com.markettwits.core_ui.items.haptics.rememberSauceHaptics
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import kotlinx.coroutines.launch

@Composable
internal fun CatalogStartActionsAndReviews() {
    val haptics = rememberSauceHaptics()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var favorite by remember { mutableStateOf(true) }
    var menuOpen by remember { mutableStateOf(false) }
    val toggleFavorite: () -> Unit = {
        favorite = !favorite
        if (favorite) {
            snackbar.currentSnackbarData?.dismiss()
            haptics.confirm()
        } else {
            scope.launch {
                snackbar.showUndoSnackbar("Старт убран из избранного") { favorite = true }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
        OnBackgroundCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(SauceSpacing.large),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Осенний трейл", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    SauceIconButton(
                        onClick = toggleFavorite,
                        label = if (favorite) "Убрать из избранного" else "Добавить в избранное",
                    ) {
                        Icon(
                            if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(SauceSizes.icon),
                            tint = if (favorite) SauceTheme.colors.danger.content else SauceTheme.colors.textSecondary,
                        )
                    }
                    Box {
                        SauceIconButton(onClick = { menuOpen = true }, label = "Действия со стартом") {
                            Icon(Icons.Default.MoreVert, contentDescription = null, tint = SauceTheme.colors.textSecondary)
                        }
                        SauceActionMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            items = listOf(
                                SauceActionMenuItem(
                                    title = if (favorite) "Убрать из избранного" else "Добавить в избранное",
                                    onClick = toggleFavorite,
                                    destructive = favorite,
                                ),
                            ),
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                    SauceStatusBadge("Фото")
                    SauceStatusBadge("Протокол", tone = SauceStatusTone.Success)
                }
                SauceSnackbarHost(snackbar)
            }
        }

        OnBackgroundCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(SauceSpacing.large),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                Text("Рейтинг", style = MaterialTheme.typography.titleMedium)
                SauceLinearProgressIndicator("Трасса и разметка", 0.9f, valueLabel = "9/10")
                SauceLinearProgressIndicator("Организация", 0.8f, valueLabel = "8/10")
                SauceLinearProgressIndicator("Удобства и комфорт", 0.7f, valueLabel = "7/10")
            }
        }
    }
}
