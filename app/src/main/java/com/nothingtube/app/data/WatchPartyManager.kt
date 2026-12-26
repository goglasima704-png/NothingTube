package com.nothingtube.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class WatchPartyChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestampMs: Long
)

data class WatchPartyQueueItem(
    val id: String,
    val videoId: String,
    val videoUrl: String,
    val title: String,
    val channel: String,
    val thumbnailUrl: String,
    val addedBy: String,
    val addedAtMs: Long
)

data class WatchPartyFloatingReaction(
    val id: String,
    val emoji: String,
    val senderName: String,
    val createdAtMs: Long,
    val laneFrac: Float
)

data class WatchPartyRoomState(
    val roomCode: String = "",
    val isActive: Boolean = false,
    val isConnecting: Boolean = false,
    val isConnected: Boolean = false,
    val isHost: Boolean = false,
    val hostOnly: Boolean = false,
    val videoId: String = "",
    val videoUrl: String = "",
    val title: String = "",
    val channel: String = "",
    val thumbnailUrl: String = "",
    val isPlaying: Boolean = false,
    val positionSec: Float = 0f,
    val playbackRate: Float = 1f,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = "",
    val updatedByName: String = "",
    val lastAction: String = "",
    val seq: Long = 0L,
    val memberCount: Int = 0,
    val memberNames: List<String> = emptyList(),
    val messages: List<WatchPartyChatMessage> = emptyList(),
    val queue: List<WatchPartyQueueItem> = emptyList(),
    val unreadChatCount: Int = 0,
    val lastChatText: String = "",
    val lastChatSender: String = "",
    val lastChatTs: Long = 0L,
    val errorText: String? = null
)

object WatchPartyManager {
    private const val DB_BASE_URL = "https://nothingtube-sync-default-rtdb.europe-west1.firebasedatabase.app"
    private const val PREFS_NAME = "nothingtube_watch_party_v1"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_CLIENT_ID = "client_id"
    private const val CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val random = SecureRandom()

    @Volatile private var prefs: SharedPreferences? = null
    @Volatile private var clientId: String = generateToken(8)
    @Volatile private var sseJob: Job? = null
    @Volatile private var heartbeatJob: Job? = null
    @Volatile private var activeSseCall: Call? = null
    @Volatile private var roomJsonCache: JSONObject = JSONObject()
    @Volatile private var suppressLocalUntilMs: Long = 0L
    @Volatile private var justJoinedUntilMs: Long = 0L
    @Volatile private var isChatTabOpen: Boolean = false
    private val clockOffsetMs = AtomicLong(0L)
    private val bestClockRttMs = AtomicLong(Long.MAX_VALUE)

    private val _state = MutableStateFlow(WatchPartyRoomState())
    val state: StateFlow<WatchPartyRoomState> = _state.asStateFlow()

    private val _nickname = MutableStateFlow("Зритель")
    val nickname: StateFlow<String> = _nickname.asStateFlow()

    private val _bannerText = MutableStateFlow<String?>(null)
    val bannerText: StateFlow<String?> = _bannerText.asStateFlow()

    private val _floatingReactions = MutableStateFlow<List<WatchPartyFloatingReaction>>(emptyList())
    val floatingReactions: StateFlow<List<WatchPartyFloatingReaction>> = _floatingReactions.asStateFlow()
    private val seenReactionIds = java.util.Collections.synchronizedSet(HashSet<String>())

    @Volatile private var bannerJob: Job? = null

