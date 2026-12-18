import Foundation
import simd

final class CharacterSceneRenderer {
    typealias DrawMeshFn = (
        _ shape: DynamicMeshShape,
        _ modelMatrix: simd_float4x4,
        _ r: Float, _ g: Float, _ b: Float, _ a: Float,
        _ emissive: Float,
        _ specular: Float,
        _ faceVariant: FaceVariant?,
        _ hairVariant: HairVariant?,
        _ bodyVariant: BodyVariant?
    ) -> Void

    private let drawMeshFn: DrawMeshFn

    private var baseMat = matIdentity()
    private var pelvisMat = matIdentity()
    private var upperMat = matIdentity()
    private var headMat = matIdentity()

    init(drawMeshFn: @escaping DrawMeshFn) {
        self.drawMeshFn = drawMeshFn
    }

    private func clamp(_ v: Float, _ lo: Float, _ hi: Float) -> Float {
        min(hi, max(lo, v))
    }

    private func normalizeSignedDeg(_ deg: Float) -> Float {
        var a = deg.truncatingRemainder(dividingBy: 360)
        if a > 180 { a -= 360 }
        if a < -180 { a += 360 }
        return a
    }

    func drawCombatant(_ c: Combatant, timeSec: Float) {
        if c.isPlayer && c.alive { return }
        let isCorpse = !c.alive && c.deathCorpseTimerSec > 0
        if !c.alive && !isCorpse { return }

        let hurt = c.hurtFlashTimer > 0
        let skinR: Float = hurt ? 1.0 : 0.91
        let skinG: Float = hurt ? 0.44 : 0.74
        let skinB: Float = hurt ? 0.44 : 0.63

        if isCorpse {
            drawCollapsedCorpse(c, timeSec: timeSec, hurt: hurt, skinR: skinR, skinG: skinG, skinB: skinB)
            return
        }

        let move = clamp(c.moveBlend, 0, 1.15)
        let shootPulse = clamp(c.shootStanceTimer / 0.36, 0, 1)
        let recoilKick: Float = c.muzzleFlashTimer > 0 ? 1.0 : (shootPulse * 0.45)
        let crouch = clamp(c.crouchBlend + shootPulse * 0.16 * (1 - c.crouchBlend), 0, 1)
        let airborne = !c.onGround

        let phase = c.walkCycle
        let strideBob: Float = airborne ? 0.03 : (((1 - cos(phase * 2)) * 0.5) * 0.032 * move * (1 - crouch * 0.4))
        let idleBreath: Float = sin(timeSec * 2.2 + c.idlePhase) * 0.005 * (1 - move * 0.6)
        let crouchDrop = crouch * 0.40
        let hipShiftZ: Float = -0.04 * crouch
        let hipSwayX: Float = airborne ? 0 : sin(phase) * 0.018 * move * (1 - crouch * 0.4)
        let hipYaw: Float = (airborne ? 0 : sin(phase) * 5.0 * move) - crouch * 12.0
        let torsoLeanX: Float = 6.5 + 5.0 * move + crouch * 16.0 + shootPulse * 3.5 - recoilKick * 2.8
        let torsoCounterYaw: Float = -hipYaw * 0.65

        // iOS world forward at yaw=0 is -Z, whereas local model faces +Z, so negate signed yaw delta
        let yawDiff = -clamp(normalizeSignedDeg(c.yawDeg - c.bodyYawDeg), -48, 48)
        let torsoLeadYaw = yawDiff * 0.55
        let headLeadYaw = yawDiff * 0.45
        let headPitch = clamp(c.pitchDeg * 0.48 - recoilKick * 3.0, -26, 26)

        baseMat = matTranslate(c.x, c.visualY, c.z) * matRotateY(180 - c.bodyYawDeg)

        pelvisMat = matTranslate(hipSwayX, strideBob + idleBreath - crouchDrop, hipShiftZ)
            * matRotateZ(c.strafeLeanDeg * 0.4)
            * matRotateY(hipYaw)

        upperMat = matTranslate(hipSwayX * 0.55, 0.86 + strideBob + idleBreath * 1.2 - crouchDrop, hipShiftZ * 0.8)
            * matRotateZ(c.strafeLeanDeg)
            * matRotateY(torsoCounterYaw + torsoLeadYaw)
            * matRotateX(torsoLeanX)
            * matTranslate(0, -0.86, 0)

        let headRelPitch = clamp(headPitch - torsoLeanX * 0.72, -36, 24)
        let tmpHead = matTranslate(0, 1.425, 0.006)
            * matRotateY(headLeadYaw - torsoCounterYaw)
            * matRotateX(headRelPitch)
            * matTranslate(0, -1.425, 0)
        headMat = upperMat * tmpHead

        if c.team == .counterTerrorist {
            drawSmoothCounterTerrorist(
                c, timeSec: timeSec, move: move, crouch: crouch, airborne: airborne, hurt: hurt,
                shootPulse: shootPulse, recoilKick: recoilKick, isCorpse: false, fallT: 0,
                skinR: skinR, skinG: skinG, skinB: skinB
            )
        } else if c.archetype == .tVelvetRebel {
            drawSmoothMaleTerrorist(
                c, timeSec: timeSec, move: move, crouch: crouch, airborne: airborne, hurt: hurt,
                shootPulse: shootPulse, recoilKick: recoilKick, isCorpse: false, fallT: 0,
                skinR: skinR, skinG: skinG, skinB: skinB
            )
        } else {
            drawBrightFemaleTerrorist(
                c, timeSec: timeSec, move: move, crouch: crouch, airborne: airborne, hurt: hurt,
                shootPulse: shootPulse, recoilKick: recoilKick, isCorpse: false, fallT: 0,
                skinR: skinR, skinG: skinG, skinB: skinB
            )
        }
    }

