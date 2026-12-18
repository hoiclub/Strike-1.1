package com.example.game.render

import android.opengl.Matrix
import com.example.game.engine.Combatant
import com.example.game.engine.HostageEntity
import com.example.game.model.CosplayArchetype
import com.example.game.model.Team
import com.example.game.model.WeaponType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Smooth, rounded 3D character renderer (~1.80m tall x ~0.60m wide):
 * - Uses organic sculpted limbs, torsos, and heads (no blocky cube-assembled silhouettes)
 * - Counter-Terrorists: Dark navy-blue tactical uniform, black Kevlar chest armor, small backpack,
 *   rounded combat helmet with reflective blue visor
 * - Terrorists: 2 bright-outfit female operatives (T_CRIMSON_IDOL, T_NEON_KITTY) + 1 urban-camo male (T_VELVET_REBEL)
 * - Combat-ready bent knees & both hands always gripping the weapon forward at hip level
 */
class CharacterMeshRenderer(
    private val drawMeshFn: (
        shape: DynamicMeshShape,
        modelMatrix: FloatArray,
        r: Float, g: Float, b: Float, a: Float,
        emissive: Float,
        specular: Float,
        faceVariant: FaceVariant?,
        hairVariant: HairVariant?,
        bodyVariant: BodyVariant?
    ) -> Unit
) {
    private val baseMat = FloatArray(16)
    private val pelvisMat = FloatArray(16)
    private val upperMat = FloatArray(16)
    private val headMat = FloatArray(16)
    private val limbMat = FloatArray(16)
    private val partMat = FloatArray(16)
    private val tmpMat = FloatArray(16)
    private val combinedMat = FloatArray(16)
    private val parentCombinedMat = FloatArray(16)

    fun drawCombatant(c: Combatant, timeSec: Float) {
        if (c.isPlayer && c.alive) return
        val isCorpse = !c.alive && c.deathCorpseTimerSec > 0f
        if (!c.alive && !isCorpse) return

        val hurt = c.hurtFlashTimer > 0f
        val skinR = if (hurt) 1.0f else 0.91f
        val skinG = if (hurt) 0.44f else 0.74f
        val skinB = if (hurt) 0.44f else 0.63f

        if (isCorpse) {
            drawCollapsedCorpse(c, timeSec, hurt, skinR, skinG, skinB)
            return
        }

        val move = c.moveBlend.coerceIn(0f, 1.15f)
        val shootPulse = (c.shootStanceTimer / 0.36f).coerceIn(0f, 1f)
        val recoilKick = if (c.muzzleFlashTimer > 0f) 1f else (shootPulse * 0.45f)
        val crouch = (c.crouchBlend + shootPulse * 0.16f * (1f - c.crouchBlend)).coerceIn(0f, 1f)
        val airborne = !c.onGround

        val phase = c.walkCycle
        val strideBob = if (airborne) 0.03f else ((1f - cos(phase * 2f)) * 0.5f) * 0.032f * move * (1f - crouch * 0.4f)
        val idleBreath = sin(timeSec * 2.2f + c.idlePhase) * 0.005f * (1f - move * 0.6f)
        val crouchDrop = crouch * 0.40f
        val hipShiftZ = -0.04f * crouch
        val hipSwayX = if (airborne) 0f else sin(phase) * 0.018f * move * (1f - crouch * 0.4f)
        val hipYaw = (if (airborne) 0f else sin(phase) * 5.0f * move) - crouch * 12f
        val torsoLeanX = 6.5f + 5.0f * move + crouch * 16.0f + shootPulse * 3.5f - recoilKick * 2.8f
        val torsoCounterYaw = -hipYaw * 0.65f

        val yawDiff = (((c.yawDeg - c.bodyYawDeg + 540f) % 360f) - 180f).coerceIn(-48f, 48f)
        val torsoLeadYaw = yawDiff * 0.55f
        val headLeadYaw = yawDiff * 0.45f
        val headPitch = (-c.pitchDeg * 0.48f - recoilKick * 3.0f).coerceIn(-26f, 26f)

        Matrix.setIdentityM(baseMat, 0)
        Matrix.translateM(baseMat, 0, c.x, c.visualY, c.z)
        Matrix.rotateM(baseMat, 0, c.bodyYawDeg, 0f, 1f, 0f)

        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.translateM(pelvisMat, 0, hipSwayX, strideBob + idleBreath - crouchDrop, hipShiftZ)
        Matrix.rotateM(pelvisMat, 0, c.strafeLeanDeg * 0.4f, 0f, 0f, 1f)
        Matrix.rotateM(pelvisMat, 0, hipYaw, 0f, 1f, 0f)

        Matrix.setIdentityM(upperMat, 0)
        Matrix.translateM(upperMat, 0, hipSwayX * 0.55f, 0.86f + strideBob + idleBreath * 1.2f - crouchDrop, hipShiftZ * 0.8f)
        Matrix.rotateM(upperMat, 0, c.strafeLeanDeg, 0f, 0f, 1f)
        Matrix.rotateM(upperMat, 0, torsoCounterYaw + torsoLeadYaw, 0f, 1f, 0f)
        Matrix.rotateM(upperMat, 0, torsoLeanX, 1f, 0f, 0f)
        Matrix.translateM(upperMat, 0, 0f, -0.86f, 0f)

        val headRelPitch = (headPitch - torsoLeanX * 0.72f).coerceIn(-36f, 24f)
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, 0f, 1.425f, 0.006f)
        Matrix.rotateM(tmpMat, 0, headLeadYaw - torsoCounterYaw, 0f, 1f, 0f)
        Matrix.rotateM(tmpMat, 0, headRelPitch, 1f, 0f, 0f)
        Matrix.translateM(tmpMat, 0, 0f, -1.425f, 0f)
        Matrix.multiplyMM(headMat, 0, upperMat, 0, tmpMat, 0)

        when {
            c.team == Team.COUNTER_TERRORIST ->
                drawSmoothCounterTerrorist(c, timeSec, move, crouch, airborne, hurt, shootPulse, recoilKick, false, 0f, skinR, skinG, skinB)
            c.archetype == CosplayArchetype.T_VELVET_REBEL ->
                drawSmoothMaleTerrorist(c, timeSec, move, crouch, airborne, hurt, shootPulse, recoilKick, false, 0f, skinR, skinG, skinB)
            else ->
                drawBrightFemaleTerrorist(c, timeSec, move, crouch, airborne, hurt, shootPulse, recoilKick, false, 0f, skinR, skinG, skinB)
        }
    }

    private fun drawCollapsedCorpse(c: Combatant, timeSec: Float, hurt: Boolean, skinR: Float, skinG: Float, skinB: Float) {
        val rawT = (c.deathElapsedSec / 0.42f).coerceIn(0f, 1f)
        val inv = 1f - rawT
        val fallT = 1f - inv * inv * inv
        val fallPitch = (if (c.deathFallBackward) -86f else 86f) * fallT
        val groundLift = 0.14f * fallT
        val kneeRelax = 18f * fallT
        val crouch = (c.crouchBlend * (1f - fallT)).coerceIn(0f, 1f)

        Matrix.setIdentityM(baseMat, 0)
        Matrix.translateM(baseMat, 0, c.x, c.visualY + groundLift, c.z)
        Matrix.rotateM(baseMat, 0, c.bodyYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(baseMat, 0, c.deathSideRollDeg * fallT, 0f, 0f, 1f)
        Matrix.rotateM(baseMat, 0, fallPitch, 1f, 0f, 0f)

        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.translateM(pelvisMat, 0, 0f, -crouch * 0.34f, 0f)
        Matrix.setIdentityM(upperMat, 0)
        Matrix.translateM(upperMat, 0, 0f, 0.86f - crouch * 0.34f, 0f)
        Matrix.rotateM(upperMat, 0, (if (c.deathFallBackward) -6f else 8f) * fallT, 1f, 0f, 0f)
        Matrix.translateM(upperMat, 0, 0f, -0.86f, 0f)
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, 0f, 1.425f, 0f)
        Matrix.rotateM(tmpMat, 0, (if (c.deathFallBackward) -10f else 12f) * fallT, 1f, 0f, 0f)
        Matrix.translateM(tmpMat, 0, 0f, -1.425f, 0f)
        Matrix.multiplyMM(headMat, 0, upperMat, 0, tmpMat, 0)

        when {
            c.team == Team.COUNTER_TERRORIST ->
                drawSmoothCounterTerrorist(c, timeSec, 0f, crouch, false, hurt, 0f, 0f, true, fallT, skinR, skinG, skinB, kneeRelax)
            c.archetype == CosplayArchetype.T_VELVET_REBEL ->
                drawSmoothMaleTerrorist(c, timeSec, 0f, crouch, false, hurt, 0f, 0f, true, fallT, skinR, skinG, skinB, kneeRelax)
            else ->
                drawBrightFemaleTerrorist(c, timeSec, 0f, crouch, false, hurt, 0f, 0f, true, fallT, skinR, skinG, skinB, kneeRelax)
        }
    }

    private fun computeLegAngles(
        legPhase: Float, move: Float, crouch: Float, airborne: Boolean, isLeft: Boolean, corpseKneeRelax: Float = 0f
    ): Triple<Float, Float, Float> {
        if (airborne) return if (isLeft) Triple(-28f, 48f, -16f) else Triple(-12f, 28f, -10f)
        val moveAmt = move.coerceIn(0f, 1f)
        val idleHip = if (isLeft) -16f else -12f
        val idleKnee = if (isLeft) 28f else 24f

        val walkHip = -12f + sin(legPhase) * 28f * moveAmt
        val swingLift = (sin(legPhase + 0.85f) + 1f) * 0.5f
        val walkKnee = 20f + swingLift * 36f * moveAmt

        val standHip = idleHip * (1f - moveAmt) + walkHip * moveAmt
        val standKnee = idleKnee * (1f - moveAmt) + walkKnee * moveAmt

        val crouchHip = if (isLeft) -62f else -18f
        val crouchKnee = if (isLeft) 68f else 88f
        val crouchAnkle = if (isLeft) -6f else -52f

        val hipSwing = standHip * (1f - crouch) + crouchHip * crouch
        val kneeBend = (standKnee * (1f - crouch) + crouchKnee * crouch + corpseKneeRelax).coerceIn(0f, 94f)
        val standAnkle = -(standHip + standKnee) * 0.92f
        val anklePitch = standAnkle * (1f - crouch) + crouchAnkle * crouch
        return Triple(hipSwing, kneeBend, anklePitch)
    }

    private fun drawSmoothCounterTerrorist(
        c: Combatant, timeSec: Float, move: Float, crouch: Float, airborne: Boolean, hurt: Boolean,
        shootPulse: Float, recoilKick: Float, isCorpse: Boolean, fallT: Float,
        skinR: Float, skinG: Float, skinB: Float, corpseKneeRelax: Float = 0f
    ) {
        val shade = when (c.archetype) {
            CosplayArchetype.CT_SWAT_CAPTAIN -> 1.00f
            CosplayArchetype.CT_CYBER_ENFORCER -> 1.08f
            else -> 0.92f
        }
        val navyR = if (hurt) 0.68f else 0.11f * shade
        val navyG = if (hurt) 0.24f else 0.17f * shade
        val navyB = if (hurt) 0.34f else 0.31f * shade
        val armorR = if (hurt) 0.56f else 0.09f
        val armorG = if (hurt) 0.18f else 0.10f
        val armorB = if (hurt) 0.20f else 0.12f
        val bootR = if (hurt) 0.50f else 0.10f
        val bootG = if (hurt) 0.18f else 0.10f
        val bootB = if (hurt) 0.20f else 0.11f

        for (side in floatArrayOf(-0.100f, 0.100f)) {
            val isRight = side < 0f
            val legPhase = if (isRight) c.walkCycle else (c.walkCycle + PI.toFloat())
            val (hipAngle, kneeAngle, ankleAngle) = computeLegAngles(legPhase, move, crouch, airborne, isRight, corpseKneeRelax)
            drawSmoothLeg(
                pelvisMat, side, 0.80f, hipAngle, kneeAngle, ankleAngle,
                thighScale = 0.146f, shinScale = 0.132f,
                thighR = navyR, thighG = navyG, thighB = navyB, thighTex = BodyVariant.TACTICAL_WEAVE,
                shinR = navyR, shinG = navyG, shinB = navyB, shinTex = BodyVariant.TACTICAL_WEAVE,
                bootR = bootR, bootG = bootG, bootB = bootB,
                showKneePad = true, padR = armorR, padG = armorG, padB = armorB,
                showCargoPocket = false, showHolster = isRight, holsterColor = Triple(armorR, armorG, armorB)
            )
        }

        // Smooth Pelvis & Tactical Belt
        drawShapeOn(pelvisMat, DynamicMeshShape.CYLINDER, 0f, 0.825f, 0f, 0.318f, 0.165f, 0.228f, navyR, navyG, navyB, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(pelvisMat, DynamicMeshShape.CYLINDER, 0f, 0.885f, 0f, 0.324f, 0.050f, 0.232f, armorR, armorG, armorB, bodyVariant = BodyVariant.MATTE_LEATHER)

        // Smooth Broad Torso + Contoured Black Kevlar Vest + Pouches + Rounded Backpack
        drawShapeOn(upperMat, DynamicMeshShape.CYLINDER, 0f, 0.990f, 0f, 0.295f, 0.215f, 0.212f, navyR, navyG, navyB, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(upperMat, DynamicMeshShape.TAPERED_DOWN, 0f, 1.215f, 0f, 0.395f, 0.325f, 0.244f, navyR, navyG, navyB, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(upperMat, DynamicMeshShape.BEVELED_BOX, 0f, 1.218f, 0.010f, 0.355f, 0.268f, 0.252f, armorR, armorG, armorB, bodyVariant = BodyVariant.MATTE_LEATHER)
        drawShapeOn(upperMat, DynamicMeshShape.BEVELED_BOX, -0.068f, 1.135f, 0.140f, 0.068f, 0.092f, 0.042f, armorR * 1.3f, armorG * 1.3f, armorB * 1.3f, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(upperMat, DynamicMeshShape.BEVELED_BOX, 0.068f, 1.135f, 0.140f, 0.068f, 0.092f, 0.042f, armorR * 1.3f, armorG * 1.3f, armorB * 1.3f, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        // Small Rounded Tactical Backpack on Upper Back
        drawShapeOn(upperMat, DynamicMeshShape.BEVELED_BOX, 0f, 1.215f, -0.155f, 0.215f, 0.235f, 0.105f, armorR * 1.35f, armorG * 1.45f, armorB * 1.65f, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawRotatedShapeOn(upperMat, DynamicMeshShape.CYLINDER, 0f, 1.348f, -0.148f, 0f, 0f, 90f, 0.072f, 0.195f, 0.072f, armorR * 1.2f, armorG * 1.3f, armorB * 1.5f, bodyVariant = BodyVariant.MATTE_LEATHER)
        drawShapeOn(upperMat, DynamicMeshShape.LIMB_CAPSULE, 0f, 1.400f, 0f, 0.118f, 0.190f, 0.118f, 0.10f, 0.11f, 0.14f, bodyVariant = BodyVariant.TACTICAL_WEAVE)

        // Smooth Head + Rounded Tactical Helmet + Reflective Blue Visor
        val fg = if (hurt) 0.55f else 1.0f
        drawShapeOn(headMat, DynamicMeshShape.HEAD_SPHERE, 0f, 1.525f, 0f, 0.168f, 0.228f, 0.190f, 1.0f, fg, fg, emissive = 0.03f, faceVariant = FaceVariant.CT_POLICE_MODEL)
        drawShapeOn(headMat, DynamicMeshShape.HEAD_SPHERE, 0f, 1.585f, -0.008f, 0.205f, 0.165f, 0.222f, navyR * 1.15f, navyG * 1.12f, navyB * 1.08f, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(headMat, DynamicMeshShape.CYLINDER, 0f, 1.548f, -0.010f, 0.208f, 0.030f, 0.224f, navyR * 0.9f, navyG * 0.9f, navyB * 0.9f, bodyVariant = BodyVariant.MATTE_LEATHER)
        drawRotatedShapeOn(
            headMat, DynamicMeshShape.ARMOR_PAD,
            0f, 1.542f, 0.095f, -4f, 0f, 0f,
            0.158f, 0.078f, 0.044f,
            if (hurt) 0.90f else 0.22f, if (hurt) 0.45f else 0.62f, if (hurt) 0.65f else 0.98f,
            emissive = 0.24f, specular = 0.92f
        )

        drawSmoothArmsAndGun(
            c, timeSec, move, shootPulse, recoilKick, isCorpse, fallT,
            upperArmR = navyR, upperArmG = navyG, upperArmB = navyB, upperArmTex = BodyVariant.TACTICAL_WEAVE,
            forearmR = navyR, forearmG = navyG, forearmB = navyB, forearmTex = BodyVariant.TACTICAL_WEAVE,
            gloveR = armorR, gloveG = armorG, gloveB = armorB,
            shoulderSpan = 0.210f, armThickness = 0.090f, showShoulderPads = true, padColor = Triple(armorR, armorG, armorB)
        )
    }

    /**
     * 2 Bright-Outfit Female Terrorist Models:
     * - T_CRIMSON_IDOL: Bright crisp white tactical medic/insurgent uniform, fitted mini-skirt, red beret, dark tights & combat boots
     * - T_NEON_KITTY: Bright pearl-cream & pastel-sky operative jacket, pleated skirt, crimson-ombre hair, light knee-high boots
     */
    private fun drawBrightFemaleTerrorist(
        c: Combatant, timeSec: Float, move: Float, crouch: Float, airborne: Boolean, hurt: Boolean,
        shootPulse: Float, recoilKick: Float, isCorpse: Boolean, fallT: Float,
        skinR: Float, skinG: Float, skinB: Float, corpseKneeRelax: Float = 0f
    ) {
        val isWhiteMedic = c.archetype == CosplayArchetype.T_CRIMSON_IDOL

        val topR = if (hurt) 0.98f else if (isWhiteMedic) 0.95f else 0.93f
        val topG = if (hurt) 0.50f else if (isWhiteMedic) 0.96f else 0.97f
        val topB = if (hurt) 0.50f else if (isWhiteMedic) 0.98f else 1.00f

        val skirtR = if (hurt) 0.96f else if (isWhiteMedic) 0.94f else 0.82f
        val skirtG = if (hurt) 0.48f else if (isWhiteMedic) 0.95f else 0.90f
        val skirtB = if (hurt) 0.52f else if (isWhiteMedic) 0.97f else 0.98f

        val thighR = if (hurt) 0.72f else if (isWhiteMedic) 0.22f else skinR
        val thighG = if (hurt) 0.34f else if (isWhiteMedic) 0.21f else skinG
        val thighB = if (hurt) 0.34f else if (isWhiteMedic) 0.24f else skinB
        val thighTex = if (isWhiteMedic) BodyVariant.TACTICAL_WEAVE else BodyVariant.SKIN_WARM

        val bootR = if (hurt) 0.75f else if (isWhiteMedic) 0.22f else 0.92f
        val bootG = if (hurt) 0.38f else if (isWhiteMedic) 0.20f else 0.90f
        val bootB = if (hurt) 0.38f else if (isWhiteMedic) 0.19f else 0.88f

        val rigR = if (hurt) 0.70f else if (isWhiteMedic) 0.26f else 0.72f
        val rigG = if (hurt) 0.32f else if (isWhiteMedic) 0.28f else 0.75f
        val rigB = if (hurt) 0.32f else if (isWhiteMedic) 0.24f else 0.80f

        // Smooth Feminine Legs (tights/skin + knee-high boots or combat boots)
        for (side in floatArrayOf(-0.088f, 0.088f)) {
            val isRight = side < 0f
            val legPhase = if (isRight) c.walkCycle else (c.walkCycle + PI.toFloat())
            val (hipAngle, kneeAngle, ankleAngle) = computeLegAngles(legPhase, move, crouch, airborne, isRight, corpseKneeRelax)
            drawSmoothLeg(
                pelvisMat, side, 0.80f, hipAngle, kneeAngle, ankleAngle,
                thighScale = 0.122f, shinScale = 0.104f,
                thighR = thighR, thighG = thighG, thighB = thighB, thighTex = thighTex,
                shinR = if (isWhiteMedic) thighR else bootR, shinG = if (isWhiteMedic) thighG else bootG, shinB = if (isWhiteMedic) thighB else bootB,
                shinTex = if (isWhiteMedic) thighTex else BodyVariant.MATTE_LEATHER,
                bootR = bootR, bootG = bootG, bootB = bootB,
                showKneePad = false, padR = rigR, padG = rigG, padB = rigB,
                showCargoPocket = false, showHolster = isWhiteMedic && isRight, holsterColor = Triple(rigR, rigG, rigB)
            )
        }

        // Sculpted Female Pelvis & Skirt + Tactical Utility Belt
        drawShapeOn(pelvisMat, DynamicMeshShape.SCULPTED_PELVIS, 0f, 0.825f, 0f, 0.305f, 0.170f, 0.230f, skirtR, skirtG, skirtB, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        val skirtShape = if (isWhiteMedic) DynamicMeshShape.FITTED_MINISKIRT else DynamicMeshShape.PLEATED_SKIRT
        drawShapeOn(pelvisMat, skirtShape, 0f, 0.765f, 0f, 0.340f, 0.295f, 0.295f, skirtR, skirtG, skirtB, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(pelvisMat, DynamicMeshShape.CYLINDER, 0f, 0.892f, 0f, 0.280f, 0.045f, 0.215f, rigR, rigG, rigB, bodyVariant = BodyVariant.MATTE_LEATHER)
        drawShapeOn(pelvisMat, DynamicMeshShape.BEVELED_BOX, 0.155f, 0.875f, 0.01f, 0.055f, 0.080f, 0.072f, rigR, rigG, rigB, bodyVariant = BodyVariant.MATTE_LEATHER)

        // Sculpted Female Upper Torso & Slim Hourglass Waist + Tactical Pouches
        drawShapeOn(upperMat, DynamicMeshShape.SCULPTED_MIDRIFF, 0f, 1.005f, 0f, 0.268f, 0.225f, 0.205f, topR, topG, topB, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(upperMat, DynamicMeshShape.SCULPTED_TORSO, 0f, 1.222f, 0f, 0.322f, 0.308f, 0.238f, topR, topG, topB, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(upperMat, DynamicMeshShape.BEVELED_BOX, -0.058f, 1.095f, 0.122f, 0.055f, 0.072f, 0.036f, rigR, rigG, rigB, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(upperMat, DynamicMeshShape.BEVELED_BOX, 0.058f, 1.095f, 0.122f, 0.055f, 0.072f, 0.036f, rigR, rigG, rigB, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(upperMat, DynamicMeshShape.LIMB_CAPSULE, 0f, 1.400f, 0f, 0.088f, 0.185f, 0.088f, skinR * 0.97f, skinG * 0.95f, skinB * 0.95f, bodyVariant = BodyVariant.SKIN_WARM)

        // Smooth Feminine Face + Hair + Red Beret / Headset
        val fg = if (hurt) 0.55f else 1.0f
        drawShapeOn(headMat, DynamicMeshShape.HEAD_SPHERE, 0f, 1.520f, 0f, 0.156f, 0.214f, 0.178f, 1.0f, fg, fg, emissive = 0.04f, faceVariant = FaceVariant.TERRORIST_FEMALE)
        val hairVar = if (isWhiteMedic) HairVariant.CHESTNUT_SILK else HairVariant.CRIMSON_OMBRE
        drawShapeOn(headMat, DynamicMeshShape.HEAD_SPHERE, 0f, 1.560f, -0.018f, 0.168f, 0.170f, 0.188f, 1.0f, fg, fg, hairVariant = hairVar)
        drawRotatedShapeOn(headMat, DynamicMeshShape.LIMB_CAPSULE, 0f, 1.470f, -0.095f, 18f, 0f, 0f, 0.096f, 0.235f, 0.068f, 1.0f, fg, fg, hairVariant = hairVar)

        if (isWhiteMedic) {
            // Iconic Crimson Beret Cap
            drawRotatedShapeOn(headMat, DynamicMeshShape.CYLINDER, 0.022f, 1.630f, -0.012f, -10f, 0f, -16f, 0.195f, 0.068f, 0.205f, 0.72f, 0.16f, 0.18f, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        } else {
            // Sleek White/Silver Hairband & Tactical Visor Sunglasses
            drawShapeOn(headMat, DynamicMeshShape.CYLINDER, 0f, 1.590f, -0.008f, 0.176f, 0.024f, 0.192f, 0.95f, 0.96f, 0.98f, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        }

        // Smooth Bare Forearms or Bright Sleeves Holding Gun Forward
        drawSmoothArmsAndGun(
            c, timeSec, move, shootPulse, recoilKick, isCorpse, fallT,
            upperArmR = topR, upperArmG = topG, upperArmB = topB, upperArmTex = BodyVariant.COSPLAY_CLOTH,
            forearmR = if (isWhiteMedic) skinR else topR, forearmG = if (isWhiteMedic) skinG else topG, forearmB = if (isWhiteMedic) skinB else topB,
            forearmTex = if (isWhiteMedic) BodyVariant.SKIN_WARM else BodyVariant.COSPLAY_CLOTH,
            gloveR = 0.20f, gloveG = 0.20f, gloveB = 0.22f,
            shoulderSpan = 0.174f, armThickness = 0.066f, showShoulderPads = false,
            redArmband = isWhiteMedic
        )
    }

    /**
     * 1 Smoothed Male Terrorist (T_VELVET_REBEL): Urban Grey-White Camo + Balaclava + Dark Sunglasses.
     */
    private fun drawSmoothMaleTerrorist(
        c: Combatant, timeSec: Float, move: Float, crouch: Float, airborne: Boolean, hurt: Boolean,
        shootPulse: Float, recoilKick: Float, isCorpse: Boolean, fallT: Float,
        skinR: Float, skinG: Float, skinB: Float, corpseKneeRelax: Float = 0f
    ) {
        val topR = if (hurt) 0.96f else 0.92f
        val topG = if (hurt) 0.48f else 0.94f
        val topB = if (hurt) 0.48f else 0.96f
        val pantsR = if (hurt) 0.68f else 0.24f
        val pantsG = if (hurt) 0.25f else 0.25f
        val pantsB = if (hurt) 0.25f else 0.28f
        val rigR = 0.14f; val rigG = 0.14f; val rigB = 0.16f

        for (side in floatArrayOf(-0.100f, 0.100f)) {
            val isRight = side < 0f
            val legPhase = if (isRight) c.walkCycle else (c.walkCycle + PI.toFloat())
            val (hipAngle, kneeAngle, ankleAngle) = computeLegAngles(legPhase, move, crouch, airborne, isRight, corpseKneeRelax)
            drawSmoothLeg(
                pelvisMat, side, 0.80f, hipAngle, kneeAngle, ankleAngle,
                thighScale = 0.156f, shinScale = 0.142f,
                thighR = pantsR, thighG = pantsG, thighB = pantsB, thighTex = BodyVariant.TACTICAL_WEAVE,
                shinR = pantsR, shinG = pantsG, shinB = pantsB, shinTex = BodyVariant.TACTICAL_WEAVE,
                bootR = 0.11f, bootG = 0.10f, bootB = 0.10f,
                showKneePad = false, padR = rigR, padG = rigG, padB = rigB,
                showCargoPocket = true, showHolster = false
            )
        }

        drawShapeOn(pelvisMat, DynamicMeshShape.CYLINDER, 0f, 0.825f, 0f, 0.328f, 0.165f, 0.232f, pantsR, pantsG, pantsB, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(pelvisMat, DynamicMeshShape.CYLINDER, 0f, 0.885f, 0f, 0.332f, 0.048f, 0.236f, rigR, rigG, rigB, bodyVariant = BodyVariant.MATTE_LEATHER)

        drawShapeOn(upperMat, DynamicMeshShape.CYLINDER, 0f, 0.990f, 0f, 0.300f, 0.215f, 0.214f, topR, topG, topB, bodyVariant = BodyVariant.URBAN_CAMO_GREY)
        drawShapeOn(upperMat, DynamicMeshShape.TAPERED_DOWN, 0f, 1.215f, 0f, 0.398f, 0.325f, 0.246f, topR, topG, topB, bodyVariant = BodyVariant.URBAN_CAMO_GREY)
        drawShapeOn(upperMat, DynamicMeshShape.BEVELED_BOX, 0.068f, 1.155f, 0.118f, 0.112f, 0.105f, 0.036f, rigR, rigG, rigB, bodyVariant = BodyVariant.TACTICAL_WEAVE)
        drawShapeOn(upperMat, DynamicMeshShape.LIMB_CAPSULE, 0f, 1.400f, 0f, 0.114f, 0.190f, 0.114f, 0.11f, 0.11f, 0.13f, bodyVariant = BodyVariant.TACTICAL_WEAVE)

        val fg = if (hurt) 0.55f else 1.0f
        drawShapeOn(headMat, DynamicMeshShape.HEAD_SPHERE, 0f, 1.525f, 0f, 0.168f, 0.228f, 0.190f, 1.0f, fg, fg, emissive = 0.03f, faceVariant = FaceVariant.TERRORIST_MASKED)
        drawShapeOn(headMat, DynamicMeshShape.BEVELED_BOX, -0.034f, 1.534f, 0.094f, 0.048f, 0.028f, 0.016f, 0.03f, 0.03f, 0.05f, emissive = 0.04f, specular = 0.72f)
        drawShapeOn(headMat, DynamicMeshShape.BEVELED_BOX, 0.034f, 1.534f, 0.094f, 0.048f, 0.028f, 0.016f, 0.03f, 0.03f, 0.05f, emissive = 0.04f, specular = 0.72f)

        drawSmoothArmsAndGun(
            c, timeSec, move, shootPulse, recoilKick, isCorpse, fallT,
            upperArmR = topR, upperArmG = topG, upperArmB = topB, upperArmTex = BodyVariant.URBAN_CAMO_GREY,
            forearmR = topR, forearmG = topG, forearmB = topB, forearmTex = BodyVariant.URBAN_CAMO_GREY,
            gloveR = 0.13f, gloveG = 0.13f, gloveB = 0.15f,
            shoulderSpan = 0.210f, armThickness = 0.090f, showShoulderPads = false
        )
    }

    private fun drawSmoothLeg(
        parentMat: FloatArray, hipX: Float, hipY: Float,
        hipAngle: Float, kneeAngle: Float, ankleAngle: Float,
        thighScale: Float, shinScale: Float,
        thighR: Float, thighG: Float, thighB: Float, thighTex: BodyVariant,
        shinR: Float, shinG: Float, shinB: Float, shinTex: BodyVariant,
        bootR: Float, bootG: Float, bootB: Float,
        showKneePad: Boolean, padR: Float, padG: Float, padB: Float,
        showCargoPocket: Boolean, showHolster: Boolean = false,
        holsterColor: Triple<Float, Float, Float> = Triple(0.10f, 0.10f, 0.12f)
    ) {
        Matrix.setIdentityM(limbMat, 0)
        Matrix.translateM(limbMat, 0, hipX, hipY, 0f)
        Matrix.rotateM(limbMat, 0, hipAngle, 1f, 0f, 0f)

        drawFromMatrix(parentMat, limbMat, DynamicMeshShape.SMOOTH_SPHERE, 0f, -0.01f, 0f, thighScale * 0.92f, 0.11f, thighScale * 0.92f, thighR, thighG, thighB, bodyVariant = thighTex)
        drawFromMatrix(parentMat, limbMat, DynamicMeshShape.LIMB_CAPSULE, 0f, -0.195f, 0f, thighScale, 0.415f, thighScale, thighR, thighG, thighB, bodyVariant = thighTex)

        if (showCargoPocket) {
            val sideSign = if (hipX >= 0f) 1f else -1f
            drawFromMatrix(parentMat, limbMat, DynamicMeshShape.BEVELED_BOX, sideSign * (thighScale * 0.44f), -0.195f, 0.004f, 0.034f, 0.122f, 0.084f, thighR * 0.88f, thighG * 0.88f, thighB * 0.88f, bodyVariant = thighTex)
        }
        if (showHolster) {
            val (hr, hg, hb) = holsterColor
            drawFromMatrix(parentMat, limbMat, DynamicMeshShape.BEVELED_BOX, -thighScale * 0.46f, -0.175f, 0.005f, 0.034f, 0.115f, 0.064f, hr, hg, hb, bodyVariant = BodyVariant.MATTE_LEATHER)
        }

        Matrix.translateM(limbMat, 0, 0f, -0.390f, 0f)
        Matrix.rotateM(limbMat, 0, kneeAngle, 1f, 0f, 0f)

        if (showKneePad) {
            drawFromMatrix(parentMat, limbMat, DynamicMeshShape.ARMOR_PAD, 0f, -0.008f, shinScale * 0.40f, shinScale * 0.78f, 0.100f, 0.052f, padR, padG, padB, bodyVariant = BodyVariant.MATTE_LEATHER)
        }
        drawFromMatrix(parentMat, limbMat, DynamicMeshShape.ANATOMICAL_CALF, 0f, -0.185f, 0f, shinScale, 0.400f, shinScale, shinR, shinG, shinB, bodyVariant = shinTex)

        Matrix.translateM(limbMat, 0, 0f, -0.370f, 0f)
        Matrix.rotateM(limbMat, 0, ankleAngle, 1f, 0f, 0f)
        drawFromMatrix(parentMat, limbMat, DynamicMeshShape.SCULPTED_SHOE, 0f, -0.025f, 0.042f, shinScale * 0.82f, 0.088f, 0.205f, bootR, bootG, bootB, bodyVariant = BodyVariant.MATTE_LEATHER)
    }

    private fun drawSmoothArmsAndGun(
        c: Combatant, timeSec: Float, move: Float, shootPulse: Float, recoilKick: Float,
        isCorpse: Boolean, fallT: Float,
        upperArmR: Float, upperArmG: Float, upperArmB: Float, upperArmTex: BodyVariant,
        forearmR: Float, forearmG: Float, forearmB: Float, forearmTex: BodyVariant,
        gloveR: Float, gloveG: Float, gloveB: Float,
        shoulderSpan: Float, armThickness: Float, showShoulderPads: Boolean,
        padColor: Triple<Float, Float, Float> = Triple(0.10f, 0.11f, 0.13f),
        redArmband: Boolean = false
    ) {
        drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, shoulderSpan, 1.295f, 0f, armThickness, armThickness, armThickness, upperArmR, upperArmG, upperArmB, bodyVariant = upperArmTex)
        drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, -shoulderSpan, 1.295f, 0f, armThickness, armThickness, armThickness, upperArmR, upperArmG, upperArmB, bodyVariant = upperArmTex)

        if (isCorpse) {
            val rElbowX = shoulderSpan + 0.04f + 0.10f * fallT; val rElbowY = 1.12f; val rElbowZ = 0.05f
            val rHandX = shoulderSpan + 0.09f + 0.18f * fallT; val rHandY = 0.96f + 0.08f * fallT; val rHandZ = 0.09f
            drawAngledCapsule(upperMat, shoulderSpan, 1.295f, 0f, rElbowX, rElbowY, rElbowZ, armThickness, upperArmR, upperArmG, upperArmB, upperArmTex)
            drawAngledCapsule(upperMat, rElbowX, rElbowY, rElbowZ, rHandX, rHandY, rHandZ, armThickness * 0.85f, forearmR, forearmG, forearmB, forearmTex)
            drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, rHandX, rHandY, rHandZ, 0.064f, 0.060f, 0.064f, gloveR, gloveG, gloveB, bodyVariant = BodyVariant.MATTE_LEATHER)

            val lElbowX = -shoulderSpan - 0.04f - 0.10f * fallT; val lElbowY = 1.12f; val lElbowZ = 0.04f
            val lHandX = -shoulderSpan - 0.09f - 0.18f * fallT; val lHandY = 0.97f + 0.08f * fallT; val lHandZ = 0.07f
            drawAngledCapsule(upperMat, -shoulderSpan, 1.295f, 0f, lElbowX, lElbowY, lElbowZ, armThickness, upperArmR, upperArmG, upperArmB, upperArmTex)
            drawAngledCapsule(upperMat, lElbowX, lElbowY, lElbowZ, lHandX, lHandY, lHandZ, armThickness * 0.85f, forearmR, forearmG, forearmB, forearmTex)
            drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, lHandX, lHandY, lHandZ, 0.064f, 0.060f, 0.064f, gloveR, gloveG, gloveB, bodyVariant = BodyVariant.MATTE_LEATHER)
            return
        }

        val wt = c.activeWeapon().type
        val aim = maxOf(c.aimBlend, shootPulse).coerceIn(0f, 1f)
        val walkSwayX = sin(c.walkCycle * 0.5f) * 0.014f * move
        val walkBobY = cos(c.walkCycle * 2f) * 0.014f * move + sin(timeSec * 2.3f + c.idlePhase) * 0.005f
        val recoilZ = -0.050f * recoilKick
        val recoilUpY = 0.018f * recoilKick
        val reloadDropY = if (c.reloadTimerSec > 0f) -0.08f + sin(c.reloadTimerSec * 6f) * 0.022f else 0f
        val shiftY = walkBobY + reloadDropY + recoilUpY

        val rElbowX = shoulderSpan + 0.02f + walkSwayX * 0.4f
        val rElbowY = (1.105f + 0.065f * aim) + shiftY * 0.6f
        val rElbowZ = 0.065f + 0.055f * aim
        val rHandX = (0.140f - 0.042f * aim) + walkSwayX
        val rHandY = (1.035f + 0.115f * aim) + shiftY
        val rHandZ = (0.245f + 0.070f * aim) + recoilZ

        drawAngledCapsule(upperMat, shoulderSpan, 1.295f, 0.01f, rElbowX, rElbowY, rElbowZ, armThickness, upperArmR, upperArmG, upperArmB, upperArmTex)
        drawAngledCapsule(upperMat, rElbowX, rElbowY, rElbowZ, rHandX, rHandY, rHandZ, armThickness * 0.84f, forearmR, forearmG, forearmB, forearmTex)
        drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, rHandX, rHandY, rHandZ, 0.062f, 0.058f, 0.066f, gloveR, gloveG, gloveB, bodyVariant = BodyVariant.MATTE_LEATHER)

        val lElbowX = -shoulderSpan - 0.01f + walkSwayX * 0.4f
        val lElbowY = (1.095f + 0.065f * aim) + shiftY * 0.6f
        val lElbowZ = 0.105f + 0.055f * aim
        val lHandX = (-0.010f + 0.042f * aim) + walkSwayX
        val lHandY = (1.045f + 0.110f * aim) + shiftY
        val lHandZ = (0.345f + 0.070f * aim) + recoilZ

        drawAngledCapsule(upperMat, -shoulderSpan, 1.295f, 0.01f, lElbowX, lElbowY, lElbowZ, armThickness, upperArmR, upperArmG, upperArmB, upperArmTex)
        drawAngledCapsule(upperMat, lElbowX, lElbowY, lElbowZ, lHandX, lHandY, lHandZ, armThickness * 0.82f, forearmR, forearmG, forearmB, forearmTex)
        drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, lHandX, lHandY, lHandZ, 0.062f, 0.058f, 0.066f, gloveR, gloveG, gloveB, bodyVariant = BodyVariant.MATTE_LEATHER)

        if (showShoulderPads) {
            val (pr, pg, pb) = padColor
            drawRotatedShapeOn(upperMat, DynamicMeshShape.ARMOR_PAD, shoulderSpan + 0.025f, 1.275f, 0f, 0f, 90f, 0f, 0.088f, 0.095f, 0.044f, pr, pg, pb, bodyVariant = BodyVariant.MATTE_LEATHER)
            drawRotatedShapeOn(upperMat, DynamicMeshShape.ARMOR_PAD, -shoulderSpan - 0.025f, 1.275f, 0f, 0f, -90f, 0f, 0.088f, 0.095f, 0.044f, pr, pg, pb, bodyVariant = BodyVariant.MATTE_LEATHER)
        }
        if (redArmband) {
            drawShapeOn(upperMat, DynamicMeshShape.CYLINDER, -shoulderSpan - 0.01f, 1.230f, 0.025f, armThickness * 1.08f, 0.048f, armThickness * 1.08f, 0.78f, 0.16f, 0.16f, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        }

        val gx = (rHandX + lHandX) * 0.5f + 0.012f
        val gy = (rHandY + lHandY) * 0.5f + 0.018f
        val gz = (rHandZ + lHandZ) * 0.5f + 0.045f
        val pitchDeg = 4f * (1f - aim) - recoilKick * 5.0f
        val yawDeg = -10f * (1f - aim)

        when (wt) {
            WeaponType.KNIFE -> {
                drawWeaponPart(upperMat, DynamicMeshShape.KNIFE_BLADE, rHandX, rHandY + 0.02f, rHandZ + 0.09f, -12f, 0f, 0.018f, 0.032f, 0.18f, 0.75f, 0.78f, 0.82f)
            }
            WeaponType.HE_GRENADE -> {
                drawWeaponPart(upperMat, DynamicMeshShape.SMOOTH_SPHERE, rHandX, rHandY + 0.02f, rHandZ + 0.04f, 0f, 0f, 0.080f, 0.100f, 0.080f, 0.24f, 0.36f, 0.20f)
            }
            WeaponType.SMOKE_GRENADE -> {
                drawWeaponPart(upperMat, DynamicMeshShape.CYLINDER, rHandX, rHandY + 0.02f, rHandZ + 0.04f, 0f, 0f, 0.070f, 0.130f, 0.070f, 0.42f, 0.48f, 0.54f)
            }
            WeaponType.AWP, WeaponType.SCOUT -> {
                val isScout = wt == WeaponType.SCOUT
                val bodyR = if (isScout) 0.28f else 0.18f
                val bodyG = if (isScout) 0.30f else 0.34f
                val bodyB = if (isScout) 0.33f else 0.18f
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, gx, gy, gz + 0.02f, pitchDeg, yawDeg, 0.050f, 0.078f, 0.48f, bodyR, bodyG, bodyB)
                drawWeaponPart(upperMat, DynamicMeshShape.CYLINDER, gx, gy + 0.01f, gz + 0.26f, pitchDeg + 90f, yawDeg, 0.026f, 0.36f, 0.026f, 0.16f, 0.17f, 0.20f)
                drawWeaponPart(upperMat, DynamicMeshShape.CYLINDER, gx, gy + 0.068f, gz + 0.02f, pitchDeg + 90f, yawDeg, 0.036f, 0.20f, 0.036f, 0.09f, 0.10f, 0.12f)
            }
            WeaponType.AK47, WeaponType.SG552 -> {
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, gx, gy, gz, pitchDeg, yawDeg, 0.050f, 0.080f, 0.42f, 0.14f, 0.14f, 0.16f)
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, gx, gy - 0.01f, gz + 0.11f, pitchDeg, yawDeg, 0.052f, 0.064f, 0.18f, 0.54f, 0.28f, 0.12f)
                drawWeaponPart(upperMat, DynamicMeshShape.CYLINDER, gx, gy + 0.01f, gz + 0.25f, pitchDeg + 90f, yawDeg, 0.024f, 0.22f, 0.024f, 0.17f, 0.18f, 0.20f)
            }
            WeaponType.TMP -> {
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, gx, gy, gz, pitchDeg, yawDeg, 0.044f, 0.068f, 0.22f, 0.17f, 0.19f, 0.18f)
                drawWeaponPart(upperMat, DynamicMeshShape.CYLINDER, gx, gy + 0.01f, gz + 0.20f, pitchDeg + 90f, yawDeg, 0.038f, 0.22f, 0.038f, 0.12f, 0.13f, 0.15f)
            }
            WeaponType.MAC10 -> {
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, rHandX, rHandY + 0.02f, rHandZ + 0.07f, pitchDeg, yawDeg * 0.4f, 0.044f, 0.068f, 0.22f, 0.18f, 0.20f, 0.23f)
                drawWeaponPart(upperMat, DynamicMeshShape.CYLINDER, rHandX, rHandY + 0.02f, rHandZ + 0.19f, pitchDeg + 90f, yawDeg * 0.4f, 0.024f, 0.12f, 0.024f, 0.20f, 0.22f, 0.25f)
            }
            WeaponType.ELITES -> {
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, rHandX, rHandY + 0.02f, rHandZ + 0.07f, pitchDeg, yawDeg * 0.3f, 0.034f, 0.056f, 0.21f, 0.22f, 0.25f, 0.29f)
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, lHandX, lHandY + 0.02f, lHandZ + 0.07f, pitchDeg, -yawDeg * 0.3f, 0.034f, 0.056f, 0.21f, 0.22f, 0.25f, 0.29f)
            }
            WeaponType.GLOCK18, WeaponType.USP45, WeaponType.DEAGLE, WeaponType.P228, WeaponType.FIVESEVEN -> {
                val pr = if (wt == WeaponType.DEAGLE) 0.72f else 0.20f
                val pg = if (wt == WeaponType.DEAGLE) 0.75f else 0.22f
                val pb = if (wt == WeaponType.DEAGLE) 0.80f else 0.26f
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, rHandX, rHandY + 0.02f, rHandZ + 0.07f, pitchDeg, yawDeg * 0.4f, 0.036f, 0.058f, 0.21f, pr, pg, pb)
            }
            else -> {
                drawWeaponPart(upperMat, DynamicMeshShape.BEVELED_BOX, gx, gy, gz, pitchDeg, yawDeg, 0.048f, 0.076f, 0.40f, 0.14f, 0.16f, 0.20f)
                drawWeaponPart(upperMat, DynamicMeshShape.CYLINDER, gx, gy + 0.01f, gz + 0.23f, pitchDeg + 90f, yawDeg, 0.024f, 0.20f, 0.024f, 0.18f, 0.20f, 0.23f)
            }
        }

        val showFlash = c.muzzleFlashTimer > 0f &&
            wt != WeaponType.HE_GRENADE &&
            wt != WeaponType.SMOKE_GRENADE &&
            wt != WeaponType.KNIFE &&
            wt != WeaponType.TMP &&
            !(c.activeWeapon().silenced && wt.hasSilencer)
        if (showFlash) {
            drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, gx, gy + 0.01f, gz + 0.39f, 0.18f, 0.18f, 0.22f, 1.0f, 0.80f, 0.24f, emissive = 1.0f)
        }
    }

    fun drawHostage(h: HostageEntity, timeSec: Float) {
        if (!h.alive || h.rescued) return
        val moving = h.followingPlayerId != null
        val move = if (moving) 0.9f else 0f
        val bobY = if (moving) ((1f - cos(h.walkCycle * 2f)) * 0.5f) * 0.030f else sin(timeSec * 2.1f + h.id) * 0.005f
        val wave = if (!moving) sin(timeSec * 2.4f + h.id) * 0.035f else sin(h.walkCycle) * 0.08f
        val skinR = 0.90f; val skinG = 0.74f; val skinB = 0.62f

        val shirtR: Float; val shirtG: Float; val shirtB: Float
        val tieR: Float; val tieG: Float; val tieB: Float
        val pantsR: Float; val pantsG: Float; val pantsB: Float
        when (h.id % 3) {
            0 -> { shirtR = 0.85f; shirtG = 0.80f; shirtB = 0.70f; tieR = 0.58f; tieG = 0.14f; tieB = 0.16f; pantsR = 0.22f; pantsG = 0.24f; pantsB = 0.28f }
            1 -> { shirtR = 0.88f; shirtG = 0.88f; shirtB = 0.86f; tieR = 0.14f; tieG = 0.26f; tieB = 0.48f; pantsR = 0.25f; pantsG = 0.22f; pantsB = 0.20f }
            else -> { shirtR = 0.76f; shirtG = 0.72f; shirtB = 0.62f; tieR = 0.18f; tieG = 0.36f; tieB = 0.22f; pantsR = 0.18f; pantsG = 0.20f; pantsB = 0.25f }
        }

        Matrix.setIdentityM(baseMat, 0)
        Matrix.translateM(baseMat, 0, h.x, h.y + bobY, h.z)
        Matrix.rotateM(baseMat, 0, h.yawDeg, 0f, 1f, 0f)
        Matrix.setIdentityM(pelvisMat, 0)
        Matrix.rotateM(pelvisMat, 0, sin(h.walkCycle) * 4.5f * move, 0f, 1f, 0f)
        Matrix.setIdentityM(upperMat, 0)
        Matrix.rotateM(upperMat, 0, 5f * move, 1f, 0f, 0f)
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, 0f, 1.425f, 0f)
        Matrix.rotateM(tmpMat, 0, sin(timeSec * 1.4f + h.id) * 7f, 0f, 1f, 0f)
        Matrix.translateM(tmpMat, 0, 0f, -1.425f, 0f)
        Matrix.multiplyMM(headMat, 0, upperMat, 0, tmpMat, 0)

        for (side in floatArrayOf(-0.094f, 0.094f)) {
            val isLeft = side < 0f
            val legPhase = if (isLeft) h.walkCycle else (h.walkCycle + PI.toFloat())
            val (hipAngle, kneeAngle, ankleAngle) = computeLegAngles(legPhase, move, 0f, false, isLeft)
            drawSmoothLeg(
                pelvisMat, side, 0.80f, hipAngle, kneeAngle, ankleAngle,
                thighScale = 0.128f, shinScale = 0.114f,
                thighR = pantsR, thighG = pantsG, thighB = pantsB, thighTex = BodyVariant.COSPLAY_CLOTH,
                shinR = pantsR, shinG = pantsG, shinB = pantsB, shinTex = BodyVariant.COSPLAY_CLOTH,
                bootR = 0.11f, bootG = 0.10f, bootB = 0.10f,
                showKneePad = false, padR = 0.1f, padG = 0.1f, padB = 0.1f, showCargoPocket = false
            )
        }

        drawShapeOn(pelvisMat, DynamicMeshShape.CYLINDER, 0f, 0.825f, 0f, 0.295f, 0.160f, 0.215f, pantsR, pantsG, pantsB, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(upperMat, DynamicMeshShape.CYLINDER, 0f, 0.990f, 0f, 0.280f, 0.215f, 0.200f, shirtR, shirtG, shirtB, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(upperMat, DynamicMeshShape.TAPERED_DOWN, 0f, 1.215f, 0f, 0.360f, 0.315f, 0.226f, shirtR, shirtG, shirtB, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(upperMat, DynamicMeshShape.TAPERED_UP, 0f, 1.200f, 0.108f, 0.036f, 0.235f, 0.016f, tieR, tieG, tieB, bodyVariant = BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(upperMat, DynamicMeshShape.LIMB_CAPSULE, 0f, 1.400f, 0f, 0.094f, 0.185f, 0.094f, skinR, skinG, skinB, bodyVariant = BodyVariant.SKIN_WARM)

        drawShapeOn(headMat, DynamicMeshShape.HEAD_SPHERE, 0f, 1.525f, 0f, 0.164f, 0.220f, 0.184f, 1f, 1f, 1f, emissive = 0.03f, faceVariant = FaceVariant.HOSTAGE)
        val hairVar = if (h.id % 2 == 0) HairVariant.CHESTNUT_SILK else HairVariant.SILKY_RAVEN
        drawShapeOn(headMat, DynamicMeshShape.HEAD_SPHERE, 0f, 1.565f, -0.016f, 0.172f, 0.155f, 0.190f, 1f, 1f, 1f, hairVariant = hairVar)

        val lElbowX = -0.21f; val lElbowY = 1.13f; val lElbowZ = 0.02f + wave * 0.35f
        val lHandX = -0.22f; val lHandY = 0.96f + wave * 0.45f; val lHandZ = 0.08f + wave * 0.55f
        drawAngledCapsule(upperMat, -0.185f, 1.290f, 0f, lElbowX, lElbowY, lElbowZ, 0.072f, shirtR, shirtG, shirtB, BodyVariant.COSPLAY_CLOTH)
        drawAngledCapsule(upperMat, lElbowX, lElbowY, lElbowZ, lHandX, lHandY, lHandZ, 0.062f, shirtR, shirtG, shirtB, BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, lHandX, lHandY, lHandZ, 0.056f, 0.056f, 0.056f, skinR, skinG, skinB, bodyVariant = BodyVariant.SKIN_WARM)

        val rElbowX = 0.21f; val rElbowY = 1.13f; val rElbowZ = 0.02f - wave * 0.35f
        val rHandX = 0.22f; val rHandY = 0.96f - wave * 0.45f; val rHandZ = 0.08f - wave * 0.55f
        drawAngledCapsule(upperMat, 0.185f, 1.290f, 0f, rElbowX, rElbowY, rElbowZ, 0.072f, shirtR, shirtG, shirtB, BodyVariant.COSPLAY_CLOTH)
        drawAngledCapsule(upperMat, rElbowX, rElbowY, rElbowZ, rHandX, rHandY, rHandZ, 0.062f, shirtR, shirtG, shirtB, BodyVariant.COSPLAY_CLOTH)
        drawShapeOn(upperMat, DynamicMeshShape.SMOOTH_SPHERE, rHandX, rHandY, rHandZ, 0.056f, 0.056f, 0.056f, skinR, skinG, skinB, bodyVariant = BodyVariant.SKIN_WARM)
    }

    private fun drawWeaponPart(
        parentMat: FloatArray, shape: DynamicMeshShape,
        x: Float, y: Float, z: Float, pitchDeg: Float, yawDeg: Float,
        sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float
    ) {
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, x, y, z)
        Matrix.rotateM(partMat, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(partMat, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(partMat, 0, sx, sy, sz)
        Matrix.multiplyMM(tmpMat, 0, parentMat, 0, partMat, 0)
        Matrix.multiplyMM(combinedMat, 0, baseMat, 0, tmpMat, 0)
        drawMeshFn(shape, combinedMat, r, g, b, 1f, 0f, 0f, null, null, null)
    }

    private fun drawAngledCapsule(
        parentMat: FloatArray, ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float,
        diam: Float, r: Float, g: Float, b: Float, bodyVariant: BodyVariant
    ) {
        val dx = bx - ax; val dy = by - ay; val dz = bz - az
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        val mx = (ax + bx) * 0.5f; val my = (ay + by) * 0.5f; val mz = (az + bz) * 0.5f
        val yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
        val horiz = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)
        val pitch = Math.toDegrees(atan2(horiz.toDouble(), dy.toDouble())).toFloat()

        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, mx, my, mz)
        Matrix.rotateM(partMat, 0, yaw, 0f, 1f, 0f)
        Matrix.rotateM(partMat, 0, pitch, 1f, 0f, 0f)
        Matrix.scaleM(partMat, 0, diam, len * 1.10f, diam)
        Matrix.multiplyMM(tmpMat, 0, parentMat, 0, partMat, 0)
        Matrix.multiplyMM(combinedMat, 0, baseMat, 0, tmpMat, 0)
        drawMeshFn(DynamicMeshShape.LIMB_CAPSULE, combinedMat, r, g, b, 1f, 0f, 0f, null, null, bodyVariant)
    }

    private fun drawRotatedShapeOn(
        parentMat: FloatArray, shape: DynamicMeshShape,
        ox: Float, oy: Float, oz: Float, pitchDeg: Float, yawDeg: Float, rollDeg: Float,
        sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float,
        emissive: Float = 0f, specular: Float = 0f,
        faceVariant: FaceVariant? = null, hairVariant: HairVariant? = null, bodyVariant: BodyVariant? = null
    ) {
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, ox, oy, oz)
        if (yawDeg != 0f) Matrix.rotateM(partMat, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(partMat, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(partMat, 0, rollDeg, 0f, 0f, 1f)
        Matrix.scaleM(partMat, 0, sx, sy, sz)
        Matrix.multiplyMM(tmpMat, 0, parentMat, 0, partMat, 0)
        Matrix.multiplyMM(combinedMat, 0, baseMat, 0, tmpMat, 0)
        drawMeshFn(shape, combinedMat, r, g, b, 1f, emissive, specular, faceVariant, hairVariant, bodyVariant)
    }

    private fun drawShapeOn(
        parentMat: FloatArray, shape: DynamicMeshShape,
        ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, emissive: Float = 0f, specular: Float = 0f,
        faceVariant: FaceVariant? = null, hairVariant: HairVariant? = null, bodyVariant: BodyVariant? = null
    ) {
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, ox, oy, oz)
        Matrix.scaleM(partMat, 0, sx, sy, sz)
        Matrix.multiplyMM(tmpMat, 0, parentMat, 0, partMat, 0)
        Matrix.multiplyMM(combinedMat, 0, baseMat, 0, tmpMat, 0)
        drawMeshFn(shape, combinedMat, r, g, b, 1f, emissive, specular, faceVariant, hairVariant, bodyVariant)
    }

    private fun drawFromMatrix(
        parentMat: FloatArray, localRoot: FloatArray, shape: DynamicMeshShape,
        ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, emissive: Float = 0f, bodyVariant: BodyVariant? = null
    ) {
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, ox, oy, oz)
        Matrix.scaleM(partMat, 0, sx, sy, sz)
        Matrix.multiplyMM(tmpMat, 0, localRoot, 0, partMat, 0)
        Matrix.multiplyMM(parentCombinedMat, 0, parentMat, 0, tmpMat, 0)
        Matrix.multiplyMM(combinedMat, 0, baseMat, 0, parentCombinedMat, 0)
        drawMeshFn(shape, combinedMat, r, g, b, 1f, emissive, 0f, null, null, bodyVariant)
    }
}
