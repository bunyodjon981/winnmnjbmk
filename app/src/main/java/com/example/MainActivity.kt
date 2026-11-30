package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.model.PlayMode
import com.example.ui.screens.ClientJoinScreen
import com.example.ui.screens.ClientWaitingScreen
import com.example.ui.screens.GameArenaScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HostLobbyScreen
import com.example.ui.screens.ModeSelectScreen
import com.example.ui.screens.WifiRoleSelectScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                DostArenaRoot()
            }
        }
    }
}

@Composable
fun DostArenaRoot(vm: ArenaViewModel = viewModel()) {
    val screen by vm.currentScreen.collectAsStateWithLifecycle()
    val deviceName by vm.deviceName.collectAsStateWithLifecycle()
    val hotspotStatus by vm.hotspotStatus.collectAsStateWithLifecycle()
    val connectionStatus by vm.connectionStatus.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val unreadChat by vm.unreadChatCount.collectAsStateWithLifecycle()
    val isChatOpen by vm.isChatOpen.collectAsStateWithLifecycle()
    val isRecordingVoice by vm.isRecordingVoice.collectAsStateWithLifecycle()
    val playingVoiceId by vm.playingVoiceId.collectAsStateWithLifecycle()
    val autoPlayVoice by vm.autoPlayVoice.collectAsStateWithLifecycle()
    val p1Score by vm.p1Score.collectAsStateWithLifecycle()
    val p2Score by vm.p2Score.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = screen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screenTransition"
    ) { current ->
        when (current) {
            is AppScreen.Home -> {
                HomeScreen(
                    deviceName = deviceName,
                    onUpdateDeviceName = vm::updateDeviceName,
                    onSelectGame = vm::openGameModeSelect
                )
            }
            is AppScreen.ModeSelect -> {
                ModeSelectScreen(
                    gameId = current.gameId,
                    onBack = vm::navigateBack,
                    onPlayBot = { vm.startBotGame(current.gameId) },
                    onPlayWifi = { vm.openWifiRoleSelect(current.gameId) }
                )
            }
            is AppScreen.WifiRoleSelect -> {
                WifiRoleSelectScreen(
                    gameId = current.gameId,
                    onBack = vm::navigateBack,
                    onChooseWifiClient = { vm.openClientJoin(current.gameId) },
                    onChooseHotspotHost = { vm.openHostLobby(current.gameId) }
                )
            }
            is AppScreen.HostLobby -> {
                HostLobbyScreen(
                    gameId = current.gameId,
                    hotspotStatus = hotspotStatus,
                    connectionStatus = connectionStatus,
                    onBack = vm::navigateBack,
                    onRefreshHotspot = vm::refreshHotspotStatusOnce,
                    onOpenHotspotSettings = vm::openSystemHotspotSettings,
                    onForceHostFallback = { vm.forceHostOnAvailableIp(current.gameId) },
                    onStartGame = { vm.hostLaunchGame(current.gameId) }
                )
            }
            is AppScreen.ClientJoin -> {
                ClientJoinScreen(
                    gameId = current.gameId,
                    suggestedGatewayIp = hotspotStatus.suggestedGatewayIp,
                    connectionStatus = connectionStatus,
                    onBack = vm::navigateBack,
                    onSearchAndConnect = { ip -> vm.connectToHostIp(ip, current.gameId) }
                )
            }
            is AppScreen.ClientWaiting -> {
                ClientWaitingScreen(
                    gameId = current.gameId,
                    hostName = current.hostName,
                    onBack = vm::navigateBack
                )
            }
            is AppScreen.GameArena -> {
                val isBot = current.playMode == PlayMode.BOT
                GameArenaScreen(
                    gameId = current.gameId,
                    playMode = current.playMode,
                    isHost = current.isHost,
                    myName = deviceName,
                    peerName = vm.multiplayer.getPeerDisplayName(),
                    p1Score = p1Score,
                    p2Score = p2Score,
                    connectionStatus = connectionStatus,
                    chatMessages = chatMessages,
                    unreadChatCount = unreadChat,
                    isChatOpen = isChatOpen,
                    isRecordingVoice = isRecordingVoice,
                    playingVoiceId = playingVoiceId,
                    autoPlayVoice = autoPlayVoice,
                    incomingMoves = vm.multiplayer.incomingGameEvents,
                    rematchSignals = vm.mergedRematchSignals,
                    onBack = vm::navigateBack,
                    onRematch = { vm.triggerRematch(isBot) },
                    onSendMove = vm::sendGameMove,
                    onRoundFinished = vm::recordRoundResult,
                    onOpenChat = vm::openChat,
                    onToggleAutoPlayVoice = vm::toggleAutoPlayVoice,
                    onSendTextChat = { text -> vm.sendTextChat(text, isBot) },
                    onStartVoiceRecord = vm::startVoiceRecording,
                    onStopAndSendVoiceRecord = { vm.stopAndSendVoiceRecording(isBot) },
                    onPlayVoice = vm::playOrStopVoice
                )
            }
        }
    }
}