    private func drawCollapsedCorpse(
        _ c: Combatant, timeSec: Float, hurt: Boolean,
        skinR: Float, skinG: Float, skinB: Float
    ) {
        let rawT = clamp(c.deathElapsedSec / 0.42, 0, 1)
        let inv = 1 - rawT
        let fallT = 1 - inv * inv * inv
        let fallPitch: Float = (c.deathFallBackward ? -86 : 86) * fallT
        let groundLift: Float = 0.14 * fallT
        let kneeRelax: Float = 18 * fallT
        let crouch = clamp(c.crouchBlend * (1 - fallT), 0, 1)

        baseMat = matTranslate(c.x, c.visualY + groundLift, c.z)
            * matRotateY(180 - c.bodyYawDeg)
            * matRotateZ(c.deathSideRollDeg * fallT)
            * matRotateX(fallPitch)

        pelvisMat = matTranslate(0, -crouch * 0.34, 0)
        upperMat = matTranslate(0, 0.86 - crouch * 0.34, 0)
            * matRotateX((c.deathFallBackward ? -6 : 8) * fallT)
            * matTranslate(0, -0.86, 0)
        let tmpHead = matTranslate(0, 1.425, 0)
            * matRotateX((c.deathFallBackward ? -10 : 12) * fallT)
            * matTranslate(0, -1.425, 0)
        headMat = upperMat * tmpHead

        if c.team == .counterTerrorist {
            drawSmoothCounterTerrorist(
                c, timeSec: timeSec, move: 0, crouch: crouch, airborne: false, hurt: hurt,
                shootPulse: 0, recoilKick: 0, isCorpse: true, fallT: fallT,
                skinR: skinR, skinG: skinG, skinB: skinB, corpseKneeRelax: kneeRelax
            )
        } else if c.archetype == .tVelvetRebel {
            drawSmoothMaleTerrorist(
                c, timeSec: timeSec, move: 0, crouch: crouch, airborne: false, hurt: hurt,
                shootPulse: 0, recoilKick: 0, isCorpse: true, fallT: fallT,
                skinR: skinR, skinG: skinG, skinB: skinB, corpseKneeRelax: kneeRelax
            )
        } else {
            drawBrightFemaleTerrorist(
                c, timeSec: timeSec, move: 0, crouch: crouch, airborne: false, hurt: hurt,
                shootPulse: 0, recoilKick: 0, isCorpse: true, fallT: fallT,
                skinR: skinR, skinG: skinG, skinB: skinB, corpseKneeRelax: kneeRelax
            )
        }
    }

    private func computeLegAngles(
        legPhase: Float, move: Float, crouch: Float, airborne: Bool, isLeft: Bool, corpseKneeRelax: Float = 0
    ) -> (Float, Float, Float) {
        if airborne {
            return isLeft ? (-28, 48, -16) : (-12, 28, -10)
        }
        let moveAmt = clamp(move, 0, 1)
        let idleHip: Float = isLeft ? -16 : -12
        let idleKnee: Float = isLeft ? 28 : 24

        let walkHip: Float = -12 + sin(legPhase) * 28 * moveAmt
        let swingLift: Float = (sin(legPhase + 0.85) + 1) * 0.5
        let walkKnee: Float = 20 + swingLift * 36 * moveAmt

        let standHip = idleHip * (1 - moveAmt) + walkHip * moveAmt
        let standKnee = idleKnee * (1 - moveAmt) + walkKnee * moveAmt

        let crouchHip: Float = isLeft ? -62 : -18
        let crouchKnee: Float = isLeft ? 68 : 88
        let crouchAnkle: Float = isLeft ? -6 : -52

        let hipSwing = standHip * (1 - crouch) + crouchHip * crouch
        let kneeBend = clamp(standKnee * (1 - crouch) + crouchKnee * crouch + corpseKneeRelax, 0, 94)
        let standAnkle = -(standHip + standKnee) * 0.92
        let anklePitch = standAnkle * (1 - crouch) + crouchAnkle * crouch
        return (hipSwing, kneeBend, anklePitch)
    }

    private func drawSmoothCounterTerrorist(
        _ c: Combatant, timeSec: Float, move: Float, crouch: Float, airborne: Bool, hurt: Bool,
        shootPulse: Float, recoilKick: Float, isCorpse: Bool, fallT: Float,
        skinR: Float, skinG: Float, skinB: Float, corpseKneeRelax: Float = 0
    ) {
        let shade: Float
        switch c.archetype {
        case .ctSwatCaptain: shade = 1.00
        case .ctCyberEnforcer: shade = 1.08
        default: shade = 0.92
        }
        let navyR: Float = hurt ? 0.68 : 0.11 * shade
        let navyG: Float = hurt ? 0.24 : 0.17 * shade
        let navyB: Float = hurt ? 0.34 : 0.31 * shade
        let armorR: Float = hurt ? 0.56 : 0.09
        let armorG: Float = hurt ? 0.18 : 0.10
        let armorB: Float = hurt ? 0.20 : 0.12
        let bootR: Float = hurt ? 0.50 : 0.10
        let bootG: Float = hurt ? 0.18 : 0.10
        let bootB: Float = hurt ? 0.20 : 0.11

        for side: Float in [-0.100, 0.100] {
            let isRight = side < 0
            let legPhase = isRight ? c.walkCycle : (c.walkCycle + Float.pi)
            let (hipAngle, kneeAngle, ankleAngle) = computeLegAngles(
                legPhase: legPhase, move: move, crouch: crouch, airborne: airborne, isLeft: isRight, corpseKneeRelax: corpseKneeRelax
            )
            drawSmoothLeg(
                pelvisMat, hipX: side, hipY: 0.80,
                hipAngle: hipAngle, kneeAngle: kneeAngle, ankleAngle: ankleAngle,
                thighScale: 0.146, shinScale: 0.132,
                thighR: navyR, thighG: navyG, thighB: navyB, thighTex: .tacticalWeave,
                shinR: navyR, shinG: navyG, shinB: navyB, shinTex: .tacticalWeave,
                bootR: bootR, bootG: bootG, bootB: bootB,
                showKneePad: true, padR: armorR, padG: armorG, padB: armorB,
                showCargoPocket: false, showHolster: isRight, holsterColor: (armorR, armorG, armorB)
            )
        }

        drawShapeOn(pelvisMat, .cylinder, 0, 0.825, 0, 0.318, 0.165, 0.228, navyR, navyG, navyB, bodyVariant: .tacticalWeave)
        drawShapeOn(pelvisMat, .cylinder, 0, 0.885, 0, 0.324, 0.050, 0.232, armorR, armorG, armorB, bodyVariant: .matteLeather)

        drawShapeOn(upperMat, .cylinder, 0, 0.990, 0, 0.295, 0.215, 0.212, navyR, navyG, navyB, bodyVariant: .tacticalWeave)
        drawShapeOn(upperMat, .taperedDown, 0, 1.215, 0, 0.395, 0.325, 0.244, navyR, navyG, navyB, bodyVariant: .tacticalWeave)
        drawShapeOn(upperMat, .beveledBox, 0, 1.218, 0.010, 0.355, 0.268, 0.252, armorR, armorG, armorB, bodyVariant: .matteLeather)
        drawShapeOn(upperMat, .beveledBox, -0.068, 1.135, 0.140, 0.068, 0.092, 0.042, armorR * 1.3, armorG * 1.3, armorB * 1.3, bodyVariant: .tacticalWeave)
        drawShapeOn(upperMat, .beveledBox, 0.068, 1.135, 0.140, 0.068, 0.092, 0.042, armorR * 1.3, armorG * 1.3, armorB * 1.3, bodyVariant: .tacticalWeave)
        drawShapeOn(upperMat, .beveledBox, 0, 1.215, -0.155, 0.215, 0.235, 0.105, armorR * 1.35, armorG * 1.45, armorB * 1.65, bodyVariant: .tacticalWeave)
        drawRotatedShapeOn(upperMat, .cylinder, 0, 1.348, -0.148, 0, 0, 90, 0.072, 0.195, 0.072, armorR * 1.2, armorG * 1.3, armorB * 1.5, bodyVariant: .matteLeather)
        drawShapeOn(upperMat, .limbCapsule, 0, 1.400, 0, 0.118, 0.190, 0.118, 0.10, 0.11, 0.14, bodyVariant: .tacticalWeave)

        let fg: Float = hurt ? 0.55 : 1.0
        drawShapeOn(headMat, .headSphere, 0, 1.525, 0, 0.168, 0.228, 0.190, 1.0, fg, fg, emissive: 0.03, faceVariant: .ctPoliceModel)
        drawShapeOn(headMat, .headSphere, 0, 1.585, -0.008, 0.205, 0.165, 0.222, navyR * 1.15, navyG * 1.12, navyB * 1.08, bodyVariant: .tacticalWeave)
        drawShapeOn(headMat, .cylinder, 0, 1.548, -0.010, 0.208, 0.030, 0.224, navyR * 0.9, navyG * 0.9, navyB * 0.9, bodyVariant: .matteLeather)
        drawRotatedShapeOn(
            headMat, .armorPad,
            0, 1.542, 0.095, -4, 0, 0,
            0.158, 0.078, 0.044,
            hurt ? 0.90 : 0.22, hurt ? 0.45 : 0.62, hurt ? 0.65 : 0.98,
            emissive: 0.24, specular: 0.92
        )

        drawSmoothArmsAndGun(
            c, timeSec: timeSec, move: move, shootPulse: shootPulse, recoilKick: recoilKick,
            isCorpse: isCorpse, fallT: fallT,
            upperArmR: navyR, upperArmG: navyG, upperArmB: navyB, upperArmTex: .tacticalWeave,
            forearmR: navyR, forearmG: navyG, forearmB: navyB, forearmTex: .tacticalWeave,
            gloveR: armorR, gloveG: armorG, gloveB: armorB,
            shoulderSpan: 0.210, armThickness: 0.090, showShoulderPads: true, padColor: (armorR, armorG, armorB)
        )
    }

