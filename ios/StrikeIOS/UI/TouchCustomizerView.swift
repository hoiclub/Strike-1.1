import SwiftUI

struct TouchCustomizerView: View {
    @ObservedObject var coordinator: StrikeCoordinator
    @State private var draft: TouchHudConfig
    @State private var selectedControl: HudControlId = .fireRight
    @State private var showGameplaySettings: Bool = false

    init(coordinator: StrikeCoordinator) {
        _coordinator = ObservedObject(wrappedValue: coordinator)
        _draft = State(initialValue: coordinator.touchHudConfig)
    }

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Color(red: 0.078, green: 0.106, blue: 0.141), Color(red: 0.047, green: 0.063, blue: 0.086)],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            VStack(spacing: 6) {
                topToolbar

                if !showGameplaySettings {
                    placementCanvas
                    inspectorSheet
                } else {
                    settingsView
                }
            }
            .padding(.horizontal, 10)
            .padding(.vertical, 6)
        }
    }

    private var topToolbar: some View {
        HStack {
            HStack(spacing: 8) {
                Button {
                    coordinator.currentScreen = coordinator.activeEngine != nil ? .match : .mainMenu
                } label: {
                    Image(systemName: "arrow.left")
                        .font(.system(size: 15, weight: .bold))
                        .foregroundStyle(TacticalPalette.textPrimary)
                        .frame(width: 36, height: 36)
                        .background(TacticalPalette.surfaceElevated, in: Circle())
                }
                .buttonStyle(.plain)

                VStack(alignment: .leading, spacing: 1) {
                    Text(showGameplaySettings ? "CÀI ĐẶT & ĐỘ NHẠY" : "TÙY CHỈNH BẢNG ĐIỀU KHIỂN CẢM ỨNG")
                        .font(.system(size: 13, weight: .heavy))
                        .foregroundStyle(TacticalPalette.hlAmberGold)
                    Text(showGameplaySettings ? "Tạo bởi: hoiclub • Liên hệ: hoiclub@gmail.com" : "Kéo thả nút bất kỳ để di chuyển vị trí")
                        .font(.system(size: 10))
                        .foregroundStyle(TacticalPalette.textSecondary)
                }
            }

            Spacer()

            HStack(spacing: 8) {
                Button {
                    showGameplaySettings.toggle()
                } label: {
                    Label(showGameplaySettings ? "Vị Trí Nút" : "Cài Đặt", systemImage: "slider.horizontal.3")
                        .font(.system(size: 11, weight: .bold))
                }
                .buttonStyle(.bordered)
                .tint(TacticalPalette.ctPoliceBlue)

                Button {
                    draft = .defaultConfig
                } label: {
                    Image(systemName: "arrow.counterclockwise")
                        .font(.system(size: 13, weight: .bold))
                }
                .buttonStyle(.bordered)
                .tint(TacticalPalette.textSecondary)

                Button {
                    coordinator.sensitivity = Float(draft.lookSensitivity)
                    coordinator.autoAimEnabled = draft.autoAimLock
                    coordinator.showFps = draft.showFps
                    coordinator.soundEnabled = draft.soundEnabled
                    coordinator.soundEngine.enabled = draft.soundEnabled
                    coordinator.activeEngine?.autoAimLockEnabled = draft.autoAimLock
                    coordinator.saveTouchConfig(draft)
                    coordinator.currentScreen = coordinator.activeEngine != nil ? .match : .mainMenu
                } label: {
                    Label("LƯU", systemImage: "checkmark.circle.fill")
                        .font(.system(size: 11, weight: .bold))
                }
                .buttonStyle(.borderedProminent)
                .tint(TacticalPalette.csHudGreen)
                .foregroundStyle(TacticalPalette.background)
            }
        }
    }

    private var placementCanvas: some View {
        GeometryReader { geo in
            ZStack {
                RoundedRectangle(cornerRadius: 12)
                    .stroke(TacticalPalette.surfaceBorder, lineWidth: 1)

                // Center crosshair reference
                Circle()
                    .stroke(TacticalPalette.csHudGreen.opacity(0.6), lineWidth: 1.5)
                    .frame(width: 14, height: 14)

                ForEach(HudControlId.allCases) { id in
                    let p = draft.placement(for: id)
                    let isSelected = selectedControl == id
                    let baseW = baseWidth(for: id) * CGFloat(p.scale)
                    let baseH = baseHeight(for: id) * CGFloat(p.scale)

                    controlBadge(for: id, isSelected: isSelected)
                        .frame(width: baseW, height: baseH)
                        .opacity(p.visible ? p.opacity : 0.25)
                        .position(
                            x: CGFloat(p.xRatio) * geo.size.width,
                            y: CGFloat(p.yRatio) * geo.size.height
                        )
                        .gesture(
                            DragGesture(minimumDistance: 0)
                                .onChanged { value in
                                    selectedControl = id
                                    var updated = p
                                    updated.xRatio = min(max(Double(value.location.x / max(1, geo.size.width)), 0.05), 0.95)
                                    updated.yRatio = min(max(Double(value.location.y / max(1, geo.size.height)), 0.06), 0.94)
                                    draft.placements[id.rawValue] = updated
                                }
                        )
                }
            }
        }
    }

    private var inspectorSheet: some View {
        let p = draft.placement(for: selectedControl)
        return VStack(spacing: 6) {
            HStack {
                Text("Đang chọn: \(selectedControl.labelVi)")
                    .font(.system(size: 13, weight: .bold))
                    .foregroundStyle(TacticalPalette.hlAmberGold)

                Spacer()

                if selectedControl.canHide {
                    Toggle("Hiển thị", isOn: Binding(
                        get: { p.visible },
                        set: { vis in
                            var updated = p
                            updated.visible = vis
                            draft.placements[selectedControl.rawValue] = updated
                        }
                    ))
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(TacticalPalette.textSecondary)
                    .tint(TacticalPalette.csHudGreen)
                    .fixedSize()
                }
            }

            HStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Kích thước: \(Int(p.scale * 100))%")
                        .font(.system(size: 10, weight: .semibold))
                        .foregroundStyle(TacticalPalette.textPrimary)
                    Slider(
                        value: Binding(
                            get: { p.scale },
                            set: { s in
                                var updated = p
                                updated.scale = s
                                draft.placements[selectedControl.rawValue] = updated
                            }
                        ),
                        in: 0.6...1.6
                    )
                    .tint(TacticalPalette.hlAmberGold)
                }

                VStack(alignment: .leading, spacing: 2) {
                    Text("Độ mờ: \(Int(p.opacity * 100))%")
                        .font(.system(size: 10, weight: .semibold))
                        .foregroundStyle(TacticalPalette.textPrimary)
                    Slider(
                        value: Binding(
                            get: { p.opacity },
                            set: { a in
                                var updated = p
                                updated.opacity = a
                                draft.placements[selectedControl.rawValue] = updated
                            }
                        ),
                        in: 0.25...1.0
                    )
                    .tint(TacticalPalette.ctPoliceBlue)
                }
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 8)
        .background(TacticalPalette.surface, in: RoundedRectangle(cornerRadius: 14))
        .overlay(RoundedRectangle(cornerRadius: 14).stroke(TacticalPalette.hlAmberGold.opacity(0.5), lineWidth: 1))
    }

    private var settingsView: some View {
        ScrollView {
            VStack(spacing: 12) {
                HStack(spacing: 16) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("Độ nhạy xoay camera: \(String(format: "%.1fx", draft.lookSensitivity))")
                            .font(.system(size: 12, weight: .bold))
                            .foregroundStyle(TacticalPalette.hlAmberGold)
                        Slider(value: $draft.lookSensitivity, in: 0.3...2.5, step: 0.1)
                            .tint(TacticalPalette.hlAmberGold)
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        Text("Âm lượng SFX: \(Int(draft.masterVolume * 100))%")
                            .font(.system(size: 12, weight: .bold))
                            .foregroundStyle(TacticalPalette.ctPoliceBlue)
                        Slider(
                            value: Binding(
                                get: { draft.masterVolume },
                                set: { v in
                                    draft.masterVolume = v
                                    draft.soundEnabled = v > 0.01
                                }
                            ),
                            in: 0...1
                        )
                        .tint(TacticalPalette.ctPoliceBlue)
                    }
                }

                HStack(spacing: 20) {
                    Toggle("Tâm tự động (PUBG)", isOn: $draft.autoAimLock)
                    Toggle("Hiện FPS", isOn: $draft.showFps)
                }
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(TacticalPalette.textPrimary)
                .tint(TacticalPalette.csHudGreen)

                HStack {
                    Label("Tạo bởi: hoiclub", systemImage: "info.circle.fill")
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundStyle(TacticalPalette.hlAmberGold)
                    Spacer()
                    Label("Liên hệ: hoiclub@gmail.com", systemImage: "envelope.fill")
                        .font(.system(size: 12))
                        .foregroundStyle(TacticalPalette.textPrimary)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 10)
                .background(TacticalPalette.surfaceElevated, in: RoundedRectangle(cornerRadius: 10))
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(TacticalPalette.surfaceBorder, lineWidth: 1))
            }
            .padding(16)
            .frame(maxWidth: 680)
            .background(TacticalPalette.surface, in: RoundedRectangle(cornerRadius: 14))
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(TacticalPalette.hlAmberGold.opacity(0.55), lineWidth: 1.2))
        }
    }

    private func baseWidth(for id: HudControlId) -> CGFloat {
        switch id {
        case .joystick: return 106
        case .fireRight: return 74
        case .weaponBar: return 162
        case .scoreboard: return 68
        default: return 54
        }
    }

    private func baseHeight(for id: HudControlId) -> CGFloat {
        switch id {
        case .weaponBar: return 42
        case .scoreboard: return 28
        default: return baseWidth(for: id)
        }
    }

    @ViewBuilder
    private func controlBadge(for id: HudControlId, isSelected: Bool) -> some View {
        let fillColor = isSelected ? TacticalPalette.hlAmberGold.opacity(0.28) : TacticalPalette.surfaceElevated.opacity(0.82)
        let strokeColor = isSelected ? TacticalPalette.hlAmberGold : TacticalPalette.ctPoliceBlue.opacity(0.72)
        let textColor = isSelected ? TacticalPalette.hlAmberGold : TacticalPalette.textPrimary
        let lw: CGFloat = isSelected ? 2.5 : 1.2

        if id == .weaponBar || id == .scoreboard {
            RoundedRectangle(cornerRadius: 10)
                .fill(fillColor)
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(strokeColor, lineWidth: lw))
                .overlay(
                    Text(id.shortLabel)
                        .font(.system(size: 10, weight: .bold))
                        .foregroundStyle(textColor)
                        .lineLimit(1)
                        .padding(4)
                )
        } else {
            Circle()
                .fill(fillColor)
                .overlay(Circle().stroke(strokeColor, lineWidth: lw))
                .overlay(
                    Text(id.shortLabel)
                        .font(.system(size: 9, weight: .bold))
                        .foregroundStyle(textColor)
                        .multilineTextAlignment(.center)
                        .lineLimit(2)
                        .padding(4)
                )
        }
    }
}
