package com.nuvio.app.core.ui

import com.nuvio.app.core.ui.watchfirst.WfProgress
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

@Composable
fun NuvioProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = NuvioTokens.Space.s4,
    trackColor: Color = MaterialTheme.nuvio.colors.playerTimelineTrack,
) {
    WfProgress(progress, modifier.fillMaxWidth(), height, trackColor)
}