    private func drawBrightFemaleTerrorist(
        _ c: Combatant, timeSec: Float, move: Float, crouch: Float, airborne: Bool, hurt: Bool,
        shootPulse: Float, recoilKick: Float, isCorpse: Bool, fallT: Float,
        skinR: Float, skinG: Float, skinB: Float, corpseKneeRelax: Float = 0
    ) {
        let isWhiteMedic = c.archetype == .tCrimsonIdol

        let topR: Float = hurt ? 0.98 : (isWhiteMedic ? 0.95 : 0.93)
        let topG: Float = hurt ? 0.50 : (isWhiteMedic ? 0.96 : 0.97)
        let topB: Float = hurt ? 0.50 : (isWhiteMedic ? 0.98 : 1.00)

        let skirtR: Float = hurt ? 0.96 : (isWhiteMedic ? 0.94 : 0.82)
        let skirtG: Float = hurt ? 0.48 : (isWhiteMedic ? 0.95 : 0.90)
        let skirtB: Float = hurt ? 0.52 : (isWhiteMedic ? 0.97 : 0.98)

        let thighR: Float = hurt ? 0.72 : (isWhiteMedic ? 0.22 : skinR)
        let thighG: Float = hurt ? 0.34 : (isWhiteMedic ? 0.21 : skinG)
        let thighB: Float = hurt ? 0.34 : (isWhiteMedic ? 0.24 : skinB)
        let thighTex: BodyVariant = isWhiteMedic ? .tacticalWeave : .skinWarm

        let bootR: Float = hurt ? 0.75 : (isWhiteMedic ? 0.22 : 0.92)
        let bootG: Float = hurt ? 0.38 : (isWhiteMedic ? 0.20 : 0.90)
        let bootB: Float = hurt ? 0.38 : (isWhiteMedic ? 0.19 : 0.88)

        let rigR: Float = hurt ? 0.70 : (isWhiteMedic ? 0.26 : 0.72)
        let rigG: Float = hurt ? 0.32 : (isWhiteMedic ? 0.28 : 0.75)
        let rigB: Float = hurt ? 0.32 : (isWhiteMedic ? 0.24 : 0.80)

        for side: Float in [-0.088, 0.088] {
            let isRight = side < 0
            let legPhase = isRight ? c.walkCycle : (c.walkCycle + Float.pi)
            let (hipAngle, kneeAngle, ankleAngle) = computeLegAngles(
                legPhase: legPhase, move: move, crouch: crouch, airborne: airborne, isLeft: isRight, corpseKneeRelax: corpseKneeRelax
            )
            drawSmoothLeg(
                pelvisMat, hipX: side, hipY: 0.80,
                hipAngle: hipAngle, kneeAngle: kneeAngle, ankleAngle: ankleAngle,
                thighScale: 0.122, shinScale: 0.104,
                thighR: thighR, thighG: thighG, thighB: thighB, thighTex: thighTex,
                shinR: isWhiteMedic ? thighR : bootR,
                shinG: isWhiteMedic ? thighG : bootG,
                shinB: isWhiteMedic ? thighB : bootB,
                shinTex: isWhiteMedic ? thighTex : .matteLeather,
                bootR: bootR, bootG: bootG, bootB: bootB,
                showKneePad: false, padR: rigR, padG: rigG, padB: rigB,
                showCargoPocket: false, showHolster: isWhiteMedic && isRight, holsterColor: (rigR, rigG, rigB)
            )
        }

        drawShapeOn(pelvisMat, .sculptedPelvis, 0, 0.825, 0, 0.305, 0.170, 0.230, skirtR, skirtG, skirtB, bodyVariant: .cosplayCloth)
        let skirtShape: DynamicMeshShape = isWhiteMedic ? .fittedMiniskirt : .pleatedSkirt
        drawShapeOn(pelvisMat, skirtShape, 0, 0.765, 0, 0.340, 0.295, 0.295, skirtR, skirtG, skirtB, bodyVariant: .cosplayCloth)
        drawShapeOn(pelvisMat, .cylinder, 0, 0.892, 0, 0.280, 0.045, 0.215, rigR, rigG, rigB, bodyVariant: .matteLeather)
        drawShapeOn(pelvisMat, .beveledBox, 0.155, 0.875, 0.01, 0.055, 0.080, 0.072, rigR, rigG, rigB, bodyVariant: .matteLeather)

        drawShapeOn(upperMat, .sculptedMidriff, 0, 1.005, 0, 0.268, 0.225, 0.205, topR, topG, topB, bodyVariant: .cosplayCloth)
        drawShapeOn(upperMat, .sculptedTorso, 0, 1.222, 0, 0.322, 0.308, 0.238, topR, topG, topB, bodyVariant: .cosplayCloth)
        drawShapeOn(upperMat, .beveledBox, -0.058, 1.095, 0.122, 0.055, 0.072, 0.036, rigR, rigG, rigB, bodyVariant: .tacticalWeave)
        drawShapeOn(upperMat, .beveledBox, 0.058, 1.095, 0.122, 0.055, 0.072, 0.036, rigR, rigG, rigB, bodyVariant: .tacticalWeave)
        drawShapeOn(upperMat, .limbCapsule, 0, 1.400, 0, 0.088, 0.185, 0.088, skinR * 0.97, skinG * 0.95, skinB * 0.95, bodyVariant: .skinWarm)

        let fg: Float = hurt ? 0.55 : 1.0
        drawShapeOn(headMat, .headSphere, 0, 1.520, 0, 0.156, 0.214, 0.178, 1.0, fg, fg, emissive: 0.04, faceVariant: .terroristFemale)
        let hairVar: HairVariant = isWhiteMedic ? .chestnutSilk : .crimsonOmbre
        drawShapeOn(headMat, .headSphere, 0, 1.560, -0.018, 0.168, 0.170, 0.188, 1.0, fg, fg, hairVariant: hairVar)
        drawRotatedShapeOn(headMat, .limbCapsule, 0, 1.470, -0.095, 18, 0, 0, 0.096, 0.235, 0.068, 1.0, fg, fg, hairVariant: hairVar)

        if isWhiteMedic {
            drawRotatedShapeOn(headMat, .cylinder, 0.022, 1.630, -0.012, -10, 0, -16, 0.195, 0.068, 0.205, 0.72, 0.16, 0.18, bodyVariant: .cosplayCloth)
        } else {
            drawShapeOn(headMat, .cylinder, 0, 1.590, -0.008, 0.176, 0.024, 0.192, 0.95, 0.96, 0.98, bodyVariant: .cosplayCloth)
        }

        drawSmoothArmsAndGun(
            c, timeSec: timeSec, move: move, shootPulse: shootPulse, recoilKick: recoilKick,
            isCorpse: isCorpse, fallT: fallT,
            upperArmR: topR, upperArmG: topG, upperArmB: topB, upperArmTex: .cosplayCloth,
            forearmR: isWhiteMedic ? skinR : topR,
            forearmG: isWhiteMedic ? skinG : topG,
            forearmB: isWhiteMedic ? skinB : topB,
            forearmTex: isWhiteMedic ? .skinWarm : .cosplayCloth,
            gloveR: 0.20, gloveG: 0.20, gloveB: 0.22,
            shoulderSpan: 0.174, armThickness: 0.066, showShoulderPads: false,
            redArmband: isWhiteMedic
        )
    }

