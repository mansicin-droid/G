package com.example.model

import androidx.annotation.StringRes
import com.example.R

enum class GameScreen {
    CHARACTER_SELECT,
    GAME_PLAY,
    BOXING_LOBBY,
    BOXING_ARENA
}

enum class GamePhase {
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    GAME_OVER,
    ALL_COMPLETE
}

enum class BoxingPhase {
    FIGHTING,
    PAUSED,
    KO_WIN,
    KO_LOSS,
    TIME_WIN,
    TIME_LOSS
}

enum class BoxingAction {
    IDLE,
    JAB_LEFT,
    CROSS_RIGHT,
    UPPERCUT,
    BLOCK,
    DODGE,
    HURT
}

enum class CameraMode(val label: String) {
    ANGLED_3D("3D Klasik"),
    CLOSE_3D("3D Yakın"),
    ACTION_3D("3D Geniş")
}

enum class BlockType {
    GROUND,
    BRICK,
    QUESTION,
    USED_BLOCK,
    PIPE,
    MOVING,
    CASTLE_WALL
}

data class BlockDef(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val width: Float,
    val height: Float,
    val depth: Float = 2.2f,
    val type: BlockType,
    val hasStar: Boolean = false,
    val moveRangeX: Float = 0f,
    val moveSpeed: Float = 0f
)

data class CoinDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float = 0f
)

data class EnemyDef(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val minX: Float,
    val maxX: Float,
    val speed: Float,
    val isSpiky: Boolean = false
)

enum class DecorType {
    CLOUD,
    HILL,
    TREE,
    CASTLE
}

data class DecorDef(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
    val type: DecorType
)

data class LevelDef(
    val id: Int,
    val number: Int,
    @param:StringRes val nameResId: Int,
    val skyTopRgb: Triple<Float, Float, Float>,
    val skyBottomRgb: Triple<Float, Float, Float>,
    val lengthX: Float,
    val flagX: Float,
    val flagY: Float,
    val blocks: List<BlockDef>,
    val coins: List<CoinDef>,
    val enemies: List<EnemyDef>,
    val decors: List<DecorDef>
)

data class GameHudState(
    val score: Int = 0,
    val coinsCollected: Int = 0,
    val lives: Int = 3,
    val levelNumber: Int = 1,
    @param:StringRes val levelNameResId: Int = R.string.level_1_name,
    val progress: Float = 0f,
    val isMuted: Boolean = false,
    val cameraMode: CameraMode = CameraMode.ANGLED_3D,
    val phase: GamePhase = GamePhase.PLAYING,
    val hasStarPower: Boolean = false,
    val starTimeLeftSec: Int = 0
)

data class PlayerProgress(
    val selectedHero: HeroAvatar = HeroAvatar.YUSUF,
    val selectedCostume: HeroCostume = HeroCostume.ORIGINAL,
    val bestScore: Int = 0,
    val totalCoins: Int = 0,
    val highestUnlockedLevel: Int = 1,
    val isMuted: Boolean = false,
    val yusufCustomFaceVersion: Int = 0,
    val salihaCustomFaceVersion: Int = 0,
    val updateRepoSlug: String = ""
) {
    fun customFaceVersion(hero: HeroAvatar): Int =
        if (hero == HeroAvatar.YUSUF) yusufCustomFaceVersion else salihaCustomFaceVersion
}

data class AppUpdateInfo(
    val versionTag: String,
    val title: String,
    val changelog: String,
    val downloadUrl: String,
    val releasePageUrl: String
)

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object NoRepoConfigured : UpdateStatus
    data class UpToDate(val currentVersion: String) : UpdateStatus
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateStatus
    data class Error(val message: String) : UpdateStatus
}

data class BoxingDamageText(
    val id: Int,
    val text: String,
    val isCritical: Boolean,
    val isBlocked: Boolean,
    val targetIsOpponent: Boolean,
    val age: Float,
    val offsetXFraction: Float
)

data class BoxingHudState(
    val playerHp: Int = 100,
    val opponentHp: Int = 100,
    val maxHp: Int = 100,
    val playerStamina: Float = 1f,
    val opponentStamina: Float = 1f,
    val playerCombo: Int = 0,
    val roundTimeSec: Int = 90,
    val phase: BoxingPhase = BoxingPhase.FIGHTING,
    val opponentHero: HeroAvatar = HeroAvatar.SALIHA,
    val opponentCostume: HeroCostume = HeroCostume.ORIGINAL,
    val isLanMatch: Boolean = false,
    val isMuted: Boolean = false,
    val popups: List<BoxingDamageText> = emptyList()
)
