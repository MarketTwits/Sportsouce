package com.markettwits.core_ui.items.components.topbar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.markettwits.core_ui.items.components.focus.sauceFocusOutline
import com.markettwits.core_ui.items.theme.LocalDarkOrLightTheme
import com.markettwits.core_ui.items.theme.LocalSauceEffects
import com.markettwits.core_ui.items.theme.SauceEffects
import com.markettwits.core_ui.items.theme.SauceMotion
import com.markettwits.core_ui.items.theme.SauceShapes
import com.markettwits.core_ui.items.theme.SauceSizes
import com.markettwits.core_ui.items.theme.SauceTheme
import com.markettwits.core_ui.items.theme.useLightweightWebEffects
import dev.chrisbanes.haze.*
import dev.chrisbanes.haze.HazeInputSharing
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.LocalGlassAccessibilitySettings
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.RefractionProfile
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.hazeGlassContainer
import kotlin.math.abs
import kotlinx.coroutines.flow.collectLatest

private const val ActionRevealStart = .22f
private val TopBarFadeExtension = 10.dp
private val TopBarBackdropFade = 32.dp
private val TopBarThemeFade = 44.dp

/** Each screen owns its backdrop. Modal windows and neighbouring navigation stacks cannot leak in. */
@Stable
class SauceTopBarState internal constructor(
    val haze: HazeState,
    background: State<Color>,
    internal val floating: Boolean = false,
    internal val shareBackdrop: Boolean = false,
) {
    internal val background by background
    private val areas = mutableStateMapOf<Any, TopBarArea>()
    private val scrollViewports = mutableStateMapOf<Any, TopBarViewport>()
    internal val backdropReveal = Animatable(0f)
    internal val scrollReveal = Animatable(0f)

    // Read boundary changes only. Off-screen pager siblings must not darken the active page.
    internal val hasContentBehind by derivedStateOf {
        val anchor = areas.values.firstOrNull { it.primary }?.bounds ?: areas.values.firstOrNull()?.bounds
        anchor != null && scrollViewports.values.any { viewport ->
            val rect = viewport.bounds.rect
            viewport.bounds.root === anchor.root && rect.left < anchor.rect.right && rect.right > anchor.rect.left &&
                if (viewport.reversed) viewport.scroll.canScrollForward else viewport.scroll.canScrollBackward
        }
    }

    private val drawnSources = mutableStateMapOf<Any, Unit>()
    internal val hasRecordedBackdrop by derivedStateOf { drawnSources.isNotEmpty() }

    @Composable
    @OptIn(dev.chrisbanes.haze.ExperimentalHazeApi::class)
    internal fun sourceModifier(zIndex: Float = 0f, viewport: TopBarViewport? = null): Modifier {
        if (LocalSauceEffects.current == SauceEffects.Minimal) return Modifier
        val key = remember(this) { Any() }
        DisposableEffect(this, key) {
            onDispose {
                drawnSources.remove(key)
                scrollViewports.remove(key)
            }
        }
        SideEffect {
            if (viewport == null) scrollViewports.remove(key) else scrollViewports[key] = viewport
        }
        // Keep the toolbar solid until a source has drawn real pixels.
        // Sharing allocates a source-sized GPU layer. Only opt in for the measured multi-control toolbar.
        val sharing = if (shareBackdrop && floating && LocalSauceEffects.current == SauceEffects.Full) {
            HazeInputSharing.Auto
        } else {
            HazeInputSharing.Never
        }
        return Modifier.hazeSource(haze, zIndex = zIndex, key = key, inputSharing = sharing).drawWithContent {
            drawContent()
            if (size.minDimension > 0f && key !in drawnSources) drawnSources[key] = Unit
        }
    }

    internal fun liveGlassAlpha(requestedAlpha: Float): Float =
        if (hasRecordedBackdrop) requestedAlpha * backdropReveal.value else 0f

    /** Toolbar and its pinned sections form one capture region, even while the toolbar collapses. */
    internal val bounds: TopBarBounds? by derivedStateOf {
        val anchor = areas.values.firstOrNull { it.primary } ?: areas.values.firstOrNull()
            ?: return@derivedStateOf null
        var combined: Rect? = null
        for (area in areas.values) {
            val rect = area.bounds.rect
            if (area.bounds.root !== anchor.bounds.root || rect.height <= 0f || rect.width <= 0f) continue
            val previous = combined
            combined = if (previous == null) rect else Rect(
                minOf(previous.left, rect.left), minOf(previous.top, rect.top),
                maxOf(previous.right, rect.right), maxOf(previous.bottom, rect.bottom),
            )
        }
        combined?.let { TopBarBounds(anchor.bounds.root, it) } ?: anchor.bounds
    }

    internal fun update(key: Any, coordinates: LayoutCoordinates, primary: Boolean, hasGlass: Boolean = false) {
        val p = coordinates.positionInRoot()
        areas[key] = TopBarArea(TopBarBounds(coordinates.findRootCoordinates(),
            Rect(p.x, p.y, p.x + coordinates.size.width, p.y + coordinates.size.height)), primary, hasGlass)
    }

    internal fun glassEdge(key: Any): TopBarEdge? {
        val area = areas[key]?.bounds ?: return null
        val edge = area.rect
        val continues = areas.values.any { next ->
            val bounds = next.bounds.rect
            next.hasGlass && next.bounds.root === area.root && bounds.height > 0f &&
                abs(bounds.top - edge.bottom) <= 1f && bounds.left < edge.right && bounds.right > edge.left
        }
        val viewport = scrollViewports.values.asSequence().filter {
            val bounds = it.bounds
            bounds.root === area.root && bounds.rect.bottom > edge.bottom &&
                bounds.rect.left < edge.right && bounds.rect.right > edge.left
        }.minByOrNull { it.bounds.rect.top }
        // A separate pinned control between the toolbar and the scrolling body owns its own pixels.
        if (edge.height <= 0f || continues || (viewport != null && viewport.bounds.rect.top > edge.bottom + 1f)) return null
        val available = viewport?.let { (edge.bottom - it.visibleTop).coerceIn(0f, edge.height) } ?: edge.height
        return TopBarEdge(edge.height, available)
    }

    internal fun remove(key: Any) { areas.remove(key) }
}

