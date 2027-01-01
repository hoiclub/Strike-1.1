import Foundation

enum PhysicsAndRaycast {
    static let playerRadius: Float = 0.30
    static let stepHeight: Float = 0.56
    static let gravity: Float = 21.5

    struct WorldRayHit {
        let distance: Float
        let hitX: Float
        let hitY: Float
        let hitZ: Float
        let normalX: Float
        let normalY: Float
        let normalZ: Float
    }

    struct CombatantRayHit {
        let combatant: Combatant
        let distance: Float
        let zone: HitZone
        let hitX: Float
        let hitY: Float
        let hitZ: Float
    }

    static func moveAndCollide(
        entity: Combatant,
        wishVx: Float,
        wishVz: Float,
        jumpPressed: Bool,
        dt: Float,
        map: GameMapData
    ) {
        if let mesh = map.objMesh {
            moveAndCollideObj(entity: entity, wishVx: wishVx, wishVz: wishVz, jumpPressed: jumpPressed, dt: dt, mesh: mesh, map: map)
            return
        }

        let accel: Float = entity.onGround ? 13.0 : 3.5
        let blend = min(max(accel * dt, 0), 1)
        entity.vx += (wishVx - entity.vx) * blend
        entity.vz += (wishVz - entity.vz) * blend

        if jumpPressed && entity.onGround {
            entity.vy = 7.4
            entity.onGround = false
        }
        entity.vy -= gravity * dt

        let height = entity.bodyHeight()
        let dx = entity.vx * dt
        let dz = entity.vz * dt

        var nx = min(max(entity.x + dx, map.worldMinX + playerRadius), map.worldMaxX - playerRadius)
        if collidesAnyBlock(nx, entity.y, entity.z, playerRadius, height, map.blocks) {
            if !collidesAnyBlock(nx, entity.y + stepHeight, entity.z, playerRadius, height, map.blocks) {
                entity.y += stepHeight
            } else {
                nx = entity.x
                entity.vx = 0
            }
        }
        entity.x = nx

        var nz = min(max(entity.z + dz, map.worldMinZ + playerRadius), map.worldMaxZ - playerRadius)
        if collidesAnyBlock(entity.x, entity.y, nz, playerRadius, height, map.blocks) {
            if !collidesAnyBlock(entity.x, entity.y + stepHeight, nz, playerRadius, height, map.blocks) {
                entity.y += stepHeight
            } else {
                nz = entity.z
                entity.vz = 0
            }
        }
        entity.z = nz

        let ny = entity.y + entity.vy * dt
        let floorY = findFloorBelow(x: entity.x, y: entity.y + 0.35, z: entity.z, radius: playerRadius, map: map)
        if ny <= floorY {
            entity.y = floorY
            entity.vy = 0
            entity.onGround = true
        } else if entity.vy > 0 && collidesAnyBlock(entity.x, ny, entity.z, playerRadius, height, map.blocks) {
            entity.vy = 0
        } else {
            entity.y = ny
            entity.onGround = false
        }
    }

    private static func moveAndCollideObj(
        entity: Combatant,
        wishVx: Float, wishVz: Float,
        jumpPressed: Bool, dt: Float,
        mesh: ObjMapMesh, map: GameMapData
    ) {
        let accel: Float = entity.onGround ? 13.0 : 3.5
        let blend = min(max(accel * dt, 0), 1)
        entity.vx += (wishVx - entity.vx) * blend
        entity.vz += (wishVz - entity.vz) * blend

        if jumpPressed && entity.onGround {
            entity.vy = 7.4
            entity.onGround = false
        }
        entity.vy -= gravity * dt

        let height = entity.bodyHeight()
        let totalDx = entity.vx * dt
        let totalDz = entity.vz * dt
        let dist = sqrt(totalDx * totalDx + totalDz * totalDz)
        let subSteps = min(8, max(1, Int(ceil(dist / 0.12))))
        let stepDx = totalDx / Float(subSteps)
        let stepDz = totalDz / Float(subSteps)

        for _ in 0..<subSteps {
            let tx = min(max(entity.x + stepDx, map.worldMinX + playerRadius), map.worldMaxX - playerRadius)
            let tz = min(max(entity.z + stepDz, map.worldMinZ + playerRadius), map.worldMaxZ - playerRadius)
            let res = resolveHorizontalObj(x: tx, y: entity.y, z: tz, radius: playerRadius, height: height, minClearOffset: 0.24, mesh: mesh)
            entity.x = res.0
            entity.z = res.1
        }

        let ny = entity.y + entity.vy * dt
        let floorY = findFloorBelow(x: entity.x, y: entity.y + 0.58, z: entity.z, radius: playerRadius, map: map)
        if ny <= floorY + 0.02 && entity.vy <= 0.1 {
            entity.y = floorY
            entity.vy = 0
            entity.onGround = true
        } else {
            entity.y = max(floorY, ny)
            entity.onGround = (entity.y <= floorY + 0.02)
            if entity.onGround { entity.vy = 0 }
        }
    }

