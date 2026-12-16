package com.example.data

import com.example.R
import com.example.model.BlockDef
import com.example.model.BlockType
import com.example.model.CoinDef
import com.example.model.DecorDef
import com.example.model.DecorType
import com.example.model.EnemyDef
import com.example.model.LevelDef

object LevelCatalog {

    val levels: List<LevelDef> by lazy {
        listOf(
            createLevel1(),
            createLevel2(),
            createLevel3()
        )
    }

    fun getLevel(number: Int): LevelDef =
        levels.firstOrNull { it.number == number } ?: levels.first()

    private fun createLevel1(): LevelDef {
        val blocks = listOf(
            // Starting safe ground
            BlockDef(x = 8f, y = -1f, width = 20f, height = 2f, depth = 3.2f, type = BlockType.GROUND),
            // Stepping brick & question blocks
            BlockDef(x = 7f, y = 3.2f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.BRICK),
            BlockDef(x = 8.3f, y = 3.2f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION),
            BlockDef(x = 9.6f, y = 3.2f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.BRICK),
            BlockDef(x = 11.2f, y = 5.8f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION, hasStar = true),
            // First pipe
            BlockDef(x = 14.5f, y = 1.1f, width = 1.8f, height = 2.2f, depth = 1.8f, type = BlockType.PIPE),

            // Second ground island after small pit
            BlockDef(x = 29f, y = -1f, width = 18f, height = 2f, depth = 3.2f, type = BlockType.GROUND),
            BlockDef(x = 23f, y = 2.8f, width = 3.6f, height = 1.1f, depth = 1.8f, type = BlockType.BRICK),
            BlockDef(x = 29f, y = 3.5f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION),
            BlockDef(x = 30.4f, y = 3.5f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION),
            // Tall pipe
            BlockDef(x = 35f, y = 1.5f, width = 1.9f, height = 3.0f, depth = 1.9f, type = BlockType.PIPE),

            // Elevated bridge & third island
            BlockDef(x = 42.5f, y = 2.2f, width = 3.5f, height = 0.9f, depth = 2.0f, type = BlockType.MOVING, moveRangeX = 2.2f, moveSpeed = 1.6f),
            BlockDef(x = 57f, y = -1f, width = 22f, height = 2f, depth = 3.2f, type = BlockType.GROUND),

            // Staircase before flagpole
            BlockDef(x = 52f, y = 0.5f, width = 1.4f, height = 1.0f, depth = 2.0f, type = BlockType.BRICK),
            BlockDef(x = 53.4f, y = 1.0f, width = 1.4f, height = 2.0f, depth = 2.0f, type = BlockType.BRICK),
            BlockDef(x = 54.8f, y = 1.5f, width = 1.4f, height = 3.0f, depth = 2.0f, type = BlockType.BRICK),
            BlockDef(x = 56.2f, y = 2.0f, width = 1.4f, height = 4.0f, depth = 2.0f, type = BlockType.BRICK),

            // Flagpole base
            BlockDef(x = 62f, y = 0.45f, width = 1.3f, height = 0.9f, depth = 1.3f, type = BlockType.CASTLE_WALL)
        )

        val coins = listOf(
            CoinDef(1, 5f, 1.3f), CoinDef(2, 6.5f, 1.3f),
            CoinDef(3, 8.3f, 5.0f), CoinDef(4, 14.5f, 3.2f),
            CoinDef(5, 19.2f, 2.2f), CoinDef(6, 22.5f, 4.4f), CoinDef(7, 23.8f, 4.4f),
            CoinDef(8, 29f, 5.3f), CoinDef(9, 30.4f, 5.3f),
            CoinDef(10, 35f, 4.0f), CoinDef(11, 42.5f, 3.8f),
            CoinDef(12, 48.5f, 1.4f), CoinDef(13, 50f, 1.4f),
            CoinDef(14, 54.8f, 4.0f), CoinDef(15, 56.2f, 5.0f)
        )

        val enemies = listOf(
            EnemyDef(1, x = 11f, y = 0.5f, minX = 9f, maxX = 13f, speed = 1.8f),
            EnemyDef(2, x = 26f, y = 0.5f, minX = 22f, maxX = 32f, speed = 2.1f),
            EnemyDef(3, x = 48.5f, y = 0.5f, minX = 46.5f, maxX = 50.8f, speed = 2.0f)
        )

        val decors = buildBackgroundDecors(lengthX = 72f, castleX = 66.5f)

        return LevelDef(
            id = 1,
            number = 1,
            nameResId = R.string.level_1_name,
            skyTopRgb = Triple(0.16f, 0.56f, 0.96f),
            skyBottomRgb = Triple(0.62f, 0.87f, 0.99f),
            lengthX = 72f,
            flagX = 62f,
            flagY = 0.9f,
            blocks = blocks,
            coins = coins,
            enemies = enemies,
            decors = decors
        )
    }

