package com.nuvio.app.core.ui.watchfirst

import nuvio.composeapp.generated.resources.wf_capa_aero
import nuvio.composeapp.generated.resources.wf_capa_verde
import nuvio.composeapp.generated.resources.wf_capa_cinema
import nuvio.composeapp.generated.resources.wf_capa_neon
import nuvio.composeapp.generated.resources.wf_capa_padrao
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.nuvio.app.core.performance.LocalLightMode
import com.nuvio.app.core.ui.AppTheme
import com.nuvio.app.core.ui.LocalScreenActive
import com.nuvio.app.core.ui.ThemeColors
import com.nuvio.app.core.ui.nuvio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.getDrawableResourceBytes
import org.jetbrains.compose.resources.rememberResourceEnvironment
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max

/** True under a screen that already painted the scene, so inner screens stay see-through. */
internal val LocalWfInsideBackdrop = staticCompositionLocalOf { false }

/** What the living scene shows right now, so a bar over it can paint exactly the same light. */
private class WfLivingLight(val second: ImageBitmap?, val drifts: Boolean, val glow: () -> Float) {
    var origin by mutableStateOf(Offset.Zero)
    var size by mutableStateOf(Size.Zero)
}

private val LocalWfLivingLight = compositionLocalOf<WfLivingLight?> { null }

/** Keeps only the scene in use: each one is a full-screen picture. */
private object WfSceneCache {
    private val lock = Mutex()
    private val bitmaps = LinkedHashMap<DrawableResource, ImageBitmap>()

    operator fun get(resource: DrawableResource): ImageBitmap? = bitmaps[resource]

    suspend fun load(resource: DrawableResource, environment: ResourceEnvironment): ImageBitmap = lock.withLock {
        bitmaps[resource]?.let { return@withLock it }
        val bitmap = withContext(Dispatchers.Default) {
            getDrawableResourceBytes(environment, resource).decodeToImageBitmap()
        }
        while (bitmaps.size >= 3) bitmaps.remove(bitmaps.keys.first())
        bitmaps[resource] = bitmap
        bitmap
    }
}

private fun WfScene.resource(wide: Boolean): DrawableResource = when (this) {
    WfScene.PADRAO -> if (wide) Res.drawable.wf_cena_padrao_pc else Res.drawable.wf_cena_padrao_cel
    WfScene.NEON -> if (wide) Res.drawable.wf_cena_neon_pc else Res.drawable.wf_cena_neon_cel
    WfScene.CINEMA -> if (wide) Res.drawable.wf_cena_cinema_pc else Res.drawable.wf_cena_cinema_cel
    WfScene.VERDE -> if (wide) Res.drawable.wf_cena_verde_pc else Res.drawable.wf_cena_verde_cel
    WfScene.AERO -> if (wide) Res.drawable.wf_cena_aero_pc else Res.drawable.wf_cena_aero_cel
}

/** The same place with the light somewhere else. */
private fun WfScene.secondLight(wide: Boolean): DrawableResource? = when (this) {
    WfScene.PADRAO -> if (wide) Res.drawable.wf_cena_padrao_pc_b else Res.drawable.wf_cena_padrao_cel_b
    WfScene.NEON -> if (wide) Res.drawable.wf_cena_neon_pc_b else Res.drawable.wf_cena_neon_cel_b
    WfScene.CINEMA -> if (wide) Res.drawable.wf_cena_cinema_pc_b else Res.drawable.wf_cena_cinema_cel_b
    WfScene.VERDE -> if (wide) Res.drawable.wf_cena_verde_pc_b else Res.drawable.wf_cena_verde_cel_b
    WfScene.AERO -> null
}

/** Decodes the scene of another theme before it is shown. */
internal suspend fun wfPreload(theme: AppTheme, wide: Boolean, environment: ResourceEnvironment) {
    val scene = wfLook(theme, ThemeColors.getColorPalette(theme)).scene ?: return
    runCatching { WfSceneCache.load(scene.resource(wide), environment) }
}

