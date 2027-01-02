package com.example.game.map

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Native Wavefront .obj parser equivalent to Three.js OBJLoader:
 * - Reads v, vn, o, usemtl, and f (supports triangles and polygons via fan triangulation)
 * - Computes raw BoundingBox, normalizes scale to 1 meter = 1 unit, shifts bottom to Y = 0
 * - Classifies each triangle's true cs_italy architectural surface (terracotta roofs, roof eaves,
 *   wood & stone stairs, cobblestone streets, hardwood floors, wooden crates, striped market
 *   awnings, wrought-iron railings, sandstone plinths/trims, and Mediterranean village stucco)
 * - Emits packed collision arrays + 12-float interleaved OpenGL ES vertex array
 */
object ObjMapLoader {

    private const val OBJ_WORLD = 0
    private const val OBJ_WALL = 1
    private const val OBJ_ILLUSIONARY = 2
    private const val OBJ_RADIO = 3

    private const val MTL_DEFAULT = 0
    private const val MTL_INVISIBLE = 1

    // Shader material type codes passed in aVertexColor.a (matCode = round(code * 10))
    const val MAT_STUCCO = 0.0f
    // Sub-codes inside batch 0 (round(code * 10) == 0) tagging verified flat-floor contact per wall face
    const val MAT_STUCCO_W0 = 0.01f // touches y = 0.00 flat floor
    const val MAT_STUCCO_W2 = 0.02f // touches y = 2.03 flat floor
    const val MAT_STUCCO_W6 = 0.03f // touches y = 6.10 flat floor
    const val MAT_CELLAR_FLOOR = 0.1f
    const val MAT_ROOF_TILE = 0.2f
    const val MAT_CEILING = 0.3f
    const val MAT_COBBLESTONE = 0.4f
    const val MAT_STONE_PLINTH = 0.5f
    const val MAT_WOOD = 0.6f
    const val MAT_WOOD_FLOOR = 0.7f
    const val MAT_AWNING = 0.8f
    const val MAT_IRON = 0.9f
    const val MAT_STONE_STAIR = 1.0f
    const val MAT_CANOPY_BLUE = 1.1f
    const val MAT_PAINTING_ARCH = 1.2f
    const val MAT_PAINTING_TUSCAN = 1.3f
    const val MAT_PAINTING_VENICE = 1.4f
    const val MAT_LAMP = 1.5f

    private class FloatList(initialCap: Int = 1024) {
        var data = FloatArray(initialCap)
        var size = 0
        fun add(v: Float) {
            if (size == data.size) data = data.copyOf(data.size * 2)
            data[size++] = v
        }
    }

    private class IntList(initialCap: Int = 1024) {
        var data = IntArray(initialCap)
        var size = 0
        fun add(v: Int) {
            if (size == data.size) data = data.copyOf(data.size * 2)
            data[size++] = v
        }
    }

    private data class Box6(
        val x0: Float,
        val x1: Float,
        val y0: Float,
        val y1: Float,
        val z0: Float,
        val z1: Float
    )

    private data class SideFace(
        val x0: Float,
        val x1: Float,
        val y0: Float,
        val y1: Float,
        val z0: Float,
        val z1: Float,
        val nx: Float,
        val nz: Float
    )

    fun parse(input: InputStream): ObjMapMesh {
        val pos = FloatList(32768 * 3)
        val norm = FloatList(32768 * 3)
        val faceV = IntList(32768 * 3)
        val faceN = IntList(32768 * 3)
        val faceObj = IntList(32768)
        val faceObjId = IntList(32768)
        val faceMtl = IntList(32768)

        var rawMinX = Float.POSITIVE_INFINITY
        var rawMinY = Float.POSITIVE_INFINITY
        var rawMinZ = Float.POSITIVE_INFINITY
        var rawMaxX = Float.NEGATIVE_INFINITY
        var rawMaxY = Float.NEGATIVE_INFINITY
        var rawMaxZ = Float.NEGATIVE_INFINITY

        var rawLineCount = 0
        var isExplicitZUp = false
        var isExplicitYUp = false
        var curObjKind = OBJ_WORLD
        var curObjId = 0
        var curMtlKind = MTL_DEFAULT

        val reader = BufferedReader(InputStreamReader(input), 65536)
        val faceVertTokens = IntArray(32)
        val faceNormTokens = IntArray(32)

        while (true) {
            val rawLine = reader.readLine() ?: break
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line[0] == '#') {
                if (rawLineCount < 20) {
                    val lower = line.lowercase()
                    if ("z up" in lower || "z-up" in lower || "goldsrc" in lower) isExplicitZUp = true
                    if ("y up" in lower || "y-up" in lower || "gltf" in lower) isExplicitYUp = true
                }
                rawLineCount++
                continue
            }

            if (line.startsWith("v ")) {
                val parts = splitWhitespace(line, 2)
                if (parts.size >= 3) {
                    val x = parts[0].toFloatOrNull() ?: continue
                    val y = parts[1].toFloatOrNull() ?: continue
                    val z = parts[2].toFloatOrNull() ?: continue
                    pos.add(x); pos.add(y); pos.add(z)
                    if (x < rawMinX) rawMinX = x
                    if (x > rawMaxX) rawMaxX = x
                    if (y < rawMinY) rawMinY = y
                    if (y > rawMaxY) rawMaxY = y
                    if (z < rawMinZ) rawMinZ = z
                    if (z > rawMaxZ) rawMaxZ = z
                }
            } else if (line.startsWith("vn ")) {
                val parts = splitWhitespace(line, 3)
                if (parts.size >= 3) {
                    val nx = parts[0].toFloatOrNull() ?: 0f
                    val ny = parts[1].toFloatOrNull() ?: 1f
                    val nz = parts[2].toFloatOrNull() ?: 0f
                    norm.add(nx); norm.add(ny); norm.add(nz)
                }
            } else if (line.startsWith("o ") || line.startsWith("g ")) {
                val name = line.substring(2).trim().lowercase()
                curObjId++
                curObjKind = when {
                    "radio" in name -> OBJ_RADIO
                    "illusionary" in name -> OBJ_ILLUSIONARY
                    "func_wall" in name -> OBJ_WALL
                    else -> OBJ_WORLD
                }
            } else if (line.startsWith("usemtl ")) {
                val mtl = line.substring(7).trim().lowercase()
                curMtlKind = if ("invisible" in mtl) MTL_INVISIBLE else MTL_DEFAULT
            } else if (line.startsWith("f ")) {
                val vCount = pos.size / 3
                val nCount = norm.size / 3
                val tokens = splitWhitespace(line, 2)
                val polySize = tokens.size.coerceAtMost(faceVertTokens.size)
                if (polySize < 3) continue
                var valid = true
                for (i in 0 until polySize) {
                    val tok = tokens[i]
                    val slash1 = tok.indexOf('/')
                    val vStr = if (slash1 >= 0) tok.substring(0, slash1) else tok
                    val vRaw = vStr.toIntOrNull()
                    if (vRaw == null) {
                        valid = false
                        break
                    }
                    val vIdx = if (vRaw > 0) vRaw - 1 else vCount + vRaw
                    if (vIdx !in 0 until vCount) {
                        valid = false
                        break
                    }
                    faceVertTokens[i] = vIdx

                    var nIdx = -1
                    if (slash1 >= 0) {
                        val slash2 = tok.indexOf('/', slash1 + 1)
                        if (slash2 >= 0 && slash2 + 1 < tok.length) {
                            val nRaw = tok.substring(slash2 + 1).toIntOrNull()
                            if (nRaw != null) {
                                val resolvedN = if (nRaw > 0) nRaw - 1 else nCount + nRaw
                                if (resolvedN in 0 until nCount) nIdx = resolvedN
                            }
                        }
                    }
                    faceNormTokens[i] = nIdx
                }
                if (!valid) continue

                for (i in 1 until polySize - 1) {
                    faceV.add(faceVertTokens[0])
                    faceV.add(faceVertTokens[i])
                    faceV.add(faceVertTokens[i + 1])
                    faceN.add(faceNormTokens[0])
                    faceN.add(faceNormTokens[i])
                    faceN.add(faceNormTokens[i + 1])
                    faceObj.add(curObjKind)
                    faceObjId.add(curObjId)
                    faceMtl.add(curMtlKind)
                }
            }
        }

        val totalVerts = pos.size / 3
        val rawTriCount = faceV.size / 3
        require(totalVerts > 0 && rawTriCount > 0) { "OBJ file has no geometry" }

        val pData = pos.data
        val nData = norm.data

        // Rotate -Math.PI/2 around X if model is GoldSrc Z-up (y' = z, z' = -y)
        val rawExtY = (rawMaxY - rawMinY).coerceAtLeast(0.001f)
        val rawExtZ = (rawMaxZ - rawMinZ).coerceAtLeast(0.001f)
        val needsZUpRotation = isExplicitZUp || (!isExplicitYUp && rawExtY > rawExtZ * 2.5f && rawExtZ > 2f)
        if (needsZUpRotation) {
            rawMinX = Float.POSITIVE_INFINITY; rawMaxX = Float.NEGATIVE_INFINITY
            rawMinY = Float.POSITIVE_INFINITY; rawMaxY = Float.NEGATIVE_INFINITY
            rawMinZ = Float.POSITIVE_INFINITY; rawMaxZ = Float.NEGATIVE_INFINITY
            for (i in 0 until totalVerts) {
                val base = i * 3
                val x = pData[base]
                val y = pData[base + 2]
                val z = -pData[base + 1]
                pData[base] = x; pData[base + 1] = y; pData[base + 2] = z
                if (x < rawMinX) rawMinX = x
                if (x > rawMaxX) rawMaxX = x
                if (y < rawMinY) rawMinY = y
                if (y > rawMaxY) rawMaxY = y
                if (z < rawMinZ) rawMinZ = z
                if (z > rawMaxZ) rawMaxZ = z
            }
            val totalNorms = norm.size / 3
            for (i in 0 until totalNorms) {
                val base = i * 3
                val ny = nData[base + 2]
                val nz = -nData[base + 1]
                nData[base + 1] = ny
                nData[base + 2] = nz
            }
        }