    private static func resolveHorizontalObj(
        x: Float, y: Float, z: Float,
        radius: Float, height: Float, minClearOffset: Float,
        mesh: ObjMapMesh
    ) -> (Float, Float) {
        var cx = x
        var cz = z
        let footTop = y + minClearOffset
        let headTop = y + height - 0.12

        let c0 = max(0, min(mesh.gridCols - 1, Int(floor((cx - radius - mesh.minX) / mesh.cellSize))))
        let c1 = max(0, min(mesh.gridCols - 1, Int(floor((cx + radius - mesh.minX) / mesh.cellSize))))
        let r0 = max(0, min(mesh.gridRows - 1, Int(floor((cz - radius - mesh.minZ) / mesh.cellSize))))
        let r1 = max(0, min(mesh.gridRows - 1, Int(floor((cz + radius - mesh.minZ) / mesh.cellSize))))

        for r in r0...r1 {
            for c in c0...c1 {
                for t in mesh.gridBuckets[r * mesh.gridCols + c] {
                    let ny = mesh.triNormals[t * 3 + 1]
                    if abs(ny) > 0.65 { continue } // floors/ceilings are not horizontal walls
                    let tb = t * 6
                    if mesh.triBounds[tb + 3] <= footTop || mesh.triBounds[tb + 2] >= headTop { continue }
                    if mesh.triBounds[tb + 1] < cx - radius || mesh.triBounds[tb] > cx + radius { continue }
                    if mesh.triBounds[tb + 5] < cz - radius || mesh.triBounds[tb + 4] > cz + radius { continue }

                    let tc = t * 9
                    let ax = mesh.triCoords[tc], az = mesh.triCoords[tc + 2]
                    let bx = mesh.triCoords[tc + 3], bz = mesh.triCoords[tc + 5]
                    let px = mesh.triCoords[tc + 6], pz = mesh.triCoords[tc + 8]
                    let closest = closestPointOnTriangleXZ(px: cx, pz: cz, ax: ax, az: az, bx: bx, bz: bz, cx: px, cz: pz)
                    let dx = cx - closest.0
                    let dz = cz - closest.1
                    let d2 = dx * dx + dz * dz
                    if d2 < radius * radius && d2 > 1e-8 {
                        let d = sqrt(d2)
                        let push = radius - d
                        cx += (dx / d) * push
                        cz += (dz / d) * push
                    }
                }
            }
        }
        return (cx, cz)
    }

    static func collidesAnyBlock(_ x: Float, _ y: Float, _ z: Float, _ radius: Float, _ height: Float, _ blocks: [MapBlock]) -> Bool {
        let pMinX = x - radius, pMaxX = x + radius
        let pMinY = y + 0.05, pMaxY = y + height
        let pMinZ = z - radius, pMaxZ = z + radius
        for b in blocks where b.solid {
            if pMaxX > b.minX && pMinX < b.maxX && pMaxY > b.minY && pMinY < b.maxY && pMaxZ > b.minZ && pMinZ < b.maxZ {
                return true
            }
        }
        return false
    }