    private fun createLevel2(): LevelDef {
        val blocks = listOf(
            BlockDef(x = 6f, y = -1f, width = 14f, height = 2f, depth = 3.2f, type = BlockType.GROUND),
            BlockDef(x = 8f, y = 2.8f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION),
            BlockDef(x = 9.4f, y = 2.8f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.BRICK),
            BlockDef(x = 10.8f, y = 2.8f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION, hasStar = true),

            // Sky platforms
            BlockDef(x = 16f, y = 1.8f, width = 4.2f, height = 1.0f, depth = 2.2f, type = BlockType.BRICK),
            BlockDef(x = 22.5f, y = 3.2f, width = 4.2f, height = 1.0f, depth = 2.2f, type = BlockType.MOVING, moveRangeX = 2.0f, moveSpeed = 1.9f),
            BlockDef(x = 29.5f, y = 2.5f, width = 5.0f, height = 1.0f, depth = 2.2f, type = BlockType.BRICK),
            BlockDef(x = 30.2f, y = 5.4f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION),

            // Mid island with pipes
            BlockDef(x = 41f, y = -1f, width = 14f, height = 2f, depth = 3.2f, type = BlockType.GROUND),
            BlockDef(x = 37f, y = 1.2f, width = 1.8f, height = 2.4f, depth = 1.8f, type = BlockType.PIPE),
            BlockDef(x = 44f, y = 1.6f, width = 1.8f, height = 3.2f, depth = 1.8f, type = BlockType.PIPE),

            // Sky bridge 2
            BlockDef(x = 51.5f, y = 2.4f, width = 3.8f, height = 0.9f, depth = 2.2f, type = BlockType.MOVING, moveRangeX = 2.4f, moveSpeed = 2.1f),
            BlockDef(x = 58.5f, y = 3.8f, width = 4.0f, height = 1.0f, depth = 2.2f, type = BlockType.BRICK),

            // Finish island
            BlockDef(x = 70f, y = -1f, width = 18f, height = 2f, depth = 3.2f, type = BlockType.GROUND),
            BlockDef(x = 64f, y = 0.8f, width = 1.5f, height = 1.6f, depth = 2.0f, type = BlockType.BRICK),
            BlockDef(x = 65.5f, y = 1.4f, width = 1.5f, height = 2.8f, depth = 2.0f, type = BlockType.BRICK),
            BlockDef(x = 70f, y = 0.45f, width = 1.3f, height = 0.9f, depth = 1.3f, type = BlockType.CASTLE_WALL)
        )

        val coins = listOf(
            CoinDef(1, 5f, 1.2f), CoinDef(2, 8f, 4.6f), CoinDef(3, 10.8f, 4.6f),
            CoinDef(4, 15.5f, 3.2f), CoinDef(5, 16.8f, 3.2f),
            CoinDef(6, 22.5f, 4.8f), CoinDef(7, 29f, 4.0f), CoinDef(8, 30.2f, 7.0f),
            CoinDef(9, 37f, 3.4f), CoinDef(10, 40.5f, 1.5f), CoinDef(11, 44f, 4.2f),
            CoinDef(12, 51.5f, 4.0f), CoinDef(13, 58.5f, 5.4f),
            CoinDef(14, 65.5f, 3.8f), CoinDef(15, 67.5f, 1.4f)
        )

        val enemies = listOf(
            EnemyDef(1, x = 16f, y = 2.8f, minX = 14.3f, maxX = 17.7f, speed = 1.6f),
            EnemyDef(2, x = 29.5f, y = 3.5f, minX = 27.5f, maxX = 31.5f, speed = 2.0f, isSpiky = true),
            EnemyDef(3, x = 40.5f, y = 0.5f, minX = 38.5f, maxX = 42.5f, speed = 2.2f),
            EnemyDef(4, x = 58.5f, y = 4.8f, minX = 56.8f, maxX = 60.2f, speed = 1.8f)
        )

        val decors = buildBackgroundDecors(lengthX = 80f, castleX = 74.5f)

        return LevelDef(
            id = 2,
            number = 2,
            nameResId = R.string.level_2_name,
            skyTopRgb = Triple(0.11f, 0.42f, 0.88f),
            skyBottomRgb = Triple(0.75f, 0.89f, 1.0f),
            lengthX = 80f,
            flagX = 70f,
            flagY = 0.9f,
            blocks = blocks,
            coins = coins,
            enemies = enemies,
            decors = decors
        )
    }

