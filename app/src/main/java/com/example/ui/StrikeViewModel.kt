package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ObjMapRepository
import com.example.data.SettingsRepository
import com.example.game.audio.RetroSoundEngine
import com.example.game.engine.GameEngine
import com.example.game.engine.HudSnapshot
import com.example.game.map.ObjMapMesh
import com.example.game.model.GameMap
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.game.model.TouchHudConfig
import com.example.game.net.LanMultiplayerManager
import com.example.game.net.LanUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AppScreen {
    MENU,
    CUSTOMIZE_CONTROLS,
    WIFI_LOBBY,
    GAME
}

data class MapLoadState(
    val isLoading: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "",
    val errorMessage: String? = null,
    val isLanHostStart: Boolean = false
)

class StrikeViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = SettingsRepository(application)
    val soundEngine = RetroSoundEngine()
    val lanManager = LanMultiplayerManager(application)
    val lanState: StateFlow<LanUiState> = lanManager.lanState

    private val _screen = MutableStateFlow(AppScreen.MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _returnScreenAfterCustomize = MutableStateFlow(AppScreen.MENU)
    private val _openSettingsTab = MutableStateFlow(false)
    val openSettingsTab: StateFlow<Boolean> = _openSettingsTab.asStateFlow()

    private val _matchSetup = MutableStateFlow(MatchSetupConfig())
    val matchSetup: StateFlow<MatchSetupConfig> = _matchSetup.asStateFlow()

    private val _touchHudConfig = MutableStateFlow(TouchHudConfig())
    val touchHudConfig: StateFlow<TouchHudConfig> = _touchHudConfig.asStateFlow()

    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val _mapLoadState = MutableStateFlow(MapLoadState())
    val mapLoadState: StateFlow<MapLoadState> = _mapLoadState.asStateFlow()

    private var mapLoadJob: Job? = null

    var activeEngine: GameEngine? = null
        private set

    init {
        soundEngine.start()
        viewModelScope.launch {
            repo.touchHudConfigFlow.collect { cfg ->
                _touchHudConfig.value = cfg
                soundEngine.enabled = cfg.soundEnabled
                soundEngine.masterVolume = cfg.masterVolume
                activeEngine?.hudConfig = cfg
            }
        }
        viewModelScope.launch {
            repo.matchSetupFlow.collect { saved ->
                _matchSetup.value = saved
            }
        }
    }

    fun updateMatchSetup(transform: (MatchSetupConfig) -> MatchSetupConfig) {
        val updated = transform(_matchSetup.value)
        _matchSetup.value = updated
        viewModelScope.launch {
            repo.saveMatchSetup(updated)
        }
    }

    fun updateTouchHudConfig(newConfig: TouchHudConfig) {
        _touchHudConfig.value = newConfig
        soundEngine.enabled = newConfig.soundEnabled
        soundEngine.masterVolume = newConfig.masterVolume
        activeEngine?.hudConfig = newConfig
        viewModelScope.launch {
            repo.saveTouchHudConfig(newConfig)
        }
    }

    fun resetTouchHudConfig() {
        viewModelScope.launch {
            repo.resetTouchHudConfig()
        }
    }

    fun startMatch() {
        lanManager.stopScanning()
        lanManager.disconnectAll()
        val setup = _matchSetup.value
        val cached = if (setup.map == GameMap.CS_ITALY) ObjMapRepository.getCachedMeshIfLoaded() else null
        if (setup.map != GameMap.CS_ITALY || cached != null) {
            launchSinglePlayerWithMesh(setup, cached)
            return
        }
        loadItalyAndLaunch(isLanHostStart = false) { mesh ->
            launchSinglePlayerWithMesh(setup, mesh)
        }
    }

    private fun launchSinglePlayerWithMesh(setup: MatchSetupConfig, objMesh: ObjMapMesh?) {
        val engine = GameEngine(setup, soundEngine, preloadedObjMesh = objMesh).apply {
            hudConfig = _touchHudConfig.value
        }
        activeEngine = engine
        _hudSnapshot.value = engine.buildHudSnapshot()
        _screen.value = AppScreen.GAME
    }

    private fun loadItalyAndLaunch(
        isLanHostStart: Boolean,
        onReady: suspend (ObjMapMesh) -> Unit
    ) {
        mapLoadJob?.cancel()
        mapLoadJob = viewModelScope.launch {
            _mapLoadState.value = MapLoadState(
                isLoading = true,
                progress = 0.15f,
                statusText = "Đang nạp bản đồ cs_italy...",
                errorMessage = null,
                isLanHostStart = isLanHostStart
            )
            try {
                val mesh = ObjMapRepository.loadCsItalyMesh(getApplication()) { progress, status ->
                    _mapLoadState.value = _mapLoadState.value.copy(
                        progress = progress,
                        statusText = status
                    )
                }
                _mapLoadState.value = MapLoadState()
                onReady(mesh)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _mapLoadState.value = _mapLoadState.value.copy(
                    isLoading = true,
                    errorMessage = "Không thể nạp bản đồ cs_italy.obj: ${t.message ?: "Lỗi dữ liệu"}"
                )
            }
        }
    }

    fun cancelMapLoad() {
        mapLoadJob?.cancel()
        mapLoadJob = null
        _mapLoadState.value = MapLoadState()
    }

    fun retryMapLoad() {
        val wasHost = _mapLoadState.value.isLanHostStart
        if (wasHost) {
            startHostWifiMatch()
        } else {
            startMatch()
        }
    }

    fun openWifiLobby() {
        _screen.value = AppScreen.WIFI_LOBBY
        lanManager.startScanning()
    }

    fun closeWifiLobby() {
        lanManager.stopScanning()
        lanManager.disconnectAll()
        _screen.value = AppScreen.MENU
    }

    fun hostWifiRoom() {
        val setup = _matchSetup.value
        lanManager.startHosting(lanState.value.localPlayerName, setup)
    }

    fun joinWifiRoom(hostIp: String, port: Int, preferredTeam: Team) {
        lanManager.joinRoom(
            hostIp = hostIp,
            port = port,
            playerName = lanState.value.localPlayerName,
            preferredTeam = preferredTeam,
            soundEngine = soundEngine,
            touchConfigProvider = { _touchHudConfig.value },
            onMatchStarted = { engine ->
                viewModelScope.launch(Dispatchers.Main) {
                    activeEngine = engine
                    _hudSnapshot.value = engine.buildHudSnapshot()
                    _screen.value = AppScreen.GAME
                }
            }
        )
    }

    fun startHostWifiMatch() {
        val lobbySetup = lanState.value.lobbyState?.setup ?: _matchSetup.value
        val cached = if (lobbySetup.map == GameMap.CS_ITALY) ObjMapRepository.getCachedMeshIfLoaded() else null
        if (lobbySetup.map == GameMap.CS_ITALY && cached == null) {
            loadItalyAndLaunch(isLanHostStart = true) { mesh ->
                val engine = lanManager.launchHostMatch(soundEngine, _touchHudConfig.value, mesh) ?: return@loadItalyAndLaunch
                activeEngine = engine
                _hudSnapshot.value = engine.buildHudSnapshot()
                _screen.value = AppScreen.GAME
            }
        } else {
            viewModelScope.launch {
                val engine = lanManager.launchHostMatch(soundEngine, _touchHudConfig.value, cached) ?: return@launch
                activeEngine = engine
                _hudSnapshot.value = engine.buildHudSnapshot()
                _screen.value = AppScreen.GAME
            }
        }
    }

    fun leaveWifiLobby() {
        lanManager.disconnectAll()
        lanManager.startScanning()
    }

    fun onHudSnapshotFromRender(snapshot: HudSnapshot) {
        _hudSnapshot.value = snapshot
    }

    fun openTouchCustomizer(fromGame: Boolean, openSettingsTab: Boolean = false) {
        _returnScreenAfterCustomize.value = if (fromGame) AppScreen.GAME else AppScreen.MENU
        _openSettingsTab.value = openSettingsTab
        activeEngine?.paused = true
        _screen.value = AppScreen.CUSTOMIZE_CONTROLS
    }

    fun closeTouchCustomizer() {
        val dest = _returnScreenAfterCustomize.value
        if (dest == AppScreen.GAME) {
            activeEngine?.paused = false
        }
        _screen.value = dest
    }

    fun exitMatchToMenu() {
        activeEngine?.paused = true
        activeEngine = null
        lanManager.disconnectAll()
        _screen.value = AppScreen.MENU
    }

    override fun onCleared() {
        super.onCleared()
        lanManager.stopScanning()
        lanManager.disconnectAll()
        soundEngine.stop()
    }
}
