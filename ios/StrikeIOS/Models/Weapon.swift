import Foundation

enum WeaponCategory: Int, CaseIterable, Identifiable {
    case pistol = 1
    case shotgun = 2
    case smg = 3
    case rifle = 4
    case machineGun = 5
    case equipment = 8

    var id: Int { rawValue }

    var labelVi: String {
        switch self {
        case .pistol: return "1. Súng lục (Pistols)"
        case .shotgun: return "2. Shotgun"
        case .smg: return "3. Tiểu liên (SMGs)"
        case .rifle: return "4. Súng trường (Rifles)"
        case .machineGun: return "5. Trung liên (MG)"
        case .equipment: return "8. Trang bị (Equip)"
        }
    }
}

enum WeaponSlot: Int, CaseIterable, Codable {
    case primary = 0
    case secondary = 1
    case knife = 2
    case grenade = 3
}

enum TeamRestriction {
    case both
    case terroristOnly
    case ctOnly
}

struct WeaponSpec {
    let displayName: String
    let shortCode: String
    let category: WeaponCategory?
    let slot: WeaponSlot
    let price: Int
    let teamRestriction: TeamRestriction
    let damage: Int
    let armorPenetration: Float
    let fireRateRpm: Float
    let clipSize: Int
    let maxReserve: Int
    let reloadTimeSec: Float
    let baseSpread: Float
    let moveSpreadPenalty: Float
    let recoilKick: Float
    let automatic: Bool
    let pellets: Int
    let hasScope: Bool
    let scopeFov1: Float
    let scopeFov2: Float
    let hasSilencer: Bool
    let moveSpeedMult: Float
    let ammoPrice: Int
    let ammoPerBuy: Int
    let killReward: Int
}

enum WeaponType: Int, CaseIterable, Codable, Identifiable {
    case knife = 0
    case glock18 = 1
    case usp45 = 2
    case p228 = 3
    case deagle = 4
    case fiveSeven = 5
    case elites = 6
    case m3Shotgun = 7
    case xm1014 = 8
    case tmp = 9
    case mac10 = 10
    case mp5Navy = 11
    case ump45 = 12
    case p90 = 13
    case galil = 14
    case famas = 15
    case ak47 = 16
    case m4a1 = 17
    case sg552 = 18
    case aug = 19
    case scout = 20
    case awp = 21
    case m249 = 22
    case heGrenade = 23
    case smokeGrenade = 24

    var id: Int { rawValue }