    private val sseClient: OkHttpClient by lazy {
        NetworkClient.okHttpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(65, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val apiClient: OkHttpClient by lazy {
        NetworkClient.okHttpClient.newBuilder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val savedId = sp.getString(KEY_CLIENT_ID, null)
            if (!savedId.isNullOrBlank()) {
                clientId = savedId
            } else {
                sp.edit().putString(KEY_CLIENT_ID, clientId).apply()
            }
            val savedNick = sp.getString(KEY_NICKNAME, null)?.trim()
            if (!savedNick.isNullOrBlank()) {
                _nickname.value = savedNick
            } else {
                val defNick = "Зритель " + clientId.take(3)
                _nickname.value = defNick
                sp.edit().putString(KEY_NICKNAME, defNick).apply()
            }
        }
    }

    fun getClientId(): String = clientId

    fun setChatTabOpen(open: Boolean) {
        isChatTabOpen = open
        if (open && _state.value.unreadChatCount > 0) {
            _state.value = _state.value.copy(unreadChatCount = 0)
        }
    }

    fun setNickname(raw: String) {
        val clean = raw.trim().take(20).ifBlank { "Зритель" }
        _nickname.value = clean
        prefs?.edit()?.putString(KEY_NICKNAME, clean)?.apply()
        val code = _state.value.roomCode
        if (_state.value.isActive && code.isNotBlank()) {
            scope.launch { sendMemberHeartbeat(code) }
        }
        SocialFriendsManager.onProfileOrRoomChanged()
    }

    fun canControl(st: WatchPartyRoomState = _state.value): Boolean {
        if (!st.isActive) return false
        return !st.hostOnly || st.isHost
    }

    fun markApplyingRemote(durationMs: Long = 1_100L) {
        val until = System.currentTimeMillis() + durationMs
        if (until > suppressLocalUntilMs) suppressLocalUntilMs = until
    }

    fun isApplyingRemote(): Boolean = System.currentTimeMillis() < suppressLocalUntilMs

    fun isJustJoined(): Boolean = System.currentTimeMillis() < justJoinedUntilMs

    fun estimatedServerNowMs(): Long = System.currentTimeMillis() + clockOffsetMs.get()

    fun computeSyncedPositionSec(st: WatchPartyRoomState): Float {
        val base = st.positionSec.coerceAtLeast(0f)
        if (!st.isPlaying || st.updatedAtMs <= 0L) return base
        val deltaMs = (estimatedServerNowMs() - st.updatedAtMs).coerceIn(0L, 20_000L)
        return base + (deltaMs / 1000f) * st.playbackRate.coerceIn(0.25f, 3f)
    }

    fun extractRoomCode(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null
        val fromQuery = Regex("[?&]nt_room=([a-zA-Z0-9_-]{6,16})", RegexOption.IGNORE_CASE)
            .find(trimmed)?.groupValues?.get(1)
        val candidate = (fromQuery ?: trimmed)
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9]"), "")
        return if (candidate.length in 6..16) candidate else null
    }

    fun buildInviteLink(st: WatchPartyRoomState = _state.value): String {
        val code = st.roomCode
        val vid = st.videoId
        return if (vid.length == 11 && code.isNotBlank()) {
            "https://youtu.be/$vid?nt_room=$code"
        } else {
            code
        }
    }

    fun buildInviteShareText(st: WatchPartyRoomState = _state.value): String {
        val link = buildInviteLink(st)
        return if (link.startsWith("http")) {
            "Смотрим вместе в NothingTube!\n$link\nКод комнаты: ${st.roomCode}"
        } else {
            "Присоединяйся в NothingTube! Код комнаты: ${st.roomCode}"
        }
    }

    fun showBanner(text: String, durationMs: Long = 3_200L) {
        _bannerText.value = text
        bannerJob?.cancel()
        bannerJob = scope.launch {
            delay(durationMs)
            if (_bannerText.value == text) {
                _bannerText.value = null
            }
        }
    }

