package com.example.game.engine

import android.opengl.GLES20
import com.example.game.model.RunnerCharacter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders 10D+ Ultra-detailed articulated 3D human & anime-inspired characters (jointed limbs,
 * sculpted armor, hair, visors, glowing aura halos, orbiting Limitless spheres, lightning palms),
 * plus Police Officer, K9 Shepherd Dog, and live 2-Player Online Rival runner!
 */
class CharacterRenderer(private val gl: GlPrimitives) {

    fun drawRunner(
        character: RunnerCharacter,
        x: Float,
        y: Float,
        z: Float,
        animTime: Float,
        state: RunnerAnimState,
        yawDeg: Float = 0f,
        bankDeg: Float = 0f,
        hasHoverboard: Boolean = false,
        hasJetpack: Boolean = false,
        hasSneakers: Boolean = false,
        hasShield: Boolean = false,
        isOnlineRival: Boolean = false
    ) {
        val shadowY = if (y >= 2.8f) 2.93f else 0.13f
        val shadowScale = (1f - ((y - shadowY) * 0.12f)).coerceIn(0.42f, 1.0f)
        GLES20.glDepthMask(false)
        gl.drawShadowDisc(x, shadowY, z, 0.58f * shadowScale, 0.58f * shadowScale, 0.46f * shadowScale)
        if (isOnlineRival) {
            // Glowing magenta/cyan rival ring under online 2P friend!
            gl.drawCylinder(x, shadowY + 0.04f, z, 0.72f, 0.05f, 0.72f, 0.15f, 0.95f, 1.0f, a = 0.65f, emissive = 0.85f)
        }
        GLES20.glDepthMask(true)

        val cycle = animTime * 14.5f
        var bodyBob = 0f
        var bodyPitch = 0f
        var bodyRoll = bankDeg
        var legSwing = 0f
        var armSwing = 0f
        var kneeFlex = 0f
        var capeWave = sin(animTime * 11f) * 14f

        when (state) {
            RunnerAnimState.IDLE_SHOWCASE -> {
                bodyBob = abs(sin(animTime * 3.8f)) * 0.05f
                legSwing = sin(animTime * 3.8f) * 8f
                armSwing = sin(animTime * 3.8f) * 12f
                capeWave = sin(animTime * 3.5f) * 7f
            }
            RunnerAnimState.RUNNING -> {
                bodyBob = abs(sin(cycle)) * 0.11f
                bodyPitch = 13f
                legSwing = sin(cycle) * 52f
                armSwing = sin(cycle) * 50f
                kneeFlex = 20f
            }
            RunnerAnimState.JUMPING -> {
                bodyPitch = -7f
                legSwing = 30f
                armSwing = -48f
                kneeFlex = 36f
                capeWave = 26f
            }
            RunnerAnimState.SLIDING -> {
                bodyBob = -0.64f
                bodyPitch = -62f
                legSwing = 42f
                armSwing = -36f
            }
            RunnerAnimState.FALLING_CAUGHT -> {
                bodyBob = -0.22f
                bodyPitch = 36f
                bodyRoll = sin(animTime * 18f) * 16f
                legSwing = sin(animTime * 22f) * 26f
                armSwing = -72f
            }
            RunnerAnimState.JETPACK_FLY -> {
                bodyBob = sin(animTime * 8f) * 0.09f
                bodyPitch = 26f
                legSwing = 16f
                armSwing = -22f
                capeWave = 36f
            }
            RunnerAnimState.HOVERBOARD_RIDE -> {
                bodyBob = sin(animTime * 7f) * 0.06f
                bodyPitch = 7f
                bodyRoll = bankDeg + sin(animTime * 5f) * 7f
                legSwing = 14f
                armSwing = 26f
            }
        }

        val baseY = y + bodyBob
        val facingRad = Math.toRadians(yawDeg.toDouble())
        val cosY = cos(facingRad).toFloat()
        val sinY = sin(facingRad).toFloat()

        fun lx(dx: Float, dz: Float) = x + dx * cosY + dz * sinY
        fun lz(dx: Float, dz: Float) = z - dx * sinY + dz * cosY

        val pR = character.r
        val pG = character.g
        val pB = character.b
        val aR = character.accentR
        val aG = character.accentG
        val aB = character.accentB

        if (hasHoverboard || state == RunnerAnimState.HOVERBOARD_RIDE) {
            val boardY = baseY + 0.14f
            gl.drawBox(x, boardY, z, 0.56f, 0.08f, 1.58f, aR, aG, aB, 1f, 0f, yawDeg, bodyRoll, 0.25f, specular = 0.85f)
            gl.drawCylinder(lx(0f, 0.65f), boardY, lz(0f, 0.65f), 0.24f, 0.09f, 0.14f, 0.1f, 0.95f, 1f, rotY = yawDeg, rotZ = bodyRoll, emissive = 0.72f)
            gl.drawCylinder(lx(0f, -0.65f), boardY, lz(0f, -0.65f), 0.24f, 0.09f, 0.14f, 0.1f, 0.95f, 1f, rotY = yawDeg, rotZ = bodyRoll, emissive = 0.72f)
        }

        val footOffsetY = if (hasHoverboard || state == RunnerAnimState.HOVERBOARD_RIDE) 0.16f else 0f
        val shoeR = if (hasSneakers) 0.15f else aR
        val shoeG = if (hasSneakers) 0.95f else aG
        val shoeB = if (hasSneakers) 0.42f else aB
        val shoeScale = if (hasSneakers) 1.32f else 1.0f

        drawArticulatedLeg(
            side = -1f,
            swingDeg = legSwing,
            kneeExtra = kneeFlex,
            bodyPitch = bodyPitch,
            bodyRoll = bodyRoll,
            yawDeg = yawDeg,
            baseY = baseY + footOffsetY,
            pantsR = pR * 0.65f, pantsG = pG * 0.65f, pantsB = pB * 0.72f,
            shoeR = shoeR, shoeG = shoeG, shoeB = shoeB,
            shoeScale = shoeScale,
            hasSneakers = hasSneakers,
            lx = ::lx, lz = ::lz
        )

        drawArticulatedLeg(
            side = 1f,
            swingDeg = -legSwing - kneeFlex * 0.5f,
            kneeExtra = kneeFlex,
            bodyPitch = bodyPitch,
            bodyRoll = bodyRoll,
            yawDeg = yawDeg,
            baseY = baseY + footOffsetY,
            pantsR = pR * 0.65f, pantsG = pG * 0.65f, pantsB = pB * 0.72f,
            shoeR = shoeR, shoeG = shoeG, shoeB = shoeB,
            shoeScale = shoeScale,
            hasSneakers = hasSneakers,
            lx = ::lx, lz = ::lz
        )

        val pelvisY = baseY + 0.80f + footOffsetY
        gl.drawCylinder(x, pelvisY, z, 0.25f, 0.18f, 0.17f, 0.14f, 0.15f, 0.20f, rotX = bodyPitch * 0.6f, rotY = yawDeg, rotZ = bodyRoll)

        val torsoY = baseY + 1.12f + footOffsetY
        gl.drawCylinder(x, torsoY, z, 0.27f, 0.56f, 0.18f, pR, pG, pB, rotX = bodyPitch, rotY = yawDeg, rotZ = bodyRoll, specular = 0.45f)
        gl.drawSphereApprox(lx(-0.27f, 0f), torsoY + 0.20f, lz(-0.27f, 0f), 0.13f, pR, pG, pB)
        gl.drawSphereApprox(lx(0.27f, 0f), torsoY + 0.20f, lz(0.27f, 0f), 0.13f, pR, pG, pB)

        gl.drawBox(
            lx(0f, 0.17f), torsoY + 0.06f, lz(0f, 0.17f),
            0.22f, 0.20f, 0.05f,
            aR, aG, aB,
            rotX = bodyPitch, rotY = yawDeg, rotZ = bodyRoll,
            emissive = 0.26f
        )

        val skinR: Float
        val skinG: Float
        val skinB: Float
        when (character) {
            RunnerCharacter.SHADOW_WARRIOR, RunnerCharacter.DARK_LEGEND -> {
                skinR = 0.18f; skinG = 0.17f; skinB = 0.24f
            }
            RunnerCharacter.SILVER_NINJA -> {
                skinR = 0.28f; skinG = 0.32f; skinB = 0.40f
            }
            RunnerCharacter.MADARA_UCHIHA, RunnerCharacter.ITACHI_UCHIHA -> {
                skinR = 0.94f; skinG = 0.80f; skinB = 0.72f
            }
            else -> {
                skinR = 0.96f; skinG = 0.77f; skinB = 0.63f
            }
        }

        drawArticulatedArm(-1f, -armSwing, bodyPitch, bodyRoll, yawDeg, torsoY, pR, pG, pB, skinR, skinG, skinB, ::lx, ::lz)
        drawArticulatedArm(1f, armSwing, bodyPitch, bodyRoll, yawDeg, torsoY, pR, pG, pB, skinR, skinG, skinB, ::lx, ::lz)

        if (hasJetpack) {
            gl.drawCylinder(lx(-0.14f, -0.23f), torsoY + 0.02f, lz(-0.14f, -0.23f), 0.10f, 0.50f, 0.10f, 0.84f, 0.24f, 0.14f, rotX = bodyPitch, rotY = yawDeg, specular = 0.75f)
            gl.drawCylinder(lx(0.14f, -0.23f), torsoY + 0.02f, lz(0.14f, -0.23f), 0.10f, 0.50f, 0.10f, 0.84f, 0.24f, 0.14f, rotX = bodyPitch, rotY = yawDeg, specular = 0.75f)
            val flameLen = 0.42f + abs(sin(animTime * 35f)) * 0.28f
            gl.drawCone(lx(-0.14f, -0.28f), torsoY - 0.36f, lz(-0.14f, -0.28f), 0.11f, flameLen, 1f, 0.72f, 0.12f, rotX = 180f + bodyPitch, rotY = yawDeg, emissive = 0.85f)
            gl.drawCone(lx(0.14f, -0.28f), torsoY - 0.36f, lz(0.14f, -0.28f), 0.11f, flameLen, 1f, 0.72f, 0.12f, rotX = 180f + bodyPitch, rotY = yawDeg, emissive = 0.85f)
        }

        val slideHeadBack = if (state == RunnerAnimState.SLIDING) -0.34f else 0f
        val slideHeadDrop = if (state == RunnerAnimState.SLIDING) -0.30f else 0f
        val headY = baseY + 1.62f + footOffsetY + slideHeadDrop
        val headX = lx(0f, slideHeadBack)
        val headZ = lz(0f, slideHeadBack)

        gl.drawCylinder(headX, headY - 0.20f, headZ, 0.09f, 0.14f, 0.09f, skinR, skinG, skinB)
        gl.drawSphereApprox(headX, headY, headZ, 0.22f, skinR, skinG, skinB, rotY = yawDeg, scaleX = 0.94f, scaleY = 1.08f, scaleZ = 0.98f, specular = 0.22f)

        fun hx(dx: Float, dz: Float) = lx(dx, slideHeadBack + dz)
        fun hz(dx: Float, dz: Float) = lz(dx, slideHeadBack + dz)

        when (character) {
            RunnerCharacter.SHADOW_WARRIOR -> {
                gl.drawSphereApprox(headX, headY + 0.04f, headZ, 0.24f, 0.15f, 0.12f, 0.24f, rotY = yawDeg, scaleY = 1.04f, specular = 0.65f)
                gl.drawBox(hx(0f, 0.20f), headY + 0.02f, hz(0f, 0.20f), 0.28f, 0.08f, 0.05f, 0.85f, 0.18f, 1.0f, rotY = yawDeg, emissive = 0.70f)
                gl.drawSphereApprox(lx(-0.32f, 0f), torsoY + 0.24f, lz(-0.32f, 0f), 0.15f, aR, aG, aB, scaleX = 1.2f, scaleY = 0.7f)
                gl.drawSphereApprox(lx(0.32f, 0f), torsoY + 0.24f, lz(0.32f, 0f), 0.15f, aR, aG, aB, scaleX = 1.2f, scaleY = 0.7f)
                gl.drawBox(lx(0f, -0.24f), torsoY - 0.12f, lz(0f, -0.24f), 0.50f, 0.82f, 0.04f, 0.16f, 0.08f, 0.28f, rotX = 22f + capeWave, rotY = yawDeg)
                gl.drawBox(lx(0.08f, -0.22f), torsoY + 0.24f, lz(0.08f, -0.22f), 0.07f, 0.92f, 0.04f, 0.88f, 0.25f, 1f, rotY = yawDeg, rotZ = -28f, emissive = 0.55f)
            }
            RunnerCharacter.FUNNY_HERO -> {
                gl.drawSphereApprox(headX, headY + 0.14f, headZ, 0.23f, 0.96f, 0.24f, 0.24f, scaleY = 0.68f, specular = 0.3f)
                gl.drawBox(hx(0f, 0.21f), headY + 0.12f, hz(0f, 0.21f), 0.30f, 0.04f, 0.18f, 1.0f, 0.85f, 0.14f, rotY = yawDeg)
                gl.drawBox(headX, headY + 0.31f, headZ, 0.48f, 0.03f, 0.07f, 0.15f, 0.90f, 0.98f, rotY = animTime * 720f, emissive = 0.25f)
                gl.drawSphereApprox(hx(-0.08f, 0.20f), headY + 0.02f, hz(-0.08f, 0.20f), 0.055f, 1f, 1f, 1f, emissive = 0.2f)
                gl.drawSphereApprox(hx(0.08f, 0.20f), headY + 0.02f, hz(0.08f, 0.20f), 0.055f, 1f, 1f, 1f, emissive = 0.2f)
                gl.drawBox(lx(0f, -0.24f), torsoY - 0.08f, lz(0f, -0.24f), 0.48f, 0.72f, 0.04f, 0.18f, 0.85f, 0.78f, rotX = 24f + capeWave, rotY = yawDeg)
            }
            RunnerCharacter.SUPER_KID -> {
                gl.drawSphereApprox(headX, headY + 0.14f, headZ - 0.02f, 0.23f, 0.98f, 0.78f, 0.12f, scaleY = 0.75f)
                gl.drawCone(hx(-0.09f, 0.04f), headY + 0.30f, hz(-0.09f, 0.04f), 0.10f, 0.20f, 0.98f, 0.78f, 0.12f, rotY = yawDeg)
                gl.drawCone(hx(0.09f, 0.04f), headY + 0.30f, hz(0.09f, 0.04f), 0.10f, 0.20f, 0.98f, 0.78f, 0.12f, rotY = yawDeg)
                gl.drawBox(hx(0f, 0.20f), headY + 0.03f, hz(0f, 0.20f), 0.30f, 0.08f, 0.05f, 0.96f, 0.18f, 0.22f, rotY = yawDeg)
                gl.drawBox(lx(0f, -0.24f), torsoY - 0.10f, lz(0f, -0.24f), 0.52f, 0.86f, 0.04f, 0.95f, 0.18f, 0.22f, rotX = 25f + capeWave, rotY = yawDeg)
            }
            RunnerCharacter.INFINITY_MASTER -> {
                gl.drawSphereApprox(headX, headY + 0.12f, headZ, 0.24f, 0.96f, 0.98f, 1.0f, scaleY = 0.82f)
                gl.drawCone(hx(0f, 0.15f), headY - 0.24f, hz(0f, 0.15f), 0.12f, 0.26f, 0.96f, 0.98f, 1.0f, rotX = 180f, rotY = yawDeg)
                gl.drawSphereApprox(hx(-0.08f, 0.20f), headY + 0.02f, hz(-0.08f, 0.20f), 0.038f, 0.25f, 0.95f, 1f, emissive = 0.75f)
                gl.drawSphereApprox(hx(0.08f, 0.20f), headY + 0.02f, hz(0.08f, 0.20f), 0.038f, 0.25f, 0.95f, 1f, emissive = 0.75f)
                gl.drawSphereApprox(hx(0f, -0.32f), headY + 0.14f, hz(0f, -0.32f), 0.22f, 0.20f, 0.92f, 1.0f, 0.85f, animTime * 160f, emissive = 0.75f)
                gl.drawCylinder(x, baseY + 0.64f + footOffsetY, z, 0.27f, 0.34f, 0.21f, 0.10f, 0.52f, 0.85f, rotX = bodyPitch * 0.5f, rotY = yawDeg)
            }
            RunnerCharacter.SILVER_NINJA -> {
                gl.drawSphereApprox(headX, headY + 0.06f, headZ, 0.24f, 0.76f, 0.82f, 0.90f, specular = 0.65f)
                gl.drawCylinder(headX, headY + 0.08f, headZ, 0.245f, 0.08f, 0.245f, 0.92f, 0.14f, 0.28f, rotY = yawDeg)
                gl.drawBox(hx(0f, 0.20f), headY + 0.01f, hz(0f, 0.20f), 0.26f, 0.06f, 0.04f, 0.94f, 0.98f, 1.0f, rotY = yawDeg, emissive = 0.45f)
                gl.drawBox(hx(0f, -0.32f), headY - 0.12f, hz(0f, -0.32f), 0.18f, 0.08f, 0.62f, 0.94f, 0.14f, 0.28f, rotX = capeWave * 0.6f, rotY = yawDeg)
                gl.drawBox(lx(-0.11f, -0.22f), torsoY + 0.26f, lz(-0.11f, -0.22f), 0.06f, 0.80f, 0.04f, 0.85f, 0.90f, 0.96f, rotY = yawDeg, rotZ = 32f, specular = 0.85f)
                gl.drawBox(lx(0.11f, -0.22f), torsoY + 0.26f, lz(0.11f, -0.22f), 0.06f, 0.80f, 0.04f, 0.85f, 0.90f, 0.96f, rotY = yawDeg, rotZ = -32f, specular = 0.85f)
            }
            RunnerCharacter.DARK_LEGEND -> {
                gl.drawSphereApprox(headX, headY + 0.05f, headZ, 0.24f, 0.12f, 0.14f, 0.20f, specular = 0.70f)
                gl.drawCone(hx(-0.19f, 0f), headY + 0.30f, hz(-0.19f, 0f), 0.08f, 0.26f, 1.0f, 0.72f, 0.08f, rotY = yawDeg, rotZ = 22f, emissive = 0.35f)
                gl.drawCone(hx(0.19f, 0f), headY + 0.30f, hz(0.19f, 0f), 0.08f, 0.26f, 1.0f, 0.72f, 0.08f, rotY = yawDeg, rotZ = -22f, emissive = 0.35f)
                gl.drawSphereApprox(hx(-0.08f, 0.20f), headY + 0.02f, hz(-0.08f, 0.20f), 0.042f, 1.0f, 0.76f, 0.10f, emissive = 0.80f)
                gl.drawSphereApprox(hx(0.08f, 0.20f), headY + 0.02f, hz(0.08f, 0.20f), 0.042f, 1.0f, 0.76f, 0.10f, emissive = 0.80f)
                gl.drawBox(lx(0f, -0.24f), torsoY - 0.12f, lz(0f, -0.24f), 0.52f, 0.86f, 0.04f, 0.10f, 0.10f, 0.14f, rotX = 24f + capeWave, rotY = yawDeg)
            }
            RunnerCharacter.MADARA_UCHIHA -> {
                // Layered crimson war-chest armor plates + shoulder pauldrons + dark waist skirt
                gl.drawBox(lx(0f, 0f), torsoY + 0.05f, lz(0f, 0f), 0.58f, 0.44f, 0.40f, 0.68f, 0.08f, 0.12f, rotX = bodyPitch, rotY = yawDeg, specular = 0.75f)
                gl.drawBox(lx(-0.33f, 0f), torsoY + 0.18f, lz(-0.33f, 0f), 0.22f, 0.14f, 0.30f, 0.76f, 0.10f, 0.14f, rotY = yawDeg, rotZ = 18f, specular = 0.75f)
                gl.drawBox(lx(0.33f, 0f), torsoY + 0.18f, lz(0.33f, 0f), 0.22f, 0.14f, 0.30f, 0.76f, 0.10f, 0.14f, rotY = yawDeg, rotZ = -18f, specular = 0.75f)
                gl.drawCylinder(x, baseY + 0.64f + footOffsetY, z, 0.29f, 0.32f, 0.22f, 0.10f, 0.10f, 0.15f, rotX = bodyPitch * 0.5f, rotY = yawDeg)
                // Long spiky obsidian hair mane
                gl.drawSphereApprox(hx(0f, -0.05f), headY + 0.12f, hz(0f, -0.05f), 0.27f, 0.08f, 0.08f, 0.12f, scaleY = 0.95f, scaleZ = 1.15f)
                gl.drawCone(hx(-0.18f, -0.14f), headY + 0.18f, hz(-0.18f, -0.14f), 0.13f, 0.44f, 0.08f, 0.08f, 0.12f, rotX = -45f, rotY = yawDeg, rotZ = 28f)
                gl.drawCone(hx(0.18f, -0.14f), headY + 0.18f, hz(0.18f, -0.14f), 0.13f, 0.44f, 0.08f, 0.08f, 0.12f, rotX = -45f, rotY = yawDeg, rotZ = -28f)
                gl.drawCone(hx(0f, -0.22f), torsoY + 0.26f, hz(0f, -0.22f), 0.22f, 0.55f, 0.08f, 0.08f, 0.12f, rotX = 165f, rotY = yawDeg)
                // Glowing crimson Sharingan-style eyes
                gl.drawSphereApprox(hx(-0.08f, 0.20f), headY + 0.02f, hz(-0.08f, 0.20f), 0.042f, 1.0f, 0.12f, 0.16f, emissive = 0.90f)
                gl.drawSphereApprox(hx(0.08f, 0.20f), headY + 0.02f, hz(0.08f, 0.20f), 0.042f, 1.0f, 0.12f, 0.16f, emissive = 0.90f)
                // Violet Susanoo-style rotating chakra ring behind torso
                GLES20.glDepthMask(false)
                gl.drawBox(lx(0f, -0.34f), torsoY + 0.12f, lz(0f, -0.34f), 1.05f, 1.05f, 0.06f, 0.65f, 0.20f, 1.0f, a = 0.48f, rotY = yawDeg, rotZ = animTime * 150f, emissive = 0.85f)
                GLES20.glDepthMask(true)
            }
            RunnerCharacter.GOJO -> {
                // High-collar sleek sorcerer uniform + luminous silver-white spiky hair
                gl.drawCylinder(headX, headY - 0.13f, headZ, 0.16f, 0.14f, 0.16f, 0.10f, 0.12f, 0.18f, rotY = yawDeg)
                gl.drawSphereApprox(headX, headY + 0.13f, headZ, 0.24f, 0.94f, 0.97f, 1.0f, scaleY = 0.82f, specular = 0.45f)
                for (spike in -2..2) {
                    gl.drawCone(
                        hx(spike * 0.07f, -0.02f), headY + 0.30f, hz(spike * 0.07f, -0.02f),
                        0.085f, 0.22f, 0.95f, 0.98f, 1.0f,
                        rotY = yawDeg, rotZ = -spike * 12f
                    )
                }
                // Sleek obsidian blindfold band across eyes with faint cyan Six-Eyes shimmer
                gl.drawCylinder(headX, headY + 0.03f, headZ, 0.238f, 0.10f, 0.238f, 0.06f, 0.07f, 0.10f, rotY = yawDeg)
                gl.drawBox(hx(0f, 0.21f), headY + 0.03f, hz(0f, 0.21f), 0.26f, 0.03f, 0.03f, 0.25f, 0.92f, 1.0f, rotY = yawDeg, emissive = 0.70f)
                // Orbiting Limitless Infinity energy spheres (blue & crimson hollow orbs)
                val orbAngle = animTime * 3.6f
                val ox1 = x + cos(orbAngle) * 0.82f
                val oz1 = z + sin(orbAngle) * 0.82f
                val ox2 = x + cos(orbAngle + 3.14f) * 0.82f
                val oz2 = z + sin(orbAngle + 3.14f) * 0.82f
                gl.drawSphereApprox(ox1, torsoY + 0.26f + sin(animTime * 5f) * 0.10f, oz1, 0.12f, 0.18f, 0.86f, 1.0f, emissive = 0.92f)
                gl.drawSphereApprox(ox2, torsoY + 0.26f - sin(animTime * 5f) * 0.10f, oz2, 0.12f, 0.96f, 0.20f, 0.42f, emissive = 0.92f)
            }
            RunnerCharacter.KAKASHI -> {
                // Tactical green shinobi vest over dark suit + swept silver hair
                gl.drawBox(lx(0f, 0f), torsoY + 0.03f, lz(0f, 0f), 0.55f, 0.48f, 0.39f, 0.14f, 0.46f, 0.24f, rotX = bodyPitch, rotY = yawDeg, specular = 0.35f)
                // Lower dark ninja mask covering chin & nose
                gl.drawCylinder(headX, headY - 0.06f, headZ, 0.228f, 0.18f, 0.228f, 0.12f, 0.14f, 0.20f, rotY = yawDeg)
                // Tilted metallic forehead protector headband
                gl.drawCylinder(headX, headY + 0.06f, headZ, 0.236f, 0.08f, 0.236f, 0.12f, 0.16f, 0.28f, rotY = yawDeg, rotZ = 10f)
                gl.drawBox(hx(-0.02f, 0.21f), headY + 0.06f, hz(-0.02f, 0.21f), 0.22f, 0.06f, 0.03f, 0.78f, 0.84f, 0.92f, rotY = yawDeg, rotZ = 10f, specular = 0.9f)
                // Swept silver gravity-defying hair spikes
                gl.drawSphereApprox(headX, headY + 0.14f, headZ, 0.23f, 0.86f, 0.90f, 0.95f, scaleY = 0.78f)
                gl.drawCone(hx(-0.08f, -0.06f), headY + 0.34f, hz(-0.08f, -0.06f), 0.14f, 0.32f, 0.88f, 0.92f, 0.98f, rotX = -18f, rotY = yawDeg, rotZ = 22f)
                gl.drawCone(hx(0.10f, -0.04f), headY + 0.30f, hz(0.10f, -0.04f), 0.12f, 0.26f, 0.88f, 0.92f, 0.98f, rotX = -14f, rotY = yawDeg, rotZ = -18f)
                // Crackling Chidori-style blue lightning sphere on right hand
                val handBoltScale = 0.14f + abs(sin(animTime * 28f)) * 0.06f
                val boltSwing = sin(Math.toRadians(armSwing.toDouble())).toFloat() * 0.26f
                gl.drawSphereApprox(lx(0.35f, boltSwing), torsoY - 0.22f, lz(0.35f, boltSwing), handBoltScale, 0.25f, 0.88f, 1.0f, emissive = 0.98f)
            }
            RunnerCharacter.ITACHI_UCHIHA -> {
                // High-collar dark cloak with bold crimson cloud accents
                gl.drawCylinder(headX, headY - 0.11f, headZ, 0.25f, 0.22f, 0.25f, 0.08f, 0.09f, 0.12f, rotY = yawDeg)
                gl.drawBox(lx(0f, -0.22f), torsoY - 0.14f, lz(0f, -0.22f), 0.56f, 0.92f, 0.06f, 0.08f, 0.09f, 0.12f, rotX = 20f + capeWave, rotY = yawDeg)
                // Crimson emblems on chest & cloak
                gl.drawSphereApprox(lx(-0.14f, 0.19f), torsoY + 0.04f, lz(-0.14f, 0.19f), 0.07f, 0.96f, 0.16f, 0.20f, emissive = 0.65f, scaleX = 1.4f, scaleY = 0.7f)
                gl.drawSphereApprox(lx(0.14f, -0.24f), torsoY - 0.12f, lz(0.14f, -0.24f), 0.08f, 0.96f, 0.16f, 0.20f, emissive = 0.65f, scaleX = 1.4f, scaleY = 0.7f)
                // Dark hair + ponytail + forehead band + glowing scarlet eyes
                gl.drawSphereApprox(headX, headY + 0.10f, headZ, 0.24f, 0.07f, 0.07f, 0.10f, scaleY = 0.85f)
                gl.drawCylinder(hx(0f, -0.22f), headY - 0.04f, hz(0f, -0.22f), 0.06f, 0.28f, 0.06f, 0.07f, 0.07f, 0.10f, rotX = -24f, rotY = yawDeg)
                gl.drawCylinder(headX, headY + 0.07f, headZ, 0.242f, 0.07f, 0.242f, 0.14f, 0.18f, 0.26f, rotY = yawDeg)
                gl.drawSphereApprox(hx(-0.08f, 0.20f), headY + 0.02f, hz(-0.08f, 0.20f), 0.042f, 1.0f, 0.10f, 0.15f, emissive = 0.95f)
                gl.drawSphereApprox(hx(0.08f, 0.20f), headY + 0.02f, hz(0.08f, 0.20f), 0.042f, 1.0f, 0.10f, 0.15f, emissive = 0.95f)
                // Orbiting crimson illusion embers
                for (e in 0..2) {
                    val ea = animTime * 4.2f + e * 2.09f
                    gl.drawSphereApprox(
                        x + cos(ea) * 0.72f,
                        torsoY + 0.18f + sin(animTime * 6f + e) * 0.18f,
                        z + sin(ea) * 0.72f,
                        0.065f, 0.98f, 0.18f, 0.22f, emissive = 0.90f
                    )
                }
            }
        }

        if (hasShield) {
            GLES20.glDepthMask(false)
            gl.drawSphereApprox(
                x, baseY + 1.0f + footOffsetY, z,
                1.08f,
                0.08f, 0.90f, 1.0f,
                a = 0.26f,
                rotY = animTime * 90f,
                emissive = 0.55f
            )
            GLES20.glDepthMask(true)
        }
    }

