package com.nuvio.app.features.home.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.nuvio.app.core.performance.LocalLightMode
import com.nuvio.app.core.ui.NuvioToastController
import com.nuvio.app.core.ui.ScreenActivityEffect
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.watchfirst.WfButton
import com.nuvio.app.core.ui.watchfirst.WfDeck
import com.nuvio.app.core.ui.watchfirst.WfDeckCard
import com.nuvio.app.core.ui.watchfirst.WfDeckState
import com.nuvio.app.core.ui.watchfirst.WfLaunch
import com.nuvio.app.core.ui.watchfirst.WfRollTitle
import com.nuvio.app.core.ui.watchfirst.rememberWfDeckState
import com.nuvio.app.core.ui.watchfirst.wfLook
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.library.LibraryRepository
import com.nuvio.app.features.library.PendingTrackingMembershipRemoval
import com.nuvio.app.features.library.TrackingMembershipRemovalConfirmationHost
import com.nuvio.app.features.library.executeTrackingMembershipOperation
import com.nuvio.app.features.library.showTrackingMembershipRewriteFeedback
import com.nuvio.app.features.library.toLibraryItem
import com.nuvio.app.features.settings.AppBrandWordmark
import com.nuvio.app.features.tracking.TrackingMembershipApplyResult
import com.nuvio.app.features.tracking.TrackingProviderId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Top of the home screen: the hand of posters, the rolling title and the two slanted buttons. */
@Composable
internal fun WfHomeHero(
    items: List<MetaPreview>,
    onOpen: (MetaPreview) -> Unit,
    onPlay: (MetaPreview) -> Unit,
    modifier: Modifier = Modifier,
    viewportHeight: Dp? = null,
    onLongPress: ((MetaPreview) -> Unit)? = null,
    /** Room already taken by a bar over the screen (tablets and PC); phones draw their own brand line. */
    wideTopInset: Dp = 84.dp,
) {
    if (items.isEmpty()) return
    val deck = rememberWfDeckState()
    val calm = LocalLightMode.current
    LaunchedEffect(Unit) {
        if (WfHeroDeal.done) return@LaunchedEffect
        WfHeroDeal.done = true
        if (calm) return@LaunchedEffect
        deck.hand = 0f
        snapshotFlow { WfLaunch.revealed }.first { it }
        deck.deal()
    }
    // Light mode never moves by itself.
    ScreenActivityEffect(deck.current, deck.dragging, items.size, calm) { active ->
        if (!active || calm || deck.dragging || items.size <= 1) return@ScreenActivityEffect
        delay(AUTO_ADVANCE_MS)
        deck.goTo(deck.current + 1)
    }
    val current = items[deck.current.mod(items.size)]
    val card: (Int) -> WfDeckCard = { index -> items[index].let { WfDeckCard(it.poster ?: it.banner, it.name) } }
    val open: (Int) -> Unit = { onOpen(items[it]) }
    val longPress: ((Int) -> Unit)? = onLongPress?.let { action -> { action(items[it]) } }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        FilmLight(current, Modifier.matchParentSize())
        if (maxWidth < 600.dp) {
            // Short phones get a smaller hand, so the buttons still fit on the first screen.
            val cardWidth = min(maxWidth * (236f / 402f), (viewportHeight ?: 860.dp) * 0.275f).coerceIn(150.dp, 260.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BrandLine(Modifier.height(42.dp))
                WfDeck(items.size, deck, card, open, Modifier.padding(top = 14.dp), cardWidth, longPress)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val length = current.name.length
                    WfRollTitle(
                        text = current.name,
                        direction = deck.direction,
                        fontSize = if (length > 20) 32.sp else if (length > 13) 38.sp else 46.sp,
                        color = MaterialTheme.nuvio.colors.textPrimary,
                    )
                    MetaLine(current, TextAlign.Center)
                    HeroActions(current, onPlay, Modifier.fillMaxWidth())
                }
            }
        } else {
            WideHero(maxWidth, wideTopInset, current, deck, items.size, card, open, longPress, onPlay)
        }
    }
}

@Composable
private fun WideHero(
    width: Dp,
    topInset: Dp,
    current: MetaPreview,
    deck: WfDeckState,
    count: Int,
    card: (Int) -> WfDeckCard,
    open: (Int) -> Unit,
    longPress: ((Int) -> Unit)?,
    onPlay: (MetaPreview) -> Unit,
) {
    val scale = (width / 1440.dp).coerceIn(0.55f, 1.15f)
    val glass = MaterialTheme.wfLook.light
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 70.dp * scale, top = topInset, bottom = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(0.47f)
                .then(if (glass) Modifier.wfGlass(30.dp).padding(horizontal = 28.dp, vertical = 20.dp) else Modifier),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WfRollTitle(
                text = current.name,
                direction = deck.direction,
                fontSize = (if (current.name.length > 13) 60 * scale else 100 * scale).coerceAtLeast(34f).sp,
                color = MaterialTheme.nuvio.colors.textPrimary,
                centered = false,
            )
            MetaLine(current, TextAlign.Start)
            Text(
                text = current.description.orEmpty(),
                modifier = Modifier.heightIn(min = 50.dp),
                color = MaterialTheme.nuvio.colors.textSecondary,
                fontSize = 17.sp,
                lineHeight = 25.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            HeroActions(current, onPlay, Modifier.widthIn(max = 370.dp).fillMaxWidth())
        }
        WfDeck(count, deck, card, open, Modifier.weight(0.53f), 284.dp * scale, longPress)
    }
}

