import SwiftUI

enum TacticalPalette {
    static let background = Color(red: 0.047, green: 0.059, blue: 0.078)       // #0C0F14
    static let surface = Color(red: 0.078, green: 0.098, blue: 0.133)          // #141922
    static let surfaceElevated = Color(red: 0.114, green: 0.141, blue: 0.188)  // #1D2430
    static let surfaceBorder = Color(red: 0.176, green: 0.216, blue: 0.282)    // #2D3748

    static let hlAmberGold = Color(red: 1.0, green: 0.690, blue: 0.0)          // #FFB000
    static let hlAmberBright = Color(red: 1.0, green: 0.792, blue: 0.271)      // #FFCA45
    static let csHudGreen = Color(red: 0.471, green: 0.839, blue: 0.294)       // #78D64B

    static let terroristCrimson = Color(red: 1.0, green: 0.231, blue: 0.361)   // #FF3B5C
    static let ctPoliceBlue = Color(red: 0.220, green: 0.741, blue: 0.973)     // #38BDF8

    static let textPrimary = Color(red: 0.945, green: 0.961, blue: 0.976)      // #F1F5F9
    static let textSecondary = Color(red: 0.580, green: 0.639, blue: 0.722)    // #94A3B8
    static let dangerRed = Color(red: 1.0, green: 0.180, blue: 0.263)          // #FF2E43
    static let hudTranslucentBg = Color(red: 0.055, green: 0.071, blue: 0.094).opacity(0.72)
}

// MARK: - Tactical Radar (cs_italy map footprints + FOV cone)

struct TacticalRadarView: View {
    let hud: HudSnapshot

