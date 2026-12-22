package com.nuvio.app.features.access

import com.nuvio.app.core.ui.watchfirst.WfDarkTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/** Entry of the mobile app: asks for access, waits for the owner and explains why it stopped. */
@Composable
fun WatchfirstAccessScreen(modifier: Modifier = Modifier) {
    val state by WatchfirstAccess.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var offline by remember { mutableStateOf(false) }
    val requestId = (state.gate as? WatchfirstGate.Waiting)?.request?.id
    val stopped = state.gate is WatchfirstGate.Stopped

    LaunchedEffect(requestId, stopped, lifecycle) {
        offline = false
        if (requestId == null && !stopped) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var round = 0
            while (true) {
                if (requestId != null) offline = !WatchfirstAccess.pollRequest() else WatchfirstAccess.refreshNow()
                // Quick at first, when the owner is likely answering; calmer when the app is left open.
                delay(if (requestId != null && round++ < 60) 4_000L else 12_000L)
            }
        }
    }

    WfDarkTheme { WatchfirstGateContent(
        gate = state.gate,
        savedName = WatchfirstAccess.savedName,
        savedEmail = WatchfirstAccess.savedEmail,
        offline = offline,
        actions = remember {
            WatchfirstGateActions(WatchfirstAccess::request, WatchfirstAccess::backToForm, WatchfirstAccess::renew, WatchfirstAccess::useAnotherEmail)
        },
        modifier = modifier.background(Color(0xFF080C10)).windowInsetsPadding(WindowInsets.systemBars).imePadding(),
    ) }
}

/** Drop in the main screen: slides in when a warning is due. [quiet] hides it, for example during a video. */
@Composable
fun WatchfirstReminder(quiet: Boolean, modifier: Modifier = Modifier) {
    val state by WatchfirstAccess.state.collectAsStateWithLifecycle()
    val due = state.access?.takeIf { state.reminder != null }
    var shown by remember { mutableStateOf(due) }
    LaunchedEffect(due) { if (due != null) shown = due }
    AnimatedVisibility(
        visible = due != null && !quiet,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        shown?.let {
            WfDarkTheme { WatchfirstReminderCard(it, WatchfirstAccess.savedEmail, WatchfirstAccess::renew, WatchfirstAccess::closeReminder, Modifier.statusBarsPadding().padding(12.dp)) }
        }
    }
}
