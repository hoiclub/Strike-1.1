import Foundation

enum Team: Int, CaseIterable, Codable {
    case terrorist = 0
    case counterTerrorist = 1

    var displayNameVi: String {
        switch self {
        case .terrorist: return "Khủng Bố (Terrorists)"
        case .counterTerrorist: return "Đặc Nhiệm (CT - CS 1.6)"
        }
    }

    var shortCode: String {
        switch self {
        case .terrorist: return "T"
        case .counterTerrorist: return "CT"
        }
    }

    var squadSubtitleVi: String {
        switch self {
        case .terrorist: return "Phoenix Connexion • Elite Crew • Guerilla"
        case .counterTerrorist: return "SEAL Team 6 • GSG-9 • SAS"
        }
    }
}

enum GameMap: Int, CaseIterable, Codable, Identifiable {
    case csItaly = 0
    case deDust2 = 1
    case csAssault = 2
    case fyIceworld = 3
    case dmCrossfire = 4
    case csMansion = 5

    var id: Int { rawValue }

    var wireName: String {
        switch self {
        case .csItaly: return "CS_ITALY"
        case .deDust2: return "DE_DUST2"
        case .csAssault: return "CS_ASSAULT"
        case .fyIceworld: return "FY_ICEWORLD"
        case .dmCrossfire: return "DM_CROSSFIRE"
        case .csMansion: return "CS_MANSION"
        }
    }

    static func fromWireName(_ name: String) -> GameMap {
        switch name {
        case "DE_DUST2": return .deDust2
        case "CS_ASSAULT": return .csAssault
        case "FY_ICEWORLD": return .fyIceworld
        case "DM_CROSSFIRE": return .dmCrossfire
        case "CS_MANSION": return .csMansion
        default: return .csItaly
        }
    }

    var title: String {
        switch self {
        case .csItaly: return "cs_italy"
        case .deDust2: return "de_dust2"
        case .csAssault: return "cs_assault"
        case .fyIceworld: return "fy_iceworld"
        case .dmCrossfire: return "dm_crossfire"
        case .csMansion: return "cs_mansion"
        }
    }

    var subtitleVi: String {
        switch self {
        case .csItaly: return "Phố Ý Cổ Điển • Giải Cứu Con Tin"
        case .deDust2: return "Sa Mạc Kinh Điển • Long A & Mid"
        case .csAssault: return "Nhà Kho Công Nghiệp • Cứu Con Tin"
        case .fyIceworld: return "Sân Băng Đối Kháng • Súng Rải Sẵn"
        case .dmCrossfire: return "Half-Life Deathmatch • Đấu Trường Cổ Điển"
        case .csMansion: return "Biệt Thự & Hầm Ngầm 3 Tầng • Nhiều Ngõ Ngách"
        }
    }

    var defaultMode: GameMode {
        switch self {
        case .fyIceworld, .dmCrossfire: return .deathmatch
        default: return .classicRescue
        }
    }
}

enum GameMode: Int, CaseIterable, Codable, Identifiable {
    case classicRescue = 0
    case deathmatch = 1

    var id: Int { rawValue }

    var wireName: String {
        switch self {
        case .classicRescue: return "CLASSIC_RESCUE"
        case .deathmatch: return "DEATHMATCH"
        }
    }

    static func fromWireName(_ name: String) -> GameMode {
        name == "DEATHMATCH" ? .deathmatch : .classicRescue
    }

    var titleVi: String {
        switch self {
        case .classicRescue: return "Cổ Điển 1.0 (Round & Mua Súng)"
        case .deathmatch: return "Deathmatch (Tự Do)"
        }
    }

    var descVi: String {
        switch self {
        case .classicRescue:
            return "Chia vòng đấu, Freeze Time mua súng, hồi sinh mỗi ván, cứu con tin hoặc tiêu diệt địch."
        case .deathmatch:
            return "Hồi sinh tức thì, nhặt súng & máu trên map hoặc mua nhanh bất cứ lúc nào, đua điểm Frag."
        }
    }
}

enum BotDifficulty: Int, CaseIterable, Codable, Identifiable {
    case easy = 0
    case normal = 1
    case hard = 2
    case expert = 3

    var id: Int { rawValue }

    var labelVi: String {
        switch self {
        case .easy: return "Dễ (Tập bắn)"
        case .normal: return "Chuẩn PC 1.0"
        case .hard: return "Cao Thủ"
        case .expert: return "Siêu Cấp (Pro)"
        }
    }

    var reactionTimeSec: Float {
        switch self {
        case .easy: return 0.65
        case .normal: return 0.38
        case .hard: return 0.22
        case .expert: return 0.13
        }
    }

    var aimInaccuracyDeg: Float {
        switch self {
        case .easy: return 8.5
        case .normal: return 4.8
        case .hard: return 2.5
        case .expert: return 1.2
        }
    }

    var burstLength: Int {
        switch self {
        case .easy: return 3
        case .normal: return 4
        case .hard: return 5
        case .expert: return 6
        }
    }

    var moveSpeedFactor: Float {
        switch self {
        case .easy: return 0.82
        case .normal: return 0.94
        case .hard: return 1.0
        case .expert: return 1.0
        }
    }
}

enum CosplayArchetype: Int, CaseIterable, Codable {
    case tCrimsonIdol = 0
    case tNeonKitty = 1
    case tVelvetRebel = 2
    case ctSwatCaptain = 3
    case ctCyberEnforcer = 4
    case ctTacticalAce = 5

    var label: String {
        switch self {
        case .tCrimsonIdol: return "Phoenix Connexion"
        case .tNeonKitty: return "Elite Crew"
        case .tVelvetRebel: return "Guerilla Warfare"
        case .ctSwatCaptain: return "SEAL Team 6"
        case .ctCyberEnforcer: return "GSG-9"
        case .ctTacticalAce: return "SAS"
        }
    }
}

struct MatchSetupConfig: Codable, Equatable {
    var map: GameMap = .csItaly
    var mode: GameMode = .classicRescue
    var playerTeam: Team = .counterTerrorist
    var terroristBots: Int = 5
    var ctBots: Int = 4
    var difficulty: BotDifficulty = .normal
    var startingMoney: Int = 800
    var roundTimeSec: Int = 180
    var maxRounds: Int = 15
    var fragLimit: Int = 30
}

enum MatchSetupStore {
    private static let key = "strike_ios_match_setup_v1"

    static func load() -> MatchSetupConfig {
        guard let data = UserDefaults.standard.data(forKey: key),
              let decoded = try? JSONDecoder().decode(MatchSetupConfig.self, from: data) else {
            return MatchSetupConfig()
        }
        return decoded
    }

    static func save(_ setup: MatchSetupConfig) {
        if let data = try? JSONEncoder().encode(setup) {
            UserDefaults.standard.set(data, forKey: key)
        }
    }
}
