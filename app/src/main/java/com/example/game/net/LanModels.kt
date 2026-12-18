package com.example.game.net

import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team

const val LAN_TCP_PORT = 27015
const val LAN_UDP_PORT = 27016
const val LAN_NSD_SERVICE_TYPE = "_halflife10._tcp."

enum class LanConnectionRole {
    IDLE,
    HOST_LOBBY,
    CLIENT_LOBBY,
    IN_MATCH_HOST,
    IN_MATCH_CLIENT
}

data class DiscoveredLanRoom(
    val roomId: String,
    val roomName: String,
    val hostIp: String,
    val tcpPort: Int,
    val map: GameMap,
    val mode: GameMode,
    val playerCount: Int,
    val maxPlayers: Int = 10,
    val lastSeenMs: Long = System.currentTimeMillis()
)

data class LanLobbyPlayer(
    val playerId: Int,
    val name: String,
    val team: Team,
    val isHost: Boolean
)

data class LanLobbyState(
    val roomName: String,
    val hostIp: String,
    val tcpPort: Int = LAN_TCP_PORT,
    val setup: MatchSetupConfig = MatchSetupConfig(),
    val players: List<LanLobbyPlayer> = emptyList()
)

data class LanMatchStartPayload(
    val assignedPlayerId: Int,
    val setup: MatchSetupConfig,
    val lobbyPlayers: List<LanLobbyPlayer>
)

data class LanUiState(
    val role: LanConnectionRole = LanConnectionRole.IDLE,
    val localPlayerName: String = "Player",
    val localIp: String? = null,
    val localPlayerId: Int = 1,
    val discoveredRooms: List<DiscoveredLanRoom> = emptyList(),
    val lobbyState: LanLobbyState? = null,
    val isConnecting: Boolean = false,
    val statusMessage: String = "",
    val errorMessage: String? = null
)
