import Foundation
import SceneKit
import simd

enum DynamicMeshShape: Int, CaseIterable {
    case unitCube
    case smoothSphere
    case headSphere
    case cylinder
    case taperedDown
    case taperedUp
    case limbCapsule
    case anatomicalCalf
    case sculptedShoe
    case sculptedTorso
    case sculptedMidriff
    case sculptedPelvis
    case pleatedSkirt
    case fittedMiniskirt
    case armorPad
    case beveledBox
    case knifeBlade
    case goldsrcTaperedBox
    case goldsrcTaperedUp
    case goldsrcHexPrism
    case goldsrcHead
    case goldsrcHelmet
    case goldsrcVisor

    var needsDoubleSided: Bool {
        switch self {
        case .pleatedSkirt, .fittedMiniskirt, .goldsrcHelmet:
            return true
        default:
            return false
        }
    }
}

// MARK: - Column-Major Matrix Utilities (matching android.opengl.Matrix)

@inline(__always)
func matIdentity() -> simd_float4x4 {
    matrix_identity_float4x4
}

@inline(__always)
func matTranslate(_ x: Float, _ y: Float, _ z: Float) -> simd_float4x4 {
    var m = matrix_identity_float4x4
    m.columns.3 = SIMD4<Float>(x, y, z, 1)
    return m
}

@inline(__always)
func matScale(_ x: Float, _ y: Float, _ z: Float) -> simd_float4x4 {
    simd_float4x4(diagonal: SIMD4<Float>(x, y, z, 1))
}

@inline(__always)
func matRotateX(_ deg: Float) -> simd_float4x4 {
    let rad = deg * (.pi / 180.0)
    let c = cos(rad)
    let s = sin(rad)
    return simd_float4x4(columns: (
        SIMD4<Float>(1, 0, 0, 0),
        SIMD4<Float>(0, c, s, 0),
        SIMD4<Float>(0, -s, c, 0),
        SIMD4<Float>(0, 0, 0, 1)
    ))
}

@inline(__always)
func matRotateY(_ deg: Float) -> simd_float4x4 {
    let rad = deg * (.pi / 180.0)
    let c = cos(rad)
    let s = sin(rad)
    return simd_float4x4(columns: (
        SIMD4<Float>(c, 0, -s, 0),
        SIMD4<Float>(0, 1, 0, 0),
        SIMD4<Float>(s, 0, c, 0),
        SIMD4<Float>(0, 0, 0, 1)
    ))
}

@inline(__always)
func matRotateZ(_ deg: Float) -> simd_float4x4 {
    let rad = deg * (.pi / 180.0)
    let c = cos(rad)
    let s = sin(rad)
    return simd_float4x4(columns: (
        SIMD4<Float>(c, s, 0, 0),
        SIMD4<Float>(-s, c, 0, 0),
        SIMD4<Float>(0, 0, 1, 0),
        SIMD4<Float>(0, 0, 0, 1)
    ))
}

// MARK: - Procedural Dynamic Mesh Cache

enum DynamicMeshPrimitives {
    private static var geometryCache: [DynamicMeshShape: SCNGeometry] = [:]

    static func geometry(for shape: DynamicMeshShape) -> SCNGeometry {
        if let cached = geometryCache[shape] {
            return cached
        }
        let built = buildGeometry(for: shape)
        geometryCache[shape] = built
        return built
    }

    private struct VertexBuilder {
        var positions: [SCNVector3] = []
        var normals: [SCNVector3] = []
        var texCoords: [CGPoint] = []

        mutating func reserve(_ count: Int) {
            positions.reserveCapacity(count)
            normals.reserveCapacity(count)
            texCoords.reserveCapacity(count)
        }

        mutating func push(
            _ x: Float, _ y: Float, _ z: Float,
            _ nx: Float, _ ny: Float, _ nz: Float,
            _ u: Float, _ v: Float
        ) {
            positions.append(SCNVector3(x, y, z))
            normals.append(SCNVector3(nx, ny, nz))
            texCoords.append(CGPoint(x: CGFloat(u), y: CGFloat(v)))
        }

        mutating func addQuad(
            _ ax: Float, _ ay: Float, _ az: Float,
            _ bx: Float, _ by: Float, _ bz: Float,
            _ cx: Float, _ cy: Float, _ cz: Float,
            _ dx: Float, _ dy: Float, _ dz: Float,
            _ nx: Float, _ ny: Float, _ nz: Float,
            _ uMax: Float, _ vMax: Float
        ) {
            push(ax, ay, az, nx, ny, nz, 0, vMax)
            push(bx, by, bz, nx, ny, nz, uMax, vMax)
            push(cx, cy, cz, nx, ny, nz, uMax, 0)

            push(ax, ay, az, nx, ny, nz, 0, vMax)
            push(cx, cy, cz, nx, ny, nz, uMax, 0)
            push(dx, dy, dz, nx, ny, nz, 0, 0)
        }

        mutating func pushOutwardTri(
            _ ax: Float, _ ay: Float, _ az: Float,
            _ bx: Float, _ by: Float, _ bz: Float,
            _ cx: Float, _ cy: Float, _ cz: Float,
            _ hintX: Float, _ hintY: Float, _ hintZ: Float,
            _ u0: Float, _ v0: Float, _ u1: Float, _ v1: Float, _ u2: Float, _ v2: Float
        ) {
            let abx = bx - ax, aby = by - ay, abz = bz - az
            let acx = cx - ax, acy = cy - ay, acz = cz - az
            var nx = aby * acz - abz * acy
            var ny = abz * acx - abx * acz
            var nz = abx * acy - aby * acx
            let len = max(0.00001, sqrt(nx * nx + ny * ny + nz * nz))
            nx /= len; ny /= len; nz /= len
            if nx * hintX + ny * hintY + nz * hintZ < 0 {
                push(ax, ay, az, -nx, -ny, -nz, u0, v0)
                push(cx, cy, cz, -nx, -ny, -nz, u2, v2)
                push(bx, by, bz, -nx, -ny, -nz, u1, v1)
            } else {
                push(ax, ay, az, nx, ny, nz, u0, v0)
                push(bx, by, bz, nx, ny, nz, u1, v1)
                push(cx, cy, cz, nx, ny, nz, u2, v2)
            }
        }

