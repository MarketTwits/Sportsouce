package com.markettwits.core_ui.items.components.snackbar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.theme.*
import kotlin.math.abs
import kotlin.math.sign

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
    // Material owns queuing, timeouts and accessibility duration adjustments.
    SnackbarHost(hostState, modifier) { data ->
        key(data) { SauceMessage(data) }
    }
}

@Composable
private fun SauceMessage(data: SnackbarData) {
    val colors = SauceTheme.colors
    val tone = (data.visuals as? SauceSnackbarVisuals)?.tone ?: SauceSnackbarTone.Neutral
    val status = when (tone) {
        SauceSnackbarTone.Neutral -> colors.neutral
        SauceSnackbarTone.Success -> colors.success
        SauceSnackbarTone.Error -> colors.danger
    }
    val icon = when (tone) {
        SauceSnackbarTone.Neutral -> Icons.Outlined.Info
        SauceSnackbarTone.Success -> Icons.Outlined.CheckCircle
        SauceSnackbarTone.Error -> Icons.Outlined.ErrorOutline
    }
    val minimal = LocalSauceEffects.current == SauceEffects.Minimal
    val entrance = remember { Animatable(if (minimal) 0f else 1f) }
    LaunchedEffect(minimal) {
        if (minimal) entrance.snapTo(0f)
        else if (entrance.value != 0f) entrance.animateTo(0f, spring(dampingRatio = .8f, stiffness = 520f))
    }
    val flingThreshold = with(LocalDensity.current) { 900.dp.toPx() }
    var width by remember { mutableIntStateOf(0) }
    var drag by remember { mutableFloatStateOf(0f) }
    val swipe = rememberDraggableState { drag += it }
    BoxWithConstraints(
        Modifier.imePadding().padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small)
            .widthIn(max = 560.dp).fillMaxWidth()
            .onSizeChanged { width = it.width }
            .graphicsLayer {
                translationY = SauceSpacing.large.toPx() * entrance.value
                translationX = drag
                alpha = 1f - (abs(drag) / size.width.coerceAtLeast(1f)).coerceAtMost(1f)
            }
            .draggable(swipe, Orientation.Horizontal, onDragStopped = { velocity ->
                val dismiss = width > 0 && (abs(drag) > width * .32f || abs(velocity) > flingThreshold)
                val target = if (dismiss) width * (if (abs(velocity) > flingThreshold) velocity else drag).sign else 0f
                animate(drag, target, animationSpec = SauceMotion.exit()) { value, _ -> drag = value }
                if (dismiss) data.dismiss()
            })
            .onPreviewKeyEvent {
                if (it.key == Key.Escape && it.type == KeyEventType.KeyUp) {
                    data.dismiss()
                    true
                } else false
            }
            .semantics {
                liveRegion = LiveRegionMode.Polite
                dismiss { data.dismiss(); true }
            }
            .sauceLiquidGlassSurface(shape = SauceShapes.card, shadowElevation = SauceSpacing.extraSmall,
                surfaceColor = status.container)
    ) {
        val label = data.visuals.actionLabel?.takeIf { it.isNotBlank() }
        val messageFocus = remember { MutableInteractionSource() }
        val density = LocalDensity.current
        val compact = maxWidth < 320.dp * density.fontScale
        val messageStyle = MaterialTheme.typography.bodyMedium
        // At large font sizes keep the user's type scale and fit one complete line.
        val lines = if (with(density) { messageStyle.lineHeight.toDp() } * 2 <= SauceSizes.fieldMinHeight) 2 else 1
        Row(
            Modifier.fillMaxWidth().heightIn(min = SauceSizes.touchTarget)
                .padding(start = SauceSpacing.medium, end = SauceSpacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
        ) {
            if (label == null || !compact) {
                Icon(icon, null, Modifier.padding(end = SauceSpacing.extraSmall).size(20.dp), tint = status.content)
            }
            // Server line breaks should not force an extra row. Semantics retain the full text.
            Text(
                text = remember(data.visuals.message) { data.visuals.message.replace(LineBreaks, " ") },
                modifier = Modifier.weight(1f)
                    .padding(vertical = SauceSpacing.extraSmall)
                    .sauceFocusOutline(messageFocus, SauceShapes.badge, status.content)
                    .focusable(interactionSource = messageFocus),
                style = messageStyle,
                color = status.content,
                maxLines = lines,
                overflow = TextOverflow.Ellipsis,
            )
            if (label != null) {
                val action = remember { MutableInteractionSource() }
                TextButton(
                    onClick = data::performAction,
                    interactionSource = action,
                    contentPadding = PaddingValues(horizontal = SauceSpacing.small),
                    modifier = Modifier.widthIn(max = (this@BoxWithConstraints.maxWidth - SauceSizes.touchTarget) * .48f)
                        .heightIn(min = SauceSizes.touchTarget)
                        .sauceFocusOutline(action, SauceShapes.button, status.content),
                ) {
                    Text(label.replace(LineBreaks, " "), color = status.content, style = MaterialTheme.typography.labelLarge,
                        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
            SauceIconButton(onClick = data::dismiss, label = "Закрыть уведомление") {
                Icon(Icons.Outlined.Close, null, Modifier.size(20.dp), tint = status.content)
            }
        }
    }
}

private val LineBreaks = Regex("[\r\n\u2028\u2029]+")
