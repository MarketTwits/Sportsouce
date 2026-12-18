package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs

import androidx.compose.runtime.Composable
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

@Composable
internal actual fun rememberCalendarAction(event: RegistrationCalendar, onError: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(event.ics().encodeToByteArray()) }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { onError() }
        }
    }
    return {
        val insert = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, event.title)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.start.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds())
        try {
            context.startActivity(insert)
        } catch (_: ActivityNotFoundException) {
            runCatching { save.launch(event.filename) }.onFailure { onError() }
        } catch (_: SecurityException) { onError() }
    }
}
