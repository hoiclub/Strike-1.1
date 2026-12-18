import SwiftUI

struct GameView: View {
    @ObservedObject var coordinator: StrikeCoordinator
    @ObservedObject var engine: GameEngine

    @State private var hud: HudSnapshot = HudSnapshot()
    @State private var showBuyMenu = false
    @State private var showScoreboard = false
    @State private var showPauseMenu = false
    @State private var joystickDrag: CGSize = .zero

    var body: some View {
        ZStack {
            // 3D SceneKit Viewport + look gesture
            GameSceneView(engine: engine, sensitivity: coordinator.sensitivity) { snap in
                hud = snap
            }
            .ignoresSafeArea()

            // Damage flash vignette
            if hud.damageFlashAlpha > 0.01 {
                Color.red.opacity(Double(hud.damageFlashAlpha) * 0.42)
                    .ignoresSafeArea()
                    .allowsHitTesting(false)
            }

            // Sniper scope vignette
            if hud.scopeLevel > 0 && (hud.activeWeapon == .awp || hud.activeWeapon == .scout) {
                sniperScopeOverlay
                    .allowsHitTesting(false)
            }

            // Center crosshair + Hitmarker + Reload bar
            if hud.playerAlive {
                crosshairOverlay
                    .allowsHitTesting(false)
            } else {
                spectatorBanner
                    .allowsHitTesting(false)
            }

            // Interactive HUD controls positioned from TouchHudConfig
            GeometryReader { geo in
                touchControlsLayer(size: geo.size)
            }
            .ignoresSafeArea()

            // Top & Bottom telemetry overlays
            VStack {
                topHudBar
                Spacer()
                if !hud.bannerTitle.isEmpty {
                    roundBanner
                }
                if hud.nearHostagePrompt || hud.nearPickupWeaponName != nil || hud.hostagesFollowing > 0 {
                    contextPromptBar
                }
                Spacer()
                bottomStatusBar
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 8)
            .allowsHitTesting(true)

            // Modals
            if showBuyMenu {
                BuyMenuView(
                    hud: hud,
                    onBuyWeapon: { engine.buyWeapon($0) },
                    onBuyKevlar: { engine.buyKevlar(withHelmet: $0) },
                    onBuyAmmo: { engine.buyAmmo(primary: $0) },
                    onAutoBuy: { engine.autoBuy() },
                    onClose: { showBuyMenu = false }
                )
            }

            if showScoreboard {
                ScoreboardView(hud: hud) {
                    showScoreboard = false
                }
            }

            if showPauseMenu {
                pauseOverlay
            }
        }
        .onDisappear {
            engine.moveInputX = 0
            engine.moveInputY = 0
            engine.fireHeld = false
        }
    }

    // MARK: - Top HUD Bar (Radar + Round Timer + Kill Feed)

    private var topHudBar: some View {
        HStack(alignment: .top, spacing: 10) {
            // Radar Minimap
            radarMinimap
                .frame(width: 96, height: 96)

            // Match info & buttons
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 8) {
                    Button {
                        showPauseMenu = true
                    } label: {
                        Image(systemName: "pause.fill")
                            .font(.caption.bold())
                            .padding(8)
                            .background(.black.opacity(0.55), in: Circle())
                    }

                    Button {
                        showScoreboard.toggle()
                    } label: {
                        HStack(spacing: 6) {
                            Text("CT \(hud.ctScore)")
                                .foregroundStyle(.cyan)
                            Text(timeString(hud.phaseTimeLeftSec))
                                .foregroundStyle(.white)
                            Text("\(hud.tScore) T")
                                .foregroundStyle(.orange)
                        }
                        .font(.caption.monospacedDigit().bold())
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(.black.opacity(0.6), in: Capsule())
                    }

                    Button {
                        coordinator.autoAimEnabled.toggle()
                        engine.autoAimLockEnabled = coordinator.autoAimEnabled
                    } label: {
                        Label(hud.autoAimLockEnabled ? "Hỗ trợ ngắm: BẬT" : "Ngắm tay", systemImage: "scope")
                            .font(.caption2.bold())
                            .padding(.horizontal, 8)
                            .padding(.vertical, 6)
                            .background(
                                (hud.autoAimLockEnabled ? Color.orange : Color.gray).opacity(0.45),
                                in: Capsule()
                            )
                    }
                }
                .foregroundStyle(.white)

                HStack(spacing: 8) {
                    Text(hud.currentZoneName)
                        .font(.caption2.bold())
                        .foregroundStyle(.yellow)
                    if hud.mode == .classicRescue && hud.totalHostages > 0 {
                        Text("Con tin: \(hud.hostagesRescued)/\(hud.totalHostages)")
                            .font(.caption2)
                            .foregroundStyle(.cyan)
                    }
                    if hud.isLanMultiplayer {
                        Text(hud.lanRoleLabel)
                            .font(.caption2.bold())
                            .foregroundStyle(.green)
                    }
                }
                .padding(.horizontal, 8)
                .padding(.vertical, 3)
                .background(.black.opacity(0.45), in: Capsule())
            }

