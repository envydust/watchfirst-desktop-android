package com.nuvio.app.features.access

import com.nuvio.app.core.ui.watchfirst.WfProgress
import com.nuvio.app.core.ui.watchfirst.WfSlantShape
import com.nuvio.app.core.ui.watchfirst.wfButtonSurface
import com.nuvio.app.core.ui.watchfirst.wfLook
import com.nuvio.app.core.ui.LocalThemePalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.app_logo_wordmark
import org.jetbrains.compose.resources.painterResource

// Same screens on the phone and on the PC. They only draw and call back; the access rules live elsewhere.

private val Ground = Color(0xFF080C10)
private val PanelBg = Color(0xFF0F181F)
private val Slanted = WfSlantShape()
private val Raised: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFFD9EEFA) else Color(0xFF142028)
private val Line: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFF9CCBE6) else Color(0x24FFFFFF)
private val Green = Color(0xFF39FF14)
private val GreenSoft: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFF2B6B12) else Color(0xFFB8F5A8)
private val Ink = Color(0xFF071108)
private val TextMain: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFF06304D) else Color(0xFFF2F6F4)
private val Muted: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFF214F6A) else Color(0xFF9BAAB7)
private val Dim: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFF214F6A) else Color(0xFF8493A0)
private val ErrorText: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFFA3172B) else Color(0xFFFF9AA9)
private val Amber: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFF8A5200) else Color(0xFFFFC857)
private val AmberText: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFF5E3A00) else Color(0xFFFFDF9C)
private val AmberPanel: Color @Composable get() = if (LocalThemePalette.current.light) Color(0xFFFFF4DA) else Color(0xFF211C10)
private val Rounded = RoundedCornerShape(12.dp)

class WatchfirstGateActions(
    val request: suspend (name: String, email: String) -> Unit,
    val backToForm: () -> Unit,
    /** Runs its argument as soon as the service has the request, before the screen changes. */
    val renew: suspend (asked: () -> Unit) -> Unit,
    val useAnotherEmail: suspend () -> Unit,
)

/** Everything a person without access sees: the form, the wait, the refusal and the end of the access. */
@Composable
fun WatchfirstGateContent(
    gate: WatchfirstGate,
    savedName: String,
    savedEmail: String,
    actions: WatchfirstGateActions,
    modifier: Modifier = Modifier,
    offline: Boolean = false,
    /** PC: larger text and the fields side by side. */
    wide: Boolean = false,
) = CompositionLocalProvider(LocalWide provides wide) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Ground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (wide) Arrangement.Center else Arrangement.Top,
    ) {
        Column(modifier = Modifier.widthIn(max = if (wide) 620.dp else 440.dp).fillMaxWidth()) {
            Image(
                painter = painterResource(Res.drawable.app_logo_wordmark),
                contentDescription = "WATCHFIRST",
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier.height(40.dp),
            )
            Spacer(Modifier.height(if (wide) 30.dp else 44.dp))
            AnimatedContent(
                targetState = gate,
                contentKey = { it::class },
                transitionSpec = { fadeIn(tween(260)).togetherWith(fadeOut(tween(140))) },
                label = "watchfirst_gate",
            ) { current ->
                Column(Modifier.fillMaxWidth()) {
                    when (current) {
                        is WatchfirstGate.Form -> RequestForm(current.notice, savedName, savedEmail, actions)
                        is WatchfirstGate.Waiting -> WaitingPanel(current.request, offline, actions)
                        WatchfirstGate.Denied -> DeniedPanel(actions)
                        is WatchfirstGate.Checking -> CheckingPanel(current.offline)
                        is WatchfirstGate.Stopped -> StoppedPanel(current, savedEmail, actions)
                    }
                }
            }
        }
    }
}

private val LocalWide = staticCompositionLocalOf { false }

@Composable
private fun Title(text: String, body: String) {
    val wide = LocalWide.current
    Text(text, color = TextMain, fontSize = if (wide) 32.sp else 28.sp, lineHeight = if (wide) 38.sp else 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(10.dp))
    Text(body, color = Muted, fontSize = if (wide) 17.sp else 15.sp, lineHeight = if (wide) 25.sp else 22.sp)
}

