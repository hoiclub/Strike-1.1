import Foundation

enum HudControlId: String, CaseIterable, Codable, Identifiable {
    case movePad
    case fireRight
    case fireLeft
    case jump
    case crouch
    case reload
    case scope
    case weaponSwitch
    case buy
    case useAction

    var id: String { rawValue }

    var labelVi: String {
        switch self {
        case .movePad: return "Di chuyển"
        case .fireRight: return "Bắn (Phải)"
        case .fireLeft: return "Bắn (Trái)"
        case .jump: return "Nhảy"
        case .crouch: return "Ngồi"
        case .reload: return "Nạp đạn"
        case .scope: return "Ngắm / Giảm thanh"
        case .weaponSwitch: return "Đổi súng"
        case .buy: return "Mua súng"
        case .useAction: return "Cứu / Nhặt"
        }
    }
}

struct HudControlPlacement: Codable, Equatable {
    var xRatio: Double
    var yRatio: Double
    var scale: Double
}

struct TouchHudConfig: Codable, Equatable {
    var placements: [String: HudControlPlacement]

    static let defaultConfig = TouchHudConfig(placements: [
        HudControlId.movePad.rawValue: HudControlPlacement(xRatio: 0.14, yRatio: 0.72, scale: 1.0),
        HudControlId.fireLeft.rawValue: HudControlPlacement(xRatio: 0.09, yRatio: 0.42, scale: 0.9),
        HudControlId.fireRight.rawValue: HudControlPlacement(xRatio: 0.86, yRatio: 0.69, scale: 1.1),
        HudControlId.jump.rawValue: HudControlPlacement(xRatio: 0.91, yRatio: 0.43, scale: 0.95),
        HudControlId.crouch.rawValue: HudControlPlacement(xRatio: 0.76, yRatio: 0.83, scale: 0.95),
        HudControlId.reload.rawValue: HudControlPlacement(xRatio: 0.75, yRatio: 0.61, scale: 0.95),
        HudControlId.scope.rawValue: HudControlPlacement(xRatio: 0.81, yRatio: 0.43, scale: 0.9),
        HudControlId.weaponSwitch.rawValue: HudControlPlacement(xRatio: 0.65, yRatio: 0.86, scale: 0.9),
        HudControlId.buy.rawValue: HudControlPlacement(xRatio: 0.25, yRatio: 0.14, scale: 0.95),
        HudControlId.useAction.rawValue: HudControlPlacement(xRatio: 0.64, yRatio: 0.67, scale: 0.95)
    ])

    func placement(for id: HudControlId) -> HudControlPlacement {
        placements[id.rawValue] ?? TouchHudConfig.defaultConfig.placements[id.rawValue]!
    }
}

enum TouchHudConfigStore {
    private static let key = "strike_ios_touch_hud_v1"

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
