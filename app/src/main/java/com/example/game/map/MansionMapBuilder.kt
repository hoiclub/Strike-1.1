package com.example.game.map

import com.example.game.model.GameMap
import com.example.game.model.Team
import com.example.game.model.WeaponType

/**
 * CS 1.0 inspired Grand Mansion + Underground Sewer Maze ("cs_mansion"):
 * Large 84m x 96m 3-level tactical estate built for prolonged, flank-heavy matches:
 * - Level -1 (Y = -3.0m): Multi-loop underground sewer & bunker tunnel network with 3 surface stairwells.
 * - Level 0 (Y = 0.0m): North CT Courtyard & Helipad, West Hedge Labyrinth, East Guard Garage & Garden Alleys,
 *   5-room Mansion Ground Floor, and South T-Spawn Greenhouse/Boathouse alleys.
 * - Level +1 (Y = +3.4m): 2nd-floor Mansion Wings, Dual Atrium Overlook Bridges, Exterior Balconies & Sniper Lofts.
 */
object MansionMapBuilder {

    fun build(): GameMapData {
        val blocks = mutableListOf<MapBlock>()

        fun box(
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            tex: BlockTexture,
            solid: Boolean = true,
            uv: Float = 0.45f,
            r: Float = 1f, g: Float = 1f, b: Float = 1f
        ) {
            blocks.add(MapBlock(x1, y1, z1, x2, y2, z2, tex, solid, uv, r, g, b))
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
            val minY = minOf(yStart, yEnd) - 0.35f
            for (i in 0 until steps) {
                val sz1 = minOf(zStart + i * dz, zStart + (i + 1) * dz)
                val sz2 = maxOf(zStart + i * dz, zStart + (i + 1) * dz)
                val syTop = yStart + (i + 1) * dy
                box(x1, minY, sz1, x2, syTop, sz2, tex, solid = true, uv = 0.5f)
            }
        }

        // ============================================================
        // 1. UNDERGROUND LEVEL FLOOR & SEWER DRAINAGE (Y = -3.0m)
        // ============================================================
        box(-42f, -3.5f, -48f, 42f, -3.0f, 48f, BlockTexture.CONCRETE_FLOOR, uv = 0.5f)
        // Shallow drainage channel along central sewer trunk (non-solid water strip)
        box(-1.0f, -3.0f, -24f, 1.0f, -2.93f, 24f, BlockTexture.WATER, solid = false, uv = 0.65f)

        // Carve 1m-grid underground maze (Y = -3.0 .. -0.35) and merge solid cells greedily
        val minGx = -42
        val maxGx = 42
        val minGz = -48
        val maxGz = 48
        val gw = maxGx - minGx // 84
        val gh = maxGz - minGz // 96
        val ugSolid = Array(gh) { BooleanArray(gw) { true } }

        fun carveUg(x1: Int, z1: Int, x2: Int, z2: Int) {
            for (z in maxOf(minGz, z1) until minOf(maxGz, z2)) {
                for (x in maxOf(minGx, x1) until minOf(maxGx, x2)) {
                    ugSolid[z - minGz][x - minGx] = false
                }
            }
        }

        // Underground Open Tunnels, Chambers & 3 Stairwell Shafts:
        carveUg(-32, -33, -24, 26)   // West Sewer Corridor + NW Stairwell (-31..-25, -32..-20)
        carveUg(-32, -21, 26, -15)   // North Cross-Tunnel connecting West -> Center Vault -> East Vault
        carveUg(-8, -26, 8, -14)     // North Underground Hostage Vault Chamber
        carveUg(-6, -15, 6, 26)      // Central North-South Sewer Trunk
        carveUg(-32, 6, 34, 14)      // Main East-West Cross-Tunnel
        carveUg(26, -5, 34, 14)      // East Garden Sewer Stairwell (-4..8) + Bottom Landing
        carveUg(14, -21, 26, -11)    // East Underground Bunker Vault
        carveUg(16, -11, 23, 14)     // East Flank Loop Tunnel behind East Stairs
        carveUg(-12, 18, 16, 37)     // South Mansion Basement + South Stairwell (-9..-3, 24..36)
        carveUg(-32, 18, -12, 26)    // South-West Underground Connector Loop

        // Greedy 2D rectangle merge for underground walls
        val visited = Array(gh) { BooleanArray(gw) }
        for (rz in 0 until gh) {
            for (rx in 0 until gw) {
                if (!ugSolid[rz][rx] || visited[rz][rx]) continue
                var w = 1
                while (rx + w < gw && ugSolid[rz][rx + w] && !visited[rz][rx + w]) w++
                var h = 1
                outer@ while (rz + h < gh) {
                    for (cx in rx until rx + w) {
                        if (!ugSolid[rz + h][cx] || visited[rz + h][cx]) break@outer
                    }
                    h++
                }
                for (cz in rz until rz + h) {
                    for (cx in rx until rx + w) {
                        visited[cz][cx] = true
                    }
                }
                box(
                    (minGx + rx).toFloat(), -3.0f, (minGz + rz).toFloat(),
                    (minGx + rx + w).toFloat(), -0.35f, (minGz + rz + h).toFloat(),
                    BlockTexture.BUNKER_WALL, uv = 0.4f
                )
            }
        }

        // Underground cover crates & tactical pillars inside open corridors
        box(-2.2f, -3.0f, -1.5f, -0.8f, -1.55f, 0.0f, BlockTexture.WOOD_CRATE)
        box(1.4f, -3.0f, 9.2f, 2.9f, -1.50f, 10.7f, BlockTexture.WOOD_CRATE)
        box(-20.0f, -3.0f, 8.2f, -18.2f, -1.45f, 10.0f, BlockTexture.WOOD_CRATE)
        box(-16.5f, -3.0f, -19.2f, -14.8f, -1.55f, -17.5f, BlockTexture.WOOD_CRATE)
        box(18.5f, -3.0f, -17.0f, 20.5f, -1.55f, -15.0f, BlockTexture.WOOD_CRATE)
        box(8.0f, -3.0f, 23.0f, 10.0f, -1.55f, 25.0f, BlockTexture.WOOD_CRATE)

        // ============================================================
        // 2. SURFACE GROUND DECK WITH 3 STAIRWELL CUTOUTS (Y = -0.35..0.0)
        // ============================================================
        // Cutout 1 (NW CT Courtyard): X = -31..-25, Z = -32..-20
        // Cutout 2 (East Garden):     X = 27..33,  Z = -4..8
        // Cutout 3 (South T Alley):   X = -9..-3,  Z = 24..36
        box(-42f, -0.35f, -48f, -31f, 0f, 48f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(-31f, -0.35f, -48f, -25f, 0f, -32f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(-31f, -0.35f, -20f, -25f, 0f, 48f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(-25f, -0.35f, -48f, -9f, 0f, 48f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(-9f, -0.35f, -48f, -3f, 0f, 24f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(-9f, -0.35f, 36f, -3f, 0f, 48f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(-3f, -0.35f, -48f, 27f, 0f, 48f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(27f, -0.35f, -48f, 33f, 0f, -4f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(27f, -0.35f, 8f, 33f, 0f, 48f, BlockTexture.COBBLESTONE, uv = 0.55f)
        box(33f, -0.35f, -48f, 42f, 0f, 48f, BlockTexture.COBBLESTONE, uv = 0.55f)

        // 3 Surface-to-Underground Staircases + Stone Guard Parapets
        // 1) NW Courtyard Stairs (enter from North Z = -32, descend South to Z = -21)
        stairsZ(-30.8f, -25.2f, -31.8f, -20.8f, 0f, -3.0f, 10, BlockTexture.STONE_ARCH)
        box(-31.5f, 0f, -32.2f, -31.0f, 1.0f, -19.5f, BlockTexture.STONE_ARCH)
        box(-25.0f, 0f, -32.2f, -24.5f, 1.0f, -19.5f, BlockTexture.STONE_ARCH)
        box(-31.5f, 0f, -20.0f, -24.5f, 1.0f, -19.5f, BlockTexture.STONE_ARCH)

        // 2) East Garden Stairs (enter from North Z = -4, descend South to Z = 7)
        stairsZ(27.2f, 32.8f, -3.8f, 7.2f, 0f, -3.0f, 10, BlockTexture.STONE_ARCH)
        box(26.5f, 0f, -4.2f, 27.0f, 1.0f, 8.5f, BlockTexture.STONE_ARCH)
        box(33.0f, 0f, -4.2f, 33.5f, 1.0f, 8.5f, BlockTexture.STONE_ARCH)
        box(26.5f, 0f, 8.0f, 33.5f, 1.0f, 8.5f, BlockTexture.STONE_ARCH)

        // 3) South Back-Alley Stairs (enter from South Z = 36, descend North to Z = 25)
        stairsZ(-8.8f, -3.2f, 35.8f, 24.8f, 0f, -3.0f, 10, BlockTexture.STONE_ARCH)
        box(-9.5f, 0f, 23.5f, -9.0f, 1.0f, 36.2f, BlockTexture.STONE_ARCH)
        box(-3.0f, 0f, 23.5f, -2.5f, 1.0f, 36.2f, BlockTexture.STONE_ARCH)
        box(-9.5f, 0f, 23.5f, -2.5f, 1.0f, 24.0f, BlockTexture.STONE_ARCH)

        // ============================================================
        // 3. OUTER ESTATE PERIMETER WALLS (X = -42..42, Z = -48..48)
        // ============================================================
        box(-43f, 0f, -49f, 43f, 8.4f, -48f, BlockTexture.BRICK_WAREHOUSE, uv = 0.35f)
        box(-43f, 0f, 48f, 43f, 8.4f, 49f, BlockTexture.BRICK_WAREHOUSE, uv = 0.35f)
        box(-43f, 0f, -48f, -42f, 8.4f, 48f, BlockTexture.BRICK_WAREHOUSE, uv = 0.35f)
        box(42f, 0f, -48f, 43f, 8.4f, 48f, BlockTexture.BRICK_WAREHOUSE, uv = 0.35f)
        box(-43.2f, 8.4f, -49.2f, 43.2f, 9.0f, -47.8f, BlockTexture.TERRACOTTA, solid = false)
        box(-43.2f, 8.4f, 47.8f, 43.2f, 9.0f, 49.2f, BlockTexture.TERRACOTTA, solid = false)

        // ============================================================
        // 4. NORTH SECTOR: CT SPAWN, RESCUE PAD & GATEHOUSE (Z = -48..-22)
        // ============================================================
        box(-6.0f, 0.01f, -46.5f, 6.0f, 0.06f, -38.5f, BlockTexture.RESCUE_PAD, solid = false, uv = 0.3f)
        // Barricades & crates around CT Courtyard
        box(-12.5f, 0f, -35.5f, -8.5f, 1.35f, -34.3f, BlockTexture.HAZARD_STRIPE, uv = 0.5f)
        box(8.5f, 0f, -35.5f, 12.5f, 1.35f, -34.3f, BlockTexture.HAZARD_STRIPE, uv = 0.5f)
        box(-3.0f, 0f, -33.0f, -1.0f, 1.55f, -31.0f, BlockTexture.WOOD_CRATE)
        box(2.0f, 0f, -32.5f, 4.0f, 1.45f, -30.5f, BlockTexture.WOOD_CRATE)
        box(-1.2f, 0f, -17.0f, 1.2f, 1.45f, -15.2f, BlockTexture.WOOD_CRATE)

        // North Driveway Gatehouse (Z = -24.2..-22.6) with Center Gate (-5..5), West Arch (-16..-11), East Arch (11..16)
        box(-22.0f, 0f, -24.2f, -16.0f, 6.2f, -22.6f, BlockTexture.STONE_ARCH)
        box(-11.0f, 0f, -24.2f, -5.0f, 6.2f, -22.6f, BlockTexture.STONE_ARCH)
        box(5.0f, 0f, -24.2f, 11.0f, 6.2f, -22.6f, BlockTexture.STONE_ARCH)
        box(16.0f, 0f, -24.2f, 22.0f, 6.2f, -22.6f, BlockTexture.STONE_ARCH)
        box(-16.0f, 3.6f, -24.2f, -11.0f, 6.2f, -22.6f, BlockTexture.STONE_ARCH)
        box(-5.0f, 4.0f, -24.2f, 5.0f, 6.2f, -22.6f, BlockTexture.STONE_ARCH)
        box(11.0f, 3.6f, -24.2f, 16.0f, 6.2f, -22.6f, BlockTexture.STONE_ARCH)
        box(-22.2f, 6.2f, -24.4f, 22.2f, 6.8f, -22.4f, BlockTexture.TERRACOTTA, solid = false)

        // North-East Guard Garage (X = 24..39, Z = -35..-21) with Roll-Up Bays & Flank Alley (X = 39..42)
        box(24.0f, 0f, -35.0f, 29.0f, 5.4f, -33.8f, BlockTexture.BRICK_WAREHOUSE)
        box(35.0f, 0f, -35.0f, 39.0f, 5.4f, -33.8f, BlockTexture.BRICK_WAREHOUSE)
        box(29.0f, 3.4f, -35.0f, 35.0f, 5.4f, -33.8f, BlockTexture.ROLLUP_DOOR)
        box(24.0f, 0f, -22.2f, 29.0f, 5.4f, -21.0f, BlockTexture.BRICK_WAREHOUSE)
        box(35.0f, 0f, -22.2f, 39.0f, 5.4f, -21.0f, BlockTexture.BRICK_WAREHOUSE)
        box(29.0f, 3.4f, -22.2f, 35.0f, 5.4f, -21.0f, BlockTexture.ROLLUP_DOOR)
        box(24.0f, 0f, -33.8f, 25.2f, 5.4f, -22.2f, BlockTexture.BRICK_WAREHOUSE)
        box(37.8f, 0f, -33.8f, 39.0f, 5.4f, -22.2f, BlockTexture.BRICK_WAREHOUSE)
        box(23.8f, 5.4f, -35.2f, 39.2f, 5.9f, -20.8f, BlockTexture.METAL_GRATE, solid = false)
        box(26.2f, 0f, -29.5f, 28.4f, 1.6f, -27.3f, BlockTexture.WOOD_CRATE)

        // ============================================================
        // 5. WEST HEDGE LABYRINTH & SIDE ALLEYS (X = -42..-26, Z = -20..24)
        // ============================================================
        // Parallel West Flank Divider (X = -35.5..-34.2) with 3 Peek Archways
        box(-35.5f, 0f, -22.0f, -34.2f, 3.8f, -12.0f, BlockTexture.BRICK_WAREHOUSE)
        box(-35.5f, 0f, -7.5f, -34.2f, 3.8f, 3.0f, BlockTexture.BRICK_WAREHOUSE)
        box(-35.5f, 0f, 7.5f, -34.2f, 3.8f, 16.0f, BlockTexture.BRICK_WAREHOUSE)
        box(-35.5f, 0f, 20.5f, -34.2f, 3.8f, 24.5f, BlockTexture.BRICK_WAREHOUSE)
        // Cross dividers forming tactical nooks & corner angles in West Garden
        box(-42.0f, 0f, -4.5f, -38.0f, 3.2f, -3.4f, BlockTexture.BRICK_WAREHOUSE)
        box(-34.2f, 0f, -10.5f, -27.5f, 3.4f, -9.4f, BlockTexture.ITALY_STUCCO)
        box(-34.2f, 0f, 8.5f, -28.0f, 3.4f, 9.6f, BlockTexture.ITALY_STUCCO)
        box(-31.0f, 0f, -1.5f, -29.0f, 1.6f, 0.5f, BlockTexture.WOOD_CRATE)
        box(-40.2f, 0f, 9.5f, -38.4f, 1.5f, 11.5f, BlockTexture.WOOD_CRATE)

        // ============================================================
        // 6. EAST GARDEN ALLEYS & ARMORY SHED (X = 26..42, Z = -18..24)
        // ============================================================
        // Dividing walls & Armory Outbuilding (X = 35..42, Z = 10..21)
        box(22.0f, 0f, -13.0f, 29.0f, 3.6f, -11.8f, BlockTexture.ITALY_STUCCO)
        box(34.5f, 0f, -13.0f, 38.0f, 3.6f, -11.8f, BlockTexture.ITALY_STUCCO)
        // East Armory Outbuilding (doors North Z=-, West X=35, South Z=21)
        box(34.8f, 0f, 9.5f, 36.0f, 4.6f, 13.5f, BlockTexture.BRICK_WAREHOUSE)
        box(34.8f, 0f, 17.5f, 36.0f, 4.6f, 21.0f, BlockTexture.BRICK_WAREHOUSE)
        box(36.0f, 0f, 9.5f, 38.0f, 4.6f, 10.7f, BlockTexture.BRICK_WAREHOUSE)
        box(36.0f, 0f, 19.8f, 38.0f, 4.6f, 21.0f, BlockTexture.BRICK_WAREHOUSE)
        box(34.6f, 4.6f, 9.3f, 42.0f, 5.1f, 21.2f, BlockTexture.METAL_GRATE, solid = false)
        box(38.5f, 0f, 14.0f, 40.5f, 1.55f, 16.0f, BlockTexture.WOOD_CRATE)
        // East Alley cover crates
        box(24.0f, 0f, 13.0f, 25.8f, 1.5f, 14.8f, BlockTexture.WOOD_CRATE)
        box(36.8f, 0f, -2.5f, 38.8f, 1.6f, -0.5f, BlockTexture.WOOD_CRATE)

        // ============================================================
        // 7. GRAND 2-STORY MANSION (X = -22..22, Z = -10..20)
        // ============================================================
        // --- North Exterior Facade (Z = -10.0 .. -8.8) ---
        // Doors: Center Double Entry (-4..4), West Dining (-16.5..-12.5), East Ballroom (12.5..16.5)
        // Upper Front Balcony Door (-4.5..4.5, Y = 3.4..6.5)
        box(-22.0f, 0f, -10.0f, -16.5f, 7.2f, -8.8f, BlockTexture.ITALY_STUCCO)
        box(-16.5f, 3.5f, -10.0f, -12.5f, 7.2f, -8.8f, BlockTexture.STONE_ARCH)
        box(-12.5f, 0f, -10.0f, -4.2f, 7.2f, -8.8f, BlockTexture.ITALY_STUCCO)
        box(-4.2f, 3.8f, -10.0f, 4.2f, 4.3f, -8.8f, BlockTexture.STONE_ARCH) // Sill between ground door & upper balcony door
        box(-4.2f, 6.5f, -10.0f, 4.2f, 7.2f, -8.8f, BlockTexture.STONE_ARCH)
        box(4.2f, 0f, -10.0f, 12.5f, 7.2f, -8.8f, BlockTexture.ITALY_STUCCO)
        box(12.5f, 3.5f, -10.0f, 16.5f, 7.2f, -8.8f, BlockTexture.STONE_ARCH)
        box(16.5f, 0f, -10.0f, 22.0f, 7.2f, -8.8f, BlockTexture.ITALY_STUCCO)

        // --- South Rear Exterior Facade (Z = 18.8 .. 20.0) ---
        // Doors: West Library Rear (-17..-12.5), East Kitchen Rear (11.5..16)
        box(-22.0f, 0f, 18.8f, -17.0f, 7.2f, 20.0f, BlockTexture.ITALY_STUCCO)
        box(-17.0f, 3.5f, 18.8f, -12.5f, 7.2f, 20.0f, BlockTexture.STONE_ARCH)
        box(-12.5f, 0f, 18.8f, 11.5f, 7.2f, 20.0f, BlockTexture.ITALY_STUCCO)
        box(11.5f, 3.5f, 18.8f, 16.0f, 7.2f, 20.0f, BlockTexture.STONE_ARCH)
        box(16.0f, 0f, 18.8f, 22.0f, 7.2f, 20.0f, BlockTexture.ITALY_STUCCO)

        // --- West Exterior Facade (X = -22.0 .. -20.8) ---
        // Ground Doors: Z=-2..3 & Z=11..16; Upper West Balcony Door: Z=5.0..9.5, Y=3.4..6.5
        box(-22.0f, 0f, -8.8f, -20.8f, 7.2f, -2.0f, BlockTexture.ITALY_STUCCO)
        box(-22.0f, 3.5f, -2.0f, -20.8f, 7.2f, 3.0f, BlockTexture.STONE_ARCH)
        box(-22.0f, 0f, 3.0f, -20.8f, 7.2f, 5.0f, BlockTexture.ITALY_STUCCO)
        box(-22.0f, 0f, 5.0f, -20.8f, 3.4f, 9.5f, BlockTexture.ITALY_STUCCO)
        box(-22.0f, 6.5f, 5.0f, -20.8f, 7.2f, 9.5f, BlockTexture.STONE_ARCH)
        box(-22.0f, 0f, 9.5f, -20.8f, 7.2f, 11.0f, BlockTexture.ITALY_STUCCO)
        box(-22.0f, 3.5f, 11.0f, -20.8f, 7.2f, 16.0f, BlockTexture.STONE_ARCH)
        box(-22.0f, 0f, 16.0f, -20.8f, 7.2f, 18.8f, BlockTexture.ITALY_STUCCO)

        // --- East Exterior Facade (X = 20.8 .. 22.0) ---
        // Ground Doors: Z=-4..1 & Z=11..16; Upper East Balcony Door: Z=-3..2, Y=3.4..6.5
        box(20.8f, 0f, -8.8f, 22.0f, 7.2f, -4.0f, BlockTexture.ITALY_STUCCO)
        box(20.8f, 3.5f, -4.0f, 22.0f, 7.2f, -3.0f, BlockTexture.STONE_ARCH)
        box(20.8f, 3.5f, -3.0f, 22.0f, 3.65f, 1.0f, BlockTexture.STONE_ARCH)
        box(20.8f, 6.5f, -3.0f, 22.0f, 7.2f, 2.0f, BlockTexture.STONE_ARCH)
        box(20.8f, 0f, 1.0f, 22.0f, 3.4f, 2.0f, BlockTexture.ITALY_STUCCO)
        box(20.8f, 0f, 2.0f, 22.0f, 7.2f, 11.0f, BlockTexture.ITALY_STUCCO)
        box(20.8f, 3.5f, 11.0f, 22.0f, 7.2f, 16.0f, BlockTexture.STONE_ARCH)
        box(20.8f, 0f, 16.0f, 22.0f, 7.2f, 18.8f, BlockTexture.ITALY_STUCCO)

        // --- Interior Mansion Partitions (Ground + Upper) ---
        // West Wing Divider (X = -8.2..-7.0): Ground doors Z=-6..-1 & Z=9..14; Upper doors Z=-8..-3 & Z=12..17
        box(-8.2f, 0f, -8.8f, -7.0f, 3.4f, -6.0f, BlockTexture.ITALY_STUCCO)
        box(-8.2f, 0f, -1.0f, -7.0f, 7.2f, 9.0f, BlockTexture.ITALY_STUCCO)
        box(-8.2f, 0f, 14.0f, -7.0f, 3.4f, 18.8f, BlockTexture.ITALY_STUCCO)
        box(-8.2f, 3.4f, -3.0f, -7.0f, 7.2f, -1.0f, BlockTexture.ITALY_STUCCO)
        box(-8.2f, 3.4f, 9.0f, -7.0f, 7.2f, 12.0f, BlockTexture.ITALY_STUCCO)
        box(-8.2f, 3.4f, 17.0f, -7.0f, 7.2f, 18.8f, BlockTexture.ITALY_STUCCO)

        // East Wing Divider (X = 7.0..8.2): Ground doors Z=-6..-1 & Z=9..14; Upper doors Z=-8..-3 & Z=12..17
        box(7.0f, 0f, -8.8f, 8.2f, 3.4f, -6.0f, BlockTexture.ITALY_STUCCO)
        box(7.0f, 0f, -1.0f, 8.2f, 7.2f, 9.0f, BlockTexture.ITALY_STUCCO)
        box(7.0f, 0f, 14.0f, 8.2f, 3.4f, 18.8f, BlockTexture.ITALY_STUCCO)
        box(7.0f, 3.4f, -3.0f, 8.2f, 7.2f, -1.0f, BlockTexture.ITALY_STUCCO)
        box(7.0f, 3.4f, 9.0f, 8.2f, 7.2f, 12.0f, BlockTexture.ITALY_STUCCO)
        box(7.0f, 3.4f, 17.0f, 8.2f, 7.2f, 18.8f, BlockTexture.ITALY_STUCCO)

        // West Room Cross-Wall (Z = 3.5..4.5): Door X = -16.5..-12.5 (Ground + Upper)
        box(-20.8f, 0f, 3.5f, -16.5f, 7.2f, 4.5f, BlockTexture.ITALY_STUCCO)
        box(-12.5f, 0f, 3.5f, -8.2f, 7.2f, 4.5f, BlockTexture.ITALY_STUCCO)
        box(-16.5f, 3.0f, 3.5f, -12.5f, 3.5f, 4.5f, BlockTexture.WOOD_FLOOR)
        box(-16.5f, 6.4f, 3.5f, -12.5f, 7.2f, 4.5f, BlockTexture.ITALY_STUCCO)

        // East Room Cross-Wall (Z = 3.5..4.5): Door X = 11.5..15.5 (Ground + Upper)
        box(8.2f, 0f, 3.5f, 11.5f, 7.2f, 4.5f, BlockTexture.ITALY_STUCCO)
        box(15.5f, 0f, 3.5f, 20.8f, 7.2f, 4.5f, BlockTexture.ITALY_STUCCO)
        box(11.5f, 3.0f, 3.5f, 15.5f, 3.5f, 4.5f, BlockTexture.WOOD_FLOOR)
        box(11.5f, 6.4f, 3.5f, 15.5f, 7.2f, 4.5f, BlockTexture.ITALY_STUCCO)

        // --- Mansion 2nd Floor Slabs (Y = 3.05..3.40) ---
        box(-20.8f, 3.05f, -8.8f, -7.0f, 3.40f, 18.8f, BlockTexture.WOOD_FLOOR, uv = 0.5f)
        box(7.0f, 3.05f, -8.8f, 20.8f, 3.40f, 10.5f, BlockTexture.WOOD_FLOOR, uv = 0.5f)
        box(7.0f, 3.05f, 10.5f, 16.5f, 3.40f, 18.8f, BlockTexture.WOOD_FLOOR, uv = 0.5f) // Leaves X=16.5..20.8 open for East Stair!
        // Center Atrium Front Bridge (Z=-8.8..-2.2) & Rear Landing (Z=15.0..18.8)
        box(-7.0f, 3.05f, -8.8f, 7.0f, 3.40f, -2.2f, BlockTexture.WOOD_FLOOR, uv = 0.5f)
        box(-7.0f, 3.40f, -2.5f, 7.0f, 4.25f, -2.2f, BlockTexture.STONE_ARCH)
        box(-7.0f, 3.05f, 15.0f, 7.0f, 3.40f, 18.8f, BlockTexture.WOOD_FLOOR, uv = 0.5f)
        box(-7.0f, 3.40f, 15.0f, -3.0f, 4.25f, 15.3f, BlockTexture.STONE_ARCH)
        box(3.0f, 3.40f, 15.0f, 7.0f, 4.25f, 15.3f, BlockTexture.STONE_ARCH)

        // --- 3 Interior/Exterior Mansion Staircases (Y = 0 -> 3.4) ---
        // 1) Grand Center Atrium Staircase (Z = 5.5 -> 15.5)
        stairsZ(-3.0f, 3.0f, 5.5f, 15.5f, 0f, 3.40f, 10, BlockTexture.WOOD_FLOOR)
        // 2) Interior East Wing Rear Staircase (X = 16.8..20.6, Z = 18.5 -> 10.5)
        stairsZ(16.8f, 20.6f, 18.5f, 10.5f, 0f, 3.40f, 10, BlockTexture.WOOD_FLOOR)
        // 3) Exterior West Side Balcony + Staircase (X = -25.2..-22.0, Z = 18 -> 10, balcony Z = -4..10)
        box(-25.2f, 3.05f, -4.0f, -22.0f, 3.40f, 10.0f, BlockTexture.STONE_ARCH)
        box(-25.2f, 3.40f, -4.0f, -24.8f, 4.25f, 10.0f, BlockTexture.STONE_ARCH)
        box(-25.2f, 3.40f, -4.0f, -22.0f, 4.25f, -3.6f, BlockTexture.STONE_ARCH)
        stairsZ(-25.0f, -22.2f, 18.0f, 10.0f, 0f, 3.40f, 10, BlockTexture.STONE_ARCH)

        // Exterior North Front Balcony & East Side Balcony
        box(-10.0f, 3.05f, -13.4f, 10.0f, 3.40f, -10.0f, BlockTexture.STONE_ARCH)
        box(-10.0f, 3.40f, -13.4f, 10.0f, 4.22f, -13.0f, BlockTexture.STONE_ARCH)
        box(-10.0f, 3.40f, -13.4f, -9.6f, 4.22f, -10.0f, BlockTexture.STONE_ARCH)
        box(9.6f, 3.40f, -13.4f, 10.0f, 4.22f, -10.0f, BlockTexture.STONE_ARCH)

        box(22.0f, 3.05f, -6.0f, 25.2f, 3.40f, 8.0f, BlockTexture.STONE_ARCH)
        box(24.8f, 3.40f, -6.0f, 25.2f, 4.22f, 8.0f, BlockTexture.STONE_ARCH)
        box(22.0f, 3.40f, -6.0f, 25.2f, 4.22f, -5.6f, BlockTexture.STONE_ARCH)
        box(22.0f, 3.40f, 7.6f, 25.2f, 4.22f, 8.0f, BlockTexture.STONE_ARCH)

        // Mansion Roof Slab + Interior Furniture/Crate Cover
        box(-22.4f, 7.2f, -10.4f, 22.4f, 7.8f, 20.4f, BlockTexture.TERRACOTTA, solid = false)
        box(-19.5f, 0f, -6.5f, -17.5f, 1.3f, -4.5f, BlockTexture.WOOD_CRATE)
        box(-19.5f, 0f, 14.5f, -17.5f, 1.4f, 16.5f, BlockTexture.WOOD_CRATE)
        box(10.0f, 0f, -5.5f, 11.8f, 1.35f, -3.7f, BlockTexture.WOOD_CRATE)
        box(-19.2f, 3.40f, 13.5f, -17.4f, 4.75f, 15.3f, BlockTexture.WOOD_CRATE)
        box(10.2f, 3.40f, -6.5f, 12.0f, 4.75f, -4.7f, BlockTexture.WOOD_CRATE)

        // ============================================================
        // 8. SOUTH SECTOR: T-SPAWN, GREENHOUSE & BOATHOUSE (Z = 20..48)
        // ============================================================
        // South-West Greenhouse / Conservatory (X = -38..-16, Z = 26..39, alley X=-42..-38)
        box(-38.0f, 0f, 26.0f, -30.0f, 4.4f, 27.2f, BlockTexture.BRICK_WAREHOUSE)
        box(-25.0f, 0f, 26.0f, -16.0f, 4.4f, 27.2f, BlockTexture.BRICK_WAREHOUSE)
        box(-38.0f, 0f, 37.8f, -30.0f, 4.4f, 39.0f, BlockTexture.BRICK_WAREHOUSE)
        box(-25.0f, 0f, 37.8f, -16.0f, 4.4f, 39.0f, BlockTexture.BRICK_WAREHOUSE)
        box(-38.0f, 0f, 27.2f, -36.8f, 4.4f, 37.8f, BlockTexture.BRICK_WAREHOUSE)
        box(-17.2f, 0f, 27.2f, -16.0f, 4.4f, 30.5f, BlockTexture.BRICK_WAREHOUSE)
        box(-17.2f, 0f, 34.5f, -16.0f, 4.4f, 37.8f, BlockTexture.BRICK_WAREHOUSE)
        box(-38.2f, 4.4f, 25.8f, -15.8f, 4.9f, 39.2f, BlockTexture.AWNING_GREEN, solid = false)
        box(-28.0f, 0f, 31.5f, -26.0f, 1.55f, 33.5f, BlockTexture.WOOD_CRATE)

        // South-East Boathouse / T-Staging Bunker (X = 14..38, Z = 26..39, alley X=38..42)
        box(14.0f, 0f, 26.0f, 23.0f, 4.4f, 27.2f, BlockTexture.BRICK_WAREHOUSE)
        box(28.0f, 0f, 26.0f, 38.0f, 4.4f, 27.2f, BlockTexture.BRICK_WAREHOUSE)
        box(14.0f, 0f, 37.8f, 23.0f, 4.4f, 39.0f, BlockTexture.BRICK_WAREHOUSE)
        box(28.0f, 0f, 37.8f, 38.0f, 4.4f, 39.0f, BlockTexture.BRICK_WAREHOUSE)
        box(14.0f, 0f, 27.2f, 15.2f, 4.4f, 30.5f, BlockTexture.BRICK_WAREHOUSE)
        box(14.0f, 0f, 34.5f, 15.2f, 4.4f, 37.8f, BlockTexture.BRICK_WAREHOUSE)
        box(36.8f, 0f, 27.2f, 38.0f, 4.4f, 37.8f, BlockTexture.BRICK_WAREHOUSE)
        box(13.8f, 4.4f, 25.8f, 38.2f, 4.9f, 39.2f, BlockTexture.AWNING_RED, solid = false)
        box(24.5f, 0f, 31.5f, 26.5f, 1.55f, 33.5f, BlockTexture.WOOD_CRATE)

        // T-Spawn Rear Yard Cover Crates
        box(-11.5f, 0f, 40.5f, -9.5f, 1.5f, 42.5f, BlockTexture.WOOD_CRATE)
        box(9.5f, 0f, 40.5f, 11.5f, 1.5f, 42.5f, BlockTexture.WOOD_CRATE)
        box(-1.5f, 0f, 37.5f, 0.8f, 1.6f, 39.5f, BlockTexture.WOOD_CRATE)

        // ============================================================
        // 9. SPAWNS, ZONES, 4 HOSTAGES, PICKUPS & 38-NODE GRAPH
        // ============================================================
        val spawns = listOf(
            // Terrorists (South Courtyard facing North 180 deg)
            SpawnPoint(-6f, 0.05f, 44f, 180f, Team.TERRORIST),
            SpawnPoint(0f, 0.05f, 45f, 180f, Team.TERRORIST),
            SpawnPoint(6f, 0.05f, 44f, 180f, Team.TERRORIST),
            SpawnPoint(-13f, 0.05f, 43f, 165f, Team.TERRORIST),
            SpawnPoint(13f, 0.05f, 43f, 195f, Team.TERRORIST),
            SpawnPoint(-24f, 0.05f, 44f, 180f, Team.TERRORIST),
            SpawnPoint(24f, 0.05f, 44f, 180f, Team.TERRORIST),
            SpawnPoint(3f, 0.05f, 41.5f, 180f, Team.TERRORIST),
            // Counter-Terrorists (North Courtyard & Helipad facing South 0 deg)
            SpawnPoint(-5f, 0.05f, -43f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(0f, 0.05f, -44f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(5f, 0.05f, -43f, 0f, Team.COUNTER_TERRORIST),
            SpawnPoint(-12f, 0.05f, -41f, 10f, Team.COUNTER_TERRORIST),
            SpawnPoint(12f, 0.05f, -41f, -10f, Team.COUNTER_TERRORIST),
            SpawnPoint(-19f, 0.05f, -40f, 15f, Team.COUNTER_TERRORIST),
            SpawnPoint(19f, 0.05f, -40f, -15f, Team.COUNTER_TERRORIST),
            SpawnPoint(0f, 0.05f, -37f, 0f, Team.COUNTER_TERRORIST)
        )

        val buyZones = listOf(
            ZoneBox(-28f, 0f, 38f, 28f, 4.5f, 48f, Team.TERRORIST),
            ZoneBox(-24f, 0f, -48f, 24f, 4.5f, -34f, Team.COUNTER_TERRORIST)
        )

        val rescueZone = ZoneBox(-6.5f, 0f, -47.0f, 6.5f, 4.0f, -38.0f, Team.COUNTER_TERRORIST)

        // 4 Hostages across Upstairs West, Upstairs East, Ground Ballroom & Underground Vault!
        val hostages = listOf(
            HostageSpawn(1, -14.5f, 3.45f, 12.0f, 90f),   // 2nd Floor West Library
            HostageSpawn(2, 14.5f, 3.45f, -3.5f, 180f),   // 2nd Floor East Gallery
            HostageSpawn(3, 14.5f, 0.05f, -2.5f, 180f),   // Ground Floor North Ballroom
            HostageSpawn(4, 0.0f, -2.95f, -20.5f, 0f)     // Underground North Sewer Vault
        )

        val pickups = listOf(
            PickupSpawn(1, 0f, 3.45f, -11.5f, PickupKind.WEAPON, WeaponType.AWP),       // North Mansion Balcony Sniper
            PickupSpawn(2, 0f, 0.05f, 0f, PickupKind.WEAPON, WeaponType.AK47),           // Central Foyer
            PickupSpawn(3, -15f, 0.05f, 11f, PickupKind.WEAPON, WeaponType.M4A1),        // Ground West Library
            PickupSpawn(4, 31f, 0.05f, -28f, PickupKind.WEAPON, WeaponType.SG552),       // NE Guard Garage
            PickupSpawn(5, -27f, 0.05f, 32f, PickupKind.WEAPON, WeaponType.M3_SHOTGUN),  // SW Greenhouse
            PickupSpawn(6, 25f, 0.05f, 32f, PickupKind.WEAPON, WeaponType.P90),          // SE Boathouse
            PickupSpawn(7, 0f, -2.95f, 10f, PickupKind.WEAPON, WeaponType.AK47),         // Underground Cross-Tunnel
            PickupSpawn(8, 20f, -2.95f, -16f, PickupKind.WEAPON, WeaponType.M4A1),       // Underground East Vault
            PickupSpawn(9, -15f, 3.45f, -3f, PickupKind.MEDKIT),                         // Upstairs West
            PickupSpawn(10, 14f, 3.45f, 13f, PickupKind.ARMOR),                          // Upstairs East
            PickupSpawn(11, -38f, 0.05f, 0f, PickupKind.MEDKIT),                         // West Flank Alley
            PickupSpawn(12, 38f, 0.05f, 15f, PickupKind.ARMOR),                          // East Armory Shed
            PickupSpawn(13, -28f, -2.95f, 10f, PickupKind.MEDKIT),                       // Underground West Junction
            PickupSpawn(14, 0f, -2.95f, -22f, PickupKind.ARMOR)                          // Underground North Vault
        )

        // 40-Node Connected Navigation Graph spanning all 3 elevation layers & flank alleys
        val waypoints = listOf(
            // North Courtyard & CT Spawn (0..4)
            Waypoint(0, 0f, 0.05f, -42f, listOf(1, 2, 3), "CT_RESCUE_SPAWN"),
            Waypoint(1, -13.5f, 0.05f, -33f, listOf(0, 2, 4, 5), "CT_NW_COURTYARD"),
            Waypoint(2, 0f, 0.05f, -28f, listOf(0, 1, 3, 6), "CT_DRIVEWAY"),
            Waypoint(3, 14f, 0.05f, -31f, listOf(0, 2, 7, 8), "CT_NE_COURTYARD"),
            Waypoint(4, -28f, 0.05f, -35f, listOf(1, 5, 28), "NW_SEWER_TOP"),
            // West Flank & Garden Maze (5, 9, 10, 11)
            Waypoint(5, -38f, 0.05f, -18f, listOf(1, 4, 9), "WEST_ALLEY_N"),
            Waypoint(6, 0f, 0.05f, -15f, listOf(2, 7, 14, 15), "MANSION_DRIVEWAY"),
            Waypoint(7, 14f, 0.05f, -15f, listOf(3, 6, 8, 18), "MANSION_NE_YARD"),
            Waypoint(8, 32f, 0.05f, -28f, listOf(3, 7, 12), "NE_GUARD_GARAGE"),
            Waypoint(9, -38f, 0.05f, 5.2f, listOf(5, 10, 11), "WEST_ALLEY_MID"),
            Waypoint(10, -27.5f, 0.05f, 5.2f, listOf(9, 15, 16), "WEST_GARDEN_GATE"),
            Waypoint(11, -38f, 0.05f, 18f, listOf(9, 25, 38), "WEST_ALLEY_S"),
            // East Garden & Armory (12, 13)
            Waypoint(12, 30f, 0.05f, -7.5f, listOf(8, 13, 18, 31), "EAST_SEWER_TOP"),
            Waypoint(13, 38f, 0.05f, 15f, listOf(12, 20, 27), "EAST_ARMORY"),
            // Mansion Ground Floor (14..21)
            Waypoint(14, 0f, 0.05f, -4f, listOf(6, 15, 17, 18), "FOYER_NORTH"),
            Waypoint(15, -14.5f, 0.05f, -2f, listOf(6, 10, 14, 16), "GROUND_DINING"),
            Waypoint(16, -14.5f, 0.05f, 12.5f, listOf(10, 15, 17, 25, 38), "GROUND_LIBRARY"),
            Waypoint(17, 0f, 0.05f, 4.0f, listOf(14, 16, 19, 22), "GROUND_STAIR_FOOT"),
            Waypoint(18, 14.5f, 0.05f, -3f, listOf(7, 12, 14, 19), "GROUND_BALLROOM"),
            Waypoint(19, 13.5f, 0.05f, 12.5f, listOf(17, 18, 20, 21, 27), "GROUND_KITCHEN"),
            Waypoint(20, 24.5f, 0.05f, 13.5f, listOf(13, 19, 27), "EAST_BACK_PORCH"),
            Waypoint(21, 18.8f, 0.05f, 18.0f, listOf(19, 23), "EAST_STAIR_BOTTOM"),
            // Mansion 2nd Floor (22, 23, 24, 34, 35, 36, 37)
            Waypoint(22, 0f, 3.45f, 17.0f, listOf(17, 34, 35), "UPSTAIRS_CENTER_REAR"),
            Waypoint(23, 18.8f, 3.45f, 9.0f, listOf(21, 35, 36), "UPSTAIRS_EAST_STAIR_TOP"),
            Waypoint(24, 0f, 3.45f, -5.5f, listOf(34, 36, 39), "UPSTAIRS_FRONT_BRIDGE"),
            // South Courtyard & T Spawn (25, 26, 27)
            Waypoint(25, -26f, 0.05f, 32f, listOf(11, 16, 26, 38), "SW_GREENHOUSE"),
            Waypoint(26, 0f, 0.05f, 43f, listOf(25, 27, 33), "T_SPAWN_COURTYARD"),
            Waypoint(27, 25f, 0.05f, 32f, listOf(13, 19, 20, 26), "SE_BOATHOUSE"),
            // Underground Labyrinth (28..33, 40)
            Waypoint(28, -28f, -2.95f, -18f, listOf(4, 29, 30), "UG_NW_LANDING"),
            Waypoint(29, 0f, -2.95f, -18f, listOf(28, 32, 40), "UG_NORTH_VAULT"),
            Waypoint(30, -28f, -2.95f, 10f, listOf(28, 32, 33), "UG_WEST_JUNCTION"),
            Waypoint(31, 30f, -2.95f, 10f, listOf(12, 32, 40), "UG_EAST_LANDING"),
            Waypoint(32, 0f, -2.95f, 10f, listOf(29, 30, 31, 33), "UG_CENTER_CROSS"),
            Waypoint(33, -6f, -2.95f, 23f, listOf(26, 30, 32), "UG_SOUTH_STAIR_BOT"),
            // Upstairs Rooms & Balconies (34..39)
            Waypoint(34, -14.5f, 3.45f, 12.0f, listOf(22, 37, 39), "UPSTAIRS_WEST_LIB"),
            Waypoint(35, 13.5f, 3.45f, 12.0f, listOf(22, 23, 36), "UPSTAIRS_EAST_S"),
            Waypoint(36, 13.5f, 3.45f, -5.0f, listOf(23, 24, 35), "UPSTAIRS_EAST_N"),
            Waypoint(37, -23.5f, 3.45f, 8.0f, listOf(34, 38), "UPSTAIRS_WEST_BALCONY"),
            Waypoint(38, -23.5f, 0.05f, 21.0f, listOf(11, 16, 25, 37), "WEST_BALCONY_STAIR_BOT"),
            Waypoint(39, -14.5f, 3.45f, -5.0f, listOf(24, 34), "UPSTAIRS_WEST_N"),
            Waypoint(40, 20f, -2.95f, -16f, listOf(29, 31), "UG_EAST_VAULT")
        )

        return GameMapData(
            mapType = GameMap.CS_MANSION,
            worldMinX = -41.5f,
            worldMaxX = 41.5f,
            worldMinZ = -47.5f,
            worldMaxZ = 47.5f,
            skyTopColor = floatArrayOf(0.14f, 0.22f, 0.36f),
            skyHorizonColor = floatArrayOf(0.56f, 0.62f, 0.72f),
            fogColor = floatArrayOf(0.50f, 0.56f, 0.64f),
            fogDensity = 0.007f,
            blocks = blocks,
            spawns = spawns,
            buyZones = buyZones,
            rescueZone = rescueZone,
            hostages = hostages,
            pickups = pickups,
            waypoints = waypoints
        )
    }
}
