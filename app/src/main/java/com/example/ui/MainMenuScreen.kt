package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.game.model.BotDifficulty
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.game.model.TouchHudConfig
import com.example.ui.theme.CtPoliceBlue
import com.example.ui.theme.TerroristCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private enum class MenuDialogTab(val label: String, val icon: ImageVector) {
    MAP_MODE("Bản Đồ", Icons.Default.Map),
    TEAM_BOTS("Phe & Bot", Icons.Default.Groups),
    OPTIONS("Tùy Chọn", Icons.Default.Settings)
}

@Composable
fun MainMenuScreen(
    setup: MatchSetupConfig,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit,
    onStartMatch: () -> Unit,
    onOpenTouchCustomizer: () -> Unit,
    onOpenSettings: () -> Unit = onOpenTouchCustomizer,
    onOpenWifiMultiplayer: () -> Unit = {},
    touchConfig: TouchHudConfig = TouchHudConfig(),
    onUpdateTouchConfig: (TouchHudConfig) -> Unit = {}
) {
    var activeTab by rememberSaveable { mutableStateOf(MenuDialogTab.MAP_MODE) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed PC-style hero backdrop with dark vignette & subtle CRT scanlines
        Image(
            painter = painterResource(id = R.drawable.img_menu_hero),
            contentDescription = "Strike 1.1 hero background",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.68f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.90f),
                            Color.Black.copy(alpha = 0.62f),
                            Color(0xFF0D0F0D).copy(alpha = 0.82f)
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            var y = 0f
            val scanColor = Color.Black.copy(alpha = 0.18f)
            while (y < size.height) {
                drawRect(color = scanColor, topLeft = Offset(0f, y), size = Size(size.width, 1.5f))
                y += 4f
            }
        }

        // Foreground Menu Shell respecting cutouts / gesture bars
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LeftCommandRail(
                activeTab = activeTab,
                onNewMatch = {
                    if (activeTab == MenuDialogTab.OPTIONS) {
                        activeTab = MenuDialogTab.MAP_MODE
                    } else {
                        onStartMatch()
                    }
                },
                onOpenWifi = onOpenWifiMultiplayer,
                onOpenTouchCustomizer = onOpenTouchCustomizer,
                onOpenOptions = { activeTab = MenuDialogTab.OPTIONS }
            )

            ClassicDialogWindow(
                modifier = Modifier.weight(1f),
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
                setup = setup,
                onUpdateSetup = onUpdateSetup,
                touchConfig = touchConfig,
                onUpdateTouchConfig = onUpdateTouchConfig,
                onStartMatch = onStartMatch
            )
        }
    }
}

