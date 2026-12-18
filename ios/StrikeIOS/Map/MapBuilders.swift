import Foundation

struct ItalyRadarRect {
    let minX: Float
    let minZ: Float
    let maxX: Float
    let maxZ: Float
    let kind: Int // 0 = street/plaza, 1 = elevated/stairs, 2 = cellar/tunnel, 3 = rescue/hostage highlight, 4 = T-spawn highlight
}

enum MapBuilderFactory {
    static let italyRadarRegions: [ItalyRadarRect] = [
        // CT Spawn Courtyard & Rescue Zone
        ItalyRadarRect(minX: -21.5, minZ: 34.0, maxX: -12.0, maxZ: 50.0, kind: 0),
        ItalyRadarRect(minX: -20.5, minZ: 37.0, maxX: -13.0, maxZ: 47.0, kind: 3),
        // CT-to-Market Ramp & West Balcony
        ItalyRadarRect(minX: -13.5, minZ: 18.0, maxX: -6.5, maxZ: 35.0, kind: 1),
        ItalyRadarRect(minX: -28.5, minZ: 42.0, maxX: -21.5, maxZ: 50.0, kind: 1),
        // Market Courtyard
        ItalyRadarRect(minX: 0.0, minZ: 1.5, maxX: 19.0, maxZ: 16.5, kind: 0),
        // East Long Ramp to T Spawn
        ItalyRadarRect(minX: 13.0, minZ: -49.0, maxX: 21.0, maxZ: 1.5, kind: 1),
        // Mid Plaza & Connector
        ItalyRadarRect(minX: -9.0, minZ: -53.0, maxX: 10.0, maxZ: -10.0, kind: 0),
        ItalyRadarRect(minX: -4.0, minZ: -61.0, maxX: 2.5, maxZ: -49.0, kind: 1),
        // West Corridor & Upper Apartments
        ItalyRadarRect(minX: -30.5, minZ: -5.0, maxX: -22.0, maxZ: 34.0, kind: 2),
        ItalyRadarRect(minX: -38.0, minZ: -45.0, maxX: -27.0, maxZ: -4.0, kind: 1),
        ItalyRadarRect(minX: -29.0, minZ: -55.0, maxX: -4.0, maxZ: -46.0, kind: 0),
        // T Spawn Courtyard & Hostage House
        ItalyRadarRect(minX: 2.0, minZ: -60.0, maxX: 12.5, maxZ: -48.0, kind: 4),
        ItalyRadarRect(minX: 13.5, minZ: -64.5, maxX: 25.5, maxZ: -55.0, kind: 3)
    ]

    static func build(map: GameMap, objMesh: ObjMapMesh?) -> GameMapData {
        switch map {
        case .csItaly: return buildItaly(objMesh: objMesh)
        case .deDust2: return buildDust2()
        case .csAssault: return buildAssault()
        case .fyIceworld: return buildIceworld()
        case .dmCrossfire: return buildDeathmatch()
        case .csMansion: return buildMansion()
        }
    }

    // MARK: - cs_italy

