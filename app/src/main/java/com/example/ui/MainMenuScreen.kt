package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.BotDifficulty
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.ui.theme.CsHudGreen
import com.example.ui.theme.CtPoliceBlue
import com.example.ui.theme.HlAmberGold
import com.example.ui.theme.TacticalBackground
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBorder
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TerroristCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val WizardStepLabels = listOf(
    "1. Bản Đồ",
    "2. Chế Độ",
    "3. Chọn Phe",
    "4. Bot & Chơi"
)

@Composable
fun MainMenuScreen(
    setup: MatchSetupConfig,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit,
    onStartMatch: () -> Unit,
    onOpenTouchCustomizer: () -> Unit,
    onOpenSettings: () -> Unit = onOpenTouchCustomizer,
    onOpenWifiMultiplayer: () -> Unit = {}
) {
    var currentStep by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(enabled = currentStep > 0) {
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF090C11), TacticalBackground, Color(0xFF101620))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideLandscape = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isWideLandscape) 16.dp else 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Top Bar: Brand + Step Pills + Controls/Settings
            WizardHeaderBar(
                currentStep = currentStep,
                isWide = isWideLandscape,
                onSelectStep = { currentStep = it },
                onOpenWifiMultiplayer = onOpenWifiMultiplayer,
                onOpenTouchCustomizer = onOpenTouchCustomizer,
                onOpenSettings = onOpenSettings
            )

            // Main Animated Wizard Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val slideIn = slideInHorizontally(tween(220)) { w -> if (forward) w / 4 else -w / 4 }
                        val slideOut = slideOutHorizontally(tween(180)) { w -> if (forward) -w / 5 else w / 5 }
                        (fadeIn(tween(200)) + slideIn) togetherWith (fadeOut(tween(150)) + slideOut)
                    },
                    label = "match_setup_wizard_step"
                ) { step ->
                    when (step) {
                        0 -> StepMapSelection(
                            setup = setup,
                            isWide = isWideLandscape,
                            onSelectMap = { map ->
                                onUpdateSetup { it.copy(map = map, mode = map.defaultMode) }
                            }
                        )
                        1 -> StepModeSelection(
                            setup = setup,
                            isWide = isWideLandscape,
                            onSelectMode = { mode ->
                                onUpdateSetup { it.copy(mode = mode) }
                            }
                        )
                        2 -> StepTeamSelection(
                            setup = setup,
                            isWide = isWideLandscape,
                            onSelectTeam = { team ->
                                onUpdateSetup { it.copy(playerTeam = team) }
                            }
                        )
                        else -> StepBotAndLaunch(
                            setup = setup,
                            isWide = isWideLandscape,
                            onUpdateSetup = onUpdateSetup,
                            onJumpToStep = { currentStep = it }
                        )
                    }
                }
            }

            // Bottom Wizard Footer: Summary / Back + Next or Play
            WizardBottomBar(
                currentStep = currentStep,
                setup = setup,
                onPrev = { currentStep = (currentStep - 1).coerceAtLeast(0) },
                onNext = { currentStep = (currentStep + 1).coerceAtMost(WizardStepLabels.lastIndex) },
                onStartMatch = onStartMatch
            )
        }
    }
}