    private fun drawArticulatedLeg(
        side: Float,
        swingDeg: Float,
        kneeExtra: Float,
        bodyPitch: Float,
        bodyRoll: Float,
        yawDeg: Float,
        baseY: Float,
        pantsR: Float, pantsG: Float, pantsB: Float,
        shoeR: Float, shoeG: Float, shoeB: Float,
        shoeScale: Float,
        hasSneakers: Boolean,
        lx: (Float, Float) -> Float,
        lz: (Float, Float) -> Float
    ) {
        val hipX = side * 0.16f
        val swingRad = Math.toRadians(swingDeg.toDouble())
        val kneeZ = sin(swingRad).toFloat() * 0.18f
        val footZ = sin(swingRad).toFloat() * 0.32f

        gl.drawCylinder(
            lx(hipX, kneeZ * 0.5f), baseY + 0.56f, lz(hipX, kneeZ * 0.5f),
            0.105f, 0.34f, 0.105f,
            pantsR, pantsG, pantsB,
            rotX = swingDeg + bodyPitch * 0.35f, rotY = yawDeg, rotZ = bodyRoll
        )
        gl.drawSphereApprox(lx(hipX, kneeZ), baseY + 0.38f, lz(hipX, kneeZ), 0.095f, pantsR, pantsG, pantsB)
        gl.drawCylinder(
            lx(hipX, (kneeZ + footZ) * 0.5f), baseY + 0.24f, lz(hipX, (kneeZ + footZ) * 0.5f),
            0.09f, 0.30f, 0.09f,
            pantsR * 0.92f, pantsG * 0.92f, pantsB * 0.92f,
            rotX = swingDeg - kneeExtra, rotY = yawDeg, rotZ = bodyRoll
        )
        gl.drawBox(
            lx(hipX, footZ), baseY + 0.12f, lz(hipX, footZ),
            0.20f * shoeScale, 0.14f * shoeScale, 0.34f * shoeScale,
            shoeR, shoeG, shoeB,
            rotX = swingDeg * 0.45f, rotY = yawDeg,
            emissive = if (hasSneakers) 0.32f else 0f,
            specular = 0.55f
        )
        gl.drawBox(
            lx(hipX, footZ), baseY + 0.05f, lz(hipX, footZ),
            0.21f * shoeScale, 0.06f * shoeScale, 0.36f * shoeScale,
            0.96f, 0.97f, 1.0f,
            rotX = swingDeg * 0.45f, rotY = yawDeg
        )
    }

