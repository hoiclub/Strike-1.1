package com.example.game.engine

import com.example.game.map.MapBlock
import com.example.game.map.ObjMapMesh
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object PhysicsAndRaycast {

    const val PLAYER_RADIUS = 0.30f
    private const val STEP_HEIGHT = 0.56f
    private const val GRAVITY = 21.5f

    data class WorldRayHit(
        val distance: Float,
        val hitX: Float,
        val hitY: Float,
        val hitZ: Float,
        val normalX: Float,
        val normalY: Float,
        val normalZ: Float
    )

    data class CombatantRayHit(
        val combatant: Combatant,
        val distance: Float,
        val zone: HitZone,
        val hitX: Float,
        val hitY: Float,
        val hitZ: Float
    )

    fun moveAndCollide(
        entity: Combatant,
        wishVx: Float,
        wishVz: Float,
        jumpPressed: Boolean,
        dt: Float,
        blocks: List<MapBlock>,
        worldMinX: Float,
        worldMaxX: Float,
        worldMinZ: Float,
        worldMaxZ: Float,
        objMesh: ObjMapMesh? = null
    ) {
        if (objMesh != null) {
            moveAndCollideObj(
                entity, wishVx, wishVz, jumpPressed, dt, objMesh,
                worldMinX, worldMaxX, worldMinZ, worldMaxZ
            )
            return
        }

        val accel = if (entity.onGround) 13f else 3.5f
        val blend = (accel * dt).coerceIn(0f, 1f)
        entity.vx += (wishVx - entity.vx) * blend
        entity.vz += (wishVz - entity.vz) * blend

        if (jumpPressed && entity.onGround) {
            entity.vy = 7.4f
            entity.onGround = false
        }

        entity.vy -= GRAVITY * dt

        val height = entity.bodyHeight()
        val dx = entity.vx * dt
        val dz = entity.vz * dt

        // Move X with stair stepping
        var nx = (entity.x + dx).coerceIn(worldMinX + PLAYER_RADIUS, worldMaxX - PLAYER_RADIUS)
        if (collidesAny(nx, entity.y, entity.z, PLAYER_RADIUS, height, blocks)) {
            if (!collidesAny(nx, entity.y + STEP_HEIGHT, entity.z, PLAYER_RADIUS, height, blocks)) {
                entity.y += STEP_HEIGHT
            } else {
                nx = entity.x
                entity.vx = 0f
            }
        }
        entity.x = nx

        // Move Z with stair stepping
        var nz = (entity.z + dz).coerceIn(worldMinZ + PLAYER_RADIUS, worldMaxZ - PLAYER_RADIUS)
        if (collidesAny(entity.x, entity.y, nz, PLAYER_RADIUS, height, blocks)) {
            if (!collidesAny(entity.x, entity.y + STEP_HEIGHT, nz, PLAYER_RADIUS, height, blocks)) {
                entity.y += STEP_HEIGHT
            } else {
                nz = entity.z
                entity.vz = 0f
            }
        }
        entity.z = nz

        // Move Y (gravity & ground snap)
        val ny = entity.y + entity.vy * dt
        val floorY = findFloorBelow(entity.x, entity.y + 0.35f, entity.z, PLAYER_RADIUS, blocks, null)
        if (ny <= floorY) {
            entity.y = floorY
            entity.vy = 0f
            entity.onGround = true
        } else {
            // Check ceiling collision
            if (entity.vy > 0f && collidesAny(entity.x, ny, entity.z, PLAYER_RADIUS, height, blocks)) {
                entity.vy = 0f
            } else {
                entity.y = ny
                entity.onGround = false
            }
        }
    }

    private fun moveAndCollideObj(
        entity: Combatant,
        wishVx: Float,
        wishVz: Float,
        jumpPressed: Boolean,
        dt: Float,
        mesh: ObjMapMesh,
        worldMinX: Float,
        worldMaxX: Float,
        worldMinZ: Float,
        worldMaxZ: Float
    ) {
        val accel = if (entity.onGround) 13f else 3.5f
        val blend = (accel * dt).coerceIn(0f, 1f)
        entity.vx += (wishVx - entity.vx) * blend
        entity.vz += (wishVz - entity.vz) * blend

        if (jumpPressed && entity.onGround) {
            entity.vy = 7.4f
            entity.onGround = false
        }

        entity.vy -= GRAVITY * dt

        val height = entity.bodyHeight()
        val totalDx = entity.vx * dt
        val totalDz = entity.vz * dt
        val horizDist = sqrt(totalDx * totalDx + totalDz * totalDz)
        val subSteps = max(1, ceil((horizDist / 0.12f).toDouble()).toInt()).coerceAtMost(8)
        val stepDx = totalDx / subSteps
        val stepDz = totalDz / subSteps

        val outPos = FloatArray(3)
        for (s in 0 until subSteps) {
            val prevX = entity.x
            val prevZ = entity.z
            val targetX = (prevX + stepDx).coerceIn(worldMinX + PLAYER_RADIUS, worldMaxX - PLAYER_RADIUS)
            val targetZ = (prevZ + stepDz).coerceIn(worldMinZ + PLAYER_RADIUS, worldMaxZ - PLAYER_RADIUS)

            // Candidate A: normal horizontal push-out at current foot Y
            resolveCapsuleHorizontalObj(
                targetX, entity.y, targetZ,
                PLAYER_RADIUS, height,
                minClearFootOffset = 0.22f,
                mesh = mesh,
                outResult = outPos
            )
            var chosenX = outPos[0].coerceIn(worldMinX + PLAYER_RADIUS, worldMaxX - PLAYER_RADIUS)
            var chosenY = entity.y
            var chosenZ = outPos[1].coerceIn(worldMinZ + PLAYER_RADIUS, worldMaxZ - PLAYER_RADIUS)
            val hitNormalX = outPos[2]

            val progressA = (chosenX - prevX) * stepDx + (chosenZ - prevZ) * stepDz
            val desiredMagSq = stepDx * stepDx + stepDz * stepDz

            // Candidate B: stair/curb climb if blocked horizontally while grounded
            if (entity.onGround && desiredMagSq > 1e-8f && progressA < desiredMagSq * 0.65f) {
                val liftY = entity.y + STEP_HEIGHT
                resolveCapsuleHorizontalObj(
                    targetX, liftY, targetZ,
                    PLAYER_RADIUS, height,
                    minClearFootOffset = 0.18f,
                    mesh = mesh,
                    outResult = outPos
                )
                val stepX = outPos[0].coerceIn(worldMinX + PLAYER_RADIUS, worldMaxX - PLAYER_RADIUS)
                val stepZ = outPos[1].coerceIn(worldMinZ + PLAYER_RADIUS, worldMaxZ - PLAYER_RADIUS)
                val progressB = (stepX - prevX) * stepDx + (stepZ - prevZ) * stepDz
                if (progressB > progressA + 1e-5f) {
                    val stepFloor = findFloorBelowObj(stepX, liftY + 0.10f, stepZ, PLAYER_RADIUS * 1.08f, mesh)
                    if (stepFloor > entity.y + 0.02f &&
                        stepFloor <= entity.y + STEP_HEIGHT + 0.06f &&
                        hasHeadroomObj(stepX, stepFloor, stepZ, height, mesh)
                    ) {
                        chosenX = stepX
                        chosenY = stepFloor
                        chosenZ = stepZ
                    }
                }
            }

            // If we hit a wall and barely moved horizontally, damp velocity component into wall
            val movedDx = chosenX - prevX
            val movedDz = chosenZ - prevZ
            if (hitNormalX > 0.5f && desiredMagSq > 1e-7f) {
                val movedSq = movedDx * movedDx + movedDz * movedDz
                if (movedSq < desiredMagSq * 0.12f) {
                    entity.vx *= 0.35f
                    entity.vz *= 0.35f
                }
            }

            entity.x = chosenX
            entity.y = chosenY
            entity.z = chosenZ
        }

        // Vertical motion & ground snap
        val ny = entity.y + entity.vy * dt
        val floorY = findFloorBelowObj(entity.x, entity.y + 0.35f, entity.z, PLAYER_RADIUS * 0.96f, mesh)
        if (ny <= floorY) {
            entity.y = floorY
            entity.vy = 0f
            entity.onGround = true
        } else {
            if (entity.vy > 0f && !hasHeadroomObj(entity.x, ny, entity.z, height, mesh)) {
                entity.vy = 0f
            } else {
                entity.y = ny
                entity.onGround = false
            }
        }
    }

    /**
     * Resolves horizontal capsule vs OBJ triangles by pushing out in XZ against any triangle
     * overlapping [footY + minClearFootOffset .. footY + height - 0.06f].
     * Floor-facing triangles (ny >= 0.72f) below footY + 0.30f are ignored so ramps/floors don't push sideways.
     * outResult[0] = x, outResult[1] = z, outResult[2] = 1f if collided else 0f.
     */
    private fun resolveCapsuleHorizontalObj(
        startX: Float,
        footY: Float,
        startZ: Float,
        radius: Float,
        height: Float,
        minClearFootOffset: Float,
        mesh: ObjMapMesh,
        outResult: FloatArray
    ) {
        var cx = startX
        var cz = startZ
        var anyHit = 0f

        val capMinY = footY + minClearFootOffset
        val capMaxY = footY + height - 0.06f
        val sampleYs = floatArrayOf(
            capMinY + 0.08f,
            footY + height * 0.55f,
            (capMaxY - 0.12f).coerceAtLeast(capMinY + 0.08f)
        )

        val (marks, token) = mesh.nextQueryStamp()
        val coords = mesh.triCoords
        val normals = mesh.triNormals
        val bounds = mesh.triBounds
        val offsets = mesh.cellOffsets
        val indices = mesh.cellTriIndices
        val rSq = radius * radius

        val c0x = mesh.cellX(cx - radius - 0.1f)
        val c1x = mesh.cellX(cx + radius + 0.1f)
        val c0z = mesh.cellZ(cz - radius - 0.1f)
        val c1z = mesh.cellZ(cz + radius + 0.1f)

        // Two relaxation passes prevent corner wedge oscillation
        for (pass in 0 until 2) {
            for (czCell in c0z..c1z) {
                val rowBase = czCell * mesh.gridCols
                for (cxCell in c0x..c1x) {
                    val cellIdx = rowBase + cxCell
                    val startIdx = offsets[cellIdx]
                    val endIdx = offsets[cellIdx + 1]
                    for (k in startIdx until endIdx) {
                        val t = indices[k]
                        if (pass == 0) {
                            if (marks[t] == token) continue
                            marks[t] = token
                        }

                        val bOff = t * 6
                        if (cx + radius <= bounds[bOff] || cx - radius >= bounds[bOff + 1]) continue
                        if (capMaxY <= bounds[bOff + 2] || capMinY >= bounds[bOff + 3]) continue
                        if (cz + radius <= bounds[bOff + 4] || cz - radius >= bounds[bOff + 5]) continue

                        val nOff = t * 3
                        val tny = normals[nOff + 1]
                        // Purely flat walkable floor surfaces below hip height are floors, not walls
                        if (tny >= 0.70f && bounds[bOff + 3] <= footY + 0.45f) continue
                        // Flat overhead ceilings above torso center don't push horizontally
                        if (tny <= -0.75f && bounds[bOff + 2] >= footY + height - 0.20f) continue

                        val cOff = t * 9
                        val ax = coords[cOff]; val ay = coords[cOff + 1]; val az = coords[cOff + 2]
                        val bx = coords[cOff + 3]; val by = coords[cOff + 4]; val bz = coords[cOff + 5]
                        val vx = coords[cOff + 6]; val vy = coords[cOff + 7]; val vz = coords[cOff + 8]

                        for (sy in sampleYs) {
                            if (sy + radius * 0.5f < bounds[bOff + 2] || sy - radius * 0.5f > bounds[bOff + 3]) continue
                            val distSq = closestPointOnTriangleSq(
                                cx, sy, cz,
                                ax, ay, az,
                                bx, by, bz,
                                vx, vy, vz,
                                outClosest
                            )
                            if (distSq < rSq) {
                                val dx = cx - outClosest[0]
                                val dz = cz - outClosest[2]
                                val horizSq = dx * dx + dz * dz
                                if (horizSq > 1e-8f) {
                                    val hDist = sqrt(horizSq)
                                    val push = radius - hDist
                                    if (push > 0f) {
                                        cx += (dx / hDist) * push
                                        cz += (dz / hDist) * push
                                        anyHit = 1f
                                    }
                                } else {
                                    val fnx = normals[nOff]
                                    val fnz = normals[nOff + 2]
                                    val fnLen = sqrt(fnx * fnx + fnz * fnz)
                                    if (fnLen > 1e-4f) {
                                        cx += (fnx / fnLen) * radius
                                        cz += (fnz / fnLen) * radius
                                        anyHit = 1f
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (anyHit == 0f) break
        }

        outResult[0] = cx
        outResult[1] = cz
        outResult[2] = anyHit
    }

    private val outClosest = FloatArray(3)

    private fun closestPointOnTriangleSq(
        px: Float, py: Float, pz: Float,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        out: FloatArray
    ): Float {
        val abx = bx - ax; val aby = by - ay; val abz = bz - az
        val acx = cx - ax; val acy = cy - ay; val acz = cz - az
        val apx = px - ax; val apy = py - ay; val apz = pz - az

        val d1 = abx * apx + aby * apy + abz * apz
        val d2 = acx * apx + acy * apy + acz * apz
        if (d1 <= 0f && d2 <= 0f) {
            out[0] = ax; out[1] = ay; out[2] = az
            val dx = px - ax; val dy = py - ay; val dz = pz - az
            return dx * dx + dy * dy + dz * dz
        }

        val bpx = px - bx; val bpy = py - by; val bpz = pz - bz
        val d3 = abx * bpx + aby * bpy + abz * bpz
        val d4 = acx * bpx + acy * bpy + acz * bpz
        if (d3 >= 0f && d4 <= d3) {
            out[0] = bx; out[1] = by; out[2] = bz
            val dx = px - bx; val dy = py - by; val dz = pz - bz
            return dx * dx + dy * dy + dz * dz
        }

        val vc = d1 * d4 - d3 * d2
        if (vc <= 0f && d1 >= 0f && d3 <= 0f) {
            val v = d1 / (d1 - d3)
            val qx = ax + v * abx; val qy = ay + v * aby; val qz = az + v * abz
            out[0] = qx; out[1] = qy; out[2] = qz
            val dx = px - qx; val dy = py - qy; val dz = pz - qz
            return dx * dx + dy * dy + dz * dz
        }

        val cpx = px - cx; val cpy = py - cy; val cpz = pz - cz
        val d5 = abx * cpx + aby * cpy + abz * cpz
        val d6 = acx * cpx + acy * cpy + acz * cpz
        if (d6 >= 0f && d5 <= d6) {
            out[0] = cx; out[1] = cy; out[2] = cz
            val dx = px - cx; val dy = py - cy; val dz = pz - cz
            return dx * dx + dy * dy + dz * dz
        }

        val vb = d5 * d2 - d1 * d6
        if (vb <= 0f && d2 >= 0f && d6 <= 0f) {
            val w = d2 / (d2 - d6)
            val qx = ax + w * acx; val qy = ay + w * acy; val qz = az + w * acz
            out[0] = qx; out[1] = qy; out[2] = qz
            val dx = px - qx; val dy = py - qy; val dz = pz - qz
            return dx * dx + dy * dy + dz * dz
        }

        val va = d3 * d6 - d5 * d4
        if (va <= 0f && (d4 - d3) >= 0f && (d5 - d6) >= 0f) {
            val w = (d4 - d3) / ((d4 - d3) + (d5 - d6))
            val qx = bx + w * (cx - bx); val qy = by + w * (cy - by); val qz = bz + w * (cz - bz)
            out[0] = qx; out[1] = qy; out[2] = qz
            val dx = px - qx; val dy = py - qy; val dz = pz - qz
            return dx * dx + dy * dy + dz * dz
        }

        val denom = 1f / (va + vb + vc)
        val v = vb * denom
        val w = vc * denom
        val qx = ax + abx * v + acx * w
        val qy = ay + aby * v + acy * w
        val qz = az + abz * v + acz * w
        out[0] = qx; out[1] = qy; out[2] = qz
        val dx = px - qx; val dy = py - qy; val dz = pz - qz
        return dx * dx + dy * dy + dz * dz
    }

    private fun hasHeadroomObj(
        cx: Float,
        footY: Float,
        cz: Float,
        height: Float,
        mesh: ObjMapMesh
    ): Boolean {
        val probeStart = footY + 0.25f
        val probeDist = (height - 0.30f).coerceAtLeast(0.4f)
        val cellX = mesh.cellX(cx)
        val cellZ = mesh.cellZ(cz)
        val cellIdx = cellZ * mesh.gridCols + cellX
        val coords = mesh.triCoords
        val bounds = mesh.triBounds
        val offsets = mesh.cellOffsets
        val indices = mesh.cellTriIndices
        val startIdx = offsets[cellIdx]
        val endIdx = offsets[cellIdx + 1]
        for (k in startIdx until endIdx) {
            val t = indices[k]
            val bOff = t * 6
            if (cx < bounds[bOff] - 0.04f || cx > bounds[bOff + 1] + 0.04f) continue
            if (cz < bounds[bOff + 4] - 0.04f || cz > bounds[bOff + 5] + 0.04f) continue
            if (bounds[bOff + 3] < probeStart || bounds[bOff + 2] > probeStart + probeDist) continue
            val hitT = rayTriangleVertical(cx, probeStart, cz, 1f, coords, t * 9)
            if (hitT != null && hitT in 0.02f..probeDist) {
                return false
            }
        }
        return true
    }

    private fun collidesAny(
        cx: Float,
        bottomY: Float,
        cz: Float,
        r: Float,
        h: Float,
        blocks: List<MapBlock>
    ): Boolean {
        val topY = bottomY + h
        for (i in blocks.indices) {
            val b = blocks[i]
            if (!b.solid) continue
            if (cx + r > b.minX && cx - r < b.maxX &&
                cz + r > b.minZ && cz - r < b.maxZ &&
                topY > b.minY + 0.04f && bottomY < b.maxY - 0.04f
            ) {
                return true
            }
        }
        return false
    }

    fun findFloorBelow(
        cx: Float,
        fromY: Float,
        cz: Float,
        r: Float,
        blocks: List<MapBlock>,
        objMesh: ObjMapMesh? = null
    ): Float {
        if (objMesh != null) {
            return findFloorBelowObj(cx, fromY, cz, r, objMesh)
        }
        var bestY = -10f
        for (i in blocks.indices) {
            val b = blocks[i]
            if (!b.solid) continue
            if (cx + r > b.minX && cx - r < b.maxX &&
                cz + r > b.minZ && cz - r < b.maxZ &&
                b.maxY <= fromY + 0.15f && b.maxY > bestY
            ) {
                bestY = b.maxY
            }
        }
        return if (bestY < -5f) 0f else bestY
    }

    private fun findFloorBelowObj(
        cx: Float,
        fromY: Float,
        cz: Float,
        r: Float,
        mesh: ObjMapMesh
    ): Float {
        val probeY = fromY + 0.16f
        val maxAllowedY = fromY + 0.15f
        var bestY = -100f

        val sr = (r * 0.92f).coerceAtLeast(0.05f)
        val dr = sr * 0.7071f
        val sxArr = floatArrayOf(cx, cx + sr, cx - sr, cx, cx, cx + dr, cx - dr, cx + dr, cx - dr)
        val szArr = floatArrayOf(cz, cz, cz, cz + sr, cz - sr, cz + dr, cz + dr, cz - dr, cz - dr)

        val coords = mesh.triCoords
        val normals = mesh.triNormals
        val bounds = mesh.triBounds
        val offsets = mesh.cellOffsets
        val indices = mesh.cellTriIndices
        val (marks, token) = mesh.nextQueryStamp()

        val c0x = mesh.cellX(cx - sr - 0.05f)
        val c1x = mesh.cellX(cx + sr + 0.05f)
        val c0z = mesh.cellZ(cz - sr - 0.05f)
        val c1z = mesh.cellZ(cz + sr + 0.05f)

        for (czCell in c0z..c1z) {
            val rowBase = czCell * mesh.gridCols
            for (cxCell in c0x..c1x) {
                val cellIdx = rowBase + cxCell
                val startIdx = offsets[cellIdx]
                val endIdx = offsets[cellIdx + 1]
                for (k in startIdx until endIdx) {
                    val t = indices[k]
                    if (marks[t] == token) continue
                    marks[t] = token

                    if (normals[t * 3 + 1] < 0.50f) continue
                    val bOff = t * 6
                    if (cx + sr < bounds[bOff] - 0.02f || cx - sr > bounds[bOff + 1] + 0.02f) continue
                    if (cz + sr < bounds[bOff + 4] - 0.02f || cz - sr > bounds[bOff + 5] + 0.02f) continue
                    if (bounds[bOff + 2] > maxAllowedY) continue

                    val cOff = t * 9
                    for (p in 0 until 9) {
                        val px = sxArr[p]
                        val pz = szArr[p]
                        if (px < bounds[bOff] - 0.02f || px > bounds[bOff + 1] + 0.02f) continue
                        if (pz < bounds[bOff + 4] - 0.02f || pz > bounds[bOff + 5] + 0.02f) continue
                        val hitDist = rayTriangleVertical(px, probeY, pz, -1f, coords, cOff)
                        if (hitDist != null && hitDist >= 0f) {
                            val hitY = probeY - hitDist
                            if (hitY <= maxAllowedY && hitY > bestY) {
                                bestY = hitY
                            }
                        }
                    }
                }
            }
        }
        return if (bestY < -50f) mesh.minY else bestY
    }

    private fun rayTriangleVertical(
        ox: Float, oy: Float, oz: Float,
        dirY: Float,
        coords: FloatArray,
        cOff: Int
    ): Float? {
        val ax = coords[cOff]; val ay = coords[cOff + 1]; val az = coords[cOff + 2]
        val bx = coords[cOff + 3]; val by = coords[cOff + 4]; val bz = coords[cOff + 5]
        val cx = coords[cOff + 6]; val cy = coords[cOff + 7]; val cz = coords[cOff + 8]

        val e1x = bx - ax; val e1y = by - ay; val e1z = bz - az
        val e2x = cx - ax; val e2y = cy - ay; val e2z = cz - az

        // H = D x E2 where D = (0, dirY, 0) -> (dirY * e2z, 0, -dirY * e2x)
        val hx = dirY * e2z
        val hz = -dirY * e2x
        val a = e1x * hx + e1z * hz
        if (abs(a) < 1e-6f) return null

        val f = 1f / a
        val sx = ox - ax; val sy = oy - ay; val sz = oz - az
        val u = f * (sx * hx + sz * hz)
        if (u < -0.001f || u > 1.001f) return null

        val qx = sy * e1z - sz * e1y
        val qy = sz * e1x - sx * e1z
        val qz = sx * e1y - sy * e1x
        val v = f * (dirY * qy)
        if (v < -0.001f || u + v > 1.001f) return null

        val t = f * (e2x * qx + e2y * qy + e2z * qz)
        return if (t >= 0f) t else null
    }

    fun raycastWorld(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
        blocks: List<MapBlock>,
        objMesh: ObjMapMesh? = null
    ): WorldRayHit? {
        if (objMesh != null) {
            return raycastObjMesh(ox, oy, oz, dx, dy, dz, maxDist, objMesh)
        }

        var closestT = maxDist
        var hitNx = 0f
        var hitNy = 0f
        var hitNz = 0f
        var found = false

        for (i in blocks.indices) {
            val b = blocks[i]
            if (!b.solid) continue

            var tmin = 0f
            var tmax = closestT
            var nx = 0f
            var ny = 0f
            var nz = 0f

            // X slab
            if (abs(dx) < 1e-6f) {
                if (ox < b.minX || ox > b.maxX) continue
            } else {
                val invD = 1f / dx
                var t1 = (b.minX - ox) * invD
                var t2 = (b.maxX - ox) * invD
                var sx = -1f
                if (t1 > t2) {
                    val tmp = t1; t1 = t2; t2 = tmp
                    sx = 1f
                }
                if (t1 > tmin) {
                    tmin = t1; nx = sx; ny = 0f; nz = 0f
                }
                if (t2 < tmax) tmax = t2
                if (tmin > tmax) continue
            }

            // Y slab
            if (abs(dy) < 1e-6f) {
                if (oy < b.minY || oy > b.maxY) continue
            } else {
                val invD = 1f / dy
                var t1 = (b.minY - oy) * invD
                var t2 = (b.maxY - oy) * invD
                var sy = -1f
                if (t1 > t2) {
                    val tmp = t1; t1 = t2; t2 = tmp
                    sy = 1f
                }
                if (t1 > tmin) {
                    tmin = t1; nx = 0f; ny = sy; nz = 0f
                }
                if (t2 < tmax) tmax = t2
                if (tmin > tmax) continue
            }

            // Z slab
            if (abs(dz) < 1e-6f) {
                if (oz < b.minZ || oz > b.maxZ) continue
            } else {
                val invD = 1f / dz
                var t1 = (b.minZ - oz) * invD
                var t2 = (b.maxZ - oz) * invD
                var sz = -1f
                if (t1 > t2) {
                    val tmp = t1; t1 = t2; t2 = tmp
                    sz = 1f
                }
                if (t1 > tmin) {
                    tmin = t1; nx = 0f; ny = 0f; nz = sz
                }
                if (t2 < tmax) tmax = t2
                if (tmin > tmax) continue
            }

            if (tmin in 0.02f..closestT) {
                closestT = tmin
                hitNx = nx
                hitNy = ny
                hitNz = nz
                found = true
            }
        }

        return if (found) {
            WorldRayHit(
                distance = closestT,
                hitX = ox + dx * closestT,
                hitY = oy + dy * closestT,
                hitZ = oz + dz * closestT,
                normalX = hitNx,
                normalY = hitNy,
                normalZ = hitNz
            )
        } else null
    }

    data class PenetrationExit(
        val exitX: Float,
        val exitY: Float,
        val exitZ: Float,
        val thickness: Float
    )

    private fun isPointInsideSolidBlock(x: Float, y: Float, z: Float, blocks: List<MapBlock>): Boolean {
        for (i in blocks.indices) {
            val b = blocks[i]
            if (!b.solid) continue
            if (x > b.minX && x < b.maxX && y > b.minY && y < b.maxY && z > b.minZ && z < b.maxZ) {
                return true
            }
        }
        return false
    }

    /**
     * Checks if the hit obstacle is thin enough for a heavy rifle bullet to exit into open air.
     * Supports both solid block maps (marching out of AABBs) and OBJ triangle meshes (back-face probe).
     */
    fun findPenetrationExit(
        entry: WorldRayHit,
        dx: Float, dy: Float, dz: Float,
        maxThickness: Float,
        blocks: List<MapBlock>,
        objMesh: ObjMapMesh? = null
    ): PenetrationExit? {
        if (maxThickness <= 0.05f) return null
        if (objMesh != null) {
            val probeStartOffset = 0.04f
            val backHit = raycastObjMesh(
                entry.hitX + dx * probeStartOffset,
                entry.hitY + dy * probeStartOffset,
                entry.hitZ + dz * probeStartOffset,
                dx, dy, dz,
                maxThickness + 0.08f,
                objMesh
            ) ?: return null
            val thickness = probeStartOffset + backHit.distance
            if (thickness > maxThickness) return null
            val exitOffset = 0.05f
            return PenetrationExit(
                exitX = backHit.hitX + dx * exitOffset,
                exitY = backHit.hitY + dy * exitOffset,
                exitZ = backHit.hitZ + dz * exitOffset,
                thickness = thickness
            )
        }

        val step = 0.06f
        var d = 0.08f
        while (d <= maxThickness + 0.08f) {
            val px = entry.hitX + dx * d
            val py = entry.hitY + dy * d
            val pz = entry.hitZ + dz * d
            if (!isPointInsideSolidBlock(px, py, pz, blocks)) {
                return PenetrationExit(
                    exitX = px,
                    exitY = py,
                    exitZ = pz,
                    thickness = d
                )
            }
            d += step
        }
        return null
    }

    private fun raycastObjMesh(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
        mesh: ObjMapMesh
    ): WorldRayHit? {
        // Clip ray against mesh AABB first
        var tStart = 0.01f
        var tEnd = maxDist

        if (abs(dx) < 1e-6f) {
            if (ox < mesh.minX || ox > mesh.maxX) return null
        } else {
            val invD = 1f / dx
            var t1 = (mesh.minX - ox) * invD
            var t2 = (mesh.maxX - ox) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tStart) tStart = t1
            if (t2 < tEnd) tEnd = t2
            if (tStart > tEnd) return null
        }
        if (abs(dy) < 1e-6f) {
            if (oy < mesh.minY || oy > mesh.maxY) return null
        } else {
            val invD = 1f / dy
            var t1 = (mesh.minY - oy) * invD
            var t2 = (mesh.maxY - oy) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tStart) tStart = t1
            if (t2 < tEnd) tEnd = t2
            if (tStart > tEnd) return null
        }
        if (abs(dz) < 1e-6f) {
            if (oz < mesh.minZ || oz > mesh.maxZ) return null
        } else {
            val invD = 1f / dz
            var t1 = (mesh.minZ - oz) * invD
            var t2 = (mesh.maxZ - oz) * invD
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            if (t1 > tStart) tStart = t1
            if (t2 < tEnd) tEnd = t2
            if (tStart > tEnd) return null
        }

        // 2D XZ DDA across uniform grid
        val cs = mesh.cellSize
        val startX = ox + dx * tStart
        val startZ = oz + dz * tStart
        var cx = mesh.cellX(startX)
        var cz = mesh.cellZ(startZ)

        val stepX = if (dx > 1e-6f) 1 else if (dx < -1e-6f) -1 else 0
        val stepZ = if (dz > 1e-6f) 1 else if (dz < -1e-6f) -1 else 0

        val tDeltaX = if (stepX != 0) abs(cs / dx) else Float.POSITIVE_INFINITY
        val tDeltaZ = if (stepZ != 0) abs(cs / dz) else Float.POSITIVE_INFINITY

        var tMaxX = if (stepX > 0) {
            val nextEdge = mesh.gridMinX + (cx + 1) * cs
            tStart + ((nextEdge - startX) / dx).coerceAtLeast(0f)
        } else if (stepX < 0) {
            val nextEdge = mesh.gridMinX + cx * cs
            tStart + ((nextEdge - startX) / dx).coerceAtLeast(0f)
        } else Float.POSITIVE_INFINITY

        var tMaxZ = if (stepZ > 0) {
            val nextEdge = mesh.gridMinZ + (cz + 1) * cs
            tStart + ((nextEdge - startZ) / dz).coerceAtLeast(0f)
        } else if (stepZ < 0) {
            val nextEdge = mesh.gridMinZ + cz * cs
            tStart + ((nextEdge - startZ) / dz).coerceAtLeast(0f)
        } else Float.POSITIVE_INFINITY

        var closestT = tEnd
        var hitTri = -1
        var hitDetSign = 1f

        val (marks, token) = mesh.nextQueryStamp()
        val coords = mesh.triCoords
        val normals = mesh.triNormals
        val offsets = mesh.cellOffsets
        val indices = mesh.cellTriIndices
        val gridCols = mesh.gridCols
        val gridRows = mesh.gridRows

        var curCellT = tStart
        var iter = 0
        val maxIter = gridCols + gridRows + 4

        while (curCellT <= closestT && iter < maxIter) {
            iter++
            if (cx in 0 until gridCols && cz in 0 until gridRows) {
                val cellIdx = cz * gridCols + cx
                val startIdx = offsets[cellIdx]
                val endIdx = offsets[cellIdx + 1]
                for (k in startIdx until endIdx) {
                    val t = indices[k]
                    if (marks[t] == token) continue
                    marks[t] = token

                    val cOff = t * 9
                    val ax = coords[cOff]; val ay = coords[cOff + 1]; val az = coords[cOff + 2]
                    val bx = coords[cOff + 3]; val by = coords[cOff + 4]; val bz = coords[cOff + 5]
                    val vx = coords[cOff + 6]; val vy = coords[cOff + 7]; val vz = coords[cOff + 8]

                    val e1x = bx - ax; val e1y = by - ay; val e1z = bz - az
                    val e2x = vx - ax; val e2y = vy - ay; val e2z = vz - az

                    val hx = dy * e2z - dz * e2y
                    val hy = dz * e2x - dx * e2z
                    val hz = dx * e2y - dy * e2x
                    val a = e1x * hx + e1y * hy + e1z * hz
                    if (abs(a) < 1e-6f) continue

                    val f = 1f / a
                    val sx = ox - ax; val sy = oy - ay; val sz = oz - az
                    val u = f * (sx * hx + sy * hy + sz * hz)
                    if (u < -0.0005f || u > 1.0005f) continue

                    val qx = sy * e1z - sz * e1y
                    val qy = sz * e1x - sx * e1z
                    val qz = sx * e1y - sy * e1x
                    val v = f * (dx * qx + dy * qy + dz * qz)
                    if (v < -0.0005f || u + v > 1.0005f) continue

                    val hitDist = f * (e2x * qx + e2y * qy + e2z * qz)
                    if (hitDist in 0.02f..closestT) {
                        closestT = hitDist
                        hitTri = t
                        hitDetSign = if (a < 0f) -1f else 1f
                    }
                }
            }

            if (tMaxX < tMaxZ) {
                curCellT = tMaxX
                tMaxX += tDeltaX
                cx += stepX
            } else {
                curCellT = tMaxZ
                tMaxZ += tDeltaZ
                cz += stepZ
            }
        }

        if (hitTri < 0) return null
        val nOff = hitTri * 3
        var nx = normals[nOff] * hitDetSign
        var ny = normals[nOff + 1] * hitDetSign
        var nz = normals[nOff + 2] * hitDetSign
        if (nx * dx + ny * dy + nz * dz > 0f) {
            nx = -nx; ny = -ny; nz = -nz
        }
        return WorldRayHit(
            distance = closestT,
            hitX = ox + dx * closestT,
            hitY = oy + dy * closestT,
            hitZ = oz + dz * closestT,
            normalX = nx,
            normalY = ny,
            normalZ = nz
        )
    }

    fun raycastCombatants(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
        shooterId: Int,
        combatants: List<Combatant>
    ): CombatantRayHit? {
        var bestDist = maxDist
        var bestHit: CombatantRayHit? = null

        for (i in combatants.indices) {
            val c = combatants[i]
            if (!c.alive || c.id == shooterId) continue

            val minY = c.y
            val maxY = c.y + c.bodyHeight()
            val tHit = rayCylinderDist(
                ox, oy, oz, dx, dy, dz,
                c.x, c.z, minY, maxY,
                PLAYER_RADIUS,
                bestDist
            ) ?: continue

            val hitY = oy + dy * tHit
            val headMinY = c.y + (if (c.crouching) 0.88f else 1.40f)
            val chestMinY = c.y + (if (c.crouching) 0.42f else 0.72f)
            val zone = when {
                hitY >= headMinY -> HitZone.HEAD
                hitY >= chestMinY -> HitZone.CHEST
                else -> HitZone.LEGS
            }
            bestDist = tHit
            bestHit = CombatantRayHit(
                c, tHit, zone,
                ox + dx * tHit, hitY, oz + dz * tHit
            )
        }
        return bestHit
    }

    fun hasLineOfSight(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        blocks: List<MapBlock>,
        objMesh: ObjMapMesh? = null
    ): Boolean {
        val vx = bx - ax
        val vy = by - ay
        val vz = bz - az
        val dist = sqrt(vx * vx + vy * vy + vz * vz)
        if (dist < 0.05f) return true
        val inv = 1f / dist
        val hit = raycastWorld(ax, ay, az, vx * inv, vy * inv, vz * inv, dist - 0.05f, blocks, objMesh)
        return hit == null
    }

    fun isBlockedBySmoke(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        smokes: List<SmokeCloudEntity>
    ): Boolean {
        if (smokes.isEmpty()) return false
        val abx = bx - ax
        val aby = by - ay
        val abz = bz - az
        val abLenSq = abx * abx + aby * aby + abz * abz
        if (abLenSq < 1e-4f) return false

        for (i in smokes.indices) {
            val s = smokes[i]
            if (s.lifeSec <= 0.6f) continue
            val age = (s.maxLifeSec - s.lifeSec).coerceAtLeast(0f)
            val expandScale = (age / 0.9f).coerceIn(0.35f, 1f)
            val effectiveR = s.radius * 0.85f * expandScale
            val cx = s.x
            val cy = s.y + 1.35f
            val cz = s.z

            val t = (((cx - ax) * abx + (cy - ay) * aby + (cz - az) * abz) / abLenSq).coerceIn(0f, 1f)
            val px = ax + abx * t - cx
            val py = ay + aby * t - cy
            val pz = az + abz * t - cz
            if (px * px + py * py + pz * pz <= effectiveR * effectiveR) {
                return true
            }
        }
        return false
    }

    private fun rayCylinderDist(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cz: Float,
        minY: Float, maxY: Float,
        radius: Float,
        maxAllowed: Float
    ): Float? {
        val px = ox - cx
        val pz = oz - cz
        val a = dx * dx + dz * dz
        val rSq = radius * radius
        var bestT = Float.POSITIVE_INFINITY

        if (a > 1e-8f) {
            val b = 2f * (px * dx + pz * dz)
            val c = px * px + pz * pz - rSq
            val disc = b * b - 4f * a * c
            if (disc < 0f) return null
            val sqrtDisc = sqrt(disc)
            val inv2a = 0.5f / a
            val t0 = (-b - sqrtDisc) * inv2a
            val t1 = (-b + sqrtDisc) * inv2a
            if (t0 in 0.02f..maxAllowed) {
                val y0 = oy + dy * t0
                if (y0 in minY..maxY) bestT = min(bestT, t0)
            }
            if (t1 in 0.02f..maxAllowed) {
                val y1 = oy + dy * t1
                if (y1 in minY..maxY) bestT = min(bestT, t1)
            }
        } else if (px * px + pz * pz > rSq) {
            return null
        }

        if (abs(dy) > 1e-6f) {
            val capLimit = min(maxAllowed, bestT)
            val tBot = (minY - oy) / dy
            if (tBot in 0.02f..capLimit) {
                val hx = px + dx * tBot
                val hz = pz + dz * tBot
                if (hx * hx + hz * hz <= rSq) bestT = min(bestT, tBot)
            }
            val tTop = (maxY - oy) / dy
            if (tTop in 0.02f..capLimit) {
                val hx = px + dx * tTop
                val hz = pz + dz * tTop
                if (hx * hx + hz * hz <= rSq) bestT = min(bestT, tTop)
            }
        }

        return if (bestT <= maxAllowed) bestT else null
    }
}
