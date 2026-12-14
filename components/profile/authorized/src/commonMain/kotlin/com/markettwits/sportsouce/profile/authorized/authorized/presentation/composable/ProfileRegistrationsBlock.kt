package com.markettwits.sportsouce.profile.authorized.authorized.presentation.composable

import com.markettwits.core_ui.items.components.status.SauceStatusTone

import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import com.markettwits.sportsouce.profile.authorized.authorized.domain.registrationPreviews
import kotlinx.datetime.*
import kotlin.time.Clock
import kotlinx.coroutines.delay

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
            val today = produceState(Clock.System.todayIn(TimeZone.currentSystemDefault())) {
                while (true) {
                    val zone = TimeZone.currentSystemDefault()
                    value = Clock.System.todayIn(zone)
                    val midnight = value.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
                    delay((midnight - Clock.System.now()).inWholeMilliseconds.coerceAtLeast(1L))
                }
            }.value
            val previews = remember(registrations, today) { registrationPreviews(registrations, today) }
            val cardWidth = registrationWidth(maxWidth, registrations.size > 1)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = SauceSpacing.large), horizontalArrangement = Arrangement.spacedBy(SauceSpacing.medium)) {
                previews.forEach { (registration, countdown) ->
                    ProfilePreviewCard(registration.startTitle.ifBlank { registration.name }, registration.image, registration.dateStartPreview,
                        modifier = Modifier.width(cardWidth), onClick = { onClickRegistration(registration) }) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(SauceSpacing.small),
                            verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall)) {
                            if (registration.isRefunded) SauceStatusBadge("Возврат оформлен", tone = SauceStatusTone.Neutral)
                            else SauceStatusBadge(registration.payment.title, tone = when (registration.paymentCode) {
                                3 -> SauceStatusTone.Danger
                                7 -> SauceStatusTone.Warning
                                else -> registration.payment.profileTone()
                            })
                            if (countdown != null) SauceStatusBadge(countdown, showIndicator = false)
                        }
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
