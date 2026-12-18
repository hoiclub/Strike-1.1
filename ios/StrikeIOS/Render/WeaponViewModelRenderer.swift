import Foundation
import QuartzCore
import simd

typealias ViewModelDrawFn = (
    _ shape: DynamicMeshShape,
    _ modelMatrix: simd_float4x4,
    _ r: Float, _ g: Float, _ b: Float, _ a: Float,
    _ emissive: Float,
    _ specular: Float,
    _ weaponTex: WeaponTexVariant?,
    _ bodyTex: BodyVariant?
) -> Void

final class ViewModelDrawContext {
    private let drawMeshFn: ViewModelDrawFn
    var rootMat = matIdentity()

    init(drawMeshFn: @escaping ViewModelDrawFn) {
        self.drawMeshFn = drawMeshFn
    }

    func drawPart(
        _ shape: DynamicMeshShape,
        _ ox: Float, _ oy: Float, _ oz: Float,
        _ sx: Float, _ sy: Float, _ sz: Float,
        _ r: Float, _ g: Float, _ b: Float,
        rx: Float = 0, ry: Float = 0, rz: Float = 0,
        emissive: Float = 0,
        specular: Float = 0.25,
        weaponTex: WeaponTexVariant? = .gunmetal,
        bodyTex: BodyVariant? = nil,
        a: Float = 1.0
    ) {
        var partMat = matTranslate(ox, oy, oz)
        if ry != 0 { partMat = partMat * matRotateY(ry) }
        if rx != 0 { partMat = partMat * matRotateX(rx) }
        if rz != 0 { partMat = partMat * matRotateZ(rz) }
        partMat = partMat * matScale(sx, sy, sz)
        let finalMat = rootMat * partMat
        drawMeshFn(shape, finalMat, r, g, b, a, emissive, specular, weaponTex, bodyTex)
    }

    func drawCylinderZ(
        _ ox: Float, _ oy: Float, _ oz: Float,
        _ diam: Float, _ len: Float,
        _ r: Float, _ g: Float, _ b: Float,
        specular: Float = 0.42,
        weaponTex: WeaponTexVariant? = .gunmetal,
        emissive: Float = 0,
        rxExtra: Float = 0,
        ryExtra: Float = 0
    ) {
        var partMat = matTranslate(ox, oy, oz)
        if ryExtra != 0 { partMat = partMat * matRotateY(ryExtra) }
        partMat = partMat * matRotateX(90 + rxExtra) * matScale(diam, len, diam)
        let finalMat = rootMat * partMat
        drawMeshFn(.cylinder, finalMat, r, g, b, 1, emissive, specular, weaponTex, nil)
    }

    func drawSegment(
        _ shape: DynamicMeshShape,
        _ x1: Float, _ y1: Float, _ z1: Float,
        _ x2: Float, _ y2: Float, _ z2: Float,
        _ diamX: Float, _ diamZ: Float,
        _ r: Float, _ g: Float, _ b: Float,
        specular: Float = 0.12,
        weaponTex: WeaponTexVariant? = nil,
        bodyTex: BodyVariant? = .skinWarm
    ) {
        let dx = x2 - x1
        let dy = y2 - y1
        let dz = z2 - z1
        let len = max(0.002, sqrt(dx * dx + dy * dy + dz * dz))
        let dirY = max(-1, min(1, dy / len))
        let ax = dz / len
        let az = -dx / len
        let axisLen = sqrt(ax * ax + az * az)

        var partMat = matTranslate((x1 + x2) * 0.5, (y1 + y2) * 0.5, (z1 + z2) * 0.5)
        if axisLen > 0.0005 {
            let angleRad = acos(dirY)
            let axis = SIMD3<Float>(ax / axisLen, 0, az / axisLen)
            partMat = partMat * simd_float4x4(simd_quatf(angle: angleRad, axis: axis))
        } else if dirY < 0 {
            partMat = partMat * matRotateX(180)
        }
        partMat = partMat * matScale(diamX, len, diamZ)
        let finalMat = rootMat * partMat
        drawMeshFn(shape, finalMat, r, g, b, 1, 0, specular, weaponTex, bodyTex)
    }