    static func buildItaly(objMesh: ObjMapMesh?) -> GameMapData {
        let spawns: [SpawnPoint] = [
            SpawnPoint(x: -17.0, y: 0.05, z: 42.0, yawDeg: 180, team: .counterTerrorist),
            SpawnPoint(x: -15.0, y: 0.05, z: 42.0, yawDeg: 180, team: .counterTerrorist),
            SpawnPoint(x: -19.0, y: 0.05, z: 42.0, yawDeg: 180, team: .counterTerrorist),
            SpawnPoint(x: -17.0, y: 0.05, z: 45.0, yawDeg: 180, team: .counterTerrorist),
            SpawnPoint(x: -15.0, y: 0.05, z: 45.0, yawDeg: 180, team: .counterTerrorist),
            SpawnPoint(x: -19.0, y: 0.05, z: 39.0, yawDeg: 180, team: .counterTerrorist),
            SpawnPoint(x: 6.0, y: 6.15, z: -54.0, yawDeg: 0, team: .terrorist),
            SpawnPoint(x: 4.0, y: 6.15, z: -54.0, yawDeg: 0, team: .terrorist),
            SpawnPoint(x: 8.0, y: 6.15, z: -54.0, yawDeg: 0, team: .terrorist),
            SpawnPoint(x: 6.0, y: 6.15, z: -56.5, yawDeg: 0, team: .terrorist),
            SpawnPoint(x: 8.5, y: 6.15, z: -56.5, yawDeg: 0, team: .terrorist),
            SpawnPoint(x: 4.0, y: 6.15, z: -51.5, yawDeg: 0, team: .terrorist)
        ]

        let buyZones = [
            ZoneBox(minX: -21.5, minY: -0.5, minZ: 34.0, maxX: -12.0, maxY: 4.0, maxZ: 50.0, team: .counterTerrorist),
            ZoneBox(minX: 1.5, minY: 5.5, minZ: -60.0, maxX: 12.0, maxY: 10.0, maxZ: -48.0, team: .terrorist)
        ]
        let rescueZone = ZoneBox(minX: -20.5, minY: -0.5, minZ: 37.0, maxX: -13.0, maxY: 4.0, maxZ: 47.0, team: .counterTerrorist)
        let hostages = [
            HostageSpawn(id: 1, x: 16.0, y: 9.38, z: -61.0, yawDeg: 0),
            HostageSpawn(id: 2, x: 20.0, y: 9.38, z: -61.0, yawDeg: 0),
            HostageSpawn(id: 3, x: 22.0, y: 9.38, z: -56.5, yawDeg: 180)
        ]

        let waypoints: [Waypoint] = [
            Waypoint(id: 0, x: -17.0, y: 0.05, z: 42.0, neighbors: [1, 2, 3], tag: "CT_SPAWN"),
            Waypoint(id: 1, x: -14.0, y: 0.05, z: 42.0, neighbors: [0, 4], tag: "CT_E"),
            Waypoint(id: 2, x: -20.0, y: 0.05, z: 38.0, neighbors: [0, 28], tag: "CT_W"),
            Waypoint(id: 3, x: -21.0, y: 0.05, z: 45.0, neighbors: [0, 27], tag: "CT_BR"),
            Waypoint(id: 4, x: -13.0, y: 0.05, z: 34.0, neighbors: [1, 5], tag: "RAMP_FOOT"),
            Waypoint(id: 5, x: -13.0, y: 0.68, z: 27.0, neighbors: [4, 6], tag: "RAMP_MID"),
            Waypoint(id: 6, x: -9.0, y: 1.90, z: 19.0, neighbors: [5, 7], tag: "RAMP_TOP"),
            Waypoint(id: 7, x: -8.0, y: 2.08, z: 11.5, neighbors: [6, 8], tag: "MKT_W"),
            Waypoint(id: 8, x: 2.0, y: 2.28, z: 11.5, neighbors: [7, 9], tag: "MKT_N"),
            Waypoint(id: 9, x: 8.0, y: 2.08, z: 11.5, neighbors: [8, 10], tag: "MKT_C"),
            Waypoint(id: 10, x: 8.0, y: 2.08, z: 4.0, neighbors: [9, 11], tag: "MKT_S"),
            Waypoint(id: 11, x: 8.0, y: 2.08, z: -9.5, neighbors: [10, 12, 13], tag: "MID_ARCH"),
            Waypoint(id: 12, x: 8.0, y: 2.08, z: -20.0, neighbors: [11, 20], tag: "MID_E"),
            Waypoint(id: 13, x: 19.5, y: 2.08, z: -9.5, neighbors: [11, 14], tag: "LONG_TURN"),
            Waypoint(id: 14, x: 19.5, y: 2.08, z: -15.5, neighbors: [13, 15], tag: "LONG_FOOT"),
            Waypoint(id: 15, x: 19.5, y: 4.10, z: -30.5, neighbors: [14, 16], tag: "LONG_RAMP"),
            Waypoint(id: 16, x: 17.5, y: 6.15, z: -48.5, neighbors: [15, 17], tag: "LONG_TOP"),
            Waypoint(id: 17, x: 13.0, y: 6.15, z: -51.0, neighbors: [16, 18, 44], tag: "T_DOOR"),
            Waypoint(id: 18, x: 10.0, y: 6.15, z: -51.5, neighbors: [17, 19], tag: "T_N"),
            Waypoint(id: 19, x: 8.0, y: 6.15, z: -55.0, neighbors: [18, 26, 44], tag: "T_SPAWN"),
            Waypoint(id: 20, x: -4.0, y: 2.08, z: -18.0, neighbors: [12, 21], tag: "MID"),
            Waypoint(id: 21, x: -3.0, y: 2.08, z: -29.0, neighbors: [20, 22], tag: "MID_S"),
            Waypoint(id: 22, x: -4.0, y: 2.08, z: -45.0, neighbors: [21, 23, 43], tag: "MID_T"),
            Waypoint(id: 23, x: -3.0, y: 2.08, z: -52.0, neighbors: [22, 24], tag: "MID_TUN"),
            Waypoint(id: 24, x: -3.0, y: 4.10, z: -60.0, neighbors: [23, 25], tag: "T_RAMP"),
            Waypoint(id: 25, x: 0.0, y: 6.32, z: -60.0, neighbors: [24, 26], tag: "T_ELBOW"),
            Waypoint(id: 26, x: 4.0, y: 6.15, z: -55.0, neighbors: [25, 19], tag: "T_TOP"),
            Waypoint(id: 27, x: -25.0, y: 2.28, z: 44.0, neighbors: [3], tag: "CT_BAL"),
            Waypoint(id: 28, x: -20.5, y: 0.30, z: 29.0, neighbors: [2, 29], tag: "W_FOOT"),
            Waypoint(id: 29, x: -24.5, y: 2.08, z: 17.5, neighbors: [28, 30], tag: "W_ARCH"),
            Waypoint(id: 30, x: -24.5, y: 2.08, z: 2.5, neighbors: [29, 31], tag: "W_MKT"),
            Waypoint(id: 31, x: -31.5, y: 2.08, z: -4.5, neighbors: [30, 32], tag: "W_CORR"),
            Waypoint(id: 32, x: -36.5, y: 2.08, z: -7.5, neighbors: [31, 33], tag: "W_UP"),
            Waypoint(id: 33, x: -36.5, y: 6.15, z: -28.5, neighbors: [32, 34], tag: "W_TOP"),
            Waypoint(id: 34, x: -32.0, y: 6.15, z: -32.0, neighbors: [33, 35], tag: "W_BAL1"),
            Waypoint(id: 35, x: -26.0, y: 6.32, z: -32.0, neighbors: [34, 36], tag: "W_BAL2"),
            Waypoint(id: 36, x: -26.0, y: 4.70, z: -38.0, neighbors: [35, 37], tag: "W_DN1"),
            Waypoint(id: 37, x: -30.0, y: 3.30, z: -38.0, neighbors: [36, 38], tag: "W_DN2"),
            Waypoint(id: 38, x: -30.0, y: 2.28, z: -42.0, neighbors: [37, 39], tag: "W_DN3"),
            Waypoint(id: 39, x: -26.0, y: 2.28, z: -52.0, neighbors: [38, 40], tag: "W_BEND"),
            Waypoint(id: 40, x: -21.5, y: 2.28, z: -53.5, neighbors: [39, 41], tag: "W_PLAZA"),
            Waypoint(id: 41, x: -17.5, y: 2.28, z: -53.5, neighbors: [40, 42], tag: "W_TUN"),
            Waypoint(id: 42, x: -9.5, y: 2.28, z: -52.5, neighbors: [41, 43], tag: "MID_W"),
            Waypoint(id: 43, x: -9.5, y: 2.28, z: -46.5, neighbors: [42, 22], tag: "MID_WC"),
            Waypoint(id: 44, x: 10.5, y: 6.15, z: -52.0, neighbors: [19, 17, 45], tag: "H_YARD1"),
            Waypoint(id: 45, x: 24.0, y: 6.15, z: -52.0, neighbors: [44, 46], tag: "H_YARD2"),
            Waypoint(id: 46, x: 24.0, y: 6.15, z: -55.5, neighbors: [45, 47], tag: "H_HALL"),
            Waypoint(id: 47, x: 16.0, y: 6.15, z: -55.5, neighbors: [46, 48], tag: "H_HALLW"),
            Waypoint(id: 48, x: 16.0, y: 6.15, z: -61.5, neighbors: [47, 49], tag: "H_BACK"),
            Waypoint(id: 49, x: 18.5, y: 6.32, z: -63.5, neighbors: [48, 50], tag: "H_STAIR1"),
            Waypoint(id: 50, x: 24.0, y: 9.38, z: -64.0, neighbors: [49, 51], tag: "H_STAIR2"),
            Waypoint(id: 51, x: 20.0, y: 9.38, z: -60.0, neighbors: [50], tag: "H_F2")
        ]

        return GameMapData(
            mapType: .csItaly,
            worldMinX: objMesh?.minX ?? -42.3,
            worldMaxX: objMesh?.maxX ?? 29.7,
            worldMinZ: objMesh?.minZ ?? -65.9,
            worldMaxZ: objMesh?.maxZ ?? 65.1,
            skyTopColor: [0.608, 0.729, 0.820],
            skyHorizonColor: [0.608, 0.729, 0.820],
            fogColor: [0.788, 0.745, 0.663],
            fogDensity: 0.0055,
            blocks: [],
            spawns: spawns,
            buyZones: buyZones,
            rescueZone: rescueZone,
            hostages: hostages,
            pickups: [],
            waypoints: waypoints,
            objMesh: objMesh
        )
    }

