package com.example.network

import com.example.model.ChatMessage
import com.example.model.ConnectionStatus
import com.example.model.GameId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID

class LocalMultiplayerManager {
    companion object {
        const val PORT = 45678
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var serverSocket: ServerSocket? = null
    private var activeSocket: Socket? = null
    private var writer: BufferedWriter? = null
    private var listenerJob: Job? = null
    private val writeLock = Any()

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Idle)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _incomingGameEvents = MutableSharedFlow<JSONObject>(extraBufferCapacity = 64)
    val incomingGameEvents: SharedFlow<JSONObject> = _incomingGameEvents.asSharedFlow()

    private val _incomingChatMessages = MutableSharedFlow<ChatMessage>(extraBufferCapacity = 32)
    val incomingChatMessages: SharedFlow<ChatMessage> = _incomingChatMessages.asSharedFlow()

    private val _startGameSignals = MutableSharedFlow<GameId>(extraBufferCapacity = 8)
    val startGameSignals: SharedFlow<GameId> = _startGameSignals.asSharedFlow()

    private val _rematchSignals = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val rematchSignals: SharedFlow<Unit> = _rematchSignals.asSharedFlow()

    private var localName: String = "Qurilma"
    private var peerName: String = "Doʻst"
    private var isHostRole: Boolean = false

