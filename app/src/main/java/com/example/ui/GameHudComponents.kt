package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.South
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.HudSnapshot
import com.example.game.map.ItalyMapBuilder
import com.example.game.model.GameMap
import com.example.game.model.Team
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponType
import com.example.ui.theme.CsHudGreen
import com.example.ui.theme.CtPoliceBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HlAmberGold
import com.example.ui.theme.HudTranslucentBg
import com.example.ui.theme.TerroristCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun TacticalRadar(hud: HudSnapshot, modifier: Modifier = Modifier) {
    val isItaly = hud.map == GameMap.CS_ITALY
    val polyPath = remember { Path() }
    Surface(
        modifier = modifier.size(102.dp),
        shape = CircleShape,
        color = if (isItaly) Color(0xD80A0C0B) else Color(0xAA0C1418),
        border = BorderStroke(1.5.dp, CsHudGreen.copy(alpha = 0.65f))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        ) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = size.minDimension * 0.48f

            val yawRad = Math.toRadians(hud.playerYawDeg.toDouble())
            val fwdX = sin(yawRad).toFloat()
            val fwdZ = cos(yawRad).toFloat()
            val rightX = -cos(yawRad).toFloat()
            val rightZ = sin(yawRad).toFloat()
            val radarRange = if (isItaly) 30f else 36f

            if (isItaly) {
                fun toRadarX(wx: Float, wz: Float): Float {
                    val dx = wx - hud.playerX
                    val dz = wz - hud.playerZ
                    return cx + ((dx * rightX + dz * rightZ) / radarRange) * r
                }
                fun toRadarY(wx: Float, wz: Float): Float {
                    val dx = wx - hud.playerX
                    val dz = wz - hud.playerZ
                    return cy - ((dx * fwdX + dz * fwdZ) / radarRange) * r
                }

                for (region in ItalyMapBuilder.radarRegions) {
                    polyPath.reset()
                    polyPath.moveTo(toRadarX(region.minX, region.minZ), toRadarY(region.minX, region.minZ))
                    polyPath.lineTo(toRadarX(region.maxX, region.minZ), toRadarY(region.maxX, region.minZ))
                    polyPath.lineTo(toRadarX(region.maxX, region.maxZ), toRadarY(region.maxX, region.maxZ))
                    polyPath.lineTo(toRadarX(region.minX, region.maxZ), toRadarY(region.minX, region.maxZ))
                    polyPath.close()

                    val fillColor = when (region.kind) {
                        1 -> Color(0xDDA38B4D)
                        2 -> Color(0xAA4D3B22)
                        3 -> Color(0x88355E3A)
                        4 -> Color(0xCC7B663B)
                        else -> Color(0xCC7B663B)
                    }
                    drawPath(polyPath, color = fillColor)
                    if (region.kind == 3 || region.kind == 4) {
                        drawPath(polyPath, color = Color(0xEE6EE87C), style = Stroke(width = 1.6f))
                    }
                }
            }

            drawCircle(color = CsHudGreen.copy(alpha = 0.22f), radius = r * 0.65f, style = Stroke(1f))
            drawLine(CsHudGreen.copy(alpha = 0.22f), Offset(cx, 0f), Offset(cx, size.height), 1f)
            drawLine(CsHudGreen.copy(alpha = 0.22f), Offset(0f, cy), Offset(size.width, cy), 1f)

            // FOV cone
            drawLine(CsHudGreen.copy(alpha = 0.48f), Offset(cx, cy), Offset(cx - r * 0.42f, cy - r * 0.75f), 1.5f)
            drawLine(CsHudGreen.copy(alpha = 0.48f), Offset(cx, cy), Offset(cx + r * 0.42f, cy - r * 0.75f), 1.5f)

            for (b in hud.radarBlips) {
                if (b.isPlayer) continue
                val dx = b.x - hud.playerX
                val dz = b.z - hud.playerZ
                val localRight = (dx * rightX + dz * rightZ) / radarRange
                val localFwd = (dx * fwdX + dz * fwdZ) / radarRange
                val mag = sqrt(localRight * localRight + localFwd * localFwd)
                val clampedScale = if (mag > 0.92f) 0.92f / mag else 1f
                val px = cx + localRight * clampedScale * r
                val py = cy - localFwd * clampedScale * r

                val dotColor = when {
                    b.isRescueZone -> CsHudGreen
                    b.isHostage -> HlAmberGold
                    b.team == Team.COUNTER_TERRORIST -> CtPoliceBlue
                    else -> TerroristCrimson
                }
                drawCircle(
                    color = dotColor,
                    radius = if (b.isRescueZone) 5.2f else 4.2f,
                    center = Offset(px, py)
                )
            }
            // Player center marker
            drawCircle(color = Color.White, radius = 4f, center = Offset(cx, cy))
        }
    }
}