    private fun drawArticulatedArm(
        side: Float,
        swingDeg: Float,
        bodyPitch: Float,
        bodyRoll: Float,
        yawDeg: Float,
        torsoY: Float,
        sleeveR: Float, sleeveG: Float, sleeveB: Float,
        skinR: Float, skinG: Float, skinB: Float,
        lx: (Float, Float) -> Float,
        lz: (Float, Float) -> Float
    ) {
        val shoulderX = side * 0.33f
        val swingRad = Math.toRadians(swingDeg.toDouble())
        val handZ = sin(swingRad).toFloat() * 0.24f
        gl.drawCylinder(
            lx(shoulderX, handZ * 0.35f), torsoY + 0.08f, lz(shoulderX, handZ * 0.35f),
            0.085f, 0.28f, 0.085f,
            sleeveR, sleeveG, sleeveB,
            rotX = swingDeg + bodyPitch * 0.4f, rotY = yawDeg, rotZ = bodyRoll - side * 8f
        )
        gl.drawCylinder(
            lx(shoulderX, handZ * 0.85f), torsoY - 0.12f, lz(shoulderX, handZ * 0.85f),
            0.075f, 0.24f, 0.075f,
            skinR, skinG, skinB,
            rotX = swingDeg - 28f, rotY = yawDeg, rotZ = bodyRoll - side * 6f
        )
        gl.drawSphereApprox(lx(shoulderX, handZ), torsoY - 0.24f, lz(shoulderX, handZ), 0.075f, skinR, skinG, skinB)
    }

