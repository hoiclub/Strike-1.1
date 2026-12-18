package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.engine.HudSnapshot
import com.example.game.engine.ScoreboardRow
import com.example.game.model.Team
import com.example.ui.theme.CsHudGreen
import com.example.ui.theme.CtPoliceBlue
import com.example.ui.theme.HlAmberGold
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBorder
import com.example.ui.theme.TerroristCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ScoreboardOverlay(
    hud: HudSnapshot,
    onClose: () -> Unit
) {
    val ctRows = hud.scoreboard.filter { it.team == Team.COUNTER_TERRORIST }
    val tRows = hud.scoreboard.filter { it.team == Team.TERRORIST }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8070A0E))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth(),
            color = TacticalSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, HlAmberGold.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "HALF-LIFE 1.0 • ${hud.map.title.uppercase()}",
                            style = MaterialTheme.typography.titleLarge,
                            color = HlAmberGold
                        )
                        Text(
                            text = "${hud.mode.titleVi} • Ping: 0ms OFFLINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng bảng điểm", tint = TextPrimary)
                    }
                }

                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        TeamSectionHeader(
                            title = "ĐẶC NHIỆM (NỮ CS) — Tỉ số: ${hud.ctScore}",
                            color = CtPoliceBlue
                        )
                    }
                    items(ctRows) { row ->
                        ScoreboardPlayerRow(row, CtPoliceBlue)
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        TeamSectionHeader(
                            title = "KHỦNG BỐ (COSPLAY) — Tỉ số: ${hud.tScore}",
                            color = TerroristCrimson
                        )
                    }
                    items(tRows) { row ->
                        ScoreboardPlayerRow(row, TerroristCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamSectionHeader(title: String, color: Color) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = color, modifier = Modifier.weight(1.8f))
            Text("SỐNG", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(56.dp))
            Text("GIẾT", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(48.dp))
            Text("CHẾT", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(48.dp))
            Text("TIỀN", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(64.dp))
        }
        HorizontalDivider(color = color.copy(alpha = 0.4f))
    }
}

@Composable
private fun ScoreboardPlayerRow(row: ScoreboardRow, accent: Color) {
    Surface(
        color = if (row.isPlayer) accent.copy(alpha = 0.16f) else Color.Transparent,
        border = if (row.isPlayer) BorderStroke(1.dp, accent.copy(alpha = 0.6f)) else null,
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (row.isPlayer) "${row.name} (BẠN)" else row.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (row.isPlayer) FontWeight.Bold else FontWeight.Normal,
                color = if (row.alive) TextPrimary else TextSecondary,
                modifier = Modifier.weight(1.8f)
            )
            Text(
                text = if (row.alive) "ALIVE" else "DEAD",
                style = MaterialTheme.typography.labelSmall,
                color = if (row.alive) CsHudGreen else TacticalSurfaceBorder,
                modifier = Modifier.width(56.dp)
            )
            Text("${row.kills}", style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.width(48.dp))
            Text("${row.deaths}", style = MaterialTheme.typography.labelLarge, color = TextSecondary, modifier = Modifier.width(48.dp))
            Text("$${row.money}", style = MaterialTheme.typography.labelSmall, color = CsHudGreen, modifier = Modifier.width(64.dp))
        }
    }
}
