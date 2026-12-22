package com.nuvio.app.core.ui.watchfirst

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.nuvio.app.core.performance.LocalLightMode
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.posterCardClickable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

/** Endless hand of posters: the position grows without limit and each card takes the item it falls on. */
@Stable
internal class WfDeckState(start: Int = 0) {
    var position by mutableFloatStateOf(start.toFloat())
        internal set

    /** 0 while the cards are still gathered below, 1 when the hand is open. */
    internal var hand by mutableFloatStateOf(1f)
    val current by derivedStateOf { position.roundToInt() }
    var direction by mutableIntStateOf(1)
        private set
    var dragging by mutableStateOf(false)
        internal set
    internal lateinit var scope: CoroutineScope
    internal var move: Job? = null

    fun goTo(index: Int, velocity: Float = 0f) {
        move?.cancel()
        if (index.toFloat() != position) direction = if (index < position) -1 else 1
        move = scope.launch {
            animate(position, index.toFloat(), velocity, wfSpring(0.48f, 0.82f, 0.0006f)) { value, _ -> position = value }
        }
    }

    internal fun dragBy(cards: Float) {
        if (cards != 0f) direction = if (cards < 0f) -1 else 1
        position += cards
    }

    suspend fun deal() {
        hand = 0f
        animate(0f, 1f, 0f, wfSpring(0.7f, 0.74f, 0.001f)) { value, _ -> hand = value }
    }
}

@Composable
internal fun rememberWfDeckState(): WfDeckState {
    val scope = rememberCoroutineScope()
    return rememberSaveable(saver = Saver({ it.current }, { WfDeckState(it) })) { WfDeckState() }.also { it.scope = scope }
}

@Stable
internal class WfDeckCard(val image: String?, val title: String)

/** @param cardWidth 236 dp on phones; every other measure follows it. */
@Composable
internal fun WfDeck(
    count: Int,
    state: WfDeckState,
    card: (Int) -> WfDeckCard,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 236.dp,
    onLongPress: ((Int) -> Unit)? = null,
) {
    if (count <= 0) return
    val density = LocalDensity.current
    val unit = with(density) { cardWidth.toPx() } / 236f
    val calm = LocalLightMode.current
    val look = MaterialTheme.wfLook
    val radius = cardWidth * (20f / 236f)
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val cardHeight = cardWidth * 1.5f
    val center = state.current
    val shine = remember { mutableFloatStateOf(1f) }
    val lastShown = remember { intArrayOf(center) }
    LaunchedEffect(center) {
        if (lastShown[0] == center || calm) return@LaunchedEffect
        lastShown[0] = center
        shine.floatValue = 0f
        animate(0f, 1f, 0f, tween(760, delayMillis = 130, easing = ShineEasing)) { value, _ -> shine.floatValue = value }
    }
    var dragStart by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight + cardWidth * (20f / 236f))
            .draggable(
                state = rememberDraggableState { delta -> state.dragBy(-delta / (DRAG_PER_CARD * unit)) },
                orientation = Orientation.Horizontal,
                enabled = count > 1,
                onDragStarted = {
                    state.move?.cancel()
                    state.dragging = true
                    dragStart = state.position
                },
                onDragStopped = { velocity ->
                    state.dragging = false
                    val cards = -velocity / (DRAG_PER_CARD * unit)
                    val target = (state.position + cards * 0.22f).coerceIn(dragStart - 3f, dragStart + 3f)
                    state.goTo(target.roundToInt(), cards)
                },
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        val reach = if (count == 1) 0 else 3
        for (index in center - reach..center + reach) {
            key(index) {
                val item = card(index.mod(count))
                Box(
                    modifier = Modifier
                        .zIndex(50f - abs(index - center))
                        .padding(top = 4.dp)
                        .size(cardWidth, cardHeight)
                        .graphicsLayer {
                            val d = index - state.position
                            val a = abs(d)
                            val hand = state.hand
                            translationX = sign(d) * (1f - exp(-a * 0.82f)) * 252f * unit * hand
                            translationY = (a.pow(1.4f) * 13f + (1f - hand) * 90f) * unit
                            rotationZ = d.coerceIn(-2.4f, 2.4f) * 7.5f * hand
                            val scale = 1f - 0.15f * min(a, 2.6f) - 0.1f * (1f - hand)
                            scaleX = scale
                            scaleY = scale
                            alpha = if (a > 2.7f) 0f else 1f
                        }
                        .then(if (calm) Modifier else Modifier.shadow(if (look.light) 10.dp else 18.dp, shape, clip = false))
                        .clip(shape)
                        .background(MaterialTheme.nuvio.colors.surfaceCard)
                        .drawWithContent {
                            drawContent()
                            val a = abs(index - state.position)
                            if (a > 0.001f) drawRect(Color.Black, alpha = min(0.62f, a * 0.4f))
                            val at = shine.floatValue
                            if (index == center && at < 1f) {
                                val band = size.width * 0.46f
                                val x = -size.width * 0.7f + at * size.width * 2.2f
                                withTransform({ transform(wfSkew(WF_SLANT, size.height / 2f)) }) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(ShineColors, x, x + band),
                                        topLeft = Offset(x, 0f),
                                        size = Size(band, size.height),
                                    )
                                }
                            }
                        }
                        .border(look.posterBorderWidth * 1.4f, look.posterBorder, shape)
                        .posterCardClickable(
                            onClick = { if (index == state.current) onOpen(index.mod(count)) else state.goTo(index) },
                            onLongClick = onLongPress?.let { { it(index.mod(count)) } },
                            zoomImageUrl = item.image,
                            zoomCornerRadius = radius,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.title,
                        modifier = Modifier.padding(18.dp),
                        color = MaterialTheme.nuvio.colors.textMuted,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                    )
                    if (item.image != null) {
                        AsyncImage(item.image, item.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
        }
    }
}

private const val DRAG_PER_CARD = 190f
private val ShineEasing = CubicBezierEasing(.3f, .6f, .3f, 1f)
private val ShineColors = listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0f))
