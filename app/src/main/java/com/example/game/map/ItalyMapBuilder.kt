package com.example.game.map

import com.example.game.model.GameMap
import com.example.game.model.Team

data class ItalyRadarRect(
    val minX: Float,
    val minZ: Float,
    val maxX: Float,
    val maxZ: Float,
    val kind: Int // 0 = street/plaza, 1 = elevated/stairs, 2 = cellar/tunnel, 3 = rescue/hostage highlight, 4 = T-spawn highlight
)

/**
 * Real cs_italy layout backed directly by the downloaded 3D .obj mesh (1 unit = 1m, minY = 0.0m):
 * - CT Spawn Courtyard: (-17, 0.0, 42) [X=-21..-12, Z=34..50, Y=0.0m, open sky]
 * - CT-Market Ramp: (-12, 0.0, 35) -> (-7, 2.24, 20)
 * - Market Courtyard: (8, 2.03..2.24, 10) [X=2..18, Z=2..16]
 * - Mid Plaza: (-4, 2.03, -22) -> (-1, 2.03, -51) -> (-1, 4.06, -60) -> T Courtyard
 * - East Corridor (Long): (15, 2.24, -7) -> (18, 3.25..4.47, -22..-31) -> (16, 6.10, -47) -> T Courtyard
 * - West Route / Apartments: (-23, 0.45, 30) -> (-26, 2.03, 3) -> (-35, 3.25..6.10, -12..-28) -> (-29, 2.24, -43) -> T Courtyard
 * - T Spawn Courtyard: (6, 6.10, -54) [X=2..12, Z=-59..-49, Y=6.10m, open sky]
 * - Hostage House Floor 2: (14..24, 9.35, -62..-56), stairs at z=-64 (x=18..24), radio at (25.27, 10.16, -59.28)
 */
object ItalyMapBuilder {

    const val RADIO_X = 25.27f
    const val RADIO_Y = 10.16f
    const val RADIO_Z = -59.28f

    const val MARKET_CENTER_X = 13.5f
    const val MARKET_CENTER_Z = 9.0f

    // Top-down radar map regions synced with the real OBJ coordinates
    val radarRegions: List<ItalyRadarRect> = listOf(
        // CT Spawn Courtyard & Rescue Zone
        ItalyRadarRect(-21.5f, 34.0f, -12.0f, 50.0f, 0),
        ItalyRadarRect(-20.5f, 37.0f, -13.0f, 47.0f, 3),
        // CT-to-Market Ramp & West Balcony
        ItalyRadarRect(-13.5f, 18.0f, -6.5f, 35.0f, 1),
        ItalyRadarRect(-28.5f, 42.0f, -21.5f, 50.0f, 1),
        // Market Courtyard
        ItalyRadarRect(0.0f, 1.5f, 19.0f, 16.5f, 0),
        // East Long Ramp to T Spawn
        ItalyRadarRect(13.0f, -49.0f, 21.0f, 1.5f, 1),
        // Mid Plaza & Connector
        ItalyRadarRect(-9.0f, -53.0f, 10.0f, -10.0f, 0),
        ItalyRadarRect(-4.0f, -61.0f, 2.5f, -49.0f, 1),
        // West Corridor & Upper Apartments
        ItalyRadarRect(-30.5f, -5.0f, -22.0f, 34.0f, 2),
        ItalyRadarRect(-38.0f, -45.0f, -27.0f, -4.0f, 1),
        ItalyRadarRect(-29.0f, -55.0f, -4.0f, -46.0f, 0),
        // T Spawn Courtyard & Hostage House
        ItalyRadarRect(2.0f, -60.0f, 12.5f, -48.0f, 4),
        ItalyRadarRect(13.5f, -64.5f, 25.5f, -55.0f, 3)
    )

