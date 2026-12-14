package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs

import androidx.compose.runtime.Composable
import kotlinx.browser.document
import org.w3c.dom.HTMLAnchorElement

private external fun encodeURIComponent(value: String): String

@Composable
internal actual fun rememberCalendarAction(event: RegistrationCalendar, onError: () -> Unit): () -> Unit = {
    runCatching {
        val link = document.createElement("a") as HTMLAnchorElement
        link.download = event.filename
        link.href = "data:text/calendar;charset=utf-8," + encodeURIComponent(event.ics())
        link.click()
    }.onFailure { onError() }
}
