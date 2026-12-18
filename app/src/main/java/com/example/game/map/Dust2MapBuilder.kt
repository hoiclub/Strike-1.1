package com.example.game.map

import com.example.game.model.GameMap
import com.example.game.model.Team
import com.example.game.model.WeaponType

object Dust2MapBuilder {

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

        // 1. Desert Sand Ground (-28..28, -32..32)
        box(-28f, -0.5f, -32f, 28f, 0f, 32f, BlockTexture.SAND_FLOOR, uv = 0.45f)

        // Outer Sandstone Perimeter Walls
        box(-29f, 0f, -33f, 29f, 7.2f, -32f, BlockTexture.SANDSTONE, uv = 0.35f)
        box(-29f, 0f, 32f, 29f, 7.2f, 33f, BlockTexture.SANDSTONE, uv = 0.35f)
        box(-29f, 0f, -32f, -28f, 7.2f, 32f, BlockTexture.SANDSTONE, uv = 0.35f)
        box(28f, 0f, -32f, 29f, 7.2f, 32f, BlockTexture.SANDSTONE, uv = 0.35f)

        // 2. T-Spawn Elevated Terrace (South: Z = 20..32, X = -10..10, Y = 1.6)
        box(-11f, 0f, 21f, 11f, 1.6f, 32f, BlockTexture.SANDSTONE, uv = 0.4f)
        stairsZ(-5f, 5f, 17f, 21f, 0f, 1.6f, 6, BlockTexture.SANDSTONE)
        box(-8f, 1.6f, 25f, -6.4f, 3.0f, 26.6f, BlockTexture.WOOD_CRATE)
        box(6.2f, 1.6f, 24f, 7.8f, 3.0f, 25.6f, BlockTexture.WOOD_CRATE)

        // 3. Mid Double Doors & Central Corridor (X = -8..8, Z = -14..14)
        // Left & Right Mid divider walls with iconic Double Doors gap in center
        box(-11f, 0f, -1.2f, -5.2f, 5.4f, 0.2f, BlockTexture.SANDSTONE)
        box(5.2f, 0f, -1.2f, 11f, 5.4f, 0.2f, BlockTexture.SANDSTONE)
        box(-5.2f, 3.2f, -1.2f, 5.2f, 5.4f, 0.2f, BlockTexture.SANDSTONE)
        // Iconic Mid Wooden Double Doors (with sniper gap X = -1.3..1.3)
        box(-5.2f, 0f, -1.0f, -1.3f, 3.2f, -0.1f, BlockTexture.DESERT_DOOR, uv = 0.5f)
        box(1.3f, 0f, -1.0f, 5.2f, 3.2f, -0.1f, BlockTexture.DESERT_DOOR, uv = 0.5f)

        // Xbox / Mid Crate for climbing to Catwalk
        box(2.5f, 0f, 4.0f, 4.4f, 1.35f, 5.9f, BlockTexture.WOOD_CRATE)
        box(-5.5f, 0f, 7.5f, -3.7f, 1.45f, 9.3f, BlockTexture.WOOD_CRATE)

        // 4. Catwalk / Short A Elevated Walkway (X = 5..12, Z = -12..6, Y = 2.2)
        box(5.2f, 0f, -13f, 11.5f, 2.2f, 1.5f, BlockTexture.SANDSTONE)
        stairsZ(5.5f, 10.5f, 6.5f, 1.5f, 0f, 2.2f, 7, BlockTexture.SANDSTONE)

        // 5. Long A & Long Doors (East Lane: X = 12..28, Z = -14..24)
        box(11.5f, 0f, 2.5f, 13.0f, 5.6f, 20.0f, BlockTexture.SANDSTONE)
        // Long Doors wall at Z = 10..11.4 with wide doorway X = 16..22
        box(13.0f, 0f, 10.0f, 16.5f, 5.6f, 11.4f, BlockTexture.SANDSTONE)
        box(22.0f, 0f, 10.0f, 28.0f, 5.6f, 11.4f, BlockTexture.SANDSTONE)
        box(16.5f, 3.2f, 10.0f, 22.0f, 5.6f, 11.4f, BlockTexture.SANDSTONE)
        box(16.5f, 0f, 10.2f, 17.8f, 3.2f, 11.2f, BlockTexture.DESERT_DOOR)
        box(20.7f, 0f, 10.2f, 22.0f, 3.2f, 11.2f, BlockTexture.DESERT_DOOR)

