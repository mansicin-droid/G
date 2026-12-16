package com.example.game3d

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.model.BoxingAction
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

data class HeroTextures(
    val headTexId: Int,
    val hairTexId: Int,
    val shirtTexId: Int,
    val hoodieTexId: Int = 0
)

/**
 * Renders detailed, movement-responsive 3D Mario-style hero avatars for Yusuf and Saliha.
 * Uses the child's photo-mapped 3D sculpted head (from built-in or gallery auto-crop)
 * paired with selectable 3D costumes: Original, Labubu, Spider Hero, and Iron Armor.
 */
class HeroCharacter3D(
    private val litProgram: LitColorProgram,
    private val texProgram: TexturedQuadProgram,
    private val cubeMesh: Mesh3D,
    private val sphereMesh: Mesh3D,
    private val cylinderMesh: Mesh3D,
    private val capsuleMesh: Mesh3D,
    private val torusMesh: Mesh3D,
    private val skirtFrustumMesh: Mesh3D,
    private val sculptedHeadMesh: SculptedHeadMesh,
    private val texturedSphereMesh: TexturedMesh3D,
    private val texturedCapsuleMesh: TexturedMesh3D
) {
    private val rootM = FloatArray(16)
    private val pelvisM = FloatArray(16)
    private val torsoM = FloatArray(16)
    private val headM = FloatArray(16)
    private val limbTopM = FloatArray(16)
    private val limbBotM = FloatArray(16)
    private val footM = FloatArray(16)
    private val partM = FloatArray(16)
    private val mvpM = FloatArray(16)

    private var vpMatrixRef: FloatArray = FloatArray(16)
    private var rainbowR = 1f
    private var rainbowG = 1f
    private var rainbowB = 1f
    private var headTintR = 1f
    private var headTintG = 1f
    private var headTintB = 1f

    fun draw(
        sim: GameSimulation,
        hero: HeroAvatar,
        costume: HeroCostume,
        textures: HeroTextures,
        vpMatrix: FloatArray
    ) {
        vpMatrixRef = vpMatrix

        // 1. Dynamic ground drop shadow directly beneath the hero
        sim.nearestGroundYBelowPlayer()?.let { groundY ->
            val heightAbove = (sim.playerY - groundY).coerceIn(0f, 6f)
            val shadowScale = (1f - heightAbove * 0.11f).coerceIn(0.32f, 1f)
            val shadowAlpha = (0.36f - heightAbove * 0.04f).coerceIn(0.10f, 0.36f)
            Matrix.setIdentityM(partM, 0)
            Matrix.translateM(partM, 0, sim.playerX, groundY + 0.015f, 0f)
            Matrix.scaleM(partM, 0, 0.88f * shadowScale, 0.02f, 0.68f * shadowScale)
            drawLitMesh(sphereMesh, partM, 0.05f, 0.08f, 0.12f, alpha = shadowAlpha, spec = 0f)
        }

        // Blink during damage invulnerability
        if (sim.invulnTimer > 0f && ((sim.invulnTimer * 14f).toInt() % 2 == 0)) {
            return
        }

        val starActive = sim.starTimer > 0f
        rainbowR = if (starActive) 0.72f + 0.28f * sin(sim.worldTime * 15f) else 1f
        rainbowG = if (starActive) 0.72f + 0.28f * sin(sim.worldTime * 15f + 2.1f) else 1f
        rainbowB = if (starActive) 0.72f + 0.28f * sin(sim.worldTime * 15f + 4.2f) else 1f

        val speed = abs(sim.playerVx)
        val speedNorm = (speed / 6.6f).coerceIn(0f, 1.2f)
        val isRunning = sim.isGrounded && speed > 0.35f
        val isJumpingUp = !sim.isGrounded && sim.playerVy > 1.2f
        val isFalling = !sim.isGrounded && sim.playerVy <= 1.2f
        val isAirborne = !sim.isGrounded
        val celebrating = sim.flagReached

        val sy = sim.squashY
        val sxz = 1f / sqrt(sy.coerceAtLeast(0.55f))

        // Locomotion & idle animation parameters
        val runBobY = if (isRunning) abs(sin(sim.walkPhase)) * 0.075f else if (celebrating) abs(sin(sim.worldTime * 9f)) * 0.14f else 0f
        val idleBreath = if (!isRunning && sim.isGrounded) sin(sim.worldTime * 3.2f) * 0.018f else 0f

        val bodyYaw = when {
            celebrating -> sin(sim.worldTime * 4f) * 28f
            else -> sim.visualYawDeg
        }
        val torsoPitch = when {
            isJumpingUp -> -8f
            isFalling -> 8f
            isRunning -> 12f * speedNorm
            else -> 0f
        }
        val torsoTwist = if (isRunning) sin(sim.walkPhase) * 10f * speedNorm else 0f
        val pelvisRoll = if (isRunning) cos(sim.walkPhase) * 4f * speedNorm else 0f

        // Head turns subtly back toward viewer so the full sculpted 3D face stays prominent
        val headLookYaw = when {
            celebrating -> 0f
            else -> -bodyYaw * 0.65f
        }
        val headPitch = when {
            isJumpingUp -> -10f
            isFalling -> 10f
            isRunning -> -6f * speedNorm
            else -> sin(sim.worldTime * 2.1f) * 3f
        }

        val verticalDrag = (-sim.playerVy * 1.4f).coerceIn(-18f, 18f)
        val bounceOffset = (sin(sim.walkPhase * 2f) * 0.025f * speedNorm) + (verticalDrag * 0.002f)

        // Root transform scaled to a rich Mario/Chibi presence (1.24x visual scale, feet at y = 0)
        val heroScale = 1.24f
        Matrix.setIdentityM(rootM, 0)
        Matrix.translateM(rootM, 0, sim.playerX, sim.playerY + runBobY, 0f)
        Matrix.rotateM(rootM, 0, bodyYaw, 0f, 1f, 0f)
        Matrix.scaleM(rootM, 0, sxz * heroScale, sy * heroScale, sxz * heroScale)

        // Pelvis transform
        Matrix.translateM(pelvisM, 0, rootM, 0, 0f, 0.43f, 0f)
        Matrix.rotateM(pelvisM, 0, pelvisRoll, 0f, 0f, 1f)

        // Torso transform
        Matrix.translateM(torsoM, 0, pelvisM, 0, 0f, 0.05f + idleBreath, 0f)
        Matrix.rotateM(torsoM, 0, torsoPitch, 1f, 0f, 0f)
        Matrix.rotateM(torsoM, 0, torsoTwist, 0f, 1f, 0f)

        // Head transform
        Matrix.translateM(headM, 0, torsoM, 0, 0f, 0.45f, 0f)
        Matrix.rotateM(headM, 0, headLookYaw, 0f, 1f, 0f)
        Matrix.rotateM(headM, 0, headPitch, 1f, 0f, 0f)

        // Leg angles
        val leftLegSwing: Float
        val rightLegSwing: Float
        val leftKneeBend: Float
        val rightKneeBend: Float
        val leftAnkle: Float
        val rightAnkle: Float

        when {
            celebrating -> {
                leftLegSwing = -14f; rightLegSwing = -14f
                leftKneeBend = 28f; rightKneeBend = 28f
                leftAnkle = -10f; rightAnkle = -10f
            }
            isJumpingUp -> {
                leftLegSwing = -54f; leftKneeBend = 82f; leftAnkle = 12f
                rightLegSwing = 20f; rightKneeBend = 32f; rightAnkle = 15f
            }
            isFalling -> {
                leftLegSwing = -22f; leftKneeBend = 34f; leftAnkle = -8f
                rightLegSwing = 12f; rightKneeBend = 24f; rightAnkle = -5f
            }
            isRunning -> {
                val p = sim.walkPhase
                val amp = 46f * speedNorm.coerceAtMost(1f)
                leftLegSwing = -sin(p) * amp
                rightLegSwing = sin(p) * amp
                leftKneeBend = (max(0f, -cos(p)) * 58f + max(0f, sin(p)) * 22f) * speedNorm.coerceAtMost(1f)
                rightKneeBend = (max(0f, cos(p)) * 58f + max(0f, -sin(p)) * 22f) * speedNorm.coerceAtMost(1f)
                leftAnkle = -leftLegSwing * 0.25f
                rightAnkle = -rightLegSwing * 0.25f
            }
            else -> {
                leftLegSwing = -3f; rightLegSwing = 3f
                leftKneeBend = 6f; rightKneeBend = 6f
                leftAnkle = -3f; rightAnkle = -3f
            }
        }

        // Arm angles
        val leftArmSwing: Float
        val rightArmSwing: Float
        val leftArmOutZ: Float
        val rightArmOutZ: Float
        val leftElbowBend: Float
        val rightElbowBend: Float

        when {
            celebrating -> {
                val wave = sin(sim.worldTime * 11f) * 20f
                leftArmSwing = -145f + wave; rightArmSwing = -145f - wave
                leftArmOutZ = -28f; rightArmOutZ = 28f
                leftElbowBend = 25f; rightElbowBend = 25f
            }
            isJumpingUp -> {
                leftArmSwing = -148f; leftArmOutZ = -18f; leftElbowBend = 32f
                rightArmSwing = 28f; rightArmOutZ = 24f; rightElbowBend = 48f
            }
            isFalling -> {
                leftArmSwing = -32f; leftArmOutZ = -48f; leftElbowBend = 28f
                rightArmSwing = -32f; rightArmOutZ = 48f; rightElbowBend = 28f
            }
            isRunning -> {
                val p = sim.walkPhase
                val amp = 48f * speedNorm.coerceAtMost(1f)
                leftArmSwing = sin(p) * amp; rightArmSwing = -sin(p) * amp
                leftArmOutZ = -12f; rightArmOutZ = 12f
                leftElbowBend = 48f + max(0f, -sin(p)) * 24f
                rightElbowBend = 48f + max(0f, sin(p)) * 24f
            }
            else -> {
                val sway = sin(sim.worldTime * 3.2f) * 4f
                leftArmSwing = sway; rightArmSwing = -sway
                leftArmOutZ = -10f; rightArmOutZ = 10f
                leftElbowBend = 18f; rightElbowBend = 18f
            }
        }

        // 2. Render Costume-Specific 3D Torso, Legs & Arms
        when (costume) {
            HeroCostume.ORIGINAL -> {
                if (hero == HeroAvatar.YUSUF) {
                    drawYusufTorsoAndHips(bounceOffset, textures)
                } else {
                    drawSalihaTorsoAndSkirt(bounceOffset, verticalDrag, textures)
                }
            }
            HeroCostume.LABUBU -> drawLabubuTorsoAndTail(hero, bounceOffset)
            HeroCostume.SPIDER -> drawSpiderTorsoAndEmblem()
            HeroCostume.IRON_ARMOR -> drawIronArmorTorsoAndCore(sim.worldTime)
        }

        drawLeg(-1f, leftLegSwing, leftKneeBend, leftAnkle, hero, costume, isAirborne, sim.worldTime)
        drawLeg(1f, rightLegSwing, rightKneeBend, rightAnkle, hero, costume, isAirborne, sim.worldTime)
        drawArm(-1f, leftArmSwing, leftArmOutZ, leftElbowBend, hero, costume, textures.hoodieTexId)
        drawArm(1f, rightArmSwing, rightArmOutZ, rightElbowBend, hero, costume, textures.hoodieTexId)

        // 3. Render Seamless 360-deg Sculpted 3D Head + Costume Headgear / Hair
        headTintR = 1f; headTintG = 1f; headTintB = 1f
        drawSculptedHead(hero, costume, textures, bounceOffset, speedNorm, verticalDrag)

        GLES20.glUseProgram(litProgram.programId)
    }

    fun drawBoxer(
        fighter: BoxingSimulation.FighterState,
        worldTime: Float,
        textures: HeroTextures,
        gloveColor: Triple<Float, Float, Float>,
        vpMatrix: FloatArray
    ) {
        vpMatrixRef = vpMatrix
        rainbowR = 1f; rainbowG = 1f; rainbowB = 1f

        val hero = fighter.hero
        val costume = fighter.costume
        val damage = fighter.damageRatio
        val flash = (fighter.hitFlashTimer / 0.35f).coerceIn(0f, 1f)

        // Ground shadow beneath boxer
        val shadowScale = (1f - fighter.y * 0.14f).coerceIn(0.45f, 1f)
        Matrix.setIdentityM(partM, 0)
        Matrix.translateM(partM, 0, fighter.x, 0.02f, fighter.z)
        Matrix.scaleM(partM, 0, 0.94f * shadowScale, 0.02f, 0.78f * shadowScale)
        drawLitMesh(sphereMesh, partM, 0.05f, 0.06f, 0.10f, alpha = 0.42f, spec = 0f)

        val speed = kotlin.math.hypot(fighter.vx, fighter.vz)
        val speedNorm = (speed / 4.8f).coerceIn(0f, 1f)
        val sy = fighter.squashY
        val sxz = 1f / sqrt(sy.coerceAtLeast(0.65f))
        val breath = sin(worldTime * 5.2f) * 0.022f
        val footworkBob = if (speed > 0.3f) abs(sin(fighter.walkPhase)) * 0.055f else abs(sin(worldTime * 4.5f)) * 0.022f

        val p = fighter.actionProgress
        val punchCurve = sin(p * PI.toFloat()).coerceIn(0f, 1f)

        var torsoPitch = 5f * speedNorm
        var torsoTwist = 0f
        var headPitch = 0f
        var headShakeYaw = 0f
        var bodyLiftY = 0f

        var leftArmSwing = -74f + sin(worldTime * 7f) * 4f
        var rightArmSwing = -78f - sin(worldTime * 7f) * 4f
        var leftArmOutZ = 10f
        var rightArmOutZ = -10f
        var leftElbowBend = 92f
        var rightElbowBend = 96f
        var leftGloveBoost = 1f
        var rightGloveBoost = 1f

        when (fighter.action) {
            BoxingAction.JAB_LEFT -> {
                torsoPitch = 14f * punchCurve
                torsoTwist = -28f * punchCurve
                leftArmSwing = -88f - punchCurve * 16f
                leftArmOutZ = 6f
                leftElbowBend = 88f * (1f - punchCurve * 0.92f)
                leftGloveBoost = 1f + punchCurve * 0.24f
                rightArmSwing = -82f
                rightArmOutZ = -14f
                rightElbowBend = 102f
            }
            BoxingAction.CROSS_RIGHT -> {
                torsoPitch = 16f * punchCurve
                torsoTwist = 32f * punchCurve
                rightArmSwing = -90f - punchCurve * 18f
                rightArmOutZ = -6f
                rightElbowBend = 92f * (1f - punchCurve * 0.94f)
                rightGloveBoost = 1f + punchCurve * 0.26f
                leftArmSwing = -76f
                leftArmOutZ = 14f
                leftElbowBend = 98f
            }
            BoxingAction.UPPERCUT -> {
                bodyLiftY = punchCurve * 0.18f
                torsoPitch = 18f - punchCurve * 34f
                torsoTwist = 36f * punchCurve
                rightArmSwing = -36f - punchCurve * 114f
                rightArmOutZ = -6f
                rightElbowBend = 78f - punchCurve * 16f
                rightGloveBoost = 1f + punchCurve * 0.34f
                leftArmSwing = -82f
                leftArmOutZ = 14f
                leftElbowBend = 100f
            }
            BoxingAction.BLOCK -> {
                torsoPitch = 10f
                headPitch = 12f
                leftArmSwing = -94f
                rightArmSwing = -94f
                leftArmOutZ = 18f
                rightArmOutZ = -18f
                leftElbowBend = 108f
                rightElbowBend = 108f
            }
            BoxingAction.DODGE -> {
                torsoPitch = 20f
                torsoTwist = 16f
                leftArmSwing = -60f
                rightArmSwing = -60f
                leftElbowBend = 86f
                rightElbowBend = 86f
            }
            BoxingAction.HURT -> {
                torsoPitch = -24f
                headPitch = -30f
                headShakeYaw = sin(worldTime * 36f) * 14f
                leftArmSwing = -28f
                rightArmSwing = -28f
                leftArmOutZ = -34f
                rightArmOutZ = 34f
                leftElbowBend = 34f
                rightElbowBend = 34f
            }
            BoxingAction.IDLE -> Unit
        }

        val heroScale = 1.28f
        Matrix.setIdentityM(rootM, 0)
        Matrix.translateM(rootM, 0, fighter.x, fighter.y + footworkBob + bodyLiftY, fighter.z)
        Matrix.rotateM(rootM, 0, fighter.yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(rootM, 0, sxz * heroScale, sy * heroScale, sxz * heroScale)

        // Pelvis
        Matrix.translateM(pelvisM, 0, rootM, 0, 0f, 0.43f, 0f)
        // Torso
        Matrix.translateM(torsoM, 0, pelvisM, 0, 0f, 0.05f + breath, 0f)
        Matrix.rotateM(torsoM, 0, torsoPitch, 1f, 0f, 0f)
        Matrix.rotateM(torsoM, 0, torsoTwist, 0f, 1f, 0f)
        // Head
        Matrix.translateM(headM, 0, torsoM, 0, 0f, 0.45f, 0f)
        Matrix.rotateM(headM, 0, headShakeYaw, 0f, 1f, 0f)
        Matrix.rotateM(headM, 0, headPitch, 1f, 0f, 0f)

        // Boxer footwork legs
        val legAmp = 28f * speedNorm
        val legPhase = fighter.walkPhase
        val lLeg = -12f - sin(legPhase) * legAmp
        val rLeg = 14f + sin(legPhase) * legAmp
        drawLeg(-1f, lLeg, 22f, -lLeg * 0.4f, hero, costume, fighter.y > 0.1f, worldTime)
        drawLeg(1f, rLeg, 20f, -rLeg * 0.4f, hero, costume, fighter.y > 0.1f, worldTime)

        val bounceOffset = footworkBob * 0.6f
        when (costume) {
            HeroCostume.ORIGINAL -> {
                if (hero == HeroAvatar.YUSUF) {
                    drawYusufTorsoAndHips(bounceOffset, textures)
                } else {
                    drawSalihaTorsoAndSkirt(bounceOffset, 0f, textures)
                }
            }
            HeroCostume.LABUBU -> drawLabubuTorsoAndTail(hero, bounceOffset)
            HeroCostume.SPIDER -> drawSpiderTorsoAndEmblem()
            HeroCostume.IRON_ARMOR -> drawIronArmorTorsoAndCore(worldTime)
        }

        // Swelling & reddening arms + oversized glossy boxing gloves
        val armSwell = 1f + damage * 0.44f + flash * 0.18f
        val redMix = (damage * 0.65f + flash * 0.48f).coerceIn(0f, 0.84f)
        drawBoxingArm(-1f, leftArmSwing, leftArmOutZ, leftElbowBend, armSwell, redMix, leftGloveBoost, hero, costume, gloveColor)
        drawBoxingArm(1f, rightArmSwing, rightArmOutZ, rightElbowBend, armSwell, redMix, rightGloveBoost, hero, costume, gloveColor)

        // Flush red tint + head swelling on sculpted photo face
        headTintR = 1.0f
        headTintG = (1.0f - redMix * 0.56f).coerceIn(0.36f, 1f)
        headTintB = (1.0f - redMix * 0.64f).coerceIn(0.30f, 1f)
        val headSwellXZ = 1f + damage * 0.22f + flash * 0.08f
        val headSwellY = 1f + damage * 0.10f
        drawSculptedHead(
            hero = hero,
            costume = costume,
            textures = textures,
            bounceOffset = bounceOffset,
            speedNorm = speedNorm,
            verticalDrag = 0f,
            headScaleXZ = headSwellXZ,
            headScaleY = headSwellY,
            damageRatio = damage,
            hitFlash = flash,
            stunned = fighter.stunTimer > 0f || damage > 0.62f,
            worldTime = worldTime
        )
        headTintR = 1f; headTintG = 1f; headTintB = 1f

        GLES20.glUseProgram(litProgram.programId)
    }

    private fun drawYusufTorsoAndHips(hoodBounce: Float, textures: HeroTextures) {
        // Denim blue pelvis/shorts base
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, 0.02f, 0f)
        Matrix.scaleM(partM, 0, 0.42f, 0.20f, 0.32f)
        drawLitMesh(sphereMesh, partM, 0.14f, 0.25f, 0.56f, spec = 0.12f)

        // Gold belt buckle
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, 0.06f, 0.155f)
        Matrix.scaleM(partM, 0, 0.11f, 0.07f, 0.04f)
        drawLitMesh(cubeMesh, partM, 1.0f, 0.80f, 0.16f, spec = 0.5f)

        // Cream graphic t-shirt torso textured directly from Yusuf's photo!
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.19f, 0.015f)
        Matrix.scaleM(partM, 0, 0.36f, 0.42f, 0.28f)
        if (textures.shirtTexId != 0) {
            drawTexturedMesh(texturedCapsuleMesh, partM, textures.shirtTexId)
        } else {
            drawLitMesh(capsuleMesh, partM, 0.96f, 0.94f, 0.88f, spec = 0.1f)
        }

        // Open Orange/Navy Zip Hoodie Jacket Panels textured directly from Yusuf's jacket!
        Matrix.translateM(partM, 0, torsoM, 0, -0.145f, 0.19f, 0.01f)
        Matrix.scaleM(partM, 0, 0.17f, 0.42f, 0.29f)
        if (textures.hoodieTexId != 0) {
            drawTexturedMesh(texturedCapsuleMesh, partM, textures.hoodieTexId)
        } else {
            drawLitMesh(capsuleMesh, partM, 1.0f, 0.46f, 0.06f, spec = 0.18f)
        }

        Matrix.translateM(partM, 0, torsoM, 0, 0.145f, 0.19f, 0.01f)
        Matrix.scaleM(partM, 0, 0.17f, 0.42f, 0.29f)
        if (textures.hoodieTexId != 0) {
            drawTexturedMesh(texturedCapsuleMesh, partM, textures.hoodieTexId)
        } else {
            drawLitMesh(capsuleMesh, partM, 1.0f, 0.46f, 0.06f, spec = 0.18f)
        }

        // Back of orange hoodie
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.19f, -0.05f)
        Matrix.scaleM(partM, 0, 0.40f, 0.42f, 0.22f)
        drawLitMesh(capsuleMesh, partM, 0.98f, 0.42f, 0.05f, spec = 0.16f)

        // Navy shoulder trim & collar (matching his photo's navy shoulders!)
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.39f, -0.02f)
        Matrix.rotateM(partM, 0, 12f, 1f, 0f, 0f)
        Matrix.scaleM(partM, 0, 0.36f, 0.22f, 0.34f)
        drawLitMesh(torusMesh, partM, 0.10f, 0.14f, 0.34f, spec = 0.15f)

        // Bouncing 3D Hoodie Hood resting at upper back
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.35f + hoodBounce, -0.17f)
        Matrix.rotateM(partM, 0, -25f, 1f, 0f, 0f)
        Matrix.scaleM(partM, 0, 0.34f, 0.22f, 0.24f)
        drawLitMesh(sphereMesh, partM, 1.0f, 0.45f, 0.06f, spec = 0.18f)
    }

    private fun drawSalihaTorsoAndSkirt(
        bounceOffset: Float,
        verticalDrag: Float,
        textures: HeroTextures
    ) {
        // White floral bodice textured directly from Saliha's floral top in photo!
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.20f, 0f)
        Matrix.scaleM(partM, 0, 0.38f, 0.40f, 0.28f)
        if (textures.shirtTexId != 0) {
            drawTexturedMesh(texturedCapsuleMesh, partM, textures.shirtTexId)
        } else {
            drawLitMesh(capsuleMesh, partM, 0.98f, 0.96f, 0.98f, spec = 0.14f)
        }

        // Lavender shoulder straps & neckline piping (faithful to photo!)
        Matrix.translateM(partM, 0, torsoM, 0, -0.13f, 0.33f, 0.02f)
        Matrix.scaleM(partM, 0, 0.08f, 0.20f, 0.24f)
        drawLitMesh(capsuleMesh, partM, 0.68f, 0.56f, 0.84f, spec = 0.2f)

        Matrix.translateM(partM, 0, torsoM, 0, 0.13f, 0.33f, 0.02f)
        Matrix.scaleM(partM, 0, 0.08f, 0.20f, 0.24f)
        drawLitMesh(capsuleMesh, partM, 0.68f, 0.56f, 0.84f, spec = 0.2f)

        // Neckline trim ring
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.38f, 0.02f)
        Matrix.scaleM(partM, 0, 0.26f, 0.14f, 0.22f)
        drawLitMesh(torusMesh, partM, 0.68f, 0.56f, 0.84f, spec = 0.2f)

        // Flared pleated lavender-pink skirt with bounce/flare on jump!
        val flare = 1f + (verticalDrag.coerceIn(-12f, 12f) * 0.01f) + abs(bounceOffset) * 1.4f
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, -0.02f, 0f)
        Matrix.scaleM(partM, 0, 0.46f * flare, 0.24f, 0.38f * flare)
        drawLitMesh(skirtFrustumMesh, partM, 0.88f, 0.34f, 0.64f, spec = 0.20f)

        // Skirt hem trim ring
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, -0.12f, 0f)
        Matrix.scaleM(partM, 0, 0.48f * flare, 0.08f, 0.40f * flare)
        drawLitMesh(torusMesh, partM, 0.98f, 0.82f, 0.92f, spec = 0.25f)

        // Cute 3D waist bow on back
        Matrix.translateM(partM, 0, pelvisM, 0, -0.07f, 0.06f + bounceOffset, -0.17f)
        Matrix.rotateM(partM, 0, 20f, 0f, 0f, 1f)
        Matrix.scaleM(partM, 0, 0.14f, 0.09f, 0.07f)
        drawLitMesh(sphereMesh, partM, 0.96f, 0.36f, 0.64f, spec = 0.3f)

        Matrix.translateM(partM, 0, pelvisM, 0, 0.07f, 0.06f + bounceOffset, -0.17f)
        Matrix.rotateM(partM, 0, -20f, 0f, 0f, 1f)
        Matrix.scaleM(partM, 0, 0.14f, 0.09f, 0.07f)
        drawLitMesh(sphereMesh, partM, 0.96f, 0.36f, 0.64f, spec = 0.3f)
    }

    private fun drawLabubuTorsoAndTail(hero: HeroAvatar, bounceOffset: Float) {
        val furR = if (hero == HeroAvatar.YUSUF) 0.20f else 0.94f
        val furG = if (hero == HeroAvatar.YUSUF) 0.82f else 0.54f
        val furB = if (hero == HeroAvatar.YUSUF) 0.72f else 0.78f

        // Cozy chubby plush pelvis & belly
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, 0.02f, 0f)
        Matrix.scaleM(partM, 0, 0.46f, 0.22f, 0.36f)
        drawLitMesh(sphereMesh, partM, furR, furG, furB, spec = 0.08f)

        // Fluffy monster suit torso
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.20f, 0f)
        Matrix.scaleM(partM, 0, 0.45f, 0.44f, 0.34f)
        drawLitMesh(capsuleMesh, partM, furR, furG, furB, spec = 0.08f)

        // Cream plush belly patch on front
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.16f, 0.13f)
        Matrix.scaleM(partM, 0, 0.28f, 0.28f, 0.12f)
        drawLitMesh(sphereMesh, partM, 0.99f, 0.95f, 0.88f, spec = 0.06f)

        // Playful little monster tooth-trim collar
        for (tx in listOf(-0.11f, -0.055f, 0f, 0.055f, 0.11f)) {
            Matrix.translateM(partM, 0, torsoM, 0, tx, 0.35f, 0.145f)
            Matrix.rotateM(partM, 0, 45f, 0f, 0f, 1f)
            Matrix.scaleM(partM, 0, 0.042f, 0.042f, 0.035f)
            drawLitMesh(cubeMesh, partM, 1f, 1f, 0.96f, spec = 0.2f)
        }

        // Fluffy pom-pom tail on back
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, 0.03f + bounceOffset * 0.7f, -0.19f)
        Matrix.scaleM(partM, 0, 0.16f, 0.16f, 0.16f)
        drawLitMesh(sphereMesh, partM, 0.99f, 0.94f, 0.88f, spec = 0.06f)
    }

    private fun drawSpiderTorsoAndEmblem() {
        // Royal blue athletic lower hips
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, 0.02f, 0f)
        Matrix.scaleM(partM, 0, 0.41f, 0.19f, 0.31f)
        drawLitMesh(sphereMesh, partM, 0.08f, 0.24f, 0.78f, spec = 0.28f)

        // Red waist belt stripe
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, 0.09f, 0f)
        Matrix.scaleM(partM, 0, 0.42f, 0.10f, 0.34f)
        drawLitMesh(torusMesh, partM, 0.90f, 0.10f, 0.14f, spec = 0.35f)

        // Royal blue side torso base
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.20f, 0f)
        Matrix.scaleM(partM, 0, 0.40f, 0.42f, 0.29f)
        drawLitMesh(capsuleMesh, partM, 0.08f, 0.24f, 0.78f, spec = 0.28f)

        // Crimson red chest & shoulder armor panel
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.24f, 0.02f)
        Matrix.scaleM(partM, 0, 0.31f, 0.36f, 0.30f)
        drawLitMesh(capsuleMesh, partM, 0.90f, 0.10f, 0.14f, spec = 0.32f)

        // Black spider emblem core on chest + legs
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.24f, 0.172f)
        Matrix.scaleM(partM, 0, 0.065f, 0.095f, 0.03f)
        drawLitMesh(sphereMesh, partM, 0.08f, 0.09f, 0.12f, spec = 0.5f)

        for (side in listOf(-1f, 1f)) {
            for ((dy, ang) in listOf(0.035f to 35f, -0.025f to -35f)) {
                Matrix.translateM(partM, 0, torsoM, 0, side * 0.05f, 0.24f + dy, 0.17f)
                Matrix.rotateM(partM, 0, side * ang, 0f, 0f, 1f)
                Matrix.scaleM(partM, 0, 0.08f, 0.018f, 0.022f)
                drawLitMesh(cubeMesh, partM, 0.08f, 0.09f, 0.12f, spec = 0.4f)
            }
        }

        // Red collar trim
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.39f, 0f)
        Matrix.scaleM(partM, 0, 0.32f, 0.16f, 0.28f)
        drawLitMesh(torusMesh, partM, 0.90f, 0.10f, 0.14f, spec = 0.3f)
    }

    private fun drawIronArmorTorsoAndCore(worldTime: Float) {
        // Metallic crimson armored pelvis
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, 0.02f, 0f)
        Matrix.scaleM(partM, 0, 0.43f, 0.20f, 0.33f)
        drawLitMesh(sphereMesh, partM, 0.78f, 0.10f, 0.12f, spec = 0.85f)

        // Gold armored waist trim
        Matrix.translateM(partM, 0, pelvisM, 0, 0f, 0.08f, 0f)
        Matrix.scaleM(partM, 0, 0.44f, 0.12f, 0.35f)
        drawLitMesh(torusMesh, partM, 0.98f, 0.78f, 0.16f, spec = 0.95f)

        // Crimson armored chest & back
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.21f, 0f)
        Matrix.scaleM(partM, 0, 0.43f, 0.43f, 0.32f)
        drawLitMesh(capsuleMesh, partM, 0.78f, 0.10f, 0.12f, spec = 0.85f)

        // Gold armored chest plate highlights
        Matrix.translateM(partM, 0, torsoM, 0, -0.09f, 0.28f, 0.12f)
        Matrix.scaleM(partM, 0, 0.13f, 0.15f, 0.08f)
        drawLitMesh(cubeMesh, partM, 0.98f, 0.78f, 0.16f, spec = 0.95f)

        Matrix.translateM(partM, 0, torsoM, 0, 0.09f, 0.28f, 0.12f)
        Matrix.scaleM(partM, 0, 0.13f, 0.15f, 0.08f)
        drawLitMesh(cubeMesh, partM, 0.98f, 0.78f, 0.16f, spec = 0.95f)

        // Glowing Cyan Arc Reactor core on chest!
        val glow = 0.86f + 0.14f * sin(worldTime * 8f)
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.25f, 0.165f)
        Matrix.rotateM(partM, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(partM, 0, 0.15f, 0.08f, 0.15f)
        drawLitMesh(torusMesh, partM, 0.86f, 0.88f, 0.94f, spec = 0.95f)

        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.25f, 0.175f)
        Matrix.scaleM(partM, 0, 0.095f, 0.095f, 0.04f)
        drawLitMesh(sphereMesh, partM, 0.35f * glow, 0.95f * glow, 1.0f, spec = 1.0f)

        // Gold shoulder neck collar
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.39f, 0f)
        Matrix.scaleM(partM, 0, 0.36f, 0.18f, 0.31f)
        drawLitMesh(torusMesh, partM, 0.98f, 0.78f, 0.16f, spec = 0.95f)
    }

    private fun drawLeg(
        sideSign: Float,
        swingX: Float,
        kneeBend: Float,
        ankleX: Float,
        hero: HeroAvatar,
        costume: HeroCostume,
        isAirborne: Boolean,
        worldTime: Float
    ) {
        val (thighR, thighG, thighB, thighSpec) = when (costume) {
            HeroCostume.ORIGINAL -> if (hero == HeroAvatar.YUSUF) floatArrayOf(0.14f, 0.25f, 0.56f, 0.12f) else floatArrayOf(0.96f, 0.88f, 0.94f, 0.12f)
            HeroCostume.LABUBU -> if (hero == HeroAvatar.YUSUF) floatArrayOf(0.20f, 0.82f, 0.72f, 0.08f) else floatArrayOf(0.94f, 0.54f, 0.78f, 0.08f)
            HeroCostume.SPIDER -> floatArrayOf(0.08f, 0.24f, 0.78f, 0.28f)
            HeroCostume.IRON_ARMOR -> floatArrayOf(0.96f, 0.76f, 0.16f, 0.92f)
        }
        val (shinR, shinG, shinB, shinSpec) = when (costume) {
            HeroCostume.ORIGINAL -> if (hero == HeroAvatar.YUSUF) floatArrayOf(0.12f, 0.22f, 0.50f, 0.12f) else floatArrayOf(0.94f, 0.84f, 0.92f, 0.12f)
            HeroCostume.LABUBU -> floatArrayOf(thighR * 0.94f, thighG * 0.94f, thighB * 0.94f, 0.08f)
            HeroCostume.SPIDER -> floatArrayOf(0.90f, 0.10f, 0.14f, 0.32f)
            HeroCostume.IRON_ARMOR -> floatArrayOf(0.78f, 0.10f, 0.12f, 0.85f)
        }
        val (bootR, bootG, bootB, bootSpec) = when (costume) {
            HeroCostume.ORIGINAL -> if (hero == HeroAvatar.YUSUF) floatArrayOf(1.0f, 0.44f, 0.06f, 0.35f) else floatArrayOf(0.95f, 0.28f, 0.54f, 0.40f)
            HeroCostume.LABUBU -> floatArrayOf(0.99f, 0.94f, 0.88f, 0.12f)
            HeroCostume.SPIDER -> floatArrayOf(0.90f, 0.10f, 0.14f, 0.35f)
            HeroCostume.IRON_ARMOR -> floatArrayOf(0.98f, 0.78f, 0.16f, 0.95f)
        }

        Matrix.translateM(limbTopM, 0, pelvisM, 0, sideSign * 0.12f, -0.02f, 0f)
        Matrix.rotateM(limbTopM, 0, swingX, 1f, 0f, 0f)

        // Thigh
        Matrix.translateM(partM, 0, limbTopM, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(partM, 0, 0.16f, 0.22f, 0.16f)
        drawLitMesh(capsuleMesh, partM, thighR, thighG, thighB, spec = thighSpec)

        // Knee pivot
        Matrix.translateM(limbBotM, 0, limbTopM, 0, 0f, -0.19f, 0f)
        Matrix.rotateM(limbBotM, 0, kneeBend, 1f, 0f, 0f)

        Matrix.scaleM(partM, 0, limbBotM, 0, 0.138f, 0.138f, 0.138f)
        drawLitMesh(sphereMesh, partM, shinR, shinG, shinB, spec = shinSpec)

        // Shin
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(partM, 0, 0.14f, 0.21f, 0.14f)
        drawLitMesh(capsuleMesh, partM, shinR, shinG, shinB, spec = shinSpec)

        // Ankle + Sneaker / Boot
        Matrix.translateM(footM, 0, limbBotM, 0, 0f, -0.20f, 0.04f)
        Matrix.rotateM(footM, 0, ankleX, 1f, 0f, 0f)

        Matrix.translateM(partM, 0, footM, 0, 0f, -0.03f, 0.03f)
        Matrix.scaleM(partM, 0, 0.18f, 0.06f, 0.28f)
        drawLitMesh(sphereMesh, partM, 0.98f, 0.98f, 0.99f, spec = 0.35f)

        Matrix.translateM(partM, 0, footM, 0, 0f, 0.015f, 0.02f)
        Matrix.scaleM(partM, 0, 0.17f, 0.11f, 0.25f)
        drawLitMesh(sphereMesh, partM, bootR, bootG, bootB, spec = bootSpec)

        Matrix.translateM(partM, 0, footM, 0, 0f, 0.025f, 0.11f)
        Matrix.scaleM(partM, 0, 0.14f, 0.07f, 0.10f)
        when (costume) {
            HeroCostume.ORIGINAL -> if (hero == HeroAvatar.YUSUF) {
                drawLitMesh(sphereMesh, partM, 0.11f, 0.16f, 0.44f, spec = 0.35f)
            } else {
                drawLitMesh(sphereMesh, partM, 1.0f, 0.82f, 0.20f, spec = 0.55f)
            }
            HeroCostume.LABUBU -> drawLitMesh(sphereMesh, partM, 0.98f, 0.62f, 0.74f, spec = 0.2f)
            HeroCostume.SPIDER -> drawLitMesh(sphereMesh, partM, 0.08f, 0.24f, 0.78f, spec = 0.35f)
            HeroCostume.IRON_ARMOR -> drawLitMesh(sphereMesh, partM, 0.78f, 0.10f, 0.12f, spec = 0.85f)
        }

        // Iron Armor jet-boot thruster flame while jumping/flying!
        if (costume == HeroCostume.IRON_ARMOR && isAirborne) {
            val pulse = 0.85f + 0.25f * sin(worldTime * 24f)
            Matrix.translateM(partM, 0, footM, 0, 0f, -0.09f, 0.02f)
            Matrix.scaleM(partM, 0, 0.11f * pulse, 0.15f * pulse, 0.11f * pulse)
            drawLitMesh(sphereMesh, partM, 0.40f, 0.95f, 1.0f, alpha = 0.90f, spec = 1.0f)
        }
    }

    private fun drawArm(
        sideSign: Float,
        swingX: Float,
        outZ: Float,
        elbowBend: Float,
        hero: HeroAvatar,
        costume: HeroCostume,
        hoodieTexId: Int
    ) {
        Matrix.translateM(limbTopM, 0, torsoM, 0, sideSign * 0.24f, 0.33f, 0f)
        Matrix.rotateM(limbTopM, 0, swingX, 1f, 0f, 0f)
        Matrix.rotateM(limbTopM, 0, outZ, 0f, 0f, 1f)

        // Shoulder cap
        Matrix.scaleM(partM, 0, limbTopM, 0, 0.15f, 0.15f, 0.15f)
        when (costume) {
            HeroCostume.ORIGINAL -> if (hero == HeroAvatar.YUSUF) {
                drawLitMesh(sphereMesh, partM, 0.11f, 0.16f, 0.38f, spec = 0.2f)
            } else {
                drawLitMesh(sphereMesh, partM, 0.92f, 0.79f, 0.74f, spec = 0.12f)
            }
            HeroCostume.LABUBU -> {
                val furR = if (hero == HeroAvatar.YUSUF) 0.20f else 0.94f
                val furG = if (hero == HeroAvatar.YUSUF) 0.82f else 0.54f
                val furB = if (hero == HeroAvatar.YUSUF) 0.72f else 0.78f
                drawLitMesh(sphereMesh, partM, furR, furG, furB, spec = 0.08f)
            }
            HeroCostume.SPIDER -> drawLitMesh(sphereMesh, partM, 0.90f, 0.10f, 0.14f, spec = 0.32f)
            HeroCostume.IRON_ARMOR -> drawLitMesh(sphereMesh, partM, 0.98f, 0.78f, 0.16f, spec = 0.95f)
        }

        // Upper arm
        Matrix.translateM(partM, 0, limbTopM, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(partM, 0, 0.13f, 0.20f, 0.13f)
        when (costume) {
            HeroCostume.ORIGINAL -> {
                if (hero == HeroAvatar.YUSUF && hoodieTexId != 0) {
                    drawTexturedMesh(texturedCapsuleMesh, partM, hoodieTexId)
                } else if (hero == HeroAvatar.YUSUF) {
                    drawLitMesh(capsuleMesh, partM, 1.0f, 0.46f, 0.06f, spec = 0.18f)
                } else {
                    drawLitMesh(capsuleMesh, partM, 0.92f, 0.79f, 0.74f, spec = 0.12f)
                }
            }
            HeroCostume.LABUBU -> {
                val furR = if (hero == HeroAvatar.YUSUF) 0.20f else 0.94f
                val furG = if (hero == HeroAvatar.YUSUF) 0.82f else 0.54f
                val furB = if (hero == HeroAvatar.YUSUF) 0.72f else 0.78f
                drawLitMesh(capsuleMesh, partM, furR, furG, furB, spec = 0.08f)
            }
            HeroCostume.SPIDER -> drawLitMesh(capsuleMesh, partM, 0.08f, 0.24f, 0.78f, spec = 0.28f)
            HeroCostume.IRON_ARMOR -> drawLitMesh(capsuleMesh, partM, 0.78f, 0.10f, 0.12f, spec = 0.85f)
        }

        // Elbow pivot
        Matrix.translateM(limbBotM, 0, limbTopM, 0, 0f, -0.18f, 0f)
        Matrix.rotateM(limbBotM, 0, -elbowBend, 1f, 0f, 0f)

        // Forearm
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.09f, 0f)
        Matrix.scaleM(partM, 0, 0.12f, 0.18f, 0.12f)
        when (costume) {
            HeroCostume.ORIGINAL -> if (hero == HeroAvatar.YUSUF) {
                drawLitMesh(capsuleMesh, partM, 0.98f, 0.44f, 0.06f, spec = 0.18f)
            } else {
                drawLitMesh(capsuleMesh, partM, 0.92f, 0.79f, 0.74f, spec = 0.12f)
            }
            HeroCostume.LABUBU -> {
                val furR = if (hero == HeroAvatar.YUSUF) 0.20f else 0.94f
                val furG = if (hero == HeroAvatar.YUSUF) 0.82f else 0.54f
                val furB = if (hero == HeroAvatar.YUSUF) 0.72f else 0.78f
                drawLitMesh(capsuleMesh, partM, furR, furG, furB, spec = 0.08f)
            }
            HeroCostume.SPIDER -> drawLitMesh(capsuleMesh, partM, 0.90f, 0.10f, 0.14f, spec = 0.32f)
            HeroCostume.IRON_ARMOR -> drawLitMesh(capsuleMesh, partM, 0.98f, 0.78f, 0.16f, spec = 0.95f)
        }

        // Wrist cuff / web-shooter / repulsor ring
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.15f, 0f)
        Matrix.scaleM(partM, 0, 0.135f, 0.065f, 0.135f)
        when (costume) {
            HeroCostume.ORIGINAL -> if (hero == HeroAvatar.YUSUF) {
                drawLitMesh(torusMesh, partM, 0.10f, 0.15f, 0.40f, spec = 0.2f)
            } else {
                drawLitMesh(torusMesh, partM, 0.96f, 0.34f, 0.60f, spec = 0.45f)
            }
            HeroCostume.LABUBU -> drawLitMesh(torusMesh, partM, 0.99f, 0.94f, 0.88f, spec = 0.1f)
            HeroCostume.SPIDER -> drawLitMesh(torusMesh, partM, 0.94f, 0.96f, 1.0f, spec = 0.6f)
            HeroCostume.IRON_ARMOR -> drawLitMesh(torusMesh, partM, 0.78f, 0.10f, 0.12f, spec = 0.85f)
        }

        // Hand / Glove / Gauntlet
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.20f, 0.01f)
        Matrix.scaleM(partM, 0, 0.13f, 0.13f, 0.14f)
        when (costume) {
            HeroCostume.ORIGINAL -> drawLitMesh(sphereMesh, partM, 0.94f, 0.80f, 0.73f, spec = 0.10f)
            HeroCostume.LABUBU -> drawLitMesh(sphereMesh, partM, 0.99f, 0.94f, 0.88f, spec = 0.08f)
            HeroCostume.SPIDER -> drawLitMesh(sphereMesh, partM, 0.90f, 0.10f, 0.14f, spec = 0.35f)
            HeroCostume.IRON_ARMOR -> drawLitMesh(sphereMesh, partM, 0.78f, 0.10f, 0.12f, spec = 0.85f)
        }

        // Glowing cyan palm repulsor on Iron Armor
        if (costume == HeroCostume.IRON_ARMOR) {
            Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.21f, 0.055f)
            Matrix.scaleM(partM, 0, 0.055f, 0.055f, 0.03f)
            drawLitMesh(sphereMesh, partM, 0.38f, 0.95f, 1.0f, spec = 1.0f)
        }
    }

    private fun mixRed(r: Float, g: Float, b: Float, mix: Float): Triple<Float, Float, Float> {
        val m = mix.coerceIn(0f, 1f)
        return Triple(
            r + (1.0f - r) * m,
            g + (0.18f - g) * m,
            b + (0.16f - b) * m
        )
    }

    private fun drawBoxingArm(
        sideSign: Float,
        swingX: Float,
        outZ: Float,
        elbowBend: Float,
        armSwell: Float,
        redMix: Float,
        gloveBoost: Float,
        hero: HeroAvatar,
        costume: HeroCostume,
        gloveColor: Triple<Float, Float, Float>
    ) {
        Matrix.translateM(limbTopM, 0, torsoM, 0, sideSign * 0.24f, 0.33f, 0f)
        Matrix.rotateM(limbTopM, 0, swingX, 1f, 0f, 0f)
        Matrix.rotateM(limbTopM, 0, outZ, 0f, 0f, 1f)

        val (upR0, upG0, upB0, armSpec) = when (costume) {
            HeroCostume.ORIGINAL -> if (hero == HeroAvatar.YUSUF) floatArrayOf(1.0f, 0.46f, 0.06f, 0.18f) else floatArrayOf(0.92f, 0.79f, 0.74f, 0.12f)
            HeroCostume.LABUBU -> if (hero == HeroAvatar.YUSUF) floatArrayOf(0.20f, 0.82f, 0.72f, 0.08f) else floatArrayOf(0.94f, 0.54f, 0.78f, 0.08f)
            HeroCostume.SPIDER -> floatArrayOf(0.08f, 0.24f, 0.78f, 0.28f)
            HeroCostume.IRON_ARMOR -> floatArrayOf(0.78f, 0.10f, 0.12f, 0.85f)
        }
        val (upR, upG, upB) = mixRed(upR0, upG0, upB0, redMix)
        val (foreR, foreG, foreB) = mixRed(0.94f, 0.78f, 0.72f, redMix * 1.05f)

        // Swollen shoulder cap
        Matrix.scaleM(partM, 0, limbTopM, 0, 0.15f * armSwell, 0.15f * armSwell, 0.15f * armSwell)
        drawLitMesh(sphereMesh, partM, upR, upG, upB, spec = armSpec)

        // Swollen upper arm
        Matrix.translateM(partM, 0, limbTopM, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(partM, 0, 0.135f * armSwell, 0.20f, 0.135f * armSwell)
        drawLitMesh(capsuleMesh, partM, upR, upG, upB, spec = armSpec)

        // Elbow pivot
        Matrix.translateM(limbBotM, 0, limbTopM, 0, 0f, -0.18f, 0f)
        Matrix.rotateM(limbBotM, 0, -elbowBend, 1f, 0f, 0f)

        // Swollen & reddening forearm
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.09f, 0f)
        Matrix.scaleM(partM, 0, 0.128f * armSwell, 0.18f, 0.128f * armSwell)
        drawLitMesh(capsuleMesh, partM, foreR, foreG, foreB, spec = 0.14f)

        // White boxer wrist tape cuff
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.16f, 0f)
        Matrix.scaleM(partM, 0, 0.16f * gloveBoost, 0.08f, 0.16f * gloveBoost)
        drawLitMesh(cylinderMesh, partM, 0.96f, 0.97f, 1.0f, spec = 0.3f)

        // Oversized glossy 3D boxing glove main body
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.26f, 0.02f)
        Matrix.scaleM(partM, 0, 0.24f * gloveBoost, 0.24f * gloveBoost, 0.27f * gloveBoost)
        drawLitMesh(sphereMesh, partM, gloveColor.first, gloveColor.second, gloveColor.third, spec = 0.65f)

        // Boxing glove padded thumb
        Matrix.translateM(partM, 0, limbBotM, 0, -sideSign * 0.10f * gloveBoost, -0.23f, 0.04f)
        Matrix.scaleM(partM, 0, 0.10f * gloveBoost, 0.12f * gloveBoost, 0.11f * gloveBoost)
        drawLitMesh(sphereMesh, partM, gloveColor.first * 0.9f, gloveColor.second * 0.9f, gloveColor.third * 0.9f, spec = 0.6f)
    }

    private fun drawSculptedHead(
        hero: HeroAvatar,
        costume: HeroCostume,
        textures: HeroTextures,
        bounceOffset: Float,
        speedNorm: Float,
        verticalDrag: Float,
        headScaleXZ: Float = 1f,
        headScaleY: Float = 1f,
        damageRatio: Float = 0f,
        hitFlash: Float = 0f,
        stunned: Boolean = false,
        worldTime: Float = 0f
    ) {
        val flush = (damageRatio * 0.65f + hitFlash * 0.45f).coerceIn(0f, 0.85f)
        val (skinR, skinG, skinB) = mixRed(
            if (hero == HeroAvatar.YUSUF) 0.94f else 0.92f,
            if (hero == HeroAvatar.YUSUF) 0.80f else 0.79f,
            if (hero == HeroAvatar.YUSUF) 0.73f else 0.74f,
            flush
        )

        // Neck
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.41f, 0f)
        Matrix.scaleM(partM, 0, 0.18f * headScaleXZ, 0.12f, 0.18f * headScaleXZ)
        drawLitMesh(cylinderMesh, partM, skinR, skinG, skinB, spec = 0.08f)

        val headCenterY = 0.38f
        val headW = 0.82f * headScaleXZ
        val headH = 0.88f * headScaleY
        val headD = 0.76f * headScaleXZ

        // 1. Unified Seamless 360-deg Sculpted 3D Head Mesh (Real Photo Face + Hairline + Back Hair)
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY, 0f)
        Matrix.scaleM(partM, 0, headW, headH, headD)
        if (textures.headTexId != 0) {
            drawTexturedHead(partM, textures.headTexId)
        } else {
            drawLitMesh(sphereMesh, partM, skinR, skinG, skinB, spec = 0.08f)
        }

        // Swollen flushed 3D cheek & brow bumps when taking boxing damage
        if (damageRatio > 0.18f) {
            val bumpSize = (0.07f + damageRatio * 0.13f).coerceIn(0.07f, 0.20f)
            val bumpR = 0.98f
            val bumpG = (0.46f - damageRatio * 0.24f).coerceIn(0.18f, 0.5f)
            val bumpB = (0.42f - damageRatio * 0.22f).coerceIn(0.18f, 0.5f)
            for (cheekSign in listOf(-1f, 1f)) {
                Matrix.translateM(partM, 0, headM, 0, cheekSign * 0.23f * headScaleXZ, headCenterY - 0.04f, 0.31f * headScaleXZ)
                Matrix.scaleM(partM, 0, bumpSize * 1.15f, bumpSize, bumpSize * 0.9f)
                drawLitMesh(sphereMesh, partM, bumpR, bumpG, bumpB, alpha = 0.78f, spec = 0.25f)
            }
            if (damageRatio > 0.45f) {
                Matrix.translateM(partM, 0, headM, 0, 0.14f * headScaleXZ, headCenterY + 0.15f, 0.32f * headScaleXZ)
                Matrix.scaleM(partM, 0, bumpSize * 1.1f, bumpSize * 0.85f, bumpSize * 0.85f)
                drawLitMesh(sphereMesh, partM, 0.94f, 0.26f, 0.36f, alpha = 0.82f, spec = 0.3f)
            }
        }

        // Circling dizzy golden stars when stunned or near KO
        if (stunned) {
            for (i in 0 until 3) {
                val ang = worldTime * 6.5f + i * 2.094f
                val sx = cos(ang) * 0.46f
                val sz = sin(ang) * 0.46f
                Matrix.translateM(partM, 0, headM, 0, sx, headCenterY + 0.64f, sz)
                Matrix.rotateM(partM, 0, worldTime * 220f + i * 40f, 0f, 1f, 0f)
                Matrix.rotateM(partM, 0, 45f, 1f, 0f, 1f)
                Matrix.scaleM(partM, 0, 0.11f, 0.11f, 0.11f)
                drawLitMesh(cubeMesh, partM, 1.0f, 0.88f, 0.12f, spec = 0.8f)
            }
        }

        // 2. Sculpted 3D Ears on left & right sides (or armor/hood ear pods)
        for (earSign in listOf(-1f, 1f)) {
            Matrix.translateM(partM, 0, headM, 0, earSign * 0.40f, headCenterY - 0.02f, -0.04f)
            Matrix.scaleM(partM, 0, 0.11f, 0.17f, 0.12f)
            when (costume) {
                HeroCostume.IRON_ARMOR -> drawLitMesh(sphereMesh, partM, 0.98f, 0.78f, 0.16f, spec = 0.95f)
                else -> drawLitMesh(sphereMesh, partM, skinR * 0.96f, skinG * 0.93f, skinB * 0.92f, spec = 0.08f)
            }
        }

        // 3. Hair OR Costume Headgear (always keeping the child's face completely visible!)
        when (costume) {
            HeroCostume.ORIGINAL -> drawOriginalHair(hero, textures, headCenterY, bounceOffset, speedNorm)
            HeroCostume.LABUBU -> drawLabubuHoodAndEars(hero, headCenterY, bounceOffset, verticalDrag)
            HeroCostume.SPIDER -> drawSpiderHoodCrest(headCenterY)
            HeroCostume.IRON_ARMOR -> drawIronArmorHelmetCrest(headCenterY)
        }
    }

    private fun drawOriginalHair(
        hero: HeroAvatar,
        textures: HeroTextures,
        headCenterY: Float,
        bounceOffset: Float,
        speedNorm: Float
    ) {
        if (hero == HeroAvatar.YUSUF) {
            val hairPuffs = listOf(
                Triple(-0.19f, 0.40f, 0.03f),
                Triple(-0.05f, 0.44f, 0.04f),
                Triple(0.09f, 0.43f, 0.04f),
                Triple(0.20f, 0.38f, 0.02f),
                Triple(0.00f, 0.45f, -0.08f)
            )
            for ((hx, hy, hz) in hairPuffs) {
                Matrix.translateM(partM, 0, headM, 0, hx, headCenterY + hy + bounceOffset * 0.4f, hz)
                Matrix.scaleM(partM, 0, 0.24f, 0.15f, 0.20f)
                if (textures.hairTexId != 0) {
                    drawTexturedMesh(texturedSphereMesh, partM, textures.hairTexId)
                } else {
                    drawLitMesh(sphereMesh, partM, 0.45f, 0.34f, 0.24f, spec = 0.20f)
                }
            }
        } else {
            val bunBounce = bounceOffset * 0.8f
            for (bunSign in listOf(-1f, 1f)) {
                val bx = bunSign * 0.29f
                val by = headCenterY + 0.45f + bunBounce
                val bz = -0.04f

                Matrix.translateM(partM, 0, headM, 0, bx, by - 0.06f, bz)
                Matrix.rotateM(partM, 0, bunSign * 22f, 0f, 0f, 1f)
                Matrix.scaleM(partM, 0, 0.24f, 0.12f, 0.24f)
                drawLitMesh(torusMesh, partM, 0.96f, 0.34f, 0.58f, spec = 0.35f)

                Matrix.translateM(partM, 0, headM, 0, bx, by + 0.04f, bz)
                Matrix.scaleM(partM, 0, 0.29f, 0.26f, 0.29f)
                if (textures.hairTexId != 0) {
                    drawTexturedMesh(texturedSphereMesh, partM, textures.hairTexId)
                } else {
                    drawLitMesh(sphereMesh, partM, 0.40f, 0.30f, 0.23f, spec = 0.22f)
                }

                Matrix.translateM(partM, 0, headM, 0, bx * 0.92f, by - 0.05f, bz + 0.12f)
                Matrix.scaleM(partM, 0, 0.075f, 0.075f, 0.055f)
                drawLitMesh(sphereMesh, partM, 1.0f, 0.84f, 0.20f, spec = 0.7f)
            }

            val earSway = speedNorm * 8f
            for (earSign in listOf(-1f, 1f)) {
                Matrix.translateM(partM, 0, headM, 0, earSign * 0.41f, headCenterY - 0.12f, -0.03f)
                Matrix.rotateM(partM, 0, earSway, 1f, 0f, 0f)
                Matrix.scaleM(partM, 0, 0.06f, 0.085f, 0.06f)
                drawLitMesh(sphereMesh, partM, 0.95f, 0.38f, 0.24f, spec = 0.75f)
            }
        }
    }

    private fun drawLabubuHoodAndEars(
        hero: HeroAvatar,
        headCenterY: Float,
        bounceOffset: Float,
        verticalDrag: Float
    ) {
        val furR = if (hero == HeroAvatar.YUSUF) 0.20f else 0.94f
        val furG = if (hero == HeroAvatar.YUSUF) 0.82f else 0.54f
        val furB = if (hero == HeroAvatar.YUSUF) 0.72f else 0.78f

        // Fluffy plush monster hood back cap + crown rim framing the face
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY + 0.05f, -0.10f)
        Matrix.scaleM(partM, 0, 0.86f, 0.88f, 0.66f)
        drawLitMesh(sphereMesh, partM, furR, furG, furB, spec = 0.08f)

        // Fluffy face-framing plush hood ring
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY + 0.04f, 0.04f)
        Matrix.rotateM(partM, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(partM, 0, 0.92f, 0.34f, 0.98f)
        drawLitMesh(torusMesh, partM, furR, furG, furB, spec = 0.08f)

        // Tall bouncy iconic Labubu-style Bunny Monster Ears!
        val earTiltX = (verticalDrag * 0.8f).coerceIn(-16f, 16f)
        for (earSign in listOf(-1f, 1f)) {
            Matrix.translateM(partM, 0, headM, 0, earSign * 0.22f, headCenterY + 0.60f + bounceOffset * 1.1f, -0.02f)
            Matrix.rotateM(partM, 0, earSign * -14f, 0f, 0f, 1f)
            Matrix.rotateM(partM, 0, earTiltX, 1f, 0f, 0f)
            Matrix.scaleM(partM, 0, 0.19f, 0.44f, 0.15f)
            drawLitMesh(capsuleMesh, partM, furR, furG, furB, spec = 0.08f)

            // Soft peach-pink inner ear
            Matrix.translateM(partM, 0, headM, 0, earSign * 0.22f, headCenterY + 0.59f + bounceOffset * 1.1f, 0.045f)
            Matrix.rotateM(partM, 0, earSign * -14f, 0f, 0f, 1f)
            Matrix.rotateM(partM, 0, earTiltX, 1f, 0f, 0f)
            Matrix.scaleM(partM, 0, 0.10f, 0.28f, 0.05f)
            drawLitMesh(capsuleMesh, partM, 0.99f, 0.72f, 0.78f, spec = 0.10f)
        }
    }

    private fun drawSpiderHoodCrest(headCenterY: Float) {
        // Crimson hero cowl framing crown, back & sides while keeping child's face clear
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY + 0.06f, -0.10f)
        Matrix.scaleM(partM, 0, 0.84f, 0.86f, 0.65f)
        drawLitMesh(sphereMesh, partM, 0.90f, 0.10f, 0.14f, spec = 0.32f)

        // Forehead hero visor/crest arch with glowing white hero eye badges
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY + 0.36f, 0.12f)
        Matrix.rotateM(partM, 0, -18f, 1f, 0f, 0f)
        Matrix.scaleM(partM, 0, 0.56f, 0.16f, 0.30f)
        drawLitMesh(sphereMesh, partM, 0.90f, 0.10f, 0.14f, spec = 0.35f)

        for (eyeSign in listOf(-1f, 1f)) {
            Matrix.translateM(partM, 0, headM, 0, eyeSign * 0.12f, headCenterY + 0.37f, 0.24f)
            Matrix.rotateM(partM, 0, eyeSign * 18f, 0f, 0f, 1f)
            Matrix.scaleM(partM, 0, 0.10f, 0.055f, 0.04f)
            drawLitMesh(sphereMesh, partM, 1.0f, 1.0f, 1.0f, spec = 0.6f)
        }
    }

    private fun drawIronArmorHelmetCrest(headCenterY: Float) {
        // Metallic crimson armored helmet shell framing back & top of head
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY + 0.06f, -0.10f)
        Matrix.scaleM(partM, 0, 0.86f, 0.88f, 0.66f)
        drawLitMesh(sphereMesh, partM, 0.78f, 0.10f, 0.12f, spec = 0.88f)

        // Gold armored open-face brow crest framing forehead cleanly above eyes
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY + 0.36f, 0.13f)
        Matrix.rotateM(partM, 0, -16f, 1f, 0f, 0f)
        Matrix.scaleM(partM, 0, 0.54f, 0.17f, 0.28f)
        drawLitMesh(cubeMesh, partM, 0.98f, 0.78f, 0.16f, spec = 0.95f)

        // Sleek glowing cyan visor slit in forehead crest
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY + 0.37f, 0.26f)
        Matrix.scaleM(partM, 0, 0.26f, 0.035f, 0.03f)
        drawLitMesh(cubeMesh, partM, 0.38f, 0.95f, 1.0f, spec = 1.0f)
    }

    private fun drawTexturedHead(model: FloatArray, texId: Int) {
        GLES20.glUseProgram(texProgram.programId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(texProgram.uTexture, 0)
        GLES20.glUniform4f(
            texProgram.uTint,
            rainbowR * headTintR,
            rainbowG * headTintG,
            rainbowB * headTintB,
            1f
        )
        GLES20.glUniform3f(texProgram.uLightDir, 0.45f, 0.85f, 0.65f)

        Matrix.multiplyMM(mvpM, 0, vpMatrixRef, 0, model, 0)
        GLES20.glUniformMatrix4fv(texProgram.uMvpMatrix, 1, false, mvpM, 0)
        GLES20.glUniformMatrix4fv(texProgram.uModelMatrix, 1, false, model, 0)
        sculptedHeadMesh.draw(texProgram)
        GLES20.glUseProgram(litProgram.programId)
    }

    private fun drawTexturedMesh(mesh: TexturedMesh3D, model: FloatArray, texId: Int) {
        GLES20.glUseProgram(texProgram.programId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(texProgram.uTexture, 0)
        GLES20.glUniform4f(texProgram.uTint, rainbowR, rainbowG, rainbowB, 1f)
        GLES20.glUniform3f(texProgram.uLightDir, 0.45f, 0.85f, 0.65f)

        Matrix.multiplyMM(mvpM, 0, vpMatrixRef, 0, model, 0)
        GLES20.glUniformMatrix4fv(texProgram.uMvpMatrix, 1, false, mvpM, 0)
        GLES20.glUniformMatrix4fv(texProgram.uModelMatrix, 1, false, model, 0)
        mesh.draw(texProgram)
        GLES20.glUseProgram(litProgram.programId)
    }

    private fun drawLitMesh(
        mesh: Mesh3D,
        model: FloatArray,
        r: Float,
        g: Float,
        b: Float,
        alpha: Float = 1f,
        spec: Float = 0.22f
    ) {
        GLES20.glUseProgram(litProgram.programId)
        Matrix.multiplyMM(mvpM, 0, vpMatrixRef, 0, model, 0)
        GLES20.glUniformMatrix4fv(litProgram.uMvpMatrix, 1, false, mvpM, 0)
        GLES20.glUniformMatrix4fv(litProgram.uModelMatrix, 1, false, model, 0)
        GLES20.glUniform4f(litProgram.uColor, r * rainbowR, g * rainbowG, b * rainbowB, alpha)
        GLES20.glUniform1f(litProgram.uSpecStrength, spec)
        mesh.draw(litProgram)
    }
}
