package com.markettwits.core_ui.items.components.dialog

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.markettwits.core_ui.items.components.navigation.LocalNavigationViewport
import com.markettwits.core_ui.items.components.navigation.LocalScrollContentBottomPadding
import com.markettwits.core_ui.items.components.navigation.sauceVerticalScroll
import com.markettwits.core_ui.items.components.topbar.LocalOverlayBackdrop
import com.markettwits.core_ui.items.components.topbar.LocalSauceTopBar
import com.markettwits.core_ui.items.components.topbar.overlayBackdrop
import com.markettwits.core_ui.items.components.topbar.overlayGlass
import com.markettwits.core_ui.items.seasonal.PauseSeasonalMotion
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSpacing
import com.markettwits.core_ui.items.theme.SauceTheme
import dev.chrisbanes.haze.HazeState

// Some forms also embed SauceDialogContent in a page. Only the dialog window may sample its parent.
private val LocalDialogBackdrop = staticCompositionLocalOf<HazeState?> { null }

/** A separate window must not inherit the underlying screen's glass-bar geometry. */
@Composable
fun SauceDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    PauseSeasonalMotion()
    val source = overlayBackdrop()
    Dialog(onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val minimal = LocalSauceEffects.current == SauceEffects.Minimal
        val reveal = remember { Animatable(if (minimal) 1f else 0f) }
        LaunchedEffect(minimal) {
            if (minimal) reveal.snapTo(1f) else reveal.animateTo(1f, SauceMotion.feedback())
        }
        CompositionLocalProvider(
            LocalDialogBackdrop provides source,
            LocalOverlayBackdrop provides null,
            LocalNavigationViewport provides null,
            LocalSauceTopBar provides null,
            LocalScrollContentBottomPadding provides 0.dp,
        ) {
            Box(Modifier.padding(SauceSpacing.extraLarge).widthIn(max = 480.dp).fillMaxWidth()
                .graphicsLayer {
                    alpha = .6f + .4f * reveal.value
                    scaleX = .967f + .033f * reveal.value
                    scaleY = scaleX
                }) { content() }
        }
    }
}

/** The form scrolls in a short viewport; primary and dismiss actions stay reachable. */
@Composable
fun SauceDialogContent(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SauceTheme.colors
    Surface(modifier.widthIn(max = 480.dp).fillMaxWidth(), shape = SauceShapes.card,
        shadowElevation = SauceSpacing.small,
        border = BorderStroke(1.dp, colors.border),
        color = colors.surfaceRaised, contentColor = colors.textPrimary) {
        Box {
            Spacer(Modifier.matchParentSize().overlayGlass(LocalDialogBackdrop.current, colors.surfaceRaised))
            Column(Modifier.padding(SauceSpacing.extraLarge), verticalArrangement = Arrangement.spacedBy(SauceSpacing.large)) {
                Column(Modifier.weight(1f, fill = false).sauceVerticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(SauceSpacing.large)) {
                    Text(title, Modifier.fillMaxWidth().semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    content()
                }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SauceSpacing.small), content = actions)
            }
        }
    }
}
