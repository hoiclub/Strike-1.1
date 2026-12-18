import SwiftUI

struct GameView: View {
    @ObservedObject var coordinator: StrikeCoordinator
    @ObservedObject var engine: GameEngine

    @State private var hud: HudSnapshot = HudSnapshot()
    @State private var showBuyMenu = false
    @State private var showScoreboard = false
    @State private var showPauseMenu = false

    private var activeSensitivity: Float {
        Float(coordinator.touchHudConfig.lookSensitivity)
    }

    var body: some View {
        ZStack {
            // 1. 3D SceneKit Viewport + touch look gesture
            GameSceneView(engine: engine, sensitivity: activeSensitivity) { snap in
                hud = snap
            }
            .ignoresSafeArea()

            // 2. Damage Vignette Flash
            if hud.damageFlashAlpha > 0.01 {
                TacticalPalette.dangerRed
                    .opacity(Double(hud.damageFlashAlpha) * 0.35)
                    .ignoresSafeArea()
                    .allowsHitTesting(false)
            }

            // 3. Center Crosshair / Sniper Scope + Target Lock Tag
            ClassicCrosshairOverlayView(hud: hud)
                .ignoresSafeArea()
                .allowsHitTesting(false)

            if !hud.isLanMultiplayer, let lockName = hud.lockedTargetName, hud.playerAlive {
                Text("KHÓA: \(lockName) • \(Int(hud.lockedTargetDistance))m")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(hud.aimingAtEnemy ? TacticalPalette.terroristCrimson : TacticalPalette.hlAmberGold)
                    .padding(.horizontal, 9)
                    .padding(.vertical, 3)
                    .background(Color.black.opacity(0.66), in: RoundedRectangle(cornerRadius: 6))
                    .overlay(
                        RoundedRectangle(cornerRadius: 6)
                            .stroke(hud.aimingAtEnemy ? TacticalPalette.terroristCrimson : TacticalPalette.hlAmberGold, lineWidth: 1)
                    )
                    .offset(y: 38)
                    .allowsHitTesting(false)
            }

            if hud.playerAlive && hud.isReloading {
                VStack(spacing: 4) {
                    Text("ĐANG NẠP ĐẠN...")
                        .font(.system(size: 10, weight: .bold))
                        .foregroundStyle(TacticalPalette.hlAmberGold)
                    ProgressView(value: Double(hud.reloadProgress))
                        .frame(width: 112)
                        .tint(TacticalPalette.hlAmberGold)
                }
                .offset(y: 62)
                .allowsHitTesting(false)
            }

            // 4. Safe-Area Top HUD, Center Prompts, Bottom Status Bars
            ZStack {
                topLeftOverlay
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)

                topCenterOverlay
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)

                topRightOverlay
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topTrailing)

                if hud.playerAlive && hud.activeSlot == .grenade && hud.heCount > 0 && hud.smokeCount > 0 {
                    quickGrenadeSwitcher
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                        .padding(.bottom, 58)
                }

