package com.markettwits.sportsouce.start.presentation.start.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.markettwits.core_ui.items.components.bottom_sheet.DefaultModalBottomSheet
import com.markettwits.core_ui.items.components.buttons.SauceClickTarget
import com.markettwits.core_ui.items.components.divider.BaseDivider
import com.markettwits.core_ui.items.components.list.SauceActionRow
import com.markettwits.core_ui.items.image.imageRequestCrossfade
import com.markettwits.core_ui.items.image.social_networks.SocialBrand
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.start.cloud.model.start.fields.Organizer

@Composable
internal fun StartOrganizers(modifier: Modifier = Modifier, organizer: List<Organizer>,
    onClickUrl: (String) -> Unit, onClickPhone: (String) -> Unit) {
    if (organizer.isEmpty()) return
    var selected by remember { mutableStateOf<Organizer?>(null) }
    StartContentBasePanel(modifier, label = "Контактное лицо") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
            organizer.sortedByDescending { it.isMain }.forEachIndexed { index, person ->
                if (index > 0) BaseDivider()
                key(person.id) {
                    val interactions = remember { MutableInteractionSource() }
                    val available = person.hasContacts()
                    val row: @Composable (Modifier) -> Unit = { rowModifier ->
                        Row(rowModifier.fillMaxWidth().heightIn(min = SauceSizes.touchTarget),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                            OrganizerAvatar(person)
                            OrganizerIdentity(person, Modifier.weight(1f))
                            if (available) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                                Modifier.size(SauceSizes.icon), tint = SauceTheme.colors.textMuted)
                        }
                    }
                    if (available) {
                        SauceClickTarget(onClick = { selected = person }, modifier = Modifier.fillMaxWidth(),
                            interactionSource = interactions, onClickLabel = "Контакты организатора") {
                            row(Modifier.saucePressFeedback(interactions))
                        }
                    } else row(Modifier)
                }
            }
        }
    }
    selected?.let { person ->
        DefaultModalBottomSheet(title = "Контакты организатора", onDismissRequest = { selected = null }) {
            OrganizerContactContent(person, onClickUrl, onClickPhone,
                Modifier.fillMaxWidth().sauceVerticalScroll(rememberScrollState()).padding(SauceSpacing.large))
        }
    }
}

private fun Organizer.hasContacts() = !phone.isNullOrBlank() || socialNetworks.any { !it.url.isNullOrBlank() }

@Composable
private fun OrganizerIdentity(person: Organizer, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        Text(person.name, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall, color = SauceTheme.colors.textPrimary)
        val role = if (person.isMain) "Главный организатор" else "Организатор"
        Text(role, Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textMuted)
        if (!person.hasContacts()) Text("Контакты не указаны", Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall, color = SauceTheme.colors.textSecondary)
    }
}

@Composable
private fun OrganizerAvatar(person: Organizer) {
    Box(Modifier.size(SauceSizes.touchTarget).clip(CircleShape).background(SauceTheme.colors.actionSoft), contentAlignment = Alignment.Center) {
        val path = person.photo?.fullPath
        val placeholder: @Composable () -> Unit = {
            val initials = remember(person.name) {
                person.name.split(' ').mapNotNull { word -> word.firstOrNull { it.isLetter() } }.take(2).joinToString("").uppercase()
            }
            if (initials.isEmpty() || LocalDensity.current.fontScale > 1.5f) Icon(Icons.Outlined.Business, null, Modifier.size(SauceSizes.icon), tint = SauceTheme.colors.onActionSoft)
            else Text(initials, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, color = SauceTheme.colors.onActionSoft, maxLines = 1)
        }
        if (path.isNullOrBlank()) placeholder()
        else SubcomposeAsyncImage(model = imageRequestCrossfade(path), contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            loading = { placeholder() }, error = { placeholder() }, success = {
                SubcomposeAsyncImageContent(modifier = Modifier.fillMaxSize(), contentDescription = null)
            })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OrganizerContactContent(person: Organizer, onClickUrl: (String) -> Unit, onClickPhone: (String) -> Unit,
    modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(SauceSpacing.large)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
            OrganizerAvatar(person)
            OrganizerIdentity(person, Modifier.weight(1f))
        }
        BaseDivider()
        person.phone?.takeIf { it.isNotBlank() }?.let { phone ->
            SauceActionRow(title = phone, subtitle = "Телефон", icon = Icons.Outlined.Phone, onClick = { onClickPhone(phone) })
        }
        val networks = person.socialNetworks.filter { !it.url.isNullOrBlank() }
        if (networks.isNotEmpty()) {
            Text("Социальные сети", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textSecondary)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.small)) {
                networks.forEach { social ->
                    OrganizerSocialButton(social.code) { social.url?.let(onClickUrl) }
                }
            }
        }
        if (!person.hasContacts()) Text("Контактная информация недоступна", Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium, color = SauceTheme.colors.textMuted)
    }
}

@Composable
private fun OrganizerSocialButton(code: String, onClick: () -> Unit) {
    val brand = SocialBrand.fromCode(code)
    val colors = SauceTheme.colors
    val interactions = remember { MutableInteractionSource() }
    SauceClickTarget(
        modifier = Modifier.size(SauceSizes.touchTarget),
        interactionSource = interactions,
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier.matchParentSize().saucePressFeedback(interactions)
                .background(colors.surfaceSubtle.copy(alpha = .65f), SauceShapes.field)
                .border(Dp.Hairline, colors.border.copy(alpha = .55f), SauceShapes.field),
            contentAlignment = Alignment.Center,
        ) {
            if (brand != null) {
                Image(brand.icon, brand.label, Modifier.size(SauceSizes.icon + SauceSpacing.extraSmall))
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = code.ifBlank { "Ссылка" },
                    modifier = Modifier.size(SauceSizes.icon),
                    tint = colors.action,
                )
            }
        }
    }
}
