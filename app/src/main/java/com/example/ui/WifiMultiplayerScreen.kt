package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.game.net.DiscoveredLanRoom
import com.example.game.net.LAN_TCP_PORT
import com.example.game.net.LanConnectionRole
import com.example.game.net.LanLobbyState
import com.example.game.net.LanUiState
import com.example.ui.theme.CsHudGreen
import com.example.ui.theme.CtPoliceBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HlAmberGold
import com.example.ui.theme.TacticalBackground
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBorder
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TerroristCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WifiMultiplayerScreen(
    lanState: LanUiState,
    hostSetup: MatchSetupConfig,
    onPlayerNameChange: (String) -> Unit,
    onRefreshIp: () -> Unit,
    onUpdateHostSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit,
    onHostRoom: () -> Unit,
    onJoinRoom: (hostIp: String, port: Int, preferredTeam: Team) -> Unit,
    onSwitchLobbyTeam: (Team) -> Unit,
    onStartLanMatch: () -> Unit,
    onLeaveLobby: () -> Unit,
    onBack: () -> Unit
) {
    val inLobby = lanState.role == LanConnectionRole.HOST_LOBBY ||
        lanState.role == LanConnectionRole.CLIENT_LOBBY
    var preferredTeam by rememberSaveable { mutableStateOf(hostSetup.playerTeam) }
    var manualIp by rememberSaveable { mutableStateOf("") }

    BackHandler {
        if (inLobby) onLeaveLobby() else onBack()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF090C11), TacticalBackground, Color(0xFF101722))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWide = maxWidth >= 600.dp
        val isCompactHeight = maxHeight < 480.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isWide) 14.dp else 10.dp,
                    vertical = if (isCompactHeight) 4.dp else 8.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
        ) {
            // Top Bar
            Surface(
                color = TacticalSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, TacticalSurfaceBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (isCompactHeight) 3.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { if (inLobby) onLeaveLobby() else onBack() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("wifi_back_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = TextPrimary
                        )
                    }
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = CsHudGreen, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (inLobby) (lanState.lobbyState?.roomName ?: "PHÒNG WI-FI LAN") else "CHƠI QUA WI-FI (LAN)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = HlAmberGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "IP máy bạn: ${lanState.localIp ?: "Chưa kết nối Wi-Fi"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lanState.localIp != null) CsHudGreen else DangerRed,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onRefreshIp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("wifi_refresh_ip_btn"),
                        border = BorderStroke(1.dp, TacticalSurfaceBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Làm mới mạng", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        if (isWide) {
                            Spacer(Modifier.width(4.dp))
                            Text("LÀM MỚI", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Optional Status / Error strip
            val errMsg = lanState.errorMessage
            if (!errMsg.isNullOrBlank()) {
                Surface(
                    color = DangerRed.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, DangerRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errMsg,
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (!inLobby) {
                LanBrowserContent(
                    modifier = Modifier.weight(1f),
                    isWide = isWide,
                    isCompactHeight = isCompactHeight,
                    lanState = lanState,
                    hostSetup = hostSetup,
                    preferredTeam = preferredTeam,
                    manualIp = manualIp,
                    onPreferredTeamChange = { team ->
                        preferredTeam = team
                        onUpdateHostSetup { it.copy(playerTeam = team) }
                    },
                    onPlayerNameChange = onPlayerNameChange,
                    onManualIpChange = { manualIp = it },
                    onUpdateHostSetup = onUpdateHostSetup,
                    onHostRoom = onHostRoom,
                    onJoinRoom = { ip, port -> onJoinRoom(ip, port, preferredTeam) }
                )
            } else {
                LanLobbyContent(
                    modifier = Modifier.weight(1f),
                    isWide = isWide,
                    isCompactHeight = isCompactHeight,
                    isHost = lanState.role == LanConnectionRole.HOST_LOBBY,
                    localPlayerId = lanState.localPlayerId,
                    isConnecting = lanState.isConnecting,
                    statusMessage = lanState.statusMessage,
                    lobby = lanState.lobbyState,
                    onUpdateHostSetup = onUpdateHostSetup,
                    onSwitchLobbyTeam = onSwitchLobbyTeam,
                    onStartLanMatch = onStartLanMatch,
                    onLeaveLobby = onLeaveLobby
                )
            }
        }
    }
}

@Composable
private fun CompactTacticalField(
    value: String,
    onValueChange: (String) -> Unit,
    prefix: String,
    placeholder: String,
    borderColor: Color,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(48.dp),
        color = TacticalSurfaceElevated,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (prefix.isNotEmpty()) {
                Text(
                    text = prefix,
                    style = MaterialTheme.typography.labelMedium,
                    color = borderColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    cursorBrush = SolidColor(borderColor),
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(tag)
                )
            }
        }
    }
}

@Composable
private fun LanBrowserContent(
    modifier: Modifier,
    isWide: Boolean,
    isCompactHeight: Boolean,
    lanState: LanUiState,
    hostSetup: MatchSetupConfig,
    preferredTeam: Team,
    manualIp: String,
    onPreferredTeamChange: (Team) -> Unit,
    onPlayerNameChange: (String) -> Unit,
    onManualIpChange: (String) -> Unit,
    onUpdateHostSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit,
    onHostRoom: () -> Unit,
    onJoinRoom: (String, Int) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
    ) {
        // Player identity & team row
        Surface(
            color = TacticalSurface,
            border = BorderStroke(1.dp, TacticalSurfaceBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (isCompactHeight) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactTacticalField(
                    value = lanState.localPlayerName,
                    onValueChange = onPlayerNameChange,
                    prefix = "Tên:",
                    placeholder = "Nhập tên người chơi",
                    borderColor = HlAmberGold,
                    tag = "wifi_player_name_input",
                    modifier = Modifier.weight(1f)
                )
                TeamChoiceChip(
                    label = "CT",
                    selected = preferredTeam == Team.COUNTER_TERRORIST,
                    accent = CtPoliceBlue,
                    tag = "wifi_pref_ct_btn",
                    onClick = { onPreferredTeamChange(Team.COUNTER_TERRORIST) }
                )
                TeamChoiceChip(
                    label = "T",
                    selected = preferredTeam == Team.TERRORIST,
                    accent = TerroristCrimson,
                    tag = "wifi_pref_t_btn",
                    onClick = { onPreferredTeamChange(Team.TERRORIST) }
                )
            }
        }

        if (isWide) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HostRoomPanel(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    isWide = true,
                    isCompactHeight = isCompactHeight,
                    setup = hostSetup,
                    onUpdateHostSetup = onUpdateHostSetup,
                    onHostRoom = onHostRoom
                )
                JoinRoomPanel(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                    isWide = true,
                    isCompactHeight = isCompactHeight,
                    rooms = lanState.discoveredRooms,
                    manualIp = manualIp,
                    onManualIpChange = onManualIpChange,
                    onJoinRoom = onJoinRoom
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HostRoomPanel(
                    modifier = Modifier.fillMaxWidth(),
                    isWide = false,
                    isCompactHeight = isCompactHeight,
                    setup = hostSetup,
                    onUpdateHostSetup = onUpdateHostSetup,
                    onHostRoom = onHostRoom
                )
                JoinRoomPanel(
                    modifier = Modifier.fillMaxWidth(),
                    isWide = false,
                    isCompactHeight = isCompactHeight,
                    rooms = lanState.discoveredRooms,
                    manualIp = manualIp,
                    onManualIpChange = onManualIpChange,
                    onJoinRoom = onJoinRoom
                )
            }
        }
    }
}

