package com.markettwits.core_ui.items.components.topbar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.buttons.SauceIconButton
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.navigation.sauceKeyboardShortcuts
import com.markettwits.core_ui.items.components.textField.FormTextFieldState
import com.markettwits.core_ui.items.icons.SauceIcons
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun SauceSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    searchLabel: String = placeholder,
    onSearch: KeyboardActionHandler? = null,
    onVoiceSearch: (() -> Unit)? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    autoFocus: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SauceTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val searchFocus = remember { FocusRequester() }
    if (autoFocus) LaunchedEffect(searchFocus) {
        // The keyboard shortcut scope takes focus on entry. Hand it to the editor after placement.
        withFrameNanos { }
        searchFocus.requestFocus()
    }
    var fieldFocused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    SauceSearchBarRow(
        modifier.sauceKeyboardShortcuts(
            onSearch = { searchFocus.requestFocus() },
            onEscape = { keyboard?.hide() },
            allowSlash = { !fieldFocused },
        ),
        onBack,
    ) {
        Row(
            modifier = Modifier.weight(1f)
                .heightIn(min = SauceSizes.touchTarget)
                // Editing keeps focus after release. Keep its outline independent of the glass light.
                .sauceLiquidGlassSurface(shadowElevation = 0.dp, showSpecularHighlight = false)
                .sauceFocusOutline(interactions, SauceShapes.button, colors.action)
                .padding(start = SauceSpacing.medium, end = SauceSpacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchIcon()
            FormTextFieldState(query, onQueryChange, onSearch) { state, submit ->
                BasicTextField(
                    state = state,
                    modifier = Modifier.weight(1f)
                        .focusRequester(searchFocus)
                        .onFocusChanged { fieldFocused = it.isFocused }
                        .semantics { contentDescription = searchLabel },
                    interactionSource = interactions,
                    textStyle = textStyle.copy(color = colors.textPrimary),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = SolidColor(colors.action),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = submit,
                    decorator = { innerTextField ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 40.dp), contentAlignment = Alignment.CenterStart) {
                            if (state.text.isEmpty()) {
                                // VoiceOver combines the editor label and its child text on iOS 15.
                                val hint = if (placeholder == searchLabel) Modifier.clearAndSetSemantics {} else Modifier
                                Box(hint) {
                                    Text(
                                        text = placeholder,
                                        modifier = Modifier.fillMaxWidth(),
                                        style = textStyle,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            innerTextField()
                        }
                    },
                )
            }
            if (query.isEmpty() && onVoiceSearch != null) {
                SearchAction(SauceIcons.Microphone, "Голосовой поиск", onVoiceSearch)
            }
        }
        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = expandHorizontally(SauceMotion.resize(), expandFrom = Alignment.Start, clip = false) + fadeIn(SauceMotion.feedback()),
            exit = shrinkHorizontally(SauceMotion.feedback(), shrinkTowards = Alignment.Start, clip = false) + fadeOut(SauceMotion.press()),
        ) {
            SauceGlassIconButton(
                onClick = onClear,
                contentDescription = "Очистить поиск",
                visualSize = SauceSizes.touchTarget - SauceSpacing.extraSmall,
                shadowElevation = 0.dp,
            ) { Icon(SauceIcons.Close, null, tint = colors.textSecondary) }
        }
        actions()
    }
}

@Composable
fun SauceSearchBarRow(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val full = LocalSauceEffects.current == SauceEffects.Full
    var separated by remember { mutableStateOf(!full || onBack == null) }
    LaunchedEffect(Unit) { separated = true }
    val gap by animateDpAsState(
        if (separated) SauceSpacing.extraSmall else 0.dp,
        SauceMotion.resize(), label = "Search glass gap",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = SauceSpacing.small, vertical = SauceSpacing.extraSmall)
            // The surfaces bridge during entry, then separate as their gap reaches 6–7 dp.
            .sauceGlassCluster(SauceSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        if (onBack != null) SauceTopBarBackButton(onClick = onBack)
        content()
    }
}

@Composable
fun SauceSearchLink(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = SauceTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val shape = SauceShapes.button
    Row(
        modifier = modifier
            .heightIn(min = SauceSizes.touchTarget)
            // Share Haze's interactive optics program with the adjacent glass buttons.
            .sauceLiquidGlassSurface(
                shadowElevation = 0.dp,
                showSpecularHighlight = false,
                interactionSource = interactions,
            )
            .sauceFocusOutline(interactions, shape, colors.action)
            .clickable(interactions, ripple(bounded = true, color = colors.action), role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchIcon()
        Text(label, style = textStyle, color = textStyle.color.takeOrElse { colors.textPrimary },
            maxLines = maxLines, overflow = TextOverflow.Ellipsis)
        trailing()
    }
}

@Composable
private fun SearchIcon() {
    Icon(SauceIcons.Search, contentDescription = null, Modifier.size(18.dp), tint = SauceTheme.colors.textSecondary)
}

@Composable
private fun SearchAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    SauceIconButton(onClick = onClick, label = label) {
        Icon(icon, contentDescription = null, tint = SauceTheme.colors.textSecondary)
    }
}
