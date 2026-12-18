import SceneKit
import SwiftUI
import UIKit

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
            red: CGFloat(engine.mapData.skyTopColor[0]),
            green: CGFloat(engine.mapData.skyTopColor[1]),
            blue: CGFloat(engine.mapData.skyTopColor[2]),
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

    final class Coordinator: NSObject, SCNSceneRendererDelegate {
        let engine: GameEngine
        var sensitivity: Float
        let onHudUpdate: (HudSnapshot) -> Void

        let scene = SCNScene()
        let cameraNode = SCNNode()
        private let viewModelRoot = SCNNode()
        private var combatantNodes: [Int: SCNNode] = [:]
        private var hostageNodes: [Int: SCNNode] = [:]
        private var chickenNodes: [Int: SCNNode] = [:]
        private var pickupNodes: [Int: SCNNode] = [:]
        private var grenadeNodes: [Int: SCNNode] = [:]
        private var smokeNodes: [Int: SCNNode] = [:]
        private var tracerRoot = SCNNode()

        private var lastTime: TimeInterval = 0
        private var hudSyncAccum: TimeInterval = 0
        private var lastLookPoint: CGPoint = .zero
        private var currentViewWeapon: WeaponType? = nil

        init(engine: GameEngine, sensitivity: Float, onHudUpdate: @escaping (HudSnapshot) -> Void) {
            self.engine = engine
            self.sensitivity = sensitivity
            self.onHudUpdate = onHudUpdate
            super.init()
            setupScene()
        }

        private func setupScene() {
            let map = engine.mapData
            scene.background.contents = UIColor(red: CGFloat(map.skyTopColor[0]), green: CGFloat(map.skyTopColor[1]), blue: CGFloat(map.skyTopColor[2]), alpha: 1)
            scene.fogColor = UIColor(red: CGFloat(map.fogColor[0]), green: CGFloat(map.fogColor[1]), blue: CGFloat(map.fogColor[2]), alpha: 1)
            scene.fogStartDistance = 24
            scene.fogEndDistance = CGFloat(1.0 / max(0.004, map.fogDensity)) * 0.95

            // Ambient + Sunlight matching Android HemisphereLight + DirectionalLight
            let ambient = SCNNode()
            ambient.light = SCNLight()
            ambient.light?.type = .ambient
            ambient.light?.color = UIColor(red: 0.92, green: 0.88, blue: 0.80, alpha: 1)
            ambient.light?.intensity = 680
            scene.rootNode.addChildNode(ambient)

            let sun = SCNNode()
            sun.light = SCNLight()
            sun.light?.type = .directional
            sun.light?.color = UIColor(red: 1.0, green: 0.90, blue: 0.74, alpha: 1)
            sun.light?.intensity = 950
            sun.eulerAngles = SCNVector3(-Float.pi * 0.34, Float.pi * 0.25, 0)
            scene.rootNode.addChildNode(sun)

            let cam = SCNCamera()
            cam.zNear = 0.06
            cam.zFar = 220
            cam.fieldOfView = 74
            cameraNode.camera = cam
            cameraNode.addChildNode(viewModelRoot)
            scene.rootNode.addChildNode(cameraNode)
            scene.rootNode.addChildNode(tracerRoot)

            if let obj = map.objMesh {
                buildObjMapNodes(obj)
            } else {
                buildBlockMapNodes(map.blocks)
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
                let element = SCNGeometryElement(data: idxData, primitiveType: .triangles, primitiveCount: batch.indices.count / 3, bytesPerIndex: MemoryLayout<UInt32>.size)

                let geo = SCNGeometry(sources: [posSource, normSource, uvSource, colSource], elements: [element])
                let mat = SCNMaterial()
                let img = ProceduralTextures.image(forObjMatCode: batch.matCode)
                mat.diffuse.contents = img
                mat.diffuse.wrapS = batch.matCode == 15 ? .clamp : .repeat
                mat.diffuse.wrapT = batch.matCode == 15 ? .clamp : .repeat
                mat.isDoubleSided = true
                if batch.matCode == 15 {
                    mat.emission.contents = img
                    mat.emission.intensity = 1.15
                }
                geo.materials = [mat]

                let node = SCNNode(geometry: geo)
                mapNode.addChildNode(node)
            }
            scene.rootNode.addChildNode(mapNode)
        }

        private func buildBlockMapNodes(_ blocks: [MapBlock]) {
            for b in blocks {
                let w = CGFloat(max(0.05, b.maxX - b.minX))
                let h = CGFloat(max(0.05, b.maxY - b.minY))
                let d = CGFloat(max(0.05, b.maxZ - b.minZ))
                let box = SCNBox(width: w, height: h, length: d, chamferRadius: 0)
                let mat = SCNMaterial()
                mat.diffuse.contents = ProceduralTextures.image(forBlock: b.texture)
                mat.diffuse.wrapS = .repeat
                mat.diffuse.wrapT = .repeat
                box.materials = [mat]
                let node = SCNNode(geometry: box)
                node.position = SCNVector3((b.minX + b.maxX) * 0.5, (b.minY + b.maxY) * 0.5, (b.minZ + b.maxZ) * 0.5)
                scene.rootNode.addChildNode(node)
            }
        }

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

        func renderer(_ renderer: SCNSceneRenderer, updateAtTime time: TimeInterval) {
            let dt = lastTime == 0 ? (1.0 / 60.0) : min(0.05, max(0.001, time - lastTime))
            lastTime = time

            engine.step(dt: Float(dt))
            syncCameraAndViewModel()
            syncCombatants()
            syncHostagesAndChickens()
            syncPickupsGrenadesSmokeTracers()

            hudSyncAccum += dt
            if hudSyncAccum >= 1.0 / 24.0 {
                hudSyncAccum = 0
                let snap = engine.buildHudSnapshot()
                DispatchQueue.main.async {
                    self.onHudUpdate(snap)
                }
            }
        }

        private func syncCameraAndViewModel() {
            let p = engine.player
            cameraNode.position = SCNVector3(p.x, p.y + p.eyeHeight(), p.z)
            let yawRad = -p.yawDeg * .pi / 180.0
            let pitchRad = -(p.pitchDeg - p.recoilPitchOffset) * .pi / 180.0
            cameraNode.eulerAngles = SCNVector3(pitchRad, yawRad, 0)

            let spec = p.activeWeapon().type.spec
            let fov: CGFloat
            if p.scopeLevel == 1 && spec.hasScope { fov = CGFloat(spec.scopeFov1) }
            else if p.scopeLevel == 2 && spec.hasScope { fov = CGFloat(spec.scopeFov2) }
            else { fov = 74 }
            cameraNode.camera?.fieldOfView = fov

            let hideVm = (p.scopeLevel > 0 && (p.activeWeapon().type == .awp || p.activeWeapon().type == .scout)) || !p.alive
            viewModelRoot.isHidden = hideVm
            let wType = p.activeWeapon().type
            if currentViewWeapon != wType {
                currentViewWeapon = wType
                rebuildViewModel(wType)
            }
            let bob = sin(p.walkCycle) * 0.012 * p.moveBlend
            let recoilZ = p.muzzleFlashTimer * 0.45
            viewModelRoot.position = SCNVector3(0.18, -0.17 + bob, -0.34 + recoilZ)
        }

        private func rebuildViewModel(_ wt: WeaponType) {
            viewModelRoot.childNodes.forEach { $0.removeFromParentNode() }
            if wt == .knife {
                let blade = SCNBox(width: 0.016, height: 0.04, length: 0.22, chamferRadius: 0.004)
                blade.firstMaterial?.diffuse.contents = UIColor.lightGray
                let n = SCNNode(geometry: blade)
                n.position = SCNVector3(0, 0.02, -0.08)
                viewModelRoot.addChildNode(n)
                return
            }
            let isRifle = wt.spec.slot == .primary
            let body = SCNBox(width: 0.045, height: 0.07, length: isRifle ? 0.36 : 0.18, chamferRadius: 0.006)
            body.firstMaterial?.diffuse.contents = UIColor(white: 0.22, alpha: 1)
            let bodyNode = SCNNode(geometry: body)
            viewModelRoot.addChildNode(bodyNode)

            let barrel = SCNBox(width: 0.02, height: 0.02, length: isRifle ? 0.28 : 0.10, chamferRadius: 0.004)
            barrel.firstMaterial?.diffuse.contents = UIColor(white: 0.12, alpha: 1)
            let barrelNode = SCNNode(geometry: barrel)
            barrelNode.position = SCNVector3(0, 0.022, isRifle ? -0.25 : -0.11)
            viewModelRoot.addChildNode(barrelNode)

            if wt == .ak47 || wt == .m3Shotgun {
                let wood = SCNBox(width: 0.048, height: 0.055, length: 0.16, chamferRadius: 0.005)
                wood.firstMaterial?.diffuse.contents = UIColor(red: 0.54, green: 0.31, blue: 0.15, alpha: 1)
                let wn = SCNNode(geometry: wood)
                wn.position = SCNVector3(0, -0.005, 0.08)
                viewModelRoot.addChildNode(wn)
            }
        }

        private func syncCombatants() {
            for c in engine.combatants {
                if c.isPlayer { continue }
                let node = combatantNodes[c.id] ?? {
                    let n = makeCharacterNode(team: c.team)
                    combatantNodes[c.id] = n
                    scene.rootNode.addChildNode(n)
                    return n
                }()
                node.isHidden = !c.alive && c.deathElapsedSec > 4.0
                node.position = SCNVector3(c.x, c.y, c.z)
                node.eulerAngles = c.alive ? SCNVector3(0, -c.bodyYawDeg * .pi / 180.0, 0) : SCNVector3(Float.pi * 0.48, -c.bodyYawDeg * .pi / 180.0, 0)
                node.scale = SCNVector3(1, c.crouching ? 0.72 : 1.0, 1)
            }
        }

        private func makeCharacterNode(team: Team) -> SCNNode {
            let root = SCNNode()
            let suitColor = team == .counterTerrorist ? UIColor(red: 0.18, green: 0.32, blue: 0.56, alpha: 1) : UIColor(red: 0.58, green: 0.24, blue: 0.18, alpha: 1)
            let torso = SCNBox(width: 0.46, height: 0.72, length: 0.28, chamferRadius: 0.04)
            torso.firstMaterial?.diffuse.contents = suitColor
            let tn = SCNNode(geometry: torso)
            tn.position = SCNVector3(0, 1.15, 0)
            root.addChildNode(tn)

            let legs = SCNBox(width: 0.40, height: 0.78, length: 0.24, chamferRadius: 0.03)
            legs.firstMaterial?.diffuse.contents = UIColor(white: 0.20, alpha: 1)
            let ln = SCNNode(geometry: legs)
            ln.position = SCNVector3(0, 0.40, 0)
            root.addChildNode(ln)

            let head = SCNSphere(radius: 0.16)
            head.firstMaterial?.diffuse.contents = UIColor(red: 0.90, green: 0.74, blue: 0.62, alpha: 1)
            let hn = SCNNode(geometry: head)
            hn.position = SCNVector3(0, 1.66, 0)
            root.addChildNode(hn)
            return root
        }

        private func syncHostagesAndChickens() {
            for h in engine.hostages {
                let node = hostageNodes[h.id] ?? {
                    let n = SCNNode()
                    let body = SCNBox(width: 0.42, height: 1.35, length: 0.26, chamferRadius: 0.04)
                    body.firstMaterial?.diffuse.contents = UIColor(red: 0.88, green: 0.58, blue: 0.18, alpha: 1)
                    let bn = SCNNode(geometry: body); bn.position = SCNVector3(0, 0.75, 0); n.addChildNode(bn)
                    let head = SCNSphere(radius: 0.15)
                    head.firstMaterial?.diffuse.contents = UIColor(red: 0.92, green: 0.78, blue: 0.66, alpha: 1)
                    let hn = SCNNode(geometry: head); hn.position = SCNVector3(0, 1.56, 0); n.addChildNode(hn)
                    hostageNodes[h.id] = n
                    scene.rootNode.addChildNode(n)
                    return n
                }()
                node.isHidden = !h.alive || h.rescued
                node.position = SCNVector3(h.x, h.y, h.z)
                node.eulerAngles = SCNVector3(0, -h.yawDeg * .pi / 180.0, 0)
            }

            for ch in engine.chickens {
                let node = chickenNodes[ch.id] ?? {
                    let n = SCNNode()
                    let box = SCNBox(width: 0.24, height: 0.22, length: 0.30, chamferRadius: 0.05)
                    box.firstMaterial?.diffuse.contents = UIColor.white
                    let bn = SCNNode(geometry: box); bn.position = SCNVector3(0, 0.14, 0); n.addChildNode(bn)
                    chickenNodes[ch.id] = n
                    scene.rootNode.addChildNode(n)
                    return n
                }()
                node.position = SCNVector3(ch.x, ch.y, ch.z)
                node.eulerAngles = SCNVector3(0, -ch.yawDeg * .pi / 180.0, 0)
            }
        }

        private func syncPickupsGrenadesSmokeTracers() {
            for p in engine.pickups {
                let node = pickupNodes[p.id] ?? {
                    let box = SCNBox(width: 0.45, height: 0.25, length: 0.45, chamferRadius: 0.04)
                    let color: UIColor = p.kind == .medkit ? .systemRed : (p.kind == .armor ? .systemBlue : .systemYellow)
                    box.firstMaterial?.diffuse.contents = color
                    let n = SCNNode(geometry: box)
                    pickupNodes[p.id] = n
                    scene.rootNode.addChildNode(n)
                    return n
                }()
                node.isHidden = p.cooldownSec > 0
                node.position = SCNVector3(p.x, p.y + 0.25, p.z)
                node.eulerAngles.y += 0.03
            }

            let activeGrenIds = Set(engine.grenades.map(\.id))
            for (gid, n) in grenadeNodes where !activeGrenIds.contains(gid) {
                n.removeFromParentNode(); grenadeNodes.removeValue(forKey: gid)
            }
            for g in engine.grenades {
                let n = grenadeNodes[g.id] ?? {
                    let s = SCNSphere(radius: 0.10)
                    s.firstMaterial?.diffuse.contents = g.type == .heGrenade ? UIColor.systemGreen : UIColor.darkGray
                    let node = SCNNode(geometry: s)
                    grenadeNodes[g.id] = node
                    scene.rootNode.addChildNode(node)
                    return node
                }()
                n.position = SCNVector3(g.x, g.y, g.z)
            }

            let activeSmokeIds = Set(engine.smokeClouds.map(\.id))
            for (sid, n) in smokeNodes where !activeSmokeIds.contains(sid) {
                n.removeFromParentNode(); smokeNodes.removeValue(forKey: sid)
            }
            for s in engine.smokeClouds {
                let n = smokeNodes[s.id] ?? {
                    let sph = SCNSphere(radius: CGFloat(s.radius))
                    sph.firstMaterial?.diffuse.contents = UIColor(white: 0.85, alpha: 0.62)
                    let node = SCNNode(geometry: sph)
                    smokeNodes[s.id] = node
                    scene.rootNode.addChildNode(node)
                    return node
                }()
                n.position = SCNVector3(s.x, s.y + 1.2, s.z)
                n.opacity = CGFloat(min(1, s.lifeSec / 2.5))
            }

            tracerRoot.childNodes.forEach { $0.removeFromParentNode() }
            for tr in engine.tracers {
                let dx = tr.endX - tr.startX, dy = tr.endY - tr.startY, dz = tr.endZ - tr.startZ
                let len = sqrt(dx * dx + dy * dy + dz * dz)
                if len < 0.2 { continue }
                let beam = SCNCylinder(radius: 0.015, height: CGFloat(len))
                beam.firstMaterial?.diffuse.contents = tr.isTeamBlue ? UIColor.cyan : UIColor.orange
                beam.firstMaterial?.emission.contents = tr.isTeamBlue ? UIColor.cyan : UIColor.orange
                let n = SCNNode(geometry: beam)
                n.position = SCNVector3((tr.startX + tr.endX) * 0.5, (tr.startY + tr.endY) * 0.5, (tr.startZ + tr.endZ) * 0.5)
                n.look(at: SCNVector3(tr.endX, tr.endY, tr.endZ), up: SCNVector3(0, 1, 0), localFront: SCNVector3(0, 1, 0))
                tracerRoot.addChildNode(n)
            }
        }
    }
}
