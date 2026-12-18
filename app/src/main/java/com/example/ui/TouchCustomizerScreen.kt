package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.model.HudControlId
import com.example.game.model.TouchHudConfig
import com.example.ui.theme.CsHudGreen
import com.example.ui.theme.CtPoliceBlue
import com.example.ui.theme.HlAmberGold
import com.example.ui.theme.TacticalBackground
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBorder
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun TouchCustomizerScreen(
    config: TouchHudConfig,
    initialShowSettings: Boolean = false,
    onSaveConfig: (TouchHudConfig) -> Unit,
    onResetDefault: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var draft by remember(config) { mutableStateOf(config) }
    var selectedId by remember { mutableStateOf(HudControlId.FIRE_RIGHT) }
    var showGameplaySettings by remember(initialShowSettings) { mutableStateOf(initialShowSettings) }

    val selectedPlacement = draft.get(selectedId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF141B24), Color(0xFF0C1016))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("customizer_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = TextPrimary)
                }
                Column {
                    Text(
                        if (showGameplaySettings) "CÀI ĐẶT & ĐỘ NHẠY" else "TÙY CHỈNH BẢNG ĐIỀU KHIỂN CẢM ỨNG",
                        style = MaterialTheme.typography.titleMedium,
                        color = HlAmberGold
                    )
                    Text(
                        if (showGameplaySettings) "Tạo bởi: hoiclub • Liên hệ: hoiclub@gmail.com" else "Kéo thả nút bất kỳ để di chuyển vị trí",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showGameplaySettings = !showGameplaySettings },
                    border = BorderStroke(1.dp, CtPoliceBlue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("settings_tab_btn")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = CtPoliceBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showGameplaySettings) "Vị Trí Nút" else "Cài Đặt & Độ Nhạy", color = CtPoliceBlue)
                }

                OutlinedButton(
                    onClick = {
                        draft = TouchHudConfig()
                        onResetDefault()
                    },
                    border = BorderStroke(1.dp, TacticalSurfaceBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                }

                Button(
                    onClick = {
                        onSaveConfig(draft)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CsHudGreen, contentColor = TacticalBackground),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("save_touch_config_btn")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("LƯU")
                }
            }
        }

        if (!showGameplaySettings) {
            // Interactive Canvas Area for Touch Button Placement
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 52.dp, bottom = 104.dp, start = 8.dp, end = 8.dp)
                    .border(1.dp, TacticalSurfaceBorder, RoundedCornerShape(12.dp))
            ) {
                val density = LocalDensity.current
                val wPx = with(density) { maxWidth.toPx() }
                val hPx = with(density) { maxHeight.toPx() }

                // Crosshair guide in center
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(14.dp)
                        .border(1.5.dp, CsHudGreen.copy(alpha = 0.6f), CircleShape)
                )

                HudControlId.entries.forEach { id ->
                    val p = draft.get(id)
                    val isSelected = selectedId == id
                    val baseDp = when (id) {
                        HudControlId.JOYSTICK -> 108.dp
                        HudControlId.FIRE_RIGHT -> 76.dp
                        HudControlId.WEAPON_BAR -> 160.dp
                        else -> 54.dp
                    }
                    val sizeDp = baseDp * p.scale
                    val heightDp = if (id == HudControlId.WEAPON_BAR) 44.dp * p.scale else sizeDp
                    val wButtonPx = with(density) { sizeDp.toPx() }
                    val hButtonPx = with(density) { heightDp.toPx() }

                    val cx = (p.xFraction * wPx - wButtonPx * 0.5f).roundToInt()
                    val cy = (p.yFraction * hPx - hButtonPx * 0.5f).roundToInt()

                    Surface(
                        modifier = Modifier
                            .offset { IntOffset(cx, cy) }
                            .size(width = sizeDp, height = heightDp)
                            .alpha(if (p.visible) p.opacity else 0.25f)
                            .pointerInput(id, wPx, hPx) {
                                detectDragGestures(
                                    onDragStart = { selectedId = id },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val cur = draft.get(id)
                                        val nx = (cur.xFraction + dragAmount.x / wPx).coerceIn(0.05f, 0.95f)
                                        val ny = (cur.yFraction + dragAmount.y / hPx).coerceIn(0.06f, 0.94f)
                                        val updated = draft.placements.toMutableMap()
                                        updated[id] = cur.copy(xFraction = nx, yFraction = ny)
                                        draft = draft.copy(placements = updated)
                                    }
                                )
                            }
                            .clickable { selectedId = id },
                        color = if (isSelected) HlAmberGold.copy(alpha = 0.28f) else TacticalSurfaceElevated.copy(alpha = 0.8f),
                        border = BorderStroke(
                            if (isSelected) 2.5.dp else 1.2.dp,
                            if (isSelected) HlAmberGold else CtPoliceBlue.copy(alpha = 0.7f)
                        ),
                        shape = if (id == HudControlId.WEAPON_BAR) RoundedCornerShape(10.dp) else CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                            Text(
                                text = id.labelVi.substringBefore(" ("),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) HlAmberGold else TextPrimary,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Bottom Floating Button Inspector Sheet
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(8.dp),
                color = TacticalSurface,
                border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Đang chọn: ${selectedId.labelVi}",
                            style = MaterialTheme.typography.titleMedium,
                            color = HlAmberGold
                        )
                        if (selectedId.canHide) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Hiển thị", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Spacer(Modifier.width(6.dp))
                                Switch(
                                    checked = selectedPlacement.visible,
                                    onCheckedChange = { vis ->
                                        val updated = draft.placements.toMutableMap()
                                        updated[selectedId] = selectedPlacement.copy(visible = vis)
                                        draft = draft.copy(placements = updated)
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Kích thước: ${(selectedPlacement.scale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                            Slider(
                                value = selectedPlacement.scale,
                                onValueChange = { s ->
                                    val updated = draft.placements.toMutableMap()
                                    updated[selectedId] = selectedPlacement.copy(scale = s)
                                    draft = draft.copy(placements = updated)
                                },
                                valueRange = 0.6f..1.6f,
                                colors = SliderDefaults.colors(thumbColor = HlAmberGold, activeTrackColor = HlAmberGold)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Độ mờ: ${(selectedPlacement.opacity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                            Slider(
                                value = selectedPlacement.opacity,
                                onValueChange = { a ->
                                    val updated = draft.placements.toMutableMap()
                                    updated[selectedId] = selectedPlacement.copy(opacity = a)
                                    draft = draft.copy(placements = updated)
                                },
                                valueRange = 0.25f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = CtPoliceBlue, activeTrackColor = CtPoliceBlue)
                            )
                        }
                    }
                }
            }
        } else {
            // Spacious Gameplay Settings & Creator Information View
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 54.dp, bottom = 10.dp, start = 14.dp, end = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    color = TacticalSurface,
                    border = BorderStroke(1.2.dp, HlAmberGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Độ nhạy xoay camera: ${String.format("%.1fx", draft.lookSensitivity)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HlAmberGold
                                )
                                Slider(
                                    value = draft.lookSensitivity,
                                    onValueChange = { draft = draft.copy(lookSensitivity = it) },
                                    valueRange = 0.3f..2.5f,
                                    colors = SliderDefaults.colors(thumbColor = HlAmberGold, activeTrackColor = HlAmberGold)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Âm lượng SFX: ${(draft.masterVolume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CtPoliceBlue
                                )
                                Slider(
                                    value = draft.masterVolume,
                                    onValueChange = { draft = draft.copy(masterVolume = it, soundEnabled = it > 0.01f) },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = CtPoliceBlue, activeTrackColor = CtPoliceBlue)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ToggleRow("Tâm tự động (PUBG)", draft.autoAimLock) { draft = draft.copy(autoAimLock = it) }
                            ToggleRow("Tự động bắn", draft.autoFire) { draft = draft.copy(autoFire = it) }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ToggleRow("Hỗ trợ ngắm nhẹ", draft.aimAssist) { draft = draft.copy(aimAssist = it) }
                            ToggleRow("Hiện FPS", draft.showFps) { draft = draft.copy(showFps = it) }
                        }

                        // Creator & Contact Information Section
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_creator_info_card"),
                            color = TacticalSurfaceElevated,
                            border = BorderStroke(1.dp, TacticalSurfaceBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = HlAmberGold, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Tạo bởi: hoiclub",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = HlAmberGold
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = CtPoliceBlue, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Liên hệ: hoiclub@gmail.com",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        Spacer(Modifier.width(4.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
