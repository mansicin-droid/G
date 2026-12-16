package com.example.game3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class LitColorProgram {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uColor: Int
    val uLightDir: Int
    val uCameraPos: Int
    val uSpecStrength: Int

    init {
        val vs = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vNormalWorld;
            varying vec3 vWorldPos;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormalWorld = normalize(mat3(uModelMatrix) * aNormal);
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform float uSpecStrength;
            varying vec3 vNormalWorld;
            varying vec3 vWorldPos;
            void main() {
                vec3 N = normalize(vNormalWorld);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 H = normalize(L + V);

                float ndotl = max(dot(N, L), 0.0);
                float hemi = 0.58 + 0.42 * N.y;
                float rim = pow(1.0 - max(dot(N, V), 0.0), 2.5) * 0.20;
                float spec = pow(max(dot(N, H), 0.0), 24.0) * uSpecStrength;

                float lit = clamp(0.42 * hemi + 0.68 * ndotl + rim, 0.36, 1.18);
                vec3 finalRgb = clamp(uColor.rgb * lit + vec3(spec), 0.0, 1.0);
                gl_FragColor = vec4(finalRgb, uColor.a);
            }
        """.trimIndent()

        programId = ShaderHelper.linkProgram(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uSpecStrength = GLES20.glGetUniformLocation(programId, "uSpecStrength")
    }
}

class TexturedQuadProgram {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val aTexCoord: Int
    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uLightDir: Int
    val uTexture: Int
    val uTint: Int

    init {
        val vs = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            varying vec3 vNormalWorld;
            void main() {
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
                vNormalWorld = normalize(mat3(uModelMatrix) * aNormal);
                vTexCoord = aTexCoord;
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform vec4 uTint;
            uniform vec3 uLightDir;
            varying vec2 vTexCoord;
            varying vec3 vNormalWorld;
            void main() {
                vec4 tex = texture2D(uTexture, vTexCoord);
                if (tex.a < 0.02) discard;
                vec3 N = normalize(vNormalWorld);
                vec3 L = normalize(uLightDir);
                float ndotl = max(dot(N, L), 0.0);
                float hemi = 0.78 + 0.22 * N.y;
                float lit = clamp(0.74 * hemi + 0.30 * ndotl, 0.76, 1.10);
                gl_FragColor = vec4(clamp(tex.rgb * uTint.rgb * lit, 0.0, 1.0), tex.a * uTint.a);
            }
        """.trimIndent()

        programId = ShaderHelper.linkProgram(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aTexCoord = GLES20.glGetAttribLocation(programId, "aTexCoord")
        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uTexture = GLES20.glGetUniformLocation(programId, "uTexture")
        uTint = GLES20.glGetUniformLocation(programId, "uTint")
    }
}

class SkyGradientProgram {
    val programId: Int
    val aPosition: Int
    val aColor: Int

    init {
        val vs = """
            attribute vec2 aPosition;
            attribute vec3 aColor;
            varying vec3 vColor;
            void main() {
                gl_Position = vec4(aPosition, 0.999, 1.0);
                vColor = aColor;
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            varying vec3 vColor;
            void main() {
                gl_FragColor = vec4(vColor, 1.0);
            }
        """.trimIndent()

        programId = ShaderHelper.linkProgram(vs, fs)
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
    }
}

object ShaderHelper {
    fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        return shader
    }

    fun linkProgram(vsCode: String, fsCode: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsCode)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsCode)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    fun toFloatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
}

class Mesh3D(verticesWithNormals: FloatArray) {
    private val buffer: FloatBuffer = ShaderHelper.toFloatBuffer(verticesWithNormals)
    val vertexCount: Int = verticesWithNormals.size / 6