    // MARK: - Helpers

    private static func addStairsZ(_ blocks: inout [MapBlock], _ x1: Float, _ x2: Float, _ zStart: Float, _ zEnd: Float, _ yStart: Float, _ yEnd: Float, _ steps: Int, _ tex: BlockTexture) {
        let dz = (zEnd - zStart) / Float(steps)
        let dy = (yEnd - yStart) / Float(steps)
        let minY = min(yStart, yEnd) - 0.35
        for i in 0..<steps {
            let sz1 = min(zStart + Float(i) * dz, zStart + Float(i + 1) * dz)
            let sz2 = max(zStart + Float(i) * dz, zStart + Float(i + 1) * dz)
            let syTop = yStart + Float(i + 1) * dy
            blocks.append(MapBlock(minX: x1, minY: minY, minZ: sz1, maxX: x2, maxY: syTop, maxZ: sz2, texture: tex, solid: true, uvScale: 0.5))
        }
    }

    // MARK: - de_dust2

    static func buildDust2() -> GameMapData {
        var b: [MapBlock] = []
        func box(_ x1: Float, _ y1: Float, _ z1: Float, _ x2: Float, _ y2: Float, _ z2: Float, _ tex: BlockTexture, _ solid: Bool = true, _ uv: Float = 0.45) {
            b.append(MapBlock(minX: x1, minY: y1, minZ: z1, maxX: x2, maxY: y2, maxZ: z2, texture: tex, solid: solid, uvScale: uv))
        }
        box(-28, -0.5, -32, 28, 0, 32, .sandFloor)
        box(-29, 0, -33, 29, 7.2, -32, .sandstone, true, 0.35)
        box(-29, 0, 32, 29, 7.2, 33, .sandstone, true, 0.35)
        box(-29, 0, -32, -28, 7.2, 32, .sandstone, true, 0.35)
        box(28, 0, -32, 29, 7.2, 32, .sandstone, true, 0.35)
        box(-11, 0, 21, 11, 1.6, 32, .sandstone, true, 0.4)
        addStairsZ(&b, -5, 5, 17, 21, 0, 1.6, 6, .sandstone)
        box(-8, 1.6, 25, -6.4, 3.0, 26.6, .woodCrate)
        box(6.2, 1.6, 24, 7.8, 3.0, 25.6, .woodCrate)
        box(-11, 0, -1.2, -5.2, 5.4, 0.2, .sandstone)
        box(5.2, 0, -1.2, 11, 5.4, 0.2, .sandstone)
        box(-5.2, 3.2, -1.2, 5.2, 5.4, 0.2, .sandstone)
        box(-5.2, 0, -1.0, -1.3, 3.2, -0.1, .desertDoor)
        box(1.3, 0, -1.0, 5.2, 3.2, -0.1, .desertDoor)
        box(2.5, 0, 4.0, 4.4, 1.35, 5.9, .woodCrate)
        box(-5.5, 0, 7.5, -3.7, 1.45, 9.3, .woodCrate)
        box(5.2, 0, -13, 11.5, 2.2, 1.5, .sandstone)
        addStairsZ(&b, 5.5, 10.5, 6.5, 1.5, 0, 2.2, 7, .sandstone)
        box(11.5, 0, 2.5, 13.0, 5.6, 20.0, .sandstone)
        box(13.0, 0, 10.0, 16.5, 5.6, 11.4, .sandstone)
        box(22.0, 0, 10.0, 28.0, 5.6, 11.4, .sandstone)
        box(16.5, 3.2, 10.0, 22.0, 5.6, 11.4, .sandstone)
        box(16.5, 0, 10.2, 17.8, 3.2, 11.2, .desertDoor)
        box(20.7, 0, 10.2, 22.0, 3.2, 11.2, .desertDoor)
        box(18.5, 0, 0, 20.5, 1.6, 2.0, .woodCrate)
        box(22.5, 0, -5.5, 24.5, 1.5, -3.5, .woodCrate)
        box(10.0, 0, -24.5, 23.0, 2.2, -13.0, .sandstone)
        addStairsZ(&b, 23.0, 27.5, -9.0, -15.0, 0, 2.2, 7, .sandstone)
        addStairsZ(&b, 11.5, 16.5, -29.0, -24.5, 0, 2.2, 7, .sandstone)
        box(15.0, 2.2, -19.5, 17.2, 3.9, -17.3, .woodCrate)
        box(17.2, 2.2, -19.0, 19.0, 3.4, -17.2, .woodCrate)
        box(-12.5, 0, -12.0, -11.0, 5.6, 18.0, .sandstone)
        box(-28.0, 0, 8.5, -22.5, 5.2, 10.0, .sandstone)
        box(-17.5, 0, 8.5, -12.5, 5.2, 10.0, .sandstone)
        box(-22.5, 3.2, 8.5, -17.5, 5.2, 10.0, .sandstone)
        box(-28.0, 4.6, -10.0, -12.5, 5.2, 8.5, .sandstone, false)
        box(-28.0, 0, -11.5, -22.5, 5.6, -10.0, .sandstone)
        box(-17.5, 0, -11.5, -12.5, 5.6, -10.0, .sandstone)
        box(-22.5, 3.2, -11.5, -17.5, 5.6, -10.0, .sandstone)
        box(-27.0, 0, -28.0, -21.0, 1.4, -21.5, .sandstone)
        box(-20.0, 0, -22.0, -17.8, 1.8, -19.8, .woodCrate)
        box(-24.5, 1.4, -26.0, -22.5, 3.1, -24.0, .woodCrate)
        box(-12.5, 0, -32.0, -11.0, 5.6, -23.0, .sandstone)
        box(-12.5, 0, -18.5, -11.0, 5.6, -12.0, .sandstone)
        box(-12.5, 3.2, -23.0, -11.0, 5.6, -18.5, .sandstone)
        box(-5.5, 0, -24.5, -3.7, 1.5, -22.7, .woodCrate)
        box(3.5, 0, -24.5, 5.3, 1.5, -22.7, .woodCrate)

        let spawns: [SpawnPoint] = [
            SpawnPoint(x: -4, y: 1.6, z: 27, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 0, y: 1.6, z: 28, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 4, y: 1.6, z: 27, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: -2, y: 1.6, z: 24, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 2, y: 1.6, z: 24, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: -3, y: 0, z: -28, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: 0, y: 0, z: -29, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: 3, y: 0, z: -28, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: -6, y: 0, z: -27, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: 6, y: 0, z: -27, yawDeg: 0, team: .counterTerrorist)
        ]
        let buyZones = [
            ZoneBox(minX: -11, minY: 0, minZ: 21, maxX: 11, maxY: 4, maxZ: 32, team: .terrorist),
            ZoneBox(minX: -10, minY: 0, minZ: -32, maxX: 10, maxY: 4, maxZ: -22, team: .counterTerrorist)
        ]
        let waypoints = [
            Waypoint(id: 0, x: 0, y: 1.6, z: 26, neighbors: [1, 2, 3]),
            Waypoint(id: 1, x: 0, y: 0, z: 14, neighbors: [0, 4, 2, 3]),
            Waypoint(id: 2, x: -19.5, y: 0, z: 14, neighbors: [0, 1, 5]),
            Waypoint(id: 3, x: 19.5, y: 0, z: 14, neighbors: [0, 1, 6]),
            Waypoint(id: 4, x: 0, y: 0, z: 3, neighbors: [1, 7, 8]),
            Waypoint(id: 5, x: -20, y: 0, z: -2, neighbors: [2, 9]),
            Waypoint(id: 6, x: 21, y: 0, z: 4, neighbors: [3, 10]),
            Waypoint(id: 7, x: 0, y: 0, z: -8, neighbors: [4, 11]),
            Waypoint(id: 8, x: 8, y: 2.2, z: -4, neighbors: [4, 12]),
            Waypoint(id: 9, x: -20, y: 0, z: -15, neighbors: [5, 13]),
            Waypoint(id: 10, x: 24, y: 0, z: -7, neighbors: [6, 12]),
            Waypoint(id: 11, x: 0, y: 0, z: -26, neighbors: [7, 13, 14]),
            Waypoint(id: 12, x: 16, y: 2.2, z: -18, neighbors: [8, 10, 14]),
            Waypoint(id: 13, x: -15, y: 0, z: -20, neighbors: [9, 11]),
            Waypoint(id: 14, x: 14, y: 0, z: -28, neighbors: [11, 12])
        ]
        let pickups = [
            PickupSpawn(id: 1, x: 0, y: 0, z: 2, kind: .weapon, weaponType: .ak47),
            PickupSpawn(id: 2, x: -19.5, y: 0, z: -17, kind: .weapon, weaponType: .m4a1),
            PickupSpawn(id: 3, x: 19, y: 2.2, z: -18, kind: .weapon, weaponType: .awp),
            PickupSpawn(id: 4, x: 21, y: 0, z: 2, kind: .weapon, weaponType: .mp5Navy),
            PickupSpawn(id: 5, x: 0, y: 0, z: -18, kind: .medkit),
            PickupSpawn(id: 6, x: -19, y: 0, z: 3, kind: .armor)
        ]
        return GameMapData(
            mapType: .deDust2, worldMinX: -27.5, worldMaxX: 27.5, worldMinZ: -31.5, worldMaxZ: 31.5,
            skyTopColor: [0.45, 0.72, 0.94], skyHorizonColor: [0.88, 0.80, 0.65], fogColor: [0.86, 0.77, 0.61], fogDensity: 0.011,
            blocks: b, spawns: spawns, buyZones: buyZones, rescueZone: nil, hostages: [], pickups: pickups, waypoints: waypoints
        )
    }

