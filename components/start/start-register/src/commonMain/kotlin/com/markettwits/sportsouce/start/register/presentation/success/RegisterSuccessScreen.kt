package com.markettwits.sportsouce.start.register.presentation.success

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import com.markettwits.core_ui.items.components.buttons.SauceButton
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.screens.AdaptivePane
import com.markettwits.core_ui.items.theme.*

@Composable
fun RegisterSuccessScreen(component: RegisterSuccessComponent) {
    AdaptivePane(modifier = Modifier.safeDrawingPadding()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.sauceVerticalScroll(rememberScrollState()).padding(SauceSpacing.extraLarge),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SauceSpacing.large),
            ) {
                RegistrationCheck()
                Text("Вы успешно зарегистрировались на старт", color = SauceTheme.colors.textPrimary,
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
                Text("Вы можете оплатить участие в личном кабинете", color = SauceTheme.colors.textSecondary,
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                SauceButton("Продолжить", onClick = component::onClickContinue)
            }
        }
    }
}

@Composable
private fun RegistrationCheck() {
    val progress = remember { Animatable(0f) }
    val success = SauceTheme.colors.success
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(SauceMotion.progressMillis, easing = SauceMotion.feedbackEasing))
    }
    Canvas(Modifier.size(SauceSizes.touchTarget * 2)) {
        val t = progress.value
        drawCircle(success.container, size.width * (.4f + .1f * t))
        val start = Offset(size.width * .28f, size.height * .5f)
        val corner = Offset(size.width * .44f, size.height * .66f)
        val end = Offset(size.width * .73f, size.height * .35f)
        val stroke = size.width * .065f
        drawLine(success.content, start, start + (corner - start) * (t * 3).coerceAtMost(1f), stroke, StrokeCap.Round)
        if (t > 1f / 3) drawLine(success.content, corner, corner + (end - corner) * ((t * 3 - 1) / 2), stroke, StrokeCap.Round)
    }
}
