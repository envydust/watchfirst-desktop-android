package com.nuvio.app.features.access

import co.touchlab.kermit.Logger
import com.nuvio.app.core.network.createApiHttpClient
import com.nuvio.app.features.addons.AddonRepository
import com.nuvio.app.features.plugins.PluginRepository
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlin.time.TimeSource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** Same service and origin the WATCHFIRST Windows app uses. */
internal const val WATCHFIRST_ORIGIN = "https://membros.watchfirst.com.br"

private const val NO_ANSWER = "O serviço de acesso não respondeu. Tente novamente."
private const val LIFETIME = 253402300799000L
private const val KEY_PLAN = "plan"
private const val KEY_LIVE_ADDONS = "live_addons"
private const val KEY_REQUEST = "request"
private const val KEY_STOPPED = "stopped"
private const val KEY_REMINDER = "reminder"
private const val KEY_FAVORITE_CHANNELS = "favorite_channels"
private val TOKEN_FORMAT = Regex("[a-f0-9]{48}")
private val GATEWAY_URL = Regex("^https://[a-z0-9-]+\\.watchfirst\\.com\\.br/gateway/")

data class WatchfirstMember(
    val id: String,
    val name: String,
    val plan: String,
    val expiresAt: Long,
    val lifetime: Boolean,
)

data class WatchfirstAddon(
    val id: String,
    val name: String,
    val kind: String,
    val content: String,
    val url: String,
)

data class WatchfirstAccessState(
    /** A session token exists on this device. Content is reachable only through it. */
    val granted: Boolean,
    val member: WatchfirstMember? = null,
    val addons: List<WatchfirstAddon> = emptyList(),
    /** What the entry screen shows while [granted] is false. */
    val gate: WatchfirstGate = WatchfirstGate.Form(),
    /** Plan end, devices and renewal; null until the service answers. */
    val access: WatchfirstAccessInfo? = null,
    /** The 7, 2 or 1 day warning to show now, or null. */
    val reminder: String? = null,
    /** Last known plan ("basic" or "max"), kept on the device so the app knows it before the first check. */
    val plan: String = "",
    /** Gateway URLs of the addons the administrator marked as live TV (MAX plan only). */
    val liveAddonUrls: Set<String> = emptySet(),
) {
    /** The "TV ao vivo" tab, as on the PC: MAX members only. */
    val liveTvEnabled: Boolean get() = granted && plan == "max"
}

/** Stored addon URLs may gain "/manifest.json" or a trailing slash; compare them by this key. */
internal fun watchfirstAddonUrlKey(url: String): String =
    url.trim().substringBefore("#").substringBefore("?").trimEnd('/')
        .removeSuffix("/manifest.json").trimEnd('/').lowercase()

class WatchfirstAccessException(message: String) : Exception(message)

/**
 * WATCHFIRST access for the mobile app. The person asks for access with name and e-mail and waits; only the
 * owner lets this device in, choosing plan, time and number of devices. The service then returns a session
 * token; the member's addons arrive as gateway URLs bound to that token.
 */
object WatchfirstAccess {
    private val log = Logger.withTag("WatchfirstAccess")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val client by lazy { createApiHttpClient() }
    private val syncLock = Mutex()

    private val _state = MutableStateFlow(
        WatchfirstAccessState(
            granted = WatchfirstAccessStorage.loadToken() != null && WatchfirstAccessStorage.loadValue(KEY_STOPPED) == null,
            gate = initialGate(),
            plan = WatchfirstAccessStorage.loadValue(KEY_PLAN).orEmpty(),
            liveAddonUrls = WatchfirstAccessStorage.loadValue(KEY_LIVE_ADDONS).toLineSet(),
        ),
    )
    val state: StateFlow<WatchfirstAccessState> = _state.asStateFlow()

    val savedName: String get() = WatchfirstAccessStorage.loadName().orEmpty()
    val savedEmail: String get() = WatchfirstAccessStorage.loadEmail().orEmpty()

