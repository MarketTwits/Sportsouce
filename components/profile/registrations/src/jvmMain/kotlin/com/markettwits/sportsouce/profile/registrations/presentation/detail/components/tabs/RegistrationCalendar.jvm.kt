package com.markettwits.sportsouce.profile.registrations.presentation.detail.components.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import kotlinx.coroutines.*

@Composable
internal actual fun rememberCalendarAction(event: RegistrationCalendar, onError: () -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    return {
        scope.launch {
            try {
                val dialog = FileDialog(null as Frame?, "Сохранить событие", FileDialog.SAVE)
                try {
                    dialog.file = event.filename
                    dialog.isVisible = true
                    val target = File(dialog.directory, dialog.file ?: return@launch)
                    withContext(Dispatchers.IO) { target.writeText(event.ics()) }
                } finally { dialog.dispose() }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { onError() }
        }
    }
}