    fun drawPoliceOfficer(
        x: Float,
        y: Float,
        z: Float,
        animTime: Float,
        catching: Boolean
    ) {
        GLES20.glDepthMask(false)
        gl.drawShadowDisc(x, 0.13f, z, 0.56f, 0.56f, 0.40f)
        GLES20.glDepthMask(true)

        val cycle = animTime * 15f
        val bob = abs(sin(cycle)) * 0.10f
        val legSwing = sin(cycle) * 52f
        val armSwing = sin(cycle) * 48f
        val baseY = y + bob

        gl.drawCylinder(x - 0.17f, baseY + 0.44f, z, 0.11f, 0.56f, 0.11f, 0.10f, 0.16f, 0.34f, rotX = legSwing)
        gl.drawCylinder(x + 0.17f, baseY + 0.44f, z, 0.11f, 0.56f, 0.11f, 0.10f, 0.16f, 0.34f, rotX = -legSwing)
        gl.drawBox(x - 0.17f, baseY + 0.10f, z, 0.22f, 0.16f, 0.34f, 0.08f, 0.08f, 0.10f, rotX = legSwing * 0.4f, specular = 0.55f)
        gl.drawBox(x + 0.17f, baseY + 0.10f, z, 0.22f, 0.16f, 0.34f, 0.08f, 0.08f, 0.10f, rotX = -legSwing * 0.4f, specular = 0.55f)

        val torsoY = baseY + 1.06f
        gl.drawCylinder(x, torsoY, z, 0.31f, 0.64f, 0.22f, 0.14f, 0.28f, 0.68f, rotX = 16f)
        gl.drawBox(x + 0.14f, torsoY + 0.14f, z - 0.22f, 0.11f, 0.11f, 0.04f, 1.0f, 0.82f, 0.15f, emissive = 0.35f, specular = 0.8f)
        gl.drawCylinder(x, torsoY - 0.26f, z, 0.32f, 0.10f, 0.23f, 0.10f, 0.10f, 0.12f)

        val reachX = if (catching) -85f else -armSwing
        gl.drawCylinder(x - 0.38f, torsoY + 0.04f, z, 0.09f, 0.52f, 0.09f, 0.14f, 0.28f, 0.68f, rotX = reachX)
        gl.drawCylinder(x + 0.38f, torsoY + 0.04f, z, 0.09f, 0.52f, 0.09f, 0.14f, 0.28f, 0.68f, rotX = if (catching) -85f else armSwing)

        val headY = baseY + 1.60f
        gl.drawSphereApprox(x, headY, z, 0.22f, 0.96f, 0.76f, 0.62f, scaleY = 1.06f)
        gl.drawBox(x, headY + 0.02f, z - 0.20f, 0.28f, 0.07f, 0.05f, 0.08f, 0.10f, 0.14f, specular = 0.85f)
        gl.drawCylinder(x, headY + 0.22f, z, 0.26f, 0.14f, 0.26f, 0.10f, 0.18f, 0.44f)
        gl.drawBox(x, headY + 0.16f, z - 0.20f, 0.38f, 0.04f, 0.20f, 0.08f, 0.10f, 0.16f)
        val sirenPulse = if (((animTime * 8f).toInt() % 2) == 0) 1f else 0f
        gl.drawSphereApprox(x, headY + 0.25f, z - 0.24f, 0.06f, 1f * sirenPulse + 0.2f, 0.2f, 1f * (1f - sirenPulse) + 0.2f, emissive = 0.85f)
    }