@Composable
private fun WizardHeaderBar(
    currentStep: Int,
    isWide: Boolean,
    onSelectStep: (Int) -> Unit,
    onOpenWifiMultiplayer: () -> Unit,
    onOpenTouchCustomizer: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = TacticalSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, TacticalSurfaceBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Branding + Offline tag
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, HlAmberGold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_menu_hero),
                        contentDescription = "Half-life Emblem",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Column {
                    Text(
                        text = "HALF-LIFE",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isWide) 17.sp else 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = HlAmberGold,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = CsHudGreen, modifier = Modifier.size(11.dp))
                        Text(
                            text = "100% OFFLINE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = CsHudGreen,
                            maxLines = 1
                        )
                    }
                }
            }

            // Clickable Step Pills
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WizardStepLabels.forEachIndexed { idx, label ->
                    val isCurrent = idx == currentStep
                    val isDone = idx < currentStep
                    val borderCol = when {
                        isCurrent -> HlAmberGold
                        isDone -> CsHudGreen.copy(alpha = 0.7f)
                        else -> TacticalSurfaceBorder
                    }
                    val bgCol = when {
                        isCurrent -> HlAmberGold.copy(alpha = 0.18f)
                        isDone -> CsHudGreen.copy(alpha = 0.12f)
                        else -> TacticalSurfaceElevated
                    }
                    Surface(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .testTag("wizard_step_pill_$idx")
                            .clickable { onSelectStep(idx) },
                        color = bgCol,
                        border = BorderStroke(1.2.dp, borderCol),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isDone) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(CsHudGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = TacticalBackground, modifier = Modifier.size(11.dp))
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isCurrent -> HlAmberGold
                                    isDone -> CsHudGreen
                                    else -> TextSecondary
                                },
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Utility Buttons: Wi-Fi LAN + Touch Customizer + Settings
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenWifiMultiplayer,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_wifi_multiplayer_btn"),
                    border = BorderStroke(1.2.dp, CsHudGreen.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = if (isWide) 10.dp else 8.dp)
                ) {
                    Icon(Icons.Default.Wifi, contentDescription = "Chơi Wi-Fi LAN", tint = CsHudGreen, modifier = Modifier.size(18.dp))
                    if (isWide) {
                        Spacer(Modifier.width(4.dp))
                        Text("WI-FI", color = CsHudGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onOpenTouchCustomizer,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_touch_customizer_button"),
                    border = BorderStroke(1.2.dp, CtPoliceBlue.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = if (isWide) 12.dp else 8.dp)
                ) {
                    Icon(Icons.Default.Gamepad, contentDescription = "Tùy chỉnh phím", tint = CtPoliceBlue, modifier = Modifier.size(18.dp))
                    if (isWide) {
                        Spacer(Modifier.width(5.dp))
                        Text("PHÍM", color = CtPoliceBlue, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Cài đặt", tint = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun StepMapSelection(
    setup: MatchSetupConfig,
    isWide: Boolean,
    onSelectMap: (GameMap) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 1040.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Map, contentDescription = null, tint = HlAmberGold, modifier = Modifier.size(20.dp))
                Text(
                    text = "BƯỚC 1: CHỌN BẢN ĐỒ CHIẾN ĐẤU (${GameMap.entries.size} MAP PC)",
                    style = MaterialTheme.typography.titleMedium,
                    color = HlAmberGold
                )
            }
            Text(
                text = "Nhấn chọn map muốn thi đấu",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        // Map cards row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameMap.entries.forEach { map ->
                MapCard(
                    modifier = Modifier.width(if (isWide) 196.dp else 166.dp),
                    map = map,
                    selected = setup.map == map,
                    tag = "map_card_${map.mapId}",
                    onClick = { onSelectMap(map) }
                )
            }
        }

        // Featured Selected Map Briefing Strip
        val sel = setup.map
        Card(
            colors = CardDefaults.cardColors(containerColor = TacticalSurface),
            border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "BẢN ĐỒ ĐÃ CHỌN: ${sel.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = HlAmberGold
                    )
                    Text(
                        text = sel.subtitleVi,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = if (sel.defaultMode == GameMode.DEATHMATCH) CsHudGreen.copy(alpha = 0.16f) else HlAmberGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (sel.defaultMode == GameMode.DEATHMATCH) CsHudGreen else HlAmberGold),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (sel.defaultMode == GameMode.DEATHMATCH) "Gợi ý: Deathmatch" else "Gợi ý: Cổ Điển 1.0",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel.defaultMode == GameMode.DEATHMATCH) CsHudGreen else HlAmberGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepModeSelection(
    setup: MatchSetupConfig,
    isWide: Boolean,
    onSelectMode: (GameMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 920.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.SportsEsports, contentDescription = null, tint = HlAmberGold, modifier = Modifier.size(20.dp))
            Text(
                text = "BƯỚC 2: CHỌN CHẾ ĐỘ & LUẬT CHƠI",
                style = MaterialTheme.typography.titleMedium,
                color = HlAmberGold
            )
        }

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GameMode.entries.forEach { mode ->
                    ModeStepCard(
                        modifier = Modifier.weight(1f),
                        mode = mode,
                        setup = setup,
                        selected = setup.mode == mode,
                        onClick = { onSelectMode(mode) }
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GameMode.entries.forEach { mode ->
                    ModeStepCard(
                        modifier = Modifier.fillMaxWidth(),
                        mode = mode,
                        setup = setup,
                        selected = setup.mode == mode,
                        onClick = { onSelectMode(mode) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeStepCard(
    modifier: Modifier,
    mode: GameMode,
    setup: MatchSetupConfig,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = if (mode == GameMode.DEATHMATCH) CsHudGreen else HlAmberGold
    val bullets = if (mode == GameMode.CLASSIC_RESCUE) {
        listOf(
            "Chia ${setup.maxRounds} Round • Freeze Time 5 giây đầu mỗi ván",
            "Mua súng & giáp tại Buy Zone (45 giây đầu vòng)",
            "Phe CT giải cứu con tin hoặc tiêu diệt toàn bộ địch"
        )
    } else {
        listOf(
            "Hồi sinh tức thì sau 3 giây tại vị trí ngẫu nhiên",
            "Nhặt súng AWP, AK-47, M4A1 & hộp máu trực tiếp trên map",
            "Đội đạt ${setup.fragLimit} mạng (Frag) trước sẽ chiến thắng"
        )
    }

    Card(
        modifier = modifier
            .testTag("mode_card_${mode.name}")
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) TacticalSurfaceElevated else TacticalSurface
        ),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else TacticalSurfaceBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = mode.titleVi,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) accent else TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Đã chọn", tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Text(
                text = mode.descVi,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                bullets.forEach { line ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepTeamSelection(
    setup: MatchSetupConfig,
    isWide: Boolean,
    onSelectTeam: (Team) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 940.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = HlAmberGold, modifier = Modifier.size(20.dp))
            Text(
                text = "BƯỚC 3: CHỌN PHE CHIẾN ĐẤU (COUNTER-STRIKE 1.6)",
                style = MaterialTheme.typography.titleMedium,
                color = HlAmberGold
            )
        }

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TeamStepCard(
                    modifier = Modifier.weight(1f),
                    team = Team.COUNTER_TERRORIST,
                    imageRes = R.drawable.img_faction_ct_1797014728040,
                    accent = CtPoliceBlue,
                    loadoutText = "Vũ khí đặc trưng: M4A1 Carbine, USP .45 Giảm Thanh",
                    selected = setup.playerTeam == Team.COUNTER_TERRORIST,
                    tag = "team_card_ct",
                    onClick = { onSelectTeam(Team.COUNTER_TERRORIST) }
                )
                TeamStepCard(
                    modifier = Modifier.weight(1f),
                    team = Team.TERRORIST,
                    imageRes = R.drawable.img_faction_terrorist_1797014728159,
                    accent = TerroristCrimson,
                    loadoutText = "Vũ khí đặc trưng: AK-47 Kalashnikov, Glock-18",
                    selected = setup.playerTeam == Team.TERRORIST,
                    tag = "team_card_t",
                    onClick = { onSelectTeam(Team.TERRORIST) }
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TeamStepCard(
                    modifier = Modifier.fillMaxWidth(),
                    team = Team.COUNTER_TERRORIST,
                    imageRes = R.drawable.img_faction_ct_1797014728040,
                    accent = CtPoliceBlue,
                    loadoutText = "Vũ khí đặc trưng: M4A1 Carbine, USP .45 Giảm Thanh",
                    selected = setup.playerTeam == Team.COUNTER_TERRORIST,
                    tag = "team_card_ct",
                    onClick = { onSelectTeam(Team.COUNTER_TERRORIST) }
                )
                TeamStepCard(
                    modifier = Modifier.fillMaxWidth(),
                    team = Team.TERRORIST,
                    imageRes = R.drawable.img_faction_terrorist_1797014728159,
                    accent = TerroristCrimson,
                    loadoutText = "Vũ khí đặc trưng: AK-47 Kalashnikov, Glock-18",
                    selected = setup.playerTeam == Team.TERRORIST,
                    tag = "team_card_t",
                    onClick = { onSelectTeam(Team.TERRORIST) }
                )
            }
        }
    }
}

@Composable
private fun TeamStepCard(
    modifier: Modifier,
    team: Team,
    imageRes: Int,
    accent: Color,
    loadoutText: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent.copy(alpha = 0.16f) else TacticalSurface
        ),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else TacticalSurfaceBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = team.displayNameVi,
                modifier = Modifier
                    .size(width = 88.dp, height = 114.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "PHE ${team.shortCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (selected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Đã chọn", tint = accent, modifier = Modifier.size(22.dp))
                    }
                }
                Text(
                    text = team.displayNameVi,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 2
                )
                Text(
                    text = team.squadSubtitleVi,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    maxLines = 2
                )
                Text(
                    text = loadoutText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun StepBotAndLaunch(
    setup: MatchSetupConfig,
    isWide: Boolean,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit,
    onJumpToStep: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 940.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.SmartToy, contentDescription = null, tint = HlAmberGold, modifier = Modifier.size(20.dp))
            Text(
                text = "BƯỚC 4: THIẾT LẬP BOT, TIỀN KHỞI ĐẦU & XÁC NHẬN",
                style = MaterialTheme.typography.titleMedium,
                color = HlAmberGold
            )
        }

        // Quick Match Summary Pills (clickable to jump back and change)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryPill(
                label = "Map: ${setup.map.title}",
                accent = HlAmberGold,
                onClick = { onJumpToStep(0) }
            )
            SummaryPill(
                label = if (setup.mode == GameMode.DEATHMATCH) "Chế độ: Deathmatch" else "Chế độ: Cổ Điển 1.0",
                accent = CsHudGreen,
                onClick = { onJumpToStep(1) }
            )
            val teamAccent = if (setup.playerTeam == Team.COUNTER_TERRORIST) CtPoliceBlue else TerroristCrimson
            SummaryPill(
                label = "Phe: ${setup.playerTeam.displayNameVi}",
                accent = teamAccent,
                onClick = { onJumpToStep(2) }
            )
        }

        BotSettingsCard(setup = setup, isWide = isWide, onUpdateSetup = onUpdateSetup)
    }
}

