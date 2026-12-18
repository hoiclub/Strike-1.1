package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.game.engine.GameEngine
import com.example.game.engine.HudSnapshot
import com.example.game.engine.RoundPhase
import com.example.game.engine.SpectatorMode
import com.example.game.model.GameMode
import com.example.game.model.HudControlId
import com.example.game.model.Team
import com.example.game.model.TouchHudConfig
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponType
import com.example.game.render.GameGLSurfaceView
import com.example.ui.theme.CsHudGreen
import com.example.ui.theme.CtPoliceBlue
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HlAmberGold
import com.example.ui.theme.HudTranslucentBg
import com.example.ui.theme.TacticalBackground
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBorder
import com.example.ui.theme.TerroristCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    engine: GameEngine,
    hud: HudSnapshot,
    touchConfig: TouchHudConfig,
    onHudSnapshot: (HudSnapshot) -> Unit,
    onToggleAutoAimLock: () -> Unit,
    onOpenTouchCustomizer: () -> Unit,
    onExitToMenu: () -> Unit
) {
    var showBuyMenu by remember { mutableStateOf(false) }
    var showScoreboard by remember { mutableStateOf(false) }
    var showPauseMenu by remember { mutableStateOf(false) }

    BackHandler {
        when {
            showBuyMenu -> showBuyMenu = false
            showScoreboard -> showScoreboard = false
            else -> {
                showPauseMenu = !showPauseMenu
                engine.paused = showPauseMenu
            }
        }
    }

    var glViewRef by remember { mutableStateOf<GameGLSurfaceView?>(null) }
    val rootFocusRequester = remember { FocusRequester() }
    val modalOpen = showBuyMenu || showScoreboard || showPauseMenu || hud.roundPhase == RoundPhase.MATCH_END

    LaunchedEffect(modalOpen) {
        if (modalOpen) {
            glViewRef?.releasePointerCaptureCompat()
        } else {
            rootFocusRequester.requestFocus()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            glViewRef?.releasePointerCaptureCompat()
            glViewRef?.onPause()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                val code = native.keyCode
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (code) {
                        AndroidKeyEvent.KEYCODE_B -> {
                            if (native.repeatCount == 0 && (hud.inBuyZone || showBuyMenu)) {
                                showBuyMenu = !showBuyMenu
                            }
                            return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_TAB -> {
                            if (native.repeatCount == 0) {
                                showScoreboard = !showScoreboard
                            }
                            return@onPreviewKeyEvent true
                        }
                        AndroidKeyEvent.KEYCODE_ESCAPE -> {
                            if (native.repeatCount == 0) {
                                when {
                                    showBuyMenu -> showBuyMenu = false
                                    showScoreboard -> showScoreboard = false
                                    glViewRef?.isPointerCapturedCompat() == true -> glViewRef?.releasePointerCaptureCompat()
                                    else -> {
                                        showPauseMenu = !showPauseMenu
                                        engine.paused = showPauseMenu
                                    }
                                }
                            }
                            return@onPreviewKeyEvent true
                        }
                    }
                    if (!modalOpen && glViewRef?.handleKeyDown(code, native.repeatCount) == true) {
                        return@onPreviewKeyEvent true
                    }
                } else if (keyEvent.type == KeyEventType.KeyUp) {
                    if (glViewRef?.handleKeyUp(code) == true) {
                        return@onPreviewKeyEvent true
                    }
                }
                false
            }
    ) {
        // 1. OpenGL ES 2.0 3D Viewport
        AndroidView(
            factory = { ctx ->
                GameGLSurfaceView(ctx, engine, onHudSnapshot).also { glViewRef = it }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Right-half Touch Look Area + Desktop Mouse Click-to-Lock (PointerCapture)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(touchConfig.leftHandedMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.type == PointerType.Mouse) {
                            glViewRef?.lockPointer()
                        }
                        val inTouchLookHalf = if (touchConfig.leftHandedMode) {
                            down.position.x <= size.width * 0.55f
                        } else {
                            down.position.x >= size.width * 0.45f
                        }
                        var prev = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) break
                            if (!change.isConsumed && (down.type == PointerType.Mouse || inTouchLookHalf)) {
                                val delta = change.position - prev
                                prev = change.position
                                engine.rotatePlayer(delta.x, delta.y)
                                change.consume()
                            } else {
                                prev = change.position
                            }
                        }
                    }
                }
        )

        // 3. Damage Vignette Flash
        if (hud.damageFlashAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DangerRed.copy(alpha = hud.damageFlashAlpha * 0.35f))
            )
        }

        // 4. Center Crosshair / Sniper Scope + PUBG Target Lock Tag
        ClassicCrosshairOverlay(hud)
        if (!hud.isLanMultiplayer && hud.lockedTargetName != null && hud.playerAlive) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 38.dp),
                color = Color(0xAA0D1117),
                border = BorderStroke(
                    1.dp,
                    if (hud.aimingAtEnemy) TerroristCrimson else HlAmberGold
                ),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "KHÓA: ${hud.lockedTargetName} • ${hud.lockedTargetDistance.toInt()}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hud.aimingAtEnemy) TerroristCrimson else HlAmberGold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // 5. Safe-area Top HUD & Bottom Status Bars
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top-Left: Start/Round Notification Banner (flush top-left) + Radar + Hostage Rescue Status
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 2.dp, top = 1.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.Start
            ) {
                if (hud.bannerTitle.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .testTag("round_start_banner"),
                        color = Color(0xCC0D1117),
                        border = BorderStroke(1.dp, HlAmberGold),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = hud.bannerTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = HlAmberGold,
                                maxLines = 1
                            )
                            if (hud.bannerSubtitle.isNotEmpty()) {
                                Text(
                                    text = hud.bannerSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
                TacticalRadar(hud = hud, modifier = Modifier.padding(start = 4.dp))
                if (hud.currentZoneName.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .testTag("zone_name_badge"),
                        color = HudTranslucentBg,
                        border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = hud.currentZoneName,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (hud.mode == GameMode.CLASSIC_RESCUE && hud.totalHostages > 0) {
                    Surface(
                        modifier = Modifier.padding(start = 4.dp),
                        color = HudTranslucentBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Con tin: ${hud.hostagesRescued}/${hud.totalHostages}" +
                                if (hud.hostagesFollowing > 0) " (Đang dẫn ${hud.hostagesFollowing})" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = HlAmberGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Top-Center: Score & Round Timer pushed near the very top edge
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    modifier = Modifier.testTag("score_timer_bar"),
                    color = HudTranslucentBg,
                    border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("CT(${hud.ctAliveCount})", style = MaterialTheme.typography.labelSmall, color = CtPoliceBlue)
                            Text("${hud.ctScore}", style = MaterialTheme.typography.titleMedium, color = CtPoliceBlue)
                        }
                        val mins = hud.phaseTimeLeftSec / 60
                        val secs = hud.phaseTimeLeftSec % 60
                        Text(
                            text = String.format("%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.titleMedium,
                            color = HlAmberGold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("${hud.tScore}", style = MaterialTheme.typography.titleMedium, color = TerroristCrimson)
                            Text("T(${hud.tAliveCount})", style = MaterialTheme.typography.labelSmall, color = TerroristCrimson)
                        }
                    }
                }
                if (hud.isLanMultiplayer && hud.lanRoleLabel.isNotBlank()) {
                    Surface(
                        color = Color(0xB809121C),
                        border = BorderStroke(1.dp, CsHudGreen.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = hud.lanRoleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = CsHudGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // Top-Right: Pause, FPS & Kill Feed
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!hud.isLanMultiplayer) {
                        Surface(
                            color = if (touchConfig.autoAimLock) Color(0xCC18261A) else HudTranslucentBg,
                            border = BorderStroke(
                                1.dp,
                                if (touchConfig.autoAimLock) HlAmberGold else TextSecondary.copy(alpha = 0.4f)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .testTag("auto_aim_toggle_btn")
                                .clickable(onClick = onToggleAutoAimLock)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.GpsFixed,
                                    contentDescription = "Tâm tự động PUBG",
                                    tint = if (touchConfig.autoAimLock) HlAmberGold else TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (touchConfig.autoAimLock) "AUTO AIM: BẬT" else "AUTO AIM: TẮT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (touchConfig.autoAimLock) HlAmberGold else TextSecondary
                                )
                            }
                        }
                    }
                    if (touchConfig.showFps) {
                        Surface(color = HudTranslucentBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = "${hud.fps} FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = CsHudGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Surface(
                        color = HudTranslucentBg,
                        border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                showPauseMenu = true
                                engine.paused = true
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("pause_game_btn")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Tạm dừng", tint = HlAmberGold)
                        }
                    }
                }

                // Kill Feed
                hud.killFeed.forEach { kf ->
                    Surface(color = HudTranslucentBg, shape = RoundedCornerShape(5.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                kf.killerName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (kf.killerTeam == Team.COUNTER_TERRORIST) CtPoliceBlue else TerroristCrimson
                            )
                            Text(
                                if (kf.isHeadshot) "[${kf.weaponCode} HS]" else "[${kf.weaponCode}]",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (kf.isHeadshot) HlAmberGold else TextSecondary
                            )
                            Text(
                                kf.victimName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (kf.victimTeam == Team.COUNTER_TERRORIST) CtPoliceBlue else TerroristCrimson
                            )
                        }
                    }
                }
            }

            // Center-Top Hostage / Respawn Prompts
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hud.nearHostagePrompt) {
                    Surface(color = CsHudGreen.copy(alpha = 0.85f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            "Nhấn nút [E] để giải cứu / dẫn Con Tin!",
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalBackground,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (hud.nearPickupWeaponName != null && hud.playerAlive) {
                    Surface(color = HlAmberGold.copy(alpha = 0.90f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            "Nhấn nút [E] để nhặt ${hud.nearPickupWeaponName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TacticalBackground,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (!hud.playerAlive) {
                    Surface(
                        color = DangerRed.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (hud.mode == GameMode.DEATHMATCH) {
                                "Đã hy sinh • Hồi sinh sau ${hud.respawnTimeLeftSec}s..."
                            } else {
                                "Bạn đã hy sinh • Chế độ theo dõi"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = HudTranslucentBg,
                        border = BorderStroke(1.dp, HlAmberGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (hud.spectatorMode == SpectatorMode.FOLLOW_TARGET && hud.spectatorTargetName != null) {
                                    "Theo dõi: ${hud.spectatorTargetName}"
                                } else {
                                    "Kéo để xoay • Joystick để bay"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                            val isFree = hud.spectatorMode == SpectatorMode.FREE_ROAM
                            Surface(
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("spectator_free_roam_btn")
                                    .clickable { engine.setSpectatorFreeRoam() },
                                color = if (isFree) HlAmberGold.copy(alpha = 0.25f) else TacticalSurface,
                                border = BorderStroke(1.dp, if (isFree) HlAmberGold else TacticalSurfaceBorder),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Bay Tự Do",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFree) HlAmberGold else TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("spectator_follow_btn")
                                    .clickable { engine.cycleSpectatorTarget() },
                                color = if (!isFree) CsHudGreen.copy(alpha = 0.25f) else TacticalSurface,
                                border = BorderStroke(1.dp, if (!isFree) CsHudGreen else TacticalSurfaceBorder),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Theo Dõi Bot",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!isFree) CsHudGreen else TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Quick Grenade Switcher (when holding both HE and Smoke in Slot 4)
            if (hud.playerAlive && hud.activeSlot == WeaponSlot.GRENADE && hud.heCount > 0 && hud.smokeCount > 0) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val heSelected = hud.activeGrenadeType == WeaponType.HE_GRENADE
                    Surface(
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("quick_select_he_btn")
                            .clickable { engine.selectGrenadeType(WeaponType.HE_GRENADE) },
                        color = if (heSelected) HlAmberGold.copy(alpha = 0.30f) else HudTranslucentBg,
                        border = BorderStroke(1.dp, if (heSelected) HlAmberGold else TacticalSurfaceBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text("HE NỔ (${hud.heCount})", style = MaterialTheme.typography.labelSmall, color = if (heSelected) HlAmberGold else TextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("quick_select_smoke_btn")
                            .clickable { engine.selectGrenadeType(WeaponType.SMOKE_GRENADE) },
                        color = if (!heSelected) CtPoliceBlue.copy(alpha = 0.35f) else HudTranslucentBg,
                        border = BorderStroke(1.dp, if (!heSelected) CtPoliceBlue else TacticalSurfaceBorder),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text("KHÓI (${hud.smokeCount})", style = MaterialTheme.typography.labelSmall, color = if (!heSelected) CtPoliceBlue else TextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Bottom HP / Armor / Money / Ammo Bars (hidden in spectator mode for clear view)
            if (hud.playerAlive) {
                ClassicBottomStatusBars(
                    hud = hud,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // 6. Customizable Touch Controls Layer
            CustomizableTouchControlsLayer(
                engine = engine,
                hud = hud,
                config = touchConfig,
                onOpenBuyMenu = { showBuyMenu = true },
                onToggleScoreboard = { showScoreboard = !showScoreboard }
            )
        }

        // 7. Match End Modal
        if (hud.roundPhase == RoundPhase.MATCH_END && !showPauseMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xC8070A0E)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 420.dp).padding(16.dp),
                    color = TacticalSurface,
                    border = BorderStroke(2.dp, HlAmberGold),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(hud.bannerTitle, style = MaterialTheme.typography.headlineMedium, color = HlAmberGold)
                        Text(hud.bannerSubtitle, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Text("CT ${hud.ctScore} — ${hud.tScore} T", style = MaterialTheme.typography.titleLarge, color = CsHudGreen)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onExitToMenu) {
                                Text("Về Menu", color = TextPrimary)
                            }
                            if (!hud.isLanMultiplayer || hud.isLanHost) {
                                Button(
                                    onClick = {
                                        engine.restartMatch()
                                        onHudSnapshot(engine.buildHudSnapshot())
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = HlAmberGold, contentColor = TacticalBackground)
                                ) {
                                    Text("Chơi Lại", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7b. LAN Disconnect Modal
        val lanErr = engine.onLanDisconnectError
        if (lanErr != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD0070A0E)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 400.dp).padding(16.dp),
                    color = TacticalSurface,
                    border = BorderStroke(1.5.dp, DangerRed),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("MẤT KẾT NỐI WI-FI", style = MaterialTheme.typography.titleLarge, color = DangerRed)
                        Text(lanErr, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Button(
                            onClick = onExitToMenu,
                            colors = ButtonDefaults.buttonColors(containerColor = HlAmberGold, contentColor = TacticalBackground)
                        ) {
                            Text("Về Menu Chính", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 8. Buy Menu Overlay
        if (showBuyMenu) {
            BuyMenuOverlay(
                hud = hud,
                onBuyWeapon = { engine.buyWeapon(it) },
                onBuyKevlar = { engine.buyKevlar(it) },
                onBuyAmmo = { engine.buyAmmo(it) },
                onAutoBuy = { engine.autoBuyForPlayer() },
                onReBuy = { engine.reBuyPreviousForPlayer() },
                onClose = { showBuyMenu = false }
            )
        }

        // 9. Scoreboard Overlay
        if (showScoreboard) {
            ScoreboardOverlay(hud = hud, onClose = { showScoreboard = false })
        }

        // 10. Pause Menu Overlay
        if (showPauseMenu) {
            PauseMenuOverlay(
                currentTeam = hud.playerTeam,
                canRestart = !hud.isLanMultiplayer || hud.isLanHost,
                onResume = {
                    showPauseMenu = false
                    engine.paused = false
                },
                onSwitchTeam = { newTeam ->
                    engine.switchPlayerTeam(newTeam)
                    showPauseMenu = false
                    engine.paused = false
                    onHudSnapshot(engine.buildHudSnapshot())
                },
                onOpenTouchCustomizer = {
                    showPauseMenu = false
                    onOpenTouchCustomizer()
                },
                onRestartMatch = {
                    engine.restartMatch()
                    showPauseMenu = false
                    engine.paused = false
                    onHudSnapshot(engine.buildHudSnapshot())
                },
                onExitToMenu = onExitToMenu
            )
        }
    }
}

@Composable
private fun CustomizableTouchControlsLayer(
    engine: GameEngine,
    hud: HudSnapshot,
    config: TouchHudConfig,
    onOpenBuyMenu: () -> Unit,
    onToggleScoreboard: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        fun placementOffset(id: HudControlId, widthDp: androidx.compose.ui.unit.Dp, heightDp: androidx.compose.ui.unit.Dp): IntOffset {
            val p = config.get(id)
            val bw = with(density) { widthDp.toPx() }
            val bh = with(density) { heightDp.toPx() }
            return IntOffset(
                (p.xFraction * wPx - bw * 0.5f).roundToInt(),
                (p.yFraction * hPx - bh * 0.5f).roundToInt()
            )
        }

        // Joystick (active both while alive and in spectator mode to move the camera!)
        val joy = config.get(HudControlId.JOYSTICK)
        if (joy.visible) {
            val sizeDp = 108.dp * joy.scale
            VirtualJoystickControl(
                sizeDp = sizeDp,
                opacity = joy.opacity,
                offsetPx = placementOffset(HudControlId.JOYSTICK, sizeDp, sizeDp),
                onMoveVector = { mx, my ->
                    engine.inputMoveX = mx
                    engine.inputMoveY = my
                }
            )
        }

        // Right & Left Fire Buttons
        val fireR = config.get(HudControlId.FIRE_RIGHT)
        if (fireR.visible && hud.playerAlive) {
            val sizeDp = 76.dp * fireR.scale
            HoldFireButton(
                sizeDp = sizeDp,
                opacity = fireR.opacity,
                offsetPx = placementOffset(HudControlId.FIRE_RIGHT, sizeDp, sizeDp),
                tag = "fire_right_btn",
                onFireChanged = { engine.inputFireHeld = it },
                onDragLook = { dx, dy -> engine.rotatePlayer(dx, dy) }
            )
        }

        val fireL = config.get(HudControlId.FIRE_LEFT)
        if (fireL.visible && hud.playerAlive) {
            val sizeDp = 58.dp * fireL.scale
            HoldFireButton(
                sizeDp = sizeDp,
                opacity = fireL.opacity,
                offsetPx = placementOffset(HudControlId.FIRE_LEFT, sizeDp, sizeDp),
                tag = "fire_left_btn",
                onFireChanged = { engine.inputFireHeld = it },
                onDragLook = { dx, dy -> engine.rotatePlayer(dx, dy) }
            )
        }

        // Aim / Scope button (available on ALL primary and secondary firearms)
        val isFirearm = hud.activeWeapon.slot == WeaponSlot.PRIMARY || hud.activeWeapon.slot == WeaponSlot.SECONDARY
        val scope = config.get(HudControlId.SCOPE_ALT)
        if (scope.visible && hud.playerAlive && isFirearm) {
            val sizeDp = 52.dp * scope.scale
            ActionRoundButton(
                sizeDp = sizeDp,
                opacity = scope.opacity,
                offsetPx = placementOffset(HudControlId.SCOPE_ALT, sizeDp, sizeDp),
                label = if (hud.scopeLevel > 0) "THOÁT" else "NGẮM",
                accent = if (hud.scopeLevel > 0) HlAmberGold else CtPoliceBlue,
                tag = "scope_alt_btn",
                iconType = "SCOPE",
                onClick = { engine.toggleScopeOrSilencer() }
            )
        }

        // Silencer toggle button (M4A1 / USP .45)
        val sil = config.get(HudControlId.SILENCER)
        if (sil.visible && hud.playerAlive && hud.activeWeapon.hasSilencer) {
            val sizeDp = 48.dp * sil.scale
            ActionRoundButton(
                sizeDp = sizeDp,
                opacity = sil.opacity,
                offsetPx = placementOffset(HudControlId.SILENCER, sizeDp, sizeDp),
                label = if (hud.silenced) "GỠ SIL" else "GẮN SIL",
                accent = if (hud.silenced) CsHudGreen else TextSecondary,
                tag = "silencer_btn",
                iconType = "SIL",
                onClick = { engine.toggleSilencer() }
            )
        }

        // Reload button
        val reload = config.get(HudControlId.RELOAD)
        if (reload.visible && hud.playerAlive) {
            val sizeDp = 52.dp * reload.scale
            ActionRoundButton(
                sizeDp = sizeDp,
                opacity = reload.opacity,
                offsetPx = placementOffset(HudControlId.RELOAD, sizeDp, sizeDp),
                label = "NẠP",
                accent = HlAmberGold,
                tag = "reload_btn",
                iconType = "RELOAD",
                onClick = { engine.startReload() }
            )
        }

        // Jump / Spectator Fly Up button
        val jump = config.get(HudControlId.JUMP)
        if (jump.visible && hud.playerAlive) {
            val sizeDp = 52.dp * jump.scale
            ActionRoundButton(
                sizeDp = sizeDp,
                opacity = jump.opacity,
                offsetPx = placementOffset(HudControlId.JUMP, sizeDp, sizeDp),
                label = "NHẢY",
                accent = TextPrimary,
                tag = "jump_btn",
                iconType = "JUMP",
                onClick = { engine.inputJumpQueued = true }
            )
        } else if (jump.visible && !hud.playerAlive) {
            val sizeDp = 52.dp * jump.scale
            HoldActionRoundButton(
                sizeDp = sizeDp,
                opacity = jump.opacity,
                offsetPx = placementOffset(HudControlId.JUMP, sizeDp, sizeDp),
                label = "NÂNG",
                accent = HlAmberGold,
                tag = "spectator_up_btn",
                iconType = "UP",
                onHoldChanged = { held ->
                    engine.spectatorMoveVertical = if (held) 1f else 0f
                }
            )
        }

        // Crouch / Spectator Fly Down button
        val crouch = config.get(HudControlId.CROUCH)
        if (crouch.visible && hud.playerAlive) {
            val sizeDp = 50.dp * crouch.scale
            ActionRoundButton(
                sizeDp = sizeDp,
                opacity = crouch.opacity,
                offsetPx = placementOffset(HudControlId.CROUCH, sizeDp, sizeDp),
                label = if (engine.inputCrouchToggled) "ĐỨNG" else "NGỒI",
                accent = if (engine.inputCrouchToggled) HlAmberGold else TextSecondary,
                tag = "crouch_btn",
                iconType = "CROUCH",
                onClick = { engine.inputCrouchToggled = !engine.inputCrouchToggled }
            )
        } else if (crouch.visible && !hud.playerAlive) {
            val sizeDp = 50.dp * crouch.scale
            HoldActionRoundButton(
                sizeDp = sizeDp,
                opacity = crouch.opacity,
                offsetPx = placementOffset(HudControlId.CROUCH, sizeDp, sizeDp),
                label = "HẠ",
                accent = CtPoliceBlue,
                tag = "spectator_down_btn",
                iconType = "DOWN",
                onHoldChanged = { held ->
                    engine.spectatorMoveVertical = if (held) -1f else 0f
                }
            )
        }

        // Use / Rescue Hostage / Pickup Dropped Gun (E)
        val useBtn = config.get(HudControlId.USE_ACTION)
        if (useBtn.visible && hud.playerAlive && (hud.nearHostagePrompt || hud.nearPickupWeaponName != null)) {
            val sizeDp = 54.dp * useBtn.scale
            ActionRoundButton(
                sizeDp = sizeDp,
                opacity = useBtn.opacity,
                offsetPx = placementOffset(HudControlId.USE_ACTION, sizeDp, sizeDp),
                label = if (hud.nearHostagePrompt) "CỨU [E]" else "NHẶT [E]",
                accent = if (hud.nearHostagePrompt) CsHudGreen else HlAmberGold,
                tag = "use_action_btn",
                iconType = "USE",
                onClick = { engine.triggerUseAction() }
            )
        }

        // Drop active firearm onto the floor (G)
        val dropBtn = config.get(HudControlId.DROP_WEAPON)
        if (dropBtn.visible && hud.playerAlive && isFirearm) {
            val sizeDp = 50.dp * dropBtn.scale
            ActionRoundButton(
                sizeDp = sizeDp,
                opacity = dropBtn.opacity,
                offsetPx = placementOffset(HudControlId.DROP_WEAPON, sizeDp, sizeDp),
                label = "VỨT [G]",
                accent = TerroristCrimson,
                tag = "drop_weapon_btn",
                iconType = "DROP",
                onClick = { engine.dropActiveWeapon() }
            )
        }

        // Buy Button (B)
        val buy = config.get(HudControlId.BUY_BUTTON)
        if (buy.visible && hud.inBuyZone) {
            val sizeDp = 54.dp * buy.scale
            ActionRoundButton(
                sizeDp = sizeDp,
                opacity = buy.opacity,
                offsetPx = placementOffset(HudControlId.BUY_BUTTON, sizeDp, sizeDp),
                label = "MUA [B]",
                accent = CsHudGreen,
                tag = "buy_menu_btn",
                iconType = "BUY",
                onClick = onOpenBuyMenu
            )
        }

        // Weapon Switch Bar
        val wbar = config.get(HudControlId.WEAPON_BAR)
        if (wbar.visible && hud.playerAlive) {
            val baseW = if (hud.hasGrenade) 196.dp else 164.dp
            val wDp = baseW * wbar.scale
            val hDp = 42.dp * wbar.scale
            WeaponBarControl(
                widthDp = wDp,
                heightDp = hDp,
                opacity = wbar.opacity,
                offsetPx = placementOffset(HudControlId.WEAPON_BAR, wDp, hDp),
                hud = hud,
                onSelectSlot = { engine.switchWeaponSlot(it) }
            )
        }

        // Scoreboard Tab Button
        val tab = config.get(HudControlId.SCOREBOARD)
        if (tab.visible) {
            val wDp = 76.dp * tab.scale
            val hDp = 28.dp * tab.scale
            Surface(
                modifier = Modifier
                    .offset { placementOffset(HudControlId.SCOREBOARD, wDp, hDp) }
                    .size(wDp, hDp)
                    .alpha(tab.opacity)
                    .testTag("scoreboard_btn")
                    .clickable(onClick = onToggleScoreboard),
                color = HudTranslucentBg,
                border = BorderStroke(1.dp, TextSecondary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(6.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("TAB", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun PauseMenuOverlay(
    currentTeam: Team,
    canRestart: Boolean,
    onResume: () -> Unit,
    onSwitchTeam: (Team) -> Unit,
    onOpenTouchCustomizer: () -> Unit,
    onRestartMatch: () -> Unit,
    onExitToMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8070A0E))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .padding(16.dp),
            color = TacticalSurface,
            border = BorderStroke(1.5.dp, HlAmberGold.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("TẠM DỪNG (PAUSE)", style = MaterialTheme.typography.headlineMedium, color = HlAmberGold)

                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HlAmberGold, contentColor = TacticalBackground)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Tiếp Tục Trận Đấu", fontWeight = FontWeight.Bold)
                }

                val otherTeam = if (currentTeam == Team.COUNTER_TERRORIST) Team.TERRORIST else Team.COUNTER_TERRORIST
                OutlinedButton(
                    onClick = { onSwitchTeam(otherTeam) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, CtPoliceBlue)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = CtPoliceBlue)
                    Spacer(Modifier.width(6.dp))
                    Text("Đổi sang ${otherTeam.displayNameVi}", color = CtPoliceBlue)
                }

                OutlinedButton(
                    onClick = onOpenTouchCustomizer,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, CsHudGreen)
                ) {
                    Icon(Icons.Default.Gamepad, contentDescription = null, tint = CsHudGreen)
                    Spacer(Modifier.width(6.dp))
                    Text("Tùy Chỉnh Phím Cảm Ứng", color = CsHudGreen)
                }

                if (canRestart) {
                    OutlinedButton(
                        onClick = onRestartMatch,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        border = BorderStroke(1.dp, TacticalSurfaceBorder)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = TextPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Chơi Lại Ván Mới", color = TextPrimary)
                    }
                }

                OutlinedButton(
                    onClick = onExitToMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = null, tint = DangerRed)
                    Spacer(Modifier.width(6.dp))
                    Text("Thoát Ra Menu Chính", color = DangerRed)
                }
            }
        }
    }
}