@Composable
private fun RequestForm(notice: String?, savedName: String, savedEmail: String, actions: WatchfirstGateActions) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var name by rememberSaveable { mutableStateOf(savedName) }
    var email by rememberSaveable { mutableStateOf(savedEmail) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val nameOk = name.trim().length >= 2
    val emailOk = WATCHFIRST_EMAIL.matches(email.trim())

    fun send() {
        tried = true
        if (!nameOk || !emailOk || busy) return
        focus.clearFocus(force = true)
        busy = true
        error = ""
        scope.launch {
            try {
                actions.request(name, email)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                error = failure.message ?: "Não foi possível enviar. Tente novamente."
            } finally {
                busy = false
            }
        }
    }

    Title("Peça seu acesso", "Informe seus dados. Seu acesso abre assim que for aprovado.")
    Spacer(Modifier.height(26.dp))
    val message = error.ifBlank { notice.orEmpty() }
    if (message.isNotBlank()) {
        Notice(message, warning = error.isBlank())
        Spacer(Modifier.height(16.dp))
    }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextMain,
        unfocusedTextColor = TextMain,
        disabledTextColor = Muted,
        errorTextColor = TextMain,
        focusedContainerColor = Ground,
        unfocusedContainerColor = Ground,
        disabledContainerColor = Ground,
        errorContainerColor = Ground,
        focusedBorderColor = Green,
        unfocusedBorderColor = Line,
        disabledBorderColor = Line,
        errorBorderColor = ErrorText,
        focusedLabelColor = GreenSoft,
        unfocusedLabelColor = Muted,
        errorLabelColor = ErrorText,
        errorSupportingTextColor = ErrorText,
        cursorColor = Green,
        errorCursorColor = Green,
    )
    val nameField: @Composable (Modifier) -> Unit = { fieldModifier ->
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.filterNot(Char::isISOControl).take(100); error = "" },
            label = { Text("Seu nome") },
            singleLine = true,
            enabled = !busy,
            isError = tried && !nameOk,
            supportingText = if (tried && !nameOk) { { Text("Digite seu nome.") } } else null,
            shape = Rounded,
            colors = colors,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = fieldModifier,
        )
    }
    val emailField: @Composable (Modifier) -> Unit = { fieldModifier ->
        OutlinedTextField(
            value = email,
            onValueChange = { email = it.trim().take(254); error = "" },
            label = { Text("Seu e-mail") },
            singleLine = true,
            enabled = !busy,
            isError = tried && !emailOk,
            supportingText = if (tried && !emailOk) { { Text("Digite um e-mail válido.") } } else null,
            shape = Rounded,
            colors = colors,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send() }),
            modifier = fieldModifier,
        )
    }
    if (LocalWide.current) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            nameField(Modifier.weight(1f))
            emailField(Modifier.weight(1f))
        }
    } else {
        nameField(Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        emailField(Modifier.fillMaxWidth())
    }
    Spacer(Modifier.height(20.dp))
    Primary(if (busy) "Enviando…" else "Pedir acesso", enabled = !busy, onClick = ::send)
    Spacer(Modifier.height(16.dp))
    Text("O pedido vale só para este aparelho.", color = Dim, fontSize = 13.sp)
}

