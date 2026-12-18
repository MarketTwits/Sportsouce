package com.markettwits.core_ui.items.extensions

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarTone
import com.markettwits.core_ui.items.components.snackbar.SauceSnackbarVisuals
import com.markettwits.core_ui.items.event.EventContent

suspend fun SnackbarHostState.showSauceSnackbar(
    message: String,
    tone: SauceSnackbarTone = SauceSnackbarTone.Neutral,
    duration: SnackbarDuration = SnackbarDuration.Long,
    actionLabel: String? = null,
): SnackbarResult = showSnackbar(SauceSnackbarVisuals(message, tone, duration, actionLabel))

suspend fun SnackbarHostState.showSauceSnackbar(
    event: EventContent,
    duration: SnackbarDuration = SnackbarDuration.Long,
): SnackbarResult = showSauceSnackbar(
    message = event.message,
    tone = if (event.success) SauceSnackbarTone.Success else SauceSnackbarTone.Error,
    duration = duration,
)

suspend fun SnackbarHostState.showUndoSnackbar(
    message: String,
    undoLabel: String = "Отменить",
    duration: SnackbarDuration = SnackbarDuration.Short,
    onUndo: () -> Unit,
): SnackbarResult {
    currentSnackbarData?.dismiss()
    val result = showSauceSnackbar(
        message = message,
        tone = SauceSnackbarTone.Neutral,
        duration = duration,
        actionLabel = undoLabel,
    )
    if (result == SnackbarResult.ActionPerformed) {
        onUndo()
    }
    return result
}
