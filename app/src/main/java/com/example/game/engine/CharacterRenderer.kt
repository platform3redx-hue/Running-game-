package com.example.game.engine

import android.opengl.GLES20
import com.example.game.model.RunnerCharacter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders realistic 10D+ Ultra sculpted human & anime characters with:
 * - True anatomical forward-kinematic joints (hip->knee->ankle, shoulder->elbow->hand)
 * - Tapered muscular limbs (`drawTaperedLimb`) & subsurface skin shader
 * - Detailed sculpted faces (jawline, nose bridge, ears, layered sclera+iris+pupil+catchlight eyes)
 * - Iconic outfits for all 10 free runners + Police Officer & German Shepherd K9
 */
class CharacterRenderer(private val gl: GlPrimitives) {

    private val anime = AnimeCharacterRenderer(gl)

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
        gl.drawShadowDisc(x, shadowY, z, 0.56f * shadowScale, 0.56f * shadowScale, 0.46f * shadowScale)
        if (isOnlineRival) {
            gl.drawTorus(x, shadowY + 0.04f, z, 0.72f, 0.15f, 0.95f, 1.0f, a = 0.72f, rotX = 90f, emissive = 0.85f)
        }
        GLES20.glDepthMask(true)

        val cycle = animTime * 14.5f
        var bodyBob = 0f
        var bodyPitch = 0f
        var bodyRoll = bankDeg
        var turnYawOffset = 0f
        var legSwing = 0f
        var armSwing = 0f
        var kneeFlex = 0f
        var capeWave = sin(animTime * 11f) * 14f