    suspend fun createRoom(
        video: VideoCardItem,
        positionSec: Float,
        isPlaying: Boolean,
        playbackRate: Float
    ): Result<String> = withContext(Dispatchers.IO) {
        val vid = InnerTubeFallback.extractVideoId(video.url)
            ?: return@withContext Result.failure(IllegalArgumentException("Нельзя создать комнату для локального файла"))
        leaveRoomInternal(deleteIfEmpty = false)
        val code = generateToken(6)
        _state.value = WatchPartyRoomState(
            roomCode = code,
            isActive = true,
            isConnecting = true,
            isHost = true,
            videoId = vid,
            videoUrl = "https://www.youtube.com/watch?v=$vid",
            title = video.title,
            channel = video.channel,
            thumbnailUrl = video.thumbnailUrl ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
            isPlaying = isPlaying,
            positionSec = positionSec.coerceAtLeast(0f),
            playbackRate = playbackRate,
            memberCount = 1,
            memberNames = listOf(_nickname.value)
        )
        try {
            val body = JSONObject().apply {
                put("videoId", vid)
                put("videoUrl", "https://www.youtube.com/watch?v=$vid")
                put("title", video.title.take(140))
                put("channel", video.channel.take(80))
                put("thumbnailUrl", video.thumbnailUrl ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg")
                put("isPlaying", isPlaying)
                put("positionSec", positionSec.coerceAtLeast(0f).toDouble())
                put("playbackRate", playbackRate.toDouble())
                put("updatedAtMs", JSONObject().put(".sv", "timestamp"))
                put("updatedBy", clientId)
                put("updatedByName", _nickname.value)
                put("lastAction", "create")
                put("hostId", clientId)
                put("hostOnly", false)
                put("seq", 1L)
                put("members", JSONObject().put(
                    clientId,
                    JSONObject().apply {
                        put("name", _nickname.value)
                        put("lastSeenMs", JSONObject().put(".sv", "timestamp"))
                    }
                ))
            }
            val reqStart = System.currentTimeMillis()
            val respJson = executeJson("PUT", "$DB_BASE_URL/rooms/$code.json", body)
            val reqEnd = System.currentTimeMillis()
            calibrateClock(respJson.optLong("updatedAtMs", 0L), reqStart, reqEnd)
            roomJsonCache = respJson
            publishStateFromJson(code, respJson, emitToast = false)
            startLoops(code)
            SocialFriendsManager.onProfileOrRoomChanged()
            NetworkClient.log("WatchParty: создана комната $code ($vid)")
            showBanner("КОМНАТА $code СОЗДАНА")
            Result.success(code)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val msg = t.message ?: t.javaClass.simpleName
            _state.value = WatchPartyRoomState(errorText = "Ошибка создания: $msg")
            NetworkClient.log("WatchParty create ERR: $msg")
            Result.failure(t)
        }
    }

    fun joinRoomAsync(rawCode: String) {
        scope.launch { joinRoom(rawCode) }
    }

    suspend fun joinRoom(rawCode: String): Result<WatchPartyRoomState> = withContext(Dispatchers.IO) {
        val code = extractRoomCode(rawCode)
            ?: return@withContext Result.failure(IllegalArgumentException("Код должен содержать от 6 до 16 букв/цифр"))
        if (_state.value.isActive && _state.value.roomCode == code && _state.value.isConnected) {
            return@withContext Result.success(_state.value)
        }
        leaveRoomInternal(deleteIfEmpty = false)
        _state.value = WatchPartyRoomState(
            roomCode = code,
            isActive = true,
            isConnecting = true
        )
        try {
            val req = Request.Builder()
                .url("$DB_BASE_URL/rooms/$code.json")
                .header("Accept", "application/json")
                .get()
                .build()
            val raw = apiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                resp.body?.string()?.trim().orEmpty()
            }
            if (raw.isBlank() || raw == "null" || !raw.startsWith("{")) {
                throw IllegalStateException("Комната $code не найдена")
            }
            val json = JSONObject(raw)
            if (json.optString("videoId", "").length != 11) {
                throw IllegalStateException("Комната $code пуста или повреждена")
            }
            justJoinedUntilMs = System.currentTimeMillis() + 3_500L
            markApplyingRemote(2_000L)
            sendMemberHeartbeat(code)
            roomJsonCache = json
            publishStateFromJson(code, json, emitToast = false)
            startLoops(code)
            SocialFriendsManager.onProfileOrRoomChanged()
            NetworkClient.log("WatchParty: вход в комнату $code")
            showBanner("ПОДКЛЮЧЕНО К $code")
            Result.success(_state.value)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val msg = t.message ?: t.javaClass.simpleName
            _state.value = WatchPartyRoomState(errorText = msg)
            NetworkClient.log("WatchParty join ERR: $msg")
            Result.failure(t)
        }
    }

    fun leaveRoom() {
        scope.launch { leaveRoomInternal(deleteIfEmpty = true) }
    }

    private fun leaveRoomInternal(deleteIfEmpty: Boolean) {
        val prev = _state.value
        sseJob?.cancel()
        sseJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null
        try { activeSseCall?.cancel() } catch (_: Throwable) {}
        activeSseCall = null
        roomJsonCache = JSONObject()
        bestClockRttMs.set(Long.MAX_VALUE)
        seenReactionIds.clear()
        _floatingReactions.value = emptyList()
        _state.value = WatchPartyRoomState()
        if (prev.isActive && prev.roomCode.isNotBlank()) {
            val code = prev.roomCode
            try {
                val delUrl = if (deleteIfEmpty && prev.memberCount <= 1) {
                    "$DB_BASE_URL/rooms/$code.json"
                } else {
                    "$DB_BASE_URL/rooms/$code/members/$clientId.json"
                }
                val req = Request.Builder().url(delUrl).delete().build()
                apiClient.newCall(req).execute().close()
            } catch (_: Throwable) {
            }
            SocialFriendsManager.onProfileOrRoomChanged()
            NetworkClient.log("WatchParty: выход из комнаты $code")
        }
    }

