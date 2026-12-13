package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.markettwits.core_ui.items.components.cards.OnBackgroundCard
import com.markettwits.core_ui.items.components.status.SauceStatusBadge
import com.markettwits.core_ui.items.theme.*
import com.markettwits.sportsouce.profile.registrations.domain.StartOrderInfo

@Composable
internal fun ProfileRegistrationsBlock(
    modifier: Modifier = Modifier, registrations: List<StartOrderInfo>,
    registrationsCount: Int = registrations.size,
    onClickRegistration: (StartOrderInfo) -> Unit, onClickViewAll: () -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
        Box(Modifier.padding(horizontal = SauceSpacing.large)) {
            ProfileSectionHeader("Мои регистрации", if (registrationsCount == 0) "Все" else "Все $registrationsCount",
                onClick = onClickViewAll)
        }
        if (registrations.isEmpty()) {
            OnBackgroundCard(Modifier.padding(horizontal = SauceSpacing.large)) {
                Text("Регистраций пока нет", Modifier.padding(SauceSpacing.large), style = MaterialTheme.typography.bodyMedium,
                    color = SauceTheme.colors.textSecondary)
            }
        } else BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = registrationWidth(maxWidth, registrations.size > 1)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = SauceSpacing.large), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                registrations.take(3).forEach { registration ->
                    ProfilePreviewCard(registration.startTitle, registration.image, registration.dateStartPreview,
                        modifier = Modifier.width(cardWidth), onClick = { onClickRegistration(registration) }) {
                        SauceStatusBadge(registration.payment.title, tone = registration.payment.profileTone())
                    }
                }
            }
        }
    }
}

internal fun registrationWidth(width: Dp, multiple: Boolean): Dp {
    val inset = if (multiple) SauceSpacing.section * 2 else SauceSpacing.large * 2
    return (width - inset).coerceIn(SauceSizes.touchTarget * 4, SauceSizes.touchTarget * 8)
}