    static func findFloorBelow(x: Float, y: Float, z: Float, radius: Float, map: GameMapData) -> Float {
        if let mesh = map.objMesh {
            var bestY: Float = -50
            let c0 = max(0, min(mesh.gridCols - 1, Int(floor((x - radius - mesh.minX) / mesh.cellSize))))
            let c1 = max(0, min(mesh.gridCols - 1, Int(floor((x + radius - mesh.minX) / mesh.cellSize))))
            let r0 = max(0, min(mesh.gridRows - 1, Int(floor((z - radius - mesh.minZ) / mesh.cellSize))))
            let r1 = max(0, min(mesh.gridRows - 1, Int(floor((z + radius - mesh.minZ) / mesh.cellSize))))
            for r in r0...r1 {
                for c in c0...c1 {
                    for t in mesh.gridBuckets[r * mesh.gridCols + c] {
                        let ny = mesh.triNormals[t * 3 + 1]
                        if ny < 0.45 { continue }
                        let tb = t * 6
                        if x < mesh.triBounds[tb] - 0.15 || x > mesh.triBounds[tb + 1] + 0.15 { continue }
                        if z < mesh.triBounds[tb + 4] - 0.15 || z > mesh.triBounds[tb + 5] + 0.15 { continue }
                        let tc = t * 9
                        if let hy = sampleTriangleY(
                            px: x, pz: z,
                            ax: mesh.triCoords[tc], ay: mesh.triCoords[tc + 1], az: mesh.triCoords[tc + 2],
                            bx: mesh.triCoords[tc + 3], by: mesh.triCoords[tc + 4], bz: mesh.triCoords[tc + 5],
                            cx: mesh.triCoords[tc + 6], cy: mesh.triCoords[tc + 7], cz: mesh.triCoords[tc + 8]
                        ), hy <= y + 0.1, hy > bestY {
                            bestY = hy
                        }
                    }
                }
            }
            return bestY > -40 ? bestY : 0
        }

        var bestY: Float = -50
        for b in map.blocks where b.solid {
            if x + radius * 0.7 > b.minX && x - radius * 0.7 < b.maxX && z + radius * 0.7 > b.minZ && z - radius * 0.7 < b.maxZ {
                if b.maxY <= y + 0.1 && b.maxY > bestY {
                    bestY = b.maxY
                }
            }
        }
        return bestY > -40 ? bestY : 0
    }

    static func raycastWorld(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
        map: GameMapData
    ) -> WorldRayHit? {
        if let mesh = map.objMesh {
            var bestDist = maxDist
            var bestHit: WorldRayHit? = nil
            // Step along ray through grid cells
            let steps = max(1, Int(ceil(maxDist / 3.0)))
            var visited = Set<Int>()
            for s in 0...steps {
                let d = Float(s) * 3.0
                let px = ox + dx * d
                let pz = oz + dz * d
                let c = max(0, min(mesh.gridCols - 1, Int(floor((px - mesh.minX) / mesh.cellSize))))
                let r = max(0, min(mesh.gridRows - 1, Int(floor((pz - mesh.minZ) / mesh.cellSize))))
                for dc in -1...1 {
                    for dr in -1...1 {
                        let cc = c + dc, rr = r + dr
                        if cc < 0 || cc >= mesh.gridCols || rr < 0 || rr >= mesh.gridRows { continue }
                        for t in mesh.gridBuckets[rr * mesh.gridCols + cc] {
                            if !visited.insert(t).inserted { continue }
                            let tc = t * 9
                            if let dist = intersectRayTriangle(
                                ox: ox, oy: oy, oz: oz, dx: dx, dy: dy, dz: dz,
                                ax: mesh.triCoords[tc], ay: mesh.triCoords[tc + 1], az: mesh.triCoords[tc + 2],
                                bx: mesh.triCoords[tc + 3], by: mesh.triCoords[tc + 4], bz: mesh.triCoords[tc + 5],
                                cx: mesh.triCoords[tc + 6], cy: mesh.triCoords[tc + 7], cz: mesh.triCoords[tc + 8]
                            ), dist > 0.02 && dist < bestDist {
                                bestDist = dist
                                bestHit = WorldRayHit(
                                    distance: dist,
                                    hitX: ox + dx * dist, hitY: oy + dy * dist, hitZ: oz + dz * dist,
                                    normalX: mesh.triNormals[t * 3], normalY: mesh.triNormals[t * 3 + 1], normalZ: mesh.triNormals[t * 3 + 2]
                                )
                            }
                        }
                    }
                }
            }
            return bestHit
        }

        var bestDist = maxDist
        var bestHit: WorldRayHit? = nil
        for b in map.blocks where b.solid {
            if let hit = intersectRayAABB(ox: ox, oy: oy, oz: oz, dx: dx, dy: dy, dz: dz, b: b), hit.distance < bestDist {
                bestDist = hit.distance
                bestHit = hit
            }
        }
        return bestHit
    }

    struct PenetrationExit {
        let exitX: Float
        let exitY: Float
        let exitZ: Float
        let thickness: Float
    }

