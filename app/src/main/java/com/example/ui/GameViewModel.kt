package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameSoundEngine
import com.example.data.LevelCatalog
import com.example.data.ProgressRepository
import com.example.game3d.GameSimulation
import com.example.model.CameraMode
import com.example.model.GameHudState
import com.example.model.GamePhase
import com.example.model.GameScreen
import com.example.model.HeroAvatar
import com.example.model.PlayerProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProgressRepository(application.applicationContext)
    private val soundEngine = GameSoundEngine()

    val progress: StateFlow<PlayerProgress> = repository.progressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlayerProgress()
        )

    private val _screen = MutableStateFlow(GameScreen.CHARACTER_SELECT)
    val screen: StateFlow<GameScreen> = _screen.asStateFlow()

    private val _selectedHero = MutableStateFlow(HeroAvatar.YUSUF)
    val selectedHero: StateFlow<HeroAvatar> = _selectedHero.asStateFlow()

    private val _selectedLevel = MutableStateFlow(1)
    val selectedLevel: StateFlow<Int> = _selectedLevel.asStateFlow()

    private val _cameraMode = MutableStateFlow(CameraMode.ANGLED_3D)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    val simulation = GameSimulation { event ->
        when (event) {
            GameSimulation.SoundEvent.JUMP -> soundEngine.playJump()
            GameSimulation.SoundEvent.COIN -> soundEngine.playCoin()
            GameSimulation.SoundEvent.BLOCK_BUMP -> soundEngine.playBlockBump()
            GameSimulation.SoundEvent.STOMP -> soundEngine.playStomp()
            GameSimulation.SoundEvent.POWER_UP -> soundEngine.playPowerUp()
            GameSimulation.SoundEvent.HURT -> soundEngine.playHurt()
            GameSimulation.SoundEvent.VICTORY -> soundEngine.playVictory()
            GameSimulation.SoundEvent.GAME_OVER -> soundEngine.playGameOver()
        }
    }

    private val _hudState = MutableStateFlow(GameHudState())
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    private var moveAxisX = 0f
    private var jumpHeld = false
    private var lastRecordedPhase: GamePhase = GamePhase.PLAYING

    init {
        viewModelScope.launch {
            repository.progressFlow.collect { saved ->
                _selectedHero.value = saved.selectedHero
                _isMuted.value = saved.isMuted
                soundEngine.isMuted = saved.isMuted
            }
        }
    }

    fun selectHero(hero: HeroAvatar) {
        _selectedHero.value = hero
        viewModelScope.launch {
            repository.setSelectedHero(hero)
        }
    }

    fun toggleHeroInGame() {
        val next = if (_selectedHero.value == HeroAvatar.YUSUF) HeroAvatar.SALIHA else HeroAvatar.YUSUF
        selectHero(next)
    }

    fun selectLevel(levelNumber: Int) {
        _selectedLevel.value = levelNumber.coerceIn(1, LevelCatalog.levels.size)
    }

    fun startGame(levelNumber: Int = _selectedLevel.value) {
        _selectedLevel.value = levelNumber
        lastRecordedPhase = GamePhase.PLAYING
        clearInputs()
        simulation.loadLevel(levelNumber, resetScore = true)
        _hudState.value = simulation.snapshotHud(_isMuted.value, _cameraMode.value)
        _screen.value = GameScreen.GAME_PLAY
    }

    fun restartCurrentLevel() {
        lastRecordedPhase = GamePhase.PLAYING
        clearInputs()
        simulation.loadLevel(_selectedLevel.value, resetScore = true)
        _hudState.value = simulation.snapshotHud(_isMuted.value, _cameraMode.value)
    }

    fun nextLevel() {
        val next = (_selectedLevel.value + 1).coerceAtMost(LevelCatalog.levels.size)
        _selectedLevel.value = next
        lastRecordedPhase = GamePhase.PLAYING
        clearInputs()
        simulation.loadLevel(next, resetScore = false)
        _hudState.value = simulation.snapshotHud(_isMuted.value, _cameraMode.value)
    }

    fun pauseGame() {
        clearInputs()
        simulation.pauseGame()
        syncHud()
    }

    fun resumeGame() {
        simulation.resumeGame()
        syncHud()
    }

    fun returnToMenu() {
        clearInputs()
        _screen.value = GameScreen.CHARACTER_SELECT
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        soundEngine.isMuted = next
        viewModelScope.launch {
            repository.setMuted(next)
        }
        syncHud()
    }

    fun toggleCameraMode() {
        val modes = CameraMode.entries
        _cameraMode.value = modes[(_cameraMode.value.ordinal + 1) % modes.size]
        syncHud()
    }

    fun setJoystickAxis(axisX: Float) {
        moveAxisX = axisX.coerceIn(-1f, 1f)
        simulation.setJoystickAxis(moveAxisX)
    }

    fun setJumpHeld(held: Boolean) {
        jumpHeld = held
        simulation.setJumpControl(jumpHeld)
    }

    fun syncHud() {
        val snapshot = simulation.snapshotHud(_isMuted.value, _cameraMode.value)
        _hudState.value = snapshot

        if ((snapshot.phase == GamePhase.LEVEL_COMPLETE || snapshot.phase == GamePhase.ALL_COMPLETE) &&
            lastRecordedPhase == GamePhase.PLAYING
        ) {
            lastRecordedPhase = snapshot.phase
            val nextUnlock = (snapshot.levelNumber + 1).coerceAtMost(LevelCatalog.levels.size)
            viewModelScope.launch {
                repository.recordLevelResult(
                    score = snapshot.score,
                    coinsEarned = snapshot.coinsCollected,
                    unlockedNextLevel = nextUnlock
                )
            }
        } else if (snapshot.phase == GamePhase.PLAYING) {
            lastRecordedPhase = GamePhase.PLAYING
        }
    }

    private fun clearInputs() {
        moveAxisX = 0f
        jumpHeld = false
        simulation.setControls(false, false, false)
    }
}
