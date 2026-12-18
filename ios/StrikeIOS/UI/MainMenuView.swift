import SwiftUI

struct MainMenuView: View {
    @ObservedObject var coordinator: StrikeCoordinator

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Color(red: 0.08, green: 0.09, blue: 0.12), Color(red: 0.14, green: 0.11, blue: 0.09)],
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
                            .foregroundStyle(.orange)
                        Text("TACTICAL FPS • iOS & ANDROID CROSS-PLAY")
                            .font(.caption.weight(.bold))
                            .foregroundStyle(.white.opacity(0.75))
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
                    .tint(.orange)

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
                    .tint(.blue)

                    Button {
                        coordinator.currentScreen = .touchCustomizer
                    } label: {
                        Label("Tùy chỉnh nút cảm ứng", systemImage: "slider.horizontal.3")
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                    }
                    .buttonStyle(.bordered)
                    .tint(.white)
                }
                .frame(width: 270)
                .padding()
                .background(.black.opacity(0.35), in: RoundedRectangle(cornerRadius: 16))

                // Right column: Map & Match Setup
                ScrollView {
                    VStack(alignment: .leading, spacing: 14) {
                        Text("BẢN ĐỒ THI ĐẤU")
                            .font(.caption.bold())
                            .foregroundStyle(.orange)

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
                                            .foregroundStyle(.white.opacity(0.75))
                                    }
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .padding(10)
                                    .background(
                                        coordinator.setup.map == map
                                        ? Color.orange.opacity(0.28)
                                        : Color.white.opacity(0.08),
                                        in: RoundedRectangle(cornerRadius: 10)
                                    )
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 10)
                                            .stroke(coordinator.setup.map == map ? Color.orange : Color.clear, lineWidth: 1.5)
                                    )
                                }
                                .foregroundStyle(.white)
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
                            Toggle("Hỗ trợ khóa mục tiêu", isOn: $coordinator.autoAimEnabled)
                            Toggle("Âm thanh", isOn: Binding(
                                get: { coordinator.soundEnabled },
                                set: { v in
                                    coordinator.soundEnabled = v
                                    coordinator.soundEngine.enabled = v
                                }
                            ))
                        }
                        .font(.subheadline)

                        HStack {
                            Text("Độ nhạy xoay: \(String(format: "%.1fx", coordinator.sensitivity))")
                                .font(.caption)
                            Slider(value: $coordinator.sensitivity, in: 0.4...2.2, step: 0.1)
                                .tint(.orange)
                        }
                    }
                    .padding()
                }
                .background(.black.opacity(0.32), in: RoundedRectangle(cornerRadius: 16))
            }
            .padding(16)
        }
        .foregroundStyle(.white)
    }
}
