package com.example.game.engine

import com.example.game.map.PickupKind
import com.example.game.model.CosplayArchetype
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.Team
import com.example.game.model.WeaponInstance
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponType

enum class RoundPhase {
    FREEZE_TIME,
    LIVE,
    ROUND_END,
    MATCH_END
}

enum class SpectatorMode {
    FREE_ROAM,
    FOLLOW_TARGET
}

enum class HitZone(val multiplier: Float, val label: String) {
    HEAD(4.0f, "HEADSHOT"),
    CHEST(1.0f, "BODY"),
    LEGS(0.75f, "LEGS")
}

class Combatant(
    val id: Int,
    val name: String,
    val isPlayer: Boolean,
    var team: Team,
    val archetype: CosplayArchetype
) {
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var yawDeg: Float = 0f
    var pitchDeg: Float = 0f
    var onGround: Boolean = true
    var crouching: Boolean = false

    var health: Int = 100
    var armor: Int = 0
    var hasHelmet: Boolean = false
    var alive: Boolean = true
    var money: Int = 800
    var kills: Int = 0
    var deaths: Int = 0

    var primaryWeapon: WeaponInstance? = null
    var secondaryWeapon: WeaponInstance? = WeaponInstance(WeaponType.GLOCK18)
    var knifeWeapon: WeaponInstance = WeaponInstance(WeaponType.KNIFE)
    var grenadeWeapon: WeaponInstance? = null
    var heGrenadeCount: Int = 0
    var smokeGrenadeCount: Int = 0
    var preferredGrenadeType: WeaponType = WeaponType.HE_GRENADE
    var activeSlot: WeaponSlot = WeaponSlot.SECONDARY

    var isRemoteHuman: Boolean = false
    var fireCooldownSec: Float = 0f
    var reloadTimerSec: Float = 0f
    var recoilPitchOffset: Float = 0f
    var recoilSpreadBonus: Float = 0f
    var scopeLevel: Int = 0 // 0=none, 1=zoom1, 2=zoom2
    var muzzleFlashTimer: Float = 0f
    var hurtFlashTimer: Float = 0f
    var shootStanceTimer: Float = 0f
    var walkCycle: Float = 0f
    var moveBlend: Float = 0f
    var strideSign: Float = 1f
    var strafeLeanDeg: Float = 0f
    var crouchBlend: Float = 0f
    var visualY: Float = 0f
    var bodyYawDeg: Float = 0f
    var aimBlend: Float = 0f
    var deathCorpseTimerSec: Float = 0f
    var deathElapsedSec: Float = 0f
    var deathFallBackward: Boolean = true
    var deathSideRollDeg: Float = 0f
    var idlePhase: Float = id * 1.37f
    var respawnTimerSec: Float = 0f
    var spawnProtectSec: Float = 0f

    // Bot AI state
    var targetWaypointId: Int = -1
    var reactionTimerSec: Float = 0f
    var botBurstRemaining: Int = 0
    var botStrafeDir: Float = 1f
    var botStrafeTimer: Float = 0f
    var botCrouchTimerSec: Float = 0f
    var botPathRefreshTimer: Float = 0f

    fun hasAnyGrenade(): Boolean = heGrenadeCount > 0 || smokeGrenadeCount > 0

    fun syncGrenadeSlot() {
        val chosen: WeaponType? = when {
            preferredGrenadeType == WeaponType.HE_GRENADE && heGrenadeCount > 0 -> WeaponType.HE_GRENADE
            preferredGrenadeType == WeaponType.SMOKE_GRENADE && smokeGrenadeCount > 0 -> WeaponType.SMOKE_GRENADE
            heGrenadeCount > 0 -> WeaponType.HE_GRENADE
            smokeGrenadeCount > 0 -> WeaponType.SMOKE_GRENADE
            else -> null
        }
        if (chosen != null) {
            preferredGrenadeType = chosen
            if (grenadeWeapon?.type != chosen) {
                grenadeWeapon = WeaponInstance(chosen)
            }
        } else {
            grenadeWeapon = null
        }
    }

    fun activeWeapon(): WeaponInstance {
        return when (activeSlot) {
            WeaponSlot.PRIMARY -> primaryWeapon ?: secondaryWeapon ?: knifeWeapon
            WeaponSlot.SECONDARY -> secondaryWeapon ?: knifeWeapon
            WeaponSlot.GRENADE -> grenadeWeapon ?: secondaryWeapon ?: knifeWeapon
            WeaponSlot.KNIFE -> knifeWeapon
        }
    }

    fun eyeHeight(): Float = if (crouching) 1.12f else 1.70f
    fun bodyHeight(): Float = if (crouching) 1.28f else 1.90f
}

data class HostageEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawDeg: Float,
    var followingPlayerId: Int? = null,
    var rescued: Boolean = false,
    var alive: Boolean = true,
    var walkCycle: Float = 0f
)

data class ChickenEntity(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawDeg: Float,
    var targetX: Float,
    var targetZ: Float,
    var walkCycle: Float = 0f,
    var pauseSec: Float = 0f,
    var peckPhase: Float = 0f
)

