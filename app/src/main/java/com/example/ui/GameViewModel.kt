package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.audio.GameSoundEngine
import com.example.data.AppUpdateChecker
import com.example.data.CustomFaceStore
import com.example.data.FaceCropResult
import com.example.data.LevelCatalog
import com.example.data.PhotoFaceProcessor
import com.example.data.ProgressRepository
import com.example.game3d.BoxingSimulation
import com.example.game3d.GameSimulation
import com.example.model.BoxingHudState
import com.example.model.CameraMode
import com.example.model.GameHudState
import com.example.model.GamePhase
import com.example.model.GameScreen
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import com.example.model.PlayerProgress
import com.example.model.UpdateStatus
import com.example.network.DiscoveredLanRoom
import com.example.network.LanBoxingTransport
import com.example.network.LanMatchEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

    private val _selectedCostume = MutableStateFlow(HeroCostume.ORIGINAL)
    val selectedCostume: StateFlow<HeroCostume> = _selectedCostume.asStateFlow()

    private val _selectedLevel = MutableStateFlow(1)
    val selectedLevel: StateFlow<Int> = _selectedLevel.asStateFlow()

    private val _cameraMode = MutableStateFlow(CameraMode.ANGLED_3D)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isProcessingFace = MutableStateFlow(false)
    val isProcessingFace: StateFlow<Boolean> = _isProcessingFace.asStateFlow()

    private val _faceStatusMessage = MutableStateFlow<String?>(null)
    val faceStatusMessage: StateFlow<String?> = _faceStatusMessage.asStateFlow()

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

    val boxingSimulation: BoxingSimulation = BoxingSimulation(
        onSoundEvent = { event ->
            when (event) {
                BoxingSimulation.SoundEvent.PUNCH_SWING -> soundEngine.playPunchSwing()
                BoxingSimulation.SoundEvent.HIT_LIGHT -> soundEngine.playPunchHit(heavy = false)
                BoxingSimulation.SoundEvent.HIT_HEAVY -> soundEngine.playPunchHit(heavy = true)
                BoxingSimulation.SoundEvent.BLOCK -> soundEngine.playBlockBump()
                BoxingSimulation.SoundEvent.DODGE -> soundEngine.playJump()
                BoxingSimulation.SoundEvent.KO -> soundEngine.playVictory()
            }
        },
        onOutgoingHit = { hit ->
            lanTransport.sendHit(
                damage = hit.damage,
                isCritical = hit.isCritical,
                isBlocked = hit.isBlocked,
                knockX = hit.knockX,
                knockZ = hit.knockZ
            )
        }
    )

    private var lanTransport: LanBoxingTransport = LanBoxingTransport(
        context = application.applicationContext,
        scope = viewModelScope,
        onEvent = ::handleLanEvent
    )

    val discoveredLanRooms: StateFlow<List<DiscoveredLanRoom>> = lanTransport.discoveredRooms
    val isLanHosting: StateFlow<Boolean> = lanTransport.isHosting
    val localLanIp: StateFlow<String> = lanTransport.localIp

    private val _lanErrorMessage = MutableStateFlow<String?>(null)
    val lanErrorMessage: StateFlow<String?> = _lanErrorMessage.asStateFlow()

    private val _boxingHudState = MutableStateFlow(BoxingHudState())
    val boxingHudState: StateFlow<BoxingHudState> = _boxingHudState.asStateFlow()

    private val _updateStatus = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val updateStatus: StateFlow<UpdateStatus> = _updateStatus.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var moveAxisX = 0f
    private var jumpHeld = false
    private var lastRecordedPhase: GamePhase = GamePhase.PLAYING
    private var lastLanHostSide: Boolean = true
    private var lastLanOpponentHero: HeroAvatar = HeroAvatar.SALIHA
    private var lastLanOpponentCostume: HeroCostume = HeroCostume.ORIGINAL
    private var autoCheckedRepo: String? = null

    init {
        viewModelScope.launch {
            repository.progressFlow.collect { saved ->
                _selectedHero.value = saved.selectedHero
                _selectedCostume.value = saved.selectedCostume
                _isMuted.value = saved.isMuted
                soundEngine.isMuted = saved.isMuted
                boxingSimulation.updateLocalHeroAppearance(saved.selectedHero, saved.selectedCostume)

                if (saved.updateRepoSlug.isNotBlank() && autoCheckedRepo != saved.updateRepoSlug) {
                    autoCheckedRepo = saved.updateRepoSlug
                    checkForUpdates(saved.updateRepoSlug, persist = false)
                }
            }
        }
    }

    fun openUpdateDialog() {
        _showUpdateDialog.value = true
        val repo = progress.value.updateRepoSlug
        if (repo.isNotBlank() && _updateStatus.value is UpdateStatus.Idle) {
            checkForUpdates(repo, persist = false)
        }
    }

    fun closeUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun checkForUpdates(rawRepo: String, persist: Boolean = true) {
        val normalized = AppUpdateChecker.normalizeRepoSlug(rawRepo)
        if (normalized == null) {
            _updateStatus.value = UpdateStatus.NoRepoConfigured
            return
        }
        viewModelScope.launch {
            if (persist) {
                repository.setUpdateRepoSlug(normalized)
                autoCheckedRepo = normalized
            }
            _updateStatus.value = UpdateStatus.Checking
            _updateStatus.value = AppUpdateChecker.checkLatestRelease(
                rawRepo = normalized,
                currentVersion = BuildConfig.VERSION_NAME
            )
        }
    }

    fun selectHero(hero: HeroAvatar) {
        _selectedHero.value = hero
        boxingSimulation.updateLocalHeroAppearance(hero, _selectedCostume.value)
        viewModelScope.launch {
            repository.setSelectedHero(hero)
        }
    }

    fun selectCostume(costume: HeroCostume) {
        _selectedCostume.value = costume
        boxingSimulation.updateLocalHeroAppearance(_selectedHero.value, costume)
        viewModelScope.launch {
            repository.setSelectedCostume(costume)
        }
    }

    fun cycleCostume() {
        val all = HeroCostume.entries
        val next = all[(_selectedCostume.value.ordinal + 1) % all.size]
        selectCostume(next)
    }

    fun toggleHeroInGame() {
        val next = if (_selectedHero.value == HeroAvatar.YUSUF) HeroAvatar.SALIHA else HeroAvatar.YUSUF
        selectHero(next)
    }

    fun importFaceFromGallery(hero: HeroAvatar, uri: Uri) {
        if (_isProcessingFace.value) return
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            _isProcessingFace.value = true
            _faceStatusMessage.value = null
            when (PhotoFaceProcessor.processAndSaveFace(appContext, uri, hero)) {
                FaceCropResult.Success -> {
                    _selectedHero.value = hero
                    repository.setSelectedHero(hero)
                    repository.bumpCustomFaceVersion(hero, clear = false)
                    showTemporaryFaceMessage(appContext.getString(R.string.face_loaded_success))
                }
                FaceCropResult.NoFaceDetected, FaceCropResult.LoadError -> {
                    showTemporaryFaceMessage(appContext.getString(R.string.face_not_found_error))
                }
            }
            _isProcessingFace.value = false
        }
    }

    fun resetCustomFace(hero: HeroAvatar) {
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            CustomFaceStore.clearCustomFace(appContext, hero)
            repository.bumpCustomFaceVersion(hero, clear = true)
        }
    }

    fun clearFaceStatusMessage() {
        _faceStatusMessage.value = null
    }

    private fun showTemporaryFaceMessage(msg: String) {
        _faceStatusMessage.value = msg
        viewModelScope.launch {
            delay(3600L)
            if (_faceStatusMessage.value == msg) {
                _faceStatusMessage.value = null
            }
        }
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

    fun openBoxingLobby() {
        _lanErrorMessage.value = null
        lanTransport.stopSession()
        lanTransport.startDiscovery()
        _screen.value = GameScreen.BOXING_LOBBY
    }

    fun refreshLanLobby() {
        lanTransport.refreshLocalIp()
        lanTransport.startDiscovery()
    }

    fun clearLanError() {
        _lanErrorMessage.value = null
    }

    fun startBotBoxingMatch() {
        lanTransport.stopDiscovery()
        lanTransport.stopSession()
        val oppHero = if (_selectedHero.value == HeroAvatar.YUSUF) HeroAvatar.SALIHA else HeroAvatar.YUSUF
        boxingSimulation.startMatch(
            localHero = _selectedHero.value,
            localCostume = _selectedCostume.value,
            opponentHero = oppHero,
            opponentCostume = _selectedCostume.value,
            isLan = false,
            isHostSide = true
        )
        _boxingHudState.value = boxingSimulation.snapshotHud(_isMuted.value)
        soundEngine.playBoxingBell()
        _screen.value = GameScreen.BOXING_ARENA
    }

    fun hostLanBoxingRoom() {
        _lanErrorMessage.value = null
        val heroName = if (_selectedHero.value == HeroAvatar.YUSUF) "Yusuf" else "Saliha"
        lanTransport.startHosting(
            roomName = "$heroName Arenası",
            hostHero = _selectedHero.value,
            hostCostume = _selectedCostume.value
        )
    }

    fun cancelLanHosting() {
        lanTransport.stopSession()
    }

    fun joinLanBoxingRoom(room: DiscoveredLanRoom) {
        _lanErrorMessage.value = null
        lanTransport.connectToHost(
            hostIp = room.hostIp,
            port = room.port,
            localHero = _selectedHero.value,
            localCostume = _selectedCostume.value
        )
    }

    fun joinLanByIp(ip: String) {
        _lanErrorMessage.value = null
        lanTransport.connectToHost(
            hostIp = ip.trim(),
            port = LanBoxingTransport.DEFAULT_TCP_PORT,
            localHero = _selectedHero.value,
            localCostume = _selectedCostume.value
        )
    }

    fun boxingMove(x: Float, y: Float) = boxingSimulation.setJoystick(x, y)
    fun boxingPunch() = boxingSimulation.triggerPunch()
    fun boxingUppercut() = boxingSimulation.triggerUppercut()
    fun boxingBlock(held: Boolean) = boxingSimulation.setBlockHeld(held)
    fun boxingDodge() = boxingSimulation.triggerDodge()

    fun pauseBoxing() {
        boxingSimulation.pauseGame()
        syncBoxingHud()
    }

    fun resumeBoxing() {
        boxingSimulation.resumeGame()
        syncBoxingHud()
    }

    fun rematchBoxing() {
        if (boxingSimulation.isLanMatch) {
            lanTransport.sendRematch()
            boxingSimulation.startMatch(
                localHero = _selectedHero.value,
                localCostume = _selectedCostume.value,
                opponentHero = lastLanOpponentHero,
                opponentCostume = lastLanOpponentCostume,
                isLan = true,
                isHostSide = lastLanHostSide
            )
        } else {
            val oppHero = if (_selectedHero.value == HeroAvatar.YUSUF) HeroAvatar.SALIHA else HeroAvatar.YUSUF
            boxingSimulation.startMatch(
                localHero = _selectedHero.value,
                localCostume = _selectedCostume.value,
                opponentHero = oppHero,
                opponentCostume = _selectedCostume.value,
                isLan = false,
                isHostSide = true
            )
        }
        soundEngine.playBoxingBell()
        syncBoxingHud()
    }

    fun exitBoxingToMenu() {
        lanTransport.stopSession()
        lanTransport.stopDiscovery()
        _screen.value = GameScreen.CHARACTER_SELECT
    }

    fun syncBoxingHud() {
        _boxingHudState.value = boxingSimulation.snapshotHud(_isMuted.value)
        if (boxingSimulation.isLanMatch) {
            boxingSimulation.withLock { sim ->
                val p = sim.player
                lanTransport.sendState(
                    x = p.x,
                    z = p.z,
                    yawDeg = p.yawDeg,
                    hp = p.hp,
                    stamina = p.stamina,
                    action = p.action,
                    actionProgress = p.actionProgress,
                    hitFlash = p.hitFlashTimer,
                    walkPhase = p.walkPhase,
                    hero = p.hero,
                    costume = p.costume
                )
            }
        }
    }

    private fun handleLanEvent(event: LanMatchEvent) {
        viewModelScope.launch {
            when (event) {
                is LanMatchEvent.PeerConnected -> {
                    lastLanHostSide = event.isHost
                    lastLanOpponentHero = event.peerHero
                    lastLanOpponentCostume = event.peerCostume
                    lanTransport.stopDiscovery()
                    boxingSimulation.startMatch(
                        localHero = _selectedHero.value,
                        localCostume = _selectedCostume.value,
                        opponentHero = event.peerHero,
                        opponentCostume = event.peerCostume,
                        isLan = true,
                        isHostSide = event.isHost
                    )
                    _boxingHudState.value = boxingSimulation.snapshotHud(_isMuted.value)
                    soundEngine.playBoxingBell()
                    _screen.value = GameScreen.BOXING_ARENA
                }
                is LanMatchEvent.RemoteState -> {
                    boxingSimulation.applyRemoteState(
                        x = event.x,
                        z = event.z,
                        yawDeg = event.yawDeg,
                        hp = event.hp,
                        stamina = event.stamina,
                        action = event.action,
                        actionProgress = event.actionProgress,
                        hitFlash = event.hitFlash,
                        walkPhase = event.walkPhase,
                        hero = event.hero,
                        costume = event.costume
                    )
                }
                is LanMatchEvent.RemoteHitOnLocal -> {
                    boxingSimulation.applyIncomingHitFromRemote(
                        damage = event.damage,
                        isCritical = event.isCritical,
                        isBlocked = event.isBlocked,
                        knockX = event.knockX,
                        knockZ = event.knockZ
                    )
                }
                LanMatchEvent.RematchRequested -> {
                    boxingSimulation.startMatch(
                        localHero = _selectedHero.value,
                        localCostume = _selectedCostume.value,
                        opponentHero = lastLanOpponentHero,
                        opponentCostume = lastLanOpponentCostume,
                        isLan = true,
                        isHostSide = lastLanHostSide
                    )
                    soundEngine.playBoxingBell()
                    syncBoxingHud()
                }
                LanMatchEvent.PeerDisconnected -> {
                    _lanErrorMessage.value = "Diğer oyuncunun bağlantısı kesildi."
                    if (_screen.value == GameScreen.BOXING_ARENA) {
                        _screen.value = GameScreen.BOXING_LOBBY
                        lanTransport.startDiscovery()
                    }
                }
                is LanMatchEvent.Error -> {
                    _lanErrorMessage.value = event.message
                }
            }
        }
    }

    override fun onCleared() {
        lanTransport.stopDiscovery()
        lanTransport.stopSession()
        super.onCleared()
    }
}
