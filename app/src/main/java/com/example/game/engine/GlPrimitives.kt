package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Upgraded OpenGL ES 2.0 10D+ Ultra renderer with:
 * - True inverse-transpose Normal Matrix for accurate shading on sculpted non-uniform anatomy
 * - Procedural high-detail 2D textures (tracks, train windows/doors, hazard stripes, skyscrapers)
 * - Blinn-Phong specular highlights + clearcoat + subsurface skin scatter + Fresnel rim lighting
 * - Smooth high-poly spheres, tapered capsules/limbs, 3D beveled torus rings, cylinders, cones
 */
class GlPrimitives {

    private var programId = 0
    private var aPositionLoc = 0
    private var aNormalLoc = 0
    private var aTexCoordLoc = 0

    private var uMvpMatrixLoc = 0
    private var uModelMatrixLoc = 0
    private var uNormalMatrixLoc = 0
    private var uColorLoc = 0
    private var uEmissiveLoc = 0
    private var uSpecularLoc = 0
    private var uSubsurfaceLoc = 0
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
    private lateinit var torusBuffer: FloatBuffer
    private lateinit var capsuleBuffer: FloatBuffer

    private var cylinderVertexCount = 0
    private var coneVertexCount = 0
    private var sphereVertexCount = 0
    private var discVertexCount = 0
    private var torusVertexCount = 0
    private var capsuleVertexCount = 0

    // Procedural Textures
    var texWhite = 0; private set
    var texTrackBallast = 0; private set
    var texTrainSide = 0; private set
    var texHazard = 0; private set
    var texBuilding = 0; private set
    var texGround = 0; private set
    var texFabric = 0; private set
    var texArmor = 0; private set
    var texHair = 0; private set
    var texAkatsukiCloak = 0; private set