private data class TopBarArea(val bounds: TopBarBounds, val primary: Boolean, val hasGlass: Boolean)

internal data class TopBarBounds(val root: LayoutCoordinates, val rect: Rect)
internal data class TopBarViewport(
    val bounds: TopBarBounds,
    val visibleTop: Float,
    val scroll: ScrollableState,
    val reversed: Boolean,
)
internal data class TopBarEdge(val height: Float, val underlap: Float)
val LocalSauceTopBar = staticCompositionLocalOf<SauceTopBarState?> { null }
internal val LocalInsideGlassTopBar = staticCompositionLocalOf { false }

@Composable
fun rememberSauceTopBarState(
    floating: Boolean = false,
    containerColor: Color = Color.Unspecified,
    shareBackdrop: Boolean = false,
): SauceTopBarState {
    val canvas = SauceTheme.colors.background
    // A cover can animate its tint on every scroll frame. Keep the captured layers and reveal alive.
    val background = rememberUpdatedState(containerColor.takeOrElse { canvas }.compositeOver(canvas))
    val haze = rememberHazeState()
    val state = remember(haze, floating, shareBackdrop) {
        SauceTopBarState(haze, background, floating, shareBackdrop)
    }
    if (LocalSauceEffects.current == SauceEffects.Minimal) return state
    LaunchedEffect(state) {
        snapshotFlow { state.hasContentBehind }.collectLatest { covered ->
            val target = if (covered) 1f else 0f
            if (state.scrollReveal.value != target) state.scrollReveal.animateTo(target, SauceMotion.feedback())
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.hasRecordedBackdrop }.collectLatest { ready ->
            state.backdropReveal.snapTo(0f)
            if (ready) state.backdropReveal.animateTo(1f, tween(160))
        }
    }
    return state
}

