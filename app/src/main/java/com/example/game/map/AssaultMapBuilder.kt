package com.example.game.map

import com.example.game.model.GameMap
import com.example.game.model.Team
import com.example.game.model.WeaponType

object AssaultMapBuilder {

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

        // 1. Concrete Industrial Yard & Warehouse Floor (-28..28, -32..32)
        box(-28f, -0.5f, -32f, 28f, 0f, 32f, BlockTexture.CONCRETE_FLOOR, uv = 0.45f)

        // Outer Industrial Brick Perimeter
        box(-29f, 0f, -33f, 29f, 7.6f, -32f, BlockTexture.BRICK_WAREHOUSE, uv = 0.35f)
        box(-29f, 0f, 32f, 29f, 7.6f, 33f, BlockTexture.BRICK_WAREHOUSE, uv = 0.35f)
        box(-29f, 0f, -32f, -28f, 7.6f, 32f, BlockTexture.BRICK_WAREHOUSE, uv = 0.35f)
        box(28f, 0f, -32f, 29f, 7.6f, 32f, BlockTexture.BRICK_WAREHOUSE, uv = 0.35f)

        // 2. Exterior Street & CT Rescue Yard (West: X = -28..-1, Z = -32..32)
        // CT Hostage Rescue Zone Pad (South-West corner)
        box(-27.2f, 0.01f, 18.0f, -18.0f, 0.06f, 28.0f, BlockTexture.RESCUE_PAD, solid = false, uv = 0.25f)

        // Shipping Containers & Street Cover outside Warehouse
        box(-16.0f, 0f, 4.0f, -11.5f, 2.8f, 14.0f, BlockTexture.ROLLUP_DOOR, uv = 0.4f)
        box(-22.0f, 0f, -10.0f, -17.0f, 2.8f, -2.0f, BlockTexture.HAZARD_STRIPE, uv = 0.45f)
        box(-10.5f, 0f, -20.0f, -8.5f, 1.5f, -18.0f, BlockTexture.WOOD_CRATE)
        box(-18.5f, 0f, 12.0f, -16.8f, 1.5f, 13.7f, BlockTexture.WOOD_CRATE)

        // 3. Main Assault Warehouse Building (East: X = 0..28, Z = -25..24)
        // West Warehouse Wall (X = 0..1.4) with Main Front Bay Door (Z = 6..13) & North Back Door (Z = -19..-14)
        box(0f, 0f, -25f, 1.4f, 7.2f, -19.5f, BlockTexture.BRICK_WAREHOUSE)
        box(0f, 0f, -14.5f, 1.4f, 7.2f, 6.0f, BlockTexture.BRICK_WAREHOUSE)
        box(0f, 0f, 13.5f, 1.4f, 7.2f, 24.0f, BlockTexture.BRICK_WAREHOUSE)
        // Over-door steel headers & openable-style partial rollup shutters
        box(0f, 3.6f, -19.5f, 1.4f, 7.2f, -14.5f, BlockTexture.ROLLUP_DOOR)
        box(0f, 3.8f, 6.0f, 1.4f, 7.2f, 13.5f, BlockTexture.ROLLUP_DOOR)

        // South & North Warehouse Walls (with South alley side door X = 12..16)
        box(1.4f, 0f, 23.0f, 12.0f, 7.2f, 24.2f, BlockTexture.BRICK_WAREHOUSE)
        box(16.0f, 0f, 23.0f, 28.0f, 7.2f, 24.2f, BlockTexture.BRICK_WAREHOUSE)
        box(12.0f, 3.2f, 23.0f, 16.0f, 7.2f, 24.2f, BlockTexture.ROLLUP_DOOR)
        box(1.4f, 0f, -25.2f, 28.0f, 7.2f, -24.0f, BlockTexture.BRICK_WAREHOUSE)

        // Warehouse Roof (leaving light clearance, Y = 7.0..7.6)
        box(0f, 7.0f, -25.2f, 28.2f, 7.6f, 24.2f, BlockTexture.METAL_GRATE, solid = false, uv = 0.5f)

        // Warehouse Interior Crate Stacks
        box(7.5f, 0f, 0.0f, 10.5f, 2.2f, 3.0f, BlockTexture.WOOD_CRATE)
        box(10.5f, 0f, 0.5f, 12.5f, 1.5f, 2.5f, BlockTexture.WOOD_CRATE)
        box(6.5f, 0f, -12.0f, 9.0f, 2.0f, -9.5f, BlockTexture.WOOD_CRATE)
        box(13.5f, 0f, 14.0f, 16.0f, 1.8f, 16.5f, BlockTexture.WOOD_CRATE)

        // 4. Iconic 2nd-Floor Warehouse Catwalk & Hostage Control Room (Y = 3.2)
        box(16.0f, 3.0f, -24.0f, 28.0f, 3.35f, 6.0f, BlockTexture.METAL_GRATE, uv = 0.55f)
        // Catwalk Railing
        box(16.0f, 3.35f, -24.0f, 16.4f, 4.25f, 6.0f, BlockTexture.HAZARD_STRIPE, uv = 0.6f)
        // Stairs from Warehouse Ground up to Catwalk (X = 21..26, Z = 16 -> 6, Y = 0 -> 3.35)
        stairsZ(21.0f, 26.5f, 16.0f, 6.0f, 0f, 3.35f, 10, BlockTexture.METAL_GRATE)