/** Small picture of a scene for the theme cards. */
internal fun WfScene.coverResource(): DrawableResource = when (this) {
    WfScene.PADRAO -> Res.drawable.wf_capa_padrao
    WfScene.NEON -> Res.drawable.wf_capa_neon
    WfScene.CINEMA -> Res.drawable.wf_capa_cinema
    WfScene.VERDE -> Res.drawable.wf_capa_verde
    WfScene.AERO -> Res.drawable.wf_capa_aero
}

@Composable
private fun rememberScenePicture(resource: DrawableResource?): ImageBitmap? {
    if (resource == null) return null
    val environment = rememberResourceEnvironment()
    val picture by produceState(WfSceneCache[resource], resource, environment) {
        value = WfSceneCache[resource] ?: runCatching { WfSceneCache.load(resource, environment) }.getOrNull()
    }
    return picture
}

/** Plain colour behind everything; black when "Preto AMOLED" is on. */
@Composable
internal fun wfSceneOrNull(): WfScene? {
    val colors = MaterialTheme.nuvio.colors
    val look = MaterialTheme.wfLook
    return look.scene.takeUnless { !look.light && colors.background == Color.Black }
}

private fun DrawScope.drawScene(picture: ImageBitmap, area: Size, shift: Offset, alpha: Float = 1f) {
    if (area.width <= 0f || area.height <= 0f) return
    val scale = max(area.width / picture.width, area.height / picture.height)
    val width = (picture.width * scale)
    val height = (picture.height * scale)
    drawImage(
        image = picture,
        dstOffset = IntOffset(
            (((area.width - width) / 2f) - shift.x).toInt(),
            (((area.height - height) / 2f) - shift.y).toInt(),
        ),
        dstSize = IntSize(width.toInt() + 1, height.toInt() + 1),
        alpha = alpha,
        filterQuality = FilterQuality.Low,
    )
}

/** Calms the lower part, where rows and captions sit: darker, or lighter in the light theme. */
private fun veil(look: WfLook, background: Color, height: Float = Float.POSITIVE_INFINITY): Brush? = if (look.light) {
    Brush.verticalGradient(0f to Color.White.copy(alpha = 0.20f), 0.30f to Color.White.copy(alpha = 0.10f), 0.75f to Color.White.copy(alpha = 0.34f), 1f to Color.White.copy(alpha = 0.38f), endY = height)
} else {
    Brush.verticalGradient(
        0f to background.copy(alpha = 0.20f),
        0.30f to background.copy(alpha = 0.06f),
        0.82f to background.copy(alpha = 0.60f),
        1f to background.copy(alpha = 0.66f),
        endY = height,
    )
}

/**
 * Background of a full screen: the theme's scene, still. Screens inside the tabs already have the living
 * scene behind them and paint nothing.
 */
@Composable
internal fun Modifier.wfScreenBackground(): Modifier {
    val background = MaterialTheme.nuvio.colors.background
    if (LocalWfInsideBackdrop.current) return this
    val scene = wfSceneOrNull() ?: return this.background(background)
    return wfScene(scene, background, alignedToWindow = false)
}

/** Background of a bar that stays over scrolling content: shows the same piece of the scene that is behind it. */
@Composable
internal fun Modifier.wfBarBackground(): Modifier {
    val background = MaterialTheme.nuvio.colors.background
    val scene = wfSceneOrNull() ?: return this.background(background)
    return wfScene(scene, background, alignedToWindow = true)
}