    // MARK: - cs_assault

    static func buildAssault() -> GameMapData {
        var b: [MapBlock] = []
        func box(_ x1: Float, _ y1: Float, _ z1: Float, _ x2: Float, _ y2: Float, _ z2: Float, _ tex: BlockTexture, _ solid: Bool = true, _ uv: Float = 0.45) {
            b.append(MapBlock(minX: x1, minY: y1, minZ: z1, maxX: x2, maxY: y2, maxZ: z2, texture: tex, solid: solid, uvScale: uv))
        }
        box(-28, -0.5, -32, 28, 0, 32, .concreteFloor)
        box(-29, 0, -33, 29, 7.6, -32, .brickWarehouse)
        box(-29, 0, 32, 29, 7.6, 33, .brickWarehouse)
        box(-29, 0, -32, -28, 7.6, 32, .brickWarehouse)
        box(28, 0, -32, 29, 7.6, 32, .brickWarehouse)
        box(-27.2, 0.01, 18.0, -18.0, 0.06, 28.0, .rescuePad, false, 0.25)
        box(-16.0, 0, 4.0, -11.5, 2.8, 14.0, .rollupDoor)
        box(-22.0, 0, -10.0, -17.0, 2.8, -2.0, .hazardStripe)
        box(-10.5, 0, -20.0, -8.5, 1.5, -18.0, .woodCrate)
        box(-18.5, 0, 12.0, -16.8, 1.5, 13.7, .woodCrate)
        box(0, 0, -25, 1.4, 7.2, -19.5, .brickWarehouse)
        box(0, 0, -14.5, 1.4, 7.2, 6.0, .brickWarehouse)
        box(0, 0, 13.5, 1.4, 7.2, 24.0, .brickWarehouse)
        box(0, 3.6, -19.5, 1.4, 7.2, -14.5, .rollupDoor)
        box(0, 3.8, 6.0, 1.4, 7.2, 13.5, .rollupDoor)
        box(1.4, 0, 23.0, 12.0, 7.2, 24.2, .brickWarehouse)
        box(16.0, 0, 23.0, 28.0, 7.2, 24.2, .brickWarehouse)
        box(12.0, 3.2, 23.0, 16.0, 7.2, 24.2, .rollupDoor)
        box(1.4, 0, -25.2, 28.0, 7.2, -24.0, .brickWarehouse)
        box(0, 7.0, -25.2, 28.2, 7.6, 24.2, .metalGrate, false)
        box(7.5, 0, 0, 10.5, 2.2, 3.0, .woodCrate)
        box(6.5, 0, -12.0, 9.0, 2.0, -9.5, .woodCrate)
        box(13.5, 0, 14.0, 16.0, 1.8, 16.5, .woodCrate)
        box(16.0, 3.0, -24.0, 28.0, 3.35, 6.0, .metalGrate)
        box(16.0, 3.35, -24.0, 16.4, 4.25, 6.0, .hazardStripe)
        addStairsZ(&b, 21.0, 26.5, 16.0, 6.0, 0, 3.35, 10, .metalGrate)

        let spawns = [
            SpawnPoint(x: 22, y: 3.35, z: -14, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 20, y: 3.35, z: -6, yawDeg: -90, team: .terrorist),
            SpawnPoint(x: 18, y: 0, z: -16, yawDeg: -90, team: .terrorist),
            SpawnPoint(x: 18, y: 0, z: 2, yawDeg: -90, team: .terrorist),
            SpawnPoint(x: 22, y: 0, z: 18, yawDeg: -90, team: .terrorist),
            SpawnPoint(x: -22, y: 0, z: 24, yawDeg: 45, team: .counterTerrorist),
            SpawnPoint(x: -20, y: 0, z: 20, yawDeg: 45, team: .counterTerrorist),
            SpawnPoint(x: -18, y: 0, z: 25, yawDeg: 30, team: .counterTerrorist),
            SpawnPoint(x: -24, y: 0, z: 16, yawDeg: 60, team: .counterTerrorist),
            SpawnPoint(x: -15, y: 0, z: 22, yawDeg: 25, team: .counterTerrorist)
        ]
        let buyZones = [
            ZoneBox(minX: 8, minY: 0, minZ: -24, maxX: 27, maxY: 6, maxZ: 22, team: .terrorist),
            ZoneBox(minX: -27.5, minY: 0, minZ: 15, maxX: -13, maxY: 5, maxZ: 30, team: .counterTerrorist)
        ]
        let hostages = [
            HostageSpawn(id: 1, x: 22, y: 3.35, z: -18, yawDeg: -90),
            HostageSpawn(id: 2, x: 24, y: 3.35, z: -10, yawDeg: -90),
            HostageSpawn(id: 3, x: 19, y: 0, z: -19, yawDeg: -90)
        ]
        let waypoints = [
            Waypoint(id: 0, x: -20, y: 0, z: 22, neighbors: [1, 2]),
            Waypoint(id: 1, x: -8, y: 0, z: 18, neighbors: [0, 3, 4]),
            Waypoint(id: 2, x: -20, y: 0, z: 4, neighbors: [0, 5, 3]),
            Waypoint(id: 3, x: -5, y: 0, z: 10, neighbors: [1, 2, 6]),
            Waypoint(id: 4, x: 14, y: 0, z: 27, neighbors: [1, 7]),
            Waypoint(id: 5, x: -10, y: 0, z: -16, neighbors: [2, 8]),
            Waypoint(id: 6, x: 5, y: 0, z: 10, neighbors: [3, 7, 9]),
            Waypoint(id: 7, x: 14, y: 0, z: 19, neighbors: [4, 6, 10]),
            Waypoint(id: 8, x: 5, y: 0, z: -17, neighbors: [5, 9, 11]),
            Waypoint(id: 9, x: 12, y: 0, z: -4, neighbors: [6, 8, 11]),
            Waypoint(id: 10, x: 24, y: 0, z: 17, neighbors: [7, 12]),
            Waypoint(id: 11, x: 14, y: 0, z: -18, neighbors: [8, 9]),
            Waypoint(id: 12, x: 23, y: 3.35, z: 2, neighbors: [10, 13]),
            Waypoint(id: 13, x: 22, y: 3.35, z: -15, neighbors: [12])
        ]
        let pickups = [
            PickupSpawn(id: 1, x: -5, y: 0, z: 10, kind: .weapon, weaponType: .m4a1),
            PickupSpawn(id: 2, x: 12, y: 0, z: -4, kind: .weapon, weaponType: .ak47),
            PickupSpawn(id: 3, x: -19, y: 0, z: -14, kind: .weapon, weaponType: .awp),
            PickupSpawn(id: 4, x: 22, y: 3.35, z: -8, kind: .weapon, weaponType: .p90),
            PickupSpawn(id: 5, x: 5, y: 0, z: 10, kind: .medkit),
            PickupSpawn(id: 6, x: 14, y: 0, z: -15, kind: .armor)
        ]
        return GameMapData(
            mapType: .csAssault, worldMinX: -27.5, worldMaxX: 27.5, worldMinZ: -31.5, worldMaxZ: 31.5,
            skyTopColor: [0.24, 0.30, 0.38], skyHorizonColor: [0.54, 0.58, 0.62], fogColor: [0.45, 0.49, 0.54], fogDensity: 0.013,
            blocks: b, spawns: spawns, buyZones: buyZones,
            rescueZone: ZoneBox(minX: -27.2, minY: 0, minZ: 18.0, maxX: -18.0, maxY: 4, maxZ: 28.0, team: .counterTerrorist),
            hostages: hostages, pickups: pickups, waypoints: waypoints
        )
    }

