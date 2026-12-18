import Foundation
import simd

final class WorldPickupRenderer {
    private let ctx: ViewModelDrawContext

    init(drawMeshFn: @escaping ViewModelDrawFn) {
        self.ctx = ViewModelDrawContext(drawMeshFn: drawMeshFn)
    }

    func drawPickup(_ p: PickupEntity) {
        guard p.cooldownSec <= 0 else { return }
        switch p.kind {
        case .medkit: drawMedkitOnGround(p)
        case .armor: drawArmorOnGround(p)
        case .weapon:
            guard let wt = p.weaponType else { return }
            drawWeaponOnGround(p, wt)
        }
    }

    private func drawMedkitOnGround(_ p: PickupEntity) {
        ctx.rootMat = matTranslate(p.x, p.y, p.z) * matRotateY(180 - (p.yawDeg + Float((p.id % 5) * 18)))

        ctx.drawPart(.beveledBox, 0, 0.085, 0, 0.42, 0.16, 0.30, 0.80, 0.81, 0.78, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawPart(.unitCube, 0, 0.125, 0, 0.428, 0.016, 0.308, 0.22, 0.24, 0.26, specular: 0.30, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.085, 0.168, 0.14, 0.036, 0.032, 0.14, 0.15, 0.17, specular: 0.28, weaponTex: .polymerMatte)
        ctx.drawPart(.unitCube, -0.12, 0.10, 0.154, 0.042, 0.055, 0.018, 0.38, 0.40, 0.44, specular: 0.55)
        ctx.drawPart(.unitCube, 0.12, 0.10, 0.154, 0.042, 0.055, 0.018, 0.38, 0.40, 0.44, specular: 0.55)
        ctx.drawPart(.unitCube, 0, 0.168, 0, 0.15, 0.010, 0.052, 0.72, 0.11, 0.11, specular: 0.16, weaponTex: nil)
        ctx.drawPart(.unitCube, 0, 0.168, 0, 0.052, 0.010, 0.15, 0.72, 0.11, 0.11, specular: 0.16, weaponTex: nil)
    }

    private func drawArmorOnGround(_ p: PickupEntity) {
        ctx.rootMat = matTranslate(p.x, p.y, p.z) * matRotateY(180 - (p.yawDeg + Float((p.id % 6) * 22)))

        ctx.drawPart(.beveledBox, -0.06, 0.075, 0, 0.40, 0.13, 0.44, 0.16, 0.20, 0.26, specular: 0.14, weaponTex: nil, bodyTex: .tacticalWeave)
        ctx.drawPart(.beveledBox, -0.06, 0.142, 0.02, 0.27, 0.032, 0.28, 0.12, 0.15, 0.20, specular: 0.22, weaponTex: .polymerMatte)
        for i in -1...1 {
            ctx.drawPart(.beveledBox, -0.06 + Float(i) * 0.092, 0.156, 0.13, 0.072, 0.036, 0.085, 0.13, 0.16, 0.20, specular: 0.16, weaponTex: nil, bodyTex: .matteLeather)
        }
        ctx.drawPart(.beveledBox, -0.17, 0.095, -0.23, 0.075, 0.065, 0.12, 0.14, 0.17, 0.22, specular: 0.14, weaponTex: nil, bodyTex: .tacticalWeave)
        ctx.drawPart(.beveledBox, 0.05, 0.095, -0.23, 0.075, 0.065, 0.12, 0.14, 0.17, 0.22, specular: 0.14, weaponTex: nil, bodyTex: .tacticalWeave)

        ctx.drawPart(.headSphere, 0.25, 0.115, 0.04, 0.25, 0.21, 0.28, 0.15, 0.19, 0.25, specular: 0.26, weaponTex: .polymerMatte)
        ctx.drawPart(.cylinder, 0.25, 0.042, 0.04, 0.265, 0.045, 0.295, 0.12, 0.15, 0.20, specular: 0.24, weaponTex: .polymerMatte)
    }

    private func drawWeaponOnGround(_ p: PickupEntity, _ wt: WeaponType) {
        ctx.rootMat = matTranslate(p.x, p.y + 0.036, p.z) * matRotateY(180 - p.yawDeg)
        if wt == .elites {
            ctx.rootMat = ctx.rootMat * matScale(1.25, 1.25, 1.25)
            drawGroundElites()
            return
        }
        ctx.rootMat = ctx.rootMat * matRotateZ(86) * matScale(1.32, 1.32, 1.32)

        switch wt {
        case .glock18, .usp45, .p228, .deagle, .fiveSeven:
            drawGroundPistol(wt, silenced: p.silenced)
        case .m3Shotgun: drawGroundM3()
        case .xm1014: drawGroundXm1014()
        case .tmp: drawGroundTmp()
        case .mac10: drawGroundMac10()
        case .mp5Navy: drawGroundMp5()
        case .ump45: drawGroundUmp45()
        case .p90: drawGroundP90()
        case .galil: drawGroundGalil()
        case .famas: drawGroundFamas()
        case .ak47: drawGroundAk47()
        case .m4a1: drawGroundM4A1(silenced: p.silenced)
        case .sg552: drawGroundSg552()
        case .aug: drawGroundAug()
        case .scout: drawGroundScout()
        case .awp: drawGroundAwp()
        case .m249: drawGroundM249()
        case .knife:
            ctx.drawPart(.knifeBlade, 0, 0.01, -0.10, 0.012, 0.04, 0.20, 0.80, 0.84, 0.88, specular: 0.78, weaponTex: .brushedSteel)
            ctx.drawCylinderZ(0, 0, 0.05, 0.028, 0.11, 0.14, 0.16, 0.18, specular: 0.20, weaponTex: .polymerMatte)
        case .heGrenade:
            ctx.drawPart(.smoothSphere, 0, 0.02, 0, 0.08, 0.10, 0.08, 0.24, 0.36, 0.20, specular: 0.25, weaponTex: .polymerMatte)
        case .smokeGrenade:
            ctx.drawCylinderZ(0, 0.02, 0, 0.068, 0.13, 0.46, 0.51, 0.56, specular: 0.42, weaponTex: .brushedSteel)
        case .elites:
            break
        }
    }

    private func drawGroundElites() {
        let saved = ctx.rootMat
        for idx in 0...1 {
            let offX: Float = idx == 0 ? -0.11 : 0.11
            let offZ: Float = idx == 0 ? -0.04 : 0.05
            let yaw: Float = idx == 0 ? -16 : 22
            ctx.rootMat = saved * matTranslate(offX, 0, offZ) * matRotateY(yaw) * matRotateZ(86)
            ctx.drawPart(.beveledBox, 0, -0.008, -0.02, 0.032, 0.020, 0.21, 0.16, 0.18, 0.21, specular: 0.40)
            ctx.drawPart(.beveledBox, 0, -0.052, 0.05, 0.030, 0.084, 0.044, 0.12, 0.13, 0.15, rx: -17, specular: 0.18, weaponTex: .polymerMatte)
            ctx.drawPart(.beveledBox, 0, 0.014, -0.02, 0.034, 0.026, 0.22, 0.21, 0.24, 0.28, specular: 0.62, weaponTex: .gunmetal)
            ctx.drawCylinderZ(0, 0.016, -0.09, 0.017, 0.12, 0.72, 0.76, 0.82, specular: 0.78, weaponTex: .brushedSteel)
        }
    }

    private func drawGroundPistol(_ wt: WeaponType, silenced: Bool) {
        let isDeagle = wt == .deagle
        let isFiveSeven = wt == .fiveSeven
        let len: Float = isDeagle ? 0.27 : 0.23
        let w: Float = isDeagle ? 0.042 : 0.034
        let h: Float = isDeagle ? 0.036 : 0.028
        let (sr, sg, sb): (Float, Float, Float)
        if isDeagle { (sr, sg, sb) = (0.76, 0.79, 0.84) }
        else if isFiveSeven { (sr, sg, sb) = (0.32, 0.35, 0.39) }
        else if wt == .p228 { (sr, sg, sb) = (0.24, 0.26, 0.30) }
        else { (sr, sg, sb) = (0.17, 0.19, 0.22) }

        let tex: WeaponTexVariant = isDeagle ? .brushedSteel : .gunmetal
        ctx.drawPart(.beveledBox, 0, -0.008, -0.02, w * 0.94, 0.022, len * 0.92, isDeagle ? 0.62 : 0.12, isDeagle ? 0.65 : 0.13, isDeagle ? 0.70 : 0.15, specular: 0.28, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.056, 0.05, w * 0.90, 0.088, 0.046, 0.12, 0.13, 0.15, rx: -17, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.016, -0.02, w, h, len, sr, sg, sb, specular: 0.56, weaponTex: tex)
        if wt == .usp45 && silenced {
            ctx.drawCylinderZ(0, 0.014, -0.21, 0.034, 0.165, 0.10, 0.11, 0.13, specular: 0.38, weaponTex: .polymerMatte)
        }
    }

    private func drawGroundM3() {
        ctx.drawPart(.beveledBox, 0, -0.020, 0.20, 0.036, 0.062, 0.20, 0.13, 0.14, 0.16, rx: 8, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.11, 0.030, 0.084, 0.044, 0.12, 0.13, 0.15, rx: -22, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, 0.01, 0.044, 0.064, 0.24, 0.18, 0.20, 0.23, specular: 0.45)
        ctx.drawCylinderZ(0, 0.020, -0.34, 0.024, 0.48, 0.20, 0.22, 0.25, specular: 0.52)
        ctx.drawCylinderZ(0, -0.006, -0.30, 0.022, 0.40, 0.17, 0.19, 0.22, specular: 0.46)
        ctx.drawPart(.beveledBox, 0, -0.010, -0.24, 0.044, 0.042, 0.16, 0.13, 0.14, 0.16, specular: 0.18, weaponTex: .polymerMatte)
    }

    private func drawGroundXm1014() {
        ctx.drawPart(.beveledBox, 0, -0.018, 0.20, 0.036, 0.056, 0.20, 0.14, 0.15, 0.17, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.11, 0.030, 0.088, 0.042, 0.12, 0.13, 0.15, rx: -20, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, 0, 0.046, 0.066, 0.25, 0.16, 0.18, 0.21, specular: 0.42)
        ctx.drawCylinderZ(0, 0.020, -0.33, 0.024, 0.44, 0.19, 0.21, 0.24, specular: 0.52)
        ctx.drawPart(.beveledBox, 0, -0.006, -0.22, 0.044, 0.044, 0.19, 0.14, 0.15, 0.17, specular: 0.20, weaponTex: .polymerMatte)
    }

    private func drawGroundTmp() {
        ctx.drawPart(.beveledBox, 0, 0.006, 0, 0.042, 0.052, 0.21, 0.18, 0.20, 0.19, specular: 0.24, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.062, 0.05, 0.030, 0.088, 0.042, 0.13, 0.14, 0.15, rx: -14, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.060, -0.09, 0.028, 0.066, 0.032, 0.13, 0.14, 0.15, rx: 12, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.008, -0.22, 0.042, 0.24, 0.12, 0.13, 0.15, specular: 0.42, weaponTex: .polymerMatte)
    }

    private func drawGroundMac10() {
        ctx.drawPart(.beveledBox, 0, 0.008, 0, 0.046, 0.056, 0.22, 0.18, 0.20, 0.23, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, -0.066, 0.02, 0.032, 0.086, 0.044, 0.13, 0.14, 0.16, rx: -8, specular: 0.24)
        ctx.drawPart(.beveledBox, 0, -0.145, 0.03, 0.024, 0.105, 0.036, 0.16, 0.18, 0.21, rx: -8, specular: 0.46)
        ctx.drawCylinderZ(0, 0.006, -0.19, 0.030, 0.15, 0.20, 0.22, 0.26, specular: 0.56)
    }

    private func drawGroundMp5() {
        ctx.drawPart(.beveledBox, 0, 0.008, 0.02, 0.042, 0.046, 0.25, 0.15, 0.17, 0.20, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, 0.004, 0.21, 0.030, 0.050, 0.14, 0.14, 0.15, 0.17, specular: 0.24)
        ctx.drawPart(.beveledBox, 0, -0.066, 0.09, 0.030, 0.086, 0.040, 0.11, 0.12, 0.14, rx: -18, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.004, -0.19, 0.040, 0.044, 0.17, 0.12, 0.13, 0.15, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.008, -0.34, 0.020, 0.15, 0.20, 0.22, 0.26, specular: 0.55)
        ctx.drawPart(.beveledBox, 0, -0.088, -0.06, 0.024, 0.125, 0.036, 0.16, 0.18, 0.21, rx: 14, specular: 0.44)
    }

    private func drawGroundUmp45() {
        ctx.drawPart(.beveledBox, 0, 0.004, 0.01, 0.046, 0.062, 0.28, 0.14, 0.15, 0.17, specular: 0.24, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.014, 0.20, 0.032, 0.050, 0.15, 0.13, 0.14, 0.16, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.066, 0.09, 0.030, 0.086, 0.040, 0.11, 0.12, 0.14, rx: -18, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, -0.19, 0.044, 0.052, 0.14, 0.13, 0.14, 0.16, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.008, -0.32, 0.024, 0.14, 0.20, 0.22, 0.25, specular: 0.54)
        ctx.drawPart(.beveledBox, 0, -0.094, -0.06, 0.026, 0.138, 0.042, 0.12, 0.13, 0.15, rx: 4, specular: 0.24, weaponTex: .polymerMatte)
    }

    private func drawGroundP90() {
        ctx.drawPart(.beveledBox, 0, -0.016, 0.04, 0.050, 0.078, 0.36, 0.14, 0.15, 0.17, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.030, -0.02, 0.042, 0.024, 0.25, 0.36, 0.32, 0.22, specular: 0.45, weaponTex: .brassAmmo)
        ctx.drawPart(.beveledBox, 0, 0.060, -0.14, 0.034, 0.042, 0.12, 0.17, 0.19, 0.22, specular: 0.44)
        ctx.drawCylinderZ(0, 0.006, -0.28, 0.024, 0.12, 0.18, 0.20, 0.24, specular: 0.52)
    }

    private func drawGroundGalil() {
        ctx.drawPart(.beveledBox, 0, -0.012, 0.21, 0.030, 0.054, 0.18, 0.20, 0.22, 0.25, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, -0.066, 0.10, 0.030, 0.086, 0.040, 0.12, 0.13, 0.15, rx: -20, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, 0.01, 0.044, 0.060, 0.24, 0.16, 0.18, 0.21, specular: 0.46)
        ctx.drawPart(.beveledBox, 0, 0.002, -0.19, 0.044, 0.046, 0.18, 0.14, 0.15, 0.17, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.008, -0.39, 0.020, 0.28, 0.19, 0.21, 0.25, specular: 0.56)
        ctx.drawPart(.beveledBox, 0, -0.088, -0.07, 0.026, 0.135, 0.052, 0.19, 0.21, 0.24, rx: 16, specular: 0.46)
    }

    private func drawGroundFamas() {
        ctx.drawPart(.beveledBox, 0, -0.012, 0.04, 0.046, 0.070, 0.42, 0.13, 0.14, 0.16, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.058, -0.02, 0.030, 0.020, 0.28, 0.15, 0.16, 0.19, specular: 0.26, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, -0.05, 0.030, 0.086, 0.040, 0.12, 0.13, 0.15, rx: -18, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.084, 0.13, 0.024, 0.115, 0.048, 0.20, 0.22, 0.25, specular: 0.44)
        ctx.drawCylinderZ(0, 0.008, -0.32, 0.020, 0.28, 0.18, 0.20, 0.24, specular: 0.56)
    }

    private func drawGroundAk47() {
        ctx.drawPart(.beveledBox, 0, -0.016, 0.21, 0.036, 0.064, 0.20, 0.54, 0.28, 0.11, rx: 8, specular: 0.24, weaponTex: .walnutWood)
        ctx.drawPart(.beveledBox, 0, -0.066, 0.11, 0.030, 0.086, 0.038, 0.48, 0.24, 0.09, rx: -22, specular: 0.22, weaponTex: .walnutWood)
        ctx.drawPart(.beveledBox, 0, 0.002, 0.01, 0.044, 0.060, 0.24, 0.15, 0.16, 0.19, specular: 0.46)
        ctx.drawPart(.beveledBox, 0, 0.002, -0.19, 0.042, 0.046, 0.17, 0.60, 0.32, 0.12, specular: 0.26, weaponTex: .walnutWood)
        ctx.drawCylinderZ(0, 0.004, -0.41, 0.020, 0.30, 0.18, 0.20, 0.24, specular: 0.55)
        ctx.drawPart(.beveledBox, 0, -0.088, -0.08, 0.028, 0.135, 0.056, 0.22, 0.20, 0.19, rx: 18, specular: 0.48)
    }

    private func drawGroundM4A1(silenced: Bool) {
        ctx.drawPart(.beveledBox, 0, 0.002, 0.21, 0.036, 0.072, 0.17, 0.13, 0.15, 0.18, specular: 0.30, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.066, 0.09, 0.030, 0.086, 0.038, 0.11, 0.12, 0.14, rx: -20, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.002, 0.01, 0.044, 0.062, 0.22, 0.14, 0.16, 0.19, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, 0.050, 0.02, 0.024, 0.026, 0.15, 0.13, 0.15, 0.18, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, 0.004, -0.19, 0.046, 0.048, 0.17, 0.12, 0.14, 0.17, specular: 0.34, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.004, -0.38, 0.019, 0.24, 0.18, 0.20, 0.24, specular: 0.56)
        if silenced {
            ctx.drawCylinderZ(0, 0.004, -0.52, 0.038, 0.19, 0.11, 0.12, 0.14, specular: 0.40, weaponTex: .polymerMatte)
        }
        ctx.drawPart(.beveledBox, 0, -0.072, -0.06, 0.026, 0.110, 0.054, 0.21, 0.23, 0.27, rx: 12, specular: 0.46)
    }

    private func drawGroundSg552() {
        ctx.drawPart(.beveledBox, 0, -0.002, 0.02, 0.044, 0.064, 0.26, 0.22, 0.26, 0.24, specular: 0.36)
        ctx.drawPart(.beveledBox, 0, -0.016, 0.21, 0.034, 0.056, 0.16, 0.16, 0.20, 0.18, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.066, 0.10, 0.030, 0.086, 0.040, 0.12, 0.14, 0.14, rx: -20, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, -0.19, 0.044, 0.048, 0.17, 0.18, 0.22, 0.20, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.006, -0.35, 0.020, 0.18, 0.18, 0.20, 0.23, specular: 0.54)
        ctx.drawCylinderZ(0, 0.054, -0.01, 0.034, 0.14, 0.12, 0.13, 0.16, specular: 0.46)
        ctx.drawPart(.beveledBox, 0, -0.075, -0.06, 0.026, 0.115, 0.052, 0.24, 0.25, 0.28, rx: 12, specular: 0.35, weaponTex: .polymerMatte)
    }

    private func drawGroundAug() {
        ctx.drawPart(.beveledBox, 0, -0.008, 0.03, 0.046, 0.076, 0.42, 0.25, 0.32, 0.20, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.066, -0.04, 0.030, 0.086, 0.042, 0.23, 0.30, 0.18, rx: -18, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.074, 0.14, 0.026, 0.100, 0.054, 0.22, 0.24, 0.26, rx: 6, specular: 0.32, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.062, -0.045, 0.032, 0.21, 0.17, 0.19, 0.22, specular: 0.50)
        ctx.drawCylinderZ(0, 0.008, -0.32, 0.020, 0.28, 0.18, 0.20, 0.24, specular: 0.56)
    }

    private func drawGroundScout() {
        ctx.drawPart(.beveledBox, 0, -0.014, 0.06, 0.042, 0.056, 0.48, 0.28, 0.30, 0.33, specular: 0.24, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.054, 0.12, 0.028, 0.068, 0.038, 0.22, 0.24, 0.27, rx: -18, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.020, -0.36, 0.020, 0.54, 0.19, 0.21, 0.25, specular: 0.58)
        ctx.drawCylinderZ(0, 0.060, -0.03, 0.032, 0.22, 0.13, 0.14, 0.16, specular: 0.50)
    }

    private func drawGroundAwp() {
        ctx.drawPart(.beveledBox, 0, -0.014, 0.06, 0.048, 0.068, 0.50, 0.24, 0.36, 0.21, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.058, -0.05, 0.028, 0.052, 0.064, 0.16, 0.18, 0.20, specular: 0.42)
        ctx.drawCylinderZ(0, 0.022, -0.38, 0.024, 0.58, 0.17, 0.19, 0.23, specular: 0.58)
        ctx.drawPart(.beveledBox, 0, 0.022, -0.68, 0.032, 0.030, 0.055, 0.14, 0.16, 0.19, specular: 0.52)
        ctx.drawCylinderZ(0, 0.068, -0.02, 0.036, 0.25, 0.12, 0.13, 0.15, specular: 0.50)
    }

    private func drawGroundM249() {
        ctx.drawPart(.beveledBox, 0, 0.004, 0.01, 0.058, 0.074, 0.28, 0.15, 0.17, 0.20, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, -0.016, 0.21, 0.042, 0.064, 0.18, 0.14, 0.16, 0.18, specular: 0.24)
        ctx.drawPart(.beveledBox, -0.022, -0.084, -0.02, 0.082, 0.088, 0.11, 0.24, 0.30, 0.19, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.008, -0.22, 0.050, 0.054, 0.20, 0.16, 0.18, 0.21, specular: 0.42)
        ctx.drawCylinderZ(0, 0.012, -0.40, 0.024, 0.30, 0.19, 0.21, 0.25, specular: 0.56)
    }
}
