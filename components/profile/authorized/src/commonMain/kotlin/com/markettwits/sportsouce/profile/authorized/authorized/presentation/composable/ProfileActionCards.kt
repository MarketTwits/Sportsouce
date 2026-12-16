package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.remember
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.status.SauceStatusTone
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderPaymentStatus

internal fun stackProfileActions(width: Dp, fontScale: Float) = width < SauceSizes.touchTarget * 6 * fontScale

@Composable
internal fun ProfileActionCards(
    onClickResults: () -> Unit,
    onClickFavorites: () -> Unit,
    onClickMembers: () -> Unit,
    pendingRequests: Boolean,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = stackProfileActions(maxWidth, LocalDensity.current.fontScale)
        @Composable
        fun Action(modifier: Modifier, title: String, icon: ImageVector, onClick: () -> Unit, pending: Boolean = false) {
            @Composable
            fun ActionIcon() {
                if (pending) {
                    BadgedBox(badge = {
                        Badge(containerColor = SauceTheme.colors.action, modifier = Modifier.semantics {
                            contentDescription = "Есть входящие запросы"
                        })
                    }) { Icon(icon, null, tint = SauceTheme.colors.action) }
                } else Icon(icon, null, tint = SauceTheme.colors.action)
            }
            val interactions = remember { MutableInteractionSource() }
            SauceClickTarget(
                onClick = onClick,
                interactionSource = interactions,
                modifier = modifier.saucePressFeedback(interactions).sauceLiquidGlassSurface(
                    shape = SauceShapes.field,
                    shadowElevation = SauceSpacing.extraSmall,
                    interactionSource = interactions,
                ),
            ) {
                if (stacked) {
                    Row(Modifier.fillMaxWidth().padding(SauceSpacing.medium),
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium), verticalAlignment = Alignment.CenterVertically) {
                        ActionIcon()
                        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
                    }
                } else {
                    Column(Modifier.fillMaxWidth().padding(vertical = SauceSpacing.medium),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                        ActionIcon()
                        Text(title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelMedium, color = SauceTheme.colors.textPrimary, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        @Composable
        fun Actions(modifier: Modifier) {
            Action(modifier, "Результаты", Icons.Outlined.EmojiEvents, onClickResults)
            Action(modifier, "Избранное", Icons.Outlined.FavoriteBorder, onClickFavorites)
            Action(modifier, "Участники", Icons.Outlined.Groups, onClickMembers, pendingRequests)
        }
        if (stacked) Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) { Actions(Modifier.fillMaxWidth()) }
        else Row(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) { Actions(Modifier.weight(1f)) }
    }
}

internal fun StartOrderPaymentStatus.profileTone(): SauceStatusTone = when (this) {
    is StartOrderPaymentStatus.Success, is StartOrderPaymentStatus.Free -> SauceStatusTone.Success
    is StartOrderPaymentStatus.NotPaid -> SauceStatusTone.Warning
    is StartOrderPaymentStatus.PaymentCancelled -> SauceStatusTone.Danger
    is StartOrderPaymentStatus.OnPlace, is StartOrderPaymentStatus.WithoutStatus -> SauceStatusTone.Neutral
}
