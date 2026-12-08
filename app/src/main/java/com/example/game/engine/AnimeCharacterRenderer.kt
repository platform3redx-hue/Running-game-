package com.example.game.engine

import android.opengl.GLES20
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail sculpted anime fighters (Madara Uchiha, Satoru Gojo, Kakashi Hatake, Itachi Uchiha)
 * with layered armor/cloaks, multi-strand hair, articulated facial features, Sharingan/Six-Eyes,
 * and true 3D Torus chakra/Limitless VFX.
 */
internal class AnimeCharacterRenderer(private val gl: GlPrimitives) {

    fun drawMadara(
        x: Float,
        y: Float,
        z: Float,
        torsoY: Float,
        headX: Float,
        headY: Float,
        headZ: Float,
        baseY: Float,
        footOffsetY: Float,
        bodyPitch: Float,
        bodyRoll: Float,
        yawDeg: Float,
        capeWave: Float,
        animTime: Float,
        skinR: Float,
        skinG: Float,
        skinB: Float,
        lx: (Float, Float) -> Float,
        lz: (Float, Float) -> Float,
        hx: (Float, Float) -> Float,
        hz: (Float, Float) -> Float,
        drawEyes: (Float, Float, Float, Float, Float, Float, Float, Float) -> Unit
    ) {
        // High-collar dark shinobi under-tunic
        gl.drawCylinder(headX, headY - 0.14f, headZ, 0.145f, 0.15f, 0.145f, 0.09f, 0.10f, 0.14f, rotY = yawDeg, textureId = gl.texFabric, texScaleU = 2f, texScaleV = 1.5f)

        // Layered crimson O-yoroi samurai breastplate with riveted armor texture & Uchiha crest
        gl.drawCylinder(
            lx(0f, 0.01f), torsoY + 0.04f, lz(0f, 0.01f),
            0.295f, 0.44f, 0.21f,
            0.78f, 0.11f, 0.15f,
            rotX = bodyPitch, rotY = yawDeg, rotZ = bodyRoll,
            specular = 0.80f,
            textureId = gl.texArmor, texScaleU = 2f, texScaleV = 2f
        )
        gl.drawBox(
            lx(0f, 0.20f), torsoY + 0.05f, lz(0f, 0.20f),
            0.34f, 0.36f, 0.05f,
            0.84f, 0.12f, 0.16f,
            rotX = bodyPitch, rotY = yawDeg, rotZ = bodyRoll,
            specular = 0.85f,
            textureId = gl.texArmor, texScaleU = 1.5f, texScaleV = 2f
        )
        // Back armor plate + Uchiha fan crest for 3rd-person camera attraction
        gl.drawCylinder(lx(0f, -0.22f), torsoY + 0.06f, lz(0f, -0.22f), 0.10f, 0.03f, 0.10f, 0.96f, 0.22f, 0.25f, rotX = 90f + bodyPitch, rotY = yawDeg, specular = 0.85f)
        gl.drawCylinder(lx(0f, 0.23f), torsoY + 0.18f, lz(0f, 0.23f), 0.045f, 0.025f, 0.045f, 0.98f, 0.82f, 0.22f, rotX = 90f + bodyPitch, rotY = yawDeg, specular = 0.9f)

        // Dual layered shoulder pauldrons (Sode) & forearm bracers
        for (side in listOf(-1f, 1f)) {
            gl.drawBox(
                lx(side * 0.34f, 0f), torsoY + 0.22f, lz(side * 0.34f, 0f),
                0.22f, 0.08f, 0.28f,
                0.86f, 0.12f, 0.16f,
                rotY = yawDeg, rotZ = -side * 22f, specular = 0.82f,
                textureId = gl.texArmor, texScaleU = 1.5f, texScaleV = 1.5f
            )
            gl.drawBox(
                lx(side * 0.37f, 0f), torsoY + 0.14f, lz(side * 0.37f, 0f),
                0.21f, 0.08f, 0.26f,
                0.70f, 0.10f, 0.13f,
                rotY = yawDeg, rotZ = -side * 28f, specular = 0.78f,
                textureId = gl.texArmor, texScaleU = 1.5f, texScaleV = 1.5f
            )
            gl.drawCylinder(
                lx(side * 0.33f, 0.08f), torsoY - 0.10f, lz(side * 0.33f, 0.08f),
                0.082f, 0.20f, 0.082f,
                0.76f, 0.11f, 0.14f,
                rotX = bodyPitch, rotY = yawDeg, specular = 0.8f,
                textureId = gl.texArmor
            )
        }

        // Segmented waist tassets (Kusazuri) + black obi belt
        val waistY = baseY + 0.76f + footOffsetY
        gl.drawCylinder(x, waistY + 0.04f, z, 0.26f, 0.09f, 0.19f, 0.14f, 0.15f, 0.20f, rotY = yawDeg, textureId = gl.texFabric)
        gl.drawBox(lx(-0.22f, 0f), waistY - 0.14f, lz(-0.22f, 0f), 0.12f, 0.34f, 0.32f, 0.78f, 0.10f, 0.14f, rotY = yawDeg, rotZ = 14f, specular = 0.75f, textureId = gl.texArmor)
        gl.drawBox(lx(0.22f, 0f), waistY - 0.14f, lz(0.22f, 0f), 0.12f, 0.34f, 0.32f, 0.78f, 0.10f, 0.14f, rotY = yawDeg, rotZ = -14f, specular = 0.75f, textureId = gl.texArmor)
        gl.drawBox(lx(0f, -0.18f), waistY - 0.16f, lz(0f, -0.18f), 0.38f, 0.36f, 0.06f, 0.72f, 0.10f, 0.13f, rotX = 16f + capeWave * 0.35f, rotY = yawDeg, specular = 0.75f, textureId = gl.texArmor)

        // Realistic Sharingan eyes (white sclera + scarlet iris + crisp pupil + catchlight)
        drawEyes(headX, headY, headZ, yawDeg, 0.96f, 0.10f, 0.16f, 0.65f)

        // Wild sculpted obsidian hair mane with directional hair-strand texture
        gl.drawSphereApprox(hx(0f, -0.04f), headY + 0.10f, hz(0f, -0.04f), 0.23f, 0.07f, 0.07f, 0.11f, rotY = yawDeg, scaleY = 0.92f, scaleZ = 1.08f, specular = 0.42f, textureId = gl.texHair, texScaleU = 2f, texScaleV = 2f)
        gl.drawCone(hx(-0.14f, 0.12f), headY - 0.03f, hz(-0.14f, 0.12f), 0.055f, 0.24f, 0.07f, 0.07f, 0.11f, rotX = 166f, rotY = yawDeg, rotZ = 12f, specular = 0.42f, textureId = gl.texHair)
        gl.drawCone(hx(0.14f, 0.12f), headY - 0.03f, hz(0.14f, 0.12f), 0.055f, 0.24f, 0.07f, 0.07f, 0.11f, rotX = 166f, rotY = yawDeg, rotZ = -12f, specular = 0.42f, textureId = gl.texHair)
        gl.drawCone(hx(0.02f, 0.18f), headY + 0.09f, hz(0.02f, 0.18f), 0.05f, 0.18f, 0.07f, 0.07f, 0.11f, rotX = 152f, rotY = yawDeg, rotZ = -18f, textureId = gl.texHair)
        for (i in -2..2) {
            gl.drawCone(
                hx(i * 0.10f, -0.15f), headY + 0.14f - abs(i) * 0.04f, hz(i * 0.10f, -0.15f),
                0.11f, 0.42f,
                0.07f, 0.07f, 0.11f,
                rotX = -58f - capeWave * 0.3f, rotY = yawDeg, rotZ = -i * 22f,
                specular = 0.40f, textureId = gl.texHair
            )
            gl.drawCone(
                hx(i * 0.11f, -0.22f), torsoY + 0.20f - abs(i) * 0.05f, hz(i * 0.11f, -0.22f),
                0.11f, 0.56f,
                0.06f, 0.06f, 0.10f,
                rotX = 158f + capeWave * 0.4f, rotY = yawDeg, rotZ = -i * 15f,
                specular = 0.36f, textureId = gl.texHair
            )
        }

        // Smooth 3D Torus Susanoo purple chakra ring floating behind torso
        GLES20.glDepthMask(false)
        gl.drawTorus(
            lx(0f, -0.34f), torsoY + 0.14f, lz(0f, -0.34f),
            radius = 0.56f,
            r = 0.66f, g = 0.18f, b = 1.0f,
            a = 0.62f,
            rotY = yawDeg,
            rotZ = (animTime * 120f) % 360f,
            emissive = 0.85f
        )
        GLES20.glDepthMask(true)
    }