    /** True for addons that belong to the "TV ao vivo" tab and stay off the home screen. */
    fun isLiveAddon(manifestUrl: String): Boolean {
        val live = _state.value.liveAddonUrls
        return live.isNotEmpty() && watchfirstAddonUrlKey(manifestUrl) in live.mapTo(HashSet(), ::watchfirstAddonUrlKey)
    }

    fun loadFavoriteChannels(): Set<String> = WatchfirstAccessStorage.loadValue(KEY_FAVORITE_CHANNELS).toLineSet()

    fun saveFavoriteChannels(keys: Set<String>) {
        WatchfirstAccessStorage.saveValue(KEY_FAVORITE_CHANNELS, keys.joinToString("\n").ifEmpty { null })
    }

    /** How often the open app re-reads the member's plan and addons: every minute, like the PC app. */
    const val CHECK_INTERVAL_MS = 60_000L

    private const val RETRY_INTERVAL_MS = 15_000L
    private var lastCheckFailed = false

    /** The wait until the next check: a minute, or less after a failed one or when the access ends before that. */
    fun nextCheckMs(now: Long): Long {
        if (!_state.value.granted) return CHECK_INTERVAL_MS
        if (lastCheckFailed) return RETRY_INTERVAL_MS
        val end = _state.value.access?.expiresAt ?: return CHECK_INTERVAL_MS
        return (end - now + 1_500).coerceIn(2_000, CHECK_INTERVAL_MS)
    }

    /** Checks the stored session now: refreshes plan and addons, or locks when the service ended it. */
    suspend fun refreshNow() {
        if (WatchfirstAccessStorage.loadToken() != null) verifySilently()
    }

    private fun initialGate(): WatchfirstGate {
        val stopped = WatchfirstAccessStorage.loadValue(KEY_STOPPED)
        if (stopped != null && WatchfirstAccessStorage.loadToken() != null) return WatchfirstGate.Stopped(stopped)
        return loadRequest()?.let { WatchfirstGate.Waiting(it) } ?: WatchfirstGate.Form()
    }

    /** Sends the request to the owner. The answer arrives through [pollRequest]. */
    suspend fun request(name: String, email: String) {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        WatchfirstAccessStorage.saveIdentity(cleanName, cleanEmail)
        val data = call(
            method = HttpMethod.Post,
            path = "/api/approval/request",
            body = buildJsonObject {
                put("v", 2)
                put("name", cleanName)
                put("email", cleanEmail)
                put("deviceId", deviceId())
                put("deviceKind", "phone")
                put("deviceModel", WatchfirstAccessStorage.deviceModel())
            },
        )
        val request = WatchfirstRequest(data.string("id"), data.string("proof"), data.int("number"), cleanEmail)
        if (request.id.isBlank() || request.proof.isBlank()) throw WatchfirstAccessException(NO_ANSWER)
        saveRequest(request)
        _state.value = WatchfirstAccessState(granted = false, gate = WatchfirstGate.Waiting(request))
    }