    private func drawSmoothMaleTerrorist(
        _ c: Combatant, timeSec: Float, move: Float, crouch: Float, airborne: Bool, hurt: Bool,
        shootPulse: Float, recoilKick: Float, isCorpse: Bool, fallT: Float,
        skinR: Float, skinG: Float, skinB: Float, corpseKneeRelax: Float = 0
    ) {
        let topR: Float = hurt ? 0.96 : 0.92
        let topG: Float = hurt ? 0.48 : 0.94
        let topB: Float = hurt ? 0.48 : 0.96
        let pantsR: Float = hurt ? 0.68 : 0.24
        let pantsG: Float = hurt ? 0.25 : 0.25
        let pantsB: Float = hurt ? 0.25 : 0.28
        let rigR: Float = 0.14, rigG: Float = 0.14, rigB: Float = 0.16

        for side: Float in [-0.100, 0.100] {
            let isRight = side < 0
            let legPhase = isRight ? c.walkCycle : (c.walkCycle + Float.pi)
            let (hipAngle, kneeAngle, ankleAngle) = computeLegAngles(
                legPhase: legPhase, move: move, crouch: crouch, airborne: airborne, isLeft: isRight, corpseKneeRelax: corpseKneeRelax
            )
            drawSmoothLeg(
                pelvisMat, hipX: side, hipY: 0.80,
                hipAngle: hipAngle, kneeAngle: kneeAngle, ankleAngle: ankleAngle,
                thighScale: 0.156, shinScale: 0.142,
                thighR: pantsR, thighG: pantsG, thighB: pantsB, thighTex: .tacticalWeave,
                shinR: pantsR, shinG: pantsG, shinB: pantsB, shinTex: .tacticalWeave,
                bootR: 0.11, bootG: 0.10, bootB: 0.10,
                showKneePad: false, padR: rigR, padG: rigG, padB: rigB,
                showCargoPocket: true, showHolster: false
            )
        }

        drawShapeOn(pelvisMat, .cylinder, 0, 0.825, 0, 0.328, 0.165, 0.232, pantsR, pantsG, pantsB, bodyVariant: .tacticalWeave)
        drawShapeOn(pelvisMat, .cylinder, 0, 0.885, 0, 0.332, 0.048, 0.236, rigR, rigG, rigB, bodyVariant: .matteLeather)

        drawShapeOn(upperMat, .cylinder, 0, 0.990, 0, 0.300, 0.215, 0.214, topR, topG, topB, bodyVariant: .urbanCamoGrey)
        drawShapeOn(upperMat, .taperedDown, 0, 1.215, 0, 0.398, 0.325, 0.246, topR, topG, topB, bodyVariant: .urbanCamoGrey)
        drawShapeOn(upperMat, .beveledBox, 0.068, 1.155, 0.118, 0.112, 0.105, 0.036, rigR, rigG, rigB, bodyVariant: .tacticalWeave)
        drawShapeOn(upperMat, .limbCapsule, 0, 1.400, 0, 0.114, 0.190, 0.114, 0.11, 0.11, 0.13, bodyVariant: .tacticalWeave)

        let fg: Float = hurt ? 0.55 : 1.0
        drawShapeOn(headMat, .headSphere, 0, 1.525, 0, 0.168, 0.228, 0.190, 1.0, fg, fg, emissive: 0.03, faceVariant: .terroristMasked)
        drawShapeOn(headMat, .beveledBox, -0.034, 1.534, 0.094, 0.048, 0.028, 0.016, 0.03, 0.03, 0.05, emissive: 0.04, specular: 0.72)
        drawShapeOn(headMat, .beveledBox, 0.034, 1.534, 0.094, 0.048, 0.028, 0.016, 0.03, 0.03, 0.05, emissive: 0.04, specular: 0.72)

        drawSmoothArmsAndGun(
            c, timeSec: timeSec, move: move, shootPulse: shootPulse, recoilKick: recoilKick,
            isCorpse: isCorpse, fallT: fallT,
            upperArmR: topR, upperArmG: topG, upperArmB: topB, upperArmTex: .urbanCamoGrey,
            forearmR: topR, forearmG: topG, forearmB: topB, forearmTex: .urbanCamoGrey,
            gloveR: 0.13, gloveG: 0.13, gloveB: 0.15,
            shoulderSpan: 0.210, armThickness: 0.090, showShoulderPads: false
        )
    }

