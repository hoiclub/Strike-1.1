package com.example.game.render

import com.example.game.map.BlockTexture
import com.example.game.map.MapBlock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class TextureBatch(
    val texture: BlockTexture,
    val buffer: FloatBuffer,
    val vertexCount: Int
)

enum class DynamicMeshShape {
    UNIT_CUBE,
    SMOOTH_SPHERE,
    HEAD_SPHERE,
    CYLINDER,
    TAPERED_DOWN,   // wider at top (+Y), narrower at bottom (-Y)
    TAPERED_UP,     // narrower at top (+Y), wider at bottom (-Y)
    LIMB_CAPSULE,   // continuous organic limb segment (upper arm, forearm, thigh)
    ANATOMICAL_CALF,// sculpted human calf with gastrocnemius curve tapering to slim ankle
    SCULPTED_SHOE,  // contoured boot / high-heel shoe silhouette (no clown-ball feet)
    SCULPTED_TORSO, // natural human upper torso with clavicle slope, chest, and fitted underbust
    SCULPTED_MIDRIFF, // toned slim hourglass waist & flat abdomen (no belly bulge)
    SCULPTED_PELVIS,// contoured female hips & glutes silhouette
    PLEATED_SKIRT,  // flared pleated cosplay skirt
    FITTED_MINISKIRT, // sleek fitted tactical medic mini-dress skirt
    ARMOR_PAD,      // contoured tactical knee / shoulder armor plate
    BEVELED_BOX,    // chamfered octagonal receiver / pistol slide prism
    KNIFE_BLADE,    // sculpted clip-point tactical blade with razor bevels
    GOLDSRC_TAPERED_BOX, // flat-shaded 4-sided frustum wider at top (+Y), narrower at bottom (-Y)
    GOLDSRC_TAPERED_UP,  // flat-shaded 4-sided frustum narrower at top (+Y), wider at bottom (-Y)
    GOLDSRC_HEX_PRISM,   // flat-shaded 6-sided prism (24 tris)
    GOLDSRC_HEAD,        // flat-shaded 8-slice angular GoldSrc head (32 tris, +Z UV face)
    GOLDSRC_HELMET,      // flat-shaded 8-slice low-poly combat helmet dome (32 tris)
    GOLDSRC_VISOR        // flat-shaded curved reflective face-shield visor (10 tris)
}

data class MeshBufferInfo(
    val buffer: FloatBuffer,
    val vertexCount: Int
)

object MeshPrimitives {
    // Interleaved format: X, Y, Z, NX, NY, NZ, U, V (8 floats = 32 bytes per vertex)
    const val STRIDE_FLOATS = 8
    const val STRIDE_BYTES = STRIDE_FLOATS * 4

    val unitCubeBuffer: FloatBuffer by lazy {
        val list = ArrayList<Float>(36 * STRIDE_FLOATS)
        appendBoxVertices(list, -0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 1f)
        toFloatBuffer(list)
    }

    val dynamicMeshes: Map<DynamicMeshShape, MeshBufferInfo> by lazy {
        mapOf(
            DynamicMeshShape.UNIT_CUBE to MeshBufferInfo(unitCubeBuffer, 36),
            DynamicMeshShape.SMOOTH_SPHERE to buildSphere(28, 18),
            DynamicMeshShape.HEAD_SPHERE to buildHeadSphere(36, 26),
            DynamicMeshShape.CYLINDER to buildFrustum(20, topR = 0.5f, bottomR = 0.5f),
            DynamicMeshShape.TAPERED_DOWN to buildFrustum(18, topR = 0.52f, bottomR = 0.34f),
            DynamicMeshShape.TAPERED_UP to buildFrustum(20, topR = 0.35f, bottomR = 0.55f),
            DynamicMeshShape.LIMB_CAPSULE to buildLimbCapsule(24, 18),
            DynamicMeshShape.ANATOMICAL_CALF to buildAnatomicalCalf(24, 20),
            DynamicMeshShape.SCULPTED_SHOE to buildSculptedShoe(20, 14),
            DynamicMeshShape.SCULPTED_TORSO to buildSculptedTorso(32, 22),
            DynamicMeshShape.SCULPTED_MIDRIFF to buildSculptedMidriff(32, 18),
            DynamicMeshShape.SCULPTED_PELVIS to buildSculptedPelvis(28, 16),
            DynamicMeshShape.PLEATED_SKIRT to buildPleatedSkirt(32, 12),
            DynamicMeshShape.FITTED_MINISKIRT to buildFittedMiniskirt(30, 14),
            DynamicMeshShape.ARMOR_PAD to buildArmorPad(18, 12),
            DynamicMeshShape.BEVELED_BOX to buildBeveledBox(),
            DynamicMeshShape.KNIFE_BLADE to buildKnifeBlade(),
            DynamicMeshShape.GOLDSRC_TAPERED_BOX to buildGoldSrcTaperedBox(topHalf = 0.50f, bottomHalf = 0.34f),
            DynamicMeshShape.GOLDSRC_TAPERED_UP to buildGoldSrcTaperedBox(topHalf = 0.35f, bottomHalf = 0.50f),
            DynamicMeshShape.GOLDSRC_HEX_PRISM to buildGoldSrcHexPrism(),
            DynamicMeshShape.GOLDSRC_HEAD to buildGoldSrcHead(),
            DynamicMeshShape.GOLDSRC_HELMET to buildGoldSrcHelmet(),
            DynamicMeshShape.GOLDSRC_VISOR to buildGoldSrcVisor()
        )
    }

    fun triangleCount(shape: DynamicMeshShape): Int =
        (dynamicMeshes[shape]?.vertexCount ?: 0) / 3

    fun buildStaticMapBatches(blocks: List<MapBlock>): List<TextureBatch> {
        val grouped = blocks.groupBy { it.texture }
        return grouped.map { (tex, texBlocks) ->
            val floats = ArrayList<Float>(texBlocks.size * 36 * STRIDE_FLOATS)
            for (b in texBlocks) {
                appendBoxVertices(floats, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, b.uvScale)
            }
            TextureBatch(
                texture = tex,
                buffer = toFloatBuffer(floats),
                vertexCount = floats.size / STRIDE_FLOATS
            )
        }
    }