@Composable
private fun Modifier.wfScene(scene: WfScene, background: Color, alignedToWindow: Boolean): Modifier {
    val look = MaterialTheme.wfLook
    val window = LocalWindowInfo.current.containerSize
    val picture = rememberScenePicture(scene.resource(wide = window.width > window.height))
    var origin by remember { mutableStateOf(Offset.Zero) }
    val living = LocalWfLivingLight.current.takeIf { alignedToWindow }
    return this
        .then(if (alignedToWindow) Modifier.onPlaced { origin = it.positionInRoot() } else Modifier)
        .clipToBounds()
        .drawBehind {
            drawRect(background)
            if (picture != null) {
                val area = when {
                    living != null && living.size != Size.Zero -> living.size
                    alignedToWindow -> Size(window.width.toFloat(), window.height.toFloat())
                    else -> size
                }
                val shift = if (alignedToWindow) origin - (living?.origin ?: Offset.Zero) else Offset.Zero
                val glow = living?.glow?.invoke() ?: 0f
                if (living?.drifts == true) {
                    val zoom = driftZoom(glow)
                    val centre = Offset(area.width / 2f - shift.x, area.height / 2f - shift.y)
                    scale(zoom, zoom, pivot = centre) { drawScene(picture, area, shift) }
                } else {
                    drawScene(picture, area, shift)
                    living?.second?.let { drawScene(it, area, shift, alpha = glow) }
                }
                // A gradient without an end fills the bar instead of the screen.
                veil(look, background, area.height)?.let {
                    drawContext.canvas.save()
                    drawContext.canvas.translate(-shift.x, -shift.y)
                    drawRect(it, size = area)
                    drawContext.canvas.restore()
                }
            }
        }
}

/**
 * The living background behind the tabs. The light moves slowly between two renders of the same place; only the
 * opacity of one layer changes, a few times per second. Light mode and hidden screens keep it still.
 */
@Composable
internal fun WfLivingBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val background = MaterialTheme.nuvio.colors.background
    val look = MaterialTheme.wfLook
    val scene = wfSceneOrNull()
    var light by remember { mutableStateOf<WfLivingLight?>(null) }
    // One single place for the content: a theme without scene must not rebuild the open screens.
    Box(modifier.fillMaxSize().clipToBounds().background(background)) {
        if (scene != null) WfLivingScene(scene, look, background) { light = it }
        CompositionLocalProvider(
            LocalWfInsideBackdrop provides true,
            LocalWfLivingLight provides light.takeIf { scene != null },
            content = content,
        )
    }
}

@Composable
private fun WfLivingScene(scene: WfScene, look: WfLook, background: Color, onLight: (WfLivingLight) -> Unit) {
    val moves = !LocalLightMode.current && LocalScreenActive.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val picture = rememberScenePicture(scene.resource(wide))
        val second = rememberScenePicture(if (LocalLightMode.current) null else scene.secondLight(wide))
        val arrival = remember(scene) { Animatable(if (picture != null) 1f else 0f) }
        LaunchedEffect(scene, picture != null) {
            if (picture != null) arrival.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
        val phase = remember(scene) { mutableFloatStateOf(0f) }
        LaunchedEffect(scene, moves) {
            if (!moves) return@LaunchedEffect
            while (true) {
                delay(LIGHT_STEP_MS)
                phase.floatValue = (phase.floatValue + LIGHT_STEP_MS / scene.lightPeriodMs) % 1f
            }
        }
        val glow = { (1f - cos(phase.floatValue * 2f * PI.toFloat())) / 2f }
        val light = remember(scene, second) { WfLivingLight(second, drifts = scene == WfScene.AERO, glow = glow) }
        SideEffect { onLight(light) }
        key(light) {
            Box(
                Modifier.fillMaxSize().onPlaced {
                    light.origin = it.positionInRoot()
                    light.size = Size(it.size.width.toFloat(), it.size.height.toFloat())
                },
            )
        }
        if (picture != null) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = arrival.value
                    if (scene == WfScene.AERO) {
                        // The sky drifts instead of changing its light.
                        val zoom = driftZoom(glow())
                        scaleX = zoom
                        scaleY = zoom
                    }
                }.drawBehind { drawScene(picture, size, Offset.Zero) },
            )
            if (second != null) {
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer { alpha = arrival.value * glow() }
                        .drawBehind { drawScene(second, size, Offset.Zero) },
                )
            }
        }
        veil(look, background)?.let { Box(Modifier.fillMaxSize().background(it)) }
    }
}

private fun driftZoom(glow: Float) = 1f + 0.06f * glow

private const val LIGHT_STEP_MS = 66L

private val WfScene.lightPeriodMs: Float
    get() = when (this) {
        WfScene.NEON -> 10_000f
        WfScene.CINEMA -> 18_000f
        WfScene.AERO -> 60_000f
        else -> 14_000f
    }
