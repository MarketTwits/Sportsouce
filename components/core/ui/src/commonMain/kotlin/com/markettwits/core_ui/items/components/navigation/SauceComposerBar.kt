package com.markettwits.core_ui.items.components.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.textField.BoundlessTextFieldBase
import com.markettwits.core_ui.items.components.textField.rememberSyncedTextFieldState
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.sauceLiquidGlassSurface
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Immutable
data class SauceComposerReply(
    val author: String,
    val onCancel: () -> Unit,
)

/** The scrolling body owns the backdrop. Only the editor itself needs a refractive surface. */
@Composable
fun SauceComposerFooter(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val canvas = SauceTheme.colors.background
    val shade = remember(canvas) {
        Brush.verticalGradient(
            0f to canvas.copy(alpha = 0f),
            .4f to canvas.copy(alpha = .32f),
            .9f to canvas,
            1f to canvas,
        )
    }
    Column(
        modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.ime)
            .background(shade)
            .windowInsetsPadding(WindowInsets.navigationBars),
        content = content,
    )
}

/** Unified bottom bar composer with system/IME insets and a liquid-glass input capsule. */
@Composable
fun SauceComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Напишите комментарий…",
    canSend: (String) -> Boolean = { it.trim().isNotEmpty() },
    isSending: Boolean = false,
    readOnly: Boolean = false,
    onClickReadOnly: (() -> Unit)? = null,
    reply: SauceComposerReply? = null,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    maxLength: Int? = null,
    counterThreshold: Float = 0.8f,
    disabledSendDescription: String? = null,
    editorContentDescription: String = if (readOnly) "Написать комментарий" else "Комментарий",
    sendContentDescription: String = "Отправить комментарий",
    sendingStateDescription: String = "Отправка комментария",
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChanged: (Boolean) -> Unit = {},
) {
    SauceComposerFooter(modifier = modifier) {
        SauceComposerInput(
            value = value,
            onValueChange = onValueChange,
            onSend = onSend,
            placeholder = placeholder,
            canSend = canSend,
            isSending = isSending,
            readOnly = readOnly,
            onClickReadOnly = onClickReadOnly,
            reply = reply,
            header = header,
            maxLength = maxLength,
            counterThreshold = counterThreshold,
            disabledSendDescription = disabledSendDescription,
            editorContentDescription = editorContentDescription,
            sendContentDescription = sendContentDescription,
            sendingStateDescription = sendingStateDescription,
            focusRequester = focusRequester,
            onFocusChanged = onFocusChanged,
        )
    }
}