    var body: some View {
        let isItaly = hud.map == .csItaly
        ZStack {
            Circle()
                .fill(isItaly ? Color(red: 0.039, green: 0.047, blue: 0.043).opacity(0.85) : Color(red: 0.047, green: 0.078, blue: 0.094).opacity(0.67))
                .overlay(
                    Circle().stroke(TacticalPalette.csHudGreen.opacity(0.65), lineWidth: 1.5)
                )

            Canvas { ctx, size in
                let cx = size.width * 0.5
                let cy = size.height * 0.5
                let r = min(size.width, size.height) * 0.48

                let yawRad = CGFloat(hud.playerYawDeg) * .pi / 180.0
                // iOS GameEngine: yaw=0 faces -Z, +90 faces +X
                let fwdX = sin(yawRad)
                let fwdZ = -cos(yawRad)
                let rightX = cos(yawRad)
                let rightZ = sin(yawRad)
                let radarRange: CGFloat = isItaly ? 30 : 36

                if isItaly {
                    func toRadarX(_ wx: Float, _ wz: Float) -> CGFloat {
                        let dx = CGFloat(wx - hud.playerX)
                        let dz = CGFloat(wz - hud.playerZ)
                        return cx + ((dx * rightX + dz * rightZ) / radarRange) * r
                    }
                    func toRadarY(_ wx: Float, _ wz: Float) -> CGFloat {
                        let dx = CGFloat(wx - hud.playerX)
                        let dz = CGFloat(wz - hud.playerZ)
                        return cy - ((dx * fwdX + dz * fwdZ) / radarRange) * r
                    }

                    for region in MapBuilderFactory.italyRadarRegions {
                        var path = Path()
                        path.move(to: CGPoint(x: toRadarX(region.minX, region.minZ), y: toRadarY(region.minX, region.minZ)))
                        path.addLine(to: CGPoint(x: toRadarX(region.maxX, region.minZ), y: toRadarY(region.maxX, region.minZ)))
                        path.addLine(to: CGPoint(x: toRadarX(region.maxX, region.maxZ), y: toRadarY(region.maxX, region.maxZ)))
                        path.addLine(to: CGPoint(x: toRadarX(region.minX, region.maxZ), y: toRadarY(region.minX, region.maxZ)))
                        path.closeSubpath()

                        let fillColor: Color
                        switch region.kind {
                        case 1: fillColor = Color(red: 0.639, green: 0.545, blue: 0.302).opacity(0.86)
                        case 2: fillColor = Color(red: 0.302, green: 0.231, blue: 0.133).opacity(0.67)
                        case 3: fillColor = Color(red: 0.208, green: 0.369, blue: 0.227).opacity(0.55)
                        default: fillColor = Color(red: 0.482, green: 0.400, blue: 0.231).opacity(0.80)
                        }
                        ctx.fill(path, with: .color(fillColor))
                        if region.kind == 3 || region.kind == 4 {
                            ctx.stroke(path, with: .color(Color(red: 0.431, green: 0.910, blue: 0.486).opacity(0.92)), lineWidth: 1.5)
                        }
                    }
                }

                // Grid ring & cross
                let innerRect = CGRect(x: cx - r * 0.65, y: cy - r * 0.65, width: r * 1.30, height: r * 1.30)
                ctx.stroke(Path(ellipseIn: innerRect), with: .color(TacticalPalette.csHudGreen.opacity(0.22)), lineWidth: 1)

                var vLine = Path()
                vLine.move(to: CGPoint(x: cx, y: 0))
                vLine.addLine(to: CGPoint(x: cx, y: size.height))
                ctx.stroke(vLine, with: .color(TacticalPalette.csHudGreen.opacity(0.22)), lineWidth: 1)

                var hLine = Path()
                hLine.move(to: CGPoint(x: 0, y: cy))
                hLine.addLine(to: CGPoint(x: size.width, y: cy))
                ctx.stroke(hLine, with: .color(TacticalPalette.csHudGreen.opacity(0.22)), lineWidth: 1)

                // FOV cone
                var fovL = Path()
                fovL.move(to: CGPoint(x: cx, y: cy))
                fovL.addLine(to: CGPoint(x: cx - r * 0.42, y: cy - r * 0.75))
                ctx.stroke(fovL, with: .color(TacticalPalette.csHudGreen.opacity(0.48)), lineWidth: 1.4)

                var fovR = Path()
                fovR.move(to: CGPoint(x: cx, y: cy))
                fovR.addLine(to: CGPoint(x: cx + r * 0.42, y: cy - r * 0.75))
                ctx.stroke(fovR, with: .color(TacticalPalette.csHudGreen.opacity(0.48)), lineWidth: 1.4)

                // Blips
                for b in hud.radarBlips where !b.isPlayer {
                    let dx = CGFloat(b.x - hud.playerX)
                    let dz = CGFloat(b.z - hud.playerZ)
                    let localRight = (dx * rightX + dz * rightZ) / radarRange
                    let localFwd = (dx * fwdX + dz * fwdZ) / radarRange
                    let mag = sqrt(localRight * localRight + localFwd * localFwd)
                    let clampedScale: CGFloat = mag > 0.92 ? (0.92 / mag) : 1.0
                    let px = cx + localRight * clampedScale * r
                    let py = cy - localFwd * clampedScale * r

                    let dotColor: Color
                    let dotR: CGFloat
                    if b.isRescueZone {
                        dotColor = TacticalPalette.csHudGreen
                        dotR = 4.2
                    } else if b.isHostage {
                        dotColor = TacticalPalette.hlAmberGold
                        dotR = 3.6
                    } else if b.team == .counterTerrorist {
                        dotColor = TacticalPalette.ctPoliceBlue
                        dotR = 3.4
                    } else {
                        dotColor = TacticalPalette.terroristCrimson
                        dotR = 3.4
                    }
                    let dotRect = CGRect(x: px - dotR, y: py - dotR, width: dotR * 2, height: dotR * 2)
                    ctx.fill(Path(ellipseIn: dotRect), with: .color(dotColor))
                }

                // Player marker
                let pRect = CGRect(x: cx - 3.2, y: cy - 3.2, width: 6.4, height: 6.4)
                ctx.fill(Path(ellipseIn: pRect), with: .color(.white))
            }
            .clipShape(Circle())
        }
        .frame(width: 98, height: 98)
    }
}

// MARK: - Classic Crosshair / Sniper Scope + Lock Brackets + Hitmarker

struct ClassicCrosshairOverlayView: View {
    let hud: HudSnapshot