@Composable
private fun HostRoomPanel(
    modifier: Modifier,
    isWide: Boolean,
    isCompactHeight: Boolean,
    setup: MatchSetupConfig,
    onUpdateHostSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit,
    onHostRoom: () -> Unit
) {
    Surface(
        modifier = modifier,
        color = TacticalSurface,
        border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = (if (isWide) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Router, contentDescription = null, tint = HlAmberGold, modifier = Modifier.size(18.dp))
                Text("MỞ PHÒNG WI-FI (HOST)", style = MaterialTheme.typography.titleSmall, color = HlAmberGold, fontWeight = FontWeight.Bold)
            }

            // Scrollable host configuration controls so bottom CTA is never clipped on landscape phones
            Column(
                modifier = (if (isWide) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 6.dp)
            ) {
                // Map quick selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameMap.entries.forEach { map ->
                        val selected = setup.map == map
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateHostSetup { it.copy(map = map, mode = map.defaultMode) } },
                            label = { Text(map.title, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HlAmberGold.copy(alpha = 0.22f),
                                selectedLabelColor = HlAmberGold
                            )
                        )
                    }
                }

                // Mode chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameMode.entries.forEach { m ->
                        val selected = setup.mode == m
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateHostSetup { it.copy(mode = m) } },
                            label = {
                                Text(
                                    if (m == GameMode.CLASSIC_RESCUE) "Cổ Điển 1.0" else "Deathmatch",
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CsHudGreen.copy(alpha = 0.2f),
                                selectedLabelColor = CsHudGreen
                            )
                        )
                    }
                }

                // Bot count steppers (optional bots alongside human players)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BotCountMiniStepper(
                        modifier = Modifier.weight(1f),
                        label = "Bot CT",
                        count = setup.ctBots,
                        accent = CtPoliceBlue,
                        onDelta = { d -> onUpdateHostSetup { it.copy(ctBots = (it.ctBots + d).coerceIn(0, 7)) } }
                    )
                    BotCountMiniStepper(
                        modifier = Modifier.weight(1f),
                        label = "Bot T",
                        count = setup.terroristBots,
                        accent = TerroristCrimson,
                        onDelta = { d -> onUpdateHostSetup { it.copy(terroristBots = (it.terroristBots + d).coerceIn(0, 7)) } }
                    )
                }
            }

            // Pinned CTA button — always 100% visible and unclipped
            Button(
                onClick = onHostRoom,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("wifi_create_room_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HlAmberGold,
                    contentColor = TacticalBackground
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("TẠO PHÒNG WI-FI", fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun JoinRoomPanel(
    modifier: Modifier,
    isWide: Boolean,
    isCompactHeight: Boolean,
    rooms: List<DiscoveredLanRoom>,
    manualIp: String,
    onManualIpChange: (String) -> Unit,
    onJoinRoom: (String, Int) -> Unit
) {
    Surface(
        modifier = modifier,
        color = TacticalSurface,
        border = BorderStroke(1.dp, CtPoliceBlue.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = (if (isWide) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 8.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Groups, contentDescription = null, tint = CtPoliceBlue, modifier = Modifier.size(18.dp))
                Text("PHÒNG ĐANG MỞ TRÊN WI-FI", style = MaterialTheme.typography.titleSmall, color = CtPoliceBlue, fontWeight = FontWeight.Bold)
            }

            Column(
                modifier = (if (isWide) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (rooms.isEmpty()) {
                    Surface(
                        color = TacticalSurfaceElevated,
                        border = BorderStroke(1.dp, TacticalSurfaceBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "Đang tìm phòng Wi-Fi cùng mạng...",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                "Kết nối các máy vào chung 1 Wi-Fi hoặc phát Hotspot, rồi bấm Tạo Phòng trên 1 máy hoặc nhập IP bên dưới.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    rooms.forEach { room ->
                        Surface(
                            color = TacticalSurfaceElevated,
                            border = BorderStroke(1.dp, CsHudGreen.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.roomName, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${room.map.title} • ${room.playerCount}/${room.maxPlayers} • ${room.hostIp}:${room.tcpPort}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { onJoinRoom(room.hostIp, room.tcpPort) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("wifi_join_room_${room.hostIp}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CsHudGreen, contentColor = TacticalBackground)
                                ) {
                                    Text("Vào", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

            // Pinned manual IP join fallback
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactTacticalField(
                    value = manualIp,
                    onValueChange = onManualIpChange,
                    prefix = "IP:",
                    placeholder = "Nhập IP Host (VD: 192.168.1.5)",
                    borderColor = CtPoliceBlue,
                    tag = "wifi_manual_ip_input",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val trimmed = manualIp.trim()
                        if (trimmed.isNotEmpty()) {
                            val parts = trimmed.split(":")
                            val ip = parts[0].trim()
                            val port = parts.getOrNull(1)?.toIntOrNull() ?: LAN_TCP_PORT
                            onJoinRoom(ip, port)
                        }
                    },
                    enabled = manualIp.isNotBlank(),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("wifi_manual_connect_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = CtPoliceBlue, contentColor = TacticalBackground),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Kết Nối", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LanLobbyContent(
    modifier: Modifier,
    isWide: Boolean,
    isCompactHeight: Boolean,
    isHost: Boolean,
    localPlayerId: Int,
    isConnecting: Boolean,
    statusMessage: String,
    lobby: LanLobbyState?,
    onUpdateHostSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit,
    onSwitchLobbyTeam: (Team) -> Unit,
    onStartLanMatch: () -> Unit,
    onLeaveLobby: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
    ) {
        Surface(
            color = TacticalSurface,
            border = BorderStroke(1.dp, CsHudGreen.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 5.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = HlAmberGold, strokeWidth = 2.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (lobby != null) "Địa chỉ phòng: ${lobby.hostIp}:${lobby.tcpPort}" else statusMessage,
                        style = MaterialTheme.typography.titleSmall,
                        color = CsHudGreen,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (statusMessage.isNotBlank()) {
                        Text(
                            statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val myTeam = lobby?.players?.firstOrNull { it.playerId == localPlayerId }?.team ?: Team.COUNTER_TERRORIST
                TeamChoiceChip(
                    label = "CT",
                    selected = myTeam == Team.COUNTER_TERRORIST,
                    accent = CtPoliceBlue,
                    tag = "wifi_team_ct_btn",
                    onClick = { onSwitchLobbyTeam(Team.COUNTER_TERRORIST) }
                )
                TeamChoiceChip(
                    label = "T",
                    selected = myTeam == Team.TERRORIST,
                    accent = TerroristCrimson,
                    tag = "wifi_team_t_btn",
                    onClick = { onSwitchLobbyTeam(Team.TERRORIST) }
                )
            }
        }

        if (lobby != null) {
            val setup = lobby.setup
            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LobbyRosterCard(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                        isWide = true,
                        lobby = lobby,
                        localPlayerId = localPlayerId
                    )
                    LobbyConfigCard(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        isWide = true,
                        isHost = isHost,
                        setup = setup,
                        onUpdateHostSetup = onUpdateHostSetup
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LobbyRosterCard(
                        modifier = Modifier.fillMaxWidth(),
                        isWide = false,
                        lobby = lobby,
                        localPlayerId = localPlayerId
                    )
                    LobbyConfigCard(
                        modifier = Modifier.fillMaxWidth(),
                        isWide = false,
                        isHost = isHost,
                        setup = setup,
                        onUpdateHostSetup = onUpdateHostSetup
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        // Pinned Bottom Action Row — always 100% visible
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onLeaveLobby,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("wifi_leave_room_btn"),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f))
            ) {
                Text("Rời Phòng", color = DangerRed, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (isHost) {
                Button(
                    onClick = onStartLanMatch,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("wifi_start_match_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = HlAmberGold, contentColor = TacticalBackground),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "BẮT ĐẦU TRẬN ĐẤU (${lobby?.players?.size ?: 1} NGƯỜI)",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    color = TacticalSurfaceElevated,
                    border = BorderStroke(1.dp, TacticalSurfaceBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            "Đang chờ chủ phòng bấm Bắt Đầu...",
                            color = HlAmberGold,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyRosterCard(
    modifier: Modifier,
    isWide: Boolean,
    lobby: LanLobbyState,
    localPlayerId: Int
) {
    Surface(
        modifier = modifier,
        color = TacticalSurface,
        border = BorderStroke(1.dp, TacticalSurfaceBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = (if (isWide) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxWidth())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "NGƯỜI CHƠI TRONG PHÒNG (${lobby.players.size})",
                style = MaterialTheme.typography.titleSmall,
                color = HlAmberGold,
                fontWeight = FontWeight.Bold
            )
            lobby.players.forEach { p ->
                val teamColor = if (p.team == Team.COUNTER_TERRORIST) CtPoliceBlue else TerroristCrimson
                Surface(
                    color = TacticalSurfaceElevated,
                    border = BorderStroke(1.dp, if (p.playerId == localPlayerId) teamColor else TacticalSurfaceBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = teamColor.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = p.team.shortCode,
                                color = teamColor,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = p.name + if (p.playerId == localPlayerId) " (Bạn)" else "",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (p.isHost) {
                            Text("HOST", color = HlAmberGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LobbyConfigCard(
    modifier: Modifier,
    isWide: Boolean,
    isHost: Boolean,
    setup: MatchSetupConfig,
    onUpdateHostSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit
) {
    Surface(
        modifier = modifier,
        color = TacticalSurface,
        border = BorderStroke(1.dp, TacticalSurfaceBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = (if (isWide) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxWidth())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isHost) "CÀI ĐẶT PHÒNG (CHỦ PHÒNG)" else "THÔNG TIN TRẬN ĐẤU",
                style = MaterialTheme.typography.titleSmall,
                color = CtPoliceBlue,
                fontWeight = FontWeight.Bold
            )
            if (isHost) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameMap.entries.forEach { map ->
                        FilterChip(
                            selected = setup.map == map,
                            onClick = { onUpdateHostSetup { it.copy(map = map, mode = map.defaultMode) } },
                            label = { Text(map.title) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameMode.entries.forEach { m ->
                        FilterChip(
                            selected = setup.mode == m,
                            onClick = { onUpdateHostSetup { it.copy(mode = m) } },
                            label = { Text(if (m == GameMode.CLASSIC_RESCUE) "Cổ Điển 1.0" else "Deathmatch") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotCountMiniStepper(
                        modifier = Modifier.weight(1f),
                        label = "Bot CT",
                        count = setup.ctBots,
                        accent = CtPoliceBlue,
                        onDelta = { d -> onUpdateHostSetup { it.copy(ctBots = (it.ctBots + d).coerceIn(0, 7)) } }
                    )
                    BotCountMiniStepper(
                        modifier = Modifier.weight(1f),
                        label = "Bot T",
                        count = setup.terroristBots,
                        accent = TerroristCrimson,
                        onDelta = { d -> onUpdateHostSetup { it.copy(terroristBots = (it.terroristBots + d).coerceIn(0, 7)) } }
                    )
                }
            } else {
                Text("Bản đồ: ${setup.map.title} — ${setup.map.subtitleVi}", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                Text("Chế độ: ${setup.mode.titleVi}", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                Text("Bot hỗ trợ: ${setup.ctBots} CT / ${setup.terroristBots} T", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun TeamChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        color = if (selected) accent.copy(alpha = 0.24f) else TacticalSurfaceElevated,
        border = BorderStroke(1.5.dp, if (selected) accent else TacticalSurfaceBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Text(label, color = if (selected) accent else TextSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun BotCountMiniStepper(
    modifier: Modifier,
    label: String,
    count: Int,
    accent: Color,
    onDelta: (Int) -> Unit
) {
    Surface(
        modifier = modifier,
        color = TacticalSurfaceElevated,
        border = BorderStroke(1.dp, TacticalSurfaceBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("$label: $count", color = accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onDelta(-1) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = "Giảm $label", tint = TextPrimary)
                }
                IconButton(onClick = { onDelta(1) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Tăng $label", tint = TextPrimary)
                }
            }
        }
    }
}
