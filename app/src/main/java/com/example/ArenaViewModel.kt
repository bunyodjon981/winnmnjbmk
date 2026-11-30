package com.example

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceRecorderPlayer
import com.example.model.AppScreen
import com.example.model.ChatMessage
import com.example.model.ConnectionStatus
import com.example.model.GameId
import com.example.model.HotspotStatus
import com.example.model.PlayMode
import com.example.network.HotspotDetector
import com.example.network.LocalMultiplayerManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

class ArenaViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("dost_arena_prefs", Context.MODE_PRIVATE)
    val multiplayer = LocalMultiplayerManager()
    val voicePlayer = VoiceRecorderPlayer()

    private val defaultDeviceName = Build.MODEL
        ?.takeIf { it.isNotBlank() }
        ?.replaceFirstChar { it.uppercase() }
        ?: "Android Qurilma"

    private val _deviceName = MutableStateFlow(
        prefs.getString("device_name", defaultDeviceName) ?: defaultDeviceName
    )
    val deviceName: StateFlow<String> = _deviceName.asStateFlow()

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _hotspotStatus = MutableStateFlow(
        HotspotDetector.inspectHotspotStatus(application)
    )
    val hotspotStatus: StateFlow<HotspotStatus> = _hotspotStatus.asStateFlow()

    val connectionStatus: StateFlow<ConnectionStatus> = multiplayer.connectionStatus
    val isRecordingVoice: StateFlow<Boolean> = voicePlayer.isRecording
    val playingVoiceId: StateFlow<String?> = voicePlayer.playingMessageId

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _unreadChatCount = MutableStateFlow(0)
    val unreadChatCount: StateFlow<Int> = _unreadChatCount.asStateFlow()

    private val _isChatOpen = MutableStateFlow(false)
    val isChatOpen: StateFlow<Boolean> = _isChatOpen.asStateFlow()

    private val _autoPlayVoice = MutableStateFlow(true)
    val autoPlayVoice: StateFlow<Boolean> = _autoPlayVoice.asStateFlow()

    private val _p1Score = MutableStateFlow(0)
    val p1Score: StateFlow<Int> = _p1Score.asStateFlow()

    private val _p2Score = MutableStateFlow(0)
    val p2Score: StateFlow<Int> = _p2Score.asStateFlow()

    private val _localRematchTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val mergedRematchSignals: SharedFlow<Unit> = _localRematchTrigger.asSharedFlow()

    private var hotspotPollJob: Job? = null
    private var activeLobbyGameId: GameId? = null

    init {
        viewModelScope.launch {
            multiplayer.startGameSignals.collect { gameId ->
                val isHost = multiplayer.connectionStatus.value.let {
                    it is ConnectionStatus.InGame && it.isHost
                }
                _p1Score.value = 0
                _p2Score.value = 0
                _chatMessages.value = emptyList()
                _unreadChatCount.value = 0
                _currentScreen.value = AppScreen.GameArena(
                    gameId = gameId,
                    playMode = PlayMode.WIFI,
                    isHost = isHost
                )
            }
        }

        viewModelScope.launch {
            multiplayer.connectionStatus.collect { status ->
                val screen = _currentScreen.value
                if (status is ConnectionStatus.ConnectedWaitingHost && screen is AppScreen.ClientJoin) {
                    _currentScreen.value = AppScreen.ClientWaiting(screen.gameId, status.hostName)
                }
            }
        }

        viewModelScope.launch {
            multiplayer.incomingChatMessages.collect { msg ->
                _chatMessages.value = _chatMessages.value + msg
                if (!_isChatOpen.value) {
                    _unreadChatCount.value = _unreadChatCount.value + 1
                }
                if (msg.voiceBase64 != null && _autoPlayVoice.value) {
                    voicePlayer.playVoice(msg.id, msg.voiceBase64)
                }
            }
        }

        viewModelScope.launch {
            multiplayer.rematchSignals.collect {
                _localRematchTrigger.emit(Unit)
            }
        }
    }

    fun updateDeviceName(newName: String) {
        val cleaned = newName.trim().take(24)
        if (cleaned.isNotEmpty()) {
            _deviceName.value = cleaned
            prefs.edit().putString("device_name", cleaned).apply()
        }
    }

    fun openGameModeSelect(gameId: GameId) {
        _currentScreen.value = AppScreen.ModeSelect(gameId)
    }

    fun startBotGame(gameId: GameId) {
        multiplayer.closeConnection()
        _p1Score.value = 0
        _p2Score.value = 0
        _chatMessages.value = emptyList()
        _unreadChatCount.value = 0
        _currentScreen.value = AppScreen.GameArena(
            gameId = gameId,
            playMode = PlayMode.BOT,
            isHost = true
        )
    }

    fun openWifiRoleSelect(gameId: GameId) {
        multiplayer.closeConnection()
        _currentScreen.value = AppScreen.WifiRoleSelect(gameId)
    }

    fun openHostLobby(gameId: GameId) {
        activeLobbyGameId = gameId
        _currentScreen.value = AppScreen.HostLobby(gameId)
        startHotspotMonitoring(gameId)
    }

    fun openClientJoin(gameId: GameId) {
        stopHotspotMonitoring()
        multiplayer.closeConnection()
        refreshHotspotStatusOnce()
        _currentScreen.value = AppScreen.ClientJoin(gameId)
    }

    fun refreshHotspotStatusOnce() {
        viewModelScope.launch(Dispatchers.IO) {
            val status = HotspotDetector.inspectHotspotStatus(getApplication())
            _hotspotStatus.value = status
        }
    }

    private fun startHotspotMonitoring(gameId: GameId) {
        stopHotspotMonitoring()
        hotspotPollJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                val status = HotspotDetector.inspectHotspotStatus(getApplication())
                _hotspotStatus.value = status
                val currentConn = multiplayer.connectionStatus.value
                if (status.isHotspotOn && status.hotspotIp != null) {
                    if (currentConn is ConnectionStatus.Idle || currentConn is ConnectionStatus.WaitingForHotspot) {
                        multiplayer.startHosting(status.hotspotIp, _deviceName.value, gameId)
                    }
                } else {
                    if (currentConn is ConnectionStatus.Listening) {
                        multiplayer.closeConnection()
                    }
                }
                delay(1400)
            }
        }
    }

    fun forceHostOnAvailableIp(gameId: GameId) {
        val status = HotspotDetector.inspectHotspotStatus(getApplication())
        val ip = status.hotspotIp ?: status.wifiClientIp ?: return
        _hotspotStatus.value = status.copy(isHotspotOn = true, hotspotIp = ip)
        multiplayer.startHosting(ip, _deviceName.value, gameId)
    }

    private fun stopHotspotMonitoring() {
        hotspotPollJob?.cancel()
        hotspotPollJob = null
    }

    fun openSystemHotspotSettings() {
        HotspotDetector.openHotspotSettings(getApplication())
    }

    fun connectToHostIp(ip: String, gameId: GameId) {
        multiplayer.connectToHost(ip, _deviceName.value, gameId)
    }

    fun hostLaunchGame(gameId: GameId) {
        stopHotspotMonitoring()
        multiplayer.hostLaunchGame(gameId)
    }

    fun sendGameMove(payload: JSONObject) {
        multiplayer.sendGameEvent(payload)
    }

    fun triggerRematch(isBotMode: Boolean) {
        viewModelScope.launch {
            _localRematchTrigger.emit(Unit)
        }
        if (!isBotMode) {
            multiplayer.sendRematch()
        }
    }

    fun recordRoundResult(winnerIndex: Int?) {
        when (winnerIndex) {
            0 -> _p1Score.value = _p1Score.value + 1
            1 -> _p2Score.value = _p2Score.value + 1
        }
    }

    fun openChat(open: Boolean) {
        _isChatOpen.value = open
        if (open) {
            _unreadChatCount.value = 0
        }
    }

    fun toggleAutoPlayVoice() {
        _autoPlayVoice.value = !_autoPlayVoice.value
    }

    fun sendTextChat(text: String, isBotMode: Boolean) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val msg = ChatMessage(
            id = UUID.randomUUID().toString(),
            senderName = _deviceName.value,
            isFromMe = true,
            timestampMs = System.currentTimeMillis(),
            text = trimmed
        )
        _chatMessages.value = _chatMessages.value + msg
        if (!isBotMode) {
            multiplayer.sendTextChat(trimmed)
        } else {
            viewModelScope.launch {
                delay(450)
                val replies = listOf(
                    "Yaxshi yurish! Keling davom etamiz.",
                    "Diqqat qiling, navbatdagi yurish qiziq boʻladi.",
                    "Ajoyib oʻyin boʻlyapti!"
                )
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    senderName = "Bot Raqib",
                    isFromMe = false,
                    timestampMs = System.currentTimeMillis(),
                    text = replies.random()
                )
            }
        }
    }

    fun startVoiceRecording(): Boolean = voicePlayer.startRecording()

    fun stopAndSendVoiceRecording(isBotMode: Boolean) {
        val recorded = voicePlayer.stopRecording() ?: return
        val msg = ChatMessage(
            id = UUID.randomUUID().toString(),
            senderName = _deviceName.value,
            isFromMe = true,
            timestampMs = System.currentTimeMillis(),
            voiceBase64 = recorded.base64Audio,
            voiceDurationMs = recorded.durationMs
        )
        _chatMessages.value = _chatMessages.value + msg
        if (!isBotMode) {
            multiplayer.sendVoiceChat(recorded.base64Audio, recorded.durationMs)
        }
    }

    fun playOrStopVoice(msg: ChatMessage) {
        val b64 = msg.voiceBase64 ?: return
        voicePlayer.playVoice(msg.id, b64)
    }

    fun navigateBack() {
        when (val screen = _currentScreen.value) {
            is AppScreen.Home -> Unit
            is AppScreen.ModeSelect -> _currentScreen.value = AppScreen.Home
            is AppScreen.WifiRoleSelect -> _currentScreen.value = AppScreen.ModeSelect(screen.gameId)
            is AppScreen.HostLobby -> {
                stopHotspotMonitoring()
                multiplayer.closeConnection()
                _currentScreen.value = AppScreen.WifiRoleSelect(screen.gameId)
            }
            is AppScreen.ClientJoin -> {
                multiplayer.closeConnection()
                _currentScreen.value = AppScreen.WifiRoleSelect(screen.gameId)
            }
            is AppScreen.ClientWaiting -> {
                multiplayer.closeConnection()
                _currentScreen.value = AppScreen.ClientJoin(screen.gameId)
            }
            is AppScreen.GameArena -> {
                stopHotspotMonitoring()
                voicePlayer.stopPlayback()
                multiplayer.closeConnection()
                _isChatOpen.value = false
                _currentScreen.value = AppScreen.ModeSelect(screen.gameId)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopHotspotMonitoring()
        voicePlayer.release()
        multiplayer.closeConnection()
    }
}
