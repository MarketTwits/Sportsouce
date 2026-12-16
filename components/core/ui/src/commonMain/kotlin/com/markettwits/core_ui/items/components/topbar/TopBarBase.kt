package com.markettwits.core_ui.items.components.topbar

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markettwits.core_ui.items.components.status.SauceAnimatedCount
import com.markettwits.core_ui.items.theme.SauceTheme

@Composable
fun TopBarBase(
    modifier: Modifier = Modifier,
    title: String,
    isStatusBarHandle: Boolean = true,
    titleMaxLines: Int = 2,
    endAction: (@Composable () -> Unit)? = null,
    subtitle: (@Composable () -> Unit)? = null,
    goBack: () -> Unit,
) {
    val containerColor = sauceTopBarContainerColor()
    BoxWithConstraints(
        modifier = modifier
            .then(if (LocalInsideGlassTopBar.current) Modifier else Modifier.sauceTopBarScrim(containerColor))
            .then(if (isStatusBarHandle) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
            .padding(start = 5.dp, end = 8.dp)
            .heightIn(min = 56.dp)
            .fillMaxWidth()
    ) {
        SauceTopBarBackButton(goBack, Modifier.align(Alignment.CenterStart))

        val titleStyle = MaterialTheme.typography.titleMedium
        val titleInset = 48.dp
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val endInset = if (endAction == null) {
            val widestWord = title.split(' ').maxOf { word ->
                measurer.measure(word, titleStyle, softWrap = false, maxLines = 1).size.width
            }
            (maxWidth - titleInset - with(density) { widestWord.toDp() }).coerceIn(0.dp, titleInset)
        } else titleInset
        Column(
            modifier = Modifier.align(Alignment.Center)
                .padding(start = titleInset, end = endInset)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = title,
                color = SauceTheme.colors.textPrimary,
                style = titleStyle,
                textAlign = TextAlign.Center,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.invoke()
        }

        if (endAction != null) {
            Box(Modifier.align(Alignment.CenterEnd)) { endAction() }
        }
    }
}

@Composable
internal fun SauceTopBarBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    SauceGlassIconButton(onClick, modifier, contentDescription = "Назад", visualSize = 40.dp, shadowElevation = 2.dp) {
        Icon(Icons.Default.ArrowBackIosNew, contentDescription = null)
    }
}

@Composable
fun SauceTopBarFilterButton(onClick: () -> Unit, active: Boolean = false, count: Int = 0, label: String = "Фильтры") {
    val colors = SauceTheme.colors
    SauceGlassIconButton(
        onClick = onClick,
        contentDescription = label,
        visualSize = 40.dp,
        shadowElevation = 2.dp,
        badge = if (count > 0) {
            { Badge(Modifier.align(Alignment.TopEnd), containerColor = colors.action, contentColor = colors.onAction) { SauceAnimatedCount(count) } }
        } else null,
    ) {
        Icon(Icons.Default.FilterList, contentDescription = null, tint = if (active || count > 0) colors.action else colors.textPrimary)
    }
}
