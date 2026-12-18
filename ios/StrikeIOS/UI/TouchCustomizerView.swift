import SwiftUI

struct TouchCustomizerView: View {
    @ObservedObject var coordinator: StrikeCoordinator
    @State private var workingConfig: TouchHudConfig
    @State private var selectedControl: HudControlId = .fireRight

    init(coordinator: StrikeCoordinator) {
        _coordinator = ObservedObject(wrappedValue: coordinator)
        _workingConfig = State(initialValue: coordinator.touchHudConfig)
    }

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Color(red: 0.08, green: 0.09, blue: 0.11), Color(red: 0.14, green: 0.12, blue: 0.10)],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            // Center crosshair reference
            Image(systemName: "plus")
                .font(.title2)
                .foregroundStyle(.green.opacity(0.45))

            GeometryReader { geo in
                ForEach(HudControlId.allCases) { id in
                    let placement = workingConfig.placement(for: id)
                    let isSelected = selectedControl == id
                    let size = baseSize(for: id) * CGFloat(placement.scale)

                    controlBadge(for: id, isSelected: isSelected)
                        .frame(width: size, height: size)
                        .position(
                            x: placement.xRatio * geo.size.width,
                            y: placement.yRatio * geo.size.height
                        )
                        .gesture(
                            DragGesture(minimumDistance: 0)
                                .onChanged { value in
                                    selectedControl = id
                                    let clampedX = min(max(value.location.x / max(1, geo.size.width), 0.06), 0.94)
                                    let clampedY = min(max(value.location.y / max(1, geo.size.height), 0.10), 0.92)
                                    var updated = placement
                                    updated.xRatio = clampedX
                                    updated.yRatio = clampedY
                                    workingConfig.placements[id.rawValue] = updated
                                }
                        )
                }
            }
            .ignoresSafeArea()

            // Top floating control bar
            VStack {
                HStack(spacing: 12) {
                    Text("Kéo nút để chỉnh vị trí")
                        .font(.caption.bold())
                        .foregroundStyle(.orange)

                    Divider().frame(height: 18)

                    Text(selectedControl.labelVi)
                        .font(.caption.bold())
                        .foregroundStyle(.white)

                    Slider(
                        value: Binding(
                            get: { workingConfig.placement(for: selectedControl).scale },
                            set: { newScale in
                                var p = workingConfig.placement(for: selectedControl)
                                p.scale = newScale
                                workingConfig.placements[selectedControl.rawValue] = p
                            }
                        ),
                        in: 0.65...1.45
                    )
                    .frame(width: 120)
                    .tint(.orange)

                    Button("Mặc định") {
                        workingConfig = .defaultConfig
                    }
                    .buttonStyle(.bordered)
                    .tint(.white)
                    .font(.caption.bold())

                    Button("Lưu") {
                        coordinator.saveTouchConfig(workingConfig)
                        coordinator.currentScreen = coordinator.activeEngine != nil ? .match : .mainMenu
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(.green)
                    .font(.caption.bold())

                    Button("Hủy") {
                        coordinator.currentScreen = coordinator.activeEngine != nil ? .match : .mainMenu
                    }
                    .buttonStyle(.bordered)
                    .tint(.red)
                    .font(.caption.bold())
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(.black.opacity(0.75), in: Capsule())
                .padding(.top, 10)

                Spacer()
            }
        }
    }

    private func baseSize(for id: HudControlId) -> CGFloat {
        switch id {
        case .movePad: return 118
        case .fireRight: return 74
        case .fireLeft: return 62
        default: return 54
        }
    }

    private func controlBadge(for id: HudControlId, isSelected: Bool) -> some View {
        ZStack {
            Circle()
                .fill(isSelected ? Color.orange.opacity(0.38) : Color.white.opacity(0.14))
                .overlay(
                    Circle()
                        .stroke(isSelected ? Color.orange : Color.white.opacity(0.55), lineWidth: isSelected ? 2.5 : 1.2)
                )

            VStack(spacing: 2) {
                Image(systemName: iconName(for: id))
                    .font(.system(size: id == .movePad ? 22 : 16, weight: .bold))
                Text(id.labelVi)
                    .font(.system(size: 8, weight: .bold))
                    .multilineTextAlignment(.center)
                    .lineLimit(2)
            }
            .foregroundStyle(.white)
            .padding(4)
        }
    }

    private func iconName(for id: HudControlId) -> String {
        switch id {
        case .movePad: return "dpad.fill"
        case .fireRight, .fireLeft: return "scope"
        case .jump: return "arrow.up"
        case .crouch: return "arrow.down.to.line"
        case .reload: return "arrow.clockwise"
        case .scope: return "viewfinder"
        case .weaponSwitch: return "arrow.left.arrow.right"
        case .buy: return "cart.fill"
        case .useAction: return "hand.raised.fill"
        }
    }
}