        // BoundingBox normalization: 1 unit = 1 meter (standard doorway ~2.2m), bottom at Y = 0
        val extentX = (rawMaxX - rawMinX).coerceAtLeast(0.001f)
        val extentY = (rawMaxY - rawMinY).coerceAtLeast(0.001f)
        val extentZ = (rawMaxZ - rawMinZ).coerceAtLeast(0.001f)
        val maxExtent = maxOf(extentX, extentY, extentZ)
        val scale = if (maxExtent > 250f || maxExtent < 15f) {
            130.86f / maxExtent
        } else {
            1.0f
        }

        for (i in 0 until totalVerts) {
            val base = i * 3
            pData[base] = pData[base] * scale
            pData[base + 1] = (pData[base + 1] - rawMinY) * scale
            pData[base + 2] = pData[base + 2] * scale
        }

        val worldMinX = rawMinX * scale
        val worldMaxX = rawMaxX * scale
        val worldMinY = 0f
        val worldMaxY = (rawMaxY - rawMinY) * scale
        val worldMinZ = rawMinZ * scale
        val worldMaxZ = rawMaxZ * scale

        val triCoords = FloatArray(rawTriCount * 9)
        val triNormals = FloatArray(rawTriCount * 3)
        val triBounds = FloatArray(rawTriCount * 6)
        val triObjKinds = IntArray(rawTriCount)
        val triObjIds = IntArray(rawTriCount)
        val triMtlKinds = IntArray(rawTriCount)
        val triNormIndices = IntArray(rawTriCount * 3)

        val fV = faceV.data
        val fN = faceN.data
        val fObj = faceObj.data
        val fObjId = faceObjId.data
        val fMtl = faceMtl.data
        var validTris = 0

        val objCount = curObjId + 1
        val objMinX = FloatArray(objCount) { Float.POSITIVE_INFINITY }
        val objMaxX = FloatArray(objCount) { Float.NEGATIVE_INFINITY }
        val objMinY = FloatArray(objCount) { Float.POSITIVE_INFINITY }
        val objMaxY = FloatArray(objCount) { Float.NEGATIVE_INFINITY }
        val objMinZ = FloatArray(objCount) { Float.POSITIVE_INFINITY }
        val objMaxZ = FloatArray(objCount) { Float.NEGATIVE_INFINITY }
        val objHasTop = BooleanArray(objCount)
        val objHasSide = BooleanArray(objCount)
        val objIsWallEntity = BooleanArray(objCount)

        // Collect compact crate candidates, ceiling slabs & wall/ceiling lamp fixtures during pass 1
        val crateTops = ArrayList<Box6>(512)
        val largeUpwardSurfaces = ArrayList<Box6>(512)
        val crateSides = ArrayList<SideFace>(1024)
        val ceilingBoxes = ArrayList<Box6>(512)
        val objAllMinX = FloatArray(objCount) { Float.POSITIVE_INFINITY }
        val objAllMaxX = FloatArray(objCount) { Float.NEGATIVE_INFINITY }
        val objAllMinY = FloatArray(objCount) { Float.POSITIVE_INFINITY }
        val objAllMaxY = FloatArray(objCount) { Float.NEGATIVE_INFINITY }
        val objAllMinZ = FloatArray(objCount) { Float.POSITIVE_INFINITY }
        val objAllMaxZ = FloatArray(objCount) { Float.NEGATIVE_INFINITY }

        for (t in 0 until rawTriCount) {
            val fOff = t * 3
            val ia = fV[fOff] * 3
            val ib = fV[fOff + 1] * 3
            val ic = fV[fOff + 2] * 3

            val ax = pData[ia]; val ay = pData[ia + 1]; val az = pData[ia + 2]
            val bx = pData[ib]; val by = pData[ib + 1]; val bz = pData[ib + 2]
            val cx = pData[ic]; val cy = pData[ic + 1]; val cz = pData[ic + 2]

            val ux = bx - ax; val uy = by - ay; val uz = bz - az
            val vx = cx - ax; val vy = cy - ay; val vz = cz - az
            val fnx = uy * vz - uz * vy
            val fny = uz * vx - ux * vz
            val fnz = ux * vy - uy * vx
            val fLen = sqrt(fnx * fnx + fny * fny + fnz * fnz)
            if (fLen < 1e-6f) continue

            val invLen = 1f / fLen
            val nx = fnx * invLen
            val ny = fny * invLen
            val nz = fnz * invLen

            val x0 = min(ax, min(bx, cx))
            val x1 = max(ax, max(bx, cx))
            val y0 = min(ay, min(by, cy))
            val y1 = max(ay, max(by, cy))
            val z0 = min(az, min(bz, cz))
            val z1 = max(az, max(bz, cz))

            val cOff = validTris * 9
            triCoords[cOff] = ax; triCoords[cOff + 1] = ay; triCoords[cOff + 2] = az
            triCoords[cOff + 3] = bx; triCoords[cOff + 4] = by; triCoords[cOff + 5] = bz
            triCoords[cOff + 6] = cx; triCoords[cOff + 7] = cy; triCoords[cOff + 8] = cz

            val nOff = validTris * 3
            triNormals[nOff] = nx; triNormals[nOff + 1] = ny; triNormals[nOff + 2] = nz

            val bOff = validTris * 6
            triBounds[bOff] = x0; triBounds[bOff + 1] = x1
            triBounds[bOff + 2] = y0; triBounds[bOff + 3] = y1
            triBounds[bOff + 4] = z0; triBounds[bOff + 5] = z1

            val oKind = fObj[t]
            val oId = fObjId[t].coerceIn(0, objCount - 1)
            triObjKinds[validTris] = oKind
            triObjIds[validTris] = oId
            triMtlKinds[validTris] = fMtl[t]
            triNormIndices[nOff] = fN[fOff]
            triNormIndices[nOff + 1] = fN[fOff + 1]
            triNormIndices[nOff + 2] = fN[fOff + 2]

            val dx = x1 - x0
            val dy = y1 - y0
            val dz = z1 - z0
            if (x0 < objAllMinX[oId]) objAllMinX[oId] = x0
            if (x1 > objAllMaxX[oId]) objAllMaxX[oId] = x1
            if (y0 < objAllMinY[oId]) objAllMinY[oId] = y0
            if (y1 > objAllMaxY[oId]) objAllMaxY[oId] = y1
            if (z0 < objAllMinZ[oId]) objAllMinZ[oId] = z0
            if (z1 > objAllMaxZ[oId]) objAllMaxZ[oId] = z1

            if (oKind == OBJ_WALL) {
                objIsWallEntity[oId] = true
                if (x0 < objMinX[oId]) objMinX[oId] = x0
                if (x1 > objMaxX[oId]) objMaxX[oId] = x1
                if (y0 < objMinY[oId]) objMinY[oId] = y0
                if (y1 > objMaxY[oId]) objMaxY[oId] = y1
                if (z0 < objMinZ[oId]) objMinZ[oId] = z0
                if (z1 > objMaxZ[oId]) objMaxZ[oId] = z1
                if (ny >= 0.90f) objHasTop[oId] = true
                if (abs(ny) <= 0.25f && dy >= 0.30f) objHasSide[oId] = true
            }

            if (ny < -0.50f && dx >= 0.8f && dz >= 0.8f) {
                ceilingBoxes.add(Box6(x0, x1, y0, y1, z0, z1))
            }

            val horizSpan = sqrt(dx * dx + dz * dz)
            if (ny >= 0.88f) {
                if (dx > 2.58f || dz > 2.58f) {
                    largeUpwardSurfaces.add(Box6(x0, x1, y0, y1, z0, z1))
                } else if (dx >= 0.14f && dz >= 0.14f && y0 in 0.35f..9.50f) {
                    crateTops.add(Box6(x0, x1, y0, y1, z0, z1))
                }
            } else if (abs(ny) < 0.25f && dy in 0.35f..2.76f && horizSpan in 0.18f..3.15f && y1 <= 9.50f) {
                crateSides.add(SideFace(x0, x1, y0, y1, z0, z1, nx, nz))
            }

            validTris++
        }

        require(validTris > 0) { "OBJ file has no non-degenerate triangles" }

        val isCrateFuncWall = BooleanArray(objCount)
        val isLampFuncWall = BooleanArray(objCount)
        val lampFuncWallBoxes = ArrayList<Box6>(48)
        for (oId in 0 until objCount) {
            if (!objIsWallEntity[oId]) continue
            val odx = objMaxX[oId] - objMinX[oId]
            val ody = objMaxY[oId] - objMinY[oId]
            val odz = objMaxZ[oId] - objMinZ[oId]
            if (objHasTop[oId] && objHasSide[oId] &&
                odx in 0.35f..3.60f && odz in 0.35f..3.60f && ody in 0.35f..2.80f && objMaxY[oId] < 9.6f
            ) {
                isCrateFuncWall[oId] = true
            } else if (maxOf(odx, ody, odz) in 0.05f..0.60f && (odx * ody * odz <= 0.08f || ody <= 0.12f)) {
                isLampFuncWall[oId] = true
                lampFuncWallBoxes.add(
                    Box6(objMinX[oId], objMaxX[oId], objMinY[oId], objMaxY[oId], objMinZ[oId], objMaxZ[oId])
                )
            }
        }

        // Known standalone world sconce & lantern housings in cs_italy.obj
        val worldLampBoxes = listOf(
            // Long A left wall sconce glass & frame
            Box6(17.46f, 17.70f, 5.16f, 5.61f, -16.48f, -16.03f),
            // Nha Hoa upper wall lantern bulbs
            Box6(-7.75f, -7.30f, 8.26f, 8.35f, -14.96f, -14.61f),
            Box6(-9.68f, -9.33f, 8.26f, 8.35f, -14.96f, -14.41f),
            // Market stairwell hanging lantern bulb
            Box6(-16.68f, -16.29f, 7.09f, 7.34f, 4.30f, 4.69f),
            // Mid/Apartments/Hostage wall sconces
            Box6(-6.32f, -6.08f, 5.06f, 5.51f, -43.30f, -42.86f),
            Box6(-10.38f, -9.94f, 5.06f, 5.51f, -52.04f, -51.59f),
            Box6(19.08f, 19.32f, 9.53f, 9.98f, -53.66f, -53.22f),
            Box6(-8.55f, -8.11f, 9.12f, 9.57f, -65.04f, -64.80f),
            Box6(-27.45f, -27.11f, 7.50f, 8.00f, -40.05f, -39.81f)
        )