@Composable
private fun SummaryPill(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = TacticalSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BotSettingsCard(
    setup: MatchSetupConfig,
    isWide: Boolean,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TacticalSurface),
        border = BorderStroke(1.dp, TacticalSurfaceBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BotCounterControl(
                    modifier = Modifier.weight(1f),
                    label = "Bot Đặc Nhiệm (CT)",
                    count = setup.ctBots,
                    accent = CtPoliceBlue,
                    onChange = { n -> onUpdateSetup { it.copy(ctBots = n.coerceIn(0, 7)) } }
                )
                BotCounterControl(
                    modifier = Modifier.weight(1f),
                    label = "Bot Khủng Bố (T)",
                    count = setup.terroristBots,
                    accent = TerroristCrimson,
                    onChange = { n -> onUpdateSetup { it.copy(terroristBots = n.coerceIn(0, 7)) } }
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ĐỘ KHÓ BOT", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        DifficultyChipsRow(setup = setup, onUpdateSetup = onUpdateSetup)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("TIỀN KHỞI ĐẦU", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        StartingCashChipsRow(setup = setup, onUpdateSetup = onUpdateSetup)
                    }
                }
            } else {
                Text("ĐỘ KHÓ BOT", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                DifficultyChipsRow(setup = setup, onUpdateSetup = onUpdateSetup)
                Text("TIỀN KHỞI ĐẦU", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                StartingCashChipsRow(setup = setup, onUpdateSetup = onUpdateSetup)
            }
        }
    }
}