/** Only the container becomes transparent; fields, chips, text and icons retain their own styling. */
@Composable
fun sauceTopBarContainerColor(): Color =
    if (LocalInsideGlassTopBar.current) Color.Transparent
    else LocalSauceTopBar.current?.background ?: SauceTheme.colors.background

/** The backdrop gets its own drawing layer so the fade leaves toolbar controls sharp. */
@Composable
internal fun Modifier.sauceTopBarGlass(
    state: SauceTopBarState,
    primary: Boolean = true,
    effectAlpha: Float = 1f,
): Modifier {
    val key = remember(state) { Any() }
    DisposableEffect(state, key) { onDispose { state.remove(key) } }
    val surface = state.background
    val dark = LocalDarkOrLightTheme.current
    val materialAlpha = effectAlpha.coerceIn(0f, 1f)
    val blurAvailable = HazeBlurDefaults.isBlurEnabledByDefault() &&
        !LocalGlassAccessibilitySettings.current.reduceTransparency
    val density = LocalDensity.current
    val extension = with(density) { TopBarFadeExtension.roundToPx() }
    val edge = remember(state, key) { derivedStateOf { state.glassEdge(key) } }.value
    val moderate = LocalSauceEffects.current == SauceEffects.Moderate
    val backdrop = if (blurAvailable && materialAlpha > 0f && state.hasRecordedBackdrop) {
        val style = remember(state, surface, materialAlpha, edge, density, moderate) {
            HazeBlurStyle {
                backgroundColor(surface)
                blurRadius(if (moderate) 5.dp else 7.dp)
                noiseFactor(0f)
                fallbackColorEffect(HazeColorEffect.tint(surface.copy(alpha = .88f)))
                if (edge != null) with(density) {
                    val end = edge.height + extension
                    val start = maxOf(end - TopBarBackdropFade.toPx(), edge.height - edge.underlap)
                    mask(topBarEdgeGradient(Color.Black, start, end))
                }
                // Blend a fixed-radius blur instead of rebuilding a filter for every scroll frame.
                alpha(materialAlpha * (.82f + .18f * state.scrollReveal.value))
            }
        }
        Modifier.hazeBlur(HazeInput.Sources(state.haze, retention = HazeSourceRetention.ClearWhenUnavailable), style)
    } else Modifier
    val tintAlpha = when {
        !blurAvailable -> 1f
        dark -> .68f
        else -> .66f
    }
    return onGloballyPositioned { state.update(key, it, primary, hasGlass = true) }
        .then(if (edge != null) Modifier.layout { measurable, constraints ->
            // Feather the last few pixels without moving the toolbar or the body.
            val layer = measurable.measure(constraints.offset(vertical = extension))
            layout(layer.width, layer.height - extension) { layer.placeRelative(0, 0) }
        } else Modifier)
        .clipToBounds()
        .then(backdrop)
        .drawWithCache {
            val tintFade = edge?.let {
                // Without recorded pixels the theme must cover the entire toolbar immediately.
                val start = if (state.hasRecordedBackdrop) {
                    maxOf(size.height - TopBarThemeFade.toPx(), it.height - it.underlap)
                } else it.height
                topBarEdgeGradient(surface, start, size.height)
            }
            onDrawBehind {
                // Lift the solid cover only after the recorded blur is available.
                val tint = if (blurAvailable) tintAlpha + .065f * state.scrollReveal.value else 1f
                val alpha = materialAlpha * (1f - (1f - tint) * state.liveGlassAlpha(1f))
                if (tintFade == null) drawRect(surface, alpha = alpha)
                else drawRect(tintFade, alpha = alpha)
            }
        }
        .then(if (edge != null) Modifier.padding(bottom = TopBarFadeExtension) else Modifier)
}

private fun topBarEdgeGradient(color: Color, startY: Float, endY: Float): Brush =
    Brush.verticalGradient(
        0f to color,
        .20f to color.copy(alpha = color.alpha * .90f),
        .50f to color.copy(alpha = color.alpha * .49f),
        .80f to color.copy(alpha = color.alpha * .10f),
        1f to color.copy(alpha = 0f),
        startY = startY,
        endY = endY,
    )

