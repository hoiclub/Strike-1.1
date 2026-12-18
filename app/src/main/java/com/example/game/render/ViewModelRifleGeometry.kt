package com.example.game.render

import com.example.game.engine.Combatant
import com.example.game.model.WeaponInstance
import com.example.game.model.WeaponType

internal object ViewModelRifleGeometry {

    fun drawWeapon(
        ctx: ViewModelDrawContext,
        player: Combatant,
        weapon: WeaponInstance,
        shotProgress: Float
    ) {
        when (weapon.type) {
            WeaponType.M3_SHOTGUN -> drawM3Shotgun(ctx, player, shotProgress)
            WeaponType.XM1014 -> drawXm1014(ctx, player)
            WeaponType.TMP -> drawTmp(ctx, player)
            WeaponType.MAC10 -> drawMac10(ctx, player)
            WeaponType.MP5_NAVY -> drawMp5Navy(ctx, player)
            WeaponType.UMP45 -> drawUmp45(ctx, player)
            WeaponType.P90 -> drawP90(ctx, player)
            WeaponType.GALIL -> drawGalil(ctx, player)
            WeaponType.FAMAS -> drawFamas(ctx, player)
            WeaponType.AK47 -> drawAk47(ctx, player)
            WeaponType.M4A1 -> drawM4A1(ctx, player, weapon.silenced)
            WeaponType.SG552 -> drawSg552(ctx, player)
            WeaponType.AUG -> drawAug(ctx, player)
            WeaponType.SCOUT -> drawScout(ctx, player)
            WeaponType.AWP -> drawAwp(ctx, player)
            WeaponType.M249 -> drawM249(ctx, player)
            else -> Unit
        }
    }