        // Resolve verified crate bounding boxes (a merged top with >= 2 distinct vertical faces, supporting 2.44m & rotated crates)
        val crateBoxes = buildCrateBoxes(crateTops, largeUpwardSurfaces, crateSides)

        // Spatial grid of real flat street/terrace floor triangles (excluding crates/illusionary)
        // so wainscots ONLY appear on wall faces that genuinely meet a flat floor along their outward normal.
        val flatFloorGrid = buildFlatFloorGrid(validTris, triCoords, triNormals, triBounds, triObjKinds, triMtlKinds)

        // Pass 2: Classify every triangle, group by material code for per-texture VBO batches
        val stride = ObjMapMesh.OBJ_STRIDE_FLOATS
        val triFloats = stride * 3
        val triRgba = FloatArray(validTris * 4)
        val triMatCodes = IntArray(validTris)
        val triFixtureBoxes = arrayOfNulls<Box6>(validTris)
        val matCounts = IntArray(16)
        val outRgba = FloatArray(4)

        for (t in 0 until validTris) {
            val cOff = t * 9
            val ax = triCoords[cOff]; val ay = triCoords[cOff + 1]; val az = triCoords[cOff + 2]
            val bx = triCoords[cOff + 3]; val by = triCoords[cOff + 4]; val bz = triCoords[cOff + 5]
            val cx = triCoords[cOff + 6]; val cy = triCoords[cOff + 7]; val cz = triCoords[cOff + 8]

            val nOff = t * 3
            val nx = triNormals[nOff]; val ny = triNormals[nOff + 1]; val nz = triNormals[nOff + 2]

            val bOff = t * 6
            val oId = triObjIds[t]
            val mx = (ax + bx + cx) * 0.3333333f
            val my = (ay + by + cy) * 0.3333333f
            val mz = (az + bz + cz) * 0.3333333f
            val fixtureBox = classifySurface(
                x0 = triBounds[bOff], x1 = triBounds[bOff + 1],
                y0 = triBounds[bOff + 2], y1 = triBounds[bOff + 3],
                z0 = triBounds[bOff + 4], z1 = triBounds[bOff + 5],
                mx = mx, my = my, mz = mz,
                nx = nx, ny = ny, nz = nz,
                objKind = triObjKinds[t],
                isFuncWallCrate = isCrateFuncWall[oId],
                isFuncWallLamp = isLampFuncWall[oId],
                objBox = Box6(
                    objAllMinX[oId], objAllMaxX[oId],
                    objAllMinY[oId], objAllMaxY[oId],
                    objAllMinZ[oId], objAllMaxZ[oId]
                ),
                mtlKind = triMtlKinds[t],
                crateBoxes = crateBoxes,
                ceilingBoxes = ceilingBoxes,
                lampFuncWallBoxes = lampFuncWallBoxes,
                worldLampBoxes = worldLampBoxes,
                out = outRgba
            )
            triFixtureBoxes[t] = fixtureBox

            // Tag vertical stucco wall faces with their exact verified flat-floor baseY (prevents mid-air/ramp bands)
            if (outRgba[3] == MAT_STUCCO && abs(ny) < 0.35f && triObjKinds[t] != OBJ_WALL && triObjKinds[t] != OBJ_ILLUSIONARY) {
                val dx = triBounds[bOff + 1] - triBounds[bOff]
                val dz = triBounds[bOff + 5] - triBounds[bOff + 4]
                if (max(dx, dz) >= 0.25f) {
                    val wCode = detectWainscotMatKind(
                        ax, az, bx, bz, cx, cz,
                        triBounds[bOff + 2], triBounds[bOff + 3],
                        nx, nz, flatFloorGrid
                    )
                    if (wCode > 0f) outRgba[3] = wCode
                }
            }

            val rBase = t * 4
            triRgba[rBase] = outRgba[0]
            triRgba[rBase + 1] = outRgba[1]
            triRgba[rBase + 2] = outRgba[2]
            triRgba[rBase + 3] = outRgba[3]
            val code = kotlin.math.round(outRgba[3] * 10f).toInt().coerceIn(0, 15)
            triMatCodes[t] = code
            matCounts[code]++
        }

        val matTriOffsets = IntArray(16)
        val batches = ArrayList<ObjMaterialBatch>(16)
        var runningTri = 0
        for (code in 0..15) {
            matTriOffsets[code] = runningTri
            val count = matCounts[code]
            if (count > 0) {
                batches.add(ObjMaterialBatch(matCode = code, startVertex = runningTri * 3, vertexCount = count * 3))
                runningTri += count
            }
        }

        val renderData = FloatArray(validTris * triFloats)
        val writeTriPos = matTriOffsets.copyOf()

        for (t in 0 until validTris) {
            val code = triMatCodes[t]
            val dstTri = writeTriPos[code]++
            val rOff = dstTri * triFloats

            val cOff = t * 9
            val ax = triCoords[cOff]; val ay = triCoords[cOff + 1]; val az = triCoords[cOff + 2]
            val bx = triCoords[cOff + 3]; val by = triCoords[cOff + 4]; val bz = triCoords[cOff + 5]
            val cx = triCoords[cOff + 6]; val cy = triCoords[cOff + 7]; val cz = triCoords[cOff + 8]

            val nOff = t * 3
            val nx = triNormals[nOff]; val ny = triNormals[nOff + 1]; val nz = triNormals[nOff + 2]

            val bOff = t * 6
            val dx = triBounds[bOff + 1] - triBounds[bOff]
            val dz = triBounds[bOff + 5] - triBounds[bOff + 4]

            val rBase = t * 4
            outRgba[0] = triRgba[rBase]
            outRgba[1] = triRgba[rBase + 1]
            outRgba[2] = triRgba[rBase + 2]
            outRgba[3] = triRgba[rBase + 3]

            val lampBox = triFixtureBoxes[t]
            emitVertex(
                renderData, rOff, ax, ay, az,
                triNormIndices[nOff], nData, nx, ny, nz, dx, dz, code, outRgba, lampBox
            )
            emitVertex(
                renderData, rOff + stride, bx, by, bz,
                triNormIndices[nOff + 1], nData, nx, ny, nz, dx, dz, code, outRgba, lampBox
            )
            emitVertex(
                renderData, rOff + stride * 2, cx, cy, cz,
                triNormIndices[nOff + 2], nData, nx, ny, nz, dx, dz, code, outRgba, lampBox
            )
        }

        val (paintingData, paintingBatches) = buildWallPaintings()

