package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.GameScreen
import com.example.ui.MainMenuScreen
import com.example.ui.StrikeViewModel
import com.example.ui.TouchCustomizerScreen
import com.example.ui.WifiMultiplayerScreen
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HlAmberGold
import com.example.ui.theme.StrikeClassicTheme
import com.example.ui.theme.TacticalBackground
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalSurfaceBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Immersive edge-to-edge tactical FPS presentation
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            StrikeClassicTheme {
                val vm: StrikeViewModel = viewModel()
                val screen by vm.screen.collectAsStateWithLifecycle()
                val setup by vm.matchSetup.collectAsStateWithLifecycle()
                val touchConfig by vm.touchHudConfig.collectAsStateWithLifecycle()
                val hud by vm.hudSnapshot.collectAsStateWithLifecycle()
                val openSettingsTab by vm.openSettingsTab.collectAsStateWithLifecycle()
                val lanState by vm.lanState.collectAsStateWithLifecycle()
                val mapLoadState by vm.mapLoadState.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    when (screen) {
                        AppScreen.MENU -> {
                            MainMenuScreen(
                                setup = setup,
                                onUpdateSetup = vm::updateMatchSetup,
                                onStartMatch = vm::startMatch,
                                onOpenTouchCustomizer = { vm.openTouchCustomizer(fromGame = false, openSettingsTab = false) },
                                onOpenSettings = { vm.openTouchCustomizer(fromGame = false, openSettingsTab = true) },
                                onOpenWifiMultiplayer = vm::openWifiLobby,
                                touchConfig = touchConfig,
                                onUpdateTouchConfig = vm::updateTouchHudConfig
                            )
                        }
                        AppScreen.CUSTOMIZE_CONTROLS -> {
                            TouchCustomizerScreen(
                                config = touchConfig,
                                initialShowSettings = openSettingsTab,
                                onSaveConfig = vm::updateTouchHudConfig,
                                onResetDefault = vm::resetTouchHudConfig,
                                onBack = vm::closeTouchCustomizer
                            )
                        }
                        AppScreen.WIFI_LOBBY -> {
                            WifiMultiplayerScreen(
                                lanState = lanState,
                                hostSetup = lanState.lobbyState?.setup ?: setup,
                                onPlayerNameChange = vm.lanManager::setLocalPlayerName,
                                onRefreshIp = vm.lanManager::refreshLocalIp,
                                onUpdateHostSetup = { transform ->
                                    if (lanState.lobbyState != null) {
                                        vm.lanManager.updateHostSetup(transform)
                                    } else {
                                        vm.updateMatchSetup(transform)
                                    }
                                },
                                onHostRoom = vm::hostWifiRoom,
                                onJoinRoom = vm::joinWifiRoom,
                                onSwitchLobbyTeam = vm.lanManager::setLocalLobbyTeam,
                                onStartLanMatch = vm::startHostWifiMatch,
                                onLeaveLobby = vm::leaveWifiLobby,
                                onBack = vm::closeWifiLobby
                            )
                        }
                        AppScreen.GAME -> {
                            val engine = vm.activeEngine
                            if (engine != null) {
                                GameScreen(
                                    engine = engine,
                                    hud = hud,
                                    touchConfig = touchConfig,
                                    onHudSnapshot = vm::onHudSnapshotFromRender,
                                    onToggleAutoAimLock = {
                                        vm.updateTouchHudConfig(touchConfig.copy(autoAimLock = !touchConfig.autoAimLock))
                                    },
                                    onOpenTouchCustomizer = { vm.openTouchCustomizer(fromGame = true, openSettingsTab = false) },
                                    onExitToMenu = vm::exitMatchToMenu
                                )
                            } else {
                                MainMenuScreen(
                                    setup = setup,
                                    onUpdateSetup = vm::updateMatchSetup,
                                    onStartMatch = vm::startMatch,
                                    onOpenTouchCustomizer = { vm.openTouchCustomizer(fromGame = false, openSettingsTab = false) },
                                    onOpenSettings = { vm.openTouchCustomizer(fromGame = false, openSettingsTab = true) },
                                    onOpenWifiMultiplayer = vm::openWifiLobby,
                                    touchConfig = touchConfig,
                                    onUpdateTouchConfig = vm::updateTouchHudConfig
                                )
                            }
                        }
                    }

                    if (mapLoadState.isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xCC070A0E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 400.dp)
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                color = TacticalSurface,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (mapLoadState.errorMessage != null) DangerRed else HlAmberGold
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (mapLoadState.errorMessage != null) "LỖI NẠP BẢN ĐỒ" else "ĐANG NẠP CS_ITALY (OBJ 3D)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (mapLoadState.errorMessage != null) DangerRed else HlAmberGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (mapLoadState.errorMessage == null) {
                                        LinearProgressIndicator(
                                            progress = { mapLoadState.progress.coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = HlAmberGold,
                                            trackColor = TacticalSurfaceBorder
                                        )
                                    }
                                    Text(
                                        text = mapLoadState.errorMessage ?: mapLoadState.statusText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (mapLoadState.errorMessage != null) TextPrimary else TextSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(onClick = vm::cancelMapLoad) {
                                            Text("Hủy", color = TextPrimary)
                                        }
                                        if (mapLoadState.errorMessage != null) {
                                            Button(
                                                onClick = vm::retryMapLoad,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = HlAmberGold,
                                                    contentColor = TacticalBackground
                                                )
                                            ) {
                                                Text("Thử Lại", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