        when (state) {
            RunnerAnimState.IDLE_SHOWCASE -> {
                bodyBob = abs(sin(animTime * 3.4f)) * 0.04f
                legSwing = sin(animTime * 3.4f) * 5f
                armSwing = sin(animTime * 3.4f) * 9f
                capeWave = sin(animTime * 3.2f) * 7f
            }
            RunnerAnimState.RUNNING -> {
                bodyBob = abs(sin(cycle)) * 0.10f
                bodyPitch = 14f
                legSwing = sin(cycle) * 52f
                armSwing = sin(cycle) * 50f
                kneeFlex = 24f
            }
            RunnerAnimState.TURNING_LEFT -> {
                bodyBob = abs(sin(cycle)) * 0.08f
                bodyPitch = 15f
                bodyRoll = bankDeg - 18f
                turnYawOffset = -22f
                legSwing = sin(cycle) * 44f + 12f
                armSwing = sin(cycle) * 42f
                kneeFlex = 30f
                capeWave = 22f
            }
            RunnerAnimState.TURNING_RIGHT -> {
                bodyBob = abs(sin(cycle)) * 0.08f
                bodyPitch = 15f
                bodyRoll = bankDeg + 18f
                turnYawOffset = 22f
                legSwing = sin(cycle) * 44f - 12f
                armSwing = sin(cycle) * 42f
                kneeFlex = 30f
                capeWave = 22f
            }
            RunnerAnimState.JUMPING -> {
                bodyPitch = -8f
                legSwing = 34f
                armSwing = -50f
                kneeFlex = 44f
                capeWave = 26f
            }
            RunnerAnimState.SLIDING -> {
                bodyBob = -0.34f
                bodyPitch = -48f
                legSwing = 68f
                armSwing = -36f
                kneeFlex = 10f
            }
            RunnerAnimState.COLLISION_STUMBLE -> {
                bodyBob = -0.10f + sin(animTime * 28f) * 0.06f
                bodyPitch = -22f
                bodyRoll = sin(animTime * 34f) * 16f
                turnYawOffset = sin(animTime * 24f) * 14f
                legSwing = sin(animTime * 24f) * 32f
                armSwing = -68f + sin(animTime * 26f) * 28f
                kneeFlex = 36f
            }
            RunnerAnimState.FALLING_CAUGHT -> {
                bodyBob = -0.22f
                bodyPitch = 38f
                bodyRoll = sin(animTime * 20f) * 18f
                legSwing = sin(animTime * 24f) * 28f
                armSwing = -76f
            }
            RunnerAnimState.GAME_OVER_DOWN -> {
                bodyBob = -0.38f
                bodyPitch = -42f
                bodyRoll = 8f
                turnYawOffset = sin(animTime * 4f) * 6f
                legSwing = 56f
                armSwing = -20f
                kneeFlex = 24f
                capeWave = 4f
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

        val effectiveYaw = yawDeg + turnYawOffset
        val baseY = y + bodyBob
        val facingRad = Math.toRadians(effectiveYaw.toDouble())
        val cosY = cos(facingRad).toFloat()
        val sinY = sin(facingRad).toFloat()

        fun lx(dx: Float, dz: Float) = x + dx * cosY + dz * sinY
        fun lz(dx: Float, dz: Float) = z - dx * sinY + dz * cosY

        val pR = character.r; val pG = character.g; val pB = character.b
        val aR = character.accentR; val aG = character.accentG; val aB = character.accentB

        if (hasHoverboard || state == RunnerAnimState.HOVERBOARD_RIDE) {
            val boardY = baseY + 0.14f
            gl.drawBox(x, boardY, z, 0.56f, 0.08f, 1.58f, aR, aG, aB, 1f, 0f, effectiveYaw, bodyRoll, 0.25f, specular = 0.85f)
            gl.drawCylinder(lx(0f, 0.65f), boardY, lz(0f, 0.65f), 0.24f, 0.09f, 0.14f, 0.1f, 0.95f, 1f, rotY = effectiveYaw, rotZ = bodyRoll, emissive = 0.72f)
            gl.drawCylinder(lx(0f, -0.65f), boardY, lz(0f, -0.65f), 0.24f, 0.09f, 0.14f, 0.1f, 0.95f, 1f, rotY = effectiveYaw, rotZ = bodyRoll, emissive = 0.72f)
        }

        val skinR: Float; val skinG: Float; val skinB: Float
        when (character) {
            RunnerCharacter.SHADOW_WARRIOR, RunnerCharacter.DARK_LEGEND -> {
                skinR = 0.22f; skinG = 0.20f; skinB = 0.28f
            }
            RunnerCharacter.SILVER_NINJA -> {
                skinR = 0.30f; skinG = 0.34f; skinB = 0.42f
            }
            RunnerCharacter.MADARA_UCHIHA, RunnerCharacter.ITACHI_UCHIHA, RunnerCharacter.GOJO, RunnerCharacter.KAKASHI -> {
                skinR = 0.96f; skinG = 0.81f; skinB = 0.72f
            }
            else -> {
                skinR = 0.96f; skinG = 0.77f; skinB = 0.64f
            }
        }

        val footOffsetY = if (hasHoverboard || state == RunnerAnimState.HOVERBOARD_RIDE) 0.16f else 0f
        val isShinobiSandal = character == RunnerCharacter.KAKASHI || character == RunnerCharacter.ITACHI_UCHIHA || character == RunnerCharacter.MADARA_UCHIHA
        val shoeR = if (hasSneakers) 0.15f else if (isShinobiSandal) 0.12f else aR
        val shoeG = if (hasSneakers) 0.95f else if (isShinobiSandal) 0.14f else aG
        val shoeB = if (hasSneakers) 0.42f else if (isShinobiSandal) 0.20f else aB
        val shoeScale = if (hasSneakers) 1.30f else 1.0f

        val pantsR = when (character) {
            RunnerCharacter.MADARA_UCHIHA, RunnerCharacter.GOJO, RunnerCharacter.ITACHI_UCHIHA -> 0.11f
            RunnerCharacter.KAKASHI -> 0.12f
            else -> pR * 0.68f
        }
        val pantsG = when (character) {
            RunnerCharacter.MADARA_UCHIHA, RunnerCharacter.GOJO, RunnerCharacter.ITACHI_UCHIHA -> 0.12f
            RunnerCharacter.KAKASHI -> 0.14f
            else -> pG * 0.68f
        }
        val pantsB = when (character) {
            RunnerCharacter.MADARA_UCHIHA, RunnerCharacter.GOJO, RunnerCharacter.ITACHI_UCHIHA -> 0.16f
            RunnerCharacter.KAKASHI -> 0.21f
            else -> pB * 0.75f
        }

        val rightLegSwing = when (state) {
            RunnerAnimState.SLIDING -> legSwing * 0.85f
            RunnerAnimState.GAME_OVER_DOWN -> legSwing * 0.72f
            RunnerAnimState.JUMPING -> -16f
            RunnerAnimState.HOVERBOARD_RIDE -> -12f
            else -> -legSwing - kneeFlex * 0.45f
        }
        drawArticulatedLeg(-1f, legSwing, kneeFlex, bodyPitch, bodyRoll, effectiveYaw, baseY + footOffsetY, pantsR, pantsG, pantsB, shoeR, shoeG, shoeB, skinR, skinG, skinB, shoeScale, hasSneakers, isShinobiSandal, ::lx, ::lz)
        drawArticulatedLeg(1f, rightLegSwing, kneeFlex, bodyPitch, bodyRoll, effectiveYaw, baseY + footOffsetY, pantsR, pantsG, pantsB, shoeR, shoeG, shoeB, skinR, skinG, skinB, shoeScale, hasSneakers, isShinobiSandal, ::lx, ::lz)

        // Athletic Pelvis & Tapered Chest Torso with woven 3D cloth texture
        val pelvisY = baseY + 0.80f + footOffsetY
        gl.drawCylinder(x, pelvisY, z, 0.22f, 0.17f, 0.155f, pantsR * 1.1f, pantsG * 1.1f, pantsB * 1.1f, rotX = bodyPitch * 0.55f, rotY = effectiveYaw, rotZ = bodyRoll, textureId = gl.texFabric, texScaleU = 2f, texScaleV = 2f)

        val torsoY = baseY + 1.14f + footOffsetY
        val isAnime = character == RunnerCharacter.MADARA_UCHIHA || character == RunnerCharacter.GOJO ||
            character == RunnerCharacter.KAKASHI || character == RunnerCharacter.ITACHI_UCHIHA
        if (character != RunnerCharacter.ITACHI_UCHIHA) {
            gl.drawTaperedLimb(x, torsoY, z, 0.255f, 0.56f, 0.175f, pR, pG, pB, rotX = bodyPitch, rotY = effectiveYaw, rotZ = bodyRoll, specular = 0.42f, textureId = gl.texFabric, texScaleU = 2f, texScaleV = 2f)
        }
        gl.drawSphereApprox(lx(-0.25f, 0f), torsoY + 0.20f, lz(-0.25f, 0f), 0.115f, pR, pG, pB, specular = 0.4f, textureId = gl.texFabric)
        gl.drawSphereApprox(lx(0.25f, 0f), torsoY + 0.20f, lz(0.25f, 0f), 0.115f, pR, pG, pB, specular = 0.4f, textureId = gl.texFabric)

        if (!isAnime) {
            gl.drawSphereApprox(lx(0f, 0.165f), torsoY + 0.06f, lz(0f, 0.165f), 0.11f, aR, aG, aB, rotY = effectiveYaw, scaleZ = 0.35f, emissive = 0.22f)
        }

        val sleeveR = if (character == RunnerCharacter.KAKASHI) 0.11f else pR
        val sleeveG = if (character == RunnerCharacter.KAKASHI) 0.13f else pG
        val sleeveB = if (character == RunnerCharacter.KAKASHI) 0.20f else pB
        drawArticulatedArm(-1f, -armSwing, bodyPitch, bodyRoll, effectiveYaw, torsoY, sleeveR, sleeveG, sleeveB, skinR, skinG, skinB, ::lx, ::lz)
        drawArticulatedArm(1f, armSwing, bodyPitch, bodyRoll, effectiveYaw, torsoY, sleeveR, sleeveG, sleeveB, skinR, skinG, skinB, ::lx, ::lz)

        if (hasJetpack) {
            gl.drawCylinder(lx(-0.14f, -0.23f), torsoY + 0.02f, lz(-0.14f, -0.23f), 0.10f, 0.50f, 0.10f, 0.84f, 0.24f, 0.14f, rotX = bodyPitch, rotY = effectiveYaw, specular = 0.75f)
            gl.drawCylinder(lx(0.14f, -0.23f), torsoY + 0.02f, lz(0.14f, -0.23f), 0.10f, 0.50f, 0.10f, 0.84f, 0.24f, 0.14f, rotX = bodyPitch, rotY = effectiveYaw, specular = 0.75f)
            val flameLen = 0.42f + abs(sin(animTime * 35f)) * 0.28f
            gl.drawCone(lx(-0.14f, -0.28f), torsoY - 0.36f, lz(-0.14f, -0.28f), 0.11f, flameLen, 1f, 0.72f, 0.12f, rotX = 180f + bodyPitch, rotY = effectiveYaw, emissive = 0.85f)
            gl.drawCone(lx(0.14f, -0.28f), torsoY - 0.36f, lz(0.14f, -0.28f), 0.11f, flameLen, 1f, 0.72f, 0.12f, rotX = 180f + bodyPitch, rotY = effectiveYaw, emissive = 0.85f)
        }

        // Sculpted Realistic Human Head (Cranium, Tapered Jawline/Chin, Nose Bridge, Ears & Neck)
        val slideHeadBack = when (state) {
            RunnerAnimState.SLIDING -> -0.30f
            RunnerAnimState.GAME_OVER_DOWN -> -0.26f
            else -> 0f
        }
        val slideHeadDrop = when (state) {
            RunnerAnimState.SLIDING -> -0.18f
            RunnerAnimState.GAME_OVER_DOWN -> -0.14f
            else -> 0f
        }
        val headY = baseY + 1.62f + footOffsetY + slideHeadDrop
        val headX = lx(0f, slideHeadBack)
        val headZ = lz(0f, slideHeadBack)

        fun hx(dx: Float, dz: Float) = lx(dx, slideHeadBack + dz)
        fun hz(dx: Float, dz: Float) = lz(dx, slideHeadBack + dz)

        drawDetailedHead(headX, headY, headZ, effectiveYaw, skinR, skinG, skinB, ::hx, ::hz)

        when (character) {
            RunnerCharacter.MADARA_UCHIHA -> anime.drawMadara(x, y, z, torsoY, headX, headY, headZ, baseY, footOffsetY, bodyPitch, bodyRoll, effectiveYaw, capeWave, animTime, skinR, skinG, skinB, ::lx, ::lz, ::hx, ::hz, ::drawRealisticEyes)
            RunnerCharacter.GOJO -> anime.drawGojo(x, y, z, torsoY, headX, headY, headZ, baseY, footOffsetY, bodyPitch, bodyRoll, effectiveYaw, animTime, ::lx, ::lz, ::hx, ::hz)
            RunnerCharacter.KAKASHI -> anime.drawKakashi(x, y, z, torsoY, headX, headY, headZ, bodyPitch, bodyRoll, effectiveYaw, armSwing, animTime, ::lx, ::lz, ::hx, ::hz)
            RunnerCharacter.ITACHI_UCHIHA -> anime.drawItachi(x, y, z, torsoY, headX, headY, headZ, baseY, footOffsetY, bodyPitch, bodyRoll, effectiveYaw, capeWave, animTime, ::lx, ::lz, ::hx, ::hz, ::drawRealisticEyes)
            RunnerCharacter.SHADOW_WARRIOR -> {
                gl.drawSphereApprox(headX, headY + 0.04f, headZ, 0.225f, 0.14f, 0.11f, 0.23f, rotY = effectiveYaw, scaleY = 1.02f, specular = 0.68f, textureId = gl.texArmor)
                gl.drawBox(hx(0f, 0.19f), headY + 0.02f, hz(0f, 0.19f), 0.26f, 0.065f, 0.04f, 0.85f, 0.18f, 1.0f, rotY = effectiveYaw, emissive = 0.72f)
                gl.drawBox(lx(0f, -0.22f), torsoY - 0.10f, lz(0f, -0.22f), 0.48f, 0.80f, 0.04f, 0.16f, 0.08f, 0.28f, rotX = 22f + capeWave, rotY = effectiveYaw, textureId = gl.texFabric)
                gl.drawBox(lx(0.08f, -0.21f), torsoY + 0.24f, lz(0.08f, -0.21f), 0.06f, 0.90f, 0.035f, 0.88f, 0.25f, 1f, rotY = effectiveYaw, rotZ = -28f, emissive = 0.55f)
            }
            RunnerCharacter.FUNNY_HERO -> {
                drawRealisticEyes(headX, headY, headZ, effectiveYaw, 0.24f, 0.55f, 0.95f, 0.10f)
                gl.drawSphereApprox(headX, headY + 0.14f, headZ, 0.22f, 0.96f, 0.24f, 0.24f, rotY = effectiveYaw, scaleY = 0.66f, specular = 0.3f, textureId = gl.texFabric)
                gl.drawBox(hx(0f, 0.20f), headY + 0.11f, hz(0f, 0.20f), 0.28f, 0.035f, 0.16f, 1.0f, 0.85f, 0.14f, rotY = effectiveYaw)
                gl.drawBox(headX, headY + 0.29f, headZ, 0.44f, 0.028f, 0.065f, 0.15f, 0.90f, 0.98f, rotY = (animTime * 720f) % 360f, emissive = 0.25f)
                gl.drawBox(lx(0f, -0.22f), torsoY - 0.08f, lz(0f, -0.22f), 0.46f, 0.72f, 0.04f, 0.18f, 0.85f, 0.78f, rotX = 24f + capeWave, rotY = effectiveYaw, textureId = gl.texFabric)
            }
            RunnerCharacter.SUPER_KID -> {
                drawRealisticEyes(headX, headY, headZ, effectiveYaw, 0.16f, 0.55f, 0.98f, 0.15f)
                gl.drawSphereApprox(headX, headY + 0.13f, headZ - 0.02f, 0.22f, 0.98f, 0.78f, 0.12f, rotY = effectiveYaw, scaleY = 0.74f, textureId = gl.texHair)
                gl.drawCone(hx(-0.08f, 0.04f), headY + 0.29f, hz(-0.08f, 0.04f), 0.09f, 0.20f, 0.98f, 0.78f, 0.12f, rotY = effectiveYaw, rotZ = 14f, textureId = gl.texHair)
                gl.drawCone(hx(0.08f, 0.04f), headY + 0.29f, hz(0.08f, 0.04f), 0.09f, 0.20f, 0.98f, 0.78f, 0.12f, rotY = effectiveYaw, rotZ = -14f, textureId = gl.texHair)
                gl.drawBox(hx(0f, 0.19f), headY + 0.025f, hz(0f, 0.19f), 0.28f, 0.07f, 0.03f, 0.96f, 0.18f, 0.22f, rotY = effectiveYaw)
                gl.drawBox(lx(0f, -0.22f), torsoY - 0.10f, lz(0f, -0.22f), 0.50f, 0.84f, 0.04f, 0.95f, 0.18f, 0.22f, rotX = 25f + capeWave, rotY = effectiveYaw, textureId = gl.texFabric)
            }
            RunnerCharacter.INFINITY_MASTER -> {
                drawRealisticEyes(headX, headY, headZ, effectiveYaw, 0.25f, 0.95f, 1.0f, 0.75f)
                gl.drawSphereApprox(headX, headY + 0.12f, headZ, 0.225f, 0.96f, 0.98f, 1.0f, rotY = effectiveYaw, scaleY = 0.80f, textureId = gl.texHair)
                gl.drawCone(hx(0f, 0.14f), headY - 0.22f, hz(0f, 0.14f), 0.10f, 0.24f, 0.96f, 0.98f, 1.0f, rotX = 180f, rotY = effectiveYaw, textureId = gl.texHair)
                gl.drawTorus(hx(0f, -0.32f), headY + 0.14f, hz(0f, -0.32f), 0.36f, 0.20f, 0.92f, 1.0f, a = 0.85f, rotY = effectiveYaw, rotZ = (animTime * 160f) % 360f, emissive = 0.75f)
                gl.drawCylinder(x, baseY + 0.64f + footOffsetY, z, 0.26f, 0.34f, 0.20f, 0.10f, 0.52f, 0.85f, rotX = bodyPitch * 0.5f, rotY = effectiveYaw, textureId = gl.texFabric)
            }
            RunnerCharacter.SILVER_NINJA -> {
                gl.drawSphereApprox(headX, headY + 0.05f, headZ, 0.225f, 0.76f, 0.82f, 0.90f, rotY = effectiveYaw, specular = 0.65f, textureId = gl.texFabric)
                gl.drawCylinder(headX, headY + 0.075f, headZ, 0.23f, 0.075f, 0.22f, 0.92f, 0.14f, 0.28f, rotY = effectiveYaw, textureId = gl.texFabric)
                drawRealisticEyes(headX, headY, headZ, effectiveYaw, 0.85f, 0.95f, 1.0f, 0.45f)
                gl.drawBox(hx(0f, -0.30f), headY - 0.12f, hz(0f, -0.30f), 0.16f, 0.07f, 0.60f, 0.94f, 0.14f, 0.28f, rotX = capeWave * 0.6f, rotY = effectiveYaw, textureId = gl.texFabric)
                gl.drawBox(lx(-0.10f, -0.21f), torsoY + 0.26f, lz(-0.10f, -0.21f), 0.055f, 0.78f, 0.035f, 0.85f, 0.90f, 0.96f, rotY = effectiveYaw, rotZ = 32f, specular = 0.85f)
                gl.drawBox(lx(0.10f, -0.21f), torsoY + 0.26f, lz(0.10f, -0.21f), 0.055f, 0.78f, 0.035f, 0.85f, 0.90f, 0.96f, rotY = effectiveYaw, rotZ = -32f, specular = 0.85f)
            }
            RunnerCharacter.DARK_LEGEND -> {
                gl.drawSphereApprox(headX, headY + 0.04f, headZ, 0.225f, 0.12f, 0.14f, 0.20f, rotY = effectiveYaw, specular = 0.72f, textureId = gl.texArmor)
                gl.drawCone(hx(-0.18f, 0f), headY + 0.29f, hz(-0.18f, 0f), 0.075f, 0.26f, 1.0f, 0.72f, 0.08f, rotY = effectiveYaw, rotZ = 22f, emissive = 0.35f)
                gl.drawCone(hx(0.18f, 0f), headY + 0.29f, hz(0.18f, 0f), 0.075f, 0.26f, 1.0f, 0.72f, 0.08f, rotY = effectiveYaw, rotZ = -22f, emissive = 0.35f)
                drawRealisticEyes(headX, headY, headZ, effectiveYaw, 1.0f, 0.76f, 0.10f, 0.85f)
                gl.drawBox(lx(0f, -0.22f), torsoY - 0.12f, lz(0f, -0.22f), 0.50f, 0.84f, 0.04f, 0.10f, 0.10f, 0.14f, rotX = 24f + capeWave, rotY = effectiveYaw, textureId = gl.texFabric)
            }
        }

        if (state == RunnerAnimState.GAME_OVER_DOWN) {
            for (s in 0..2) {
                val starAngle = animTime * 4.8f + s * 2.094f
                val sx = headX + cos(starAngle) * 0.36f
                val sz = headZ + sin(starAngle) * 0.36f
                val sy = headY + 0.38f + sin(animTime * 8f + s) * 0.04f
                gl.drawSphereApprox(sx, sy, sz, 0.048f, 1.0f, 0.88f, 0.15f, emissive = 0.92f)
            }
        }

        if (hasShield) {
            GLES20.glDepthMask(false)
            gl.drawSphereApprox(x, baseY + 1.0f + footOffsetY, z, 1.06f, 0.08f, 0.90f, 1.0f, a = 0.24f, rotY = (animTime * 90f) % 360f, emissive = 0.55f)
            GLES20.glDepthMask(true)
        }
    }

    private fun drawDetailedHead(
        headX: Float,
        headY: Float,
        headZ: Float,
        yawDeg: Float,
        skinR: Float,
        skinG: Float,
        skinB: Float,
        hx: (Float, Float) -> Float,
        hz: (Float, Float) -> Float
    ) {
        // Muscular neck + traps
        gl.drawTaperedLimb(headX, headY - 0.20f, headZ - 0.01f, 0.088f, 0.16f, 0.088f, skinR * 0.95f, skinG * 0.93f, skinB * 0.92f, rotY = yawDeg, subsurface = 0.7f)
        // Upper cranial dome
        gl.drawSphereApprox(headX, headY + 0.02f, headZ, 0.20f, skinR, skinG, skinB, rotY = yawDeg, scaleX = 0.90f, scaleY = 1.00f, scaleZ = 0.96f, specular = 0.18f, subsurface = 0.72f)
        // Sculpted tapered jawline & chin
        gl.drawSphereApprox(hx(0f, 0.025f), headY - 0.075f, hz(0f, 0.025f), 0.155f, skinR, skinG, skinB, rotX = 16f, rotY = yawDeg, scaleX = 0.82f, scaleY = 0.92f, scaleZ = 0.92f, specular = 0.18f, subsurface = 0.72f)
        // Sculpted nose bridge
        gl.drawCone(hx(0f, 0.182f), headY - 0.028f, hz(0f, 0.182f), 0.024f, 0.055f, skinR * 0.96f, skinG * 0.92f, skinB * 0.90f, rotX = 68f, rotY = yawDeg, subsurface = 0.8f)
        // Left & right ears
        gl.drawSphereApprox(hx(-0.18f, 0f), headY - 0.01f, hz(-0.18f, 0f), 0.044f, skinR * 0.92f, skinG * 0.90f, skinB * 0.88f, rotY = yawDeg, scaleX = 0.45f, scaleY = 1.15f, scaleZ = 0.75f, subsurface = 0.85f)
        gl.drawSphereApprox(hx(0.18f, 0f), headY - 0.01f, hz(0.18f, 0f), 0.044f, skinR * 0.92f, skinG * 0.90f, skinB * 0.88f, rotY = yawDeg, scaleX = 0.45f, scaleY = 1.15f, scaleZ = 0.75f, subsurface = 0.85f)
    }

    private fun drawRealisticEyes(
        headX: Float,
        headY: Float,
        headZ: Float,
        yawDeg: Float,
        irisR: Float,
        irisG: Float,
        irisB: Float,
        irisEmissive: Float
    ) {
        val rad = Math.toRadians(yawDeg.toDouble())
        val cosY = cos(rad).toFloat()
        val sinY = sin(rad).toFloat()
        fun ex(dx: Float, dz: Float) = headX + dx * cosY + dz * sinY
        fun ez(dx: Float, dz: Float) = headZ - dx * sinY + dz * cosY

        for (side in listOf(-1f, 1f)) {
            val sx = side * 0.076f
            // White sclera
            gl.drawSphereApprox(ex(sx, 0.175f), headY + 0.014f, ez(sx, 0.175f), 0.032f, 0.98f, 0.98f, 1.0f, rotY = yawDeg, scaleX = 1.18f, scaleY = 0.68f, scaleZ = 0.35f)
            // Colored iris
            gl.drawSphereApprox(ex(sx, 0.184f), headY + 0.014f, ez(sx, 0.184f), 0.022f, irisR, irisG, irisB, rotY = yawDeg, scaleZ = 0.42f, emissive = irisEmissive, specular = 0.9f)
            // Crisp dark pupil
            gl.drawSphereApprox(ex(sx, 0.190f), headY + 0.014f, ez(sx, 0.190f), 0.010f, 0.04f, 0.04f, 0.06f, rotY = yawDeg, scaleZ = 0.45f)
            // Eye cornea specular catchlight
            gl.drawSphereApprox(ex(sx + 0.008f, 0.194f), headY + 0.021f, ez(sx + 0.008f, 0.194f), 0.006f, 1f, 1f, 1f, emissive = 0.95f)
            // Brow line
            gl.drawBox(ex(sx, 0.185f), headY + 0.044f, ez(sx, 0.185f), 0.062f, 0.014f, 0.014f, 0.08f, 0.08f, 0.10f, rotY = yawDeg, rotZ = -side * 10f)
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
        skinR: Float, skinG: Float, skinB: Float,
        shoeScale: Float,
        hasSneakers: Boolean,
        isShinobiSandal: Boolean,
        lx: (Float, Float) -> Float,
        lz: (Float, Float) -> Float
    ) {
        val hipX = side * 0.145f
        val hipY = baseY + 0.76f
        val thighAngleDeg = swingDeg + bodyPitch * 0.35f
        val thighRad = Math.toRadians(thighAngleDeg.toDouble())
        val thighLen = 0.34f
        val shinAngleDeg = thighAngleDeg - kneeExtra
        val shinRad = Math.toRadians(shinAngleDeg.toDouble())
        val shinLen = 0.32f

        val kneeY = hipY - thighLen * kotlin.math.cos(thighRad).toFloat()
        val kneeZ = thighLen * sin(thighRad).toFloat()
        val ankleY = kneeY - shinLen * kotlin.math.cos(shinRad).toFloat()
        val ankleZ = kneeZ + shinLen * sin(shinRad).toFloat()

        // Thigh segment centered cleanly between hip and knee (textured fabric)
        gl.drawTaperedLimb(
            lx(hipX, kneeZ * 0.5f), (hipY + kneeY) * 0.5f, lz(hipX, kneeZ * 0.5f),
            0.102f, thighLen + 0.04f, 0.102f,
            pantsR, pantsG, pantsB,
            rotX = thighAngleDeg, rotY = yawDeg, rotZ = bodyRoll,
            textureId = gl.texFabric, texScaleU = 2f, texScaleV = 2f
        )
        // Smooth knee joint
        gl.drawSphereApprox(lx(hipX, kneeZ), kneeY, lz(hipX, kneeZ), 0.086f, pantsR, pantsG, pantsB, textureId = gl.texFabric)

        // Calf / Shin (with white shinobi leg wraps when ninja style)
        gl.drawTaperedLimb(
            lx(hipX, (kneeZ + ankleZ) * 0.5f), (kneeY + ankleY) * 0.5f, lz(hipX, (kneeZ + ankleZ) * 0.5f),
            0.088f, shinLen + 0.04f, 0.088f,
            if (isShinobiSandal) 0.88f else pantsR * 0.92f,
            if (isShinobiSandal) 0.90f else pantsG * 0.92f,
            if (isShinobiSandal) 0.94f else pantsB * 0.92f,
            rotX = shinAngleDeg, rotY = yawDeg, rotZ = bodyRoll,
            textureId = gl.texFabric, texScaleU = 2f, texScaleV = 2f
        )

        // Detailed shoe / shinobi sandal with exposed toes
        val footY = maxOf(baseY + 0.07f, ankleY - 0.04f)
        gl.drawBox(
            lx(hipX, ankleZ + 0.04f), footY + 0.04f, lz(hipX, ankleZ + 0.04f),
            0.18f * shoeScale, 0.11f * shoeScale, 0.28f * shoeScale,
            shoeR, shoeG, shoeB,
            rotX = shinAngleDeg * 0.35f, rotY = yawDeg,
            emissive = if (hasSneakers) 0.32f else 0f,
            specular = 0.52f
        )
        if (isShinobiSandal) {
            gl.drawSphereApprox(lx(hipX, ankleZ + 0.16f), footY + 0.03f, lz(hipX, ankleZ + 0.16f), 0.065f, skinR, skinG, skinB, rotY = yawDeg, scaleX = 1.1f, scaleY = 0.65f, scaleZ = 0.8f, subsurface = 0.7f)
        }
        gl.drawBox(
            lx(hipX, ankleZ + 0.04f), footY - 0.02f, lz(hipX, ankleZ + 0.04f),
            0.19f * shoeScale, 0.045f * shoeScale, 0.32f * shoeScale,
            0.94f, 0.95f, 0.98f,
            rotX = shinAngleDeg * 0.35f, rotY = yawDeg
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
        val shoulderX = side * 0.305f
        val shoulderY = torsoY + 0.20f
        val upperAngle = swingDeg + bodyPitch * 0.4f
        val upperRad = Math.toRadians(upperAngle.toDouble())
        val upperLen = 0.24f
        val elbowY = shoulderY - upperLen * kotlin.math.cos(upperRad).toFloat()
        val elbowZ = upperLen * sin(upperRad).toFloat()

        val foreAngle = upperAngle + 34f
        val foreRad = Math.toRadians(foreAngle.toDouble())
        val foreLen = 0.23f
        val handY = elbowY - foreLen * kotlin.math.cos(foreRad).toFloat()
        val handZ = elbowZ + foreLen * sin(foreRad).toFloat()

        gl.drawTaperedLimb(
            lx(shoulderX, elbowZ * 0.5f), (shoulderY + elbowY) * 0.5f, lz(shoulderX, elbowZ * 0.5f),
            0.078f, upperLen + 0.04f, 0.078f,
            sleeveR, sleeveG, sleeveB,
            rotX = upperAngle, rotY = yawDeg, rotZ = bodyRoll - side * 8f,
            textureId = gl.texFabric, texScaleU = 2f, texScaleV = 2f
        )
        gl.drawSphereApprox(lx(shoulderX, elbowZ), elbowY, lz(shoulderX, elbowZ), 0.068f, sleeveR, sleeveG, sleeveB, textureId = gl.texFabric)
        gl.drawTaperedLimb(
            lx(shoulderX, (elbowZ + handZ) * 0.5f), (elbowY + handY) * 0.5f, lz(shoulderX, (elbowZ + handZ) * 0.5f),
            0.066f, foreLen + 0.03f, 0.066f,
            skinR, skinG, skinB,
            rotX = foreAngle, rotY = yawDeg, rotZ = bodyRoll - side * 6f,
            subsurface = 0.7f
        )
        gl.drawSphereApprox(lx(shoulderX, handZ), handY, lz(shoulderX, handZ), 0.068f, skinR, skinG, skinB, scaleY = 1.15f, scaleZ = 0.85f, subsurface = 0.72f)
    }

    fun drawPoliceOfficer(
        x: Float,
        y: Float,
        z: Float,
        animTime: Float,
        catching: Boolean
    ) {
        GLES20.glDepthMask(false)
        gl.drawShadowDisc(x, 0.13f, z, 0.54f, 0.54f, 0.40f)
        GLES20.glDepthMask(true)

        val cycle = animTime * 15f
        val bob = abs(sin(cycle)) * 0.10f
        val legSwing = sin(cycle) * 52f
        val armSwing = sin(cycle) * 48f
        val baseY = y + bob

        gl.drawTaperedLimb(x - 0.16f, baseY + 0.44f, z, 0.10f, 0.56f, 0.10f, 0.10f, 0.16f, 0.34f, rotX = legSwing)
        gl.drawTaperedLimb(x + 0.16f, baseY + 0.44f, z, 0.10f, 0.56f, 0.10f, 0.10f, 0.16f, 0.34f, rotX = -legSwing)
        gl.drawBox(x - 0.16f, baseY + 0.10f, z, 0.21f, 0.15f, 0.34f, 0.08f, 0.08f, 0.10f, rotX = legSwing * 0.4f, specular = 0.55f)
        gl.drawBox(x + 0.16f, baseY + 0.10f, z, 0.21f, 0.15f, 0.34f, 0.08f, 0.08f, 0.10f, rotX = -legSwing * 0.4f, specular = 0.55f)

        val torsoY = baseY + 1.06f
        gl.drawTaperedLimb(x, torsoY, z, 0.29f, 0.64f, 0.21f, 0.14f, 0.28f, 0.68f, rotX = 16f)
        gl.drawBox(x + 0.14f, torsoY + 0.14f, z - 0.21f, 0.11f, 0.11f, 0.04f, 1.0f, 0.82f, 0.15f, emissive = 0.35f, specular = 0.8f)
        gl.drawCylinder(x, torsoY - 0.26f, z, 0.30f, 0.10f, 0.22f, 0.10f, 0.10f, 0.12f)

        val reachX = if (catching) -85f else -armSwing
        gl.drawTaperedLimb(x - 0.36f, torsoY + 0.04f, z, 0.085f, 0.50f, 0.085f, 0.14f, 0.28f, 0.68f, rotX = reachX)
        gl.drawTaperedLimb(x + 0.36f, torsoY + 0.04f, z, 0.085f, 0.50f, 0.085f, 0.14f, 0.28f, 0.68f, rotX = if (catching) -85f else armSwing)

        val headY = baseY + 1.60f
        gl.drawSphereApprox(x, headY, z, 0.21f, 0.96f, 0.76f, 0.62f, scaleY = 1.05f, subsurface = 0.7f)
        gl.drawBox(x, headY + 0.02f, z - 0.19f, 0.26f, 0.065f, 0.045f, 0.08f, 0.10f, 0.14f, specular = 0.9f)
        gl.drawCylinder(x, headY + 0.22f, z, 0.24f, 0.14f, 0.24f, 0.10f, 0.18f, 0.44f)
        gl.drawBox(x, headY + 0.16f, z - 0.19f, 0.36f, 0.04f, 0.19f, 0.08f, 0.10f, 0.16f)
        val sirenPulse = if (((animTime * 8f).toInt() % 2) == 0) 1f else 0f
        gl.drawSphereApprox(x, headY + 0.25f, z - 0.23f, 0.055f, 1f * sirenPulse + 0.2f, 0.2f, 1f * (1f - sirenPulse) + 0.2f, emissive = 0.85f)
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

        gl.drawTaperedLimb(x, baseY + 0.44f, z, 0.18f, 0.74f, 0.17f, 0.74f, 0.50f, 0.26f, rotX = 90f)
        gl.drawSphereApprox(x, baseY + 0.46f, z - 0.28f, 0.19f, 0.74f, 0.50f, 0.26f)
        gl.drawBox(x, baseY + 0.53f, z + 0.04f, 0.30f, 0.13f, 0.44f, 0.16f, 0.14f, 0.16f)
        gl.drawCylinder(x, baseY + 0.46f, z - 0.22f, 0.20f, 0.14f, 0.20f, 0.12f, 0.34f, 0.85f, rotX = 90f)

        gl.drawTaperedLimb(x - 0.13f, baseY + 0.18f, z - 0.26f, 0.055f, 0.34f, 0.055f, 0.70f, 0.46f, 0.22f, rotX = frontLeg)
        gl.drawTaperedLimb(x + 0.13f, baseY + 0.18f, z - 0.26f, 0.055f, 0.34f, 0.055f, 0.70f, 0.46f, 0.22f, rotX = frontLeg * 0.85f)
        gl.drawTaperedLimb(x - 0.13f, baseY + 0.18f, z + 0.26f, 0.055f, 0.34f, 0.055f, 0.70f, 0.46f, 0.22f, rotX = backLeg)
        gl.drawTaperedLimb(x + 0.13f, baseY + 0.18f, z + 0.26f, 0.055f, 0.34f, 0.055f, 0.70f, 0.46f, 0.22f, rotX = backLeg * 0.85f)

        gl.drawSphereApprox(x, baseY + 0.66f, z - 0.36f, 0.155f, 0.74f, 0.50f, 0.26f)
        gl.drawCylinder(x, baseY + 0.61f, z - 0.52f, 0.072f, 0.20f, 0.072f, 0.22f, 0.18f, 0.16f, rotX = 90f)
        gl.drawCone(x - 0.10f, baseY + 0.84f, z - 0.32f, 0.055f, 0.16f, 0.18f, 0.14f, 0.14f)
        gl.drawCone(x + 0.10f, baseY + 0.84f, z - 0.32f, 0.055f, 0.16f, 0.18f, 0.14f, 0.14f)
        gl.drawTaperedLimb(x, baseY + 0.56f, z + 0.42f, 0.04f, 0.26f, 0.04f, 0.22f, 0.18f, 0.16f, rotX = -35f, rotZ = sin(animTime * 22f) * 28f)
    }
}
