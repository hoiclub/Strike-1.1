package com.example.game.render

import android.opengl.Matrix
import com.example.game.engine.Combatant
import com.example.game.model.WeaponInstance
import com.example.game.model.WeaponType
import kotlin.math.cos
import kotlin.math.sin

class WeaponViewModelRenderer(
    drawMeshFn: (
        shape: DynamicMeshShape,
        modelMatrix: FloatArray,
        r: Float, g: Float, b: Float, a: Float,
        emissive: Float,
        specular: Float,
        weaponTex: WeaponTexVariant?,
        bodyTex: BodyVariant?
    ) -> Unit
) {
    private val ctx = ViewModelDrawContext(drawMeshFn)

    fun drawViewModel(player: Combatant) {
        if (!player.alive) return

        val weapon = player.activeWeapon()
        if (player.scopeLevel > 0 && weapon.type.hasScope) return
        val isAds = player.scopeLevel > 0 && !weapon.type.hasScope && weapon.type != WeaponType.ELITES

        val move = player.moveBlend.coerceIn(0f, 1.15f)
        val idleBreath = sin(player.idlePhase + System.nanoTime() * 1e-9f * 2.2f) * 0.0024f * (1f - move * 0.6f)
        val bobX = sin(player.walkCycle * 0.5f) * 0.012f * move
        val bobY = (1f - cos(player.walkCycle * 2f)) * 0.0065f * move + idleBreath

        val kickZ = (player.recoilPitchOffset / 8f).coerceIn(0f, 1.2f) * 0.058f
        val kickPitch = player.recoilPitchOffset * 2.1f
        val walkRoll = sin(player.walkCycle * 0.5f) * 2.0f * move - player.strafeLeanDeg * 0.35f
        val reloadDrop = if (player.reloadTimerSec > 0f) -0.075f else 0f
        val reloadTilt = if (player.reloadTimerSec > 0f) {
            sin(player.reloadTimerSec * 5.2f) * 20f - 28f
        } else 0f

        // Compute normalized shot pulse for knife slash, pistol slide blowback, and shotgun pump
        val shotProgress = computeShotProgress(player, weapon)

        Matrix.setIdentityM(ctx.rootMat, 0)
        if (weapon.type == WeaponType.KNIFE) {
            val slashSweep = if (player.shootStanceTimer > 0f) {
                val p = (1f - (player.shootStanceTimer / 0.24f).coerceIn(0f, 1f))
                sin(p * Math.PI.toFloat())
            } else 0f
            Matrix.translateM(
                ctx.rootMat, 0,
                0.20f + bobX - slashSweep * 0.16f,
                -0.21f - bobY - slashSweep * 0.04f,
                -0.43f - slashSweep * 0.10f
            )
            Matrix.rotateM(ctx.rootMat, 0, kickPitch * 0.6f - slashSweep * 24f, 1f, 0f, 0f)
            Matrix.rotateM(ctx.rootMat, 0, -6f + slashSweep * 58f, 0f, 1f, 0f)
            Matrix.rotateM(ctx.rootMat, 0, walkRoll + slashSweep * 38f, 0f, 0f, 1f)
        } else if (isAds) {
            Matrix.translateM(
                ctx.rootMat, 0,
                0.065f + bobX * 0.3f,
                -0.155f - bobY * 0.3f + reloadDrop,
                -0.37f + kickZ * 0.65f
            )
            Matrix.rotateM(ctx.rootMat, 0, kickPitch * 0.7f + reloadTilt, 1f, 0f, 0f)
            Matrix.rotateM(ctx.rootMat, 0, -1.0f, 0f, 1f, 0f)
            Matrix.rotateM(ctx.rootMat, 0, walkRoll * 0.35f, 0f, 0f, 1f)
        } else {
            Matrix.translateM(
                ctx.rootMat, 0,
                0.21f + bobX,
                -0.20f - bobY + reloadDrop,
                -0.45f + kickZ
            )
            Matrix.rotateM(ctx.rootMat, 0, kickPitch + reloadTilt, 1f, 0f, 0f)
            Matrix.rotateM(ctx.rootMat, 0, -3.8f, 0f, 1f, 0f)
            Matrix.rotateM(ctx.rootMat, 0, walkRoll, 0f, 0f, 1f)
        }

        when (weapon.type) {
            WeaponType.KNIFE -> drawCombatKnife(player)
            WeaponType.HE_GRENADE -> drawHeGrenade(player)
            WeaponType.SMOKE_GRENADE -> drawSmokeGrenade(player)
            WeaponType.ELITES -> drawDualElites(player, weapon, shotProgress)
            WeaponType.GLOCK18, WeaponType.USP45, WeaponType.P228, WeaponType.DEAGLE, WeaponType.FIVESEVEN ->
                drawPistol(player, weapon, shotProgress)
            else -> ViewModelRifleGeometry.drawWeapon(ctx, player, weapon, shotProgress)
        }

        if (player.muzzleFlashTimer > 0f &&
            weapon.type != WeaponType.KNIFE &&
            weapon.type != WeaponType.HE_GRENADE &&
            weapon.type != WeaponType.SMOKE_GRENADE &&
            weapon.type != WeaponType.TMP &&
            !(weapon.silenced && weapon.type.hasSilencer)
        ) {
            drawMuzzleFlash(weapon.type, (player.muzzleFlashTimer / 0.06f).coerceIn(0.25f, 1.0f), weapon.clipAmmo)
        }
    }

    private fun computeShotProgress(player: Combatant, weapon: WeaponInstance): Float {
        val cycle = (60f / weapon.type.fireRateRpm.coerceAtLeast(30f)).coerceAtLeast(0.08f)
        if (player.fireCooldownSec <= 0f) return 0f
        return (1f - (player.fireCooldownSec / cycle)).coerceIn(0f, 1f)
    }

    private fun drawCombatKnife(player: Combatant) {
        val skinR = 0.94f; val skinG = 0.77f; val skinB = 0.67f
        val (gloveR, gloveG, gloveB) = ctx.teamGloveColor(player.team)
        val (cuffR, cuffG, cuffB) = ctx.teamSleeveColor(player.team)

        // Sculpted Bowie clip-point blade extending forward (-Z) with razor grind & spine serrations
        ctx.drawPart(
            DynamicMeshShape.KNIFE_BLADE,
            0.008f, 0.020f, -0.145f,
            0.011f, 0.044f, 0.220f,
            0.84f, 0.87f, 0.92f,
            rx = 6f, rz = -12f,
            specular = 0.82f, weaponTex = WeaponTexVariant.BRUSHED_STEEL
        )
        // Fuller groove accent + sawback serration teeth along spine near hilt
        ctx.drawPart(
            DynamicMeshShape.UNIT_CUBE,
            0.005f, 0.025f, -0.095f,
            0.012f, 0.006f, 0.095f,
            0.52f, 0.56f, 0.62f,
            rx = 6f, rz = -12f,
            specular = 0.60f, weaponTex = WeaponTexVariant.GUNMETAL
        )
        for (i in 0 until 4) {
            ctx.drawPart(
                DynamicMeshShape.UNIT_CUBE,
                0.011f, 0.036f + i * 0.001f, -0.052f - i * 0.014f,
                0.007f, 0.008f, 0.006f,
                0.76f, 0.80f, 0.86f,
                rx = 6f, rz = -12f,
                specular = 0.75f, weaponTex = WeaponTexVariant.BRUSHED_STEEL
            )
        }
        // Steel crossguard + ribbed rubberized handle + heavy metal pommel
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            0.008f, 0.014f, -0.032f,
            0.022f, 0.056f, 0.014f,
            0.22f, 0.24f, 0.28f,
            rx = 6f, rz = -12f,
            specular = 0.58f
        )
        ctx.drawCylinderZ(
            0.008f, 0.006f, 0.034f,
            0.030f, 0.120f,
            0.13f, 0.14f, 0.16f,
            specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE, rxExtra = 6f
        )
        for (i in 0 until 3) {
            ctx.drawCylinderZ(
                0.008f, 0.004f + i * 0.002f, 0.004f + i * 0.026f,
                0.033f, 0.008f,
                0.09f, 0.10f, 0.11f,
                specular = 0.15f, weaponTex = WeaponTexVariant.POLYMER_MATTE, rxExtra = 6f
            )
        }
        ctx.drawCylinderZ(
            0.008f, -0.002f, 0.096f,
            0.033f, 0.018f,
            0.26f, 0.28f, 0.32f,
            specular = 0.60f, rxExtra = 6f
        )

        // Articulated knife forearm + gloved grip palm + curled bare fingers
        ctx.drawSegment(
            DynamicMeshShape.LIMB_CAPSULE,
            0.14f, -0.22f, 0.24f,
            0.028f, -0.012f, 0.088f,
            0.056f, 0.052f,
            skinR, skinG, skinB,
            specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
        )
        ctx.drawSegment(
            DynamicMeshShape.CYLINDER,
            0.14f, -0.22f, 0.24f,
            0.105f, -0.155f, 0.195f,
            0.060f, 0.056f,
            cuffR, cuffG, cuffB,
            specular = 0.05f, bodyTex = BodyVariant.TACTICAL_WEAVE
        )
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            0.024f, 0.006f, 0.032f,
            0.038f, 0.046f, 0.072f,
            gloveR, gloveG, gloveB,
            rx = 6f, ry = 12f,
            specular = 0.18f, weaponTex = null, bodyTex = BodyVariant.MATTE_LEATHER
        )
        for (i in 0 until 4) {
            val fz = 0.004f + i * 0.017f
            ctx.drawSegment(
                DynamicMeshShape.LIMB_CAPSULE,
                0.024f, 0.024f, fz,
                -0.010f, 0.018f, fz,
                0.014f, 0.014f,
                skinR, skinG, skinB,
                specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
            )
            ctx.drawSegment(
                DynamicMeshShape.LIMB_CAPSULE,
                -0.010f, 0.018f, fz,
                -0.006f, -0.008f, fz,
                0.012f, 0.012f,
                skinR, skinG, skinB,
                specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
            )
        }
        ctx.drawSegment(
            DynamicMeshShape.LIMB_CAPSULE,
            0.016f, 0.024f, 0.018f,
            0.006f, 0.032f, -0.024f,
            0.015f, 0.015f,
            skinR, skinG, skinB,
            specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
        )
    }

    private fun drawHeGrenade(player: Combatant) {
        // Olive pineapple-ribbed fragmentation grenade + brass fuze & safety spoon & ring
        ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, -0.015f, 0.032f, 0.005f, 0.086f, 0.106f, 0.086f, 0.24f, 0.36f, 0.20f, specular = 0.28f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        for (row in -1..1) {
            ctx.drawCylinderZ(-0.015f, 0.032f + row * 0.022f, 0.005f, 0.088f - kotlin.math.abs(row) * 0.008f, 0.008f, 0.16f, 0.24f, 0.13f, specular = 0.22f, rxExtra = 90f)
        }
        ctx.drawCylinderZ(-0.015f, 0.094f, 0.005f, 0.032f, 0.030f, 0.72f, 0.70f, 0.52f, specular = 0.62f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, rxExtra = 90f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, -0.044f, 0.072f, 0.005f, 0.012f, 0.068f, 0.018f, 0.32f, 0.38f, 0.28f, rz = 16f, specular = 0.45f)
        ctx.drawCylinderZ(0.002f, 0.100f, 0.010f, 0.024f, 0.005f, 0.90f, 0.76f, 0.30f, specular = 0.72f, weaponTex = WeaponTexVariant.BRASS_AMMO)

        ctx.drawRightTriggerHand(player.team, -0.012f, 0.014f, 0.010f, -0.024f, 0.050f, -0.012f)
    }

    private fun drawSmokeGrenade(player: Combatant) {
        // M18 cylindrical smoke canister + cyan band + metal top fuze & safety lever
        ctx.drawCylinderZ(-0.015f, 0.036f, 0.005f, 0.068f, 0.135f, 0.46f, 0.51f, 0.56f, specular = 0.44f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, rxExtra = 90f)
        ctx.drawCylinderZ(-0.015f, 0.060f, 0.005f, 0.071f, 0.024f, 0.20f, 0.80f, 0.94f, specular = 0.30f, emissive = 0.15f, rxExtra = 90f)
        ctx.drawCylinderZ(-0.015f, 0.112f, 0.005f, 0.034f, 0.026f, 0.76f, 0.80f, 0.84f, specular = 0.65f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, rxExtra = 90f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, -0.044f, 0.082f, 0.005f, 0.012f, 0.072f, 0.018f, 0.58f, 0.62f, 0.68f, rz = 12f, specular = 0.52f)
        ctx.drawCylinderZ(0.004f, 0.116f, 0.010f, 0.024f, 0.005f, 0.90f, 0.76f, 0.30f, specular = 0.72f, weaponTex = WeaponTexVariant.BRASS_AMMO)

        ctx.drawRightTriggerHand(player.team, -0.012f, 0.012f, 0.010f, -0.024f, 0.048f, -0.012f)
    }

    private fun drawPistol(player: Combatant, weapon: WeaponInstance, shotProgress: Float) {
        // Blowback slide animation: snaps backward sharply after firing, then returns forward
        val slideBack = if (shotProgress > 0f && shotProgress < 0.75f) {
            sin((shotProgress / 0.75f) * Math.PI.toFloat()) * 0.046f
        } else 0f

        val isDeagle = weapon.type == WeaponType.DEAGLE
        val isUsp = weapon.type == WeaponType.USP45
        val isFiveSeven = weapon.type == WeaponType.FIVESEVEN
        val slideLen = when {
            isDeagle -> 0.27f
            isFiveSeven -> 0.24f
            else -> 0.23f
        }
        val slideWidth = if (isDeagle) 0.042f else 0.034f
        val slideHeight = if (isDeagle) 0.036f else 0.028f

        val (slideR, slideG, slideB) = when {
            isDeagle -> Triple(0.76f, 0.79f, 0.84f)
            isFiveSeven -> Triple(0.32f, 0.35f, 0.39f)
            weapon.type == WeaponType.P228 -> Triple(0.24f, 0.26f, 0.30f)
            else -> Triple(0.17f, 0.19f, 0.22f)
        }
        val slideTex = if (isDeagle) WeaponTexVariant.BRUSHED_STEEL else WeaponTexVariant.GUNMETAL
        val slideSpec = if (isDeagle) 0.80f else 0.52f

        // Lower polymer/alloy pistol frame + under-barrel Picatinny rail
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            0f, -0.008f, -0.03f,
            slideWidth * 0.94f, 0.022f, slideLen * 0.92f,
            if (isDeagle) 0.62f else 0.12f,
            if (isDeagle) 0.65f else 0.13f,
            if (isDeagle) 0.70f else 0.15f,
            specular = if (isDeagle) 0.70f else 0.24f,
            weaponTex = if (isDeagle) WeaponTexVariant.BRUSHED_STEEL else WeaponTexVariant.POLYMER_MATTE
        )
        // Angled stippled pistol grip + magazine floorplate
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            0f, -0.056f, 0.048f,
            slideWidth * 0.90f, 0.088f, 0.046f,
            0.12f, 0.13f, 0.15f,
            rx = -17f,
            specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE
        )
        ctx.drawPart(
            DynamicMeshShape.UNIT_CUBE,
            0f, -0.100f, 0.062f,
            slideWidth * 0.96f, 0.012f, 0.050f,
            0.16f, 0.18f, 0.21f,
            rx = -17f,
            specular = 0.35f
        )
        // Trigger guard loop + curved steel trigger
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, -0.034f, 0.006f, 0.012f, 0.006f, 0.044f, 0.14f, 0.15f, 0.17f, specular = 0.32f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, -0.022f, -0.014f, 0.012f, 0.026f, 0.007f, 0.14f, 0.15f, 0.17f, specular = 0.32f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, -0.020f, 0.008f, 0.006f, 0.018f, 0.008f, 0.68f, 0.72f, 0.78f, rx = 20f, specular = 0.68f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)

        // Beveled blowback slide + ejection port + tritium 3-dot iron sights
        val slideZ = -0.032f + slideBack
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            0f, 0.016f, slideZ,
            slideWidth, slideHeight, slideLen,
            slideR, slideG, slideB,
            specular = slideSpec, weaponTex = slideTex
        )
        // Exposed barrel/chamber in ejection port (visible especially when slide cycles back)
        ctx.drawPart(
            DynamicMeshShape.UNIT_CUBE,
            -0.004f, 0.024f, -0.015f,
            slideWidth * 0.68f, 0.018f, 0.046f,
            0.70f, 0.74f, 0.80f,
            specular = 0.75f, weaponTex = WeaponTexVariant.BRUSHED_STEEL
        )
        // Dark hollow muzzle bore + inner barrel
        ctx.drawCylinderZ(0f, 0.014f, -0.032f - slideLen * 0.50f, 0.014f, 0.020f, 0.05f, 0.05f, 0.06f, specular = 0.10f)
        // Rear notched U-sight with dual glowing tritium dots + bright front blade sight
        val rearZ = slideZ + slideLen * 0.44f
        val frontZ = slideZ - slideLen * 0.45f
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, -0.010f, 0.033f, rearZ, 0.008f, 0.009f, 0.014f, 0.14f, 0.16f, 0.18f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0.010f, 0.033f, rearZ, 0.008f, 0.009f, 0.014f, 0.14f, 0.16f, 0.18f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, -0.010f, 0.034f, rearZ + 0.006f, 0.0038f, 0.0038f, 0.0038f, 0.25f, 0.96f, 0.42f, emissive = 0.65f)
        ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, 0.010f, 0.034f, rearZ + 0.006f, 0.0038f, 0.0038f, 0.0038f, 0.25f, 0.96f, 0.42f, emissive = 0.65f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.034f, frontZ, 0.006f, 0.010f, 0.014f, 0.16f, 0.18f, 0.20f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, 0f, 0.035f, frontZ + 0.006f, 0.0044f, 0.0044f, 0.0044f, 0.35f, 1.0f, 0.48f, emissive = 0.78f)

        // Optional ribbed USP .45 tactical suppressor
        if (isUsp && weapon.silenced) {
            ctx.drawCylinderZ(0f, 0.014f, -0.225f, 0.034f, 0.165f, 0.10f, 0.11f, 0.13f, specular = 0.38f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
            ctx.drawCylinderZ(0f, 0.014f, -0.155f, 0.036f, 0.018f, 0.22f, 0.24f, 0.28f, specular = 0.52f)
        }

        // Right firing hand + crisp left support hand cupping pistol base
        ctx.drawRightTriggerHand(player.team, 0f, -0.044f, 0.052f, 0f, -0.020f, 0.008f)
        ctx.drawLeftSupportHand(player.team, -0.006f, -0.058f, 0.048f, armOriginX = -0.32f, armOriginY = -0.24f, armOriginZ = 0.20f, isVerticalGrip = true)
    }

    private fun drawDualElites(player: Combatant, weapon: WeaponInstance, shotProgress: Float) {
        val leftActive = (weapon.clipAmmo % 2) == 1
        val blowback = if (shotProgress > 0f && shotProgress < 0.75f) {
            sin((shotProgress / 0.75f) * Math.PI.toFloat()) * 0.042f
        } else 0f

        // Right & Left Beretta 92F pistols held symmetrically
        for (side in floatArrayOf(-0.40f, 0.02f)) {
            val isLeftGun = side < -0.1f
            val slideBack = if ((isLeftGun && leftActive) || (!isLeftGun && !leftActive)) blowback else 0f
            val rotY = if (isLeftGun) -7f else 5f
            val ox = side

            // Frame + grip + trigger guard
            ctx.drawPart(DynamicMeshShape.BEVELED_BOX, ox, -0.008f, -0.03f, 0.032f, 0.020f, 0.21f, 0.16f, 0.18f, 0.21f, ry = rotY, specular = 0.40f)
            ctx.drawPart(DynamicMeshShape.BEVELED_BOX, ox, -0.054f, 0.048f, 0.030f, 0.084f, 0.044f, 0.12f, 0.13f, 0.15f, rx = -17f, ry = rotY, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
            ctx.drawPart(DynamicMeshShape.UNIT_CUBE, ox, -0.032f, 0.006f, 0.011f, 0.006f, 0.040f, 0.16f, 0.18f, 0.21f, ry = rotY, specular = 0.34f)
            // Classic open-top Beretta slide + stainless exposed barrel
            val slideZ = -0.032f + slideBack
            ctx.drawPart(DynamicMeshShape.BEVELED_BOX, ox, 0.014f, slideZ, 0.034f, 0.026f, 0.22f, 0.21f, 0.24f, 0.28f, ry = rotY, specular = 0.62f, weaponTex = WeaponTexVariant.GUNMETAL)
            ctx.drawCylinderZ(ox, 0.016f, -0.095f, 0.017f, 0.13f, 0.72f, 0.76f, 0.82f, specular = 0.78f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, ryExtra = rotY)
            // Sights
            ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, ox, 0.030f, slideZ - 0.098f, 0.004f, 0.004f, 0.004f, 0.95f, 0.90f, 0.40f, emissive = 0.55f)
        }

        // Right hand on right Beretta, left hand gripping left Beretta
        ctx.drawRightTriggerHand(player.team, 0.02f, -0.044f, 0.052f, 0.02f, -0.020f, 0.008f)
        ctx.drawLeftSupportHand(player.team, -0.40f, -0.044f, 0.052f, armOriginX = -0.54f, armOriginY = -0.24f, armOriginZ = 0.22f, isVerticalGrip = true)
    }

    private fun drawMuzzleFlash(type: WeaponType, intensity: Float, clipAmmo: Int) {
        val flashZ = when (type) {
            WeaponType.GLOCK18, WeaponType.USP45, WeaponType.P228, WeaponType.FIVESEVEN -> -0.18f
            WeaponType.ELITES -> -0.19f
            WeaponType.DEAGLE -> -0.21f
            WeaponType.MAC10 -> -0.34f
            WeaponType.P90 -> -0.36f
            WeaponType.UMP45 -> -0.40f
            WeaponType.MP5_NAVY -> -0.44f
            WeaponType.M3_SHOTGUN, WeaponType.XM1014 -> -0.60f
            WeaponType.GALIL, WeaponType.FAMAS -> -0.54f
            WeaponType.AK47, WeaponType.M4A1, WeaponType.M249 -> -0.58f
            WeaponType.SCOUT -> -0.68f
            WeaponType.AWP -> -0.73f
            else -> -0.46f
        }
        val flashX = if (type == WeaponType.ELITES) {
            if ((clipAmmo % 2) == 0) -0.40f else 0.02f
        } else 0f
        val flashY = when (type) {
            WeaponType.M3_SHOTGUN, WeaponType.XM1014, WeaponType.AWP, WeaponType.SCOUT -> 0.022f
            WeaponType.M249 -> 0.012f
            else -> 0.008f
        }
        val scale = when (type) {
            WeaponType.AWP, WeaponType.M3_SHOTGUN, WeaponType.XM1014 -> 1.25f
            WeaponType.SCOUT -> 1.12f
            WeaponType.GLOCK18, WeaponType.USP45, WeaponType.P228, WeaponType.FIVESEVEN, WeaponType.ELITES -> 0.72f
            else -> 1.0f
        } * intensity

        // Glowing white-gold core + 3 intersecting starburst spikes (no solid yellow ball!)
        ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, flashX, flashY, flashZ, 0.040f * scale, 0.040f * scale, 0.055f * scale, 1.0f, 0.96f, 0.80f, emissive = 1.0f, specular = 0f, weaponTex = null)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, flashX, flashY, flashZ - 0.025f * scale, 0.018f * scale, 0.145f * scale, 0.036f * scale, 1.0f, 0.82f, 0.30f, rz = 12f, emissive = 1.0f, specular = 0f, weaponTex = null)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, flashX, flashY, flashZ - 0.025f * scale, 0.145f * scale, 0.018f * scale, 0.036f * scale, 1.0f, 0.78f, 0.25f, rz = 22f, emissive = 1.0f, specular = 0f, weaponTex = null)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, flashX, flashY, flashZ - 0.045f * scale, 0.024f * scale, 0.024f * scale, 0.130f * scale, 1.0f, 0.86f, 0.38f, emissive = 1.0f, specular = 0f, weaponTex = null)
    }
}