    var body: some View {
        if !hud.playerAlive {
            EmptyView()
        } else {
            Canvas { ctx, size in
                let cx = size.width * 0.5
                let cy = size.height * 0.5
                let isLocked = hud.lockedTargetName != nil

                if hud.scopeLevel > 0 && hud.activeWeapon.hasScope {
                    let radius = min(size.width, size.height) * 0.36
                    let outerStroke = (max(size.width, size.height) - radius) * 2.0
                    let maskRect = CGRect(
                        x: cx - max(size.width, size.height),
                        y: cy - max(size.width, size.height),
                        width: max(size.width, size.height) * 2,
                        height: max(size.width, size.height) * 2
                    )
                    ctx.stroke(Path(ellipseIn: maskRect), with: .color(.black), lineWidth: outerStroke)
                    let ringRect = CGRect(x: cx - radius, y: cy - radius, width: radius * 2, height: radius * 2)
                    ctx.stroke(Path(ellipseIn: ringRect), with: .color(.black), lineWidth: 3)

                    var hLine = Path()
                    hLine.move(to: CGPoint(x: 0, y: cy))
                    hLine.addLine(to: CGPoint(x: size.width, y: cy))
                    ctx.stroke(hLine, with: .color(.black), lineWidth: 1.5)

                    var vLine = Path()
                    vLine.move(to: CGPoint(x: cx, y: 0))
                    vLine.addLine(to: CGPoint(x: cx, y: size.height))
                    ctx.stroke(vLine, with: .color(.black), lineWidth: 1.5)

                    ctx.fill(Path(ellipseIn: CGRect(x: cx - 3, y: cy - 3, width: 6, height: 6)), with: .color(TacticalPalette.dangerRed))

                    if isLocked {
                        drawLockBrackets(&ctx, cx: cx, cy: cy, bOff: 26, bLen: 10, color: TacticalPalette.hlAmberGold)
                    }
                    return
                }

                let gap = CGFloat(min(max(6.0 + hud.crosshairSpread * 300.0, 5.0), 32.0))
                let tick: CGFloat = 9
                let chColor: Color = hud.aimingAtEnemy
                    ? TacticalPalette.terroristCrimson
                    : (isLocked ? TacticalPalette.hlAmberGold : TacticalPalette.csHudGreen)

                var lines = Path()
                lines.move(to: CGPoint(x: cx - gap - tick, y: cy))
                lines.addLine(to: CGPoint(x: cx - gap, y: cy))
                lines.move(to: CGPoint(x: cx + gap, y: cy))
                lines.addLine(to: CGPoint(x: cx + gap + tick, y: cy))
                lines.move(to: CGPoint(x: cx, y: cy - gap - tick))
                lines.addLine(to: CGPoint(x: cx, y: cy - gap))
                lines.move(to: CGPoint(x: cx, y: cy + gap))
                lines.addLine(to: CGPoint(x: cx, y: cy + gap + tick))
                ctx.stroke(lines, with: .color(chColor), lineWidth: 2.2)

                let dotR: CGFloat = isLocked ? 2.2 : 1.5
                ctx.fill(
                    Path(ellipseIn: CGRect(x: cx - dotR, y: cy - dotR, width: dotR * 2, height: dotR * 2)),
                    with: .color(chColor.opacity(0.88))
                )

                if isLocked {
                    let bOff = min(max(gap + tick + 7, 20), 38)
                    let lockCol = hud.aimingAtEnemy ? TacticalPalette.terroristCrimson : TacticalPalette.hlAmberGold
                    drawLockBrackets(&ctx, cx: cx, cy: cy, bOff: bOff, bLen: 8, color: lockCol)
                }

                if hud.hitMarkerAlpha > 0.02 {
                    let hmCol = (hud.hitMarkerHeadshot ? TacticalPalette.hlAmberGold : Color.white).opacity(Double(hud.hitMarkerAlpha))
                    let d1: CGFloat = 6, d2: CGFloat = 14
                    var hm = Path()
                    hm.move(to: CGPoint(x: cx - d2, y: cy - d2)); hm.addLine(to: CGPoint(x: cx - d1, y: cy - d1))
                    hm.move(to: CGPoint(x: cx + d1, y: cy - d1)); hm.addLine(to: CGPoint(x: cx + d2, y: cy - d2))
                    hm.move(to: CGPoint(x: cx - d2, y: cy + d2)); hm.addLine(to: CGPoint(x: cx - d1, y: cy + d1))
                    hm.move(to: CGPoint(x: cx + d1, y: cy + d1)); hm.addLine(to: CGPoint(x: cx + d2, y: cy + d2))
                    ctx.stroke(hm, with: .color(hmCol), lineWidth: 2.5)
                }
            }
        }
    }