    private func drawSmoothLeg(
        _ parentMat: simd_float4x4, hipX: Float, hipY: Float,
        hipAngle: Float, kneeAngle: Float, ankleAngle: Float,
        thighScale: Float, shinScale: Float,
        thighR: Float, thighG: Float, thighB: Float, thighTex: BodyVariant,
        shinR: Float, shinG: Float, shinB: Float, shinTex: BodyVariant,
        bootR: Float, bootG: Float, bootB: Float,
        showKneePad: Bool, padR: Float, padG: Float, padB: Float,
        showCargoPocket: Bool, showHolster: Bool = false,
        holsterColor: (Float, Float, Float) = (0.10, 0.10, 0.12)
    ) {
        var limbMat = matTranslate(hipX, hipY, 0) * matRotateX(hipAngle)

        drawFromMatrix(parentMat, limbMat, .smoothSphere, 0, -0.01, 0, thighScale * 0.92, 0.11, thighScale * 0.92, thighR, thighG, thighB, bodyVariant: thighTex)
        drawFromMatrix(parentMat, limbMat, .limbCapsule, 0, -0.195, 0, thighScale, 0.415, thighScale, thighR, thighG, thighB, bodyVariant: thighTex)

        if showCargoPocket {
            let sideSign: Float = hipX >= 0 ? 1 : -1
            drawFromMatrix(parentMat, limbMat, .beveledBox, sideSign * (thighScale * 0.44), -0.195, 0.004, 0.034, 0.122, 0.084, thighR * 0.88, thighG * 0.88, thighB * 0.88, bodyVariant: thighTex)
        }
        if showHolster {
            let (hr, hg, hb) = holsterColor
            drawFromMatrix(parentMat, limbMat, .beveledBox, -thighScale * 0.46, -0.175, 0.005, 0.034, 0.115, 0.064, hr, hg, hb, bodyVariant: .matteLeather)
        }

        limbMat = limbMat * matTranslate(0, -0.390, 0) * matRotateX(kneeAngle)

        if showKneePad {
            drawFromMatrix(parentMat, limbMat, .armorPad, 0, -0.008, shinScale * 0.40, shinScale * 0.78, 0.100, 0.052, padR, padG, padB, bodyVariant: .matteLeather)
        }
        drawFromMatrix(parentMat, limbMat, .anatomicalCalf, 0, -0.185, 0, shinScale, 0.400, shinScale, shinR, shinG, shinB, bodyVariant: shinTex)

        limbMat = limbMat * matTranslate(0, -0.370, 0) * matRotateX(ankleAngle)
        drawFromMatrix(parentMat, limbMat, .sculptedShoe, 0, -0.025, 0.042, shinScale * 0.82, 0.088, 0.205, bootR, bootG, bootB, bodyVariant: .matteLeather)
    }

