package com.example.game.model

enum class Team(
    val displayNameVi: String,
    val shortCode: String,
    val squadSubtitleVi: String
) {
    TERRORIST(
        displayNameVi = "Khủng Bố (Terrorists)",
        shortCode = "T",
        squadSubtitleVi = "Phoenix Connexion • Elite Crew • Guerilla"
    ),
    COUNTER_TERRORIST(
        displayNameVi = "Đặc Nhiệm (CT - CS 1.6)",
        shortCode = "CT",
        squadSubtitleVi = "SEAL Team 6 • GSG-9 • SAS"
    )
}

enum class GameMap(
    val mapId: String,
    val title: String,
    val subtitleVi: String,
    val defaultMode: GameMode
) {
    CS_ITALY(
        mapId = "cs_italy",
        title = "cs_italy",
        subtitleVi = "Phố Ý Cổ Điển • Giải Cứu Con Tin",
        defaultMode = GameMode.CLASSIC_RESCUE
    ),
    DE_DUST2(
        mapId = "de_dust2",
        title = "de_dust2",
        subtitleVi = "Sa Mạc Kinh Điển • Long A & Mid",
        defaultMode = GameMode.CLASSIC_RESCUE
    ),
    CS_ASSAULT(
        mapId = "cs_assault",
        title = "cs_assault",
        subtitleVi = "Nhà Kho Công Nghiệp • Cứu Con Tin",
        defaultMode = GameMode.CLASSIC_RESCUE
    ),
    FY_ICEWORLD(
        mapId = "fy_iceworld",
        title = "fy_iceworld",
        subtitleVi = "Sân Băng Đối Kháng • Súng Rải Sẵn",
        defaultMode = GameMode.DEATHMATCH
    ),
    DM_CROSSFIRE(
        mapId = "dm_crossfire",
        title = "dm_crossfire",
        subtitleVi = "Half-Life Deathmatch • Đấu Trường Cổ Điển",
        defaultMode = GameMode.DEATHMATCH
    ),
    CS_MANSION(
        mapId = "cs_mansion",
        title = "cs_mansion",
        subtitleVi = "Biệt Thự & Hầm Ngầm 3 Tầng • Nhiều Ngõ Ngách",
        defaultMode = GameMode.CLASSIC_RESCUE
    )
}

enum class GameMode(val titleVi: String, val descVi: String) {
    CLASSIC_RESCUE(
        titleVi = "Cổ Điển 1.0 (Round & Mua Súng)",
        descVi = "Chia vòng đấu, Freeze Time mua súng, hồi sinh mỗi ván, cứu con tin hoặc tiêu diệt địch."
    ),
    DEATHMATCH(
        titleVi = "Deathmatch (Tự Do)",
        descVi = "Hồi sinh tức thì, nhặt súng & máu trên map hoặc mua nhanh bất cứ lúc nào, đua điểm Frag."
    )
}

enum class BotDifficulty(
    val labelVi: String,
    val reactionTimeSec: Float,
    val aimInaccuracyDeg: Float,
    val burstLength: Int,
    val moveSpeedFactor: Float
) {
    EASY("Dễ (Tập bắn)", 0.65f, 8.5f, 3, 0.82f),
    NORMAL("Chuẩn PC 1.0", 0.38f, 4.8f, 4, 0.94f),
    HARD("Cao Thủ", 0.22f, 2.5f, 5, 1.0f),
    EXPERT("Siêu Cấp (Pro)", 0.13f, 1.2f, 6, 1.0f)
}

enum class CosplayArchetype(val label: String) {
    // Classic CS 1.6 Terrorist Factions
    T_CRIMSON_IDOL("Phoenix Connexion"),
    T_NEON_KITTY("Elite Crew"),
    T_VELVET_REBEL("Guerilla Warfare"),
    // Classic CS 1.6 Counter-Terrorist Factions
    CT_SWAT_CAPTAIN("SEAL Team 6"),
    CT_CYBER_ENFORCER("GSG-9"),
    CT_TACTICAL_ACE("SAS")
}

data class MatchSetupConfig(
    val map: GameMap = GameMap.CS_ITALY,
    val mode: GameMode = GameMode.CLASSIC_RESCUE,
    val playerTeam: Team = Team.COUNTER_TERRORIST,
    val terroristBots: Int = 5,
    val ctBots: Int = 4,
    val difficulty: BotDifficulty = BotDifficulty.NORMAL,
    val startingMoney: Int = 800,
    val roundTimeSec: Int = 180,
    val maxRounds: Int = 15,
    val fragLimit: Int = 30
)
