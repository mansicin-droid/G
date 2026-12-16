package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.GameScreen
import com.example.ui.BoxingArenaScreen
import com.example.ui.BoxingLobbyScreen
import com.example.ui.CharacterSelectScreen
import com.example.ui.GamePlayScreen
import com.example.ui.GameViewModel
import com.example.ui.theme.YusufSalihaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: GameViewModel = viewModel()
            val screen by vm.screen.collectAsStateWithLifecycle()
            val selectedHero by vm.selectedHero.collectAsStateWithLifecycle()
            val selectedCostume by vm.selectedCostume.collectAsStateWithLifecycle()
            val selectedLevel by vm.selectedLevel.collectAsStateWithLifecycle()
            val progress by vm.progress.collectAsStateWithLifecycle()
            val isMuted by vm.isMuted.collectAsStateWithLifecycle()
            val isProcessingFace by vm.isProcessingFace.collectAsStateWithLifecycle()
            val faceStatusMessage by vm.faceStatusMessage.collectAsStateWithLifecycle()
            val hudState by vm.hudState.collectAsStateWithLifecycle()
            val boxingHud by vm.boxingHudState.collectAsStateWithLifecycle()
            val lanRooms by vm.discoveredLanRooms.collectAsStateWithLifecycle()
            val isLanHosting by vm.isLanHosting.collectAsStateWithLifecycle()
            val localLanIp by vm.localLanIp.collectAsStateWithLifecycle()
            val lanError by vm.lanErrorMessage.collectAsStateWithLifecycle()
            val updateStatus by vm.updateStatus.collectAsStateWithLifecycle()
            val showUpdateDialog by vm.showUpdateDialog.collectAsStateWithLifecycle()

            YusufSalihaTheme(selectedHero = selectedHero) {
                Crossfade(targetState = screen, label = "screenTransition") { current ->
                    when (current) {
                        GameScreen.CHARACTER_SELECT -> {
                            CharacterSelectScreen(
                                selectedHero = selectedHero,
                                selectedCostume = selectedCostume,
                                selectedLevel = selectedLevel,
                                progress = progress,
                                isMuted = isMuted,
                                isProcessingFace = isProcessingFace,
                                faceStatusMessage = faceStatusMessage,
                                updateStatus = updateStatus,
                                showUpdateDialog = showUpdateDialog,
                                onSelectHero = vm::selectHero,
                                onSelectCostume = vm::selectCostume,
                                onSelectLevel = vm::selectLevel,
                                onImportFacePhoto = vm::importFaceFromGallery,
                                onResetCustomFace = vm::resetCustomFace,
                                onDismissFaceStatus = vm::clearFaceStatusMessage,
                                onToggleMute = vm::toggleMute,
                                onOpenUpdateDialog = vm::openUpdateDialog,
                                onCloseUpdateDialog = vm::closeUpdateDialog,
                                onCheckUpdate = { repo -> vm.checkForUpdates(repo, persist = true) },
                                onStartGame = { vm.startGame(selectedLevel) },
                                onOpenBoxing = vm::openBoxingLobby
                            )
                        }

                        GameScreen.GAME_PLAY -> {
                            GamePlayScreen(
                                simulation = vm.simulation,
                                selectedHero = selectedHero,
                                selectedCostume = selectedCostume,
                                yusufFaceVersion = progress.yusufCustomFaceVersion,
                                salihaFaceVersion = progress.salihaCustomFaceVersion,
                                hud = hudState,
                                onHudTick = vm::syncHud,
                                onMoveAxisChanged = vm::setJoystickAxis,
                                onJumpChanged = vm::setJumpHeld,
                                onSwitchHero = vm::toggleHeroInGame,
                                onCycleCostume = vm::cycleCostume,
                                onToggleMute = vm::toggleMute,
                                onToggleCamera = vm::toggleCameraMode,
                                onPause = vm::pauseGame,
                                onResume = vm::resumeGame,
                                onRestart = vm::restartCurrentLevel,
                                onNextLevel = vm::nextLevel,
                                onBackToMenu = vm::returnToMenu
                            )
                        }

                        GameScreen.BOXING_LOBBY -> {
                            BoxingLobbyScreen(
                                selectedHero = selectedHero,
                                selectedCostume = selectedCostume,
                                yusufFaceVersion = progress.yusufCustomFaceVersion,
                                salihaFaceVersion = progress.salihaCustomFaceVersion,
                                localIp = localLanIp,
                                isHosting = isLanHosting,
                                discoveredRooms = lanRooms,
                                lanError = lanError,
                                onSwitchHero = vm::toggleHeroInGame,
                                onCycleCostume = vm::cycleCostume,
                                onStartBotMatch = vm::startBotBoxingMatch,
                                onHostLanRoom = vm::hostLanBoxingRoom,
                                onCancelHosting = vm::cancelLanHosting,
                                onJoinLanRoom = vm::joinLanBoxingRoom,
                                onJoinByIp = vm::joinLanByIp,
                                onRefreshNetwork = vm::refreshLanLobby,
                                onDismissError = vm::clearLanError,
                                onBack = vm::exitBoxingToMenu
                            )
                        }

                        GameScreen.BOXING_ARENA -> {
                            BoxingArenaScreen(
                                simulation = vm.boxingSimulation,
                                localHero = selectedHero,
                                localCostume = selectedCostume,
                                yusufFaceVersion = progress.yusufCustomFaceVersion,
                                salihaFaceVersion = progress.salihaCustomFaceVersion,
                                hud = boxingHud,
                                onHudTick = vm::syncBoxingHud,
                                onMove = vm::boxingMove,
                                onPunch = vm::boxingPunch,
                                onUppercut = vm::boxingUppercut,
                                onBlockHeld = vm::boxingBlock,
                                onDodge = vm::boxingDodge,
                                onCycleCostume = vm::cycleCostume,
                                onToggleMute = vm::toggleMute,
                                onPause = vm::pauseBoxing,
                                onResume = vm::resumeBoxing,
                                onRematch = vm::rematchBoxing,
                                onExitToMenu = vm::exitBoxingToMenu
                            )
                        }
                    }
                }
            }
        }
    }
}