        val spawns = listOf(
            // Terrorists (Inside Warehouse)
            SpawnPoint(22f, 3.35f, -14f, 180f, Team.TERRORIST),
            SpawnPoint(20f, 3.35f, -6f, -90f, Team.TERRORIST),
            SpawnPoint(18f, 0f, -16f, -90f, Team.TERRORIST),
            SpawnPoint(18f, 0f, 2f, -90f, Team.TERRORIST),
            SpawnPoint(22f, 0f, 18f, -90f, Team.TERRORIST),
            SpawnPoint(12f, 0f, -18f, -90f, Team.TERRORIST),
            SpawnPoint(10f, 0f, 10f, -90f, Team.TERRORIST),
            // Counter-Terrorists (Outside CT Yard)
            SpawnPoint(-22f, 0f, 24f, 45f, Team.COUNTER_TERRORIST),
            SpawnPoint(-20f, 0f, 20f, 45f, Team.COUNTER_TERRORIST),
            SpawnPoint(-18f, 0f, 25f, 30f, Team.COUNTER_TERRORIST),
            SpawnPoint(-24f, 0f, 16f, 60f, Team.COUNTER_TERRORIST),
            SpawnPoint(-15f, 0f, 22f, 25f, Team.COUNTER_TERRORIST),
            SpawnPoint(-23f, 0f, 27f, 45f, Team.COUNTER_TERRORIST),
            SpawnPoint(-14f, 0f, 27f, 15f, Team.COUNTER_TERRORIST)
        )

        val buyZones = listOf(
            ZoneBox(8f, 0f, -24f, 27f, 6f, 22f, Team.TERRORIST),
            ZoneBox(-27.5f, 0f, 15f, -13f, 5f, 30f, Team.COUNTER_TERRORIST)
        )

        val hostages = listOf(
            HostageSpawn(1, 22f, 3.35f, -18f, -90f),
            HostageSpawn(2, 24f, 3.35f, -10f, -90f),
            HostageSpawn(3, 19f, 0f, -19f, -90f)
        )

        val waypoints = listOf(
            Waypoint(0, -20f, 0f, 22f, listOf(1, 2), "CT_RESCUE"),
            Waypoint(1, -8f, 0f, 18f, listOf(0, 3, 4), "YARD_SOUTH"),
            Waypoint(2, -20f, 0f, 4f, listOf(0, 5, 3), "YARD_WEST"),
            Waypoint(3, -5f, 0f, 10f, listOf(1, 2, 6), "FRONT_BAY_OUT"),
            Waypoint(4, 14f, 0f, 27f, listOf(1, 7), "SOUTH_ALLEY"),
            Waypoint(5, -10f, 0f, -16f, listOf(2, 8), "BACK_DOOR_OUT"),
            Waypoint(6, 5f, 0f, 10f, listOf(3, 7, 9), "WAREHOUSE_FRONT"),
            Waypoint(7, 14f, 0f, 19f, listOf(4, 6, 10), "WAREHOUSE_SE"),
            Waypoint(8, 5f, 0f, -17f, listOf(5, 9, 11), "WAREHOUSE_NORTH"),
            Waypoint(9, 12f, 0f, -4f, listOf(6, 8, 11), "WAREHOUSE_MID"),
            Waypoint(10, 24f, 0f, 17f, listOf(7, 12), "STAIRS_BOTTOM"),
            Waypoint(11, 14f, 0f, -18f, listOf(8, 9), "HOSTAGE_DOWN"),
            Waypoint(12, 23f, 3.35f, 2f, listOf(10, 13), "CATWALK_SOUTH"),
            Waypoint(13, 22f, 3.35f, -15f, listOf(12), "HOSTAGE_CATWALK")
        )

        val pickups = listOf(
            PickupSpawn(1, -5f, 0f, 10f, PickupKind.WEAPON, WeaponType.M4A1),
            PickupSpawn(2, 12f, 0f, -4f, PickupKind.WEAPON, WeaponType.AK47),
            PickupSpawn(3, -19f, 0f, -14f, PickupKind.WEAPON, WeaponType.AWP),
            PickupSpawn(4, 22f, 3.35f, -8f, PickupKind.WEAPON, WeaponType.P90),
            PickupSpawn(5, 5f, 0f, 10f, PickupKind.MEDKIT),
            PickupSpawn(6, 14f, 0f, -15f, PickupKind.ARMOR)
        )

        return GameMapData(
            mapType = GameMap.CS_ASSAULT,
            worldMinX = -27.5f,
            worldMaxX = 27.5f,
            worldMinZ = -31.5f,
            worldMaxZ = 31.5f,
            skyTopColor = floatArrayOf(0.24f, 0.30f, 0.38f),
            skyHorizonColor = floatArrayOf(0.54f, 0.58f, 0.62f),
            fogColor = floatArrayOf(0.45f, 0.49f, 0.54f),
            fogDensity = 0.013f,
            blocks = blocks,
            spawns = spawns,
            buyZones = buyZones,
            rescueZone = ZoneBox(-27.2f, 0f, 18.0f, -18.0f, 4f, 28.0f, Team.COUNTER_TERRORIST),
            hostages = hostages,
            pickups = pickups,
            waypoints = waypoints
        )
    }
}
