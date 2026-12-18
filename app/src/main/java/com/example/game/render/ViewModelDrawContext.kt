package com.example.game.render

import android.opengl.Matrix
import com.example.game.model.Team
import kotlin.math.acos
import kotlin.math.sqrt

internal typealias ViewModelDrawFn = (
    shape: DynamicMeshShape,
    modelMatrix: FloatArray,
    r: Float, g: Float, b: Float, a: Float,
    emissive: Float,
    specular: Float,
    weaponTex: WeaponTexVariant?,
    bodyTex: BodyVariant?
) -> Unit

internal class ViewModelDrawContext(
    private val drawMeshFn: ViewModelDrawFn
) {
    val rootMat = FloatArray(16)
    private val partMat = FloatArray(16)
    private val finalMat = FloatArray(16)
    private val segRotMat = FloatArray(16)

    fun drawPart(
        shape: DynamicMeshShape,
        ox: Float, oy: Float, oz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        rx: Float = 0f, ry: Float = 0f, rz: Float = 0f,
        emissive: Float = 0f,
        specular: Float = 0.25f,
        weaponTex: WeaponTexVariant? = WeaponTexVariant.GUNMETAL,
        bodyTex: BodyVariant? = null,
        a: Float = 1f
    ) {
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, ox, oy, oz)
        if (ry != 0f) Matrix.rotateM(partMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(partMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(partMat, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(partMat, 0, sx, sy, sz)
        Matrix.multiplyMM(finalMat, 0, rootMat, 0, partMat, 0)
        drawMeshFn(shape, finalMat, r, g, b, a, emissive, specular, weaponTex, bodyTex)
    }

    fun drawCylinderZ(
        ox: Float, oy: Float, oz: Float,
        diam: Float, len: Float,
        r: Float, g: Float, b: Float,
        specular: Float = 0.42f,
        weaponTex: WeaponTexVariant? = WeaponTexVariant.GUNMETAL,
        emissive: Float = 0f,
        rxExtra: Float = 0f,
        ryExtra: Float = 0f
    ) {
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, ox, oy, oz)
        if (ryExtra != 0f) Matrix.rotateM(partMat, 0, ryExtra, 0f, 1f, 0f)
        Matrix.rotateM(partMat, 0, 90f + rxExtra, 1f, 0f, 0f)
        Matrix.scaleM(partMat, 0, diam, len, diam)
        Matrix.multiplyMM(finalMat, 0, rootMat, 0, partMat, 0)
        drawMeshFn(DynamicMeshShape.CYLINDER, finalMat, r, g, b, 1f, emissive, specular, weaponTex, null)
    }

    fun drawSegment(
        shape: DynamicMeshShape,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        diamX: Float, diamZ: Float,
        r: Float, g: Float, b: Float,
        specular: Float = 0.12f,
        weaponTex: WeaponTexVariant? = null,
        bodyTex: BodyVariant? = BodyVariant.SKIN_WARM
    ) {
        val dx = x2 - x1
        val dy = y2 - y1
        val dz = z2 - z1
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.002f)
        val dirY = (dy / len).coerceIn(-1f, 1f)

        val ax = dz / len
        val az = -dx / len
        val axisLen = sqrt(ax * ax + az * az)

        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, (x1 + x2) * 0.5f, (y1 + y2) * 0.5f, (z1 + z2) * 0.5f)
        if (axisLen > 0.0005f) {
            val angleDeg = Math.toDegrees(acos(dirY.toDouble())).toFloat()
            Matrix.setRotateM(segRotMat, 0, angleDeg, ax / axisLen, 0f, az / axisLen)
            Matrix.multiplyMM(partMat, 0, partMat, 0, segRotMat, 0)
        } else if (dirY < 0f) {
            Matrix.rotateM(partMat, 0, 180f, 1f, 0f, 0f)
        }
        Matrix.scaleM(partMat, 0, diamX, len, diamZ)
        Matrix.multiplyMM(finalMat, 0, rootMat, 0, partMat, 0)
        drawMeshFn(shape, finalMat, r, g, b, 1f, 0f, specular, weaponTex, bodyTex)
    }

    /**
     * Articulated right firing arm + half-finger tactical glove + sculpted trigger finger & grip fingers.
     * Coordinates stay comfortably in front of near-clip plane (camZ <= -0.14).
     */
    fun drawRightTriggerHand(
        team: Team,
        gripX: Float, gripY: Float, gripZ: Float,
        triggerX: Float, triggerY: Float, triggerZ: Float,
        armOriginX: Float = 0.14f, armOriginY: Float = -0.22f, armOriginZ: Float = 0.25f
    ) {
        val skinR = 0.94f; val skinG = 0.77f; val skinB = 0.67f
        val (gloveR, gloveG, gloveB) = teamGloveColor(team)
        val (cuffR, cuffG, cuffB) = teamSleeveColor(team)

        val wristX = gripX + 0.024f
        val wristY = gripY - 0.015f
        val wristZ = gripZ + 0.072f

        // Forearm + subtle tactical sleeve cuff near camera edge
        drawSegment(
            DynamicMeshShape.LIMB_CAPSULE,
            armOriginX, armOriginY, armOriginZ,
            wristX, wristY, wristZ,
            0.056f, 0.052f,
            skinR, skinG, skinB,
            specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
        )
        drawSegment(
            DynamicMeshShape.CYLINDER,
            armOriginX, armOriginY, armOriginZ,
            armOriginX + (wristX - armOriginX) * 0.28f,
            armOriginY + (wristY - armOriginY) * 0.28f,
            armOriginZ + (wristZ - armOriginZ) * 0.28f,
            0.060f, 0.056f,
            cuffR, cuffG, cuffB,
            specular = 0.05f, bodyTex = BodyVariant.TACTICAL_WEAVE
        )

        // Wrist strap + padded half-finger glove palm wrapping pistol grip
        drawSegment(
            DynamicMeshShape.CYLINDER,
            wristX + 0.004f, wristY - 0.002f, wristZ + 0.014f,
            wristX - 0.006f, wristY + 0.004f, wristZ - 0.018f,
            0.048f, 0.044f,
            gloveR * 0.85f, gloveG * 0.85f, gloveB * 0.85f,
            specular = 0.14f, bodyTex = BodyVariant.MATTE_LEATHER
        )
        drawPart(
            DynamicMeshShape.BEVELED_BOX,
            gripX + 0.015f, gripY + 0.004f, gripZ + 0.018f,
            0.036f, 0.052f, 0.068f,
            gloveR, gloveG, gloveB,
            rx = -14f, ry = 10f,
            specular = 0.16f, weaponTex = null, bodyTex = BodyVariant.MATTE_LEATHER
        )
        // Reinforced carbon-fiber knuckle ridge on back of glove
        drawPart(
            DynamicMeshShape.BEVELED_BOX,
            gripX + 0.029f, gripY + 0.014f, gripZ + 0.002f,
            0.016f, 0.044f, 0.022f,
            gloveR * 0.72f, gloveG * 0.72f, gloveB * 0.72f,
            rx = -14f,
            specular = 0.30f, weaponTex = WeaponTexVariant.POLYMER_MATTE, bodyTex = null
        )

        // Thumb resting along upper frame tang
        drawSegment(
            DynamicMeshShape.LIMB_CAPSULE,
            gripX - 0.004f, gripY + 0.020f, gripZ + 0.028f,
            gripX - 0.014f, gripY + 0.026f, gripZ - 0.018f,
            0.015f, 0.015f,
            skinR, skinG, skinB,
            specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
        )

        // Index trigger finger reaching forward into trigger guard
        val knuckleIdxX = gripX + 0.022f
        val knuckleIdxY = gripY + 0.018f
        val knuckleIdxZ = gripZ - 0.016f
        val midIdxX = gripX + 0.020f
        val midIdxY = triggerY + 0.003f
        val midIdxZ = triggerZ + 0.010f
        drawSegment(
            DynamicMeshShape.LIMB_CAPSULE,
            knuckleIdxX, knuckleIdxY, knuckleIdxZ,
            midIdxX, midIdxY, midIdxZ,
            0.013f, 0.013f,
            skinR, skinG, skinB,
            specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
        )
        drawSegment(
            DynamicMeshShape.LIMB_CAPSULE,
            midIdxX, midIdxY, midIdxZ,
            triggerX + 0.002f, triggerY, triggerZ,
            0.012f, 0.012f,
            skinR, skinG, skinB,
            specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
        )

        // Middle, ring, pinky fingers curled tightly around front strap of grip
        for (i in 0 until 3) {
            val fy = gripY + 0.005f - i * 0.014f
            val fz = gripZ - 0.014f + i * 0.005f
            val kX = gripX + 0.024f
            val tipX = gripX - 0.018f
            drawSegment(
                DynamicMeshShape.LIMB_CAPSULE,
                kX, fy, fz,
                gripX + 0.010f, fy - 0.003f, fz - 0.016f,
                0.013f, 0.013f,
                skinR, skinG, skinB,
                specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
            )
            drawSegment(
                DynamicMeshShape.LIMB_CAPSULE,
                gripX + 0.010f, fy - 0.003f, fz - 0.016f,
                tipX, fy - 0.004f, fz - 0.006f,
                0.012f, 0.012f,
                skinR, skinG, skinB,
                specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
            )
        }
    }

    /**
     * Left support arm + half-finger glove cradling rifle handguard, shotgun pump, or pistol under-grip.
     */
    fun drawLeftSupportHand(
        team: Team,
        holdX: Float, holdY: Float, holdZ: Float,
        armOriginX: Float = -0.34f, armOriginY: Float = -0.24f, armOriginZ: Float = 0.14f,
        isVerticalGrip: Boolean = false
    ) {
        val skinR = 0.94f; val skinG = 0.77f; val skinB = 0.67f
        val (gloveR, gloveG, gloveB) = teamGloveColor(team)
        val (cuffR, cuffG, cuffB) = teamSleeveColor(team)

        val wristX = holdX - 0.026f
        val wristY = holdY - 0.028f
        val wristZ = holdZ + 0.068f

        drawSegment(
            DynamicMeshShape.LIMB_CAPSULE,
            armOriginX, armOriginY, armOriginZ,
            wristX, wristY, wristZ,
            0.054f, 0.050f,
            skinR, skinG, skinB,
            specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
        )
        drawSegment(
            DynamicMeshShape.CYLINDER,
            armOriginX, armOriginY, armOriginZ,
            armOriginX + (wristX - armOriginX) * 0.25f,
            armOriginY + (wristY - armOriginY) * 0.25f,
            armOriginZ + (wristZ - armOriginZ) * 0.25f,
            0.058f, 0.054f,
            cuffR, cuffG, cuffB,
            specular = 0.05f, bodyTex = BodyVariant.TACTICAL_WEAVE
        )

        // Glove wrist & cradled palm
        drawSegment(
            DynamicMeshShape.CYLINDER,
            wristX - 0.004f, wristY - 0.004f, wristZ + 0.010f,
            wristX + 0.006f, wristY + 0.006f, wristZ - 0.016f,
            0.046f, 0.042f,
            gloveR * 0.85f, gloveG * 0.85f, gloveB * 0.85f,
            specular = 0.14f, bodyTex = BodyVariant.MATTE_LEATHER
        )

        if (isVerticalGrip) {
            drawPart(
                DynamicMeshShape.BEVELED_BOX,
                holdX - 0.014f, holdY, holdZ,
                0.032f, 0.050f, 0.056f,
                gloveR, gloveG, gloveB,
                ry = -12f,
                specular = 0.16f, weaponTex = null, bodyTex = BodyVariant.MATTE_LEATHER
            )
            for (i in 0 until 4) {
                val fy = holdY + 0.018f - i * 0.012f
                drawSegment(
                    DynamicMeshShape.LIMB_CAPSULE,
                    holdX - 0.020f, fy, holdZ - 0.008f,
                    holdX + 0.016f, fy, holdZ - 0.014f,
                    0.012f, 0.012f,
                    skinR, skinG, skinB,
                    specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
                )
            }
        } else {
            // Cradled under handguard/pump
            drawPart(
                DynamicMeshShape.BEVELED_BOX,
                holdX - 0.006f, holdY - 0.014f, holdZ + 0.004f,
                0.052f, 0.026f, 0.068f,
                gloveR, gloveG, gloveB,
                rx = 10f, ry = -16f,
                specular = 0.16f, weaponTex = null, bodyTex = BodyVariant.MATTE_LEATHER
            )
            // 4 fingers curling up right side of handguard
            for (i in 0 until 4) {
                val fz = holdZ + 0.022f - i * 0.015f
                drawSegment(
                    DynamicMeshShape.LIMB_CAPSULE,
                    holdX + 0.018f, holdY - 0.014f, fz,
                    holdX + 0.024f, holdY + 0.010f, fz - 0.004f,
                    0.012f, 0.012f,
                    skinR, skinG, skinB,
                    specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
                )
            }
            // Thumb wrapping up left side of handguard
            drawSegment(
                DynamicMeshShape.LIMB_CAPSULE,
                holdX - 0.024f, holdY - 0.008f, holdZ + 0.018f,
                holdX - 0.022f, holdY + 0.016f, holdZ - 0.012f,
                0.014f, 0.014f,
                skinR, skinG, skinB,
                specular = 0.08f, bodyTex = BodyVariant.SKIN_WARM
            )
        }
    }

    fun teamGloveColor(team: Team): Triple<Float, Float, Float> {
        return if (team == Team.TERRORIST) {
            Triple(0.16f, 0.16f, 0.15f) // Classic CS 1.6 dark fingerless tactical glove
        } else {
            Triple(0.13f, 0.14f, 0.16f) // Charcoal/black CT tactical glove
        }
    }

    fun teamSleeveColor(team: Team): Triple<Float, Float, Float> {
        return if (team == Team.TERRORIST) {
            Triple(0.22f, 0.25f, 0.19f) // Olive-slate tactical sleeve cuff
        } else {
            Triple(0.19f, 0.24f, 0.18f) // Woodland olive/tactical CT sleeve cuff
        }
    }
}
