import Foundation

enum HudControlId: String, CaseIterable, Codable, Identifiable {
    case joystick
    case fireRight
    case fireLeft
    case scopeAlt
    case reload
    case jump
    case crouch
    case useAction
    case dropWeapon
    case silencer
    case buyButton
    case weaponBar
    case scoreboard

    var id: String { rawValue }

    var labelVi: String {
        switch self {
        case .joystick: return "Cần Di Chuyển"
        case .fireRight: return "Nút Bắn (Phải)"
        case .fireLeft: return "Nút Bắn Phụ (Trái)"
        case .scopeAlt: return "Ngắm (Scope / ADS)"
        case .reload: return "Nạp Đạn (R)"
        case .jump: return "Nhảy"
        case .crouch: return "Ngồi (Crouch)"
        case .useAction: return "Tương Tác (E)"
        case .dropWeapon: return "Vứt Súng (G)"
        case .silencer: return "Giảm Thanh (SIL)"
        case .buyButton: return "Mua Súng (B)"
        case .weaponBar: return "Đổi Súng Nhanh"
        case .scoreboard: return "Bảng Điểm (TAB)"
        }
    }

    var shortLabel: String {
        switch self {
        case .joystick: return "Di Chuyển"
        case .fireRight: return "Bắn Phải"
        case .fireLeft: return "Bắn Trái"
        case .scopeAlt: return "Ngắm"
        case .reload: return "Nạp Đạn"
        case .jump: return "Nhảy"
        case .crouch: return "Ngồi"
        case .useAction: return "Tương Tác"
        case .dropWeapon: return "Vứt Súng"
        case .silencer: return "Giảm Thanh"
        case .buyButton: return "Mua Súng"
        case .weaponBar: return "Đổi Súng"
        case .scoreboard: return "Bảng Điểm"
        }
    }

    var defaultX: Double {
        switch self {
        case .joystick: return 0.12
        case .fireRight: return 0.86
        case .fireLeft: return 0.10
        case .scopeAlt: return 0.74
        case .reload: return 0.74
        case .jump: return 0.90
        case .crouch: return 0.90
        case .useAction: return 0.63
        case .dropWeapon: return 0.63
        case .silencer: return 0.74
        case .buyButton: return 0.26
        case .weaponBar: return 0.50
        case .scoreboard: return 0.50
        }
    }

    var defaultY: Double {
        switch self {
        case .joystick: return 0.68
        case .fireRight: return 0.66
        case .fireLeft: return 0.36
        case .scopeAlt: return 0.54
        case .reload: return 0.78
        case .jump: return 0.42
        case .crouch: return 0.86
        case .useAction: return 0.57
        case .dropWeapon: return 0.75
        case .silencer: return 0.34
        case .buyButton: return 0.80
        case .weaponBar: return 0.88
        case .scoreboard: return 0.14
        }
    }

    var defaultScale: Double {
        switch self {
        case .joystick: return 1.05
        case .fireRight: return 1.15
        case .fireLeft: return 0.88
        case .scopeAlt: return 0.95
        case .reload: return 0.90
        case .jump: return 0.92
        case .crouch: return 0.90
        case .useAction: return 0.95
        case .dropWeapon: return 0.88
        case .silencer: return 0.84
        case .buyButton: return 0.95
        case .weaponBar: return 0.95
        case .scoreboard: return 0.90
        }
    }

    var defaultOpacity: Double {
        switch self {
        case .fireRight, .useAction: return 0.90
        case .buyButton: return 0.92
        case .weaponBar: return 0.88
        case .fireLeft: return 0.75
        case .scoreboard: return 0.80
        default: return 0.85
        }
    }

    var canHide: Bool {
        switch self {
        case .joystick, .fireRight, .buyButton, .weaponBar:
            return false
        default:
            return true
        }
    }
}

struct HudControlPlacement: Codable, Equatable {
    var xRatio: Double
    var yRatio: Double
    var scale: Double
    var opacity: Double
    var visible: Bool

    static func defaultFor(_ id: HudControlId) -> HudControlPlacement {
        HudControlPlacement(
            xRatio: id.defaultX,
            yRatio: id.defaultY,
            scale: id.defaultScale,
            opacity: id.defaultOpacity,
            visible: true
        )
    }
}

struct TouchHudConfig: Codable, Equatable {
    var placements: [String: HudControlPlacement] = TouchHudConfig.defaultPlacements()
    var lookSensitivity: Double = 1.0
    var autoFire: Bool = false
    var aimAssist: Bool = true
    var autoAimLock: Bool = true
    var invertY: Bool = false
    var showFps: Bool = true
    var soundEnabled: Bool = true
    var masterVolume: Double = 0.85
    var leftHandedMode: Bool = false

    static func defaultPlacements() -> [String: HudControlPlacement] {
        var map: [String: HudControlPlacement] = [:]
        for id in HudControlId.allCases {
            map[id.rawValue] = HudControlPlacement.defaultFor(id)
        }
        return map
    }

    static let defaultConfig = TouchHudConfig()

    func placement(for id: HudControlId) -> HudControlPlacement {
        placements[id.rawValue] ?? HudControlPlacement.defaultFor(id)
    }
}

enum TouchHudConfigStore {
    private static let key = "strike_ios_touch_hud_v2"

    static func load() -> TouchHudConfig {
        guard let data = UserDefaults.standard.data(forKey: key),
              let decoded = try? JSONDecoder().decode(TouchHudConfig.self, from: data) else {
            return .defaultConfig
        }
        return decoded
    }

    static func save(_ config: TouchHudConfig) {
        if let data = try? JSONEncoder().encode(config) {
            UserDefaults.standard.set(data, forKey: key)
        }
    }
}
