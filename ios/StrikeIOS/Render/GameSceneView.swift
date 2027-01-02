import SceneKit
import SwiftUI
import UIKit
import simd

struct GameSceneView: UIViewRepresentable {
    let engine: GameEngine
    let sensitivity: Float
    let onHudUpdate: (HudSnapshot) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(engine: engine, sensitivity: sensitivity, onHudUpdate: onHudUpdate)
    }

    func makeUIView(context: Context) -> SCNView {
        let view = SCNView(frame: .zero)
        view.scene = context.coordinator.scene
        view.pointOfView = context.coordinator.cameraNode
        view.delegate = context.coordinator
        view.isPlaying = true
        view.rendersContinuously = true
        view.preferredFramesPerSecond = 60
        view.antialiasingMode = .multisampling2X
        view.backgroundColor = UIColor(
            red: CGFloat(engine.mapData.skyHorizonColor[0]),
            green: CGFloat(engine.mapData.skyHorizonColor[1]),
            blue: CGFloat(engine.mapData.skyHorizonColor[2]),
            alpha: 1.0
        )

        let pan = UIPanGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.handleLookPan(_:)))
        pan.maximumNumberOfTouches = 1
        view.addGestureRecognizer(pan)
        return view
    }

    func updateUIView(_ uiView: SCNView, context: Context) {
        context.coordinator.sensitivity = sensitivity
    }

    // MARK: - Pooled SceneKit Render Material & Geometry Cache

    private struct MatKey: Hashable {
        let rQ: Int
        let gQ: Int
        let bQ: Int
        let aQ: Int
        let emissiveQ: Int
        let specularQ: Int
        let texKind: Int // 0=none, 1=face, 2=hair, 3=body, 4=weapon
        let texRaw: Int
        let doubleSided: Bool
    }

    private struct GeoKey: Hashable {
        let shape: DynamicMeshShape
        let mat: MatKey
    }

    final class Coordinator: NSObject, SCNSceneRendererDelegate {
        let engine: GameEngine
        var sensitivity: Float
        let onHudUpdate: (HudSnapshot) -> Void

        let scene = SCNScene()
        let cameraNode = SCNNode()
        private let worldDynamicRoot = SCNNode()
        private let viewModelRoot = SCNNode()

        private var worldPool: [SCNNode] = []
        private var worldCursor: Int = 0
        private var vmPool: [SCNNode] = []
        private var vmCursor: Int = 0

        private var materialCache: [MatKey: SCNMaterial] = [:]
        private var geoCache: [GeoKey: SCNGeometry] = [:]

        private lazy var charRenderer = CharacterSceneRenderer { [weak self] shape, model, r, g, b, a, emissive, specular, faceVariant, hairVariant, bodyVariant in
            guard let self else { return }
            let texKind: Int
            let texRaw: Int
            if let f = faceVariant {
                texKind = 1; texRaw = f.rawValue
            } else if let h = hairVariant {
                texKind = 2; texRaw = h.rawValue
            } else if let body = bodyVariant {
                texKind = 3; texRaw = body.rawValue
            } else {
                texKind = 0; texRaw = 0
            }
            self.emitWorld(
                shape: shape, modelMatrix: model,
                r: r, g: g, b: b, a: a,
                emissive: emissive, specular: specular,
                texKind: texKind, texRaw: texRaw
            )
        }

        private lazy var viewModelRenderer = WeaponViewModelRenderer { [weak self] shape, model, r, g, b, a, emissive, specular, weaponTex, bodyTex in
            guard let self else { return }
            let texKind: Int
            let texRaw: Int
            if let w = weaponTex {
                texKind = 4; texRaw = w.rawValue
            } else if let body = bodyTex {
                texKind = 3; texRaw = body.rawValue
            } else {
                texKind = 0; texRaw = 0
            }
            self.emitViewModel(
                shape: shape, modelMatrix: model,
                r: r, g: g, b: b, a: a,
                emissive: emissive, specular: specular,
                texKind: texKind, texRaw: texRaw
            )
        }

        private lazy var worldPickupRenderer = WorldPickupRenderer { [weak self] shape, model, r, g, b, a, emissive, specular, weaponTex, bodyTex in
            guard let self else { return }
            let texKind: Int
            let texRaw: Int
            if let w = weaponTex {
                texKind = 4; texRaw = w.rawValue
            } else if let body = bodyTex {
                texKind = 3; texRaw = body.rawValue
            } else {
                texKind = 0; texRaw = 0
            }
            self.emitWorld(
                shape: shape, modelMatrix: model,
                r: r, g: g, b: b, a: a,
                emissive: emissive, specular: specular,
                texKind: texKind, texRaw: texRaw
            )
        }

        private var lastTime: TimeInterval = 0
        private var elapsedSec: Float = 0
        private var hudSyncAccum: TimeInterval = 0
        private var fpsFrameCount: Int = 0
        private var fpsAccumSec: TimeInterval = 0
        private var currentFps: Int = 60
        private var lastLookPoint: CGPoint = .zero

        init(engine: GameEngine, sensitivity: Float, onHudUpdate: @escaping (HudSnapshot) -> Void) {
            self.engine = engine
            self.sensitivity = sensitivity
            self.onHudUpdate = onHudUpdate
            super.init()
            setupScene()
        }

        private func setupScene() {
            let map = engine.mapData
            scene.background.contents = makeSkyGradient(top: map.skyTopColor, horizon: map.skyHorizonColor)
            scene.fogColor = UIColor(
                red: CGFloat(map.fogColor[0]),
                green: CGFloat(map.fogColor[1]),
                blue: CGFloat(map.fogColor[2]),
                alpha: 1
            )
            scene.fogStartDistance = 22
            scene.fogEndDistance = CGFloat(1.0 / max(0.004, map.fogDensity)) * 0.92
            scene.fogDensityExponent = 1.4

            // Hemisphere/Ambient fill (cooler sky-blue tint for crisp Mediterranean sun/shadow contrast)
            let ambient = SCNNode()
            ambient.light = SCNLight()
            ambient.light?.type = .ambient
            ambient.light?.color = UIColor(red: 0.86, green: 0.91, blue: 0.98, alpha: 1)
            ambient.light?.intensity = 560
            scene.rootNode.addChildNode(ambient)

            // Primary Afternoon Sun (neutralized sunlit Mediterranean daylight, synced with Android)
            let sun = SCNNode()
            sun.light = SCNLight()
            sun.light?.type = .directional
            sun.light?.color = UIColor(red: 1.0, green: 0.95, blue: 0.86, alpha: 1)
            sun.light?.intensity = 980
            sun.position = SCNVector3(0.55, 0.72, 0.42)
            sun.look(at: SCNVector3(0, 0, 0))
            scene.rootNode.addChildNode(sun)

            // Reverse Cool-Sky Bounce Fill
            let bounceFill = SCNNode()
            bounceFill.light = SCNLight()
            bounceFill.light?.type = .directional
            bounceFill.light?.color = UIColor(red: 0.83, green: 0.86, blue: 0.92, alpha: 1)
            bounceFill.light?.intensity = 330
            bounceFill.position = SCNVector3(-0.55, 0.35, -0.42)
            bounceFill.look(at: SCNVector3(0, 0, 0))
            scene.rootNode.addChildNode(bounceFill)

            let cam = SCNCamera()
            cam.zNear = 0.025
            cam.zFar = 240
            cam.fieldOfView = 72
            cameraNode.camera = cam

            // Uniform 0.28x scale keeps ViewModel inside 0.30m player capsule while preserving identical perspective projection
            viewModelRoot.simdScale = SIMD3<Float>(0.28, 0.28, 0.28)
            viewModelRoot.renderingOrder = 100
            cameraNode.addChildNode(viewModelRoot)
            scene.rootNode.addChildNode(cameraNode)
            scene.rootNode.addChildNode(worldDynamicRoot)

            if let obj = map.objMesh {
                buildObjMapNodes(obj)
            }
            if !map.blocks.isEmpty {
                buildBlockMapNodes(map.blocks)
            }
        }

        private func makeSkyGradient(top: [Float], horizon: [Float]) -> UIImage {
            let size = CGSize(width: 4, height: 128)
            let fmt = UIGraphicsImageRendererFormat()
            fmt.scale = 1
            fmt.opaque = true
            return UIGraphicsImageRenderer(size: size, format: fmt).image { ctx in
                let cg = ctx.cgContext
                let cTop = UIColor(red: CGFloat(top[0]), green: CGFloat(top[1]), blue: CGFloat(top[2]), alpha: 1).cgColor
                let cHor = UIColor(red: CGFloat(horizon[0]), green: CGFloat(horizon[1]), blue: CGFloat(horizon[2]), alpha: 1).cgColor
                if let grad = CGGradient(colorsSpace: CGColorSpaceCreateDeviceRGB(), colors: [cTop, cHor] as CFArray, locations: [0, 1]) {
                    cg.drawLinearGradient(grad, start: .zero, end: CGPoint(x: 0, y: size.height), options: [])
                }
            }
        }

        private func buildObjMapNodes(_ mesh: ObjMapMesh) {
            let mapNode = SCNNode()
            for batch in mesh.batches {
                let vCount = batch.vertices.count / 11
                guard vCount > 0 else { continue }
                var positions: [SCNVector3] = []
                var normals: [SCNVector3] = []
                var texCoords: [CGPoint] = []
                var colors: [Float] = []
                positions.reserveCapacity(vCount)
                normals.reserveCapacity(vCount)
                texCoords.reserveCapacity(vCount)
                colors.reserveCapacity(vCount * 4)

                for i in 0..<vCount {
                    let b = i * 11
                    positions.append(SCNVector3(batch.vertices[b], batch.vertices[b + 1], batch.vertices[b + 2]))
                    normals.append(SCNVector3(batch.vertices[b + 3], batch.vertices[b + 4], batch.vertices[b + 5]))
                    texCoords.append(CGPoint(x: CGFloat(batch.vertices[b + 6]), y: CGFloat(batch.vertices[b + 7])))
                    colors.append(contentsOf: [batch.vertices[b + 8], batch.vertices[b + 9], batch.vertices[b + 10], 1.0])
                }

                let posSource = SCNGeometrySource(vertices: positions)
                let normSource = SCNGeometrySource(normals: normals)
                let uvSource = SCNGeometrySource(textureCoordinates: texCoords)
                let colData = colors.withUnsafeBufferPointer { Data(buffer: $0) }
                let colSource = SCNGeometrySource(
                    data: colData,
                    semantic: .color,
                    vectorCount: vCount,
                    usesFloatComponents: true,
                    componentsPerVector: 4,
                    bytesPerComponent: MemoryLayout<Float>.size,
                    dataOffset: 0,
                    dataStride: MemoryLayout<Float>.size * 4
                )
                let idxData = batch.indices.withUnsafeBufferPointer { Data(buffer: $0) }
                let element = SCNGeometryElement(
                    data: idxData,
                    primitiveType: .triangles,
                    primitiveCount: batch.indices.count / 3,
                    bytesPerIndex: MemoryLayout<UInt32>.size
                )

                let geo = SCNGeometry(sources: [posSource, normSource, uvSource, colSource], elements: [element])
                let mat = SCNMaterial()
                let img = ProceduralTextures.image(forObjMatCode: batch.matCode)
                mat.lightingModel = .lambert
                mat.diffuse.contents = img
                let isClampedDecal = batch.matCode >= 12 // 12..14 wall paintings, 15 lamp glass
                mat.diffuse.wrapS = isClampedDecal ? .clamp : .repeat
                mat.diffuse.wrapT = isClampedDecal ? .clamp : .repeat
                mat.isDoubleSided = true

                let node = SCNNode(geometry: geo)
                if batch.matCode == 15 {
                    mat.emission.contents = img
                    mat.emission.intensity = 1.15
                } else if batch.matCode == 1 || batch.matCode == 3 || batch.matCode == 5 {
                    // Lift dark cellar floors, ceilings, and stone plinths/walls matching minLightFloor
                    mat.emission.contents = img
                    mat.emission.intensity = 0.24
                } else if batch.matCode == 0 {
                    mat.shaderModifiers = [.surface: Self.italyMasonrySurfaceModifier]
                } else if batch.matCode == 9 {
                    // True open gaps between wrought-iron bars rendered after opaque map & characters
                    mat.transparencyMode = .aOne
                    mat.diffuse.mipFilter = .nearest
                    mat.diffuse.minificationFilter = .nearest
                    mat.diffuse.magnificationFilter = .nearest
                    mat.writesToDepthBuffer = false
                    node.renderingOrder = 5
                }

                geo.materials = [mat]
                mapNode.addChildNode(node)
            }
            scene.rootNode.addChildNode(mapNode)
        }

        private func buildBlockMapNodes(_ blocks: [MapBlock]) {
            var grouped: [BlockTexture: [MapBlock]] = [:]
            for b in blocks {
                grouped[b.texture, default: []].append(b)
            }

            let mapNode = SCNNode()
            for (tex, group) in grouped {
                var positions: [SCNVector3] = []
                var normals: [SCNVector3] = []
                var uvs: [CGPoint] = []
                var indices: [UInt32] = []
                positions.reserveCapacity(group.count * 24)
                normals.reserveCapacity(group.count * 24)
                uvs.reserveCapacity(group.count * 24)
                indices.reserveCapacity(group.count * 36)

                for b in group {
                    let x0 = b.minX, x1 = b.maxX
                    let y0 = b.minY, y1 = b.maxY
                    let z0 = b.minZ, z1 = b.maxZ
                    let s = b.uvScale
                    let dx = max(0.05, x1 - x0) * s
                    let dy = max(0.05, y1 - y0) * s
                    let dz = max(0.05, z1 - z0) * s

                    let faces: [(
                        [SCNVector3], SCNVector3, [CGPoint]
                    )] = [
                        // Front (+Z)
                        ([SCNVector3(x0, y0, z1), SCNVector3(x1, y0, z1), SCNVector3(x1, y1, z1), SCNVector3(x0, y1, z1)],
                         SCNVector3(0, 0, 1),
                         [CGPoint(x: 0, y: CGFloat(dy)), CGPoint(x: CGFloat(dx), y: CGFloat(dy)), CGPoint(x: CGFloat(dx), y: 0), CGPoint(x: 0, y: 0)]),
                        // Back (-Z)
                        ([SCNVector3(x1, y0, z0), SCNVector3(x0, y0, z0), SCNVector3(x0, y1, z0), SCNVector3(x1, y1, z0)],
                         SCNVector3(0, 0, -1),
                         [CGPoint(x: 0, y: CGFloat(dy)), CGPoint(x: CGFloat(dx), y: CGFloat(dy)), CGPoint(x: CGFloat(dx), y: 0), CGPoint(x: 0, y: 0)]),
                        // Left (-X)
                        ([SCNVector3(x0, y0, z0), SCNVector3(x0, y0, z1), SCNVector3(x0, y1, z1), SCNVector3(x0, y1, z0)],
                         SCNVector3(-1, 0, 0),
                         [CGPoint(x: 0, y: CGFloat(dy)), CGPoint(x: CGFloat(dz), y: CGFloat(dy)), CGPoint(x: CGFloat(dz), y: 0), CGPoint(x: 0, y: 0)]),
                        // Right (+X)
                        ([SCNVector3(x1, y0, z1), SCNVector3(x1, y0, z0), SCNVector3(x1, y1, z0), SCNVector3(x1, y1, z1)],
                         SCNVector3(1, 0, 0),
                         [CGPoint(x: 0, y: CGFloat(dy)), CGPoint(x: CGFloat(dz), y: CGFloat(dy)), CGPoint(x: CGFloat(dz), y: 0), CGPoint(x: 0, y: 0)]),
                        // Top (+Y)
                        ([SCNVector3(x0, y1, z1), SCNVector3(x1, y1, z1), SCNVector3(x1, y1, z0), SCNVector3(x0, y1, z0)],
                         SCNVector3(0, 1, 0),
                         [CGPoint(x: 0, y: CGFloat(dz)), CGPoint(x: CGFloat(dx), y: CGFloat(dz)), CGPoint(x: CGFloat(dx), y: 0), CGPoint(x: 0, y: 0)]),
                        // Bottom (-Y)
                        ([SCNVector3(x0, y0, z0), SCNVector3(x1, y0, z0), SCNVector3(x1, y0, z1), SCNVector3(x0, y0, z1)],
                         SCNVector3(0, -1, 0),
                         [CGPoint(x: 0, y: CGFloat(dz)), CGPoint(x: CGFloat(dx), y: CGFloat(dz)), CGPoint(x: CGFloat(dx), y: 0), CGPoint(x: 0, y: 0)])
                    ]

                    for (verts, nrm, faceUvs) in faces {
                        let base = UInt32(positions.count)
                        for k in 0..<4 {
                            positions.append(verts[k])
                            normals.append(nrm)
                            uvs.append(faceUvs[k])
                        }
                        indices.append(contentsOf: [base, base + 1, base + 2, base, base + 2, base + 3])
                    }
                }

                guard !indices.isEmpty else { continue }
                let posSrc = SCNGeometrySource(vertices: positions)
                let nrmSrc = SCNGeometrySource(normals: normals)
                let uvSrc = SCNGeometrySource(textureCoordinates: uvs)
                let idxData = indices.withUnsafeBufferPointer { Data(buffer: $0) }
                let elem = SCNGeometryElement(
                    data: idxData,
                    primitiveType: .triangles,
                    primitiveCount: indices.count / 3,
                    bytesPerIndex: MemoryLayout<UInt32>.size
                )
                let geo = SCNGeometry(sources: [posSrc, nrmSrc, uvSrc], elements: [elem])
                let mat = SCNMaterial()
                let img = ProceduralTextures.image(forBlock: tex)
                mat.lightingModel = .lambert
                mat.diffuse.contents = img
                mat.diffuse.wrapS = .repeat
                mat.diffuse.wrapT = .repeat
                if tex == .rescuePad {
                    mat.emission.contents = img
                    mat.emission.intensity = 0.25
                }
                geo.materials = [mat]
                mapNode.addChildNode(SCNNode(geometry: geo))
            }
            scene.rootNode.addChildNode(mapNode)
        }

        // MARK: - Touch Look Gesture

        @objc func handleLookPan(_ gr: UIPanGestureRecognizer) {
            let loc = gr.location(in: gr.view)
            if gr.state == .began {
                lastLookPoint = loc
            } else if gr.state == .changed {
                let dx = Float(loc.x - lastLookPoint.x) * 0.24 * sensitivity
                let dy = Float(loc.y - lastLookPoint.y) * 0.20 * sensitivity
                lastLookPoint = loc
                let zoomFactor: Float = engine.player.scopeLevel == 2 ? 0.35 : (engine.player.scopeLevel == 1 ? 0.55 : 1.0)
                engine.addLookDelta(dxDeg: dx * zoomFactor, dyDeg: dy * zoomFactor)
            }
        }

        // MARK: - Render Loop

        func renderer(_ renderer: SCNSceneRenderer, updateAtTime time: TimeInterval) {
            let dt = lastTime == 0 ? (1.0 / 60.0) : min(0.05, max(0.001, time - lastTime))
            lastTime = time
            elapsedSec += Float(dt)

            fpsFrameCount += 1
            fpsAccumSec += dt
            if fpsAccumSec >= 0.45 {
                currentFps = max(1, Int((Double(fpsFrameCount) / fpsAccumSec).rounded()))
                fpsFrameCount = 0
                fpsAccumSec = 0
            }

            engine.step(dt: Float(dt))

            syncCameraAndPov()

            worldCursor = 0
            vmCursor = 0

            let followTarget = !engine.player.alive ? engine.currentSpectatorTarget() : nil

            for c in engine.combatants {
                if let ft = followTarget, c.id == ft.id { continue }
                charRenderer.drawCombatant(c, timeSec: elapsedSec)
            }
            for h in engine.hostages {
                charRenderer.drawHostage(h, timeSec: elapsedSec)
            }
            for ch in engine.chickens {
                drawChicken(ch)
            }
            for p in engine.pickups {
                worldPickupRenderer.drawPickup(p)
            }
            drawGrenades()
            drawTracers()
            drawHitParticles()
            drawSmokeClouds()

            if let povTarget = engine.player.alive ? engine.player : followTarget {
                viewModelRenderer.drawViewModel(player: povTarget)
            }

            finalizePoolVisibility()

            hudSyncAccum += dt
            if hudSyncAccum >= 1.0 / 30.0 {
                hudSyncAccum = 0
                let snap = engine.buildHudSnapshot(fps: currentFps)
                DispatchQueue.main.async {
                    self.onHudUpdate(snap)
                }
            }
        }

        private func syncCameraAndPov() {
            let p = engine.player
            let eyeX: Float
            let eyeY: Float
            let eyeZ: Float
            let camYawDeg: Float
            let camPitchDeg: Float
            let recoilOffset: Float
            let fov: CGFloat

            if p.alive {
                let camBobY: Float = p.onGround ? abs(sin(p.walkCycle)) * 0.026 * p.moveBlend : 0
                eyeX = p.x
                eyeY = p.visualY + (1.70 - 0.58 * p.crouchBlend) + camBobY
                eyeZ = p.z
                camYawDeg = p.yawDeg
                camPitchDeg = p.pitchDeg
                recoilOffset = p.recoilPitchOffset * 0.5

                let wType = p.activeWeapon().type
                if p.scopeLevel == 1 {
                    fov = CGFloat(wType.hasScope ? wType.scopeFov1 : 52)
                } else if p.scopeLevel == 2 {
                    fov = CGFloat(wType.hasScope ? wType.scopeFov2 : 52)
                } else {
                    fov = 72
                }
                viewModelRoot.isHidden = (p.scopeLevel > 0 && wType.hasScope)
            } else {
                eyeX = engine.spectatorCamX
                eyeY = engine.spectatorCamY
                eyeZ = engine.spectatorCamZ
                camYawDeg = engine.spectatorCamYawDeg
                camPitchDeg = engine.spectatorCamPitchDeg
                recoilOffset = 0
                fov = 76
                if let ft = engine.currentSpectatorTarget() {
                    let ftType = ft.activeWeapon().type
                    viewModelRoot.isHidden = (ft.scopeLevel > 0 && ftType.hasScope)
                } else {
                    viewModelRoot.isHidden = true
                }
            }

            cameraNode.position = SCNVector3(eyeX, eyeY, eyeZ)
            let yawRad = -camYawDeg * .pi / 180.0
            let pitchRad = -(camPitchDeg - recoilOffset) * .pi / 180.0
            cameraNode.eulerAngles = SCNVector3(pitchRad, yawRad, 0)
            cameraNode.camera?.fieldOfView = fov
        }

        // MARK: - Dynamic Entity Renderers

        private func drawChicken(_ ch: ChickenEntity) {
            let isPecking = ch.pauseSec > 0
            let walkSwing: Float = isPecking ? 0 : sin(ch.walkCycle) * 26
            let bobY: Float = isPecking ? 0 : abs(sin(ch.walkCycle)) * 0.025
            let peckAngle: Float = isPecking ? abs(sin(ch.peckPhase)) * 34 : 0

            let root = matTranslate(ch.x, ch.y + bobY, ch.z) * matRotateY(180 - ch.yawDeg)

            func drawPart(
                _ lx: Float, _ ly: Float, _ lz: Float,
                _ sx: Float, _ sy: Float, _ sz: Float,
                _ pitchDeg: Float,
                _ r: Float, _ g: Float, _ b: Float
            ) {
                var m = root * matTranslate(lx, ly, lz)
                if pitchDeg != 0 { m = m * matRotateX(pitchDeg) }
                m = m * matScale(sx, sy, sz)
                emitWorld(shape: .unitCube, modelMatrix: m, r: r, g: g, b: b, a: 1, emissive: 0.06, specular: 0.08, texKind: 0, texRaw: 0)
            }

            // Legs
            drawPart(-0.07, 0.11, 0.0, 0.035, 0.22, 0.035, walkSwing, 0.92, 0.62, 0.14)
            drawPart(0.07, 0.11, 0.0, 0.035, 0.22, 0.035, -walkSwing, 0.92, 0.62, 0.14)
            // Body & wings
            drawPart(0, 0.28, -0.02, 0.24, 0.22, 0.34, 0, 0.96, 0.95, 0.92)
            drawPart(-0.14, 0.28, -0.02, 0.05, 0.16, 0.24, 0, 0.90, 0.89, 0.85)
            drawPart(0.14, 0.28, -0.02, 0.05, 0.16, 0.24, 0, 0.90, 0.89, 0.85)
            // Tail feathers
            drawPart(0, 0.39, -0.20, 0.14, 0.14, 0.12, -24, 0.95, 0.94, 0.90)
            // Head, red comb, and orange beak
            let headY = 0.44 - (peckAngle / 34) * 0.16
            let headZ = 0.16 + (peckAngle / 34) * 0.10
            drawPart(0, headY, headZ, 0.14, 0.16, 0.15, peckAngle, 0.98, 0.97, 0.94)
            drawPart(0, headY + 0.10, headZ + 0.01, 0.04, 0.07, 0.10, peckAngle, 0.86, 0.14, 0.14)
            drawPart(0, headY - 0.01, headZ + 0.10, 0.05, 0.04, 0.09, peckAngle, 0.96, 0.58, 0.10)
        }

        private func drawGrenades() {
            for g in engine.grenades {
                let t = matTranslate(g.x, g.y, g.z)
                if g.type == .smokeGrenade {
                    let rot = simd_float4x4(simd_quatf(angle: elapsedSec * 4.2, axis: simd_normalize(SIMD3<Float>(1, 0.6, 0))))
                    let m = t * rot * matScale(0.14, 0.24, 0.14)
                    emitWorld(shape: .cylinder, modelMatrix: m, r: 0.48, g: 0.54, b: 0.60, a: 1, emissive: 0.22, specular: 0.35, texKind: 4, texRaw: WeaponTexVariant.brushedSteel.rawValue)
                } else {
                    let m = t * matScale(0.16, 0.20, 0.16)
                    emitWorld(shape: .smoothSphere, modelMatrix: m, r: 0.25, g: 0.42, b: 0.22, a: 1, emissive: 0.20, specular: 0.22, texKind: 4, texRaw: WeaponTexVariant.polymerMatte.rawValue)
                }
            }
        }

        private func drawTracers() {
            for tr in engine.tracers {
                let dx = tr.endX - tr.startX
                let dy = tr.endY - tr.startY
                let dz = tr.endZ - tr.startZ
                let len = max(0.05, sqrt(dx * dx + dy * dy + dz * dz))
                let mx = (tr.startX + tr.endX) * 0.5
                let my = (tr.startY + tr.endY) * 0.5
                let mz = (tr.startZ + tr.endZ) * 0.5
                let yawDeg = atan2(dx, dz) * (180.0 / Float.pi)
                let horiz = max(0.001, sqrt(dx * dx + dz * dz))
                let pitchDeg = -atan2(dy, horiz) * (180.0 / Float.pi)

                let m = matTranslate(mx, my, mz) * matRotateY(yawDeg) * matRotateX(pitchDeg) * matScale(0.025, 0.025, len)
                if tr.isTeamBlue {
                    emitWorld(shape: .unitCube, modelMatrix: m, r: 0.45, g: 0.88, b: 1.0, a: 1, emissive: 0.95, specular: 0, texKind: 0, texRaw: 0)
                } else {
                    emitWorld(shape: .unitCube, modelMatrix: m, r: 1.0, g: 0.82, b: 0.30, a: 1, emissive: 0.95, specular: 0, texKind: 0, texRaw: 0)
                }
            }
        }

        private func drawHitParticles() {
            for p in engine.particles {
                let m = matTranslate(p.x, p.y, p.z) * matScale(p.size, p.size, p.size)
                emitWorld(shape: .smoothSphere, modelMatrix: m, r: p.r, g: p.g, b: p.b, a: 1, emissive: 0.65, specular: 0, texKind: 0, texRaw: 0)
            }
        }

        private func drawSmokeClouds() {
            for s in engine.smokeClouds {
                let age = max(0, s.maxLifeSec - s.lifeSec)
                let expand = min(1, max(0.25, age / 1.15))
                let fade = min(1, max(0, s.lifeSec / 2.5))
                let baseAlpha = min(0.82, max(0, 0.76 * expand * fade))
                if baseAlpha <= 0.02 { continue }

                for i in 0..<5 {
                    let ang = Float(i) * 1.2566 + elapsedSec * 0.28 + Float(s.id) * 0.7
                    let dist = i == 0 ? 0 : s.radius * 0.34 * expand
                    let ox = cos(ang) * dist
                    let oz = sin(ang) * dist
                    let oy = i == 0 ? s.radius * 0.30 : s.radius * (0.26 + Float(i % 2) * 0.14)
                    let d = s.radius * (i == 0 ? 1.48 : 1.15) * expand
                    let shade: Float = 0.78 + Float(i % 3) * 0.05
                    let puffAlpha = baseAlpha * (i == 0 ? 0.92 : 0.72)

                    let m = matTranslate(s.x + ox, s.y + oy, s.z + oz) * matScale(d, d * 0.74, d)
                    emitWorld(
                        shape: .smoothSphere, modelMatrix: m,
                        r: shade, g: min(1, shade * 1.02), b: min(1, shade * 1.05), a: puffAlpha,
                        emissive: 0.12, specular: 0, texKind: 0, texRaw: 0, renderingOrder: 50
                    )
                }
            }
        }

        // MARK: - Node Pooling & Cached Geometries

        private func quantize(_ val: Float, scale: Int = 255) -> Int {
            min(scale, max(0, Int((val * Float(scale)).rounded())))
        }

        private func cachedGeometry(
            shape: DynamicMeshShape,
            r: Float, g: Float, b: Float, a: Float,
            emissive: Float, specular: Float,
            texKind: Int, texRaw: Int
        ) -> SCNGeometry {
            let matKey = MatKey(
                rQ: quantize(r, scale: 64),
                gQ: quantize(g, scale: 64),
                bQ: quantize(b, scale: 64),
                aQ: quantize(a, scale: 32),
                emissiveQ: quantize(emissive, scale: 20),
                specularQ: quantize(specular, scale: 20),
                texKind: texKind,
                texRaw: texRaw,
                doubleSided: shape.needsDoubleSided
            )
            let geoKey = GeoKey(shape: shape, mat: matKey)
            if let existing = geoCache[geoKey] {
                return existing
            }

            let material: SCNMaterial
            if let cachedMat = materialCache[matKey] {
                material = cachedMat
            } else {
                let m = SCNMaterial()
                let rf = CGFloat(matKey.rQ) / 64.0
                let gf = CGFloat(matKey.gQ) / 64.0
                let bf = CGFloat(matKey.bQ) / 64.0
                let af = CGFloat(matKey.aQ) / 32.0
                let em = CGFloat(matKey.emissiveQ) / 20.0
                let sp = CGFloat(matKey.specularQ) / 20.0

                let resolvedImg: UIImage?
                switch texKind {
                case 1: resolvedImg = FaceVariant(rawValue: texRaw).map { ProceduralTextures.image(forFace: $0) }
                case 2: resolvedImg = HairVariant(rawValue: texRaw).map { ProceduralTextures.image(forHair: $0) }
                case 3: resolvedImg = BodyVariant(rawValue: texRaw).map { ProceduralTextures.image(forBody: $0) }
                case 4: resolvedImg = WeaponTexVariant(rawValue: texRaw).map { ProceduralTextures.image(forWeapon: $0) }
                default: resolvedImg = nil
                }

                let tint = UIColor(red: rf, green: gf, blue: bf, alpha: 1.0)
                if em >= 0.85 {
                    m.lightingModel = .constant
                    m.diffuse.contents = tint
                    m.emission.contents = tint
                    m.emission.intensity = 1.0
                } else {
                    m.lightingModel = .blinn
                    if let img = resolvedImg {
                        m.diffuse.contents = img
                        m.diffuse.wrapS = .repeat
                        m.diffuse.wrapT = .repeat
                        m.multiply.contents = tint
                    } else {
                        m.diffuse.contents = tint
                    }
                    if em > 0.005 {
                        m.emission.contents = tint
                        m.emission.intensity = em
                    }
                    if sp > 0.005 {
                        m.specular.contents = UIColor(white: min(1.0, sp * 1.15), alpha: 1.0)
                        m.shininess = 0.36
                    } else {
                        m.specular.contents = UIColor(white: 0.04, alpha: 1.0)
                        m.shininess = 0.08
                    }
                }

                if af < 0.99 {
                    m.transparency = af
                    m.writesToDepthBuffer = false
                    m.blendMode = .alpha
                }
                m.isDoubleSided = matKey.doubleSided
                materialCache[matKey] = m
                material = m
            }

            let baseGeo = DynamicMeshPrimitives.geometry(for: shape)
            let geo = (baseGeo.copy() as? SCNGeometry) ?? baseGeo
            geo.materials = [material]
            geoCache[geoKey] = geo
            return geo
        }

        private func emitWorld(
            shape: DynamicMeshShape,
            modelMatrix: simd_float4x4,
            r: Float, g: Float, b: Float, a: Float,
            emissive: Float, specular: Float,
            texKind: Int, texRaw: Int,
            renderingOrder: Int = 0
        ) {
            let node: SCNNode
            if worldCursor < worldPool.count {
                node = worldPool[worldCursor]
            } else {
                node = SCNNode()
                worldPool.append(node)
                worldDynamicRoot.addChildNode(node)
            }
            worldCursor += 1
            node.geometry = cachedGeometry(
                shape: shape, r: r, g: g, b: b, a: a,
                emissive: emissive, specular: specular,
                texKind: texKind, texRaw: texRaw
            )
            node.simdTransform = modelMatrix
            node.renderingOrder = renderingOrder
            node.isHidden = false
        }

        private func emitViewModel(
            shape: DynamicMeshShape,
            modelMatrix: simd_float4x4,
            r: Float, g: Float, b: Float, a: Float,
            emissive: Float, specular: Float,
            texKind: Int, texRaw: Int
        ) {
            let node: SCNNode
            if vmCursor < vmPool.count {
                node = vmPool[vmCursor]
            } else {
                node = SCNNode()
                vmPool.append(node)
                viewModelRoot.addChildNode(node)
            }
            vmCursor += 1
            node.geometry = cachedGeometry(
                shape: shape, r: r, g: g, b: b, a: a,
                emissive: emissive, specular: specular,
                texKind: texKind, texRaw: texRaw
            )
            node.simdTransform = modelMatrix
            node.renderingOrder = 100
            node.isHidden = false
        }

        private func finalizePoolVisibility() {
            if worldCursor < worldPool.count {
                for i in worldCursor..<worldPool.count {
                    worldPool[i].isHidden = true
                }
            }
            if vmCursor < vmPool.count {
                for i in vmCursor..<vmPool.count {
                    vmPool[i].isHidden = true
                }
            }
        }

        // MARK: - CS 1.6 Masonry Wainscot + Cornice Shader Modifier

        private static let italyMasonrySurfaceModifier = """
        vec3 wp = (u_inverseViewTransform * vec4(_surface.position, 1.0)).xyz;
        vec3 wn = normalize((u_inverseViewTransform * vec4(_surface.normal, 0.0)).xyz);
        if (abs(wn.y) < 0.35) {
            float baseY = -999.0;
            if (wp.y >= -0.25 && wp.y <= 0.72 &&
                wp.x >= -24.5 && wp.x <= -3.5 && wp.z >= 27.5) {
                baseY = 0.0;
            } else if (wp.y >= 1.78 && wp.y <= 2.75 && (
                (wp.x >= -28.5 && wp.x <= 28.5 && wp.z >= -29.0 && wp.z <= 21.0) ||
                (wp.x >= -28.5 && wp.x <= 14.5 && wp.z >= -60.5 && wp.z < -29.0) ||
                (wp.x >= -28.5 && wp.x <= -3.5 && wp.z > 21.0 && wp.z <= 32.5) ||
                (wp.x >= -28.5 && wp.x <= -19.5 && wp.z > 32.5 && wp.z <= 53.0) ||
                (wp.x >= -36.5 && wp.x < -28.5 && wp.z >= -52.5 && wp.z <= -3.0)
            )) {
                baseY = 2.03;
            } else if (wp.y >= 5.85 && wp.y <= 6.82 && (
                (wp.x >= -24.5 && wp.x <= 28.5 && wp.z >= -68.0 && wp.z <= -44.0) ||
                (wp.x >= -40.5 && wp.x <= -3.5 && wp.z > -44.0 && wp.z <= -3.5) ||
                (wp.x >= 1.5 && wp.x <= 24.5 && wp.z >= -10.0 && wp.z <= 4.5)
            )) {
                baseY = 6.10;
            }
            if (baseY > -100.0) {
                vec3 baseWall = _surface.diffuse.rgb;
                float h = wp.y - baseY;
                if (h >= -0.25 && h <= 0.62) {
                    float rowF = h * 4.8;
                    float row = floor(rowF);
                    float rowFrac = fract(rowF);
                    float rowSeed = fract(sin(row * 91.73) * 43758.5453);
                    float widthScale = 1.15 + rowSeed * 0.75;
                    float uCoord = _surface.diffuseTexcoord.x * widthScale + rowSeed * 3.7;
                    float edgeWobble = (fract(sin(uCoord * 7.3 + row * 19.1) * 43758.5453) - 0.5) * 0.08;
                    float by = clamp(rowFrac + edgeWobble, 0.0, 1.0);
                    float col = floor(uCoord);
                    float seamJitter = (fract(sin((col + row * 17.0) * 12.9898) * 43758.5453) - 0.5) * 0.14;
                    float bx = fract(uCoord + seamJitter);
                    float mortarX = smoothstep(0.03, 0.09, bx) * smoothstep(0.03, 0.09, 1.0 - bx);
                    float mortarY = smoothstep(0.05, 0.13, by) * smoothstep(0.05, 0.13, 1.0 - by);
                    float mortar = mortarX * mortarY;
                    float tone = fract(sin(dot(vec2(col, row), vec2(12.9898, 78.233))) * 43758.5453);
                    vec3 stoneCol = vec3(0.75, 0.72, 0.67);
                    if (tone < 0.22) stoneCol = vec3(0.51, 0.49, 0.45);
                    else if (tone < 0.45) stoneCol = vec3(0.59, 0.57, 0.52);
                    else if (tone < 0.68) stoneCol = vec3(0.66, 0.64, 0.59);
                    else if (tone < 0.86) stoneCol = vec3(0.71, 0.66, 0.60);
                    stoneCol *= mix(vec3(1.0), clamp(baseWall * 1.12, vec3(0.80), vec3(1.08)), 0.30);
                    float topHi = smoothstep(0.72, 0.92, by) * 0.08;
                    float botSh = (1.0 - smoothstep(0.08, 0.28, by)) * 0.11;
                    float grain = (fract(sin(dot(vec2(uCoord * 9.0, h * 21.0), vec2(41.13, 289.7))) * 43758.5453) - 0.5) * 0.06;
                    stoneCol = clamp(stoneCol + vec3(topHi - botSh + grain), 0.0, 1.0);
                    vec3 mortarCol = vec3(0.32, 0.30, 0.27);
                    _surface.diffuse.rgb = mix(mortarCol, stoneCol, mortar);
                } else if (h > 0.62 && h <= 0.68) {
                    vec3 capCol = (h <= 0.65) ? vec3(0.82, 0.80, 0.76) : vec3(0.90, 0.88, 0.84);
                    _surface.diffuse.rgb = capCol * mix(vec3(1.0), clamp(baseWall * 1.10, vec3(0.84), vec3(1.06)), 0.22);
                }
            }
        }
        """
    }
}
