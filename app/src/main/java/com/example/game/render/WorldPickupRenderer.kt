package com.example.game.render

import android.opengl.Matrix
import com.example.game.engine.PickupEntity
import com.example.game.map.PickupKind
import com.example.game.model.WeaponType

internal class WorldPickupRenderer(
    drawMeshFn: ViewModelDrawFn
) {
    private val ctx = ViewModelDrawContext(drawMeshFn)

    fun drawPickup(p: PickupEntity) {
        if (p.cooldownSec > 0f) return
        when (p.kind) {
            PickupKind.MEDKIT -> drawMedkitOnGround(p)
            PickupKind.ARMOR -> drawArmorOnGround(p)
            PickupKind.WEAPON -> {
                val wt = p.weaponType ?: return
                drawWeaponOnGround(p, wt)
            }
        }
    }

    private fun drawMedkitOnGround(p: PickupEntity) {
        Matrix.setIdentityM(ctx.rootMat, 0)
        Matrix.translateM(ctx.rootMat, 0, p.x, p.y, p.z)
        Matrix.rotateM(ctx.rootMat, 0, p.yawDeg + (p.id % 5) * 18f, 0f, 1f, 0f)

        // Tactical hard-shell trauma case resting flat on floor (y = 0 at base)
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            0f, 0.085f, 0f,
            0.42f, 0.16f, 0.30f,
            0.80f, 0.81f, 0.78f,
            specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE
        )
        // Lid seam trim & dark polymer carrying handle
        ctx.drawPart(
            DynamicMeshShape.UNIT_CUBE,
            0f, 0.125f, 0f,
            0.428f, 0.016f, 0.308f,
            0.22f, 0.24f, 0.26f,
            specular = 0.30f, weaponTex = WeaponTexVariant.POLYMER_MATTE
        )
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            0f, 0.085f, 0.168f,
            0.14f, 0.036f, 0.032f,
            0.14f, 0.15f, 0.17f,
            specular = 0.28f, weaponTex = WeaponTexVariant.POLYMER_MATTE
        )
        // Steel latches
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, -0.12f, 0.10f, 0.154f, 0.042f, 0.055f, 0.018f, 0.38f, 0.40f, 0.44f, specular = 0.55f)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0.12f, 0.10f, 0.154f, 0.042f, 0.055f, 0.018f, 0.38f, 0.40f, 0.44f, specular = 0.55f)
        // Crimson medical cross on top lid
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.168f, 0f, 0.15f, 0.010f, 0.052f, 0.72f, 0.11f, 0.11f, specular = 0.16f, weaponTex = null)
        ctx.drawPart(DynamicMeshShape.UNIT_CUBE, 0f, 0.168f, 0f, 0.052f, 0.010f, 0.15f, 0.72f, 0.11f, 0.11f, specular = 0.16f, weaponTex = null)
    }

    private fun drawArmorOnGround(p: PickupEntity) {
        Matrix.setIdentityM(ctx.rootMat, 0)
        Matrix.translateM(ctx.rootMat, 0, p.x, p.y, p.z)
        Matrix.rotateM(ctx.rootMat, 0, p.yawDeg + (p.id % 6) * 22f, 0f, 1f, 0f)

        // Kevlar ballistic carrier lying flat on ground
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            -0.06f, 0.075f, 0f,
            0.40f, 0.13f, 0.44f,
            0.16f, 0.20f, 0.26f,
            specular = 0.14f, weaponTex = null, bodyTex = BodyVariant.TACTICAL_WEAVE
        )
        // Ballistic front ceramic trauma plate + MOLLE pouches
        ctx.drawPart(
            DynamicMeshShape.BEVELED_BOX,
            -0.06f, 0.142f, 0.02f,
            0.27f, 0.032f, 0.28f,
            0.12f, 0.15f, 0.20f,
            specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE
        )
        for (i in -1..1) {
            ctx.drawPart(
                DynamicMeshShape.BEVELED_BOX,
                -0.06f + i * 0.092f, 0.156f, 0.13f,
                0.072f, 0.036f, 0.085f,
                0.13f, 0.16f, 0.20f,
                specular = 0.16f, weaponTex = null, bodyTex = BodyVariant.MATTE_LEATHER
            )
        }
        // Shoulder straps
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, -0.17f, 0.095f, -0.23f, 0.075f, 0.065f, 0.12f, 0.14f, 0.17f, 0.22f, specular = 0.14f, weaponTex = null, bodyTex = BodyVariant.TACTICAL_WEAVE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0.05f, 0.095f, -0.23f, 0.075f, 0.065f, 0.12f, 0.14f, 0.17f, 0.22f, specular = 0.14f, weaponTex = null, bodyTex = BodyVariant.TACTICAL_WEAVE)

        // PASGT combat helmet resting next to vest on ground
        ctx.drawPart(
            DynamicMeshShape.HEAD_SPHERE,
            0.25f, 0.115f, 0.04f,
            0.25f, 0.21f, 0.28f,
            0.15f, 0.19f, 0.25f,
            specular = 0.26f, weaponTex = WeaponTexVariant.POLYMER_MATTE
        )
        ctx.drawPart(
            DynamicMeshShape.CYLINDER,
            0.25f, 0.042f, 0.04f,
            0.265f, 0.045f, 0.295f,
            0.12f, 0.15f, 0.20f,
            specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE
        )
    }

    private fun drawWeaponOnGround(p: PickupEntity, wt: WeaponType) {
        Matrix.setIdentityM(ctx.rootMat, 0)
        // Rest flat on the ground on its side
        Matrix.translateM(ctx.rootMat, 0, p.x, p.y + 0.036f, p.z)
        Matrix.rotateM(ctx.rootMat, 0, p.yawDeg, 0f, 1f, 0f)
        if (wt == WeaponType.ELITES) {
            // Two pistols lying side by side slightly angled on the ground
            Matrix.scaleM(ctx.rootMat, 0, 1.25f, 1.25f, 1.25f)
            drawGroundElites()
            return
        }
        Matrix.rotateM(ctx.rootMat, 0, 86f, 0f, 0f, 1f)
        Matrix.scaleM(ctx.rootMat, 0, 1.32f, 1.32f, 1.32f)

        when (wt) {
            WeaponType.GLOCK18, WeaponType.USP45, WeaponType.P228, WeaponType.DEAGLE, WeaponType.FIVESEVEN ->
                drawGroundPistol(wt, p.silenced)
            WeaponType.M3_SHOTGUN -> drawGroundM3()
            WeaponType.XM1014 -> drawGroundXm1014()
            WeaponType.TMP -> drawGroundTmp()
            WeaponType.MAC10 -> drawGroundMac10()
            WeaponType.MP5_NAVY -> drawGroundMp5()
            WeaponType.UMP45 -> drawGroundUmp45()
            WeaponType.P90 -> drawGroundP90()
            WeaponType.GALIL -> drawGroundGalil()
            WeaponType.FAMAS -> drawGroundFamas()
            WeaponType.AK47 -> drawGroundAk47()
            WeaponType.M4A1 -> drawGroundM4A1(p.silenced)
            WeaponType.SG552 -> drawGroundSg552()
            WeaponType.AUG -> drawGroundAug()
            WeaponType.SCOUT -> drawGroundScout()
            WeaponType.AWP -> drawGroundAwp()
            WeaponType.M249 -> drawGroundM249()
            WeaponType.KNIFE -> {
                ctx.drawPart(DynamicMeshShape.KNIFE_BLADE, 0f, 0.01f, -0.10f, 0.012f, 0.04f, 0.20f, 0.80f, 0.84f, 0.88f, specular = 0.78f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)
                ctx.drawCylinderZ(0f, 0f, 0.05f, 0.028f, 0.11f, 0.14f, 0.16f, 0.18f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
            }
            WeaponType.HE_GRENADE -> {
                ctx.drawPart(DynamicMeshShape.SMOOTH_SPHERE, 0f, 0.02f, 0f, 0.08f, 0.10f, 0.08f, 0.24f, 0.36f, 0.20f, specular = 0.25f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
            }
            WeaponType.SMOKE_GRENADE -> {
                ctx.drawCylinderZ(0f, 0.02f, 0f, 0.068f, 0.13f, 0.46f, 0.51f, 0.56f, specular = 0.42f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)
            }
        }
    }

    private fun drawGroundElites() {
        val saved = ctx.rootMat.copyOf()
        for (idx in 0..1) {
            System.arraycopy(saved, 0, ctx.rootMat, 0, 16)
            val offX = if (idx == 0) -0.11f else 0.11f
            val offZ = if (idx == 0) -0.04f else 0.05f
            val yaw = if (idx == 0) -16f else 22f
            Matrix.translateM(ctx.rootMat, 0, offX, 0f, offZ)
            Matrix.rotateM(ctx.rootMat, 0, yaw, 0f, 1f, 0f)
            Matrix.rotateM(ctx.rootMat, 0, 86f, 0f, 0f, 1f)
            ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.008f, -0.02f, 0.032f, 0.020f, 0.21f, 0.16f, 0.18f, 0.21f, specular = 0.40f)
            ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.052f, 0.05f, 0.030f, 0.084f, 0.044f, 0.12f, 0.13f, 0.15f, rx = -17f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
            ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.014f, -0.02f, 0.034f, 0.026f, 0.22f, 0.21f, 0.24f, 0.28f, specular = 0.62f, weaponTex = WeaponTexVariant.GUNMETAL)
            ctx.drawCylinderZ(0f, 0.016f, -0.09f, 0.017f, 0.12f, 0.72f, 0.76f, 0.82f, specular = 0.78f, weaponTex = WeaponTexVariant.BRUSHED_STEEL)
        }
    }

    private fun drawGroundPistol(wt: WeaponType, silenced: Boolean) {
        val isDeagle = wt == WeaponType.DEAGLE
        val isFiveSeven = wt == WeaponType.FIVESEVEN
        val len = if (isDeagle) 0.27f else 0.23f
        val w = if (isDeagle) 0.042f else 0.034f
        val h = if (isDeagle) 0.036f else 0.028f
        val (sr, sg, sb) = when {
            isDeagle -> Triple(0.76f, 0.79f, 0.84f)
            isFiveSeven -> Triple(0.32f, 0.35f, 0.39f)
            wt == WeaponType.P228 -> Triple(0.24f, 0.26f, 0.30f)
            else -> Triple(0.17f, 0.19f, 0.22f)
        }
        val tex = if (isDeagle) WeaponTexVariant.BRUSHED_STEEL else WeaponTexVariant.GUNMETAL
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.008f, -0.02f, w * 0.94f, 0.022f, len * 0.92f, if (isDeagle) 0.62f else 0.12f, if (isDeagle) 0.65f else 0.13f, if (isDeagle) 0.70f else 0.15f, specular = 0.28f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.056f, 0.05f, w * 0.90f, 0.088f, 0.046f, 0.12f, 0.13f, 0.15f, rx = -17f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.016f, -0.02f, w, h, len, sr, sg, sb, specular = 0.56f, weaponTex = tex)
        if (wt == WeaponType.USP45 && silenced) {
            ctx.drawCylinderZ(0f, 0.014f, -0.21f, 0.034f, 0.165f, 0.10f, 0.11f, 0.13f, specular = 0.38f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        }
    }

    private fun drawGroundM3() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.020f, 0.20f, 0.036f, 0.062f, 0.20f, 0.13f, 0.14f, 0.16f, rx = 8f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.11f, 0.030f, 0.084f, 0.044f, 0.12f, 0.13f, 0.15f, rx = -22f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, 0.01f, 0.044f, 0.064f, 0.24f, 0.18f, 0.20f, 0.23f, specular = 0.45f)
        ctx.drawCylinderZ(0f, 0.020f, -0.34f, 0.024f, 0.48f, 0.20f, 0.22f, 0.25f, specular = 0.52f)
        ctx.drawCylinderZ(0f, -0.006f, -0.30f, 0.022f, 0.40f, 0.17f, 0.19f, 0.22f, specular = 0.46f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.010f, -0.24f, 0.044f, 0.042f, 0.16f, 0.13f, 0.14f, 0.16f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
    }

    private fun drawGroundXm1014() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.018f, 0.20f, 0.036f, 0.056f, 0.20f, 0.14f, 0.15f, 0.17f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, 0.11f, 0.030f, 0.088f, 0.042f, 0.12f, 0.13f, 0.15f, rx = -20f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, 0f, 0.046f, 0.066f, 0.25f, 0.16f, 0.18f, 0.21f, specular = 0.42f)
        ctx.drawCylinderZ(0f, 0.020f, -0.33f, 0.024f, 0.44f, 0.19f, 0.21f, 0.24f, specular = 0.52f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.006f, -0.22f, 0.044f, 0.044f, 0.19f, 0.14f, 0.15f, 0.17f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
    }

    private fun drawGroundTmp() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.006f, 0f, 0.042f, 0.052f, 0.21f, 0.18f, 0.20f, 0.19f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.062f, 0.05f, 0.030f, 0.088f, 0.042f, 0.13f, 0.14f, 0.15f, rx = -14f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.060f, -0.09f, 0.028f, 0.066f, 0.032f, 0.13f, 0.14f, 0.15f, rx = 12f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.008f, -0.22f, 0.042f, 0.24f, 0.12f, 0.13f, 0.15f, specular = 0.42f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
    }

    private fun drawGroundMac10() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.008f, 0f, 0.046f, 0.056f, 0.22f, 0.18f, 0.20f, 0.23f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, 0.02f, 0.032f, 0.086f, 0.044f, 0.13f, 0.14f, 0.16f, rx = -8f, specular = 0.24f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.145f, 0.03f, 0.024f, 0.105f, 0.036f, 0.16f, 0.18f, 0.21f, rx = -8f, specular = 0.46f)
        ctx.drawCylinderZ(0f, 0.006f, -0.19f, 0.030f, 0.15f, 0.20f, 0.22f, 0.26f, specular = 0.56f)
    }

    private fun drawGroundMp5() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.008f, 0.02f, 0.042f, 0.046f, 0.25f, 0.15f, 0.17f, 0.20f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.004f, 0.21f, 0.030f, 0.050f, 0.14f, 0.14f, 0.15f, 0.17f, specular = 0.24f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, 0.09f, 0.030f, 0.086f, 0.040f, 0.11f, 0.12f, 0.14f, rx = -18f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.004f, -0.19f, 0.040f, 0.044f, 0.17f, 0.12f, 0.13f, 0.15f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.008f, -0.34f, 0.020f, 0.15f, 0.20f, 0.22f, 0.26f, specular = 0.55f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.088f, -0.06f, 0.024f, 0.125f, 0.036f, 0.16f, 0.18f, 0.21f, rx = 14f, specular = 0.44f)
    }

    private fun drawGroundUmp45() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.004f, 0.01f, 0.046f, 0.062f, 0.28f, 0.14f, 0.15f, 0.17f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.014f, 0.20f, 0.032f, 0.050f, 0.15f, 0.13f, 0.14f, 0.16f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, 0.09f, 0.030f, 0.086f, 0.040f, 0.11f, 0.12f, 0.14f, rx = -18f, specular = 0.16f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, -0.19f, 0.044f, 0.052f, 0.14f, 0.13f, 0.14f, 0.16f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.008f, -0.32f, 0.024f, 0.14f, 0.20f, 0.22f, 0.25f, specular = 0.54f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.094f, -0.06f, 0.026f, 0.138f, 0.042f, 0.12f, 0.13f, 0.15f, rx = 4f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
    }

    private fun drawGroundP90() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.016f, 0.04f, 0.050f, 0.078f, 0.36f, 0.14f, 0.15f, 0.17f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.030f, -0.02f, 0.042f, 0.024f, 0.25f, 0.36f, 0.32f, 0.22f, specular = 0.45f, weaponTex = WeaponTexVariant.BRASS_AMMO)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.060f, -0.14f, 0.034f, 0.042f, 0.12f, 0.17f, 0.19f, 0.22f, specular = 0.44f)
        ctx.drawCylinderZ(0f, 0.006f, -0.28f, 0.024f, 0.12f, 0.18f, 0.20f, 0.24f, specular = 0.52f)
    }

    private fun drawGroundGalil() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.012f, 0.21f, 0.030f, 0.054f, 0.18f, 0.20f, 0.22f, 0.25f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, 0.10f, 0.030f, 0.086f, 0.040f, 0.12f, 0.13f, 0.15f, rx = -20f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, 0.01f, 0.044f, 0.060f, 0.24f, 0.16f, 0.18f, 0.21f, specular = 0.46f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, -0.19f, 0.044f, 0.046f, 0.18f, 0.14f, 0.15f, 0.17f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.008f, -0.39f, 0.020f, 0.28f, 0.19f, 0.21f, 0.25f, specular = 0.56f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.088f, -0.07f, 0.026f, 0.135f, 0.052f, 0.19f, 0.21f, 0.24f, rx = 16f, specular = 0.46f)
    }

    private fun drawGroundFamas() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.012f, 0.04f, 0.046f, 0.070f, 0.42f, 0.13f, 0.14f, 0.16f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.058f, -0.02f, 0.030f, 0.020f, 0.28f, 0.15f, 0.16f, 0.19f, specular = 0.26f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.068f, -0.05f, 0.030f, 0.086f, 0.040f, 0.12f, 0.13f, 0.15f, rx = -18f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.084f, 0.13f, 0.024f, 0.115f, 0.048f, 0.20f, 0.22f, 0.25f, specular = 0.44f)
        ctx.drawCylinderZ(0f, 0.008f, -0.32f, 0.020f, 0.28f, 0.18f, 0.20f, 0.24f, specular = 0.56f)
    }

    private fun drawGroundAk47() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.016f, 0.21f, 0.036f, 0.064f, 0.20f, 0.54f, 0.28f, 0.11f, rx = 8f, specular = 0.24f, weaponTex = WeaponTexVariant.WALNUT_WOOD)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, 0.11f, 0.030f, 0.086f, 0.038f, 0.48f, 0.24f, 0.09f, rx = -22f, specular = 0.22f, weaponTex = WeaponTexVariant.WALNUT_WOOD)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, 0.01f, 0.044f, 0.060f, 0.24f, 0.15f, 0.16f, 0.19f, specular = 0.46f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, -0.19f, 0.042f, 0.046f, 0.17f, 0.60f, 0.32f, 0.12f, specular = 0.26f, weaponTex = WeaponTexVariant.WALNUT_WOOD)
        ctx.drawCylinderZ(0f, 0.004f, -0.41f, 0.020f, 0.30f, 0.18f, 0.20f, 0.24f, specular = 0.55f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.088f, -0.08f, 0.028f, 0.135f, 0.056f, 0.22f, 0.20f, 0.19f, rx = 18f, specular = 0.48f)
    }

    private fun drawGroundM4A1(silenced: Boolean) {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, 0.21f, 0.036f, 0.072f, 0.17f, 0.13f, 0.15f, 0.18f, specular = 0.30f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, 0.09f, 0.030f, 0.086f, 0.038f, 0.11f, 0.12f, 0.14f, rx = -20f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.002f, 0.01f, 0.044f, 0.062f, 0.22f, 0.14f, 0.16f, 0.19f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.050f, 0.02f, 0.024f, 0.026f, 0.15f, 0.13f, 0.15f, 0.18f, specular = 0.42f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.004f, -0.19f, 0.046f, 0.048f, 0.17f, 0.12f, 0.14f, 0.17f, specular = 0.34f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.004f, -0.38f, 0.019f, 0.24f, 0.18f, 0.20f, 0.24f, specular = 0.56f)
        if (silenced) {
            ctx.drawCylinderZ(0f, 0.004f, -0.52f, 0.038f, 0.19f, 0.11f, 0.12f, 0.14f, specular = 0.40f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        }
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.072f, -0.06f, 0.026f, 0.110f, 0.054f, 0.21f, 0.23f, 0.27f, rx = 12f, specular = 0.46f)
    }

    private fun drawGroundSg552() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.002f, 0.02f, 0.044f, 0.064f, 0.26f, 0.22f, 0.26f, 0.24f, specular = 0.36f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.016f, 0.21f, 0.034f, 0.056f, 0.16f, 0.16f, 0.20f, 0.18f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, 0.10f, 0.030f, 0.086f, 0.040f, 0.12f, 0.14f, 0.14f, rx = -20f, specular = 0.18f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.002f, -0.19f, 0.044f, 0.048f, 0.17f, 0.18f, 0.22f, 0.20f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.006f, -0.35f, 0.020f, 0.18f, 0.18f, 0.20f, 0.23f, specular = 0.54f)
        ctx.drawCylinderZ(0f, 0.054f, -0.01f, 0.034f, 0.14f, 0.12f, 0.13f, 0.16f, specular = 0.46f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.075f, -0.06f, 0.026f, 0.115f, 0.052f, 0.24f, 0.25f, 0.28f, rx = 12f, specular = 0.35f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
    }

    private fun drawGroundAug() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.008f, 0.03f, 0.046f, 0.076f, 0.42f, 0.25f, 0.32f, 0.20f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.066f, -0.04f, 0.030f, 0.086f, 0.042f, 0.23f, 0.30f, 0.18f, rx = -18f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.074f, 0.14f, 0.026f, 0.100f, 0.054f, 0.22f, 0.24f, 0.26f, rx = 6f, specular = 0.32f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.062f, -0.045f, 0.032f, 0.21f, 0.17f, 0.19f, 0.22f, specular = 0.50f)
        ctx.drawCylinderZ(0f, 0.008f, -0.32f, 0.020f, 0.28f, 0.18f, 0.20f, 0.24f, specular = 0.56f)
    }

    private fun drawGroundScout() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.014f, 0.06f, 0.042f, 0.056f, 0.48f, 0.28f, 0.30f, 0.33f, specular = 0.24f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.054f, 0.12f, 0.028f, 0.068f, 0.038f, 0.22f, 0.24f, 0.27f, rx = -18f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawCylinderZ(0f, 0.020f, -0.36f, 0.020f, 0.54f, 0.19f, 0.21f, 0.25f, specular = 0.58f)
        ctx.drawCylinderZ(0f, 0.060f, -0.03f, 0.032f, 0.22f, 0.13f, 0.14f, 0.16f, specular = 0.50f)
    }

    private fun drawGroundAwp() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.014f, 0.06f, 0.048f, 0.068f, 0.50f, 0.24f, 0.36f, 0.21f, specular = 0.22f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.058f, -0.05f, 0.028f, 0.052f, 0.064f, 0.16f, 0.18f, 0.20f, specular = 0.42f)
        ctx.drawCylinderZ(0f, 0.022f, -0.38f, 0.024f, 0.58f, 0.17f, 0.19f, 0.23f, specular = 0.58f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.022f, -0.68f, 0.032f, 0.030f, 0.055f, 0.14f, 0.16f, 0.19f, specular = 0.52f)
        ctx.drawCylinderZ(0f, 0.068f, -0.02f, 0.036f, 0.25f, 0.12f, 0.13f, 0.15f, specular = 0.50f)
    }

    private fun drawGroundM249() {
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.004f, 0.01f, 0.058f, 0.074f, 0.28f, 0.15f, 0.17f, 0.20f, specular = 0.44f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, -0.016f, 0.21f, 0.042f, 0.064f, 0.18f, 0.14f, 0.16f, 0.18f, specular = 0.24f)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, -0.022f, -0.084f, -0.02f, 0.082f, 0.088f, 0.11f, 0.24f, 0.30f, 0.19f, specular = 0.20f, weaponTex = WeaponTexVariant.POLYMER_MATTE)
        ctx.drawPart(DynamicMeshShape.BEVELED_BOX, 0f, 0.008f, -0.22f, 0.050f, 0.054f, 0.20f, 0.16f, 0.18f, 0.21f, specular = 0.42f)
        ctx.drawCylinderZ(0f, 0.012f, -0.40f, 0.024f, 0.30f, 0.19f, 0.21f, 0.25f, specular = 0.56f)
    }
}