@Composable
fun ClassicCrosshairOverlay(hud: HudSnapshot) {
    if (!hud.playerAlive) return
    if (hud.scopeLevel > 0 && hud.activeWeapon.hasScope) {
        // Authentic AWP / Rifle Sniper Scope
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val radius = size.minDimension * 0.36f
            // Outer black mask
            drawCircle(
                color = Color.Black,
                radius = size.maxDimension,
                center = Offset(cx, cy),
                style = Stroke(width = (size.maxDimension - radius) * 2f)
            )
            drawCircle(color = Color.Black, radius = radius, style = Stroke(width = 4f))
            drawLine(Color.Black, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 2.2f)
            drawLine(Color.Black, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 2.2f)
            drawCircle(color = DangerRed, radius = 4f, center = Offset(cx, cy))

            if (hud.lockedTargetName != null) {
                val bOff = 30f
                val bLen = 11f
                val lockCol = HlAmberGold
                drawLine(lockCol, Offset(cx - bOff, cy - bOff), Offset(cx - bOff + bLen, cy - bOff), 3f)
                drawLine(lockCol, Offset(cx - bOff, cy - bOff), Offset(cx - bOff, cy - bOff + bLen), 3f)
                drawLine(lockCol, Offset(cx + bOff, cy - bOff), Offset(cx + bOff - bLen, cy - bOff), 3f)
                drawLine(lockCol, Offset(cx + bOff, cy - bOff), Offset(cx + bOff, cy - bOff + bLen), 3f)
                drawLine(lockCol, Offset(cx - bOff, cy + bOff), Offset(cx - bOff + bLen, cy + bOff), 3f)
                drawLine(lockCol, Offset(cx - bOff, cy + bOff), Offset(cx - bOff, cy + bOff - bLen), 3f)
                drawLine(lockCol, Offset(cx + bOff, cy + bOff), Offset(cx + bOff - bLen, cy + bOff), 3f)
                drawLine(lockCol, Offset(cx + bOff, cy + bOff), Offset(cx + bOff, cy + bOff - bLen), 3f)
            }
        }
        return
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val gap = (8f + hud.crosshairSpread * 380f).coerceIn(7f, 44f)
        val tick = 12f
        val isLocked = hud.lockedTargetName != null
        val chColor = when {
            hud.aimingAtEnemy -> TerroristCrimson
            isLocked -> HlAmberGold
            else -> CsHudGreen
        }

        drawLine(chColor, Offset(cx - gap - tick, cy), Offset(cx - gap, cy), strokeWidth = 2.6f)
        drawLine(chColor, Offset(cx + gap, cy), Offset(cx + gap + tick, cy), strokeWidth = 2.6f)
        drawLine(chColor, Offset(cx, cy - gap - tick), Offset(cx, cy - gap), strokeWidth = 2.6f)
        drawLine(chColor, Offset(cx, cy + gap), Offset(cx, cy + gap + tick), strokeWidth = 2.6f)
        drawCircle(chColor.copy(alpha = 0.85f), radius = if (isLocked) 2.5f else 1.8f, center = Offset(cx, cy))

        // PUBG-style Target Lock Brackets
        if (isLocked) {
            val bOff = (gap + tick + 8f).coerceIn(24f, 46f)
            val bLen = 10f
            val lockColor = if (hud.aimingAtEnemy) TerroristCrimson else HlAmberGold
            drawLine(lockColor, Offset(cx - bOff, cy - bOff), Offset(cx - bOff + bLen, cy - bOff), 2.8f)
            drawLine(lockColor, Offset(cx - bOff, cy - bOff), Offset(cx - bOff, cy - bOff + bLen), 2.8f)
            drawLine(lockColor, Offset(cx + bOff, cy - bOff), Offset(cx + bOff - bLen, cy - bOff), 2.8f)
            drawLine(lockColor, Offset(cx + bOff, cy - bOff), Offset(cx + bOff, cy - bOff + bLen), 2.8f)
            drawLine(lockColor, Offset(cx - bOff, cy + bOff), Offset(cx - bOff + bLen, cy + bOff), 2.8f)
            drawLine(lockColor, Offset(cx - bOff, cy + bOff), Offset(cx - bOff, cy + bOff - bLen), 2.8f)
            drawLine(lockColor, Offset(cx + bOff, cy + bOff), Offset(cx + bOff - bLen, cy + bOff), 2.8f)
            drawLine(lockColor, Offset(cx + bOff, cy + bOff), Offset(cx + bOff, cy + bOff - bLen), 2.8f)
        }

        if (hud.hitMarkerAlpha > 0f) {
            val hmColor = if (hud.hitMarkerHeadshot) HlAmberGold else Color.White
            val a = hud.hitMarkerAlpha
            val d1 = 7f
            val d2 = 17f
            drawLine(hmColor.copy(alpha = a), Offset(cx - d2, cy - d2), Offset(cx - d1, cy - d1), 3f)
            drawLine(hmColor.copy(alpha = a), Offset(cx + d1, cy - d1), Offset(cx + d2, cy - d2), 3f)
            drawLine(hmColor.copy(alpha = a), Offset(cx - d2, cy + d2), Offset(cx - d1, cy + d1), 3f)
            drawLine(hmColor.copy(alpha = a), Offset(cx + d1, cy + d1), Offset(cx + d2, cy + d2), 3f)
        }
    }
}

