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
import com.example.model.HeroAvatar
import java.io.File
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class BoxingRenderer3D(
    private val context: Context,
    private val simulation: BoxingSimulation,
    private val onHudUpdate: () -> Unit
) : GLSurfaceView.Renderer {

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

    private var camMidX = 0f
    private var camMidZ = 0f
    private var camDist = 7.4f
    private var surfaceAspect = 1.6f

    @Volatile
    private var userYawDeg = 0f

    @Volatile
    private var userPitchOffset = 0f

    @Volatile
    private var userZoomOffset = 0f

    fun adjustCamera(deltaX: Float, deltaY: Float) {
        userYawDeg = (userYawDeg - deltaX * 0.12f).coerceIn(-36f, 36f)
        userPitchOffset = (userPitchOffset + deltaY * 0.008f).coerceIn(-0.6f, 2.0f)
    }

    fun adjustZoom(scaleFactor: Float) {
        if (scaleFactor > 0.01f) {
            userZoomOffset = (userZoomOffset - (scaleFactor - 1f) * 5.0f).coerceIn(-2.2f, 3.5f)
        }
    }

    fun resetCameraAdjustments() {
        userYawDeg = 0f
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
        val fovy = if (aspect < 1f) 52f else 42f
        Matrix.perspectiveM(projMatrix, 0, fovy, aspect, 1.0f, 65f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
        lastFrameNs = now

        simulation.step(dt)
        hudTickAccumulator += dt
        if (hudTickAccumulator >= 0.05f) {
            hudTickAccumulator = 0f
            onHudUpdate()
        }

        syncHeroFaceTexturesIfNeeded()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        simulation.withLock { sim ->
            // Arena spotlight night sky backdrop
            drawSkyBackdrop(
                top = Triple(0.05f, 0.07f, 0.18f),
                bottom = Triple(0.14f, 0.16f, 0.36f)
            )

            // Camera tracks midpoint of both boxers smoothly + dynamic zoom + impact shake
            val targetMidX = (sim.player.x + sim.opponent.x) * 0.5f
            val targetMidZ = (sim.player.z + sim.opponent.z) * 0.5f
            val sep = abs(sim.player.x - sim.opponent.x)
            val baseDist = (if (surfaceAspect < 1f) 7.4f else 6.6f) + (sep * 0.42f).coerceIn(0f, 2.8f)

            camMidX += (targetMidX - camMidX) * minOf(1f, dt * 7f)
            camMidZ += (targetMidZ - camMidZ) * minOf(1f, dt * 7f)
            camDist += (baseDist - camDist) * minOf(1f, dt * 5f)

            val shake = sim.screenShake
            val shakeX = if (shake > 0.01f) sin(sim.worldTime * 55f) * shake * 0.38f else 0f
            val shakeY = if (shake > 0.01f) cos(sim.worldTime * 68f) * shake * 0.28f else 0f

            val totalYawRad = Math.toRadians(userYawDeg.toDouble())
            val dist = (camDist + userZoomOffset).coerceIn(4.8f, 12.5f)
            val eyeHeight = (2.15f + userPitchOffset).coerceIn(1.1f, 4.4f)

            val lookX = camMidX + shakeX
            val lookY = 1.18f + shakeY
            val lookZ = camMidZ
            val eyeX = lookX + sin(totalYawRad).toFloat() * dist
            val eyeY = lookY + eyeHeight
            val eyeZ = lookZ + cos(totalYawRad).toFloat() * dist

            Matrix.setLookAtM(
                viewMatrix, 0,
                eyeX, eyeY, eyeZ,
                lookX, lookY, lookZ,
                0f, 1f, 0f
            )
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            GLES20.glUseProgram(litProgram.programId)
            GLES20.glUniform3f(litProgram.uLightDir, 0.30f, 0.92f, 0.55f)
            GLES20.glUniform3f(litProgram.uCameraPos, eyeX, eyeY, eyeZ)
            GLES20.glUniform1f(litProgram.uSpecStrength, 0.22f)

            // 1. 3D Championship Boxing Ring & Arena Lights
            drawBoxingArena(sim.worldTime)

            // 2. Both Boxers (preserving custom gallery faces + selected costumes + red swelling damage)
            val pTex = if (sim.player.hero == HeroAvatar.YUSUF) yusufTextures else salihaTextures
            val oTex = if (sim.opponent.hero == HeroAvatar.YUSUF) yusufTextures else salihaTextures
            heroCharacter3D.drawBoxer(
                fighter = sim.player,
                worldTime = sim.worldTime,
                textures = pTex,
                gloveColor = Triple(0.92f, 0.14f, 0.16f),
                vpMatrix = vpMatrix
            )
            heroCharacter3D.drawBoxer(
                fighter = sim.opponent,
                worldTime = sim.worldTime,
                textures = oTex,
                gloveColor = Triple(0.12f, 0.44f, 0.96f),
                vpMatrix = vpMatrix
            )

            // 3. Impact particles & shockwave rings
            GLES20.glUseProgram(litProgram.programId)
            drawParticlesAndShockwaves(sim)
        }
    }

    private fun drawBoxingArena(worldTime: Float) {
        val halfW = simulation.ringHalfW + 0.35f
        val halfD = simulation.ringHalfD + 0.35f
        val ringW = halfW * 2f
        val ringD = halfD * 2f

        // Stadium surround floor
        drawLit(cubeMesh, 0f, -1.0f, 0f, 24f, 0.3f, 18f, 0f, 0.08f, 0.09f, 0.15f, spec = 0.05f)

        // Elevated white ring apron base
        drawLit(cubeMesh, 0f, -0.44f, 0f, ringW + 0.65f, 0.72f, ringD + 0.65f, 0f, 0.88f, 0.90f, 0.94f, spec = 0.12f)
        // Navy padded canvas mat top (y top surface = 0.0)
        drawLit(cubeMesh, 0f, -0.05f, 0f, ringW + 0.1f, 0.10f, ringD + 0.1f, 0f, 0.13f, 0.24f, 0.48f, spec = 0.10f)

        // Center championship logo ring painted on canvas
        drawLit(torusMesh, 0f, 0.01f, 0f, 2.3f, 0.06f, 2.3f, 0f, 0.96f, 0.78f, 0.16f, spec = 0.2f)
        drawLit(torusMesh, 0f, 0.012f, 0f, 1.4f, 0.05f, 1.4f, 0f, 0.92f, 0.94f, 0.98f, spec = 0.2f)

        // 4 Corner Steel Posts + Red/Blue Turnbuckle Pads
        val postX = halfW + 0.12f
        val postZ = halfD + 0.12f
        val corners = listOf(
            Triple(-postX, -postZ, Triple(0.90f, 0.14f, 0.16f)),
            Triple(-postX, postZ, Triple(0.90f, 0.14f, 0.16f)),
            Triple(postX, -postZ, Triple(0.12f, 0.44f, 0.94f)),
            Triple(postX, postZ, Triple(0.12f, 0.44f, 0.94f))
        )
        for ((cx, cz, col) in corners) {
            drawLit(cylinderMesh, cx, 0.82f, cz, 0.22f, 1.85f, 0.22f, 0f, 0.78f, 0.80f, 0.86f, spec = 0.65f)
            drawLit(capsuleMesh, cx, 0.96f, cz, 0.34f, 1.15f, 0.34f, 0f, col.first, col.second, col.third, spec = 0.25f)
            drawLit(sphereMesh, cx, 1.78f, cz, 0.26f, 0.26f, 0.26f, 0f, col.first, col.second, col.third, spec = 0.45f)
        }

        // 3 Tiers of Red / White / Blue Ring Ropes
        val ropeLevels = listOf(
            0.52f to Triple(0.16f, 0.48f, 0.96f),
            1.02f to Triple(0.96f, 0.97f, 1.00f),
            1.52f to Triple(0.92f, 0.16f, 0.18f)
        )
        for ((ry, rCol) in ropeLevels) {
            // Back rope
            drawLit(cubeMesh, 0f, ry, -postZ, postX * 2f, 0.055f, 0.055f, 0f, rCol.first, rCol.second, rCol.third, spec = 0.25f)
            // Front rope (slightly thinner so fighters stay extra crisp)
            drawLit(cubeMesh, 0f, ry, postZ, postX * 2f, 0.038f, 0.038f, 0f, rCol.first, rCol.second, rCol.third, alpha = 0.62f, spec = 0.2f)
            // Left & right ropes
            drawLit(cubeMesh, -postX, ry, 0f, 0.055f, 0.055f, postZ * 2f, 0f, rCol.first, rCol.second, rCol.third, spec = 0.25f)
            drawLit(cubeMesh, postX, ry, 0f, 0.055f, 0.055f, postZ * 2f, 0f, rCol.first, rCol.second, rCol.third, spec = 0.25f)
        }

        // Overhead Stadium Floodlight Rig
        val pulse = 0.88f + 0.12f * sin(worldTime * 3.5f)
        drawLit(cubeMesh, 0f, 5.2f, -2.5f, 8.6f, 0.22f, 0.35f, 0f, 0.26f, 0.28f, 0.36f, spec = 0.5f)
        for (lx in listOf(-3.2f, -1.1f, 1.1f, 3.2f)) {
            drawLit(sphereMesh, lx, 5.0f, -2.4f, 0.45f, 0.28f, 0.28f, 0f, 1.0f * pulse, 0.96f * pulse, 0.78f, spec = 1.0f)
        }
    }

    private fun drawParticlesAndShockwaves(sim: BoxingSimulation) {
        for (p in sim.particles) {
            val fade = (p.life / p.maxLife).coerceIn(0.1f, 1f)
            drawLit(
                mesh = sphereMesh,
                x = p.x,
                y = p.y,
                z = p.z,
                sx = p.size * fade,
                sy = p.size * fade,
                sz = p.size * fade,
                rotateY = sim.worldTime * 220f,
                r = p.r,
                g = p.g,
                b = p.b,
                alpha = fade
            )
        }
        for (s in sim.shockwaves) {
            val t = 1f - (s.life / s.maxLife).coerceIn(0f, 1f)
            val radius = 0.45f + t * 1.45f
            val alpha = (1f - t) * 0.78f
            drawLit(
                mesh = torusMesh,
                x = s.x,
                y = s.y,
                z = s.z,
                sx = radius,
                sy = 0.22f,
                sz = radius,
                rotateY = 0f,
                r = s.r,
                g = s.g,
                b = s.b,
                rotateX = 90f,
                alpha = alpha,
                spec = 0.8f
            )
        }
    }

    private fun drawSkyBackdrop(top: Triple<Float, Float, Float>, bottom: Triple<Float, Float, Float>) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyProgram.programId)

        val skyVerts = floatArrayOf(
            -1f, -1f, bottom.first, bottom.second, bottom.third,
            1f, -1f, bottom.first, bottom.second, bottom.third,
            1f, 1f, top.first, top.second, top.third,
            -1f, -1f, bottom.first, bottom.second, bottom.third,
            1f, 1f, top.first, top.second, top.third,
            -1f, 1f, top.first, top.second, top.third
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

    private fun drawLit(
        mesh: Mesh3D,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotateY: Float,
        r: Float,
        g: Float,
        b: Float,
        rotateX: Float = 0f,
        alpha: Float = 1f,
        spec: Float = 0.20f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotateY != 0f) Matrix.rotateM(modelMatrix, 0, rotateY, 0f, 1f, 0f)
        if (rotateX != 0f) Matrix.rotateM(modelMatrix, 0, rotateX, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(litProgram.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(litProgram.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(litProgram.uColor, r, g, b, alpha)
        GLES20.glUniform1f(litProgram.uSpecStrength, spec)
        mesh.draw(litProgram)
    }

    private fun syncHeroFaceTexturesIfNeeded() {
        val targetYusufVer = yusufFaceVersion
        if (loadedYusufFaceVersion != targetYusufVer) {
            loadedYusufFaceVersion = targetYusufVer
            deleteTextureIfValid(yusufTextures.headTexId)
            deleteTextureIfValid(yusufTextures.hairTexId)
            val useCustom = targetYusufVer > 0 && CustomFaceStore.hasCustomFace(context, HeroAvatar.YUSUF)
            val headId = if (useCustom) loadTextureFromFile(CustomFaceStore.headFile(context, HeroAvatar.YUSUF)) else 0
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
            val headId = if (useCustom) loadTextureFromFile(CustomFaceStore.headFile(context, HeroAvatar.SALIHA)) else 0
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