    /** One look at the open request. Returns false when the service could not be reached. */
    suspend fun pollRequest(): Boolean {
        val waiting = (_state.value.gate as? WatchfirstGate.Waiting)?.request ?: return true
        val data = try {
            call(HttpMethod.Post, "/api/approval/poll", buildJsonObject { put("id", waiting.id); put("proof", waiting.proof) })
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: HttpFailure) {
            if (failure.status == 429 || failure.status >= 500) return false
            return endRequest(waiting, WatchfirstGate.Form(failure.message))
        } catch (failure: Exception) {
            return false
        }
        when (data.string("status")) {
            "pending" -> {
                val next = waiting.copy(number = data.int("number") ?: waiting.number, paid = data.flag("paid"))
                if (next != waiting && isCurrent(waiting)) {
                    saveRequest(next)
                    _state.update { it.copy(gate = WatchfirstGate.Waiting(next)) }
                }
            }
            "approved" -> {
                val token = data.string("token")
                if (!token.matches(TOKEN_FORMAT)) return false
                WatchfirstAccessStorage.saveToken(token)
                WatchfirstAccessStorage.saveValue(KEY_STOPPED, null)
                WatchfirstAccessStorage.saveValue(KEY_PLAN, data.string("plan").ifBlank { null })
                saveRequest(null)
                // The token is already ours: a network failure now only delays the details.
                _state.value = WatchfirstAccessState(granted = true, plan = data.string("plan"))
                // Not in this coroutine: the entry screen that runs it leaves now.
                scope.launch { verifySilently() }
            }
            "rejected" -> endRequest(waiting, WatchfirstGate.Denied)
            else -> endRequest(waiting, WatchfirstGate.Form("Seu pedido passou de 24 horas sem resposta. Peça de novo."))
        }
        return true
    }

    private fun isCurrent(request: WatchfirstRequest) = (_state.value.gate as? WatchfirstGate.Waiting)?.request?.id == request.id

    private fun endRequest(request: WatchfirstRequest, next: WatchfirstGate): Boolean {
        if (isCurrent(request)) {
            saveRequest(null)
            _state.value = WatchfirstAccessState(granted = false, gate = next)
        }
        return true
    }

    /** Back to name and e-mail. A new request from this device replaces the previous one on the service. */
    fun backToForm() {
        saveRequest(null)
        _state.value = WatchfirstAccessState(granted = false)
    }

    /** From "Seu acesso terminou": forgets this access on the device so another e-mail can ask. */
    suspend fun useAnotherEmail() = signOut()

    /**
     * Asks the owner for more time. Works with the access running or already ended.
     * [asked] runs once the service has the request: here, before the screen that asked goes away.
     */
    suspend fun renew(asked: () -> Unit) {
        val token = WatchfirstAccessStorage.loadToken() ?: throw WatchfirstAccessException("Entre novamente para pedir a renovação.")
        call(
            method = HttpMethod.Post,
            path = "/api/approval/request",
            body = buildJsonObject { put("v", 2); put("renew", true); put("token", token) },
        )
        asked()
        fun WatchfirstAccessInfo?.asked() = this?.copy(renewal = renewal ?: "pending")
        _state.update { current ->
            current.copy(
                access = current.access.asked(),
                reminder = null,
                gate = (current.gate as? WatchfirstGate.Stopped)?.let { it.copy(access = it.access.asked()) } ?: current.gate,
            )
        }
        verifySilently()
    }

    fun closeReminder() {
        val key = _state.value.reminder ?: return
        WatchfirstAccessStorage.saveValue(KEY_REMINDER, key)
        _state.update { it.copy(reminder = null) }
    }

    private fun loadRequest(): WatchfirstRequest? = runCatching {
        val o = Json.parseToJsonElement(WatchfirstAccessStorage.loadValue(KEY_REQUEST) ?: return null).jsonObject
        WatchfirstRequest(o.textOrNull("id") ?: return null, o.textOrNull("proof") ?: return null, o.int("number"), o.textOrNull("email").orEmpty(), o.flag("paid"))
    }.getOrNull()

    private fun saveRequest(request: WatchfirstRequest?) = WatchfirstAccessStorage.saveValue(
        KEY_REQUEST,
        request?.let {
            buildJsonObject {
                put("id", it.id)
                put("proof", it.proof)
                put("number", it.number)
                put("email", it.email)
                put("paid", it.paid)
            }.toString()
        },
    )

    /** Ends the session on the service and on this device. */
    suspend fun signOut() {
        val token = WatchfirstAccessStorage.loadToken()
        if (token != null) {
            runCatching { call(HttpMethod.Delete, "/api/session", token = token) }
        }
        lockLocally(WatchfirstGate.Form())
    }

