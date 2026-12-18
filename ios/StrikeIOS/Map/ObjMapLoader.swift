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

        var batchVerts = [[Float]](repeating: [], count: 16)
        var batchIndices = [[UInt32]](repeating: [], count: 16)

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
            let dx = triBounds[tb + 1] - triBounds[tb]
            let dy = triBounds[tb + 3] - triBounds[tb + 2]
            let dz = triBounds[tb + 5] - triBounds[tb + 4]

            let objKind = triObjKinds[t]
            let oid = triObjIds[t]
            let mtlKind = triMtlKinds[t]

            let inNhaHoaBridge = (mx >= -24.2 && mx <= -17.5 && mz >= -52.0 && mz <= -20.5 && my <= 6.75)
            let inNhaHoaFloor = (mx >= -24.5 && mx <= -4.2 && mz >= -22.0 && mz <= 5.5 && my <= 6.75)
            let hasCeiling = ceilingBoxes.contains { mx >= $0.x0 - 0.5 && mx <= $0.x1 + 0.5 && mz >= $0.z0 - 0.5 && mz <= $0.z1 + 0.5 && $0.y0 > my + 0.8 && $0.y0 < my + 6.5 }

            var matCode = 0
            var r: Float = 0.90, g: Float = 0.78, b: Float = 0.58

            if objKind == objRadio {
                matCode = 6; r = 0.35; g = 0.25; b = 0.16
            } else if objKind == objWall && isLampFuncWall[oid] {
                let isBracket = (dy < 0.16 && (dx > 0.3 || dz > 0.3))
                if isBracket { matCode = 9; r = 0.28; g = 0.30; b = 0.33 }
                else { matCode = 15; r = 1.0; g = 0.98; b = 0.92 }
            } else if objKind == objIllusionary && mtlKind == mtlInvisible && dy < 1.2 && dx < 0.8 && dz < 0.8 && my > 2.2 {
                matCode = 15; r = 1.0; g = 0.98; b = 0.92
            } else if objKind == objIllusionary && mtlKind == mtlInvisible {
                if ny < -0.5 { matCode = 3; r = 0.45; g = 0.32; b = 0.20 }
                else { matCode = 9; r = 0.35; g = 0.38; b = 0.42 }
            } else if objKind == objWall && isCrateWall[oid] {
                matCode = 6; r = 0.86; g = 0.68; b = 0.44
            } else if ny > 0.72 {
                // Upward surfaces
                if inNhaHoaBridge {
                    matCode = 4; r = 0.76; g = 0.74; b = 0.69
                } else if inNhaHoaFloor && my >= 5.5 {
                    matCode = 7; r = 0.80; g = 0.62; b = 0.40
                } else if my > 9.6 || (!hasCeiling && ny < 0.992 && my >= 4.75 && !(mx >= -28 && mx <= -6 && mz >= 16 && mz <= 36) && !(mx >= 14 && mx <= 23 && mz >= -48 && mz <= -14)) {
                    matCode = 2; r = 0.85; g = 0.40; b = 0.24 // Terracotta roof
                } else if (mx >= 14 && mx <= 26 && mz >= -65 && mz <= -54 && my >= 8.8) || (mx >= -38 && mx <= -14 && mz >= -46 && mz <= 5 && my >= 5.5) {
                    matCode = 7; r = 0.80; g = 0.62; b = 0.40 // Indoor hardwood floor
                } else if my <= 0.25 || (mz >= 17 && mz <= 35 && mx >= -26 && mx <= -6) {
                    matCode = 4; r = 0.80; g = 0.78; b = 0.73 // Cobblestone road / CT ramp
                } else if dy > 0.08 && dy < 0.50 && ((mx >= 17 && mx <= 25 && mz >= -66 && mz <= -61) || (mx >= -6.5 && mx <= 3 && mz >= -63 && mz <= -50)) {
                    matCode = 10; r = 0.78; g = 0.72; b = 0.64 // Stairs
                } else {
                    matCode = 4; r = 0.80; g = 0.78; b = 0.73
                }
            } else if ny < -0.50 {
                let inArchSoffit = (mx >= 17.5 && mx <= 21.5 && mz >= -13.1 && mz <= -11.3 && my >= 4.0) ||
                    (mx >= -21.5 && mx <= -13.0 && mz >= 20.0 && mz <= 35.0 && my >= 2.2) ||
                    (mx >= -8.0 && mx <= 2.0 && mz >= -52.5 && mz <= -49.0 && my >= 4.0)
                if inArchSoffit {
                    matCode = 5; r = 0.86; g = 0.81; b = 0.72
                } else {
                    matCode = 3; r = 0.52; g = 0.36; b = 0.22 // Wood beam ceiling
                }
            } else {
                // Walls & decorative lamps
                let matchedLamp = lampBoxes.first { b6 in
                    mx >= b6.x0 - 0.14 && mx <= b6.x1 + 0.14 &&
                    my >= b6.y0 - 0.14 && my <= b6.y1 + 0.14 &&
                    mz >= b6.z0 - 0.14 && mz <= b6.z1 + 0.14
                }
                if matchedLamp != nil && max(dx, max(dy, dz)) <= 0.95 {
                    matCode = 15; r = 1.0; g = 0.98; b = 0.92
                } else if my <= 1.25 || (abs(ny) < 0.35 && dy <= 0.22) {
                    matCode = 5; r = 0.68; g = 0.64; b = 0.57 // Stone plinth
                } else {
                    // Authentic cs_italy warm Mediterranean stucco palette per district
                    matCode = 0
                    if mx >= 14.5 && mz >= -46 && mz <= 20 {
                        r = 0.94; g = 0.80; b = 0.58 // Long A warm golden stucco
                    } else if mx >= 13 && mz <= -48 {
                        r = 0.95; g = 0.86; b = 0.68 // Hostage House cream-ochre
                    } else if mx <= -14 {
                        r = 0.93; g = 0.72; b = 0.50 // West Apartments terracotta-peach
                    } else if mz >= 15 {
                        r = 0.91; g = 0.84; b = 0.70 // CT courtyard sandstone
                    } else {
                        r = 0.95; g = 0.82; b = 0.62 // Market / Mid warm cream
                    }
                }
            }

            let coords = [(ax, ay, az), (bx, by, bz), (cx, cy, cz)]
            let uvScale: Float = (matCode == 4 || matCode == 2) ? 0.38 : 0.32
            let baseVertIdx = UInt32(batchVerts[matCode].count / 11)
            for (vi, pt) in coords.enumerated() {
                let u: Float
                let v: Float
                if matCode == 15 {
                    // Normalized fixture UV [0, 1]
                    let spanX = max(dx, 0.05), spanY = max(dy, 0.05), spanZ = max(dz, 0.05)
                    if abs(ny) > 0.7 {
                        u = (pt.0 - triBounds[tb]) / spanX
                        v = (pt.2 - triBounds[tb + 4]) / spanZ
                    } else if abs(nx) > abs(nz) {
                        u = (pt.2 - triBounds[tb + 4]) / spanZ
                        v = (pt.1 - triBounds[tb + 2]) / spanY
                    } else {
                        u = (pt.0 - triBounds[tb]) / spanX
                        v = (pt.1 - triBounds[tb + 2]) / spanY
                    }
                } else if abs(ny) > 0.7 {
                    u = pt.0 * uvScale; v = pt.2 * uvScale
                } else if abs(nx) > abs(nz) {
                    u = pt.2 * uvScale; v = pt.1 * uvScale
                } else {
                    u = pt.0 * uvScale; v = pt.1 * uvScale
                }
                batchVerts[matCode].append(contentsOf: [pt.0, pt.1, pt.2, nx, ny, nz, u, v, r, g, b])
                batchIndices[matCode].append(baseVertIdx + UInt32(vi))
            }
        }

        var batches: [ObjMaterialBatch] = []
        for code in 0..<16 where !batchIndices[code].isEmpty {
            batches.append(ObjMaterialBatch(matCode: code, vertices: batchVerts[code], indices: batchIndices[code]))
        }

        return ObjMapMesh(
            minX: worldMinX, maxX: worldMaxX, minY: worldMinY, maxY: worldMaxY, minZ: worldMinZ, maxZ: worldMaxZ,
            triCount: validTris, triCoords: triCoords, triNormals: triNormals, triBounds: triBounds, batches: batches
        )
    }
}
