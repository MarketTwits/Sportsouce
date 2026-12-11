package com.markettwits.sportsouce.auth.flow.internal.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.markettwits.buildkonfig.SportsauceRuntime

@Composable
fun TermsAndPrivacyContent(
    modifier: Modifier = Modifier,
    value: String = "Войти",
) {
    val privacyUrl = SportsauceRuntime.environment.websiteUrl("confidentiality")
    val link = LinkAnnotation.Url(
        url = privacyUrl,
        styles = TextLinkStyles(SpanStyle(
            fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, fontWeight = MaterialTheme.typography.bodyMedium.fontWeight,
            color = MaterialTheme.colorScheme.secondary,
            textDecoration = TextDecoration.Underline,
        )),
    )

    val annotatedText = buildAnnotatedString {
        withStyle(
            style = SpanStyle(
                fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, fontWeight = MaterialTheme.typography.bodyMedium.fontWeight,
                color = MaterialTheme.colorScheme.outline
            )
        ) {
            append("Нажимая \"$value\", вы соглашаетесь с ")
        }

        withLink(link) {
            append("Условиями обслуживания")
        }

        withStyle(
            style = SpanStyle(
                fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, fontWeight = MaterialTheme.typography.bodyMedium.fontWeight,
                color = MaterialTheme.colorScheme.outline
            )
        ) {
            append(" и ")
        }

        withLink(link) {
            append("Политикой конфиденциальности")
        }
    }

    Text(
        text = annotatedText,
        modifier = modifier.fillMaxWidth(),
        style = androidx.compose.ui.text.TextStyle(
            textAlign = TextAlign.Center,
            fontSize = 14.sp
        ),
    )
}