    /**
     * Brings the active profile's addons and plugins in line with the member's plan: installs the
     * gateway URLs that are missing and removes WATCHFIRST gateway URLs that are no longer granted.
     * Addons the person added on their own are never touched.
     */
    suspend fun syncContent() = syncLock.withLock<Unit> {
        val current = _state.value
        // Until the service answers, the plan's addons are unknown: keep what is installed.
        if (current.granted && current.member == null) return@withLock
        val desired = if (current.granted) current.addons else emptyList()
        runCatching {
            AddonRepository.initialize()
            val wantedAddons = desired.filter { it.kind == "stremio" }.map { it.url }
            val installedAddons = AddonRepository.uiState.value.addons.map { it.manifestUrl }
            installedAddons.filter { GATEWAY_URL.containsMatchIn(it) && it !in wantedAddons }
                .forEach(AddonRepository::removeAddon)
            wantedAddons.filter { it !in installedAddons }.forEach { url ->
                AddonRepository.addAddon(url)
            }
        }.onFailure { if (it is CancellationException) throw it; log.w(it) { "Addon sync failed" } }
        runCatching {
            PluginRepository.initialize()
            val wantedPlugins = desired.filter { it.kind == "plugin" }.map { it.url }
            val installedPlugins = PluginRepository.uiState.value.repositories.map { it.manifestUrl }
            installedPlugins.filter { GATEWAY_URL.containsMatchIn(it) && it !in wantedPlugins }
                .forEach(PluginRepository::removeRepository)
            wantedPlugins.filter { it !in installedPlugins }.forEach { url ->
                PluginRepository.addRepository(url)
            }
        }.onFailure { if (it is CancellationException) throw it; log.w(it) { "Plugin sync failed" } }
    }

    private suspend fun verifySilently() {
        val token = WatchfirstAccessStorage.loadToken() ?: return
        try {
            val data = call(HttpMethod.Get, "/api/session", token = token)
            lastCheckFailed = false
            if (WatchfirstAccessStorage.loadToken() == token) apply(data)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: HttpFailure) {
            lastCheckFailed = failure.status >= 500
            // Only the service saying the session is over locks the app; network trouble keeps access.
            if (failure.status != 401 && failure.status != 403) return
            // A slow answer about a session that was already replaced on this device says nothing about the new one.
            if (WatchfirstAccessStorage.loadToken() != token) return
            val reason = failure.data?.textOrNull("code")
            if (failure.status == 403 && reason in WATCHFIRST_STOP_REASONS) {
                stopLocally(WatchfirstGate.Stopped(reason!!, parseWatchfirstAccess(failure.data)))
            } else {
                lockLocally(WatchfirstGate.Form(failure.message))
            }
        } catch (failure: Exception) {
            lastCheckFailed = true
            log.w(failure) { "Access check failed; keeping the current session" }
        }
    }

    private fun apply(data: JsonObject) {
        val m = data["member"]?.jsonObject ?: throw WatchfirstAccessException(NO_ANSWER)
        val expiresAt = m["expiresAt"]?.jsonPrimitive?.longOrNull ?: 0L
        val member = WatchfirstMember(
            id = m.string("id"),
            name = m.string("name"),
            plan = m.string("plan"),
            expiresAt = expiresAt,
            lifetime = m["lifetime"]?.jsonPrimitive?.booleanOrNull == true || expiresAt == LIFETIME,
        )
        val addons = data["addons"]?.jsonArray.orEmpty().map { element ->
            val a = element.jsonObject
            WatchfirstAddon(a.string("id"), a.string("name"), a.string("kind"), a.string("content"), a.string("url"))
        }.filter { it.url.startsWith("https://") && (it.content != "live" || member.plan == "max") }
        val liveUrls = addons.filter { it.kind == "stremio" && it.content == "live" }.mapTo(LinkedHashSet()) { it.url }
        // Checked every minute: only touch storage when something changed.
        val liveValue = liveUrls.joinToString("\n").ifEmpty { null }
        if (WatchfirstAccessStorage.loadValue(KEY_PLAN) != member.plan) WatchfirstAccessStorage.saveValue(KEY_PLAN, member.plan)
        if (WatchfirstAccessStorage.loadValue(KEY_LIVE_ADDONS) != liveValue) WatchfirstAccessStorage.saveValue(KEY_LIVE_ADDONS, liveValue)
        if (WatchfirstAccessStorage.loadValue(KEY_STOPPED) != null) WatchfirstAccessStorage.saveValue(KEY_STOPPED, null)
        val access = parseWatchfirstAccess(data)
        _state.value = WatchfirstAccessState(
            granted = true,
            access = access,
            reminder = watchfirstReminder(access, WatchfirstAccessStorage.loadValue(KEY_REMINDER)),
            member = member,
            addons = addons,
            plan = member.plan,
            liveAddonUrls = liveUrls,
        )
    }