    fun build(objMesh: ObjMapMesh? = null): GameMapData {
        // Spawns placed strictly in clear outdoor courtyards verified on the real OBJ mesh
        val spawns = listOf(
            // CT Spawns inside open CT Courtyard (-17, 0.0, 42) facing -Z toward ramp & Market
            SpawnPoint(-17.0f, 0.05f, 42.0f, 180f, Team.COUNTER_TERRORIST),
            SpawnPoint(-15.0f, 0.05f, 42.0f, 180f, Team.COUNTER_TERRORIST),
            SpawnPoint(-19.0f, 0.05f, 42.0f, 180f, Team.COUNTER_TERRORIST),
            SpawnPoint(-17.0f, 0.05f, 45.0f, 180f, Team.COUNTER_TERRORIST),
            SpawnPoint(-15.0f, 0.05f, 45.0f, 180f, Team.COUNTER_TERRORIST),
            SpawnPoint(-19.0f, 0.05f, 39.0f, 180f, Team.COUNTER_TERRORIST),
            SpawnPoint(-15.0f, 0.05f, 39.0f, 180f, Team.COUNTER_TERRORIST),
            // Terrorist Spawns inside open T Courtyard (6, 6.10, -54) facing +Z toward Mid & Long
            SpawnPoint(6.0f, 6.15f, -54.0f, 0f, Team.TERRORIST),
            SpawnPoint(4.0f, 6.15f, -54.0f, 0f, Team.TERRORIST),
            SpawnPoint(8.0f, 6.15f, -54.0f, 0f, Team.TERRORIST),
            SpawnPoint(6.0f, 6.15f, -56.5f, 0f, Team.TERRORIST),
            SpawnPoint(8.5f, 6.15f, -56.5f, 0f, Team.TERRORIST),
            SpawnPoint(4.0f, 6.15f, -51.5f, 0f, Team.TERRORIST),
            SpawnPoint(8.0f, 6.15f, -51.5f, 0f, Team.TERRORIST)
        )

        val buyZones = listOf(
            ZoneBox(-21.5f, -0.5f, 34.0f, -12.0f, 4.0f, 50.0f, Team.COUNTER_TERRORIST),
            ZoneBox(1.5f, 5.5f, -60.0f, 12.0f, 10.0f, -48.0f, Team.TERRORIST)
        )

        val rescueZone = ZoneBox(-20.5f, -0.5f, 37.0f, -13.0f, 4.0f, 47.0f, Team.COUNTER_TERRORIST)

        // 3 Hostages upstairs in Hostage House Floor 2 (Y = 9.35m)
        val hostages = listOf(
            HostageSpawn(1, 16.0f, 9.38f, -61.0f, 0f),
            HostageSpawn(2, 20.0f, 9.38f, -61.0f, 0f),
            HostageSpawn(3, 22.0f, 9.38f, -56.5f, 180f)
        )

        // Connected 51-waypoint graph verified with clear line-of-sight across the real OBJ mesh
        val waypoints = listOf(
            // CT Courtyard & Bridge (0..3)
            Waypoint(0, -17.0f, 0.05f, 42.0f, listOf(1, 2, 3), "CT_SPAWN"),
            Waypoint(1, -14.0f, 0.05f, 42.0f, listOf(0, 4), "CT_COURTYARD_EAST"),
            Waypoint(2, -20.0f, 0.05f, 38.0f, listOf(0, 28), "CT_COURTYARD_WEST"),
            Waypoint(3, -21.0f, 0.05f, 45.0f, listOf(0, 27), "CT_BRIDGE_APPROACH"),

            // CT-Market Ramp & Market Square (4..12)
            Waypoint(4, -13.0f, 0.05f, 34.0f, listOf(1, 5), "CT_RAMP_FOOT"),
            Waypoint(5, -13.0f, 0.68f, 27.0f, listOf(4, 6), "CT_RAMP_MID"),
            Waypoint(6, -9.0f, 1.90f, 19.0f, listOf(5, 7), "CT_RAMP_TOP"),
            Waypoint(7, -8.0f, 2.08f, 11.5f, listOf(6, 8), "MARKET_WEST_ENTRY"),
            Waypoint(8, 2.0f, 2.28f, 11.5f, listOf(7, 9), "MARKET_NORTH"),
            Waypoint(9, 8.0f, 2.08f, 11.5f, listOf(8, 10), "MARKET_CENTER"),
            Waypoint(10, 8.0f, 2.08f, 4.0f, listOf(9, 11), "MARKET_SOUTH"),
            Waypoint(11, 8.0f, 2.08f, -9.5f, listOf(10, 12, 13), "MID_MARKET_ARCH"),
            Waypoint(12, 8.0f, 2.08f, -20.0f, listOf(11, 20), "MID_EAST_CORNER"),

            // East Long Ramp to T Courtyard (13..19)
            Waypoint(13, 19.5f, 2.08f, -9.5f, listOf(11, 14), "LONG_EAST_TURN"),
            Waypoint(14, 19.5f, 2.08f, -15.5f, listOf(13, 15), "LONG_EAST_FOOT"),
            Waypoint(15, 19.5f, 4.10f, -30.5f, listOf(14, 16), "LONG_EAST_RAMP"),
            Waypoint(16, 17.5f, 6.15f, -48.5f, listOf(15, 17), "LONG_EAST_TOP"),
            Waypoint(17, 13.0f, 6.15f, -51.0f, listOf(16, 18, 44), "T_LONG_DOOR"),
            Waypoint(18, 10.0f, 6.15f, -51.5f, listOf(17, 19), "T_COURTYARD_NORTH"),
            Waypoint(19, 8.0f, 6.15f, -55.0f, listOf(18, 26, 44), "T_SPAWN"),

            // Mid Plaza & Mid-to-T Tunnel Ramp (20..26)
            Waypoint(20, -4.0f, 2.08f, -18.0f, listOf(12, 21), "MID_PLAZA"),
            Waypoint(21, -3.0f, 2.08f, -29.0f, listOf(20, 22), "MID_SOUTH"),
            Waypoint(22, -4.0f, 2.08f, -45.0f, listOf(21, 23, 43), "MID_T_APPROACH"),
            Waypoint(23, -3.0f, 2.08f, -52.0f, listOf(22, 24), "MID_NORTH_TUNNEL"),
            Waypoint(24, -3.0f, 4.10f, -60.0f, listOf(23, 25), "T_WEST_RAMP"),
            Waypoint(25, 0.0f, 6.32f, -60.0f, listOf(24, 26), "T_WEST_RAMP_ELBOW"),
            Waypoint(26, 4.0f, 6.15f, -55.0f, listOf(25, 19), "T_WEST_RAMP_TOP"),

            // West Corridor & Upper Apartments (27..43)
            Waypoint(27, -25.0f, 2.28f, 44.0f, listOf(3), "CT_WEST_BALCONY"),
            Waypoint(28, -20.5f, 0.30f, 29.0f, listOf(2, 29), "WEST_RAMP_FOOT"),
            Waypoint(29, -24.5f, 2.08f, 17.5f, listOf(28, 30), "WEST_ARCH"),
            Waypoint(30, -24.5f, 2.08f, 2.5f, listOf(29, 31), "WEST_MARKET_SIDE"),
            Waypoint(31, -31.5f, 2.08f, -4.5f, listOf(30, 32), "WEST_CORRIDOR"),
            Waypoint(32, -36.5f, 2.08f, -7.5f, listOf(31, 33), "WEST_UP_RAMP"),
            Waypoint(33, -36.5f, 6.15f, -28.5f, listOf(32, 34), "WEST_TOP"),
            Waypoint(34, -32.0f, 6.15f, -32.0f, listOf(33, 35), "WEST_BALCONY_MID"),
            Waypoint(35, -26.0f, 6.32f, -32.0f, listOf(34, 36), "WEST_BALCONY_TURN"),
            Waypoint(36, -26.0f, 4.70f, -38.0f, listOf(35, 37), "WEST_DOWN_RAMP_TOP"),
            Waypoint(37, -30.0f, 3.30f, -38.0f, listOf(36, 38), "WEST_DOWN_RAMP_MID"),
            Waypoint(38, -30.0f, 2.28f, -42.0f, listOf(37, 39), "WEST_DOWN_RAMP_FOOT"),
            Waypoint(39, -26.0f, 2.28f, -52.0f, listOf(38, 40), "WEST_TUNNEL_BEND"),
            Waypoint(40, -21.5f, 2.28f, -53.5f, listOf(39, 41), "WEST_LOWER_PLAZA"),
            Waypoint(41, -17.5f, 2.28f, -53.5f, listOf(40, 42), "MID_T_TUNNEL"),
            Waypoint(42, -9.5f, 2.28f, -52.5f, listOf(41, 43), "MID_WEST_ARCH"),
            Waypoint(43, -9.5f, 2.28f, -46.5f, listOf(42, 22), "MID_WEST_CORNER"),

            // Hostage House Entry, Staircase, & Floor 2 (44..51)
            Waypoint(44, 10.5f, 6.15f, -52.0f, listOf(19, 17, 45), "HOSTAGE_YARD_WEST"),
            Waypoint(45, 24.0f, 6.15f, -52.0f, listOf(44, 46), "HOSTAGE_YARD_NORTH"),
            Waypoint(46, 24.0f, 6.15f, -55.5f, listOf(45, 47), "HOSTAGE_ENTRY_HALL"),
            Waypoint(47, 16.0f, 6.15f, -55.5f, listOf(46, 48), "HOSTAGE_HALL_WEST"),
            Waypoint(48, 16.0f, 6.15f, -61.5f, listOf(47, 49), "HOSTAGE_BACK_ROOM"),
            Waypoint(49, 18.5f, 6.32f, -63.5f, listOf(48, 50), "HOSTAGE_STAIR_FOOT"),
            Waypoint(50, 24.0f, 9.38f, -64.0f, listOf(49, 51), "HOSTAGE_STAIR_TOP"),
            Waypoint(51, 20.0f, 9.38f, -60.0f, listOf(50), "HOSTAGE_HOUSE_F2")
        )

        val minX = objMesh?.minX ?: -42.3f
        val maxX = objMesh?.maxX ?: 29.7f
        val minZ = objMesh?.minZ ?: -65.9f
        val maxZ = objMesh?.maxZ ?: 65.1f

        return GameMapData(
            mapType = GameMap.CS_ITALY,
            worldMinX = minX,
            worldMaxX = maxX,
            worldMinZ = minZ,
            worldMaxZ = maxZ,
            skyTopColor = floatArrayOf(0.608f, 0.729f, 0.820f),
            skyHorizonColor = floatArrayOf(0.608f, 0.729f, 0.820f),
            fogColor = floatArrayOf(0.788f, 0.745f, 0.663f),
            fogDensity = 0.0055f,
            blocks = emptyList(),
            spawns = spawns,
            buyZones = buyZones,
            rescueZone = rescueZone,
            hostages = hostages,
            pickups = emptyList(),
            waypoints = waypoints,
            objMesh = objMesh
        )
    }
}