@Composable
fun ClassicBottomStatusBars(hud: HudSnapshot, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        // Bottom-Left: HL/CS 1.0 Amber/Green HP, Armor, Money
        Surface(
            color = HudTranslucentBg,
            border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = "HP",
                        tint = if (hud.health <= 25) DangerRed else HlAmberGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${hud.health}",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (hud.health <= 25) DangerRed else HlAmberGold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Shield, contentDescription = "Armor", tint = CtPoliceBlue, modifier = Modifier.size(18.dp))
                    Text("${hud.armor}", style = MaterialTheme.typography.titleMedium, color = CtPoliceBlue)
                }
                Text(
                    text = "$${hud.money}",
                    style = MaterialTheme.typography.titleMedium,
                    color = CsHudGreen
                )
            }
        }

        // Bottom-Right: Ammo & Weapon status
        Surface(
            color = HudTranslucentBg,
            border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = buildString {
                        append(hud.activeWeapon.shortCode)
                        if (hud.activeWeapon.hasSilencer && hud.silenced) append(" [SIL]")
                        if (hud.isReloading) append(" • NẠP ĐẠN...")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                if (hud.activeWeapon.clipSize > 0) {
                    Text(
                        text = "${hud.clipAmmo} | ${hud.reserveAmmo}",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (hud.clipAmmo <= 4) DangerRed else HlAmberGold
                    )
                } else {
                    Text("MELEE / THROW", style = MaterialTheme.typography.labelLarge, color = HlAmberGold)
                }
            }
        }
    }
}

@Composable
fun VirtualJoystickControl(
    sizeDp: Dp,
    opacity: Float,
    offsetPx: IntOffset,
    onMoveVector: (Float, Float) -> Unit
) {
    val maxRadiusPx = with(LocalDensity.current) { (sizeDp * 0.36f).toPx() }
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .offset { offsetPx }
            .size(sizeDp)
            .alpha(opacity)
            .clip(CircleShape)
            .background(Color(0x55121820))
            .border(2.dp, HlAmberGold.copy(alpha = 0.6f), CircleShape)
            .pointerInput(maxRadiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            knobX = 0f
                            knobY = 0f
                            onMoveVector(0f, 0f)
                            break
                        }
                        change.consume()
                        val dx = change.position.x - center.x
                        val dy = change.position.y - center.y
                        val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                        val clamped = dist.coerceAtMost(maxRadiusPx)
                        knobX = (dx / dist) * clamped
                        knobY = (dy / dist) * clamped
                        onMoveVector(knobX / maxRadiusPx, -knobY / maxRadiusPx)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(sizeDp * 0.42f)
                .clip(CircleShape)
                .background(HlAmberGold.copy(alpha = 0.85f))
                .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
        )
    }
}