    fun pushPlaybackState(isPlaying: Boolean, positionSec: Float, playbackRate: Float, reason: String) {
        val st = _state.value
        if (!st.isActive || !canControl(st) || isApplyingRemote()) return
        val code = st.roomCode
        val nextSeq = st.seq + 1L
        val safePos = positionSec.coerceAtLeast(0f)
        val safeRate = playbackRate.coerceIn(0.25f, 3f)
        _state.value = st.copy(
            isPlaying = isPlaying,
            positionSec = safePos,
            playbackRate = safeRate,
            updatedAtMs = estimatedServerNowMs(),
            updatedBy = clientId,
            updatedByName = _nickname.value,
            lastAction = reason,
            seq = nextSeq
        )
        scope.launch {
            try {
                val patch = JSONObject().apply {
                    put("isPlaying", isPlaying)
                    put("positionSec", safePos.toDouble())
                    put("playbackRate", safeRate.toDouble())
                    put("updatedAtMs", JSONObject().put(".sv", "timestamp"))
                    put("updatedBy", clientId)
                    put("updatedByName", _nickname.value)
                    put("lastAction", reason)
                    put("seq", nextSeq)
                }
                val reqStart = System.currentTimeMillis()
                val resp = executeJson("PATCH", "$DB_BASE_URL/rooms/$code.json", patch)
                calibrateClock(resp.optLong("updatedAtMs", 0L), reqStart, System.currentTimeMillis())
            } catch (_: Throwable) {
            }
        }
    }

    fun pushVideoChange(video: VideoCardItem) {
        val st = _state.value
        if (!st.isActive || !canControl(st) || isJustJoined()) return
        val vid = InnerTubeFallback.extractVideoId(video.url) ?: return
        if (vid == st.videoId) return
        val code = st.roomCode
        val nextSeq = st.seq + 1L
        val url = "https://www.youtube.com/watch?v=$vid"
        val thumb = video.thumbnailUrl ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
        _state.value = st.copy(
            videoId = vid,
            videoUrl = url,
            title = video.title,
            channel = video.channel,
            thumbnailUrl = thumb,
            isPlaying = true,
            positionSec = 0f,
            updatedBy = clientId,
            updatedByName = _nickname.value,
            lastAction = "video",
            seq = nextSeq
        )
        SocialFriendsManager.onProfileOrRoomChanged()
        scope.launch {
            try {
                val patch = JSONObject().apply {
                    put("videoId", vid)
                    put("videoUrl", url)
                    put("title", video.title.take(140))
                    put("channel", video.channel.take(80))
                    put("thumbnailUrl", thumb)
                    put("isPlaying", true)
                    put("positionSec", 0.0)
                    put("updatedAtMs", JSONObject().put(".sv", "timestamp"))
                    put("updatedBy", clientId)
                    put("updatedByName", _nickname.value)
                    put("lastAction", "video")
                    put("seq", nextSeq)
                }
                executeJson("PATCH", "$DB_BASE_URL/rooms/$code.json", patch)
            } catch (_: Throwable) {
            }
        }
    }

    fun setHostOnly(enabled: Boolean) {
        val st = _state.value
        if (!st.isActive || !st.isHost) return
        val code = st.roomCode
        _state.value = st.copy(hostOnly = enabled)
        scope.launch {
            try {
                val patch = JSONObject().apply {
                    put("hostOnly", enabled)
                    put("updatedBy", clientId)
                }
                executeJson("PATCH", "$DB_BASE_URL/rooms/$code.json", patch)
            } catch (_: Throwable) {
            }
        }
    }

    fun sendChatOrReaction(text: String) {
        val st = _state.value
        val clean = text.trim().take(240)
        if (!st.isActive || clean.isBlank()) return
        val code = st.roomCode
        val nowMs = estimatedServerNowMs()
        val msgId = "m_${nowMs}_${generateToken(4)}"
        val localMsg = WatchPartyChatMessage(
            id = msgId,
            senderId = clientId,
            senderName = _nickname.value,
            text = clean,
            timestampMs = nowMs
        )
        synchronized(this) {
            val msgsObj = roomJsonCache.optJSONObject("messages") ?: JSONObject().also { roomJsonCache.put("messages", it) }
            msgsObj.put(
                msgId,
                JSONObject().apply {
                    put("senderId", clientId)
                    put("senderName", _nickname.value)
                    put("text", clean)
                    put("ts", nowMs)
                }
            )
            val updatedMsgs = (st.messages.filterNot { it.id == msgId } + localMsg).sortedBy { it.timestampMs }.takeLast(80)
            _state.value = st.copy(messages = updatedMsgs)
        }
        if (clean.length <= 6 && clean.none { it.isLetterOrDigit() }) {
            sendFloatingReaction(clean)
        } else if (!isChatTabOpen) {
            showBanner("${_nickname.value}: $clean")
        }
        scope.launch {
            try {
                val msgBody = JSONObject().apply {
                    put("senderId", clientId)
                    put("senderName", _nickname.value)
                    put("text", clean)
                    put("ts", JSONObject().put(".sv", "timestamp"))
                }
                executeJson("PUT", "$DB_BASE_URL/rooms/$code/messages/$msgId.json", msgBody)
                val patch = JSONObject().apply {
                    put("lastChatText", clean.take(90))
                    put("lastChatSender", _nickname.value)
                    put("lastChatBy", clientId)
                    put("lastChatTs", JSONObject().put(".sv", "timestamp"))
                }
                executeJson("PATCH", "$DB_BASE_URL/rooms/$code.json", patch)
            } catch (_: Throwable) {
            }
        }
    }