    private static func isPointInsideSolidBlock(_ x: Float, _ y: Float, _ z: Float, _ blocks: [MapBlock]) -> Bool {
        for b in blocks where b.solid {
            if x > b.minX && x < b.maxX && y > b.minY && y < b.maxY && z > b.minZ && z < b.maxZ {
                return true
            }
        }
        return false
    }

    /// Checks if the hit obstacle is thin enough for a heavy rifle bullet to exit into open air.
    static func findPenetrationExit(
        entry: WorldRayHit,
        dx: Float, dy: Float, dz: Float,
        maxThickness: Float,
        map: GameMapData
    ) -> PenetrationExit? {
        if maxThickness <= 0.05 { return nil }
        if map.objMesh != nil {
            let probeStartOffset: Float = 0.04
            guard let backHit = raycastWorld(
                ox: entry.hitX + dx * probeStartOffset,
                oy: entry.hitY + dy * probeStartOffset,
                oz: entry.hitZ + dz * probeStartOffset,
                dx: dx, dy: dy, dz: dz,
                maxDist: maxThickness + 0.08,
                map: map
            ) else { return nil }
            let thickness = probeStartOffset + backHit.distance
            if thickness > maxThickness { return nil }
            let exitOffset: Float = 0.05
            return PenetrationExit(
                exitX: backHit.hitX + dx * exitOffset,
                exitY: backHit.hitY + dy * exitOffset,
                exitZ: backHit.hitZ + dz * exitOffset,
                thickness: thickness
            )
        }

        let step: Float = 0.06
        var d: Float = 0.08
        while d <= maxThickness + 0.08 {
            let px = entry.hitX + dx * d
            let py = entry.hitY + dy * d
            let pz = entry.hitZ + dz * d
            if !isPointInsideSolidBlock(px, py, pz, map.blocks) {
                return PenetrationExit(exitX: px, exitY: py, exitZ: pz, thickness: d)
            }
            d += step
        }
        return nil
    }

    static func raycastCombatants(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
        ignoreId: Int,
        ignoreTeam: Team?,
        combatants: [Combatant]
    ) -> CombatantRayHit? {
        var bestDist = maxDist
        var best: CombatantRayHit? = nil
        for c in combatants {
            if !c.alive || c.id == ignoreId { continue }
            if let ig = ignoreTeam, c.team == ig { continue }
            let r: Float = 0.34
            let h = c.bodyHeight()
            let box = MapBlock(minX: c.x - r, minY: c.y, minZ: c.z - r, maxX: c.x + r, maxY: c.y + h, maxZ: c.z + r, texture: .concreteFloor)
            if let hit = intersectRayAABB(ox: ox, oy: oy, oz: oz, dx: dx, dy: dy, dz: dz, b: box), hit.distance < bestDist {
                bestDist = hit.distance
                let relY = hit.hitY - c.y
                let zone: HitZone
                if relY >= h * 0.76 { zone = .head }
                else if relY >= h * 0.36 { zone = .chest }
                else { zone = .legs }
                best = CombatantRayHit(combatant: c, distance: hit.distance, zone: zone, hitX: hit.hitX, hitY: hit.hitY, hitZ: hit.hitZ)
            }
        }
        return best
    }

    static func hasLineOfSight(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        map: GameMapData
    ) -> Bool {
        let vx = x2 - x1, vy = y2 - y1, vz = z2 - z1
        let dist = sqrt(vx * vx + vy * vy + vz * vz)
        if dist < 0.05 { return true }
        let hit = raycastWorld(ox: x1, oy: y1, oz: z1, dx: vx / dist, dy: vy / dist, dz: vz / dist, maxDist: dist - 0.1, map: map)
        return hit == nil
    }