@Composable
fun HoldFireButton(
    sizeDp: Dp,
    opacity: Float,
    offsetPx: IntOffset,
    tag: String,
    onFireChanged: (Boolean) -> Unit,
    onDragLook: (Float, Float) -> Unit
) {
    Box(
        modifier = Modifier
            .offset { offsetPx }
            .size(sizeDp)
            .alpha(opacity)
            .testTag(tag)
            .clip(CircleShape)
            .background(TerroristCrimson.copy(alpha = 0.72f))
            .border(2.dp, HlAmberGold, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onFireChanged(true)
                    var prev = down.position
                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            onFireChanged(false)
                            break
                        }
                        val delta = ch.position - prev
                        prev = ch.position
                        if (delta.x != 0f || delta.y != 0f) {
                            onDragLook(delta.x, delta.y)
                        }
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "BẮN",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ActionRoundButton(
    sizeDp: Dp,
    opacity: Float,
    offsetPx: IntOffset,
    label: String,
    accent: Color,
    tag: String,
    iconType: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .offset { offsetPx }
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .alpha(opacity)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = HudTranslucentBg,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val icon = when (iconType) {
                "SCOPE" -> Icons.Default.CenterFocusStrong
                "RELOAD" -> Icons.Default.Refresh
                "JUMP" -> Icons.Default.ArrowUpward
                "CROUCH" -> Icons.Default.South
                "USE" -> Icons.Default.PanTool
                "BUY" -> Icons.Default.ShoppingCart
                "DROP" -> Icons.AutoMirrored.Filled.ExitToApp
                "SIL" -> Icons.Default.Tune
                else -> Icons.Default.CenterFocusStrong
            }
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(sizeDp * 0.36f))
            Text(label, fontSize = 9.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun HoldActionRoundButton(
    sizeDp: Dp,
    opacity: Float,
    offsetPx: IntOffset,
    label: String,
    accent: Color,
    tag: String,
    iconType: String,
    onHoldChanged: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .offset { offsetPx }
            .size(sizeDp)
            .alpha(opacity)
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onHoldChanged(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            onHoldChanged(false)
                            break
                        }
                        ch.consume()
                    }
                }
            },
        shape = CircleShape,
        color = HudTranslucentBg,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val icon = if (iconType == "UP") Icons.Default.ArrowUpward else Icons.Default.South
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(sizeDp * 0.36f))
            Text(label, fontSize = 9.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun WeaponBarControl(
    widthDp: Dp,
    heightDp: Dp,
    opacity: Float,
    offsetPx: IntOffset,
    hud: HudSnapshot,
    onSelectSlot: (WeaponSlot) -> Unit
) {
    Surface(
        modifier = Modifier
            .offset { offsetPx }
            .size(width = widthDp, height = heightDp)
            .alpha(opacity),
        color = HudTranslucentBg,
        border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SlotChip("1", hud.primaryType?.shortCode ?: "---", hud.activeSlot == WeaponSlot.PRIMARY, hud.hasPrimary) {
                onSelectSlot(WeaponSlot.PRIMARY)
            }
            SlotChip("2", hud.secondaryType?.shortCode ?: "---", hud.activeSlot == WeaponSlot.SECONDARY, hud.hasSecondary) {
                onSelectSlot(WeaponSlot.SECONDARY)
            }
            SlotChip("3", "KNIFE", hud.activeSlot == WeaponSlot.KNIFE, true) {
                onSelectSlot(WeaponSlot.KNIFE)
            }
            if (hud.hasGrenade) {
                val gLabel = when {
                    hud.activeGrenadeType == WeaponType.SMOKE_GRENADE -> "SMK"
                    else -> "HE"
                }
                val numBadge = if (hud.heCount > 0 && hud.smokeCount > 0) "4•2" else "4"
                SlotChip(numBadge, gLabel, hud.activeSlot == WeaponSlot.GRENADE, true) {
                    onSelectSlot(WeaponSlot.GRENADE)
                }
            }
        }
    }
}

@Composable
private fun SlotChip(num: String, label: String, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(2.dp),
        color = if (active) HlAmberGold.copy(alpha = 0.28f) else Color.Transparent,
        border = if (active) BorderStroke(1.dp, HlAmberGold) else null,
        shape = RoundedCornerShape(6.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(num, fontSize = 8.sp, color = if (active) HlAmberGold else TextSecondary)
            Text(
                label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (!enabled) TextSecondary.copy(alpha = 0.4f) else if (active) HlAmberGold else TextPrimary
            )
        }
    }
}
