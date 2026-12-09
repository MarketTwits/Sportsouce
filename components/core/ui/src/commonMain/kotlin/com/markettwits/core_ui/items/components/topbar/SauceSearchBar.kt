package com.markettwits.core_ui.items.components.topbar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.components.textField.FormTextFieldState
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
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
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = SauceTheme.colors
    val interactions = remember { MutableInteractionSource() }
    SauceSearchBarRow(modifier, onBack) {
        Row(
            modifier = Modifier.weight(1f)
                .heightIn(min = SauceSizes.touchTarget)
                .sauceLiquidGlassSurface(shadowElevation = 0.dp)
                .sauceFocusOutline(interactions, SauceShapes.button, colors.action)
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchIcon()
            FormTextFieldState(query, onQueryChange, onSearch) { state, submit ->
                BasicTextField(
                    state = state,
                    modifier = Modifier.weight(1f).semantics { contentDescription = searchLabel },
                    interactionSource = interactions,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = SolidColor(colors.action),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = submit,
                    decorator = { innerTextField ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 40.dp), contentAlignment = Alignment.CenterStart) {
                            if (state.text.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    modifier = Modifier.fillMaxWidth(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }
            if (query.isNotEmpty()) {
                SearchAction(Icons.Default.Close, "Очистить поиск", onClear)
            } else if (onVoiceSearch != null) {
                SearchAction(Icons.Default.Mic, "Голосовой поиск", onVoiceSearch)
            }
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
) {
    val colors = SauceTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val shape = SauceShapes.button
    Row(
        modifier = modifier
            .heightIn(min = SauceSizes.touchTarget)
            .sauceLiquidGlassSurface(shadowElevation = 0.dp)
            .sauceFocusOutline(interactions, shape, colors.action)
            .clickable(interactions, ripple(bounded = true, color = colors.action), role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchIcon()
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary,
            maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SearchIcon() {
    Icon(Icons.Rounded.Search, contentDescription = null, Modifier.size(18.dp), tint = SauceTheme.colors.textSecondary)
}

@Composable
private fun SearchAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(SauceSizes.touchTarget).semantics { contentDescription = label },
    ) {
        Icon(icon, contentDescription = null, tint = SauceTheme.colors.textSecondary)
    }
}
