import Foundation

enum LanConstants {
    static let tcpPort: Int = 27015
    static let udpPort: Int = 27016
    static let bonjourServiceType: String = "_halflife10._tcp"
    static let gameSignature: String = "HALF_LIFE_1_0"
}

enum LanConnectionRole {
    case idle
    case hostLobby
    case clientLobby
    case inMatchHost
    case inMatchClient
}

struct DiscoveredLanRoom: Identifiable, Equatable {
    let roomId: String
    let roomName: String
    let hostIp: String
    let tcpPort: Int
    let map: GameMap
    let mode: GameMode
    let playerCount: Int
    let maxPlayers: Int
    var lastSeenMs: Int64

    var id: String { roomId }
}

struct LanLobbyPlayer: Identifiable, Equatable {
    let playerId: Int
    let name: String
    var team: Team
    let isHost: Bool

    var id: Int { playerId }
}

struct LanLobbyState: Equatable {
    var roomName: String
    var hostIp: String
    var tcpPort: Int = LanConstants.tcpPort
    var setup: MatchSetupConfig = MatchSetupConfig()
    var players: [LanLobbyPlayer] = []
}

struct LanMatchStartPayload {
    let assignedPlayerId: Int
    let setup: MatchSetupConfig
    let lobbyPlayers: [LanLobbyPlayer]
}

struct LanUiState {
    var role: LanConnectionRole = .idle
    var localPlayerName: String = UIDeviceNameHelper.defaultPlayerName()
    var localIp: String? = nil
    var localPlayerId: Int = 1
    var discoveredRooms: [DiscoveredLanRoom] = []
    var lobbyState: LanLobbyState? = nil
    var isConnecting: Bool = false
    var statusMessage: String = ""
    var errorMessage: String? = nil
}

enum UIDeviceNameHelper {
    static func defaultPlayerName() -> String {
        "iPhone Player"
    }
}
