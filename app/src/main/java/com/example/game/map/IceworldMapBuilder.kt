package com.example.game.map

import com.example.game.model.GameMap
import com.example.game.model.Team
import com.example.game.model.WeaponType

object IceworldMapBuilder {

    fun build(): GameMapData {
        val blocks = mutableListOf<MapBlock>()

        fun box(
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            tex: BlockTexture,
            solid: Boolean = true,
            uv: Float = 0.45f
        ) {
            blocks.add(MapBlock(x1, y1, z1, x2, y2, z2, tex, solid, uv))
        }

        // 1. Classic Symmetrical Ice Arena Ground (-20..20, -22..22)
        box(-20f, -0.5f, -22f, 20f, 0f, 22f, BlockTexture.ICE_FLOOR, uv = 0.55f)

        // Outer Snowy Perimeter Walls
        box(-21f, 0f, -23f, 21f, 5.8f, -22f, BlockTexture.SNOW_WALL, uv = 0.4f)
        box(-21f, 0f, 22f, 21f, 5.8f, 23f, BlockTexture.SNOW_WALL, uv = 0.4f)
        box(-21f, 0f, -22f, -20f, 5.8f, 22f, BlockTexture.SNOW_WALL, uv = 0.4f)
        box(20f, 0f, -22f, 21f, 5.8f, 22f, BlockTexture.SNOW_WALL, uv = 0.4f)

        // 2. Iconic 4 Symmetrical Ice Pillars
        box(-11.5f, 0f, -11.5f, -6.5f, 4.6f, -6.5f, BlockTexture.ICE_BLOCK, uv = 0.45f)
        box(6.5f, 0f, -11.5f, 11.5f, 4.6f, -6.5f, BlockTexture.ICE_BLOCK, uv = 0.45f)
        box(-11.5f, 0f, 6.5f, -6.5f, 4.6f, 11.5f, BlockTexture.ICE_BLOCK, uv = 0.45f)
        box(6.5f, 0f, 6.5f, 11.5f, 4.6f, 11.5f, BlockTexture.ICE_BLOCK, uv = 0.45f)

        // Central Ice Bunker Cover (low crouch/peek cover in dead center)
        box(-3.2f, 0f, -1.2f, 3.2f, 1.35f, 1.2f, BlockTexture.ICE_BLOCK, uv = 0.55f)
        // Side lane ice cover blocks
        box(-16.5f, 0f, -1.5f, -14.2f, 1.8f, 1.5f, BlockTexture.ICE_BLOCK, uv = 0.55f)
        box(14.2f, 0f, -1.5f, 16.5f, 1.8f, 1.5f, BlockTexture.ICE_BLOCK, uv = 0.55f)

        val spawns = listOf(
            // Terrorists (South Ice Spawn)
            SpawnPoint(-8f, 0f, 18f, 180f, Team.TERRORIST),
            SpawnPoint(-4f, 0f, 19f, 180f, Team.TERRORIST),
            SpawnPoint(0f, 0f, 18.5f, 180f, Team.TERRORIST),
            SpawnPoint(4f, 0f, 19f, 180f, Team.TERRORIST),
            SpawnPoint(8f, 0f, 18f, 180f, Team.TERRORIST),
            SpawnPoint(-14f, 0f, 17f, 180f, Team.TERRORIST),
            SpawnPoint(14f, 0f, 17f, 180f, Team.TERRORIST),
            // Counter-Terrorists (North Ice Spawn)
            SpawnPoint(-8f, 0f, -18f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(-4f, 0f, -19f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(0f, 0f, -18.5f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(4f, 0f, -19f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(8f, 0f, -18f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(-14f, 0f, -17f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(14f, 0f, -17f, 0f, Team.COUNTER_TERRORIST)
        )

        val buyZones = listOf(
            ZoneBox(-19f, 0f, 12f, 19f, 4f, 21f, Team.TERRORIST),
            ZoneBox(-19f, 0f, -21f, 19f, 4f, -12f, Team.COUNTER_TERRORIST)
        )

        // Classic fy_iceworld ground weapons laid out in front of both spawns + center power weapons!
        val pickups = listOf(
            PickupSpawn(1, -6f, 0f, 14f, PickupKind.WEAPON, WeaponType.AK47),
            PickupSpawn(2, -2f, 0f, 14f, PickupKind.WEAPON, WeaponType.MP5_NAVY),
            PickupSpawn(3, 2f, 0f, 14f, PickupKind.WEAPON, WeaponType.M3_SHOTGUN),
            PickupSpawn(4, 6f, 0f, 14f, PickupKind.WEAPON, WeaponType.AWP),
            PickupSpawn(5, -6f, 0f, -14f, PickupKind.WEAPON, WeaponType.M4A1),
            PickupSpawn(6, -2f, 0f, -14f, PickupKind.WEAPON, WeaponType.P90),
            PickupSpawn(7, 2f, 0f, -14f, PickupKind.WEAPON, WeaponType.XM1014),
            PickupSpawn(8, 6f, 0f, -14f, PickupKind.WEAPON, WeaponType.AWP),
            PickupSpawn(9, 0f, 0f, 4f, PickupKind.WEAPON, WeaponType.M249),
            PickupSpawn(10, 0f, 0f, -4f, PickupKind.ARMOR),
            PickupSpawn(11, -15f, 0f, 4f, PickupKind.MEDKIT),
            PickupSpawn(12, 15f, 0f, -4f, PickupKind.MEDKIT)
        )

        val waypoints = listOf(
            Waypoint(0, 0f, 0f, 17f, listOf(1, 2, 3), "T_SPAWN"),
            Waypoint(1, -15f, 0f, 12f, listOf(0, 4, 5), "SW_CORNER"),
            Waypoint(2, 0f, 0f, 9f, listOf(0, 5, 6), "SOUTH_MID"),
            Waypoint(3, 15f, 0f, 12f, listOf(0, 6, 7), "SE_CORNER"),
            Waypoint(4, -15f, 0f, -12f, listOf(1, 8, 9), "NW_CORNER"),
            Waypoint(5, -4f, 0f, 0f, listOf(1, 2, 8, 10), "MID_WEST"),
            Waypoint(6, 4f, 0f, 0f, listOf(2, 3, 10, 11), "MID_EAST"),
            Waypoint(7, 15f, 0f, -12f, listOf(3, 11, 9), "NE_CORNER"),
            Waypoint(8, -15f, 0f, 0f, listOf(4, 5, 9), "WEST_LANE"),
            Waypoint(9, 0f, 0f, -17f, listOf(4, 7, 10), "CT_SPAWN"),
            Waypoint(10, 0f, 0f, -9f, listOf(5, 6, 9), "NORTH_MID"),
            Waypoint(11, 15f, 0f, 0f, listOf(6, 7), "EAST_LANE")
        )

        return GameMapData(
            mapType = GameMap.FY_ICEWORLD,
            worldMinX = -19.5f,
            worldMaxX = 19.5f,
            worldMinZ = -21.5f,
            worldMaxZ = 21.5f,
            skyTopColor = floatArrayOf(0.55f, 0.80f, 0.96f),
            skyHorizonColor = floatArrayOf(0.84f, 0.93f, 0.99f),
            fogColor = floatArrayOf(0.82f, 0.91f, 0.97f),
            fogDensity = 0.010f,
            blocks = blocks,
            spawns = spawns,
            buyZones = buyZones,
            rescueZone = null,
            hostages = emptyList(),
            pickups = pickups,
            waypoints = waypoints
        )
    }
}
