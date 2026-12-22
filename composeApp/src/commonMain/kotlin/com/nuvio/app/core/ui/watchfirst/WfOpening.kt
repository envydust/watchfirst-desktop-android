package com.nuvio.app.core.ui.watchfirst

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.performance.LocalLightMode
import com.nuvio.app.core.ui.AppTheme
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.settings.ThemeSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import org.jetbrains.compose.resources.rememberResourceEnvironment

/** The opening belongs to the app starting from zero: once per process. */
internal object WfLaunch {
    var played by mutableStateOf(false)

    /** The two halves are parting: the hand of posters can open. */
    var revealed by mutableStateOf(false)
}

/** WF is drawn, waits for the app if needed, then the screen parts along its stroke. */
@Composable
internal fun WfOpening(ready: Boolean, modifier: Modifier = Modifier) {
    if (WfLaunch.played) return
    val look = MaterialTheme.wfLook
    val background = MaterialTheme.nuvio.colors.background
    val calm = LocalLightMode.current
    val isReady by rememberUpdatedState(ready)
    val mark = remember { WfMarkPath() }
    val brush = remember(look) { wfMarkBrush(look.line) }
    val glint = remember(look) { SolidColor(if (look.light) Color.White else Color.White.copy(alpha = 0.75f)) }
    var drawn by remember { mutableFloatStateOf(0f) }
    var waiting by remember { mutableFloatStateOf(-1f) }
    var parting by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        var opened = -1L
        while (true) {
            val now = withFrameNanos { it }
            val elapsed = (now - start) / 1e6f
            drawn = elapsed
            if (opened < 0) {
                // Never holds the app hostage: after a while the home screen shows its own loading.
                if (elapsed >= DRAWN_MS && (isReady || elapsed > MAX_WAIT_MS)) {
                    opened = now
                    waiting = -1f
                } else if (elapsed > DRAWN_MS + 250f) {
                    waiting = ((elapsed - DRAWN_MS - 250f) % RUN_MS) / RUN_MS
                }
            } else {
                parting = (now - opened) / 1e6f
                if (parting >= SPLIT_DELAY_MS) WfLaunch.revealed = true
                if (parting >= SPLIT_DELAY_MS + (if (calm) CALM_FADE_MS else SPLIT_MS)) break
            }
        }
        WfLaunch.played = true
    }
    Canvas(
        modifier
            .fillMaxSize()
            .clearAndSetSemantics { }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            },
    ) {
        val split = eased((parting - SPLIT_DELAY_MS) / SPLIT_MS, SplitEasing)
        if (calm) {
            drawRect(background, alpha = 1f - ((parting - SPLIT_DELAY_MS) / CALM_FADE_MS).coerceIn(0f, 1f))
        } else {
            val lean = size.height / 2f * WF_SLANT
            val top = size.width / 2f + lean
            val bottom = size.width / 2f - lean
            val away = (size.width / 2f + lean + 40.dp.toPx()) * split
            val left = Path().apply { moveTo(0f, 0f); lineTo(top, 0f); lineTo(bottom, size.height); lineTo(0f, size.height); close() }
            val right = Path().apply {
                moveTo(top - 1f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); lineTo(bottom - 1f, size.height); close()
            }
            val lineAlpha = ((parting + LINE_LEAD_MS) / 105f).coerceIn(0f, 1f).takeIf { parting > 0f } ?: 0f
            val lineBrush = Brush.verticalGradient(look.line)
            withTransform({ translate(-away, 0f) }) {
                drawPath(left, background)
                drawLine(lineBrush, Offset(top, 0f), Offset(bottom, size.height), 7.dp.toPx(), alpha = lineAlpha)
            }
            withTransform({ translate(away, 0f) }) {
                drawPath(right, background)
                drawLine(lineBrush, Offset(top, 0f), Offset(bottom, size.height), 7.dp.toPx(), alpha = lineAlpha)
            }
        }
        val gone = eased(parting / MARK_LEAVE_MS, MarkLeaveEasing)
        if (gone < 1f) {
            val markWidth = if (size.width > size.height) 250.dp.toPx() else 168.dp.toPx()
            val scale = markWidth / WF_MARK_WIDTH * (1f + 0.9f * gone)
            withTransform({
                translate((size.width - WF_MARK_WIDTH * scale) / 2f, (size.height - WF_MARK_HEIGHT * scale) / 2f)
                scale(scale, scale, Offset.Zero)
            }) {
                with(mark) {
                    val main = eased(drawn / 640f, StrokeEasing)
                    val bar = eased((drawn - 520f) / 240f, LinearOutSlowInEasing)
                    part(brush, 0f, main, 0f, bar, alpha = 1f - gone)
                    if (waiting >= 0f) {
                        val at = -0.3f + waiting * 1.35f
                        part(glint, at, at + 0.26f, at, at + 0.26f)
                    }
                }
            }
        }
    }
}