            Spacer()

            // Kill feed
            VStack(alignment: .trailing, spacing: 3) {
                ForEach(hud.killFeed.prefix(4)) { entry in
                    HStack(spacing: 4) {
                        Text(entry.killerName)
                            .foregroundStyle(entry.killerTeam == .counterTerrorist ? .cyan : .orange)
                        Text("[\(entry.weaponCode)\(entry.isHeadshot ? " HS" : "")]")
                            .foregroundStyle(entry.isHeadshot ? .red : .white.opacity(0.75))
                        Text(entry.victimName)
                            .foregroundStyle(entry.victimTeam == .counterTerrorist ? .cyan : .orange)
                    }
                    .font(.system(size: 10, weight: .bold))
                    .padding(.horizontal, 7)
                    .padding(.vertical, 3)
                    .background(.black.opacity(0.55), in: RoundedRectangle(cornerRadius: 5))
                }
            }
        }
    }

    private var radarMinimap: some View {
        ZStack {
            Circle()
                .fill(Color(red: 0.04, green: 0.14, blue: 0.10).opacity(0.78))
                .overlay(Circle().stroke(Color.green.opacity(0.55), lineWidth: 1.5))

            Canvas { context, size in
                let center = CGPoint(x: size.width / 2, y: size.height / 2)
                let radius = min(size.width, size.height) * 0.44
                let yawRad = CGFloat(hud.playerYawDeg) * .pi / 180.0
                let scale: CGFloat = 1.7

                for blip in hud.radarBlips {
                    let dx = CGFloat(blip.x - hud.playerX)
                    let dz = CGFloat(blip.z - hud.playerZ)
                    // Rotate relative to player facing direction (0 deg faces -Z)
                    let rx = (dx * cos(yawRad) + dz * sin(yawRad)) * scale
                    let ry = (-dx * sin(yawRad) + dz * cos(yawRad)) * scale

                    let dist = sqrt(rx * rx + ry * ry)
                    let clampFactor = dist > radius ? (radius / dist) : 1.0
                    let px = center.x + rx * clampFactor
                    let py = center.y + ry * clampFactor

                    let color: Color
                    let dotSize: CGFloat
                    if blip.isPlayer {
                        color = .white
                        dotSize = 6
                    } else if blip.isRescueZone {
                        color = .green
                        dotSize = 7
                    } else if blip.isHostage {
                        color = .yellow
                        dotSize = 5
                    } else {
                        color = blip.team == .counterTerrorist ? .cyan : .orange
                        dotSize = 5
                    }

                    let rect = CGRect(x: px - dotSize / 2, y: py - dotSize / 2, width: dotSize, height: dotSize)
                    context.fill(Path(ellipseIn: rect), with: .color(color))
                }
            }
            .clipShape(Circle())
        }
    }

    // MARK: - Center Crosshair & Overlays

    private var crosshairOverlay: some View {
        let gap = CGFloat(min(max(hud.crosshairSpread * 380.0, 5.0), 26.0))
        let color: Color = hud.aimingAtEnemy ? .red : .green

        return ZStack {
            if hud.scopeLevel == 0 || (hud.activeWeapon != .awp && hud.activeWeapon != .scout) {
                // 4-tick classic CS crosshair
                Group {
                    Rectangle().fill(color).frame(width: 2, height: 8).offset(y: -(gap + 4))
                    Rectangle().fill(color).frame(width: 2, height: 8).offset(y: gap + 4)
                    Rectangle().fill(color).frame(width: 8, height: 2).offset(x: -(gap + 4))
                    Rectangle().fill(color).frame(width: 8, height: 2).offset(x: gap + 4)
                }
            } else {
                Rectangle().fill(Color.black.opacity(0.85)).frame(height: 1)
                Rectangle().fill(Color.black.opacity(0.85)).frame(width: 1)
                Circle().fill(Color.red).frame(width: 5, height: 5)
            }

            if hud.hitMarkerAlpha > 0.02 {
                let hmColor: Color = hud.hitMarkerHeadshot ? .red : .white
                Group {
                    Rectangle().fill(hmColor).frame(width: 2, height: 10).rotationEffect(.degrees(45)).offset(x: -7, y: -7)
                    Rectangle().fill(hmColor).frame(width: 2, height: 10).rotationEffect(.degrees(-45)).offset(x: 7, y: -7)
                    Rectangle().fill(hmColor).frame(width: 2, height: 10).rotationEffect(.degrees(-45)).offset(x: -7, y: 7)
                    Rectangle().fill(hmColor).frame(width: 2, height: 10).rotationEffect(.degrees(45)).offset(x: 7, y: 7)
                }
                .opacity(Double(hud.hitMarkerAlpha))
            }

            if hud.isReloading {
                VStack(spacing: 4) {
                    Text("ĐANG NẠP ĐẠN...")
                        .font(.caption2.bold())
                        .foregroundStyle(.yellow)
                    ProgressView(value: Double(hud.reloadProgress))
                        .frame(width: 110)
                        .tint(.yellow)
                }
                .offset(y: 44)
            }
        }
    }

    private var sniperScopeOverlay: some View {
        ZStack {
            Color.black.opacity(0.88)
                .mask(
                    Rectangle()
                        .overlay(
                            Circle()
                                .frame(width: 280, height: 280)
                                .blendMode(.destinationOut)
                        )
                )
            Circle()
                .stroke(Color.black, lineWidth: 3)
                .frame(width: 280, height: 280)
        }
    }

    private var spectatorBanner: some View {
        VStack(spacing: 4) {
            Text("BẠN ĐÃ HY SINH")
                .font(.headline.bold())
                .foregroundStyle(.red)
            if hud.mode == .deathmatch {
                Text("Hồi sinh sau \(hud.respawnTimeLeftSec)s")
                    .font(.caption.bold())
                    .foregroundStyle(.white)
            } else {
                Text("Đang chờ vòng mới...")
                    .font(.caption)
                    .foregroundStyle(.white.opacity(0.8))
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 8)
        .background(.black.opacity(0.65), in: RoundedRectangle(cornerRadius: 10))
    }

    private var roundBanner: some View {
        VStack(spacing: 2) {
            Text(hud.bannerTitle)
                .font(.title3.bold())
                .foregroundStyle(.orange)
            if !hud.bannerSubtitle.isEmpty {
                Text(hud.bannerSubtitle)
                    .font(.caption.bold())
                    .foregroundStyle(.white)
            }
        }
        .padding(.horizontal, 18)
        .padding(.vertical, 8)
        .background(.black.opacity(0.7), in: RoundedRectangle(cornerRadius: 10))
    }

    private var contextPromptBar: some View {
        HStack(spacing: 10) {
            if hud.nearHostagePrompt {
                Text("Nhấn Cứu để dẫn con tin về điểm giải cứu!")
                    .foregroundStyle(.yellow)
            }
            if hud.hostagesFollowing > 0 {
                Text("Đang dẫn \(hud.hostagesFollowing) con tin")
                    .foregroundStyle(.green)
            }
            if let weaponName = hud.nearPickupWeaponName {
                Text("Nhặt \(weaponName)")
                    .foregroundStyle(.cyan)
            }
        }
        .font(.caption.bold())
        .padding(.horizontal, 12)
        .padding(.vertical, 5)
        .background(.black.opacity(0.6), in: Capsule())
    }

    // MARK: - Bottom Health / Money / Ammo Bar

    private var bottomStatusBar: some View {
        HStack {
            // Left: HP, Armor, Money
            HStack(spacing: 12) {
                Label("\(hud.health)", systemImage: "cross.fill")
                    .foregroundStyle(hud.health > 30 ? .orange : .red)
                Label("\(hud.armor)\(hud.hasHelmet ? "+H" : "")", systemImage: "shield.fill")
                    .foregroundStyle(.cyan)
                Text("$\(hud.money)")
                    .foregroundStyle(.green)
            }
            .font(.subheadline.monospacedDigit().bold())
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(.black.opacity(0.55), in: Capsule())

            Spacer()

            // Right: Quick weapon slots + Ammo + Drop
            HStack(spacing: 8) {
                if hud.hasPrimary, let p = hud.primaryType {
                    slotButton(title: p.spec.shortCode, active: hud.activeSlot == .primary) {
                        engine.switchSlot(.primary)
                    }
                }
                if hud.hasSecondary, let s = hud.secondaryType {
                    slotButton(title: s.spec.shortCode, active: hud.activeSlot == .secondary) {
                        engine.switchSlot(.secondary)
                    }
                }
                slotButton(title: "DAO", active: hud.activeSlot == .knife) {
                    engine.switchSlot(.knife)
                }
                if hud.hasGrenade {
                    slotButton(title: "BOM(\(hud.heCount + hud.smokeCount))", active: hud.activeSlot == .grenade) {
                        engine.switchSlot(.grenade)
                    }
                }

                if hud.activeSlot == .primary || hud.activeSlot == .secondary {
                    Button {
                        engine.dropActiveWeapon()
                    } label: {
                        Image(systemName: "arrow.down.circle.fill")
                            .font(.subheadline)
                            .foregroundStyle(.yellow)
                    }
                    .padding(.leading, 4)
                }

                if hud.activeWeapon.spec.clipSize > 0 {
                    Text("\(hud.clipAmmo) | \(hud.reserveAmmo)")
                        .font(.subheadline.monospacedDigit().bold())
                        .foregroundStyle(.orange)
                        .padding(.leading, 6)
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(.black.opacity(0.55), in: Capsule())
        }
    }

    private func slotButton(title: String, active: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.caption2.bold())
                .padding(.horizontal, 7)
                .padding(.vertical, 4)
                .background(active ? Color.orange.opacity(0.8) : Color.white.opacity(0.14), in: Capsule())
                .foregroundStyle(.white)
        }
    }

    // MARK: - Touch Controls Layer

    private func touchControlsLayer(size: CGSize) -> some View {
        let cfg = coordinator.touchHudConfig
        return ZStack {
            // Virtual Joystick (Move Pad)
            let moveP = cfg.placement(for: .movePad)
            virtualJoystick(scale: moveP.scale)
                .position(x: moveP.xRatio * size.width, y: moveP.yRatio * size.height)

            // Fire Right
            let fireRP = cfg.placement(for: .fireRight)
            fireButton(scale: fireRP.scale)
                .position(x: fireRP.xRatio * size.width, y: fireRP.yRatio * size.height)

            // Fire Left
            let fireLP = cfg.placement(for: .fireLeft)
            fireButton(scale: fireLP.scale)
                .position(x: fireLP.xRatio * size.width, y: fireLP.yRatio * size.height)

            // Action Buttons
            hudActionButton(id: .jump, icon: "arrow.up", color: .white, placement: cfg.placement(for: .jump), size: size) {
                engine.queueJump()
            }
            hudActionButton(id: .crouch, icon: "arrow.down.to.line", color: hud.playerAlive && engine.player.crouching ? .orange : .white, placement: cfg.placement(for: .crouch), size: size) {
                engine.toggleCrouch()
            }
            hudActionButton(id: .reload, icon: "arrow.clockwise", color: .yellow, placement: cfg.placement(for: .reload), size: size) {
                engine.reloadPlayer()
            }
            hudActionButton(id: .scope, icon: "viewfinder", color: hud.scopeLevel > 0 ? .cyan : .white, placement: cfg.placement(for: .scope), size: size) {
                engine.toggleScopeOrSilencer()
            }
            hudActionButton(id: .weaponSwitch, icon: "arrow.left.arrow.right", color: .white, placement: cfg.placement(for: .weaponSwitch), size: size) {
                engine.cycleWeaponSlot()
            }
            hudActionButton(
                id: .buy,
                icon: "cart.fill",
                color: (hud.inBuyZone && hud.buyTimeLeftSec > 0) || hud.mode == .deathmatch ? .green : .gray,
                placement: cfg.placement(for: .buy),
                size: size
            ) {
                showBuyMenu = true
            }
            hudActionButton(id: .useAction, icon: "hand.raised.fill", color: hud.nearHostagePrompt ? .yellow : .white, placement: cfg.placement(for: .useAction), size: size) {
                engine.triggerUseAction()
            }
        }
    }

    private func virtualJoystick(scale: Double) -> some View {
        let radius = 52.0 * scale
        return ZStack {
            Circle()
                .fill(Color.white.opacity(0.10))
                .overlay(Circle().stroke(Color.white.opacity(0.35), lineWidth: 1.5))
                .frame(width: radius * 2, height: radius * 2)

            Circle()
                .fill(Color.orange.opacity(0.75))
                .frame(width: 44 * scale, height: 44 * scale)
                .offset(joystickDrag)
        }
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { value in
                    let dx = value.translation.width
                    let dy = value.translation.height
                    let dist = sqrt(dx * dx + dy * dy)
                    let maxDist = radius * 0.85
                    let factor = dist > maxDist ? (maxDist / dist) : 1.0
                    joystickDrag = CGSize(width: dx * factor, height: dy * factor)
                    engine.moveInputX = Float(joystickDrag.width / maxDist)
                    engine.moveInputY = Float(-joystickDrag.height / maxDist)
                }
                .onEnded { _ in
                    joystickDrag = .zero
                    engine.moveInputX = 0
                    engine.moveInputY = 0
                }
        )
    }

    private func fireButton(scale: Double) -> some View {
        let size = 70.0 * scale
        return ZStack {
            Circle()
                .fill(Color.orange.opacity(0.38))
                .overlay(Circle().stroke(Color.orange, lineWidth: 2))
            Image(systemName: "scope")
                .font(.system(size: 24 * scale, weight: .bold))
                .foregroundStyle(.white)
        }
        .frame(width: size, height: size)
        .gesture(
            DragGesture(minimumDistance: 0)
                .onChanged { _ in
                    if !engine.fireHeld {
                        engine.fireHeld = true
                        engine.triggerFireTap()
                    }
                }
                .onEnded { _ in
                    engine.fireHeld = false
                }
        )
    }

    private func hudActionButton(
        id: HudControlId,
        icon: String,
        color: Color,
        placement: HudControlPlacement,
        size: CGSize,
        action: @escaping () -> Void
    ) -> some View {
        let btnSize = 50.0 * placement.scale
        return Button(action: action) {
            ZStack {
                Circle()
                    .fill(Color.black.opacity(0.45))
                    .overlay(Circle().stroke(color.opacity(0.75), lineWidth: 1.5))
                Image(systemName: icon)
                    .font(.system(size: 18 * placement.scale, weight: .bold))
                    .foregroundStyle(color)
            }
            .frame(width: btnSize, height: btnSize)
        }
        .position(x: placement.xRatio * size.width, y: placement.yRatio * size.height)
    }

    // MARK: - Pause Overlay

    private var pauseOverlay: some View {
        ZStack {
            Color.black.opacity(0.75).ignoresSafeArea()

            VStack(spacing: 14) {
                Text("TẠM DỪNG")
                    .font(.title3.bold())
                    .foregroundStyle(.orange)

                VStack(alignment: .leading, spacing: 6) {
                    Text("Độ nhạy xoay tâm: \(String(format: "%.1fx", coordinator.sensitivity))")
                        .font(.caption.bold())
                    Slider(value: $coordinator.sensitivity, in: 0.3...2.5, step: 0.1)
                        .tint(.orange)
                }

                Toggle("Hỗ trợ khóa tâm địch (Auto-Aim)", isOn: Binding(
                    get: { coordinator.autoAimEnabled },
                    set: {
                        coordinator.autoAimEnabled = $0
                        engine.autoAimLockEnabled = $0
                    }
                ))
                .font(.subheadline)
                .tint(.orange)

                Toggle("Âm thanh hiệu ứng", isOn: Binding(
                    get: { coordinator.soundEnabled },
                    set: {
                        coordinator.soundEnabled = $0
                        coordinator.soundEngine.enabled = $0
                    }
                ))
                .font(.subheadline)
                .tint(.orange)

                HStack(spacing: 10) {
                    Button("Chỉnh nút HUD") {
                        showPauseMenu = false
                        coordinator.currentScreen = .touchCustomizer
                    }
                    .buttonStyle(.bordered)
                    .tint(.white)

                    Button("Tiếp tục") {
                        showPauseMenu = false
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(.orange)

                    Button("Thoát Menu") {
                        showPauseMenu = false
                        coordinator.exitMatchToMenu()
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(.red)
                }
            }
            .foregroundStyle(.white)
            .padding(20)
            .frame(maxWidth: 420)
            .background(Color(red: 0.10, green: 0.11, blue: 0.14), in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(Color.orange.opacity(0.4), lineWidth: 1.5))
        }
    }

    private func timeString(_ totalSeconds: Int) -> String {
        let mins = totalSeconds / 60
        let secs = totalSeconds % 60
        return String(format: "%d:%02d", mins, secs)
    }
}
