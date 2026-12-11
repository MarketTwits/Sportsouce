package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.list.SauceListGroup
import com.markettwits.core_ui.items.components.status.SauceStatusTone
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderPaymentStatus

@Composable
internal fun ProfileActionCards(
    modifier: Modifier = Modifier,
    onClickFavorites: () -> Unit,
    onClickMembers: () -> Unit,
    onClickResults: () -> Unit,
    unreadNotifications: Int = 0,
    onClickNotifications: () -> Unit = {},
) {
    SauceListGroup(modifier = modifier) {
        item {
            SauceActionRow(
                "Уведомления",
                onClickNotifications,
                icon = Icons.Outlined.Notifications,
                count = unreadNotifications.takeIf { it > 0 }?.toString(),
            )
        }
        item { SauceActionRow("Мои результаты", onClickResults, icon = Icons.Outlined.EmojiEvents) }
        item { SauceActionRow("Избранное", onClickFavorites, icon = Icons.Default.FavoriteBorder) }
        item { SauceActionRow("Участники", onClickMembers, icon = Icons.Default.Groups) }
    }
}

internal fun StartOrderPaymentStatus.profileTone(): SauceStatusTone = when (this) {
    is StartOrderPaymentStatus.Success, is StartOrderPaymentStatus.Free -> SauceStatusTone.Success
    is StartOrderPaymentStatus.NotPaid -> SauceStatusTone.Warning
    is StartOrderPaymentStatus.PaymentCancelled -> SauceStatusTone.Danger
    is StartOrderPaymentStatus.OnPlace, is StartOrderPaymentStatus.WithoutStatus -> SauceStatusTone.Neutral
}