    private func drawSmoothArmsAndGun(
        _ c: Combatant, timeSec: Float, move: Float, shootPulse: Float, recoilKick: Float,
        isCorpse: Bool, fallT: Float,
        upperArmR: Float, upperArmG: Float, upperArmB: Float, upperArmTex: BodyVariant,
        forearmR: Float, forearmG: Float, forearmB: Float, forearmTex: BodyVariant,
        gloveR: Float, gloveG: Float, gloveB: Float,
        shoulderSpan: Float, armThickness: Float, showShoulderPads: Bool,
        padColor: (Float, Float, Float) = (0.10, 0.11, 0.13),
        redArmband: Bool = false
    ) {
        drawShapeOn(upperMat, .smoothSphere, shoulderSpan, 1.295, 0, armThickness, armThickness, armThickness, upperArmR, upperArmG, upperArmB, bodyVariant: upperArmTex)
        drawShapeOn(upperMat, .smoothSphere, -shoulderSpan, 1.295, 0, armThickness, armThickness, armThickness, upperArmR, upperArmG, upperArmB, bodyVariant: upperArmTex)

        if isCorpse {
            let rElbowX = shoulderSpan + 0.04 + 0.10 * fallT
            let rElbowY: Float = 1.12
            let rElbowZ: Float = 0.05
            let rHandX = shoulderSpan + 0.09 + 0.18 * fallT
            let rHandY = 0.96 + 0.08 * fallT
            let rHandZ: Float = 0.09
            drawAngledCapsule(upperMat, shoulderSpan, 1.295, 0, rElbowX, rElbowY, rElbowZ, armThickness, upperArmR, upperArmG, upperArmB, upperArmTex)
            drawAngledCapsule(upperMat, rElbowX, rElbowY, rElbowZ, rHandX, rHandY, rHandZ, armThickness * 0.85, forearmR, forearmG, forearmB, forearmTex)
            drawShapeOn(upperMat, .smoothSphere, rHandX, rHandY, rHandZ, 0.064, 0.060, 0.064, gloveR, gloveG, gloveB, bodyVariant: .matteLeather)

            let lElbowX = -shoulderSpan - 0.04 - 0.10 * fallT
            let lElbowY: Float = 1.12
            let lElbowZ: Float = 0.04
            let lHandX = -shoulderSpan - 0.09 - 0.18 * fallT
            let lHandY = 0.97 + 0.08 * fallT
            let lHandZ: Float = 0.07
            drawAngledCapsule(upperMat, -shoulderSpan, 1.295, 0, lElbowX, lElbowY, lElbowZ, armThickness, upperArmR, upperArmG, upperArmB, upperArmTex)
            drawAngledCapsule(upperMat, lElbowX, lElbowY, lElbowZ, lHandX, lHandY, lHandZ, armThickness * 0.85, forearmR, forearmG, forearmB, forearmTex)
            drawShapeOn(upperMat, .smoothSphere, lHandX, lHandY, lHandZ, 0.064, 0.060, 0.064, gloveR, gloveG, gloveB, bodyVariant: .matteLeather)
            return
        }

        let wt = c.activeWeapon().type
        let aim = clamp(max(c.aimBlend, shootPulse), 0, 1)
        let walkSwayX = sin(c.walkCycle * 0.5) * 0.014 * move
        let walkBobY = cos(c.walkCycle * 2) * 0.014 * move + sin(timeSec * 2.3 + c.idlePhase) * 0.005
        let recoilZ = -0.050 * recoilKick
        let recoilUpY = 0.018 * recoilKick
        let reloadDropY: Float = c.reloadTimerSec > 0 ? (-0.08 + sin(c.reloadTimerSec * 6) * 0.022) : 0
        let shiftY = walkBobY + reloadDropY + recoilUpY

        let rElbowX = shoulderSpan + 0.02 + walkSwayX * 0.4
        let rElbowY = (1.105 + 0.065 * aim) + shiftY * 0.6
        let rElbowZ = 0.065 + 0.055 * aim
        let rHandX = (0.140 - 0.042 * aim) + walkSwayX
        let rHandY = (1.035 + 0.115 * aim) + shiftY
        let rHandZ = (0.245 + 0.070 * aim) + recoilZ

        drawAngledCapsule(upperMat, shoulderSpan, 1.295, 0.01, rElbowX, rElbowY, rElbowZ, armThickness, upperArmR, upperArmG, upperArmB, upperArmTex)
        drawAngledCapsule(upperMat, rElbowX, rElbowY, rElbowZ, rHandX, rHandY, rHandZ, armThickness * 0.84, forearmR, forearmG, forearmB, forearmTex)
        drawShapeOn(upperMat, .smoothSphere, rHandX, rHandY, rHandZ, 0.062, 0.058, 0.066, gloveR, gloveG, gloveB, bodyVariant: .matteLeather)

        let lElbowX = -shoulderSpan - 0.01 + walkSwayX * 0.4
        let lElbowY = (1.095 + 0.065 * aim) + shiftY * 0.6
        let lElbowZ = 0.105 + 0.055 * aim
        let lHandX = (-0.010 + 0.042 * aim) + walkSwayX
        let lHandY = (1.045 + 0.110 * aim) + shiftY
        let lHandZ = (0.345 + 0.070 * aim) + recoilZ

        drawAngledCapsule(upperMat, -shoulderSpan, 1.295, 0.01, lElbowX, lElbowY, lElbowZ, armThickness, upperArmR, upperArmG, upperArmB, upperArmTex)
        drawAngledCapsule(upperMat, lElbowX, lElbowY, lElbowZ, lHandX, lHandY, lHandZ, armThickness * 0.82, forearmR, forearmG, forearmB, forearmTex)
        drawShapeOn(upperMat, .smoothSphere, lHandX, lHandY, lHandZ, 0.062, 0.058, 0.066, gloveR, gloveG, gloveB, bodyVariant: .matteLeather)

        if showShoulderPads {
            let (pr, pg, pb) = padColor
            drawRotatedShapeOn(upperMat, .armorPad, shoulderSpan + 0.025, 1.275, 0, 0, 90, 0, 0.088, 0.095, 0.044, pr, pg, pb, bodyVariant: .matteLeather)
            drawRotatedShapeOn(upperMat, .armorPad, -shoulderSpan - 0.025, 1.275, 0, 0, -90, 0, 0.088, 0.095, 0.044, pr, pg, pb, bodyVariant: .matteLeather)
        }
        if redArmband {
            drawShapeOn(upperMat, .cylinder, -shoulderSpan - 0.01, 1.230, 0.025, armThickness * 1.08, 0.048, armThickness * 1.08, 0.78, 0.16, 0.16, bodyVariant: .cosplayCloth)
        }

        let gx = (rHandX + lHandX) * 0.5 + 0.012
        let gy = (rHandY + lHandY) * 0.5 + 0.018
        let gz = (rHandZ + lHandZ) * 0.5 + 0.045
        let pitchDeg: Float = 4 * (1 - aim) - recoilKick * 5.0
        let yawDeg: Float = -10 * (1 - aim)

        switch wt {
        case .knife:
            drawWeaponPart(upperMat, .knifeBlade, rHandX, rHandY + 0.02, rHandZ + 0.09, -12, 0, 0.018, 0.032, 0.18, 0.75, 0.78, 0.82)
        case .heGrenade:
            drawWeaponPart(upperMat, .smoothSphere, rHandX, rHandY + 0.02, rHandZ + 0.04, 0, 0, 0.080, 0.100, 0.080, 0.24, 0.36, 0.20)
        case .smokeGrenade:
            drawWeaponPart(upperMat, .cylinder, rHandX, rHandY + 0.02, rHandZ + 0.04, 0, 0, 0.070, 0.130, 0.070, 0.42, 0.48, 0.54)
        case .awp, .scout:
            let isScout = wt == .scout
            let bodyR: Float = isScout ? 0.28 : 0.18
            let bodyG: Float = isScout ? 0.30 : 0.34
            let bodyB: Float = isScout ? 0.33 : 0.18
            drawWeaponPart(upperMat, .beveledBox, gx, gy, gz + 0.02, pitchDeg, yawDeg, 0.050, 0.078, 0.48, bodyR, bodyG, bodyB)
            drawWeaponPart(upperMat, .cylinder, gx, gy + 0.01, gz + 0.26, pitchDeg + 90, yawDeg, 0.026, 0.36, 0.026, 0.16, 0.17, 0.20)
            drawWeaponPart(upperMat, .cylinder, gx, gy + 0.068, gz + 0.02, pitchDeg + 90, yawDeg, 0.036, 0.20, 0.036, 0.09, 0.10, 0.12)
        case .ak47, .sg552:
            drawWeaponPart(upperMat, .beveledBox, gx, gy, gz, pitchDeg, yawDeg, 0.050, 0.080, 0.42, 0.14, 0.14, 0.16)
            drawWeaponPart(upperMat, .beveledBox, gx, gy - 0.01, gz + 0.11, pitchDeg, yawDeg, 0.052, 0.064, 0.18, 0.54, 0.28, 0.12)
            drawWeaponPart(upperMat, .cylinder, gx, gy + 0.01, gz + 0.25, pitchDeg + 90, yawDeg, 0.024, 0.22, 0.024, 0.17, 0.18, 0.20)
        case .tmp:
            drawWeaponPart(upperMat, .beveledBox, gx, gy, gz, pitchDeg, yawDeg, 0.044, 0.068, 0.22, 0.17, 0.19, 0.18)
            drawWeaponPart(upperMat, .cylinder, gx, gy + 0.01, gz + 0.20, pitchDeg + 90, yawDeg, 0.038, 0.22, 0.038, 0.12, 0.13, 0.15)
        case .mac10:
            drawWeaponPart(upperMat, .beveledBox, rHandX, rHandY + 0.02, rHandZ + 0.07, pitchDeg, yawDeg * 0.4, 0.044, 0.068, 0.22, 0.18, 0.20, 0.23)
            drawWeaponPart(upperMat, .cylinder, rHandX, rHandY + 0.02, rHandZ + 0.19, pitchDeg + 90, yawDeg * 0.4, 0.024, 0.12, 0.024, 0.20, 0.22, 0.25)
        case .elites:
            drawWeaponPart(upperMat, .beveledBox, rHandX, rHandY + 0.02, rHandZ + 0.07, pitchDeg, yawDeg * 0.3, 0.034, 0.056, 0.21, 0.22, 0.25, 0.29)
            drawWeaponPart(upperMat, .beveledBox, lHandX, lHandY + 0.02, lHandZ + 0.07, pitchDeg, -yawDeg * 0.3, 0.034, 0.056, 0.21, 0.22, 0.25, 0.29)
        case .glock18, .usp45, .deagle, .p228, .fiveSeven:
            let pr: Float = wt == .deagle ? 0.72 : 0.20
            let pg: Float = wt == .deagle ? 0.75 : 0.22
            let pb: Float = wt == .deagle ? 0.80 : 0.26
            drawWeaponPart(upperMat, .beveledBox, rHandX, rHandY + 0.02, rHandZ + 0.07, pitchDeg, yawDeg * 0.4, 0.036, 0.058, 0.21, pr, pg, pb)
        default:
            drawWeaponPart(upperMat, .beveledBox, gx, gy, gz, pitchDeg, yawDeg, 0.048, 0.076, 0.40, 0.14, 0.16, 0.20)
            drawWeaponPart(upperMat, .cylinder, gx, gy + 0.01, gz + 0.23, pitchDeg + 90, yawDeg, 0.024, 0.20, 0.024, 0.18, 0.20, 0.23)
        }

        let showFlash = c.muzzleFlashTimer > 0 &&
            wt != .heGrenade &&
            wt != .smokeGrenade &&
            wt != .knife &&
            wt != .tmp &&
            !(c.activeWeapon().silenced && wt.hasSilencer)
        if showFlash {
            drawShapeOn(upperMat, .smoothSphere, gx, gy + 0.01, gz + 0.39, 0.18, 0.18, 0.22, 1.0, 0.80, 0.24, emissive: 1.0)
        }
    }

