import Foundation

enum ObjMapLoader {
    private static let objWorld = 0
    private static let objWall = 1
    private static let objIllusionary = 2
    private static let objRadio = 3

    private static let mtlDefault = 0
    private static let mtlInvisible = 1

    private struct Box6 {
        let x0: Float, x1: Float, y0: Float, y1: Float, z0: Float, z1: Float
    }

    static func loadBundledItaly() -> ObjMapMesh? {
        guard let url = Bundle.main.url(forResource: "cs_italy", withExtension: "obj"),
              let text = try? String(contentsOf: url, encoding: .utf8) else {
            return nil
        }
        return parse(text: text)
    }

    static func parse(text: String) -> ObjMapMesh? {
        var pos: [Float] = []
        var norm: [Float] = []
        var faceV: [Int] = []
        var faceN: [Int] = []
        var faceObj: [Int] = []
        var faceObjId: [Int] = []
        var faceMtl: [Int] = []

        var rawMinX: Float = .infinity, rawMaxX: Float = -.infinity
        var rawMinY: Float = .infinity, rawMaxY: Float = -.infinity
        var rawMinZ: Float = .infinity, rawMaxZ: Float = -.infinity

        var rawLineCount = 0
        var isExplicitZUp = false
        var isExplicitYUp = false
        var curObjKind = objWorld
        var curObjId = 0
        var curMtlKind = mtlDefault

        text.enumerateLines { rawLine, _ in
            let line = rawLine.trimmingCharacters(in: .whitespacesAndNewlines)
            if line.isEmpty { return }
            if line.first == "#" {
                if rawLineCount < 20 {
                    let lower = line.lowercased()
                    if lower.contains("z up") || lower.contains("z-up") || lower.contains("goldsrc") { isExplicitZUp = true }
                    if lower.contains("y up") || lower.contains("y-up") || lower.contains("gltf") { isExplicitYUp = true }
                }
                rawLineCount += 1
                return
            }

            if line.hasPrefix("v ") {
                let parts = line.dropFirst(2).split(whereSeparator: { $0 == " " || $0 == "\t" })
                if parts.count >= 3, let x = Float(parts[0]), let y = Float(parts[1]), let z = Float(parts[2]) {
                    pos.append(x); pos.append(y); pos.append(z)
                    rawMinX = min(rawMinX, x); rawMaxX = max(rawMaxX, x)
                    rawMinY = min(rawMinY, y); rawMaxY = max(rawMaxY, y)
                    rawMinZ = min(rawMinZ, z); rawMaxZ = max(rawMaxZ, z)
                }
            } else if line.hasPrefix("vn ") {
                let parts = line.dropFirst(3).split(whereSeparator: { $0 == " " || $0 == "\t" })
                if parts.count >= 3, let nx = Float(parts[0]), let ny = Float(parts[1]), let nz = Float(parts[2]) {
                    norm.append(nx); norm.append(ny); norm.append(nz)
                }
            } else if line.hasPrefix("o ") || line.hasPrefix("g ") {
                let name = String(line.dropFirst(2)).trimmingCharacters(in: .whitespaces).lowercased()
                curObjId += 1
                if name.contains("radio") { curObjKind = objRadio }
                else if name.contains("illusionary") { curObjKind = objIllusionary }
                else if name.contains("func_wall") { curObjKind = objWall }
                else { curObjKind = objWorld }
            } else if line.hasPrefix("usemtl ") {
                let mtl = String(line.dropFirst(7)).trimmingCharacters(in: .whitespaces).lowercased()
                curMtlKind = mtl.contains("invisible") ? mtlInvisible : mtlDefault
            } else if line.hasPrefix("f ") {
                let vCount = pos.count / 3
                let nCount = norm.count / 3
                let tokens = line.dropFirst(2).split(whereSeparator: { $0 == " " || $0 == "\t" })
                guard tokens.count >= 3 else { return }
                var verts: [Int] = []
                var norms: [Int] = []
                for tok in tokens {
                    let comps = tok.split(separator: "/", omittingEmptySubsequences: false)
                    guard let vRaw = Int(comps[0]) else { return }
                    let vIdx = vRaw > 0 ? vRaw - 1 : vCount + vRaw
                    guard vIdx >= 0 && vIdx < vCount else { return }
                    verts.append(vIdx)

                    var nIdx = -1
                    if comps.count >= 3, let nRaw = Int(comps[2]) {
                        let resolved = nRaw > 0 ? nRaw - 1 : nCount + nRaw
                        if resolved >= 0 && resolved < nCount { nIdx = resolved }
                    }
                    norms.append(nIdx)
                }
                for i in 1..<(verts.count - 1) {
                    faceV.append(verts[0]); faceV.append(verts[i]); faceV.append(verts[i + 1])
                    faceN.append(norms[0]); faceN.append(norms[i]); faceN.append(norms[i + 1])
                    faceObj.append(curObjKind)
                    faceObjId.append(curObjId)
                    faceMtl.append(curMtlKind)
                }
            }
        }

        let totalVerts = pos.count / 3
        let rawTriCount = faceV.count / 3
        guard totalVerts > 0 && rawTriCount > 0 else { return nil }

        let rawExtY = max(0.001, rawMaxY - rawMinY)
        let rawExtZ = max(0.001, rawMaxZ - rawMinZ)
        let needsZUpRotation = isExplicitZUp || (!isExplicitYUp && rawExtY > rawExtZ * 2.5 && rawExtZ > 2.0)
        if needsZUpRotation {
            rawMinX = .infinity; rawMaxX = -.infinity
            rawMinY = .infinity; rawMaxY = -.infinity
            rawMinZ = .infinity; rawMaxZ = -.infinity
            for i in 0..<totalVerts {
                let b = i * 3
                let x = pos[b], y = pos[b + 2], z = -pos[b + 1]
                pos[b] = x; pos[b + 1] = y; pos[b + 2] = z
                rawMinX = min(rawMinX, x); rawMaxX = max(rawMaxX, x)
                rawMinY = min(rawMinY, y); rawMaxY = max(rawMaxY, y)
                rawMinZ = min(rawMinZ, z); rawMaxZ = max(rawMaxZ, z)
            }
            for i in 0..<(norm.count / 3) {
                let b = i * 3
                let ny = norm[b + 2], nz = -norm[b + 1]
                norm[b + 1] = ny; norm[b + 2] = nz
            }
        }

        let extX = max(0.001, rawMaxX - rawMinX)
        let extY = max(0.001, rawMaxY - rawMinY)
        let extZ = max(0.001, rawMaxZ - rawMinZ)
        let maxExtent = max(extX, max(extY, extZ))
        let scale: Float = (maxExtent > 250 || maxExtent < 15) ? (130.86 / maxExtent) : 1.0

        for i in 0..<totalVerts {
            let b = i * 3
            pos[b] *= scale
            pos[b + 1] = (pos[b + 1] - rawMinY) * scale
            pos[b + 2] *= scale
        }

        let worldMinX = rawMinX * scale
        let worldMaxX = rawMaxX * scale
        let worldMinY: Float = 0
        let worldMaxY = (rawMaxY - rawMinY) * scale
        let worldMinZ = rawMinZ * scale
        let worldMaxZ = rawMaxZ * scale

        var triCoords = [Float]()
        var triNormals = [Float]()
        var triBounds = [Float]()
        var triObjKinds = [Int]()
        var triObjIds = [Int]()
        var triMtlKinds = [Int]()
        var triNormIndices = [Int]()
        triCoords.reserveCapacity(rawTriCount * 9)
        triNormals.reserveCapacity(rawTriCount * 3)
        triBounds.reserveCapacity(rawTriCount * 6)

        let objCount = curObjId + 1
        var objMinX = [Float](repeating: .infinity, count: objCount)
        var objMaxX = [Float](repeating: -.infinity, count: objCount)
        var objMinY = [Float](repeating: .infinity, count: objCount)
        var objMaxY = [Float](repeating: -.infinity, count: objCount)
        var objMinZ = [Float](repeating: .infinity, count: objCount)
        var objMaxZ = [Float](repeating: -.infinity, count: objCount)
        var objHasTop = [Bool](repeating: false, count: objCount)
        var objHasSide = [Bool](repeating: false, count: objCount)

        var validTris = 0
        for t in 0..<rawTriCount {
            let v0 = faceV[t * 3] * 3
            let v1 = faceV[t * 3 + 1] * 3
            let v2 = faceV[t * 3 + 2] * 3
            let ax = pos[v0], ay = pos[v0 + 1], az = pos[v0 + 2]
            let bx = pos[v1], by = pos[v1 + 1], bz = pos[v1 + 2]
            let cx = pos[v2], cy = pos[v2 + 1], cz = pos[v2 + 2]

            let ux = bx - ax, uy = by - ay, uz = bz - az
            let vx = cx - ax, vy = cy - ay, vz = cz - az
            let fnx = uy * vz - uz * vy
            let fny = uz * vx - ux * vz
            let fnz = ux * vy - uy * vx
            let len = sqrt(fnx * fnx + fny * fny + fnz * fnz)
            if len < 1e-6 { continue }
            let nx = fnx / len, ny = fny / len, nz = fnz / len

            let minX = min(ax, min(bx, cx)), maxX = max(ax, max(bx, cx))
            let minY = min(ay, min(by, cy)), maxY = max(ay, max(by, cy))
            let minZ = min(az, min(bz, cz)), maxZ = max(az, max(bz, cz))

            triCoords.append(contentsOf: [ax, ay, az, bx, by, bz, cx, cy, cz])
            triNormals.append(contentsOf: [nx, ny, nz])
            triBounds.append(contentsOf: [minX, maxX, minY, maxY, minZ, maxZ])
            triObjKinds.append(faceObj[t])
            let oid = faceObjId[t]
            triObjIds.append(oid)
            triMtlKinds.append(faceMtl[t])
            triNormIndices.append(contentsOf: [faceN[t * 3], faceN[t * 3 + 1], faceN[t * 3 + 2]])

            if oid < objCount {
                objMinX[oid] = min(objMinX[oid], minX); objMaxX[oid] = max(objMaxX[oid], maxX)
                objMinY[oid] = min(objMinY[oid], minY); objMaxY[oid] = max(objMaxY[oid], maxY)
                objMinZ[oid] = min(objMinZ[oid], minZ); objMaxZ[oid] = max(objMaxZ[oid], maxZ)
                if ny > 0.85 { objHasTop[oid] = true }
                if abs(ny) < 0.35 { objHasSide[oid] = true }
            }
            validTris += 1
        }

        // Track ceiling boxes and lamp boxes
        var ceilingBoxes: [Box6] = []
        var lampBoxes: [Box6] = [
            Box6(x0: 14.3, x1: 15.2, y0: 4.1, y1: 5.0, z0: -32.2, z1: -31.1),
            Box6(x0: -17.3, x1: -16.5, y0: 6.4, y1: 7.4, z0: -48.6, z1: -47.9),
            Box6(x0: -8.3, x1: -7.4, y0: 6.4, y1: 7.4, z0: -25.1, z1: -24.4),
            Box6(x0: -3.2, x1: -2.4, y0: 5.3, y1: 6.2, z0: -23.1, z1: -22.4),
            Box6(x0: 7.6, x1: 8.6, y0: 4.7, y1: 5.6, z0: 15.0, z1: 16.0),
            Box6(x0: -35.8, x1: -35.1, y0: 8.4, y1: 9.2, z0: -16.3, z1: -15.4),
            Box6(x0: -18.5, x1: -17.6, y0: 8.0, y1: 8.9, z0: 29.0, z1: 29.8),
            Box6(x0: 14.7, x1: 15.5, y0: 11.7, y1: 12.6, z0: -57.9, z1: -57.1),
            Box6(x0: 4.5, x1: 5.6, y0: 10.9, y1: 11.8, z0: -59.9, z1: -59.0)
        ]

        var crateBoxes: [Box6] = []
        var isCrateWall = [Bool](repeating: false, count: objCount)
        var isLampFuncWall = [Bool](repeating: false, count: objCount)

        for oid in 0..<objCount where objMaxX[oid] > objMinX[oid] {
            let dx = objMaxX[oid] - objMinX[oid]
            let dy = objMaxY[oid] - objMinY[oid]
            let dz = objMaxZ[oid] - objMinZ[oid]
            let mx = (objMinX[oid] + objMaxX[oid]) * 0.5
            let my = (objMinY[oid] + objMaxY[oid]) * 0.5
            let mz = (objMinZ[oid] + objMaxZ[oid]) * 0.5

            if objHasTop[oid] && objHasSide[oid] && dy >= 0.6 && dy <= 4.6 && dx <= 7.0 && dz <= 7.0 {
                if !((mx > 14 && mx < 26 && mz > -65 && mz < -54 && my > 8.5) || (mx > -38 && mx < -4 && mz > -46 && mz < 5 && my > 5.5)) {
                    isCrateWall[oid] = true
                    crateBoxes.append(Box6(x0: objMinX[oid], x1: objMaxX[oid], y0: objMinY[oid], y1: objMaxY[oid], z0: objMinZ[oid], z1: objMaxZ[oid]))
                }
            }
            if max(dx, max(dy, dz)) <= 1.25 && dy >= 0.14 && my >= 2.2 {
                isLampFuncWall[oid] = true
                lampBoxes.append(Box6(x0: objMinX[oid], x1: objMaxX[oid], y0: objMinY[oid], y1: objMaxY[oid], z0: objMinZ[oid], z1: objMaxZ[oid]))
            }
        }

        // Collect ceiling boxes for indoor Nhà Hoa protection
        for t in 0..<validTris {
            let ny = triNormals[t * 3 + 1]
            let b = t * 6
            let dy = triBounds[b + 3] - triBounds[b + 2]
            if ny < -0.82 && dy < 0.35 && triBounds[b + 2] >= 2.6 {
                ceilingBoxes.append(Box6(x0: triBounds[b], x1: triBounds[b + 1], y0: triBounds[b + 2], y1: triBounds[b + 3], z0: triBounds[b + 4], z1: triBounds[b + 5]))
            }
        }

        // Build spatial grid of real flat street/terrace floor triangles (excludes func_wall crates & illusionary railings)
        let flatFloorGrid = buildFlatFloorGrid(validTris: validTris, triCoords: triCoords, triNormals: triNormals, triBounds: triBounds, triObjKinds: triObjKinds, triMtlKinds: triMtlKinds)

        // Batches 0..21 standard, 22..24 stucco walls verified touching flat floor y=0.0, 2.03, 6.10
        var batchVerts = [[Float]](repeating: [], count: 25)
        var batchIndices = [[UInt32]](repeating: [], count: 25)

        for t in 0..<validTris {
            let tc = t * 9
            let ax = triCoords[tc], ay = triCoords[tc + 1], az = triCoords[tc + 2]
            let bx = triCoords[tc + 3], by = triCoords[tc + 4], bz = triCoords[tc + 5]
            let cx = triCoords[tc + 6], cy = triCoords[tc + 7], cz = triCoords[tc + 8]
            let nx = triNormals[t * 3], ny = triNormals[t * 3 + 1], nz = triNormals[t * 3 + 2]

            let mx = (ax + bx + cx) / 3
            let my = (ay + by + cy) / 3
            let mz = (az + bz + cz) / 3

            let tb = t * 6
            let x0 = triBounds[tb], x1 = triBounds[tb + 1]
            let y0 = triBounds[tb + 2], y1 = triBounds[tb + 3]
            let z0 = triBounds[tb + 4], z1 = triBounds[tb + 5]
            let dx = x1 - x0
            let dy = y1 - y0
            let dz = z1 - z0

            let objKind = triObjKinds[t]
            let oid = triObjIds[t]
            let mtlKind = triMtlKinds[t]

            let hasCeiling = ceilingBoxes.contains { mx >= $0.x0 - 0.5 && mx <= $0.x1 + 0.5 && mz >= $0.z0 - 0.5 && mz <= $0.z1 + 0.5 && $0.y0 > my + 0.8 && $0.y0 < my + 6.5 }

            var matCode = 0
            var r: Float = 0.90, g: Float = 0.78, b: Float = 0.58
            var matchedLamp: Box6? = nil

            // 1. Radio prop in Hostage House F2
            if objKind == objRadio {
                matCode = 6; r = 0.35; g = 0.25; b = 0.16
            } else if mtlKind == mtlInvisible || objKind == objIllusionary {
                // 2. Masked entities: CT double doors, hanging lamps, wrought-iron railings
                if mz >= 52.0 && my <= 3.6 && dy >= 1.2 {
                    matCode = 6; r = 0.96; g = 0.94; b = 0.92
                } else if dy < 1.2 && dx < 0.8 && dz < 0.8 {
                    matCode = 15; r = 1.0; g = 0.98; b = 0.92
                } else {
                    matCode = 9; r = 1.0; g = 1.0; b = 1.0
                }
            } else {
                // 3. Market Canopies & Shop Awnings
                let isUpperBlueCanopy = mx >= 9.8 && mx <= 18.2 && mz >= 6.2 && mz <= 13.4 && my >= 4.45 && my <= 5.85 &&
                    (ny > 0.45 || ny <= -0.70 || (abs(ny) <= 0.45 && dy <= 0.65)) && max(dx, dz) >= 0.45
                // Exclude Market West projecting stone eave (x=[-11.5,-6.4], z=[1.7,5.5]) so it renders as clean plaster/soffit
                let isUpperMarketAwning = my >= 4.45 && my <= 5.85 &&
                    ((mx >= 3.7 && mx <= 9.6 && mz >= 17.3 && mz <= 20.2) ||
                     (mx >= 13.7 && mx <= 22.9 && mz >= 16.9 && mz <= 19.4))
                let isLowerMarketStallAwning = mx >= -11.2 && mx <= 18.2 && mz >= -4.5 && mz <= 18.5 && my >= 2.55 && my <= 4.65

                if isUpperBlueCanopy {
                    matCode = 11; r = 0.98; g = 0.98; b = 1.0
                } else if (isUpperMarketAwning || isLowerMarketStallAwning) &&
                            (ny >= 0.45 && ny <= 0.995 || (ny <= -0.70 && my >= 2.7) || (abs(ny) <= 0.45 && dy <= 0.55 && isUpperMarketAwning)) &&
                            max(dx, dz) >= 0.45 {
                    matCode = 8
                    let awningTone = (Int(floor(mx / 6)) + Int(floor(mz / 6))) & 3
                    switch awningTone {
                    case 0: r = 0.92; g = 0.48; b = 0.40
                    case 1: r = 0.54; g = 0.64; b = 0.46
                    case 2: r = 0.94; g = 0.88; b = 0.76
                    default: r = 0.86; g = 0.62; b = 0.42
                    }
                } else {
                    // 4. Crates & Market Stalls
                    let isLowMarketStall = mx >= -9.0 && mx <= 17.5 && mz >= -3.5 && mz <= 16.5 &&
                        my >= 2.0 && my <= 3.6 && dy >= 0.35 && dy <= 1.45 && max(dx, dz) >= 0.45 && max(dx, dz) <= 2.6 && abs(ny) <= 0.35
                    let validFuncWallCrate = isCrateWall[oid] && !(ny > 0.70 && max(dx, dz) > 2.65)
                    let insideCrate = my < 9.5 && crateBoxes.contains { cb in
                        x0 >= cb.x0 - 0.10 && x1 <= cb.x1 + 0.10 &&
                        y0 >= cb.y0 - 0.10 && y1 <= cb.y1 + 0.10 &&
                        z0 >= cb.z0 - 0.10 && z1 <= cb.z1 + 0.10 &&
                        !(ny > 0.70 && max(dx, dz) > 2.65)
                    }

                    if validFuncWallCrate || insideCrate || isLowMarketStall {
                        matCode = 6; r = 1.0; g = 0.98; b = 0.94
                    } else if objKind == objWall && isLampFuncWall[oid] {
                        let isBracket = (dy < 0.16 && (dx > 0.3 || dz > 0.3))
                        if isBracket { matCode = 5; r = 0.24; g = 0.26; b = 0.29 }
                        else { matCode = 15; r = 1.0; g = 0.98; b = 0.92 }
                    } else {
                        // 5. Walkable upper area checks
                        let inHostageRoom = mx >= 13.8 && mx <= 26.2 && mz >= -65.5 && mz <= -53.8 && my >= 5.9 && my <= 9.8
                        let inHostageStairs = mx >= 17.0 && mx <= 25.5 && mz >= -65.8 && mz <= -62.2 && my >= 5.9 && my <= 9.7
                        let inAptWalkable = mx >= -39.5 && mx <= -24.0 && mz >= -45.0 && mz <= 4.0 && my <= 6.75
                        let inNhaHoaBridge = mx >= -24.2 && mx <= -17.5 && mz >= -52.0 && mz <= -20.5 && my <= 6.75
                        let inNhaHoaFloor = mx >= -24.5 && mx <= -4.2 && mz >= -22.0 && mz <= 5.5 && my <= 6.75
                        let inTSpawnWalkable = mz <= -45.5 && my <= 6.55
                        let inLongRamp = mx >= 13.5 && mx <= 24.5 && mz >= -49.0 && mz <= -10.0 && my <= 6.55
                        let inMidTRamp = mx >= -6.0 && mx <= 5.0 && mz >= -62.5 && mz <= -49.5 && my <= 6.55
                        let inWalkableUpperArea = inHostageRoom || inHostageStairs || inAptWalkable ||
                            inNhaHoaBridge || inNhaHoaFloor || inTSpawnWalkable || inLongRamp || inMidTRamp || hasCeiling

                        let isCtGreyTowerTop = ny >= 0.995 && mx < -18 && mz > 50 && my > 6.0
                        let isThinWallParapet = ny >= 0.995 && my < 9.5 && min(dx, dz) < 0.72

                        if ny > 0.22 && !inWalkableUpperArea && !isCtGreyTowerTop && !isThinWallParapet && (my >= 9.65 || my >= 4.70) {
                            // 6. Terracotta Roofs
                            matCode = 2
                            let roofShift: Float = (((Int(floor(mx / 10)) + Int(floor(mz / 10))) & 1) == 1 ? 0.02 : -0.02)
                            r = 0.98 + roofShift; g = 0.95; b = 0.94
                        } else {
                            // 7. Genuine Staircases
                            let inTSpawnCellarStairs =
                                (mx >= -1.5 && mx <= 3.6 && mz >= -63.0 && mz <= -60.0 && my >= 4.65 && my <= 6.05) ||
                                (mx >= -5.5 && mx <= -1.0 && mz >= -61.8 && mz <= -51.6 && my >= 2.35 && my <= 4.60)
                            let inAptStairs =
                                (mx >= -37.5 && mx <= -35.5 && mz >= -22.5 && mz <= -9.0 && my >= 2.65 && my <= 6.05) ||
                                (mx >= -32.8 && mx <= -24.4 && mz >= -43.0 && mz <= -33.0 && my >= 2.35 && my <= 6.05)
                            let inMidBalconyStairs = mx >= -17.8 && mx <= -14.5 && mz >= -8.5 && mz <= -5.2 && my >= 5.40 && my <= 6.22
                            let inRealStaircase = inHostageStairs || inTSpawnCellarStairs || inAptStairs || inMidBalconyStairs

                            if inRealStaircase && ny >= 0.992 && dy <= 0.06 && min(dx, dz) <= 0.85 && !(inHostageStairs && my >= 9.25) {
                                matCode = 10; r = 1.0; g = 1.0; b = 1.0
                            } else if inRealStaircase && abs(ny) < 0.35 && dy <= 0.45 {
                                matCode = 10; r = 0.88; g = 0.88; b = 0.88
                            } else if ny > 0.70 || (ny >= 0.45 && my < 6.65) {
                                // 8. Walkable Floors
                                let inAptFloor = mx >= -39.5 && mx <= -24.5 && mz >= -35.0 && mz <= 4.0 && my >= 5.8 && my <= 7.0
                                let inNhaHoaRoomFloor = (mx >= -24.2 && mx <= -4.8 && mz >= -21.5 && mz <= 5.2 && my >= 5.0 && my <= 7.0 && hasCeiling) ||
                                    (mx >= -24.2 && mx <= -5.2 && mz >= -21.2 && mz <= -3.3 && my >= 5.8 && my <= 7.0)
                                let inWineCellar = (mx <= -17.5 && mz >= -58.0 && mz <= -36.0 && my < 5.6) ||
                                    (mx >= -18.0 && mx <= 2.0 && mz >= -62.0 && mz <= -46.0 && my < 4.5)
                                if (inHostageRoom && my >= 7.5) || inAptFloor || inNhaHoaRoomFloor {
                                    matCode = 7; r = 0.96; g = 0.94; b = 0.92
                                } else if inHostageRoom || inWineCellar {
                                    matCode = 1; r = 1.0; g = 1.0; b = 1.0
                                } else {
                                    matCode = 4; r = 1.0; g = 1.0; b = 1.0
                                }
                            } else if ny >= -0.96 && ny <= -0.15 && max(dx, dz) <= 2.5 && my < 12.0 && isArchSoffitArea(mx: mx, my: my, mz: mz) {
                                matCode = 5; r = 1.0; g = 1.0; b = 1.0
                            } else if ny < -0.50 {
                                matCode = 3; r = 1.0; g = 1.0; b = 1.0
                            } else {
                                // Lamps & Decorative Walls & Stucco Facades
                                matchedLamp = lampBoxes.first { b6 in
                                    mx >= b6.x0 - 0.14 && mx <= b6.x1 + 0.14 &&
                                    my >= b6.y0 - 0.14 && my <= b6.y1 + 0.14 &&
                                    mz >= b6.z0 - 0.14 && mz <= b6.z1 + 0.14
                                }
                                if matchedLamp != nil && max(dx, max(dy, dz)) <= 0.95 {
                                    matCode = 15; r = 1.0; g = 0.98; b = 0.92
                                } else if abs(ny) <= 0.30 && dy <= 0.22 && !isArchOpeningFace(mx: mx, my: my, mz: mz) {
                                    if my >= 8.0 { matCode = 7; r = 0.92; g = 0.88; b = 0.84 }
                                    else { matCode = 5; r = 1.0; g = 1.0; b = 1.0 }
                                } else if mx >= -27.5 && mx <= -17.0 && mz >= 40.0 && mz <= 56.0 && my <= 3.1 {
                                    matCode = 5; r = 1.0; g = 1.0; b = 1.0
                                } else {
                                    // West Cellar tunnel walls (brightened stone plinth); CT Spawn uses uniform low 0.68m shader wainscot
                                    if mx <= -18 && mz <= -38 && my < 5.6 {
                                        matCode = 5; r = 1.0; g = 1.0; b = 1.0
                                    } else {
                                        // 11. Varied Mediterranean Stucco House Facades (muted sun-bleached CS 1.6 cs_italy palette)
                                        matCode = 0
                                        let facadeShift: Float = (((Int(floor(mx / 16)) + Int(floor(mz / 16))) & 1) == 1 ? 0.013 : -0.012)
                                        if mx >= 12 && mz <= -46 {
                                            r = 0.92 + facadeShift; g = 0.72; b = 0.63
                                        } else if mx >= -18 && mx <= 12 && mz <= -46 {
                                            r = 0.94; g = 0.89 + facadeShift; b = 0.80
                                        } else if mx < -18 && mz <= -46 {
                                            r = 0.80; g = 0.86 + facadeShift; b = 0.78
                                        } else if mx < -18 && mz >= 34 {
                                            r = 0.93; g = 0.84 + facadeShift; b = 0.73
                                        } else if mx >= -18 && mz >= 34 {
                                            r = 0.92 + facadeShift; g = 0.92; b = 0.90
                                        } else if mx < -18 && mz >= -46 && mz <= 34 {
                                            r = 0.91; g = 0.85 + facadeShift; b = 0.73
                                        } else if mx >= -18 && mx <= 4 && mz >= 20 && mz <= 34 {
                                            r = 0.94 + facadeShift; g = 0.92; b = 0.88
                                        } else if mx >= -18 && mx <= -5 && mz >= -14 && mz <= 20 {
                                            r = 0.80; g = 0.86 + facadeShift; b = 0.80
                                        } else if mx >= 14.5 && mz >= -46 && mz <= 20 {
                                            r = 0.92 + facadeShift; g = 0.77; b = 0.69
                                        } else if mx >= -5 && mx <= 14.5 && mz >= -14 && mz <= 22 {
                                            r = 0.93; g = 0.78 + facadeShift; b = 0.70
                                        } else if mx >= -18 && mx <= -1 && mz >= -46 && mz <= -14 {
                                            r = 0.92 + facadeShift; g = 0.87; b = 0.75
                                        } else if mx >= 4 && mz >= 20 && mz <= 34 {
                                            r = 0.94; g = 0.88 + facadeShift; b = 0.77
                                        } else {
                                            r = 0.93; g = 0.90 + facadeShift; b = 0.84
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if matCode == 0 && abs(ny) < 0.35 && objKind != objWall && objKind != objIllusionary && max(dx, dz) >= 0.25 {
                let wBatch = detectWainscotBatch(ax: ax, az: az, bx: bx, bz: bz, cx: cx, cz: cz, y0: y0, y1: y1, nx: nx, nz: nz, grid: flatFloorGrid)
                if wBatch > 0 { matCode = wBatch }
            }

            let coords = [(ax, ay, az), (bx, by, bz), (cx, cy, cz)]
            let isCrateSurface = (matCode == 6 && r > 0.95)
            let baseVertIdx = UInt32(batchVerts[matCode].count / 11)
            for (vi, pt) in coords.enumerated() {
                let u: Float
                let v: Float
                if matCode == 15 {
                    let lb = matchedLamp ?? Box6(x0: x0, x1: x1, y0: y0, y1: y1, z0: z0, z1: z1)
                    let lx = max(0.05, lb.x1 - lb.x0), ly = max(0.05, lb.y1 - lb.y0), lz = max(0.05, lb.z1 - lb.z0)
                    if abs(ny) > 0.7 {
                        u = min(max((pt.0 - lb.x0) / lx, 0), 1)
                        v = min(max((pt.2 - lb.z0) / lz, 0), 1)
                    } else {
                        let hU = abs(nx) > abs(nz) ? ((pt.2 - lb.z0) / lz) : ((pt.0 - lb.x0) / lx)
                        u = min(max(hU, 0), 1)
                        v = min(max(1.0 - (pt.1 - lb.y0) / ly, 0), 1)
                    }
                } else if isCrateSurface && abs(ny) > 0.7 {
                    u = pt.0 * 0.56; v = pt.2 * 0.56
                } else if isCrateSurface {
                    u = (abs(nx) > abs(nz) ? pt.2 : pt.0) * 0.56
                    v = -pt.1 * 0.56
                } else if matCode == 10 && abs(ny) > 0.7 {
                    if dx > dz { u = pt.0 * 0.45; v = pt.2 * 0.72 }
                    else { u = pt.2 * 0.45; v = pt.0 * 0.72 }
                } else if abs(ny) > 0.7 {
                    u = pt.0 * 0.45; v = pt.2 * 0.45
                } else if matCode == 2 {
                    u = (abs(nx) > abs(nz) ? pt.2 : pt.0) * 0.45
                    v = -pt.1 * 0.55
                } else {
                    u = (abs(nx) > abs(nz) ? pt.2 : pt.0) * 0.36
                    v = -pt.1 * 0.36
                }
                batchVerts[matCode].append(contentsOf: [pt.0, pt.1, pt.2, nx, ny, nz, u, v, r, g, b])
                batchIndices[matCode].append(baseVertIdx + UInt32(vi))
            }
        }

        // 12..21: Append framed art, faux shuttered windows, Market fashion show posters & closed street doors
        appendWallPaintings(batchVerts: &batchVerts, batchIndices: &batchIndices)

        var batches: [ObjMaterialBatch] = []
        for code in 0..<25 where !batchIndices[code].isEmpty {
            batches.append(ObjMaterialBatch(matCode: code, vertices: batchVerts[code], indices: batchIndices[code]))
        }

        return ObjMapMesh(
            minX: worldMinX, maxX: worldMaxX, minY: worldMinY, maxY: worldMaxY, minZ: worldMinZ, maxZ: worldMaxZ,
            triCount: validTris, triCoords: triCoords, triNormals: triNormals, triBounds: triBounds, batches: batches
        )
    }

    private static func isArchSoffitArea(mx: Float, my: Float, mz: Float) -> Bool {
        if my >= 4.0 && mx >= 17.5 && mx <= 21.5 && mz >= -13.1 && mz <= -11.3 { return true }
        if my >= 2.2 && mx >= -21.5 && mx <= -13.0 && mz >= 20.0 && mz <= 35.0 { return true }
        if my >= 4.0 && mx >= -8.0 && mx <= 2.0 && mz >= -52.5 && mz <= -49.0 { return true }
        return false
    }

    private static func isArchOpeningFace(mx: Float, my: Float, mz: Float) -> Bool {
        if mx >= 16.5 && mx <= 22.5 && mz >= -13.5 && mz <= -11.0 && my >= 3.2 && my <= 6.2 { return true }
        if mx >= -22.0 && mx <= -12.5 && mz >= 19.5 && mz <= 35.5 && my >= 2.0 && my <= 5.2 { return true }
        if mx >= -8.5 && mx <= 2.5 && mz >= -53.0 && mz <= -48.5 && my >= 3.2 && my <= 6.5 { return true }
        return false
    }

    private struct FloorTriXZ {
        let x0, x1, z0, z1: Float
        let ax, az, bx, bz, cx, cz: Float
    }

    private static func floorCellKey(lvlIdx: Int, gx: Int, gz: Int) -> Int64 {
        return (Int64(lvlIdx) << 40) | ((Int64(gx) & 0xFFFFF) << 20) | (Int64(gz) & 0xFFFFF)
    }

    private static func buildFlatFloorGrid(
        validTris: Int, triCoords: [Float], triNormals: [Float], triBounds: [Float],
        triObjKinds: [Int], triMtlKinds: [Int]
    ) -> [Int64: [FloorTriXZ]] {
        var grid: [Int64: [FloorTriXZ]] = [:]
        grid.reserveCapacity(1024)
        for t in 0..<validTris {
            if triMtlKinds[t] == mtlInvisible { continue }
            let ok = triObjKinds[t]
            if ok == objWall || ok == objIllusionary { continue }
            let ny = triNormals[t * 3 + 1]
            if ny <= 0.92 { continue }
            let b = t * 6
            let y0 = triBounds[b + 2], y1 = triBounds[b + 3]
            if y1 - y0 > 0.08 { continue }
            let my = (y0 + y1) * 0.5
            let lvlIdx: Int
            if my >= -0.10 && my <= 0.30 { lvlIdx = 0 }
            else if my >= 1.90 && my <= 2.38 { lvlIdx = 1 }
            else if my >= 5.95 && my <= 6.45 { lvlIdx = 2 }
            else { continue }
            let c = t * 9
            let ft = FloorTriXZ(
                x0: triBounds[b], x1: triBounds[b + 1], z0: triBounds[b + 4], z1: triBounds[b + 5],
                ax: triCoords[c], az: triCoords[c + 2],
                bx: triCoords[c + 3], bz: triCoords[c + 5],
                cx: triCoords[c + 6], cz: triCoords[c + 8]
            )
            let gx0 = Int(floor((ft.x0 - 0.05) * 0.5))
            let gx1 = Int(floor((ft.x1 + 0.05) * 0.5))
            let gz0 = Int(floor((ft.z0 - 0.05) * 0.5))
            let gz1 = Int(floor((ft.z1 + 0.05) * 0.5))
            for gx in gx0...gx1 {
                for gz in gz0...gz1 {
                    grid[floorCellKey(lvlIdx: lvlIdx, gx: gx, gz: gz), default: []].append(ft)
                }
            }
        }
        return grid
    }

    private static func hasFloorPointXZ(px: Float, pz: Float, lvlIdx: Int, grid: [Int64: [FloorTriXZ]]) -> Bool {
        let gx = Int(floor(px * 0.5)), gz = Int(floor(pz * 0.5))
        guard let bucket = grid[floorCellKey(lvlIdx: lvlIdx, gx: gx, gz: gz)] else { return false }
        for f in bucket {
            if px < f.x0 - 0.05 || px > f.x1 + 0.05 || pz < f.z0 - 0.05 || pz > f.z1 + 0.05 { continue }
            let d1 = (px - f.bx) * (f.az - f.bz) - (f.ax - f.bx) * (pz - f.bz)
            let d2 = (px - f.cx) * (f.bz - f.cz) - (f.bx - f.cx) * (pz - f.cz)
            let d3 = (px - f.ax) * (f.cz - f.az) - (f.cx - f.ax) * (pz - f.az)
            let hasNeg = d1 < -0.02 || d2 < -0.02 || d3 < -0.02
            let hasPos = d1 > 0.02 || d2 > 0.02 || d3 > 0.02
            if !(hasNeg && hasPos) { return true }
        }
        return false
    }

    private static func detectWainscotBatch(
        ax: Float, az: Float, bx: Float, bz: Float, cx: Float, cz: Float,
        y0: Float, y1: Float, nx: Float, nz: Float, grid: [Int64: [FloorTriXZ]]
    ) -> Int {
        var pAx = ax, pAz = az, pBx = ax, pBz = az
        if bx < pAx || (bx == pAx && bz < pAz) { pAx = bx; pAz = bz }
        if bx > pBx || (bx == pBx && bz > pBz) { pBx = bx; pBz = bz }
        if cx < pAx || (cx == pAx && cz < pAz) { pAx = cx; pAz = cz }
        if cx > pBx || (cx == pBx && cz > pBz) { pBx = cx; pBz = cz }
        let nLen = sqrt(nx * nx + nz * nz)
        if nLen < 1e-4 { return 0 }
        let ox = (nx / nLen) * 0.45
        let oz = (nz / nLen) * 0.45
        let levels: [(Int, Float, Int)] = [(0, 0.0, 22), (1, 2.03, 23), (2, 6.10, 24)]
        for (lvlIdx, lvlY, batchCode) in levels {
            if y0 > lvlY + 0.68 || y1 < lvlY - 0.15 { continue }
            let t1x = pAx + (pBx - pAx) * 0.15 + ox, t1z = pAz + (pBz - pAz) * 0.15 + oz
            let t2x = pAx + (pBx - pAx) * 0.50 + ox, t2z = pAz + (pBz - pAz) * 0.50 + oz
            let t3x = pAx + (pBx - pAx) * 0.85 + ox, t3z = pAz + (pBz - pAz) * 0.85 + oz
            if hasFloorPointXZ(px: t1x, pz: t1z, lvlIdx: lvlIdx, grid: grid) &&
               hasFloorPointXZ(px: t2x, pz: t2z, lvlIdx: lvlIdx, grid: grid) &&
               hasFloorPointXZ(px: t3x, pz: t3z, lvlIdx: lvlIdx, grid: grid) {
                return batchCode
            }
        }
        return 0
    }

    private static func appendWallPaintings(batchVerts: inout [[Float]], batchIndices: inout [[UInt32]]) {
        struct Spec { let matCode: Int; let cx, cy, cz, nx, nz, w, h: Float }
        let specs: [Spec] = [
            Spec(matCode: 12, cx: 5.90, cy: 8.95, cz: -47.17, nx: 0, nz: -1, w: 2.60, h: 3.10),
            Spec(matCode: 13, cx: -11.60, cy: 8.20, cz: -52.80, nx: 0, nz: 1, w: 2.00, h: 1.45),
            Spec(matCode: 12, cx: -13.15, cy: 2.75, cz: 51.99, nx: 0, nz: -1, w: 1.85, h: 2.40),
            Spec(matCode: 13, cx: -15.80, cy: 2.70, cz: 60.52, nx: 0, nz: -1, w: 1.85, h: 1.45),
            Spec(matCode: 14, cx: 0.38, cy: 4.15, cz: -24.80, nx: -1, nz: 0, w: 1.95, h: 1.50),
            Spec(matCode: 12, cx: 0.38, cy: 4.35, cz: -37.10, nx: -1, nz: 0, w: 1.85, h: 2.20),
            Spec(matCode: 13, cx: 12.97, cy: 4.15, cz: -14.20, nx: -1, nz: 0, w: 1.95, h: 1.50),
            Spec(matCode: 14, cx: -3.15, cy: 4.15, cz: 12.97, nx: 0, nz: -1, w: 1.95, h: 1.50),
            // 16..17: Faux Shuttered Italian Windows on tall house facades
            Spec(matCode: 16, cx: -11.82, cy: 4.80, cz: 35.50, nx: -1, nz: 0, w: 1.50, h: 2.15),
            Spec(matCode: 17, cx: -11.82, cy: 4.80, cz: 39.50, nx: -1, nz: 0, w: 1.50, h: 2.15),
            Spec(matCode: 16, cx: -11.82, cy: 7.60, cz: 35.50, nx: -1, nz: 0, w: 1.38, h: 1.95),
            Spec(matCode: 16, cx: -11.82, cy: 7.60, cz: 39.50, nx: -1, nz: 0, w: 1.38, h: 1.95),
            Spec(matCode: 17, cx: -18.50, cy: 4.80, cz: 51.99, nx: 0, nz: -1, w: 1.48, h: 2.10),
            Spec(matCode: 16, cx: -24.50, cy: 4.80, cz: 51.99, nx: 0, nz: -1, w: 1.48, h: 2.10),
            Spec(matCode: 16, cx: -15.50, cy: 7.60, cz: 60.52, nx: 0, nz: -1, w: 1.40, h: 2.00),
            Spec(matCode: 17, cx: -20.50, cy: 7.60, cz: 60.52, nx: 0, nz: -1, w: 1.40, h: 2.00),
            Spec(matCode: 17, cx: 8.00, cy: 7.80, cz: 1.66, nx: 0, nz: 1, w: 1.42, h: 2.00),
            Spec(matCode: 16, cx: 12.60, cy: 7.80, cz: 1.66, nx: 0, nz: 1, w: 1.42, h: 2.00),
            Spec(matCode: 16, cx: 3.28, cy: 7.50, cz: 3.40, nx: 1, nz: 0, w: 1.42, h: 2.00),
            Spec(matCode: 17, cx: 3.28, cy: 7.50, cz: 7.60, nx: 1, nz: 0, w: 1.42, h: 2.00),
            Spec(matCode: 16, cx: -5.31, cy: 7.40, cz: 7.00, nx: -1, nz: 0, w: 1.40, h: 1.95),
            Spec(matCode: 16, cx: -5.25, cy: 8.10, cz: -18.50, nx: 1, nz: 0, w: 1.50, h: 2.15),
            Spec(matCode: 17, cx: -5.25, cy: 8.10, cz: -34.00, nx: 1, nz: 0, w: 1.50, h: 2.15),
            Spec(matCode: 16, cx: -5.25, cy: 8.10, cz: -41.50, nx: 1, nz: 0, w: 1.50, h: 2.15),
            Spec(matCode: 17, cx: -5.25, cy: 5.15, cz: -18.50, nx: 1, nz: 0, w: 1.42, h: 2.00),
            Spec(matCode: 16, cx: -5.25, cy: 5.15, cz: -34.00, nx: 1, nz: 0, w: 1.42, h: 2.00),
            Spec(matCode: 17, cx: 0.38, cy: 7.80, cz: -25.00, nx: -1, nz: 0, w: 1.45, h: 2.10),
            Spec(matCode: 16, cx: 0.38, cy: 7.80, cz: -37.00, nx: -1, nz: 0, w: 1.45, h: 2.10),
            Spec(matCode: 16, cx: 3.00, cy: 10.60, cz: -47.17, nx: 0, nz: -1, w: 1.45, h: 2.10),
            Spec(matCode: 17, cx: 9.50, cy: 10.60, cz: -47.17, nx: 0, nz: -1, w: 1.45, h: 2.10),
            // 18..19: Market Square Counter-Strike Game Posters (raised cleanly above 4.07m cornice)
            Spec(matCode: 18, cx: 3.28, cy: 5.08, cz: 4.20, nx: 1, nz: 0, w: 1.45, h: 2.00),
            Spec(matCode: 19, cx: 3.28, cy: 5.08, cz: 7.40, nx: 1, nz: 0, w: 1.45, h: 2.00),
            Spec(matCode: 19, cx: 11.40, cy: 4.92, cz: 1.66, nx: 0, nz: 1, w: 1.40, h: 1.80),
            Spec(matCode: 18, cx: 14.30, cy: 4.92, cz: 1.66, nx: 0, nz: 1, w: 1.40, h: 1.80),
            Spec(matCode: 18, cx: 12.00, cy: 4.92, cz: 19.88, nx: 0, nz: -1, w: 1.40, h: 1.80),
            // 20..21: Closed Ground-Floor Wooden Italian Street Doors
            Spec(matCode: 20, cx: -11.82, cy: 1.32, cz: 37.50, nx: -1, nz: 0, w: 1.60, h: 2.64),
            Spec(matCode: 21, cx: -18.00, cy: 1.32, cz: 60.52, nx: 0, nz: -1, w: 1.60, h: 2.64),
            Spec(matCode: 20, cx: -21.98, cy: 3.56, cz: 3.50, nx: -1, nz: 0, w: 1.55, h: 2.64),
            Spec(matCode: 21, cx: -21.98, cy: 3.56, cz: 12.00, nx: -1, nz: 0, w: 1.55, h: 2.64),
            Spec(matCode: 21, cx: -26.79, cy: 3.56, cz: 8.00, nx: 1, nz: 0, w: 1.55, h: 2.64),
            Spec(matCode: 20, cx: -26.79, cy: 3.56, cz: 19.00, nx: 1, nz: 0, w: 1.55, h: 2.64),
            Spec(matCode: 20, cx: -25.20, cy: 3.56, cz: -3.22, nx: 0, nz: 1, w: 1.60, h: 2.64),
            Spec(matCode: 20, cx: -5.25, cy: 3.56, cz: -16.50, nx: 1, nz: 0, w: 1.65, h: 2.64),
            Spec(matCode: 21, cx: -5.25, cy: 3.56, cz: -30.50, nx: 1, nz: 0, w: 1.65, h: 2.64),
            Spec(matCode: 20, cx: -5.25, cy: 3.56, cz: -41.50, nx: 1, nz: 0, w: 1.60, h: 2.64),
            Spec(matCode: 20, cx: 0.38, cy: 3.56, cz: -29.50, nx: -1, nz: 0, w: 1.65, h: 2.64),
            Spec(matCode: 21, cx: 0.38, cy: 3.56, cz: -41.50, nx: -1, nz: 0, w: 1.60, h: 2.64),
            Spec(matCode: 20, cx: 6.80, cy: 3.56, cz: -21.92, nx: 0, nz: 1, w: 1.70, h: 2.64),
            Spec(matCode: 21, cx: 12.97, cy: 3.56, cz: -16.80, nx: -1, nz: 0, w: 1.65, h: 2.64),
            Spec(matCode: 20, cx: 3.28, cy: 3.56, cz: 5.80, nx: 1, nz: 0, w: 1.50, h: 2.64),
            Spec(matCode: 21, cx: 12.85, cy: 3.56, cz: 1.66, nx: 0, nz: 1, w: 1.38, h: 2.64),
            Spec(matCode: 20, cx: 2.80, cy: 7.42, cz: -47.17, nx: 0, nz: -1, w: 1.65, h: 2.64),
            Spec(matCode: 21, cx: 9.60, cy: 7.42, cz: -47.17, nx: 0, nz: -1, w: 1.65, h: 2.64)
        ]

        for p in specs {
            // Viewer looks -normal, so screen-right = (-n) x up = (nz, 0, -nx) so text reads left-to-right
            let rx = p.nz
            let rz = -p.nx
            let hw = p.w * 0.5
            let hh = p.h * 0.5

            let blX = p.cx - rx * hw, blY = p.cy - hh, blZ = p.cz - rz * hw
            let brX = p.cx + rx * hw, brY = p.cy - hh, brZ = p.cz + rz * hw
            let trX = p.cx + rx * hw, trY = p.cy + hh, trZ = p.cz + rz * hw
            let tlX = p.cx - rx * hw, tlY = p.cy + hh, tlZ = p.cz - rz * hw

            let mc = p.matCode
            let base = UInt32(batchVerts[mc].count / 11)
            let verts: [(Float, Float, Float, Float, Float)] = [
                (blX, blY, blZ, 0, 1),
                (brX, brY, brZ, 1, 1),
                (trX, trY, trZ, 1, 0),
                (tlX, tlY, tlZ, 0, 0)
            ]
            for v in verts {
                batchVerts[mc].append(contentsOf: [v.0, v.1, v.2, p.nx, 0, p.nz, v.3, v.4, 1, 1, 1])
            }
            batchIndices[mc].append(contentsOf: [base, base + 1, base + 2, base, base + 2, base + 3])
        }
    }
}