        mutating func pushOutwardQuad(
            _ ax: Float, _ ay: Float, _ az: Float,
            _ bx: Float, _ by: Float, _ bz: Float,
            _ cx: Float, _ cy: Float, _ cz: Float,
            _ dx: Float, _ dy: Float, _ dz: Float,
            _ hintX: Float, _ hintY: Float, _ hintZ: Float,
            _ uA: Float, _ vA: Float, _ uB: Float, _ vB: Float
        ) {
            pushOutwardTri(ax, ay, az, bx, by, bz, cx, cy, cz, hintX, hintY, hintZ, uA, vA, uB, vA, uB, vB)
            pushOutwardTri(ax, ay, az, cx, cy, cz, dx, dy, dz, hintX, hintY, hintZ, uA, vA, uB, vB, uA, vB)
        }

        func toSCNGeometry() -> SCNGeometry {
            let vCount = positions.count
            var indices: [UInt32] = []
            indices.reserveCapacity(vCount)
            for i in 0..<vCount {
                indices.append(UInt32(i))
            }
            let posSource = SCNGeometrySource(vertices: positions)
            let normSource = SCNGeometrySource(normals: normals)
            let uvSource = SCNGeometrySource(textureCoordinates: texCoords)
            let idxData = indices.withUnsafeBufferPointer { Data(buffer: $0) }
            let element = SCNGeometryElement(
                data: idxData,
                primitiveType: .triangles,
                primitiveCount: vCount / 3,
                bytesPerIndex: MemoryLayout<UInt32>.size
            )
            return SCNGeometry(sources: [posSource, normSource, uvSource], elements: [element])
        }
    }

    private static func buildGeometry(for shape: DynamicMeshShape) -> SCNGeometry {
        switch shape {
        case .unitCube:
            return buildBoxGeometry(x1: -0.5, y1: -0.5, z1: -0.5, x2: 0.5, y2: 0.5, z2: 0.5, uvScale: 1.0)
        case .smoothSphere:
            return buildSphere(slices: 28, stacks: 18)
        case .headSphere:
            return buildHeadSphere(slices: 36, stacks: 26)
        case .cylinder:
            return buildFrustum(slices: 20, topR: 0.5, bottomR: 0.5)
        case .taperedDown:
            return buildFrustum(slices: 18, topR: 0.52, bottomR: 0.34)
        case .taperedUp:
            return buildFrustum(slices: 20, topR: 0.35, bottomR: 0.55)
        case .limbCapsule:
            return buildLimbCapsule(slices: 24, stacks: 18)
        case .anatomicalCalf:
            return buildAnatomicalCalf(slices: 24, stacks: 20)
        case .sculptedShoe:
            return buildSculptedShoe(slices: 20, stacks: 14)
        case .sculptedTorso:
            return buildSculptedTorso(slices: 32, stacks: 22)
        case .sculptedMidriff:
            return buildSculptedMidriff(slices: 32, stacks: 18)
        case .sculptedPelvis:
            return buildSculptedPelvis(slices: 28, stacks: 16)
        case .pleatedSkirt:
            return buildPleatedSkirt(slices: 32, stacks: 12)
        case .fittedMiniskirt:
            return buildFittedMiniskirt(slices: 30, stacks: 14)
        case .armorPad:
            return buildArmorPad(slices: 18, stacks: 12)
        case .beveledBox:
            return buildBeveledBox()
        case .knifeBlade:
            return buildKnifeBlade()
        case .goldsrcTaperedBox:
            return buildGoldSrcTaperedBox(topHalf: 0.50, bottomHalf: 0.34)
        case .goldsrcTaperedUp:
            return buildGoldSrcTaperedBox(topHalf: 0.35, bottomHalf: 0.50)
        case .goldsrcHexPrism:
            return buildGoldSrcHexPrism()
        case .goldsrcHead:
            return buildGoldSrcHead()
        case .goldsrcHelmet:
            return buildGoldSrcHelmet()
        case .goldsrcVisor:
            return buildGoldSrcVisor()
        }
    }

    private static func buildBoxGeometry(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        uvScale: Float
    ) -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(36)
        let w = (x2 - x1) * uvScale
        let h = (y2 - y1) * uvScale
        let d = (z2 - z1) * uvScale