    func drawHostage(_ h: HostageEntity, timeSec: Float) {
        if !h.alive || h.rescued { return }
        let moving = h.followingPlayerId != nil
        let move: Float = moving ? 0.9 : 0
        let fid = Float(h.id)
        let bobY: Float = moving ? (((1 - cos(h.walkCycle * 2)) * 0.5) * 0.030) : sin(timeSec * 2.1 + fid) * 0.005
        let wave: Float = !moving ? sin(timeSec * 2.4 + fid) * 0.035 : sin(h.walkCycle) * 0.08
        let skinR: Float = 0.90, skinG: Float = 0.74, skinB: Float = 0.62

        let shirtR: Float, shirtG: Float, shirtB: Float
        let tieR: Float, tieG: Float, tieB: Float
        let pantsR: Float, pantsG: Float, pantsB: Float
        switch h.id % 3 {
        case 0:
            shirtR = 0.85; shirtG = 0.80; shirtB = 0.70
            tieR = 0.58; tieG = 0.14; tieB = 0.16
            pantsR = 0.22; pantsG = 0.24; pantsB = 0.28
        case 1:
            shirtR = 0.88; shirtG = 0.88; shirtB = 0.86
            tieR = 0.14; tieG = 0.26; tieB = 0.48
            pantsR = 0.25; pantsG = 0.22; pantsB = 0.20
        default:
            shirtR = 0.76; shirtG = 0.72; shirtB = 0.62
            tieR = 0.18; tieG = 0.36; tieB = 0.22
            pantsR = 0.18; pantsG = 0.20; pantsB = 0.25
        }

        baseMat = matTranslate(h.x, h.y + bobY, h.z) * matRotateY(180 - h.yawDeg)
        pelvisMat = matRotateY(sin(h.walkCycle) * 4.5 * move)
        upperMat = matRotateX(5 * move)
        let tmpHead = matTranslate(0, 1.425, 0)
            * matRotateY(sin(timeSec * 1.4 + fid) * 7)
            * matTranslate(0, -1.425, 0)
        headMat = upperMat * tmpHead

        for side: Float in [-0.094, 0.094] {
            let isLeft = side < 0
            let legPhase = isLeft ? h.walkCycle : (h.walkCycle + Float.pi)
            let (hipAngle, kneeAngle, ankleAngle) = computeLegAngles(
                legPhase: legPhase, move: move, crouch: 0, airborne: false, isLeft: isLeft
            )
            drawSmoothLeg(
                pelvisMat, hipX: side, hipY: 0.80,
                hipAngle: hipAngle, kneeAngle: kneeAngle, ankleAngle: ankleAngle,
                thighScale: 0.128, shinScale: 0.114,
                thighR: pantsR, thighG: pantsG, thighB: pantsB, thighTex: .cosplayCloth,
                shinR: pantsR, shinG: pantsG, shinB: pantsB, shinTex: .cosplayCloth,
                bootR: 0.11, bootG: 0.10, bootB: 0.10,
                showKneePad: false, padR: 0.1, padG: 0.1, padB: 0.1,
                showCargoPocket: false
            )
        }

        drawShapeOn(pelvisMat, .cylinder, 0, 0.825, 0, 0.295, 0.160, 0.215, pantsR, pantsG, pantsB, bodyVariant: .cosplayCloth)
        drawShapeOn(upperMat, .cylinder, 0, 0.990, 0, 0.280, 0.215, 0.200, shirtR, shirtG, shirtB, bodyVariant: .cosplayCloth)
        drawShapeOn(upperMat, .taperedDown, 0, 1.215, 0, 0.360, 0.315, 0.226, shirtR, shirtG, shirtB, bodyVariant: .cosplayCloth)
        drawShapeOn(upperMat, .taperedUp, 0, 1.200, 0.108, 0.036, 0.235, 0.016, tieR, tieG, tieB, bodyVariant: .cosplayCloth)
        drawShapeOn(upperMat, .limbCapsule, 0, 1.400, 0, 0.094, 0.185, 0.094, skinR, skinG, skinB, bodyVariant: .skinWarm)

        drawShapeOn(headMat, .headSphere, 0, 1.525, 0, 0.164, 0.220, 0.184, 1, 1, 1, emissive: 0.03, faceVariant: .hostage)
        let hairVar: HairVariant = (h.id % 2 == 0) ? .chestnutSilk : .silkyRaven
        drawShapeOn(headMat, .headSphere, 0, 1.565, -0.016, 0.172, 0.155, 0.190, 1, 1, 1, hairVariant: hairVar)

        let lElbowX: Float = -0.21, lElbowY: Float = 1.13, lElbowZ: Float = 0.02 + wave * 0.35
        let lHandX: Float = -0.22, lHandY: Float = 0.96 + wave * 0.45, lHandZ: Float = 0.08 + wave * 0.55
        drawAngledCapsule(upperMat, -0.185, 1.290, 0, lElbowX, lElbowY, lElbowZ, 0.072, shirtR, shirtG, shirtB, .cosplayCloth)
        drawAngledCapsule(upperMat, lElbowX, lElbowY, lElbowZ, lHandX, lHandY, lHandZ, 0.062, shirtR, shirtG, shirtB, .cosplayCloth)
        drawShapeOn(upperMat, .smoothSphere, lHandX, lHandY, lHandZ, 0.056, 0.056, 0.056, skinR, skinG, skinB, bodyVariant: .skinWarm)

        let rElbowX: Float = 0.21, rElbowY: Float = 1.13, rElbowZ: Float = 0.02 - wave * 0.35
        let rHandX: Float = 0.22, rHandY: Float = 0.96 - wave * 0.45, rHandZ: Float = 0.08 - wave * 0.55
        drawAngledCapsule(upperMat, 0.185, 1.290, 0, rElbowX, rElbowY, rElbowZ, 0.072, shirtR, shirtG, shirtB, .cosplayCloth)
        drawAngledCapsule(upperMat, rElbowX, rElbowY, rElbowZ, rHandX, rHandY, rHandZ, 0.062, shirtR, shirtG, shirtB, .cosplayCloth)
        drawShapeOn(upperMat, .smoothSphere, rHandX, rHandY, rHandZ, 0.056, 0.056, 0.056, skinR, skinG, skinB, bodyVariant: .skinWarm)
    }