fun Modifier.sauceTopBarScrim(surface: Color, opacity: () -> Float = { 1f }): Modifier = drawWithCache {
    val fadeHeight = minOf(52.dp.toPx(), size.height * .36f).coerceAtLeast(1f)
    val scrim = topBarEdgeGradient(surface, size.height - fadeHeight, size.height)
    onDrawBehind {
        val alpha = opacity().coerceIn(0f, 1f)
        if (alpha > 0f) drawRect(scrim, alpha = alpha)
    }
}

/** Record a viewport without a toolbar only while a floating control needs it. */
@Composable
fun Modifier.sauceOverlaySource(enabled: Boolean): Modifier =
    if (enabled) then(LocalSauceTopBar.current?.sourceModifier() ?: Modifier) else this

/** Non-scrolling full-bleed content, e.g. the photo editor, can be a backdrop without moving controls. */
@Composable
fun SauceTopBarBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val state = LocalSauceTopBar.current
    Box(modifier.then(state?.sourceModifier() ?: Modifier), content = content)
}

/** Registers a floating top chrome region with the shared backdrop and draws a soft top edge scrim. */
@Composable
fun Modifier.sauceTopBarFloatingHost(
    state: SauceTopBarState,
    primary: Boolean = true,
    scrimColor: Color = Color.Unspecified,
    scrimAlpha: Float = 1f,
    statusBarInsets: WindowInsets = WindowInsets.statusBars,
): Modifier {
    val key = remember(state) { Any() }
    DisposableEffect(state, key) { onDispose { state.remove(key) } }
    val alpha = scrimAlpha.coerceIn(0f, 1f)
    return onGloballyPositioned { state.update(key, it, primary) }
        .drawBehind {
            if (alpha <= 0f || size.height <= 0f) return@drawBehind
            val background = scrimColor.takeOrElse { state.background }
            val opacity = alpha * (.90f + .10f * state.scrollReveal.value)
            val statusTop = statusBarInsets.getTop(this).toFloat().coerceIn(0f, size.height)
            val capsuleMid = (statusTop + size.height) / 2f
            val fadeEnd = (capsuleMid + 6.dp.toPx()).coerceAtMost(size.height).coerceAtLeast(statusTop + 1f)
            drawRect(
                Brush.verticalGradient(
                    0f to background.copy(alpha = opacity),
                    0.32f to background.copy(alpha = 0.97f * opacity),
                    0.58f to background.copy(alpha = 0.77f * opacity),
                    0.82f to background.copy(alpha = 0.32f * opacity),
                    1f to background.copy(alpha = 0f),
                    startY = 0f,
                    endY = fadeEnd,
                ),
            )
        }
}

/** Share one container for adjacent actions on a shared backdrop. Keep each lens independent. */
@Composable
fun Modifier.sauceToolbarActions(): Modifier =
    if (LocalSauceTopBar.current?.shareBackdrop == true) sauceGlassCluster(0.dp) else this

@Composable
internal fun Modifier.sauceGlassCluster(mergeDistance: Dp): Modifier =
    if (LocalSauceEffects.current != SauceEffects.Full || LocalSauceTopBar.current == null || LocalGlassAccessibilitySettings.current.reduceTransparency) this
    else hazeGlassContainer(mergeDistance = mergeDistance, memberTransitionSpec = SauceMotion.resize())