internal fun eased(fraction: Float, easing: Easing): Float = easing.transform(fraction.coerceIn(0f, 1f))

private const val DRAWN_MS = 800f
private const val RUN_MS = 1500f
private const val MAX_WAIT_MS = 12_000f
private const val LINE_LEAD_MS = 0f
private const val SPLIT_DELAY_MS = 60f
private const val SPLIT_MS = 720f
private const val CALM_FADE_MS = 260f
private const val MARK_LEAVE_MS = 380f
private val StrokeEasing = CubicBezierEasing(.6f, .05f, .2f, 1f)
private val SplitEasing = CubicBezierEasing(.7f, 0f, .15f, 1f)
private val MarkLeaveEasing = CubicBezierEasing(.5f, 0f, .6f, 1f)

/** Asks for another theme; the blade of light carries the change across the screen. */
internal object WfThemeChange {
    internal val requests = Channel<AppTheme>(Channel.CONFLATED)

    fun request(theme: AppTheme) {
        requests.trySend(theme)
    }
}

/** Holds the last picture of the old theme on screen while the blade uncovers the new one behind it. */
@Composable
internal fun WfThemeBlade(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val layer = rememberGraphicsLayer()
    val environment = rememberResourceEnvironment()
    val window = LocalWindowInfo.current
    val calm by rememberUpdatedState(LocalLightMode.current)
    var recording by remember { mutableStateOf(false) }
    var before by remember { mutableStateOf<ImageBitmap?>(null) }
    var progress by remember { mutableFloatStateOf(1f) }
    val line = MaterialTheme.wfLook.line
    LaunchedEffect(Unit) {
        for (theme in WfThemeChange.requests) {
            if (theme == ThemeSettingsRepository.selectedTheme.value) continue
            val wide = window.containerSize.let { it.width > it.height }
            wfPreload(theme, wide, environment)
            if (calm) {
                ThemeSettingsRepository.setTheme(theme)
                continue
            }
            recording = true
            repeat(2) { withFrameNanos { } }
            // Without the picture (very low memory) the theme simply changes.
            val picture = try {
                layer.toImageBitmap()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null
            }
            recording = false
            progress = 0f
            before = picture
            ThemeSettingsRepository.setTheme(theme)
            if (picture == null) {
                progress = 1f
                continue
            }
            repeat(3) { withFrameNanos { } }
            val start = withFrameNanos { it }
            while (progress < 1f) {
                progress = ((withFrameNanos { it } - start) / 1e6f / BLADE_MS).coerceAtMost(1f)
            }
            before = null
        }
    }
    Box(
        modifier.fillMaxSize().drawWithContent {
            if (recording) {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            } else {
                drawContent()
            }
            val old = before ?: return@drawWithContent
            val lean = size.height * WF_SLANT
            val from = -lean - 20f
            val to = size.width + 170.dp.toPx()
            val x = from + (to - from) * eased(progress, BladeEasing)
            val remaining = Path().apply {
                moveTo(x + lean, 0f); lineTo(size.width + lean, 0f); lineTo(size.width + lean, size.height); lineTo(x, size.height); close()
            }
            if (x < size.width) clipPath(remaining) { drawImage(old) }
            drawBlade(x, lean, line)
        },
    ) { content() }
}

private fun DrawScope.drawBlade(x: Float, lean: Float, line: List<Color>) {
    val width = 150.dp.toPx()
    withTransform({
        transform(wfSkew(WF_SLANT, size.height))
    }) {
        drawRect(
            brush = Brush.horizontalGradient(
                0f to line.last().copy(alpha = 0f),
                0.70f to line.last(),
                0.93f to line.first(),
                1f to Color.White,
                startX = x - width,
                endX = x,
            ),
            topLeft = Offset(x - width, 0f),
            size = Size(width, size.height),
            alpha = 0.95f,
        )
    }
}

private const val BLADE_MS = 780f
private val BladeEasing = CubicBezierEasing(.55f, .05f, .2f, 1f)