data class PickupEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val kind: PickupKind,
    val weaponType: WeaponType? = null,
    var cooldownSec: Float = 0f,
    var bobPhase: Float = id * 0.9f,
    val isDropped: Boolean = false,
    val clipAmmo: Int = weaponType?.clipSize ?: 0,
    val reserveAmmo: Int = weaponType?.maxReserve ?: 0,
    val silenced: Boolean = (weaponType == WeaponType.USP45 || weaponType == WeaponType.M4A1 || weaponType == WeaponType.TMP),
    val yawDeg: Float = 0f,
    var expireSec: Float = 0f,
    val dropperLockId: Int = -1,
    var dropperLockSec: Float = 0f
)

data class GrenadeEntity(
    val id: Int = 0,
    val ownerId: Int,
    val ownerTeam: Team,
    val type: WeaponType = WeaponType.HE_GRENADE,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var fuseSec: Float = 1.65f
)

data class SmokeCloudEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    var radius: Float = 4.6f,
    var lifeSec: Float = 15.0f,
    val maxLifeSec: Float = 15.0f
)

data class BulletTracer(
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float,
    var lifeSec: Float,
    val maxLifeSec: Float = 0.085f,
    val isTeamBlue: Boolean
)

data class ParticleBurst(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    var lifeSec: Float,
    val size: Float = 0.08f
)

data class KillFeedEntry(
    val id: Long,
    val killerName: String,
    val killerTeam: Team,
    val victimName: String,
    val victimTeam: Team,
    val weaponCode: String,
    val isHeadshot: Boolean,
    val timestampMs: Long
)

data class RadarBlip(
    val x: Float,
    val z: Float,
    val team: Team?,
    val isPlayer: Boolean,
    val isHostage: Boolean = false,
    val isRescueZone: Boolean = false,
    val yawDeg: Float = 0f
)

data class ScoreboardRow(
    val id: Int,
    val name: String,
    val team: Team,
    val kills: Int,
    val deaths: Int,
    val money: Int,
    val alive: Boolean,
    val isPlayer: Boolean
)

data class HudSnapshot(
    val map: GameMap = GameMap.CS_ITALY,
    val mode: GameMode = GameMode.CLASSIC_RESCUE,
    val roundPhase: RoundPhase = RoundPhase.FREEZE_TIME,
    val roundNumber: Int = 1,
    val maxRounds: Int = 15,
    val ctScore: Int = 0,
    val tScore: Int = 0,
    val phaseTimeLeftSec: Int = 5,
    val buyTimeLeftSec: Int = 45,
    val inBuyZone: Boolean = true,
    val playerTeam: Team = Team.COUNTER_TERRORIST,
    val playerAlive: Boolean = true,
    val health: Int = 100,
    val armor: Int = 0,
    val hasHelmet: Boolean = false,
    val money: Int = 800,
    val activeSlot: WeaponSlot = WeaponSlot.SECONDARY,
    val activeWeapon: WeaponType = WeaponType.GLOCK18,
    val clipAmmo: Int = 20,
    val reserveAmmo: Int = 120,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val silenced: Boolean = false,
    val scopeLevel: Int = 0,
    val hasPrimary: Boolean = false,
    val primaryType: WeaponType? = null,
    val hasSecondary: Boolean = true,
    val secondaryType: WeaponType? = WeaponType.GLOCK18,
    val hasGrenade: Boolean = false,
    val heCount: Int = 0,
    val smokeCount: Int = 0,
    val activeGrenadeType: WeaponType? = null,
    val crosshairSpread: Float = 0.015f,
    val aimingAtEnemy: Boolean = false,
    val autoAimLockEnabled: Boolean = true,
    val lockedTargetName: String? = null,
    val lockedTargetDistance: Float = 0f,
    val hitMarkerAlpha: Float = 0f,
    val hitMarkerHeadshot: Boolean = false,
    val damageFlashAlpha: Float = 0f,
    val nearHostagePrompt: Boolean = false,
    val nearPickupWeaponName: String? = null,
    val hostagesFollowing: Int = 0,
    val hostagesRescued: Int = 0,
    val totalHostages: Int = 3,
    val ctAliveCount: Int = 0,
    val tAliveCount: Int = 0,
    val bannerTitle: String = "",
    val bannerSubtitle: String = "",
    val killFeed: List<KillFeedEntry> = emptyList(),
    val radarBlips: List<RadarBlip> = emptyList(),
    val playerYawDeg: Float = 0f,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val worldMinX: Float = -28f,
    val worldMaxX: Float = 28f,
    val worldMinZ: Float = -32f,
    val worldMaxZ: Float = 32f,
    val scoreboard: List<ScoreboardRow> = emptyList(),
    val fps: Int = 60,
    val respawnTimeLeftSec: Int = 0,
    val fragLimit: Int = 30,
    val spectatorMode: SpectatorMode = SpectatorMode.FREE_ROAM,
    val spectatorTargetName: String? = null,
    val isLanMultiplayer: Boolean = false,
    val isLanHost: Boolean = false,
    val lanRoleLabel: String = "",
    val currentZoneName: String = ""
)
