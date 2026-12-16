package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.core_ui.items.image.AlbumImage
import com.markettwits.core_ui.items.image.AlbumImageSize
import com.markettwits.core_ui.items.image.albumImageUrl
import com.markettwits.core_ui.items.screens.FullImageScreen
import com.markettwits.core_ui.items.screens.PhotoTransitionAnchor
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.profile.cloud.model.registrations.RegistrationOptions
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo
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
        RegistrationTicket(order, past, onOpenStart, onCalendarError) {
            if (order.inlinePaymentAvailable()) {
                RegistrationPaymentActions(price, onManageOptions != null, onPay, onUpdatePrice)
            }
        }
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
private fun RegistrationTicket(
    order: StartOrderInfo,
    archived: Boolean,
    onOpenStart: (() -> Unit)?,
    onCalendarError: () -> Unit,
    payment: @Composable () -> Unit,
) {
    val colors = SauceTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(SauceShapes.card).background(colors.surface).drawWithCache {
            // Draw the border below the content so the two punched edges interrupt it.
            val outline = SauceShapes.card.createOutline(size, layoutDirection, this)
            val stroke = Stroke(width = 2.dp.toPx())
            onDrawBehind { drawOutline(outline, colors.border, style = stroke) }
        },
    ) {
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
                    bottom = SauceSpacing.small),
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
            if (archived && !order.isRefunded) {
                SauceStatusBadge("Старт завершён", showIndicator = false)
            }
        }
        TicketPerforation()
        Column(
            Modifier.fillMaxWidth().padding(horizontal = SauceSpacing.large)
                .padding(top = SauceSpacing.small, bottom = SauceSpacing.large),
            verticalArrangement = Arrangement.spacedBy(SauceSpacing.medium),
        ) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (order.id > 0) {
                    Row(
                        Modifier.padding(end = SauceSpacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                    ) {
                        Icon(Icons.Outlined.ConfirmationNumber, null, Modifier.size(SauceSizes.icon), tint = colors.action)
                        Text("№ ${order.id}", color = colors.action, style = MaterialTheme.typography.titleMedium)
                    }
                }
                SauceStatusBadge(
                    label = if (order.isRefunded) "Возврат оформлен" else order.payment.title,
                    tone = order.paymentTone(),
                    labelStyle = MaterialTheme.typography.labelLarge,
                )
            }
            if (order.members.isNotEmpty()) RegistrationTicketMembers(order)
            payment()
        }
        order.calendarEvent()?.let { event ->
            val calendar = rememberCalendarAction(event, onCalendarError)
            OrderSectionDivider()
            SauceActionRow("Добавить в календарь", calendar, icon = Icons.Outlined.EventAvailable,
                modifier = Modifier.padding(horizontal = 1.dp),
                contentPadding = PaddingValues(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium))
        }
        if (onOpenStart != null) {
            HorizontalDivider(Modifier.padding(horizontal = SauceSpacing.large), color = colors.border)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val showIcon = maxWidth >= 300.dp * LocalDensity.current.fontScale
                SauceActionRow("Открыть страницу старта", onOpenStart, icon = Icons.Outlined.Flag.takeIf { showIcon },
                    modifier = Modifier.padding(horizontal = 1.dp),
                    contentPadding = PaddingValues(horizontal = SauceSpacing.large, vertical = SauceSpacing.medium))
            }
        }
    }
}

@Composable
private fun TicketPerforation() {
    val colors = SauceTheme.colors
    Canvas(Modifier.fillMaxWidth().height(SauceSpacing.large)) {
        val radius = size.height / 2f
        val inset = SauceSpacing.large.toPx()
        val dash = SauceSpacing.extraSmall.toPx()
        val width = 1.dp.toPx()
        drawLine(
            colors.border, Offset(inset, radius), Offset(size.width - inset, radius),
            strokeWidth = width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
        )
        for (x in listOf(0f, size.width)) {
            drawCircle(colors.background, radius, center = Offset(x, radius))
            drawArc(
                colors.border, if (x == 0f) -90f else 90f, 180f, false,
                topLeft = Offset(x - radius, 0f), size = Size(size.height, size.height), style = Stroke(width),
            )
        }
    }
}

@Composable
private fun RegistrationTicketMembers(order: StartOrderInfo) {
    val colors = SauceTheme.colors
    val distances = remember(order.members) {
        order.members.map { it.distanceName.trim() }.filter(String::isNotEmpty).groupingBy { it }.eachCount()
    }
    val participant = order.members.singleOrNull()?.let { member ->
        listOf(member.surname, member.name).filter { it.isNotBlank() && it !in listOf("Без имени", "Без фамилии") }
            .joinToString(" ").takeIf { it.isNotBlank() }
    }
    Text(participant ?: participantCount(order.members.size), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
    if (distances.isEmpty()) return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val inline = maxWidth >= 250.dp * LocalDensity.current.fontScale
        Column(verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            Text(if (distances.size == 1) "Дистанция" else "Дистанции",
                style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            distances.forEach { (distance, count) ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                ) {
                    Icon(Icons.Default.NearMe, null, Modifier.size(SauceSpacing.large), tint = colors.action)
                    Column(Modifier.weight(1f)) {
                        Text(distance, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        if (!inline && distances.size > 1) {
                            Text(participantCount(count), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    if (inline && distances.size > 1) {
                        Text(participantCount(count), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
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
