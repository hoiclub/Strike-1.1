package com.example.game.net

import android.content.Context
import com.example.data.ObjMapRepository
import com.example.game.audio.RetroSoundEngine
import com.example.game.engine.Combatant
import com.example.game.engine.GameEngine
import com.example.game.engine.LanActionEvent
import com.example.game.map.ObjMapMesh
import com.example.game.model.CosplayArchetype
import com.example.game.model.GameMap
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.game.model.TouchHudConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class LanMultiplayerManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _lanState = MutableStateFlow(LanUiState(localIp = LanNetworkUtils.getLocalWifiIpv4()))
    val lanState: StateFlow<LanUiState> = _lanState.asStateFlow()

    private val broadcaster = LanRoomBroadcaster(context)
    private var scanner: LanRoomScanner? = null

    // Host fields
    private var serverSocket: ServerSocket? = null
    private var hostAcceptJob: Job? = null
    private var hostSnapshotJob: Job? = null
    private val nextPlayerId = AtomicInteger(2)
    private val clientSessions = CopyOnWriteArrayList<ClientSession>()
    private var hostLobbyState: LanLobbyState? = null
    private var hostEngine: GameEngine? = null

    // Client fields
    private var clientSocket: Socket? = null
    private var clientOut: DataOutputStream? = null
    private var clientReadJob: Job? = null
    private var clientInputJob: Job? = null
    private var clientSendExecutor = Executors.newSingleThreadExecutor()
    private var clientEngine: GameEngine? = null
    private var onRemoteMatchStartedCallback: ((GameEngine) -> Unit)? = null

    private inner class ClientSession(
        val playerId: Int,
        var name: String,
        var team: Team,
        val socket: Socket,
        val inp: DataInputStream,
        val out: DataOutputStream
    ) {
        @Volatile var active = true
        var readJob: Job? = null
    }

    fun refreshLocalIp() {
        _lanState.value = _lanState.value.copy(localIp = LanNetworkUtils.getLocalWifiIpv4())
    }

    fun setLocalPlayerName(name: String) {
        _lanState.value = _lanState.value.copy(
            localPlayerName = name.take(18).ifBlank { "Player" }
        )
    }

    fun startScanning() {
        refreshLocalIp()
        scanner?.stop()
        scanner = LanRoomScanner(context) { rooms ->
            _lanState.value = _lanState.value.copy(discoveredRooms = rooms)
        }.also { it.start() }
    }

    fun stopScanning() {
        scanner?.stop()
        scanner = null
    }

    fun startHosting(playerName: String, initialSetup: MatchSetupConfig) {
        disconnectAll()
        stopScanning()
        val cleanName = playerName.trim().take(18).ifBlank { "Host" }
        val localIp = LanNetworkUtils.getLocalWifiIpv4() ?: "127.0.0.1"
        nextPlayerId.set(2)

        scope.launch {
            try {
                val srv = try {
                    ServerSocket(LAN_TCP_PORT)
                } catch (_: Throwable) {
                    ServerSocket(0)
                }
                serverSocket = srv
                val tcpPort = srv.localPort
                val roomName = "Phòng của $cleanName"
                val hostPlayer = LanLobbyPlayer(1, cleanName, initialSetup.playerTeam, isHost = true)
                val lobby = LanLobbyState(
                    roomName = roomName,
                    hostIp = localIp,
                    tcpPort = tcpPort,
                    setup = initialSetup,
                    players = listOf(hostPlayer)
                )
                hostLobbyState = lobby

                _lanState.value = LanUiState(
                    role = LanConnectionRole.HOST_LOBBY,
                    localPlayerName = cleanName,
                    localIp = localIp,
                    localPlayerId = 1,
                    lobbyState = lobby,
                    statusMessage = "Đang mở phòng Wi-Fi tại $localIp:$tcpPort",
                    errorMessage = null
                )

                broadcaster.start(tcpPort, roomName) {
                    val cur = hostLobbyState ?: lobby
                    JSONObject().apply {
                        put("game", "HALF_LIFE_1_0")
                        put("roomName", cur.roomName)
                        put("hostIp", cur.hostIp)
                        put("tcpPort", cur.tcpPort)
                        put("map", cur.setup.map.name)
                        put("mode", cur.setup.mode.name)
                        put("players", cur.players.size)
                        put("maxPlayers", 10)
                    }
                }

                hostAcceptJob = scope.launch {
                    while (isActive && !srv.isClosed) {
                        val sock = try {
                            srv.accept()
                        } catch (_: Throwable) {
                            break
                        }
                        handleAcceptedClient(sock)
                    }
                }
            } catch (t: Throwable) {
                _lanState.value = _lanState.value.copy(
                    role = LanConnectionRole.IDLE,
                    errorMessage = "Không thể mở phòng Wi-Fi: ${t.message}"
                )
            }
        }
    }

    private fun handleAcceptedClient(sock: Socket) {
        scope.launch {
            try {
                sock.tcpNoDelay = true
                val inp = DataInputStream(BufferedInputStream(sock.getInputStream()))
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))

                val firstPkt = LanProtocol.readPacket(inp)
                if (firstPkt == null || firstPkt.first != LanProtocol.MSG_JOIN_REQ) {
                    sock.close()
                    return@launch
                }
                val (cName, cTeam) = LanProtocol.decodeJoinReq(firstPkt.second)
                val pid = nextPlayerId.getAndIncrement()
                val session = ClientSession(pid, cName, cTeam, sock, inp, out)
                clientSessions.add(session)

                LanProtocol.writePacket(out, LanProtocol.MSG_JOIN_ACCEPT, LanProtocol.encodeIntPayload(pid))
                rebuildAndBroadcastHostLobby()

                // If host already started match, allow immediate mid-lobby catch-up if still in lobby
                session.readJob = scope.launch {
                    try {
                        while (isActive && session.active && !sock.isClosed) {
                            val pkt = LanProtocol.readPacket(inp) ?: break
                            when (pkt.first) {
                                LanProtocol.MSG_TEAM_CHANGE -> {
                                    val ord = LanProtocol.decodeIntPayload(pkt.second)
                                    val newTeam = Team.entries.getOrNull(ord)
                                    if (newTeam != null) {
                                        session.team = newTeam
                                        rebuildAndBroadcastHostLobby()
                                    }
                                }
                                LanProtocol.MSG_CLIENT_INPUT -> {
                                    val remoteInput = LanProtocol.decodeClientInput(pkt.second)
                                    hostEngine?.setRemoteHumanInput(session.playerId, remoteInput)
                                }
                                LanProtocol.MSG_CLIENT_ACTION -> {
                                    val action = LanProtocol.decodeClientAction(pkt.second)
                                    hostEngine?.enqueueRemoteHumanAction(session.playerId, action)
                                }
                                LanProtocol.MSG_PING -> {
                                    LanProtocol.writePacket(out, LanProtocol.MSG_PONG, ByteArray(0))
                                }
                                LanProtocol.MSG_LEAVE -> break
                            }
                        }
                    } catch (_: Throwable) {
                    } finally {
                        session.active = false
                        clientSessions.remove(session)
                        try {
                            sock.close()
                        } catch (_: Throwable) {
                        }
                        rebuildAndBroadcastHostLobby()
                    }
                }
            } catch (_: Throwable) {
                try {
                    sock.close()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun rebuildAndBroadcastHostLobby() {
        val current = hostLobbyState ?: return
        val hostName = _lanState.value.localPlayerName
        val hostTeam = current.setup.playerTeam
        val list = buildList {
            add(LanLobbyPlayer(1, hostName, hostTeam, isHost = true))
            clientSessions.forEach { s ->
                if (s.active) {
                    add(LanLobbyPlayer(s.playerId, s.name, s.team, isHost = false))
                }
            }
        }
        val updated = current.copy(players = list)
        hostLobbyState = updated
        _lanState.value = _lanState.value.copy(lobbyState = updated)
        val payload = LanProtocol.encodeLobbyState(updated)
        for (s in clientSessions) {
            if (!s.active) continue
            try {
                LanProtocol.writePacket(s.out, LanProtocol.MSG_LOBBY_STATE, payload)
            } catch (_: Throwable) {
            }
        }
    }

    fun updateHostSetup(transform: (MatchSetupConfig) -> MatchSetupConfig) {
        val current = hostLobbyState ?: return
        val updatedSetup = transform(current.setup)
        hostLobbyState = current.copy(setup = updatedSetup)
        rebuildAndBroadcastHostLobby()
    }

    fun setLocalLobbyTeam(team: Team) {
        val role = _lanState.value.role
        if (role == LanConnectionRole.HOST_LOBBY) {
            updateHostSetup { it.copy(playerTeam = team) }
        } else if (role == LanConnectionRole.CLIENT_LOBBY) {
            val out = clientOut ?: return
            clientSendExecutor.execute {
                try {
                    LanProtocol.writePacket(out, LanProtocol.MSG_TEAM_CHANGE, LanProtocol.encodeIntPayload(team.ordinal))
                } catch (_: Throwable) {
                }
            }
        }
    }

    suspend fun launchHostMatch(
        soundEngine: RetroSoundEngine,
        touchConfig: TouchHudConfig,
        preloadedObjMesh: ObjMapMesh? = null
    ): GameEngine? {
        val lobby = hostLobbyState ?: return null
        broadcaster.stop()
        val setup = lobby.setup
        val objMesh = if (setup.map == GameMap.CS_ITALY) {
            preloadedObjMesh ?: ObjMapRepository.loadCsItalyMesh(context)
        } else null
        val roster = buildRosterForMatch(setup, lobby.players, localPlayerId = 1)
        val engine = GameEngine(
            setup = setup,
            soundEngine = soundEngine,
            isClientMirror = false,
            localPlayerIdOverride = 1,
            customCombatants = roster,
            isLanMultiplayer = true,
            isLanHost = true,
            lanRoleLabel = "HOST • ${lobby.hostIp}",
            preloadedObjMesh = objMesh
        ).apply {
            hudConfig = touchConfig
        }
        hostEngine = engine
        _lanState.value = _lanState.value.copy(role = LanConnectionRole.IN_MATCH_HOST)

        // Notify every connected client to enter match
        for (s in clientSessions) {
            if (!s.active) continue
            try {
                val startPayload = LanMatchStartPayload(
                    assignedPlayerId = s.playerId,
                    setup = setup,
                    lobbyPlayers = lobby.players
                )
                LanProtocol.writePacket(
                    s.out,
                    LanProtocol.MSG_START_MATCH,
                    LanProtocol.encodeStartPayload(startPayload)
                )
            } catch (_: Throwable) {
            }
        }

        // Start ~28Hz snapshot broadcast loop
        hostSnapshotJob?.cancel()
        hostSnapshotJob = scope.launch {
            while (isActive && _lanState.value.role == LanConnectionRole.IN_MATCH_HOST) {
                try {
                    val snap = engine.captureHostSnapshot()
                    val bytes = LanProtocol.encodeHostSnapshot(snap)
                    for (s in clientSessions) {
                        if (!s.active) continue
                        try {
                            LanProtocol.writePacket(s.out, LanProtocol.MSG_SNAPSHOT, bytes)
                        } catch (_: Throwable) {
                            s.active = false
                        }
                    }
                } catch (_: Throwable) {
                }
                delay(35L)
            }
        }
        return engine
    }

    fun joinRoom(
        hostIp: String,
        port: Int,
        playerName: String,
        preferredTeam: Team,
        soundEngine: RetroSoundEngine,
        touchConfigProvider: () -> TouchHudConfig,
        onMatchStarted: (GameEngine) -> Unit
    ) {
        disconnectAll()
        stopScanning()
        val cleanIp = hostIp.trim()
        val cleanName = playerName.trim().take(18).ifBlank { "Player" }
        onRemoteMatchStartedCallback = onMatchStarted

        _lanState.value = _lanState.value.copy(
            role = LanConnectionRole.CLIENT_LOBBY,
            localPlayerName = cleanName,
            isConnecting = true,
            statusMessage = "Đang kết nối tới $cleanIp:$port...",
            errorMessage = null
        )

        clientReadJob = scope.launch {
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(cleanIp, port), 5000)
                sock.tcpNoDelay = true
                clientSocket = sock

                val inp = DataInputStream(BufferedInputStream(sock.getInputStream()))
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
                clientOut = out

                LanProtocol.writePacket(out, LanProtocol.MSG_JOIN_REQ, LanProtocol.encodeJoinReq(cleanName, preferredTeam))
                val acceptPkt = LanProtocol.readPacket(inp)
                if (acceptPkt == null || acceptPkt.first != LanProtocol.MSG_JOIN_ACCEPT) {
                    throw IllegalStateException("Host từ chối kết nối")
                }
                val assignedId = LanProtocol.decodeIntPayload(acceptPkt.second)
                _lanState.value = _lanState.value.copy(
                    localPlayerId = assignedId,
                    isConnecting = false,
                    statusMessage = "Đã vào phòng tại $cleanIp • Đang chờ Host bắt đầu...",
                    errorMessage = null
                )

                while (isActive && !sock.isClosed) {
                    val pkt = LanProtocol.readPacket(inp) ?: break
                    when (pkt.first) {
                        LanProtocol.MSG_LOBBY_STATE -> {
                            val lobby = LanProtocol.decodeLobbyState(pkt.second)
                            _lanState.value = _lanState.value.copy(lobbyState = lobby)
                        }
                        LanProtocol.MSG_START_MATCH -> {
                            val start = LanProtocol.decodeStartPayload(pkt.second)
                            val objMesh = if (start.setup.map == GameMap.CS_ITALY) {
                                _lanState.value = _lanState.value.copy(
                                    isConnecting = true,
                                    statusMessage = "Đang tải mô hình 3D cs_italy..."
                                )
                                ObjMapRepository.loadCsItalyMesh(context) { _, status ->
                                    _lanState.value = _lanState.value.copy(statusMessage = status)
                                }
                            } else null
                            val roster = buildRosterForMatch(start.setup, start.lobbyPlayers, start.assignedPlayerId)
                            val engine = GameEngine(
                                setup = start.setup,
                                soundEngine = soundEngine,
                                isClientMirror = true,
                                localPlayerIdOverride = start.assignedPlayerId,
                                customCombatants = roster,
                                isLanMultiplayer = true,
                                isLanHost = false,
                                lanRoleLabel = "LAN • $cleanIp",
                                preloadedObjMesh = objMesh
                            ).apply {
                                hudConfig = touchConfigProvider()
                                onClientAction = { action: LanActionEvent ->
                                    sendClientAction(action)
                                }
                            }
                            clientEngine = engine
                            _lanState.value = _lanState.value.copy(
                                role = LanConnectionRole.IN_MATCH_CLIENT,
                                isConnecting = false,
                                localPlayerId = start.assignedPlayerId
                            )
                            startClientInputTicker(engine, out)
                            onRemoteMatchStartedCallback?.invoke(engine)
                        }
                        LanProtocol.MSG_SNAPSHOT -> {
                            val snap = LanProtocol.decodeHostSnapshot(pkt.second)
                            clientEngine?.submitHostSnapshot(snap)
                        }
                        LanProtocol.MSG_LEAVE -> break
                    }
                }
            } catch (t: Throwable) {
                val err = "Mất kết nối Wi-Fi tới Host: ${t.message ?: "Lỗi mạng"}"
                clientEngine?.onLanDisconnectError = err
                _lanState.value = _lanState.value.copy(
                    role = LanConnectionRole.IDLE,
                    isConnecting = false,
                    lobbyState = null,
                    errorMessage = err
                )
            }
        }
    }

    private fun startClientInputTicker(engine: GameEngine, out: DataOutputStream) {
        clientInputJob?.cancel()
        clientInputJob = scope.launch {
            while (isActive && _lanState.value.role == LanConnectionRole.IN_MATCH_CLIENT) {
                try {
                    val input = engine.consumeLocalClientInput()
                    val bytes = LanProtocol.encodeClientInput(input)
                    clientSendExecutor.execute {
                        try {
                            LanProtocol.writePacket(out, LanProtocol.MSG_CLIENT_INPUT, bytes)
                        } catch (_: Throwable) {
                        }
                    }
                } catch (_: Throwable) {
                }
                delay(35L)
            }
        }
    }

    private fun sendClientAction(action: LanActionEvent) {
        val out = clientOut ?: return
        val bytes = LanProtocol.encodeClientAction(action)
        clientSendExecutor.execute {
            try {
                LanProtocol.writePacket(out, LanProtocol.MSG_CLIENT_ACTION, bytes)
            } catch (_: Throwable) {
            }
        }
    }

    fun buildRosterForMatch(
        setup: MatchSetupConfig,
        lobbyPlayers: List<LanLobbyPlayer>,
        localPlayerId: Int
    ): List<Combatant> {
        val list = mutableListOf<Combatant>()
        val ctArchetypes = listOf(CosplayArchetype.CT_SWAT_CAPTAIN, CosplayArchetype.CT_CYBER_ENFORCER, CosplayArchetype.CT_TACTICAL_ACE)
        val tArchetypes = listOf(CosplayArchetype.T_CRIMSON_IDOL, CosplayArchetype.T_NEON_KITTY, CosplayArchetype.T_VELVET_REBEL)
        var ctHumanCount = 0
        var tHumanCount = 0

        for (lp in lobbyPlayers.sortedBy { it.playerId }) {
            val arch = if (lp.team == Team.COUNTER_TERRORIST) {
                ctArchetypes[(ctHumanCount++) % ctArchetypes.size]
            } else {
                tArchetypes[(tHumanCount++) % tArchetypes.size]
            }
            list.add(
                Combatant(
                    id = lp.playerId,
                    name = lp.name,
                    isPlayer = (lp.playerId == localPlayerId),
                    team = lp.team,
                    archetype = arch
                ).apply {
                    isRemoteHuman = (lp.playerId != localPlayerId)
                    money = setup.startingMoney
                }
            )
        }

        var nextBotId = 100
        val ctNames = listOf("SEAL_6", "Connor", "Toby", "Gabe", "Ethan", "Zach", "Rock")
        val tNames = listOf("Phoenix_1", "Clarence", "Vinnie", "Garrett", "Derrick", "Stone", "Waldo")

        for (i in 0 until setup.ctBots) {
            list.add(
                Combatant(
                    id = nextBotId++,
                    name = ctNames[i % ctNames.size],
                    isPlayer = false,
                    team = Team.COUNTER_TERRORIST,
                    archetype = ctArchetypes[i % ctArchetypes.size]
                ).apply {
                    money = setup.startingMoney
                }
            )
        }
        for (i in 0 until setup.terroristBots) {
            list.add(
                Combatant(
                    id = nextBotId++,
                    name = tNames[i % tNames.size],
                    isPlayer = false,
                    team = Team.TERRORIST,
                    archetype = tArchetypes[i % tArchetypes.size]
                ).apply {
                    money = setup.startingMoney
                }
            )
        }
        return list
    }

    fun disconnectAll() {
        broadcaster.stop()
        hostSnapshotJob?.cancel()
        hostSnapshotJob = null
        hostAcceptJob?.cancel()
        hostAcceptJob = null
        hostEngine = null
        hostLobbyState = null

        for (s in clientSessions) {
            s.active = false
            s.readJob?.cancel()
            try {
                s.socket.close()
            } catch (_: Throwable) {
            }
        }
        clientSessions.clear()
        try {
            serverSocket?.close()
        } catch (_: Throwable) {
        }
        serverSocket = null

        clientInputJob?.cancel()
        clientInputJob = null
        clientReadJob?.cancel()
        clientReadJob = null
        try {
            clientOut?.let { out ->
                clientSendExecutor.execute {
                    try {
                        LanProtocol.writePacket(out, LanProtocol.MSG_LEAVE, ByteArray(0))
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
        try {
            clientSocket?.close()
        } catch (_: Throwable) {
        }
        clientSocket = null
        clientOut = null
        clientEngine = null
        onRemoteMatchStartedCallback = null

        _lanState.value = _lanState.value.copy(
            role = LanConnectionRole.IDLE,
            lobbyState = null,
            isConnecting = false,
            statusMessage = "",
            errorMessage = null
        )
    }
}
