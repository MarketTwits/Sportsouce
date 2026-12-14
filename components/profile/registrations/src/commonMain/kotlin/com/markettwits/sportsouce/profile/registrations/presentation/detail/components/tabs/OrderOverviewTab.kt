package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs

import com.markettwits.core_ui.items.image.albumImageUrl

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import androidx.compose.ui.graphics.RectangleShape

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.profile.cloud.model.registrations.RegistrationOptions
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
import com.markettwits.core_ui.items.image.AlbumImage
import com.markettwits.core_ui.items.image.AlbumImageSize
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.sportsouce.profile.registrations.presentation.detail.store.StartOrderStore.StartPriceResult
import com.markettwits.sportsouce.profile.registrations.presentation.management.InlineRegistrationError
import com.markettwits.sportsouce.profile.registrations.presentation.management.canManageSlot
import com.markettwits.sportsouce.profile.registrations.presentation.management.hasOptionsToPay
import com.markettwits.sportsouce.profile.registrations.presentation.management.inlinePaymentAvailable
import com.markettwits.sportsouce.profile.registrations.presentation.management.isRegistrationPast

@Composable
internal fun OrderOverviewTab(
    order: StartOrderInfo,
    price: StartPriceResult,
    options: RegistrationOptions?,
    onOpenStart: (() -> Unit)?,
    onPay: () -> Unit,
    onUpdatePrice: () -> Unit,
    onHelp: () -> Unit,
    onChangeDistance: () -> Unit,
    onManageOptions: (() -> Unit)?,
    onRefund: (() -> Unit)?,
    optionsError: String? = null,
    onCalendarError: () -> Unit = {},
) {
    val past = order.isRegistrationPast()
    val showOptionsPayment = onManageOptions != null && order.hasOptionsToPay(options)
    OrderDetailPage {
        RegistrationStartSummary(order, onOpenStart, onCalendarError)
        RegistrationStatusBanner(
            order,
            archived = past,
            actions = if (order.inlinePaymentAvailable()) ({
                RegistrationPaymentActions(price, onManageOptions != null, onPay, onUpdatePrice)
            }) else null,
        )
        if (showOptionsPayment) RegistrationOptionsDueBanner(order, options, onManageOptions)
        RegistrationOverviewActions(
            options = options,
            optionsError = optionsError.takeUnless { showOptionsPayment },
            onChangeDistance = onChangeDistance.takeIf { order.canManageSlot() },
            onManageOptions = onManageOptions.takeUnless { past || order.isRefunded || showOptionsPayment },
            onRefund = onRefund,
            onHelp = onHelp,
        )
    }
}