    private func drawLockBrackets(_ ctx: inout GraphicsContext, cx: CGFloat, cy: CGFloat, bOff: CGFloat, bLen: CGFloat, color: Color) {
        var p = Path()
        p.move(to: CGPoint(x: cx - bOff, y: cy - bOff)); p.addLine(to: CGPoint(x: cx - bOff + bLen, y: cy - bOff))
        p.move(to: CGPoint(x: cx - bOff, y: cy - bOff)); p.addLine(to: CGPoint(x: cx - bOff, y: cy - bOff + bLen))

        p.move(to: CGPoint(x: cx + bOff, y: cy - bOff)); p.addLine(to: CGPoint(x: cx + bOff - bLen, y: cy - bOff))
        p.move(to: CGPoint(x: cx + bOff, y: cy - bOff)); p.addLine(to: CGPoint(x: cx + bOff, y: cy - bOff + bLen))

        p.move(to: CGPoint(x: cx - bOff, y: cy + bOff)); p.addLine(to: CGPoint(x: cx - bOff + bLen, y: cy + bOff))
        p.move(to: CGPoint(x: cx - bOff, y: cy + bOff)); p.addLine(to: CGPoint(x: cx - bOff, y: cy + bOff - bLen))

        p.move(to: CGPoint(x: cx + bOff, y: cy + bOff)); p.addLine(to: CGPoint(x: cx + bOff - bLen, y: cy + bOff))
        p.move(to: CGPoint(x: cx + bOff, y: cy + bOff)); p.addLine(to: CGPoint(x: cx + bOff, y: cy + bOff - bLen))
        ctx.stroke(p, with: .color(color), lineWidth: 2.4)
    }
}

// MARK: - Bottom HL/CS 1.0 Status Bars

struct ClassicBottomStatusBarsView: View {
    let hud: HudSnapshot

    var body: some View {
        HStack(alignment: .bottom) {
            // Bottom-Left: HP, Armor, Money
            HStack(spacing: 12) {
                HStack(spacing: 4) {
                    Image(systemName: "heart.fill")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(hud.health <= 25 ? TacticalPalette.dangerRed : TacticalPalette.hlAmberGold)
                    Text("\(hud.health)")
                        .font(.system(size: 18, weight: .heavy).monospacedDigit())
                        .foregroundStyle(hud.health <= 25 ? TacticalPalette.dangerRed : TacticalPalette.hlAmberGold)
                }

                HStack(spacing: 4) {
                    Image(systemName: "shield.fill")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(TacticalPalette.ctPoliceBlue)
                    Text("\(hud.armor)\(hud.hasHelmet ? "+" : "")")
                        .font(.system(size: 15, weight: .bold).monospacedDigit())
                        .foregroundStyle(TacticalPalette.ctPoliceBlue)
                }

                Text("$\(hud.money)")
                    .font(.system(size: 15, weight: .bold).monospacedDigit())
                    .foregroundStyle(TacticalPalette.csHudGreen)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 10))
            .overlay(
                RoundedRectangle(cornerRadius: 10)
                    .stroke(TacticalPalette.hlAmberGold.opacity(0.45), lineWidth: 1)
            )

            Spacer()

            // Bottom-Right: Active weapon & Ammo
            VStack(alignment: .trailing, spacing: 1) {
                Text(weaponSubtitle)
                    .font(.system(size: 10, weight: .bold))
                    .foregroundStyle(TacticalPalette.textSecondary)

                if hud.activeWeapon.clipSize > 0 {
                    Text("\(hud.clipAmmo) | \(hud.reserveAmmo)")
                        .font(.system(size: 18, weight: .heavy).monospacedDigit())
                        .foregroundStyle(hud.clipAmmo <= 4 ? TacticalPalette.dangerRed : TacticalPalette.hlAmberGold)
                } else {
                    Text("CẬN CHIẾN / NÉM")
                        .font(.system(size: 12, weight: .bold))
                        .foregroundStyle(TacticalPalette.hlAmberGold)
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 10))
            .overlay(
                RoundedRectangle(cornerRadius: 10)
                    .stroke(TacticalPalette.hlAmberGold.opacity(0.45), lineWidth: 1)
            )
        }
    }

    private var weaponSubtitle: String {
        var s = hud.activeWeapon.shortCode
        if hud.activeWeapon.hasSilencer && hud.silenced { s += " [SIL]" }
        if hud.isReloading { s += " • NẠP ĐẠN..." }
        return s
    }
}