    private fun buildSphere(slices: Int, stacks: Int): MeshBufferInfo {
        val out = ArrayList<Float>(slices * stacks * 6 * STRIDE_FLOATS)
        val r = 0.5f
        for (i in 0 until stacks) {
            val phi1 = (PI * i / stacks).toFloat()
            val phi2 = (PI * (i + 1) / stacks).toFloat()
            for (j in 0 until slices) {
                val th1 = (2.0 * PI * j / slices).toFloat()
                val th2 = (2.0 * PI * (j + 1) / slices).toFloat()

                val p1 = spherePt(r, phi1, th1)
                val p2 = spherePt(r, phi2, th1)
                val p3 = spherePt(r, phi2, th2)
                val p4 = spherePt(r, phi1, th2)

                pushVert(out, p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], j.toFloat() / slices, i.toFloat() / stacks)
                pushVert(out, p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], (j + 1).toFloat() / slices, (i + 1).toFloat() / stacks)
                pushVert(out, p2[0], p2[1], p2[2], p2[3], p2[4], p2[5], j.toFloat() / slices, (i + 1).toFloat() / stacks)

                pushVert(out, p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], j.toFloat() / slices, i.toFloat() / stacks)
                pushVert(out, p4[0], p4[1], p4[2], p4[3], p4[4], p4[5], (j + 1).toFloat() / slices, i.toFloat() / stacks)
                pushVert(out, p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], (j + 1).toFloat() / slices, (i + 1).toFloat() / stacks)
            }
        }
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun spherePt(r: Float, phi: Float, theta: Float): FloatArray {
        val nx = sin(phi) * cos(theta)
        val ny = cos(phi)
        val nz = sin(phi) * sin(theta)
        return floatArrayOf(nx * r, ny * r, nz * r, nx, ny, nz)
    }

    private fun buildParametricMesh(
        slices: Int,
        stacks: Int,
        evalPos: (t: Float, theta: Float) -> FloatArray
    ): MeshBufferInfo {
        val out = ArrayList<Float>(slices * stacks * 6 * STRIDE_FLOATS)
        val epsT = 0.004f
        val epsTh = 0.015f

        fun pointAndNormal(t: Float, theta: Float): FloatArray {
            val pos = evalPos(t, theta)
            val tA = (t - epsT).coerceIn(0f, 1f)
            val tB = (t + epsT).coerceIn(0f, 1f)
            val dT = evalPos(tB, theta).let { b ->
                val a = evalPos(tA, theta)
                floatArrayOf(b[0] - a[0], b[1] - a[1], b[2] - a[2])
            }
            val dTh = evalPos(t, theta + epsTh).let { b ->
                val a = evalPos(t, theta - epsTh)
                floatArrayOf(b[0] - a[0], b[1] - a[1], b[2] - a[2])
            }
            // Cross(dTh, dT) points outward (since theta increases CCW from +X to +Z, dT goes downward -Y)
            var nx = dTh[1] * dT[2] - dTh[2] * dT[1]
            var ny = dTh[2] * dT[0] - dTh[0] * dT[2]
            var nz = dTh[0] * dT[1] - dTh[1] * dT[0]
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            if (nLen > 1e-5f) {
                nx /= nLen; ny /= nLen; nz /= nLen
            } else {
                nx = 0f
                ny = if (t < 0.5f) 1f else -1f
                nz = 0f
            }
            return floatArrayOf(pos[0], pos[1], pos[2], nx, ny, nz)
        }

        for (i in 0 until stacks) {
            val t1 = i.toFloat() / stacks
            val t2 = (i + 1).toFloat() / stacks
            for (j in 0 until slices) {
                val u1 = j.toFloat() / slices
                val u2 = (j + 1).toFloat() / slices
                val th1 = (2.0 * PI * u1).toFloat()
                val th2 = (2.0 * PI * u2).toFloat()

                val p1 = pointAndNormal(t1, th1)
                val p2 = pointAndNormal(t2, th1)
                val p3 = pointAndNormal(t2, th2)
                val p4 = pointAndNormal(t1, th2)

                pushVert(out, p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], u1, t1)
                pushVert(out, p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], u2, t2)
                pushVert(out, p2[0], p2[1], p2[2], p2[3], p2[4], p2[5], u1, t2)

                pushVert(out, p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], u1, t1)
                pushVert(out, p4[0], p4[1], p4[2], p4[3], p4[4], p4[5], u2, t1)
                pushVert(out, p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], u2, t2)
            }
        }
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun buildLimbCapsule(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            val y = 0.5f - t
            // Gentle anatomical joint cap (avoids pinched marionette creases while overlapping smoothly)
            val capScale = when {
                t < 0.06f -> sin((t / 0.06f) * (PI.toFloat() * 0.5f))
                t > 0.94f -> sin(((1f - t) / 0.06f) * (PI.toFloat() * 0.5f))
                else -> 1f
            }
            val upperFullness = 0.065f * kotlin.math.exp(-((t - 0.25f) / 0.22f) * ((t - 0.25f) / 0.22f))
            val muscle = 0.455f - 0.115f * t + upperFullness
            val r = muscle * capScale
            floatArrayOf(cos(theta) * r, y, sin(theta) * r)
        }
    }

    private fun buildAnatomicalCalf(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            val y = 0.5f - t
            val capScale = when {
                t < 0.06f -> sin((t / 0.06f) * (PI.toFloat() * 0.5f))
                t > 0.94f -> sin(((1f - t) / 0.06f) * (PI.toFloat() * 0.5f))
                else -> 1f
            }
            // Sculpted human lower leg: knee -> curved gastrocnemius calf (t ~ 0.30) -> slim graceful ankle (t ~ 0.90)
            val calfFullness = 0.105f * kotlin.math.exp(-((t - 0.31f) / 0.20f) * ((t - 0.31f) / 0.20f))
            val baseTaper = 0.415f - 0.155f * t + calfFullness
            val sinT = sin(theta)
            val backBias = (-sinT).coerceAtLeast(0f)
            val calfRearShift = -0.055f * kotlin.math.exp(-((t - 0.31f) / 0.21f) * ((t - 0.31f) / 0.21f)) * backBias
            val rx = baseTaper * 0.95f * capScale
            val rz = baseTaper * 1.02f * capScale
            floatArrayOf(cos(theta) * rx, y, sinT * rz + calfRearShift)
        }
    }

    private fun buildSculptedShoe(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            // t=0..1 spans back heel (-Z) to tapered toe (+Z); theta loops around shoe cross-section
            val zNorm = -0.42f + t * 0.92f // -0.42 (heel) .. +0.50 (toe)
            val widthEnv = when {
                t < 0.12f -> sin((t / 0.12f) * (PI.toFloat() * 0.5f)) * 0.34f
                t < 0.68f -> 0.34f + 0.12f * kotlin.math.exp(-((t - 0.60f) / 0.22f) * ((t - 0.60f) / 0.22f))
                else -> (0.42f * kotlin.math.cos(((t - 0.68f) / 0.32f) * (PI.toFloat() * 0.5f))).coerceAtLeast(0.01f)
            }
            val heightEnv = when {
                t < 0.10f -> sin((t / 0.10f) * (PI.toFloat() * 0.5f)) * 0.44f
                t < 0.35f -> 0.44f - (t - 0.10f) * 0.25f
                t < 0.78f -> 0.38f - (t - 0.35f) * 0.36f
                else -> (0.22f * kotlin.math.cos(((t - 0.78f) / 0.22f) * (PI.toFloat() * 0.5f))).coerceAtLeast(0.01f)
            }
            val x = cos(theta) * widthEnv
            val rawY = sin(theta) * heightEnv
            // Flat sole at y = -0.35, sleek contoured upper vamp
            val y = if (rawY < -0.22f) -0.26f + (rawY + 0.22f) * 0.18f else rawY
            floatArrayOf(x, y, zNorm)
        }
    }

    private fun buildSculptedTorso(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            val y = 0.5f - t
            val capScale = when {
                t < 0.08f -> sin((t / 0.08f) * (PI.toFloat() * 0.5f))
                t > 0.92f -> sin(((1f - t) / 0.08f) * (PI.toFloat() * 0.5f))
                else -> 1f
            }
            // Realistic human upper torso: sloped trapezius/clavicle (t=0..0.18), natural shoulder width, sleek underbust
            val neckCollar = if (t < 0.18f) (0.72f + 0.28f * (t / 0.18f)) else 1f
            val shoulderCurve = 0.46f * kotlin.math.exp(-((t - 0.20f) / 0.22f) * ((t - 0.20f) / 0.22f))
            val underbustTaper = -0.095f * kotlin.math.exp(-((t - 0.85f) / 0.24f) * ((t - 0.85f) / 0.24f))
            val rx = (0.345f + shoulderCurve * 0.28f + underbustTaper) * neckCollar * capScale
            val rzBase = (0.245f + shoulderCurve * 0.11f + underbustTaper * 0.65f) * neckCollar * capScale

            val sinT = sin(theta)
            val frontBias = sinT.coerceAtLeast(0f)
            val bustVert = kotlin.math.exp(-((t - 0.43f) / 0.18f) * ((t - 0.43f) / 0.18f))
            val sternalDip = 1f - 0.30f * kotlin.math.exp(-((theta - (PI.toFloat() * 0.5f)) / 0.22f) * ((theta - (PI.toFloat() * 0.5f)) / 0.22f))
            val bustForward = 0.135f * bustVert * frontBias * frontBias * sternalDip * capScale

            val x = cos(theta) * rx
            val z = sinT * rzBase + bustForward
            floatArrayOf(x, y, z)
        }
    }

    private fun buildSculptedMidriff(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            val y = 0.5f - t
            val capScale = when {
                t < 0.08f -> sin((t / 0.08f) * (PI.toFloat() * 0.5f))
                t > 0.92f -> sin(((1f - t) / 0.08f) * (PI.toFloat() * 0.5f))
                else -> 1f
            }
            // Slim hourglass waist: ribcage entry (t=0) -> pinched waist (t=0.50) -> smooth hip transition (t=1.0)
            val waistPinch = -0.085f * kotlin.math.exp(-((t - 0.50f) / 0.28f) * ((t - 0.50f) / 0.28f))
            val hipTransition = 0.060f * kotlin.math.exp(-((t - 0.94f) / 0.18f) * ((t - 0.94f) / 0.18f))
            val rx = (0.345f + waistPinch + hipTransition) * capScale
            val rz = (0.242f + waistPinch * 0.65f + hipTransition * 0.45f) * capScale

            val sinT = sin(theta)
            val frontBias = sinT.coerceAtLeast(0f)
            val backBias = (-sinT).coerceAtLeast(0f)
            // Toned flat front abdomen (slightly sleek inward) + natural feminine lower-back arch
            val tonedFrontZ = -0.016f * kotlin.math.exp(-((t - 0.46f) / 0.28f) * ((t - 0.46f) / 0.28f)) * frontBias * capScale
            val lumbarArchZ = 0.032f * kotlin.math.exp(-((t - 0.56f) / 0.25f) * ((t - 0.56f) / 0.25f)) * backBias * capScale

            val x = cos(theta) * rx
            val z = sinT * rz + tonedFrontZ + lumbarArchZ
            floatArrayOf(x, y, z)
        }
    }

    private fun buildSculptedPelvis(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            val y = 0.5f - t
            val capScale = when {
                t < 0.10f -> sin((t / 0.10f) * (PI.toFloat() * 0.5f))
                t > 0.90f -> sin(((1f - t) / 0.10f) * (PI.toFloat() * 0.5f))
                else -> 1f
            }
            val hipBell = 0.34f + 0.17f * sin((t * 0.85f + 0.12f) * PI.toFloat())
            val rx = hipBell * 1.06f * capScale
            val sinT = sin(theta)
            val backBias = (-sinT).coerceAtLeast(0f)
            val gluteCurve = 0.105f * kotlin.math.exp(-((t - 0.56f) / 0.26f) * ((t - 0.56f) / 0.26f)) * backBias * backBias * capScale
            val rz = hipBell * 0.82f * capScale
            floatArrayOf(cos(theta) * rx, y, sinT * rz - gluteCurve)
        }
    }

    private fun buildPleatedSkirt(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            val y = 0.5f - t
            val topCap = if (t < 0.06f) sin((t / 0.06f) * (PI.toFloat() * 0.5f)) else 1f
            val baseR = (0.33f + 0.22f * sin(t * (PI.toFloat() * 0.5f))) * topCap
            val pleat = 1f + 0.044f * t * cos(theta * 14f)
            val rx = baseR * pleat * 1.06f
            val rz = baseR * pleat * 0.92f
            floatArrayOf(cos(theta) * rx, y, sin(theta) * rz)
        }
    }

    private fun buildFittedMiniskirt(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            val y = 0.5f - t
            val topCap = if (t < 0.07f) sin((t / 0.07f) * (PI.toFloat() * 0.5f)) else 1f
            // Sleek sheath contour: cinched waist at top -> natural curve over hips -> tailored mini hem
            val hipContour = 0.34f + 0.135f * sin((t * 0.72f + 0.15f) * PI.toFloat())
            val sinT = sin(theta)
            val backBias = (-sinT).coerceAtLeast(0f)
            val gluteFollow = 0.052f * kotlin.math.exp(-((t - 0.55f) / 0.28f) * ((t - 0.55f) / 0.28f)) * backBias * backBias
            // Subtle front slit indentation near lower center front (+Z)
            val frontAngle = kotlin.math.abs(theta - (PI.toFloat() * 0.5f))
            val slitDip = if (t > 0.65f) {
                0.032f * ((t - 0.65f) / 0.35f) * kotlin.math.exp(-(frontAngle / 0.14f) * (frontAngle / 0.14f))
            } else 0f
            val rx = hipContour * 1.04f * topCap
            val rz = (hipContour * 0.84f - slitDip) * topCap
            floatArrayOf(cos(theta) * rx, y, sinT * rz - gluteFollow)
        }
    }

    private fun buildArmorPad(slices: Int, stacks: Int): MeshBufferInfo {
        return buildParametricMesh(slices, stacks) { t, theta ->
            val y = 0.5f - t
            val vertCap = when {
                t < 0.14f -> sin((t / 0.14f) * (PI.toFloat() * 0.5f))
                t > 0.86f -> sin(((1f - t) / 0.14f) * (PI.toFloat() * 0.5f))
                else -> 1f
            }
            val hexWidth = 0.48f - 0.10f * kotlin.math.abs(t - 0.5f)
            val sinT = sin(theta)
            val rx = hexWidth * vertCap
            // Curved outer shell (+Z dome), flatter inner backing (-Z)
            val rz = if (sinT >= 0f) 0.44f * vertCap else 0.20f * vertCap
            floatArrayOf(cos(theta) * rx, y, sinT * rz)
        }
    }

    private fun buildHeadSphere(slices: Int, stacks: Int): MeshBufferInfo {
        val out = ArrayList<Float>(slices * stacks * 6 * STRIDE_FLOATS)
        val epsPhi = 0.015f
        val epsTh = 0.02f

        fun pointAndNormal(phi: Float, theta: Float): FloatArray {
            val pos = sculptedHumanHeadPt(phi, theta)
            val phiA = (phi - epsPhi).coerceIn(0.001f, PI.toFloat() - 0.001f)
            val phiB = (phi + epsPhi).coerceIn(0.001f, PI.toFloat() - 0.001f)
            val pA = sculptedHumanHeadPt(phiA, theta)
            val pB = sculptedHumanHeadPt(phiB, theta)
            val dPhi = floatArrayOf(pB[0] - pA[0], pB[1] - pA[1], pB[2] - pA[2])

            val tA = sculptedHumanHeadPt(phi, theta - epsTh)
            val tB = sculptedHumanHeadPt(phi, theta + epsTh)
            val dTh = floatArrayOf(tB[0] - tA[0], tB[1] - tA[1], tB[2] - tA[2])

            // Cross(dPhi, dTh) points outward for (+X=sin*sin, +Y=cos, +Z=sin*cos)
            var nx = dPhi[1] * dTh[2] - dPhi[2] * dTh[1]
            var ny = dPhi[2] * dTh[0] - dPhi[0] * dTh[2]
            var nz = dPhi[0] * dTh[1] - dPhi[1] * dTh[0]
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)
            if (nLen > 1e-5f) {
                nx /= nLen; ny /= nLen; nz /= nLen
            } else {
                nx = sin(phi) * sin(theta)
                ny = cos(phi)
                nz = sin(phi) * cos(theta)
            }
            return floatArrayOf(pos[0], pos[1], pos[2], nx, ny, nz)
        }

        for (i in 0 until stacks) {
            val phi1 = (PI * i / stacks).toFloat()
            val phi2 = (PI * (i + 1) / stacks).toFloat()
            val v1 = i.toFloat() / stacks
            val v2 = (i + 1).toFloat() / stacks
            for (j in 0 until slices) {
                val u1 = j.toFloat() / slices
                val u2 = (j + 1).toFloat() / slices
                val th1 = (-PI + 2.0 * PI * u1).toFloat()
                val th2 = (-PI + 2.0 * PI * u2).toFloat()

                val p1 = pointAndNormal(phi1, th1)
                val p2 = pointAndNormal(phi2, th1)
                val p3 = pointAndNormal(phi2, th2)
                val p4 = pointAndNormal(phi1, th2)

                // CCW outward winding (+Z front centered at u = 0.5)
                pushVert(out, p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], u1, v1)
                pushVert(out, p2[0], p2[1], p2[2], p2[3], p2[4], p2[5], u1, v2)
                pushVert(out, p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], u2, v2)

                pushVert(out, p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], u1, v1)
                pushVert(out, p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], u2, v2)
                pushVert(out, p4[0], p4[1], p4[2], p4[3], p4[4], p4[5], u2, v1)
            }
        }
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun sculptedHumanHeadPt(phi: Float, theta: Float): FloatArray {
        val v = phi / PI.toFloat() // 0 = crown, 0.5 = eyes/temples, 0.85 = chin
        val sinP = sin(phi)
        val cosP = cos(phi)
        val sinT = sin(theta)
        val cosT = cos(theta)
        val frontBias = cosT.coerceAtLeast(0f)

        // Sculpted oval human cranium + graceful V-line jaw & pointed chin (no spherical doll head)
        val jawT = ((v - 0.56f) / 0.44f).coerceIn(0f, 1f)
        val jawNarrowX = 1.0f - 0.34f * jawT * jawT
        val cheekLift = 0.045f * kotlin.math.exp(-((v - 0.54f) / 0.14f) * ((v - 0.54f) / 0.14f)) * frontBias
        val rx = 0.485f * jawNarrowX + cheekLift
        val ry = 0.515f
        val rz = 0.510f - 0.09f * jawT * (1f - frontBias)

        var x = sinP * sinT * rx
        val y = cosP * ry
        var z = sinP * cosT * rz

        // Subtle sculpted 3D nose bridge & tip (+Z centered at theta=0, v=0.45..0.62)
        val noseCenter = kotlin.math.exp(-(theta / 0.15f) * (theta / 0.15f))
        val noseVert = kotlin.math.exp(-((v - 0.56f) / 0.075f) * ((v - 0.56f) / 0.075f))
        val noseRelief = 0.068f * noseCenter * noseVert * frontBias

        // Gentle eye-socket hollow & forward chin projection
        val eyeCenter = kotlin.math.exp(-((kotlin.math.abs(theta) - 0.30f) / 0.13f) * ((kotlin.math.abs(theta) - 0.30f) / 0.13f))
        val eyeVert = kotlin.math.exp(-((v - 0.48f) / 0.06f) * ((v - 0.48f) / 0.06f))
        val eyeSocket = -0.024f * eyeCenter * eyeVert * frontBias

        val chinFwd = 0.042f * kotlin.math.exp(-((v - 0.80f) / 0.10f) * ((v - 0.80f) / 0.10f)) *
            kotlin.math.exp(-(theta / 0.42f) * (theta / 0.42f)) * frontBias

        z += noseRelief + eyeSocket + chinFwd
        // Slightly lengthen lower chin silhouette cleanly
        x *= if (v > 0.72f) (1f - 0.12f * ((v - 0.72f) / 0.28f)) else 1f
        return floatArrayOf(x, y, z)
    }

    private fun buildFrustum(slices: Int, topR: Float, bottomR: Float): MeshBufferInfo {
        val out = ArrayList<Float>(slices * 12 * STRIDE_FLOATS)
        val halfH = 0.5f
        val slopeY = (bottomR - topR)
        val nLen = sqrt(1f + slopeY * slopeY).coerceAtLeast(0.001f)
        val nySide = slopeY / nLen
        val nrSide = 1f / nLen

        for (j in 0 until slices) {
            val a1 = (2.0 * PI * j / slices).toFloat()
            val a2 = (2.0 * PI * (j + 1) / slices).toFloat()
            val c1 = cos(a1); val s1 = sin(a1)
            val c2 = cos(a2); val s2 = sin(a2)

            // Side quad (CCW outward)
            val tx1 = c1 * topR; val tz1 = s1 * topR
            val tx2 = c2 * topR; val tz2 = s2 * topR
            val bx1 = c1 * bottomR; val bz1 = s1 * bottomR
            val bx2 = c2 * bottomR; val bz2 = s2 * bottomR

            val nx1 = c1 * nrSide; val nz1 = s1 * nrSide
            val nx2 = c2 * nrSide; val nz2 = s2 * nrSide

            pushVert(out, tx1, halfH, tz1, nx1, nySide, nz1, j.toFloat() / slices, 0f)
            pushVert(out, bx2, -halfH, bz2, nx2, nySide, nz2, (j + 1).toFloat() / slices, 1f)
            pushVert(out, bx1, -halfH, bz1, nx1, nySide, nz1, j.toFloat() / slices, 1f)

            pushVert(out, tx1, halfH, tz1, nx1, nySide, nz1, j.toFloat() / slices, 0f)
            pushVert(out, tx2, halfH, tz2, nx2, nySide, nz2, (j + 1).toFloat() / slices, 0f)
            pushVert(out, bx2, -halfH, bz2, nx2, nySide, nz2, (j + 1).toFloat() / slices, 1f)

            // Top cap (CCW outward +Y)
            pushVert(out, 0f, halfH, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            pushVert(out, tx2, halfH, tz2, 0f, 1f, 0f, 0.5f + c2 * 0.5f, 0.5f + s2 * 0.5f)
            pushVert(out, tx1, halfH, tz1, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f)

            // Bottom cap (CCW outward -Y)
            pushVert(out, 0f, -halfH, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            pushVert(out, bx1, -halfH, bz1, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f)
            pushVert(out, bx2, -halfH, bz2, 0f, -1f, 0f, 0.5f + c2 * 0.5f, 0.5f + s2 * 0.5f)
        }
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun toFloatBuffer(list: List<Float>): FloatBuffer {
        val fb = ByteBuffer.allocateDirect(list.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        for (i in list.indices) fb.put(list[i])
        fb.position(0)
        return fb
    }

    fun appendBoxVertices(
        out: MutableList<Float>,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        uvScale: Float
    ) {
        val w = (x2 - x1) * uvScale
        val h = (y2 - y1) * uvScale
        val d = (z2 - z1) * uvScale

        addQuad(out, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, 0f, 0f, 1f, w, h)
        addQuad(out, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, 0f, 0f, -1f, w, h)
        addQuad(out, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, 1f, 0f, 0f, d, h)
        addQuad(out, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, -1f, 0f, 0f, d, h)
        addQuad(out, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, 0f, 1f, 0f, w, d)
        addQuad(out, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, 0f, -1f, 0f, w, d)
    }

    private fun addQuad(
        out: MutableList<Float>,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        nx: Float, ny: Float, nz: Float,
        uMax: Float, vMax: Float
    ) {
        pushVert(out, ax, ay, az, nx, ny, nz, 0f, vMax)
        pushVert(out, bx, by, bz, nx, ny, nz, uMax, vMax)
        pushVert(out, cx, cy, cz, nx, ny, nz, uMax, 0f)

        pushVert(out, ax, ay, az, nx, ny, nz, 0f, vMax)
        pushVert(out, cx, cy, cz, nx, ny, nz, uMax, 0f)
        pushVert(out, dx, dy, dz, nx, ny, nz, 0f, 0f)
    }

    private fun buildBeveledBox(): MeshBufferInfo {
        val out = ArrayList<Float>(120 * STRIDE_FLOATS)
        val c = 0.34f
        val e = 0.50f
        // Counter-clockwise perimeter in XY looking from +Z toward -Z
        val ring = arrayOf(
            floatArrayOf(c, e),
            floatArrayOf(-c, e),
            floatArrayOf(-e, c),
            floatArrayOf(-e, -c),
            floatArrayOf(-c, -e),
            floatArrayOf(c, -e),
            floatArrayOf(e, -c),
            floatArrayOf(e, c)
        )
        for (i in ring.indices) {
            val p0 = ring[i]
            val p1 = ring[(i + 1) % ring.size]
            val dx = p1[0] - p0[0]
            val dy = p1[1] - p0[1]
            val nLen = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
            val nx = dy / nLen
            val ny = -dx / nLen
            addQuad(
                out,
                p1[0], p1[1], 0.5f,
                p0[0], p0[1], 0.5f,
                p0[0], p0[1], -0.5f,
                p1[0], p1[1], -0.5f,
                nx, ny, 0f,
                1f, 1f
            )
            // Front cap (+Z)
            pushVert(out, 0f, 0f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f)
            pushVert(out, p0[0], p0[1], 0.5f, 0f, 0f, 1f, 0.5f + p0[0], 0.5f + p0[1])
            pushVert(out, p1[0], p1[1], 0.5f, 0f, 0f, 1f, 0.5f + p1[0], 0.5f + p1[1])
            // Back cap (-Z)
            pushVert(out, 0f, 0f, -0.5f, 0f, 0f, -1f, 0.5f, 0.5f)
            pushVert(out, p1[0], p1[1], -0.5f, 0f, 0f, -1f, 0.5f + p1[0], 0.5f + p1[1])
            pushVert(out, p0[0], p0[1], -0.5f, 0f, 0f, -1f, 0.5f + p0[0], 0.5f + p0[1])
        }
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun buildKnifeBlade(): MeshBufferInfo {
        val out = ArrayList<Float>(120 * STRIDE_FLOATS)
        // Blade runs from hilt (+0.5 Z) to sharp point (-0.5 Z)
        // Cross-section stations along Z:
        // Station 0 (hilt): z=+0.50, spineY=+0.42, ridgeY=+0.12, edgeY=-0.38, halfW=0.50, spineW=0.20
        // Station 1 (belly): z=-0.16, spineY=+0.42, ridgeY=+0.12, edgeY=-0.46, halfW=0.46, spineW=0.18
        // Station 2 (clip):  z=-0.36, spineY=+0.24, ridgeY=+0.08, edgeY=-0.26, halfW=0.26, spineW=0.10
        // Tip: (0f, 0.08f, -0.50f)
        val z0 = 0.50f; val spY0 = 0.42f; val rgY0 = 0.12f; val edY0 = -0.38f; val w0 = 0.50f; val sw0 = 0.20f
        val z1 = -0.16f; val spY1 = 0.42f; val rgY1 = 0.12f; val edY1 = -0.46f; val w1 = 0.46f; val sw1 = 0.18f
        val z2 = -0.36f; val spY2 = 0.24f; val rgY2 = 0.08f; val edY2 = -0.26f; val w2 = 0.26f; val sw2 = 0.10f
        val tx = 0f; val ty = 0.08f; val tz = -0.50f

        fun pushOutwardTri(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            hintX: Float, hintY: Float, hintZ: Float,
            u0: Float, v0: Float, u1: Float, v1: Float, u2: Float, v2: Float
        ) {
            val abx = bx - ax; val aby = by - ay; val abz = bz - az
            val acx = cx - ax; val acy = cy - ay; val acz = cz - az
            var nx = aby * acz - abz * acy
            var ny = abz * acx - abx * acz
            var nz = abx * acy - aby * acx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            nx /= len; ny /= len; nz /= len
            if (nx * hintX + ny * hintY + nz * hintZ < 0f) {
                // Swap B and C to flip winding outward
                pushVert(out, ax, ay, az, -nx, -ny, -nz, u0, v0)
                pushVert(out, cx, cy, cz, -nx, -ny, -nz, u2, v2)
                pushVert(out, bx, by, bz, -nx, -ny, -nz, u1, v1)
            } else {
                pushVert(out, ax, ay, az, nx, ny, nz, u0, v0)
                pushVert(out, bx, by, bz, nx, ny, nz, u1, v1)
                pushVert(out, cx, cy, cz, nx, ny, nz, u2, v2)
            }
        }

        fun pushOutwardQuad(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float,
            hintX: Float, hintY: Float, hintZ: Float,
            vA: Float, vB: Float
        ) {
            pushOutwardTri(ax, ay, az, bx, by, bz, cx, cy, cz, hintX, hintY, hintZ, 0f, vA, 1f, vA, 1f, vB)
            pushOutwardTri(ax, ay, az, cx, cy, cz, dx, dy, dz, hintX, hintY, hintZ, 0f, vA, 1f, vB, 0f, vB)
        }

        // Top spine flats (0 -> 1 -> 2)
        pushOutwardQuad(-sw0, spY0, z0, sw0, spY0, z0, sw1, spY1, z1, -sw1, spY1, z1, 0f, 1f, 0f, 0f, 0.65f)
        pushOutwardQuad(-sw1, spY1, z1, sw1, spY1, z1, sw2, spY2, z2, -sw2, spY2, z2, 0f, 1f, -0.3f, 0.65f, 0.85f)
        pushOutwardTri(-sw2, spY2, z2, sw2, spY2, z2, tx, ty, tz, 0f, 1f, -0.5f, 0f, 0.85f, 1f, 0.85f, 0.5f, 1f)

        // Left & Right Upper Flats + Razor Lower Bevels
        for (s in floatArrayOf(-1f, 1f)) {
            // Spine -> Ridge bevel (0 -> 1 -> 2 -> Tip)
            pushOutwardQuad(s * sw0, spY0, z0, s * w0, rgY0, z0, s * w1, rgY1, z1, s * sw1, spY1, z1, s, 0.35f, 0f, 0f, 0.65f)
            pushOutwardQuad(s * sw1, spY1, z1, s * w1, rgY1, z1, s * w2, rgY2, z2, s * sw2, spY2, z2, s, 0.35f, -0.2f, 0.65f, 0.85f)
            pushOutwardTri(s * sw2, spY2, z2, s * w2, rgY2, z2, tx, ty, tz, s, 0.35f, -0.5f, 0f, 0.85f, 1f, 0.85f, 0.5f, 1f)

            // Ridge -> Razor Edge primary bevel (0 -> 1 -> 2 -> Tip)
            pushOutwardQuad(s * w0, rgY0, z0, 0f, edY0, z0, 0f, edY1, z1, s * w1, rgY1, z1, s, -0.35f, 0f, 0f, 0.65f)
            pushOutwardQuad(s * w1, rgY1, z1, 0f, edY1, z1, 0f, edY2, z2, s * w2, rgY2, z2, s, -0.35f, -0.25f, 0.65f, 0.85f)
            pushOutwardTri(s * w2, rgY2, z2, 0f, edY2, z2, tx, ty, tz, s, -0.35f, -0.5f, 0f, 0.85f, 1f, 0.85f, 0.5f, 1f)
        }

        // Back cap at hilt (+Z)
        pushOutwardQuad(-sw0, spY0, z0, sw0, spY0, z0, w0, rgY0, z0, -w0, rgY0, z0, 0f, 0f, 1f, 0f, 0.5f)
        pushOutwardTri(-w0, rgY0, z0, w0, rgY0, z0, 0f, edY0, z0, 0f, 0f, 1f, 0f, 0.5f, 1f, 0.5f, 0.5f, 1f)

        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun pushFlatTri(
        out: MutableList<Float>,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        hintX: Float, hintY: Float, hintZ: Float,
        u0: Float, v0: Float, u1: Float, v1: Float, u2: Float, v2: Float
    ) {
        val abx = bx - ax; val aby = by - ay; val abz = bz - az
        val acx = cx - ax; val acy = cy - ay; val acz = cz - az
        var nx = aby * acz - abz * acy
        var ny = abz * acx - abx * acz
        var nz = abx * acy - aby * acx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        if (nx * hintX + ny * hintY + nz * hintZ < 0f) {
            pushVert(out, ax, ay, az, -nx, -ny, -nz, u0, v0)
            pushVert(out, cx, cy, cz, -nx, -ny, -nz, u2, v2)
            pushVert(out, bx, by, bz, -nx, -ny, -nz, u1, v1)
        } else {
            pushVert(out, ax, ay, az, nx, ny, nz, u0, v0)
            pushVert(out, bx, by, bz, nx, ny, nz, u1, v1)
            pushVert(out, cx, cy, cz, nx, ny, nz, u2, v2)
        }
    }

    private fun pushFlatQuad(
        out: MutableList<Float>,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        hintX: Float, hintY: Float, hintZ: Float,
        uA: Float, vA: Float, uB: Float, vB: Float
    ) {
        pushFlatTri(out, ax, ay, az, bx, by, bz, cx, cy, cz, hintX, hintY, hintZ, uA, vA, uB, vA, uB, vB)
        pushFlatTri(out, ax, ay, az, cx, cy, cz, dx, dy, dz, hintX, hintY, hintZ, uA, vA, uB, vB, uA, vB)
    }

    private fun buildGoldSrcTaperedBox(topHalf: Float, bottomHalf: Float): MeshBufferInfo {
        // 6 quads = 12 flat-shaded triangles
        val out = ArrayList<Float>(36 * STRIDE_FLOATS)
        val yT = 0.5f
        val yB = -0.5f
        // Front (+Z), Back (-Z), Right (+X), Left (-X), Top (+Y), Bottom (-Y)
        pushFlatQuad(out, -bottomHalf, yB, bottomHalf, bottomHalf, yB, bottomHalf, topHalf, yT, topHalf, -topHalf, yT, topHalf, 0f, 0f, 1f, 0f, 1f, 1f, 0f)
        pushFlatQuad(out, bottomHalf, yB, -bottomHalf, -bottomHalf, yB, -bottomHalf, -topHalf, yT, -topHalf, topHalf, yT, -topHalf, 0f, 0f, -1f, 0f, 1f, 1f, 0f)
        pushFlatQuad(out, bottomHalf, yB, bottomHalf, bottomHalf, yB, -bottomHalf, topHalf, yT, -topHalf, topHalf, yT, topHalf, 1f, 0f, 0f, 0f, 1f, 1f, 0f)
        pushFlatQuad(out, -bottomHalf, yB, -bottomHalf, -bottomHalf, yB, bottomHalf, -topHalf, yT, topHalf, -topHalf, yT, -topHalf, -1f, 0f, 0f, 0f, 1f, 1f, 0f)
        pushFlatQuad(out, -topHalf, yT, topHalf, topHalf, yT, topHalf, topHalf, yT, -topHalf, -topHalf, yT, -topHalf, 0f, 1f, 0f, 0f, 1f, 1f, 0f)
        pushFlatQuad(out, -bottomHalf, yB, -bottomHalf, bottomHalf, yB, -bottomHalf, bottomHalf, yB, bottomHalf, -bottomHalf, yB, bottomHalf, 0f, -1f, 0f, 0f, 1f, 1f, 0f)
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun buildGoldSrcHexPrism(): MeshBufferInfo {
        // 6 side quads (12 tris) + 6 top cap tris + 6 bottom cap tris = 24 flat-shaded triangles
        val slices = 6
        val out = ArrayList<Float>(slices * 12 * STRIDE_FLOATS)
        val r = 0.5f
        val yT = 0.5f
        val yB = -0.5f
        for (i in 0 until slices) {
            val a1 = (2.0 * PI * i / slices).toFloat()
            val a2 = (2.0 * PI * (i + 1) / slices).toFloat()
            val x1 = cos(a1) * r; val z1 = sin(a1) * r
            val x2 = cos(a2) * r; val z2 = sin(a2) * r
            val mx = (x1 + x2) * 0.5f
            val mz = (z1 + z2) * 0.5f
            val u1 = i.toFloat() / slices
            val u2 = (i + 1).toFloat() / slices

            pushFlatQuad(out, x1, yT, z1, x2, yT, z2, x2, yB, z2, x1, yB, z1, mx, 0f, mz, u1, 0f, u2, 1f)
            pushFlatTri(out, 0f, yT, 0f, x2, yT, z2, x1, yT, z1, 0f, 1f, 0f, 0.5f, 0.5f, 0.5f + x2, 0.5f + z2, 0.5f + x1, 0.5f + z1)
            pushFlatTri(out, 0f, yB, 0f, x1, yB, z1, x2, yB, z2, 0f, -1f, 0f, 0.5f, 0.5f, 0.5f + x1, 0.5f + z1, 0.5f + x2, 0.5f + z2)
        }
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun buildGoldSrcHead(): MeshBufferInfo {
        // Classic angular GoldSrc 8-slice head (8 top + 16 mid + 8 bottom = 32 flat-shaded triangles)
        // Front face (+Z) centered at u = 0.5 so FaceVariant textures align cleanly
        val slices = 8
        val out = ArrayList<Float>(slices * 12 * STRIDE_FLOATS)
        fun ringPt(phi: Float, theta: Float): FloatArray {
            val sinP = sin(phi)
            val cosP = cos(phi)
            val sinT = sin(theta)
            val cosT = cos(theta)
            val v = phi / PI.toFloat()
            val jawNarrow = if (v > 0.55f) 1f - 0.24f * ((v - 0.55f) / 0.45f) else 1f
            val rx = 0.48f * jawNarrow
            val ry = 0.50f
            val rz = 0.50f * (if (v > 0.60f && cosT < 0f) 0.88f else 1f)
            // Subtle angular chiseled chin (+Z forward at lower front)
            val chinFwd = if (v in 0.58f..0.85f && cosT > 0.4f) 0.045f else 0f
            return floatArrayOf(sinP * sinT * rx, cosP * ry, sinP * cosT * rz + chinFwd)
        }

        val phiTop = 0f
        val phiUpper = (PI * 0.30).toFloat()
        val phiLower = (PI * 0.72).toFloat()
        val phiBot = PI.toFloat()
        val vU = 0.30f
        val vL = 0.72f

        for (j in 0 until slices) {
            val u1 = j.toFloat() / slices
            val u2 = (j + 1).toFloat() / slices
            val th1 = (-PI + 2.0 * PI * u1).toFloat()
            val th2 = (-PI + 2.0 * PI * u2).toFloat()
            val thMid = (th1 + th2) * 0.5f

            val pTop = ringPt(phiTop, thMid)
            val pU1 = ringPt(phiUpper, th1)
            val pU2 = ringPt(phiUpper, th2)
            val pL1 = ringPt(phiLower, th1)
            val pL2 = ringPt(phiLower, th2)
            val pBot = ringPt(phiBot, thMid)

            val hx = sin(thMid)
            val hz = cos(thMid)

            // Crown cap (8 tris)
            pushFlatTri(
                out,
                pTop[0], pTop[1], pTop[2],
                pU1[0], pU1[1], pU1[2],
                pU2[0], pU2[1], pU2[2],
                hx * 0.4f, 0.9f, hz * 0.4f,
                (u1 + u2) * 0.5f, 0f, u1, vU, u2, vU
            )
            // Mid face band (16 tris)
            pushFlatQuad(
                out,
                pU1[0], pU1[1], pU1[2],
                pU2[0], pU2[1], pU2[2],
                pL2[0], pL2[1], pL2[2],
                pL1[0], pL1[1], pL1[2],
                hx, 0f, hz,
                u1, vU, u2, vL
            )
            // Jaw/chin cap (8 tris)
            pushFlatTri(
                out,
                pL1[0], pL1[1], pL1[2],
                pL2[0], pL2[1], pL2[2],
                pBot[0], pBot[1], pBot[2],
                hx * 0.4f, -0.9f, hz * 0.4f,
                u1, vL, u2, vL, (u1 + u2) * 0.5f, 1f
            )
        }
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun buildGoldSrcHelmet(): MeshBufferInfo {
        // Rounded PASGT-style faceted combat helmet (8 crown + 16 brow/ear skirt + 8 underside = 32 tris)
        val slices = 8
        val out = ArrayList<Float>(slices * 12 * STRIDE_FLOATS)
        fun helmetPt(phi: Float, theta: Float): FloatArray {
            val sinP = sin(phi)
            val cosP = cos(phi)
            val sinT = sin(theta)
            val cosT = cos(theta)
            // Slight flare at lower back/sides like classic CS 1.1 CT PASGT helmet
            val rimFlare = if (phi > 1.0f && cosT < 0.35f) 1.08f else 1.0f
            val rx = 0.52f * rimFlare
            val ry = 0.50f
            val rz = 0.54f * rimFlare
            return floatArrayOf(sinP * sinT * rx, cosP * ry, sinP * cosT * rz)
        }

        val phiCrown = 0f
        val phiUpper = (PI * 0.28).toFloat()
        val phiRim = (PI * 0.60).toFloat()

        for (j in 0 until slices) {
            val u1 = j.toFloat() / slices
            val u2 = (j + 1).toFloat() / slices
            val th1 = (-PI + 2.0 * PI * u1).toFloat()
            val th2 = (-PI + 2.0 * PI * u2).toFloat()
            val thMid = (th1 + th2) * 0.5f

            val pTop = helmetPt(phiCrown, thMid)
            val pU1 = helmetPt(phiUpper, th1)
            val pU2 = helmetPt(phiUpper, th2)
            val pR1 = helmetPt(phiRim, th1)
            val pR2 = helmetPt(phiRim, th2)

            val hx = sin(thMid)
            val hz = cos(thMid)

            pushFlatTri(out, pTop[0], pTop[1], pTop[2], pU1[0], pU1[1], pU1[2], pU2[0], pU2[1], pU2[2], hx * 0.4f, 0.9f, hz * 0.4f, 0.5f, 0f, u1, 0.45f, u2, 0.45f)
            pushFlatQuad(out, pU1[0], pU1[1], pU1[2], pU2[0], pU2[1], pU2[2], pR2[0], pR2[1], pR2[2], pR1[0], pR1[1], pR1[2], hx, 0.1f, hz, u1, 0.45f, u2, 1f)
            pushFlatTri(out, 0f, pR1[1] + 0.04f, 0f, pR2[0], pR2[1], pR2[2], pR1[0], pR1[1], pR1[2], 0f, -1f, 0f, 0.5f, 0.5f, u2, 1f, u1, 1f)
        }
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun buildGoldSrcVisor(): MeshBufferInfo {
        // 3-panel faceted curved wraparound visor (+Z front, 3 quads + 2 side caps = 10 tris)
        val out = ArrayList<Float>(30 * STRIDE_FLOATS)
        val angles = floatArrayOf(-0.92f, -0.34f, 0.34f, 0.92f)
        val rx = 0.50f
        val rz = 0.50f
        val yT = 0.50f
        val yB = -0.50f
        for (i in 0 until 3) {
            val a1 = angles[i]
            val a2 = angles[i + 1]
            val x1 = sin(a1) * rx; val z1 = cos(a1) * rz
            val x2 = sin(a2) * rx; val z2 = cos(a2) * rz
            val hx = sin((a1 + a2) * 0.5f)
            val hz = cos((a1 + a2) * 0.5f)
            // Outer front face
            pushFlatQuad(out, x1, yT, z1, x2, yT, z2, x2, yB, z2, x1, yB, z1, hx, 0f, hz, i / 3f, 0f, (i + 1) / 3f, 1f)
        }
        // Top & bottom beveled caps connecting back to z=0.05 so it looks solid from steep angles
        val xL = sin(angles[0]) * rx; val zL = cos(angles[0]) * rz
        val xR = sin(angles[3]) * rx; val zR = cos(angles[3]) * rz
        pushFlatQuad(out, xL, yT, zL, xR, yT, zR, xR * 0.7f, yT, 0.05f, xL * 0.7f, yT, 0.05f, 0f, 1f, 0f, 0f, 0f, 1f, 1f)
        pushFlatQuad(out, xR, yB, zR, xL, yB, zL, xL * 0.7f, yB, 0.05f, xR * 0.7f, yB, 0.05f, 0f, -1f, 0f, 0f, 0f, 1f, 1f)
        return MeshBufferInfo(toFloatBuffer(out), out.size / STRIDE_FLOATS)
    }

    private fun pushVert(
        out: MutableList<Float>,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(u); out.add(v)
    }
}
