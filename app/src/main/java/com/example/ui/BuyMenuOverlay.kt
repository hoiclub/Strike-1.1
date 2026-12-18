package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.engine.HudSnapshot
import com.example.game.model.GameMode
import com.example.game.model.WeaponCategory
import com.example.game.model.WeaponType
import com.example.ui.theme.CsHudGreen
import com.example.ui.theme.CtPoliceBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HlAmberGold
import com.example.ui.theme.TacticalBackground
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBorder
import com.example.ui.theme.TacticalSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BuyMenuOverlay(
    hud: HudSnapshot,
    onBuyWeapon: (WeaponType) -> Unit,
    onBuyKevlar: (Boolean) -> Unit,
    onBuyAmmo: (Boolean) -> Unit,
    onAutoBuy: () -> Unit,
    onReBuy: () -> Unit,
    onClose: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(WeaponCategory.RIFLE) }
    val isDm = hud.mode == GameMode.DEATHMATCH
    val canBuy = hud.inBuyZone

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8080B10))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.92f),
            color = TacticalSurface,
            border = BorderStroke(1.5.dp, HlAmberGold.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SHOP MUA SÚNG (CS 1.0 BUY MENU)",
                            style = MaterialTheme.typography.titleLarge,
                            color = HlAmberGold
                        )
                        Text(
                            text = if (canBuy) {
                                if (isDm) "Deathmatch: Mở khóa toàn bộ vũ khí!" else "Còn ${hud.buyTimeLeftSec}s mua súng trong vùng Buy Zone"
                            } else {
                                "Ngoài vùng Buy Zone hoặc đã hết giờ mua súng!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (canBuy) TextSecondary else DangerRed
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "$${hud.money}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CsHudGreen
                        )
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_buy_menu")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Đóng Buy Menu", tint = TextPrimary)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Quick CS 1.0 Action Bar (F1 Re-buy, F2 Auto-buy, Ammo 6 & 7)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onAutoBuy(); onClose() },
                        enabled = canBuy,
                        colors = ButtonDefaults.buttonColors(containerColor = HlAmberGold, contentColor = TacticalBackground),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("auto_buy_btn")
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("[F2] Tự Mua (Auto)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onReBuy(); onClose() },
                        enabled = canBuy,
                        border = BorderStroke(1.dp, CtPoliceBlue),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = CtPoliceBlue)
                        Spacer(Modifier.width(4.dp))
                        Text("[F1] Mua Lại", color = CtPoliceBlue)
                    }
                    OutlinedButton(
                        onClick = { onBuyAmmo(true) },
                        enabled = canBuy && hud.hasPrimary,
                        border = BorderStroke(1.dp, CsHudGreen.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("6. Đạn Chính ($${hud.primaryType?.ammoPrice ?: 60})", color = CsHudGreen)
                    }
                    OutlinedButton(
                        onClick = { onBuyAmmo(false) },
                        enabled = canBuy && hud.hasSecondary,
                        border = BorderStroke(1.dp, CsHudGreen.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("7. Đạn Phụ ($${hud.secondaryType?.ammoPrice ?: 25})", color = CsHudGreen)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Category Tabs (1..5, 8)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeaponCategory.entries.forEach { cat ->
                        val active = selectedCategory == cat
                        FilterChip(
                            selected = active,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    cat.labelVi,
                                    color = if (active) TacticalBackground else TextPrimary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HlAmberGold,
                                containerColor = TacticalSurfaceElevated
                            ),
                            modifier = Modifier.testTag("buy_cat_${cat.name}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Weapons Grid or Equipment Panel
                if (selectedCategory == WeaponCategory.EQUIPMENT) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EquipmentBuyRow(
                            kind = EquipmentIconKind.KEVLAR,
                            title = "Kevlar Vest (Áo Giáp 100 AP)",
                            subtitle = "Giảm sát thương vào thân",
                            price = 650,
                            enabled = canBuy && hud.money >= 650 && hud.armor < 100,
                            tag = "buy_equipment_kevlar",
                            onClick = { onBuyKevlar(false) }
                        )
                        EquipmentBuyRow(
                            kind = EquipmentIconKind.KEVLAR_HELMET,
                            title = "Kevlar + Helmet (Giáp & Mũ Chống Headshot)",
                            subtitle = "Bảo vệ toàn diện thân & đầu",
                            price = 1000,
                            enabled = canBuy && hud.money >= 1000 && (!hud.hasHelmet || hud.armor < 100),
                            tag = "buy_equipment_helmet",
                            onClick = { onBuyKevlar(true) }
                        )
                        EquipmentBuyRow(
                            kind = EquipmentIconKind.HE_GRENADE,
                            title = if (hud.heCount > 0) "HE Grenade (Đã có 1/1)" else "HE Grenade (Lựu Đạn Nổ)",
                            subtitle = "Ném nổ diện rộng sát thương cao",
                            price = 300,
                            enabled = canBuy && hud.money >= 300 && hud.heCount < 1,
                            tag = "buy_equipment_he",
                            onClick = { onBuyWeapon(WeaponType.HE_GRENADE) }
                        )
                        EquipmentBuyRow(
                            kind = EquipmentIconKind.SMOKE_GRENADE,
                            title = if (hud.smokeCount > 0) "Smoke Grenade (Đã có 1/1)" else "Smoke Grenade (Lựu Đạn Khói)",
                            subtitle = "Tạo màn khói dày che tầm nhìn & Auto Aim (15s)",
                            price = 300,
                            enabled = canBuy && hud.money >= 300 && hud.smokeCount < 1,
                            tag = "buy_equipment_smoke",
                            onClick = { onBuyWeapon(WeaponType.SMOKE_GRENADE) }
                        )
                    }
                } else {
                    val weapons = WeaponType.entries.filter { it.category == selectedCategory }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 210.dp),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(weapons) { w ->
                            val allowed = w.isAvailableFor(hud.playerTeam, isDm)
                            val affordable = hud.money >= w.price
                            val owned = hud.primaryType == w || hud.secondaryType == w
                            Card(
                                modifier = Modifier
                                    .testTag("buy_weapon_${w.name}")
                                    .clickable(enabled = canBuy && allowed && affordable) {
                                        onBuyWeapon(w)
                                        onClose()
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (owned) HlAmberGold.copy(alpha = 0.14f) else TacticalSurfaceElevated
                                ),
                                border = BorderStroke(
                                    1.2.dp,
                                    when {
                                        owned -> HlAmberGold
                                        !allowed -> TacticalSurfaceBorder.copy(alpha = 0.4f)
                                        affordable -> CtPoliceBlue.copy(alpha = 0.55f)
                                        else -> DangerRed.copy(alpha = 0.4f)
                                    }
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = w.shortCode,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (allowed) TextPrimary else TextSecondary
                                        )
                                        Text(
                                            text = if (allowed) "$${w.price}" else "Khác Phe",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = when {
                                                !allowed -> TextSecondary
                                                affordable -> CsHudGreen
                                                else -> DangerRed
                                            }
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        color = Color(0xFF10151D),
                                        border = BorderStroke(1.dp, TacticalSurfaceBorder.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            WeaponIllustrationCanvas(
                                                weapon = w,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                muted = !allowed
                                            )
                                            val featureTag = when {
                                                w.hasScope -> "SCOPE"
                                                w.hasSilencer || w == WeaponType.TMP -> "SILENCED"
                                                w.pellets > 1 -> "x${w.pellets} PELLETS"
                                                else -> "${w.clipSize}/${w.maxReserve}"
                                            }
                                            Surface(
                                                color = Color(0xB3090C12),
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                            ) {
                                                Text(
                                                    text = featureTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (w.hasScope || w.hasSilencer || w == WeaponType.TMP) HlAmberGold else TextSecondary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = w.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    StatMiniBar("Sát thương", (w.damage * w.pellets / 140f).coerceIn(0.1f, 1f), HlAmberGold)
                                    Spacer(Modifier.height(3.dp))
                                    StatMiniBar("Tốc độ bắn", (w.fireRateRpm / 860f).coerceIn(0.08f, 1f), CtPoliceBlue)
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
private fun EquipmentBuyRow(
    kind: EquipmentIconKind,
    title: String,
    subtitle: String,
    price: Int,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(enabled = enabled, onClick = onClick),
        color = TacticalSurfaceElevated,
        border = BorderStroke(1.dp, if (enabled) HlAmberGold.copy(alpha = 0.5f) else TacticalSurfaceBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = Color(0xFF10151D),
                    border = BorderStroke(1.dp, TacticalSurfaceBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.width(64.dp).height(50.dp)
                ) {
                    EquipmentIllustrationCanvas(
                        kind = kind,
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        muted = !enabled
                    )
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            Text("$$price", style = MaterialTheme.typography.titleMedium, color = if (enabled) CsHudGreen else DangerRed)
        }
    }
}

@Composable
private fun StatMiniBar(label: String, progress: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(72.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = TacticalBackground,
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
        )
    }
}
