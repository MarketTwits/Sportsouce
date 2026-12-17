package com.markettwits.sportsouce.settings.internal.change_theme.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

internal enum class DeviceKind { Phone, Tablet, Desktop }

internal data class PreviewDevice(val kind: DeviceKind, val aspect: Float)

@Composable
internal expect fun currentPreviewDevice(window: DpSize): PreviewDevice

// Follow the window orientation. Bound very tall phones and ultrawide windows so the artwork stays legible.
internal fun touchDevice(window: DpSize, tablet: Boolean = minOf(window.width, window.height) >= 600.dp): PreviewDevice {
    val landscape = window.width > window.height
    val ratio = minOf(window.width, window.height) / maxOf(window.width, window.height)
    val aspect = if (tablet) ratio.coerceIn(.63f, 1f) else ratio.coerceIn(.5f, .68f)
    return PreviewDevice(
        if (tablet) DeviceKind.Tablet else DeviceKind.Phone,
        if (landscape) 1f / aspect else aspect,
    )
}

internal fun desktopDevice(window: DpSize) =
    PreviewDevice(DeviceKind.Desktop, (window.width / window.height).coerceIn(1.32f, 1.94f))