// MARK: - Touch Controls

struct VirtualJoystickControlView: View {
    let sizePt: CGFloat
    let opacity: Double
    let onMoveVector: (Float, Float) -> Void

    @State private var knobOffset: CGSize = .zero

    var body: some View {
        let maxRadius = sizePt * 0.36
        ZStack {
            Circle()
                .fill(Color(red: 0.071, green: 0.094, blue: 0.125).opacity(0.38))
                .overlay(
                    Circle().stroke(TacticalPalette.hlAmberGold.opacity(0.62), lineWidth: 2)
                )
                .frame(width: sizePt, height: sizePt)

            Circle()
                .fill(TacticalPalette.hlAmberGold.opacity(0.86))
                .overlay(Circle().stroke(Color.white.opacity(0.65), lineWidth: 1.5))
                .frame(width: sizePt * 0.42, height: sizePt * 0.42)
                .offset(knobOffset)
        }
        .opacity(opacity)
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { value in
                    let dx = value.translation.width
                    let dy = value.translation.height
                    let dist = max(0.001, sqrt(dx * dx + dy * dy))
                    let clamped = min(dist, maxRadius)
                    let kx = (dx / dist) * clamped
                    let ky = (dy / dist) * clamped
                    knobOffset = CGSize(width: kx, height: ky)
                    onMoveVector(Float(kx / maxRadius), Float(-ky / maxRadius))
                }
                .onEnded { _ in
                    knobOffset = .zero
                    onMoveVector(0, 0)
                }
        )
    }
}

struct HoldFireButtonView: View {
    let sizePt: CGFloat
    let opacity: Double
    let sensitivity: Float
    let onFireChanged: (Bool) -> Void
    let onFireTap: () -> Void
    let onDragLook: (Float, Float) -> Void

    @State private var isPressed = false
    @State private var prevLocation: CGPoint? = nil

    var body: some View {
        ZStack {
            Circle()
                .fill(TacticalPalette.terroristCrimson.opacity(isPressed ? 0.90 : 0.72))
                .overlay(Circle().stroke(TacticalPalette.hlAmberGold, lineWidth: 2))

            Text("BẮN")
                .font(.system(size: max(12, sizePt * 0.22), weight: .heavy))
                .foregroundStyle(.white)
        }
        .frame(width: sizePt, height: sizePt)
        .opacity(opacity)
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { value in
                    if !isPressed {
                        isPressed = true
                        prevLocation = value.location
                        onFireChanged(true)
                        onFireTap()
                    } else if let prev = prevLocation {
                        let dx = Float(value.location.x - prev.x) * 0.24 * sensitivity
                        let dy = Float(value.location.y - prev.y) * 0.20 * sensitivity
                        prevLocation = value.location
                        if dx != 0 || dy != 0 {
                            onDragLook(dx, dy)
                        }
                    }
                }
                .onEnded { _ in
                    isPressed = false
                    prevLocation = nil
                    onFireChanged(false)
                }
        )
    }
}

