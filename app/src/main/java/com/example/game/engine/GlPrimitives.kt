package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Upgraded OpenGL ES 2.0 3D renderer with:
 * - Procedural high-detail 2D textures (tracks, train windows/doors, hazard stripes, skyscrapers)
 * - Blinn-Phong specular highlights + Fresnel rim lighting + atmospheric fog
 * - Smooth UV-spheres, capsules, cylinders, cones, and textured planes
 */
class GlPrimitives {

    private var programId = 0
    private var aPositionLoc = 0
    private var aNormalLoc = 0
    private var aTexCoordLoc = 0

    private var uMvpMatrixLoc = 0
    private var uModelMatrixLoc = 0
    private var uColorLoc = 0
    private var uEmissiveLoc = 0
    private var uSpecularLoc = 0
    private var uLightDirLoc = 0
    private var uCamPosLoc = 0
    private var uFogColorLoc = 0
    private var uFogStartLoc = 0
    private var uFogEndLoc = 0
    private var uAmbientBoostLoc = 0
    private var uRimBoostLoc = 0
    private var uBounceColorLoc = 0
    private var uTextureLoc = 0
    private var uTexScaleLoc = 0

    private lateinit var cubeBuffer: FloatBuffer
    private lateinit var cylinderBuffer: FloatBuffer
    private lateinit var coneBuffer: FloatBuffer
    private lateinit var sphereBuffer: FloatBuffer
    private lateinit var discBuffer: FloatBuffer
    private lateinit var quadBuffer: FloatBuffer

    private var cylinderVertexCount = 0
    private var coneVertexCount = 0
    private var sphereVertexCount = 0
    private var discVertexCount = 0

    // Procedural Textures
    var texWhite = 0; private set
    var texTrackBallast = 0; private set
    var texTrainSide = 0; private set
    var texHazard = 0; private set
    var texBuilding = 0; private set
    var texGround = 0; private set

    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    val viewMatrix = FloatArray(16)
    val projMatrix = FloatArray(16)
    val vpMatrix = FloatArray(16)

    private var fogR = 0.5f
    private var fogG = 0.8f
    private var fogB = 0.98f
    private var ambientBoost = 0.48f

