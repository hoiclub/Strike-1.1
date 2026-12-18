import Foundation

enum BlockTexture: Int, CaseIterable {
    case cobblestone = 0
    case italyStucco = 1
    case terracotta = 2
    case woodCrate = 3
    case stoneArch = 4
    case water = 5
    case awningRed = 6
    case awningGreen = 7
    case concreteFloor = 8
    case bunkerWall = 9
    case hazardStripe = 10
    case metalGrate = 11
    case woodFloor = 12
    case rescuePad = 13
    case sandstone = 14
    case sandFloor = 15
    case desertDoor = 16
    case brickWarehouse = 17
    case rollupDoor = 18
    case iceFloor = 19
    case iceBlock = 20
    case snowWall = 21
    case awningBlue = 22
}

struct MapBlock {
    let minX: Float
    let minY: Float
    let minZ: Float
    let maxX: Float
    let maxY: Float
    let maxZ: Float
    let texture: BlockTexture
    var solid: Bool = true
    var uvScale: Float = 0.5
}

struct SpawnPoint {
    let x: Float
    let y: Float
    let z: Float
    let yawDeg: Float
    let team: Team?
}

struct ZoneBox {
    let minX: Float
    let minY: Float
    let minZ: Float
    let maxX: Float
    let maxY: Float
    let maxZ: Float
    let team: Team?

    func contains(x: Float, y: Float, z: Float) -> Bool {
        x >= minX && x <= maxX && y >= (minY - 0.5) && y <= (maxY + 2.0) && z >= minZ && z <= maxZ
    }
}

struct Waypoint {
    let id: Int
    let x: Float
    let y: Float
    let z: Float
    let neighbors: [Int]
    var tag: String = ""
}

struct PickupSpawn {
    let id: Int
    let x: Float
    let y: Float
    let z: Float
    let kind: PickupKind
    var weaponType: WeaponType? = nil
}

struct HostageSpawn {
    let id: Int
    let x: Float
    let y: Float
    let z: Float
    let yawDeg: Float
}

struct ObjRenderVertex {
    let x: Float
    let y: Float
    let z: Float
    let nx: Float
    let ny: Float
    let nz: Float
    let u: Float
    let v: Float
    let r: Float
    let g: Float
    let b: Float
}

struct ObjMaterialBatch {
    let matCode: Int
    var vertices: [Float] // x,y,z, nx,ny,nz, u,v, r,g,b (11 floats per vertex)
    var indices: [UInt32]
}

final class ObjMapMesh {
    let minX: Float
    let maxX: Float
    let minY: Float
    let maxY: Float
    let minZ: Float
    let maxZ: Float
    let triCount: Int
    let triCoords: [Float]  // 9 floats per tri
    let triNormals: [Float] // 3 floats per tri
    let triBounds: [Float]  // 6 floats per tri: minX,maxX,minY,maxY,minZ,maxZ
    let batches: [ObjMaterialBatch]

    // 4m x 4m XZ grid spatial index of colliding triangles
    let cellSize: Float = 4.0
    let gridCols: Int
    let gridRows: Int
    let gridBuckets: [[Int]]

    init(
        minX: Float, maxX: Float, minY: Float, maxY: Float, minZ: Float, maxZ: Float,
        triCount: Int, triCoords: [Float], triNormals: [Float], triBounds: [Float],
        batches: [ObjMaterialBatch]
    ) {
        self.minX = minX; self.maxX = maxX
        self.minY = minY; self.maxY = maxY
        self.minZ = minZ; self.maxZ = maxZ
        self.triCount = triCount
        self.triCoords = triCoords
        self.triNormals = triNormals
        self.triBounds = triBounds
        self.batches = batches

        let cols = max(1, Int(ceil((maxX - minX) / 4.0)) + 1)
        let rows = max(1, Int(ceil((maxZ - minZ) / 4.0)) + 1)
        self.gridCols = cols
        self.gridRows = rows

        var buckets = [[Int]](repeating: [], count: cols * rows)
        for t in 0..<triCount {
            let b = t * 6
            let c0 = max(0, min(cols - 1, Int(floor((triBounds[b] - minX) / 4.0))))
            let c1 = max(0, min(cols - 1, Int(floor((triBounds[b + 1] - minX) / 4.0))))
            let r0 = max(0, min(rows - 1, Int(floor((triBounds[b + 4] - minZ) / 4.0))))
            let r1 = max(0, min(rows - 1, Int(floor((triBounds[b + 5] - minZ) / 4.0))))
            for r in r0...r1 {
                for c in c0...c1 {
                    buckets[r * cols + c].append(t)
                }
            }
        }
        self.gridBuckets = buckets
    }
}

struct GameMapData {
    let mapType: GameMap
    let worldMinX: Float
    let worldMaxX: Float
    let worldMinZ: Float
    let worldMaxZ: Float
    let skyTopColor: [Float]
    let skyHorizonColor: [Float]
    let fogColor: [Float]
    let fogDensity: Float
    let blocks: [MapBlock]
    let spawns: [SpawnPoint]
    let buyZones: [ZoneBox]
    let rescueZone: ZoneBox?
    let hostages: [HostageSpawn]
    let pickups: [PickupSpawn]
    let waypoints: [Waypoint]
    var objMesh: ObjMapMesh? = nil
}