    // MARK: - fy_iceworld

    static func buildIceworld() -> GameMapData {
        var b: [MapBlock] = []
        func box(_ x1: Float, _ y1: Float, _ z1: Float, _ x2: Float, _ y2: Float, _ z2: Float, _ tex: BlockTexture) {
            b.append(MapBlock(minX: x1, minY: y1, minZ: z1, maxX: x2, maxY: y2, maxZ: z2, texture: tex))
        }
        box(-20, -0.5, -22, 20, 0, 22, .iceFloor)
        box(-21, 0, -23, 21, 5.8, -22, .snowWall)
        box(-21, 0, 22, 21, 5.8, 23, .snowWall)
        box(-21, 0, -22, -20, 5.8, 22, .snowWall)
        box(20, 0, -22, 21, 5.8, 22, .snowWall)
        box(-11.5, 0, -11.5, -6.5, 4.6, -6.5, .iceBlock)
        box(6.5, 0, -11.5, 11.5, 4.6, -6.5, .iceBlock)
        box(-11.5, 0, 6.5, -6.5, 4.6, 11.5, .iceBlock)
        box(6.5, 0, 6.5, 11.5, 4.6, 11.5, .iceBlock)
        box(-3.2, 0, -1.2, 3.2, 1.35, 1.2, .iceBlock)
        box(-16.5, 0, -1.5, -14.2, 1.8, 1.5, .iceBlock)
        box(14.2, 0, -1.5, 16.5, 1.8, 1.5, .iceBlock)

        let spawns = [
            SpawnPoint(x: -8, y: 0, z: 18, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: -4, y: 0, z: 19, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 0, y: 0, z: 18.5, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 4, y: 0, z: 19, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 8, y: 0, z: 18, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: -8, y: 0, z: -18, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: -4, y: 0, z: -19, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: 0, y: 0, z: -18.5, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: 4, y: 0, z: -19, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: 8, y: 0, z: -18, yawDeg: 0, team: .counterTerrorist)
        ]
        let buyZones = [
            ZoneBox(minX: -19, minY: 0, minZ: 12, maxX: 19, maxY: 4, maxZ: 21, team: .terrorist),
            ZoneBox(minX: -19, minY: 0, minZ: -21, maxX: 19, maxY: 4, maxZ: -12, team: .counterTerrorist)
        ]
        let pickups = [
            PickupSpawn(id: 1, x: -6, y: 0, z: 14, kind: .weapon, weaponType: .ak47),
            PickupSpawn(id: 2, x: -2, y: 0, z: 14, kind: .weapon, weaponType: .mp5Navy),
            PickupSpawn(id: 3, x: 2, y: 0, z: 14, kind: .weapon, weaponType: .m3Shotgun),
            PickupSpawn(id: 4, x: 6, y: 0, z: 14, kind: .weapon, weaponType: .awp),
            PickupSpawn(id: 5, x: -6, y: 0, z: -14, kind: .weapon, weaponType: .m4a1),
            PickupSpawn(id: 6, x: -2, y: 0, z: -14, kind: .weapon, weaponType: .p90),
            PickupSpawn(id: 7, x: 2, y: 0, z: -14, kind: .weapon, weaponType: .xm1014),
            PickupSpawn(id: 8, x: 6, y: 0, z: -14, kind: .weapon, weaponType: .awp),
            PickupSpawn(id: 9, x: 0, y: 0, z: 4, kind: .weapon, weaponType: .m249),
            PickupSpawn(id: 10, x: 0, y: 0, z: -4, kind: .armor),
            PickupSpawn(id: 11, x: -15, y: 0, z: 4, kind: .medkit),
            PickupSpawn(id: 12, x: 15, y: 0, z: -4, kind: .medkit)
        ]
        let waypoints = [
            Waypoint(id: 0, x: 0, y: 0, z: 17, neighbors: [1, 2, 3]),
            Waypoint(id: 1, x: -15, y: 0, z: 12, neighbors: [0, 4, 5]),
            Waypoint(id: 2, x: 0, y: 0, z: 9, neighbors: [0, 5, 6]),
            Waypoint(id: 3, x: 15, y: 0, z: 12, neighbors: [0, 6, 7]),
            Waypoint(id: 4, x: -15, y: 0, z: -12, neighbors: [1, 8, 9]),
            Waypoint(id: 5, x: -4, y: 0, z: 0, neighbors: [1, 2, 8, 10]),
            Waypoint(id: 6, x: 4, y: 0, z: 0, neighbors: [2, 3, 10, 11]),
            Waypoint(id: 7, x: 15, y: 0, z: -12, neighbors: [3, 11, 9]),
            Waypoint(id: 8, x: -15, y: 0, z: 0, neighbors: [4, 5, 9]),
            Waypoint(id: 9, x: 0, y: 0, z: -17, neighbors: [4, 7, 10]),
            Waypoint(id: 10, x: 0, y: 0, z: -9, neighbors: [5, 6, 9]),
            Waypoint(id: 11, x: 15, y: 0, z: 0, neighbors: [6, 7])
        ]
        return GameMapData(
            mapType: .fyIceworld, worldMinX: -19.5, worldMaxX: 19.5, worldMinZ: -21.5, worldMaxZ: 21.5,
            skyTopColor: [0.55, 0.80, 0.96], skyHorizonColor: [0.84, 0.93, 0.99], fogColor: [0.82, 0.91, 0.97], fogDensity: 0.010,
            blocks: b, spawns: spawns, buyZones: buyZones, rescueZone: nil, hostages: [], pickups: pickups, waypoints: waypoints
        )
    }