@Composable
private fun LeftCommandRail(
    activeTab: MenuDialogTab,
    onNewMatch: () -> Unit,
    onOpenWifi: () -> Unit,
    onOpenTouchCustomizer: () -> Unit,
    onOpenOptions: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(220.dp)
            .fillMaxHeight(),
        color = Color.Black.copy(alpha = 0.44f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, ClassicMenuPalette.BorderLight.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.85f))
                        .border(1.5.dp, ClassicMenuPalette.AccentAmber.copy(alpha = 0.85f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "λ",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = ClassicMenuPalette.AccentAmber
                    )
                }
                Column {
                    Text(
                        text = "STRIKE 1.1",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp,
                        color = ClassicMenuPalette.AccentAmber,
                        maxLines = 1
                    )
                    Text(
                        text = "CLASSIC PC EDITION",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(color = ClassicMenuPalette.BorderLight)

            ClassicRailButton(
                title = "VÀO TRẬN MỚI",
                subtitle = "Create Server / Bot",
                icon = Icons.Default.PlayArrow,
                isActive = activeTab != MenuDialogTab.OPTIONS,
                accent = ClassicMenuPalette.AccentAmber,
                tag = "rail_new_match_btn",
                onClick = onNewMatch
            )
            ClassicRailButton(
                title = "TÌM PHÒNG LAN",
                subtitle = "Find Servers (Android ↔ iOS)",
                icon = Icons.Default.Wifi,
                isActive = false,
                accent = ClassicMenuPalette.HudGreen,
                tag = "open_wifi_multiplayer_btn",
                onClick = onOpenWifi
            )
            ClassicRailButton(
                title = "TÙY CHỈNH PHÍM",
                subtitle = "Touch HUD Layout",
                icon = Icons.Default.Tune,
                isActive = false,
                accent = CtPoliceBlue,
                tag = "open_touch_customizer_button",
                onClick = onOpenTouchCustomizer
            )
            ClassicRailButton(
                title = "CÀI ĐẶT GAME",
                subtitle = "Options & Update Info",
                icon = Icons.Default.Settings,
                isActive = activeTab == MenuDialogTab.OPTIONS,
                accent = ClassicMenuPalette.AccentAmberSoft,
                tag = "open_settings_button",
                onClick = onOpenOptions
            )

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(color = ClassicMenuPalette.BorderLight.copy(alpha = 0.6f))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ClassicMenuPalette.HudGreen)
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
                Text(
                    text = "Hỗ trợ cài đè giữ dữ liệu",
                    fontSize = 9.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ClassicRailButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isActive: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick),
        color = if (isActive) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.03f),
        border = BorderStroke(1.dp, if (isActive) accent.copy(alpha = 0.55f) else Color.Transparent),
        shape = RoundedCornerShape(3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .background(if (isActive) accent else Color.Transparent)
            )
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isActive) accent else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp,
                    color = if (isActive) accent else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ClassicDialogWindow(
    modifier: Modifier,
    activeTab: MenuDialogTab,
    onSelectTab: (MenuDialogTab) -> Unit,
    setup: MatchSetupConfig,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit,
    touchConfig: TouchHudConfig,
    onUpdateTouchConfig: (TouchHudConfig) -> Unit,
    onStartMatch: () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        color = ClassicMenuPalette.PanelBg,
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.2.dp, ClassicMenuPalette.BorderLight)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Window Header + Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClassicMenuPalette.PanelHeader)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = null,
                    tint = ClassicMenuPalette.AccentAmber,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (activeTab == MenuDialogTab.OPTIONS) "OPTIONS — CÀI ĐẶT" else "CREATE SERVER — THIẾT LẬP TRẬN ĐẤU",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MenuDialogTab.entries.forEachIndexed { idx, tab ->
                        val selected = tab == activeTab
                        Surface(
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("wizard_step_pill_$idx")
                                .clip(RoundedCornerShape(3.dp))
                                .clickable { onSelectTab(tab) },
                            color = if (selected) ClassicMenuPalette.PanelBg else Color.Black.copy(alpha = 0.32f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) ClassicMenuPalette.AccentAmber.copy(alpha = 0.85f) else ClassicMenuPalette.BorderLight.copy(alpha = 0.4f)
                            ),
                            shape = RoundedCornerShape(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) ClassicMenuPalette.AccentAmber else TextSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) ClassicMenuPalette.AccentAmber else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ClassicMenuPalette.BorderLight)

            // Active Tab Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(10.dp)
            ) {
                when (activeTab) {
                    MenuDialogTab.MAP_MODE -> MapAndModeTab(setup = setup, onUpdateSetup = onUpdateSetup)
                    MenuDialogTab.TEAM_BOTS -> TeamAndBotsTab(setup = setup, onUpdateSetup = onUpdateSetup)
                    MenuDialogTab.OPTIONS -> OptionsTab(touchConfig = touchConfig, onUpdateTouchConfig = onUpdateTouchConfig)
                }
            }

            HorizontalDivider(color = ClassicMenuPalette.BorderLight.copy(alpha = 0.7f))

            // Footer Bar with Live Briefing & Start Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ClassicMenuPalette.PanelHeader)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (setup.playerTeam == Team.COUNTER_TERRORIST) CtPoliceBlue else TerroristCrimson)
                )
                val modeShort = if (setup.mode == GameMode.CLASSIC_RESCUE) "Classic" else "DM"
                Text(
                    text = "${setup.map.title}  •  $modeShort  •  ${setup.playerTeam.shortCode}  •  CT:${setup.ctBots} / T:${setup.terroristBots}  •  $${setup.startingMoney}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("start_match_button")
                        .clip(RoundedCornerShape(3.dp))
                        .clickable(onClick = onStartMatch),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(3.dp),
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(ClassicMenuPalette.AccentAmberSoft, ClassicMenuPalette.AccentAmber)
                                )
                            )
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "BẮT ĐẦU (START)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            color = Color.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapAndModeTab(
    setup: MatchSetupConfig,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: Scrollable Map List Table
        Column(
            modifier = Modifier
                .widthIn(max = 215.dp)
                .fillMaxHeight()
                .weight(0.42f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "DANH SÁCH BẢN ĐỒ (${GameMap.entries.size})",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = ClassicMenuPalette.AccentAmberSoft
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ClassicMenuPalette.FieldBg, RoundedCornerShape(3.dp))
                    .border(1.dp, ClassicMenuPalette.BorderDark, RoundedCornerShape(3.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                GameMap.entries.forEach { map ->
                    val selected = setup.map == map
                    val isDm = map.defaultMode == GameMode.DEATHMATCH
                    val badgeColor = if (isDm) ClassicMenuPalette.HudGreen else ClassicMenuPalette.AccentAmber
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_card_${map.mapId}")
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) ClassicMenuPalette.RowSelected else Color.White.copy(alpha = 0.02f))
                            .border(1.dp, if (selected) ClassicMenuPalette.AccentAmber.copy(alpha = 0.8f) else Color.Transparent, RoundedCornerShape(2.dp))
                            .clickable { onUpdateSetup { it.copy(map = map, mode = map.defaultMode) } }
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = map.title,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = if (selected) ClassicMenuPalette.AccentAmber else TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Text(
                            text = if (isDm) "DM" else "CS",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = badgeColor,
                            modifier = Modifier
                                .background(badgeColor.copy(alpha = 0.2f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Right: Selected Map Preview + Mode Switcher
        Column(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .border(1.dp, ClassicMenuPalette.BorderLight, RoundedCornerShape(3.dp))
            ) {
                MenuMapPreviewView(map = setup.map, modifier = Modifier.fillMaxSize())
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = setup.map.title.uppercase(Locale.ROOT),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = ClassicMenuPalette.AccentAmber,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (setup.map.defaultMode == GameMode.DEATHMATCH) "GỢI Ý: DEATHMATCH" else "GỢI Ý: CLASSIC 1.0",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimary
                    )
                }
            }

            Text(
                text = setup.map.subtitleVi,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "CHẾ ĐỘ CHƠI",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = ClassicMenuPalette.AccentAmberSoft
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameMode.entries.forEach { mode ->
                    val selected = setup.mode == mode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_card_${mode.name}")
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (selected) ClassicMenuPalette.RowSelected else ClassicMenuPalette.FieldBg)
                            .border(
                                1.dp,
                                if (selected) ClassicMenuPalette.AccentAmber else ClassicMenuPalette.BorderLight.copy(alpha = 0.5f),
                                RoundedCornerShape(3.dp)
                            )
                            .clickable { onUpdateSetup { it.copy(mode = mode) } }
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (mode == GameMode.CLASSIC_RESCUE) "CỔ ĐIỂN 1.0" else "DEATHMATCH",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) ClassicMenuPalette.AccentAmber else TextPrimary
                        )
                        Text(
                            text = if (mode == GameMode.CLASSIC_RESCUE) "Round & Mua súng" else "Hồi sinh liên tục",
                            fontSize = 9.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamAndBotsTab(
    setup: MatchSetupConfig,
    onUpdateSetup: ((MatchSetupConfig) -> MatchSetupConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TeamPortraitCard(
                modifier = Modifier.weight(1f),
                title = "ĐẶC NHIỆM (CT)",
                team = Team.COUNTER_TERRORIST,
                imageRes = R.drawable.img_faction_ct_1797014728040,
                accent = CtPoliceBlue,
                weaponLine = "M4A1 • USP .45",
                selected = setup.playerTeam == Team.COUNTER_TERRORIST,
                tag = "team_card_ct",
                onClick = { onUpdateSetup { it.copy(playerTeam = Team.COUNTER_TERRORIST) } }
            )
            TeamPortraitCard(
                modifier = Modifier.weight(1f),
                title = "KHỦNG BỐ (T)",
                team = Team.TERRORIST,
                imageRes = R.drawable.img_faction_terrorist_1797014728159,
                accent = TerroristCrimson,
                weaponLine = "AK-47 • Glock-18",
                selected = setup.playerTeam == Team.TERRORIST,
                tag = "team_card_t",
                onClick = { onUpdateSetup { it.copy(playerTeam = Team.TERRORIST) } }
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CompactStepperBox(
                modifier = Modifier.weight(1f),
                label = "BOT CT",
                value = setup.ctBots,
                accent = CtPoliceBlue,
                onDelta = { d -> onUpdateSetup { it.copy(ctBots = (it.ctBots + d).coerceIn(0, 8)) } }
            )
            CompactStepperBox(
                modifier = Modifier.weight(1f),
                label = "BOT T",
                value = setup.terroristBots,
                accent = TerroristCrimson,
                onDelta = { d -> onUpdateSetup { it.copy(terroristBots = (it.terroristBots + d).coerceIn(0, 8)) } }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "ĐỘ KHÓ BOT",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = ClassicMenuPalette.AccentAmberSoft
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BotDifficulty.entries.forEach { diff ->
                    val active = setup.difficulty == diff
                    OptionChoiceChip(
                        modifier = Modifier.weight(1f),
                        label = diff.labelVi,
                        active = active,
                        accent = ClassicMenuPalette.AccentAmber,
                        onClick = { onUpdateSetup { it.copy(difficulty = diff) } }
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "TIỀN KHỞI ĐẦU",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = ClassicMenuPalette.AccentAmberSoft
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(800, 1600, 16000).forEach { cash ->
                        OptionChoiceChip(
                            modifier = Modifier.weight(1f),
                            label = "$$cash",
                            active = setup.startingMoney == cash,
                            accent = ClassicMenuPalette.HudGreen,
                            mono = true,
                            onClick = { onUpdateSetup { it.copy(startingMoney = cash) } }
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val isClassic = setup.mode == GameMode.CLASSIC_RESCUE
                Text(
                    text = if (isClassic) "SỐ VÒNG ĐẤU" else "GIỚI HẠN FRAG",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = ClassicMenuPalette.AccentAmberSoft
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (isClassic) {
                        listOf(7, 15, 25).forEach { r ->
                            OptionChoiceChip(
                                modifier = Modifier.weight(1f),
                                label = "$r",
                                active = setup.maxRounds == r,
                                accent = ClassicMenuPalette.AccentAmber,
                                mono = true,
                                onClick = { onUpdateSetup { it.copy(maxRounds = r) } }
                            )
                        }
                    } else {
                        listOf(20, 30, 50).forEach { f ->
                            OptionChoiceChip(
                                modifier = Modifier.weight(1f),
                                label = "$f",
                                active = setup.fragLimit == f,
                                accent = ClassicMenuPalette.AccentAmber,
                                mono = true,
                                onClick = { onUpdateSetup { it.copy(fragLimit = f) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamPortraitCard(
    modifier: Modifier,
    title: String,
    team: Team,
    imageRes: Int,
    accent: Color,
    weaponLine: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .testTag(tag)
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else ClassicMenuPalette.FieldBg)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else ClassicMenuPalette.BorderLight.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 56.dp, height = 72.dp)
                .clip(RoundedCornerShape(3.dp))
                .border(1.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = if (selected) accent else TextPrimary,
                maxLines = 1
            )
            Text(
                text = team.squadSubtitleVi,
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 2
            )
            Text(
                text = weaponLine,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactStepperBox(
    modifier: Modifier,
    label: String,
    value: Int,
    accent: Color,
    onDelta: (Int) -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(ClassicMenuPalette.FieldBg)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = accent
            )
            Text(
                text = "$value Bot",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { onDelta(-1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Giảm bot", tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .clickable { onDelta(1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tăng bot", tint = accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun OptionChoiceChip(
    modifier: Modifier,
    label: String,
    active: Boolean,
    accent: Color,
    mono: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else ClassicMenuPalette.FieldBg)
            .border(1.dp, if (active) accent else ClassicMenuPalette.BorderLight.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = if (active) accent else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun OptionsTab(
    touchConfig: TouchHudConfig,
    onUpdateTouchConfig: (TouchHudConfig) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ClassicMenuPalette.FieldBg, RoundedCornerShape(3.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Độ nhạy xoay:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(
                text = String.format(Locale.US, "%.1fx", touchConfig.lookSensitivity),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = ClassicMenuPalette.AccentAmber
            )
            Slider(
                value = touchConfig.lookSensitivity,
                onValueChange = { onUpdateTouchConfig(touchConfig.copy(lookSensitivity = it)) },
                valueRange = 0.4f..2.2f,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = ClassicMenuPalette.AccentAmber,
                    activeTrackColor = ClassicMenuPalette.AccentAmber
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ClassicMenuPalette.FieldBg, RoundedCornerShape(3.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OptionSwitchRow(
                modifier = Modifier.weight(1f),
                label = "Hỗ trợ khóa mục tiêu",
                checked = touchConfig.autoAimLock,
                onCheckedChange = { onUpdateTouchConfig(touchConfig.copy(autoAimLock = it)) }
            )
            OptionSwitchRow(
                modifier = Modifier.weight(1f),
                label = "Âm thanh hiệu ứng",
                checked = touchConfig.soundEnabled,
                onCheckedChange = { onUpdateTouchConfig(touchConfig.copy(soundEnabled = it)) }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ClassicMenuPalette.FieldBg, RoundedCornerShape(3.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OptionSwitchRow(
                modifier = Modifier.weight(1f),
                label = "Hiển thị FPS",
                checked = touchConfig.showFps,
                onCheckedChange = { onUpdateTouchConfig(touchConfig.copy(showFps = it)) }
            )
            OptionSwitchRow(
                modifier = Modifier.weight(1f),
                label = "Chế độ tay trái",
                checked = touchConfig.leftHandedMode,
                onCheckedChange = { onUpdateTouchConfig(touchConfig.copy(leftHandedMode = it)) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ClassicMenuPalette.FieldBg, RoundedCornerShape(3.dp))
                .border(1.dp, ClassicMenuPalette.HudGreen.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "THÔNG TIN BẢN CẬP NHẬT (IN-PLACE UPDATE)",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = ClassicMenuPalette.HudGreen
            )
            Text(
                text = "Phiên bản: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = TextPrimary
            )
            Text(
                text = "Package ID cố định: ${BuildConfig.APPLICATION_ID}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = TextSecondary
            )
            Text(
                text = "Cài bản APK mới cùng chữ ký debug keystore cố định sẽ tự động cập nhật đè lên bản cũ và giữ nguyên nút bấm, cài đặt.",
                fontSize = 9.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun OptionSwitchRow(
    modifier: Modifier,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = ClassicMenuPalette.HudGreen
            )
        )
    }
}