    private static func intersectRayAABB(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, b: MapBlock) -> WorldRayHit? {
        var tMin: Float = 0
        var tMax: Float = 1e6
        var nx: Float = 0, ny: Float = 0, nz: Float = 0

        let axes: [(Float, Float, Float, Float, Float, Float, Float)] = [
            (ox, dx, b.minX, b.maxX, 1, 0, 0),
            (oy, dy, b.minY, b.maxY, 0, 1, 0),
            (oz, dz, b.minZ, b.maxZ, 0, 0, 1)
        ]
        for (o, d, bMin, bMax, ax, ay, az) in axes {
            if abs(d) < 1e-6 {
                if o < bMin || o > bMax { return nil }
            } else {
                var t1 = (bMin - o) / d
                var t2 = (bMax - o) / d
                var sign: Float = -1
                if t1 > t2 { swap(&t1, &t2); sign = 1 }
                if t1 > tMin {
                    tMin = t1
                    nx = ax * sign; ny = ay * sign; nz = az * sign
                }
                tMax = min(tMax, t2)
                if tMin > tMax { return nil }
            }
        }
        return WorldRayHit(distance: tMin, hitX: ox + dx * tMin, hitY: oy + dy * tMin, hitZ: oz + dz * tMin, normalX: nx, normalY: ny, normalZ: nz)
    }

    private static func intersectRayTriangle(
        ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float,
        ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, cx: Float, cy: Float, cz: Float
    ) -> Float? {
        let e1x = bx - ax, e1y = by - ay, e1z = bz - az
        let e2x = cx - ax, e2y = cy - ay, e2z = cz - az
        let hx = dy * e2z - dz * e2y, hy = dz * e2x - dx * e2z, hz = dx * e2y - dy * e2x
        let a = e1x * hx + e1y * hy + e1z * hz
        if abs(a) < 1e-6 { return nil }
        let f = 1.0 / a
        let sx = ox - ax, sy = oy - ay, sz = oz - az
        let u = f * (sx * hx + sy * hy + sz * hz)
        if u < 0 || u > 1 { return nil }
        let qx = sy * e1z - sz * e1y, qy = sz * e1x - sx * e1z, qz = sx * e1y - sy * e1x
        let v = f * (dx * qx + dy * qy + dz * qz)
        if v < 0 || u + v > 1 { return nil }
        let t = f * (e2x * qx + e2y * qy + e2z * qz)
        return t > 0.001 ? t : nil
    }

    private static func sampleTriangleY(
        px: Float, pz: Float,
        ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, cx: Float, cy: Float, cz: Float
    ) -> Float? {
        let v0x = cx - ax, v0z = cz - az
        let v1x = bx - ax, v1z = bz - az
        let v2x = px - ax, v2z = pz - az
        let dot00 = v0x * v0x + v0z * v0z
        let dot01 = v0x * v1x + v0z * v1z
        let dot02 = v0x * v2x + v0z * v2z
        let dot11 = v1x * v1x + v1z * v1z
        let dot12 = v1x * v2x + v1z * v2z
        let denom = dot00 * dot11 - dot01 * dot01
        if abs(denom) < 1e-6 { return nil }
        let inv = 1.0 / denom
        let u = (dot11 * dot02 - dot01 * dot12) * inv
        let v = (dot00 * dot12 - dot01 * dot02) * inv
        if u >= -0.06 && v >= -0.06 && (u + v) <= 1.06 {
            return ay + u * (cy - ay) + v * (by - ay)
        }
        return nil
    }

    private static func closestPointOnTriangleXZ(px: Float, pz: Float, ax: Float, az: Float, bx: Float, bz: Float, cx: Float, cz: Float) -> (Float, Float) {
        let ab = closestPointOnSegmentXZ(px: px, pz: pz, ax: ax, az: az, bx: bx, bz: bz)
        let bc = closestPointOnSegmentXZ(px: px, pz: pz, ax: bx, az: bz, bx: cx, bz: cz)
        let ca = closestPointOnSegmentXZ(px: px, pz: pz, ax: cx, az: cz, bx: ax, bz: az)
        let dab = (px - ab.0) * (px - ab.0) + (pz - ab.1) * (pz - ab.1)
        let dbc = (px - bc.0) * (px - bc.0) + (pz - bc.1) * (pz - bc.1)
        let dca = (px - ca.0) * (px - ca.0) + (pz - ca.1) * (pz - ca.1)
        if dab <= dbc && dab <= dca { return ab }
        if dbc <= dca { return bc }
        return ca
    }

    private static func closestPointOnSegmentXZ(px: Float, pz: Float, ax: Float, az: Float, bx: Float, bz: Float) -> (Float, Float) {
        let dx = bx - ax, dz = bz - az
        let len2 = dx * dx + dz * dz
        if len2 < 1e-6 { return (ax, az) }
        let t = min(max(((px - ax) * dx + (pz - az) * dz) / len2, 0), 1)
        return (ax + t * dx, az + t * dz)
    }
}