    // MARK: - dm_crossfire

    static func buildDeathmatch() -> GameMapData {
        var b: [MapBlock] = []
        func box(_ x1: Float, _ y1: Float, _ z1: Float, _ x2: Float, _ y2: Float, _ z2: Float, _ tex: BlockTexture, _ solid: Bool = true) {
            b.append(MapBlock(minX: x1, minY: y1, minZ: z1, maxX: x2, maxY: y2, maxZ: z2, texture: tex, solid: solid))
        }
        box(-26, -0.5, -26, 26, 0, 26, .concreteFloor)
        box(-27, 0, -27, 27, 6.8, -26, .bunkerWall)
        box(-27, 0, 26, 27, 6.8, 27, .bunkerWall)
        box(-27, 0, -26, -26, 6.8, 26, .bunkerWall)
        box(26, 0, -26, 27, 6.8, 26, .bunkerWall)
        box(-4.5, 0, -4.5, 4.5, 2.5, 4.5, .bunkerWall)
        box(-4.8, 2.4, -4.8, 4.8, 2.7, 4.8, .metalGrate)
        addStairsZ(&b, -2.0, 2.0, -10.0, -4.5, 0, 2.7, 8, .metalGrate)
        addStairsZ(&b, -2.0, 2.0, 10.0, 4.5, 0, 2.7, 8, .metalGrate)
        box(-12, 0, -15, -4.5, 4.8, -13.8, .bunkerWall)
        box(4.5, 0, -15, 12, 4.8, -13.8, .bunkerWall)
        box(-4.5, 3.0, -15, 4.5, 4.8, -13.8, .hazardStripe)
        box(-12, 0, 13.8, -4.5, 4.8, 15, .bunkerWall)
        box(4.5, 0, 13.8, 12, 4.8, 15, .bunkerWall)
        box(-4.5, 3.0, 13.8, 4.5, 4.8, 15, .hazardStripe)
        box(-12, 0, -1.5, -10, 1.5, 0.5, .woodCrate)
        box(10, 0, -0.5, 12, 1.5, 1.5, .woodCrate)
        box(-9, 0, -9, -7.2, 1.5, -7.2, .woodCrate)
        box(7.2, 0, 7.2, 9, 1.5, 9, .woodCrate)
        box(-9, 0, 7.2, -7.2, 1.5, 9, .woodCrate)
        box(7.2, 0, -9, 9, 1.5, -7.2, .woodCrate)

        let spawns = [
            SpawnPoint(x: -21, y: 0.05, z: -21, yawDeg: 45, team: .counterTerrorist),
            SpawnPoint(x: 21, y: 0.05, z: -21, yawDeg: -45, team: .counterTerrorist),
            SpawnPoint(x: 0, y: 0.05, z: -21, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: -22, y: 0.05, z: 0, yawDeg: 90, team: nil),
            SpawnPoint(x: 22, y: 0.05, z: 0, yawDeg: -90, team: nil),
            SpawnPoint(x: -21, y: 0.05, z: 21, yawDeg: 135, team: .terrorist),
            SpawnPoint(x: 21, y: 0.05, z: 21, yawDeg: -135, team: .terrorist),
            SpawnPoint(x: 0, y: 0.05, z: 21, yawDeg: 180, team: .terrorist)
        ]
        let buyZones = [ZoneBox(minX: -26, minY: 0, minZ: -26, maxX: 26, maxY: 6, maxZ: 26, team: nil)]
        let pickups = [
            PickupSpawn(id: 1, x: 0, y: 2.8, z: 0, kind: .weapon, weaponType: .awp),
            PickupSpawn(id: 2, x: -14, y: 0.1, z: 0, kind: .weapon, weaponType: .ak47),
            PickupSpawn(id: 3, x: 14, y: 0.1, z: 0, kind: .weapon, weaponType: .m4a1),
            PickupSpawn(id: 4, x: 0, y: 0.1, z: -19, kind: .weapon, weaponType: .xm1014),
            PickupSpawn(id: 5, x: 0, y: 0.1, z: 19, kind: .weapon, weaponType: .mp5Navy),
            PickupSpawn(id: 6, x: -15, y: 0.1, z: -15, kind: .medkit),
            PickupSpawn(id: 7, x: 15, y: 0.1, z: 15, kind: .medkit),
            PickupSpawn(id: 8, x: -15, y: 0.1, z: 15, kind: .armor)
        ]
        let waypoints = [
            Waypoint(id: 0, x: 0, y: 0.05, z: -20, neighbors: [1, 2, 3]),
            Waypoint(id: 1, x: -15, y: 0.05, z: -18, neighbors: [0, 4]),
            Waypoint(id: 2, x: 15, y: 0.05, z: -18, neighbors: [0, 5]),
            Waypoint(id: 3, x: 0, y: 0.05, z: -11, neighbors: [0, 4, 5, 6]),
            Waypoint(id: 4, x: -14, y: 0.05, z: 0, neighbors: [1, 3, 7, 8]),
            Waypoint(id: 5, x: 14, y: 0.05, z: 0, neighbors: [2, 3, 7, 9]),
            Waypoint(id: 6, x: 0, y: 2.75, z: 0, neighbors: [3, 7]),
            Waypoint(id: 7, x: 0, y: 0.05, z: 11, neighbors: [6, 4, 5, 8, 9, 10]),
            Waypoint(id: 8, x: -15, y: 0.05, z: 18, neighbors: [4, 7, 10]),
            Waypoint(id: 9, x: 15, y: 0.05, z: 18, neighbors: [5, 7, 10]),
            Waypoint(id: 10, x: 0, y: 0.05, z: 20, neighbors: [7, 8, 9])
        ]
        return GameMapData(
            mapType: .dmCrossfire, worldMinX: -26, worldMaxX: 26, worldMinZ: -26, worldMaxZ: 26,
            skyTopColor: [0.18, 0.22, 0.30], skyHorizonColor: [0.55, 0.45, 0.38], fogColor: [0.36, 0.34, 0.32], fogDensity: 0.011,
            blocks: b, spawns: spawns, buyZones: buyZones, rescueZone: nil, hostages: [], pickups: pickups, waypoints: waypoints
        )
    }

