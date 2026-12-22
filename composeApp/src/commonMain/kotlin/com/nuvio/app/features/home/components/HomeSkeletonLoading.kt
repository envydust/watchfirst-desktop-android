package com.nuvio.app.features.home.components

import androidx.compose.ui.unit.min
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.SkeletonBlock
import com.nuvio.app.core.ui.SkeletonPosterRow
import com.nuvio.app.core.ui.landscapePosterHeightForWidth
import com.nuvio.app.core.ui.landscapePosterWidth
import com.nuvio.app.core.ui.rememberPosterCardStyleUiState
import com.nuvio.app.core.ui.skeleton

/** Same places as the hand of posters, title and buttons of [WfHomeHero]. */
@Composable
fun HomeSkeletonHero(modifier: Modifier = Modifier, viewportHeight: Dp? = null) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val wide = maxWidth >= 600.dp
        val scale = (maxWidth / 1440.dp).coerceIn(0.55f, 1.15f)
        val cardWidth = if (wide) 284.dp * scale else min(maxWidth * (236f / 402f), (viewportHeight ?: 860.dp) * 0.275f).coerceIn(150.dp, 260.dp)
        val hand: @Composable (Modifier) -> Unit = { place ->
            Box(place.height(cardWidth * 1.585f), contentAlignment = Alignment.TopCenter) {
                listOf(-1, 1, 0).forEach { side ->
                    Box(
                        Modifier
                            .padding(top = 4.dp)
                            .size(cardWidth, cardWidth * 1.5f)
                            .graphicsLayer {
                                translationX = side * size.width * 0.597f
                                translationY = if (side == 0) 0f else size.width * 0.055f
                                rotationZ = side * 7.5f
                                scaleX = if (side == 0) 1f else 0.85f
                                scaleY = scaleX
                                alpha = if (side == 0) 1f else 0.6f
                            }
                            .skeleton(RoundedCornerShape(cardWidth * (20f / 236f))),
                    )
                }
            }
        }
        if (wide) {
            Row(Modifier.padding(start = 70.dp * scale, top = 84.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(0.47f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SkeletonBlock(width = 380.dp * scale, height = 84.dp * scale, cornerRadius = 10.dp)
                    SkeletonBlock(width = 210.dp, height = 14.dp)
                    SkeletonBlock(width = 330.dp, height = 48.dp, cornerRadius = 15.dp)
                }
                hand(Modifier.weight(0.53f))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                hand(Modifier.fillMaxWidth())
                SkeletonBlock(width = 210.dp, height = 38.dp, cornerRadius = 8.dp)
                SkeletonBlock(width = 170.dp, height = 12.dp)
                SkeletonBlock(width = 330.dp, height = 50.dp, cornerRadius = 15.dp)
            }
        }
    }
}

@Composable
fun HomeSkeletonRow(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp? = null,
) {
    val posterCardStyle = rememberPosterCardStyleUiState()
    val skeletonWidth = if (posterCardStyle.catalogLandscapeModeEnabled) {
        landscapePosterWidth(posterCardStyle.widthDp)
    } else {
        posterCardStyle.widthDp.dp
    }
    val skeletonHeight = if (posterCardStyle.catalogLandscapeModeEnabled) {
        landscapePosterHeightForWidth(skeletonWidth)
    } else {
        posterCardStyle.heightDp.dp
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val sectionPadding = horizontalPadding ?: homeSectionHorizontalPaddingForWidth(maxWidth.value)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.padding(horizontal = sectionPadding).height(32.dp)) {
                SkeletonBlock(
                    modifier = Modifier.align(Alignment.CenterStart),
                    width = 128.dp,
                    height = 16.dp,
                )
            }
            SkeletonPosterRow(
                width = skeletonWidth,
                height = skeletonHeight,
                cornerRadius = posterCardStyle.cornerRadiusDp.dp,
                horizontalPadding = sectionPadding,
                showLabels = !posterCardStyle.hideLabelsEnabled,
                showDetail = !posterCardStyle.catalogLandscapeModeEnabled,
            )
        }
    }
}
