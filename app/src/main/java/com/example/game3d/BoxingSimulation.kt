package com.example.game3d

import com.example.model.BoxingAction
import com.example.model.BoxingDamageText
import com.example.model.BoxingHudState
import com.example.model.BoxingPhase
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class BoxingSimulation(
    private val onSoundEvent: (SoundEvent) -> Unit = {},
    private val onOutgoingHit: (OutgoingHit) -> Unit = {}
) {
    enum class SoundEvent {
        PUNCH_SWING,
        HIT_LIGHT,
        HIT_HEAVY,
        BLOCK,
        DODGE,
        KO
    }

    data class OutgoingHit(
        val damage: Int,
        val isCritical: Boolean,
        val isBlocked: Boolean,
        val knockX: Float,
        val knockZ: Float,
        val attackerAction: BoxingAction
    )

    data class FighterState(
        var x: Float = -2.1f,
        var y: Float = 0f,
        var z: Float = 0f,
        var vx: Float = 0f,
        var vz: Float = 0f,
        var yawDeg: Float = 90f,
        var hp: Int = 100,
        var maxHp: Int = 100,
        var stamina: Float = 1f,
        var action: BoxingAction = BoxingAction.IDLE,
        var actionTimer: Float = 0f,
        var actionDuration: Float = 0.28f,
        var hitTriggered: Boolean = false,
        var hitFlashTimer: Float = 0f,
        var stunTimer: Float = 0f,
        var walkPhase: Float = 0f,
        var comboCount: Int = 0,
        var squashY: Float = 1f,
        var dodgeVy: Float = 0f,
        var hero: HeroAvatar = HeroAvatar.YUSUF,
        var costume: HeroCostume = HeroCostume.ORIGINAL
    ) {
        val damageRatio: Float
            get() = (1f - hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)

        val actionProgress: Float
            get() = if (actionDuration > 0.001f) (actionTimer / actionDuration).coerceIn(0f, 1f) else 0f
    }

    data class BoxingParticle(
        var x: Float,
        var y: Float,
        var z: Float,
        var vx: Float,
        var vy: Float,
        var vz: Float,
        var r: Float,
        var g: Float,
        var b: Float,
        var size: Float,
        var life: Float,
        val maxLife: Float
    )

    data class BoxingShockwave(
        var x: Float,
        var y: Float,
        var z: Float,
        var r: Float,
        var g: Float,
        var b: Float,
        var life: Float,
        val maxLife: Float
    )

    private val lock = Any()

    val ringHalfW = 4.4f
    val ringHalfD = 2.9f

    val player = FighterState(x = -2.1f, z = 0f, yawDeg = 90f)
    val opponent = FighterState(x = 2.1f, z = 0f, yawDeg = -90f, hero = HeroAvatar.SALIHA)

    val particles = mutableListOf<BoxingParticle>()
    val shockwaves = mutableListOf<BoxingShockwave>()
    private val popups = mutableListOf<BoxingDamageText>()

    var phase: BoxingPhase = BoxingPhase.FIGHTING
        private set
    var isLanMatch: Boolean = false
        private set
    var worldTime: Float = 0f
        private set
    var roundTimerSec: Float = 90f
        private set
    var screenShake: Float = 0f
        private set

    private var joyX = 0f
    private var joyZ = 0f
    private var blockHeld = false
    private var nextComboLeft = true
    private var nextPopupId = 1

    // Bot AI state
    private var aiThinkTimer = 0f
    private var aiStrafeSign = 1f
    private var aiWantBlockTimer = 0f

    fun startMatch(
        localHero: HeroAvatar,
        localCostume: HeroCostume,
        opponentHero: HeroAvatar,
        opponentCostume: HeroCostume,
        isLan: Boolean,
        isHostSide: Boolean
    ) = synchronized(lock) {
        isLanMatch = isLan
        phase = BoxingPhase.FIGHTING
        roundTimerSec = 90f
        worldTime = 0f
        screenShake = 0f
        joyX = 0f
        joyZ = 0f
        blockHeld = false
        aiThinkTimer = 0.25f
        aiWantBlockTimer = 0f

        val startLocalX = if (!isLan || isHostSide) -2.1f else 2.1f
        val startOppX = -startLocalX

        resetFighter(player, startLocalX, if (startLocalX < 0) 90f else -90f, localHero, localCostume)
        resetFighter(opponent, startOppX, if (startOppX < 0) 90f else -90f, opponentHero, opponentCostume)

        particles.clear()
        shockwaves.clear()
        popups.clear()
    }

    private fun resetFighter(
        f: FighterState,
        x: Float,
        yaw: Float,
        hero: HeroAvatar,
        costume: HeroCostume
    ) {
        f.x = x
        f.y = 0f
        f.z = 0f
        f.vx = 0f
        f.vz = 0f
        f.yawDeg = yaw
        f.hp = 100
        f.maxHp = 100
        f.stamina = 1f
        f.action = BoxingAction.IDLE
        f.actionTimer = 0f
        f.actionDuration = 0.28f
        f.hitTriggered = false
        f.hitFlashTimer = 0f
        f.stunTimer = 0f
        f.walkPhase = 0f
        f.comboCount = 0
        f.squashY = 1f
        f.dodgeVy = 0f
        f.hero = hero
        f.costume = costume
    }

    fun updateLocalHeroAppearance(hero: HeroAvatar, costume: HeroCostume) = synchronized(lock) {
        player.hero = hero
        player.costume = costume
    }

    fun setJoystick(axisX: Float, axisY: Float) = synchronized(lock) {
        joyX = axisX.coerceIn(-1f, 1f)
        // Down on joystick (+Y) moves closer to camera (+Z), up (-Y) moves deeper into ring (-Z)
        joyZ = axisY.coerceIn(-1f, 1f)
    }

    fun setBlockHeld(held: Boolean) = synchronized(lock) {
        blockHeld = held
    }

    fun triggerPunch() = synchronized(lock) {
        if (phase != BoxingPhase.FIGHTING) return@synchronized
        if (player.stunTimer > 0f || player.action == BoxingAction.DODGE || player.action == BoxingAction.HURT) return@synchronized
        if (player.action == BoxingAction.JAB_LEFT || player.action == BoxingAction.CROSS_RIGHT || player.action == BoxingAction.UPPERCUT) {
            return@synchronized
        }
        if (player.stamina < 0.14f) return@synchronized

        player.stamina = (player.stamina - 0.16f).coerceAtLeast(0f)
        player.action = if (nextComboLeft) BoxingAction.JAB_LEFT else BoxingAction.CROSS_RIGHT
        nextComboLeft = !nextComboLeft
        player.actionTimer = 0f
        player.actionDuration = 0.28f
        player.hitTriggered = false
        onSoundEvent(SoundEvent.PUNCH_SWING)
    }

    fun triggerUppercut() = synchronized(lock) {
        if (phase != BoxingPhase.FIGHTING) return@synchronized
        if (player.stunTimer > 0f || player.action == BoxingAction.DODGE || player.action == BoxingAction.HURT) return@synchronized
        if (player.action == BoxingAction.UPPERCUT) return@synchronized
        if (player.stamina < 0.28f) return@synchronized

        player.stamina = (player.stamina - 0.30f).coerceAtLeast(0f)
        player.action = BoxingAction.UPPERCUT
        player.actionTimer = 0f
        player.actionDuration = 0.44f
        player.hitTriggered = false
        onSoundEvent(SoundEvent.PUNCH_SWING)
    }

    fun triggerDodge() = synchronized(lock) {
        if (phase != BoxingPhase.FIGHTING) return@synchronized
        if (player.stunTimer > 0f || player.action == BoxingAction.DODGE || player.action == BoxingAction.HURT) return@synchronized
        if (player.stamina < 0.18f) return@synchronized

        player.stamina = (player.stamina - 0.20f).coerceAtLeast(0f)
        player.action = BoxingAction.DODGE
        player.actionTimer = 0f
        player.actionDuration = 0.30f
        player.dodgeVy = 4.6f
        val dirX = if (abs(joyX) > 0.1f) joyX else if (player.x < opponent.x) -1f else 1f
        val dirZ = if (abs(joyZ) > 0.1f) joyZ else 0.5f
        val len = hypot(dirX, dirZ).coerceAtLeast(0.01f)
        player.vx = (dirX / len) * 9.5f
        player.vz = (dirZ / len) * 8.0f
        spawnBurst(player.x, 0.2f, player.z, 0.92f, 0.95f, 1.0f, 6)
        onSoundEvent(SoundEvent.DODGE)
    }

    fun pauseGame() = synchronized(lock) {
        if (phase == BoxingPhase.FIGHTING) phase = BoxingPhase.PAUSED
    }

    fun resumeGame() = synchronized(lock) {
        if (phase == BoxingPhase.PAUSED) phase = BoxingPhase.FIGHTING
    }

    fun applyRemoteState(
        x: Float,
        z: Float,
        yawDeg: Float,
        hp: Int,
        stamina: Float,
        action: BoxingAction,
        actionProgress: Float,
        hitFlash: Float,
        walkPhase: Float,
        hero: HeroAvatar,
        costume: HeroCostume
    ) = synchronized(lock) {
        opponent.x = x.coerceIn(-ringHalfW, ringHalfW)
        opponent.z = z.coerceIn(-ringHalfD, ringHalfD)
        opponent.yawDeg = yawDeg
        opponent.hp = hp.coerceIn(0, opponent.maxHp)
        opponent.stamina = stamina.coerceIn(0f, 1f)
        opponent.action = action
        opponent.actionDuration = when (action) {
            BoxingAction.UPPERCUT -> 0.44f
            BoxingAction.JAB_LEFT, BoxingAction.CROSS_RIGHT -> 0.28f
            BoxingAction.DODGE -> 0.30f
            BoxingAction.HURT -> 0.26f
            else -> 0.28f
        }
        opponent.actionTimer = actionProgress * opponent.actionDuration
        opponent.hitFlashTimer = maxOf(opponent.hitFlashTimer, hitFlash)
        opponent.walkPhase = walkPhase
        opponent.hero = hero
        opponent.costume = costume

        if (opponent.hp <= 0 && phase == BoxingPhase.FIGHTING) {
            phase = BoxingPhase.KO_WIN
            onSoundEvent(SoundEvent.KO)
        }
    }

    fun applyIncomingHitFromRemote(
        damage: Int,
        isCritical: Boolean,
        isBlocked: Boolean,
        knockX: Float,
        knockZ: Float
    ) = synchronized(lock) {
        if (phase != BoxingPhase.FIGHTING) return@synchronized
        if (player.action == BoxingAction.DODGE) {
            addPopup("KAÇTI!", isCritical = false, isBlocked = true, targetIsOpponent = false, worldX = player.x)
            return@synchronized
        }
        val actualBlock = isBlocked || player.action == BoxingAction.BLOCK
        val finalDmg = if (actualBlock && !isBlocked) (damage * 0.28f).toInt().coerceAtLeast(2) else damage
        applyDamageInternal(
            attacker = opponent,
            defender = player,
            defenderIsOpponent = false,
            damage = finalDmg,
            isCritical = isCritical && !actualBlock,
            isBlocked = actualBlock,
            knockX = knockX,
            knockZ = knockZ
        )
    }

    fun step(dtRaw: Float) = synchronized(lock) {
        val dt = dtRaw.coerceIn(0.001f, 0.04f)
        worldTime += dt
        screenShake = (screenShake - dt * 1.8f).coerceAtLeast(0f)

        updateParticlesAndPopups(dt)

        if (phase != BoxingPhase.FIGHTING) return@synchronized

        roundTimerSec = (roundTimerSec - dt).coerceAtLeast(0f)
        if (roundTimerSec <= 0f) {
            phase = if (player.hp >= opponent.hp) BoxingPhase.TIME_WIN else BoxingPhase.TIME_LOSS
            onSoundEvent(SoundEvent.KO)
            return@synchronized
        }

        // Update local fighter movement & action
        stepFighterPhysics(player, opponent, joyX, joyZ, blockHeld, dt)

        // Check local fighter punch hits
        checkAttackCollision(attacker = player, defender = opponent, defenderIsOpponent = true)

        if (!isLanMatch) {
            stepAiOpponent(dt)
            checkAttackCollision(attacker = opponent, defender = player, defenderIsOpponent = false)
        } else {
            // Smooth decay of opponent's local flash/hit squash
            opponent.hitFlashTimer = (opponent.hitFlashTimer - dt).coerceAtLeast(0f)
            opponent.squashY += (1f - opponent.squashY) * minOf(1f, dt * 12f)
        }
    }

    private fun stepFighterPhysics(
        f: FighterState,
        other: FighterState,
        inputX: Float,
        inputZ: Float,
        wantBlock: Boolean,
        dt: Float
    ) {
        f.hitFlashTimer = (f.hitFlashTimer - dt).coerceAtLeast(0f)
        f.stunTimer = (f.stunTimer - dt).coerceAtLeast(0f)
        f.squashY += (1f - f.squashY) * minOf(1f, dt * 12f)

        // Vertical hop physics during dodge
        if (f.y > 0f || f.dodgeVy > 0f) {
            f.dodgeVy -= 22f * dt
            f.y += f.dodgeVy * dt
            if (f.y <= 0f) {
                f.y = 0f
                f.dodgeVy = 0f
                f.squashY = 0.82f
            }
        }

        // Action timer progression
        when (f.action) {
            BoxingAction.JAB_LEFT,
            BoxingAction.CROSS_RIGHT,
            BoxingAction.UPPERCUT,
            BoxingAction.DODGE,
            BoxingAction.HURT -> {
                f.actionTimer += dt
                if (f.actionTimer >= f.actionDuration) {
                    f.action = if (wantBlock && f.stunTimer <= 0f) BoxingAction.BLOCK else BoxingAction.IDLE
                    f.actionTimer = 0f
                }
            }
            BoxingAction.BLOCK -> {
                if (!wantBlock || f.stunTimer > 0f) {
                    f.action = BoxingAction.IDLE
                }
            }
            BoxingAction.IDLE -> {
                if (wantBlock && f.stunTimer <= 0f) {
                    f.action = BoxingAction.BLOCK
                }
            }
        }

        // Stamina recovery
        val regenRate = if (f.action == BoxingAction.BLOCK) 0.14f else 0.34f
        if (f.action == BoxingAction.IDLE || f.action == BoxingAction.BLOCK) {
            f.stamina = (f.stamina + regenRate * dt).coerceIn(0f, 1f)
        }

        // Horizontal velocity
        val canWalk = f.stunTimer <= 0f && f.action != BoxingAction.DODGE && f.action != BoxingAction.HURT
        if (canWalk) {
            val moveSpeed = when (f.action) {
                BoxingAction.BLOCK -> 2.1f
                BoxingAction.JAB_LEFT, BoxingAction.CROSS_RIGHT, BoxingAction.UPPERCUT -> 1.8f
                else -> 4.8f
            }
            val mag = hypot(inputX, inputZ)
            val normX = if (mag > 1f) inputX / mag else inputX
            val normZ = if (mag > 1f) inputZ / mag else inputZ
            val targetVx = if (mag > 0.08f) normX * moveSpeed else 0f
            val targetVz = if (mag > 0.08f) normZ * moveSpeed else 0f
            f.vx += (targetVx - f.vx) * minOf(1f, dt * 13f)
            f.vz += (targetVz - f.vz) * minOf(1f, dt * 13f)
        } else {
            f.vx *= (1f - minOf(0.95f, dt * 7f))
            f.vz *= (1f - minOf(0.95f, dt * 7f))
        }

        f.x = (f.x + f.vx * dt).coerceIn(-ringHalfW, ringHalfW)
        f.z = (f.z + f.vz * dt).coerceIn(-ringHalfD, ringHalfD)

        // Prevent fighters from overlapping inside each other
        val dx = f.x - other.x
        val dz = f.z - other.z
        val dist = hypot(dx, dz)
        val minSep = 1.05f
        if (dist < minSep && dist > 0.001f) {
            val push = (minSep - dist) * 0.55f
            f.x = (f.x + (dx / dist) * push).coerceIn(-ringHalfW, ringHalfW)
            f.z = (f.z + (dz / dist) * push).coerceIn(-ringHalfD, ringHalfD)
        }

        // Walk cycle
        val speed = hypot(f.vx, f.vz)
        if (speed > 0.35f) {
            f.walkPhase += dt * (8f + speed * 1.4f)
        }

        // Smoothly face opponent
        val faceDx = other.x - f.x
        val faceDz = other.z - f.z
        if (hypot(faceDx, faceDz) > 0.05f) {
            val targetYaw = Math.toDegrees(atan2(faceDx.toDouble(), faceDz.toDouble())).toFloat()
            var diff = targetYaw - f.yawDeg
            while (diff > 180f) diff -= 360f
            while (diff < -180f) diff += 360f
            f.yawDeg += diff * minOf(1f, dt * 12f)
        }
    }

    private fun checkAttackCollision(
        attacker: FighterState,
        defender: FighterState,
        defenderIsOpponent: Boolean
    ) {
        val isPunch = attacker.action == BoxingAction.JAB_LEFT ||
            attacker.action == BoxingAction.CROSS_RIGHT ||
            attacker.action == BoxingAction.UPPERCUT
        if (!isPunch || attacker.hitTriggered) return

        val p = attacker.actionProgress
        if (p < 0.36f || p > 0.68f) return

        val reach = if (attacker.action == BoxingAction.UPPERCUT) 1.95f else 1.80f
        val dx = defender.x - attacker.x
        val dz = defender.z - attacker.z
        val dist = hypot(dx, dz)
        if (dist > reach) return

        // Invulnerable mid-dodge
        if (defender.action == BoxingAction.DODGE) {
            attacker.hitTriggered = true
            addPopup("KAÇTI!", isCritical = false, isBlocked = true, targetIsOpponent = defenderIsOpponent, worldX = defender.x)
            return
        }

        attacker.hitTriggered = true

        val isCrit = attacker.action == BoxingAction.UPPERCUT
        val isBlocked = defender.action == BoxingAction.BLOCK
        val baseDmg = when (attacker.action) {
            BoxingAction.UPPERCUT -> 22
            BoxingAction.CROSS_RIGHT -> 13
            else -> 11
        }
        val finalDmg = if (isBlocked) (baseDmg * 0.25f).toInt().coerceAtLeast(3) else baseDmg + minOf(4, attacker.comboCount)
        val len = dist.coerceAtLeast(0.01f)
        val knockMag = if (isBlocked) 2.2f else if (isCrit) 7.5f else 4.2f
        val knockX = (dx / len) * knockMag
        val knockZ = (dz / len) * knockMag

        if (isLanMatch && !defenderIsOpponent) {
            // Remote hits on local are authoritative from remote packets
            return
        }

        if (isLanMatch && defenderIsOpponent) {
            // Notify LAN peer immediately and show instant feedback locally
            onOutgoingHit(
                OutgoingHit(
                    damage = finalDmg,
                    isCritical = isCrit && !isBlocked,
                    isBlocked = isBlocked,
                    knockX = knockX,
                    knockZ = knockZ,
                    attackerAction = attacker.action
                )
            )
            applyDamageInternal(
                attacker = attacker,
                defender = defender,
                defenderIsOpponent = true,
                damage = finalDmg,
                isCritical = isCrit && !isBlocked,
                isBlocked = isBlocked,
                knockX = knockX,
                knockZ = knockZ
            )
        } else {
            applyDamageInternal(
                attacker = attacker,
                defender = defender,
                defenderIsOpponent = defenderIsOpponent,
                damage = finalDmg,
                isCritical = isCrit && !isBlocked,
                isBlocked = isBlocked,
                knockX = knockX,
                knockZ = knockZ
            )
        }
    }

    private fun applyDamageInternal(
        attacker: FighterState,
        defender: FighterState,
        defenderIsOpponent: Boolean,
        damage: Int,
        isCritical: Boolean,
        isBlocked: Boolean,
        knockX: Float,
        knockZ: Float
    ) {
        defender.hp = (defender.hp - damage).coerceAtLeast(0)
        defender.hitFlashTimer = if (isCritical) 0.45f else 0.28f
        defender.vx += knockX
        defender.vz += knockZ
        defender.squashY = if (isBlocked) 0.92f else 0.78f

        if (isBlocked) {
            attacker.comboCount = 0
            onSoundEvent(SoundEvent.BLOCK)
            spawnShockwave(defender.x, 1.25f, defender.z, 0.35f, 0.85f, 1.0f)
            spawnBurst(defender.x, 1.25f, defender.z, 0.4f, 0.9f, 1.0f, 8)
            addPopup("-$damage BLOK!", isCritical = false, isBlocked = true, targetIsOpponent = defenderIsOpponent, worldX = defender.x)
        } else {
            attacker.comboCount += 1
            defender.action = BoxingAction.HURT
            defender.actionTimer = 0f
            defender.actionDuration = if (isCritical) 0.38f else 0.24f
            if (isCritical) {
                defender.stunTimer = 0.45f
                screenShake = 0.42f
                onSoundEvent(SoundEvent.HIT_HEAVY)
                spawnShockwave(defender.x, 1.45f, defender.z, 1.0f, 0.35f, 0.12f)
                spawnBurst(defender.x, 1.45f, defender.z, 1.0f, 0.84f, 0.14f, 16)
                addPopup("-$damage KRİTİK!", isCritical = true, isBlocked = false, targetIsOpponent = defenderIsOpponent, worldX = defender.x)
            } else {
                screenShake = maxOf(screenShake, 0.20f)
                onSoundEvent(SoundEvent.HIT_LIGHT)
                spawnShockwave(defender.x, 1.35f, defender.z, 1.0f, 0.78f, 0.20f)
                spawnBurst(defender.x, 1.35f, defender.z, 1.0f, 0.45f, 0.18f, 10)
                val suffix = if (attacker.comboCount >= 3) " (${attacker.comboCount}x)" else ""
                addPopup("-$damage$suffix", isCritical = false, isBlocked = false, targetIsOpponent = defenderIsOpponent, worldX = defender.x)
            }
        }

        if (defender.hp <= 0) {
            phase = if (defenderIsOpponent) BoxingPhase.KO_WIN else BoxingPhase.KO_LOSS
            screenShake = 0.60f
            onSoundEvent(SoundEvent.KO)
        }
    }

    private fun stepAiOpponent(dt: Float) {
        aiThinkTimer -= dt
        aiWantBlockTimer = (aiWantBlockTimer - dt).coerceAtLeast(0f)

        val dx = player.x - opponent.x
        val dz = player.z - opponent.z
        val dist = hypot(dx, dz).coerceAtLeast(0.01f)

        if (aiThinkTimer <= 0f) {
            aiThinkTimer = Random.nextFloat() * 0.22f + 0.18f
            if (Random.nextFloat() < 0.25f) aiStrafeSign = -aiStrafeSign

            val playerAttacking = player.action == BoxingAction.JAB_LEFT ||
                player.action == BoxingAction.CROSS_RIGHT ||
                player.action == BoxingAction.UPPERCUT

            if (playerAttacking && dist < 2.2f && Random.nextFloat() < 0.45f) {
                if (Random.nextFloat() < 0.30f && opponent.stamina > 0.25f) {
                    opponent.stamina -= 0.20f
                    opponent.action = BoxingAction.DODGE
                    opponent.actionTimer = 0f
                    opponent.actionDuration = 0.30f
                    opponent.dodgeVy = 4.2f
                    opponent.vx = -(dx / dist) * 7.5f
                    opponent.vz = aiStrafeSign * 6.0f
                } else {
                    aiWantBlockTimer = 0.42f
                }
            } else if (dist < 1.78f && opponent.stunTimer <= 0f &&
                opponent.action != BoxingAction.HURT && opponent.action != BoxingAction.DODGE
            ) {
                val roll = Random.nextFloat()
                if (roll < 0.28f && opponent.stamina >= 0.30f) {
                    opponent.stamina -= 0.30f
                    opponent.action = BoxingAction.UPPERCUT
                    opponent.actionTimer = 0f
                    opponent.actionDuration = 0.44f
                    opponent.hitTriggered = false
                    onSoundEvent(SoundEvent.PUNCH_SWING)
                } else if (roll < 0.80f && opponent.stamina >= 0.16f) {
                    opponent.stamina -= 0.16f
                    opponent.action = if (Random.nextBoolean()) BoxingAction.JAB_LEFT else BoxingAction.CROSS_RIGHT
                    opponent.actionTimer = 0f
                    opponent.actionDuration = 0.28f
                    opponent.hitTriggered = false
                    onSoundEvent(SoundEvent.PUNCH_SWING)
                }
            }
        }

        val desiredDist = 1.45f
        val dirX = dx / dist
        val dirZ = dz / dist
        val moveTowards = when {
            dist > desiredDist + 0.25f -> 0.85f
            dist < desiredDist - 0.30f -> -0.55f
            else -> 0f
        }
        val strafe = 0.48f * aiStrafeSign
        val inputX = dirX * moveTowards - dirZ * strafe
        val inputZ = dirZ * moveTowards + dirX * strafe

        stepFighterPhysics(opponent, player, inputX, inputZ, aiWantBlockTimer > 0f, dt)
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        repeat(count) {
            val angle = Random.nextFloat() * 6.28f
            val speed = 2.0f + Random.nextFloat() * 4.5f
            particles.add(
                BoxingParticle(
                    x = x,
                    y = y,
                    z = z,
                    vx = cos(angle) * speed,
                    vy = 1.8f + Random.nextFloat() * 4.2f,
                    vz = sin(angle) * speed,
                    r = r,
                    g = g,
                    b = b,
                    size = 0.09f + Random.nextFloat() * 0.09f,
                    life = 0.42f,
                    maxLife = 0.42f
                )
            )
        }
    }

    private fun spawnShockwave(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float) {
        shockwaves.add(
            BoxingShockwave(
                x = x,
                y = y,
                z = z,
                r = r,
                g = g,
                b = b,
                life = 0.32f,
                maxLife = 0.32f
            )
        )
    }

    private fun addPopup(
        text: String,
        isCritical: Boolean,
        isBlocked: Boolean,
        targetIsOpponent: Boolean,
        worldX: Float
    ) {
        val offsetFrac = (worldX / ringHalfW).coerceIn(-0.85f, 0.85f) * 0.35f
        popups.add(
            BoxingDamageText(
                id = nextPopupId++,
                text = text,
                isCritical = isCritical,
                isBlocked = isBlocked,
                targetIsOpponent = targetIsOpponent,
                age = 0f,
                offsetXFraction = offsetFrac
            )
        )
        if (popups.size > 8) {
            popups.removeAt(0)
        }
    }

    private fun updateParticlesAndPopups(dt: Float) {
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIt.remove()
            } else {
                p.vy -= 14f * dt
                p.x += p.vx * dt
                p.y = (p.y + p.vy * dt).coerceAtLeast(0.05f)
                p.z += p.vz * dt
            }
        }

        val sIt = shockwaves.iterator()
        while (sIt.hasNext()) {
            val s = sIt.next()
            s.life -= dt
            if (s.life <= 0f) sIt.remove()
        }

        for (i in popups.indices.reversed()) {
            val updated = popups[i].copy(age = popups[i].age + dt)
            if (updated.age >= 0.95f) {
                popups.removeAt(i)
            } else {
                popups[i] = updated
            }
        }
    }

    fun snapshotHud(isMuted: Boolean): BoxingHudState = synchronized(lock) {
        BoxingHudState(
            playerHp = player.hp,
            opponentHp = opponent.hp,
            maxHp = player.maxHp,
            playerStamina = player.stamina,
            opponentStamina = opponent.stamina,
            playerCombo = player.comboCount,
            roundTimeSec = roundTimerSec.toInt(),
            phase = phase,
            opponentHero = opponent.hero,
            opponentCostume = opponent.costume,
            isLanMatch = isLanMatch,
            isMuted = isMuted,
            popups = popups.toList()
        )
    }

    fun <T> withLock(block: (BoxingSimulation) -> T): T = synchronized(lock) { block(this) }
}