        // Long A cover crates
        box(18.5f, 0f, 0f, 20.5f, 1.6f, 2.0f, BlockTexture.WOOD_CRATE)
        box(22.5f, 0f, -5.5f, 24.5f, 1.5f, -3.5f, BlockTexture.WOOD_CRATE)

        // 6. Bombsite A (North-East: X = 10..28, Z = -32..-12)
        box(10.0f, 0f, -24.5f, 23.0f, 2.2f, -13.0f, BlockTexture.SANDSTONE)
        stairsZ(23.0f, 27.5f, -9.0f, -15.0f, 0f, 2.2f, 7, BlockTexture.SANDSTONE)
        stairsZ(11.5f, 16.5f, -29.0f, -24.5f, 0f, 2.2f, 7, BlockTexture.SANDSTONE)
        // Iconic A-Site Double Crates
        box(15.0f, 2.2f, -19.5f, 17.2f, 3.9f, -17.3f, BlockTexture.WOOD_CRATE)
        box(17.2f, 2.2f, -19.0f, 19.0f, 3.4f, -17.2f, BlockTexture.WOOD_CRATE)
        box(11.5f, 2.2f, -16.0f, 13.3f, 3.6f, -14.2f, BlockTexture.WOOD_CRATE)

        // 7. B-Tunnels & Bombsite B (West: X = -28..-11, Z = -32..20)
        // Divider wall between Mid and B-Tunnels/B-Site
        box(-12.5f, 0f, -12.0f, -11.0f, 5.6f, 18.0f, BlockTexture.SANDSTONE)
        // Tunnel archway at Z = 10..12
        box(-28.0f, 0f, 8.5f, -22.5f, 5.2f, 10.0f, BlockTexture.SANDSTONE)
        box(-17.5f, 0f, 8.5f, -12.5f, 5.2f, 10.0f, BlockTexture.SANDSTONE)
        box(-22.5f, 3.2f, 8.5f, -17.5f, 5.2f, 10.0f, BlockTexture.SANDSTONE)
        // Tunnel roof
        box(-28.0f, 4.6f, -10.0f, -12.5f, 5.2f, 8.5f, BlockTexture.SANDSTONE, solid = false)
        // B-Site entrance wall with B-Doors & Window gap
        box(-28.0f, 0f, -11.5f, -22.5f, 5.6f, -10.0f, BlockTexture.SANDSTONE)
        box(-17.5f, 0f, -11.5f, -12.5f, 5.6f, -10.0f, BlockTexture.SANDSTONE)
        box(-22.5f, 3.2f, -11.5f, -17.5f, 5.6f, -10.0f, BlockTexture.SANDSTONE)

        // Bombsite B Crates & Platform
        box(-27.0f, 0f, -28.0f, -21.0f, 1.4f, -21.5f, BlockTexture.SANDSTONE)
        box(-20.0f, 0f, -22.0f, -17.8f, 1.8f, -19.8f, BlockTexture.WOOD_CRATE)
        box(-24.5f, 1.4f, -26.0f, -22.5f, 3.1f, -24.0f, BlockTexture.WOOD_CRATE)
        box(-14.5f, 0f, -18.5f, -12.8f, 1.5f, -16.8f, BlockTexture.WOOD_CRATE)

        // B-Doors / Window dividing B-Site from CT-Mid
        box(-12.5f, 0f, -32.0f, -11.0f, 5.6f, -23.0f, BlockTexture.SANDSTONE)
        box(-12.5f, 0f, -18.5f, -11.0f, 5.6f, -12.0f, BlockTexture.SANDSTONE)
        box(-12.5f, 3.2f, -23.0f, -11.0f, 5.6f, -18.5f, BlockTexture.SANDSTONE)
        box(-12.3f, 0f, -23.0f, -11.2f, 3.2f, -21.6f, BlockTexture.DESERT_DOOR)

        // 8. CT-Spawn Cover (North-Center: X = -9..9, Z = -31..-22)
        box(-5.5f, 0f, -24.5f, -3.7f, 1.5f, -22.7f, BlockTexture.WOOD_CRATE)
        box(3.5f, 0f, -24.5f, 5.3f, 1.5f, -22.7f, BlockTexture.WOOD_CRATE)

