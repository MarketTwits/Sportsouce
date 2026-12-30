package com.markettwits.core_ui.items.screens

import androidx.compose.ui.window.Dialog

@androidx.compose.runtime.Composable
actual fun SauceDialog(
    onDismissRequest: () -> Unit,
    properties: androidx.compose.ui.window.DialogProperties,
    content: @androidx.compose.runtime.Composable (() -> Unit),
) {
    IosOverlayBack(dismiss = { if (properties.dismissOnBackPress) onDismissRequest() })
    Dialog(onDismissRequest = onDismissRequest, properties = properties, content = content)
}
