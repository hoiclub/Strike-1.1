import Foundation
import Combine
import Network
import Darwin

@MainActor
final class LanMultiplayerManager: ObservableObject {
    @Published var uiState = LanUiState()

    var onStartClientMatch: ((LanMatchStartPayload) -> Void)?

    private let netQueue = DispatchQueue(label: "strike.lan.network", qos: .userInitiated)
    private var tcpListener: NWListener?
    private var bonjourBrowser: NWBrowser?
    private var clientConnection: NWConnection?
    private var clientRecvBuffer = Data()

    private final class UdpLoopToken: @unchecked Sendable {
        var cancelled = false
    }

    private var udpLoopToken: UdpLoopToken?
    private var udpBroadcastTimer: Timer?
    private var snapshotTimer: Timer?
    private var clientInputTimer: Timer?

    private var hostClients: [Int: HostPeerSession] = [:]
    private var nextPlayerId: Int = 2
    private var currentSetup = MatchSetupConfig()
    private var currentRoomName = "Phòng Strike 1.0"

    private weak var hostEngine: GameEngine?
    private weak var clientEngine: GameEngine?

    private var discoveredMap: [String: DiscoveredLanRoom] = [:]

    private final class HostPeerSession {
        let playerId: Int
        var name: String
        var team: Team
        let connection: NWConnection
        var recvBuffer = Data()
        init(playerId: Int, name: String, team: Team, connection: NWConnection) {
            self.playerId = playerId
            self.name = name
            self.team = team
            self.connection = connection
        }
    }

    init() {
        uiState.localIp = Self.getLocalWiFiIPv4()
    }

    // MARK: - Discovery (UDP 27016 + Bonjour _halflife10._tcp)

    func startDiscovery() {
        stopDiscovery()
        uiState.localIp = Self.getLocalWiFiIPv4()
        discoveredMap.removeAll()
        uiState.discoveredRooms = []
        uiState.errorMessage = nil

        // 1) Bonjour browser for Android NsdManager & iOS NWListener hosts
        let params = NWParameters.tcp
        params.includePeerToPeer = true
        let browser = NWBrowser(for: .bonjour(type: LanConstants.bonjourServiceType, domain: nil), using: params)
        browser.browseResultsChangedHandler = { [weak self] results, _ in
            guard let self else { return }
            for res in results {
                if case let .service(name, _, _, _) = res.endpoint {
                    self.resolveBonjourEndpoint(res.endpoint, serviceName: name)
                }
            }
        }
        browser.start(queue: netQueue)
        bonjourBrowser = browser

        // 2) UDP 27016 JSON beacon listener (Android LanRoomBroadcaster)
        let token = UdpLoopToken()
        udpLoopToken = token
        DispatchQueue.global(qos: .utility).async { [weak self] in
            self?.runUdpDiscoveryLoop(token: token)
        }
    }

    func stopDiscovery() {
        bonjourBrowser?.cancel()
        bonjourBrowser = nil
        udpLoopToken?.cancelled = true
        udpLoopToken = nil
    }

    private nonisolated func resolveBonjourEndpoint(_ endpoint: NWEndpoint, serviceName: String) {
        let conn = NWConnection(to: endpoint, using: .tcp)
        conn.stateUpdateHandler = { [weak self] state in
            if case .ready = state {
                if case let .hostPort(host, port) = conn.currentPath?.remoteEndpoint {
                    let rawHost = "\(host)"
                    let ip = rawHost.components(separatedBy: "%").first ?? rawHost
                    let p = Int(port.rawValue)
                    let room = DiscoveredLanRoom(
                        roomId: "\(ip):\(p)",
                        roomName: serviceName.isEmpty ? "Phòng Wi-Fi" : serviceName,
                        hostIp: ip,
                        tcpPort: p,
                        map: .csItaly,
                        mode: .classicRescue,
                        playerCount: 1,
                        maxPlayers: 10,
                        lastSeenMs: Int64(Date().timeIntervalSince1970 * 1000)
                    )
                    Task { @MainActor [weak self] in
                        guard let self else { return }
                        if self.discoveredMap[room.roomId] == nil {
                            self.discoveredMap[room.roomId] = room
                            self.emitRooms()
                        }
                    }
                }
                conn.cancel()
            } else if case .failed = state {
                conn.cancel()
            }
        }
        conn.start(queue: DispatchQueue.global(qos: .utility))
    }