    /** The time ended or the owner stopped it: nothing plays, but the device keeps its place and comes back alone. */
    private fun stopLocally(gate: WatchfirstGate.Stopped) {
        if (WatchfirstAccessStorage.loadValue(KEY_STOPPED) != gate.reason) WatchfirstAccessStorage.saveValue(KEY_STOPPED, gate.reason)
        val changed = _state.value.granted
        _state.value = WatchfirstAccessState(granted = false, gate = gate)
        if (changed) scope.launch { syncContent() }
    }

    private fun lockLocally(gate: WatchfirstGate) {
        WatchfirstAccessStorage.saveToken(null)
        WatchfirstAccessStorage.saveValue(KEY_STOPPED, null)
        WatchfirstAccessStorage.saveValue(KEY_PLAN, null)
        WatchfirstAccessStorage.saveValue(KEY_LIVE_ADDONS, null)
        _state.value = WatchfirstAccessState(granted = false, gate = gate)
        scope.launch { syncContent() }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun deviceId(): String = WatchfirstAccessStorage.loadDeviceId()
        ?: ("android-" + Uuid.random().toString()).also(WatchfirstAccessStorage::saveDeviceId)

    private class HttpFailure(val status: Int, message: String, val data: JsonObject?) : Exception(message)

    private suspend fun call(
        method: HttpMethod,
        path: String,
        body: JsonObject? = null,
        token: String? = null,
    ): JsonObject {
        // The shared client does not repeat a request sent over a kept connection that had already closed, and there may
        // be more than one of those. Every request here can be repeated safely; a slow failure is the network itself.
        var attempt = 0
        var answer: HttpResponse? = null
        while (answer == null) {
            val started = TimeSource.Monotonic.markNow()
            answer = try {
                client.request(WATCHFIRST_ORIGIN + path) {
                    this.method = method
                    header(HttpHeaders.Accept, "application/json")
                    if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
                    if (body != null) setBody(TextContent(body.toString(), ContentType.Application.Json))
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                if (++attempt > 3 || started.elapsedNow().inWholeMilliseconds > 3_000) {
                    throw WatchfirstAccessException("Sem conexão com o WATCHFIRST. Verifique a internet e tente de novo.")
                }
                delay(attempt * 300L)
                null
            }
        }
        val response = answer
        val text = response.bodyAsText()
        val data = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
        val status = response.status.value
        if (status !in 200..299) {
            val message = data?.string("error")?.ifBlank { null }
                ?: "Não foi possível validar o acesso (erro $status). Tente novamente."
            throw HttpFailure(status, message, data)
        }
        return data ?: throw WatchfirstAccessException(NO_ANSWER)
    }

    private fun JsonObject.string(key: String): String = this[key]?.jsonPrimitive?.content.orEmpty()

    private fun String?.toLineSet(): Set<String> =
        this?.lineSequence()?.map(String::trim)?.filter(String::isNotEmpty)?.toCollection(LinkedHashSet()).orEmpty()
}