    fun drawGojo(
        x: Float,
        y: Float,
        z: Float,
        torsoY: Float,
        headX: Float,
        headY: Float,
        headZ: Float,
        baseY: Float,
        footOffsetY: Float,
        bodyPitch: Float,
        bodyRoll: Float,
        yawDeg: Float,
        animTime: Float,
        lx: (Float, Float) -> Float,
        lz: (Float, Float) -> Float,
        hx: (Float, Float) -> Float,
        hz: (Float, Float) -> Float
    ) {
        // High-collar sleek Jujutsu Tech uniform with woven fabric texture & gold collar button
        gl.drawCylinder(
            lx(0f, 0f), torsoY + 0.03f, lz(0f, 0f),
            0.255f, 0.54f, 0.175f,
            0.11f, 0.13f, 0.22f,
            rotX = bodyPitch, rotY = yawDeg, rotZ = bodyRoll, specular = 0.42f,
            textureId = gl.texFabric, texScaleU = 2f, texScaleV = 2f
        )
        gl.drawCylinder(headX, headY - 0.15f, headZ, 0.155f, 0.16f, 0.155f, 0.11f, 0.13f, 0.22f, rotY = yawDeg, specular = 0.4f, textureId = gl.texFabric)
        gl.drawSphereApprox(lx(0.05f, 0.16f), torsoY + 0.25f, lz(0.05f, 0.16f), 0.032f, 0.96f, 0.80f, 0.22f, specular = 0.95f)
        gl.drawBox(lx(0f, 0.17f), torsoY + 0.04f, lz(0f, 0.17f), 0.03f, 0.40f, 0.02f, 0.20f, 0.26f, 0.40f, rotX = bodyPitch, rotY = yawDeg)

        // Contoured black silk blindfold wrapping around upper face & temples
        gl.drawCylinder(headX, headY + 0.035f, headZ, 0.222f, 0.105f, 0.212f, 0.05f, 0.06f, 0.10f, rotY = yawDeg, specular = 0.26f, textureId = gl.texFabric)
        gl.drawBox(hx(-0.075f, 0.205f), headY + 0.035f, hz(-0.075f, 0.205f), 0.065f, 0.018f, 0.02f, 0.25f, 0.92f, 1.0f, rotY = yawDeg, emissive = 0.78f)
        gl.drawBox(hx(0.075f, 0.205f), headY + 0.035f, hz(0.075f, 0.205f), 0.065f, 0.018f, 0.02f, 0.25f, 0.92f, 1.0f, rotY = yawDeg, emissive = 0.78f)

        // Sculpted ivory-white gravity-defying spiky hair with silky hair-strand shading
        gl.drawSphereApprox(headX, headY + 0.13f, headZ - 0.01f, 0.225f, 0.95f, 0.97f, 1.0f, rotY = yawDeg, scaleY = 0.80f, specular = 0.48f, textureId = gl.texHair, texScaleU = 2f, texScaleV = 2f)
        for (row in -1..1) {
            for (spike in -2..2) {
                gl.drawCone(
                    hx(spike * 0.065f, row * 0.065f - 0.02f),
                    headY + 0.29f - abs(spike) * 0.02f,
                    hz(spike * 0.065f, row * 0.065f - 0.02f),
                    0.072f, 0.24f,
                    0.96f, 0.98f, 1.0f,
                    rotX = row * 16f, rotY = yawDeg, rotZ = -spike * 14f,
                    specular = 0.44f, textureId = gl.texHair
                )
            }
        }

        // Orbiting Limitless Infinity spheres (Lapse Blue & Reversal Red) with 3D torus rings
        val orbAngle = animTime * 3.4f
        val ox1 = x + cos(orbAngle) * 0.84f
        val oz1 = z + sin(orbAngle) * 0.84f
        val oy1 = torsoY + 0.28f + sin(animTime * 5f) * 0.10f
        val ox2 = x + cos(orbAngle + 3.14f) * 0.84f
        val oz2 = z + sin(orbAngle + 3.14f) * 0.84f
        val oy2 = torsoY + 0.28f - sin(animTime * 5f) * 0.10f

        gl.drawSphereApprox(ox1, oy1, oz1, 0.10f, 0.22f, 0.90f, 1.0f, emissive = 0.95f)
        gl.drawTorus(ox1, oy1, oz1, 0.17f, 0.45f, 0.96f, 1.0f, a = 0.72f, rotX = 65f, rotY = (animTime * 220f) % 360f, emissive = 0.85f)

        gl.drawSphereApprox(ox2, oy2, oz2, 0.10f, 0.98f, 0.18f, 0.36f, emissive = 0.95f)
        gl.drawTorus(ox2, oy2, oz2, 0.17f, 1.0f, 0.42f, 0.52f, a = 0.72f, rotX = -65f, rotY = (-animTime * 220f) % 360f, emissive = 0.85f)
    }

