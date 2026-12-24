package com.markettwits.sportsouce.start.search.search.presentation.components.publish

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.topbar.SauceGlassIconButton
import com.markettwits.core_ui.items.components.topbar.SauceSearchLink
import com.markettwits.core_ui.items.components.topbar.sauceToolbarActions
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.seasonal.SeasonalSearchDecoration
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun StartsSearchBarPublic(
    modifier: Modifier = Modifier,
    onClickSearchPanel: () -> Unit,
    onClickSettings: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 13.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SauceSearchLink(
            label = "Поиск старта",
            onClick = onClickSearchPanel,
            modifier = Modifier.weight(1f),
            trailing = { SeasonalSearchDecoration(Modifier.weight(1f)) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = SauceTheme.colors.textSecondary),
        )
        Spacer(Modifier.width(5.dp))
        Row(
            modifier = Modifier.sauceToolbarActions(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SauceGlassIconButton(
                onClick = onClickSettings,
                contentDescription = "Настройки",
            ) {
                Icon(
                    imageVector = SauceIcons.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
            actions()
        }
    }
}