    fun draw(program: LitColorProgram) {
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(program.aPosition)
        GLES20.glVertexAttribPointer(program.aPosition, 3, GLES20.GL_FLOAT, false, 24, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(program.aNormal)
        GLES20.glVertexAttribPointer(program.aNormal, 3, GLES20.GL_FLOAT, false, 24, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(program.aPosition)
        GLES20.glDisableVertexAttribArray(program.aNormal)
    }
}

class TexturedMesh3D(verticesWithNormalsAndUv: FloatArray) {
    private val buffer: FloatBuffer = ShaderHelper.toFloatBuffer(verticesWithNormalsAndUv)
    val vertexCount: Int = verticesWithNormalsAndUv.size / 8

    fun draw(program: TexturedQuadProgram) {
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(program.aPosition)
        GLES20.glVertexAttribPointer(program.aPosition, 3, GLES20.GL_FLOAT, false, 32, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(program.aNormal)
        GLES20.glVertexAttribPointer(program.aNormal, 3, GLES20.GL_FLOAT, false, 32, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(program.aTexCoord)
        GLES20.glVertexAttribPointer(program.aTexCoord, 2, GLES20.GL_FLOAT, false, 32, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(program.aPosition)
        GLES20.glDisableVertexAttribArray(program.aNormal)
        GLES20.glDisableVertexAttribArray(program.aTexCoord)
    }
}

/**
 * Full 360-degree anatomically sculpted 3D Chibi Head Mesh.
 * UV (0.5, 0.5) maps straight to the front (+Z) nose tip so the child's
 * real face, hairline, and hair texture wrap seamlessly around one continuous 3D head
 * with sculpted nose bridge, cheeks, orbital eye contours, and chin.
 */
class SculptedHeadMesh(
    latSteps: Int = 28,
    lonSteps: Int = 36,
    private val baseRadius: Float = 0.50f
) {
    private val buffer: FloatBuffer
    private val vertexCount: Int

    init {
        val out = ArrayList<Float>()

        for (i in 0 until latSteps) {
            val v0 = i.toFloat() / latSteps
            val v1 = (i + 1).toFloat() / latSteps

            for (j in 0 until lonSteps) {
                val u0 = j.toFloat() / lonSteps
                val u1 = (j + 1).toFloat() / lonSteps

                val p00 = shellPoint(u0, v0)
                val p10 = shellPoint(u0, v1)
                val p11 = shellPoint(u1, v1)
                val p01 = shellPoint(u1, v0)

                p00.forEach { out.add(it) }
                p10.forEach { out.add(it) }
                p11.forEach { out.add(it) }

                p00.forEach { out.add(it) }
                p11.forEach { out.add(it) }
                p01.forEach { out.add(it) }
            }
        }
        vertexCount = out.size / 8
        buffer = ShaderHelper.toFloatBuffer(out.toFloatArray())
    }

    private fun radialOffset(u: Float, v: Float): Float {
        fun gauss(cx: Float, cy: Float, sx: Float, sy: Float, amp: Float): Float {
            var du = u - cx
            if (du > 0.5f) du -= 1f
            if (du < -0.5f) du += 1f
            val dx = du / sx
            val dy = (v - cy) / sy
            return amp * kotlin.math.exp(-(dx * dx + dy * dy))
        }
        val noseTip = gauss(0.50f, 0.52f, 0.028f, 0.045f, 0.052f)
        val noseBridge = gauss(0.50f, 0.44f, 0.020f, 0.055f, 0.026f)
        val eyeL = gauss(0.44f, 0.39f, 0.032f, 0.038f, -0.012f)
        val eyeR = gauss(0.56f, 0.39f, 0.032f, 0.038f, -0.012f)
        val cheekL = gauss(0.415f, 0.56f, 0.045f, 0.065f, 0.022f)
        val cheekR = gauss(0.585f, 0.56f, 0.045f, 0.065f, 0.022f)
        val chin = gauss(0.50f, 0.70f, 0.045f, 0.050f, 0.018f)
        return noseTip + noseBridge + eyeL + eyeR + cheekL + cheekR + chin
    }

    private fun posAt(u: Float, v: Float): FloatArray {
        val lon = (u - 0.5f) * 2f * PI.toFloat()
        val lat = (0.5f - v) * PI.toFloat()
        val r = baseRadius + radialOffset(u, v)
        val x = r * cos(lat) * sin(lon)
        val y = r * sin(lat)
        val z = r * cos(lat) * cos(lon)
        return floatArrayOf(x, y, z)
    }

    private fun shellPoint(u: Float, v: Float): FloatArray {
        val p = posAt(u, v)
        val eps = 0.005f
        val uPlus = if (u + eps > 1f) u + eps - 1f else u + eps
        val pu = posAt(uPlus, v)
        val pv = posAt(u, (v + eps).coerceAtMost(0.998f))
        val tx = pu[0] - p[0]; val ty = pu[1] - p[1]; val tz = pu[2] - p[2]
        val bx = p[0] - pv[0]; val by = p[1] - pv[1]; val bz = p[2] - pv[2]
        var nx = ty * bz - tz * by
        var ny = tz * bx - tx * bz
        var nz = tx * by - ty * bx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len < 0.0001f) {
            nx = p[0]; ny = p[1]; nz = p[2]
            val pLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            nx /= pLen; ny /= pLen; nz /= pLen
        } else {
            nx /= len; ny /= len; nz /= len
        }
        return floatArrayOf(p[0], p[1], p[2], nx, ny, nz, u, v)
    }

    fun draw(program: TexturedQuadProgram) {
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(program.aPosition)
        GLES20.glVertexAttribPointer(program.aPosition, 3, GLES20.GL_FLOAT, false, 32, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(program.aNormal)
        GLES20.glVertexAttribPointer(program.aNormal, 3, GLES20.GL_FLOAT, false, 32, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(program.aTexCoord)
        GLES20.glVertexAttribPointer(program.aTexCoord, 2, GLES20.GL_FLOAT, false, 32, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(program.aPosition)
        GLES20.glDisableVertexAttribArray(program.aNormal)
        GLES20.glDisableVertexAttribArray(program.aTexCoord)
    }
}

object MeshFactory {

    fun createUnitCube(): Mesh3D {
        val faces = listOf(
            floatArrayOf(0f, 0f, 1f) to arrayOf(
                floatArrayOf(-0.5f, -0.5f, 0.5f), floatArrayOf(0.5f, -0.5f, 0.5f),
                floatArrayOf(0.5f, 0.5f, 0.5f), floatArrayOf(-0.5f, 0.5f, 0.5f)
            ),
            floatArrayOf(0f, 0f, -1f) to arrayOf(
                floatArrayOf(0.5f, -0.5f, -0.5f), floatArrayOf(-0.5f, -0.5f, -0.5f),
                floatArrayOf(-0.5f, 0.5f, -0.5f), floatArrayOf(0.5f, 0.5f, -0.5f)
            ),
            floatArrayOf(-1f, 0f, 0f) to arrayOf(
                floatArrayOf(-0.5f, -0.5f, -0.5f), floatArrayOf(-0.5f, -0.5f, 0.5f),
                floatArrayOf(-0.5f, 0.5f, 0.5f), floatArrayOf(-0.5f, 0.5f, -0.5f)
            ),
            floatArrayOf(1f, 0f, 0f) to arrayOf(
                floatArrayOf(0.5f, -0.5f, 0.5f), floatArrayOf(0.5f, -0.5f, -0.5f),
                floatArrayOf(0.5f, 0.5f, -0.5f), floatArrayOf(0.5f, 0.5f, 0.5f)
            ),
            floatArrayOf(0f, 1f, 0f) to arrayOf(
                floatArrayOf(-0.5f, 0.5f, 0.5f), floatArrayOf(0.5f, 0.5f, 0.5f),
                floatArrayOf(0.5f, 0.5f, -0.5f), floatArrayOf(-0.5f, 0.5f, -0.5f)
            ),
            floatArrayOf(0f, -1f, 0f) to arrayOf(
                floatArrayOf(-0.5f, -0.5f, -0.5f), floatArrayOf(0.5f, -0.5f, -0.5f),
                floatArrayOf(0.5f, -0.5f, 0.5f), floatArrayOf(-0.5f, -0.5f, 0.5f)
            )
        )
        val out = ArrayList<Float>(36 * 6)
        for ((n, c) in faces) {
            val idx = intArrayOf(0, 1, 2, 0, 2, 3)
            for (i in idx) {
                out.add(c[i][0]); out.add(c[i][1]); out.add(c[i][2])
                out.add(n[0]); out.add(n[1]); out.add(n[2])
            }
        }
        return Mesh3D(out.toFloatArray())
    }

    fun createCylinder(segments: Int = 16): Mesh3D =
        createFrustum(topRadius = 0.5f, bottomRadius = 0.5f, segments = segments)

    fun createFrustum(topRadius: Float, bottomRadius: Float, segments: Int = 16): Mesh3D {
        val out = ArrayList<Float>()
        val slopeY = (bottomRadius - topRadius)
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            val nLen0 = sqrt(c0 * c0 + slopeY * slopeY + s0 * s0).coerceAtLeast(0.001f)
            val nLen1 = sqrt(c1 * c1 + slopeY * slopeY + s1 * s1).coerceAtLeast(0.001f)
            val nx0 = c0 / nLen0; val ny0 = slopeY / nLen0; val nz0 = s0 / nLen0
            val nx1 = c1 / nLen1; val ny1 = slopeY / nLen1; val nz1 = s1 / nLen1

            addV(out, c0 * bottomRadius, -0.5f, s0 * bottomRadius, nx0, ny0, nz0)
            addV(out, c1 * topRadius, 0.5f, s1 * topRadius, nx1, ny1, nz1)
            addV(out, c1 * bottomRadius, -0.5f, s1 * bottomRadius, nx1, ny1, nz1)

            addV(out, c0 * bottomRadius, -0.5f, s0 * bottomRadius, nx0, ny0, nz0)
            addV(out, c0 * topRadius, 0.5f, s0 * topRadius, nx0, ny0, nz0)
            addV(out, c1 * topRadius, 0.5f, s1 * topRadius, nx1, ny1, nz1)

            // Top cap (+Y normal)
            addV(out, 0f, 0.5f, 0f, 0f, 1f, 0f)
            addV(out, c1 * topRadius, 0.5f, s1 * topRadius, 0f, 1f, 0f)
            addV(out, c0 * topRadius, 0.5f, s0 * topRadius, 0f, 1f, 0f)

            // Bottom cap (-Y normal)
            addV(out, 0f, -0.5f, 0f, 0f, -1f, 0f)
            addV(out, c0 * bottomRadius, -0.5f, s0 * bottomRadius, 0f, -1f, 0f)
            addV(out, c1 * bottomRadius, -0.5f, s1 * bottomRadius, 0f, -1f, 0f)
        }
        return Mesh3D(out.toFloatArray())
    }

    fun createSphere(stacks: Int = 14, slices: Int = 18): Mesh3D {
        val out = ArrayList<Float>()
        val r = 0.5f
        for (i in 0 until stacks) {
            val phi0 = (PI * i / stacks - PI / 2).toFloat()
            val phi1 = (PI * (i + 1) / stacks - PI / 2).toFloat()
            for (j in 0 until slices) {
                val theta0 = (2 * PI * j / slices).toFloat()
                val theta1 = (2 * PI * (j + 1) / slices).toFloat()

                val p00 = spherePoint(phi0, theta0, r)
                val p01 = spherePoint(phi0, theta1, r)
                val p10 = spherePoint(phi1, theta0, r)
                val p11 = spherePoint(phi1, theta1, r)

                addTri(out, p00, p11, p01)
                addTri(out, p00, p10, p11)
            }
        }
        return Mesh3D(out.toFloatArray())
    }

    /**
     * Smooth capsule centered at origin, total height ~1.0 (from -0.5 to +0.5),
     * ideal for articulated limbs (thighs, shins, upper arms, forearms).
     */
    fun createCapsule(radius: Float = 0.5f, cylinderHeight: Float = 0.5f, slices: Int = 14, capStacks: Int = 6): Mesh3D {
        val out = ArrayList<Float>()
        val halfCyl = cylinderHeight * 0.5f
        val yScale = 1f / (cylinderHeight + 2f * radius) // normalize total height to 1.0

        // Middle cylinder
        for (j in 0 until slices) {
            val a0 = (2.0 * PI * j / slices).toFloat()
            val a1 = (2.0 * PI * (j + 1) / slices).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            addV(out, c0 * radius, -halfCyl * yScale, s0 * radius, c0, 0f, s0)
            addV(out, c1 * radius, halfCyl * yScale, s1 * radius, c1, 0f, s1)
            addV(out, c1 * radius, -halfCyl * yScale, s1 * radius, c1, 0f, s1)

            addV(out, c0 * radius, -halfCyl * yScale, s0 * radius, c0, 0f, s0)
            addV(out, c0 * radius, halfCyl * yScale, s0 * radius, c0, 0f, s0)
            addV(out, c1 * radius, halfCyl * yScale, s1 * radius, c1, 0f, s1)
        }

        // Top hemisphere + Bottom hemisphere
        for (hemi in listOf(1f, -1f)) {
            for (i in 0 until capStacks) {
                val p0 = (PI * 0.5f * i / capStacks).toFloat() * hemi
                val p1 = (PI * 0.5f * (i + 1) / capStacks).toFloat() * hemi
                for (j in 0 until slices) {
                    val t0 = (2 * PI * j / slices).toFloat()
                    val t1 = (2 * PI * (j + 1) / slices).toFloat()

                    val v00 = capPoint(p0, t0, radius, halfCyl * hemi, yScale)
                    val v01 = capPoint(p0, t1, radius, halfCyl * hemi, yScale)
                    val v10 = capPoint(p1, t0, radius, halfCyl * hemi, yScale)
                    val v11 = capPoint(p1, t1, radius, halfCyl * hemi, yScale)

                    if (hemi > 0f) {
                        addTri(out, v00, v11, v01)
                        addTri(out, v00, v10, v11)
                    } else {
                        addTri(out, v00, v01, v11)
                        addTri(out, v00, v11, v10)
                    }
                }
            }
        }
        return Mesh3D(out.toFloatArray())
    }

    fun createTexturedSphere(stacks: Int = 18, slices: Int = 24): TexturedMesh3D {
        val out = ArrayList<Float>()
        val r = 0.5f
        for (i in 0 until stacks) {
            val v0 = i.toFloat() / stacks
            val v1 = (i + 1).toFloat() / stacks
            val lat0 = (0.5f - v0) * PI.toFloat()
            val lat1 = (0.5f - v1) * PI.toFloat()
            for (j in 0 until slices) {
                val u0 = j.toFloat() / slices
                val u1 = (j + 1).toFloat() / slices
                val lon0 = (u0 - 0.5f) * 2f * PI.toFloat()
                val lon1 = (u1 - 0.5f) * 2f * PI.toFloat()

                val p00 = texSpherePoint(lat0, lon0, r, u0, v0)
                val p10 = texSpherePoint(lat1, lon0, r, u0, v1)
                val p11 = texSpherePoint(lat1, lon1, r, u1, v1)
                val p01 = texSpherePoint(lat0, lon1, r, u1, v0)

                addTri(out, p00, p10, p11)
                addTri(out, p00, p11, p01)
            }
        }
        return TexturedMesh3D(out.toFloatArray())
    }

    fun createTexturedCapsule(
        radius: Float = 0.5f,
        cylinderHeight: Float = 0.7f,
        slices: Int = 18,
        capStacks: Int = 6
    ): TexturedMesh3D {
        val out = ArrayList<Float>()
        val halfCyl = cylinderHeight * 0.5f
        val yScale = 1f / (cylinderHeight + 2f * radius)

        // Cylinder middle mapped so u=0.5 faces +Z front!
        for (j in 0 until slices) {
            val u0 = j.toFloat() / slices
            val u1 = (j + 1).toFloat() / slices
            val lon0 = (u0 - 0.5f) * 2f * PI.toFloat()
            val lon1 = (u1 - 0.5f) * 2f * PI.toFloat()
            val x0 = sin(lon0); val z0 = cos(lon0)
            val x1 = sin(lon1); val z1 = cos(lon1)

            val p00 = floatArrayOf(x0 * radius, halfCyl * yScale, z0 * radius, x0, 0f, z0, u0, 0.25f)
            val p10 = floatArrayOf(x0 * radius, -halfCyl * yScale, z0 * radius, x0, 0f, z0, u0, 0.75f)
            val p11 = floatArrayOf(x1 * radius, -halfCyl * yScale, z1 * radius, x1, 0f, z1, u1, 0.75f)
            val p01 = floatArrayOf(x1 * radius, halfCyl * yScale, z1 * radius, x1, 0f, z1, u1, 0.25f)

            addTri(out, p00, p10, p11)
            addTri(out, p00, p11, p01)
        }

        // Top & bottom hemisphere caps
        for (hemi in listOf(1f, -1f)) {
            for (i in 0 until capStacks) {
                val p0 = (PI * 0.5f * i / capStacks).toFloat() * hemi
                val p1 = (PI * 0.5f * (i + 1) / capStacks).toFloat() * hemi
                val v0 = if (hemi > 0f) 0.25f * (1f - i.toFloat() / capStacks) else 0.75f + 0.25f * (i.toFloat() / capStacks)
                val v1 = if (hemi > 0f) 0.25f * (1f - (i + 1).toFloat() / capStacks) else 0.75f + 0.25f * ((i + 1).toFloat() / capStacks)
                for (j in 0 until slices) {
                    val u0 = j.toFloat() / slices
                    val u1 = (j + 1).toFloat() / slices
                    val lon0 = (u0 - 0.5f) * 2f * PI.toFloat()
                    val lon1 = (u1 - 0.5f) * 2f * PI.toFloat()

                    val c00 = texCapPoint(p0, lon0, radius, halfCyl * hemi, yScale, u0, v0)
                    val c01 = texCapPoint(p0, lon1, radius, halfCyl * hemi, yScale, u1, v0)
                    val c10 = texCapPoint(p1, lon0, radius, halfCyl * hemi, yScale, u0, v1)
                    val c11 = texCapPoint(p1, lon1, radius, halfCyl * hemi, yScale, u1, v1)

                    if (hemi > 0f) {
                        addTri(out, c00, c01, c11)
                        addTri(out, c00, c11, c10)
                    } else {
                        addTri(out, c00, c11, c01)
                        addTri(out, c00, c10, c11)
                    }
                }
            }
        }
        return TexturedMesh3D(out.toFloatArray())
    }

    /**
     * Torus in XZ plane, great for braided hair bun rings, scrunchies, belts, and collars.
     */
    fun createTorus(majorR: Float = 0.36f, minorR: Float = 0.14f, rings: Int = 18, sides: Int = 10): Mesh3D {
        val out = ArrayList<Float>()
        for (i in 0 until rings) {
            val u0 = (2 * PI * i / rings).toFloat()
            val u1 = (2 * PI * (i + 1) / rings).toFloat()
            for (j in 0 until sides) {
                val v0 = (2 * PI * j / sides).toFloat()
                val v1 = (2 * PI * (j + 1) / sides).toFloat()

                val p00 = torusPoint(u0, v0, majorR, minorR)
                val p01 = torusPoint(u0, v1, majorR, minorR)
                val p10 = torusPoint(u1, v0, majorR, minorR)
                val p11 = torusPoint(u1, v1, majorR, minorR)

                addTri(out, p00, p11, p10)
                addTri(out, p00, p01, p11)
            }
        }
        return Mesh3D(out.toFloatArray())
    }

    private fun texSpherePoint(lat: Float, lon: Float, r: Float, u: Float, v: Float): FloatArray {
        val nx = cos(lat) * sin(lon)
        val ny = sin(lat)
        val nz = cos(lat) * cos(lon)
        return floatArrayOf(nx * r, ny * r, nz * r, nx, ny, nz, u, v)
    }

    private fun texCapPoint(phi: Float, lon: Float, r: Float, offsetY: Float, yScale: Float, u: Float, v: Float): FloatArray {
        val nx = cos(phi) * sin(lon)
        val ny = sin(phi)
        val nz = cos(phi) * cos(lon)
        return floatArrayOf(nx * r, (offsetY + ny * r) * yScale, nz * r, nx, ny, nz, u, v)
    }

    private fun capPoint(phi: Float, theta: Float, r: Float, offsetY: Float, yScale: Float): FloatArray {
        val nx = cos(phi) * cos(theta)
        val ny = sin(phi)
        val nz = cos(phi) * sin(theta)
        return floatArrayOf(nx * r, (offsetY + ny * r) * yScale, nz * r, nx, ny, nz)
    }

    private fun torusPoint(u: Float, v: Float, majorR: Float, minorR: Float): FloatArray {
        val cu = cos(u); val su = sin(u)
        val cv = cos(v); val sv = sin(v)
        val x = (majorR + minorR * cv) * cu
        val y = minorR * sv
        val z = (majorR + minorR * cv) * su
        return floatArrayOf(x, y, z, cv * cu, sv, cv * su)
    }

    private fun spherePoint(phi: Float, theta: Float, r: Float): FloatArray {
        val nx = cos(phi) * cos(theta)
        val ny = sin(phi)
        val nz = cos(phi) * sin(theta)
        return floatArrayOf(nx * r, ny * r, nz * r, nx, ny, nz)
    }

    private fun addTri(out: ArrayList<Float>, a: FloatArray, b: FloatArray, c: FloatArray) {
        a.forEach { out.add(it) }
        b.forEach { out.add(it) }
        c.forEach { out.add(it) }
    }

    private fun addV(out: ArrayList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
    }
}
