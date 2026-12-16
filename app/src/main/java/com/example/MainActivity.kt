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
            val selectedLevel by vm.selectedLevel.collectAsStateWithLifecycle()
            val progress by vm.progress.collectAsStateWithLifecycle()
            val isMuted by vm.isMuted.collectAsStateWithLifecycle()
            val hudState by vm.hudState.collectAsStateWithLifecycle()

            YusufSalihaTheme(selectedHero = selectedHero) {
                Crossfade(targetState = screen, label = "screenTransition") { current ->
                    when (current) {
                        GameScreen.CHARACTER_SELECT -> {
                            CharacterSelectScreen(
                                selectedHero = selectedHero,
                                selectedLevel = selectedLevel,
                                progress = progress,
                                isMuted = isMuted,
                                onSelectHero = vm::selectHero,
                                onSelectLevel = vm::selectLevel,
                                onToggleMute = vm::toggleMute,
                                onStartGame = { vm.startGame(selectedLevel) }
                            )
                        }

                        GameScreen.GAME_PLAY -> {
                            GamePlayScreen(
                                simulation = vm.simulation,
                                selectedHero = selectedHero,
                                hud = hudState,
                                onHudTick = vm::syncHud,
                                onMoveAxisChanged = vm::setJoystickAxis,
                                onJumpChanged = vm::setJumpHeld,
                                onSwitchHero = vm::toggleHeroInGame,
                                onToggleMute = vm::toggleMute,
                                onToggleCamera = vm::toggleCameraMode,
                                onPause = vm::pauseGame,
                                onResume = vm::resumeGame,
                                onRestart = vm::restartCurrentLevel,
                                onNextLevel = vm::nextLevel,
                                onBackToMenu = vm::returnToMenu
                            )
                        }
                    }
                }
            }
        }
    }
}