struct ActionRoundButtonView: View {
    let sizePt: CGFloat
    let opacity: Double
    let label: String
    let accent: Color
    let systemIcon: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            VStack(spacing: 1) {
                Image(systemName: systemIcon)
                    .font(.system(size: sizePt * 0.34, weight: .bold))
                    .foregroundStyle(accent)
                Text(label)
                    .font(.system(size: 8.5, weight: .bold))
                    .foregroundStyle(TacticalPalette.textPrimary)
                    .lineLimit(1)
            }
            .frame(width: max(48, sizePt), height: max(48, sizePt))
            .background(TacticalPalette.hudTranslucentBg, in: Circle())
            .overlay(Circle().stroke(accent.opacity(0.85), lineWidth: 1.5))
        }
        .buttonStyle(.plain)
        .opacity(opacity)
    }
}

struct HoldActionRoundButtonView: View {
    let sizePt: CGFloat
    let opacity: Double
    let label: String
    let accent: Color
    let systemIcon: String
    let onHoldChanged: (Bool) -> Void

    @State private var held = false

    var body: some View {
        VStack(spacing: 1) {
            Image(systemName: systemIcon)
                .font(.system(size: sizePt * 0.34, weight: .bold))
                .foregroundStyle(accent)
            Text(label)
                .font(.system(size: 8.5, weight: .bold))
                .foregroundStyle(TacticalPalette.textPrimary)
                .lineLimit(1)
        }
        .frame(width: max(48, sizePt), height: max(48, sizePt))
        .background((held ? accent.opacity(0.28) : TacticalPalette.hudTranslucentBg), in: Circle())
        .overlay(Circle().stroke(accent.opacity(0.85), lineWidth: 1.5))
        .opacity(opacity)
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { _ in
                    if !held {
                        held = true
                        onHoldChanged(true)
                    }
                }
                .onEnded { _ in
                    held = false
                    onHoldChanged(false)
                }
        )
    }
}

struct WeaponBarControlView: View {
    let widthPt: CGFloat
    let heightPt: CGFloat
    let opacity: Double
    let hud: HudSnapshot
    let onSelectSlot: (WeaponSlot) -> Void

    var body: some View {
        HStack(spacing: 4) {
            slotChip(num: "1", label: hud.primaryType?.shortCode ?? "---", active: hud.activeSlot == .primary, enabled: hud.hasPrimary) {
                onSelectSlot(.primary)
            }
            slotChip(num: "2", label: hud.secondaryType?.shortCode ?? "---", active: hud.activeSlot == .secondary, enabled: hud.hasSecondary) {
                onSelectSlot(.secondary)
            }
            slotChip(num: "3", label: "KNIFE", active: hud.activeSlot == .knife, enabled: true) {
                onSelectSlot(.knife)
            }
            if hud.hasGrenade {
                let gLabel = hud.activeGrenadeType == .smokeGrenade ? "SMK" : "HE"
                let badge = (hud.heCount > 0 && hud.smokeCount > 0) ? "4•2" : "4"
                slotChip(num: badge, label: gLabel, active: hud.activeSlot == .grenade, enabled: true) {
                    onSelectSlot(.grenade)
                }
            }
        }
        .padding(.horizontal, 5)
        .frame(width: widthPt, height: heightPt)
        .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 10))
        .overlay(
            RoundedRectangle(cornerRadius: 10)
                .stroke(TacticalPalette.hlAmberGold.opacity(0.55), lineWidth: 1)
        )
        .opacity(opacity)
    }

    private func slotChip(num: String, label: String, active: Bool, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 0) {
                Text(num)
                    .font(.system(size: 8, weight: .semibold))
                    .foregroundStyle(active ? TacticalPalette.hlAmberGold : TacticalPalette.textSecondary)
                Text(label)
                    .font(.system(size: 10, weight: .bold))
                    .foregroundStyle(!enabled ? TacticalPalette.textSecondary.opacity(0.4) : (active ? TacticalPalette.hlAmberGold : TacticalPalette.textPrimary))
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 3)
            .padding(.horizontal, 4)
            .background(active ? TacticalPalette.hlAmberGold.opacity(0.26) : Color.clear, in: RoundedRectangle(cornerRadius: 6))
            .overlay(
                RoundedRectangle(cornerRadius: 6)
                    .stroke(active ? TacticalPalette.hlAmberGold : Color.clear, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}
