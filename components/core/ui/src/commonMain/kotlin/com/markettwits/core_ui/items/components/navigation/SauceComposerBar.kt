package com.markettwits.core_ui.items.components.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
    val quote: String? = null,
    val onCancel: () -> Unit,
)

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
    SauceActionFooter(modifier = modifier) {
        HorizontalDivider(color = SauceTheme.colors.border)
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

/** Shared liquid-glass comment/message composer with optional header, reply quote banner, and send transition. */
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

    Column(
        modifier = modifier.padding(horizontal = SauceSpacing.large, vertical = SauceSpacing.small),
        verticalArrangement = Arrangement.spacedBy(SauceSpacing.small),
    ) {
        header?.invoke(this)
        if (reply != null) {
            SauceComposerReplyBanner(
                reply = reply,
                enabled = !isSending,
            )
        }
        val capsuleBorderColor = when {
            isOverLimit -> colors.danger.content
            editorFocused && !isSending -> colors.action
            else -> colors.border
        }
        CompositionLocalProvider(LocalSauceTopBar provides null) {
            BoundlessTextFieldBase(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SauceSizes.fieldMinHeight)
                .sauceLiquidGlassSurface(shape = SauceShapes.field, shadowElevation = 2.dp)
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
                    val containerColor by animateColorAsState(
                        targetValue = colors.actionSoft.copy(alpha = if (showActiveBackground) colors.actionSoft.alpha else 0f),
                        animationSpec = tween(SauceMotion.feedbackMillis, easing = SauceMotion.feedbackEasing),
                        label = "composer_send_bg",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (effectiveCanSend) colors.action else colors.disabledContent,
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
                                    color = colors.action,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(SauceSizes.icon),
                                )
                            }
                        }
                    }
                }
            },
        )
        }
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
private fun SauceComposerReplyBanner(
    reply: SauceComposerReply,
    enabled: Boolean,
) {
    val colors = SauceTheme.colors
    val cancelInteractions = remember { MutableInteractionSource() }
    Surface(
        color = colors.surfaceSubtle,
        shape = SauceShapes.field,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(start = SauceSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .padding(vertical = SauceSpacing.small)
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(SauceShapes.badge)
                    .background(colors.action),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.small),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Ответ: ${reply.author}",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.textPrimary,
                )
                if (!reply.quote.isNullOrBlank()) {
                    Text(
                        text = reply.quote,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.textSecondary,
                    )
                }
            }
            IconButton(
                modifier = Modifier
                    .size(SauceSizes.touchTarget)
                    .clip(SauceShapes.button)
                    .sauceFocusOutline(cancelInteractions, SauceShapes.button, colors.action, enabled = enabled)
                    .semantics { contentDescription = "Отменить ответ" },
                enabled = enabled,
                interactionSource = cancelInteractions,
                onClick = reply.onCancel,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