    private val modelMatrix = FloatArray(16)
    private val invModelMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(16)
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
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("GlPrimitives", "Program link error: ${GLES20.glGetProgramInfoLog(programId)}")
        }
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
        aTexCoordLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")

        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uNormalMatrixLoc = GLES20.glGetUniformLocation(programId, "uNormalMatrix")
        uColorLoc = GLES20.glGetUniformLocation(programId, "uColor")
        uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
        uSpecularLoc = GLES20.glGetUniformLocation(programId, "uSpecular")
        uSubsurfaceLoc = GLES20.glGetUniformLocation(programId, "uSubsurface")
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
        cylinderBuffer = buildCylinderBuffer(24)
        coneBuffer = buildConeBuffer(18)
        sphereBuffer = buildSphereBuffer(16, 22)
        discBuffer = buildDiscBuffer(24)
        quadBuffer = buildTopQuadBuffer()
        torusBuffer = buildTorusBuffer(28, 12, 0.5f, 0.085f)
        capsuleBuffer = buildTaperedLimbBuffer(16, 8)

        texWhite = createWhiteTexture()
        texTrackBallast = createTrackBallastTexture()
        texTrainSide = createTrainSideTexture()
        texHazard = createHazardTexture()
        texBuilding = createBuildingTexture()
        texGround = createGroundTexture()
        texFabric = createFabricTexture()
        texArmor = createArmorTexture()
        texHair = createHairTexture()
        texAkatsukiCloak = createAkatsukiCloakTexture()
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
        ambientBoost = if (isNight) 0.38f else 0.52f

        GLES20.glUseProgram(programId)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUniform3f(uLightDirLoc, 0.45f, 0.86f, 0.38f)
        GLES20.glUniform3f(uCamPosLoc, camX, camY, camZ)
        GLES20.glUniform3f(uFogColorLoc, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogStartLoc, 48f)
        GLES20.glUniform1f(uFogEndLoc, 118f)
        GLES20.glUniform1f(uAmbientBoostLoc, ambientBoost)
        GLES20.glUniform1f(uRimBoostLoc, if (isNight) 0.36f else 0.25f)
        if (isNight) {
            GLES20.glUniform3f(uBounceColorLoc, 0.16f, 0.26f, 0.44f)
        } else {
            GLES20.glUniform3f(uBounceColorLoc, 0.20f, 0.26f, 0.34f)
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
        texScaleV: Float = 1f,
        subsurface: Float = 0f
    ) {
        setupTransform(x, y, z, sx, sy, sz, rotX, rotY, rotZ)
        drawBuffer(cubeBuffer, 36, r, g, b, a, emissive, specular, subsurface, textureId, texScaleU, texScaleV)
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
        drawBuffer(quadBuffer, 6, r, g, b, 1f, 0f, specular, 0f, textureId, texScaleU, texScaleV)
    }

    fun drawCylinder(
        x: Float, y: Float, z: Float,
        radiusX: Float, height: Float, radiusZ: Float = radiusX,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.40f,
        subsurface: Float = 0f,
        textureId: Int = texWhite,
        texScaleU: Float = 1f,
        texScaleV: Float = 1f
    ) {
        setupTransform(x, y, z, radiusX * 2f, height, radiusZ * 2f, rotX, rotY, rotZ)
        drawBuffer(cylinderBuffer, cylinderVertexCount, r, g, b, a, emissive, specular, subsurface, textureId, texScaleU, texScaleV)
    }

    fun drawTaperedLimb(
        x: Float, y: Float, z: Float,
        radiusX: Float, height: Float, radiusZ: Float = radiusX,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.35f,
        subsurface: Float = 0f,
        textureId: Int = texWhite,
        texScaleU: Float = 1f,
        texScaleV: Float = 1f
    ) {
        setupTransform(x, y, z, radiusX * 2f, height, radiusZ * 2f, rotX, rotY, rotZ)
        drawBuffer(capsuleBuffer, capsuleVertexCount, r, g, b, a, emissive, specular, subsurface, textureId, texScaleU, texScaleV)
    }

    fun drawTorus(
        x: Float, y: Float, z: Float,
        radius: Float,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.70f,
        scaleY: Float = 1f
    ) {
        setupTransform(x, y, z, radius * 2f, radius * 2f * scaleY, radius * 2f, rotX, rotY, rotZ)
        drawBuffer(torusBuffer, torusVertexCount, r, g, b, a, emissive, specular, 0f, texWhite, 1f, 1f)
    }

    fun drawCone(
        x: Float, y: Float, z: Float,
        radius: Float, height: Float,
        r: Float, g: Float, b: Float,
        a: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.22f,
        scaleZ: Float = 1f,
        subsurface: Float = 0f,
        textureId: Int = texWhite,
        texScaleU: Float = 1f,
        texScaleV: Float = 1f
    ) {
        setupTransform(x, y, z, radius * 2f, height, radius * 2f * scaleZ, rotX, rotY, rotZ)
        drawBuffer(coneBuffer, coneVertexCount, r, g, b, a, emissive, specular, subsurface, textureId, texScaleU, texScaleV)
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
        scaleZ: Float = 1f,
        rotX: Float = 0f,
        rotZ: Float = 0f,
        subsurface: Float = 0f,
        textureId: Int = texWhite,
        texScaleU: Float = 1f,
        texScaleV: Float = 1f
    ) {
        setupTransform(x, y, z, radius * 2f * scaleX, radius * 2f * scaleY, radius * 2f * scaleZ, rotX, rotY, rotZ)
        drawBuffer(sphereBuffer, sphereVertexCount, r, g, b, a, emissive, specular, subsurface, textureId, texScaleU, texScaleV)
    }

    fun drawShadowDisc(
        x: Float, y: Float, z: Float,
        radiusX: Float, radiusZ: Float = radiusX,
        alpha: Float = 0.40f
    ) {
        setupTransform(x, y, z, radiusX * 2f, 1f, radiusZ * 2f, 0f, 0f, 0f)
        drawBuffer(discBuffer, discVertexCount, 0.03f, 0.04f, 0.09f, alpha, 0.2f, 0f, 0f, texWhite, 1f, 1f)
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

        if (Matrix.invertM(invModelMatrix, 0, modelMatrix, 0)) {
            Matrix.transposeM(normalMatrix, 0, invModelMatrix, 0)
        } else {
            System.arraycopy(modelMatrix, 0, normalMatrix, 0, 16)
        }
    }

    private fun drawBuffer(
        buffer: FloatBuffer,
        vertexCount: Int,
        r: Float, g: Float, b: Float, a: Float,
        emissive: Float,
        specular: Float,
        subsurface: Float,
        textureId: Int,
        texScaleU: Float,
        texScaleV: Float
    ) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glUniformMatrix4fv(uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uNormalMatrixLoc, 1, false, normalMatrix, 0)
        GLES20.glUniform4f(uColorLoc, r, g, b, a)
        GLES20.glUniform1f(uEmissiveLoc, emissive)
        GLES20.glUniform1f(uSpecularLoc, specular)
        GLES20.glUniform1f(uSubsurfaceLoc, subsurface)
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
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e("GlPrimitives", "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
        }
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
        p.shader = LinearGradient(0f, 0f, 0f, 256f, Color.rgb(255, 255, 255), Color.rgb(200, 206, 218), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 512f, 256f, p)
        p.shader = null

        p.color = Color.argb(42, 30, 40, 60)
        p.strokeWidth = 2f
        for (y in 180..246 step 10) {
            c.drawLine(0f, y.toFloat(), 512f, y.toFloat(), p)
        }

        for (car in 0..3) {
            val bx = car * 128f
            p.color = Color.rgb(95, 108, 130)
            c.drawRoundRect(bx + 12f, 44f, bx + 52f, 238f, 6f, 6f, p)
            p.color = Color.rgb(28, 42, 68)
            c.drawRoundRect(bx + 16f, 56f, bx + 30f, 140f, 4f, 4f, p)
            c.drawRoundRect(bx + 34f, 56f, bx + 48f, 140f, 4f, 4f, p)
            p.color = Color.rgb(24, 38, 66)
            c.drawRoundRect(bx + 62f, 52f, bx + 118f, 128f, 8f, 8f, p)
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

    private fun createFabricTexture(): Int {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(242, 242, 246))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 128 step 4) {
            p.color = if ((i / 4) % 2 == 0) Color.rgb(228, 230, 236) else Color.rgb(250, 250, 254)
            p.strokeWidth = 1.5f
            c.drawLine(0f, i.toFloat(), 128f, i.toFloat(), p)
            c.drawLine(i.toFloat(), 0f, i.toFloat(), 128f, p)
        }
        p.color = Color.argb(46, 110, 120, 140)
        p.strokeWidth = 2.5f
        for (k in 0..4) {
            val y = 14f + k * 24f
            c.drawLine(0f, y, 128f, y + 6f, p)
        }
        return uploadBitmapTexture(bmp)
    }

    private fun createArmorTexture(): Int {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, 128f, Color.rgb(255, 252, 252), Color.rgb(206, 206, 214), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 128f, 128f, p)
        p.shader = null

        // Horizontal lamellar samurai armor plate seams + highlights
        for (row in 0 until 4) {
            val y = row * 32f
            p.color = Color.rgb(120, 118, 128)
            p.strokeWidth = 3.5f
            c.drawLine(0f, y, 128f, y, p)
            p.color = Color.rgb(255, 255, 255)
            p.strokeWidth = 1.8f
            c.drawLine(0f, y + 3f, 128f, y + 3f, p)
            // Metallic lacing rivets
            p.color = Color.rgb(175, 175, 185)
            for (col in 0 until 4) {
                c.drawCircle(16f + col * 32f, y + 16f, 3.2f, p)
            }
        }
        return uploadBitmapTexture(bmp)
    }

    private fun createHairTexture(): Int {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(232, 234, 240))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(303)
        for (x in 0 until 128 step 3) {
            val shade = 185 + rnd.nextInt(70)
            p.color = Color.rgb(shade, shade, minOf(255, shade + 4))
            p.strokeWidth = 2.0f
            c.drawLine(x.toFloat(), 0f, (x + (rnd.nextFloat() - 0.5f) * 6f), 128f, p)
        }
        return uploadBitmapTexture(bmp)
    }

    private fun createAkatsukiCloakTexture(): Int {
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Rich obsidian wool cloth base
        c.drawColor(Color.rgb(18, 20, 28))
        val clothPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(26, 29, 40)
            strokeWidth = 2f
        }
        for (i in 0 until 256 step 16) {
            c.drawLine(0f, i.toFloat(), 256f, i.toFloat(), clothPaint)
        }

        val cloudRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(230, 24, 38)
            style = Paint.Style.FILL
        }
        val cloudBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 248, 252)
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
        }

        fun paintCloud(cx: Float, cy: Float, scale: Float) {
            val path = Path().apply {
                addCircle(cx - 16f * scale, cy + 4f * scale, 13f * scale, Path.Direction.CW)
                addCircle(cx + 2f * scale, cy - 6f * scale, 17f * scale, Path.Direction.CW)
                addCircle(cx + 20f * scale, cy + 3f * scale, 12f * scale, Path.Direction.CW)
                addOval(cx - 22f * scale, cy - 1f * scale, cx + 26f * scale, cy + 17f * scale, Path.Direction.CW)
            }
            c.drawPath(path, cloudBorder)
            c.drawPath(path, cloudRed)
        }

        paintCloud(58f, 64f, 1.05f)
        paintCloud(186f, 76f, 0.95f)
        paintCloud(118f, 178f, 1.10f)
        paintCloud(224f, 202f, 0.85f)
        paintCloud(28f, 206f, 0.80f)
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

    /**
     * Smooth organically tapered capsule-like limb (rounded top shoulder/hip & slightly tapered ankle/wrist).
     */
    private fun buildTaperedLimbBuffer(slices: Int, stacks: Int): FloatBuffer {
        val verts = ArrayList<Float>(slices * stacks * 6 * 8)
        for (i in 0 until stacks) {
            val t0 = i.toFloat() / stacks
            val t1 = (i + 1).toFloat() / stacks
            val y0 = -0.5f + t0
            val y1 = -0.5f + t1
            // Muscle bulge profile: narrower at ankle/wrist (bottom), fuller at upper thigh/bicep (top)
            fun profileR(t: Float): Float {
                val cap = sin(t * PI).toFloat().coerceAtLeast(0.05f)
                val taper = 0.72f + 0.34f * t + 0.16f * sin(t * PI).toFloat()
                return (0.48f * taper * (0.45f + 0.55f * cap)).coerceAtLeast(0.04f)
            }
            val r0 = profileR(t0)
            val r1 = profileR(t1)
            for (j in 0 until slices) {
                val th0 = (2.0 * PI * j / slices).toFloat()
                val th1 = (2.0 * PI * (j + 1) / slices).toFloat()
                val cx0 = cos(th0); val sz0 = sin(th0)
                val cx1 = cos(th1); val sz1 = sin(th1)

                val ny0 = (t0 - 0.5f) * 0.45f
                val ny1 = (t1 - 0.5f) * 0.45f
                val len00 = sqrt(cx0 * cx0 + ny0 * ny0 + sz0 * sz0).coerceAtLeast(0.001f)
                val len01 = sqrt(cx1 * cx1 + ny0 * ny0 + sz1 * sz1).coerceAtLeast(0.001f)
                val len10 = sqrt(cx0 * cx0 + ny1 * ny1 + sz0 * sz0).coerceAtLeast(0.001f)
                val len11 = sqrt(cx1 * cx1 + ny1 * ny1 + sz1 * sz1).coerceAtLeast(0.001f)

                addV(verts, r0 * cx0, y0, r0 * sz0, cx0 / len00, ny0 / len00, sz0 / len00, 0f, t0)
                addV(verts, r1 * cx1, y1, r1 * sz1, cx1 / len11, ny1 / len11, sz1 / len11, 1f, t1)
                addV(verts, r0 * cx1, y0, r0 * sz1, cx1 / len01, ny0 / len01, sz1 / len01, 1f, t0)

                addV(verts, r0 * cx0, y0, r0 * sz0, cx0 / len00, ny0 / len00, sz0 / len00, 0f, t0)
                addV(verts, r1 * cx0, y1, r1 * sz0, cx0 / len10, ny1 / len10, sz0 / len10, 0f, t1)
                addV(verts, r1 * cx1, y1, r1 * sz1, cx1 / len11, ny1 / len11, sz1 / len11, 1f, t1)
            }
        }
        capsuleVertexCount = verts.size / 8
        return toFloatBuffer(verts.toFloatArray())
    }

    /**
     * Smooth 3D Torus ring buffer lying in XY plane (ideal for back halos & orbital rings).
     */
    private fun buildTorusBuffer(
        segMajor: Int,
        segMinor: Int,
        majorR: Float,
        minorR: Float
    ): FloatBuffer {
        val verts = ArrayList<Float>(segMajor * segMinor * 6 * 8)
        for (i in 0 until segMajor) {
            val u0 = (2.0 * PI * i / segMajor).toFloat()
            val u1 = (2.0 * PI * (i + 1) / segMajor).toFloat()
            val cu0 = cos(u0); val su0 = sin(u0)
            val cu1 = cos(u1); val su1 = sin(u1)

            for (j in 0 until segMinor) {
                val v0 = (2.0 * PI * j / segMinor).toFloat()
                val v1 = (2.0 * PI * (j + 1) / segMinor).toFloat()
                val cv0 = cos(v0); val sv0 = sin(v0)
                val cv1 = cos(v1); val sv1 = sin(v1)

                fun addTorusV(cu: Float, su: Float, cv: Float, sv: Float, uTex: Float, vTex: Float) {
                    val radial = majorR + minorR * cv
                    val px = radial * cu
                    val py = radial * su
                    val pz = minorR * sv
                    val nx = cv * cu
                    val ny = cv * su
                    val nz = sv
                    addV(verts, px, py, pz, nx, ny, nz, uTex, vTex)
                }

                addTorusV(cu0, su0, cv0, sv0, 0f, 0f)
                addTorusV(cu1, su1, cv0, sv0, 1f, 0f)
                addTorusV(cu1, su1, cv1, sv1, 1f, 1f)

                addTorusV(cu0, su0, cv0, sv0, 0f, 0f)
                addTorusV(cu1, su1, cv1, sv1, 1f, 1f)
                addTorusV(cu0, su0, cv1, sv1, 0f, 1f)
            }
        }
        torusVertexCount = verts.size / 8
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
            val rawMx = cos((a0 + a1) * 0.5f)
            val rawMz = sin((a0 + a1) * 0.5f)
            val cLen = sqrt(rawMx * rawMx + 0.45f * 0.45f + rawMz * rawMz).coerceAtLeast(0.001f)
            val mx = rawMx / cLen
            val my = 0.45f / cLen
            val mz = rawMz / cLen

            addV(verts, x0, -0.5f, z0, mx, my, mz, 0f, 1f)
            addV(verts, x1, -0.5f, z1, mx, my, mz, 1f, 1f)
            addV(verts, 0f,  0.5f, 0f, mx, my, mz, 0.5f, 0f)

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
            uniform mat4 uNormalMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            varying vec3 vNormalWorld;
            varying vec3 vWorldPos;
            varying vec2 vTexCoord;
            void main() {
                vec4 worldPos = uModelMatrix * aPosition;
                vWorldPos = worldPos.xyz;
                vNormalWorld = normalize((uNormalMatrix * vec4(aNormal, 0.0)).xyz);
                vTexCoord = aTexCoord;
                gl_Position = uMvpMatrix * aPosition;
            }
        """

        private const val FRAGMENT_SHADER_SRC = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uEmissive;
            uniform float uSpecular;
            uniform float uSubsurface;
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
                float halfDot = max(dot(n, h), 0.0001);
                float spec = pow(halfDot, 36.0) * uSpecular * 1.35;
                float clearcoat = pow(halfDot, 72.0) * uSpecular * 0.65;
                float hemi = 0.5 + 0.5 * n.y;
                float viewDot = clamp(dot(n, v), 0.0, 1.0);
                float fresnel = pow(max(1.0 - viewDot, 0.0001), 2.8) * uRimBoost;
                float wrapDiff = max((dot(n, l) + 0.45) / 1.45, 0.0);
                vec3 sssTint = vec3(0.95, 0.42, 0.30) * (wrapDiff * (1.0 - diff) * uSubsurface * 0.55);
                vec4 texel = texture2D(uTexture, vTexCoord * uTexScale);
                float light = clamp(uAmbientBoost + diff * 0.62 + hemi * 0.18 + uEmissive * 1.15, 0.0, 1.50);
                vec3 baseColor = uColor.rgb * texel.rgb;
                vec3 litColor = baseColor * light + sssTint + (uBounceColor * fillDiff * 0.55) + vec3(spec + clearcoat) + (mix(vec3(0.45, 0.85, 1.0), baseColor, 0.35) * fresnel);
                float dist = abs(vWorldPos.z);
                float fogFactor = clamp((dist - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);
                vec3 finalRgb = mix(litColor, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uColor.a * texel.a);
            }
        """
    }
}
