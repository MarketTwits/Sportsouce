package com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.ButtonContentBase
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.buttons.SauceButtonVariant
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.sportsouce.auth.flow.internal.sign_in.presentation.store.SignInStore.VkStage
import org.jetbrains.compose.resources.painterResource
import sportsouce.components.auth.auth_flow.generated.resources.Res
import sportsouce.components.auth.auth_flow.generated.resources.vk_id_logo

@Composable
internal fun VkSignInContent(
    stage: VkStage,
    onClick: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
    ) {
        Text(
            text = when (stage) {
                VkStage.PREPARING -> "Подготавливаем вход через VK ID…"
                VkStage.READY -> "Телефон или почта в ВК и СпортСоюзе должны совпадать."
                VkStage.UNAVAILABLE -> "Не удалось загрузить настройки VK ID. Повторите попытку или войдите по паролю."
                VkStage.AUTHORIZING -> "Подтвердите вход в VK ID и вернитесь в приложение."
                VkStage.FINISHING -> "Вход подтверждён. Загружаем профиль…"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SauceTheme.colors.textSecondary,
        )
        if (stage == VkStage.UNAVAILABLE) {
            SauceButton(title = "Повторить", onClick = onRetry)
        } else {
            VkIdButton(loading = stage != VkStage.READY, onClick = onClick)
        }
        if (stage == VkStage.AUTHORIZING) {
            SauceButton(
                title = "Отменить вход",
                variant = SauceButtonVariant.Text,
                onClick = onCancel,
            )
        }
    }
}

@Composable
private fun VkIdButton(loading: Boolean, onClick: () -> Unit) {
    val brand = SauceTheme.colors.vkBrand
    ButtonContentBase(
        modifier = Modifier.fillMaxWidth().semantics { if (loading) stateDescription = "Загрузка" },
        shape = SauceShapes.badge,
        containerColor = brand,
        disabledContainerColor = brand,
        textColor = Color.White,
        disabledTextColor = Color.White,
        isEnabled = !loading,
        onClick = onClick,
        showContent = true,
        content = {
            Image(painterResource(Res.drawable.vk_id_logo), contentDescription = null)
            Text(
                text = "Войти с VK ID",
                modifier = Modifier.weight(1f).padding(horizontal = SauceSpacing.small),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = LocalContentColor.current,
                        strokeWidth = 2.dp,
                    )
                }
            }
        },
    )
}
