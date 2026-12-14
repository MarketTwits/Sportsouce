package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.extensions.formatRussianPhone
import com.markettwits.core_ui.items.image.social_networks.*
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.profile.authorized.authorized.domain.UserProfile

@Composable
internal fun ProfileIdentity(
    userName: String,
    phoneNumber: String,
    socialNetwork: UserProfile.SocialNetwork,
    collapse: () -> Float,
    onClickEditProfile: () -> Unit,
    onSocialNetworkClick: (String) -> Unit,
    onAddSocialNetwork: () -> Unit,
) {
    val colors = SauceTheme.colors
    val phone = phoneNumber.formatRussianPhone()
    val hasLinks = with(socialNetwork) {
        instagram.isNotBlank() || telegram.isNotBlank() || vk.isNotBlank() || whatsapp.isNotBlank()
    }
    var showSocials by rememberSaveable { mutableStateOf(false) }
    val compact by remember(collapse) { derivedStateOf { compactNameAlpha(collapse()) >= .5f } }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(ProfileAvatarSize + SauceSpacing.medium))
        SauceClickTarget(
            onClickEditProfile,
            modifier = Modifier.graphicsLayer { alpha = 1f - compactNameAlpha(collapse()) }
                .semantics { if (compact) hideFromAccessibility() else contentDescription = "Редактировать профиль" },
            enabled = !compact,
        ) {
            Row(
                Modifier.padding(start = SauceSpacing.extraLarge, top = SauceSpacing.small), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
            ) {
                Text(
                    userName, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Outlined.Edit, null, Modifier.size(SauceSpacing.large), tint = colors.textSecondary)
            }
        }
        if (phone.isNotBlank() || hasLinks) {
            ProfileContactLine(phone, hasLinks) { showSocials = true }
        }
    }
    if (showSocials && hasLinks) {
        DefaultModalBottomSheet(onDismissRequest = { showSocials = false }, title = "Соцсети") {
            Column(Modifier.sauceVerticalScroll(rememberScrollState()).padding(horizontal = SauceSpacing.large)) {
                fun open(url: String) {
                    showSocials = false
                    onSocialNetworkClick(url)
                }
                with(socialNetwork) {
                    if (instagram.isNotBlank()) SauceActionRow("Instagram", { open(instagram) },
                        icon = InstagramIcon, iconTint = colors.instagramBrand, trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew)
                    if (telegram.isNotBlank()) SauceActionRow("Telegram", { open(telegram) },
                        icon = IconTelegram, iconTint = colors.telegramBrand, trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew)
                    if (vk.isNotBlank()) SauceActionRow("ВКонтакте", { open(vk) },
                        icon = IconVk, iconTint = colors.vkBrand, trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew)
                    if (whatsapp.isNotBlank()) SauceActionRow("WhatsApp", { open("https://wa.me/" + whatsapp.filter(Char::isDigit)) },
                        icon = WhatsappIcon, iconTint = colors.whatsappBrand, trailingIcon = Icons.AutoMirrored.Outlined.OpenInNew)
                }
                HorizontalDivider(color = colors.border)
                SauceActionRow("Изменить социальные сети", {
                    showSocials = false
                    onAddSocialNetwork()
                }, icon = Icons.Outlined.Edit)
                Spacer(Modifier.height(SauceSpacing.large))
            }
        }
    }
}

@Composable
private fun ProfileContactLine(phone: String, hasLinks: Boolean, onSocials: () -> Unit) {
    val colors = SauceTheme.colors
    val phoneStyle = MaterialTheme.typography.bodyMedium
    val linkStyle = MaterialTheme.typography.labelLarge
    val measurer = rememberTextMeasurer()
    val label = "Соцсети"
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = with(LocalDensity.current) {
            measurer.measure(phone, style = phoneStyle).size.width.toDp() +
                measurer.measure(label, style = linkStyle).size.width.toDp() +
                SauceSpacing.large + SauceSpacing.extraSmall * 2 + SauceSpacing.small * 2
        }
        val inline = phone.isNotBlank() && hasLinks && width + SauceSpacing.extraSmall <= maxWidth
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small, Alignment.CenterHorizontally),
            itemVerticalAlignment = Alignment.CenterVertically,
            maxItemsInEachRow = if (inline) 3 else 1,
        ) {
            if (phone.isNotBlank()) Text(
                phone, Modifier.padding(bottom = SauceSpacing.small),
                style = phoneStyle, color = colors.textSecondary,
            )
            if (inline) Spacer(Modifier.padding(bottom = SauceSpacing.small).size(SauceSpacing.extraSmall)
                .background(colors.textMuted, SauceShapes.button))
            if (hasLinks) SauceClickTarget(onClick = onSocials) {
                Row(Modifier.padding(bottom = SauceSpacing.small), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                    Text(label, style = linkStyle, color = colors.textSecondary)
                    Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(SauceSpacing.large), tint = colors.textSecondary)
                }
            }
        }
    }
}
