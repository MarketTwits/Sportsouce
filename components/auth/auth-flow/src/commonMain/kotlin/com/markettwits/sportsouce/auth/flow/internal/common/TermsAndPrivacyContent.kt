package com.markettwits.sportsouce.auth.flow.internal.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import com.markettwits.buildkonfig.SportsauceRuntime
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
internal fun TermsAndPrivacyContent(modifier: Modifier = Modifier) {
    val link = LinkAnnotation.Url(
        url = SportsauceRuntime.environment.websiteUrl("confidentiality"),
        styles = TextLinkStyles(SpanStyle(color = SauceTheme.colors.action, textDecoration = TextDecoration.Underline)),
    )
    Text(
        buildAnnotatedString {
            append("Нажимая «Зарегистрироваться», вы соглашаетесь с ")
            withLink(link) { append("политикой конфиденциальности") }
        },
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        color = SauceTheme.colors.textSecondary,
    )
}
