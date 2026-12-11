package com.markettwits.core_ui.items.components.snackbar

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

enum class SauceSnackbarTone { Neutral, Success, Error }

internal data class SauceSnackbarVisuals(
    override val message: String,
    val tone: SauceSnackbarTone,
    override val duration: SnackbarDuration,
    override val actionLabel: String?,
) : SnackbarVisuals {
    override val withDismissAction = true
}

/** Transient service messages; field validation belongs next to the editor. */
@Composable
fun SauceSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val colors = SauceTheme.colors
    SnackbarHost(hostState, modifier) { data ->
        val status = when ((data.visuals as? SauceSnackbarVisuals)?.tone ?: SauceSnackbarTone.Neutral) {
            SauceSnackbarTone.Neutral -> colors.neutral
            SauceSnackbarTone.Success -> colors.success
            SauceSnackbarTone.Error -> colors.danger
        }
        Snackbar(
            modifier = Modifier
                .padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small)
                .border(1.dp, status.content.copy(alpha = .35f), SauceShapes.field)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    dismiss { data.dismiss(); true }
                },
            shape = SauceShapes.field,
            containerColor = status.container,
            contentColor = status.content,
            actionContentColor = status.content,
            dismissActionContentColor = status.content,
            action = data.visuals.actionLabel?.let { label -> {
                val actionInteractions = remember { MutableInteractionSource() }
                TextButton(
                    onClick = data::performAction,
                    interactionSource = actionInteractions,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .sauceFocusOutline(actionInteractions, SauceShapes.button, status.content),
                ) {
                    Text(label, color = status.content)
                }
            } },
            dismissAction = if (data.visuals.withDismissAction) {
                {
                    val dismissInteractions = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = data::dismiss,
                        interactionSource = dismissInteractions,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(SauceShapes.button)
                            .sauceFocusOutline(dismissInteractions, SauceShapes.button, status.content),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть сообщение", tint = status.content)
                    }
                }
            } else null,
        ) { Text(data.visuals.message) }
    }
}
