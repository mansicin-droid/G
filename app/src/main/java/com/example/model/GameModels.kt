package com.example.model

import androidx.annotation.StringRes
import com.example.R

enum class GameScreen {
    CHARACTER_SELECT,
    GAME_PLAY
}

enum class GamePhase {
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    GAME_OVER,
    ALL_COMPLETE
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
    val bestScore: Int = 0,
    val totalCoins: Int = 0,
    val highestUnlockedLevel: Int = 1,
    val isMuted: Boolean = false
)