    func drawRightTriggerHand(
        team: Team,
        gripX: Float, gripY: Float, gripZ: Float,
        triggerX: Float, triggerY: Float, triggerZ: Float,
        armOriginX: Float = 0.14, armOriginY: Float = -0.22, armOriginZ: Float = 0.25
    ) {
        let skinR: Float = 0.94, skinG: Float = 0.77, skinB: Float = 0.67
        let (gloveR, gloveG, gloveB) = teamGloveColor(team)
        let (cuffR, cuffG, cuffB) = teamSleeveColor(team)

        let wristX = gripX + 0.024
        let wristY = gripY - 0.015
        let wristZ = gripZ + 0.072

        drawSegment(.limbCapsule, armOriginX, armOriginY, armOriginZ, wristX, wristY, wristZ, 0.056, 0.052, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
        drawSegment(
            .cylinder,
            armOriginX, armOriginY, armOriginZ,
            armOriginX + (wristX - armOriginX) * 0.28,
            armOriginY + (wristY - armOriginY) * 0.28,
            armOriginZ + (wristZ - armOriginZ) * 0.28,
            0.060, 0.056, cuffR, cuffG, cuffB, specular: 0.05, bodyTex: .tacticalWeave
        )

        drawSegment(.cylinder, wristX + 0.004, wristY - 0.002, wristZ + 0.014, wristX - 0.006, wristY + 0.004, wristZ - 0.018, 0.048, 0.044, gloveR * 0.85, gloveG * 0.85, gloveB * 0.85, specular: 0.14, bodyTex: .matteLeather)
        drawPart(.beveledBox, gripX + 0.015, gripY + 0.004, gripZ + 0.018, 0.036, 0.052, 0.068, gloveR, gloveG, gloveB, rx: -14, ry: 10, specular: 0.16, weaponTex: nil, bodyTex: .matteLeather)
        drawPart(.beveledBox, gripX + 0.029, gripY + 0.014, gripZ + 0.002, 0.016, 0.044, 0.022, gloveR * 0.72, gloveG * 0.72, gloveB * 0.72, rx: -14, specular: 0.30, weaponTex: .polymerMatte, bodyTex: nil)

        drawSegment(.limbCapsule, gripX - 0.004, gripY + 0.020, gripZ + 0.028, gripX - 0.014, gripY + 0.026, gripZ - 0.018, 0.015, 0.015, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)

        let knuckleIdxX = gripX + 0.022
        let knuckleIdxY = gripY + 0.018
        let knuckleIdxZ = gripZ - 0.016
        let midIdxX = gripX + 0.020
        let midIdxY = triggerY + 0.003
        let midIdxZ = triggerZ + 0.010
        drawSegment(.limbCapsule, knuckleIdxX, knuckleIdxY, knuckleIdxZ, midIdxX, midIdxY, midIdxZ, 0.013, 0.013, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
        drawSegment(.limbCapsule, midIdxX, midIdxY, midIdxZ, triggerX + 0.002, triggerY, triggerZ, 0.012, 0.012, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)

        for i in 0..<3 {
            let fy = gripY + 0.005 - Float(i) * 0.014
            let fz = gripZ - 0.014 + Float(i) * 0.005
            let kX = gripX + 0.024
            let tipX = gripX - 0.018
            drawSegment(.limbCapsule, kX, fy, fz, gripX + 0.010, fy - 0.003, fz - 0.016, 0.013, 0.013, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
            drawSegment(.limbCapsule, gripX + 0.010, fy - 0.003, fz - 0.016, tipX, fy - 0.004, fz - 0.006, 0.012, 0.012, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
        }
    }

    func drawLeftSupportHand(
        team: Team,
        holdX: Float, holdY: Float, holdZ: Float,
        armOriginX: Float = -0.34, armOriginY: Float = -0.24, armOriginZ: Float = 0.14,
        isVerticalGrip: Bool = false
    ) {
        let skinR: Float = 0.94, skinG: Float = 0.77, skinB: Float = 0.67
        let (gloveR, gloveG, gloveB) = teamGloveColor(team)
        let (cuffR, cuffG, cuffB) = teamSleeveColor(team)

        let wristX = holdX - 0.026
        let wristY = holdY - 0.028
        let wristZ = holdZ + 0.068

        drawSegment(.limbCapsule, armOriginX, armOriginY, armOriginZ, wristX, wristY, wristZ, 0.054, 0.050, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
        drawSegment(
            .cylinder,
            armOriginX, armOriginY, armOriginZ,
            armOriginX + (wristX - armOriginX) * 0.25,
            armOriginY + (wristY - armOriginY) * 0.25,
            armOriginZ + (wristZ - armOriginZ) * 0.25,
            0.058, 0.054, cuffR, cuffG, cuffB, specular: 0.05, bodyTex: .tacticalWeave
        )

        drawSegment(.cylinder, wristX - 0.004, wristY - 0.004, wristZ + 0.010, wristX + 0.006, wristY + 0.006, wristZ - 0.016, 0.046, 0.042, gloveR * 0.85, gloveG * 0.85, gloveB * 0.85, specular: 0.14, bodyTex: .matteLeather)

        if isVerticalGrip {
            drawPart(.beveledBox, holdX - 0.014, holdY, holdZ, 0.032, 0.050, 0.056, gloveR, gloveG, gloveB, ry: -12, specular: 0.16, weaponTex: nil, bodyTex: .matteLeather)
            for i in 0..<4 {
                let fy = holdY + 0.018 - Float(i) * 0.012
                drawSegment(.limbCapsule, holdX - 0.020, fy, holdZ - 0.008, holdX + 0.016, fy, holdZ - 0.014, 0.012, 0.012, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
            }
        } else {
            drawPart(.beveledBox, holdX - 0.006, holdY - 0.014, holdZ + 0.004, 0.052, 0.026, 0.068, gloveR, gloveG, gloveB, rx: 10, ry: -16, specular: 0.16, weaponTex: nil, bodyTex: .matteLeather)
            for i in 0..<4 {
                let fz = holdZ + 0.022 - Float(i) * 0.015
                drawSegment(.limbCapsule, holdX + 0.018, holdY - 0.014, fz, holdX + 0.024, holdY + 0.010, fz - 0.004, 0.012, 0.012, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
            }
            drawSegment(.limbCapsule, holdX - 0.024, holdY - 0.008, holdZ + 0.018, holdX - 0.022, holdY + 0.016, holdZ - 0.012, 0.014, 0.014, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
        }
    }

    func teamGloveColor(_ team: Team) -> (Float, Float, Float) {
        if team == .terrorist {
            return (0.16, 0.16, 0.15)
        } else {
            return (0.13, 0.14, 0.16)
        }
    }

    func teamSleeveColor(_ team: Team) -> (Float, Float, Float) {
        if team == .terrorist {
            return (0.22, 0.25, 0.19)
        } else {
            return (0.19, 0.24, 0.18)
        }
    }
}

final class WeaponViewModelRenderer {
    private let ctx: ViewModelDrawContext

    init(drawMeshFn: @escaping ViewModelDrawFn) {
        self.ctx = ViewModelDrawContext(drawMeshFn: drawMeshFn)
    }

    func drawViewModel(player: Combatant) {
        guard player.alive else { return }

        let weapon = player.activeWeapon()
        if player.scopeLevel > 0 && weapon.type.hasScope { return }
        let isAds = player.scopeLevel > 0 && !weapon.type.hasScope && weapon.type != .elites

        let move = min(1.15, max(0, player.moveBlend))
        let nowSec = Float(CACurrentMediaTime())
        let idleBreath = sin(player.idlePhase + nowSec * 2.2) * 0.0024 * (1 - move * 0.6)
        let bobX = sin(player.walkCycle * 0.5) * 0.012 * move
        let bobY = (1 - cos(player.walkCycle * 2)) * 0.0065 * move + idleBreath

        let kickZ = min(1.2, max(0, player.recoilPitchOffset / 8.0)) * 0.058
        let kickPitch = player.recoilPitchOffset * 2.1
        let walkRoll = sin(player.walkCycle * 0.5) * 2.0 * move - player.strafeLeanDeg * 0.35
        let reloadDrop: Float = player.reloadTimerSec > 0 ? -0.075 : 0
        let reloadTilt: Float = player.reloadTimerSec > 0 ? (sin(player.reloadTimerSec * 5.2) * 20 - 28) : 0

        let shotProgress = computeShotProgress(player: player, weapon: weapon)

        if weapon.type == .knife {
            var slashSweep: Float = 0
            if player.shootStanceTimer > 0 {
                let p = 1 - min(1, max(0, player.shootStanceTimer / 0.24))
                slashSweep = sin(p * Float.pi)
            }
            ctx.rootMat = matTranslate(0.20 + bobX - slashSweep * 0.16, -0.21 - bobY - slashSweep * 0.04, -0.43 - slashSweep * 0.10)
                * matRotateX(kickPitch * 0.6 - slashSweep * 24)
                * matRotateY(-6 + slashSweep * 58)
                * matRotateZ(walkRoll + slashSweep * 38)
        } else if isAds {
            ctx.rootMat = matTranslate(0.065 + bobX * 0.3, -0.155 - bobY * 0.3 + reloadDrop, -0.37 + kickZ * 0.65)
                * matRotateX(kickPitch * 0.7 + reloadTilt)
                * matRotateY(-1.0)
                * matRotateZ(walkRoll * 0.35)
        } else {
            ctx.rootMat = matTranslate(0.21 + bobX, -0.20 - bobY + reloadDrop, -0.45 + kickZ)
                * matRotateX(kickPitch + reloadTilt)
                * matRotateY(-3.8)
                * matRotateZ(walkRoll)
        }

        switch weapon.type {
        case .knife: drawCombatKnife(player)
        case .heGrenade: drawHeGrenade(player)
        case .smokeGrenade: drawSmokeGrenade(player)
        case .elites: drawDualElites(player, weapon, shotProgress)
        case .glock18, .usp45, .p228, .deagle, .fiveSeven:
            drawPistol(player, weapon, shotProgress)
        case .m3Shotgun: drawM3Shotgun(player, shotProgress)
        case .xm1014: drawXm1014(player)
        case .tmp: drawTmp(player)
        case .mac10: drawMac10(player)
        case .mp5Navy: drawMp5Navy(player)
        case .ump45: drawUmp45(player)
        case .p90: drawP90(player)
        case .galil: drawGalil(player)
        case .famas: drawFamas(player)
        case .ak47: drawAk47(player)
        case .m4a1: drawM4A1(player, silenced: weapon.silenced)
        case .sg552: drawSg552(player)
        case .aug: drawAug(player)
        case .scout: drawScout(player)
        case .awp: drawAwp(player)
        case .m249: drawM249(player)
        }

        if player.muzzleFlashTimer > 0 &&
            weapon.type != .knife &&
            weapon.type != .heGrenade &&
            weapon.type != .smokeGrenade &&
            weapon.type != .tmp &&
            !(weapon.silenced && weapon.type.hasSilencer) {
            drawMuzzleFlash(type: weapon.type, intensity: min(1.0, max(0.25, player.muzzleFlashTimer / 0.06)), clipAmmo: weapon.clipAmmo)
        }
    }

    private func computeShotProgress(player: Combatant, weapon: WeaponInstance) -> Float {
        let cycle = max(0.08, 60.0 / max(30, weapon.type.fireRateRpm))
        if player.fireCooldownSec <= 0 { return 0 }
        return min(1, max(0, 1 - (player.fireCooldownSec / cycle)))
    }

    private func drawCombatKnife(_ player: Combatant) {
        let skinR: Float = 0.94, skinG: Float = 0.77, skinB: Float = 0.67
        let (gloveR, gloveG, gloveB) = ctx.teamGloveColor(player.team)
        let (cuffR, cuffG, cuffB) = ctx.teamSleeveColor(player.team)

        ctx.drawPart(.knifeBlade, 0.008, 0.020, -0.145, 0.011, 0.044, 0.220, 0.84, 0.87, 0.92, rx: 6, rz: -12, specular: 0.82, weaponTex: .brushedSteel)
        ctx.drawPart(.unitCube, 0.005, 0.025, -0.095, 0.012, 0.006, 0.095, 0.52, 0.56, 0.62, rx: 6, rz: -12, specular: 0.60, weaponTex: .gunmetal)
        for i in 0..<4 {
            let fi = Float(i)
            ctx.drawPart(.unitCube, 0.011, 0.036 + fi * 0.001, -0.052 - fi * 0.014, 0.007, 0.008, 0.006, 0.76, 0.80, 0.86, rx: 6, rz: -12, specular: 0.75, weaponTex: .brushedSteel)
        }
        ctx.drawPart(.beveledBox, 0.008, 0.014, -0.032, 0.022, 0.056, 0.014, 0.22, 0.24, 0.28, rx: 6, rz: -12, specular: 0.58)
        ctx.drawCylinderZ(0.008, 0.006, 0.034, 0.030, 0.120, 0.13, 0.14, 0.16, specular: 0.18, weaponTex: .polymerMatte, rxExtra: 6)
        for i in 0..<3 {
            let fi = Float(i)
            ctx.drawCylinderZ(0.008, 0.004 + fi * 0.002, 0.004 + fi * 0.026, 0.033, 0.008, 0.09, 0.10, 0.11, specular: 0.15, weaponTex: .polymerMatte, rxExtra: 6)
        }
        ctx.drawCylinderZ(0.008, -0.002, 0.096, 0.033, 0.018, 0.26, 0.28, 0.32, specular: 0.60, rxExtra: 6)

        ctx.drawSegment(.limbCapsule, 0.14, -0.22, 0.24, 0.028, -0.012, 0.088, 0.056, 0.052, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
        ctx.drawSegment(.cylinder, 0.14, -0.22, 0.24, 0.105, -0.155, 0.195, 0.060, 0.056, cuffR, cuffG, cuffB, specular: 0.05, bodyTex: .tacticalWeave)
        ctx.drawPart(.beveledBox, 0.024, 0.006, 0.032, 0.038, 0.046, 0.072, gloveR, gloveG, gloveB, rx: 6, ry: 12, specular: 0.18, weaponTex: nil, bodyTex: .matteLeather)
        for i in 0..<4 {
            let fz = 0.004 + Float(i) * 0.017
            ctx.drawSegment(.limbCapsule, 0.024, 0.024, fz, -0.010, 0.018, fz, 0.014, 0.014, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
            ctx.drawSegment(.limbCapsule, -0.010, 0.018, fz, -0.006, -0.008, fz, 0.012, 0.012, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
        }
        ctx.drawSegment(.limbCapsule, 0.016, 0.024, 0.018, 0.006, 0.032, -0.024, 0.015, 0.015, skinR, skinG, skinB, specular: 0.08, bodyTex: .skinWarm)
    }

    private func drawHeGrenade(_ player: Combatant) {
        ctx.drawPart(.smoothSphere, -0.015, 0.032, 0.005, 0.086, 0.106, 0.086, 0.24, 0.36, 0.20, specular: 0.28, weaponTex: .polymerMatte)
        for row in -1...1 {
            let fr = Float(row)
            ctx.drawCylinderZ(-0.015, 0.032 + fr * 0.022, 0.005, 0.088 - abs(fr) * 0.008, 0.008, 0.16, 0.24, 0.13, specular: 0.22, rxExtra: 90)
        }
        ctx.drawCylinderZ(-0.015, 0.094, 0.005, 0.032, 0.030, 0.72, 0.70, 0.52, specular: 0.62, weaponTex: .brushedSteel, rxExtra: 90)
        ctx.drawPart(.beveledBox, -0.044, 0.072, 0.005, 0.012, 0.068, 0.018, 0.32, 0.38, 0.28, rz: 16, specular: 0.45)
        ctx.drawCylinderZ(0.002, 0.100, 0.010, 0.024, 0.005, 0.90, 0.76, 0.30, specular: 0.72, weaponTex: .brassAmmo)
        ctx.drawRightTriggerHand(team: player.team, gripX: -0.012, gripY: 0.014, gripZ: 0.010, triggerX: -0.024, triggerY: 0.050, triggerZ: -0.012)
    }

    private func drawSmokeGrenade(_ player: Combatant) {
        ctx.drawCylinderZ(-0.015, 0.036, 0.005, 0.068, 0.135, 0.46, 0.51, 0.56, specular: 0.44, weaponTex: .brushedSteel, rxExtra: 90)
        ctx.drawCylinderZ(-0.015, 0.060, 0.005, 0.071, 0.024, 0.20, 0.80, 0.94, specular: 0.30, emissive: 0.15, rxExtra: 90)
        ctx.drawCylinderZ(-0.015, 0.112, 0.005, 0.034, 0.026, 0.76, 0.80, 0.84, specular: 0.65, weaponTex: .brushedSteel, rxExtra: 90)
        ctx.drawPart(.beveledBox, -0.044, 0.082, 0.005, 0.012, 0.072, 0.018, 0.58, 0.62, 0.68, rz: 12, specular: 0.52)
        ctx.drawCylinderZ(0.004, 0.116, 0.010, 0.024, 0.005, 0.90, 0.76, 0.30, specular: 0.72, weaponTex: .brassAmmo)
        ctx.drawRightTriggerHand(team: player.team, gripX: -0.012, gripY: 0.012, gripZ: 0.010, triggerX: -0.024, triggerY: 0.048, triggerZ: -0.012)
    }

    private func drawPistol(_ player: Combatant, _ weapon: WeaponInstance, _ shotProgress: Float) {
        let slideBack: Float = (shotProgress > 0 && shotProgress < 0.75) ? sin((shotProgress / 0.75) * Float.pi) * 0.046 : 0
        let isDeagle = weapon.type == .deagle
        let isUsp = weapon.type == .usp45
        let isFiveSeven = weapon.type == .fiveSeven
        let slideLen: Float = isDeagle ? 0.27 : (isFiveSeven ? 0.24 : 0.23)
        let slideWidth: Float = isDeagle ? 0.042 : 0.034
        let slideHeight: Float = isDeagle ? 0.036 : 0.028

        let (slideR, slideG, slideB): (Float, Float, Float)
        if isDeagle { (slideR, slideG, slideB) = (0.76, 0.79, 0.84) }
        else if isFiveSeven { (slideR, slideG, slideB) = (0.32, 0.35, 0.39) }
        else if weapon.type == .p228 { (slideR, slideG, slideB) = (0.24, 0.26, 0.30) }
        else { (slideR, slideG, slideB) = (0.17, 0.19, 0.22) }

        let slideTex: WeaponTexVariant = isDeagle ? .brushedSteel : .gunmetal
        let slideSpec: Float = isDeagle ? 0.80 : 0.52

        ctx.drawPart(
            .beveledBox, 0, -0.008, -0.03,
            slideWidth * 0.94, 0.022, slideLen * 0.92,
            isDeagle ? 0.62 : 0.12, isDeagle ? 0.65 : 0.13, isDeagle ? 0.70 : 0.15,
            specular: isDeagle ? 0.70 : 0.24,
            weaponTex: isDeagle ? .brushedSteel : .polymerMatte
        )
        ctx.drawPart(.beveledBox, 0, -0.056, 0.048, slideWidth * 0.90, 0.088, 0.046, 0.12, 0.13, 0.15, rx: -17, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.unitCube, 0, -0.100, 0.062, slideWidth * 0.96, 0.012, 0.050, 0.16, 0.18, 0.21, rx: -17, specular: 0.35)
        ctx.drawPart(.unitCube, 0, -0.034, 0.006, 0.012, 0.006, 0.044, 0.14, 0.15, 0.17, specular: 0.32)
        ctx.drawPart(.unitCube, 0, -0.022, -0.014, 0.012, 0.026, 0.007, 0.14, 0.15, 0.17, specular: 0.32)
        ctx.drawPart(.unitCube, 0, -0.020, 0.008, 0.006, 0.018, 0.008, 0.68, 0.72, 0.78, rx: 20, specular: 0.68, weaponTex: .brushedSteel)

        let slideZ = -0.032 + slideBack
        ctx.drawPart(.beveledBox, 0, 0.016, slideZ, slideWidth, slideHeight, slideLen, slideR, slideG, slideB, specular: slideSpec, weaponTex: slideTex)
        ctx.drawPart(.unitCube, -0.004, 0.024, -0.015, slideWidth * 0.68, 0.018, 0.046, 0.70, 0.74, 0.80, specular: 0.75, weaponTex: .brushedSteel)
        ctx.drawCylinderZ(0, 0.014, -0.032 - slideLen * 0.50, 0.014, 0.020, 0.05, 0.05, 0.06, specular: 0.10)

        let rearZ = slideZ + slideLen * 0.44
        let frontZ = slideZ - slideLen * 0.45
        ctx.drawPart(.unitCube, -0.010, 0.033, rearZ, 0.008, 0.009, 0.014, 0.14, 0.16, 0.18, specular: 0.42)
        ctx.drawPart(.unitCube, 0.010, 0.033, rearZ, 0.008, 0.009, 0.014, 0.14, 0.16, 0.18, specular: 0.42)
        ctx.drawPart(.smoothSphere, -0.010, 0.034, rearZ + 0.006, 0.0038, 0.0038, 0.0038, 0.25, 0.96, 0.42, emissive: 0.65)
        ctx.drawPart(.smoothSphere, 0.010, 0.034, rearZ + 0.006, 0.0038, 0.0038, 0.0038, 0.25, 0.96, 0.42, emissive: 0.65)
        ctx.drawPart(.unitCube, 0, 0.034, frontZ, 0.006, 0.010, 0.014, 0.16, 0.18, 0.20, specular: 0.42)
        ctx.drawPart(.smoothSphere, 0, 0.035, frontZ + 0.006, 0.0044, 0.0044, 0.0044, 0.35, 1.0, 0.48, emissive: 0.78)

        if isUsp && weapon.silenced {
            ctx.drawCylinderZ(0, 0.014, -0.225, 0.034, 0.165, 0.10, 0.11, 0.13, specular: 0.38, weaponTex: .polymerMatte)
            ctx.drawCylinderZ(0, 0.014, -0.155, 0.036, 0.018, 0.22, 0.24, 0.28, specular: 0.52)
        }

        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.044, gripZ: 0.052, triggerX: 0, triggerY: -0.020, triggerZ: 0.008)
        ctx.drawLeftSupportHand(team: player.team, holdX: -0.006, holdY: -0.058, holdZ: 0.048, armOriginX: -0.32, armOriginY: -0.24, armOriginZ: 0.20, isVerticalGrip: true)
    }

    private func drawDualElites(_ player: Combatant, _ weapon: WeaponInstance, _ shotProgress: Float) {
        let leftActive = (weapon.clipAmmo % 2) == 1
        let blowback: Float = (shotProgress > 0 && shotProgress < 0.75) ? sin((shotProgress / 0.75) * Float.pi) * 0.042 : 0

        for side: Float in [-0.40, 0.02] {
            let isLeftGun = side < -0.1
            let slideBack: Float = ((isLeftGun && leftActive) || (!isLeftGun && !leftActive)) ? blowback : 0
            let rotY: Float = isLeftGun ? -7 : 5
            let ox = side

            ctx.drawPart(.beveledBox, ox, -0.008, -0.03, 0.032, 0.020, 0.21, 0.16, 0.18, 0.21, ry: rotY, specular: 0.40)
            ctx.drawPart(.beveledBox, ox, -0.054, 0.048, 0.030, 0.084, 0.044, 0.12, 0.13, 0.15, rx: -17, ry: rotY, specular: 0.18, weaponTex: .polymerMatte)
            ctx.drawPart(.unitCube, ox, -0.032, 0.006, 0.011, 0.006, 0.040, 0.16, 0.18, 0.21, ry: rotY, specular: 0.34)
            let slideZ = -0.032 + slideBack
            ctx.drawPart(.beveledBox, ox, 0.014, slideZ, 0.034, 0.026, 0.22, 0.21, 0.24, 0.28, ry: rotY, specular: 0.62, weaponTex: .gunmetal)
            ctx.drawCylinderZ(ox, 0.016, -0.095, 0.017, 0.13, 0.72, 0.76, 0.82, specular: 0.78, weaponTex: .brushedSteel, ryExtra: rotY)
            ctx.drawPart(.smoothSphere, ox, 0.030, slideZ - 0.098, 0.004, 0.004, 0.004, 0.95, 0.90, 0.40, emissive: 0.55)
        }

        ctx.drawRightTriggerHand(team: player.team, gripX: 0.02, gripY: -0.044, gripZ: 0.052, triggerX: 0.02, triggerY: -0.020, triggerZ: 0.008)
        ctx.drawLeftSupportHand(team: player.team, holdX: -0.40, holdY: -0.044, holdZ: 0.052, armOriginX: -0.54, armOriginY: -0.24, armOriginZ: 0.22, isVerticalGrip: true)
    }

    private func drawM3Shotgun(_ player: Combatant, _ shotProgress: Float) {
        let pumpBack: Float = (shotProgress >= 0.15 && shotProgress <= 0.85) ? sin(((shotProgress - 0.15) / 0.70) * Float.pi) * 0.085 : 0

        ctx.drawPart(.beveledBox, 0, -0.022, 0.18, 0.036, 0.056, 0.18, 0.13, 0.14, 0.16, rx: 10, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.105, 0.030, 0.088, 0.044, 0.12, 0.13, 0.15, rx: -24, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, 0.01, 0.044, 0.064, 0.24, 0.18, 0.20, 0.23, specular: 0.45)
        ctx.drawPart(.unitCube, -0.020, 0.012, -0.01, 0.008, 0.020, 0.075, 0.72, 0.75, 0.80, specular: 0.70, weaponTex: .brushedSteel)
        for i in 0..<4 {
            let sz = 0.045 - Float(i) * 0.026
            ctx.drawCylinderZ(-0.025, 0.002, sz, 0.013, 0.040, 0.74, 0.14, 0.14, specular: 0.22, weaponTex: .polymerMatte, rxExtra: 90)
            ctx.drawCylinderZ(-0.025, -0.016, sz, 0.0135, 0.012, 0.88, 0.72, 0.28, specular: 0.60, weaponTex: .brassAmmo, rxExtra: 90)
        }
        ctx.drawCylinderZ(0, 0.020, -0.34, 0.024, 0.48, 0.20, 0.22, 0.25, specular: 0.52)
        ctx.drawCylinderZ(0, -0.006, -0.30, 0.022, 0.40, 0.17, 0.19, 0.22, specular: 0.46)
        ctx.drawPart(.beveledBox, 0, 0.006, -0.47, 0.028, 0.042, 0.018, 0.16, 0.18, 0.20, specular: 0.40)
        ctx.drawPart(.smoothSphere, 0, 0.036, -0.56, 0.009, 0.009, 0.009, 0.96, 0.82, 0.24, emissive: 0.35, specular: 0.65, weaponTex: .brassAmmo)

        let pumpZ = -0.24 + pumpBack
        ctx.drawPart(.beveledBox, 0, -0.010, pumpZ, 0.044, 0.042, 0.16, 0.13, 0.14, 0.16, specular: 0.18, weaponTex: .polymerMatte)
        for i in 0..<4 {
            ctx.drawPart(.unitCube, 0, -0.010, pumpZ + 0.05 - Float(i) * 0.032, 0.047, 0.044, 0.010, 0.08, 0.09, 0.10, specular: 0.12, weaponTex: .polymerMatte)
        }
        ctx.drawPart(.unitCube, 0, -0.042, 0.055, 0.014, 0.022, 0.042, 0.14, 0.15, 0.17, specular: 0.30)

        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.052, gripZ: 0.105, triggerX: 0, triggerY: -0.038, triggerZ: 0.058)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.014, holdZ: pumpZ)
    }

    private func drawXm1014(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.018, 0.19, 0.036, 0.050, 0.18, 0.14, 0.15, 0.17, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.070, 0.11, 0.030, 0.090, 0.042, 0.12, 0.13, 0.15, rx: -20, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, 0, 0.046, 0.066, 0.25, 0.16, 0.18, 0.21, specular: 0.42)
        ctx.drawPart(.unitCube, 0, 0.040, 0, 0.022, 0.012, 0.22, 0.11, 0.12, 0.14, specular: 0.35)
        ctx.drawPart(.unitCube, 0, 0.052, 0.08, 0.022, 0.018, 0.018, 0.14, 0.15, 0.18, specular: 0.40)
        ctx.drawPart(.unitCube, -0.021, 0.014, -0.015, 0.008, 0.020, 0.072, 0.72, 0.76, 0.80, specular: 0.72, weaponTex: .brushedSteel)
        for i in 0..<4 {
            let sz = 0.05 - Float(i) * 0.026
            ctx.drawCylinderZ(-0.026, 0, sz, 0.013, 0.040, 0.18, 0.22, 0.26, specular: 0.24, weaponTex: .polymerMatte, rxExtra: 90)
            ctx.drawCylinderZ(-0.026, -0.018, sz, 0.0135, 0.012, 0.88, 0.72, 0.28, specular: 0.60, weaponTex: .brassAmmo, rxExtra: 90)
        }
        ctx.drawCylinderZ(0, 0.020, -0.33, 0.024, 0.44, 0.19, 0.21, 0.24, specular: 0.52)
        ctx.drawCylinderZ(0, -0.006, -0.30, 0.022, 0.38, 0.16, 0.18, 0.20, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, -0.006, -0.22, 0.044, 0.044, 0.19, 0.14, 0.15, 0.17, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.unitCube, 0, 0.036, -0.52, 0.008, 0.016, 0.016, 0.95, 0.35, 0.20, emissive: 0.40)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.054, gripZ: 0.105, triggerX: 0, triggerY: -0.038, triggerZ: 0.058)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.014, holdZ: -0.22)
    }

    private func drawMp5Navy(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, 0.008, 0.01, 0.042, 0.046, 0.25, 0.15, 0.17, 0.20, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, -0.022, 0.05, 0.038, 0.032, 0.14, 0.12, 0.13, 0.15, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.095, 0.030, 0.088, 0.040, 0.11, 0.12, 0.14, rx: -18, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.040, 0.08, 0.022, 0.024, 0.18, 0.20, 0.24, specular: 0.48)
        ctx.drawCylinderZ(0, 0.028, -0.20, 0.020, 0.20, 0.18, 0.20, 0.23, specular: 0.48)
        ctx.drawCylinderZ(-0.020, 0.032, -0.24, 0.011, 0.024, 0.24, 0.26, 0.30, specular: 0.55, ryExtra: 90)
        ctx.drawPart(.beveledBox, 0, -0.004, -0.19, 0.040, 0.044, 0.17, 0.12, 0.13, 0.15, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.008, -0.34, 0.020, 0.15, 0.20, 0.22, 0.26, specular: 0.55)
        ctx.drawCylinderZ(0, 0.008, -0.40, 0.026, 0.040, 0.15, 0.17, 0.20, specular: 0.50)
        ctx.drawCylinderZ(0, 0.036, -0.31, 0.020, 0.018, 0.17, 0.19, 0.22, specular: 0.48)
        ctx.drawPart(.unitCube, 0, 0.036, -0.31, 0.004, 0.012, 0.008, 0.92, 0.86, 0.30, emissive: 0.35)
        ctx.drawPart(.beveledBox, 0, -0.072, -0.055, 0.024, 0.090, 0.036, 0.16, 0.18, 0.21, rx: 10, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, -0.145, -0.076, 0.024, 0.075, 0.034, 0.15, 0.17, 0.20, rx: 24, specular: 0.44)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.052, gripZ: 0.090, triggerX: 0, triggerY: -0.034, triggerZ: 0.044)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.010, holdZ: -0.19)
    }

    private func drawP90(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.016, 0.04, 0.050, 0.078, 0.36, 0.14, 0.15, 0.17, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, -0.05, 0.036, 0.070, 0.042, 0.12, 0.13, 0.15, rx: -14, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, -0.17, 0.038, 0.068, 0.044, 0.12, 0.13, 0.15, rx: 18, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.030, -0.02, 0.042, 0.024, 0.25, 0.28, 0.30, 0.34, specular: 0.55, weaponTex: .brushedSteel)
        for i in 0..<8 {
            let rz = 0.08 - Float(i) * 0.024
            ctx.drawCylinderZ(0, 0.031, rz, 0.008, 0.032, 0.90, 0.74, 0.28, specular: 0.65, weaponTex: .brassAmmo, ryExtra: 90)
        }
        ctx.drawPart(.beveledBox, 0, 0.060, -0.14, 0.034, 0.042, 0.12, 0.17, 0.19, 0.22, specular: 0.44)
        ctx.drawPart(.smoothSphere, 0, 0.072, -0.16, 0.007, 0.007, 0.007, 1.0, 0.24, 0.18, emissive: 0.85)
        ctx.drawCylinderZ(0, 0.006, -0.28, 0.024, 0.12, 0.18, 0.20, 0.24, specular: 0.52)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.056, gripZ: -0.045, triggerX: 0, triggerY: -0.038, triggerZ: -0.090)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.056, holdZ: -0.17, isVerticalGrip: true)
    }

    private func drawAk47(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.016, 0.20, 0.036, 0.058, 0.16, 0.54, 0.28, 0.11, rx: 8, specular: 0.24, weaponTex: .walnutWood)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.11, 0.030, 0.088, 0.038, 0.48, 0.24, 0.09, rx: -22, specular: 0.22, weaponTex: .walnutWood)
        ctx.drawPart(.beveledBox, 0, -0.002, 0.01, 0.044, 0.056, 0.24, 0.15, 0.16, 0.19, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, 0.026, 0.01, 0.038, 0.022, 0.22, 0.18, 0.20, 0.23, specular: 0.54)
        ctx.drawPart(.unitCube, 0.023, 0.004, -0.02, 0.008, 0.014, 0.085, 0.22, 0.24, 0.28, specular: 0.58)
        ctx.drawCylinderZ(-0.026, 0.018, -0.04, 0.012, 0.022, 0.68, 0.72, 0.76, specular: 0.74, weaponTex: .brushedSteel, ryExtra: 90)
        ctx.drawPart(.unitCube, 0, 0.040, -0.095, 0.018, 0.014, 0.036, 0.14, 0.16, 0.18, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, 0.014, -0.19, 0.038, 0.030, 0.16, 0.62, 0.34, 0.13, specular: 0.26, weaponTex: .walnutWood)
        ctx.drawPart(.beveledBox, 0, -0.010, -0.20, 0.042, 0.036, 0.17, 0.58, 0.30, 0.11, specular: 0.24, weaponTex: .walnutWood)
        ctx.drawCylinderZ(0, 0.020, -0.32, 0.016, 0.13, 0.16, 0.18, 0.21, specular: 0.48)
        ctx.drawPart(.beveledBox, 0, 0.010, -0.36, 0.024, 0.036, 0.028, 0.17, 0.19, 0.22, rx: 25, specular: 0.45)
        ctx.drawCylinderZ(0, 0.002, -0.41, 0.020, 0.30, 0.18, 0.20, 0.24, specular: 0.55)
        ctx.drawCylinderZ(0, -0.016, -0.38, 0.008, 0.22, 0.24, 0.26, 0.30, specular: 0.58)
        ctx.drawPart(.unitCube, 0, 0.026, -0.49, 0.014, 0.034, 0.018, 0.15, 0.17, 0.20, specular: 0.45)
        ctx.drawCylinderZ(0, 0.002, -0.56, 0.023, 0.032, 0.20, 0.22, 0.26, specular: 0.58)
        ctx.drawPart(.beveledBox, 0, -0.064, -0.070, 0.028, 0.088, 0.056, 0.22, 0.20, 0.19, rx: 10, specular: 0.48)
        ctx.drawPart(.beveledBox, 0, -0.140, -0.100, 0.028, 0.082, 0.054, 0.20, 0.19, 0.18, rx: 28, specular: 0.48)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.056, gripZ: 0.105, triggerX: 0, triggerY: -0.034, triggerZ: 0.060)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.014, holdZ: -0.20)
    }

    private func drawM4A1(_ player: Combatant, silenced: Bool) {
        ctx.drawCylinderZ(0, 0.004, 0.19, 0.032, 0.16, 0.14, 0.16, 0.19, specular: 0.38)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.095, 0.030, 0.088, 0.038, 0.11, 0.12, 0.14, rx: -20, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.002, 0.01, 0.044, 0.062, 0.22, 0.14, 0.16, 0.19, specular: 0.42)
        ctx.drawPart(.beveledBox, -0.026, 0.014, 0.06, 0.016, 0.020, 0.045, 0.17, 0.19, 0.22, specular: 0.48)
        ctx.drawPart(.unitCube, 0, 0.030, 0.11, 0.028, 0.012, 0.024, 0.18, 0.20, 0.24, specular: 0.50)
        ctx.drawPart(.beveledBox, 0, 0.056, 0.02, 0.024, 0.020, 0.15, 0.12, 0.14, 0.17, specular: 0.42)
        ctx.drawPart(.unitCube, 0, 0.040, 0.08, 0.022, 0.024, 0.022, 0.13, 0.15, 0.18, specular: 0.42)
        ctx.drawPart(.unitCube, 0, 0.040, -0.04, 0.022, 0.024, 0.022, 0.13, 0.15, 0.18, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, 0.004, -0.19, 0.046, 0.048, 0.17, 0.12, 0.14, 0.17, specular: 0.34, weaponTex: .polymerMatte)
        for i in 0..<5 {
            ctx.drawPart(.unitCube, 0, 0.030, -0.12 - Float(i) * 0.032, 0.022, 0.008, 0.012, 0.18, 0.20, 0.24, specular: 0.45)
        }
        ctx.drawPart(.beveledBox, 0, 0.026, -0.32, 0.018, 0.048, 0.032, 0.16, 0.18, 0.21, rx: -14, specular: 0.46)
        ctx.drawCylinderZ(0, 0.004, -0.38, 0.019, 0.24, 0.18, 0.20, 0.24, specular: 0.56)
        if silenced {
            ctx.drawCylinderZ(0, 0.004, -0.52, 0.038, 0.19, 0.11, 0.12, 0.14, specular: 0.40, weaponTex: .polymerMatte)
            ctx.drawCylinderZ(0, 0.004, -0.44, 0.041, 0.024, 0.20, 0.22, 0.26, specular: 0.52)
        } else {
            ctx.drawCylinderZ(0, 0.004, -0.50, 0.024, 0.036, 0.16, 0.18, 0.22, specular: 0.55)
        }
        ctx.drawPart(.beveledBox, 0, -0.072, -0.06, 0.026, 0.110, 0.054, 0.21, 0.23, 0.27, rx: 12, specular: 0.46)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.056, gripZ: 0.095, triggerX: 0, triggerY: -0.034, triggerZ: 0.050)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.012, holdZ: -0.19)
    }

    private func drawSg552(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.002, 0.02, 0.044, 0.064, 0.26, 0.22, 0.26, 0.24, specular: 0.36)
        ctx.drawPart(.beveledBox, 0, -0.016, 0.20, 0.034, 0.050, 0.14, 0.16, 0.20, 0.18, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.10, 0.030, 0.088, 0.040, 0.12, 0.14, 0.14, rx: -20, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, -0.19, 0.044, 0.048, 0.17, 0.18, 0.22, 0.20, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.006, -0.35, 0.020, 0.18, 0.18, 0.20, 0.23, specular: 0.54)
        ctx.drawPart(.unitCube, 0, 0.028, -0.30, 0.016, 0.026, 0.022, 0.17, 0.19, 0.22, specular: 0.45)
        ctx.drawCylinderZ(0, 0.054, -0.01, 0.034, 0.14, 0.12, 0.13, 0.16, specular: 0.46)
        ctx.drawPart(.unitCube, 0, 0.072, -0.02, 0.008, 0.008, 0.07, 0.95, 0.22, 0.18, emissive: 0.55)
        ctx.drawPart(.beveledBox, 0, -0.075, -0.06, 0.026, 0.115, 0.052, 0.24, 0.25, 0.28, rx: 12, specular: 0.35, weaponTex: .polymerMatte)
        ctx.drawPart(.unitCube, -0.012, -0.065, -0.06, 0.004, 0.072, 0.026, 0.88, 0.72, 0.28, specular: 0.62, weaponTex: .brassAmmo)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.056, gripZ: 0.10, triggerX: 0, triggerY: -0.034, triggerZ: 0.055)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.012, holdZ: -0.19)
    }

    private func drawAug(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.008, 0.02, 0.046, 0.076, 0.40, 0.25, 0.32, 0.20, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, -0.04, 0.030, 0.088, 0.042, 0.23, 0.30, 0.18, rx: -18, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.074, 0.14, 0.026, 0.100, 0.054, 0.22, 0.24, 0.26, rx: 6, specular: 0.32, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.044, 0.03, 0.018, 0.032, 0.038, 0.16, 0.18, 0.20, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, 0.044, -0.12, 0.018, 0.032, 0.038, 0.16, 0.18, 0.20, specular: 0.44)
        ctx.drawCylinderZ(0, 0.062, -0.045, 0.032, 0.21, 0.17, 0.19, 0.22, specular: 0.50)
        ctx.drawCylinderZ(0, 0.062, 0.061, 0.024, 0.008, 0.22, 0.65, 0.88, specular: 0.78, weaponTex: .brushedSteel, emissive: 0.30)
        ctx.drawCylinderZ(0, 0.008, -0.32, 0.020, 0.28, 0.18, 0.20, 0.24, specular: 0.56)
        ctx.drawPart(.beveledBox, 0, -0.068, -0.21, 0.026, 0.072, 0.028, 0.22, 0.28, 0.17, rx: 14, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.056, gripZ: -0.04, triggerX: 0, triggerY: -0.034, triggerZ: -0.085)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.066, holdZ: -0.21, isVerticalGrip: true)
    }

    private func drawAwp(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.014, 0.04, 0.048, 0.062, 0.44, 0.24, 0.36, 0.21, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.058, 0.12, 0.030, 0.074, 0.042, 0.20, 0.31, 0.18, rx: -18, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.024, 0.19, 0.038, 0.022, 0.10, 0.12, 0.13, 0.15, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.058, -0.05, 0.028, 0.052, 0.064, 0.16, 0.18, 0.20, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, 0.022, 0.01, 0.036, 0.034, 0.20, 0.16, 0.18, 0.21, specular: 0.50)
        ctx.drawCylinderZ(-0.026, 0.024, 0.04, 0.010, 0.030, 0.72, 0.75, 0.80, specular: 0.74, weaponTex: .brushedSteel, ryExtra: 90)
        ctx.drawPart(.smoothSphere, -0.042, 0.020, 0.045, 0.018, 0.018, 0.018, 0.72, 0.76, 0.82, specular: 0.78, weaponTex: .brushedSteel)
        ctx.drawCylinderZ(0, 0.022, -0.38, 0.024, 0.58, 0.17, 0.19, 0.23, specular: 0.58)
        ctx.drawPart(.beveledBox, 0, 0.022, -0.68, 0.032, 0.030, 0.055, 0.14, 0.16, 0.19, specular: 0.52)
        ctx.drawPart(.unitCube, 0, 0.046, 0.05, 0.024, 0.024, 0.018, 0.14, 0.16, 0.18, specular: 0.45)
        ctx.drawPart(.unitCube, 0, 0.046, -0.05, 0.024, 0.024, 0.018, 0.14, 0.16, 0.18, specular: 0.45)
        ctx.drawCylinderZ(0, 0.068, -0.02, 0.034, 0.24, 0.12, 0.13, 0.15, specular: 0.50)
        ctx.drawCylinderZ(0, 0.068, -0.14, 0.046, 0.075, 0.11, 0.12, 0.15, specular: 0.54)
        ctx.drawCylinderZ(0, 0.068, 0.105, 0.040, 0.038, 0.11, 0.12, 0.15, specular: 0.54)
        ctx.drawCylinderZ(0, 0.068, 0.125, 0.032, 0.006, 0.20, 0.60, 0.92, specular: 0.80, weaponTex: .brushedSteel, emissive: 0.25)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.052, gripZ: 0.12, triggerX: 0, triggerY: -0.032, triggerZ: 0.072)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.022, holdZ: -0.16)
    }

    private func drawM249(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, 0.004, 0.01, 0.058, 0.074, 0.28, 0.15, 0.17, 0.20, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, 0.044, 0.01, 0.046, 0.018, 0.20, 0.18, 0.20, 0.24, specular: 0.50)
        ctx.drawPart(.beveledBox, 0, -0.016, 0.20, 0.042, 0.058, 0.16, 0.14, 0.16, 0.18, specular: 0.24)
        ctx.drawPart(.beveledBox, 0, -0.070, 0.11, 0.032, 0.088, 0.042, 0.12, 0.13, 0.15, rx: -18, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, -0.022, -0.084, -0.02, 0.082, 0.088, 0.11, 0.24, 0.30, 0.19, specular: 0.20, weaponTex: .polymerMatte)
        for i in 0..<5 {
            let fi = Float(i)
            ctx.drawCylinderZ(-0.052 + fi * 0.005, -0.042 + fi * 0.011, -0.02, 0.009, 0.048, 0.92, 0.74, 0.26, specular: 0.72, weaponTex: .brassAmmo)
        }
        ctx.drawPart(.beveledBox, 0, 0.008, -0.22, 0.050, 0.054, 0.20, 0.16, 0.18, 0.21, specular: 0.42)
        ctx.drawCylinderZ(0, 0.012, -0.40, 0.024, 0.30, 0.19, 0.21, 0.25, specular: 0.56)
        ctx.drawPart(.unitCube, 0, 0.044, -0.48, 0.016, 0.034, 0.020, 0.16, 0.18, 0.21, specular: 0.46)
        ctx.drawCylinderZ(-0.028, -0.024, -0.32, 0.012, 0.22, 0.13, 0.14, 0.17, specular: 0.45)
        ctx.drawCylinderZ(0.028, -0.024, -0.32, 0.012, 0.22, 0.13, 0.14, 0.17, specular: 0.45)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.058, gripZ: 0.11, triggerX: 0, triggerY: -0.036, triggerZ: 0.062)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.018, holdZ: -0.22)
    }

    private func drawTmp(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, 0.006, -0.01, 0.042, 0.052, 0.21, 0.18, 0.20, 0.19, specular: 0.24, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.062, 0.04, 0.030, 0.088, 0.042, 0.13, 0.14, 0.15, rx: -14, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.060, -0.105, 0.028, 0.066, 0.032, 0.13, 0.14, 0.15, rx: 12, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.118, 0.056, 0.024, 0.085, 0.032, 0.18, 0.20, 0.23, rx: -14, specular: 0.44)
        ctx.drawCylinderZ(0, 0.008, -0.24, 0.042, 0.24, 0.12, 0.13, 0.15, specular: 0.42, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.008, -0.13, 0.044, 0.022, 0.24, 0.26, 0.30, specular: 0.56)
        ctx.drawPart(.unitCube, 0, 0.036, -0.08, 0.008, 0.012, 0.014, 0.90, 0.85, 0.35, emissive: 0.45)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.048, gripZ: 0.040, triggerX: 0, triggerY: -0.028, triggerZ: -0.005)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.056, holdZ: -0.105, isVerticalGrip: true)
    }

    private func drawMac10(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, 0.008, -0.01, 0.046, 0.056, 0.22, 0.18, 0.20, 0.23, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, -0.066, 0.01, 0.032, 0.086, 0.044, 0.13, 0.14, 0.16, rx: -8, specular: 0.24)
        ctx.drawPart(.beveledBox, 0, -0.145, 0.02, 0.024, 0.105, 0.036, 0.16, 0.18, 0.21, rx: -8, specular: 0.46)
        ctx.drawCylinderZ(0, 0.042, -0.03, 0.016, 0.018, 0.58, 0.62, 0.68, specular: 0.70, weaponTex: .brushedSteel, rxExtra: 90)
        ctx.drawPart(.unitCube, 0, 0.040, 0.08, 0.018, 0.014, 0.014, 0.20, 0.22, 0.25, specular: 0.45)
        ctx.drawCylinderZ(0, 0.006, -0.20, 0.030, 0.15, 0.20, 0.22, 0.26, specular: 0.56)
        ctx.drawPart(.beveledBox, 0, -0.036, -0.14, 0.022, 0.038, 0.024, 0.34, 0.36, 0.22, specular: 0.14, weaponTex: .polymerMatte)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.050, gripZ: 0.010, triggerX: 0, triggerY: -0.026, triggerZ: -0.032)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.032, holdZ: -0.13, isVerticalGrip: true)
    }

    private func drawUmp45(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, 0.004, 0.01, 0.046, 0.062, 0.28, 0.14, 0.15, 0.17, specular: 0.24, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.014, 0.19, 0.032, 0.046, 0.15, 0.13, 0.14, 0.16, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.09, 0.030, 0.088, 0.040, 0.11, 0.12, 0.14, rx: -18, specular: 0.16, weaponTex: .polymerMatte)
        ctx.drawPart(.unitCube, 0, 0.040, -0.01, 0.022, 0.010, 0.22, 0.18, 0.20, 0.23, specular: 0.38)
        ctx.drawPart(.unitCube, 0, 0.052, 0.08, 0.020, 0.016, 0.016, 0.20, 0.22, 0.26, specular: 0.44)
        ctx.drawPart(.beveledBox, 0, 0.002, -0.19, 0.044, 0.052, 0.14, 0.13, 0.14, 0.16, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.008, -0.32, 0.024, 0.14, 0.20, 0.22, 0.25, specular: 0.54)
        ctx.drawPart(.beveledBox, 0, -0.094, -0.06, 0.026, 0.138, 0.042, 0.12, 0.13, 0.15, rx: 4, specular: 0.24, weaponTex: .polymerMatte)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.052, gripZ: 0.088, triggerX: 0, triggerY: -0.032, triggerZ: 0.044)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.014, holdZ: -0.19)
    }

    private func drawGalil(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.012, 0.20, 0.030, 0.048, 0.17, 0.20, 0.22, 0.25, specular: 0.42)
        ctx.drawPart(.beveledBox, 0, -0.068, 0.10, 0.030, 0.088, 0.040, 0.12, 0.13, 0.15, rx: -20, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.002, 0.01, 0.044, 0.060, 0.24, 0.16, 0.18, 0.21, specular: 0.46)
        ctx.drawCylinderZ(-0.026, 0.024, -0.03, 0.012, 0.022, 0.66, 0.70, 0.76, specular: 0.74, weaponTex: .brushedSteel, ryExtra: 90)
        ctx.drawPart(.beveledBox, 0, 0.002, -0.19, 0.044, 0.046, 0.18, 0.14, 0.15, 0.17, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawCylinderZ(0, 0.008, -0.39, 0.020, 0.28, 0.19, 0.21, 0.25, specular: 0.56)
        ctx.drawPart(.unitCube, 0, 0.030, -0.45, 0.014, 0.030, 0.018, 0.18, 0.20, 0.23, specular: 0.45)
        ctx.drawPart(.beveledBox, 0, -0.072, -0.065, 0.026, 0.095, 0.052, 0.19, 0.21, 0.24, rx: 11, specular: 0.46)
        ctx.drawPart(.beveledBox, 0, -0.148, -0.092, 0.026, 0.080, 0.050, 0.18, 0.20, 0.23, rx: 26, specular: 0.46)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.056, gripZ: 0.098, triggerX: 0, triggerY: -0.034, triggerZ: 0.054)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.014, holdZ: -0.19)
    }

    private func drawFamas(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.012, 0.03, 0.046, 0.070, 0.40, 0.13, 0.14, 0.16, specular: 0.22, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.068, -0.05, 0.030, 0.086, 0.040, 0.12, 0.13, 0.15, rx: -18, specular: 0.18, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, 0.060, -0.03, 0.030, 0.018, 0.28, 0.15, 0.16, 0.19, specular: 0.26, weaponTex: .polymerMatte)
        ctx.drawPart(.unitCube, 0, 0.042, 0.09, 0.026, 0.032, 0.024, 0.15, 0.16, 0.19, specular: 0.26)
        ctx.drawPart(.unitCube, 0, 0.042, -0.15, 0.026, 0.032, 0.024, 0.15, 0.16, 0.19, specular: 0.26)
        ctx.drawPart(.beveledBox, 0, -0.084, 0.12, 0.024, 0.115, 0.048, 0.20, 0.22, 0.25, specular: 0.44)
        ctx.drawCylinderZ(0, 0.008, -0.32, 0.020, 0.28, 0.18, 0.20, 0.24, specular: 0.56)
        ctx.drawCylinderZ(-0.024, -0.016, -0.10, 0.010, 0.22, 0.16, 0.18, 0.20, specular: 0.44)
        ctx.drawCylinderZ(0.024, -0.016, -0.10, 0.010, 0.22, 0.16, 0.18, 0.20, specular: 0.44)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.056, gripZ: -0.05, triggerX: 0, triggerY: -0.034, triggerZ: -0.095)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.016, holdZ: -0.19)
    }

    private func drawScout(_ player: Combatant) {
        ctx.drawPart(.beveledBox, 0, -0.014, 0.04, 0.042, 0.052, 0.44, 0.28, 0.30, 0.33, specular: 0.24, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.054, 0.12, 0.028, 0.068, 0.038, 0.22, 0.24, 0.27, rx: -18, specular: 0.20, weaponTex: .polymerMatte)
        ctx.drawPart(.beveledBox, 0, -0.044, -0.04, 0.024, 0.036, 0.056, 0.15, 0.16, 0.19, specular: 0.38)
        ctx.drawPart(.beveledBox, 0, 0.020, 0.01, 0.032, 0.028, 0.19, 0.18, 0.20, 0.24, specular: 0.52)
        ctx.drawCylinderZ(-0.024, 0.022, 0.04, 0.009, 0.028, 0.74, 0.78, 0.84, specular: 0.78, weaponTex: .brushedSteel, ryExtra: 90)
        ctx.drawCylinderZ(0, 0.020, -0.36, 0.020, 0.54, 0.19, 0.21, 0.25, specular: 0.58)
        ctx.drawPart(.unitCube, 0, 0.042, 0.03, 0.020, 0.022, 0.016, 0.15, 0.17, 0.20, specular: 0.46)
        ctx.drawPart(.unitCube, 0, 0.042, -0.06, 0.020, 0.022, 0.016, 0.15, 0.17, 0.20, specular: 0.46)
        ctx.drawCylinderZ(0, 0.060, -0.03, 0.028, 0.22, 0.13, 0.14, 0.16, specular: 0.50)
        ctx.drawCylinderZ(0, 0.060, -0.14, 0.038, 0.060, 0.12, 0.13, 0.16, specular: 0.55)
        ctx.drawCylinderZ(0, 0.060, 0.082, 0.026, 0.006, 0.22, 0.65, 0.94, specular: 0.80, weaponTex: .brushedSteel, emissive: 0.28)
        ctx.drawRightTriggerHand(team: player.team, gripX: 0, gripY: -0.050, gripZ: 0.12, triggerX: 0, triggerY: -0.030, triggerZ: 0.074)
        ctx.drawLeftSupportHand(team: player.team, holdX: 0, holdY: -0.020, holdZ: -0.16)
    }

    private func drawMuzzleFlash(type: WeaponType, intensity: Float, clipAmmo: Int) {
        let flashZ: Float
        switch type {
        case .glock18, .usp45, .p228, .fiveSeven: flashZ = -0.18
        case .elites: flashZ = -0.19
        case .deagle: flashZ = -0.21
        case .mac10: flashZ = -0.34
        case .p90: flashZ = -0.36
        case .ump45: flashZ = -0.40
        case .mp5Navy: flashZ = -0.44
        case .m3Shotgun, .xm1014: flashZ = -0.60
        case .galil, .famas: flashZ = -0.54
        case .ak47, .m4a1, .m249: flashZ = -0.58
        case .scout: flashZ = -0.68
        case .awp: flashZ = -0.73
        default: flashZ = -0.46
        }
        let flashX: Float = type == .elites ? ((clipAmmo % 2 == 0) ? -0.40 : 0.02) : 0
        let flashY: Float
        switch type {
        case .m3Shotgun, .xm1014, .awp, .scout: flashY = 0.022
        case .m249: flashY = 0.012
        default: flashY = 0.008
        }
        let baseScale: Float
        switch type {
        case .awp, .m3Shotgun, .xm1014: baseScale = 1.25
        case .scout: baseScale = 1.12
        case .glock18, .usp45, .p228, .fiveSeven, .elites: baseScale = 0.72
        default: baseScale = 1.0
        }
        let s = baseScale * intensity

        ctx.drawPart(.smoothSphere, flashX, flashY, flashZ, 0.040 * s, 0.040 * s, 0.055 * s, 1.0, 0.96, 0.80, emissive: 1.0, specular: 0, weaponTex: nil)
        ctx.drawPart(.unitCube, flashX, flashY, flashZ - 0.025 * s, 0.018 * s, 0.145 * s, 0.036 * s, 1.0, 0.82, 0.30, rz: 12, emissive: 1.0, specular: 0, weaponTex: nil)
        ctx.drawPart(.unitCube, flashX, flashY, flashZ - 0.025 * s, 0.145 * s, 0.018 * s, 0.036 * s, 1.0, 0.78, 0.25, rz: 22, emissive: 1.0, specular: 0, weaponTex: nil)
        ctx.drawPart(.unitCube, flashX, flashY, flashZ - 0.045 * s, 0.024 * s, 0.024 * s, 0.130 * s, 1.0, 0.86, 0.38, emissive: 1.0, specular: 0, weaponTex: nil)
    }
}