    // MARK: - cs_mansion

    static func buildMansion() -> GameMapData {
        var b: [MapBlock] = []
        func box(_ x1: Float, _ y1: Float, _ z1: Float, _ x2: Float, _ y2: Float, _ z2: Float, _ tex: BlockTexture, _ solid: Bool = true) {
            b.append(MapBlock(minX: x1, minY: y1, minZ: z1, maxX: x2, maxY: y2, maxZ: z2, texture: tex, solid: solid))
        }
        // Underground & Surface
        box(-42, -3.5, -48, 42, -3.0, 48, .concreteFloor)
        box(-1, -3.0, -24, 1, -2.93, 24, .water, false)
        // Surface segments leaving 3 stairwell openings
        box(-42, -0.35, -48, -31, 0, 48, .cobblestone)
        box(-31, -0.35, -48, -25, 0, -32, .cobblestone)
        box(-31, -0.35, -20, -25, 0, 48, .cobblestone)
        box(-25, -0.35, -48, -9, 0, 48, .cobblestone)
        box(-9, -0.35, -48, -3, 0, 24, .cobblestone)
        box(-9, -0.35, 36, -3, 0, 48, .cobblestone)
        box(-3, -0.35, -48, 27, 0, 48, .cobblestone)
        box(27, -0.35, -48, 33, 0, -4, .cobblestone)
        box(27, -0.35, 8, 33, 0, 48, .cobblestone)
        box(33, -0.35, -48, 42, 0, 48, .cobblestone)
        addStairsZ(&b, -30.8, -25.2, -31.8, -20.8, 0, -3.0, 10, .stoneArch)
        addStairsZ(&b, 27.2, 32.8, -3.8, 7.2, 0, -3.0, 10, .stoneArch)
        addStairsZ(&b, -8.8, -3.2, 35.8, 24.8, 0, -3.0, 10, .stoneArch)
        // Outer Estate Perimeter
        box(-43, 0, -49, 43, 8.4, -48, .brickWarehouse)
        box(-43, 0, 48, 43, 8.4, 49, .brickWarehouse)
        box(-43, 0, -48, -42, 8.4, 48, .brickWarehouse)
        box(42, 0, -48, 43, 8.4, 48, .brickWarehouse)
        box(-6, 0.01, -46.5, 6, 0.06, -38.5, .rescuePad, false)
        // Grand Mansion Facade & 2nd Floor
        box(-22, 0, -10, -16.5, 7.2, -8.8, .italyStucco)
        box(-12.5, 0, -10, -4.2, 7.2, -8.8, .italyStucco)
        box(4.2, 0, -10, 12.5, 7.2, -8.8, .italyStucco)
        box(16.5, 0, -10, 22, 7.2, -8.8, .italyStucco)
        box(-22, 0, 18.8, -17, 7.2, 20, .italyStucco)
        box(-12.5, 0, 18.8, 11.5, 7.2, 20, .italyStucco)
        box(16, 0, 18.8, 22, 7.2, 20, .italyStucco)
        box(-22, 0, -8.8, -20.8, 7.2, -2, .italyStucco)
        box(-22, 0, 3, -20.8, 7.2, 11, .italyStucco)
        box(-22, 0, 16, -20.8, 7.2, 18.8, .italyStucco)
        box(20.8, 0, -8.8, 22, 7.2, -4, .italyStucco)
        box(20.8, 0, 2, 22, 7.2, 11, .italyStucco)
        box(20.8, 0, 16, 22, 7.2, 18.8, .italyStucco)
        box(-20.8, 3.05, -8.8, -7, 3.4, 18.8, .woodFloor)
        box(7, 3.05, -8.8, 20.8, 3.4, 10.5, .woodFloor)
        box(7, 3.05, 10.5, 16.5, 3.4, 18.8, .woodFloor)
        box(-7, 3.05, -8.8, 7, 3.4, -2.2, .woodFloor)
        box(-7, 3.05, 15.0, 7, 3.4, 18.8, .woodFloor)
        addStairsZ(&b, -3.0, 3.0, 5.5, 15.5, 0, 3.4, 10, .woodFloor)
        addStairsZ(&b, 16.8, 20.6, 18.5, 10.5, 0, 3.4, 10, .woodFloor)
        box(-22.4, 7.2, -10.4, 22.4, 7.8, 20.4, .terracotta, false)
        box(-3.0, 0, -33.0, -1.0, 1.55, -31.0, .woodCrate)
        box(2.0, 0, -32.5, 4.0, 1.45, -30.5, .woodCrate)
        box(-19.5, 0, -6.5, -17.5, 1.3, -4.5, .woodCrate)
        box(10.0, 0, -5.5, 11.8, 1.35, -3.7, .woodCrate)

        let spawns = [
            SpawnPoint(x: -6, y: 0.05, z: 44, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 0, y: 0.05, z: 45, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: 6, y: 0.05, z: 44, yawDeg: 180, team: .terrorist),
            SpawnPoint(x: -13, y: 0.05, z: 43, yawDeg: 165, team: .terrorist),
            SpawnPoint(x: 13, y: 0.05, z: 43, yawDeg: 195, team: .terrorist),
            SpawnPoint(x: -5, y: 0.05, z: -43, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: 0, y: 0.05, z: -44, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: 5, y: 0.05, z: -43, yawDeg: 0, team: .counterTerrorist),
            SpawnPoint(x: -12, y: 0.05, z: -41, yawDeg: 10, team: .counterTerrorist),
            SpawnPoint(x: 12, y: 0.05, z: -41, yawDeg: -10, team: .counterTerrorist)
        ]
        let buyZones = [
            ZoneBox(minX: -28, minY: 0, minZ: 38, maxX: 28, maxY: 4.5, maxZ: 48, team: .terrorist),
            ZoneBox(minX: -24, minY: 0, minZ: -48, maxX: 24, maxY: 4.5, maxZ: -34, team: .counterTerrorist)
        ]
        let rescueZone = ZoneBox(minX: -6.5, minY: 0, minZ: -47.0, maxX: 6.5, maxY: 4.0, maxZ: -38.0, team: .counterTerrorist)
        let hostages = [
            HostageSpawn(id: 1, x: -14.5, y: 3.45, z: 12.0, yawDeg: 90),
            HostageSpawn(id: 2, x: 14.5, y: 3.45, z: -3.5, yawDeg: 180),
            HostageSpawn(id: 3, x: 14.5, y: 0.05, z: -2.5, yawDeg: 180),
            HostageSpawn(id: 4, x: 0.0, y: -2.95, z: -20.5, yawDeg: 0)
        ]
        let waypoints = [
            Waypoint(id: 0, x: 0, y: 0.05, z: -42, neighbors: [1, 2, 3]),
            Waypoint(id: 1, x: -13.5, y: 0.05, z: -33, neighbors: [0, 2, 4]),
            Waypoint(id: 2, x: 0, y: 0.05, z: -28, neighbors: [0, 1, 3, 5]),
            Waypoint(id: 3, x: 14, y: 0.05, z: -31, neighbors: [0, 2, 6]),
            Waypoint(id: 4, x: -28, y: 0.05, z: -35, neighbors: [1, 7]),
            Waypoint(id: 5, x: 0, y: 0.05, z: -4, neighbors: [2, 6, 8, 9]),
            Waypoint(id: 6, x: 14.5, y: 0.05, z: -3, neighbors: [3, 5, 10]),
            Waypoint(id: 7, x: -28, y: -2.95, z: -18, neighbors: [4, 11]),
            Waypoint(id: 8, x: -14.5, y: 0.05, z: 12.5, neighbors: [5, 12]),
            Waypoint(id: 9, x: 0, y: 0.05, z: 4, neighbors: [5, 10, 13]),
            Waypoint(id: 10, x: 13.5, y: 0.05, z: 12.5, neighbors: [6, 9, 14]),
            Waypoint(id: 11, x: 0, y: -2.95, z: 10, neighbors: [7, 15]),
            Waypoint(id: 12, x: -26, y: 0.05, z: 32, neighbors: [8, 16]),
            Waypoint(id: 13, x: 0, y: 3.45, z: 17, neighbors: [9, 14]),
            Waypoint(id: 14, x: 18.8, y: 3.45, z: 9, neighbors: [10, 13]),
            Waypoint(id: 15, x: -6, y: -2.95, z: 23, neighbors: [11, 16]),
            Waypoint(id: 16, x: 0, y: 0.05, z: 43, neighbors: [12, 15])
        ]
        let pickups = [
            PickupSpawn(id: 1, x: 0, y: 3.45, z: -11.5, kind: .weapon, weaponType: .awp),
            PickupSpawn(id: 2, x: 0, y: 0.05, z: 0, kind: .weapon, weaponType: .ak47),
            PickupSpawn(id: 3, x: -15, y: 0.05, z: 11, kind: .weapon, weaponType: .m4a1),
            PickupSpawn(id: 4, x: 0, y: -2.95, z: 10, kind: .medkit),
            PickupSpawn(id: 5, x: -15, y: 3.45, z: -3, kind: .armor)
        ]
        return GameMapData(
            mapType: .csMansion, worldMinX: -41.5, worldMaxX: 41.5, worldMinZ: -47.5, worldMaxZ: 47.5,
            skyTopColor: [0.14, 0.22, 0.36], skyHorizonColor: [0.56, 0.62, 0.72], fogColor: [0.50, 0.56, 0.64], fogDensity: 0.007,
            blocks: b, spawns: spawns, buyZones: buyZones, rescueZone: rescueZone, hostages: hostages, pickups: pickups, waypoints: waypoints
        )
    }
}