    fun drawKakashi(
        x: Float,
        y: Float,
        z: Float,
        torsoY: Float,
        headX: Float,
        headY: Float,
        headZ: Float,
        bodyPitch: Float,
        bodyRoll: Float,
        yawDeg: Float,
        armSwing: Float,
        animTime: Float,
        lx: (Float, Float) -> Float,
        lz: (Float, Float) -> Float,
        hx: (Float, Float) -> Float,
        hz: (Float, Float) -> Float
    ) {
        // Olive-green Konoha Jonin padded flak vest with canvas texture + chest pouches + collar
        gl.drawCylinder(
            lx(0f, 0f), torsoY + 0.02f, lz(0f, 0f),
            0.278f, 0.50f, 0.195f,
            0.18f, 0.50f, 0.27f,
            rotX = bodyPitch, rotY = yawDeg, rotZ = bodyRoll, specular = 0.28f,
            textureId = gl.texFabric, texScaleU = 2f, texScaleV = 2f
        )
        gl.drawCylinder(headX, headY - 0.14f, headZ, 0.155f, 0.12f, 0.155f, 0.18f, 0.50f, 0.27f, rotY = yawDeg, textureId = gl.texFabric)
        gl.drawBox(lx(-0.12f, 0.19f), torsoY - 0.04f, lz(-0.12f, 0.19f), 0.11f, 0.13f, 0.05f, 0.15f, 0.42f, 0.22f, rotX = bodyPitch, rotY = yawDeg, textureId = gl.texFabric)
        gl.drawBox(lx(0.12f, 0.19f), torsoY - 0.04f, lz(0.12f, 0.19f), 0.11f, 0.13f, 0.05f, 0.15f, 0.42f, 0.22f, rotX = bodyPitch, rotY = yawDeg, textureId = gl.texFabric)
        gl.drawBox(lx(0f, 0.20f), torsoY + 0.04f, lz(0f, 0.20f), 0.025f, 0.40f, 0.02f, 0.10f, 0.14f, 0.16f, rotX = bodyPitch, rotY = yawDeg)
        gl.drawCylinder(lx(0f, -0.20f), torsoY + 0.08f, lz(0f, -0.20f), 0.095f, 0.03f, 0.095f, 0.92f, 0.18f, 0.22f, rotX = 90f + bodyPitch, rotY = yawDeg)

        // Lower dark navy face mask covering nose, mouth, and chin
        gl.drawSphereApprox(headX, headY - 0.045f, headZ + 0.015f, 0.208f, 0.10f, 0.12f, 0.19f, rotY = yawDeg, scaleX = 0.94f, scaleY = 0.78f, scaleZ = 0.98f, specular = 0.20f, textureId = gl.texFabric)

        // Slanted metallic forehead protector headband covering left eye
        gl.drawCylinder(headX, headY + 0.055f, headZ, 0.224f, 0.075f, 0.214f, 0.10f, 0.14f, 0.24f, rotY = yawDeg, rotZ = 14f, textureId = gl.texFabric)
        gl.drawBox(hx(-0.02f, 0.208f), headY + 0.055f, hz(-0.02f, 0.208f), 0.21f, 0.058f, 0.025f, 0.82f, 0.87f, 0.94f, rotY = yawDeg, rotZ = 14f, specular = 0.94f)

        // Visible right eye (white sclera, dark iris, white catchlight) + eye scar accent
        gl.drawSphereApprox(hx(-0.082f, 0.182f), headY + 0.012f, hz(-0.082f, 0.182f), 0.034f, 0.98f, 0.98f, 1.0f, rotY = yawDeg, scaleX = 1.15f, scaleY = 0.72f, scaleZ = 0.4f)
        gl.drawSphereApprox(hx(-0.082f, 0.192f), headY + 0.012f, hz(-0.082f, 0.192f), 0.022f, 0.12f, 0.14f, 0.20f, rotY = yawDeg, scaleZ = 0.45f, specular = 0.9f)
        gl.drawSphereApprox(hx(-0.074f, 0.198f), headY + 0.018f, hz(-0.074f, 0.198f), 0.008f, 1f, 1f, 1f, rotY = yawDeg, emissive = 0.9f)

        // Swept asymmetrical silver hair spikes with hair-strand texture
        gl.drawSphereApprox(headX, headY + 0.12f, headZ - 0.01f, 0.22f, 0.87f, 0.91f, 0.96f, rotY = yawDeg, scaleY = 0.80f, specular = 0.44f, textureId = gl.texHair, texScaleU = 2f, texScaleV = 2f)
        val spikeSpecs = arrayOf(
            floatArrayOf(-0.10f, 0.34f, -0.04f, -14f, 24f),
            floatArrayOf(-0.02f, 0.36f, -0.06f, -20f, 12f),
            floatArrayOf(0.08f, 0.32f, -0.04f, -16f, -10f),
            floatArrayOf(-0.16f, 0.24f, -0.05f, -12f, 36f),
            floatArrayOf(0.15f, 0.25f, -0.05f, -12f, -32f),
            floatArrayOf(-0.04f, 0.26f, -0.14f, -45f, 16f),
            floatArrayOf(0.06f, 0.26f, -0.14f, -45f, -16f)
        )
        for (s in spikeSpecs) {
            gl.drawCone(
                hx(s[0], s[2]), headY + s[1], hz(s[0], s[2]),
                0.085f, 0.28f,
                0.89f, 0.93f, 0.98f,
                rotX = s[3], rotY = yawDeg, rotZ = s[4],
                specular = 0.40f, textureId = gl.texHair
            )
        }

        // Crackling Chidori lightning blade on right hand
        val boltSwing = sin(Math.toRadians(armSwing.toDouble())).toFloat() * 0.24f
        val bx = lx(0.36f, boltSwing)
        val by = torsoY - 0.22f
        val bz = lz(0.36f, boltSwing)
        val pulse = 0.11f + abs(sin(animTime * 32f)) * 0.05f
        gl.drawSphereApprox(bx, by, bz, pulse, 0.72f, 0.96f, 1.0f, emissive = 1.0f)
        gl.drawTorus(bx, by, bz, pulse * 1.65f, 0.20f, 0.85f, 1.0f, a = 0.75f, rotX = (animTime * 540f) % 360f, rotY = (animTime * 420f) % 360f, emissive = 0.98f)
        gl.drawTorus(bx, by, bz, pulse * 1.45f, 0.45f, 0.95f, 1.0f, a = 0.65f, rotX = (-animTime * 480f) % 360f, rotZ = (animTime * 610f) % 360f, emissive = 0.98f)
    }