    private nonisolated func runUdpDiscoveryLoop(token: UdpLoopToken) {
        let sock = Darwin.socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP)
        guard sock >= 0 else { return }
        defer { Darwin.close(sock) }

        var yes: Int32 = 1
        setsockopt(sock, SOL_SOCKET, SO_REUSEADDR, &yes, socklen_t(MemoryLayout<Int32>.size))
        setsockopt(sock, SOL_SOCKET, SO_REUSEPORT, &yes, socklen_t(MemoryLayout<Int32>.size))

        var tv = timeval(tv_sec: 1, tv_usec: 0)
        setsockopt(sock, SOL_SOCKET, SO_RCVTIMEO, &tv, socklen_t(MemoryLayout<timeval>.size))

        var addr = sockaddr_in()
        addr.sin_len = UInt8(MemoryLayout<sockaddr_in>.size)
        addr.sin_family = sa_family_t(AF_INET)
        addr.sin_port = in_port_t(UInt16(LanConstants.udpPort).bigEndian)
        addr.sin_addr = in_addr(s_addr: INADDR_ANY.bigEndian)

        let bindRes = withUnsafePointer(to: &addr) {
            $0.withMemoryRebound(to: sockaddr.self, capacity: 1) {
                Darwin.bind(sock, $0, socklen_t(MemoryLayout<sockaddr_in>.size))
            }
        }
        guard bindRes == 0 else { return }

        var buf = [UInt8](repeating: 0, count: 2048)
        var senderAddr = sockaddr_in()
        var senderLen = socklen_t(MemoryLayout<sockaddr_in>.size)