    fun sendFloatingReaction(emoji: String) {
        val st = _state.value
        val clean = emoji.trim().take(8)
        if (!st.isActive || clean.isBlank()) return
        val code = st.roomCode
        val rid = "r_${System.currentTimeMillis()}_${generateToken(4)}"
        seenReactionIds.add(rid)
        spawnLocalReaction(rid, clean, _nickname.value)
        scope.launch {
            try {
                val body = JSONObject().apply {
                    put("emoji", clean)
                    put("senderId", clientId)
                    put("senderName", _nickname.value)
                    put("ts", JSONObject().put(".sv", "timestamp"))
                }
                executeJson("PUT", "$DB_BASE_URL/rooms/$code/reactions/$rid.json", body)
            } catch (_: Throwable) {
            }
        }
    }

    private fun spawnLocalReaction(id: String, emoji: String, senderName: String) {
        val lane = 0.14f + (random.nextInt(72) / 100f)
        val item = WatchPartyFloatingReaction(id, emoji, senderName, System.currentTimeMillis(), lane)
        _floatingReactions.value = (_floatingReactions.value + item).takeLast(14)
        scope.launch {
            delay(2_900L)
            _floatingReactions.value = _floatingReactions.value.filterNot { it.id == id }
        }
    }

    fun addToRoomQueue(video: VideoCardItem): Boolean {
        val st = _state.value
        if (!st.isActive) return false
        val vid = InnerTubeFallback.extractVideoId(video.url) ?: return false
        if (st.queue.any { it.videoId == vid }) return false
        val code = st.roomCode
        val nowMs = estimatedServerNowMs()
        val qid = "q_${nowMs}_${generateToken(4)}"
        val url = "https://www.youtube.com/watch?v=$vid"
        val thumb = video.thumbnailUrl ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
        val newItem = WatchPartyQueueItem(qid, vid, url, video.title.take(120), video.channel.take(60), thumb, _nickname.value, nowMs)
        synchronized(this) {
            val qObj = roomJsonCache.optJSONObject("queue") ?: JSONObject().also { roomJsonCache.put("queue", it) }
            qObj.put(qid, JSONObject().apply {
                put("videoId", vid)
                put("videoUrl", url)
                put("title", newItem.title)
                put("channel", newItem.channel)
                put("thumbnailUrl", thumb)
                put("addedBy", _nickname.value)
                put("addedAtMs", nowMs)
            })
            _state.value = _state.value.copy(queue = (_state.value.queue + newItem).take(30))
        }
        showBanner("В очередь комнаты: ${newItem.title.take(36)}")
        scope.launch {
            try {
                val body = JSONObject().apply {
                    put("videoId", vid)
                    put("videoUrl", url)
                    put("title", newItem.title)
                    put("channel", newItem.channel)
                    put("thumbnailUrl", thumb)
                    put("addedBy", _nickname.value)
                    put("addedAtMs", JSONObject().put(".sv", "timestamp"))
                }
                executeJson("PUT", "$DB_BASE_URL/rooms/$code/queue/$qid.json", body)
            } catch (_: Throwable) {
            }
        }
        return true
    }

    fun removeFromRoomQueue(itemId: String) {
        val st = _state.value
        if (!st.isActive || itemId.isBlank()) return
        val code = st.roomCode
        synchronized(this) {
            roomJsonCache.optJSONObject("queue")?.remove(itemId)
            _state.value = _state.value.copy(queue = _state.value.queue.filterNot { it.id == itemId })
        }
        scope.launch {
            try {
                val req = Request.Builder().url("$DB_BASE_URL/rooms/$code/queue/$itemId.json").delete().build()
                apiClient.newCall(req).execute().close()
            } catch (_: Throwable) {
            }
        }
    }

    fun playFromRoomQueue(item: WatchPartyQueueItem) {
        if (!canControl()) return
        removeFromRoomQueue(item.id)
        val card = VideoCardItem(
            id = item.videoUrl,
            url = item.videoUrl,
            title = item.title,
            channel = item.channel,
            avatarUrl = null,
            thumbnailUrl = item.thumbnailUrl,
            durationText = "",
            metaText = "ОЧЕРЕДЬ КОМНАТЫ",
            isLive = false
        )
        pushVideoChange(card)
    }