    fun startHosting(ipAddress: String, hostName: String, gameId: GameId) {
        closeConnection()
        localName = hostName
        isHostRole = true
        _connectionStatus.value = ConnectionStatus.Listening(ipAddress)

        listenerJob = scope.launch {
            try {
                val ss = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(PORT))
                }
                serverSocket = ss
                val clientSocket = ss.accept()
                activeSocket = clientSocket
                clientSocket.tcpNoDelay = true
                setupStreamsAndRead(clientSocket, expectedGameId = gameId, isHost = true)
            } catch (e: Exception) {
                if (_connectionStatus.value !is ConnectionStatus.Idle) {
                    _connectionStatus.value =
                        ConnectionStatus.Error("Server xatoligi: ${e.localizedMessage ?: "ulanish uzildi"}")
                }
            }
        }
    }

    fun connectToHost(targetIp: String, clientName: String, gameId: GameId) {
        closeConnection()
        localName = clientName
        isHostRole = false
        val cleanIp = targetIp.trim()
        _connectionStatus.value = ConnectionStatus.Searching(cleanIp)

        listenerJob = scope.launch {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(cleanIp, PORT), 6000)
                socket.tcpNoDelay = true
                activeSocket = socket
                writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))

                val hello = JSONObject().apply {
                    put("type", "HELLO")
                    put("name", clientName)
                    put("gameId", gameId.name)
                }
                sendRawJson(hello)

                setupStreamsAndRead(socket, expectedGameId = gameId, isHost = false)
            } catch (_: Exception) {
                _connectionStatus.value =
                    ConnectionStatus.Error("Ulanib boʻlmadi. IP manzilni va Hotspot yoqilganini tekshiring.")
            }
        }
    }

    private suspend fun setupStreamsAndRead(
        socket: Socket,
        expectedGameId: GameId,
        isHost: Boolean
    ) {
        if (writer == null) {
            writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
        }
        val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))

        while (true) {
            val line = reader.readLine() ?: break
            if (line.isBlank()) continue
            val obj = try {
                JSONObject(line)
            } catch (_: Exception) {
                continue
            }
            when (obj.optString("type")) {
                "HELLO" -> {
                    peerName = obj.optString("name", "Mehmon")
                    val welcome = JSONObject().apply {
                        put("type", "WELCOME")
                        put("name", localName)
                        put("gameId", expectedGameId.name)
                    }
                    sendRawJson(welcome)
                    val hostIp = (connectionStatus.value as? ConnectionStatus.Listening)?.ipAddress ?: ""
                    _connectionStatus.value = ConnectionStatus.ClientConnected(hostIp, peerName)
                }
                "WELCOME" -> {
                    peerName = obj.optString("name", "Host")
                    val targetIp = (connectionStatus.value as? ConnectionStatus.Searching)?.targetIp ?: ""
                    _connectionStatus.value = ConnectionStatus.ConnectedWaitingHost(peerName, targetIp)
                }
                "START_GAME" -> {
                    val gameName = obj.optString("gameId", expectedGameId.name)
                    val parsedGame = runCatching { GameId.valueOf(gameName) }.getOrDefault(expectedGameId)
                    _connectionStatus.value = ConnectionStatus.InGame(peerName, isHost)
                    _startGameSignals.emit(parsedGame)
                }
                "GAME_EVENT" -> {
                    val payload = obj.optJSONObject("payload") ?: JSONObject()
                    _incomingGameEvents.emit(payload)
                }
                "REMATCH" -> {
                    _rematchSignals.emit(Unit)
                }
                "CHAT_TEXT" -> {
                    val sender = obj.optString("sender", peerName)
                    val text = obj.optString("text", "")
                    if (text.isNotEmpty()) {
                        _incomingChatMessages.emit(
                            ChatMessage(
                                id = UUID.randomUUID().toString(),
                                senderName = sender,
                                isFromMe = false,
                                timestampMs = System.currentTimeMillis(),
                                text = text
                            )
                        )
                    }
                }
                "CHAT_VOICE" -> {
                    val sender = obj.optString("sender", peerName)
                    val audio = obj.optString("audio", "")
                    val durationMs = obj.optLong("durationMs", 1000L)
                    if (audio.isNotEmpty()) {
                        _incomingChatMessages.emit(
                            ChatMessage(
                                id = UUID.randomUUID().toString(),
                                senderName = sender,
                                isFromMe = false,
                                timestampMs = System.currentTimeMillis(),
                                voiceBase64 = audio,
                                voiceDurationMs = durationMs
                            )
                        )
                    }
                }
            }
        }

        if (_connectionStatus.value !is ConnectionStatus.Idle) {
            _connectionStatus.value = ConnectionStatus.Error("Ikkinchi qurilma bilan aloqa uzildi.")
        }
    }

    fun hostLaunchGame(gameId: GameId) {
        val msg = JSONObject().apply {
            put("type", "START_GAME")
            put("gameId", gameId.name)
        }
        _connectionStatus.value = ConnectionStatus.InGame(peerName, isHost = true)
        scope.launch {
            sendRawJson(msg)
            _startGameSignals.emit(gameId)
        }
    }

    fun sendGameEvent(payload: JSONObject) {
        val msg = JSONObject().apply {
            put("type", "GAME_EVENT")
            put("payload", payload)
        }
        scope.launch { sendRawJson(msg) }
    }

    fun sendRematch() {
        val msg = JSONObject().apply {
            put("type", "REMATCH")
        }
        scope.launch { sendRawJson(msg) }
    }

    fun sendTextChat(text: String) {
        val msg = JSONObject().apply {
            put("type", "CHAT_TEXT")
            put("sender", localName)
            put("text", text)
        }
        scope.launch { sendRawJson(msg) }
    }

    fun sendVoiceChat(audioBase64: String, durationMs: Long) {
        val msg = JSONObject().apply {
            put("type", "CHAT_VOICE")
            put("sender", localName)
            put("durationMs", durationMs)
            put("audio", audioBase64)
        }
        scope.launch { sendRawJson(msg) }
    }

    private fun sendRawJson(json: JSONObject) {
        try {
            synchronized(writeLock) {
                val w = writer ?: return
                w.write(json.toString())
                w.write("\n")
                w.flush()
            }
        } catch (_: Exception) {
        }
    }

    fun getPeerDisplayName(): String = peerName

    fun closeConnection() {
        _connectionStatus.value = ConnectionStatus.Idle
        listenerJob?.cancel()
        listenerJob = null
        try {
            writer?.close()
        } catch (_: Exception) {
        }
        writer = null
        try {
            activeSocket?.close()
        } catch (_: Exception) {
        }
        activeSocket = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
    }
}