        b.addQuad(x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, 0, 0, 1, w, h)
        b.addQuad(x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, 0, 0, -1, w, h)
        b.addQuad(x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, 1, 0, 0, d, h)
        b.addQuad(x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, -1, 0, 0, d, h)
        b.addQuad(x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, 0, 1, 0, w, d)
        b.addQuad(x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, 0, -1, 0, w, d)
        return b.toSCNGeometry()
    }

    private static func spherePt(_ r: Float, _ phi: Float, _ theta: Float) -> SIMD3<Float> {
        let nx = sin(phi) * cos(theta)
        let ny = cos(phi)
        let nz = sin(phi) * sin(theta)
        return SIMD3<Float>(nx * r, ny * r, nz * r)
    }

    private static func buildSphere(slices: Int, stacks: Int) -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(slices * stacks * 6)
        let r: Float = 0.5
        for i in 0..<stacks {
            let phi1 = Float.pi * Float(i) / Float(stacks)
            let phi2 = Float.pi * Float(i + 1) / Float(stacks)
            let v1 = Float(i) / Float(stacks)
            let v2 = Float(i + 1) / Float(stacks)
            for j in 0..<slices {
                let u1 = Float(j) / Float(slices)
                let u2 = Float(j + 1) / Float(slices)
                let th1 = 2.0 * Float.pi * u1
                let th2 = 2.0 * Float.pi * u2

                let p1 = spherePt(1, phi1, th1)
                let p2 = spherePt(1, phi2, th1)
                let p3 = spherePt(1, phi2, th2)
                let p4 = spherePt(1, phi1, th2)

                b.push(p1.x * r, p1.y * r, p1.z * r, p1.x, p1.y, p1.z, u1, v1)
                b.push(p3.x * r, p3.y * r, p3.z * r, p3.x, p3.y, p3.z, u2, v2)
                b.push(p2.x * r, p2.y * r, p2.z * r, p2.x, p2.y, p2.z, u1, v2)

                b.push(p1.x * r, p1.y * r, p1.z * r, p1.x, p1.y, p1.z, u1, v1)
                b.push(p4.x * r, p4.y * r, p4.z * r, p4.x, p4.y, p4.z, u2, v1)
                b.push(p3.x * r, p3.y * r, p3.z * r, p3.x, p3.y, p3.z, u2, v2)
            }
        }
        return b.toSCNGeometry()
    }

    private static func buildParametricMesh(
        slices: Int,
        stacks: Int,
        evalPos: (_ t: Float, _ theta: Float) -> SIMD3<Float>
    ) -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(slices * stacks * 6)
        let epsT: Float = 0.004
        let epsTh: Float = 0.015

        func pointAndNormal(_ t: Float, _ theta: Float) -> (SIMD3<Float>, SIMD3<Float>) {
            let pos = evalPos(t, theta)
            let tA = max(0, min(1, t - epsT))
            let tB = max(0, min(1, t + epsT))
            let dT = evalPos(tB, theta) - evalPos(tA, theta)
            let dTh = evalPos(t, theta + epsTh) - evalPos(t, theta - epsTh)

            var n = simd_cross(dTh, dT)
            let len = simd_length(n)
            if len > 1e-5 {
                n /= len
            } else {
                n = SIMD3<Float>(0, t < 0.5 ? 1 : -1, 0)
            }
            return (pos, n)
        }

        for i in 0..<stacks {
            let t1 = Float(i) / Float(stacks)
            let t2 = Float(i + 1) / Float(stacks)
            for j in 0..<slices {
                let u1 = Float(j) / Float(slices)
                let u2 = Float(j + 1) / Float(slices)
                let th1 = 2.0 * Float.pi * u1
                let th2 = 2.0 * Float.pi * u2

                let (p1, n1) = pointAndNormal(t1, th1)
                let (p2, n2) = pointAndNormal(t2, th1)
                let (p3, n3) = pointAndNormal(t2, th2)
                let (p4, n4) = pointAndNormal(t1, th2)

                b.push(p1.x, p1.y, p1.z, n1.x, n1.y, n1.z, u1, t1)
                b.push(p3.x, p3.y, p3.z, n3.x, n3.y, n3.z, u2, t2)
                b.push(p2.x, p2.y, p2.z, n2.x, n2.y, n2.z, u1, t2)

                b.push(p1.x, p1.y, p1.z, n1.x, n1.y, n1.z, u1, t1)
                b.push(p4.x, p4.y, p4.z, n4.x, n4.y, n4.z, u2, t1)
                b.push(p3.x, p3.y, p3.z, n3.x, n3.y, n3.z, u2, t2)
            }
        }
        return b.toSCNGeometry()
    }

    private static func buildLimbCapsule(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let y: Float = 0.5 - t
            let capScale: Float
            if t < 0.06 {
                capScale = sin((t / 0.06) * (Float.pi * 0.5))
            } else if t > 0.94 {
                capScale = sin(((1 - t) / 0.06) * (Float.pi * 0.5))
            } else {
                capScale = 1
            }
            let d = (t - 0.25) / 0.22
            let upperFullness: Float = 0.065 * exp(-d * d)
            let muscle: Float = 0.455 - 0.115 * t + upperFullness
            let r = muscle * capScale
            return SIMD3<Float>(cos(theta) * r, y, sin(theta) * r)
        }
    }

    private static func buildAnatomicalCalf(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let y: Float = 0.5 - t
            let capScale: Float
            if t < 0.06 {
                capScale = sin((t / 0.06) * (Float.pi * 0.5))
            } else if t > 0.94 {
                capScale = sin(((1 - t) / 0.06) * (Float.pi * 0.5))
            } else {
                capScale = 1
            }
            let d1 = (t - 0.31) / 0.20
            let calfFullness: Float = 0.105 * exp(-d1 * d1)
            let baseTaper: Float = 0.415 - 0.155 * t + calfFullness
            let sinT = sin(theta)
            let backBias = max(0, -sinT)
            let d2 = (t - 0.31) / 0.21
            let calfRearShift: Float = -0.055 * exp(-d2 * d2) * backBias
            let rx = baseTaper * 0.95 * capScale
            let rz = baseTaper * 1.02 * capScale
            return SIMD3<Float>(cos(theta) * rx, y, sinT * rz + calfRearShift)
        }
    }

    private static func buildSculptedShoe(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let zNorm: Float = -0.42 + t * 0.92
            let widthEnv: Float
            if t < 0.12 {
                widthEnv = sin((t / 0.12) * (Float.pi * 0.5)) * 0.34
            } else if t < 0.68 {
                let d = (t - 0.60) / 0.22
                widthEnv = 0.34 + 0.12 * exp(-d * d)
            } else {
                widthEnv = max(0.01, 0.42 * cos(((t - 0.68) / 0.32) * (Float.pi * 0.5)))
            }

            let heightEnv: Float
            if t < 0.10 {
                heightEnv = sin((t / 0.10) * (Float.pi * 0.5)) * 0.44
            } else if t < 0.35 {
                heightEnv = 0.44 - (t - 0.10) * 0.25
            } else if t < 0.78 {
                heightEnv = 0.38 - (t - 0.35) * 0.36
            } else {
                heightEnv = max(0.01, 0.22 * cos(((t - 0.78) / 0.22) * (Float.pi * 0.5)))
            }

            let x = cos(theta) * widthEnv
            let rawY = sin(theta) * heightEnv
            let y: Float = rawY < -0.22 ? (-0.26 + (rawY + 0.22) * 0.18) : rawY
            return SIMD3<Float>(x, y, zNorm)
        }
    }

    private static func buildSculptedTorso(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let y: Float = 0.5 - t
            let capScale: Float
            if t < 0.08 {
                capScale = sin((t / 0.08) * (Float.pi * 0.5))
            } else if t > 0.92 {
                capScale = sin(((1 - t) / 0.08) * (Float.pi * 0.5))
            } else {
                capScale = 1
            }

            let neckCollar: Float = t < 0.18 ? (0.72 + 0.28 * (t / 0.18)) : 1.0
            let ds = (t - 0.20) / 0.22
            let shoulderCurve: Float = 0.46 * exp(-ds * ds)
            let du = (t - 0.85) / 0.24
            let underbustTaper: Float = -0.095 * exp(-du * du)

            let rx = (0.345 + shoulderCurve * 0.28 + underbustTaper) * neckCollar * capScale
            let rzBase = (0.245 + shoulderCurve * 0.11 + underbustTaper * 0.65) * neckCollar * capScale

            let sinT = sin(theta)
            let frontBias = max(0, sinT)
            let db = (t - 0.43) / 0.18
            let bustVert: Float = exp(-db * db)
            let dst = (theta - Float.pi * 0.5) / 0.22
            let sternalDip: Float = 1.0 - 0.30 * exp(-dst * dst)
            let bustForward: Float = 0.135 * bustVert * frontBias * frontBias * sternalDip * capScale

            return SIMD3<Float>(cos(theta) * rx, y, sinT * rzBase + bustForward)
        }
    }

    private static func buildSculptedMidriff(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let y: Float = 0.5 - t
            let capScale: Float
            if t < 0.08 {
                capScale = sin((t / 0.08) * (Float.pi * 0.5))
            } else if t > 0.92 {
                capScale = sin(((1 - t) / 0.08) * (Float.pi * 0.5))
            } else {
                capScale = 1
            }

            let dw = (t - 0.50) / 0.28
            let waistPinch: Float = -0.085 * exp(-dw * dw)
            let dh = (t - 0.94) / 0.18
            let hipTransition: Float = 0.060 * exp(-dh * dh)

            let rx = (0.345 + waistPinch + hipTransition) * capScale
            let rz = (0.242 + waistPinch * 0.65 + hipTransition * 0.45) * capScale

            let sinT = sin(theta)
            let frontBias = max(0, sinT)
            let backBias = max(0, -sinT)
            let df = (t - 0.46) / 0.28
            let tonedFrontZ: Float = -0.016 * exp(-df * df) * frontBias * capScale
            let dl = (t - 0.56) / 0.25
            let lumbarArchZ: Float = 0.032 * exp(-dl * dl) * backBias * capScale

            return SIMD3<Float>(cos(theta) * rx, y, sinT * rz + tonedFrontZ + lumbarArchZ)
        }
    }

    private static func buildSculptedPelvis(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let y: Float = 0.5 - t
            let capScale: Float
            if t < 0.10 {
                capScale = sin((t / 0.10) * (Float.pi * 0.5))
            } else if t > 0.90 {
                capScale = sin(((1 - t) / 0.10) * (Float.pi * 0.5))
            } else {
                capScale = 1
            }
            let hipBell: Float = 0.34 + 0.17 * sin((t * 0.85 + 0.12) * Float.pi)
            let rx = hipBell * 1.06 * capScale
            let sinT = sin(theta)
            let backBias = max(0, -sinT)
            let dg = (t - 0.56) / 0.26
            let gluteCurve: Float = 0.105 * exp(-dg * dg) * backBias * backBias * capScale
            let rz = hipBell * 0.82 * capScale
            return SIMD3<Float>(cos(theta) * rx, y, sinT * rz - gluteCurve)
        }
    }

    private static func buildPleatedSkirt(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let y: Float = 0.5 - t
            let topCap: Float = t < 0.06 ? sin((t / 0.06) * (Float.pi * 0.5)) : 1.0
            let baseR: Float = (0.33 + 0.22 * sin(t * (Float.pi * 0.5))) * topCap
            let pleat: Float = 1.0 + 0.044 * t * cos(theta * 14.0)
            let rx = baseR * pleat * 1.06
            let rz = baseR * pleat * 0.92
            return SIMD3<Float>(cos(theta) * rx, y, sin(theta) * rz)
        }
    }

    private static func buildFittedMiniskirt(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let y: Float = 0.5 - t
            let topCap: Float = t < 0.07 ? sin((t / 0.07) * (Float.pi * 0.5)) : 1.0
            let hipContour: Float = 0.34 + 0.135 * sin((t * 0.72 + 0.15) * Float.pi)
            let sinT = sin(theta)
            let backBias = max(0, -sinT)
            let dg = (t - 0.55) / 0.28
            let gluteFollow: Float = 0.052 * exp(-dg * dg) * backBias * backBias
            let frontAngle = abs(theta - Float.pi * 0.5)
            let ds = frontAngle / 0.14
            let slitDip: Float = t > 0.65 ? 0.032 * ((t - 0.65) / 0.35) * exp(-ds * ds) : 0.0
            let rx = hipContour * 1.04 * topCap
            let rz = (hipContour * 0.84 - slitDip) * topCap
            return SIMD3<Float>(cos(theta) * rx, y, sinT * rz - gluteFollow)
        }
    }

    private static func buildArmorPad(slices: Int, stacks: Int) -> SCNGeometry {
        buildParametricMesh(slices: slices, stacks: stacks) { t, theta in
            let y: Float = 0.5 - t
            let vertCap: Float
            if t < 0.14 {
                vertCap = sin((t / 0.14) * (Float.pi * 0.5))
            } else if t > 0.86 {
                vertCap = sin(((1 - t) / 0.14) * (Float.pi * 0.5))
            } else {
                vertCap = 1.0
            }
            let hexWidth: Float = 0.48 - 0.10 * abs(t - 0.5)
            let sinT = sin(theta)
            let rx = hexWidth * vertCap
            let rz: Float = (sinT >= 0 ? 0.44 : 0.20) * vertCap
            return SIMD3<Float>(cos(theta) * rx, y, sinT * rz)
        }
    }

    private static func sculptedHumanHeadPt(_ phi: Float, _ theta: Float) -> SIMD3<Float> {
        let v = phi / Float.pi
        let sinP = sin(phi)
        let cosP = cos(phi)
        let sinT = sin(theta)
        let cosT = cos(theta)
        let frontBias = max(0, cosT)

        let jawT = max(0, min(1, (v - 0.56) / 0.44))
        let jawNarrowX = 1.0 - 0.34 * jawT * jawT
        let dc = (v - 0.54) / 0.14
        let cheekLift: Float = 0.045 * exp(-dc * dc) * frontBias
        let rx: Float = 0.485 * jawNarrowX + cheekLift
        let ry: Float = 0.515
        let rz: Float = 0.510 - 0.09 * jawT * (1.0 - frontBias)

        var x = sinP * sinT * rx
        let y = cosP * ry
        var z = sinP * cosT * rz

        let dnc = theta / 0.15
        let dnv = (v - 0.56) / 0.075
        let noseRelief: Float = 0.068 * exp(-dnc * dnc) * exp(-dnv * dnv) * frontBias

        let dec = (abs(theta) - 0.30) / 0.13
        let dev = (v - 0.48) / 0.06
        let eyeSocket: Float = -0.024 * exp(-dec * dec) * exp(-dev * dev) * frontBias

        let dcv = (v - 0.80) / 0.10
        let dct = theta / 0.42
        let chinFwd: Float = 0.042 * exp(-dcv * dcv) * exp(-dct * dct) * frontBias

        z += noseRelief + eyeSocket + chinFwd
        if v > 0.72 {
            x *= (1.0 - 0.12 * ((v - 0.72) / 0.28))
        }
        return SIMD3<Float>(x, y, z)
    }

    private static func buildHeadSphere(slices: Int, stacks: Int) -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(slices * stacks * 6)
        let epsPhi: Float = 0.015
        let epsTh: Float = 0.02

        func pointAndNormal(_ phi: Float, _ theta: Float) -> (SIMD3<Float>, SIMD3<Float>) {
            let pos = sculptedHumanHeadPt(phi, theta)
            let phiA = max(0.001, min(Float.pi - 0.001, phi - epsPhi))
            let phiB = max(0.001, min(Float.pi - 0.001, phi + epsPhi))
            let dPhi = sculptedHumanHeadPt(phiB, theta) - sculptedHumanHeadPt(phiA, theta)
            let dTh = sculptedHumanHeadPt(phi, theta + epsTh) - sculptedHumanHeadPt(phi, theta - epsTh)

            var n = simd_cross(dPhi, dTh)
            let len = simd_length(n)
            if len > 1e-5 {
                n /= len
            } else {
                n = SIMD3<Float>(sin(phi) * sin(theta), cos(phi), sin(phi) * cos(theta))
            }
            return (pos, n)
        }

        for i in 0..<stacks {
            let phi1 = Float.pi * Float(i) / Float(stacks)
            let phi2 = Float.pi * Float(i + 1) / Float(stacks)
            let v1 = Float(i) / Float(stacks)
            let v2 = Float(i + 1) / Float(stacks)
            for j in 0..<slices {
                let u1 = Float(j) / Float(slices)
                let u2 = Float(j + 1) / Float(slices)
                let th1 = -Float.pi + 2.0 * Float.pi * u1
                let th2 = -Float.pi + 2.0 * Float.pi * u2

                let (p1, n1) = pointAndNormal(phi1, th1)
                let (p2, n2) = pointAndNormal(phi2, th1)
                let (p3, n3) = pointAndNormal(phi2, th2)
                let (p4, n4) = pointAndNormal(phi1, th2)

                b.push(p1.x, p1.y, p1.z, n1.x, n1.y, n1.z, u1, v1)
                b.push(p2.x, p2.y, p2.z, n2.x, n2.y, n2.z, u1, v2)
                b.push(p3.x, p3.y, p3.z, n3.x, n3.y, n3.z, u2, v2)

                b.push(p1.x, p1.y, p1.z, n1.x, n1.y, n1.z, u1, v1)
                b.push(p3.x, p3.y, p3.z, n3.x, n3.y, n3.z, u2, v2)
                b.push(p4.x, p4.y, p4.z, n4.x, n4.y, n4.z, u2, v1)
            }
        }
        return b.toSCNGeometry()
    }

    private static func buildFrustum(slices: Int, topR: Float, bottomR: Float) -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(slices * 12)
        let halfH: Float = 0.5
        let slopeY = bottomR - topR
        let nLen = max(0.001, sqrt(1.0 + slopeY * slopeY))
        let nySide = slopeY / nLen
        let nrSide = 1.0 / nLen

        for j in 0..<slices {
            let u1 = Float(j) / Float(slices)
            let u2 = Float(j + 1) / Float(slices)
            let a1 = 2.0 * Float.pi * u1
            let a2 = 2.0 * Float.pi * u2
            let c1 = cos(a1), s1 = sin(a1)
            let c2 = cos(a2), s2 = sin(a2)

            let tx1 = c1 * topR, tz1 = s1 * topR
            let tx2 = c2 * topR, tz2 = s2 * topR
            let bx1 = c1 * bottomR, bz1 = s1 * bottomR
            let bx2 = c2 * bottomR, bz2 = s2 * bottomR

            let nx1 = c1 * nrSide, nz1 = s1 * nrSide
            let nx2 = c2 * nrSide, nz2 = s2 * nrSide

            b.push(tx1, halfH, tz1, nx1, nySide, nz1, u1, 0)
            b.push(bx2, -halfH, bz2, nx2, nySide, nz2, u2, 1)
            b.push(bx1, -halfH, bz1, nx1, nySide, nz1, u1, 1)

            b.push(tx1, halfH, tz1, nx1, nySide, nz1, u1, 0)
            b.push(tx2, halfH, tz2, nx2, nySide, nz2, u2, 0)
            b.push(bx2, -halfH, bz2, nx2, nySide, nz2, u2, 1)

            b.push(0, halfH, 0, 0, 1, 0, 0.5, 0.5)
            b.push(tx2, halfH, tz2, 0, 1, 0, 0.5 + c2 * 0.5, 0.5 + s2 * 0.5)
            b.push(tx1, halfH, tz1, 0, 1, 0, 0.5 + c1 * 0.5, 0.5 + s1 * 0.5)

            b.push(0, -halfH, 0, 0, -1, 0, 0.5, 0.5)
            b.push(bx1, -halfH, bz1, 0, -1, 0, 0.5 + c1 * 0.5, 0.5 + s1 * 0.5)
            b.push(bx2, -halfH, bz2, 0, -1, 0, 0.5 + c2 * 0.5, 0.5 + s2 * 0.5)
        }
        return b.toSCNGeometry()
    }

    private static func buildBeveledBox() -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(120)
        let c: Float = 0.34
        let e: Float = 0.50
        let ring: [(Float, Float)] = [
            (c, e), (-c, e), (-e, c), (-e, -c),
            (-c, -e), (c, -e), (e, -c), (e, c)
        ]
        for i in ring.indices {
            let p0 = ring[i]
            let p1 = ring[(i + 1) % ring.count]
            let dx = p1.0 - p0.0
            let dy = p1.1 - p0.1
            let nLen = max(0.001, sqrt(dx * dx + dy * dy))
            let nx = dy / nLen
            let ny = -dx / nLen
            b.addQuad(
                p1.0, p1.1, 0.5,
                p0.0, p0.1, 0.5,
                p0.0, p0.1, -0.5,
                p1.0, p1.1, -0.5,
                nx, ny, 0, 1, 1
            )
            b.push(0, 0, 0.5, 0, 0, 1, 0.5, 0.5)
            b.push(p0.0, p0.1, 0.5, 0, 0, 1, 0.5 + p0.0, 0.5 + p0.1)
            b.push(p1.0, p1.1, 0.5, 0, 0, 1, 0.5 + p1.0, 0.5 + p1.1)

            b.push(0, 0, -0.5, 0, 0, -1, 0.5, 0.5)
            b.push(p1.0, p1.1, -0.5, 0, 0, -1, 0.5 + p1.0, 0.5 + p1.1)
            b.push(p0.0, p0.1, -0.5, 0, 0, -1, 0.5 + p0.0, 0.5 + p0.1)
        }
        return b.toSCNGeometry()
    }

    private static func buildKnifeBlade() -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(120)
        let z0: Float = 0.50, spY0: Float = 0.42, rgY0: Float = 0.12, edY0: Float = -0.38, w0: Float = 0.50, sw0: Float = 0.20
        let z1: Float = -0.16, spY1: Float = 0.42, rgY1: Float = 0.12, edY1: Float = -0.46, w1: Float = 0.46, sw1: Float = 0.18
        let z2: Float = -0.36, spY2: Float = 0.24, rgY2: Float = 0.08, edY2: Float = -0.26, w2: Float = 0.26, sw2: Float = 0.10
        let tx: Float = 0, ty: Float = 0.08, tz: Float = -0.50

        b.pushOutwardQuad(-sw0, spY0, z0, sw0, spY0, z0, sw1, spY1, z1, -sw1, spY1, z1, 0, 1, 0, 0, 0, 1, 0.65)
        b.pushOutwardQuad(-sw1, spY1, z1, sw1, spY1, z1, sw2, spY2, z2, -sw2, spY2, z2, 0, 1, -0.3, 0, 0.65, 1, 0.85)
        b.pushOutwardTri(-sw2, spY2, z2, sw2, spY2, z2, tx, ty, tz, 0, 1, -0.5, 0, 0.85, 1, 0.85, 0.5, 1)

        for s: Float in [-1, 1] {
            b.pushOutwardQuad(s * sw0, spY0, z0, s * w0, rgY0, z0, s * w1, rgY1, z1, s * sw1, spY1, z1, s, 0.35, 0, 0, 0, 1, 0.65)
            b.pushOutwardQuad(s * sw1, spY1, z1, s * w1, rgY1, z1, s * w2, rgY2, z2, s * sw2, spY2, z2, s, 0.35, -0.2, 0, 0.65, 1, 0.85)
            b.pushOutwardTri(s * sw2, spY2, z2, s * w2, rgY2, z2, tx, ty, tz, s, 0.35, -0.5, 0, 0.85, 1, 0.85, 0.5, 1)

            b.pushOutwardQuad(s * w0, rgY0, z0, 0, edY0, z0, 0, edY1, z1, s * w1, rgY1, z1, s, -0.35, 0, 0, 0, 1, 0.65)
            b.pushOutwardQuad(s * w1, rgY1, z1, 0, edY1, z1, 0, edY2, z2, s * w2, rgY2, z2, s, -0.35, -0.25, 0, 0.65, 1, 0.85)
            b.pushOutwardTri(s * w2, rgY2, z2, 0, edY2, z2, tx, ty, tz, s, -0.35, -0.5, 0, 0.85, 1, 0.85, 0.5, 1)
        }

        b.pushOutwardQuad(-sw0, spY0, z0, sw0, spY0, z0, w0, rgY0, z0, -w0, rgY0, z0, 0, 0, 1, 0, 0, 1, 0.5)
        b.pushOutwardTri(-w0, rgY0, z0, w0, rgY0, z0, 0, edY0, z0, 0, 0, 1, 0, 0.5, 1, 0.5, 0.5, 1)
        return b.toSCNGeometry()
    }

    private static func buildGoldSrcTaperedBox(topHalf: Float, bottomHalf: Float) -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(36)
        let yT: Float = 0.5
        let yB: Float = -0.5
        b.pushOutwardQuad(-bottomHalf, yB, bottomHalf, bottomHalf, yB, bottomHalf, topHalf, yT, topHalf, -topHalf, yT, topHalf, 0, 0, 1, 0, 1, 1, 0)
        b.pushOutwardQuad(bottomHalf, yB, -bottomHalf, -bottomHalf, yB, -bottomHalf, -topHalf, yT, -topHalf, topHalf, yT, -topHalf, 0, 0, -1, 0, 1, 1, 0)
        b.pushOutwardQuad(bottomHalf, yB, bottomHalf, bottomHalf, yB, -bottomHalf, topHalf, yT, -topHalf, topHalf, yT, topHalf, 1, 0, 0, 0, 1, 1, 0)
        b.pushOutwardQuad(-bottomHalf, yB, -bottomHalf, -bottomHalf, yB, bottomHalf, -topHalf, yT, topHalf, -topHalf, yT, -topHalf, -1, 0, 0, 0, 1, 1, 0)
        b.pushOutwardQuad(-topHalf, yT, topHalf, topHalf, yT, topHalf, topHalf, yT, -topHalf, -topHalf, yT, -topHalf, 0, 1, 0, 0, 1, 1, 0)
        b.pushOutwardQuad(-bottomHalf, yB, -bottomHalf, bottomHalf, yB, -bottomHalf, bottomHalf, yB, bottomHalf, -bottomHalf, yB, bottomHalf, 0, -1, 0, 0, 1, 1, 0)
        return b.toSCNGeometry()
    }

    private static func buildGoldSrcHexPrism() -> SCNGeometry {
        let slices = 6
        var b = VertexBuilder()
        b.reserve(slices * 12)
        let r: Float = 0.5
        let yT: Float = 0.5
        let yB: Float = -0.5
        for i in 0..<slices {
            let u1 = Float(i) / Float(slices)
            let u2 = Float(i + 1) / Float(slices)
            let a1 = 2.0 * Float.pi * u1
            let a2 = 2.0 * Float.pi * u2
            let x1 = cos(a1) * r, z1 = sin(a1) * r
            let x2 = cos(a2) * r, z2 = sin(a2) * r
            let mx = (x1 + x2) * 0.5
            let mz = (z1 + z2) * 0.5

            b.pushOutwardQuad(x1, yT, z1, x2, yT, z2, x2, yB, z2, x1, yB, z1, mx, 0, mz, u1, 0, u2, 1)
            b.pushOutwardTri(0, yT, 0, x2, yT, z2, x1, yT, z1, 0, 1, 0, 0.5, 0.5, 0.5 + x2, 0.5 + z2, 0.5 + x1, 0.5 + z1)
            b.pushOutwardTri(0, yB, 0, x1, yB, z1, x2, yB, z2, 0, -1, 0, 0.5, 0.5, 0.5 + x1, 0.5 + z1, 0.5 + x2, 0.5 + z2)
        }
        return b.toSCNGeometry()
    }

    private static func buildGoldSrcHead() -> SCNGeometry {
        let slices = 8
        var b = VertexBuilder()
        b.reserve(slices * 12)
        func ringPt(_ phi: Float, _ theta: Float) -> SIMD3<Float> {
            let sinP = sin(phi), cosP = cos(phi)
            let sinT = sin(theta), cosT = cos(theta)
            let v = phi / Float.pi
            let jawNarrow: Float = v > 0.55 ? (1 - 0.24 * ((v - 0.55) / 0.45)) : 1
            let rx: Float = 0.48 * jawNarrow
            let ry: Float = 0.50
            let rz: Float = 0.50 * ((v > 0.60 && cosT < 0) ? 0.88 : 1)
            let chinFwd: Float = (v >= 0.58 && v <= 0.85 && cosT > 0.4) ? 0.045 : 0
            return SIMD3<Float>(sinP * sinT * rx, cosP * ry, sinP * cosT * rz + chinFwd)
        }

        let phiTop: Float = 0
        let phiUpper: Float = Float.pi * 0.30
        let phiLower: Float = Float.pi * 0.72
        let phiBot: Float = Float.pi
        let vU: Float = 0.30
        let vL: Float = 0.72

        for j in 0..<slices {
            let u1 = Float(j) / Float(slices)
            let u2 = Float(j + 1) / Float(slices)
            let th1 = -Float.pi + 2.0 * Float.pi * u1
            let th2 = -Float.pi + 2.0 * Float.pi * u2
            let thMid = (th1 + th2) * 0.5

            let pTop = ringPt(phiTop, thMid)
            let pU1 = ringPt(phiUpper, th1)
            let pU2 = ringPt(phiUpper, th2)
            let pL1 = ringPt(phiLower, th1)
            let pL2 = ringPt(phiLower, th2)
            let pBot = ringPt(phiBot, thMid)
            let hx = sin(thMid), hz = cos(thMid)

            b.pushOutwardTri(pTop.x, pTop.y, pTop.z, pU1.x, pU1.y, pU1.z, pU2.x, pU2.y, pU2.z, hx * 0.4, 0.9, hz * 0.4, (u1 + u2) * 0.5, 0, u1, vU, u2, vU)
            b.pushOutwardQuad(pU1.x, pU1.y, pU1.z, pU2.x, pU2.y, pU2.z, pL2.x, pL2.y, pL2.z, pL1.x, pL1.y, pL1.z, hx, 0, hz, u1, vU, u2, vL)
            b.pushOutwardTri(pL1.x, pL1.y, pL1.z, pL2.x, pL2.y, pL2.z, pBot.x, pBot.y, pBot.z, hx * 0.4, -0.9, hz * 0.4, u1, vL, u2, vL, (u1 + u2) * 0.5, 1)
        }
        return b.toSCNGeometry()
    }

    private static func buildGoldSrcHelmet() -> SCNGeometry {
        let slices = 8
        var b = VertexBuilder()
        b.reserve(slices * 12)
        func helmetPt(_ phi: Float, _ theta: Float) -> SIMD3<Float> {
            let sinP = sin(phi), cosP = cos(phi)
            let sinT = sin(theta), cosT = cos(theta)
            let rimFlare: Float = (phi > 1.0 && cosT < 0.35) ? 1.08 : 1.0
            return SIMD3<Float>(sinP * sinT * 0.52 * rimFlare, cosP * 0.50, sinP * cosT * 0.54 * rimFlare)
        }

        let phiCrown: Float = 0
        let phiUpper: Float = Float.pi * 0.28
        let phiRim: Float = Float.pi * 0.60

        for j in 0..<slices {
            let u1 = Float(j) / Float(slices)
            let u2 = Float(j + 1) / Float(slices)
            let th1 = -Float.pi + 2.0 * Float.pi * u1
            let th2 = -Float.pi + 2.0 * Float.pi * u2
            let thMid = (th1 + th2) * 0.5

            let pTop = helmetPt(phiCrown, thMid)
            let pU1 = helmetPt(phiUpper, th1)
            let pU2 = helmetPt(phiUpper, th2)
            let pR1 = helmetPt(phiRim, th1)
            let pR2 = helmetPt(phiRim, th2)
            let hx = sin(thMid), hz = cos(thMid)

            b.pushOutwardTri(pTop.x, pTop.y, pTop.z, pU1.x, pU1.y, pU1.z, pU2.x, pU2.y, pU2.z, hx * 0.4, 0.9, hz * 0.4, 0.5, 0, u1, 0.45, u2, 0.45)
            b.pushOutwardQuad(pU1.x, pU1.y, pU1.z, pU2.x, pU2.y, pU2.z, pR2.x, pR2.y, pR2.z, pR1.x, pR1.y, pR1.z, hx, 0.1, hz, u1, 0.45, u2, 1)
            b.pushOutwardTri(0, pR1.y + 0.04, 0, pR2.x, pR2.y, pR2.z, pR1.x, pR1.y, pR1.z, 0, -1, 0, 0.5, 0.5, u2, 1, u1, 1)
        }
        return b.toSCNGeometry()
    }

    private static func buildGoldSrcVisor() -> SCNGeometry {
        var b = VertexBuilder()
        b.reserve(30)
        let angles: [Float] = [-0.92, -0.34, 0.34, 0.92]
        let rx: Float = 0.50, rz: Float = 0.50
        let yT: Float = 0.50, yB: Float = -0.50
        for i in 0..<3 {
            let a1 = angles[i]
            let a2 = angles[i + 1]
            let x1 = sin(a1) * rx, z1 = cos(a1) * rz
            let x2 = sin(a2) * rx, z2 = cos(a2) * rz
            let hx = sin((a1 + a2) * 0.5)
            let hz = cos((a1 + a2) * 0.5)
            b.pushOutwardQuad(x1, yT, z1, x2, yT, z2, x2, yB, z2, x1, yB, z1, hx, 0, hz, Float(i) / 3, 0, Float(i + 1) / 3, 1)
        }
        let xL = sin(angles[0]) * rx, zL = cos(angles[0]) * rz
        let xR = sin(angles[3]) * rx, zR = cos(angles[3]) * rz
        b.pushOutwardQuad(xL, yT, zL, xR, yT, zR, xR * 0.7, yT, 0.05, xL * 0.7, yT, 0.05, 0, 1, 0, 0, 0, 1, 1)
        b.pushOutwardQuad(xR, yB, zR, xL, yB, zL, xL * 0.7, yB, 0.05, xR * 0.7, yB, 0.05, 0, -1, 0, 0, 0, 1, 1)
        return b.toSCNGeometry()
    }
}
