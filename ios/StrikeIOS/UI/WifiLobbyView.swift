import SwiftUI

struct WifiLobbyView: View {
    @ObservedObject var coordinator: StrikeCoordinator
    @ObservedObject private var lan: LanMultiplayerManager

    @State private var playerName: String = "iPhone Player"
    @State private var roomName: String = "Phòng Strike 1.0"
    @State private var manualIp: String = ""
    @State private var preferredTeam: Team = .counterTerrorist

    init(coordinator: StrikeCoordinator) {
        _coordinator = ObservedObject(wrappedValue: coordinator)
        _lan = ObservedObject(wrappedValue: coordinator.lanManager)
    }

    var body: some View {
        ZStack {
            Color(red: 0.08, green: 0.10, blue: 0.13).ignoresSafeArea()

            VStack(spacing: 12) {
                HStack {
                    Button {
                        lan.leaveOrStop()
                        coordinator.currentScreen = .mainMenu
                    } label: {
                        Label("Quay lại", systemImage: "chevron.left")
                    }
                    .buttonStyle(.bordered)

                    Spacer()
                    Text("PHÒNG CHƠI LAN WIFI (iOS ↔ ANDROID)")
                        .font(.headline.bold())
                        .foregroundStyle(.orange)
                    Spacer()
                    Text("IP: \(lan.uiState.localIp ?? "N/A")")
                        .font(.caption.monospaced())
                        .padding(6)
                        .background(Color.white.opacity(0.1), in: Capsule())
                }

                if let err = lan.uiState.errorMessage {
                    Text(err)
                        .font(.caption)
                        .foregroundStyle(.red)
                }

                if lan.uiState.role == .hostLobby || lan.uiState.role == .clientLobby, let lobby = lan.uiState.lobbyState {
                    HStack(spacing: 14) {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Phòng: \(lobby.roomName)")
                                .font(.title3.bold())
                            Text("Bản đồ: \(lobby.setup.map.title) • Host IP: \(lobby.hostIp):\(lobby.tcpPort)")
                                .font(.caption)
                                .foregroundStyle(.white.opacity(0.75))

                            List(lobby.players) { p in
                                HStack {
                                    Text(p.team.shortCode)
                                        .font(.caption.bold())
                                        .padding(.horizontal, 6)
                                        .padding(.vertical, 2)
                                        .background(p.team == .counterTerrorist ? Color.blue : Color.red, in: Capsule())
                                    Text(p.name)
                                    if p.isHost {
                                        Text("(HOST)")
                                            .font(.caption2.bold())
                                            .foregroundStyle(.orange)
                                    }
                                    Spacer()
                                }
                                .listRowBackground(Color.white.opacity(0.06))
                            }
                            .scrollContentBackground(.hidden)
                        }
                        .padding()
                        .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 12))

                        VStack(spacing: 12) {
                            if lan.uiState.role == .hostLobby {
                                Picker("Bản đồ", selection: Binding(
                                    get: { lobby.setup.map },
                                    set: { newMap in
                                        var updated = lobby.setup
                                        updated.map = newMap
                                        updated.mode = newMap.defaultMode
                                        lan.updateHostSetup(updated)
                                    }
                                )) {
                                    ForEach(GameMap.allCases) { m in
                                        Text(m.title).tag(m)
                                    }
                                }
                                .pickerStyle(.menu)

                                Button {
                                    coordinator.startLanHostMatch()
                                } label: {
                                    Label("BẮT ĐẦU TRẬN ĐẤU", systemImage: "play.fill")
                                        .font(.headline.bold())
                                        .frame(maxWidth: .infinity)
                                        .padding(.vertical, 12)
                                }
                                .buttonStyle(.borderedProminent)
                                .tint(.orange)
                            } else {
                                Text("Đang chờ chủ phòng bắt đầu...")
                                    .font(.subheadline)
                                    .foregroundStyle(.orange)
                                HStack {
                                    Button("Vào phe CT") { lan.switchClientTeam(.counterTerrorist) }
                                        .buttonStyle(.borderedProminent).tint(.blue)
                                    Button("Vào phe T") { lan.switchClientTeam(.terrorist) }
                                        .buttonStyle(.borderedProminent).tint(.red)
                                }
                            }
                            Button("Rời phòng", role: .destructive) {
                                lan.leaveOrStop()
                                lan.startDiscovery()
                            }
                            .buttonStyle(.bordered)
                        }
                        .frame(width: 240)
                        .padding()
                        .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 12))
                    }
                } else {
                    HStack(spacing: 14) {
                        VStack(alignment: .leading, spacing: 10) {
                            Text("THÔNG TIN NGƯỜI CHƠI")
                                .font(.caption.bold()).foregroundStyle(.orange)
                            TextField("Tên của bạn", text: $playerName)
                                .textFieldStyle(.roundedBorder)
                            TextField("Tên phòng (khi tạo)", text: $roomName)
                                .textFieldStyle(.roundedBorder)
                            Picker("Phe mặc định", selection: $preferredTeam) {
                                Text("CT").tag(Team.counterTerrorist)
                                Text("T").tag(Team.terrorist)
                            }
                            .pickerStyle(.segmented)

                            Button {
                                var cfg = coordinator.setup
                                cfg.playerTeam = preferredTeam
                                lan.hostRoom(playerName: playerName, roomName: roomName, setup: cfg)
                            } label: {
                                Label("TẠO PHÒNG WIFI", systemImage: "plus.circle.fill")
                                    .frame(maxWidth: .infinity).padding(.vertical, 8)
                            }
                            .buttonStyle(.borderedProminent).tint(.orange)
                        }
                        .frame(width: 250)
                        .padding()
                        .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 12))

                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Text("PHÒNG ĐANG MỞ CÙNG WI-FI")
                                    .font(.caption.bold()).foregroundStyle(.orange)
                                Spacer()
                                Button("Quét lại") { lan.startDiscovery() }
                                    .font(.caption)
                            }

                            List(lan.uiState.discoveredRooms) { room in
                                HStack {
                                    VStack(alignment: .leading) {
                                        Text(room.roomName).font(.subheadline.bold())
                                        Text("\(room.map.title) • \(room.hostIp):\(room.tcpPort) • \(room.playerCount)/\(room.maxPlayers)")
                                            .font(.caption2).foregroundStyle(.white.opacity(0.7))
                                    }
                                    Spacer()
                                    Button("Vào") {
                                        lan.joinRoom(playerName: playerName, hostIp: room.hostIp, tcpPort: room.tcpPort, preferredTeam: preferredTeam)
                                    }
                                    .buttonStyle(.borderedProminent).tint(.blue)
                                }
                                .listRowBackground(Color.white.opacity(0.06))
                            }
                            .scrollContentBackground(.hidden)

                            HStack {
                                TextField("Nhập IP phòng thủ công (VD: 192.168.1.5)", text: $manualIp)
                                    .textFieldStyle(.roundedBorder)
                                    .keyboardType(.decimalPad)
                                Button("Kết nối IP") {
                                    let trimmed = manualIp.trimmingCharacters(in: .whitespacesAndNewlines)
                                    if !trimmed.isEmpty {
                                        lan.joinRoom(playerName: playerName, hostIp: trimmed, preferredTeam: preferredTeam)
                                    }
                                }
                                .buttonStyle(.borderedProminent).tint(.green)
                            }
                        }
                        .padding()
                        .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 12))
                    }
                }
            }
            .padding(14)
        }
        .foregroundStyle(.white)
    }
}
