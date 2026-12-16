package com.example.game3d

import com.example.data.LevelCatalog
import com.example.model.BlockType
import com.example.model.GameHudState
import com.example.model.GamePhase
import com.example.model.LevelDef
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameSimulation(
    private val onSoundEvent: (SoundEvent) -> Unit = {}
) {
    enum class SoundEvent {
        JUMP, COIN, BLOCK_BUMP, STOMP, POWER_UP, HURT, VICTORY, GAME_OVER
    }

    data class RuntimeBlock(
        val baseX: Float,
        val baseY: Float,
        val z: Float,
        val width: Float,
        val height: Float,
        val depth: Float,
        var type: BlockType,
        val hasStar: Boolean,
        val moveRangeX: Float,
        val moveSpeed: Float,
        var x: Float = baseX,
        var y: Float = baseY,
        var prevX: Float = baseX,
        var bumpTimer: Float = 0f
    )

    data class RuntimeCoin(
        val id: Int,
        val x: Float,
        val y: Float,
        val z: Float,
        var collected: Boolean = false
    )

    data class RuntimeEnemy(
        val id: Int,
        var x: Float,
        var y: Float,
        val z: Float,
        val minX: Float,
        val maxX: Float,
        var vx: Float,
        val isSpiky: Boolean,
        var alive: Boolean = true,
        var squashTimer: Float = 0f
    )

    data class PopItem(
        var x: Float,
        var y: Float,
        var vy: Float,
        val isStar: Boolean,
        var timer: Float = 0.7f
    )

    data class Particle(
        var x: Float,
        var y: Float,
        var z: Float,
        var vx: Float,
        var vy: Float,
        var vz: Float,
        var r: Float,
        var g: Float,
        var b: Float,
        var life: Float,
        val maxLife: Float,
        val size: Float
    )

    @Volatile
    var level: LevelDef = LevelCatalog.getLevel(1)
        private set

    val blocks = mutableListOf<RuntimeBlock>()
    val coins = mutableListOf<RuntimeCoin>()
    val enemies = mutableListOf<RuntimeEnemy>()
    val popItems = mutableListOf<PopItem>()
    val particles = mutableListOf<Particle>()

    // Player physics state
    var playerX: Float = 2.5f
        private set
    var playerY: Float = 1.2f
        private set
    var playerVx: Float = 0f
        private set
    var playerVy: Float = 0f
        private set
    var facingRight: Boolean = true
        private set
    var visualYawDeg: Float = 20f
        private set
    var isGrounded: Boolean = false
        private set
    var walkPhase: Float = 0f
        private set
    var squashY: Float = 1f
        private set

    var lastSafeX: Float = 2.5f
        private set
    var lastSafeY: Float = 1.5f
        private set

    var worldTime: Float = 0f
        private set
    var score: Int = 0
        private set
    var coinsCollected: Int = 0
        private set
    var lives: Int = 3
        private set
    var phase: GamePhase = GamePhase.PLAYING
        private set

    var invulnTimer: Float = 0f
        private set
    var starTimer: Float = 0f
        private set

    // Responsive jump helpers
    private var coyoteTimer: Float = 0f
    private var jumpBufferTimer: Float = 0f
    private var flagSlideTimer: Float = 0f
    var flagReached: Boolean = false
        private set

    // Input flags
    @Volatile
    private var inputMoveAxis: Float = 0f
    @Volatile
    private var inputJumpHeld: Boolean = false
    @Volatile
    private var prevJumpHeld: Boolean = false

    val playerHalfWidth = 0.36f
    val playerHeight = 1.25f

    private val lock = Any()

    init {
        loadLevel(1, resetScore = true)
    }

    fun loadLevel(levelNumber: Int, resetScore: Boolean = false) {
        synchronized(lock) {
            level = LevelCatalog.getLevel(levelNumber)
            blocks.clear()
            level.blocks.forEach { b ->
                blocks.add(
                    RuntimeBlock(
                        baseX = b.x,
                        baseY = b.y,
                        z = b.z,
                        width = b.width,
                        height = b.height,
                        depth = b.depth,
                        type = b.type,
                        hasStar = b.hasStar,
                        moveRangeX = b.moveRangeX,
                        moveSpeed = b.moveSpeed
                    )
                )
            }
            coins.clear()
            level.coins.forEach { c ->
                coins.add(RuntimeCoin(c.id, c.x, c.y, c.z))
            }
            enemies.clear()
            level.enemies.forEach { e ->
                enemies.add(
                    RuntimeEnemy(
                        id = e.id,
                        x = e.x,
                        y = e.y,
                        z = e.z,
                        minX = e.minX,
                        maxX = e.maxX,
                        vx = -e.speed,
                        isSpiky = e.isSpiky
                    )
                )
            }
            popItems.clear()
            particles.clear()

            playerX = 2.5f
            playerY = 0.8f
            playerVx = 0f
            playerVy = 0f
            lastSafeX = 2.5f
            lastSafeY = 1.0f
            facingRight = true
            visualYawDeg = 42f
            isGrounded = false
            walkPhase = 0f
            squashY = 1f
            invulnTimer = 0f
            starTimer = 0f
            coyoteTimer = 0f
            jumpBufferTimer = 0f
            flagReached = false
            flagSlideTimer = 0f
            phase = GamePhase.PLAYING

            if (resetScore) {
                score = 0
                coinsCollected = 0
                lives = 3
            }
        }
    }

    fun setControls(left: Boolean, right: Boolean, jump: Boolean) {
        inputMoveAxis = ((if (right) 1f else 0f) - (if (left) 1f else 0f))
        setJumpControl(jump)
    }

    fun setJoystickAxis(axisX: Float) {
        inputMoveAxis = axisX.coerceIn(-1f, 1f)
    }

    fun setJumpControl(jump: Boolean) {
        if (jump && !prevJumpHeld) {
            jumpBufferTimer = 0.20f
        }
        inputJumpHeld = jump
        prevJumpHeld = jump
    }

    fun pauseGame() {
        synchronized(lock) {
            if (phase == GamePhase.PLAYING) {
                phase = GamePhase.PAUSED
            }
        }
    }

    fun resumeGame() {
        synchronized(lock) {
            if (phase == GamePhase.PAUSED) {
                phase = GamePhase.PLAYING
            }
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.04f)
        synchronized(lock) {
            worldTime += dt
            updateParticles(dt)
            updatePopItems(dt)

            if (phase != GamePhase.PLAYING) return

            if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
            if (starTimer > 0f) starTimer = max(0f, starTimer - dt)
            squashY += (1f - squashY) * min(1f, dt * 12f)

            // Handle flagpole celebration slide
            if (flagReached) {
                flagSlideTimer += dt
                playerX += (level.flagX - playerX) * min(1f, dt * 10f)
                if (playerY > level.flagY + 0.15f) {
                    playerY = max(level.flagY, playerY - 4.5f * dt)
                }
                if (flagSlideTimer >= 1.15f) {
                    phase = if (level.number >= LevelCatalog.levels.size) {
                        GamePhase.ALL_COMPLETE
                    } else {
                        GamePhase.LEVEL_COMPLETE
                    }
                }
                return
            }

            // Update moving blocks and bump animations
            var carriedByPlatformDx = 0f
            for (b in blocks) {
                b.prevX = b.x
                if (b.type == BlockType.MOVING && b.moveRangeX > 0f) {
                    b.x = b.baseX + sin(worldTime * b.moveSpeed) * b.moveRangeX
                }
                if (b.bumpTimer > 0f) {
                    b.bumpTimer = max(0f, b.bumpTimer - dt)
                    val t = b.bumpTimer / 0.18f
                    b.y = b.baseY + sin(t * PI.toFloat()) * 0.28f
                } else {
                    b.y = b.baseY
                }
            }

            // Check if standing on a moving platform
            if (isGrounded) {
                for (b in blocks) {
                    if (b.type == BlockType.MOVING) {
                        val blockTop = b.y + b.height * 0.5f
                        val onTop = abs(playerY - blockTop) < 0.12f &&
                            playerX + playerHalfWidth > b.x - b.width * 0.5f &&
                            playerX - playerHalfWidth < b.x + b.width * 0.5f
                        if (onTop) {
                            carriedByPlatformDx = b.x - b.prevX
                            break
                        }
                    }
                }
            }

            // Horizontal movement (smooth analog joystick axis -1f..1f)
            val maxSpeed = if (starTimer > 0f) 8.4f else 6.6f
            val accel = if (isGrounded) 38f else 26f
            val friction = if (isGrounded) 34f else 10f

            val rawAxis = inputMoveAxis
            val moveAxis = if (abs(rawAxis) > 0.08f) rawAxis.coerceIn(-1f, 1f) else 0f
            if (moveAxis != 0f) {
                facingRight = moveAxis > 0f
                val targetVx = moveAxis * maxSpeed
                val step = accel * dt
                playerVx = when {
                    abs(targetVx - playerVx) <= step -> targetVx
                    targetVx > playerVx -> playerVx + step
                    else -> playerVx - step
                }
            } else {
                val decel = friction * dt
                if (abs(playerVx) <= decel) {
                    playerVx = 0f
                } else {
                    playerVx -= kotlin.math.sign(playerVx) * decel
                }
            }

            // Smooth 3D yaw: +58° facing right, -58° facing left, +16°/-16° when idle so full 3D outfit & face shine
            val targetYaw = when {
                abs(playerVx) > 0.35f -> if (facingRight) 34f else -34f
                else -> if (facingRight) 8f else -8f
            }
            visualYawDeg += (targetYaw - visualYawDeg) * min(1f, dt * 12f)

            // Jump logic with generous coyote time & jump buffer
            if (isGrounded) {
                coyoteTimer = 0.14f
            } else {
                coyoteTimer = max(0f, coyoteTimer - dt)
            }
            if (jumpBufferTimer > 0f) {
                jumpBufferTimer = max(0f, jumpBufferTimer - dt)
            }

            if (jumpBufferTimer > 0f && coyoteTimer > 0f) {
                playerVy = 16.2f
                isGrounded = false
                coyoteTimer = 0f
                jumpBufferTimer = 0f
                squashY = 1.24f
                spawnBurst(playerX, playerY, 0f, 1f, 1f, 1f, 6)
                onSoundEvent(SoundEvent.JUMP)
            }

            // Gentle variable jump height (even a quick tap clears tall pipes comfortably)
            if (!inputJumpHeld && playerVy > 8.2f) {
                playerVy -= 13.5f * dt
            }

            // Gravity
            playerVy = max(-22f, playerVy - 24.5f * dt)

            // Move X & resolve X collisions
            playerX += playerVx * dt + carriedByPlatformDx
            playerX = playerX.coerceIn(0.6f, level.lengthX - 1f)
            resolveHorizontalCollisions()

            // Move Y & resolve Y collisions
            val wasGrounded = isGrounded
            isGrounded = false
            playerY += playerVy * dt
            resolveVerticalCollisions()

            if (!wasGrounded && isGrounded) {
                squashY = 0.78f
            }

            if (isGrounded && playerY >= 0f) {
                // Record safe ground only if standing on solid non-moving ground
                val onGroundBlock = blocks.any { b ->
                    b.type == BlockType.GROUND &&
                        playerX + playerHalfWidth > b.x - b.width * 0.5f + 0.3f &&
                        playerX - playerHalfWidth < b.x + b.width * 0.5f - 0.3f &&
                        abs(playerY - (b.y + b.height * 0.5f)) < 0.15f
                }
                if (onGroundBlock) {
                    lastSafeX = playerX
                    lastSafeY = playerY + 0.4f
                }
            }

            // Walk animation
            if (isGrounded && abs(playerVx) > 0.3f) {
                walkPhase += abs(playerVx) * dt * 2.5f
            } else if (!isGrounded) {
                walkPhase += dt * 3f
            }

            // Collect coins
            for (c in coins) {
                if (!c.collected) {
                    val dx = playerX - c.x
                    val dy = (playerY + playerHeight * 0.5f) - c.y
                    if (dx * dx + dy * dy < 0.85f) {
                        c.collected = true
                        coinsCollected++
                        score += 50
                        spawnBurst(c.x, c.y, c.z, 1.0f, 0.84f, 0.15f, 10)
                        onSoundEvent(SoundEvent.COIN)
                    }
                }
            }

            // Update enemies & check player collisions
            updateEnemies(dt)

            // Fall into pit
            if (playerY < -4.2f) {
                handlePlayerHit(fellInPit = true)
            }

            // Check flagpole victory
            if (playerX >= level.flagX - 0.55f && playerY >= level.flagY - 0.5f) {
                flagReached = true
                flagSlideTimer = 0f
                score += 300 + lives * 100
                spawnBurst(level.flagX, level.flagY + 3f, 0f, 1f, 0.85f, 0.1f, 24)
                onSoundEvent(SoundEvent.VICTORY)
            }
        }
    }

    private fun resolveHorizontalCollisions() {
        val pBottom = playerY + 0.06f
        val pTop = playerY + playerHeight - 0.06f
        for (b in blocks) {
            val bLeft = b.x - b.width * 0.5f
            val bRight = b.x + b.width * 0.5f
            val bBottom = b.y - b.height * 0.5f
            val bTop = b.y + b.height * 0.5f

            if (pTop > bBottom && pBottom < bTop) {
                if (playerX + playerHalfWidth > bLeft && playerX - playerHalfWidth < bRight) {
                    if (playerVx > 0f) {
                        playerX = bLeft - playerHalfWidth
                        playerVx = 0f
                    } else if (playerVx < 0f) {
                        playerX = bRight + playerHalfWidth
                        playerVx = 0f
                    }
                }
            }
        }
    }

    private fun resolveVerticalCollisions() {
        val pLeft = playerX - playerHalfWidth + 0.05f
        val pRight = playerX + playerHalfWidth - 0.05f
        for (b in blocks) {
            val bLeft = b.x - b.width * 0.5f
            val bRight = b.x + b.width * 0.5f
            val bBottom = b.y - b.height * 0.5f
            val bTop = b.y + b.height * 0.5f

            if (pRight > bLeft && pLeft < bRight) {
                // Landing on top
                if (playerVy <= 0f && playerY <= bTop && playerY >= bTop - 0.65f) {
                    playerY = bTop
                    playerVy = 0f
                    isGrounded = true
                }
                // Hitting underside with head
                else if (playerVy > 0f && playerY + playerHeight >= bBottom && playerY + playerHeight <= bBottom + 0.55f) {
                    playerY = bBottom - playerHeight
                    playerVy = -1.5f
                    onBlockBumpedFromBelow(b)
                }
            }
        }
    }

    private fun onBlockBumpedFromBelow(b: RuntimeBlock) {
        if (b.type == BlockType.QUESTION) {
            b.type = BlockType.USED_BLOCK
            b.bumpTimer = 0.18f
            if (b.hasStar) {
                starTimer = 8.0f
                score += 250
                popItems.add(PopItem(b.x, b.y + 0.9f, 4.0f, isStar = true))
                spawnBurst(b.x, b.y + 1.0f, b.z, 1.0f, 0.9f, 0.2f, 18)
                onSoundEvent(SoundEvent.POWER_UP)
            } else {
                coinsCollected++
                score += 100
                popItems.add(PopItem(b.x, b.y + 0.9f, 5.2f, isStar = false))
                spawnBurst(b.x, b.y + 0.9f, b.z, 1.0f, 0.84f, 0.15f, 12)
                onSoundEvent(SoundEvent.COIN)
            }
        } else if (b.type == BlockType.BRICK) {
            b.bumpTimer = 0.14f
            spawnBurst(b.x, b.y, b.z, 0.82f, 0.38f, 0.2f, 6)
            onSoundEvent(SoundEvent.BLOCK_BUMP)
        }
    }

    private fun updateEnemies(dt: Float) {
        for (e in enemies) {
            if (!e.alive) {
                if (e.squashTimer > 0f) e.squashTimer = max(0f, e.squashTimer - dt)
                continue
            }
            e.x += e.vx * dt
            if (e.x <= e.minX) {
                e.x = e.minX
                e.vx = abs(e.vx)
            } else if (e.x >= e.maxX) {
                e.x = e.maxX
                e.vx = -abs(e.vx)
            }

            val dx = abs(playerX - e.x)
            val enemyTop = e.y + 0.42f
            val enemyBottom = e.y - 0.42f
            if (dx < 0.65f && playerY < enemyTop && playerY + playerHeight > enemyBottom) {
                if (starTimer > 0f) {
                    // Star power blasts any enemy
                    e.alive = false
                    e.squashTimer = 0.4f
                    score += 200
                    spawnBurst(e.x, e.y, e.z, 1.0f, 0.7f, 0.1f, 16)
                    onSoundEvent(SoundEvent.STOMP)
                } else if (!e.isSpiky && playerVy < -0.5f && playerY >= e.y + 0.05f) {
                    // Stomp enemy from above
                    e.alive = false
                    e.squashTimer = 0.45f
                    playerVy = 9.2f
                    score += 100
                    spawnBurst(e.x, e.y, e.z, 0.9f, 0.5f, 0.25f, 12)
                    onSoundEvent(SoundEvent.STOMP)
                } else if (invulnTimer <= 0f) {
                    handlePlayerHit(fellInPit = false)
                }
            }
        }
    }

    private fun handlePlayerHit(fellInPit: Boolean) {
        lives--
        spawnBurst(playerX, playerY + 0.5f, 0f, 1f, 0.25f, 0.25f, 14)
        if (lives <= 0) {
            lives = 0
            phase = GamePhase.GAME_OVER
            onSoundEvent(SoundEvent.GAME_OVER)
        } else {
            invulnTimer = 2.0f
            playerVx = 0f
            playerVy = if (fellInPit) 0f else 6.5f
            if (fellInPit) {
                playerX = lastSafeX
                playerY = lastSafeY
            }
            onSoundEvent(SoundEvent.HURT)
        }
    }

    private fun updatePopItems(dt: Float) {
        val it = popItems.iterator()
        while (it.hasNext()) {
            val item = it.next()
            item.timer -= dt
            item.y += item.vy * dt
            item.vy -= 14f * dt
            if (item.timer <= 0f) it.remove()
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.vy -= 12f * dt
            if (p.life <= 0f) it.remove()
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        repeat(count) {
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    z = z,
                    vx = (Random.nextFloat() - 0.5f) * 6f,
                    vy = Random.nextFloat() * 5.5f + 1.5f,
                    vz = (Random.nextFloat() - 0.5f) * 4f,
                    r = r,
                    g = g,
                    b = b,
                    life = 0.45f + Random.nextFloat() * 0.25f,
                    maxLife = 0.7f,
                    size = 0.14f + Random.nextFloat() * 0.10f
                )
            )
        }
    }

    fun snapshotHud(isMuted: Boolean, cameraMode: com.example.model.CameraMode): GameHudState {
        synchronized(lock) {
            val progress = ((playerX - 2.5f) / max(1f, level.flagX - 2.5f)).coerceIn(0f, 1f)
            return GameHudState(
                score = score,
                coinsCollected = coinsCollected,
                lives = lives,
                levelNumber = level.number,
                levelNameResId = level.nameResId,
                progress = progress,
                isMuted = isMuted,
                cameraMode = cameraMode,
                phase = phase,
                hasStarPower = starTimer > 0f,
                starTimeLeftSec = kotlin.math.ceil(starTimer.toDouble()).toInt()
            )
        }
    }

    fun nearestGroundYBelowPlayer(): Float? {
        var bestY: Float? = null
        for (b in blocks) {
            val bLeft = b.x - b.width * 0.5f
            val bRight = b.x + b.width * 0.5f
            val bTop = b.y + b.height * 0.5f
            if (playerX + 0.25f > bLeft && playerX - 0.25f < bRight && bTop <= playerY + 0.12f) {
                if (bestY == null || bTop > bestY) {
                    bestY = bTop
                }
            }
        }
        return bestY
    }

    inline fun <T> withLock(block: (GameSimulation) -> T): T = synchronized(this) { block(this) }
}