    fun drawPoliceDog(
        x: Float,
        y: Float,
        z: Float,
        animTime: Float
    ) {
        GLES20.glDepthMask(false)
        gl.drawShadowDisc(x, 0.13f, z, 0.42f, 0.56f, 0.36f)
        GLES20.glDepthMask(true)

        val cycle = animTime * 19f
        val hop = abs(sin(cycle)) * 0.14f
        val frontLeg = sin(cycle) * 48f
        val backLeg = -sin(cycle) * 48f
        val baseY = y + hop

        gl.drawCylinder(x, baseY + 0.44f, z, 0.18f, 0.74f, 0.17f, 0.74f, 0.50f, 0.26f, rotX = 90f)
        gl.drawSphereApprox(x, baseY + 0.46f, z - 0.28f, 0.19f, 0.74f, 0.50f, 0.26f)
        gl.drawBox(x, baseY + 0.53f, z + 0.04f, 0.32f, 0.14f, 0.44f, 0.16f, 0.14f, 0.16f)
        gl.drawCylinder(x, baseY + 0.46f, z - 0.22f, 0.20f, 0.14f, 0.20f, 0.12f, 0.34f, 0.85f, rotX = 90f)

        gl.drawCylinder(x - 0.13f, baseY + 0.18f, z - 0.26f, 0.055f, 0.34f, 0.055f, 0.70f, 0.46f, 0.22f, rotX = frontLeg)
        gl.drawCylinder(x + 0.13f, baseY + 0.18f, z - 0.26f, 0.055f, 0.34f, 0.055f, 0.70f, 0.46f, 0.22f, rotX = frontLeg * 0.85f)
        gl.drawCylinder(x - 0.13f, baseY + 0.18f, z + 0.26f, 0.055f, 0.34f, 0.055f, 0.70f, 0.46f, 0.22f, rotX = backLeg)
        gl.drawCylinder(x + 0.13f, baseY + 0.18f, z + 0.26f, 0.055f, 0.34f, 0.055f, 0.70f, 0.46f, 0.22f, rotX = backLeg * 0.85f)

        gl.drawSphereApprox(x, baseY + 0.66f, z - 0.36f, 0.16f, 0.74f, 0.50f, 0.26f)
        gl.drawCylinder(x, baseY + 0.61f, z - 0.52f, 0.075f, 0.20f, 0.075f, 0.22f, 0.18f, 0.16f, rotX = 90f)
        gl.drawCone(x - 0.10f, baseY + 0.84f, z - 0.32f, 0.055f, 0.16f, 0.18f, 0.14f, 0.14f)
        gl.drawCone(x + 0.10f, baseY + 0.84f, z - 0.32f, 0.055f, 0.16f, 0.18f, 0.14f, 0.14f)
        gl.drawCylinder(x, baseY + 0.56f, z + 0.42f, 0.04f, 0.26f, 0.04f, 0.22f, 0.18f, 0.16f, rotX = -35f, rotZ = sin(animTime * 22f) * 28f)
    }
}