@Composable
private fun WaitingPanel(request: WatchfirstRequest, offline: Boolean, actions: WatchfirstGateActions) {
    Title(
        if (request.paid) "Pagamento recebido, aguardando aprovação" else "Aguardando aprovação",
        "Pode deixar esta tela aberta. Você entra sozinho quando for aceito.",
    )
    Spacer(Modifier.height(24.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(PanelBg, RoundedCornerShape(16.dp))
            .border(BorderStroke(1.dp, Line), RoundedCornerShape(16.dp))
            .padding(18.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        request.number?.let {
            Text("$it", color = Green, fontSize = if (LocalWide.current) 80.sp else 58.sp, lineHeight = if (LocalWide.current) 80.sp else 58.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp)
        }
        Text("Este é o seu número. Informe quando a WATCHFIRST perguntar.", color = Muted, fontSize = if (LocalWide.current) 17.sp else 14.sp, lineHeight = if (LocalWide.current) 24.sp else 20.sp, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(18.dp))
    Sweep()
    Spacer(Modifier.height(14.dp))
    Text(
        if (offline) "Sem internet. Tentando de novo…" else request.email,
        color = if (offline) Amber else Dim,
        fontSize = 13.sp,
    )
    Spacer(Modifier.height(10.dp))
    TextButton(onClick = actions.backToForm, contentPadding = ButtonDefaults.TextButtonWithIconContentPadding) {
        Text("Corrigir nome ou e-mail", color = GreenSoft, fontSize = 14.sp)
    }
}

@Composable
private fun CheckingPanel(offline: Boolean) {
    Title(
        if (offline) "Sem internet" else "Abrindo seu acesso",
        if (offline) "Assim que a conexão voltar, o WATCHFIRST abre sozinho." else "Só um instante.",
    )
    Spacer(Modifier.height(24.dp))
    Sweep()
}

@Composable
private fun DeniedPanel(actions: WatchfirstGateActions) {
    Title("Pedido não aprovado", "Confira se o e-mail está certo ou fale com a WATCHFIRST antes de pedir de novo.")
    Spacer(Modifier.height(24.dp))
    WhatsappButton(WATCHFIRST_WHATSAPP, primary = true)
    Spacer(Modifier.height(10.dp))
    Secondary("Pedir novamente", onClick = actions.backToForm)
}

@Composable
private fun StoppedPanel(stopped: WatchfirstGate.Stopped, email: String, actions: WatchfirstGateActions) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val expired = stopped.reason == "expired"
    val whatsapp = stopped.access?.whatsapp ?: WATCHFIRST_WHATSAPP
    when {
        expired -> Title("Seu acesso terminou", "Sua lista e seu progresso continuam guardados. Renove para voltar de onde parou.")
        stopped.reason == "paused" -> Title("Seu acesso está pausado", "Sua lista e seu progresso continuam guardados. Fale com a WATCHFIRST para voltar a assistir.")
        else -> Title("Seu acesso está bloqueado", "Fale com a WATCHFIRST para entender o motivo.")
    }
    Spacer(Modifier.height(24.dp))
    if (expired) {
        RenewButton(stopped.access?.renewal, watchfirstRenewalLink(whatsapp, email), actions.renew)
        Spacer(Modifier.height(10.dp))
    }
    WhatsappButton(if (expired && stopped.access?.renewal != null) watchfirstRenewalLink(whatsapp, email) else whatsapp, primary = !expired)
    Spacer(Modifier.height(18.dp))
    if (email.isNotBlank()) Text(email, color = Dim, fontSize = 13.sp)
    TextButton(
        enabled = !busy,
        onClick = {
            busy = true
            scope.launch { try { actions.useAnotherEmail() } finally { busy = false } }
        },
        contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
    ) { Text("Entrar com outro e-mail", color = GreenSoft, fontSize = 14.sp) }
}

/** "Pedir renovação", which also opens WhatsApp, and, after asking, what the person is waiting for. */
@Composable
private fun RenewButton(renewal: String?, link: String, onRenew: suspend (asked: () -> Unit) -> Unit) {
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    if (renewal != null) {
        Notice(if (renewal == "paid") "Pagamento recebido, aguardando aprovação." else "Renovação pedida. Assim que for aceita, tudo volta sozinho.", warning = true, icon = true)
        return
    }
    if (error.isNotBlank()) {
        Notice(error, warning = false)
        Spacer(Modifier.height(10.dp))
    }
    Primary(if (busy) "Enviando…" else "Pedir renovação", enabled = !busy) {
        busy = true
        error = ""
        scope.launch {
            try {
                onRenew { runCatching { uri.openUri(link) } }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                error = failure.message ?: "Não foi possível enviar. Tente novamente."
            } finally {
                busy = false
            }
        }
    }
}

/** The warning 7, 2 and 1 day before the end, over the app but never over a video. */
@Composable
fun WatchfirstReminderCard(access: WatchfirstAccessInfo, email: String, onRenew: suspend (asked: () -> Unit) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    val link = watchfirstRenewalLink(access.whatsapp, email)
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .background(AmberPanel, RoundedCornerShape(16.dp))
            .border(BorderStroke(1.dp, Color(0x59FFC857)), RoundedCornerShape(16.dp))
            .padding(16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Amber, modifier = Modifier.size(22.dp))
            Column {
                Text(watchfirstDaysText(access.daysLeft ?: 1) + " para o seu acesso terminar", color = TextMain, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text(error.ifBlank { "Renove para continuar assistindo sem parar." }, color = AmberText, fontSize = 14.sp, lineHeight = 19.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onClose) { Text("Agora não", color = Muted) }
            Button(
                enabled = !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            onRenew { runCatching { uri.openUri(link) } }
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (failure: Exception) {
                            error = failure.message ?: "Não foi possível enviar. Tente novamente."
                        } finally {
                            busy = false
                        }
                    }
                },
                shape = Slanted,
                colors = primaryColors(),
                modifier = Modifier.wfButtonSurface(MaterialTheme.wfLook, primary = true, enabled = !busy),
            ) { Text(if (busy) "Enviando…" else "Pedir renovação", fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** "Conta": plan, end date, devices (view only) and the renewal button. */
@Composable
fun WatchfirstAccountCard(plan: String, access: WatchfirstAccessInfo?, email: String, now: Long, onRenew: suspend (asked: () -> Unit) -> Unit, modifier: Modifier = Modifier) {
    val end = access?.expiresAt
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Seu acesso", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (plan.isNotBlank()) PlanTag(plan)
            if (access?.trial == true) Text("Teste grátis", color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(14.dp))
        if (access == null) {
            Text("Conecte-se à internet para ver os detalhes.", color = Muted, fontSize = 14.sp)
            return@Column
        }
        if (end == null) {
            Text("Sem data de fim", color = TextMain, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        } else {
            val days = access.daysLeft ?: 0
            Text(watchfirstDaysText(days), color = if (days <= 7) Amber else TextMain, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            val total = (end - access.startedAt).coerceAtLeast(1)
            val left = ((end - now).toFloat() / total).coerceIn(0f, 1f)
            WfProgress(left, Modifier.fillMaxWidth(), 8.dp, if (LocalThemePalette.current.light) Color(0x2606304D) else Color(0x14FFFFFF), if (days <= 7) listOf(Amber, Amber) else null)
            Spacer(Modifier.height(8.dp))
            Text("Termina em " + watchfirstDate(end), color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(16.dp))
            val link = watchfirstRenewalLink(access.whatsapp, email)
            RenewButton(access.renewal, link, onRenew)
            if (access.renewal == "pending") {
                Spacer(Modifier.height(10.dp))
                WhatsappButton(link, primary = false, text = "Avisar no WhatsApp")
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Aparelhos · ${access.devices.size} de ${access.maxDevices}", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        access.devices.forEach { DeviceRow(it, now) }
        Spacer(Modifier.height(6.dp))
        Text("Para usar em outro aparelho, abra o WATCHFIRST nele e peça acesso com o mesmo e-mail.", color = Dim, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun DeviceRow(device: WatchfirstDevice, now: Long) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Box(Modifier.size(36.dp).background(Raised, RoundedCornerShape(10.dp)).border(BorderStroke(1.dp, Line), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Icon(
                when (device.kind) { "tv" -> Icons.Rounded.Tv; "pc" -> Icons.Rounded.Computer; else -> Icons.Rounded.Smartphone },
                contentDescription = null, tint = GreenSoft, modifier = Modifier.size(18.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(device.name, color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(if (device.current) "este aparelho" else watchfirstSeen(device.lastSeen, now), color = if (device.current) GreenSoft else Dim, fontSize = 13.sp)
        }
    }
}

@Composable
private fun PlanTag(plan: String) {
    val max = plan == "max"
    Text(
        if (max) "MAX" else "BÁSICO",
        color = if (max) Ink else Muted,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(if (max) Green else Raised, RoundedCornerShape(6.dp))
            .border(BorderStroke(1.dp, if (max) Color.Transparent else Line), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun Notice(text: String, warning: Boolean, icon: Boolean = false) {
    val tone = if (warning) Amber else Color(0xFFFF6B7A)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(tone.copy(alpha = 0.1f), Rounded)
            .border(BorderStroke(1.dp, tone.copy(alpha = 0.3f)), Rounded)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        if (icon) Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Amber, modifier = Modifier.size(20.dp))
        Text(text, color = if (warning) AmberText else ErrorText, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

/** A light bar crossing the track: the app is really waiting for the answer. */
@Composable
private fun Sweep() {
    val position by rememberInfiniteTransition(label = "sweep").animateFloat(
        initialValue = -0.34f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sweep_position",
    )
    Box(
        Modifier.fillMaxWidth().height(3.dp).clipToBounds().drawBehind {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(Color(0x14FFFFFF), cornerRadius = r)
            drawRoundRect(Green, topLeft = Offset(size.width * position, 0f), size = Size(size.width * 0.34f, size.height), cornerRadius = r)
        },
    )
}

@Composable
private fun primaryColors() = ButtonDefaults.buttonColors(
    containerColor = Color.Transparent,
    contentColor = MaterialTheme.wfLook.onButton,
    disabledContainerColor = Color.Transparent,
    disabledContentColor = MaterialTheme.wfLook.onButton,
)

@Composable
private fun Primary(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = Slanted,
        colors = primaryColors(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).wfButtonSurface(MaterialTheme.wfLook, primary = true, enabled = enabled),
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun Secondary(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = Slanted,
        border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Raised, contentColor = TextMain),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) { Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
}

@Composable
private fun WhatsappButton(link: String, primary: Boolean, text: String = "Falar no WhatsApp") {
    val uri = LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    val open = { failed = runCatching { uri.openUri(link) }.isFailure }
    if (primary) Primary(text, onClick = open) else Secondary(text, onClick = open)
    if (failed) {
        Spacer(Modifier.height(8.dp))
        Text("WhatsApp: (13) 99611-5219", color = Muted, fontSize = 14.sp)
    }
}