/** Shared liquid-glass comment/message composer with optional header, single-line reply label, and send transition. */
@Composable
fun SauceComposerInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Напишите комментарий…",
    canSend: (String) -> Boolean = { it.trim().isNotEmpty() },
    isSending: Boolean = false,
    readOnly: Boolean = false,
    onClickReadOnly: (() -> Unit)? = null,
    reply: SauceComposerReply? = null,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    maxLength: Int? = null,
    counterThreshold: Float = 0.8f,
    disabledSendDescription: String? = null,
    editorContentDescription: String = if (readOnly) "Написать комментарий" else "Комментарий",
    sendContentDescription: String = "Отправить комментарий",
    sendingStateDescription: String = "Отправка комментария",
    focusRequester: FocusRequester = remember { FocusRequester() },
    onFocusChanged: (Boolean) -> Unit = {},
) {
    val colors = SauceTheme.colors
    var editorFocused by remember { mutableStateOf(false) }
    val editorState = rememberSyncedTextFieldState(value, onValueChange)
    val currentText = editorState.text.toString()
    val textLength = currentText.count { !it.isLowSurrogate() }
    val isOverLimit = maxLength != null && textLength > maxLength
    val effectiveCanSend = !readOnly && !isSending && !isOverLimit && canSend(currentText)
    val submit = {
        val text = editorState.text.toString()
        val length = text.count { !it.isLowSurrogate() }
        if (!readOnly && !isSending && (maxLength == null || length <= maxLength) && canSend(text)) {
            onSend(text)
        }
    }

    val floating = !readOnly && LocalSauceTopBar.current != null
    val material = if (floating) Modifier
        .sauceLiquidGlassSurface(
            shape = SauceShapes.card,
            shadowElevation = SauceSpacing.extraSmall,
            showSpecularHighlight = false,
        )
        .padding(SauceSpacing.extraSmall) else Modifier
    Column(
        modifier = modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small).then(material),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.extraSmall),
    ) {
        header?.invoke(this)
        val replyVisible = remember { MutableTransitionState(false) }
        SideEffect { replyVisible.targetState = reply != null }
        AnimatedVisibility(
            visibleState = replyVisible,
            enter = expandVertically(SauceMotion.resize(), expandFrom = Alignment.Bottom) + fadeIn(SauceMotion.feedback()),
            exit = shrinkVertically(SauceMotion.feedback(), shrinkTowards = Alignment.Bottom) + fadeOut(SauceMotion.exit()),
        ) {
            var previous by remember { mutableStateOf(reply) }
            if (reply != null) SideEffect { previous = reply }
            (reply ?: previous)?.let {
                SauceComposerReplyLabel(reply = it, enabled = !isSending && reply != null)
            }
        }
        val capsuleBorderColor = when {
            isOverLimit -> colors.danger.content
            editorFocused && !isSending -> colors.action
            else -> colors.border
        }
        // The small inline preview can be inside the scroll source itself. Never sample it recursively.
        val field = if (floating) Modifier.background(colors.surface.copy(alpha = .52f), SauceShapes.field)
        else Modifier.clip(SauceShapes.field).background(colors.surface)
        BoundlessTextFieldBase(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SauceSizes.fieldMinHeight)
                .then(field)
                .border(1.dp, capsuleBorderColor, SauceShapes.field)
                .focusRequester(focusRequester)
                .onFocusChanged {
                    editorFocused = it.isFocused
                    onFocusChanged(it.isFocused)
                }
                .onPreviewKeyEvent { event ->
                    when {
                        !readOnly && event.key == Key.Enter && (event.isCtrlPressed || event.isMetaPressed) -> {
                            if (event.type == KeyEventType.KeyDown) submit()
                            true
                        }
                        reply != null && !isSending && event.key == Key.Escape -> {
                            if (event.type == KeyEventType.KeyDown) reply.onCancel()
                            true
                        }
                        else -> false
                    }
                }
                .semantics {
                    contentDescription = editorContentDescription
                    if (isSending) stateDescription = sendingStateDescription
                },
            state = editorState,
            isError = isOverLimit,
            isEnabled = !isSending,
            readOnly = readOnly,
            transparentContainer = true,
            onClick = if (readOnly) onClickReadOnly else null,
            singleLine = false,
            minLines = 1,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Default,
            ),
            onKeyboardAction = { submit() },
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingIcon = if (readOnly) null else {
                {
                    val sendInteractions = remember { MutableInteractionSource() }
                    val showActiveBackground = effectiveCanSend || isSending
                    val sendScale = animateFloatAsState(
                        if (showActiveBackground) 1f else .87f, SauceMotion.feedback(), label = "Send icon",
                    )
                    val containerColor by animateColorAsState(
                        targetValue = colors.action.copy(alpha = if (showActiveBackground) 1f else 0f),
                        animationSpec = tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
                        label = "composer_send_bg",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (showActiveBackground) colors.onAction else colors.disabledContent,
                        animationSpec = tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
                        label = "composer_send_fg",
                    )
                    IconButton(
                        onClick = submit,
                        enabled = effectiveCanSend,
                        interactionSource = sendInteractions,
                        modifier = Modifier
                            .padding(4.dp)
                            .size(SauceSizes.touchTarget)
                            .clip(SauceShapes.button)
                            .sauceFocusOutline(sendInteractions, SauceShapes.button, colors.action, enabled = effectiveCanSend)
                            .semantics {
                                contentDescription = sendContentDescription
                                if (!effectiveCanSend && !isSending && !disabledSendDescription.isNullOrBlank()) {
                                    stateDescription = disabledSendDescription
                                }
                            },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = containerColor,
                            contentColor = contentColor,
                            disabledContainerColor = containerColor,
                            disabledContentColor = contentColor,
                        ),
                    ) {
                        Box(
                            modifier = Modifier.size(SauceSizes.icon),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = contentColor,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(SauceSizes.icon).graphicsLayer {
                                        scaleX = sendScale.value
                                        scaleY = sendScale.value
                                    },
                                )
                            }
                        }
                    }
                }
            },
        )
        if (maxLength != null && (textLength >= (maxLength * counterThreshold).toInt() || isOverLimit)) {
            Text(
                text = "$textLength / $maxLength",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverLimit) colors.danger.content else colors.textMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SauceSpacing.extraSmall),
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun SauceComposerReplyLabel(
    reply: SauceComposerReply,
    enabled: Boolean,
) {
    val colors = SauceTheme.colors
    val cancelInteractions = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = SauceSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Filled.Reply, null, Modifier.size(18.dp), tint = colors.action)
        Text(
            text = "Ответить: ${reply.author}",
            modifier = Modifier.weight(1f).padding(horizontal = SauceSpacing.small),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = colors.textPrimary,
        )
        IconButton(
            modifier = Modifier
                .padding(horizontal = SauceSpacing.small)
                .size(SauceSpacing.section)
                .sauceFocusOutline(cancelInteractions, SauceShapes.button, colors.action, enabled = enabled)
                .semantics { contentDescription = "Отменить ответ" },
            enabled = enabled,
            interactionSource = cancelInteractions,
            onClick = reply.onCancel,
        ) {
            Icon(Icons.Default.Close, null, Modifier.size(18.dp), tint = colors.textSecondary)
        }
    }
}
