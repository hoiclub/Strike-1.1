package com.example.game.map

import com.example.game.model.GameMap
import com.example.game.model.Team
import com.example.game.model.WeaponType

object DeathmatchMapBuilder {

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

        fun stairsZ(
            x1: Float, x2: Float,
            zStart: Float, zEnd: Float,
            yStart: Float, yEnd: Float,
            steps: Int,
            tex: BlockTexture
        ) {
            val dz = (zEnd - zStart) / steps
            val dy = (yEnd - yStart) / steps
            for (i in 0 until steps) {
                val sz1 = minOf(zStart + i * dz, zStart + (i + 1) * dz)
                val sz2 = maxOf(zStart + i * dz, zStart + (i + 1) * dz)
                val sy2 = yStart + (i + 1) * dy
                box(x1, yStart, sz1, x2, sy2, sz2, tex, solid = true, uv = 0.5f)
            }
        }

        // 1. Industrial Concrete Arena Ground (-26..26, -26..26)
        box(-26f, -0.5f, -26f, 26f, 0f, 26f, BlockTexture.CONCRETE_FLOOR, uv = 0.5f)

        // Outer Concrete Bunker Perimeter Walls with Hazard Stripe Trim
        box(-27f, 0f, -27f, 27f, 6.8f, -26f, BlockTexture.BUNKER_WALL, uv = 0.4f)
        box(-27f, 0f, 26f, 27f, 6.8f, 27f, BlockTexture.BUNKER_WALL, uv = 0.4f)
        box(-27f, 0f, -26f, -26f, 6.8f, 26f, BlockTexture.BUNKER_WALL, uv = 0.4f)
        box(26f, 0f, -26f, 27f, 6.8f, 26f, BlockTexture.BUNKER_WALL, uv = 0.4f)

        // Hazard Stripe Trim Bands
        box(-26f, 0f, -25.95f, 26f, 0.55f, -25.9f, BlockTexture.HAZARD_STRIPE, solid = false, uv = 0.8f)
        box(-26f, 0f, 25.9f, 26f, 0.55f, 25.95f, BlockTexture.HAZARD_STRIPE, solid = false, uv = 0.8f)

        // 2. Central Elevated Crossfire Sniper Bunker Platform (-5..5, -4..4, Y = 2.6)
        box(-4.5f, 0f, -4.5f, 4.5f, 2.5f, 4.5f, BlockTexture.BUNKER_WALL, uv = 0.4f)
        box(-4.8f, 2.4f, -4.8f, 4.8f, 2.7f, 4.8f, BlockTexture.METAL_GRATE, uv = 0.6f)
        // Low parapet cover on platform corners
        box(-4.8f, 2.7f, -4.8f, -2.5f, 3.55f, -4.3f, BlockTexture.HAZARD_STRIPE, uv = 0.6f)
        box(2.5f, 2.7f, 4.3f, 4.8f, 3.55f, 4.8f, BlockTexture.HAZARD_STRIPE, uv = 0.6f)
        // Stairs on North & South sides to climb Central Platform
        stairsZ(-2.0f, 2.0f, -10.0f, -4.5f, 0f, 2.7f, 8, BlockTexture.METAL_GRATE)
        stairsZ(-2.0f, 2.0f, 10.0f, 4.5f, 0f, 2.7f, 8, BlockTexture.METAL_GRATE)

        // 3. North Bunker Room (Z = -24..-14, X = -12..12)
        box(-12f, 0f, -15f, -4.5f, 4.8f, -13.8f, BlockTexture.BUNKER_WALL)
        box(4.5f, 0f, -15f, 12f, 4.8f, -13.8f, BlockTexture.BUNKER_WALL)
        box(-4.5f, 3.0f, -15f, 4.5f, 4.8f, -13.8f, BlockTexture.HAZARD_STRIPE)
        box(-12f, 4.5f, -25.8f, 12f, 5.1f, -13.8f, BlockTexture.METAL_GRATE, solid = false)

        // 4. South Bunker Room (Z = 14..24, X = -12..12)
        box(-12f, 0f, 13.8f, -4.5f, 4.8f, 15f, BlockTexture.BUNKER_WALL)
        box(4.5f, 0f, 13.8f, 12f, 4.8f, 15f, BlockTexture.BUNKER_WALL)
        box(-4.5f, 3.0f, 13.8f, 4.5f, 4.8f, 15f, BlockTexture.HAZARD_STRIPE)
        box(-12f, 4.5f, 13.8f, 12f, 5.1f, 25.8f, BlockTexture.METAL_GRATE, solid = false)

        // 5. West & East Side Catwalks & Crate Cover
        box(-20f, 0f, -9f, -17.5f, 4.5f, -6.5f, BlockTexture.BUNKER_WALL)
        box(-20f, 0f, 6.5f, -17.5f, 4.5f, 9f, BlockTexture.BUNKER_WALL)
        box(17.5f, 0f, -9f, 20f, 4.5f, -6.5f, BlockTexture.BUNKER_WALL)
        box(17.5f, 0f, 6.5f, 20f, 4.5f, 9f, BlockTexture.BUNKER_WALL)