        return ObjMapMesh(
            minX = worldMinX,
            maxX = worldMaxX,
            minY = worldMinY,
            maxY = worldMaxY,
            minZ = worldMinZ,
            maxZ = worldMaxZ,
            scaleApplied = scale,
            triCount = validTris,
            triCoords = if (validTris == rawTriCount) triCoords else triCoords.copyOf(validTris * 9),
            triNormals = if (validTris == rawTriCount) triNormals else triNormals.copyOf(validTris * 3),
            triBounds = if (validTris == rawTriCount) triBounds else triBounds.copyOf(validTris * 6),
            renderInterleaved = renderData,
            materialBatches = batches,
            paintingInterleaved = paintingData,
            paintingBatches = paintingBatches
        )
    }

    private fun boxesShareEdgeOrOverlap(a: Box6, b: Box6, eps: Float = 0.04f): Boolean {
        val ovX = min(a.x1, b.x1) - max(a.x0, b.x0)
        val ovZ = min(a.z1, b.z1) - max(a.z0, b.z0)
        return (ovX > 0.10f && ovZ >= -eps) || (ovZ > 0.10f && ovX >= -eps)
    }

    private fun boxesOverlapXZ(a: Box6, b: Box6, minOverlap: Float = 0.08f): Boolean {
        val ovX = min(a.x1, b.x1) - max(a.x0, b.x0)
        val ovZ = min(a.z1, b.z1) - max(a.z0, b.z0)
        return ovX > minOverlap && ovZ > minOverlap
    }

    private fun buildCrateBoxes(
        tops: List<Box6>,
        largeUpwardSurfaces: List<Box6>,
        sides: List<SideFace>
    ): List<Box6> {
        if (tops.isEmpty() || sides.isEmpty()) return emptyList()

        // Step A: Merge split coplanar triangles belonging to the same single crate top (capped at ~2.6m)
        val mergedTops = ArrayList<Box6>(tops.size / 2)
        val topUsed = BooleanArray(tops.size)
        for (i in tops.indices) {
            if (topUsed[i]) continue
            var cur = tops[i]
            topUsed[i] = true
            var changed = true
            while (changed) {
                changed = false
                for (j in tops.indices) {
                    if (topUsed[j]) continue
                    val o = tops[j]
                    if (abs(cur.y0 - o.y0) < 0.10f && boxesShareEdgeOrOverlap(cur, o)) {
                        val nx0 = min(cur.x0, o.x0)
                        val nx1 = max(cur.x1, o.x1)
                        val nz0 = min(cur.z0, o.z0)
                        val nz1 = max(cur.z1, o.z1)
                        if ((nx1 - nx0) <= 2.58f && (nz1 - nz0) <= 2.58f) {
                            cur = Box6(nx0, nx1, min(cur.y0, o.y0), max(cur.y1, o.y1), nz0, nz1)
                            topUsed[j] = true
                            changed = true
                        }
                    }
                }
            }
            val tdx = cur.x1 - cur.x0
            val tdz = cur.z1 - cur.z0
            if (tdx < 0.55f || tdz < 0.55f) continue
            // Reject tops that actually overlap a large upward roof/walkway slab at the same elevation
            var overlapsLarge = false
            for (k in largeUpwardSurfaces.indices) {
                val lg = largeUpwardSurfaces[k]
                if (abs(cur.y0 - lg.y0) < 0.08f && boxesOverlapXZ(cur, lg, 0.08f)) {
                    overlapsLarge = true
                    break
                }
            }
            if (!overlapsLarge) {
                mergedTops.add(cur)
            }
        }
        if (mergedTops.isEmpty()) return emptyList()

        // Step B: Match each merged top against surrounding vertical crate sides (including slightly tilted tops)
        val resolved = ArrayList<Box6>(mergedTops.size)
        val topMatched = BooleanArray(mergedTops.size)
        val matchedSides = ArrayList<SideFace>(16)
        for ((tIdx, top) in mergedTops.withIndex()) {
            matchedSides.clear()
            val topCx = (top.x0 + top.x1) * 0.5f
            val topCz = (top.z0 + top.z1) * 0.5f
            var minX = top.x0
            var maxX = top.x1
            var minBot = top.y0
            var minZ = top.z0
            var maxZ = top.z1
            for (s in sides) {
                if (s.y1 < top.y0 - 0.14f || s.y1 > top.y1 + 0.16f) continue
                if (s.x1 < top.x0 - 0.16f || s.x0 > top.x1 + 0.16f ||
                    s.z1 < top.z0 - 0.16f || s.z0 > top.z1 + 0.16f
                ) continue

                // Outward-facing normal check prevents adjacent flush walls facing inward from matching
                val sCx = (s.x0 + s.x1) * 0.5f
                val sCz = (s.z0 + s.z1) * 0.5f
                val outwardDot = (sCx - topCx) * s.nx + (sCz - topCz) * s.nz
                if (outwardDot < -0.05f) continue

                // Require actual perimeter overlap along the wall's tangent so corner-grazing walls don't match
                val ovX = min(s.x1, top.x1) - max(s.x0, top.x0)
                val ovZ = min(s.z1, top.z1) - max(s.z0, top.z0)
                val alongTop = when {
                    abs(s.x1 - s.x0) <= 0.08f -> ovZ >= 0.12f
                    abs(s.z1 - s.z0) <= 0.08f -> ovX >= 0.12f
                    else -> ovX >= 0.10f && ovZ >= 0.10f
                }
                if (!alongTop) continue

                matchedSides.add(s)
                if (s.y0 < minBot) minBot = s.y0
                if (s.x0 >= top.x0 - 0.45f && s.x0 < minX) minX = s.x0
                if (s.x1 <= top.x1 + 0.45f && s.x1 > maxX) maxX = s.x1
                if (s.z0 >= top.z0 - 0.45f && s.z0 < minZ) minZ = s.z0
                if (s.z1 <= top.z1 + 0.45f && s.z1 > maxZ) maxZ = s.z1
            }
            if (matchedSides.size < 2) continue

            // Require at least two non-coplanar side faces (e.g., corner or opposite sides)
            var hasDistinctFaces = false
            outer@ for (i in 0 until matchedSides.size) {
                val a = matchedSides[i]
                for (j in i + 1 until matchedSides.size) {
                    val b = matchedSides[j]
                    if (a.nx * b.nx + a.nz * b.nz < 0.65f) {
                        hasDistinctFaces = true
                        break@outer
                    }
                }
            }
            if (!hasDistinctFaces) continue

            // If this top touches an edge of a large upward surface at the same Y, require a vertical side wall
            // along that shared edge so roof/balcony corner tiles aren't misclassified as crates
            var blocksLargeEdge = true
            for (k in largeUpwardSurfaces.indices) {
                val lg = largeUpwardSurfaces[k]
                if (abs(top.y0 - lg.y0) < 0.08f && boxesShareEdgeOrOverlap(top, lg, 0.06f)) {
                    val ovX = min(top.x1, lg.x1) - max(top.x0, lg.x0)
                    val ovZ = min(top.z1, lg.z1) - max(top.z0, lg.z0)
                    val hasSeamSide = if (ovZ > ovX) {
                        val seamX = if (abs(top.x0 - lg.x1) < abs(top.x1 - lg.x0)) top.x0 else top.x1
                        matchedSides.any { m -> abs(m.x0 - m.x1) < 0.08f && abs(m.x0 - seamX) < 0.12f }
                    } else {
                        val seamZ = if (abs(top.z0 - lg.z1) < abs(top.z1 - lg.z0)) top.z0 else top.z1
                        matchedSides.any { m -> abs(m.z0 - m.z1) < 0.08f && abs(m.z0 - seamZ) < 0.12f }
                    }
                    if (!hasSeamSide) {
                        blocksLargeEdge = false
                        break
                    }
                }
            }
            if (!blocksLargeEdge) continue

            // Extend downward across BSP horizontal face splits on the exact same vertical side planes
            var extended = true
            while (extended && (top.y1 - minBot) < 2.76f) {
                extended = false
                for (s in sides) {
                    if (abs(s.y1 - minBot) < 0.12f &&
                        s.y0 < minBot - 0.05f &&
                        (top.y1 - s.y0) <= 2.82f &&
                        s.x1 >= minX - 0.12f && s.x0 <= maxX + 0.12f &&
                        s.z1 >= minZ - 0.12f && s.z0 <= maxZ + 0.12f
                    ) {
                        val samePlane = matchedSides.any { m ->
                            (abs(s.x0 - s.x1) < 0.06f && abs(m.x0 - m.x1) < 0.06f && abs(s.x0 - m.x0) < 0.08f) ||
                                (abs(s.z0 - s.z1) < 0.06f && abs(m.z0 - m.z1) < 0.06f && abs(s.z0 - m.z0) < 0.08f)
                        }
                        if (samePlane) {
                            minBot = s.y0
                            extended = true
                        }
                    }
                }
            }

            val height = top.y1 - minBot
            if (height in 0.38f..2.82f && (maxX - minX) <= 3.45f && (maxZ - minZ) <= 3.45f) {
                resolved.add(Box6(minX - 0.07f, maxX + 0.07f, minBot - 0.06f, top.y1 + 0.09f, minZ - 0.07f, maxZ + 0.07f))
                topMatched[tIdx] = true
            }
        }

        // Step C: Resolve corner-tucked sibling crates whose sides are hidden flush against >= 2 adjacent resolved crates
        for ((tIdx, top) in mergedTops.withIndex()) {
            if (topMatched[tIdx]) continue
            val tdx = top.x1 - top.x0
            val tdz = top.z1 - top.z0
            if (tdx !in 0.70f..2.58f || tdz !in 0.70f..2.58f) continue
            var nearLarge = false
            for (k in largeUpwardSurfaces.indices) {
                val lg = largeUpwardSurfaces[k]
                if (abs(top.y0 - lg.y0) < 0.08f && boxesShareEdgeOrOverlap(top, lg, 0.06f)) {
                    nearLarge = true
                    break
                }
            }
            if (nearLarge) continue
            var touchCount = 0
            var matchedBottom = Float.POSITIVE_INFINITY
            for (c in resolved) {
                val origTopY = c.y1 - 0.09f
                if (abs(origTopY - top.y1) < 0.08f) {
                    val ovX = min(top.x1, c.x1) - max(top.x0, c.x0)
                    val ovZ = min(top.z1, c.z1) - max(top.z0, c.z0)
                    if ((ovX > 0.45f && ovZ >= -0.14f) || (ovZ > 0.45f && ovX >= -0.14f)) {
                        touchCount++
                        if (c.y0 < matchedBottom) matchedBottom = c.y0
                    }
                }
            }
            if (touchCount >= 2 && matchedBottom < top.y1 - 0.35f) {
                resolved.add(Box6(top.x0 - 0.07f, top.x1 + 0.07f, matchedBottom, top.y1 + 0.09f, top.z0 - 0.07f, top.z1 + 0.07f))
                topMatched[tIdx] = true
            }
        }
        return resolved
    }

    private fun isInsideCrate(
        x0: Float, x1: Float, y0: Float, y1: Float, z0: Float, z1: Float,
        ny: Float, crates: List<Box6>
    ): Boolean {
        if (x1 - x0 > 2.65f || z1 - z0 > 2.65f) return false
        val mx = (x0 + x1) * 0.5f
        val my = (y0 + y1) * 0.5f
        val mz = (z0 + z1) * 0.5f
        for (i in crates.indices) {
            val c = crates[i]
            if (mx !in c.x0..c.x1 || my !in c.y0..c.y1 || mz !in c.z0..c.z1) continue
            if (x0 < c.x0 - 0.16f || x1 > c.x1 + 0.16f || z0 < c.z0 - 0.16f || z1 > c.z1 + 0.16f) continue
            // Never let the street/ground slab resting under a crate bottom turn into crate wood
            if (ny > 0.70f && my < c.y1 - 0.25f) continue
            return true
        }
        return false
    }

    private fun hasCeilingAbove(mx: Float, my: Float, mz: Float, ceilingBoxes: List<Box6>): Boolean {
        for (i in ceilingBoxes.indices) {
            val c = ceilingBoxes[i]
            if (mx in (c.x0 - 0.15f)..(c.x1 + 0.15f) &&
                mz in (c.z0 - 0.15f)..(c.z1 + 0.15f) &&
                c.y0 in (my + 1.2f)..(my + 5.8f)
            ) {
                return true
            }
        }
        return false
    }

    private fun isArchSoffitArea(mx: Float, my: Float, mz: Float): Boolean {
        return (mx in 15.6f..20.2f && my in 7.9f..10.0f && mz in -47.4f..-45.3f) ||
            (mx in 17.3f..21.6f && my in 4.2f..5.9f && mz in -13.2f..-11.2f) ||
            (mx in 12.4f..13.6f && my in 9.3f..11.8f && mz in -64.4f..-61.5f) ||
            (mx in -29.6f..-25.7f && my in 2.8f..5.4f && mz in 3.7f..6.4f) ||
            (mx in -31.6f..-26.0f && my in 4.7f..7.8f && mz in -42.9f..-37.4f) ||
            (mx in -27.1f..-21.1f && my in 7.8f..9.2f && mz in 32.1f..37.8f) ||
            (mx in -20.1f..-15.2f && my in 1.8f..3.9f && mz in 51.8f..58.7f) ||
            (mx in -18.1f..-15.4f && my in 10.7f..11.5f && mz in -52.6f..-51.4f)
    }

    private fun isArchOpeningFace(mx: Float, my: Float, mz: Float): Boolean {
        return (mx in 17.3f..21.7f && my in 4.2f..6.0f && mz in -13.2f..-11.2f) ||
            (mx in 15.6f..20.2f && my in 7.8f..10.0f && mz in -47.4f..-45.3f) ||
            (mx in -29.6f..-25.7f && my in 2.8f..5.5f && mz in 3.7f..6.4f) ||
            (mx in -31.6f..-26.0f && my in 4.7f..7.9f && mz in -42.9f..-37.4f) ||
            (mx in -27.1f..-21.1f && my in 7.8f..9.3f && mz in 32.1f..37.8f) ||
            (mx in -20.1f..-15.2f && my in 1.8f..4.0f && mz in 51.8f..58.7f)
    }

    private fun classifySurface(
        x0: Float, x1: Float, y0: Float, y1: Float, z0: Float, z1: Float,
        mx: Float, my: Float, mz: Float,
        nx: Float, ny: Float, nz: Float,
        objKind: Int,
        isFuncWallCrate: Boolean,
        isFuncWallLamp: Boolean,
        objBox: Box6,
        mtlKind: Int,
        crateBoxes: List<Box6>,
        ceilingBoxes: List<Box6>,
        lampFuncWallBoxes: List<Box6>,
        worldLampBoxes: List<Box6>,
        out: FloatArray
    ): Box6? {
        val dx = x1 - x0
        val dy = y1 - y0
        val dz = z1 - z0

        // 1. Classic Hostage House Opera Radio
        if (objKind == OBJ_RADIO) {
            setColor(out, 0.92f, 0.88f, 0.84f, MAT_WOOD)
            return null
        }

        // 1b. Glowing Wall Sconces, Lanterns & Ceiling Lamp Panels (func_wall aaatrigger & world sconces)
        if (isFuncWallLamp && mtlKind != MTL_INVISIBLE) {
            setColor(out, 1.0f, 0.98f, 0.92f, MAT_LAMP)
            return objBox
        }
        if (objKind == OBJ_WORLD) {
            // Standalone decorative wall sconces & lanterns
            for (i in worldLampBoxes.indices) {
                val lb = worldLampBoxes[i]
                if (mx in lb.x0..lb.x1 && my in lb.y0..lb.y1 && mz in lb.z0..lb.z1 &&
                    maxOf(dx, dy, dz) <= 0.65f
                ) {
                    setColor(out, 1.0f, 0.98f, 0.92f, MAT_LAMP)
                    return lb
                }
            }
            // Long A wall sconce support bracket & Market stairwell arm -> solid dark wrought iron
            if ((mx in 17.45f..17.70f && my in 4.85f..5.16f && mz in -16.48f..-16.03f && maxOf(dx, dy, dz) <= 0.50f) ||
                (mx in -16.68f..-16.29f && my in 7.34f..7.95f && mz in 4.30f..4.69f && maxOf(dx, dy, dz) <= 0.85f)
            ) {
                setColor(out, 0.24f, 0.26f, 0.29f, MAT_STONE_PLINTH)
                return null
            }
            // Wrought-iron ceiling/wall housing directly backing a func_wall light strip
            if (maxOf(dx, dy, dz) <= 0.55f) {
                for (i in lampFuncWallBoxes.indices) {
                    val lb = lampFuncWallBoxes[i]
                    if (mx in (lb.x0 - 0.16f)..(lb.x1 + 0.16f) &&
                        my in (lb.y0 - 0.12f)..(lb.y1 + 0.45f) &&
                        mz in (lb.z0 - 0.16f)..(lb.z1 + 0.16f)
                    ) {
                        setColor(out, 0.24f, 0.26f, 0.29f, MAT_STONE_PLINTH)
                        return null
                    }
                }
            }
        }

        // 2. Masked entities: CT double wooden doors, hanging lamp/bell, wrought-iron balcony railings
        if (mtlKind == MTL_INVISIBLE || objKind == OBJ_ILLUSIONARY) {
            when {
                // CT courtyard wooden double doors
                mz >= 52.0f && my <= 3.6f && dy >= 1.2f ->
                    setColor(out, 0.96f, 0.94f, 0.92f, MAT_WOOD)
                // Hanging street lamp / lantern
                dy < 1.2f && dx < 0.8f && dz < 0.8f ->
                    setColor(out, 1.0f, 0.98f, 0.92f, MAT_LAMP)
                // Wrought iron railings, window grilles & balcony fences
                else ->
                    setColor(out, 1.0f, 1.0f, 1.0f, MAT_IRON)
            }
            return null
        }

        // 3. Market Canopies & Shop Awnings (placed before roofs so 4.5-5.85m canopies keep woven fabric look)
        val isUpperBlueCanopy = mx in 9.8f..18.2f && mz in 6.2f..13.4f && my in 4.45f..5.85f &&
            (ny > 0.45f || ny <= -0.70f || (abs(ny) <= 0.45f && dy <= 0.65f)) && max(dx, dz) >= 0.45f
        if (isUpperBlueCanopy) {
            setColor(out, 0.98f, 0.98f, 1.0f, MAT_CANOPY_BLUE)
            return null
        }
        // Exclude Market West projecting stone eave (x=[-11.5,-6.4], z=[1.7,5.5]) so it renders as clean plaster/soffit
        val isUpperMarketAwning = my in 4.45f..5.85f &&
            ((mx in 3.7f..9.6f && mz in 17.3f..20.2f) ||
                (mx in 13.7f..22.9f && mz in 16.9f..19.4f))
        val isLowerMarketStallAwning = mx in -11.2f..18.2f && mz in -4.5f..18.5f && my in 2.55f..4.65f
        if ((isUpperMarketAwning || isLowerMarketStallAwning) &&
            (ny in 0.45f..0.995f || (ny <= -0.70f && my >= 2.7f) || (abs(ny) <= 0.45f && dy <= 0.55f && isUpperMarketAwning)) &&
            max(dx, dz) >= 0.45f
        ) {
            val awningTone = ((floor(mx / 6f) + floor(mz / 6f)).toInt() and 3)
            when (awningTone) {
                0 -> setColor(out, 0.92f, 0.48f, 0.40f, MAT_AWNING) // Terracotta brick linen
                1 -> setColor(out, 0.54f, 0.64f, 0.46f, MAT_AWNING) // Olive sage woven cloth
                2 -> setColor(out, 0.94f, 0.88f, 0.76f, MAT_AWNING) // Warm unbleached canvas
                else -> setColor(out, 0.86f, 0.62f, 0.42f, MAT_AWNING) // Sunbaked ochre awning
            }
            return null
        }

        // 4. Crates, Market Wooden Stalls & Compact func_wall Props (large flat floor polygons never turn into crates)
        val isLowMarketStall = mx in -9.0f..17.5f && mz in -3.5f..16.5f &&
            my in 2.0f..3.6f && dy in 0.35f..1.45f && max(dx, dz) in 0.45f..2.6f && abs(ny) <= 0.35f
        val validFuncWallCrate = isFuncWallCrate && !(ny > 0.70f && max(dx, dz) > 2.65f)
        if (validFuncWallCrate || (my < 9.5f && isInsideCrate(x0, x1, y0, y1, z0, z1, ny, crateBoxes)) || isLowMarketStall) {
            setColor(out, 1.0f, 0.98f, 0.94f, MAT_WOOD)
            return null
        }

        // 5. Walkable-zone exclusions so upper T-Spawn, Apartments, Nha Hoa & Bridge, Ramps & Hostage F2 aren't misclassified as roofs
        val inHostageRoom = mx in 13.8f..26.2f && mz in -65.5f..-53.8f && my in 5.9f..9.8f
        val inHostageStairs = mx in 17.0f..25.5f && mz in -65.8f..-62.2f && my in 5.9f..9.7f
        val inAptWalkable = mx in -39.5f..-24.0f && mz in -45.0f..4.0f && my <= 6.75f
        val inNhaHoaBridge = mx in -24.2f..-17.5f && mz in -52.0f..-20.5f && my <= 6.75f
        val inNhaHoaFloor = mx in -24.5f..-4.2f && mz in -22.0f..5.5f && my <= 6.75f
        val inTSpawnWalkable = mz <= -45.5f && my <= 6.55f
        val inLongRamp = mx in 13.5f..24.5f && mz in -49.0f..-10.0f && my <= 6.55f
        val inMidTRamp = mx in -6.0f..5.0f && mz in -62.5f..-49.5f && my <= 6.55f
        val hasCeiling = hasCeilingAbove(mx, my, mz, ceilingBoxes)
        val inWalkableUpperArea = inHostageRoom || inHostageStairs || inAptWalkable ||
            inNhaHoaBridge || inNhaHoaFloor || inTSpawnWalkable || inLongRamp || inMidTRamp || hasCeiling

        // 6. Terracotta Sloped & Elevated Roofs (Image 3: covers Market, Mid, CT-Bridge & East Long roofs >= 4.70m)
        val isCtGreyTowerTop = ny >= 0.995f && mx < -18f && mz > 50f && my > 6.0f
        val isThinWallParapet = ny >= 0.995f && my < 9.5f && min(dx, dz) < 0.72f
        if (ny > 0.22f && !inWalkableUpperArea && !isCtGreyTowerTop && !isThinWallParapet &&
            (my >= 9.65f || my >= 4.70f)
        ) {
            val roofShift = (((floor(mx / 10f) + floor(mz / 10f)).toInt() and 1) * 0.04f) - 0.02f
            setColor(out, 0.98f + roofShift, 0.95f, 0.94f, MAT_ROOF_TILE)
            return null
        }

        // 7. Genuine Staircases Only (sloped ramps fall through to Step 8 so they keep the nearby street cobblestone color)
        val inTSpawnCellarStairs =
            (mx in -1.5f..3.6f && mz in -63.0f..-60.0f && my in 4.65f..6.05f) ||
                (mx in -5.5f..-1.0f && mz in -61.8f..-51.6f && my in 2.35f..4.60f)
        val inAptStairs =
            (mx in -37.5f..-35.5f && mz in -22.5f..-9.0f && my in 2.65f..6.05f) ||
                (mx in -32.8f..-24.4f && mz in -43.0f..-33.0f && my in 2.35f..6.05f)
        val inMidBalconyStairs = mx in -17.8f..-14.5f && mz in -8.5f..-5.2f && my in 5.40f..6.22f
        val inRealStaircase = inHostageStairs || inTSpawnCellarStairs || inAptStairs || inMidBalconyStairs

        if (inRealStaircase) {
            val isFlatStepTread = ny >= 0.992f && dy <= 0.06f && min(dx, dz) <= 0.85f &&
                !(inHostageStairs && my >= 9.25f)
            val isStepRiser = abs(ny) < 0.35f && dy <= 0.45f
            if (isFlatStepTread) {
                setColor(out, 1.0f, 1.0f, 1.0f, MAT_STONE_STAIR)
                return null
            } else if (isStepRiser) {
                setColor(out, 0.88f, 0.88f, 0.88f, MAT_STONE_STAIR)
                return null
            }
        }

        // 8. Walkable Floors & Sloped Ramps: Indoor Hardwood Planks vs Wine Cellar Brick vs Outdoor Cobblestone
        if (ny > 0.70f || (ny >= 0.45f && my < 6.65f)) {
            val inAptFloor = mx in -39.5f..-24.5f && mz in -35.0f..4.0f && my in 5.8f..7.0f
            val inNhaHoaRoomFloor = (mx in -24.2f..-4.8f && mz in -21.5f..5.2f && my in 5.0f..7.0f && hasCeiling) ||
                (mx in -24.2f..-5.2f && mz in -21.2f..-3.3f && my in 5.8f..7.0f)
            val inWineCellar = (mx <= -17.5f && mz in -58.0f..-36.0f && my < 5.6f) ||
                (mx in -18.0f..2.0f && mz in -62.0f..-46.0f && my < 4.5f)
            when {
                (inHostageRoom && my >= 7.5f) || inAptFloor || inNhaHoaRoomFloor ->
                    setColor(out, 0.96f, 0.94f, 0.92f, MAT_WOOD_FLOOR)
                inHostageRoom || inWineCellar ->
                    setColor(out, 1.0f, 1.0f, 1.0f, MAT_CELLAR_FLOOR)
                else ->
                    setColor(out, 1.0f, 1.0f, 1.0f, MAT_COBBLESTONE)
            }
            return null
        }

        // 9. Curved Arch Soffits (uniform stone masonry arch ring) vs Flat Ceilings & Tunnel Soffits
        if (ny in -0.96f..-0.15f && max(dx, dz) <= 2.5f && my < 12.0f && isArchSoffitArea(mx, my, mz)) {
            setColor(out, 1.0f, 1.0f, 1.0f, MAT_STONE_PLINTH)
            return null
        }
        if (ny < -0.50f) {
            setColor(out, 1.0f, 1.0f, 1.0f, MAT_CEILING)
            return null
        }

        // 10. Wall Trims, Cornices, CT Bridge Masonry & Smooth Ramp/Street Stone Plinth
        if (abs(ny) <= 0.30f && dy <= 0.22f && !isArchOpeningFace(mx, my, mz)) {
            if (my >= 8.0f) {
                setColor(out, 0.92f, 0.88f, 0.84f, MAT_WOOD_FLOOR)
            } else {
                setColor(out, 1.0f, 1.0f, 1.0f, MAT_STONE_PLINTH)
            }
            return null
        }

        // CT Bridge stone arches
        if (mx in -27.5f..-17.0f && mz in 40.0f..56.0f && my <= 3.1f) {
            setColor(out, 1.0f, 1.0f, 1.0f, MAT_STONE_PLINTH)
            return null
        }

        // West Cellar tunnel walls (brightened stone plinth)
        if (mx <= -18f && mz <= -38f && my < 5.6f) {
            setColor(out, 1.0f, 1.0f, 1.0f, MAT_STONE_PLINTH)
            return null
        }

        // 11. Varied Mediterranean Stucco House Facades (muted sun-bleached CS 1.6 cs_italy palette)
        val facadeShift = (((floor(mx / 16f) + floor(mz / 16f)).toInt() and 1) * 0.025f) - 0.012f
        when {
            // Hostage House: Muted Venetian terracotta-rose plaster
            mx >= 12f && mz <= -46f ->
                setColor(out, 0.92f + facadeShift, 0.72f, 0.63f, MAT_STUCCO)
            // T-Spawn Arch & Center Terrace: Pale warm sandstone
            mx in -18f..12f && mz <= -46f ->
                setColor(out, 0.94f, 0.89f + facadeShift, 0.80f, MAT_STUCCO)
            // West T-Alley buildings: Soft pale sage-stone
            mx < -18f && mz <= -46f ->
                setColor(out, 0.80f, 0.86f + facadeShift, 0.78f, MAT_STUCCO)
            // CT Spawn West Courtyard House: Soft muted peach-sand
            mx < -18f && mz >= 34f ->
                setColor(out, 0.93f, 0.84f + facadeShift, 0.73f, MAT_STUCCO)
            // CT Spawn Center & East Courtyard House: Crisp cool limestone
            mx >= -18f && mz >= 34f ->
                setColor(out, 0.92f + facadeShift, 0.92f, 0.90f, MAT_STUCCO)
            // West Bridge & Apartments side: Sun-bleached pale sand-beige
            mx < -18f && mz in -46f..34f ->
                setColor(out, 0.91f, 0.85f + facadeShift, 0.73f, MAT_STUCCO)
            // Mid-Arch CT Connector House: Crisp sunlit chalk-ivory
            mx in -18f..4f && mz in 20f..34f ->
                setColor(out, 0.94f + facadeShift, 0.92f, 0.88f, MAT_STUCCO)
            // Market West Square House: Pale muted sage-cream
            mx in -18f..-5f && mz in -14f..20f ->
                setColor(out, 0.80f, 0.86f + facadeShift, 0.80f, MAT_STUCCO)
            // Long A Corridor & Long East Alley Houses: Muted dusty rose-stone
            mx >= 14.5f && mz in -46f..20f ->
                setColor(out, 0.92f + facadeShift, 0.77f, 0.69f, MAT_STUCCO)
            // Market East Shopfronts: Soft muted clay-cream
            mx in -5f..14.5f && mz in -14f..22f ->
                setColor(out, 0.93f, 0.78f + facadeShift, 0.70f, MAT_STUCCO)
            // Mid-Left Courtyard Houses: Pale parchment-beige
            mx in -18f..-1f && mz in -46f..-14f ->
                setColor(out, 0.92f + facadeShift, 0.87f, 0.75f, MAT_STUCCO)
            // CT Mid East Corner House: Warm light travertine
            mx >= 4f && mz in 20f..34f ->
                setColor(out, 0.94f, 0.88f + facadeShift, 0.77f, MAT_STUCCO)
            // Mid-Right & Mid Plaza Houses: Pale neutral limestone cream
            else ->
                setColor(out, 0.93f, 0.90f + facadeShift, 0.84f, MAT_STUCCO)
        }
        return null
    }

    private data class PaintingQuadSpec(
        val matCode: Int,
        val cx: Float,
        val cy: Float,
        val cz: Float,
        val nx: Float,
        val nz: Float,
        val width: Float,
        val height: Float
    )

    private fun buildWallPaintings(): Pair<FloatArray, List<ObjMaterialBatch>> {
        val specs = listOf(
            // 1. T-Spawn large arched Renaissance fresco on wide back wall (Image 5)
            PaintingQuadSpec(matCode = 12, cx = 5.90f, cy = 8.95f, cz = -47.17f, nx = 0f, nz = -1f, width = 2.60f, height = 3.10f),
            // 2. T-Spawn west terrace Tuscan villa & cypress oil painting
            PaintingQuadSpec(matCode = 13, cx = -11.60f, cy = 8.20f, cz = -52.80f, nx = 0f, nz = 1f, width = 2.00f, height = 1.45f),
            // 3. CT Spawn courtyard tall arched Italian fresco
            PaintingQuadSpec(matCode = 12, cx = -13.15f, cy = 2.75f, cz = 51.99f, nx = 0f, nz = -1f, width = 1.85f, height = 2.40f),
            // 4. CT Spawn back yard Tuscan landscape painting
            PaintingQuadSpec(matCode = 13, cx = -15.80f, cy = 2.70f, cz = 60.52f, nx = 0f, nz = -1f, width = 1.85f, height = 1.45f),
            // 5. Mid Plaza wide east corridor Venetian archway painting
            PaintingQuadSpec(matCode = 14, cx = 0.38f, cy = 4.15f, cz = -24.80f, nx = -1f, nz = 0f, width = 1.95f, height = 1.50f),
            // 6. Mid-North wide east corridor arched fresco
            PaintingQuadSpec(matCode = 12, cx = 0.38f, cy = 4.35f, cz = -37.10f, nx = -1f, nz = 0f, width = 1.85f, height = 2.20f),
            // 7. Long A / Market east wall Tuscan cypress painting
            PaintingQuadSpec(matCode = 13, cx = 12.97f, cy = 4.15f, cz = -14.20f, nx = -1f, nz = 0f, width = 1.95f, height = 1.50f),
            // 8. Market square south wall Venetian still-life arch painting
            PaintingQuadSpec(matCode = 14, cx = -3.15f, cy = 4.15f, cz = 12.97f, nx = 0f, nz = -1f, width = 1.95f, height = 1.50f),

            // 16..17: Faux Shuttered Italian Windows on tall house facades (verified flush against real stucco walls)
            PaintingQuadSpec(matCode = 16, cx = -11.82f, cy = 4.80f, cz = 35.50f, nx = -1f, nz = 0f, width = 1.50f, height = 2.15f),
            PaintingQuadSpec(matCode = 17, cx = -11.82f, cy = 4.80f, cz = 39.50f, nx = -1f, nz = 0f, width = 1.50f, height = 2.15f),
            PaintingQuadSpec(matCode = 16, cx = -11.82f, cy = 7.60f, cz = 35.50f, nx = -1f, nz = 0f, width = 1.38f, height = 1.95f),
            PaintingQuadSpec(matCode = 16, cx = -11.82f, cy = 7.60f, cz = 39.50f, nx = -1f, nz = 0f, width = 1.38f, height = 1.95f),
            PaintingQuadSpec(matCode = 17, cx = -18.50f, cy = 4.80f, cz = 51.99f, nx = 0f, nz = -1f, width = 1.48f, height = 2.10f),
            PaintingQuadSpec(matCode = 16, cx = -24.50f, cy = 4.80f, cz = 51.99f, nx = 0f, nz = -1f, width = 1.48f, height = 2.10f),
            PaintingQuadSpec(matCode = 16, cx = -15.50f, cy = 7.60f, cz = 60.52f, nx = 0f, nz = -1f, width = 1.40f, height = 2.00f),
            PaintingQuadSpec(matCode = 17, cx = -20.50f, cy = 7.60f, cz = 60.52f, nx = 0f, nz = -1f, width = 1.40f, height = 2.00f),
            PaintingQuadSpec(matCode = 17, cx = 8.00f, cy = 7.80f, cz = 1.66f, nx = 0f, nz = 1f, width = 1.42f, height = 2.00f),
            PaintingQuadSpec(matCode = 16, cx = 12.60f, cy = 7.80f, cz = 1.66f, nx = 0f, nz = 1f, width = 1.42f, height = 2.00f),
            PaintingQuadSpec(matCode = 16, cx = 3.28f, cy = 7.50f, cz = 3.40f, nx = 1f, nz = 0f, width = 1.42f, height = 2.00f),
            PaintingQuadSpec(matCode = 17, cx = 3.28f, cy = 7.50f, cz = 7.60f, nx = 1f, nz = 0f, width = 1.42f, height = 2.00f),
            PaintingQuadSpec(matCode = 16, cx = -5.31f, cy = 7.40f, cz = 7.00f, nx = -1f, nz = 0f, width = 1.40f, height = 1.95f),
            PaintingQuadSpec(matCode = 16, cx = -5.25f, cy = 8.10f, cz = -18.50f, nx = 1f, nz = 0f, width = 1.50f, height = 2.15f),
            PaintingQuadSpec(matCode = 17, cx = -5.25f, cy = 8.10f, cz = -34.00f, nx = 1f, nz = 0f, width = 1.50f, height = 2.15f),
            PaintingQuadSpec(matCode = 16, cx = -5.25f, cy = 8.10f, cz = -41.50f, nx = 1f, nz = 0f, width = 1.50f, height = 2.15f),
            PaintingQuadSpec(matCode = 17, cx = -5.25f, cy = 5.15f, cz = -18.50f, nx = 1f, nz = 0f, width = 1.42f, height = 2.00f),
            PaintingQuadSpec(matCode = 16, cx = -5.25f, cy = 5.15f, cz = -34.00f, nx = 1f, nz = 0f, width = 1.42f, height = 2.00f),
            PaintingQuadSpec(matCode = 17, cx = 0.38f, cy = 7.80f, cz = -25.00f, nx = -1f, nz = 0f, width = 1.45f, height = 2.10f),
            PaintingQuadSpec(matCode = 16, cx = 0.38f, cy = 7.80f, cz = -37.00f, nx = -1f, nz = 0f, width = 1.45f, height = 2.10f),
            PaintingQuadSpec(matCode = 16, cx = 3.00f, cy = 10.60f, cz = -47.17f, nx = 0f, nz = -1f, width = 1.45f, height = 2.10f),
            PaintingQuadSpec(matCode = 17, cx = 9.50f, cy = 10.60f, cz = -47.17f, nx = 0f, nz = -1f, width = 1.45f, height = 2.10f),

            // 18..19: Market Square Counter-Strike Game Posters (raised cleanly above 4.07m cornice)
            PaintingQuadSpec(matCode = 18, cx = 3.28f, cy = 5.08f, cz = 4.20f, nx = 1f, nz = 0f, width = 1.45f, height = 2.00f),
            PaintingQuadSpec(matCode = 19, cx = 3.28f, cy = 5.08f, cz = 7.40f, nx = 1f, nz = 0f, width = 1.45f, height = 2.00f),
            PaintingQuadSpec(matCode = 19, cx = 11.40f, cy = 4.92f, cz = 1.66f, nx = 0f, nz = 1f, width = 1.40f, height = 1.80f),
            PaintingQuadSpec(matCode = 18, cx = 14.30f, cy = 4.92f, cz = 1.66f, nx = 0f, nz = 1f, width = 1.40f, height = 1.80f),
            PaintingQuadSpec(matCode = 18, cx = 12.00f, cy = 4.92f, cz = 19.88f, nx = 0f, nz = -1f, width = 1.40f, height = 1.80f),

            // 20..21: Closed Ground-Floor Wooden Italian Street Doors (flush with exact street curbs, verified open front)
            // CT Spawn (floor y=0.0)
            PaintingQuadSpec(matCode = 20, cx = -11.82f, cy = 1.32f, cz = 37.50f, nx = -1f, nz = 0f, width = 1.60f, height = 2.64f),
            PaintingQuadSpec(matCode = 21, cx = -18.00f, cy = 1.32f, cz = 60.52f, nx = 0f, nz = -1f, width = 1.60f, height = 2.64f),
            // West Alley / Hanh Lang Tay (floor y=2.24)
            PaintingQuadSpec(matCode = 20, cx = -21.98f, cy = 3.56f, cz = 3.50f, nx = -1f, nz = 0f, width = 1.55f, height = 2.64f),
            PaintingQuadSpec(matCode = 21, cx = -21.98f, cy = 3.56f, cz = 12.00f, nx = -1f, nz = 0f, width = 1.55f, height = 2.64f),
            PaintingQuadSpec(matCode = 21, cx = -26.79f, cy = 3.56f, cz = 8.00f, nx = 1f, nz = 0f, width = 1.55f, height = 2.64f),
            PaintingQuadSpec(matCode = 20, cx = -26.79f, cy = 3.56f, cz = 19.00f, nx = 1f, nz = 0f, width = 1.55f, height = 2.64f),
            PaintingQuadSpec(matCode = 20, cx = -25.20f, cy = 3.56f, cz = -3.22f, nx = 0f, nz = 1f, width = 1.60f, height = 2.64f),
            // Mid Plaza / Duong Giua (floor y=2.24)
            PaintingQuadSpec(matCode = 20, cx = -5.25f, cy = 3.56f, cz = -16.50f, nx = 1f, nz = 0f, width = 1.65f, height = 2.64f),
            PaintingQuadSpec(matCode = 21, cx = -5.25f, cy = 3.56f, cz = -30.50f, nx = 1f, nz = 0f, width = 1.65f, height = 2.64f),
            PaintingQuadSpec(matCode = 20, cx = -5.25f, cy = 3.56f, cz = -41.50f, nx = 1f, nz = 0f, width = 1.60f, height = 2.64f),
            PaintingQuadSpec(matCode = 20, cx = 0.38f, cy = 3.56f, cz = -29.50f, nx = -1f, nz = 0f, width = 1.65f, height = 2.64f),
            PaintingQuadSpec(matCode = 21, cx = 0.38f, cy = 3.56f, cz = -41.50f, nx = -1f, nz = 0f, width = 1.60f, height = 2.64f),
            PaintingQuadSpec(matCode = 20, cx = 6.80f, cy = 3.56f, cz = -21.92f, nx = 0f, nz = 1f, width = 1.70f, height = 2.64f),
            PaintingQuadSpec(matCode = 21, cx = 12.97f, cy = 3.56f, cz = -16.80f, nx = -1f, nz = 0f, width = 1.65f, height = 2.64f),
            // Market Square (floor y=2.24)
            PaintingQuadSpec(matCode = 20, cx = 3.28f, cy = 3.56f, cz = 5.80f, nx = 1f, nz = 0f, width = 1.50f, height = 2.64f),
            PaintingQuadSpec(matCode = 21, cx = 12.85f, cy = 3.56f, cz = 1.66f, nx = 0f, nz = 1f, width = 1.38f, height = 2.64f),
            // T-Spawn Courtyard (floor y=6.10)
            PaintingQuadSpec(matCode = 20, cx = 2.80f, cy = 7.42f, cz = -47.17f, nx = 0f, nz = -1f, width = 1.65f, height = 2.64f),
            PaintingQuadSpec(matCode = 21, cx = 9.60f, cy = 7.42f, cz = -47.17f, nx = 0f, nz = -1f, width = 1.65f, height = 2.64f)
        ).sortedBy { it.matCode }

        val stride = ObjMapMesh.OBJ_STRIDE_FLOATS
        val triCount = specs.size * 2
        val data = FloatArray(triCount * 3 * stride)
        val batches = ArrayList<ObjMaterialBatch>(10)

        var vertCursor = 0
        var idx = 0
        while (idx < specs.size) {
            val matCode = specs[idx].matCode
            val batchStart = vertCursor
            val matKind = matCode / 10f
            while (idx < specs.size && specs[idx].matCode == matCode) {
                val p = specs[idx]
                // Viewer looks -normal, so screen-right = (-n) x up = (nz, 0, -nx) so text reads left-to-right
                val rx = p.nz
                val rz = -p.nx
                val hw = p.width * 0.5f
                val hh = p.height * 0.5f

                // Corners: BL, BR, TR, TL (v=0 is bitmap top = y+hh; v=1 is bitmap bottom = y-hh)
                val blX = p.cx - rx * hw; val blY = p.cy - hh; val blZ = p.cz - rz * hw
                val brX = p.cx + rx * hw; val brY = p.cy - hh; val brZ = p.cz + rz * hw
                val trX = p.cx + rx * hw; val trY = p.cy + hh; val trZ = p.cz + rz * hw
                val tlX = p.cx - rx * hw; val tlY = p.cy + hh; val tlZ = p.cz - rz * hw

                fun putVert(x: Float, y: Float, z: Float, u: Float, v: Float) {
                    val off = vertCursor * stride
                    data[off] = x; data[off + 1] = y; data[off + 2] = z
                    data[off + 3] = p.nx; data[off + 4] = 0f; data[off + 5] = p.nz
                    data[off + 6] = u; data[off + 7] = v
                    data[off + 8] = 1f; data[off + 9] = 1f; data[off + 10] = 1f; data[off + 11] = matKind
                    vertCursor++
                }

                putVert(blX, blY, blZ, 0f, 1f)
                putVert(brX, brY, brZ, 1f, 1f)
                putVert(trX, trY, trZ, 1f, 0f)

                putVert(blX, blY, blZ, 0f, 1f)
                putVert(trX, trY, trZ, 1f, 0f)
                putVert(tlX, tlY, tlZ, 0f, 0f)
                idx++
            }
            batches.add(ObjMaterialBatch(matCode = matCode, startVertex = batchStart, vertexCount = vertCursor - batchStart))
        }
        return data to batches
    }

    private fun setColor(out: FloatArray, r: Float, g: Float, b: Float, matKind: Float) {
        out[0] = r.coerceIn(0f, 1f)
        out[1] = g.coerceIn(0f, 1f)
        out[2] = b.coerceIn(0f, 1f)
        out[3] = matKind
    }

    private fun emitVertex(
        out: FloatArray,
        offset: Int,
        x: Float, y: Float, z: Float,
        vnIndex: Int,
        nData: FloatArray,
        fnx: Float, fny: Float, fnz: Float,
        dx: Float, dz: Float,
        matCode: Int,
        rgba: FloatArray,
        lampBox: Box6?
    ) {
        var nx = fnx
        var ny = fny
        var nz = fnz
        if (vnIndex >= 0) {
            val base = vnIndex * 3
            val vx = nData[base]
            val vy = nData[base + 1]
            val vz = nData[base + 2]
            val len = sqrt(vx * vx + vy * vy + vz * vz)
            if (len > 1e-4f) {
                nx = vx / len
                ny = vy / len
                nz = vz / len
            }
        }
        val u: Float
        val v: Float
        val isCrateSurface = matCode == 6 && rgba[0] > 0.95f
        when {
            matCode == 15 && lampBox != null -> {
                val lx = (lampBox.x1 - lampBox.x0).coerceAtLeast(0.05f)
                val ly = (lampBox.y1 - lampBox.y0).coerceAtLeast(0.05f)
                val lz = (lampBox.z1 - lampBox.z0).coerceAtLeast(0.05f)
                if (abs(ny) > 0.7f) {
                    u = ((x - lampBox.x0) / lx).coerceIn(0f, 1f)
                    v = ((z - lampBox.z0) / lz).coerceIn(0f, 1f)
                } else {
                    val hU = if (abs(nx) > abs(nz)) ((z - lampBox.z0) / lz) else ((x - lampBox.x0) / lx)
                    u = hU.coerceIn(0f, 1f)
                    v = (1f - ((y - lampBox.y0) / ly)).coerceIn(0f, 1f)
                }
            }
            isCrateSurface && abs(ny) > 0.7f -> {
                u = x * 0.56f
                v = z * 0.56f
            }
            isCrateSurface -> {
                u = (if (abs(nx) > abs(nz)) z else x) * 0.56f
                v = -y * 0.56f
            }
            matCode == 10 && abs(ny) > 0.7f -> {
                // Align stone stair tread bands so dark #4A4947 edge aligns with step rise
                if (dx > dz) {
                    u = x * 0.45f
                    v = z * 0.72f
                } else {
                    u = z * 0.45f
                    v = x * 0.72f
                }
            }
            abs(ny) > 0.7f -> {
                u = x * 0.45f
                v = z * 0.45f
            }
            matCode == 2 -> {
                // Terracotta barrel tiles run down the roof slope
                u = (if (abs(nx) > abs(nz)) z else x) * 0.45f
                v = -y * 0.55f
            }
            else -> {
                u = (if (abs(nx) > abs(nz)) z else x) * 0.36f
                v = -y * 0.36f
            }
        }
        out[offset] = x
        out[offset + 1] = y
        out[offset + 2] = z
        out[offset + 3] = nx
        out[offset + 4] = ny
        out[offset + 5] = nz
        out[offset + 6] = u
        out[offset + 7] = v
        out[offset + 8] = rgba[0]
        out[offset + 9] = rgba[1]
        out[offset + 10] = rgba[2]
        out[offset + 11] = rgba[3]
    }

    private class FloorTriXZ(
        val x0: Float, val x1: Float, val z0: Float, val z1: Float,
        val ax: Float, val az: Float,
        val bx: Float, val bz: Float,
        val cx: Float, val cz: Float
    )

    private fun buildFlatFloorGrid(
        validTris: Int,
        triCoords: FloatArray,
        triNormals: FloatArray,
        triBounds: FloatArray,
        triObjKinds: IntArray,
        triMtlKinds: IntArray
    ): HashMap<Long, ArrayList<FloorTriXZ>> {
        val grid = HashMap<Long, ArrayList<FloorTriXZ>>(1024)
        for (t in 0 until validTris) {
            if (triMtlKinds[t] == MTL_INVISIBLE) continue
            val ok = triObjKinds[t]
            if (ok == OBJ_WALL || ok == OBJ_ILLUSIONARY) continue
            val ny = triNormals[t * 3 + 1]
            if (ny <= 0.92f) continue
            val b = t * 6
            val y0 = triBounds[b + 2]; val y1 = triBounds[b + 3]
            if (y1 - y0 > 0.08f) continue
            val my = (y0 + y1) * 0.5f
            val lvlIdx = when {
                my in -0.10f..0.30f -> 0
                my in 1.90f..2.38f -> 1
                my in 5.95f..6.45f -> 2
                else -> -1
            }
            if (lvlIdx < 0) continue
            val c = t * 9
            val ft = FloorTriXZ(
                triBounds[b], triBounds[b + 1], triBounds[b + 4], triBounds[b + 5],
                triCoords[c], triCoords[c + 2],
                triCoords[c + 3], triCoords[c + 5],
                triCoords[c + 6], triCoords[c + 8]
            )
            val gx0 = floor((ft.x0 - 0.05f) * 0.5f).toInt()
            val gx1 = floor((ft.x1 + 0.05f) * 0.5f).toInt()
            val gz0 = floor((ft.z0 - 0.05f) * 0.5f).toInt()
            val gz1 = floor((ft.z1 + 0.05f) * 0.5f).toInt()
            for (gx in gx0..gx1) {
                for (gz in gz0..gz1) {
                    val key = floorCellKey(lvlIdx, gx, gz)
                    grid.getOrPut(key) { ArrayList(4) }.add(ft)
                }
            }
        }
        return grid
    }

    private fun floorCellKey(lvlIdx: Int, gx: Int, gz: Int): Long {
        return (lvlIdx.toLong() shl 40) or ((gx.toLong() and 0xFFFFFL) shl 20) or (gz.toLong() and 0xFFFFFL)
    }

    private fun hasFloorPointXZ(px: Float, pz: Float, lvlIdx: Int, grid: HashMap<Long, ArrayList<FloorTriXZ>>): Boolean {
        val gx = floor(px * 0.5f).toInt()
        val gz = floor(pz * 0.5f).toInt()
        val bucket = grid[floorCellKey(lvlIdx, gx, gz)] ?: return false
        for (i in 0 until bucket.size) {
            val f = bucket[i]
            if (px < f.x0 - 0.05f || px > f.x1 + 0.05f || pz < f.z0 - 0.05f || pz > f.z1 + 0.05f) continue
            val d1 = (px - f.bx) * (f.az - f.bz) - (f.ax - f.bx) * (pz - f.bz)
            val d2 = (px - f.cx) * (f.bz - f.cz) - (f.bx - f.cx) * (pz - f.cz)
            val d3 = (px - f.ax) * (f.cz - f.az) - (f.cx - f.ax) * (pz - f.az)
            val hasNeg = d1 < -0.02f || d2 < -0.02f || d3 < -0.02f
            val hasPos = d1 > 0.02f || d2 > 0.02f || d3 > 0.02f
            if (!(hasNeg && hasPos)) return true
        }
        return false
    }

    private fun detectWainscotMatKind(
        ax: Float, az: Float, bx: Float, bz: Float, cx: Float, cz: Float,
        y0: Float, y1: Float, nx: Float, nz: Float,
        grid: HashMap<Long, ArrayList<FloorTriXZ>>
    ): Float {
        // Horizontal endpoints of the wall triangle along its dominant axis
        var pAx = ax; var pAz = az; var pBx = ax; var pBz = az
        fun consider(px: Float, pz: Float) {
            if (px < pAx || (px == pAx && pz < pAz)) { pAx = px; pAz = pz }
            if (px > pBx || (px == pBx && pz > pBz)) { pBx = px; pBz = pz }
        }
        consider(bx, bz); consider(cx, cz)
        val nLen = sqrt(nx * nx + nz * nz)
        if (nLen < 1e-4f) return 0f
        val ox = (nx / nLen) * 0.45f
        val oz = (nz / nLen) * 0.45f

        for (lvlIdx in 0..2) {
            val lvlY = when (lvlIdx) { 0 -> 0.0f; 1 -> 2.03f; else -> 6.10f }
            if (y0 > lvlY + 0.68f || y1 < lvlY - 0.15f) continue
            val t1x = pAx + (pBx - pAx) * 0.15f + ox
            val t1z = pAz + (pBz - pAz) * 0.15f + oz
            val t2x = pAx + (pBx - pAx) * 0.50f + ox
            val t2z = pAz + (pBz - pAz) * 0.50f + oz
            val t3x = pAx + (pBx - pAx) * 0.85f + ox
            val t3z = pAz + (pBz - pAz) * 0.85f + oz
            if (hasFloorPointXZ(t1x, t1z, lvlIdx, grid) &&
                hasFloorPointXZ(t2x, t2z, lvlIdx, grid) &&
                hasFloorPointXZ(t3x, t3z, lvlIdx, grid)
            ) {
                return when (lvlIdx) { 0 -> MAT_STUCCO_W0; 1 -> MAT_STUCCO_W2; else -> MAT_STUCCO_W6 }
            }
        }
        return 0f
    }

    private fun splitWhitespace(line: String, startOffset: Int): List<String> {
        val result = ArrayList<String>(4)
        var i = startOffset
        val n = line.length
        while (i < n) {
            while (i < n && line[i] <= ' ') i++
            if (i >= n) break
            val start = i
            while (i < n && line[i] > ' ') i++
            result.add(line.substring(start, i))
        }
        return result
    }
}