@Composable
private fun RegistrationStartSummary(order: StartOrderInfo, onOpenStart: (() -> Unit)?, onCalendarError: () -> Unit) {
    val colors = SauceTheme.colors
    val distances = order.members.map { it.distanceName.trim() }.filter(String::isNotEmpty).groupingBy { it }.eachCount()
    OrderSectionCard {
        Column(Modifier.fillMaxWidth()) {
            if (order.image.isNotBlank()) {
                val anchor = remember(order.image) { PhotoTransitionAnchor() }
                val open = remember(order.image) { mutableStateOf(false) }
                if (open.value) {
                    // Use the same orientation-corrected source as the poster at viewer resolution.
                    val fullImage = remember(order.image) { albumImageUrl(order.image, AlbumImageSize.Full) }
                    FullImageScreen(fullImage, transitionAnchor = anchor) { open.value = false }
                }
                SauceClickTarget(
                    onClick = { open.value = true }, onClickLabel = "Открыть фото старта",
                    shape = RectangleShape, modifier = Modifier.fillMaxWidth().height(SauceSizes.fieldMinHeight * 2),
                ) {
                    AlbumImage(order.image, AlbumImageSize.Cover, Modifier.matchParentSize().then(anchor.modifier()),
                        onPainter = anchor::updatePainter)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                        colors.surface.copy(alpha = 0f), colors.surface.copy(alpha = .08f), colors.surface,
                    ))))
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large)
                    .padding(top = if (order.image.isBlank()) SauceSpacing.large else SauceSpacing.extraSmall,
                        bottom = SauceSpacing.large),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                Text(
                    text = order.name.ifBlank { order.startTitle }.ifBlank { "Старт" },
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                if (order.dateStartPreview.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                        Icon(Icons.Outlined.CalendarToday, null, Modifier.size(SauceSpacing.large), tint = colors.action)
                        Text(order.dateStartPreview, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            }
            if (distances.isNotEmpty() || order.members.isNotEmpty()) {
                Canvas(Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large).height(1.dp)) {
                    val dash = SauceSpacing.extraSmall.toPx()
                    drawLine(colors.border, Offset.Zero, Offset(size.width, 0f), strokeWidth = size.height,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash * 2, dash)))
                }
                BoxWithConstraints(Modifier.fillMaxWidth().padding(SauceSpacing.large)) {
                    val inlineCount = maxWidth >= 250.dp * LocalDensity.current.fontScale
                    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                        val participant = order.members.singleOrNull()?.let { member ->
                            listOf(member.surname, member.name).filter { it.isNotBlank() && it !in listOf("Без имени", "Без фамилии") }
                                .joinToString(" ").takeIf { it.isNotBlank() }
                        }
                        val label = when {
                            distances.isEmpty() -> null
                            distances.size == 1 -> "Дистанция"
                            else -> "Дистанции"
                        }
                        val summary = participant ?: order.members.size.takeIf { it > 0 }?.let(::participantCount)
                        if (summary != null) Text(summary, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        if (label != null) Text(label, style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                        distances.forEach { (distance, count) ->
                            val countLabel = participantCount(count).takeIf { distances.size > 1 }
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                            ) {
                                Icon(Icons.Outlined.ConfirmationNumber, null, Modifier.size(18.dp), tint = colors.action)
                                Column(Modifier.weight(1f)) {
                                    Text(distance, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    if (!inlineCount && countLabel != null) {
                                        Text(countLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                }
                                if (inlineCount && countLabel != null) {
                                    Text(countLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
            order.calendarEvent()?.let { event ->
                val calendar = rememberCalendarAction(event, onCalendarError)
                OrderSectionDivider()
                SauceActionRow("Добавить в календарь", calendar, icon = Icons.Outlined.EventAvailable,
                    contentPadding = PaddingValues(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium))
            }
            if (onOpenStart != null) {
                HorizontalDivider(Modifier.padding(horizontal = SauceSpacing.large), color = colors.border)
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val showIcon = maxWidth >= 300.dp * LocalDensity.current.fontScale
                    SauceActionRow("Открыть страницу старта", onOpenStart, icon = Icons.Outlined.Flag.takeIf { showIcon },
                        contentPadding = PaddingValues(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium))
                }
            }
        }
    }
}

private fun participantCount(count: Int): String {
    val noun = when {
        count % 100 in 11..14 -> "участников"
        count % 10 == 1 -> "участник"
        count % 10 in 2..4 -> "участника"
        else -> "участников"
    }
    return "$count $noun"
}

@Composable
private fun RegistrationOverviewActions(
    options: RegistrationOptions?,
    optionsError: String?,
    onChangeDistance: (() -> Unit)?,
    onManageOptions: (() -> Unit)?,
    onRefund: (() -> Unit)?,
    onHelp: () -> Unit,
) {
    val colors = SauceTheme.colors
    val optionSubtitle = when {
        options?.paidOptions?.any { it.pendingChangeRequest?.status == "awaiting_payment" } == true -> "Ожидается доплата"
        options?.paidOptions?.any { it.pendingChangeRequest?.status == "pending" } == true -> "Изменение на проверке"
        options?.options?.any { it.status == "available" } == true -> "Можно добавить опции"
        else -> null
    }
    Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
        OrderSectionHeading("Действия с регистрацией")
        if (optionsError != null && onManageOptions != null) {
            InlineRegistrationError(
                optionsError, title = "Не удалось загрузить опции",
            )
        }
        OrderSectionCard {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val showIcons = maxWidth >= 300.dp * LocalDensity.current.fontScale
                val padding = PaddingValues(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium)
                val titleStyle = if (showIcons) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
                Column(Modifier.fillMaxWidth()) {
                    if (onChangeDistance != null) {
                        SauceActionRow("Изменить дистанцию", onChangeDistance, icon = Icons.Outlined.SwapHoriz.takeIf { showIcons },
                            contentPadding = padding, titleStyle = titleStyle)
                        HorizontalDivider(Modifier.padding(horizontal = SauceSpacing.large), color = colors.border)
                    }
                    if (onManageOptions != null) {
                        SauceActionRow(if (showIcons) "Дополнительные опции" else "Опции", onManageOptions, subtitle = optionSubtitle,
                            icon = Icons.Outlined.ShoppingBag.takeIf { showIcons }, contentPadding = padding, titleStyle = titleStyle)
                        HorizontalDivider(Modifier.padding(horizontal = SauceSpacing.large), color = colors.border)
                    }
                    if (onRefund != null) {
                        SauceActionRow("Вернуть слот", onRefund, icon = Icons.Outlined.Timer.takeIf { showIcons },
                            contentPadding = padding, titleStyle = titleStyle)
                        HorizontalDivider(Modifier.padding(horizontal = SauceSpacing.large), color = colors.border)
                    }
                    SauceActionRow("Помощь с регистрацией", onHelp, icon = Icons.AutoMirrored.Outlined.HelpOutline.takeIf { showIcons },
                        contentPadding = padding, titleStyle = titleStyle)
                }
            }
        }
    }
}