    fun init() {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER_SRC)
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_SRC)

        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vertexShader)
        GLES20.glAttachShader(programId, fragmentShader)
        GLES20.glLinkProgram(programId)

        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
        aTexCoordLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")

        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uColorLoc = GLES20.glGetUniformLocation(programId, "uColor")
        uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
        uSpecularLoc = GLES20.glGetUniformLocation(programId, "uSpecular")
        uLightDirLoc = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCamPosLoc = GLES20.glGetUniformLocation(programId, "uCamPos")
        uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogStartLoc = GLES20.glGetUniformLocation(programId, "uFogStart")
        uFogEndLoc = GLES20.glGetUniformLocation(programId, "uFogEnd")
        uAmbientBoostLoc = GLES20.glGetUniformLocation(programId, "uAmbientBoost")
        uRimBoostLoc = GLES20.glGetUniformLocation(programId, "uRimBoost")
        uBounceColorLoc = GLES20.glGetUniformLocation(programId, "uBounceColor")
        uTextureLoc = GLES20.glGetUniformLocation(programId, "uTexture")
        uTexScaleLoc = GLES20.glGetUniformLocation(programId, "uTexScale")

        cubeBuffer = buildCubeBuffer()
        cylinderBuffer = buildCylinderBuffer(18)
        coneBuffer = buildConeBuffer(14)
        sphereBuffer = buildSphereBuffer(10, 14)
        discBuffer = buildDiscBuffer(18)
        quadBuffer = buildTopQuadBuffer()

        texWhite = createWhiteTexture()
        texTrackBallast = createTrackBallastTexture()
        texTrainSide = createTrainSideTexture()
        texHazard = createHazardTexture()
        texBuilding = createBuildingTexture()
        texGround = createGroundTexture()
    }

    fun beginFrame(
        fogRed: Float,
        fogGreen: Float,
        fogBlue: Float,
        camX: Float,
        camY: Float,
        camZ: Float,
        isNight: Boolean
    ) {
        fogR = fogRed
        fogG = fogGreen
        fogB = fogBlue
        ambientBoost = if (isNight) 0.36f else 0.52f

        GLES20.glUseProgram(programId)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUniform3f(uLightDirLoc, 0.45f, 0.86f, 0.38f)
        GLES20.glUniform3f(uCamPosLoc, camX, camY, camZ)
        GLES20.glUniform3f(uFogColorLoc, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogStartLoc, 48f)
        GLES20.glUniform1f(uFogEndLoc, 118f)
        GLES20.glUniform1f(uAmbientBoostLoc, ambientBoost)
        GLES20.glUniform1f(uRimBoostLoc, if (isNight) 0.36f else 0.24f)
        if (isNight) {
            GLES20.glUniform3f(uBounceColorLoc, 0.14f, 0.24f, 0.42f)
        } else {
            GLES20.glUniform3f(uBounceColorLoc, 0.18f, 0.24f, 0.32f)
        }
        GLES20.glUniform1i(uTextureLoc, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
    }

    fun drawBox(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.25f,
        textureId: Int = texWhite,
        texScaleU: Float = 1f,
        texScaleV: Float = 1f
    ) {
        setupTransform(x, y, z, sx, sy, sz, rotX, rotY, rotZ)
        drawBuffer(cubeBuffer, 36, r, g, b, a, emissive, specular, textureId, texScaleU, texScaleV)
    }

    fun drawTexturedGround(
        x: Float, y: Float, z: Float,
        sx: Float, sz: Float,
        r: Float, g: Float, b: Float,
        textureId: Int,
        texScaleU: Float,
        texScaleV: Float,
        specular: Float = 0.08f
    ) {
        setupTransform(x, y, z, sx, 1f, sz, 0f, 0f, 0f)
        drawBuffer(quadBuffer, 6, r, g, b, 1f, 0f, specular, textureId, texScaleU, texScaleV)
    }

    fun drawCylinder(
        x: Float, y: Float, z: Float,
        radiusX: Float, height: Float, radiusZ: Float = radiusX,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.40f
    ) {
        setupTransform(x, y, z, radiusX * 2f, height, radiusZ * 2f, rotX, rotY, rotZ)
        drawBuffer(cylinderBuffer, cylinderVertexCount, r, g, b, a, emissive, specular, texWhite, 1f, 1f)
    }

    fun drawCone(
        x: Float, y: Float, z: Float,
        radius: Float, height: Float,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.22f
    ) {
        setupTransform(x, y, z, radius * 2f, height, radius * 2f, rotX, rotY, rotZ)
        drawBuffer(coneBuffer, coneVertexCount, r, g, b, a, emissive, specular, texWhite, 1f, 1f)
    }

    fun drawSphereApprox(
        x: Float, y: Float, z: Float,
        radius: Float,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        rotY: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.45f,
        scaleX: Float = 1f,
        scaleY: Float = 1f,
        scaleZ: Float = 1f
    ) {
        setupTransform(x, y, z, radius * 2f * scaleX, radius * 2f * scaleY, radius * 2f * scaleZ, 0f, rotY, 0f)
        drawBuffer(sphereBuffer, sphereVertexCount, r, g, b, a, emissive, specular, texWhite, 1f, 1f)
    }

    fun drawShadowDisc(
        x: Float, y: Float, z: Float,
        radiusX: Float, radiusZ: Float = radiusX,
        alpha: Float = 0.40f
    ) {
        setupTransform(x, y, z, radiusX * 2f, 1f, radiusZ * 2f, 0f, 0f, 0f)
        drawBuffer(discBuffer, discVertexCount, 0.03f, 0.04f, 0.09f, alpha, 0.2f, 0f, texWhite, 1f, 1f)
    }

    private fun setupTransform(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotX: Float, rotY: Float, rotZ: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    }

    private fun drawBuffer(
        buffer: FloatBuffer,
        vertexCount: Int,
        r: Float, g: Float, b: Float, a: Float,
        emissive: Float,
        specular: Float,
        textureId: Int,
        texScaleU: Float,
        texScaleV: Float
    ) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glUniformMatrix4fv(uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(uColorLoc, r, g, b, a)
        GLES20.glUniform1f(uEmissiveLoc, emissive)
        GLES20.glUniform1f(uSpecularLoc, specular)
        GLES20.glUniform2f(uTexScaleLoc, texScaleU, texScaleV)

        val stride = 8 * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(aTexCoordLoc)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, stride, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun uploadBitmapTexture(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        return ids[0]
    }

    private fun createWhiteTexture(): Int {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        return uploadBitmapTexture(bmp)
    }

    private fun createTrackBallastTexture(): Int {
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(175, 175, 180))
        val p = Paint()
        val rnd = Random(42)
        for (i in 0 until 2200) {
            val shade = 120 + rnd.nextInt(110)
            p.color = Color.rgb(shade, shade, shade + 4)
            val rx = rnd.nextFloat() * 256f
            val ry = rnd.nextFloat() * 256f
            c.drawRect(rx, ry, rx + 3f + rnd.nextFloat() * 4f, ry + 3f + rnd.nextFloat() * 4f, p)
        }
        return uploadBitmapTexture(bmp)
    }

    private fun createTrainSideTexture(): Int {
        val bmp = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Metallic brushed body base (multiplied by train livery uColor!)
        p.shader = LinearGradient(0f, 0f, 0f, 256f, Color.rgb(255, 255, 255), Color.rgb(200, 206, 218), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 512f, 256f, p)
        p.shader = null

        // Corrugated steel panel seams
        p.color = Color.argb(42, 30, 40, 60)
        p.strokeWidth = 2f
        for (y in 180..246 step 10) {
            c.drawLine(0f, y.toFloat(), 512f, y.toFloat(), p)
        }

        // Doors & dark reflective passenger windows
        for (car in 0..3) {
            val bx = car * 128f
            // Double metro door frame
            p.color = Color.rgb(95, 108, 130)
            c.drawRoundRect(bx + 12f, 44f, bx + 52f, 238f, 6f, 6f, p)
            p.color = Color.rgb(28, 42, 68)
            c.drawRoundRect(bx + 16f, 56f, bx + 30f, 140f, 4f, 4f, p)
            c.drawRoundRect(bx + 34f, 56f, bx + 48f, 140f, 4f, 4f, p)
            // Panoramic tinted glass windows
            p.color = Color.rgb(24, 38, 66)
            c.drawRoundRect(bx + 62f, 52f, bx + 118f, 128f, 8f, 8f, p)
            // Sky reflection streak inside window glass
            p.color = Color.argb(95, 180, 230, 255)
            c.drawLine(bx + 70f, 120f, bx + 98f, 58f, p)
        }
        return uploadBitmapTexture(bmp)
    }

    private fun createHazardTexture(): Int {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(255, 212, 36))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 30, 36)
            strokeWidth = 22f
        }
        for (i in -128..256 step 44) {
            c.drawLine(i.toFloat(), 0f, (i + 128).toFloat(), 128f, p)
        }
        return uploadBitmapTexture(bmp)
    }

    private fun createBuildingTexture(): Int {
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(215, 222, 232))
        val p = Paint()
        val rnd = Random(99)
        for (row in 0 until 8) {
            for (col in 0 until 6) {
                val lit = rnd.nextFloat() < 0.65f
                p.color = if (lit) Color.rgb(245, 240, 200) else Color.rgb(65, 82, 110)
                val x = col * 42f + 7f
                val y = row * 31f + 6f
                c.drawRect(x, y, x + 28f, y + 20f, p)
            }
        }
        return uploadBitmapTexture(bmp)
    }

    private fun createGroundTexture(): Int {
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(225, 225, 225))
        val p = Paint()
        val rnd = Random(7)
        for (i in 0 until 1500) {
            val v = 190 + rnd.nextInt(65)
            p.color = Color.rgb(v, v, v)
            val rx = rnd.nextFloat() * 256f
            val ry = rnd.nextFloat() * 256f
            c.drawCircle(rx, ry, 2f + rnd.nextFloat() * 3f, p)
        }
        return uploadBitmapTexture(bmp)
    }

    private fun toFloatBuffer(data: FloatArray): FloatBuffer {
        val bb = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
        return bb.asFloatBuffer().apply {
            put(data)
            position(0)
        }
    }

    private fun buildTopQuadBuffer(): FloatBuffer {
        val data = floatArrayOf(
            -0.5f, 0f,  0.5f, 0f, 1f, 0f, 0f, 1f,
             0.5f, 0f,  0.5f, 0f, 1f, 0f, 1f, 1f,
             0.5f, 0f, -0.5f, 0f, 1f, 0f, 1f, 0f,
            -0.5f, 0f,  0.5f, 0f, 1f, 0f, 0f, 1f,
             0.5f, 0f, -0.5f, 0f, 1f, 0f, 1f, 0f,
            -0.5f, 0f, -0.5f, 0f, 1f, 0f, 0f, 0f
        )
        return toFloatBuffer(data)
    }

    private fun buildCubeBuffer(): FloatBuffer {
        val data = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0f, 1f,
             0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 1f, 1f,
             0.5f,  0.5f, 0.5f, 0f, 0f, 1f, 1f, 0f,
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0f, 1f,
             0.5f,  0.5f, 0.5f, 0f, 0f, 1f, 1f, 0f,
            -0.5f,  0.5f, 0.5f, 0f, 0f, 1f, 0f, 0f,
            // Back (-Z)
             0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 0f, 1f,
            -0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 1f, 1f,
            -0.5f,  0.5f, -0.5f, 0f, 0f, -1f, 1f, 0f,
             0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 0f, 1f,
            -0.5f,  0.5f, -0.5f, 0f, 0f, -1f, 1f, 0f,
             0.5f,  0.5f, -0.5f, 0f, 0f, -1f, 0f, 0f,
            // Right (+X)
             0.5f, -0.5f,  0.5f, 1f, 0f, 0f, 0f, 1f,
             0.5f, -0.5f, -0.5f, 1f, 0f, 0f, 1f, 1f,
             0.5f,  0.5f, -0.5f, 1f, 0f, 0f, 1f, 0f,
             0.5f, -0.5f,  0.5f, 1f, 0f, 0f, 0f, 1f,
             0.5f,  0.5f, -0.5f, 1f, 0f, 0f, 1f, 0f,
             0.5f,  0.5f,  0.5f, 1f, 0f, 0f, 0f, 0f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f,
            -0.5f, -0.5f,  0.5f, -1f, 0f, 0f, 1f, 1f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f, 1f, 0f,
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f, 1f, 0f,
            -0.5f,  0.5f, -0.5f, -1f, 0f, 0f, 0f, 0f,
            // Top (+Y)
            -0.5f,  0.5f,  0.5f, 0f, 1f, 0f, 0f, 1f,
             0.5f,  0.5f,  0.5f, 0f, 1f, 0f, 1f, 1f,
             0.5f,  0.5f, -0.5f, 0f, 1f, 0f, 1f, 0f,
            -0.5f,  0.5f,  0.5f, 0f, 1f, 0f, 0f, 1f,
             0.5f,  0.5f, -0.5f, 0f, 1f, 0f, 1f, 0f,
            -0.5f,  0.5f, -0.5f, 0f, 1f, 0f, 0f, 0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0f, 1f,
             0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 1f, 1f,
             0.5f, -0.5f,  0.5f, 0f, -1f, 0f, 1f, 0f,
            -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0f, 1f,
             0.5f, -0.5f,  0.5f, 0f, -1f, 0f, 1f, 0f,
            -0.5f, -0.5f,  0.5f, 0f, -1f, 0f, 0f, 0f
        )
        return toFloatBuffer(data)
    }

    private fun buildCylinderBuffer(segments: Int): FloatBuffer {
        val verts = ArrayList<Float>(segments * 12 * 8)
        val r = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = r * cos(a0); val z0 = r * sin(a0)
            val x1 = r * cos(a1); val z1 = r * sin(a1)
            val nx0 = cos(a0); val nz0 = sin(a0)
            val nx1 = cos(a1); val nz1 = sin(a1)
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            addV(verts, x0, -0.5f, z0, nx0, 0f, nz0, u0, 1f)
            addV(verts, x1, -0.5f, z1, nx1, 0f, nz1, u1, 1f)
            addV(verts, x1,  0.5f, z1, nx1, 0f, nz1, u1, 0f)

            addV(verts, x0, -0.5f, z0, nx0, 0f, nz0, u0, 1f)
            addV(verts, x1,  0.5f, z1, nx1, 0f, nz1, u1, 0f)
            addV(verts, x0,  0.5f, z0, nx0, 0f, nz0, u0, 0f)

            addV(verts, 0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            addV(verts, x0, 0.5f, z0, 0f, 1f, 0f, 0.5f + x0, 0.5f + z0)
            addV(verts, x1, 0.5f, z1, 0f, 1f, 0f, 0.5f + x1, 0.5f + z1)

            addV(verts, 0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            addV(verts, x1, -0.5f, z1, 0f, -1f, 0f, 0.5f + x1, 0.5f + z1)
            addV(verts, x0, -0.5f, z0, 0f, -1f, 0f, 0.5f + x0, 0.5f + z0)
        }
        cylinderVertexCount = verts.size / 8
        return toFloatBuffer(verts.toFloatArray())
    }

    private fun buildConeBuffer(segments: Int): FloatBuffer {
        val verts = ArrayList<Float>(segments * 6 * 8)
        val r = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x0 = r * cos(a0); val z0 = r * sin(a0)
            val x1 = r * cos(a1); val z1 = r * sin(a1)
            val mx = cos((a0 + a1) * 0.5f)
            val mz = sin((a0 + a1) * 0.5f)

            addV(verts, x0, -0.5f, z0, mx, 0.45f, mz, 0f, 1f)
            addV(verts, x1, -0.5f, z1, mx, 0.45f, mz, 1f, 1f)
            addV(verts, 0f,  0.5f, 0f, mx, 0.45f, mz, 0.5f, 0f)

            addV(verts, 0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            addV(verts, x1, -0.5f, z1, 0f, -1f, 0f, 1f, 1f)
            addV(verts, x0, -0.5f, z0, 0f, -1f, 0f, 0f, 1f)
        }
        coneVertexCount = verts.size / 8
        return toFloatBuffer(verts.toFloatArray())
    }

    private fun buildSphereBuffer(stacks: Int, slices: Int): FloatBuffer {
        val verts = ArrayList<Float>(stacks * slices * 6 * 8)
        val r = 0.5f
        for (i in 0 until stacks) {
            val phi0 = (PI * i / stacks).toFloat()
            val phi1 = (PI * (i + 1) / stacks).toFloat()
            val y0 = r * cos(phi0); val r0 = r * sin(phi0)
            val y1 = r * cos(phi1); val r1 = r * sin(phi1)
            for (j in 0 until slices) {
                val th0 = (2.0 * PI * j / slices).toFloat()
                val th1 = (2.0 * PI * (j + 1) / slices).toFloat()

                val p00x = r0 * cos(th0); val p00z = r0 * sin(th0)
                val p01x = r0 * cos(th1); val p01z = r0 * sin(th1)
                val p10x = r1 * cos(th0); val p10z = r1 * sin(th0)
                val p11x = r1 * cos(th1); val p11z = r1 * sin(th1)

                addV(verts, p00x, y0, p00z, p00x * 2f, y0 * 2f, p00z * 2f, 0f, 0f)
                addV(verts, p10x, y1, p10z, p10x * 2f, y1 * 2f, p10z * 2f, 0f, 1f)
                addV(verts, p11x, y1, p11z, p11x * 2f, y1 * 2f, p11z * 2f, 1f, 1f)

                addV(verts, p00x, y0, p00z, p00x * 2f, y0 * 2f, p00z * 2f, 0f, 0f)
                addV(verts, p11x, y1, p11z, p11x * 2f, y1 * 2f, p11z * 2f, 1f, 1f)
                addV(verts, p01x, y0, p01z, p01x * 2f, y0 * 2f, p01z * 2f, 1f, 0f)
            }
        }
        sphereVertexCount = verts.size / 8
        return toFloatBuffer(verts.toFloatArray())
    }

    private fun buildDiscBuffer(segments: Int): FloatBuffer {
        val verts = ArrayList<Float>(segments * 3 * 8)
        val r = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            addV(verts, 0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            addV(verts, r * cos(a0), 0f, r * sin(a0), 0f, 1f, 0f, 0f, 0f)
            addV(verts, r * cos(a1), 0f, r * sin(a1), 0f, 1f, 0f, 1f, 1f)
        }
        discVertexCount = verts.size / 8
        return toFloatBuffer(verts.toFloatArray())
    }

    private fun addV(
        verts: ArrayList<Float>,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(u); verts.add(v)
    }

    companion object {
        private const val VERTEX_SHADER_SRC = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            varying vec3 vNormalWorld;
            varying vec3 vWorldPos;
            varying vec2 vTexCoord;
            void main() {
                vec4 worldPos = uModelMatrix * aPosition;
                vWorldPos = worldPos.xyz;
                vNormalWorld = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                vTexCoord = aTexCoord;
                gl_Position = uMvpMatrix * aPosition;
            }
        """

        private const val FRAGMENT_SHADER_SRC = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uEmissive;
            uniform float uSpecular;
            uniform vec3 uLightDir;
            uniform vec3 uCamPos;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform float uAmbientBoost;
            uniform float uRimBoost;
            uniform vec3 uBounceColor;
            uniform sampler2D uTexture;
            uniform vec2 uTexScale;
            varying vec3 vNormalWorld;
            varying vec3 vWorldPos;
            varying vec2 vTexCoord;
            void main() {
                vec3 n = normalize(vNormalWorld);
                vec3 l = normalize(uLightDir);
                vec3 fillL = normalize(vec3(-0.65, 0.45, -0.55));
                vec3 v = normalize(uCamPos - vWorldPos);
                vec3 h = normalize(l + v);
                float diff = max(dot(n, l), 0.0);
                float fillDiff = max(dot(n, fillL), 0.0);
                float spec = pow(max(dot(n, h), 0.0), 36.0) * uSpecular * 1.35;
                float clearcoat = pow(max(dot(n, h), 0.0), 72.0) * uSpecular * 0.65;
                float hemi = 0.5 + 0.5 * n.y;
                float fresnel = pow(1.0 - max(dot(n, v), 0.0), 2.8) * uRimBoost;
                vec4 texel = texture2D(uTexture, vTexCoord * uTexScale);
                float light = clamp(uAmbientBoost + diff * 0.62 + hemi * 0.18 + uEmissive * 1.15, 0.0, 1.50);
                vec3 baseColor = uColor.rgb * texel.rgb;
                vec3 litColor = baseColor * light + (uBounceColor * fillDiff * 0.55) + vec3(spec + clearcoat) + (mix(vec3(0.45, 0.85, 1.0), baseColor, 0.35) * fresnel);
                float dist = abs(vWorldPos.z);
                float fogFactor = clamp((dist - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);
                vec3 finalRgb = mix(litColor, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uColor.a * texel.a);
            }
        """
    }
}