    fun drawItachi(
        x: Float,
        y: Float,
        z: Float,
        torsoY: Float,
        headX: Float,
        headY: Float,
        headZ: Float,
        baseY: Float,
        footOffsetY: Float,
        bodyPitch: Float,
        bodyRoll: Float,
        yawDeg: Float,
        capeWave: Float,
        animTime: Float,
        lx: (Float, Float) -> Float,
        lz: (Float, Float) -> Float,
        hx: (Float, Float) -> Float,
        hz: (Float, Float) -> Float,
        drawEyes: (Float, Float, Float, Float, Float, Float, Float, Float) -> Unit
    ) {
        // High-collar Akatsuki obsidian cloak + crimson inner collar lining
        gl.drawCylinder(headX, headY - 0.12f, headZ, 0.235f, 0.22f, 0.225f, 0.09f, 0.10f, 0.14f, rotY = yawDeg, specular = 0.26f, textureId = gl.texFabric)
        gl.drawCylinder(headX, headY - 0.11f, headZ, 0.215f, 0.20f, 0.205f, 0.84f, 0.12f, 0.18f, rotY = yawDeg, textureId = gl.texFabric)

        // Textured obsidian Akatsuki cloak with painted crimson clouds edged in white (full color multiply 1f)
        gl.drawCylinder(
            lx(0f, 0f), torsoY + 0.02f, lz(0f, 0f),
            0.29f, 0.58f, 0.21f,
            1f, 1f, 1f,
            rotX = bodyPitch, rotY = yawDeg, rotZ = bodyRoll, specular = 0.26f,
            textureId = gl.texAkatsukiCloak, texScaleU = 2f, texScaleV = 1.4f
        )
        val skirtY = maxOf(0.38f, baseY + 0.64f + footOffsetY)
        gl.drawBox(
            lx(0f, -0.18f), skirtY, lz(0f, -0.18f),
            0.58f, 0.66f, 0.06f,
            1f, 1f, 1f,
            rotX = 18f + capeWave * 0.75f, rotY = yawDeg,
            textureId = gl.texAkatsukiCloak, texScaleU = 1.4f, texScaleV = 1.4f
        )
        gl.drawBox(
            lx(-0.24f, 0f), skirtY + 0.02f, lz(-0.24f, 0f),
            0.07f, 0.62f, 0.36f,
            1f, 1f, 1f,
            rotY = yawDeg, rotZ = 14f,
            textureId = gl.texAkatsukiCloak, texScaleU = 1f, texScaleV = 1.4f
        )
        gl.drawBox(
            lx(0.24f, 0f), skirtY + 0.02f, lz(0.24f, 0f),
            0.07f, 0.62f, 0.36f,
            1f, 1f, 1f,
            rotY = yawDeg, rotZ = -14f,
            textureId = gl.texAkatsukiCloak, texScaleU = 1f, texScaleV = 1.4f
        )

        // Additional crisp 3D crimson cloud medallions for extra dimensionality at grazing angles
        fun drawRedCloud(dx: Float, cy: Float, dz: Float) {
            gl.drawSphereApprox(lx(dx, dz), cy, lz(dx, dz), 0.046f, 0.94f, 0.12f, 0.18f, rotY = yawDeg, emissive = 0.32f, scaleX = 1.42f, scaleY = 0.70f, scaleZ = 0.38f)
            gl.drawSphereApprox(lx(dx + 0.020f, dz), cy + 0.016f, lz(dx + 0.020f, dz), 0.030f, 0.94f, 0.12f, 0.18f, rotY = yawDeg, emissive = 0.32f, scaleZ = 0.38f)
        }
        drawRedCloud(-0.13f, torsoY + 0.05f, 0.215f)
        drawRedCloud(0.13f, torsoY - 0.12f, 0.215f)
        drawRedCloud(0.08f, torsoY - 0.08f, -0.22f)

        // Slashed metallic shinobi headband + long dark hair with hair-strand texture + cheek-framing bangs + ponytail
        gl.drawSphereApprox(headX, headY + 0.09f, headZ - 0.01f, 0.215f, 0.07f, 0.07f, 0.11f, rotY = yawDeg, scaleY = 0.86f, specular = 0.42f, textureId = gl.texHair, texScaleU = 2f, texScaleV = 2f)
        gl.drawCylinder(headX, headY + 0.07f, headZ, 0.222f, 0.068f, 0.212f, 0.10f, 0.13f, 0.20f, rotY = yawDeg, textureId = gl.texFabric)
        gl.drawBox(hx(0f, 0.206f), headY + 0.07f, hz(0f, 0.206f), 0.20f, 0.052f, 0.022f, 0.80f, 0.84f, 0.92f, rotY = yawDeg, specular = 0.92f)
        gl.drawCone(hx(-0.13f, 0.13f), headY - 0.02f, hz(-0.13f, 0.13f), 0.048f, 0.22f, 0.07f, 0.07f, 0.11f, rotX = 168f, rotY = yawDeg, rotZ = 10f, textureId = gl.texHair)
        gl.drawCone(hx(0.13f, 0.13f), headY - 0.02f, hz(0.13f, 0.13f), 0.048f, 0.22f, 0.07f, 0.07f, 0.11f, rotX = 168f, rotY = yawDeg, rotZ = -10f, textureId = gl.texHair)
        gl.drawTaperedLimb(hx(0f, -0.22f), headY - 0.05f, hz(0f, -0.22f), 0.052f, 0.30f, 0.052f, 0.07f, 0.07f, 0.11f, rotX = -26f - capeWave * 0.3f, rotY = yawDeg, textureId = gl.texHair)

        // Detailed scarlet Sharingan eyes + characteristic subtle tear-trough creases
        drawEyes(headX, headY, headZ, yawDeg, 0.98f, 0.10f, 0.15f, 0.72f)
        gl.drawBox(hx(-0.082f, 0.188f), headY - 0.015f, hz(-0.082f, 0.188f), 0.036f, 0.010f, 0.012f, 0.42f, 0.28f, 0.26f, rotY = yawDeg, rotZ = -18f)
        gl.drawBox(hx(0.082f, 0.188f), headY - 0.015f, hz(0.082f, 0.188f), 0.036f, 0.010f, 0.012f, 0.42f, 0.28f, 0.26f, rotY = yawDeg, rotZ = 18f)

        // Orbiting Tsukuyomi crimson visual-effect shards
        for (e in 0..2) {
            val ea = animTime * 4.2f + e * 2.09f
            gl.drawCone(
                x + cos(ea) * 0.74f,
                torsoY + 0.18f + sin(animTime * 6f + e) * 0.18f,
                z + sin(ea) * 0.74f,
                0.045f, 0.14f,
                0.98f, 0.14f, 0.22f,
                rotX = 45f, rotY = ea * 57f,
                emissive = 0.90f
            )
        }
    }
}
