package com.nuvio.app.core.ui.watchfirst

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import com.nuvio.app.core.performance.LocalLightMode
import com.nuvio.app.core.ui.AppTheme
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.core.ui.LocalThemePalette

/** A full screen arriving behind the slanted cut of the brand, once. */
@Composable
internal fun Modifier.wfWipeIn(): Modifier {
    if (LocalLightMode.current) return this
    val wipe = remember { Animatable(0f) }
    LaunchedEffect(Unit) { wipe.animateTo(1f, tween(460, easing = WipeEasing)) }
    return drawWithContent {
        if (wipe.value >= 1f) {
            drawContent()
        } else {
            val lean = size.height * WF_SLANT
            val edge = -lean + (size.width + lean) * wipe.value
            val shown = Path().apply { moveTo(0f, 0f); lineTo(edge + lean, 0f); lineTo(edge, size.height); lineTo(0f, size.height); close() }
            clipPath(shown) { this@drawWithContent.drawContent() }
        }
    }
}

/** Films are always watched in the dark: over the bright theme, the player keeps the WATCHFIRST colours. */
@Composable
internal fun WfDarkTheme(content: @Composable () -> Unit) {
    if (LocalThemePalette.current.light) NuvioTheme(appTheme = AppTheme.WHITE, content = content) else content()
}

private val WipeEasing = CubicBezierEasing(.6f, 0f, .2f, 1f)
