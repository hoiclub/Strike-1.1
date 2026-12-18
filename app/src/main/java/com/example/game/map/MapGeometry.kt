package com.example.game.map

import com.example.game.model.GameMap
import com.example.game.model.Team
import com.example.game.model.WeaponType

enum class BlockTexture {
    COBBLESTONE,
    ITALY_STUCCO,
    TERRACOTTA,
    WOOD_CRATE,
    STONE_ARCH,
    WATER,
    AWNING_RED,
    AWNING_GREEN,
    CONCRETE_FLOOR,
    BUNKER_WALL,
    HAZARD_STRIPE,
    METAL_GRATE,
    WOOD_FLOOR,
    RESCUE_PAD,
    SANDSTONE,
    SAND_FLOOR,
    DESERT_DOOR,
    BRICK_WAREHOUSE,
    ROLLUP_DOOR,
    ICE_FLOOR,
    ICE_BLOCK,
    SNOW_WALL,
    ITALY_WALL_YELLOW,
    ITALY_WALL_SALMON,
    ITALY_WINE_BARREL,
    ITALY_FRUIT_CRATE,
    ITALY_VEG_CRATE,
    ITALY_SHUTTER,
    ITALY_CARPET,
    ITALY_PAINTING,
    ITALY_RADIO,
    ITALY_WOOD_DOOR,
    ITALY_STONE_BASE,
    ITALY_WHITE_CURB,
    ITALY_FLEUR_CREST,
    ITALY_FLOWER_WINDOW,
    AWNING_BLUE
}

data class MapBlock(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val texture: BlockTexture,
    val solid: Boolean = true,
    val uvScale: Float = 0.5f,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f
)

data class SpawnPoint(
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val team: Team? = null // null = FFA / Deathmatch spawn
)

data class ZoneBox(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val team: Team? = null
) {
    fun contains(x: Float, y: Float, z: Float): Boolean =
        x in minX..maxX && y in (minY - 0.5f)..(maxY + 2.0f) && z in minZ..maxZ
}

data class Waypoint(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val neighbors: List<Int>,
    val tag: String = ""
)

enum class PickupKind {
    WEAPON,
    MEDKIT,
    ARMOR
}

data class PickupSpawn(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val kind: PickupKind,
    val weaponType: WeaponType? = null
)

data class HostageSpawn(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float
)

data class GameMapData(
    val mapType: GameMap,
    val worldMinX: Float,
    val worldMaxX: Float,
    val worldMinZ: Float,
    val worldMaxZ: Float,
    val skyTopColor: FloatArray,
    val skyHorizonColor: FloatArray,
    val fogColor: FloatArray,
    val fogDensity: Float,
    val blocks: List<MapBlock>,
    val spawns: List<SpawnPoint>,
    val buyZones: List<ZoneBox>,
    val rescueZone: ZoneBox?,
    val hostages: List<HostageSpawn>,
    val pickups: List<PickupSpawn>,
    val waypoints: List<Waypoint>,
    val objMesh: ObjMapMesh? = null
)
