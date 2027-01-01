import SwiftUI

enum AppScreenRoute {
    case mainMenu
    case wifiLobby
    case match
    case touchCustomizer
}

@main
struct StrikeApp: App {
    @StateObject private var coordinator = StrikeCoordinator()

    var body: some Scene {
        WindowGroup {
            RootContentView(coordinator: coordinator)
                .preferredColorScheme(.dark)
                .statusBarHidden(true)
        }
    }
}

@MainActor
final class StrikeCoordinator: ObservableObject {
    @Published var currentScreen: AppScreenRoute = .mainMenu
    @Published var setup: MatchSetupConfig = MatchSetupStore.load() {
        didSet {
            MatchSetupStore.save(setup)
        }
    }
    @Published var sensitivity: Float = 1.0
    @Published var autoAimEnabled: Bool = true
    @Published var soundEnabled: Bool = true
    @Published var showFps: Bool = true
    @Published var touchHudConfig: TouchHudConfig = TouchHudConfigStore.load()

    @Published var activeEngine: GameEngine?
    @Published var cachedItalyMesh: ObjMapMesh?
    @Published var isLoadingMap: Bool = false

    let soundEngine = RetroSoundEngine()
    let lanManager = LanMultiplayerManager()

    init() {
        sensitivity = Float(touchHudConfig.lookSensitivity)
        autoAimEnabled = touchHudConfig.autoAimLock
        soundEnabled = touchHudConfig.soundEnabled
        showFps = touchHudConfig.showFps
        soundEngine.enabled = soundEnabled
        soundEngine.start()
        lanManager.onStartClientMatch = { [weak self] payload in
            self?.launchLanClientMatch(payload: payload)
        }
        Task.detached(priority: .utility) { [weak self] in
            if let mesh = ObjMapLoader.loadBundledItaly() {
                await MainActor.run {
                    self?.cachedItalyMesh = mesh
                }
            }
        }
    }

    func startSinglePlayerMatch() {
        lanManager.leaveOrStop()
        isLoadingMap = true
        let cfg = setup
        Task.detached(priority: .userInitiated) { [weak self] in
            guard let self else { return }
            let italyMesh = await self.ensureItalyMeshIfNeeded(map: cfg.map)
            await MainActor.run {
                let engine = GameEngine(
                    setup: cfg,
                    soundEngine: self.soundEngine,
                    preloadedObjMesh: italyMesh
                )
                engine.autoAimLockEnabled = self.autoAimEnabled
                self.activeEngine = engine
                self.isLoadingMap = false
                self.currentScreen = .match
            }
        }
    }

    func startLanHostMatch() {
        guard let lobby = lanManager.uiState.lobbyState else { return }
        let cfg = lobby.setup
        isLoadingMap = true
        Task.detached(priority: .userInitiated) { [weak self] in
            guard let self else { return }
            let italyMesh = await self.ensureItalyMeshIfNeeded(map: cfg.map)
            await MainActor.run {
                let engine = self.lanManager.buildHostMatchEngine(
                    setup: cfg,
                    lobbyPlayers: lobby.players,
                    soundEngine: self.soundEngine,
                    preloadedObjMesh: italyMesh
                )
                engine.autoAimLockEnabled = self.autoAimEnabled
                self.activeEngine = engine
                self.lanManager.attachHostEngine(engine, setup: cfg, lobbyPlayers: lobby.players)
                self.isLoadingMap = false
                self.currentScreen = .match
            }
        }
    }

    func launchLanClientMatch(payload: LanMatchStartPayload) {
        isLoadingMap = true
        Task.detached(priority: .userInitiated) { [weak self] in
            guard let self else { return }
            let italyMesh = await self.ensureItalyMeshIfNeeded(map: payload.setup.map)
            await MainActor.run {
                let engine = self.lanManager.buildClientMirrorEngine(
                    payload: payload,
                    soundEngine: self.soundEngine,
                    preloadedObjMesh: italyMesh
                )
                engine.autoAimLockEnabled = self.autoAimEnabled
                self.activeEngine = engine
                self.lanManager.attachClientEngine(engine)
                self.isLoadingMap = false
                self.currentScreen = .match
            }
        }
    }

    func exitMatchToMenu() {
        lanManager.leaveOrStop()
        activeEngine = nil
        currentScreen = .mainMenu
    }

    func saveTouchConfig(_ config: TouchHudConfig) {
        touchHudConfig = config
        TouchHudConfigStore.save(config)
    }

    private func ensureItalyMeshIfNeeded(map: GameMap) async -> ObjMapMesh? {
        guard map == .csItaly else { return nil }
        if let cached = await MainActor.run(body: { self.cachedItalyMesh }) {
            return cached
        }
        let parsed = ObjMapLoader.loadBundledItaly()
        await MainActor.run {
            self.cachedItalyMesh = parsed
        }
        return parsed
    }
}

struct RootContentView: View {
    @ObservedObject var coordinator: StrikeCoordinator

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()
            switch coordinator.currentScreen {
            case .mainMenu:
                MainMenuView(coordinator: coordinator)
            case .wifiLobby:
                WifiLobbyView(coordinator: coordinator)
            case .match:
                if let engine = coordinator.activeEngine {
                    GameView(coordinator: coordinator, engine: engine)
                } else {
                    ProgressView("Đang nạp trận đấu...")
                        .tint(.orange)
                        .foregroundStyle(.white)
                }
            case .touchCustomizer:
                TouchCustomizerView(coordinator: coordinator)
            }

            if coordinator.isLoadingMap {
                ZStack {
                    Color.black.opacity(0.75).ignoresSafeArea()
                    VStack(spacing: 14) {
                        ProgressView()
                            .scaleEffect(1.4)
                            .tint(.orange)
                        Text("Đang tải bản đồ 3D...")
                            .font(.headline)
                            .foregroundStyle(.white)
                    }
                    .padding(24)
                    .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 16))
                }
            }
        }
    }
}