    private func drawWeaponPart(
        _ parentMat: simd_float4x4, _ shape: DynamicMeshShape,
        _ x: Float, _ y: Float, _ z: Float, _ pitchDeg: Float, _ yawDeg: Float,
        _ sx: Float, _ sy: Float, _ sz: Float, _ r: Float, _ g: Float, _ b: Float
    ) {
        let partMat = matTranslate(x, y, z) * matRotateY(yawDeg) * matRotateX(pitchDeg) * matScale(sx, sy, sz)
        let combined = baseMat * (parentMat * partMat)
        drawMeshFn(shape, combined, r, g, b, 1, 0, 0, nil, nil, nil)
    }

    private func drawAngledCapsule(
        _ parentMat: simd_float4x4, _ ax: Float, _ ay: Float, _ az: Float,
        _ bx: Float, _ by: Float, _ bz: Float,
        _ diam: Float, _ r: Float, _ g: Float, _ b: Float, _ bodyVariant: BodyVariant
    ) {
        let dx = bx - ax, dy = by - ay, dz = bz - az
        let len = max(0.01, sqrt(dx * dx + dy * dy + dz * dz))
        let mx = (ax + bx) * 0.5, my = (ay + by) * 0.5, mz = (az + bz) * 0.5
        let yaw = atan2(dx, dz) * (180.0 / Float.pi)
        let horiz = max(0.001, sqrt(dx * dx + dz * dz))
        let pitch = atan2(horiz, dy) * (180.0 / Float.pi)

        let partMat = matTranslate(mx, my, mz) * matRotateY(yaw) * matRotateX(pitch) * matScale(diam, len * 1.10, diam)
        let combined = baseMat * (parentMat * partMat)
        drawMeshFn(.limbCapsule, combined, r, g, b, 1, 0, 0, nil, nil, bodyVariant)
    }

    private func drawRotatedShapeOn(
        _ parentMat: simd_float4x4, _ shape: DynamicMeshShape,
        _ ox: Float, _ oy: Float, _ oz: Float, _ pitchDeg: Float, _ yawDeg: Float, _ rollDeg: Float,
        _ sx: Float, _ sy: Float, _ sz: Float, _ r: Float, _ g: Float, _ b: Float,
        emissive: Float = 0, specular: Float = 0,
        faceVariant: FaceVariant? = nil, hairVariant: HairVariant? = nil, bodyVariant: BodyVariant? = nil
    ) {
        var partMat = matTranslate(ox, oy, oz)
        if yawDeg != 0 { partMat = partMat * matRotateY(yawDeg) }
        if pitchDeg != 0 { partMat = partMat * matRotateX(pitchDeg) }
        if rollDeg != 0 { partMat = partMat * matRotateZ(rollDeg) }
        partMat = partMat * matScale(sx, sy, sz)
        let combined = baseMat * (parentMat * partMat)
        drawMeshFn(shape, combined, r, g, b, 1, emissive, specular, faceVariant, hairVariant, bodyVariant)
    }

    private func drawShapeOn(
        _ parentMat: simd_float4x4, _ shape: DynamicMeshShape,
        _ ox: Float, _ oy: Float, _ oz: Float, _ sx: Float, _ sy: Float, _ sz: Float,
        _ r: Float, _ g: Float, _ b: Float,
        emissive: Float = 0, specular: Float = 0,
        faceVariant: FaceVariant? = nil, hairVariant: HairVariant? = nil, bodyVariant: BodyVariant? = nil
    ) {
        let partMat = matTranslate(ox, oy, oz) * matScale(sx, sy, sz)
        let combined = baseMat * (parentMat * partMat)
        drawMeshFn(shape, combined, r, g, b, 1, emissive, specular, faceVariant, hairVariant, bodyVariant)
    }

    private func drawFromMatrix(
        _ parentMat: simd_float4x4, _ localRoot: simd_float4x4, _ shape: DynamicMeshShape,
        _ ox: Float, _ oy: Float, _ oz: Float, _ sx: Float, _ sy: Float, _ sz: Float,
        _ r: Float, _ g: Float, _ b: Float,
        emissive: Float = 0, bodyVariant: BodyVariant? = nil
    ) {
        let partMat = matTranslate(ox, oy, oz) * matScale(sx, sy, sz)
        let combined = baseMat * (parentMat * (localRoot * partMat))
        drawMeshFn(shape, combined, r, g, b, 1, emissive, 0, nil, nil, bodyVariant)
    }
}