    var spec: WeaponSpec {
        switch self {
        case .knife:
            return WeaponSpec(displayName: "Combat Knife", shortCode: "KNIFE", category: nil, slot: .knife, price: 0, teamRestriction: .both, damage: 55, armorPenetration: 0.85, fireRateRpm: 140, clipSize: 0, maxReserve: 0, reloadTimeSec: 0, baseSpread: 0.001, moveSpreadPenalty: 0, recoilKick: 0.3, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.10, ammoPrice: 60, ammoPerBuy: 30, killReward: 1500)
        case .glock18:
            return WeaponSpec(displayName: "9x19mm Sidearm (Glock-18)", shortCode: "GLOCK", category: .pistol, slot: .secondary, price: 400, teamRestriction: .both, damage: 25, armorPenetration: 0.47, fireRateRpm: 400, clipSize: 20, maxReserve: 120, reloadTimeSec: 1.8, baseSpread: 0.014, moveSpreadPenalty: 0.015, recoilKick: 1.2, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.04, ammoPrice: 20, ammoPerBuy: 20, killReward: 300)
        case .usp45:
            return WeaponSpec(displayName: "K&M .45 Tactical (USP)", shortCode: "USP", category: .pistol, slot: .secondary, price: 500, teamRestriction: .both, damage: 32, armorPenetration: 0.50, fireRateRpm: 350, clipSize: 12, maxReserve: 100, reloadTimeSec: 1.9, baseSpread: 0.010, moveSpreadPenalty: 0.014, recoilKick: 1.5, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: true, moveSpeedMult: 1.04, ammoPrice: 25, ammoPerBuy: 12, killReward: 300)
        case .p228:
            return WeaponSpec(displayName: "228 Compact", shortCode: "P228", category: .pistol, slot: .secondary, price: 600, teamRestriction: .both, damage: 34, armorPenetration: 0.65, fireRateRpm: 380, clipSize: 13, maxReserve: 52, reloadTimeSec: 1.9, baseSpread: 0.012, moveSpreadPenalty: 0.014, recoilKick: 1.7, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.04, ammoPrice: 50, ammoPerBuy: 13, killReward: 300)
        case .deagle:
            return WeaponSpec(displayName: "Night Hawk .50C (Deagle)", shortCode: "DEAGLE", category: .pistol, slot: .secondary, price: 650, teamRestriction: .both, damage: 54, armorPenetration: 0.93, fireRateRpm: 240, clipSize: 7, maxReserve: 35, reloadTimeSec: 2.0, baseSpread: 0.011, moveSpreadPenalty: 0.025, recoilKick: 3.6, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.02, ammoPrice: 40, ammoPerBuy: 7, killReward: 300)
        case .fiveSeven:
            return WeaponSpec(displayName: "ES Five-SeveN", shortCode: "FIVE-7", category: .pistol, slot: .secondary, price: 750, teamRestriction: .ctOnly, damage: 28, armorPenetration: 0.85, fireRateRpm: 420, clipSize: 20, maxReserve: 100, reloadTimeSec: 2.0, baseSpread: 0.011, moveSpreadPenalty: 0.014, recoilKick: 1.4, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.04, ammoPrice: 50, ammoPerBuy: 20, killReward: 300)
        case .elites:
            return WeaponSpec(displayName: ".40 Dual Elites", shortCode: "ELITES", category: .pistol, slot: .secondary, price: 800, teamRestriction: .terroristOnly, damage: 31, armorPenetration: 0.52, fireRateRpm: 520, clipSize: 30, maxReserve: 120, reloadTimeSec: 2.5, baseSpread: 0.015, moveSpreadPenalty: 0.016, recoilKick: 1.5, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.03, ammoPrice: 25, ammoPerBuy: 30, killReward: 300)
        case .m3Shotgun:
            return WeaponSpec(displayName: "Leone 12 Gauge Super (M3)", shortCode: "M3", category: .shotgun, slot: .primary, price: 1700, teamRestriction: .both, damage: 20, armorPenetration: 0.50, fireRateRpm: 68, clipSize: 8, maxReserve: 32, reloadTimeSec: 2.4, baseSpread: 0.068, moveSpreadPenalty: 0.012, recoilKick: 4.2, automatic: false, pellets: 8, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 0.95, ammoPrice: 65, ammoPerBuy: 8, killReward: 900)
        case .xm1014:
            return WeaponSpec(displayName: "Leone YG1265 Auto (XM1014)", shortCode: "XM1014", category: .shotgun, slot: .primary, price: 3000, teamRestriction: .both, damage: 17, armorPenetration: 0.55, fireRateRpm: 240, clipSize: 7, maxReserve: 32, reloadTimeSec: 2.5, baseSpread: 0.075, moveSpreadPenalty: 0.015, recoilKick: 3.4, automatic: true, pellets: 7, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 0.95, ammoPrice: 65, ammoPerBuy: 8, killReward: 900)
        case .tmp:
            return WeaponSpec(displayName: "Schmidt Machine Pistol (TMP)", shortCode: "TMP", category: .smg, slot: .primary, price: 1250, teamRestriction: .ctOnly, damage: 23, armorPenetration: 0.50, fireRateRpm: 840, clipSize: 30, maxReserve: 120, reloadTimeSec: 2.0, baseSpread: 0.019, moveSpreadPenalty: 0.013, recoilKick: 0.95, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.03, ammoPrice: 20, ammoPerBuy: 30, killReward: 600)
        case .mac10:
            return WeaponSpec(displayName: "Ingram MAC-10", shortCode: "MAC10", category: .smg, slot: .primary, price: 1400, teamRestriction: .terroristOnly, damage: 25, armorPenetration: 0.48, fireRateRpm: 850, clipSize: 30, maxReserve: 100, reloadTimeSec: 2.1, baseSpread: 0.023, moveSpreadPenalty: 0.015, recoilKick: 1.25, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.02, ammoPrice: 25, ammoPerBuy: 30, killReward: 600)
        case .mp5Navy:
            return WeaponSpec(displayName: "K&M Sub-Machine Gun (MP5)", shortCode: "MP5", category: .smg, slot: .primary, price: 1500, teamRestriction: .both, damage: 26, armorPenetration: 0.50, fireRateRpm: 750, clipSize: 30, maxReserve: 120, reloadTimeSec: 2.1, baseSpread: 0.018, moveSpreadPenalty: 0.016, recoilKick: 1.15, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.00, ammoPrice: 20, ammoPerBuy: 30, killReward: 600)
        case .ump45:
            return WeaponSpec(displayName: "K&M UMP45", shortCode: "UMP45", category: .smg, slot: .primary, price: 1700, teamRestriction: .both, damage: 31, armorPenetration: 0.62, fireRateRpm: 580, clipSize: 25, maxReserve: 100, reloadTimeSec: 2.3, baseSpread: 0.016, moveSpreadPenalty: 0.015, recoilKick: 1.45, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 0.99, ammoPrice: 25, ammoPerBuy: 25, killReward: 600)
        case .p90:
            return WeaponSpec(displayName: "ES C90 (P90)", shortCode: "P90", category: .smg, slot: .primary, price: 2350, teamRestriction: .both, damage: 23, armorPenetration: 0.69, fireRateRpm: 857, clipSize: 50, maxReserve: 100, reloadTimeSec: 2.6, baseSpread: 0.022, moveSpreadPenalty: 0.014, recoilKick: 1.1, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 0.98, ammoPrice: 60, ammoPerBuy: 50, killReward: 300)
        case .galil:
            return WeaponSpec(displayName: "IDF Defender (Galil)", shortCode: "GALIL", category: .rifle, slot: .primary, price: 2000, teamRestriction: .terroristOnly, damage: 31, armorPenetration: 0.75, fireRateRpm: 640, clipSize: 35, maxReserve: 90, reloadTimeSec: 2.3, baseSpread: 0.014, moveSpreadPenalty: 0.036, recoilKick: 1.95, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 0.92, ammoPrice: 60, ammoPerBuy: 35, killReward: 300)
        case .famas:
            return WeaponSpec(displayName: "Clarion 5.56 (FAMAS)", shortCode: "FAMAS", category: .rifle, slot: .primary, price: 2250, teamRestriction: .ctOnly, damage: 31, armorPenetration: 0.72, fireRateRpm: 680, clipSize: 25, maxReserve: 90, reloadTimeSec: 2.3, baseSpread: 0.012, moveSpreadPenalty: 0.034, recoilKick: 1.80, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 0.93, ammoPrice: 60, ammoPerBuy: 25, killReward: 300)
        case .ak47:
            return WeaponSpec(displayName: "CV-47 (AK-47)", shortCode: "AK-47", category: .rifle, slot: .primary, price: 2500, teamRestriction: .terroristOnly, damage: 36, armorPenetration: 0.775, fireRateRpm: 600, clipSize: 30, maxReserve: 90, reloadTimeSec: 2.2, baseSpread: 0.012, moveSpreadPenalty: 0.042, recoilKick: 2.35, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 0.90, ammoPrice: 80, ammoPerBuy: 30, killReward: 300)
        case .m4a1:
            return WeaponSpec(displayName: "Maverick M4A1 Carbine", shortCode: "M4A1", category: .rifle, slot: .primary, price: 3100, teamRestriction: .ctOnly, damage: 33, armorPenetration: 0.70, fireRateRpm: 666, clipSize: 30, maxReserve: 90, reloadTimeSec: 2.2, baseSpread: 0.010, moveSpreadPenalty: 0.036, recoilKick: 1.85, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: true, moveSpeedMult: 0.92, ammoPrice: 60, ammoPerBuy: 30, killReward: 300)
        case .sg552:
            return WeaponSpec(displayName: "Krieg 552 Commando", shortCode: "SG552", category: .rifle, slot: .primary, price: 3500, teamRestriction: .terroristOnly, damage: 34, armorPenetration: 0.80, fireRateRpm: 650, clipSize: 30, maxReserve: 90, reloadTimeSec: 2.3, baseSpread: 0.010, moveSpreadPenalty: 0.035, recoilKick: 1.9, automatic: true, pellets: 1, hasScope: true, scopeFov1: 44, scopeFov2: 44, hasSilencer: false, moveSpeedMult: 0.91, ammoPrice: 60, ammoPerBuy: 30, killReward: 300)
        case .aug:
            return WeaponSpec(displayName: "Bullpup (Steyr AUG)", shortCode: "AUG", category: .rifle, slot: .primary, price: 3500, teamRestriction: .ctOnly, damage: 33, armorPenetration: 0.78, fireRateRpm: 650, clipSize: 30, maxReserve: 90, reloadTimeSec: 2.4, baseSpread: 0.010, moveSpreadPenalty: 0.034, recoilKick: 1.8, automatic: true, pellets: 1, hasScope: true, scopeFov1: 44, scopeFov2: 44, hasSilencer: false, moveSpeedMult: 0.91, ammoPrice: 60, ammoPerBuy: 30, killReward: 300)
        case .scout:
            return WeaponSpec(displayName: "Schmidt Scout", shortCode: "SCOUT", category: .rifle, slot: .primary, price: 2750, teamRestriction: .both, damage: 75, armorPenetration: 0.88, fireRateRpm: 54, clipSize: 10, maxReserve: 90, reloadTimeSec: 2.3, baseSpread: 0.0015, moveSpreadPenalty: 0.025, recoilKick: 3.2, automatic: false, pellets: 1, hasScope: true, scopeFov1: 38, scopeFov2: 18, hasSilencer: false, moveSpeedMult: 1.04, ammoPrice: 80, ammoPerBuy: 10, killReward: 300)
        case .awp:
            return WeaponSpec(displayName: "Magnum Sniper Rifle (AWP)", shortCode: "AWP", category: .rifle, slot: .primary, price: 4750, teamRestriction: .both, damage: 115, armorPenetration: 0.975, fireRateRpm: 41, clipSize: 10, maxReserve: 30, reloadTimeSec: 2.8, baseSpread: 0.002, moveSpreadPenalty: 0.080, recoilKick: 5.5, automatic: false, pellets: 1, hasScope: true, scopeFov1: 36, scopeFov2: 16, hasSilencer: false, moveSpeedMult: 0.84, ammoPrice: 125, ammoPerBuy: 10, killReward: 300)
        case .m249:
            return WeaponSpec(displayName: "ES M249 Para", shortCode: "M249", category: .machineGun, slot: .primary, price: 5750, teamRestriction: .both, damage: 32, armorPenetration: 0.80, fireRateRpm: 750, clipSize: 100, maxReserve: 200, reloadTimeSec: 3.5, baseSpread: 0.022, moveSpreadPenalty: 0.048, recoilKick: 2.2, automatic: true, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 0.85, ammoPrice: 60, ammoPerBuy: 30, killReward: 300)
        case .heGrenade:
            return WeaponSpec(displayName: "HE Grenade", shortCode: "HE", category: .equipment, slot: .grenade, price: 300, teamRestriction: .both, damage: 98, armorPenetration: 0.70, fireRateRpm: 60, clipSize: 1, maxReserve: 0, reloadTimeSec: 0, baseSpread: 0, moveSpreadPenalty: 0, recoilKick: 0.5, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.06, ammoPrice: 60, ammoPerBuy: 1, killReward: 300)
        case .smokeGrenade:
            return WeaponSpec(displayName: "Smoke Grenade", shortCode: "SMOKE", category: .equipment, slot: .grenade, price: 300, teamRestriction: .both, damage: 0, armorPenetration: 0, fireRateRpm: 60, clipSize: 1, maxReserve: 0, reloadTimeSec: 0, baseSpread: 0, moveSpreadPenalty: 0, recoilKick: 0.4, automatic: false, pellets: 1, hasScope: false, scopeFov1: 45, scopeFov2: 20, hasSilencer: false, moveSpeedMult: 1.06, ammoPrice: 60, ammoPerBuy: 1, killReward: 300)
        }
    }

