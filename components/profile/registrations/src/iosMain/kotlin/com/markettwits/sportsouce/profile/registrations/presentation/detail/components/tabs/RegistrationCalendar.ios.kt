package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs

import androidx.compose.runtime.Composable
import com.markettwits.IosPresenter

@Composable
internal actual fun rememberCalendarAction(event: RegistrationCalendar, onError: () -> Unit): () -> Unit = {
    IosPresenter.current?.calendar(event.filename, event.ics(), onError) ?: onError()
}