        // Tactical crate clusters around mid-field
        box(-12f, 0f, -1.5f, -10f, 1.5f, 0.5f, BlockTexture.WOOD_CRATE)
        box(-11.8f, 1.5f, -1.3f, -10.2f, 2.8f, 0.3f, BlockTexture.WOOD_CRATE)
        box(10f, 0f, -0.5f, 12f, 1.5f, 1.5f, BlockTexture.WOOD_CRATE)
        box(10.2f, 1.5f, -0.3f, 11.8f, 2.8f, 1.3f, BlockTexture.WOOD_CRATE)
        box(-9f, 0f, -9f, -7.2f, 1.5f, -7.2f, BlockTexture.WOOD_CRATE)
        box(7.2f, 0f, 7.2f, 9f, 1.5f, 9f, BlockTexture.WOOD_CRATE)
        box(-9f, 0f, 7.2f, -7.2f, 1.5f, 9f, BlockTexture.WOOD_CRATE)
        box(7.2f, 0f, -9f, 9f, 1.5f, -7.2f, BlockTexture.WOOD_CRATE)

        val spawns = listOf(
            SpawnPoint(-21f, 0.05f, -21f, 45f, Team.COUNTER_TERRORIST),
            SpawnPoint(21f, 0.05f, -21f, -45f, Team.COUNTER_TERRORIST),
            SpawnPoint(0f, 0.05f, -21f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(-22f, 0.05f, 0f, 90f, null),
            SpawnPoint(22f, 0.05f, 0f, -90f, null),
            SpawnPoint(-21f, 0.05f, 21f, 135f, Team.TERRORIST),
            SpawnPoint(21f, 0.05f, 21f, -135f, Team.TERRORIST),
            SpawnPoint(0f, 0.05f, 21f, 180f, Team.TERRORIST),
            SpawnPoint(-14f, 0.05f, -10f, 45f, null),
            SpawnPoint(14f, 0.05f, 10f, -135f, null)
        )

        // Whole map is buyable in Deathmatch mode, plus pickups!
        val buyZones = listOf(
            ZoneBox(-26f, 0f, -26f, 26f, 6f, 26f, null)
        )

        val pickups = listOf(
            PickupSpawn(1, 0f, 2.8f, 0f, PickupKind.WEAPON, WeaponType.AWP),
            PickupSpawn(2, -14f, 0.1f, 0f, PickupKind.WEAPON, WeaponType.AK47),
            PickupSpawn(3, 14f, 0.1f, 0f, PickupKind.WEAPON, WeaponType.M4A1),
            PickupSpawn(4, 0f, 0.1f, -19f, PickupKind.WEAPON, WeaponType.XM1014),
            PickupSpawn(5, 0f, 0.1f, 19f, PickupKind.WEAPON, WeaponType.MP5_NAVY),
            PickupSpawn(6, -15f, 0.1f, -15f, PickupKind.MEDKIT),
            PickupSpawn(7, 15f, 0.1f, 15f, PickupKind.MEDKIT),
            PickupSpawn(8, -15f, 0.1f, 15f, PickupKind.ARMOR),
            PickupSpawn(9, 15f, 0.1f, -15f, PickupKind.ARMOR)
        )

        val waypoints = listOf(
            Waypoint(0, 0f, 0.05f, -20f, listOf(1, 2, 3), "NORTH_BUNKER"),
            Waypoint(1, -15f, 0.05f, -18f, listOf(0, 4), "NW_CORNER"),
            Waypoint(2, 15f, 0.05f, -18f, listOf(0, 5), "NE_CORNER"),
            Waypoint(3, 0f, 0.05f, -11f, listOf(0, 4, 5, 6), "NORTH_COURTYARD"),
            Waypoint(4, -14f, 0.05f, 0f, listOf(1, 3, 7, 8), "WEST_MID"),
            Waypoint(5, 14f, 0.05f, 0f, listOf(2, 3, 7, 9), "EAST_MID"),
            Waypoint(6, 0f, 2.75f, 0f, listOf(3, 7), "CENTER_SNIPER_TOP"),
            Waypoint(7, 0f, 0.05f, 11f, listOf(6, 4, 5, 8, 9, 10), "SOUTH_COURTYARD"),
            Waypoint(8, -15f, 0.05f, 18f, listOf(4, 7, 10), "SW_CORNER"),
            Waypoint(9, 15f, 0.05f, 18f, listOf(5, 7, 10), "SE_CORNER"),
            Waypoint(10, 0f, 0.05f, 20f, listOf(7, 8, 9), "SOUTH_BUNKER")
        )

        return GameMapData(
            mapType = GameMap.DM_CROSSFIRE,
            worldMinX = -26f,
            worldMaxX = 26f,
            worldMinZ = -26f,
            worldMaxZ = 26f,
            skyTopColor = floatArrayOf(0.18f, 0.22f, 0.30f),
            skyHorizonColor = floatArrayOf(0.55f, 0.45f, 0.38f),
            fogColor = floatArrayOf(0.36f, 0.34f, 0.32f),
            fogDensity = 0.011f,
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