    private fun drawM3Shotgun(ctx: ViewModelDrawContext, player: Combatant, shotProgress: Float) {
        // Pump-action backward/forward cycle after firing
        val pumpBack = if (shotProgress in 0.15f..0.85f) {
            kotlin.math.sin(((shotProgress - 0.15f) / 0.70f) * Math.PI.toFloat()) * 0.085f
        } else 0f

        // Matte polymer buttstock wrist & grip
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.022f, 0.18f, 0.036f, 0.056f, 0.18f, 0.13f, 0.14f, 0.16f, rx = 10f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.105f, 0.030f, 0.088f, 0.044f, 0.12f, 0.13f, 0.15f, rx = -24f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Receiver (parkerized steel) + silver ejection port + bolt carrier
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, 0.01f, 0.044f, 0.064f, 0.24f, 0.18f, 0.20f, 0.23f, specular = 0.45f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, -0.020f, 0.012f, -0.01f, 0.008f, 0.020f, 0.075f, 0.72f, 0.75f, 0.80f, specular = 0.70f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)
        // Red 12-gauge side-saddle shells on receiver side
        for (i in 0 until 4) {
            val sz = 0.045f - i * 0.026f
            ctx.drawCylinderZ(-0.025f, 0.002f, sz, 0.013f, 0.040f, 0.74f, 0.14f, 0.14f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE, rxExtra = 90f)
            ctx.drawCylinderZ(-0.025f, -0.016f, sz, 0.0135f, 0.012f, 0.88f, 0.72f, 0.28f, specular = 0.60f, weaponTex = WeaponTexVariant.BRASS_AMMO, rxExtra = 90f)
        }
        // Long steel barrel + under-barrel magazine tube + clamp + front brass bead
        ctx.drawCylinderZ(0f, 0.020f, -0.34f, 0.024f, 0.48f, 0.20f, 0.22f, 0.25f, specular = 0.52f)
        ctx.drawCylinderZ(0f, -0.006f, -0.30f, 0.022f, 0.40f, 0.17f, 0.19f, 0.22f, specular = 0.46f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.006f, -0.47f, 0.028f, 0.042f, 0.018f, 0.16f, 0.18f, 0.20f, specular = 0.40f)
        ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, 0f, 0.036f, -0.56f, 0.009f, 0.009f, 0.009f, 0.96f, 0.82f, 0.24f, emissive = 0.35f, specular = 0.65f, weaponTex = WeaponTexVariant.BRASS_AMMO)
        // Ribbed tactical pump forend
        val pumpZ = -0.24f + pumpBack
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.010f, pumpZ, 0.044f, 0.042f, 0.16f, 0.13f, 0.14f, 0.16f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        for (i in 0 until 4) {
            ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, -0.010f, pumpZ + 0.05f - i * 0.032f, 0.047f, 0.044f, 0.010f, 0.08f, 0.09f, 0.10f, specular = 0.12f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        }
        // Trigger guard
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, -0.042f, 0.055f, 0.014f, 0.022f, 0.042f, 0.14f, 0.15f, 0.17f, specular = 0.30f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.052f, 0.105f, 0f, -0.038f, 0.058f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.014f, pumpZ)
    }

    private fun drawXm1014(ctx: ViewModelDrawContext, player: Combatant) {
        // Collapsible tactical stock + pistol grip
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.018f, 0.19f, 0.036f, 0.050f, 0.18f, 0.14f, 0.15f, 0.17f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.070f, 0.11f, 0.030f, 0.090f, 0.042f, 0.12f, 0.13f, 0.15f, rx = -20f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Heavy alloy receiver + Picatinny top rail + ghost-ring sight
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, 0f, 0.046f, 0.066f, 0.25f, 0.16f, 0.18f, 0.21f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.040f, 0f, 0.022f, 0.012f, 0.22f, 0.11f, 0.12f, 0.14f, specular = 0.35f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.052f, 0.08f, 0.022f, 0.018f, 0.018f, 0.14f, 0.15f, 0.18f, specular = 0.40f)
        // Side shells + cocking bolt knob
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, -0.021f, 0.014f, -0.015f, 0.008f, 0.020f, 0.072f, 0.72f, 0.76f, 0.80f, specular = 0.72f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)
        for (i in 0 until 4) {
            ctx.drawCylinderZ(-0.026f, 0f, 0.05f - i * 0.026f, 0.013f, 0.040f, 0.18f, 0.22f, 0.26f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE, rxExtra = 90f)
            ctx.drawCylinderZ(-0.026f, -0.018f, 0.05f - i * 0.026f, 0.0135f, 0.012f, 0.88f, 0.72f, 0.28f, specular = 0.60f, weaponTex = WeaponTexVariant.BRASS_AMMO, rxExtra = 90f)
        }
        // Barrel + mag tube + vented polymer forend
        ctx.drawCylinderZ(0f, 0.020f, -0.33f, 0.024f, 0.44f, 0.19f, 0.21f, 0.24f, specular = 0.52f)
        ctx.drawCylinderZ(0f, -0.006f, -0.30f, 0.022f, 0.38f, 0.16f, 0.18f, 0.20f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.006f, -0.22f, 0.044f, 0.044f, 0.19f, 0.14f, 0.15f, 0.17f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.036f, -0.52f, 0.008f, 0.016f, 0.016f, 0.95f, 0.35f, 0.20f, emissive = 0.40f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.054f, 0.105f, 0f, -0.038f, 0.058f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.014f, -0.22f)
    }

    private fun drawMp5Navy(ctx: ViewModelDrawContext, player: Combatant) {
        // Stamped receiver + slim lower trigger housing
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.008f, 0.01f, 0.042f, 0.046f, 0.25f, 0.15f, 0.17f, 0.20f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.022f, 0.05f, 0.038f, 0.032f, 0.14f, 0.12f, 0.13f, 0.15f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.095f, 0.030f, 0.088f, 0.040f, 0.11f, 0.12f, 0.14f, rx = -18f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Rear drum diopter sight
        ctx.drawCylinderZ(0f, 0.040f, 0.08f, 0.022f, 0.024f, 0.18f, 0.20f, 0.24f, specular = 0.48f)
        // Upper cocking tube above handguard + charging handle knob
        ctx.drawCylinderZ(0f, 0.028f, -0.20f, 0.020f, 0.20f, 0.18f, 0.20f, 0.23f, specular = 0.48f)
        ctx.drawCylinderZ(-0.020f, 0.032f, -0.24f, 0.011f, 0.024f, 0.24f, 0.26f, 0.30f, specular = 0.55f, ryExtra = 90f)
        // Tropical wide handguard + hooded front ring sight + tri-lug barrel + flash hider
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.004f, -0.19f, 0.040f, 0.044f, 0.17f, 0.12f, 0.13f, 0.15f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.008f, -0.34f, 0.020f, 0.15f, 0.20f, 0.22f, 0.26f, specular = 0.55f)
        ctx.drawCylinderZ(0f, 0.008f, -0.40f, 0.026f, 0.040f, 0.15f, 0.17f, 0.20f, specular = 0.50f)
        ctx.drawCylinderZ(0f, 0.036f, -0.31f, 0.020f, 0.018f, 0.17f, 0.19f, 0.22f, specular = 0.48f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.036f, -0.31f, 0.004f, 0.012f, 0.008f, 0.92f, 0.86f, 0.30f, emissive = 0.35f)
        // Curved 30-round 9mm magazine
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.072f, -0.055f, 0.024f, 0.090f, 0.036f, 0.16f, 0.18f, 0.21f, rx = 10f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.145f, -0.076f, 0.024f, 0.075f, 0.034f, 0.15f, 0.17f, 0.20f, rx = 24f, specular = 0.44f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.052f, 0.090f, 0f, -0.034f, 0.044f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.010f, -0.19f)
    }

    private fun drawP90(ctx: ViewModelDrawContext, player: Combatant) {
        // Sleek bullpup P90 polymer chassis
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.016f, 0.04f, 0.050f, 0.078f, 0.36f, 0.14f, 0.15f, 0.17f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, -0.05f, 0.036f, 0.070f, 0.042f, 0.12f, 0.13f, 0.15f, rx = -14f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, -0.17f, 0.038f, 0.068f, 0.044f, 0.12f, 0.13f, 0.15f, rx = 18f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Translucent top 50-round horizontal magazine with visible brass 5.7mm rounds!
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.030f, -0.02f, 0.042f, 0.024f, 0.25f, 0.28f, 0.30f, 0.34f, specular = 0.55f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)
        for (i in 0 until 8) {
            val rz = 0.08f - i * 0.024f
            ctx.drawCylinderZ(0f, 0.031f, rz, 0.008f, 0.032f, 0.90f, 0.74f, 0.28f, specular = 0.65f, weaponTex = WeaponTexVariant.BRASS_AMMO, ryExtra = 90f)
        }
        // High receiver bridge + integral ring reflex sight + glowing red dot
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.060f, -0.14f, 0.034f, 0.042f, 0.12f, 0.17f, 0.19f, 0.22f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, 0f, 0.072f, -0.16f, 0.007f, 0.007f, 0.007f, 1.0f, 0.24f, 0.18f, emissive = 0.85f)
        // Shrouded P90 muzzle
        ctx.drawCylinderZ(0f, 0.006f, -0.28f, 0.024f, 0.12f, 0.18f, 0.20f, 0.24f, specular = 0.52f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.056f, -0.045f, 0f, -0.038f, -0.090f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.056f, -0.17f, isVerticalGrip = true)
    }

    private fun drawAk47(ctx: ViewModelDrawContext, player: Combatant) {
        // Oiled walnut buttstock wrist & grip
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.016f, 0.20f, 0.036f, 0.058f, 0.16f, 0.54f, 0.28f, 0.11f, rx = 8f, specular = 0.24f, weaponTex = WeaponTexVariant.WALNUT_WOOD)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.11f, 0.030f, 0.088f, 0.038f, 0.48f, 0.24f, 0.09f, rx = -22f, specular = 0.22f, weaponTex = WeaponTexVariant.WALNUT_WOOD)
        // Stamped blued steel receiver + ribbed dust cover + bolt handle + rear tangent sight
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.002f, 0.01f, 0.044f, 0.056f, 0.24f, 0.15f, 0.16f, 0.19f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.026f, 0.01f, 0.038f, 0.022f, 0.22f, 0.18f, 0.20f, 0.23f, specular = 0.54f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0.023f, 0.004f, -0.02f, 0.008f, 0.014f, 0.085f, 0.22f, 0.24f, 0.28f, specular = 0.58f)
        ctx.drawCylinderZ(-0.026f, 0.018f, -0.04f, 0.012f, 0.022f, 0.68f, 0.72f, 0.76f, specular = 0.74f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, ryExtra = 90f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.040f, -0.095f, 0.018f, 0.014f, 0.036f, 0.14f, 0.16f, 0.18f, specular = 0.42f)
        // Rich Walnut upper & lower handguard
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.014f, -0.19f, 0.038f, 0.030f, 0.16f, 0.62f, 0.34f, 0.13f, specular = 0.26f, weaponTex = WeaponTexVariant.WALNUT_WOOD)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.010f, -0.20f, 0.042f, 0.036f, 0.17f, 0.58f, 0.30f, 0.11f, specular = 0.24f, weaponTex = WeaponTexVariant.WALNUT_WOOD)
        // Gas tube, angled gas block, heavy steel barrel, cleaning rod, slanted AKM brake, hooded front sight
        ctx.drawCylinderZ(0f, 0.020f, -0.32f, 0.016f, 0.13f, 0.16f, 0.18f, 0.21f, specular = 0.48f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.010f, -0.36f, 0.024f, 0.036f, 0.028f, 0.17f, 0.19f, 0.22f, rx = 25f, specular = 0.45f)
        ctx.drawCylinderZ(0f, 0.002f, -0.41f, 0.020f, 0.30f, 0.18f, 0.20f, 0.24f, specular = 0.55f)
        ctx.drawCylinderZ(0f, -0.016f, -0.38f, 0.008f, 0.22f, 0.24f, 0.26f, 0.30f, specular = 0.58f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.026f, -0.49f, 0.014f, 0.034f, 0.018f, 0.15f, 0.17f, 0.20f, specular = 0.45f)
        ctx.drawCylinderZ(0f, 0.002f, -0.56f, 0.023f, 0.032f, 0.20f, 0.22f, 0.26f, specular = 0.58f)
        // Iconic curved ribbed 7.62mm steel banana magazine
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.064f, -0.070f, 0.028f, 0.088f, 0.056f, 0.22f, 0.20f, 0.19f, rx = 10f, specular = 0.48f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.140f, -0.100f, 0.028f, 0.082f, 0.054f, 0.20f, 0.19f, 0.18f, rx = 28f, specular = 0.48f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.056f, 0.105f, 0f, -0.034f, 0.060f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.014f, -0.20f)
    }

    private fun drawM4A1(ctx: ViewModelDrawContext, player: Combatant, silenced: Boolean) {
        // Buffer tube & LE collapsible stock
        ctx.drawCylinderZ(0f, 0.004f, 0.19f, 0.032f, 0.16f, 0.14f, 0.16f, 0.19f, specular = 0.38f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.095f, 0.030f, 0.088f, 0.038f, 0.11f, 0.12f, 0.14f, rx = -20f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // AR-15 upper & lower receivers + forward assist + brass deflector + charging handle
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.002f, 0.01f, 0.044f, 0.062f, 0.22f, 0.14f, 0.16f, 0.19f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, -0.026f, 0.014f, 0.06f, 0.016f, 0.020f, 0.045f, 0.17f, 0.19f, 0.22f, specular = 0.48f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.030f, 0.11f, 0.028f, 0.012f, 0.024f, 0.18f, 0.20f, 0.24f, specular = 0.50f)
        // Detachable carry handle with rear aperture sight
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.056f, 0.02f, 0.024f, 0.020f, 0.15f, 0.12f, 0.14f, 0.17f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.040f, 0.08f, 0.022f, 0.024f, 0.022f, 0.13f, 0.15f, 0.18f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.040f, -0.04f, 0.022f, 0.024f, 0.022f, 0.13f, 0.15f, 0.18f, specular = 0.42f)
        // Quad-rail RIS handguard + rail ribs
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.004f, -0.19f, 0.046f, 0.048f, 0.17f, 0.12f, 0.14f, 0.17f, specular = 0.34f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        for (i in 0 until 5) {
            ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.030f, -0.12f - i * 0.032f, 0.022f, 0.008f, 0.012f, 0.18f, 0.20f, 0.24f, specular = 0.45f)
        }
        // A-frame front sight post + free barrel + birdcage flash hider or tactical suppressor
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.026f, -0.32f, 0.018f, 0.048f, 0.032f, 0.16f, 0.18f, 0.21f, rx = -14f, specular = 0.46f)
        ctx.drawCylinderZ(0f, 0.004f, -0.38f, 0.019f, 0.24f, 0.18f, 0.20f, 0.24f, specular = 0.56f)
        if (silenced) {
            ctx.drawCylinderZ(0f, 0.004f, -0.52f, 0.038f, 0.19f, 0.11f, 0.12f, 0.14f, specular = 0.40f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
            ctx.drawCylinderZ(0f, 0.004f, -0.44f, 0.041f, 0.024f, 0.20f, 0.22f, 0.26f, specular = 0.52f)
        } else {
            ctx.drawCylinderZ(0f, 0.004f, -0.50f, 0.024f, 0.036f, 0.16f, 0.18f, 0.22f, specular = 0.55f)
        }
        // Curved STANAG 5.56 magazine
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.072f, -0.06f, 0.026f, 0.110f, 0.054f, 0.21f, 0.23f, 0.27f, rx = 12f, specular = 0.46f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.056f, 0.095f, 0f, -0.034f, 0.050f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.012f, -0.19f)
    }

    private fun drawSg552(ctx: ViewModelDrawContext, player: Combatant) {
        // Swiss olive-grey SG552 receiver + stock hinge
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.002f, 0.02f, 0.044f, 0.064f, 0.26f, 0.22f, 0.26f, 0.24f, specular = 0.36f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.016f, 0.20f, 0.034f, 0.050f, 0.14f, 0.16f, 0.20f, 0.18f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.10f, 0.030f, 0.088f, 0.040f, 0.12f, 0.14f, 0.14f, rx = -20f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Vented tactical handguard + front barrel + flash hider
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, -0.19f, 0.044f, 0.048f, 0.17f, 0.18f, 0.22f, 0.20f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.006f, -0.35f, 0.020f, 0.18f, 0.18f, 0.20f, 0.23f, specular = 0.54f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.028f, -0.30f, 0.016f, 0.026f, 0.022f, 0.17f, 0.19f, 0.22f, specular = 0.45f)
        // ACOG optical scope with glowing red fiber-optic tube
        ctx.drawCylinderZ(0f, 0.054f, -0.01f, 0.034f, 0.14f, 0.12f, 0.13f, 0.16f, specular = 0.46f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.072f, -0.02f, 0.008f, 0.008f, 0.07f, 0.95f, 0.22f, 0.18f, emissive = 0.55f)
        // Translucent smoke-polymer magazine showing stacked brass 5.56 tips
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.075f, -0.06f, 0.026f, 0.115f, 0.052f, 0.24f, 0.25f, 0.28f, rx = 12f, specular = 0.35f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, -0.012f, -0.065f, -0.06f, 0.004f, 0.072f, 0.026f, 0.88f, 0.72f, 0.28f, specular = 0.62f, weaponTex = WeaponTexVariant.BRASS_AMMO)

        ctx.drawRightTriggerHand(player.team, 0f, -0.056f, 0.10f, 0f, -0.034f, 0.055f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.012f, -0.19f)
    }

    private fun drawAug(ctx: ViewModelDrawContext, player: Combatant) {
        // Olive-drab Steyr AUG bullpup chassis + rear buttpad + rear magazine
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.008f, 0.02f, 0.046f, 0.076f, 0.40f, 0.25f, 0.32f, 0.20f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, -0.04f, 0.030f, 0.088f, 0.042f, 0.23f, 0.30f, 0.18f, rx = -18f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.074f, 0.14f, 0.026f, 0.100f, 0.054f, 0.22f, 0.24f, 0.26f, rx = 6f, specular = 0.32f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Iconic integrated Swarovski 1.5x tubular optic carry-handle
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.044f, 0.03f, 0.018f, 0.032f, 0.038f, 0.16f, 0.18f, 0.20f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.044f, -0.12f, 0.018f, 0.032f, 0.038f, 0.16f, 0.18f, 0.20f, specular = 0.44f)
        ctx.drawCylinderZ(0f, 0.062f, -0.045f, 0.032f, 0.21f, 0.17f, 0.19f, 0.22f, specular = 0.50f)
        ctx.drawCylinderZ(0f, 0.062f, 0.061f, 0.024f, 0.008f, 0.22f, 0.65f, 0.88f, emissive = 0.30f, specular = 0.78f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)
        // Barrel + gas regulator + folding vertical foregrip
        ctx.drawCylinderZ(0f, 0.008f, -0.32f, 0.020f, 0.28f, 0.18f, 0.20f, 0.24f, specular = 0.56f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, -0.21f, 0.026f, 0.072f, 0.028f, 0.22f, 0.28f, 0.17f, rx = 14f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)

        ctx.drawRightTriggerHand(player.team, 0f, -0.056f, -0.04f, 0f, -0.034f, -0.085f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.066f, -0.21f, isVerticalGrip = true)
    }

    private fun drawAwp(ctx: ViewModelDrawContext, player: Combatant) {
        // Olive-drab L96A1 thumbhole chassis + cheekpiece + box mag
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.014f, 0.04f, 0.048f, 0.062f, 0.44f, 0.24f, 0.36f, 0.21f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.058f, 0.12f, 0.030f, 0.074f, 0.042f, 0.20f, 0.31f, 0.18f, rx = -18f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.024f, 0.19f, 0.038f, 0.022f, 0.10f, 0.12f, 0.13f, 0.15f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.058f, -0.05f, 0.028f, 0.052f, 0.064f, 0.16f, 0.18f, 0.20f, specular = 0.42f)
        // Precision steel receiver + chrome bolt handle stem & ball
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.022f, 0.01f, 0.036f, 0.034f, 0.20f, 0.16f, 0.18f, 0.21f, specular = 0.50f)
        ctx.drawCylinderZ(-0.026f, 0.024f, 0.04f, 0.010f, 0.030f, 0.72f, 0.75f, 0.80f, specular = 0.74f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, ryExtra = 90f)
        ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, -0.042f, 0.020f, 0.045f, 0.018f, 0.018f, 0.018f, 0.72f, 0.76f, 0.82f, specular = 0.78f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)
        // Heavy free-floated long fluted barrel + multi-port muzzle brake
        ctx.drawCylinderZ(0f, 0.022f, -0.38f, 0.024f, 0.58f, 0.17f, 0.19f, 0.23f, specular = 0.58f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.022f, -0.68f, 0.032f, 0.030f, 0.055f, 0.14f, 0.16f, 0.19f, specular = 0.52f)
        // Tall rings + oversized Leupold telescopic scope + tinted blue ocular lens
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.046f, 0.05f, 0.024f, 0.024f, 0.018f, 0.14f, 0.16f, 0.18f, specular = 0.45f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.046f, -0.05f, 0.024f, 0.024f, 0.018f, 0.14f, 0.16f, 0.18f, specular = 0.45f)
        ctx.drawCylinderZ(0f, 0.068f, -0.02f, 0.034f, 0.24f, 0.12f, 0.13f, 0.15f, specular = 0.50f)
        ctx.drawCylinderZ(0f, 0.068f, -0.14f, 0.046f, 0.075f, 0.11f, 0.12f, 0.15f, specular = 0.54f)
        ctx.drawCylinderZ(0f, 0.068f, 0.105f, 0.040f, 0.038f, 0.11f, 0.12f, 0.15f, specular = 0.54f)
        ctx.drawCylinderZ(0f, 0.068f, 0.125f, 0.032f, 0.006f, 0.20f, 0.60f, 0.92f, emissive = 0.25f, specular = 0.80f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)

        ctx.drawRightTriggerHand(player.team, 0f, -0.052f, 0.12f, 0f, -0.032f, 0.072f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.022f, -0.16f)
    }

    private fun drawM249(ctx: ViewModelDrawContext, player: Combatant) {
        // Heavy SAW feed-tray receiver + top cover + rear tubular stock
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.004f, 0.01f, 0.058f, 0.074f, 0.28f, 0.15f, 0.17f, 0.20f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.044f, 0.01f, 0.046f, 0.018f, 0.20f, 0.18f, 0.20f, 0.24f, specular = 0.50f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.016f, 0.20f, 0.042f, 0.058f, 0.16f, 0.14f, 0.16f, 0.18f, specular = 0.24f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.070f, 0.11f, 0.032f, 0.088f, 0.042f, 0.12f, 0.13f, 0.15f, rx = -18f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Massive olive 200-round SAW ammo box + exposed gleaming brass 5.56mm cartridge belt feeding into side!
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, -0.022f, -0.084f, -0.02f, 0.082f, 0.088f, 0.11f, 0.24f, 0.30f, 0.19f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        for (i in 0 until 5) {
            val by = -0.042f + i * 0.011f
            val bx = -0.052f + i * 0.005f
            ctx.drawCylinderZ(bx, by, -0.02f, 0.009f, 0.048f, 0.92f, 0.74f, 0.26f, specular = 0.72f, weaponTex = WeaponTexVariant.BRASS_AMMO)
        }
        // Perforated heatshield + heavy ribbed barrel + carry handle + folded bipod legs
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.008f, -0.22f, 0.050f, 0.054f, 0.20f, 0.16f, 0.18f, 0.21f, specular = 0.42f)
        ctx.drawCylinderZ(0f, 0.012f, -0.40f, 0.024f, 0.30f, 0.19f, 0.21f, 0.25f, specular = 0.56f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.044f, -0.48f, 0.016f, 0.034f, 0.020f, 0.16f, 0.18f, 0.21f, specular = 0.46f)
        // Folded bipod legs flanking lower shroud
        ctx.drawCylinderZ(-0.028f, -0.024f, -0.32f, 0.012f, 0.22f, 0.13f, 0.14f, 0.17f, specular = 0.45f)
        ctx.drawCylinderZ(0.028f, -0.024f, -0.32f, 0.012f, 0.22f, 0.13f, 0.14f, 0.17f, specular = 0.45f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.058f, 0.11f, 0f, -0.036f, 0.062f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.018f, -0.22f)
    }

    private fun drawTmp(ctx: ViewModelDrawContext, player: Combatant) {
        // Steyr TMP olive/charcoal polymer chassis + forward vertical grip + long integral suppressor
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.006f, -0.01f, 0.042f, 0.052f, 0.21f, 0.18f, 0.20f, 0.19f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.062f, 0.04f, 0.030f, 0.088f, 0.042f, 0.13f, 0.14f, 0.15f, rx = -14f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Forward vertical grip + 30rd stick mag inside pistol grip
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.060f, -0.105f, 0.028f, 0.066f, 0.032f, 0.13f, 0.14f, 0.15f, rx = 12f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.118f, 0.056f, 0.024f, 0.085f, 0.032f, 0.18f, 0.20f, 0.23f, rx = -14f, specular = 0.44f)
        // Long ribbed integral suppressor
        ctx.drawCylinderZ(0f, 0.008f, -0.24f, 0.042f, 0.24f, 0.12f, 0.13f, 0.15f, specular = 0.42f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.008f, -0.13f, 0.044f, 0.022f, 0.24f, 0.26f, 0.30f, specular = 0.56f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.036f, -0.08f, 0.008f, 0.012f, 0.014f, 0.90f, 0.85f, 0.35f, emissive = 0.45f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.048f, 0.040f, 0f, -0.028f, -0.005f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.056f, -0.105f, isVerticalGrip = true)
    }

    private fun drawMac10(ctx: ViewModelDrawContext, player: Combatant) {
        // Stamped steel boxy MAC-10 receiver + folded wire stock + long bottom stick magazine
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.008f, -0.01f, 0.046f, 0.056f, 0.22f, 0.18f, 0.20f, 0.23f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, 0.01f, 0.032f, 0.086f, 0.044f, 0.13f, 0.14f, 0.16f, rx = -8f, specular = 0.24f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.145f, 0.02f, 0.024f, 0.105f, 0.036f, 0.16f, 0.18f, 0.21f, rx = -8f, specular = 0.46f)
        // Top charging knob + rear aperture sight
        ctx.drawCylinderZ(0f, 0.042f, -0.03f, 0.016f, 0.018f, 0.58f, 0.62f, 0.68f, specular = 0.70f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, rxExtra = 90f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.040f, 0.08f, 0.018f, 0.014f, 0.014f, 0.20f, 0.22f, 0.25f, specular = 0.45f)
        // Threaded barrel + olive webbing strap loop under front
        ctx.drawCylinderZ(0f, 0.006f, -0.20f, 0.030f, 0.15f, 0.20f, 0.22f, 0.26f, specular = 0.56f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.036f, -0.14f, 0.022f, 0.038f, 0.024f, 0.34f, 0.36f, 0.22f, specular = 0.14f, weaponTex = WeaponTexVariant.POLYMER_MATTE)

        ctx.drawRightTriggerHand(player.team, 0f, -0.050f, 0.010f, 0f, -0.026f, -0.032f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.032f, -0.13f, isVerticalGrip = true)
    }

    private fun drawUmp45(ctx: ViewModelDrawContext, player: Combatant) {
        // Modern tactical polymer UMP45 receiver + side-folding stock + straight 25rd .45ACP mag
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.004f, 0.01f, 0.046f, 0.062f, 0.28f, 0.14f, 0.15f, 0.17f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.014f, 0.19f, 0.032f, 0.046f, 0.15f, 0.13f, 0.14f, 0.16f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.09f, 0.030f, 0.088f, 0.040f, 0.11f, 0.12f, 0.14f, rx = -18f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Top Picatinny rail + rear ghost ring
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.040f, -0.01f, 0.022f, 0.010f, 0.22f, 0.18f, 0.20f, 0.23f, specular = 0.38f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.052f, 0.08f, 0.020f, 0.016f, 0.016f, 0.20f, 0.22f, 0.26f, specular = 0.44f)
        // Vented handguard + heavy .45 barrel
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, -0.19f, 0.044f, 0.052f, 0.14f, 0.13f, 0.14f, 0.16f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.008f, -0.32f, 0.024f, 0.14f, 0.20f, 0.22f, 0.25f, specular = 0.54f)
        // Straight 25-round .45 magazine
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.094f, -0.06f, 0.026f, 0.138f, 0.042f, 0.12f, 0.13f, 0.15f, rx = 4f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE)

        ctx.drawRightTriggerHand(player.team, 0f, -0.052f, 0.088f, 0f, -0.032f, 0.044f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.014f, -0.19f)
    }

    private fun drawGalil(ctx: ViewModelDrawContext, player: Combatant) {
        // Tubular folding stock + milled steel receiver + bottle-opener bipod handguard
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.012f, 0.20f, 0.030f, 0.048f, 0.17f, 0.20f, 0.22f, 0.25f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.10f, 0.030f, 0.088f, 0.040f, 0.12f, 0.13f, 0.15f, rx = -20f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, 0.01f, 0.044f, 0.060f, 0.24f, 0.16f, 0.18f, 0.21f, specular = 0.46f)
        ctx.drawCylinderZ(-0.026f, 0.024f, -0.03f, 0.012f, 0.022f, 0.66f, 0.70f, 0.76f, specular = 0.74f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, ryExtra = 90f)
        // Ribbed tactical polymer handguard + folded wood/polymer carry handle & barrel
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, -0.19f, 0.044f, 0.046f, 0.18f, 0.14f, 0.15f, 0.17f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.008f, -0.39f, 0.020f, 0.28f, 0.19f, 0.21f, 0.25f, specular = 0.56f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.030f, -0.45f, 0.014f, 0.030f, 0.018f, 0.18f, 0.20f, 0.23f, specular = 0.45f)
        // Long curved 35-round 5.56 steel magazine
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.072f, -0.065f, 0.026f, 0.095f, 0.052f, 0.19f, 0.21f, 0.24f, rx = 11f, specular = 0.46f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.148f, -0.092f, 0.026f, 0.080f, 0.050f, 0.18f, 0.20f, 0.23f, rx = 26f, specular = 0.46f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.056f, 0.098f, 0f, -0.034f, 0.054f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.014f, -0.19f)
    }

    private fun drawFamas(ctx: ViewModelDrawContext, player: Combatant) {
        // Distinctive French FAMAS bullpup chassis + tall carry-handle arch + rear 25rd steel mag
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.012f, 0.03f, 0.046f, 0.070f, 0.40f, 0.13f, 0.14f, 0.16f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, -0.05f, 0.030f, 0.086f, 0.040f, 0.12f, 0.13f, 0.15f, rx = -18f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Tall FAMAS carry handle + front & rear uprights
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.060f, -0.03f, 0.030f, 0.018f, 0.28f, 0.15f, 0.16f, 0.19f, specular = 0.26f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.042f, 0.09f, 0.026f, 0.032f, 0.024f, 0.15f, 0.16f, 0.19f, specular = 0.26f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.042f, -0.15f, 0.026f, 0.032f, 0.024f, 0.15f, 0.16f, 0.19f, specular = 0.26f)
        // Rear straight 25rd magazine + forward barrel + bipod legs
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.084f, 0.12f, 0.024f, 0.115f, 0.048f, 0.20f, 0.22f, 0.25f, specular = 0.44f)
        ctx.drawCylinderZ(0f, 0.008f, -0.32f, 0.020f, 0.28f, 0.18f, 0.20f, 0.24f, specular = 0.56f)
        ctx.drawCylinderZ(-0.024f, -0.016f, -0.10f, 0.010f, 0.22f, 0.16f, 0.18f, 0.20f, specular = 0.44f)
        ctx.drawCylinderZ(0.024f, -0.016f, -0.10f, 0.010f, 0.22f, 0.16f, 0.18f, 0.20f, specular = 0.44f)

        ctx.drawRightTriggerHand(player.team, 0f, -0.056f, -0.05f, 0f, -0.034f, -0.095f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.016f, -0.19f)
    }

    private fun drawScout(ctx: ViewModelDrawContext, player: Combatant) {
        // Slim slate-grey Steyr Scout polymer chassis + silver bolt + forward-mounted Leupold scope
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.014f, 0.04f, 0.042f, 0.052f, 0.44f, 0.28f, 0.30f, 0.33f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.054f, 0.12f, 0.028f, 0.068f, 0.038f, 0.22f, 0.24f, 0.27f, rx = -18f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        // Compact 10rd flush mag + steel barrel & action + chrome bolt handle
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.044f, -0.04f, 0.024f, 0.036f, 0.056f, 0.15f, 0.16f, 0.19f, specular = 0.38f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.020f, 0.01f, 0.032f, 0.028f, 0.19f, 0.18f, 0.20f, 0.24f, specular = 0.52f)
        ctx.drawCylinderZ(-0.024f, 0.022f, 0.04f, 0.009f, 0.028f, 0.74f, 0.78f, 0.84f, specular = 0.78f, weaponTex = WeaponTexVariant.BRUSHED_STEEL, ryExtra = 90f)
        ctx.drawCylinderZ(0f, 0.020f, -0.36f, 0.020f, 0.54f, 0.19f, 0.21f, 0.25f, specular = 0.58f)
        // Sleek scout telescopic scope + cyan ocular lens
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.042f, 0.03f, 0.020f, 0.022f, 0.016f, 0.15f, 0.17f, 0.20f, specular = 0.46f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.042f, -0.06f, 0.020f, 0.022f, 0.016f, 0.15f, 0.17f, 0.20f, specular = 0.46f)
        ctx.drawCylinderZ(0f, 0.060f, -0.03f, 0.028f, 0.22f, 0.13f, 0.14f, 0.16f, specular = 0.50f)
        ctx.drawCylinderZ(0f, 0.060f, -0.14f, 0.038f, 0.060f, 0.12f, 0.13f, 0.16f, specular = 0.55f)
        ctx.drawCylinderZ(0f, 0.060f, 0.082f, 0.026f, 0.006f, 0.22f, 0.65f, 0.94f, emissive = 0.28f, specular = 0.80f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)

        ctx.drawRightTriggerHand(player.team, 0f, -0.050f, 0.12f, 0f, -0.030f, 0.074f)
        ctx.drawLeftSupportHand(player.team, 0f, -0.020f, -0.16f)
    }
}