        while !token.cancelled {
            let n = withUnsafeMutablePointer(to: &senderAddr) {
                $0.withMemoryRebound(to: sockaddr.self, capacity: 1) {
                    Darwin.recvfrom(sock, &buf, buf.count, 0, $0, &senderLen)
                }
            }
            if n > 0 {
                let data = Data(buf[0..<n])
                if let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
                   (obj["game"] as? String) == LanConstants.gameSignature {
                    let ipPtr = inet_ntoa(senderAddr.sin_addr)
                    let senderIp = ipPtr != nil ? String(cString: ipPtr!) : (obj["hostIp"] as? String ?? "127.0.0.1")
                    let tcpPort = (obj["tcpPort"] as? Int) ?? LanConstants.tcpPort
                    let roomName = (obj["roomName"] as? String) ?? "Phòng Wi-Fi"
                    let mapName = (obj["map"] as? String) ?? "CS_ITALY"
                    let modeName = (obj["mode"] as? String) ?? "CLASSIC_RESCUE"
                    let players = (obj["players"] as? Int) ?? 1
                    let maxP = (obj["maxPlayers"] as? Int) ?? 10
                    let nowMs = Int64(Date().timeIntervalSince1970 * 1000)

                    let room = DiscoveredLanRoom(
                        roomId: "\(senderIp):\(tcpPort)",
                        roomName: roomName,
                        hostIp: senderIp,
                        tcpPort: tcpPort,
                        map: GameMap.fromWireName(mapName),
                        mode: GameMode.fromWireName(modeName),
                        playerCount: players,
                        maxPlayers: maxP,
                        lastSeenMs: nowMs
                    )
                    Task { @MainActor [weak self] in
                        self?.discoveredMap[room.roomId] = room
                        self?.emitRooms()
                    }
                }
            } else {
                Task { @MainActor [weak self] in
                    self?.pruneStaleRooms()
                }
            }
        }
    }

    private func pruneStaleRooms() {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let before = discoveredMap.count
        discoveredMap = discoveredMap.filter { nowMs - $0.value.lastSeenMs <= 4800 }
        if discoveredMap.count != before {
            emitRooms()
        }
    }

    private func emitRooms() {
        uiState.discoveredRooms = discoveredMap.values.sorted { $0.roomName < $1.roomName }
    }

    // MARK: - Host Room

    func hostRoom(playerName: String, roomName: String, setup: MatchSetupConfig) {
        leaveOrStop()
        stopDiscovery()
        let cleanName = playerName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "iPhone Host" : playerName
        currentRoomName = roomName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "Phòng \(cleanName)" : roomName
        currentSetup = setup
        nextPlayerId = 2
        let ip = Self.getLocalWiFiIPv4() ?? "127.0.0.1"

        uiState.localPlayerName = cleanName
        uiState.localIp = ip
        uiState.localPlayerId = 1
        uiState.role = .hostLobby
        uiState.errorMessage = nil
        uiState.lobbyState = LanLobbyState(
            roomName: currentRoomName,
            hostIp: ip,
            tcpPort: LanConstants.tcpPort,
            setup: setup,
            players: [LanLobbyPlayer(playerId: 1, name: cleanName, team: setup.playerTeam, isHost: true)]
        )
        uiState.statusMessage = "Đang mở phòng tại \(ip):\(LanConstants.tcpPort)"

        do {
            let params = NWParameters.tcp
            params.allowLocalEndpointReuse = true
            guard let port = NWEndpoint.Port(rawValue: UInt16(clamping: LanConstants.tcpPort)) else {
                uiState.errorMessage = "Cổng TCP không hợp lệ: \(LanConstants.tcpPort)"
                return
            }
            let listener = try NWListener(using: params, on: port)
            listener.service = NWListener.Service(name: String(currentRoomName.prefix(28)), type: LanConstants.bonjourServiceType)
            listener.newConnectionHandler = { [weak self] conn in
                Task { @MainActor in
                    self?.acceptHostPeer(conn)
                }
            }
            listener.stateUpdateHandler = { [weak self] state in
                if case let .failed(err) = state {
                    Task { @MainActor in
                        self?.uiState.errorMessage = "Lỗi mở phòng TCP: \(err.localizedDescription)"
                    }
                }
            }
            listener.start(queue: netQueue)
            tcpListener = listener
        } catch {
            uiState.errorMessage = "Không thể mở cổng \(LanConstants.tcpPort): \(error.localizedDescription)"
            return
        }

        // Broadcast UDP 27016 beacon every 0.9s so Android phones see iOS host
        udpBroadcastTimer = Timer.scheduledTimer(withTimeInterval: 0.9, repeats: true) { [weak self] _ in
            Task { @MainActor in
                self?.sendUdpBeacon()
            }
        }
    }

    private func sendUdpBeacon() {
        guard let lobby = uiState.lobbyState else { return }
        let json: [String: Any] = [
            "game": LanConstants.gameSignature,
            "roomName": lobby.roomName,
            "hostIp": lobby.hostIp,
            "tcpPort": lobby.tcpPort,
            "map": lobby.setup.map.wireName,
            "mode": lobby.setup.mode.wireName,
            "players": lobby.players.count,
            "maxPlayers": 10
        ]
        guard let data = try? JSONSerialization.data(withJSONObject: json) else { return }
        DispatchQueue.global(qos: .utility).async {
            let sock = Darwin.socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP)
            guard sock >= 0 else { return }
            defer { Darwin.close(sock) }
            var yes: Int32 = 1
            setsockopt(sock, SOL_SOCKET, SO_BROADCAST, &yes, socklen_t(MemoryLayout<Int32>.size))
            var dst = sockaddr_in()
            dst.sin_len = UInt8(MemoryLayout<sockaddr_in>.size)
            dst.sin_family = sa_family_t(AF_INET)
            dst.sin_port = in_port_t(UInt16(LanConstants.udpPort).bigEndian)
            dst.sin_addr = in_addr(s_addr: INADDR_BROADCAST.bigEndian)
            data.withUnsafeBytes { raw in
                guard let ptr = raw.baseAddress else { return }
                withUnsafePointer(to: &dst) {
                    $0.withMemoryRebound(to: sockaddr.self, capacity: 1) {
                        _ = Darwin.sendto(sock, ptr, data.count, 0, $0, socklen_t(MemoryLayout<sockaddr_in>.size))
                    }
                }
            }
        }
    }

    func updateHostSetup(_ setup: MatchSetupConfig) {
        currentSetup = setup
        guard var lobby = uiState.lobbyState else { return }
        lobby.setup = setup
        if !lobby.players.isEmpty {
            lobby.players[0].team = setup.playerTeam
        }
        uiState.lobbyState = lobby
        broadcastLobbyState()
    }

    private func acceptHostPeer(_ conn: NWConnection) {
        conn.stateUpdateHandler = { [weak self] state in
            if case .failed = state {
                Task { @MainActor in self?.removePeerByConnection(conn) }
            } else if case .cancelled = state {
                Task { @MainActor in self?.removePeerByConnection(conn) }
            }
        }
        conn.start(queue: netQueue)
        receiveOnHostPeer(conn)
    }

    private nonisolated func receiveOnHostPeer(_ conn: NWConnection) {
        conn.receive(minimumIncompleteLength: 1, maximumLength: 65536) { [weak self] data, _, isComplete, error in
            guard let self else { return }
            if let data, !data.isEmpty {
                Task { @MainActor in
                    self.handleHostIncomingBytes(conn: conn, chunk: data)
                }
            }
            if isComplete || error != nil {
                Task { @MainActor in self.removePeerByConnection(conn) }
            } else {
                self.receiveOnHostPeer(conn)
            }
        }
    }

    private var pendingPeerBuffers: [ObjectIdentifier: Data] = [:]

    private func handleHostIncomingBytes(conn: NWConnection, chunk: Data) {
        let key = ObjectIdentifier(conn)
        var buf = pendingPeerBuffers[key] ?? Data()
        buf.append(chunk)
        while let pkt = LanProtocol.popPacket(from: &buf) {
            processHostPacket(conn: conn, type: pkt.type, payload: pkt.payload)
        }
        pendingPeerBuffers[key] = buf
    }

    private func processHostPacket(conn: NWConnection, type: UInt8, payload: Data) {
        if type == LanProtocol.msgJoinReq {
            guard let (name, preferredTeam) = LanProtocol.decodeJoinReq(payload) else { return }
            let assignedId = nextPlayerId
            nextPlayerId += 1
            let peer = HostPeerSession(playerId: assignedId, name: name, team: preferredTeam, connection: conn)
            hostClients[assignedId] = peer

            sendPacket(conn: conn, type: LanProtocol.msgJoinAccept, payload: LanProtocol.encodeIntPayload(assignedId))
            if var lobby = uiState.lobbyState {
                lobby.players.append(LanLobbyPlayer(playerId: assignedId, name: name, team: preferredTeam, isHost: false))
                uiState.lobbyState = lobby
                broadcastLobbyState()
            }
            return
        }

        guard let peer = hostClients.values.first(where: { $0.connection === conn }) else { return }
        switch type {
        case LanProtocol.msgTeamChange:
            if let tOrd = LanProtocol.decodeIntPayload(payload), let newTeam = Team(rawValue: tOrd) {
                peer.team = newTeam
                if var lobby = uiState.lobbyState {
                    if let idx = lobby.players.firstIndex(where: { $0.playerId == peer.playerId }) {
                        lobby.players[idx].team = newTeam
                    }
                    uiState.lobbyState = lobby
                    broadcastLobbyState()
                }
            }
        case LanProtocol.msgClientInput:
            if let inp = LanProtocol.decodeClientInput(payload) {
                hostEngine?.applyRemoteInput(playerId: peer.playerId, input: inp)
            }
        case LanProtocol.msgClientAction:
            if let action = LanProtocol.decodeClientAction(payload) {
                hostEngine?.applyRemoteAction(playerId: peer.playerId, action: action)
            }
        case LanProtocol.msgPing:
            sendPacket(conn: conn, type: LanProtocol.msgPong, payload: payload)
        case LanProtocol.msgLeave:
            removePeerById(peer.playerId)
        default:
            break
        }
    }

    private func removePeerByConnection(_ conn: NWConnection) {
        pendingPeerBuffers.removeValue(forKey: ObjectIdentifier(conn))
        if let peer = hostClients.values.first(where: { $0.connection === conn }) {
            removePeerById(peer.playerId)
        }
    }

    private func removePeerById(_ id: Int) {
        if let peer = hostClients.removeValue(forKey: id) {
            peer.connection.cancel()
        }
        if var lobby = uiState.lobbyState {
            lobby.players.removeAll { $0.playerId == id }
            uiState.lobbyState = lobby
            broadcastLobbyState()
        }
    }

    private func broadcastLobbyState() {
        guard let lobby = uiState.lobbyState else { return }
        let bytes = LanProtocol.encodeLobbyState(lobby)
        for peer in hostClients.values {
            sendPacket(conn: peer.connection, type: LanProtocol.msgLobbyState, payload: bytes)
        }
    }

    // MARK: - Client Join

    func joinRoom(playerName: String, hostIp: String, tcpPort: Int = LanConstants.tcpPort, preferredTeam: Team = .counterTerrorist) {
        leaveOrStop()
        stopDiscovery()
        let cleanName = playerName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "iPhone Player" : playerName
        uiState.localPlayerName = cleanName
        uiState.isConnecting = true
        uiState.errorMessage = nil
        uiState.statusMessage = "Đang kết nối tới \(hostIp):\(tcpPort)..."

        let host = NWEndpoint.Host(hostIp)
        guard (1...65535).contains(tcpPort), let port = NWEndpoint.Port(rawValue: UInt16(tcpPort)) else {
            uiState.isConnecting = false
            uiState.errorMessage = "Cổng TCP không hợp lệ: \(tcpPort)"
            return
        }
        let conn = NWConnection(host: host, port: port, using: .tcp)
        clientConnection = conn

        conn.stateUpdateHandler = { [weak self] state in
            guard let self else { return }
            switch state {
            case .ready:
                Task { @MainActor in
                    self.uiState.role = .clientLobby
                    self.uiState.statusMessage = "Đã vào phòng, chờ chủ phòng..."
                    let joinPayload = LanProtocol.encodeJoinReq(name: cleanName, preferredTeam: preferredTeam)
                    self.sendPacket(conn: conn, type: LanProtocol.msgJoinReq, payload: joinPayload)
                }
            case .failed(let err):
                Task { @MainActor in
                    self.uiState.isConnecting = false
                    self.uiState.role = .idle
                    self.uiState.errorMessage = "Không thể kết nối: \(err.localizedDescription)"
                }
            default:
                break
            }
        }
        conn.start(queue: netQueue)
        receiveOnClient(conn)
    }

    private nonisolated func receiveOnClient(_ conn: NWConnection) {
        conn.receive(minimumIncompleteLength: 1, maximumLength: 65536) { [weak self] data, _, isComplete, error in
            guard let self else { return }
            if let data, !data.isEmpty {
                Task { @MainActor in
                    self.clientRecvBuffer.append(data)
                    while let pkt = LanProtocol.popPacket(from: &self.clientRecvBuffer) {
                        self.processClientPacket(type: pkt.type, payload: pkt.payload)
                    }
                }
            }
            if isComplete || error != nil {
                Task { @MainActor in
                    self.uiState.isConnecting = false
                    if self.uiState.role != .idle {
                        self.uiState.errorMessage = "Mất kết nối với chủ phòng."
                    }
                }
            } else {
                self.receiveOnClient(conn)
            }
        }
    }

    private func processClientPacket(type: UInt8, payload: Data) {
        switch type {
        case LanProtocol.msgJoinAccept:
            if let assignedId = LanProtocol.decodeIntPayload(payload) {
                uiState.localPlayerId = assignedId
                uiState.isConnecting = false
            }
        case LanProtocol.msgLobbyState:
            if let state = LanProtocol.decodeLobbyState(payload) {
                uiState.lobbyState = state
                uiState.isConnecting = false
            }
        case LanProtocol.msgStartMatch:
            if let startPayload = LanProtocol.decodeStartPayload(payload) {
                uiState.localPlayerId = startPayload.assignedPlayerId
                uiState.role = .inMatchClient
                onStartClientMatch?(startPayload)
            }
        case LanProtocol.msgSnapshot:
            if let snap = LanProtocol.decodeHostSnapshot(payload) {
                clientEngine?.applyHostSnapshot(snap)
            }
        default:
            break
        }
    }

    func switchClientTeam(_ team: Team) {
        guard let conn = clientConnection, uiState.role == .clientLobby else { return }
        sendPacket(conn: conn, type: LanProtocol.msgTeamChange, payload: LanProtocol.encodeIntPayload(team.rawValue))
    }

    // MARK: - Match Sync

    func buildHostMatchEngine(
        setup: MatchSetupConfig,
        lobbyPlayers: [LanLobbyPlayer],
        soundEngine: RetroSoundEngine,
        preloadedObjMesh: ObjMapMesh?
    ) -> GameEngine {
        var customList: [Combatant] = []
        for lp in lobbyPlayers {
            let arch: CosplayArchetype = lp.team == .counterTerrorist ? .ctSwatCaptain : .tCrimsonIdol
            let c = Combatant(id: lp.playerId, name: lp.name, isPlayer: lp.playerId == 1, team: lp.team, archetype: arch)
            c.isRemoteHuman = lp.playerId != 1
            customList.append(c)
        }
        return GameEngine(
            setup: setup,
            soundEngine: soundEngine,
            isClientMirror: false,
            localPlayerIdOverride: 1,
            customCombatants: customList,
            isLanMultiplayer: true,
            isLanHost: true,
            lanRoleLabel: "HOST • \(uiState.localIp ?? "")",
            preloadedObjMesh: preloadedObjMesh
        )
    }

    func attachHostEngine(_ engine: GameEngine, setup: MatchSetupConfig, lobbyPlayers: [LanLobbyPlayer]) {
        hostEngine = engine
        uiState.role = .inMatchHost

        for peer in hostClients.values {
            let startPayload = LanMatchStartPayload(assignedPlayerId: peer.playerId, setup: setup, lobbyPlayers: lobbyPlayers)
            sendPacket(conn: peer.connection, type: LanProtocol.msgStartMatch, payload: LanProtocol.encodeStartPayload(startPayload))
        }

        snapshotTimer?.invalidate()
        snapshotTimer = Timer.scheduledTimer(withTimeInterval: 1.0 / 24.0, repeats: true) { [weak self] _ in
            Task { @MainActor in
                guard let self, let engine = self.hostEngine, !self.hostClients.isEmpty else { return }
                let snap = engine.exportHostSnapshot()
                let encoded = LanProtocol.encodeHostSnapshot(snap)
                for peer in self.hostClients.values {
                    self.sendPacket(conn: peer.connection, type: LanProtocol.msgSnapshot, payload: encoded)
                }
            }
        }
    }

    func buildClientMirrorEngine(
        payload: LanMatchStartPayload,
        soundEngine: RetroSoundEngine,
        preloadedObjMesh: ObjMapMesh?
    ) -> GameEngine {
        var customList: [Combatant] = []
        for lp in payload.lobbyPlayers {
            let arch: CosplayArchetype = lp.team == .counterTerrorist ? .ctSwatCaptain : .tCrimsonIdol
            let c = Combatant(id: lp.playerId, name: lp.name, isPlayer: lp.playerId == payload.assignedPlayerId, team: lp.team, archetype: arch)
            customList.append(c)
        }
        return GameEngine(
            setup: payload.setup,
            soundEngine: soundEngine,
            isClientMirror: true,
            localPlayerIdOverride: payload.assignedPlayerId,
            customCombatants: customList,
            isLanMultiplayer: true,
            isLanHost: false,
            lanRoleLabel: "CLIENT",
            preloadedObjMesh: preloadedObjMesh
        )
    }

    func attachClientEngine(_ engine: GameEngine) {
        clientEngine = engine
        engine.onClientAction = { [weak self] action in
            guard let self, let conn = self.clientConnection else { return }
            self.sendPacket(conn: conn, type: LanProtocol.msgClientAction, payload: LanProtocol.encodeClientAction(action))
        }

        clientInputTimer?.invalidate()
        clientInputTimer = Timer.scheduledTimer(withTimeInterval: 1.0 / 30.0, repeats: true) { [weak self] _ in
            Task { @MainActor in
                guard let self, let conn = self.clientConnection, let engine = self.clientEngine else { return }
                let inp = engine.exportLocalInputForLan()
                self.sendPacket(conn: conn, type: LanProtocol.msgClientInput, payload: LanProtocol.encodeClientInput(inp))
            }
        }
    }

    func leaveOrStop() {
        snapshotTimer?.invalidate(); snapshotTimer = nil
        clientInputTimer?.invalidate(); clientInputTimer = nil
        udpBroadcastTimer?.invalidate(); udpBroadcastTimer = nil
        stopDiscovery()

        for peer in hostClients.values {
            peer.connection.cancel()
        }
        hostClients.removeAll()
        pendingPeerBuffers.removeAll()

        tcpListener?.cancel()
        tcpListener = nil

        if let conn = clientConnection {
            sendPacket(conn: conn, type: LanProtocol.msgLeave, payload: Data())
            conn.cancel()
        }
        clientConnection = nil
        clientRecvBuffer.removeAll()
        hostEngine = nil
        clientEngine = nil

        uiState.role = .idle
        uiState.isConnecting = false
        uiState.lobbyState = nil
        uiState.statusMessage = ""
    }

    private func sendPacket(conn: NWConnection, type: UInt8, payload: Data) {
        let framed = LanProtocol.framePacket(type: type, payload: payload)
        conn.send(content: framed, completion: .contentProcessed { _ in })
    }

    static func getLocalWiFiIPv4() -> String? {
        var address: String?
        var ifaddr: UnsafeMutablePointer<ifaddrs>?
        guard getifaddrs(&ifaddr) == 0, let firstAddr = ifaddr else { return nil }
        defer { freeifaddrs(ifaddr) }
        for ptr in sequence(first: firstAddr, next: { $0.pointee.ifa_next }) {
            let interface = ptr.pointee
            guard let sa = interface.ifa_addr else { continue }
            let addrFamily = sa.pointee.sa_family
            if addrFamily == UInt8(AF_INET) {
                let name = String(cString: interface.ifa_name)
                if name == "en0" || name == "en1" || name == "pdp_ip0" {
                    var hostname = [CChar](repeating: 0, count: Int(NI_MAXHOST))
                    getnameinfo(sa, socklen_t(sa.pointee.sa_len), &hostname, socklen_t(hostname.count), nil, socklen_t(0), NI_NUMERICHOST)
                    let ip = String(cString: hostname)
                    if name == "en0" { return ip }
                    address = ip
                }
            }
        }
        return address
    }
}
