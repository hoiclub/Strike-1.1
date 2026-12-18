import SwiftUI

struct MainMenuView: View {
    @ObservedObject var coordinator: StrikeCoordinator

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [TacticalPalette.background, Color(red: 0.098, green: 0.086, blue: 0.075)],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            .ignoresSafeArea()

            HStack(spacing: 16) {
                // Left column: branding + actions
                VStack(alignment: .leading, spacing: 12) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("STRIKE 1.0")
                            .font(.system(size: 30, weight: .black, design: .rounded))
                            .foregroundStyle(TacticalPalette.hlAmberGold)
                        Text("TACTICAL FPS • iOS & ANDROID CROSS-PLAY")
                            .font(.caption.weight(.bold))
                            .foregroundStyle(TacticalPalette.textSecondary)
                    }

                    Spacer()

                    Button {
                        coordinator.startSinglePlayerMatch()
                    } label: {
                        Label("CHƠI ĐƠN VỚI BOT", systemImage: "play.fill")
                            .font(.headline.bold())
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 14)
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(TacticalPalette.hlAmberGold)
                    .foregroundStyle(TacticalPalette.background)

                    Button {
                        coordinator.lanManager.startDiscovery()
                        coordinator.currentScreen = .wifiLobby
                    } label: {
                        Label("CHƠI LAN WIFI (iOS ↔ ANDROID)", systemImage: "wifi")
                            .font(.subheadline.bold())
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(TacticalPalette.ctPoliceBlue)
                    .foregroundStyle(TacticalPalette.background)

                    Button {
                        coordinator.currentScreen = .touchCustomizer
                    } label: {
                        Label("Tùy chỉnh nút cảm ứng", systemImage: "slider.horizontal.3")
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                    }
                    .buttonStyle(.bordered)
                    .tint(TacticalPalette.csHudGreen)
                }
                .frame(width: 270)
                .padding()
                .background(TacticalPalette.surface.opacity(0.88), in: RoundedRectangle(cornerRadius: 16))
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(TacticalPalette.hlAmberGold.opacity(0.35), lineWidth: 1))

                // Right column: Map & Match Setup
                ScrollView {
                    VStack(alignment: .leading, spacing: 14) {
                        Text("BẢN ĐỒ THI ĐẤU")
                            .font(.caption.bold())
                            .foregroundStyle(TacticalPalette.hlAmberGold)

                        LazyVGrid(columns: [GridItem(.adaptive(minimum: 155), spacing: 10)], spacing: 10) {
                            ForEach(GameMap.allCases) { map in
                                Button {
                                    coordinator.setup.map = map
                                    coordinator.setup.mode = map.defaultMode
                                } label: {
                                    VStack(alignment: .leading, spacing: 4) {
                                        Text(map.title)
                                            .font(.subheadline.bold())
                                        Text(map.subtitleVi)
                                            .font(.caption2)
                                            .lineLimit(2)
                                            .foregroundStyle(TacticalPalette.textSecondary)
                                    }
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .padding(10)
                                    .background(
                                        coordinator.setup.map == map
                                        ? TacticalPalette.hlAmberGold.opacity(0.24)
                                        : TacticalPalette.surfaceElevated.opacity(0.75),
                                        in: RoundedRectangle(cornerRadius: 10)
                                    )
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 10)
                                            .stroke(coordinator.setup.map == map ? TacticalPalette.hlAmberGold : TacticalPalette.surfaceBorder, lineWidth: coordinator.setup.map == map ? 1.5 : 1)
                                    )
                                }
                                .foregroundStyle(TacticalPalette.textPrimary)
                            }
                        }

                        HStack(spacing: 12) {
                            Picker("Phe", selection: $coordinator.setup.playerTeam) {
                                Text("Đặc Nhiệm (CT)").tag(Team.counterTerrorist)
                                Text("Khủng Bố (T)").tag(Team.terrorist)
                            }
                            .pickerStyle(.segmented)

                            Picker("Chế độ", selection: $coordinator.setup.mode) {
                                Text("Cổ Điển 1.0").tag(GameMode.classicRescue)
                                Text("Deathmatch").tag(GameMode.deathmatch)
                            }
                            .pickerStyle(.segmented)
                        }

                        HStack(spacing: 16) {
                            Stepper("Bot CT: \(coordinator.setup.ctBots)", value: $coordinator.setup.ctBots, in: 0...8)
                            Stepper("Bot T: \(coordinator.setup.terroristBots)", value: $coordinator.setup.terroristBots, in: 0...8)
                        }
                        .font(.subheadline)

                        HStack(spacing: 16) {
                            Toggle("Hỗ trợ khóa mục tiêu", isOn: Binding(
                                get: { coordinator.autoAimEnabled },
                                set: { v in
                                    coordinator.autoAimEnabled = v
                                    coordinator.touchHudConfig.autoAimLock = v
                                    coordinator.saveTouchConfig(coordinator.touchHudConfig)
                                }
                            ))
                            Toggle("Âm thanh", isOn: Binding(
                                get: { coordinator.soundEnabled },
                                set: { v in
                                    coordinator.soundEnabled = v
                                    coordinator.soundEngine.enabled = v
                                    coordinator.touchHudConfig.soundEnabled = v
                                    coordinator.saveTouchConfig(coordinator.touchHudConfig)
                                }
                            ))
                        }
                        .font(.subheadline)
                        .tint(TacticalPalette.csHudGreen)

                        HStack {
                            Text("Độ nhạy xoay: \(String(format: "%.1fx", coordinator.touchHudConfig.lookSensitivity))")
                                .font(.caption)
                                .foregroundStyle(TacticalPalette.hlAmberGold)
                            Slider(
                                value: Binding(
                                    get: { coordinator.touchHudConfig.lookSensitivity },
                                    set: { v in
                                        coordinator.touchHudConfig.lookSensitivity = v
                                        coordinator.sensitivity = Float(v)
                                        coordinator.saveTouchConfig(coordinator.touchHudConfig)
                                    }
                                ),
                                in: 0.4...2.2,
                                step: 0.1
                            )
                            .tint(TacticalPalette.hlAmberGold)
                        }
                    }
                    .padding()
                }
                .background(TacticalPalette.surface.opacity(0.84), in: RoundedRectangle(cornerRadius: 16))
                .overlay(RoundedRectangle(cornerRadius: 16).stroke(TacticalPalette.surfaceBorder, lineWidth: 1))
            }
            .padding(16)
        }
        .foregroundStyle(.white)
    }
}