    fun popNextFromRoomQueue(): VideoCardItem? {
        val st = _state.value
        if (!st.isActive || !canControl(st) || st.queue.isEmpty()) return null
        val first = st.queue.first()
        removeFromRoomQueue(first.id)
        return VideoCardItem(
            id = first.videoUrl,
            url = first.videoUrl,
            title = first.title,
            channel = first.channel,
            avatarUrl = null,
            thumbnailUrl = first.thumbnailUrl,
            durationText = "",
            metaText = "ОЧЕРЕДЬ КОМНАТЫ",
            isLive = false
        )
    }

    private fun startLoops(code: String) {
        sseJob?.cancel()
        heartbeatJob?.cancel()
        sseJob = scope.launch {
            while (isActive && _state.value.isActive && _state.value.roomCode == code) {
                try {
                    listenSseOnce(code)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    if (_state.value.roomCode == code && _state.value.isActive) {
                        _state.value = _state.value.copy(isConnected = false)
                    }
                }
                delay(800L)
            }
        }
        heartbeatJob = scope.launch {
            while (isActive && _state.value.isActive && _state.value.roomCode == code) {
                delay(20_000L)
                if (_state.value.isActive && _state.value.roomCode == code) {
                    try { sendMemberHeartbeat(code) } catch (_: Throwable) {}
                }
            }
        }
    }

