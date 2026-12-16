package com.example.game3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.R
import com.example.data.CustomFaceStore
import com.example.model.BlockType
import com.example.model.CameraMode
import com.example.model.DecorType
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import java.io.File
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class Mario3DRenderer(
    private val context: Context,
    private val simulation: GameSimulation,
    private val onHudUpdate: () -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    var activeHero: HeroAvatar = HeroAvatar.YUSUF

    @Volatile
    var activeCostume: HeroCostume = HeroCostume.ORIGINAL

    @Volatile
    var cameraMode: CameraMode = CameraMode.ANGLED_3D

    @Volatile
    var yusufFaceVersion: Int = 0

    @Volatile
    var salihaFaceVersion: Int = 0

    private var loadedYusufFaceVersion: Int = -1
    private var loadedSalihaFaceVersion: Int = -1

    private lateinit var litProgram: LitColorProgram
    private lateinit var texProgram: TexturedQuadProgram
    private lateinit var skyProgram: SkyGradientProgram

    private lateinit var cubeMesh: Mesh3D
    private lateinit var cylinderMesh: Mesh3D
    private lateinit var sphereMesh: Mesh3D
    private lateinit var capsuleMesh: Mesh3D
    private lateinit var torusMesh: Mesh3D
    private lateinit var skirtFrustumMesh: Mesh3D
    private lateinit var sculptedHeadMesh: SculptedHeadMesh
    private lateinit var texturedSphereMesh: TexturedMesh3D
    private lateinit var texturedCapsuleMesh: TexturedMesh3D
    private lateinit var heroCharacter3D: HeroCharacter3D

    private lateinit var yusufTextures: HeroTextures
    private lateinit var salihaTextures: HeroTextures

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNs = 0L
    private var hudTickAccumulator = 0f

    private var camX = 2.0f
    private var camY = 2.6f
    private var surfaceAspect = 1.0f

    @Volatile
    private var userOrbitYawDeg = 0f

    @Volatile
    private var userPitchOffset = 0f

    @Volatile
    private var userZoomOffset = 0f

    fun adjustCamera(deltaX: Float, deltaY: Float) {
        userOrbitYawDeg = (userOrbitYawDeg - deltaX * 0.14f).coerceIn(-44f, 44f)
        userPitchOffset = (userPitchOffset + deltaY * 0.008f).coerceIn(-0.9f, 2.4f)
    }

    fun adjustZoom(scaleFactor: Float) {
        if (scaleFactor > 0.01f) {
            userZoomOffset = (userZoomOffset - (scaleFactor - 1f) * 6.5f).coerceIn(-3.6f, 4.0f)
        }
    }

    fun resetCameraAdjustments() {
        userOrbitYawDeg = 0f
        userPitchOffset = 0f
        userZoomOffset = 0f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        litProgram = LitColorProgram()
        texProgram = TexturedQuadProgram()
        skyProgram = SkyGradientProgram()

        cubeMesh = MeshFactory.createUnitCube()
        cylinderMesh = MeshFactory.createCylinder(16)
        sphereMesh = MeshFactory.createSphere(14, 18)
        capsuleMesh = MeshFactory.createCapsule(radius = 0.5f, cylinderHeight = 0.7f, slices = 14, capStacks = 6)
        torusMesh = MeshFactory.createTorus(majorR = 0.36f, minorR = 0.14f, rings = 18, sides = 10)
        skirtFrustumMesh = MeshFactory.createFrustum(topRadius = 0.32f, bottomRadius = 0.54f, segments = 18)
        sculptedHeadMesh = SculptedHeadMesh()
        texturedSphereMesh = MeshFactory.createTexturedSphere()
        texturedCapsuleMesh = MeshFactory.createTexturedCapsule()

        heroCharacter3D = HeroCharacter3D(
            litProgram = litProgram,
            texProgram = texProgram,
            cubeMesh = cubeMesh,
            sphereMesh = sphereMesh,
            cylinderMesh = cylinderMesh,
            capsuleMesh = capsuleMesh,
            torusMesh = torusMesh,
            skirtFrustumMesh = skirtFrustumMesh,
            sculptedHeadMesh = sculptedHeadMesh,
            texturedSphereMesh = texturedSphereMesh,
            texturedCapsuleMesh = texturedCapsuleMesh
        )

        yusufTextures = HeroTextures(
            headTexId = 0,
            hairTexId = 0,
            shirtTexId = loadTexture(R.drawable.shirt_yusuf),
            hoodieTexId = loadTexture(R.drawable.hoodie_yusuf)
        )
        salihaTextures = HeroTextures(
            headTexId = 0,
            hairTexId = 0,
            shirtTexId = loadTexture(R.drawable.shirt_saliha)
        )
        loadedYusufFaceVersion = -1
        loadedSalihaFaceVersion = -1
        syncHeroFaceTexturesIfNeeded()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / maxOf(1, height).toFloat()
        surfaceAspect = aspect
        // Balanced portrait FOV so the 3D hero is crisp and large while keeping platforms visible
        val fovy = if (aspect < 1f) 54f else 44f
        Matrix.perspectiveM(projMatrix, 0, fovy, aspect, 1.2f, 65f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
        lastFrameNs = now

        simulation.step(dt)
        hudTickAccumulator += dt
        if (hudTickAccumulator >= 0.06f) {
            hudTickAccumulator = 0f
            onHudUpdate()
        }

        syncHeroFaceTexturesIfNeeded()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        simulation.withLock { sim ->
            // 1. Sky gradient backdrop
            drawSkyBackdrop(sim.level.skyTopRgb, sim.level.skyBottomRgb)

            // 2. Smooth, portrait-aware 3D Camera centered around the hero
            val isPortrait = surfaceAspect < 1f
            val leadX = when (cameraMode) {
                CameraMode.CLOSE_3D -> if (isPortrait) 0.15f else 0.5f
                CameraMode.ANGLED_3D -> if (isPortrait) 0.45f else 1.15f
                CameraMode.ACTION_3D -> if (isPortrait) 0.65f else 1.45f
            }
            val targetCamX = sim.playerX + leadX
            val targetCamY = (sim.playerY * 0.55f + 1.45f).coerceIn(1.2f, 8.5f)
            if (abs(targetCamX - camX) > 5.0f || abs(targetCamY - camY) > 5.0f) {
                camX = targetCamX
                camY = targetCamY
            } else {
                camX += (targetCamX - camX) * minOf(1f, dt * 8f)
                camY += (targetCamY - camY) * minOf(1f, dt * 6.5f)
            }

            val baseYawDeg: Float
            val baseDist: Float
            val baseEyeHeight: Float
            val lookYOffset: Float
            when (cameraMode) {
                CameraMode.ANGLED_3D -> {
                    baseYawDeg = -8f
                    baseDist = if (isPortrait) 8.6f else 9.4f
                    baseEyeHeight = 1.0f
                    lookYOffset = 0.15f
                }
                CameraMode.CLOSE_3D -> {
                    baseYawDeg = -2f
                    baseDist = if (isPortrait) 5.6f else 6.4f
                    baseEyeHeight = 0.70f
                    lookYOffset = 0.45f
                }
                CameraMode.ACTION_3D -> {
                    baseYawDeg = -18f
                    baseDist = if (isPortrait) 10.2f else 10.8f
                    baseEyeHeight = 1.65f
                    lookYOffset = 0.10f
                }
            }

            val totalYawRad = Math.toRadians((baseYawDeg + userOrbitYawDeg).toDouble())
            val dist = (baseDist + userZoomOffset).coerceIn(4.2f, 15.5f)
            val eyeHeight = (baseEyeHeight + userPitchOffset).coerceIn(-0.4f, 4.0f)

            val lookX = camX
            val lookY = camY + lookYOffset
            val eyeX = lookX + sin(totalYawRad).toFloat() * dist
            val eyeY = lookY + eyeHeight
            val eyeZ = cos(totalYawRad).toFloat() * dist

            Matrix.setLookAtM(
                viewMatrix, 0,
                eyeX, eyeY, eyeZ,
                lookX, lookY, 0f,
                0f, 1f, 0f
            )
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            // Activate 3D Lit shader
            GLES20.glUseProgram(litProgram.programId)
            GLES20.glUniform3f(litProgram.uLightDir, 0.45f, 0.85f, 0.65f)
            GLES20.glUniform3f(litProgram.uCameraPos, eyeX, eyeY, eyeZ)
            GLES20.glUniform1f(litProgram.uSpecStrength, 0.16f)

            // 3. Draw background 3D scenery (Clouds, Hills, Trees, Castle)
            drawDecors(sim)

            // 4. Draw 3D Blocks & Pipes
            drawBlocks(sim)

            // 5. Draw Flagpole & Flag
            drawFlagpole(sim)

            // 6. Draw 3D Coins & Pop Items
            drawCoins(sim)

            // 7. Draw 3D Enemies
            drawEnemies(sim)

            // 8. Draw 3D Particles
            drawParticles(sim)

            // 9. Draw Detailed Photo-Textured 3D Yusuf or Saliha Hero Avatar with Selected Costume!
            val heroTex = if (activeHero == HeroAvatar.YUSUF) yusufTextures else salihaTextures
            heroCharacter3D.draw(sim, activeHero, activeCostume, heroTex, vpMatrix)
        }
    }

    private fun drawSkyBackdrop(top: Triple<Float, Float, Float>, bottom: Triple<Float, Float, Float>) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyProgram.programId)

        val skyVerts = floatArrayOf(
            -1f, -1f, bottom.first, bottom.second, bottom.third,
             1f, -1f, bottom.first, bottom.second, bottom.third,
             1f,  1f, top.first, top.second, top.third,
            -1f, -1f, bottom.first, bottom.second, bottom.third,
             1f,  1f, top.first, top.second, top.third,
            -1f,  1f, top.first, top.second, top.third
        )
        val buf: FloatBuffer = ShaderHelper.toFloatBuffer(skyVerts)
        buf.position(0)
        GLES20.glEnableVertexAttribArray(skyProgram.aPosition)
        GLES20.glVertexAttribPointer(skyProgram.aPosition, 2, GLES20.GL_FLOAT, false, 20, buf)

        buf.position(2)
        GLES20.glEnableVertexAttribArray(skyProgram.aColor)
        GLES20.glVertexAttribPointer(skyProgram.aColor, 3, GLES20.GL_FLOAT, false, 20, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(skyProgram.aPosition)
        GLES20.glDisableVertexAttribArray(skyProgram.aColor)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawDecors(sim: GameSimulation) {
        for (d in sim.level.decors) {
            if (abs(d.x - camX) > 32f) continue
            when (d.type) {
                DecorType.CLOUD -> {
                    val drift = sin(sim.worldTime * 0.4f + d.x) * 0.35f
                    drawLit(sphereMesh, d.x + drift, d.y, d.z, 2.0f * d.scale, 1.1f * d.scale, 1.2f * d.scale, 0f, 0.98f, 0.99f, 1.0f)
                    drawLit(sphereMesh, d.x + drift - 0.85f * d.scale, d.y - 0.15f, d.z, 1.3f * d.scale, 0.9f * d.scale, 1.0f * d.scale, 0f, 0.95f, 0.97f, 1.0f)
                    drawLit(sphereMesh, d.x + drift + 0.85f * d.scale, d.y - 0.15f, d.z, 1.3f * d.scale, 0.9f * d.scale, 1.0f * d.scale, 0f, 0.95f, 0.97f, 1.0f)
                }
                DecorType.HILL -> {
                    drawLit(sphereMesh, d.x, d.y, d.z, 4.6f * d.scale, 3.6f * d.scale, 3.0f * d.scale, 0f, 0.24f, 0.72f, 0.32f)
                }
                DecorType.TREE -> {
                    drawLit(cylinderMesh, d.x, d.y + 0.8f * d.scale, d.z, 0.42f * d.scale, 1.6f * d.scale, 0.42f * d.scale, 0f, 0.48f, 0.29f, 0.15f)
                    drawLit(sphereMesh, d.x, d.y + 2.0f * d.scale, d.z, 1.7f * d.scale, 1.6f * d.scale, 1.7f * d.scale, 0f, 0.18f, 0.66f, 0.26f)
                }
                DecorType.CASTLE -> {
                    // Main fortress body
                    drawLit(cubeMesh, d.x, 1.8f, d.z, 3.8f, 3.6f, 2.8f, 0f, 0.78f, 0.76f, 0.74f)
                    // Upper tower
                    drawLit(cubeMesh, d.x, 4.2f, d.z, 2.0f, 1.6f, 2.0f, 0f, 0.72f, 0.70f, 0.68f)
                    // Castle roof cone/turret
                    drawLit(cylinderMesh, d.x, 5.4f, d.z, 1.5f, 1.0f, 1.5f, 0f, 0.85f, 0.22f, 0.20f)
                    // Doorway
                    drawLit(cubeMesh, d.x, 0.85f, d.z + 1.41f, 1.1f, 1.7f, 0.15f, 0f, 0.18f, 0.12f, 0.10f)
                    // Battlements
                    for (bx in listOf(-1.4f, -0.5f, 0.5f, 1.4f)) {
                        drawLit(cubeMesh, d.x + bx, 3.85f, d.z + 1.1f, 0.55f, 0.5f, 0.55f, 0f, 0.82f, 0.80f, 0.78f)
                    }
                }
            }
        }
    }

    private fun drawBlocks(sim: GameSimulation) {
        for (b in sim.blocks) {
            if (abs(b.x - camX) > 22f) continue
            when (b.type) {
                BlockType.GROUND -> {
                    // Dirt base
                    drawLit(cubeMesh, b.x, b.y - 0.18f, b.z, b.width, b.height - 0.36f, b.depth, 0f, 0.56f, 0.34f, 0.18f)
                    // Lush green grass cap
                    drawLit(cubeMesh, b.x, b.y + b.height * 0.5f - 0.18f, b.z, b.width + 0.04f, 0.38f, b.depth + 0.08f, 0f, 0.22f, 0.76f, 0.26f)
                }
                BlockType.BRICK -> {
                    drawLit(cubeMesh, b.x, b.y, b.z, b.width, b.height, b.depth, 0f, 0.82f, 0.36f, 0.20f)
                    drawLit(cubeMesh, b.x, b.y + b.height * 0.2f, b.z, b.width + 0.03f, 0.09f, b.depth + 0.03f, 0f, 0.62f, 0.24f, 0.13f)
                }
                BlockType.QUESTION -> {
                    val pulse = 0.88f + 0.12f * sin(sim.worldTime * 6f)
                    drawLit(cubeMesh, b.x, b.y, b.z, b.width, b.height, b.depth, 0f, 1.0f * pulse, 0.78f * pulse, 0.08f)
                    // White decorative "?" badge stud on front
                    drawLit(cubeMesh, b.x, b.y + 0.12f, b.z + b.depth * 0.52f, 0.34f, 0.42f, 0.08f, 0f, 1f, 1f, 0.92f)
                    drawLit(cubeMesh, b.x, b.y - 0.28f, b.z + b.depth * 0.52f, 0.22f, 0.22f, 0.08f, 0f, 1f, 1f, 0.92f)
                }
                BlockType.USED_BLOCK -> {
                    drawLit(cubeMesh, b.x, b.y, b.z, b.width, b.height, b.depth, 0f, 0.58f, 0.46f, 0.34f)
                }
                BlockType.PIPE -> {
                    drawLit(cylinderMesh, b.x, b.y - 0.15f, b.z, b.width * 0.85f, b.height - 0.3f, b.depth * 0.85f, 0f, 0.14f, 0.74f, 0.24f)
                    drawLit(cylinderMesh, b.x, b.y + b.height * 0.5f - 0.22f, b.z, b.width * 1.04f, 0.46f, b.depth * 1.04f, 0f, 0.20f, 0.84f, 0.30f)
                }
                BlockType.MOVING -> {
                    drawLit(cubeMesh, b.x, b.y, b.z, b.width, b.height, b.depth, 0f, 0.16f, 0.78f, 0.86f)
                    drawLit(cubeMesh, b.x, b.y + b.height * 0.35f, b.z, b.width + 0.04f, 0.16f, b.depth + 0.04f, 0f, 0.95f, 0.98f, 1f)
                }
                BlockType.CASTLE_WALL -> {
                    drawLit(cubeMesh, b.x, b.y, b.z, b.width, b.height, b.depth, 0f, 0.68f, 0.70f, 0.74f)
                }
            }
        }
    }

    private fun drawFlagpole(sim: GameSimulation) {
        val fx = sim.level.flagX
        val fy = sim.level.flagY
        if (abs(fx - camX) > 26f) return
        // Pole
        drawLit(cylinderMesh, fx, fy + 3.0f, 0f, 0.16f, 6.0f, 0.16f, 0f, 0.92f, 0.94f, 0.96f)
        // Golden orb at top
        drawLit(sphereMesh, fx, fy + 6.1f, 0f, 0.42f, 0.42f, 0.42f, 0f, 1.0f, 0.82f, 0.12f)
        // Waving flag banner
        val wave = sin(sim.worldTime * 5f) * 8f
        drawLit(cubeMesh, fx + 0.72f, fy + 5.2f, 0f, 1.3f, 0.85f, 0.08f, wave, 0.94f, 0.22f, 0.22f)
    }

    private fun drawCoins(sim: GameSimulation) {
        val spin = sim.worldTime * 160f
        for (c in sim.coins) {
            if (c.collected || abs(c.x - camX) > 22f) continue
            val bob = sin(sim.worldTime * 4f + c.id) * 0.14f
            drawLit(cylinderMesh, c.x, c.y + bob, c.z, 0.56f, 0.16f, 0.56f, spin, 1.0f, 0.82f, 0.12f, rotateX = 90f)
        }
        for (p in sim.popItems) {
            if (p.isStar) {
                drawLit(sphereMesh, p.x, p.y, 0f, 0.65f, 0.65f, 0.65f, spin * 1.5f, 1.0f, 0.92f, 0.18f)
            } else {
                drawLit(cylinderMesh, p.x, p.y, 0f, 0.48f, 0.14f, 0.48f, spin * 2f, 1.0f, 0.84f, 0.12f, rotateX = 90f)
            }
        }
    }

    private fun drawEnemies(sim: GameSimulation) {
        for (e in sim.enemies) {
            if (abs(e.x - camX) > 22f) continue
            if (!e.alive && e.squashTimer <= 0f) continue
            val scaleY = if (e.alive) 1f else 0.28f
            val waddle = if (e.alive) sin(sim.worldTime * 9f + e.id) * 10f else 0f

            if (e.isSpiky) {
                // Purple spiky turtle-like creature
                drawLit(sphereMesh, e.x, e.y, e.z, 0.85f, 0.72f * scaleY, 0.85f, waddle, 0.46f, 0.22f, 0.68f)
                if (e.alive) {
                    drawLit(cubeMesh, e.x, e.y + 0.42f, e.z, 0.22f, 0.28f, 0.22f, 45f, 0.98f, 0.85f, 0.2f)
                }
            } else {
                // Classic mushroom buddy
                drawLit(cylinderMesh, e.x, e.y - 0.14f * scaleY, e.z, 0.46f, 0.36f * scaleY, 0.46f, waddle, 0.94f, 0.82f, 0.66f)
                drawLit(sphereMesh, e.x, e.y + 0.16f * scaleY, e.z, 0.88f, 0.62f * scaleY, 0.88f, waddle, 0.56f, 0.28f, 0.14f)
            }
            if (e.alive) {
                // Cute white eyes
                drawLit(sphereMesh, e.x - 0.14f, e.y + 0.05f, e.z + 0.38f, 0.16f, 0.18f, 0.12f, 0f, 1f, 1f, 1f)
                drawLit(sphereMesh, e.x + 0.14f, e.y + 0.05f, e.z + 0.38f, 0.16f, 0.18f, 0.12f, 0f, 1f, 1f, 1f)
            }
        }
    }

    private fun drawParticles(sim: GameSimulation) {
        for (p in sim.particles) {
            val fade = (p.life / p.maxLife).coerceIn(0.1f, 1f)
            drawLit(cubeMesh, p.x, p.y, p.z, p.size * fade, p.size * fade, p.size * fade, sim.worldTime * 200f, p.r, p.g, p.b)
        }
    }

    private fun drawLit(
        mesh: Mesh3D,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotateY: Float,
        r: Float, g: Float, b: Float,
        rotateX: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotateY != 0f) Matrix.rotateM(modelMatrix, 0, rotateY, 0f, 1f, 0f)
        if (rotateX != 0f) Matrix.rotateM(modelMatrix, 0, rotateX, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(litProgram.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(litProgram.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(litProgram.uColor, r, g, b, 1f)
        mesh.draw(litProgram)
    }

    private fun syncHeroFaceTexturesIfNeeded() {
        val targetYusufVer = yusufFaceVersion
        if (loadedYusufFaceVersion != targetYusufVer) {
            loadedYusufFaceVersion = targetYusufVer
            deleteTextureIfValid(yusufTextures.headTexId)
            deleteTextureIfValid(yusufTextures.hairTexId)
            val useCustom = targetYusufVer > 0 && CustomFaceStore.hasCustomFace(context, HeroAvatar.YUSUF)
            val headId = if (useCustom) {
                loadTextureFromFile(CustomFaceStore.headFile(context, HeroAvatar.YUSUF))
            } else 0
            val hairId = if (useCustom && CustomFaceStore.hairFile(context, HeroAvatar.YUSUF).exists()) {
                loadTextureFromFile(CustomFaceStore.hairFile(context, HeroAvatar.YUSUF))
            } else 0
            yusufTextures = yusufTextures.copy(
                headTexId = if (headId != 0) headId else loadTexture(R.drawable.head_yusuf),
                hairTexId = if (hairId != 0) hairId else loadTexture(R.drawable.hair_yusuf)
            )
        }

        val targetSalihaVer = salihaFaceVersion
        if (loadedSalihaFaceVersion != targetSalihaVer) {
            loadedSalihaFaceVersion = targetSalihaVer
            deleteTextureIfValid(salihaTextures.headTexId)
            deleteTextureIfValid(salihaTextures.hairTexId)
            val useCustom = targetSalihaVer > 0 && CustomFaceStore.hasCustomFace(context, HeroAvatar.SALIHA)
            val headId = if (useCustom) {
                loadTextureFromFile(CustomFaceStore.headFile(context, HeroAvatar.SALIHA))
            } else 0
            val hairId = if (useCustom && CustomFaceStore.hairFile(context, HeroAvatar.SALIHA).exists()) {
                loadTextureFromFile(CustomFaceStore.hairFile(context, HeroAvatar.SALIHA))
            } else 0
            salihaTextures = salihaTextures.copy(
                headTexId = if (headId != 0) headId else loadTexture(R.drawable.head_saliha),
                hairTexId = if (hairId != 0) hairId else loadTexture(R.drawable.hair_saliha)
            )
        }
    }

    private fun deleteTextureIfValid(texId: Int) {
        if (texId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(texId), 0)
        }
    }

    private fun loadTextureFromFile(file: File): Int {
        if (!file.exists()) return 0
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return 0
        return uploadBitmapAsTexture(bmp)
    }

    private fun loadTexture(resId: Int): Int {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val bmp = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return 0
        return uploadBitmapAsTexture(bmp)
    }

    private fun uploadBitmapAsTexture(bmp: Bitmap): Int {
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        val texId = textures[0]
        if (texId == 0) {
            bmp.recycle()
            return 0
        }

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return texId
    }
}