/** Rounded controls use refractive Glass. The full-width toolbar uses a feathered Blur instead. */
@Composable
fun Modifier.sauceLiquidGlassSurface(
    shape: Shape = SauceShapes.button,
    shadowElevation: Dp = 8.dp,
    containerTint: Color = Color.Unspecified,
    interactionSource: InteractionSource? = null,
    surfaceColor: Color = Color.Unspecified,
    showSpecularHighlight: Boolean = true,
    overPhoto: Boolean = false,
): Modifier {
    val host = LocalSauceTopBar.current
    val colors = SauceTheme.colors
    val dark = LocalDarkOrLightTheme.current
    val reduceTransparency = LocalGlassAccessibilitySettings.current.reduceTransparency
    // Read the animated backdrop in the draw/style callbacks, without recomposing every control.
    fun base() = containerTint.takeOrElse { host?.background ?: colors.background }
    fun fill(base: Color) = when {
        surfaceColor == Color.Unspecified -> if (dark) lerp(base, colors.surface, .35f) else colors.surfaceRaised
        overPhoto -> surfaceColor.copy(alpha = 1f)
        else -> surfaceColor
    }

    val shadowColor = colors.material.scrim.copy(alpha = if (dark) 0.42f else 0.16f)
    // The thin outline already separates low-elevation controls on the opaque web surface.
    val skipShadow = useLightweightWebEffects() && shadowElevation <= 2.dp && !overPhoto
    val baseShadow = if (!skipShadow && shadowElevation > 0.dp) {
        Modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
    } else Modifier
    if (reduceTransparency || (host == null && surfaceColor != Color.Unspecified)) {
        if (useLightweightWebEffects()) {
            // Clip once. Read the changing toolbar tint only while drawing.
            return this.then(baseShadow).clip(shape).drawBehind {
                drawRect(if (host == null && surfaceColor == Color.Unspecified) colors.surface else fill(base()))
            }.border(1.dp, colors.border, shape)
        }
        return this
            .then(baseShadow)
            .clip(shape)
            .background(if (host == null && surfaceColor == Color.Unspecified) colors.surface else fill(base()), shape)
            .border(1.dp, colors.border, shape)
    }
    if (host == null) {
        // Standalone fields (e.g. the comment composer) have no screen backdrop.
        val tintBrush = remember(colors, dark) {
            Brush.verticalGradient(listOf(
                colors.surfaceRaised.copy(alpha = if (dark) .83f else .80f),
                colors.surface.copy(alpha = if (dark) .90f else .86f),
            ))
        }
        val rimBrush = remember(colors, dark) {
            Brush.verticalGradient(listOf(
                colors.textPrimary.copy(alpha = if (dark) .24f else .13f),
                colors.border.copy(alpha = if (dark) .54f else .82f),
            ))
        }
        return this
            .then(baseShadow)
            .clip(shape)
            .background(tintBrush, shape)
            .border(1.dp, rimBrush, shape)
    }
    // A photo caption can supply its own tint strength. Keep fallbacks opaque when the
    // backdrop is unavailable and when accessibility requires reduced transparency.
    val photoTint = if (surfaceColor != Color.Unspecified) surfaceColor.alpha else if (dark) .62f else .60f
    // Give the search field the first part of the existing reveal before rendering the action lenses.
    val stagger = host.shareBackdrop && showSpecularHighlight && !overPhoto && LocalSauceEffects.current == SauceEffects.Full
    fun reveal(): Float {
        val progress = host.liveGlassAlpha(1f)
        return if (stagger) ((progress - ActionRevealStart) / (1f - ActionRevealStart)).coerceIn(0f, 1f) else progress
    }
    val surface = then(baseShadow).clip(shape).drawBehind {
        val liveAlpha = reveal()
        if (liveAlpha < 1f) drawRect(fill(base()), alpha = 1f - liveAlpha)
    }
    if (LocalSauceEffects.current == SauceEffects.Moderate) {
        val style = remember(host, colors, dark, containerTint, surfaceColor, overPhoto) {
            HazeBlurStyle {
                val tint = fill(base())
                backgroundColor(tint)
                blurRadius(if (overPhoto) 7.dp else 5.dp)
                noiseFactor(0f)
                colorEffects(listOf(HazeColorEffect.tint(tint.copy(alpha = if (overPhoto) photoTint else .86f))))
                fallbackColorEffect(HazeColorEffect.tint(tint))
                alpha(host.liveGlassAlpha(1f))
            }
        }
        return surface.hazeBlur(HazeInput.Sources(host.haze, retention = HazeSourceRetention.ClearWhenUnavailable), style)
            .border(1.dp, colors.border, shape)
    }
    val interactive = interactionSource != null
    val style = remember(host, colors, dark, shape, containerTint, surfaceColor, interactive, showSpecularHighlight, overPhoto) {
        GlassStyle.regular.then {
            val background = base()
            val control = fill(background)
            backgroundColor(background)
            tint(control.copy(alpha = when {
                overPhoto -> photoTint
                surfaceColor != Color.Unspecified -> .88f
                dark -> .74f
                else -> .82f
            }))
            fallbackColor(control.copy(alpha = if (dark) .92f else .89f))
            if (shape is RoundedCornerShape) shape(shape)
            // Haze skips its separate rim pass until the action lenses appear, keeping
            // the rim and refraction pipelines out of the same cold RenderThread frame.
            val progress = reveal()
            if (host.shareBackdrop && !showSpecularHighlight && !overPhoto && progress < ActionRevealStart) {
                edgeOutline(Color.Transparent, .5.dp)
                rimHighlight(0f, .8.dp, .45f)
                edgeShadow(Color.Transparent)
            } else {
                edgeOutline(colors.border.copy(alpha = if (overPhoto) .38f else .62f), .5.dp)
                rimHighlight(if (overPhoto) .54f else if (dark) .22f else .42f, .8.dp, .45f)
                // Regular inherits system appearance, which can differ from the selected app theme.
                edgeShadow(colors.material.scrim.copy(alpha = if (dark) .26f else .14f))
            }
            // The fallback renderer draws this as a stationary white spot over the field text.
            specularIntensity(if (!showSpecularHighlight) 0f else if (dark) .25f else .38f)
            ambientResponse(if (dark) .06f else .10f)
            contrast(0f)
            whitePoint(if (dark) 0f else .08f)
            chromaMultiplier(1f)
            optics {
                copy(
                    blurRadius = OpticalSizeValue.Fixed(if (overPhoto) 10.dp else 8.dp),
                    depth = OpticalSizeValue.Fixed(.94f),
                    refractionProfile = RefractionProfile.Edge(8.dp),
                    refractionStrength = .62f,
                    refractionDisplacement = 5.dp,
                )
            }
            if (interactive && !showSpecularHighlight) {
                // Refraction only. Interaction lighting leaves a spot on a flat search field.
                pressed { refractionMultiplier(1.22f) }
            } else if (interactive) {
                interactionLightRadiusFraction(.52f)
                hovered { lightingIntensity(.19f) }
                focused { lightingIntensity(.16f) }
                pressed {
                    animate(SauceMotion.press(), SauceMotion.feedback()) {
                        lightingIntensity(if (dark) .44f else .55f)
                        refractionMultiplier(1.22f)
                        whitePointDelta(if (dark) .025f else .04f)
                        scale(.972f)
                    }
                }
            }
            alpha(progress)
        }
    }
    return surface.hazeGlass(
        input = HazeInput.Sources(host.haze, retention = HazeSourceRetention.ClearWhenUnavailable),
        style = style,
        interactionSource = interactionSource,
    )
}

/** Circular liquid glass action button with a 48 dp touch target and unclipped corner badge slot. */
@Composable
fun SauceGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    enabled: Boolean = true,
    visualSize: Dp = 42.dp,
    badge: (@Composable BoxScope.() -> Unit)? = null,
    shadowElevation: Dp = 8.dp,
    icon: @Composable () -> Unit,
) {
    val colors = SauceTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val shape = SauceShapes.button
    Box(
        modifier = modifier
            .size(SauceSizes.touchTarget)
            .then(
                if (contentDescription != null) Modifier.semantics(mergeDescendants = true) {
                    this.contentDescription = contentDescription
                } else Modifier
            )
            .clickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(visualSize), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .sauceLiquidGlassSurface(
                        shape = shape,
                        shadowElevation = shadowElevation,
                        interactionSource = interactions.takeIf { enabled },
                    )
                    .sauceFocusOutline(interactions, shape, colors.action, enabled)
                    .indication(interactions, ripple(bounded = true, color = colors.action)),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides if (enabled) colors.textPrimary else colors.disabledContent,
                ) {
                    icon()
                }
            }
            if (badge != null) {
                badge()
            }
        }
    }
}