    func isAvailableFor(team: Team, isDeathmatch: Bool) -> Bool {
        if isDeathmatch { return true }
        switch spec.teamRestriction {
        case .both: return true
        case .terroristOnly: return team == .terrorist
        case .ctOnly: return team == .counterTerrorist
        }
    }

    var displayName: String { spec.displayName }
    var shortCode: String { spec.shortCode }
    var slot: WeaponSlot { spec.slot }
    var damage: Int { spec.damage }
    var clipSize: Int { spec.clipSize }
    var maxReserve: Int { spec.maxReserve }
    var fireRateRpm: Float { spec.fireRateRpm }
    var hasScope: Bool { spec.hasScope }
    var scopeFov1: Float { spec.scopeFov1 }
    var scopeFov2: Float { spec.scopeFov2 }
    var hasSilencer: Bool { spec.hasSilencer }
    var reloadTimeSec: Float { spec.reloadTimeSec }

    /// Max thin obstacle thickness (meters) a bullet from this heavy rifle can pierce.
    var wallPenetrationMaxThickness: Float {
        switch self {
        case .awp: return 0.90
        case .m249: return 0.65
        case .scout: return 0.60
        case .ak47: return 0.55
        case .sg552, .aug: return 0.48
        case .m4a1: return 0.45
        case .galil, .famas: return 0.36
        default: return 0
        }
    }

    /// Damage fraction retained after penetrating a thin obstacle.
    var wallPenetrationDamageMult: Float {
        switch self {
        case .awp: return 0.75
        case .scout: return 0.64
        case .m249: return 0.62
        case .ak47: return 0.60
        case .sg552, .aug: return 0.56
        case .m4a1: return 0.54
        case .galil, .famas: return 0.48
        default: return 0
        }
    }
}

final class WeaponInstance {
    let type: WeaponType
    var clipAmmo: Int
    var reserveAmmo: Int
    var silenced: Bool
    var burstMode: Bool = false

    init(type: WeaponType, clipAmmo: Int? = nil, reserveAmmo: Int? = nil, silenced: Bool? = nil) {
        self.type = type
        self.clipAmmo = clipAmmo ?? type.spec.clipSize
        self.reserveAmmo = reserveAmmo ?? type.spec.maxReserve
        self.silenced = silenced ?? (type == .usp45 || type == .m4a1 || type == .tmp)
    }
}
