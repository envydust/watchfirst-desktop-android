package com.nuvio.app.features.player

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.LocalVerticalBarPadding
import com.nuvio.app.core.ui.NuvioBackButton
import com.nuvio.app.core.ui.centeredVerticalBarPadding
import com.nuvio.app.core.ui.watchfirst.WfProgress
import com.nuvio.app.core.ui.watchfirst.WfRunningMark
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.compose_player_close
import org.jetbrains.compose.resources.stringResource

/** The wait before a film: its artwork, the light running in WF and the name of what is opening. Always dark. */
@Composable
internal fun OpeningOverlay(
    artwork: String?,
    title: String?,
    onBack: () -> Unit,
    horizontalSafePadding: Dp,
    modifier: Modifier = Modifier,
    message: String? = null,
    progress: Float? = null,
) {
    Box(modifier.fillMaxSize().background(Color.Black)) {
        if (!artwork.isNullOrBlank()) {
            AsyncImage(artwork, null, Modifier.fillMaxSize().alpha(0.34f), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        }
        Column(
            modifier = Modifier.align(Alignment.Center).padding(centeredVerticalBarPadding(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WfRunningMark(Modifier.width(130.dp))
            Spacer(Modifier.height(28.dp))
            if (!title.isNullOrBlank()) {
                Text(
                    text = "Abrindo $title",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Crossfade(
                targetState = message?.takeIf { it.isNotBlank() },
                animationSpec = tween(260),
                label = "openingLoadingMessage",
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(40.dp),
            ) { status ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    if (status != null) {
                        Text(status, color = Color.White.copy(alpha = 0.72f), textAlign = TextAlign.Center, maxLines = 2, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            // The room is always kept, so the title never jumps when the progress shows up.
            Box(Modifier.padding(top = 10.dp).width(240.dp).height(6.dp)) {
                if (progress != null) {
                    val shown by animateFloatAsState(
                        targetValue = progress.coerceIn(0f, 1f),
                        animationSpec = tween(if (progress >= 0.999f) 160 else 400, easing = LinearEasing),
                        label = "openingOverlayP2pProgress",
                    )
                    WfProgress(shown, Modifier.fillMaxWidth())
                }
            }
        }
        NuvioBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(LocalVerticalBarPadding.current)
                .windowInsetsPadding(WindowInsets.safeContent.only(WindowInsetsSides.Top))
                .padding(top = 20.dp, start = horizontalSafePadding, end = horizontalSafePadding + 20.dp),
            containerColor = Color.Black.copy(alpha = 0.3f),
            contentColor = Color.White,
            buttonSize = 44.dp,
            iconSize = 24.dp,
            contentDescription = stringResource(Res.string.compose_player_close),
        )
    }
}