                if hud.playerAlive {
                    ClassicBottomStatusBarsView(hud: hud)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottom)
                }
            }
            .padding(.horizontal, 10)
            .padding(.vertical, 6)

            // 5. Customizable 13-Control Touch Layer (positioned in safe-area frame matching Android)
            GeometryReader { geo in
                touchControlsLayer(size: geo.size)
            }
            .padding(.horizontal, 4)
            .padding(.vertical, 4)

            // 6. Match End Modal
            if hud.roundPhase == .matchEnd && !showPauseMenu {
                matchEndOverlay
            }

            // 7. Buy Menu Modal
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

            // 8. Scoreboard Modal
            if showScoreboard {
                ScoreboardView(hud: hud) {
                    showScoreboard = false
                }
            }

            // 9. Pause Menu Modal
            if showPauseMenu {
                pauseOverlay
            }
        }
        .onAppear {
            engine.paused = false
            engine.autoAimLockEnabled = coordinator.touchHudConfig.autoAimLock
        }
        .onDisappear {
            engine.moveInputX = 0
            engine.moveInputY = 0
            engine.fireHeld = false
            engine.spectatorVerticalMove = 0
            engine.paused = false
        }
    }

    // MARK: - Top-Left: Banner + Radar + Zone + Hostages

    private var topLeftOverlay: some View {
        VStack(alignment: .leading, spacing: 4) {
            if !hud.bannerTitle.isEmpty {
                VStack(alignment: .leading, spacing: 1) {
                    Text(hud.bannerTitle)
                        .font(.system(size: 12, weight: .heavy))
                        .foregroundStyle(TacticalPalette.hlAmberGold)
                        .lineLimit(1)
                    if !hud.bannerSubtitle.isEmpty {
                        Text(hud.bannerSubtitle)
                            .font(.system(size: 10, weight: .semibold))
                            .foregroundStyle(TacticalPalette.textPrimary)
                            .lineLimit(2)
                    }
                }
                .padding(.horizontal, 9)
                .padding(.vertical, 4)
                .frame(maxWidth: 220, alignment: .leading)
                .background(Color.black.opacity(0.78), in: RoundedRectangle(cornerRadius: 7))
                .overlay(RoundedRectangle(cornerRadius: 7).stroke(TacticalPalette.hlAmberGold, lineWidth: 1))
            }

            TacticalRadarView(hud: hud)
                .allowsHitTesting(false)

            if !hud.currentZoneName.isEmpty {
                Text(hud.currentZoneName)
                    .font(.system(size: 10, weight: .bold))
                    .foregroundStyle(TacticalPalette.textPrimary)
                    .padding(.horizontal, 8)
                    .padding(.vertical, 2)
                    .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 6))
                    .overlay(RoundedRectangle(cornerRadius: 6).stroke(TacticalPalette.hlAmberGold.opacity(0.45), lineWidth: 1))
                    .allowsHitTesting(false)
            }

            if hud.mode == .classicRescue && hud.totalHostages > 0 {
                let extra = hud.hostagesFollowing > 0 ? " (Đang dẫn \(hud.hostagesFollowing))" : ""
                Text("Con tin: \(hud.hostagesRescued)/\(hud.totalHostages)\(extra)")
                    .font(.system(size: 10, weight: .bold))
                    .foregroundStyle(TacticalPalette.hlAmberGold)
                    .padding(.horizontal, 8)
                    .padding(.vertical, 2)
                    .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 6))
                    .allowsHitTesting(false)
            }
        }
    }

    // MARK: - Top-Center: Score/Timer + Context Prompts + Spectator

    private var topCenterOverlay: some View {
        VStack(spacing: 4) {
            Button {
                showScoreboard.toggle()
            } label: {
                HStack(spacing: 10) {
                    HStack(spacing: 3) {
                        Text("CT(\(hud.ctAliveCount))")
                            .font(.system(size: 10, weight: .bold))
                        Text("\(hud.ctScore)")
                            .font(.system(size: 15, weight: .heavy).monospacedDigit())
                    }
                    .foregroundStyle(TacticalPalette.ctPoliceBlue)

                    Text(timeString(hud.phaseTimeLeftSec))
                        .font(.system(size: 15, weight: .heavy).monospacedDigit())
                        .foregroundStyle(TacticalPalette.hlAmberGold)

                    HStack(spacing: 3) {
                        Text("\(hud.tScore)")
                            .font(.system(size: 15, weight: .heavy).monospacedDigit())
                        Text("T(\(hud.tAliveCount))")
                            .font(.system(size: 10, weight: .bold))
                    }
                    .foregroundStyle(TacticalPalette.terroristCrimson)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 3)
                .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 8))
                .overlay(
                    RoundedRectangle(cornerRadius: 8)
                        .stroke(TacticalPalette.hlAmberGold.opacity(0.5), lineWidth: 1)
                )
            }
            .buttonStyle(.plain)

            if hud.isLanMultiplayer && !hud.lanRoleLabel.isEmpty {
                Text(hud.lanRoleLabel)
                    .font(.system(size: 10, weight: .bold))
                    .foregroundStyle(TacticalPalette.csHudGreen)
                    .padding(.horizontal, 8)
                    .padding(.vertical, 2)
                    .background(Color(red: 0.035, green: 0.071, blue: 0.110).opacity(0.75), in: RoundedRectangle(cornerRadius: 6))
                    .overlay(RoundedRectangle(cornerRadius: 6).stroke(TacticalPalette.csHudGreen.opacity(0.6), lineWidth: 1))
                    .allowsHitTesting(false)
            }

            if hud.nearHostagePrompt {
                Text("Nhấn nút [E] để giải cứu / dẫn Con Tin!")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(TacticalPalette.background)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background(TacticalPalette.csHudGreen.opacity(0.90), in: RoundedRectangle(cornerRadius: 6))
                    .allowsHitTesting(false)
            } else if let wp = hud.nearPickupWeaponName, hud.playerAlive {
                Text("Nhấn nút [E] để nhặt \(wp)")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(TacticalPalette.background)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background(TacticalPalette.hlAmberGold.opacity(0.92), in: RoundedRectangle(cornerRadius: 6))
                    .allowsHitTesting(false)
            }

            if !hud.playerAlive {
                spectatorControls
            }
        }
    }

    private var spectatorControls: some View {
        VStack(spacing: 4) {
            Text(hud.mode == .deathmatch ? "Đã hy sinh • Hồi sinh sau \(hud.respawnTimeLeftSec)s..." : "Bạn đã hy sinh • Chế độ theo dõi")
                .font(.system(size: 12, weight: .bold))
                .foregroundStyle(.white)
                .padding(.horizontal, 12)
                .padding(.vertical, 4)
                .background(TacticalPalette.dangerRed.opacity(0.86), in: RoundedRectangle(cornerRadius: 8))

            HStack(spacing: 8) {
                Text(
                    hud.spectatorMode == .followTarget && hud.spectatorTargetName != nil
                    ? "Theo dõi: \(hud.spectatorTargetName!)"
                    : "Kéo để xoay • Joystick để bay"
                )
                .font(.system(size: 10, weight: .semibold))
                .foregroundStyle(TacticalPalette.textPrimary)

                let isFree = hud.spectatorMode == .freeRoam
                Button {
                    engine.setSpectatorFreeRoam()
                } label: {
                    Text("Bay Tự Do")
                        .font(.system(size: 10, weight: .bold))
                        .foregroundStyle(isFree ? TacticalPalette.hlAmberGold : TacticalPalette.textSecondary)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(isFree ? TacticalPalette.hlAmberGold.opacity(0.25) : TacticalPalette.surface, in: RoundedRectangle(cornerRadius: 7))
                        .overlay(RoundedRectangle(cornerRadius: 7).stroke(isFree ? TacticalPalette.hlAmberGold : TacticalPalette.surfaceBorder, lineWidth: 1))
                }
                .buttonStyle(.plain)

                Button {
                    engine.cycleSpectatorTarget()
                } label: {
                    Text("Theo Dõi Bot")
                        .font(.system(size: 10, weight: .bold))
                        .foregroundStyle(!isFree ? TacticalPalette.csHudGreen : TacticalPalette.textSecondary)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(!isFree ? TacticalPalette.csHudGreen.opacity(0.25) : TacticalPalette.surface, in: RoundedRectangle(cornerRadius: 7))
                        .overlay(RoundedRectangle(cornerRadius: 7).stroke(!isFree ? TacticalPalette.csHudGreen : TacticalPalette.surfaceBorder, lineWidth: 1))
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 10))
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(TacticalPalette.hlAmberGold.opacity(0.6), lineWidth: 1))
        }
    }

    // MARK: - Top-Right: Auto Aim + FPS + Pause + Kill Feed

    private var topRightOverlay: some View {
        VStack(alignment: .trailing, spacing: 4) {
            HStack(spacing: 6) {
                if !hud.isLanMultiplayer {
                    Button {
                        coordinator.autoAimEnabled.toggle()
                        coordinator.touchHudConfig.autoAimLock = coordinator.autoAimEnabled
                        coordinator.saveTouchConfig(coordinator.touchHudConfig)
                        engine.autoAimLockEnabled = coordinator.autoAimEnabled
                    } label: {
                        HStack(spacing: 4) {
                            Image(systemName: "scope")
                                .font(.system(size: 12, weight: .bold))
                            Text(coordinator.touchHudConfig.autoAimLock ? "AUTO AIM: BẬT" : "AUTO AIM: TẮT")
                                .font(.system(size: 10, weight: .bold))
                        }
                        .foregroundStyle(coordinator.touchHudConfig.autoAimLock ? TacticalPalette.hlAmberGold : TacticalPalette.textSecondary)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 7)
                        .background(
                            coordinator.touchHudConfig.autoAimLock
                            ? Color(red: 0.094, green: 0.149, blue: 0.102).opacity(0.82)
                            : TacticalPalette.hudTranslucentBg,
                            in: RoundedRectangle(cornerRadius: 8)
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: 8)
                                .stroke(coordinator.touchHudConfig.autoAimLock ? TacticalPalette.hlAmberGold : TacticalPalette.textSecondary.opacity(0.4), lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                }

                if coordinator.touchHudConfig.showFps && coordinator.showFps {
                    Text("\(hud.fps) FPS")
                        .font(.system(size: 10, weight: .bold).monospacedDigit())
                        .foregroundStyle(TacticalPalette.csHudGreen)
                        .padding(.horizontal, 7)
                        .padding(.vertical, 5)
                        .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 6))
                }

                Button {
                    showPauseMenu = true
                    engine.paused = true
                } label: {
                    Image(systemName: "pause.fill")
                        .font(.system(size: 15, weight: .bold))
                        .foregroundStyle(TacticalPalette.hlAmberGold)
                        .frame(width: 38, height: 38)
                        .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 8))
                        .overlay(RoundedRectangle(cornerRadius: 8).stroke(TacticalPalette.hlAmberGold.opacity(0.55), lineWidth: 1))
                }
                .buttonStyle(.plain)
            }

            // Kill feed
            ForEach(hud.killFeed.prefix(4)) { kf in
                HStack(spacing: 4) {
                    Text(kf.killerName)
                        .foregroundStyle(kf.killerTeam == .counterTerrorist ? TacticalPalette.ctPoliceBlue : TacticalPalette.terroristCrimson)
                    Text(kf.isHeadshot ? "[\(kf.weaponCode) HS]" : "[\(kf.weaponCode)]")
                        .foregroundStyle(kf.isHeadshot ? TacticalPalette.hlAmberGold : TacticalPalette.textSecondary)
                    Text(kf.victimName)
                        .foregroundStyle(kf.victimTeam == .counterTerrorist ? TacticalPalette.ctPoliceBlue : TacticalPalette.terroristCrimson)
                }
                .font(.system(size: 10, weight: .bold))
                .padding(.horizontal, 7)
                .padding(.vertical, 2)
                .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 5))
                .allowsHitTesting(false)
            }
        }
    }

    // MARK: - Quick HE / Smoke Switcher

    private var quickGrenadeSwitcher: some View {
        let heSelected = hud.activeGrenadeType == .heGrenade
        return HStack(spacing: 8) {
            Button {
                engine.selectGrenade(.heGrenade)
            } label: {
                Text("HE NỔ (\(hud.heCount))")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(heSelected ? TacticalPalette.hlAmberGold : TacticalPalette.textPrimary)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 7)
                    .background(heSelected ? TacticalPalette.hlAmberGold.opacity(0.30) : TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 8))
                    .overlay(RoundedRectangle(cornerRadius: 8).stroke(heSelected ? TacticalPalette.hlAmberGold : TacticalPalette.surfaceBorder, lineWidth: 1))
            }
            .buttonStyle(.plain)

            Button {
                engine.selectGrenade(.smokeGrenade)
            } label: {
                Text("KHÓI (\(hud.smokeCount))")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(!heSelected ? TacticalPalette.ctPoliceBlue : TacticalPalette.textPrimary)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 7)
                    .background(!heSelected ? TacticalPalette.ctPoliceBlue.opacity(0.32) : TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 8))
                    .overlay(RoundedRectangle(cornerRadius: 8).stroke(!heSelected ? TacticalPalette.ctPoliceBlue : TacticalPalette.surfaceBorder, lineWidth: 1))
            }
            .buttonStyle(.plain)
        }
    }

    // MARK: - 13-Control Customizable Touch Layer

    private func touchControlsLayer(size: CGSize) -> some View {
        let cfg = coordinator.touchHudConfig
        let isFirearm = hud.activeWeapon.slot == .primary || hud.activeWeapon.slot == .secondary
        let sens = activeSensitivity

        return ZStack {
            // Joystick (active alive & spectator free roam)
            let joy = cfg.placement(for: .joystick)
            if joy.visible {
                let sz = CGFloat(106.0 * joy.scale)
                VirtualJoystickControlView(sizePt: sz, opacity: joy.opacity) { mx, my in
                    engine.moveInputX = mx
                    engine.moveInputY = my
                }
                .position(x: CGFloat(joy.xRatio) * size.width, y: CGFloat(joy.yRatio) * size.height)
            }

            // Right Fire Button
            let fireR = cfg.placement(for: .fireRight)
            if fireR.visible && hud.playerAlive {
                let sz = CGFloat(74.0 * fireR.scale)
                HoldFireButtonView(
                    sizePt: sz,
                    opacity: fireR.opacity,
                    sensitivity: sens,
                    onFireChanged: { engine.fireHeld = $0 },
                    onFireTap: { engine.triggerFireTap() },
                    onDragLook: { dx, dy in engine.addLookDelta(dxDeg: dx, dyDeg: dy) }
                )
                .position(x: CGFloat(fireR.xRatio) * size.width, y: CGFloat(fireR.yRatio) * size.height)
            }

            // Left Fire Button
            let fireL = cfg.placement(for: .fireLeft)
            if fireL.visible && hud.playerAlive {
                let sz = CGFloat(56.0 * fireL.scale)
                HoldFireButtonView(
                    sizePt: sz,
                    opacity: fireL.opacity,
                    sensitivity: sens,
                    onFireChanged: { engine.fireHeld = $0 },
                    onFireTap: { engine.triggerFireTap() },
                    onDragLook: { dx, dy in engine.addLookDelta(dxDeg: dx, dyDeg: dy) }
                )
                .position(x: CGFloat(fireL.xRatio) * size.width, y: CGFloat(fireL.yRatio) * size.height)
            }

            // Scope / ADS Button
            let scope = cfg.placement(for: .scopeAlt)
            if scope.visible && hud.playerAlive && isFirearm {
                let sz = CGFloat(52.0 * scope.scale)
                ActionRoundButtonView(
                    sizePt: sz,
                    opacity: scope.opacity,
                    label: hud.scopeLevel > 0 ? "THOÁT" : "NGẮM",
                    accent: hud.scopeLevel > 0 ? TacticalPalette.hlAmberGold : TacticalPalette.ctPoliceBlue,
                    systemIcon: "viewfinder",
                    onClick: { engine.toggleScopeOrSilencer() }
                )
                .position(x: CGFloat(scope.xRatio) * size.width, y: CGFloat(scope.yRatio) * size.height)
            }

            // Silencer Toggle (M4A1 / USP)
            let sil = cfg.placement(for: .silencer)
            if sil.visible && hud.playerAlive && hud.activeWeapon.hasSilencer {
                let sz = CGFloat(48.0 * sil.scale)
                ActionRoundButtonView(
                    sizePt: sz,
                    opacity: sil.opacity,
                    label: hud.silenced ? "GỠ SIL" : "GẮN SIL",
                    accent: hud.silenced ? TacticalPalette.csHudGreen : TacticalPalette.textSecondary,
                    systemIcon: "slider.horizontal.3",
                    onClick: { engine.toggleSilencerOnly() }
                )
                .position(x: CGFloat(sil.xRatio) * size.width, y: CGFloat(sil.yRatio) * size.height)
            }

            // Reload Button
            let reload = cfg.placement(for: .reload)
            if reload.visible && hud.playerAlive {
                let sz = CGFloat(52.0 * reload.scale)
                ActionRoundButtonView(
                    sizePt: sz,
                    opacity: reload.opacity,
                    label: "NẠP",
                    accent: TacticalPalette.hlAmberGold,
                    systemIcon: "arrow.clockwise",
                    onClick: { engine.reloadPlayer() }
                )
                .position(x: CGFloat(reload.xRatio) * size.width, y: CGFloat(reload.yRatio) * size.height)
            }

            // Jump / Spectator Fly Up
            let jump = cfg.placement(for: .jump)
            if jump.visible {
                let sz = CGFloat(52.0 * jump.scale)
                if hud.playerAlive {
                    ActionRoundButtonView(
                        sizePt: sz,
                        opacity: jump.opacity,
                        label: "NHẢY",
                        accent: TacticalPalette.textPrimary,
                        systemIcon: "arrow.up",
                        onClick: { engine.queueJump() }
                    )
                    .position(x: CGFloat(jump.xRatio) * size.width, y: CGFloat(jump.yRatio) * size.height)
                } else {
                    HoldActionRoundButtonView(
                        sizePt: sz,
                        opacity: jump.opacity,
                        label: "NÂNG",
                        accent: TacticalPalette.hlAmberGold,
                        systemIcon: "arrow.up",
                        onHoldChanged: { held in engine.spectatorVerticalMove = held ? 1 : 0 }
                    )
                    .position(x: CGFloat(jump.xRatio) * size.width, y: CGFloat(jump.yRatio) * size.height)
                }
            }

            // Crouch / Spectator Fly Down
            let crouch = cfg.placement(for: .crouch)
            if crouch.visible {
                let sz = CGFloat(50.0 * crouch.scale)
                if hud.playerAlive {
                    ActionRoundButtonView(
                        sizePt: sz,
                        opacity: crouch.opacity,
                        label: engine.player.crouching ? "ĐỨNG" : "NGỒI",
                        accent: engine.player.crouching ? TacticalPalette.hlAmberGold : TacticalPalette.textSecondary,
                        systemIcon: "arrow.down.to.line",
                        onClick: { engine.toggleCrouch() }
                    )
                    .position(x: CGFloat(crouch.xRatio) * size.width, y: CGFloat(crouch.yRatio) * size.height)
                } else {
                    HoldActionRoundButtonView(
                        sizePt: sz,
                        opacity: crouch.opacity,
                        label: "HẠ",
                        accent: TacticalPalette.ctPoliceBlue,
                        systemIcon: "arrow.down.to.line",
                        onHoldChanged: { held in engine.spectatorVerticalMove = held ? -1 : 0 }
                    )
                    .position(x: CGFloat(crouch.xRatio) * size.width, y: CGFloat(crouch.yRatio) * size.height)
                }
            }

            // Use / Rescue Hostage / Pickup Dropped Gun (E)
            let useBtn = cfg.placement(for: .useAction)
            if useBtn.visible && hud.playerAlive && (hud.nearHostagePrompt || hud.nearPickupWeaponName != nil) {
                let sz = CGFloat(54.0 * useBtn.scale)
                ActionRoundButtonView(
                    sizePt: sz,
                    opacity: useBtn.opacity,
                    label: hud.nearHostagePrompt ? "CỨU [E]" : "NHẶT [E]",
                    accent: hud.nearHostagePrompt ? TacticalPalette.csHudGreen : TacticalPalette.hlAmberGold,
                    systemIcon: "hand.raised.fill",
                    onClick: { engine.triggerUseAction() }
                )
                .position(x: CGFloat(useBtn.xRatio) * size.width, y: CGFloat(useBtn.yRatio) * size.height)
            }

            // Drop Active Firearm (G)
            let dropBtn = cfg.placement(for: .dropWeapon)
            if dropBtn.visible && hud.playerAlive && isFirearm {
                let sz = CGFloat(50.0 * dropBtn.scale)
                ActionRoundButtonView(
                    sizePt: sz,
                    opacity: dropBtn.opacity,
                    label: "VỨT [G]",
                    accent: TacticalPalette.terroristCrimson,
                    systemIcon: "arrow.uturn.down.circle",
                    onClick: { engine.dropActiveWeapon() }
                )
                .position(x: CGFloat(dropBtn.xRatio) * size.width, y: CGFloat(dropBtn.yRatio) * size.height)
            }

            // Buy Button (B)
            let buy = cfg.placement(for: .buyButton)
            if buy.visible && hud.inBuyZone {
                let sz = CGFloat(54.0 * buy.scale)
                ActionRoundButtonView(
                    sizePt: sz,
                    opacity: buy.opacity,
                    label: "MUA [B]",
                    accent: TacticalPalette.csHudGreen,
                    systemIcon: "cart.fill",
                    onClick: { showBuyMenu = true }
                )
                .position(x: CGFloat(buy.xRatio) * size.width, y: CGFloat(buy.yRatio) * size.height)
            }

            // Weapon Switch Bar
            let wbar = cfg.placement(for: .weaponBar)
            if wbar.visible && hud.playerAlive {
                let baseW: Double = hud.hasGrenade ? 196.0 : 162.0
                WeaponBarControlView(
                    widthPt: CGFloat(baseW * wbar.scale),
                    heightPt: CGFloat(42.0 * wbar.scale),
                    opacity: wbar.opacity,
                    hud: hud,
                    onSelectSlot: { engine.switchSlot($0) }
                )
                .position(x: CGFloat(wbar.xRatio) * size.width, y: CGFloat(wbar.yRatio) * size.height)
            }

            // Scoreboard TAB button
            let tab = cfg.placement(for: .scoreboard)
            if tab.visible {
                Button {
                    showScoreboard.toggle()
                } label: {
                    Text("TAB")
                        .font(.system(size: 10, weight: .bold))
                        .foregroundStyle(TacticalPalette.textPrimary)
                        .frame(width: CGFloat(68.0 * tab.scale), height: CGFloat(26.0 * tab.scale))
                        .background(TacticalPalette.hudTranslucentBg, in: RoundedRectangle(cornerRadius: 6))
                        .overlay(RoundedRectangle(cornerRadius: 6).stroke(TacticalPalette.textSecondary.opacity(0.5), lineWidth: 1))
                }
                .buttonStyle(.plain)
                .opacity(tab.opacity)
                .position(x: CGFloat(tab.xRatio) * size.width, y: CGFloat(tab.yRatio) * size.height)
            }
        }
    }

    // MARK: - Match End & Pause Overlays

    private var matchEndOverlay: some View {
        ZStack {
            Color.black.opacity(0.78).ignoresSafeArea()
            VStack(spacing: 12) {
                Text(hud.bannerTitle)
                    .font(.title2.bold())
                    .foregroundStyle(TacticalPalette.hlAmberGold)
                Text(hud.bannerSubtitle)
                    .font(.subheadline)
                    .foregroundStyle(TacticalPalette.textPrimary)
                Text("CT \(hud.ctScore) — \(hud.tScore) T")
                    .font(.title3.bold().monospacedDigit())
                    .foregroundStyle(TacticalPalette.csHudGreen)

                HStack(spacing: 10) {
                    Button("Về Menu") {
                        coordinator.exitMatchToMenu()
                    }
                    .buttonStyle(.bordered)
                    .tint(.white)

                    if !hud.isLanMultiplayer || hud.isLanHost {
                        Button("Chơi Lại") {
                            engine.restartMatch()
                            hud = engine.buildHudSnapshot(fps: hud.fps)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(TacticalPalette.hlAmberGold)
                        .foregroundStyle(TacticalPalette.background)
                    }
                }
            }
            .padding(22)
            .frame(maxWidth: 420)
            .background(TacticalPalette.surface, in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(TacticalPalette.hlAmberGold, lineWidth: 2))
            .padding()
        }
    }

    private var pauseOverlay: some View {
        let otherTeam: Team = hud.playerTeam == .counterTerrorist ? .terrorist : .counterTerrorist
        return ZStack {
            Color.black.opacity(0.78).ignoresSafeArea()

            VStack(spacing: 11) {
                Text("TẠM DỪNG (PAUSE)")
                    .font(.title3.bold())
                    .foregroundStyle(TacticalPalette.hlAmberGold)

                VStack(alignment: .leading, spacing: 4) {
                    Text("Độ nhạy xoay tâm: \(String(format: "%.1fx", coordinator.touchHudConfig.lookSensitivity))")
                        .font(.caption.bold())
                        .foregroundStyle(TacticalPalette.textPrimary)
                    Slider(
                        value: Binding(
                            get: { coordinator.touchHudConfig.lookSensitivity },
                            set: { val in
                                coordinator.touchHudConfig.lookSensitivity = val
                                coordinator.sensitivity = Float(val)
                                coordinator.saveTouchConfig(coordinator.touchHudConfig)
                            }
                        ),
                        in: 0.3...2.5,
                        step: 0.1
                    )
                    .tint(TacticalPalette.hlAmberGold)
                }

                Toggle("Hiển thị FPS", isOn: Binding(
                    get: { coordinator.touchHudConfig.showFps },
                    set: { val in
                        coordinator.showFps = val
                        coordinator.touchHudConfig.showFps = val
                        coordinator.saveTouchConfig(coordinator.touchHudConfig)
                    }
                ))
                .font(.caption.bold())
                .tint(TacticalPalette.csHudGreen)

                Toggle("Âm thanh hiệu ứng", isOn: Binding(
                    get: { coordinator.soundEnabled },
                    set: { val in
                        coordinator.soundEnabled = val
                        coordinator.touchHudConfig.soundEnabled = val
                        coordinator.soundEngine.enabled = val
                        coordinator.saveTouchConfig(coordinator.touchHudConfig)
                    }
                ))
                .font(.caption.bold())
                .tint(TacticalPalette.hlAmberGold)

                Button {
                    showPauseMenu = false
                    engine.paused = false
                } label: {
                    Label("Tiếp Tục Trận Đấu", systemImage: "play.fill")
                        .font(.subheadline.bold())
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                }
                .buttonStyle(.borderedProminent)
                .tint(TacticalPalette.hlAmberGold)
                .foregroundStyle(TacticalPalette.background)

                Button {
                    engine.switchPlayerTeam(otherTeam)
                    showPauseMenu = false
                    engine.paused = false
                    hud = engine.buildHudSnapshot(fps: hud.fps)
                } label: {
                    Label("Đổi sang \(otherTeam.displayNameVi)", systemImage: "arrow.left.arrow.right")
                        .font(.caption.bold())
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 6)
                }
                .buttonStyle(.bordered)
                .tint(TacticalPalette.ctPoliceBlue)

                Button {
                    showPauseMenu = false
                    coordinator.currentScreen = .touchCustomizer
                } label: {
                    Label("Tùy Chỉnh Phím Cảm Ứng", systemImage: "gamecontroller.fill")
                        .font(.caption.bold())
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 6)
                }
                .buttonStyle(.bordered)
                .tint(TacticalPalette.csHudGreen)

                HStack(spacing: 10) {
                    if !hud.isLanMultiplayer || hud.isLanHost {
                        Button {
                            engine.restartMatch()
                            showPauseMenu = false
                            engine.paused = false
                            hud = engine.buildHudSnapshot(fps: hud.fps)
                        } label: {
                            Label("Chơi Lại", systemImage: "arrow.clockwise")
                                .font(.caption.bold())
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.bordered)
                        .tint(TacticalPalette.textPrimary)
                    }

                    Button {
                        showPauseMenu = false
                        coordinator.exitMatchToMenu()
                    } label: {
                        Label("Thoát Menu", systemImage: "rectangle.portrait.and.arrow.right")
                            .font(.caption.bold())
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .tint(TacticalPalette.dangerRed)
                }
            }
            .foregroundStyle(TacticalPalette.textPrimary)
            .padding(18)
            .frame(maxWidth: 400)
            .background(TacticalPalette.surface, in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(TacticalPalette.hlAmberGold.opacity(0.7), lineWidth: 1.5))
            .padding()
        }
    }

    private func timeString(_ totalSeconds: Int) -> String {
        let mins = totalSeconds / 60
        let secs = totalSeconds % 60
        return String(format: "%02d:%02d", mins, secs)
    }
}
