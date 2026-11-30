package com.example.model

enum class PlayMode {
    BOT,
    WIFI
}

enum class WifiRole {
    HOST,
    CLIENT
}

sealed interface AppScreen {
    data object Home : AppScreen
    data class ModeSelect(val gameId: GameId) : AppScreen
    data class WifiRoleSelect(val gameId: GameId) : AppScreen
    data class HostLobby(val gameId: GameId) : AppScreen
    data class ClientJoin(val gameId: GameId) : AppScreen
    data class ClientWaiting(val gameId: GameId, val hostName: String) : AppScreen
    data class GameArena(
        val gameId: GameId,
        val playMode: PlayMode,
        val isHost: Boolean
    ) : AppScreen
}

data class HotspotStatus(
    val isHotspotOn: Boolean,
    val hotspotIp: String?,
    val wifiClientIp: String?,
    val suggestedGatewayIp: String?,
    val interfaceName: String?
)

sealed interface ConnectionStatus {
    data object Idle : ConnectionStatus
    data object WaitingForHotspot : ConnectionStatus
    data class Listening(val ipAddress: String) : ConnectionStatus
    data class ClientConnected(val ipAddress: String, val peerName: String) : ConnectionStatus
    data class Searching(val targetIp: String) : ConnectionStatus
    data class ConnectedWaitingHost(val hostName: String, val targetIp: String) : ConnectionStatus
    data class InGame(val peerName: String, val isHost: Boolean) : ConnectionStatus
    data class Error(val messageUz: String) : ConnectionStatus
}

data class ChatMessage(
    val id: String,
    val senderName: String,
    val isFromMe: Boolean,
    val timestampMs: Long,
    val text: String? = null,
    val voiceBase64: String? = null,
    val voiceDurationMs: Long = 0L
)