    private fun listenSseOnce(code: String) {
        val req = Request.Builder()
            .url("$DB_BASE_URL/rooms/$code.json")
            .header("Accept", "text/event-stream")
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        val call = sseClient.newCall(req)
        activeSseCall = call
        call.execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("SSE HTTP ${resp.code}")
            if (_state.value.roomCode == code && _state.value.isActive) {
                _state.value = _state.value.copy(isConnecting = false, isConnected = true, errorText = null)
            }
            val body = resp.body ?: return
            BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { br ->
                var eventName = ""
                val dataBuf = StringBuilder()
                while (true) {
                    val line = br.readLine() ?: break
                    when {
                        line.startsWith("event:") -> eventName = line.substringAfter("event:").trim()
                        line.startsWith("data:") -> {
                            if (dataBuf.isNotEmpty()) dataBuf.append("\n")
                            dataBuf.append(line.substringAfter("data:").trim())
                        }
                        line.isEmpty() -> {
                            if (eventName.isNotEmpty()) {
                                handleSseEvent(code, eventName, dataBuf.toString())
                                eventName = ""
                                dataBuf.setLength(0)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun handleSseEvent(code: String, eventName: String, rawData: String) {
        if (_state.value.roomCode != code || !_state.value.isActive) return
        if (eventName == "keep-alive" || rawData.isBlank() || rawData == "null") return
        if (eventName != "put" && eventName != "patch") return
        try {
            val envelope = JSONObject(rawData)
            val path = envelope.optString("path", "/")
            val data = envelope.opt("data")
            synchronized(this) {
                if (path == "/") {
                    if (data == null || data == JSONObject.NULL) return
                    if (data is JSONObject) {
                        if (eventName == "put") {
                            roomJsonCache = data
                        } else {
                            mergeJson(roomJsonCache, data)
                        }
                    }
                } else {
                    applyPathUpdate(roomJsonCache, path, data, isPatch = eventName == "patch")
                }
                publishStateFromJson(code, roomJsonCache, emitToast = true)
            }
        } catch (_: Throwable) {
        }
    }

    private fun applyPathUpdate(root: JSONObject, path: String, value: Any?, isPatch: Boolean) {
        val segments = path.split("/").filter { it.isNotBlank() }
        if (segments.isEmpty()) return
        var cur = root
        for (i in 0 until segments.lastIndex) {
            val seg = segments[i]
            val next = cur.optJSONObject(seg) ?: JSONObject().also { cur.put(seg, it) }
            cur = next
        }
        val leaf = segments.last()
        if (value == null || value == JSONObject.NULL) {
            cur.remove(leaf)
        } else if (isPatch && value is JSONObject) {
            val existing = cur.optJSONObject(leaf) ?: JSONObject().also { cur.put(leaf, it) }
            mergeJson(existing, value)
        } else {
            cur.put(leaf, value)
        }
    }

    private fun mergeJson(target: JSONObject, patch: JSONObject) {
        val keys = patch.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = patch.opt(k)
            if (v == null || v == JSONObject.NULL) {
                target.remove(k)
            } else {
                target.put(k, v)
            }
        }
    }

    private fun publishStateFromJson(code: String, json: JSONObject, emitToast: Boolean) {
        val prev = _state.value
        val vid = json.optString("videoId", prev.videoId).trim()
        val vUrl = json.optString("videoUrl", if (vid.length == 11) "https://www.youtube.com/watch?v=$vid" else prev.videoUrl)
        val title = json.optString("title", prev.title)
        val channel = json.optString("channel", prev.channel)
        val thumb = json.optString("thumbnailUrl", prev.thumbnailUrl)
        val isPlaying = json.optBoolean("isPlaying", prev.isPlaying)
        val posSec = json.optDouble("positionSec", prev.positionSec.toDouble()).toFloat().coerceAtLeast(0f)
        val rate = json.optDouble("playbackRate", prev.playbackRate.toDouble()).toFloat().coerceIn(0.25f, 3f)
        val updatedAt = json.optLong("updatedAtMs", prev.updatedAtMs)
        val updatedBy = json.optString("updatedBy", "")
        val updatedByName = json.optString("updatedByName", "Участник")
        val lastAction = json.optString("lastAction", "")
        val hostId = json.optString("hostId", "")
        val hostOnly = json.optBoolean("hostOnly", false)
        val seq = json.optLong("seq", prev.seq)
        val chatText = json.optString("lastChatText", "")
        val chatSender = json.optString("lastChatSender", "")
        val chatBy = json.optString("lastChatBy", "")
        val chatTs = json.optLong("lastChatTs", 0L)

        val nowServer = estimatedServerNowMs()
        val membersObj = json.optJSONObject("members")
        val names = ArrayList<String>()
        if (membersObj != null) {
            val mKeys = membersObj.keys()
            while (mKeys.hasNext()) {
                val mk = mKeys.next()
                val mo = membersObj.optJSONObject(mk) ?: continue
                val seen = mo.optLong("lastSeenMs", 0L)
                if (mk == clientId || seen <= 0L || kotlin.math.abs(nowServer - seen) < 70_000L) {
                    names.add(mo.optString("name", "Зритель").ifBlank { "Зритель" })
                }
            }
        }
        if (names.isEmpty()) names.add(_nickname.value)

        val msgsObj = json.optJSONObject("messages")
        val parsedMsgs = ArrayList<WatchPartyChatMessage>()
        if (msgsObj != null) {
            val mKeys = msgsObj.keys()
            while (mKeys.hasNext()) {
                val mk = mKeys.next()
                val mo = msgsObj.optJSONObject(mk) ?: continue
                val txt = mo.optString("text", "").trim()
                if (txt.isBlank()) continue
                parsedMsgs.add(
                    WatchPartyChatMessage(
                        id = mk,
                        senderId = mo.optString("senderId", ""),
                        senderName = mo.optString("senderName", "Зритель").ifBlank { "Зритель" },
                        text = txt,
                        timestampMs = mo.optLong("ts", 0L)
                    )
                )
            }
        }
        val sortedMsgs = parsedMsgs.sortedBy { it.timestampMs }.takeLast(80)
        val prevMsgIds = prev.messages.map { it.id }.toHashSet()
        val newlyArrivedForeign = if (emitToast) {
            sortedMsgs.count { it.senderId != clientId && !prevMsgIds.contains(it.id) }
        } else {
            0
        }
        val nextUnread = if (isChatTabOpen) 0 else (prev.unreadChatCount + newlyArrivedForeign).coerceAtMost(99)

        val queueObj = json.optJSONObject("queue")
        val parsedQueue = ArrayList<WatchPartyQueueItem>()
        if (queueObj != null) {
            val qKeys = queueObj.keys()
            while (qKeys.hasNext()) {
                val qk = qKeys.next()
                val qo = queueObj.optJSONObject(qk) ?: continue
                val qVid = qo.optString("videoId", "").trim()
                if (qVid.length != 11) continue
                parsedQueue.add(
                    WatchPartyQueueItem(
                        id = qk,
                        videoId = qVid,
                        videoUrl = qo.optString("videoUrl", "https://www.youtube.com/watch?v=$qVid"),
                        title = qo.optString("title", "Видео").ifBlank { "Видео" },
                        channel = qo.optString("channel", "YouTube").ifBlank { "YouTube" },
                        thumbnailUrl = qo.optString("thumbnailUrl", "https://i.ytimg.com/vi/$qVid/hqdefault.jpg"),
                        addedBy = qo.optString("addedBy", "Зритель").ifBlank { "Зритель" },
                        addedAtMs = qo.optLong("addedAtMs", 0L)
                    )
                )
            }
        }
        val sortedQueue = parsedQueue.sortedBy { it.addedAtMs }.take(30)

        val reactObj = json.optJSONObject("reactions")
        if (reactObj != null) {
            val rKeys = reactObj.keys()
            while (rKeys.hasNext()) {
                val rk = rKeys.next()
                val ro = reactObj.optJSONObject(rk) ?: continue
                if (!seenReactionIds.add(rk)) continue
                if (!emitToast) continue
                val rSender = ro.optString("senderId", "")
                val rEmoji = ro.optString("emoji", "").trim()
                val rTs = ro.optLong("ts", 0L)
                if (rEmoji.isNotBlank() && rSender != clientId && (rTs <= 0L || kotlin.math.abs(nowServer - rTs) < 20_000L)) {
                    spawnLocalReaction(rk, rEmoji, ro.optString("senderName", "").trim())
                }
            }
        }

        val next = WatchPartyRoomState(
            roomCode = code,
            isActive = true,
            isConnecting = false,
            isConnected = true,
            isHost = hostId == clientId || (hostId.isBlank() && prev.isHost),
            hostOnly = hostOnly,
            videoId = vid,
            videoUrl = vUrl,
            title = title,
            channel = channel,
            thumbnailUrl = thumb,
            isPlaying = isPlaying,
            positionSec = posSec,
            playbackRate = rate,
            updatedAtMs = updatedAt,
            updatedBy = updatedBy,
            updatedByName = updatedByName,
            lastAction = lastAction,
            seq = seq,
            memberCount = names.size.coerceAtLeast(1),
            memberNames = names,
            messages = sortedMsgs,
            queue = sortedQueue,
            unreadChatCount = nextUnread,
            lastChatText = chatText,
            lastChatSender = chatSender,
            lastChatTs = chatTs,
            errorText = null
        )
        _state.value = next

        if (emitToast) {
            if (chatTs > prev.lastChatTs && chatText.isNotBlank() && chatBy != clientId && !isChatTabOpen) {
                showBanner("$chatSender: $chatText", 3_600L)
            } else if (seq > prev.seq && updatedBy.isNotBlank() && updatedBy != clientId) {
                val actionMsg = when (lastAction) {
                    "pause" -> "$updatedByName: ПАУЗА (${YouTubeRepository.formatDuration(posSec.toLong())})"
                    "play" -> "$updatedByName: ПУСК (${YouTubeRepository.formatDuration(posSec.toLong())})"
                    "seek" -> "$updatedByName -> ${YouTubeRepository.formatDuration(posSec.toLong())}"
                    "rate" -> "$updatedByName: скорость ${rate}x"
                    "video" -> "$updatedByName включил новое видео"
                    else -> null
                }
                if (actionMsg != null) showBanner(actionMsg, 2_400L)
            }
        }
    }

    private fun sendMemberHeartbeat(code: String) {
        val body = JSONObject().apply {
            put("name", _nickname.value)
            put("lastSeenMs", JSONObject().put(".sv", "timestamp"))
        }
        val reqStart = System.currentTimeMillis()
        val resp = executeJson("PUT", "$DB_BASE_URL/rooms/$code/members/$clientId.json", body)
        calibrateClock(resp.optLong("lastSeenMs", 0L), reqStart, System.currentTimeMillis())
    }

    private fun calibrateClock(serverMs: Long, reqStartMs: Long, reqEndMs: Long) {
        if (serverMs > 1_700_000_000_000L) {
            val rtt = (reqEndMs - reqStartMs).coerceAtLeast(1L)
            val best = bestClockRttMs.get()
            val localMid = (reqStartMs + reqEndMs) / 2L
            val sampleOffset = serverMs - localMid
            if (best == Long.MAX_VALUE || rtt <= best + 120L) {
                if (rtt < best) bestClockRttMs.set(rtt)
                clockOffsetMs.set(sampleOffset)
            } else {
                val prev = clockOffsetMs.get()
                clockOffsetMs.set(((prev * 3L) + sampleOffset) / 4L)
            }
        }
    }

    private fun executeJson(method: String, url: String, body: JSONObject): JSONObject {
        val reqBody = body.toString().toRequestBody(JSON_MEDIA)
        val req = Request.Builder()
            .url(url)
            .method(method, reqBody)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .build()
        apiClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty().trim()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Firebase HTTP ${resp.code}")
            }
            return if (raw.startsWith("{")) JSONObject(raw) else JSONObject()
        }
    }

    private fun generateToken(len: Int): String {
        val sb = StringBuilder(len)
        for (i in 0 until len) {
            sb.append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
        }
        return sb.toString()
    }
}