@Composable
private fun DifficultyChipsRow(
    setup: MatchSetupConfig,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BotDifficulty.entries.forEach { diff ->
            val active = setup.difficulty == diff
            FilterChip(
                selected = active,
                onClick = { onUpdateSetup { it.copy(difficulty = diff) } },
                label = { Text(diff.labelVi, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = HlAmberGold.copy(alpha = 0.22f),
                    selectedLabelColor = HlAmberGold
                )
            )
        }
    }
}

@Composable
private fun StartingCashChipsRow(
    setup: MatchSetupConfig,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(800, 1600, 16000).forEach { cash ->
            val active = setup.startingMoney == cash
            FilterChip(
                selected = active,
                onClick = { onUpdateSetup { it.copy(startingMoney = cash) } },
                label = {
                    Text(
                        text = "$$cash",
                        color = if (active) CsHudGreen else TextSecondary,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CsHudGreen.copy(alpha = 0.20f)
                )
            )
        }
    }
}

@Composable
private fun WizardBottomBar(
    currentStep: Int,
    setup: MatchSetupConfig,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onStartMatch: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (currentStep > 0) {
            OutlinedButton(
                onClick = onPrev,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("wizard_prev_btn"),
                border = BorderStroke(1.5.dp, TacticalSurfaceBorder),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quay Lại", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Text(
                text = "Bước 1/4 • Đã chọn: ${setup.map.title}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.width(12.dp))

        if (currentStep < WizardStepLabels.lastIndex) {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .height(48.dp)
                    .widthIn(min = 160.dp)
                    .testTag("wizard_next_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HlAmberGold,
                    contentColor = TacticalBackground
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 18.dp)
            ) {
                Text("Tiếp Theo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        } else {
            Button(
                onClick = onStartMatch,
                modifier = Modifier
                    .height(50.dp)
                    .widthIn(min = 210.dp)
                    .testTag("start_match_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HlAmberGold,
                    contentColor = TacticalBackground
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text("VÀO TRẬN (PLAY)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun MapCard(
    modifier: Modifier,
    map: GameMap,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) TacticalSurfaceElevated else TacticalSurface
        ),
        border = BorderStroke(2.dp, if (selected) HlAmberGold else TacticalSurfaceBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
            ) {
                when (map) {
                    GameMap.CS_ITALY -> {
                        Image(
                            painter = painterResource(id = R.drawable.img_map_italy),
                            contentDescription = "cs_italy preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    GameMap.DE_DUST2 -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                Brush.verticalGradient(listOf(Color(0xFF4D79A8), Color(0xFFD6B47B), Color(0xFFB58C52)))
                            )
                            drawRect(Color(0xFFC29A61), Offset(0f, size.height * 0.36f), Size(size.width * 0.34f, size.height * 0.64f))
                            drawRect(Color(0xFFB4874C), Offset(size.width * 0.64f, size.height * 0.28f), Size(size.width * 0.36f, size.height * 0.72f))
                            drawRect(Color(0xFF5D422A), Offset(size.width * 0.38f, size.height * 0.44f), Size(size.width * 0.11f, size.height * 0.42f))
                            drawRect(Color(0xFF5D422A), Offset(size.width * 0.51f, size.height * 0.44f), Size(size.width * 0.11f, size.height * 0.42f))
                            drawRect(Color(0xFF8B6135), Offset(size.width * 0.70f, size.height * 0.58f), Size(size.width * 0.18f, size.height * 0.32f))
                        }
                    }
                    GameMap.CS_ASSAULT -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                Brush.verticalGradient(listOf(Color(0xFF1A222D), Color(0xFF28303A), Color(0xFF171A20)))
                            )
                            drawRect(Color(0xFF6B3228), Offset(size.width * 0.12f, size.height * 0.18f), Size(size.width * 0.76f, size.height * 0.72f))
                            drawRect(Color(0xFF3E4A56), Offset(size.width * 0.34f, size.height * 0.36f), Size(size.width * 0.32f, size.height * 0.54f))
                            for (i in 1..4) {
                                val ly = size.height * (0.36f + i * 0.10f)
                                drawLine(Color(0xFF232B34), Offset(size.width * 0.34f, ly), Offset(size.width * 0.66f, ly), strokeWidth = 2f)
                            }
                            drawRect(Color(0xFF9EAAB8), Offset(0f, size.height * 0.28f), Size(size.width, size.height * 0.06f))
                        }
                    }
                    GameMap.FY_ICEWORLD -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                Brush.verticalGradient(listOf(Color(0xFF1A3C5E), Color(0xFF59B6E0), Color(0xFF9EE4FA)))
                            )
                            drawRect(Color(0xCC5BC4EC), Offset(size.width * 0.14f, size.height * 0.24f), Size(size.width * 0.18f, size.height * 0.56f))
                            drawRect(Color(0xCC7DD9F8), Offset(size.width * 0.41f, size.height * 0.32f), Size(size.width * 0.18f, size.height * 0.48f))
                            drawRect(Color(0xCC5BC4EC), Offset(size.width * 0.68f, size.height * 0.24f), Size(size.width * 0.18f, size.height * 0.56f))
                        }
                    }
                    GameMap.DM_CROSSFIRE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF1F2630), Color(0xFF3A2D22), Color(0xFF161B22))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = HlAmberGold, modifier = Modifier.size(22.dp))
                                Text("BUNKER ARENA", style = MaterialTheme.typography.labelLarge, color = HlAmberGold)
                            }
                        }
                    }
                    GameMap.CS_MANSION -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                Brush.verticalGradient(listOf(Color(0xFF172742), Color(0xFF3B4F6B), Color(0xFF282E38)))
                            )
                            // Estate roof & main 2-story mansion facade
                            drawRect(Color(0xFF8C3E2B), Offset(size.width * 0.14f, size.height * 0.22f), Size(size.width * 0.72f, size.height * 0.10f))
                            drawRect(Color(0xFFD5C4A1), Offset(size.width * 0.18f, size.height * 0.32f), Size(size.width * 0.64f, size.height * 0.56f))
                            // Center arched gate & upstairs balcony windows
                            drawRect(Color(0xFF3A2B22), Offset(size.width * 0.43f, size.height * 0.54f), Size(size.width * 0.14f, size.height * 0.34f))
                            drawRect(Color(0xFFFFC15E), Offset(size.width * 0.26f, size.height * 0.40f), Size(size.width * 0.08f, size.height * 0.14f))
                            drawRect(Color(0xFFFFC15E), Offset(size.width * 0.46f, size.height * 0.37f), Size(size.width * 0.08f, size.height * 0.12f))
                            drawRect(Color(0xFFFFC15E), Offset(size.width * 0.66f, size.height * 0.40f), Size(size.width * 0.08f, size.height * 0.14f))
                            // Underground sewer tunnel arch accent below ground
                            drawRect(Color(0xFF14181F), Offset(0f, size.height * 0.84f), Size(size.width, size.height * 0.16f))
                            drawRect(Color(0xFF3FA9F5), Offset(size.width * 0.20f, size.height * 0.89f), Size(size.width * 0.60f, size.height * 0.05f))
                        }
                    }
                }
                Surface(
                    color = Color(0xCC090C12),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = if (map.defaultMode == GameMode.DEATHMATCH) "DM" else "CLASSIC",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (map.defaultMode == GameMode.DEATHMATCH) CsHudGreen else HlAmberGold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Đã chọn",
                        tint = HlAmberGold,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = map.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) HlAmberGold else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = map.subtitleVi,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BotCounterControl(
    modifier: Modifier,
    label: String,
    count: Int,
    accent: Color,
    onChange: (Int) -> Unit
) {
    Surface(
        modifier = modifier,
        color = TacticalSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
                Text("$count Bot", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onChange(count - 1) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = "Giảm bot", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { onChange(count + 1) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Tăng bot", tint = accent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
