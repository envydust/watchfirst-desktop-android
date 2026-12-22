package com.nuvio.app.core.ui.watchfirst

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.performance.LocalLightMode
import com.nuvio.app.core.ui.nuvio
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.tan

/** Slanted button. [primary] uses the theme's button; otherwise the quieter one beside it. */
@Composable
internal fun WfButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    enabled: Boolean = true,
    height: Dp = 50.dp,
) {
    val look = MaterialTheme.wfLook
    val interaction = remember { MutableInteractionSource() }
    val content = if (primary) look.onButton else MaterialTheme.nuvio.colors.textPrimary
    Box(
        modifier = modifier
            .height(height)
            .wfPress(interaction)
            .wfButtonSurface(look, primary, enabled)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(rememberVectorPainter(icon), null, Modifier.size(20.dp), tint = content)
            Text(text, color = content, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Fill, border and slanted cut of the WATCHFIRST button, for buttons that already exist in the app. */
internal fun Modifier.wfButtonSurface(look: WfLook, primary: Boolean, enabled: Boolean = true): Modifier {
    val fill = if (primary) look.buttonBrush else Brush.verticalGradient(listOf(look.secondaryButton, look.secondaryButton))
    val line = if (primary) look.buttonBorder else look.secondaryBorder
    return this
        .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
        .clip(ButtonShape)
        .background(fill)
        .then(if (line == Color.Transparent) Modifier else Modifier.border(1.dp, line, ButtonShape))
}

/** Gives way under the finger. */
@Composable
internal fun Modifier.wfPress(interaction: MutableInteractionSource, pressedScale: Float = 0.95f): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, wfSpring(0.3f, 0.7f), label = "wf_press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

private val ButtonShape = WfSlantShape()

/** Slanted brand stroke in front of section titles. */
@Composable
internal fun WfSectionMark(modifier: Modifier = Modifier, height: Dp = 22.dp) {
    val look = MaterialTheme.wfLook
    Box(modifier.padding(end = 3.dp).width(7.dp + height * WF_SLANT).height(height).clip(MarkShape).background(look.lineBrush))
}

private val MarkShape = WfSlantShape(2.5.dp)

/** Slanted progress over artwork: the stroke of the brand filling up. */
@Composable
internal fun WfProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    track: Color = Color.White.copy(alpha = 0.3f),
    colors: List<Color>? = null,
) {
    val line = colors ?: MaterialTheme.wfLook.line
    Spacer(
        modifier.height(height).drawBehind {
            val lean = size.height * WF_SLANT
            val radius = CornerRadius(size.height / 2f)
            withTransform({ transform(wfSkew(WF_SLANT, size.height / 2f)) }) {
                val room = Size(size.width - lean, size.height)
                drawRoundRect(track, Offset(lean / 2f, 0f), room, radius)
                val filled = room.width * fraction.coerceIn(0f, 1f)
                if (filled > 0f) {
                    clipRect(lean / 2f, 0f, lean / 2f + filled, size.height) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(line, lean / 2f, lean / 2f + filled),
                            topLeft = Offset(lean / 2f, 0f),
                            size = Size(maxOf(filled, size.height), size.height),
                            cornerRadius = radius,
                        )
                    }
                }
            }
        },
    )
}

/** How much a row leans while it is thrown sideways. */
@Stable
internal class WfRowLean(private val dpPx: Float) : NestedScrollConnection {
    private var moved = 0f
    val lean = Animatable(0f)

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        moved += consumed.x
        return Offset.Zero
    }

    /** Follows the speed frame by frame while the row moves, then springs upright. */
    suspend fun follow(state: LazyListState) {
        moved = 0f
        var last = withFrameNanos { it }
        var value = 0f
        var speed = 0f
        val omega = 2f * PI.toFloat() / RESPONSE
        while (state.isScrollInProgress || abs(value) > 0.02f || abs(speed) > 0.2f) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1e9f).coerceIn(0.001f, 0.05f)
            last = now
            val target = (moved / dpPx / (dt * 1000f) * DEGREES_PER_SPEED).coerceIn(-MAX_DEGREES, MAX_DEGREES)
            moved = 0f
            repeat(4) {
                val h = dt / 4f
                speed += (omega * omega * (target - value) - 2f * DAMPING * omega * speed) * h
                value += speed * h
            }
            lean.snapTo(value)
        }
        lean.snapTo(0f)
    }

    private companion object {
        const val RESPONSE = 0.34f
        const val DAMPING = 0.7f
        const val DEGREES_PER_SPEED = 4.2f
        const val MAX_DEGREES = 9f
    }
}

/** Null in light mode, where rows stay upright. */
@Composable
internal fun rememberWfRowLean(state: LazyListState): WfRowLean? {
    if (LocalLightMode.current) return null
    val dpPx = LocalDensity.current.density
    val lean = remember(dpPx) { WfRowLean(dpPx) }
    LaunchedEffect(state, lean) {
        snapshotFlow { state.isScrollInProgress }.distinctUntilChanged().collect { moving ->
            if (moving) lean.follow(state)
        }
    }
    return lean
}

/** Leans one item of the row; items of the same height lean as if the row were one piece. */
internal fun Modifier.wfLean(lean: WfRowLean?): Modifier = if (lean == null) this else drawWithContent {
    val degrees = lean.lean.value
    if (degrees == 0f) {
        drawContent()
    } else {
        val slant = -tan(degrees * PI.toFloat() / 180f)
        withTransform({ transform(wfSkew(slant, size.height / 2f)) }) { this@drawWithContent.drawContent() }
    }
}