    private fun createLevel3(): LevelDef {
        val blocks = listOf(
            BlockDef(x = 6f, y = -1f, width = 14f, height = 2f, depth = 3.2f, type = BlockType.GROUND),
            BlockDef(x = 7.5f, y = 2.9f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION, hasStar = true),
            BlockDef(x = 11.2f, y = 1.2f, width = 1.8f, height = 2.4f, depth = 1.8f, type = BlockType.PIPE),

            // Moving challenge
            BlockDef(x = 17f, y = 2.0f, width = 3.6f, height = 0.9f, depth = 2.0f, type = BlockType.MOVING, moveRangeX = 2.0f, moveSpeed = 2.2f),
            BlockDef(x = 24f, y = 3.2f, width = 4.6f, height = 1.0f, depth = 2.2f, type = BlockType.CASTLE_WALL),
            BlockDef(x = 24f, y = 6.0f, width = 1.2f, height = 1.2f, depth = 1.6f, type = BlockType.QUESTION),

            // Fortress mid section
            BlockDef(x = 36f, y = -1f, width = 16f, height = 2f, depth = 3.2f, type = BlockType.GROUND),
            BlockDef(x = 32f, y = 2.8f, width = 3.0f, height = 1.0f, depth = 2.0f, type = BlockType.BRICK),
            BlockDef(x = 37f, y = 1.4f, width = 1.8f, height = 2.8f, depth = 1.8f, type = BlockType.PIPE),
            BlockDef(x = 41f, y = 3.6f, width = 3.2f, height = 1.0f, depth = 1.8f, type = BlockType.QUESTION),

            // Final sky steps
            BlockDef(x = 48.5f, y = 2.4f, width = 3.6f, height = 0.9f, depth = 2.0f, type = BlockType.MOVING, moveRangeX = 2.3f, moveSpeed = 2.3f),
            BlockDef(x = 55.5f, y = 3.8f, width = 3.6f, height = 1.0f, depth = 2.0f, type = BlockType.CASTLE_WALL),
            BlockDef(x = 62f, y = 2.6f, width = 3.6f, height = 1.0f, depth = 2.0f, type = BlockType.BRICK),

            // Grand Castle Courtyard
            BlockDef(x = 75f, y = -1f, width = 20f, height = 2f, depth = 3.4f, type = BlockType.GROUND),
            BlockDef(x = 68f, y = 0.7f, width = 1.4f, height = 1.4f, depth = 2.0f, type = BlockType.CASTLE_WALL),
            BlockDef(x = 69.4f, y = 1.3f, width = 1.4f, height = 2.6f, depth = 2.0f, type = BlockType.CASTLE_WALL),
            BlockDef(x = 70.8f, y = 1.9f, width = 1.4f, height = 3.8f, depth = 2.0f, type = BlockType.CASTLE_WALL),
            BlockDef(x = 76f, y = 0.45f, width = 1.4f, height = 0.9f, depth = 1.4f, type = BlockType.CASTLE_WALL)
        )

        val coins = listOf(
            CoinDef(1, 4.5f, 1.3f), CoinDef(2, 7.5f, 4.8f), CoinDef(3, 11.2f, 3.4f),
            CoinDef(4, 17f, 3.6f), CoinDef(5, 23.2f, 4.8f), CoinDef(6, 24.8f, 4.8f),
            CoinDef(7, 24f, 7.6f), CoinDef(8, 32f, 4.4f), CoinDef(9, 37f, 3.8f),
            CoinDef(10, 41f, 5.2f), CoinDef(11, 48.5f, 4.0f), CoinDef(12, 55.5f, 5.4f),
            CoinDef(13, 62f, 4.2f), CoinDef(14, 70.8f, 4.8f), CoinDef(15, 73f, 1.5f)
        )

        val enemies = listOf(
            EnemyDef(1, x = 8.5f, y = 0.5f, minX = 6f, maxX = 9.8f, speed = 2.0f),
            EnemyDef(2, x = 24f, y = 4.2f, minX = 22.2f, maxX = 25.8f, speed = 1.9f, isSpiky = true),
            EnemyDef(3, x = 34f, y = 0.5f, minX = 30f, maxX = 35.5f, speed = 2.2f),
            EnemyDef(4, x = 41f, y = 0.5f, minX = 38.8f, maxX = 43.2f, speed = 2.4f, isSpiky = true),
            EnemyDef(5, x = 62f, y = 3.6f, minX = 60.5f, maxX = 63.5f, speed = 1.8f)
        )

        val decors = buildBackgroundDecors(lengthX = 86f, castleX = 80.5f)

        return LevelDef(
            id = 3,
            number = 3,
            nameResId = R.string.level_3_name,
            skyTopRgb = Triple(0.95f, 0.45f, 0.25f),    // Sunset adventure sky
            skyBottomRgb = Triple(0.99f, 0.82f, 0.52f),
            lengthX = 86f,
            flagX = 76f,
            flagY = 0.9f,
            blocks = blocks,
            coins = coins,
            enemies = enemies,
            decors = decors
        )
    }

    private fun buildBackgroundDecors(lengthX: Float, castleX: Float): List<DecorDef> {
        val list = mutableListOf<DecorDef>()
        var x = 2f
        var idx = 0
        while (x < lengthX - 6f) {
            list.add(DecorDef(x = x, y = 7.5f + (idx % 3) * 1.4f, z = -7f - (idx % 2) * 2.5f, scale = 1.0f + (idx % 3) * 0.25f, type = DecorType.CLOUD))
            if (idx % 2 == 0) {
                list.add(DecorDef(x = x + 3f, y = -0.2f, z = -6.5f, scale = 1.3f + (idx % 2) * 0.5f, type = DecorType.HILL))
            } else {
                list.add(DecorDef(x = x + 1.5f, y = 0f, z = -3.8f, scale = 0.95f + (idx % 2) * 0.2f, type = DecorType.TREE))
            }
            x += 8.5f
            idx++
        }
        list.add(DecorDef(x = castleX, y = 0f, z = -1.6f, scale = 1.0f, type = DecorType.CASTLE))
        return list
    }
}