/** Light glass behind text in the bright theme. */
@Composable
internal fun Modifier.wfGlass(radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(MaterialTheme.nuvio.colors.surfaceCard.copy(alpha = 0.82f)).border(1.dp, Color.White, shape)
}

@Composable
private fun BrandLine(modifier: Modifier = Modifier) {
    val glass = MaterialTheme.wfLook.light
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AppBrandWordmark(
            modifier = Modifier
                .then(if (glass) Modifier.wfGlass(14.dp).padding(horizontal = 13.dp, vertical = 6.dp) else Modifier)
                .height(24.dp),
            contentDescription = "WATCHFIRST",
        )
    }
}

@Composable
private fun MetaLine(item: MetaPreview, align: TextAlign) {
    val type = when (item.type.lowercase()) {
        "movie" -> "Filme"
        "series", "tv" -> "Série"
        else -> item.type.replaceFirstChar(Char::uppercase)
    }
    val year = item.releaseInfo?.let { YearPattern.find(it)?.value }
    val rating = item.imdbRating?.trim()?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it > 0.0 && it <= 10.0 }
        ?.let { "★ ${item.imdbRating.trim()}" }
    Text(
        text = listOfNotNull(item.genres.firstOrNull()?.takeIf { it.isNotBlank() }, year, type, rating).joinToString(" • "),
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.nuvio.colors.textSecondary,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun HeroActions(item: MetaPreview, onPlay: (MetaPreview) -> Unit, modifier: Modifier = Modifier) {
    val library by LibraryRepository.uiState.collectAsStateWithLifecycle()
    val saved = remember(library, item.id, item.type) { LibraryRepository.isSaved(item.id, item.type) }
    var saving by remember(item.id, item.type) { mutableStateOf(false) }
    var pendingRemoval by remember(item.id, item.type) { mutableStateOf<PendingTrackingMembershipRemoval?>(null) }
    val scope = rememberCoroutineScope()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        WfButton("Assistir", { onPlay(item) }, Modifier.weight(1f), Icons.Rounded.PlayArrow)
        WfButton(
            text = if (saved) "Na lista" else "Minha lista",
            icon = if (saved) Icons.Rounded.Check else Icons.Rounded.Add,
            primary = false,
            modifier = Modifier.weight(1f),
            onClick = {
                if (saving) return@WfButton
                saving = true
                scope.launch {
                    val libraryItem = item.toLibraryItem(savedAtEpochMs = 0L)
                    val toggle: suspend (Set<TrackingProviderId>) -> TrackingMembershipApplyResult = { confirmed ->
                        LibraryRepository.toggleSaved(libraryItem, confirmedRemovalProviders = confirmed)
                    }
                    val failed: (Throwable) -> Unit = { NuvioToastController.show(it.message ?: LIST_FAILURE) }
                    try {
                        executeTrackingMembershipOperation(
                            operation = { toggle(emptySet()) },
                            onSuccess = { result ->
                                if (result.requiresRemovalConfirmation) {
                                    pendingRemoval = PendingTrackingMembershipRemoval(
                                        itemTitle = item.name,
                                        confirmations = result.requiredRemovalConfirmations,
                                        retry = toggle,
                                        onApplied = ::showTrackingMembershipRewriteFeedback,
                                        onFailure = failed,
                                    )
                                } else {
                                    showTrackingMembershipRewriteFeedback(result)
                                }
                            },
                            onFailure = failed,
                        )
                    } finally {
                        saving = false
                    }
                }
            },
        )
    }
    TrackingMembershipRemovalConfirmationHost(pending = pendingRemoval, onPendingChange = { pendingRemoval = it })
}

/** The film's own colours reach the background: its artwork decoded tiny, stretched and faded out below. */
@Composable
private fun FilmLight(item: MetaPreview, modifier: Modifier = Modifier) {
    val strength = MaterialTheme.wfLook.ambient
    if (strength <= 0f || LocalLightMode.current) return
    val context = LocalPlatformContext.current
    Crossfade(
        targetState = item.banner ?: item.poster,
        modifier = modifier
            .graphicsLayer {
                alpha = strength
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(0.45f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
            },
        animationSpec = tween(600),
        label = "wf_film_light",
    ) { url ->
        if (url != null) {
            AsyncImage(
                model = remember(url, context) { ImageRequest.Builder(context).data(url).size(24, 14).build() },
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/** The hand opens once, when the app starts from zero. */
private object WfHeroDeal {
    var done = false
}

private const val AUTO_ADVANCE_MS = 8_000L
private const val LIST_FAILURE = "Não foi possível atualizar sua lista. Tente novamente."
private val YearPattern = Regex("\\b(?:19|20)\\d{2}\\b")
