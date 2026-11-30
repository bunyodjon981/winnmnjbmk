package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChatMessage
import com.example.model.ConnectionStatus
import com.example.model.GameCatalog
import com.example.model.GameId
import com.example.model.PlayMode
import com.example.ui.components.HoldToTalkMicButton
import com.example.ui.components.InGameChatSheet
import com.example.ui.games.AirHockeyGame
import com.example.ui.games.ArtilleryDuelGame
import com.example.ui.games.BattleshipGame
import com.example.ui.games.CheckersGame
import com.example.ui.games.ChessGame
import com.example.ui.games.ConnectFourGame
import com.example.ui.games.DiceDuelGame
import com.example.ui.games.DominoGame
import com.example.ui.games.DotsAndBoxesGame
import com.example.ui.games.FingerSoccerGame
import com.example.ui.games.GameSessionController
import com.example.ui.games.GomokuGame
import com.example.ui.games.HexGame
import com.example.ui.games.MankalaGame
import com.example.ui.games.MemoryDuelGame
import com.example.ui.games.MinesweeperDuelGame
import com.example.ui.games.NimGame
import com.example.ui.games.ReflexDuelGame
import com.example.ui.games.ReversiGame
import com.example.ui.games.TableTennisGame
import com.example.ui.games.TicTacToeGame
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TerracottaRed
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameArenaScreen(
    gameId: GameId,
    playMode: PlayMode,
    isHost: Boolean,
    myName: String,
    peerName: String,
    p1Score: Int,
    p2Score: Int,
    connectionStatus: ConnectionStatus,
    chatMessages: List<ChatMessage>,
    unreadChatCount: Int,
    isChatOpen: Boolean,
    isRecordingVoice: Boolean,
    playingVoiceId: String?,
    autoPlayVoice: Boolean,
    incomingMoves: SharedFlow<JSONObject>,
    rematchSignals: SharedFlow<Unit>,
    onBack: () -> Unit,
    onRematch: () -> Unit,
    onSendMove: (JSONObject) -> Unit,
    onRoundFinished: (Int?) -> Unit,
    onOpenChat: (Boolean) -> Unit,
    onToggleAutoPlayVoice: () -> Unit,
    onSendTextChat: (String) -> Unit,
    onStartVoiceRecord: () -> Boolean,
    onStopAndSendVoiceRecord: () -> Unit,
    onPlayVoice: (ChatMessage) -> Unit
) {
    BackHandler(onBack = onBack)
    val game = GameCatalog.byId(gameId)
    val isBot = playMode == PlayMode.BOT
    val opponentLabel = if (isBot) "Bot Raqib" else peerName
    val myIdx = if (isBot || isHost) 0 else 1

    val controller = remember(gameId, playMode, isHost, myName, opponentLabel) {
        GameSessionController(
            isBotMode = isBot,
            isHost = isHost,
            myPlayerIndex = myIdx,
            myName = myName,
            opponentName = opponentLabel,
            incomingMoves = incomingMoves,
            rematchSignals = rematchSignals,
            sendMove = onSendMove,
            onRoundFinished = onRoundFinished
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(game.titleUz, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isBot) "Bot bilan oʻyin" else "Wi-Fi • $opponentLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("arena_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Chiqish")
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "$p1Score : $p2Score",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(onClick = onRematch, modifier = Modifier.testTag("arena_rematch_btn")) {
                        Icon(Icons.Default.Refresh, contentDescription = "Qayta boshlash")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilledTonalButton(
                        onClick = { onOpenChat(true) },
                        modifier = Modifier.testTag("open_chat_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadChatCount > 0) {
                                    Badge { Text("$unreadChatCount") }
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Chat")
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (isRecordingVoice) "Yozilmoqda..." else "Chat ($unreadChatCount)")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isRecordingVoice) "Qoʻyib yuboring" else "Bosib gapiring",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isRecordingVoice) TerracottaRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HoldToTalkMicButton(
                            isRecording = isRecordingVoice,
                            onStartRecord = onStartVoiceRecord,
                            onStopAndSend = onStopAndSendVoiceRecord,
                            modifier = Modifier.testTag("hud_mic_btn")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
            ) {
                if (!isBot && connectionStatus is ConnectionStatus.Error) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = connectionStatus.messageUz,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (gameId) {
                        GameId.TIC_TAC_TOE -> TicTacToeGame(controller)
                        GameId.CONNECT_FOUR -> ConnectFourGame(controller)
                        GameId.CHECKERS -> CheckersGame(controller)
                        GameId.CHESS -> ChessGame(controller)
                        GameId.REVERSI -> ReversiGame(controller)
                        GameId.BATTLESHIP -> BattleshipGame(controller)
                        GameId.DOTS_AND_BOXES -> DotsAndBoxesGame(controller)
                        GameId.MANKALA -> MankalaGame(controller)
                        GameId.GOMOKU -> GomokuGame(controller)
                        GameId.NIM -> NimGame(controller)
                        GameId.HEX -> HexGame(controller)
                        GameId.DOMINO -> DominoGame(controller)
                        GameId.MEMORY_DUEL -> MemoryDuelGame(controller)
                        GameId.MINESWEEPER_DUEL -> MinesweeperDuelGame(controller)
                        GameId.DICE_DUEL -> DiceDuelGame(controller)
                        GameId.AIR_HOCKEY -> AirHockeyGame(controller)
                        GameId.TABLE_TENNIS -> TableTennisGame(controller)
                        GameId.FINGER_SOCCER -> FingerSoccerGame(controller)
                        GameId.ARTILLERY_DUEL -> ArtilleryDuelGame(controller)
                        GameId.REFLEX_DUEL -> ReflexDuelGame(controller)
                    }
                }
            }
        }
    }

    if (isChatOpen) {
        InGameChatSheet(
            messages = chatMessages,
            playingVoiceId = playingVoiceId,
            isRecording = isRecordingVoice,
            autoPlayVoice = autoPlayVoice,
            peerName = opponentLabel,
            onToggleAutoPlay = onToggleAutoPlayVoice,
            onSendText = onSendTextChat,
            onStartRecord = onStartVoiceRecord,
            onStopAndSendRecord = onStopAndSendVoiceRecord,
            onPlayVoice = onPlayVoice,
            onDismiss = { onOpenChat(false) }
        )
    }
}
