package com.example.game3d

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.model.HeroAvatar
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
 * Every major part (3D sculpted head & face, real hair locks/buns, graphic t-shirt/hoodie,
 * and floral bodice) is UV-mapped directly from textures extracted from the uploaded photos.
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

    fun draw(
        sim: GameSimulation,
        hero: HeroAvatar,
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

        // 2. Render Body & Photo-Textured Outfit
        if (hero == HeroAvatar.YUSUF) {
            drawYusufTorsoAndHips(bounceOffset, textures)
            drawLeg(-1f, leftLegSwing, leftKneeBend, leftAnkle, isYusuf = true)
            drawLeg(1f, rightLegSwing, rightKneeBend, rightAnkle, isYusuf = true)
            drawArm(-1f, leftArmSwing, leftArmOutZ, leftElbowBend, isYusuf = true, hoodieTexId = textures.hoodieTexId)
            drawArm(1f, rightArmSwing, rightArmOutZ, rightElbowBend, isYusuf = true, hoodieTexId = textures.hoodieTexId)
        } else {
            drawSalihaTorsoAndSkirt(bounceOffset, verticalDrag, textures)
            drawLeg(-1f, leftLegSwing, leftKneeBend, leftAnkle, isYusuf = false)
            drawLeg(1f, rightLegSwing, rightKneeBend, rightAnkle, isYusuf = false)
            drawArm(-1f, leftArmSwing, leftArmOutZ, leftElbowBend, isYusuf = false, hoodieTexId = 0)
            drawArm(1f, rightArmSwing, rightArmOutZ, rightElbowBend, isYusuf = false, hoodieTexId = 0)
        }

        // 3. Render Seamless 360-deg Sculpted 3D Head + Textured Hair + Ears
        drawSculptedHead(hero, textures, bounceOffset, speedNorm)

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

    private fun drawLeg(
        sideSign: Float,
        swingX: Float,
        kneeBend: Float,
        ankleX: Float,
        isYusuf: Boolean
    ) {
        Matrix.translateM(limbTopM, 0, pelvisM, 0, sideSign * 0.12f, -0.02f, 0f)
        Matrix.rotateM(limbTopM, 0, swingX, 1f, 0f, 0f)

        // Thigh
        Matrix.translateM(partM, 0, limbTopM, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(partM, 0, 0.16f, 0.22f, 0.16f)
        if (isYusuf) {
            drawLitMesh(capsuleMesh, partM, 0.14f, 0.25f, 0.56f, spec = 0.12f)
        } else {
            drawLitMesh(capsuleMesh, partM, 0.96f, 0.88f, 0.94f, spec = 0.12f)
        }

        // Knee pivot
        Matrix.translateM(limbBotM, 0, limbTopM, 0, 0f, -0.19f, 0f)
        Matrix.rotateM(limbBotM, 0, kneeBend, 1f, 0f, 0f)

        Matrix.scaleM(partM, 0, limbBotM, 0, 0.135f, 0.135f, 0.135f)
        if (isYusuf) {
            drawLitMesh(sphereMesh, partM, 0.14f, 0.25f, 0.56f, spec = 0.12f)
        } else {
            drawLitMesh(sphereMesh, partM, 0.96f, 0.88f, 0.94f, spec = 0.12f)
        }

        // Shin
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(partM, 0, 0.14f, 0.21f, 0.14f)
        if (isYusuf) {
            drawLitMesh(capsuleMesh, partM, 0.12f, 0.22f, 0.50f, spec = 0.12f)
        } else {
            drawLitMesh(capsuleMesh, partM, 0.94f, 0.84f, 0.92f, spec = 0.12f)
        }

        // Ankle + Sneaker
        Matrix.translateM(footM, 0, limbBotM, 0, 0f, -0.20f, 0.04f)
        Matrix.rotateM(footM, 0, ankleX, 1f, 0f, 0f)

        Matrix.translateM(partM, 0, footM, 0, 0f, -0.03f, 0.03f)
        Matrix.scaleM(partM, 0, 0.18f, 0.06f, 0.28f)
        drawLitMesh(sphereMesh, partM, 0.98f, 0.98f, 0.99f, spec = 0.35f)

        Matrix.translateM(partM, 0, footM, 0, 0f, 0.015f, 0.02f)
        Matrix.scaleM(partM, 0, 0.17f, 0.11f, 0.25f)
        if (isYusuf) {
            drawLitMesh(sphereMesh, partM, 1.0f, 0.44f, 0.06f, spec = 0.35f)
        } else {
            drawLitMesh(sphereMesh, partM, 0.95f, 0.28f, 0.54f, spec = 0.4f)
        }

        Matrix.translateM(partM, 0, footM, 0, 0f, 0.025f, 0.11f)
        Matrix.scaleM(partM, 0, 0.14f, 0.07f, 0.10f)
        if (isYusuf) {
            drawLitMesh(sphereMesh, partM, 0.11f, 0.16f, 0.44f, spec = 0.35f)
        } else {
            drawLitMesh(sphereMesh, partM, 1.0f, 0.82f, 0.20f, spec = 0.55f)
        }
    }

    private fun drawArm(
        sideSign: Float,
        swingX: Float,
        outZ: Float,
        elbowBend: Float,
        isYusuf: Boolean,
        hoodieTexId: Int
    ) {
        Matrix.translateM(limbTopM, 0, torsoM, 0, sideSign * 0.24f, 0.33f, 0f)
        Matrix.rotateM(limbTopM, 0, swingX, 1f, 0f, 0f)
        Matrix.rotateM(limbTopM, 0, outZ, 0f, 0f, 1f)

        // Shoulder cap
        Matrix.scaleM(partM, 0, limbTopM, 0, 0.14f, 0.14f, 0.14f)
        if (isYusuf) {
            drawLitMesh(sphereMesh, partM, 0.11f, 0.16f, 0.38f, spec = 0.2f)
        } else {
            drawLitMesh(sphereMesh, partM, 0.92f, 0.79f, 0.74f, spec = 0.12f)
        }

        // Upper arm
        Matrix.translateM(partM, 0, limbTopM, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(partM, 0, 0.13f, 0.20f, 0.13f)
        if (isYusuf && hoodieTexId != 0) {
            drawTexturedMesh(texturedCapsuleMesh, partM, hoodieTexId)
        } else if (isYusuf) {
            drawLitMesh(capsuleMesh, partM, 1.0f, 0.46f, 0.06f, spec = 0.18f)
        } else {
            drawLitMesh(capsuleMesh, partM, 0.92f, 0.79f, 0.74f, spec = 0.12f)
        }

        // Elbow pivot
        Matrix.translateM(limbBotM, 0, limbTopM, 0, 0f, -0.18f, 0f)
        Matrix.rotateM(limbBotM, 0, -elbowBend, 1f, 0f, 0f)

        // Forearm
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.09f, 0f)
        Matrix.scaleM(partM, 0, 0.12f, 0.18f, 0.12f)
        if (isYusuf) {
            drawLitMesh(capsuleMesh, partM, 0.98f, 0.44f, 0.06f, spec = 0.18f)
        } else {
            drawLitMesh(capsuleMesh, partM, 0.92f, 0.79f, 0.74f, spec = 0.12f)
        }

        // Wrist cuff / bracelet
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.15f, 0f)
        Matrix.scaleM(partM, 0, 0.13f, 0.06f, 0.13f)
        if (isYusuf) {
            drawLitMesh(torusMesh, partM, 0.10f, 0.15f, 0.40f, spec = 0.2f)
        } else {
            drawLitMesh(torusMesh, partM, 0.96f, 0.34f, 0.60f, spec = 0.45f)
        }

        // Hand
        Matrix.translateM(partM, 0, limbBotM, 0, 0f, -0.20f, 0.01f)
        Matrix.scaleM(partM, 0, 0.13f, 0.13f, 0.14f)
        drawLitMesh(sphereMesh, partM, 0.94f, 0.80f, 0.73f, spec = 0.10f)
    }

    private fun drawSculptedHead(
        hero: HeroAvatar,
        textures: HeroTextures,
        bounceOffset: Float,
        speedNorm: Float
    ) {
        val skinR = if (hero == HeroAvatar.YUSUF) 0.94f else 0.92f
        val skinG = if (hero == HeroAvatar.YUSUF) 0.80f else 0.79f
        val skinB = if (hero == HeroAvatar.YUSUF) 0.73f else 0.74f

        // Neck
        Matrix.translateM(partM, 0, torsoM, 0, 0f, 0.41f, 0f)
        Matrix.scaleM(partM, 0, 0.18f, 0.12f, 0.18f)
        drawLitMesh(cylinderMesh, partM, skinR, skinG, skinB, spec = 0.08f)

        val headCenterY = 0.38f
        val headW = 0.82f
        val headH = 0.88f
        val headD = 0.76f

        // 1. Unified Seamless 360-deg Sculpted 3D Head Mesh (Real Photo Face + Hairline + Back Hair)
        Matrix.translateM(partM, 0, headM, 0, 0f, headCenterY, 0f)
        Matrix.scaleM(partM, 0, headW, headH, headD)
        if (textures.headTexId != 0) {
            drawTexturedHead(partM, textures.headTexId)
        } else {
            drawLitMesh(sphereMesh, partM, skinR, skinG, skinB, spec = 0.08f)
        }

        // 2. Sculpted 3D Ears on left & right sides
        for (earSign in listOf(-1f, 1f)) {
            Matrix.translateM(partM, 0, headM, 0, earSign * 0.40f, headCenterY - 0.02f, -0.04f)
            Matrix.scaleM(partM, 0, 0.11f, 0.17f, 0.12f)
            drawLitMesh(sphereMesh, partM, skinR * 0.96f, skinG * 0.93f, skinB * 0.92f, spec = 0.08f)
        }

        // 3. 3D Sculpted Hair Volume Parts textured with real extracted hair from each photo!
        if (hero == HeroAvatar.YUSUF) {
            // Tousled top crown locks in real hair texture (never occluding forehead/eyes)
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
            // Saliha's Iconic Twin High Braided Space Buns textured with her real hair!
            val bunBounce = bounceOffset * 0.8f
            for (bunSign in listOf(-1f, 1f)) {
                val bx = bunSign * 0.29f
                val by = headCenterY + 0.45f + bunBounce
                val bz = -0.04f

                // Coral-pink scrunchie ring at base of bun
                Matrix.translateM(partM, 0, headM, 0, bx, by - 0.06f, bz)
                Matrix.rotateM(partM, 0, bunSign * 22f, 0f, 0f, 1f)
                Matrix.scaleM(partM, 0, 0.24f, 0.12f, 0.24f)
                drawLitMesh(torusMesh, partM, 0.96f, 0.34f, 0.58f, spec = 0.35f)

                // Main twisted bun puff with Saliha's real hair texture
                Matrix.translateM(partM, 0, headM, 0, bx, by + 0.04f, bz)
                Matrix.scaleM(partM, 0, 0.29f, 0.26f, 0.29f)
                if (textures.hairTexId != 0) {
                    drawTexturedMesh(texturedSphereMesh, partM, textures.hairTexId)
                } else {
                    drawLitMesh(sphereMesh, partM, 0.40f, 0.30f, 0.23f, spec = 0.22f)
                }

                // Golden star hairpin accent on front of scrunchie
                Matrix.translateM(partM, 0, headM, 0, bx * 0.92f, by - 0.05f, bz + 0.12f)
                Matrix.scaleM(partM, 0, 0.075f, 0.075f, 0.055f)
                drawLitMesh(sphereMesh, partM, 1.0f, 0.84f, 0.20f, spec = 0.7f)
            }

            // Tiny gleaming drop earrings matching Saliha's photo
            val earSway = speedNorm * 8f
            for (earSign in listOf(-1f, 1f)) {
                Matrix.translateM(partM, 0, headM, 0, earSign * 0.41f, headCenterY - 0.12f, -0.03f)
                Matrix.rotateM(partM, 0, earSway, 1f, 0f, 0f)
                Matrix.scaleM(partM, 0, 0.06f, 0.085f, 0.06f)
                drawLitMesh(sphereMesh, partM, 0.95f, 0.38f, 0.24f, spec = 0.75f)
            }
        }
    }

    private fun drawTexturedHead(model: FloatArray, texId: Int) {
        GLES20.glUseProgram(texProgram.programId)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(texProgram.uTexture, 0)
        GLES20.glUniform4f(texProgram.uTint, rainbowR, rainbowG, rainbowB, 1f)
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