        val spawns = listOf(
            // Terrorists (South elevated terrace)
            SpawnPoint(-4f, 1.6f, 27f, 180f, Team.TERRORIST),
            SpawnPoint(0f, 1.6f, 28f, 180f, Team.TERRORIST),
            SpawnPoint(4f, 1.6f, 27f, 180f, Team.TERRORIST),
            SpawnPoint(-2f, 1.6f, 24f, 180f, Team.TERRORIST),
            SpawnPoint(2f, 1.6f, 24f, 180f, Team.TERRORIST),
            SpawnPoint(-6f, 1.6f, 29f, 180f, Team.TERRORIST),
            SpawnPoint(6f, 1.6f, 29f, 180f, Team.TERRORIST),
            // Counter-Terrorists (North CT-Spawn)
            SpawnPoint(-3f, 0f, -28f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(0f, 0f, -29f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(3f, 0f, -28f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(-6f, 0f, -27f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(6f, 0f, -27f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(-1.5f, 0f, -26f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(1.5f, 0f, -26f, 0f, Team.COUNTER_TERRORIST)
        )

        val buyZones = listOf(
            ZoneBox(-11f, 0f, 21f, 11f, 4f, 32f, Team.TERRORIST),
            ZoneBox(-10f, 0f, -32f, 10f, 4f, -22f, Team.COUNTER_TERRORIST)
        )

        val waypoints = listOf(
            Waypoint(0, 0f, 1.6f, 26f, listOf(1, 2, 3), "T_SPAWN"),
            Waypoint(1, 0f, 0f, 14f, listOf(0, 4, 2, 3), "T_MID"),
            Waypoint(2, -19.5f, 0f, 14f, listOf(0, 1, 5), "B_TUNNEL_IN"),
            Waypoint(3, 19.5f, 0f, 14f, listOf(0, 1, 6), "LONG_DOORS"),
            Waypoint(4, 0f, 0f, 3f, listOf(1, 7, 8), "MID_SOUTH"),
            Waypoint(5, -20f, 0f, -2f, listOf(2, 9), "B_TUNNEL_MID"),
            Waypoint(6, 21f, 0f, 4f, listOf(3, 10), "LONG_A"),
            Waypoint(7, 0f, 0f, -8f, listOf(4, 11), "MID_DOORS_NORTH"),
            Waypoint(8, 8f, 2.2f, -4f, listOf(4, 12), "CATWALK"),
            Waypoint(9, -20f, 0f, -15f, listOf(5, 13), "B_SITE_ENTRY"),
            Waypoint(10, 24f, 0f, -7f, listOf(6, 12), "LONG_A_RAMP"),
            Waypoint(11, 0f, 0f, -26f, listOf(7, 13, 14), "CT_SPAWN"),
            Waypoint(12, 16f, 2.2f, -18f, listOf(8, 10, 14), "A_SITE"),
            Waypoint(13, -15f, 0f, -20f, listOf(9, 11), "B_SITE"),
            Waypoint(14, 14f, 0f, -28f, listOf(11, 12), "A_CT_RAMP")
        )

        val pickups = listOf(
            PickupSpawn(1, 0f, 0f, 2f, PickupKind.WEAPON, WeaponType.AK47),
            PickupSpawn(2, -19.5f, 0f, -17f, PickupKind.WEAPON, WeaponType.M4A1),
            PickupSpawn(3, 19f, 2.2f, -18f, PickupKind.WEAPON, WeaponType.AWP),
            PickupSpawn(4, 21f, 0f, 2f, PickupKind.WEAPON, WeaponType.MP5_NAVY),
            PickupSpawn(5, 0f, 0f, -18f, PickupKind.MEDKIT),
            PickupSpawn(6, -19f, 0f, 3f, PickupKind.ARMOR),
            PickupSpawn(7, 8f, 2.2f, -8f, PickupKind.MEDKIT),
            PickupSpawn(8, 0f, 0f, 12f, PickupKind.ARMOR)
        )

        return GameMapData(
            mapType = GameMap.DE_DUST2,
            worldMinX = -27.5f,
            worldMaxX = 27.5f,
            worldMinZ = -31.5f,
            worldMaxZ = 31.5f,
            skyTopColor = floatArrayOf(0.45f, 0.72f, 0.94f),
            skyHorizonColor = floatArrayOf(0.88f, 0.80f, 0.65f),
            fogColor = floatArrayOf(0.86f, 0.77f, 0.61f),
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
