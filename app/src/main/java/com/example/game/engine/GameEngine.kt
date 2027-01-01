package com.example.game.engine

import com.example.game.audio.RetroSoundEngine
import com.example.game.audio.SfxType
import com.example.game.map.AssaultMapBuilder
import com.example.game.map.DeathmatchMapBuilder
import com.example.game.map.Dust2MapBuilder
import com.example.game.map.GameMapData
import com.example.game.map.IceworldMapBuilder
import com.example.game.map.ItalyMapBuilder
import com.example.game.map.MansionMapBuilder
import com.example.game.map.ObjMapMesh
import com.example.game.map.PickupKind
import com.example.game.model.CosplayArchetype
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.game.model.TouchHudConfig
import com.example.game.model.WeaponInstance
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponType
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class RemoteHumanInput(
    var moveX: Float = 0f,
    var moveY: Float = 0f,
    var yawDeg: Float = 0f,
    var pitchDeg: Float = 0f,
    var fireHeld: Boolean = false,
    var jumpQueued: Boolean = false,
    var crouchToggled: Boolean = false
)

enum class LanActionType {
    BUY_WEAPON,
    BUY_KEVLAR,
    BUY_AMMO,
    AUTO_BUY,
    REBUY,
    RELOAD,
    TOGGLE_SCOPE_SILENCER,
    SWITCH_SLOT,
    SELECT_GRENADE,
    USE_ACTION,
    SWITCH_TEAM,
    RESTART_MATCH,
    FIRE_TAP,
    DROP_WEAPON,
    TOGGLE_SILENCER
}

data class LanActionEvent(
    val type: LanActionType,
    val arg0: Int = 0
)

data class LanFxEvent(
    val kind: Int, // 0=tracer, 1=particles, 2=sound
    val x1: Float = 0f,
    val y1: Float = 0f,
    val z1: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val z2: Float = 0f,
    val arg0: Int = 0,
    val arg1: Int = 0,
    val volume: Float = 0.8f
)

data class HostCombatantSnapshot(
    val id: Int,
    val name: String,
    val team: Team,
    val archetype: CosplayArchetype,
    val isRemoteHuman: Boolean,
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val yawDeg: Float,
    val pitchDeg: Float,
    val bodyYawDeg: Float,
    val onGround: Boolean,
    val crouching: Boolean,
    val crouchBlend: Float,
    val moveBlend: Float,
    val aimBlend: Float,
    val walkCycle: Float,
    val alive: Boolean,
    val health: Int,
    val armor: Int,
    val hasHelmet: Boolean,
    val money: Int,
    val kills: Int,
    val deaths: Int,
    val primaryType: WeaponType?,
    val primaryClip: Int,
    val primaryReserve: Int,
    val primarySilenced: Boolean,
    val secondaryType: WeaponType?,
    val secondaryClip: Int,
    val secondaryReserve: Int,
    val secondarySilenced: Boolean,
    val activeSlot: WeaponSlot,
    val preferredGrenadeType: WeaponType,
    val heCount: Int,
    val smokeCount: Int,
    val scopeLevel: Int,
    val shootStanceTimer: Float,
    val muzzleFlashTimer: Float,
    val hurtFlashTimer: Float,
    val deathCorpseTimerSec: Float,
    val deathElapsedSec: Float,
    val deathFallBackward: Boolean,
    val deathSideRollDeg: Float,
    val reloadTimerSec: Float,
    val respawnTimerSec: Float
)

data class HostHostageSnapshot(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val followingPlayerId: Int?,
    val rescued: Boolean,
    val alive: Boolean,
    val walkCycle: Float
)

data class HostPickupSnapshot(
    val id: Int,
    val cooldownSec: Float,
    val isDropped: Boolean = false,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val kind: PickupKind = PickupKind.MEDKIT,
    val weaponType: WeaponType? = null,
    val yawDeg: Float = 0f,
    val clipAmmo: Int = 0,
    val reserveAmmo: Int = 0,
    val silenced: Boolean = false
)

data class HostGrenadeSnapshot(
    val id: Int,
    val ownerId: Int,
    val ownerTeam: Team,
    val type: WeaponType,
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val fuseSec: Float
)

data class HostSmokeSnapshot(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val lifeSec: Float,
    val maxLifeSec: Float
)

data class HostSnapshotData(
    val roundNumber: Int,
    val ctScore: Int,
    val tScore: Int,
    val roundPhase: RoundPhase,
    val phaseTimerSec: Float,
    val buyTimeLeftSec: Float,
    val bannerTitle: String,
    val bannerSubtitle: String,
    val combatants: List<HostCombatantSnapshot>,
    val hostages: List<HostHostageSnapshot>,
    val pickups: List<HostPickupSnapshot>,
    val grenades: List<HostGrenadeSnapshot>,
    val smokes: List<HostSmokeSnapshot>,
    val killFeed: List<KillFeedEntry>,
    val fxEvents: List<LanFxEvent>
)

class GameEngine(
    val setup: MatchSetupConfig,
    private val soundEngine: RetroSoundEngine,
    val isClientMirror: Boolean = false,
    private val localPlayerIdOverride: Int? = null,
    customCombatants: List<Combatant>? = null,
    val isLanMultiplayer: Boolean = false,
    val isLanHost: Boolean = false,
    val lanRoleLabel: String = "",
    val preloadedObjMesh: ObjMapMesh? = null
) {
    val mapData: GameMapData = when (setup.map) {
        GameMap.CS_ITALY -> ItalyMapBuilder.build(preloadedObjMesh)
        GameMap.DE_DUST2 -> Dust2MapBuilder.build()
        GameMap.CS_ASSAULT -> AssaultMapBuilder.build()
        GameMap.FY_ICEWORLD -> IceworldMapBuilder.build()
        GameMap.DM_CROSSFIRE -> DeathmatchMapBuilder.build()
        GameMap.CS_MANSION -> MansionMapBuilder.build()
    }

    private val botController = BotController(mapData, setup.difficulty)
    private val rnd = Random(System.currentTimeMillis())

    private val stateLock = Any()

    fun <T> runWithStateLock(block: () -> T): T = synchronized(stateLock) { block() }

    val combatants = mutableListOf<Combatant>()
    lateinit var player: Combatant
        private set

    val hostages = mutableListOf<HostageEntity>()
    val chickens = mutableListOf<ChickenEntity>()
    val pickups = mutableListOf<PickupEntity>()
    val grenades = mutableListOf<GrenadeEntity>()
    val smokeClouds = mutableListOf<SmokeCloudEntity>()
    val tracers = mutableListOf<BulletTracer>()
    val particles = mutableListOf<ParticleBurst>()
    private var radioCooldownSec = 0.8f
    private val killFeed = ArrayDeque<KillFeedEntry>()
    private var nextKillId = 1L
    private var nextGrenadeId = 1
    private var nextSmokeId = 1
    private var nextPickupId = 10_000

    // LAN synchronization hooks
    var onClientAction: ((LanActionEvent) -> Unit)? = null
    private val remoteHumanInputs = ConcurrentHashMap<Int, RemoteHumanInput>()
    private val pendingRemoteActions = ConcurrentLinkedQueue<Pair<Int, LanActionEvent>>()
    private val remoteAutoFireTimers = HashMap<Int, Float>()
    private val emittedLanFx = ConcurrentLinkedQueue<LanFxEvent>()
    @Volatile
    private var pendingHostSnapshot: HostSnapshotData? = null
    @Volatile
    var onLanDisconnectError: String? = null

    @Volatile
    var hudConfig: TouchHudConfig = TouchHudConfig()

    // Player live input states (written by Compose touch layer)
    @Volatile var inputMoveX: Float = 0f
    @Volatile var inputMoveY: Float = 0f // +1 forward, -1 backward
    @Volatile var inputFireHeld: Boolean = false
    @Volatile var inputJumpQueued: Boolean = false
    @Volatile var lanJumpPending: Boolean = false
    @Volatile var inputCrouchToggled: Boolean = false
    @Volatile var spectatorMoveVertical: Float = 0f
    @Volatile var paused: Boolean = false

    // Spectator camera state (active when !player.alive)
    @Volatile var spectatorMode: SpectatorMode = SpectatorMode.FREE_ROAM
    @Volatile var spectatorTargetId: Int? = null
    var spectatorCamX: Float = 0f
        private set
    var spectatorCamY: Float = 2.0f
        private set
    var spectatorCamZ: Float = 0f
        private set
    var spectatorCamYawDeg: Float = 0f
        private set
    var spectatorCamPitchDeg: Float = -14f
        private set

    private var lastBoughtPrimary: WeaponType? = null
    private var lastBoughtSecondary: WeaponType? = null

    var roundNumber = 1
        private set
    var ctScore = 0
        private set
    var tScore = 0
        private set
    var roundPhase = RoundPhase.FREEZE_TIME
        private set
    private var phaseTimerSec = 5f
    private var buyTimeLeftSec = 45f
    private var tLossStreak = 0
    private var ctLossStreak = 0

    private var bannerTitle = ""
    private var bannerSubtitle = ""
    private var bannerAutoClearSec = 0f
    private var hitMarkerTimer = 0f
    private var hitMarkerHeadshot = false
    private var footstepAccum = 0f
    private var autoFireTimer = 0f
    private var aimingAtEnemy = false
    private var lockedTargetName: String? = null
    private var lockedTargetDistance = 0f
    private var currentFps = 60
    private var fpsFrames = 0
    private var fpsTimer = 0f

    init {
        initTeamsAndEntities(customCombatants)
        startRound(resetEconomy = true)
    }

    private fun initTeamsAndEntities(customCombatants: List<Combatant>?) {
        val tNames = listOf("Phoenix_1", "Clarence", "Vinnie", "Garrett", "Derrick", "Stone", "Waldo")
        val ctNames = listOf("SEAL_6", "Connor", "Toby", "Gabe", "Ethan", "Zach", "Rock")
        val tSkins = listOf(CosplayArchetype.T_CRIMSON_IDOL, CosplayArchetype.T_NEON_KITTY, CosplayArchetype.T_VELVET_REBEL)
        val ctSkins = listOf(CosplayArchetype.CT_SWAT_CAPTAIN, CosplayArchetype.CT_CYBER_ENFORCER, CosplayArchetype.CT_TACTICAL_ACE)

        if (!customCombatants.isNullOrEmpty()) {
            combatants.addAll(customCombatants)
            player = combatants.firstOrNull { it.id == localPlayerIdOverride }
                ?: combatants.firstOrNull { it.isPlayer }
                ?: combatants.first()
        } else {
            var nextId = 1
            val playerSkin = if (setup.playerTeam == Team.TERRORIST) tSkins[0] else ctSkins[0]
            player = Combatant(
                id = nextId++,
                name = "You",
                isPlayer = true,
                team = setup.playerTeam,
                archetype = playerSkin
            )
            combatants.add(player)

            for (i in 0 until setup.terroristBots) {
                combatants.add(
                    Combatant(
                        id = nextId++,
                        name = tNames[i % tNames.size],
                        isPlayer = false,
                        team = Team.TERRORIST,
                        archetype = tSkins[i % tSkins.size]
                    )
                )
            }
            for (i in 0 until setup.ctBots) {
                combatants.add(
                    Combatant(
                        id = nextId++,
                        name = ctNames[i % ctNames.size],
                        isPlayer = false,
                        team = Team.COUNTER_TERRORIST,
                        archetype = ctSkins[i % ctSkins.size]
                    )
                )
            }
        }

        mapData.pickups.forEach { p ->
            pickups.add(PickupEntity(p.id, p.x, p.y, p.z, p.kind, p.weaponType))
        }
    }

    private fun startRound(resetEconomy: Boolean) {
        grenades.clear()
        smokeClouds.clear()
        tracers.clear()
        particles.clear()

        if (setup.mode == GameMode.DEATHMATCH) {
            roundPhase = RoundPhase.LIVE
            phaseTimerSec = (setup.roundTimeSec * 2).toFloat()
            buyTimeLeftSec = 999f
            bannerTitle = "DEATHMATCH"
            bannerSubtitle = "Đạt ${setup.fragLimit} mạng để chiến thắng!"
            bannerAutoClearSec = 5.5f
        } else {
            roundPhase = RoundPhase.FREEZE_TIME
            phaseTimerSec = 5.0f
            buyTimeLeftSec = 45.0f
            bannerTitle = "VÒNG $roundNumber • CHUẨN BỊ"
            bannerSubtitle = "Nhấn nút MUA SÚNG (B) để trang bị vũ khí!"
            bannerAutoClearSec = 0f
        }

        // Reset hostages
        hostages.clear()
        mapData.hostages.forEach { hs ->
            hostages.add(HostageEntity(hs.id, hs.x, hs.y, hs.z, hs.yawDeg))
        }
        resetChickens()
        radioCooldownSec = 0.8f

        // Reset pickups (remove player-dropped guns from previous round)
        pickups.removeAll { it.isDropped }
        pickups.forEach { it.cooldownSec = 0f }

        var tIdx = 0
        var ctIdx = 0
        val tSpawns = mapData.spawns.filter { it.team == Team.TERRORIST }.ifEmpty { mapData.spawns }
        val ctSpawns = mapData.spawns.filter { it.team == Team.COUNTER_TERRORIST }.ifEmpty { mapData.spawns }

        for (c in combatants) {
            if (resetEconomy) {
                c.money = if (setup.mode == GameMode.DEATHMATCH) 16000 else setup.startingMoney
                c.kills = 0
                c.deaths = 0
            }
            val wasDead = !c.alive || resetEconomy
            c.alive = true
            c.health = 100
            c.crouching = false
            c.scopeLevel = 0
            c.reloadTimerSec = 0f
            c.fireCooldownSec = 0f
            c.recoilPitchOffset = 0f
            c.recoilSpreadBonus = 0f
            c.spawnProtectSec = if (setup.mode == GameMode.DEATHMATCH) 1.5f else 0f

            if (wasDead) {
                c.armor = 0
                c.hasHelmet = false
                c.primaryWeapon = null
                val defaultPistol = if (c.team == Team.COUNTER_TERRORIST) WeaponType.USP45 else WeaponType.GLOCK18
                c.secondaryWeapon = WeaponInstance(defaultPistol)
                c.activeSlot = WeaponSlot.SECONDARY
                c.heGrenadeCount = 0
                c.smokeGrenadeCount = 0
                c.grenadeWeapon = null
            } else {
                // Refill ammo clip & preserve survived loadout just like CS 1.0
                c.primaryWeapon?.let { it.clipAmmo = it.type.clipSize; it.reserveAmmo = it.type.maxReserve }
                c.secondaryWeapon?.let { it.clipAmmo = it.type.clipSize; it.reserveAmmo = it.type.maxReserve }
                c.syncGrenadeSlot()
                c.activeSlot = if (c.primaryWeapon != null) WeaponSlot.PRIMARY else WeaponSlot.SECONDARY
            }

            val sp = if (c.team == Team.TERRORIST) {
                tSpawns[tIdx++ % tSpawns.size]
            } else {
                ctSpawns[ctIdx++ % ctSpawns.size]
            }
            val spawnY = if (mapData.objMesh != null) {
                PhysicsAndRaycast.findFloorBelow(sp.x, sp.y + 1.5f, sp.z, 0.25f, mapData.blocks, mapData.objMesh)
            } else {
                sp.y
            }
            c.x = sp.x
            c.y = spawnY
            c.visualY = spawnY
            c.z = sp.z
            c.vx = 0f; c.vy = 0f; c.vz = 0f
            c.moveBlend = 0f
            c.crouchBlend = 0f
            c.strafeLeanDeg = 0f
            c.shootStanceTimer = 0f
            c.deathCorpseTimerSec = 0f
            c.deathElapsedSec = 0f
            c.botCrouchTimerSec = 0f
            c.yawDeg = sp.yawDeg
            c.bodyYawDeg = sp.yawDeg
            c.aimBlend = 0f
            c.pitchDeg = 0f
            c.targetWaypointId = -1
            if (c.isPlayer) {
                spectatorMode = SpectatorMode.FREE_ROAM
                spectatorTargetId = null
                spectatorMoveVertical = 0f
                spectatorCamX = sp.x
                spectatorCamY = sp.y + 1.6f
                spectatorCamZ = sp.z
                spectatorCamYawDeg = sp.yawDeg
                spectatorCamPitchDeg = 0f
            }

            if (!c.isPlayer && !c.isRemoteHuman) {
                botController.botAutoBuy(c, setup.mode == GameMode.DEATHMATCH)
            }
        }
        if (!isClientMirror) {
            soundEngine.play(SfxType.ROUND_START, 0.75f)
            emitSoundFx(SfxType.ROUND_START, player.x, player.y, player.z, 0.75f)
        }
    }

    fun rotatePlayer(deltaYawDeg: Float, deltaPitchDeg: Float) = synchronized(stateLock) {
        if (paused) return
        val ySign = if (hudConfig.invertY) -1f else 1f
        if (!player.alive) {
            val specSens = hudConfig.lookSensitivity * 0.19f
            spectatorCamYawDeg = (spectatorCamYawDeg - deltaYawDeg * specSens) % 360f
            spectatorCamPitchDeg = (spectatorCamPitchDeg - deltaPitchDeg * specSens * ySign).coerceIn(-82f, 82f)
            return
        }
        val scopeScale = when (player.scopeLevel) {
            1 -> if (player.activeWeapon().type.hasScope) 0.55f else 0.76f
            2 -> 0.28f
            else -> 1.0f
        }
        val sens = hudConfig.lookSensitivity * 0.19f * scopeScale
        player.yawDeg = (player.yawDeg - deltaYawDeg * sens) % 360f
        player.pitchDeg = (player.pitchDeg - deltaPitchDeg * sens * ySign).coerceIn(-82f, 82f)
    }

    fun cycleSpectatorTarget() = synchronized(stateLock) {
        val aliveOthers = combatants.filter { !it.isPlayer && it.alive }
        if (aliveOthers.isEmpty()) {
            spectatorMode = SpectatorMode.FREE_ROAM
            spectatorTargetId = null
            return
        }
        val ordered = aliveOthers.sortedByDescending { it.team == player.team }
        val currIdx = ordered.indexOfFirst { it.id == spectatorTargetId }
        val next = ordered[(currIdx + 1) % ordered.size]
        spectatorTargetId = next.id
        spectatorMode = SpectatorMode.FOLLOW_TARGET
    }

    fun setSpectatorFreeRoam() = synchronized(stateLock) {
        spectatorMode = SpectatorMode.FREE_ROAM
        spectatorTargetId = null
    }

    fun step(rawDt: Float) = synchronized(stateLock) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        fpsFrames++
        fpsTimer += dt
        if (fpsTimer >= 0.5f) {
            currentFps = (fpsFrames / fpsTimer).toInt().coerceAtLeast(1)
            fpsFrames = 0
            fpsTimer = 0f
        }
        if (paused && !isLanMultiplayer) return

        // Client mirror mode: apply latest authoritative snapshot from LAN Host, then update local visuals & prediction
        if (isClientMirror) {
            pendingHostSnapshot?.let { snap ->
                pendingHostSnapshot = null
                applyHostSnapshotInternal(snap)
            }
            if (hitMarkerTimer > 0f) hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)
            stepTracersAndParticles(dt)
            updateSmokeClouds(dt)
            updateChickens(dt)
            updateItalyRadio(dt)
            updatePlayer(dt)
            for (c in combatants) {
                if (c.muzzleFlashTimer > 0f) c.muzzleFlashTimer = (c.muzzleFlashTimer - dt).coerceAtLeast(0f)
                if (c.hurtFlashTimer > 0f) c.hurtFlashTimer = (c.hurtFlashTimer - dt).coerceAtLeast(0f)
                if (c.shootStanceTimer > 0f) c.shootStanceTimer = (c.shootStanceTimer - dt).coerceAtLeast(0f)
                if (!c.alive && c.deathCorpseTimerSec > 0f) {
                    c.deathCorpseTimerSec = (c.deathCorpseTimerSec - dt).coerceAtLeast(0f)
                    c.deathElapsedSec += dt
                }
            }
            return
        }

        // Host: drain remote human actions first
        while (true) {
            val item = pendingRemoteActions.poll() ?: break
            val target = combatants.firstOrNull { it.id == item.first }
            if (target != null) {
                executeRemoteHumanAction(target, item.second)
            }
        }

        if (hitMarkerTimer > 0f) hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)

        stepTracersAndParticles(dt)

        // Update phase timer
        phaseTimerSec -= dt
        if (bannerAutoClearSec > 0f) {
            bannerAutoClearSec -= dt
            if (bannerAutoClearSec <= 0f && roundPhase == RoundPhase.LIVE) {
                bannerTitle = ""
                bannerSubtitle = ""
            }
        }
        if (buyTimeLeftSec > 0f && roundPhase == RoundPhase.LIVE) {
            buyTimeLeftSec = (buyTimeLeftSec - dt).coerceAtLeast(0f)
        }

        when (roundPhase) {
            RoundPhase.FREEZE_TIME -> {
                if (phaseTimerSec <= 0f) {
                    roundPhase = RoundPhase.LIVE
                    phaseTimerSec = setup.roundTimeSec.toFloat()
                    bannerTitle = ""
                    bannerSubtitle = ""
                }
            }
            RoundPhase.LIVE -> {
                if (setup.mode == GameMode.CLASSIC_RESCUE) {
                    if (phaseTimerSec <= 0f) {
                        endRound(Team.TERRORIST, "HẾT GIỜ — KHỦNG BỐ THẮNG!")
                    }
                } else {
                    if (phaseTimerSec <= 0f) {
                        val winner = if (ctScore >= tScore) Team.COUNTER_TERRORIST else Team.TERRORIST
                        roundPhase = RoundPhase.MATCH_END
                        bannerTitle = "KẾT THÚC DEATHMATCH"
                        bannerSubtitle = if (winner == Team.COUNTER_TERRORIST) "Đặc Nhiệm Dẫn Điểm!" else "Khủng Bố Dẫn Điểm!"
                    }
                }
            }
            RoundPhase.ROUND_END -> {
                if (phaseTimerSec <= 0f) {
                    if (roundNumber >= setup.maxRounds) {
                        roundPhase = RoundPhase.MATCH_END
                        bannerTitle = if (ctScore >= tScore) "ĐẶC NHIỆM VÔ ĐỊCH!" else "KHỦNG BỐ VÔ ĐỊCH!"
                        bannerSubtitle = "Tỉ số chung cuộc: CT $ctScore - $tScore T"
                    } else {
                        roundNumber++
                        startRound(resetEconomy = false)
                    }
                }
            }
            RoundPhase.MATCH_END -> Unit
        }

        // Update local player (Host or Offline)
        updatePlayer(dt)

        // Update bots, remote humans, and corpse timers
        val isFreeze = (roundPhase == RoundPhase.FREEZE_TIME)
        for (c in combatants) {
            if (c.muzzleFlashTimer > 0f) c.muzzleFlashTimer = (c.muzzleFlashTimer - dt).coerceAtLeast(0f)
            if (c.hurtFlashTimer > 0f) c.hurtFlashTimer = (c.hurtFlashTimer - dt).coerceAtLeast(0f)
            if (c.shootStanceTimer > 0f) c.shootStanceTimer = (c.shootStanceTimer - dt).coerceAtLeast(0f)
            if (c.spawnProtectSec > 0f) c.spawnProtectSec = (c.spawnProtectSec - dt).coerceAtLeast(0f)

            if (!c.alive && c.deathCorpseTimerSec > 0f) {
                c.deathCorpseTimerSec = (c.deathCorpseTimerSec - dt).coerceAtLeast(0f)
                c.deathElapsedSec += dt
                val floorY = PhysicsAndRaycast.findFloorBelow(c.x, c.y + 0.35f, c.z, 0.35f, mapData.blocks, mapData.objMesh)
                if (c.y > floorY) {
                    c.y = (c.y - 9.8f * dt).coerceAtLeast(floorY)
                }
                c.visualY += (c.y - c.visualY) * (16f * dt).coerceIn(0f, 1f)
            }

            if (!c.isPlayer) {
                if (!c.alive && setup.mode == GameMode.DEATHMATCH && roundPhase == RoundPhase.LIVE) {
                    c.respawnTimerSec -= dt
                    if (c.respawnTimerSec <= 0f) respawnCombatant(c)
                } else if (c.alive && roundPhase != RoundPhase.MATCH_END) {
                    if (c.isRemoteHuman) {
                        updateRemoteHuman(c, dt)
                    } else {
                        botController.updateBot(
                            bot = c,
                            dt = dt,
                            allCombatants = combatants,
                            hostages = hostages,
                            smokeClouds = smokeClouds,
                            mode = setup.mode,
                            freezeTime = isFreeze,
                            onFireShot = { shooter, dx, dy, dz -> fireWeaponInternal(shooter, dx, dy, dz) },
                            onThrowGrenade = { shooter, gType -> throwGrenade(shooter, gType) },
                            onReload = { _ -> }
                        )
                    }
                }
            }
        }

        // Deathmatch player respawn
        if (!player.alive && setup.mode == GameMode.DEATHMATCH && roundPhase == RoundPhase.LIVE) {
            player.respawnTimerSec -= dt
            if (player.respawnTimerSec <= 0f) respawnCombatant(player)
        }

        // Update grenades & smoke clouds
        updateGrenades(dt)
        updateSmokeClouds(dt)

        // Update pickups (Deathmatch)
        updatePickups(dt)

        // Update hostages & ambient village life (cs_italy)
        updateHostages(dt)
        updateChickens(dt)
        updateItalyRadio(dt)

        // Check round end conditions in Classic mode
        if (setup.mode == GameMode.CLASSIC_RESCUE && roundPhase == RoundPhase.LIVE) {
            val tAlive = combatants.count { it.team == Team.TERRORIST && it.alive }
            val ctAlive = combatants.count { it.team == Team.COUNTER_TERRORIST && it.alive }
            val aliveHostages = hostages.count { it.alive }
            val rescuedHostages = hostages.count { it.rescued }

            if (aliveHostages > 0 && rescuedHostages == aliveHostages) {
                endRound(Team.COUNTER_TERRORIST, "GIẢI CỨU CON TIN THÀNH CÔNG!")
            } else if (tAlive == 0) {
                endRound(Team.COUNTER_TERRORIST, "ĐẶC NHIỆM ĐÃ TIÊU DIỆT HẾT ĐỊCH!")
            } else if (ctAlive == 0) {
                endRound(Team.TERRORIST, "KHỦNG BỐ ĐÃ HẠ GỤC TOÀN ĐỘI ĐẶC NHIỆM!")
            }
        }
    }

    private fun stepTracersAndParticles(dt: Float) {
        val tracerIt = tracers.iterator()
        while (tracerIt.hasNext()) {
            val t = tracerIt.next()
            t.lifeSec -= dt
            if (t.lifeSec <= 0f) tracerIt.remove()
        }
        val partIt = particles.iterator()
        while (partIt.hasNext()) {
            val p = partIt.next()
            p.lifeSec -= dt
            if (p.lifeSec <= 0f) {
                partIt.remove()
            } else {
                p.vy -= 12f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
            }
        }
    }

    private fun updatePlayer(dt: Float) {
        if (!player.alive) {
            updateSpectatorCamera(dt)
            return
        }

        if (player.fireCooldownSec > 0f) player.fireCooldownSec -= dt
        player.recoilPitchOffset = (player.recoilPitchOffset - 9f * dt).coerceAtLeast(0f)
        player.recoilSpreadBonus = (player.recoilSpreadBonus - 0.14f * dt).coerceAtLeast(0f)

        if (player.reloadTimerSec > 0f) {
            player.reloadTimerSec -= dt
            if (player.reloadTimerSec <= 0f) {
                val w = player.activeWeapon()
                val need = (w.type.clipSize - w.clipAmmo).coerceAtLeast(0)
                val take = minOf(need, w.reserveAmmo)
                w.clipAmmo += take
                w.reserveAmmo -= take
            }
        }

        player.crouching = inputCrouchToggled
        val weapon = player.activeWeapon()

        if (roundPhase != RoundPhase.FREEZE_TIME && roundPhase != RoundPhase.MATCH_END) {
            val yawRad = Math.toRadians(player.yawDeg.toDouble())
            val fwdX = sin(yawRad).toFloat()
            val fwdZ = cos(yawRad).toFloat()
            val rightX = -cos(yawRad).toFloat()
            val rightZ = sin(yawRad).toFloat()

            var wishX = fwdX * inputMoveY + rightX * inputMoveX
            var wishZ = fwdZ * inputMoveY + rightZ * inputMoveX
            val mag = sqrt(wishX * wishX + wishZ * wishZ)
            if (mag > 1f) {
                wishX /= mag
                wishZ /= mag
            }
            val crouchFactor = if (player.crouching) 0.56f else 1.0f
            val scopeFactor = if (player.scopeLevel > 0) 0.65f else 1.0f
            val baseSpeed = 5.4f * weapon.type.moveSpeedMult * crouchFactor * scopeFactor

            val prevX = player.x
            val prevZ = player.z
            if (inputJumpQueued && isClientMirror) {
                lanJumpPending = true
            }
            PhysicsAndRaycast.moveAndCollide(
                player, wishX * baseSpeed, wishZ * baseSpeed, inputJumpQueued, dt,
                mapData.blocks, mapData.worldMinX, mapData.worldMaxX, mapData.worldMinZ, mapData.worldMaxZ,
                mapData.objMesh
            )
            inputJumpQueued = false

            val moved = sqrt((player.x - prevX) * (player.x - prevX) + (player.z - prevZ) * (player.z - prevZ))
            val horizSpeed = sqrt(player.vx * player.vx + player.vz * player.vz)
            player.moveBlend += ((horizSpeed / 5.0f).coerceIn(0f, 1.15f) - player.moveBlend) * (10f * dt).coerceIn(0f, 1f)
            player.walkCycle += moved * 2.5f
            if (moved > 0.01f && player.onGround && !player.crouching) {
                footstepAccum += moved
                if (footstepAccum >= 1.95f) {
                    footstepAccum = 0f
                    soundEngine.play(SfxType.FOOTSTEP, 0.35f)
                }
            }
        } else {
            inputJumpQueued = false
            player.moveBlend += (0f - player.moveBlend) * (10f * dt).coerceIn(0f, 1f)
        }
        player.visualY += (player.y - player.visualY) * (20f * dt).coerceIn(0f, 1f)
        player.crouchBlend += ((if (player.crouching) 1f else 0f) - player.crouchBlend) * (12f * dt).coerceIn(0f, 1f)

        // Check crosshair target for enemy indicator & aim assist / auto-fire
        val aimYaw = Math.toRadians(player.yawDeg.toDouble())
        val aimPitch = Math.toRadians((player.pitchDeg + player.recoilPitchOffset * 0.4f).toDouble())
        val dirX = (sin(aimYaw) * cos(aimPitch)).toFloat()
        val dirY = sin(aimPitch).toFloat()
        val dirZ = (cos(aimYaw) * cos(aimPitch)).toFloat()

        val worldHit = PhysicsAndRaycast.raycastWorld(
            player.x, player.y + player.eyeHeight(), player.z, dirX, dirY, dirZ, 80f, mapData.blocks, mapData.objMesh
        )
        val maxCheckDist = worldHit?.distance ?: 80f
        val targetHit = PhysicsAndRaycast.raycastCombatants(
            player.x, player.y + player.eyeHeight(), player.z, dirX, dirY, dirZ,
            maxCheckDist, player.id, combatants
        )
        aimingAtEnemy = targetHit != null && targetHit.combatant.team != player.team

        // PUBG-style Automatic Target Lock-On or fallback subtle aim assist (disabled in Wi-Fi LAN matches)
        if (!isLanMultiplayer && hudConfig.autoAimLock && roundPhase == RoundPhase.LIVE) {
            applyPubgAutoAim(dt)
        } else {
            lockedTargetName = null
            lockedTargetDistance = 0f
            if (!isLanMultiplayer && hudConfig.aimAssist && !aimingAtEnemy && (inputFireHeld || hudConfig.autoFire)) {
                applySubtleAimAssist()
            }
        }

        // Refresh aimingAtEnemy after auto-aim lock adjustment so auto-fire triggers immediately
        if (!isLanMultiplayer && hudConfig.autoAimLock && lockedTargetName != null) {
            val postYaw = Math.toRadians(player.yawDeg.toDouble())
            val postPitch = Math.toRadians((player.pitchDeg + player.recoilPitchOffset * 0.4f).toDouble())
            val pDirX = (sin(postYaw) * cos(postPitch)).toFloat()
            val pDirY = sin(postPitch).toFloat()
            val pDirZ = (cos(postYaw) * cos(postPitch)).toFloat()
            val postWorldHit = PhysicsAndRaycast.raycastWorld(
                player.x, player.y + player.eyeHeight(), player.z, pDirX, pDirY, pDirZ, 80f, mapData.blocks, mapData.objMesh
            )
            val postMaxDist = postWorldHit?.distance ?: 80f
            val postTargetHit = PhysicsAndRaycast.raycastCombatants(
                player.x, player.y + player.eyeHeight(), player.z, pDirX, pDirY, pDirZ,
                postMaxDist, player.id, combatants
            )
            aimingAtEnemy = postTargetHit != null && postTargetHit.combatant.team != player.team
        }

        // Firing logic
        val isGrenade = weapon.type == WeaponType.HE_GRENADE || weapon.type == WeaponType.SMOKE_GRENADE
        val shouldAutoFire = hudConfig.autoFire && aimingAtEnemy && !isGrenade
        if ((inputFireHeld || shouldAutoFire) && roundPhase == RoundPhase.LIVE) {
            if (weapon.type.automatic || autoFireTimer <= 0f) {
                if (player.fireCooldownSec <= 0f && player.reloadTimerSec <= 0f) {
                    firePlayerWeapon()
                    if (!weapon.type.automatic) autoFireTimer = 0.25f
                }
            }
        }
        if (!inputFireHeld) autoFireTimer = 0f
        if (autoFireTimer > 0f) autoFireTimer = (autoFireTimer - dt).coerceAtLeast(0f)
    }

    private fun updateSpectatorCamera(dt: Float) {
        inputFireHeld = false
        inputJumpQueued = false

        val hasMoveInput = kotlin.math.abs(inputMoveX) > 0.12f ||
            kotlin.math.abs(inputMoveY) > 0.12f ||
            kotlin.math.abs(spectatorMoveVertical) > 0.05f

        if (spectatorMode == SpectatorMode.FOLLOW_TARGET) {
            if (hasMoveInput) {
                // Moving the joystick smoothly releases follow-lock into free-roam flight
                spectatorMode = SpectatorMode.FREE_ROAM
                spectatorTargetId = null
            } else {
                val target = combatants.firstOrNull { it.id == spectatorTargetId && it.alive }
                    ?: combatants.firstOrNull { !it.isPlayer && it.alive && it.team == player.team }
                    ?: combatants.firstOrNull { !it.isPlayer && it.alive }
                if (target != null) {
                    spectatorTargetId = target.id
                    val yawRad = Math.toRadians(spectatorCamYawDeg.toDouble())
                    val pitchRad = Math.toRadians(spectatorCamPitchDeg.toDouble())
                    val fx = (sin(yawRad) * cos(pitchRad)).toFloat()
                    val fy = sin(pitchRad).toFloat()
                    val fz = (cos(yawRad) * cos(pitchRad)).toFloat()
                    val desiredX = (target.x - fx * 2.9f).coerceIn(mapData.worldMinX + 0.6f, mapData.worldMaxX - 0.6f)
                    val desiredZ = (target.z - fz * 2.9f).coerceIn(mapData.worldMinZ + 0.6f, mapData.worldMaxZ - 0.6f)
                    val floorBelow = PhysicsAndRaycast.findFloorBelow(desiredX, target.visualY + 2.0f, desiredZ, 0.35f, mapData.blocks, mapData.objMesh)
                    val desiredY = (target.visualY + 1.85f - fy * 1.9f).coerceIn(floorBelow + 0.55f, 24.0f)
                    val blend = (12f * dt).coerceIn(0f, 1f)
                    spectatorCamX += (desiredX - spectatorCamX) * blend
                    spectatorCamY += (desiredY - spectatorCamY) * blend
                    spectatorCamZ += (desiredZ - spectatorCamZ) * blend
                    return
                } else {
                    spectatorMode = SpectatorMode.FREE_ROAM
                    spectatorTargetId = null
                }
            }
        }

        // FREE_ROAM 3D Spectator Camera Movement
        val yawRad = Math.toRadians(spectatorCamYawDeg.toDouble())
        val pitchRad = Math.toRadians(spectatorCamPitchDeg.toDouble())
        val fx = (sin(yawRad) * cos(pitchRad)).toFloat()
        val fy = sin(pitchRad).toFloat()
        val fz = (cos(yawRad) * cos(pitchRad)).toFloat()
        val rightX = -cos(yawRad).toFloat()
        val rightZ = sin(yawRad).toFloat()

        var vx = fx * inputMoveY + rightX * inputMoveX
        var vy = fy * inputMoveY + spectatorMoveVertical
        var vz = fz * inputMoveY + rightZ * inputMoveX
        val mag = sqrt(vx * vx + vy * vy + vz * vz)
        if (mag > 1f) {
            vx /= mag
            vy /= mag
            vz /= mag
        }

        val flySpeed = 8.6f
        spectatorCamX = (spectatorCamX + vx * flySpeed * dt).coerceIn(mapData.worldMinX + 0.6f, mapData.worldMaxX - 0.6f)
        spectatorCamZ = (spectatorCamZ + vz * flySpeed * dt).coerceIn(mapData.worldMinZ + 0.6f, mapData.worldMaxZ - 0.6f)
        spectatorCamY = (spectatorCamY + vy * flySpeed * dt).coerceIn(0.65f, 24.0f)
    }

    private fun applyPubgAutoAim(dt: Float) {
        val eyeY = player.y + player.eyeHeight()
        val maxConeDeg = if (player.scopeLevel > 0 || inputFireHeld) 24f else 18f
        var bestAngleScore = maxConeDeg
        var bestDYaw = 0f
        var bestDPitch = 0f
        var bestTarget: Combatant? = null
        var bestDist = 0f

        for (c in combatants) {
            if (!c.alive || c.team == player.team) continue
            val aimHeightOffset = if (c.crouching) 1.02f else 1.44f
            val targetY = c.y + aimHeightOffset
            val tx = c.x - player.x
            val ty = targetY - eyeY
            val tz = c.z - player.z
            val horiz = sqrt(tx * tx + tz * tz).coerceAtLeast(0.1f)
            val dist = sqrt(tx * tx + ty * ty + tz * tz)
            if (dist > 55f) continue

            val targetYaw = Math.toDegrees(kotlin.math.atan2(tx.toDouble(), tz.toDouble())).toFloat()
            val targetPitch = Math.toDegrees(kotlin.math.atan2(ty.toDouble(), horiz.toDouble())).toFloat()
            val dYaw = ((targetYaw - player.yawDeg + 540f) % 360f) - 180f
            val dPitch = targetPitch - player.pitchDeg
            val angularDist = sqrt(dYaw * dYaw + dPitch * dPitch)

            if (angularDist < bestAngleScore) {
                if (PhysicsAndRaycast.hasLineOfSight(player.x, eyeY, player.z, c.x, targetY, c.z, mapData.blocks, mapData.objMesh) &&
                    !PhysicsAndRaycast.isBlockedBySmoke(player.x, eyeY, player.z, c.x, targetY, c.z, smokeClouds)
                ) {
                    bestAngleScore = angularDist
                    bestDYaw = dYaw
                    bestDPitch = dPitch
                    bestTarget = c
                    bestDist = dist
                }
            }
        }

        if (bestTarget != null) {
            lockedTargetName = bestTarget.name
            lockedTargetDistance = bestDist
            val trackRate = if (inputFireHeld || player.scopeLevel > 0) 20f else 14f
            val blend = (1f - kotlin.math.exp(-trackRate * dt)).coerceIn(0.12f, 0.88f)
            player.yawDeg = ((player.yawDeg + bestDYaw * blend) % 360f + 360f) % 360f
            player.pitchDeg = (player.pitchDeg + bestDPitch * blend).coerceIn(-82f, 82f)
        } else {
            lockedTargetName = null
            lockedTargetDistance = 0f
        }
    }

    private fun applySubtleAimAssist() {
        val eyeY = player.y + player.eyeHeight()
        var bestYawDelta = 4.5f // only pull within 4.5 degrees
        var bestPitchDelta = 4.5f
        var found = false
        for (c in combatants) {
            if (!c.alive || c.team == player.team) continue
            val tx = c.x - player.x
            val ty = (c.y + c.eyeHeight() - 0.15f) - eyeY
            val tz = c.z - player.z
            val horiz = sqrt(tx * tx + tz * tz).coerceAtLeast(0.1f)
            if (horiz > 32f) continue
            val targetYaw = Math.toDegrees(kotlin.math.atan2(tx.toDouble(), tz.toDouble())).toFloat()
            val targetPitch = Math.toDegrees(kotlin.math.atan2(ty.toDouble(), horiz.toDouble())).toFloat()
            val dYaw = ((targetYaw - player.yawDeg + 540f) % 360f) - 180f
            val dPitch = targetPitch - player.pitchDeg
            if (kotlin.math.abs(dYaw) < bestYawDelta && kotlin.math.abs(dPitch) < bestPitchDelta) {
                val targetY = c.y + c.eyeHeight() - 0.15f
                if (PhysicsAndRaycast.hasLineOfSight(player.x, eyeY, player.z, c.x, targetY, c.z, mapData.blocks, mapData.objMesh) &&
                    !PhysicsAndRaycast.isBlockedBySmoke(player.x, eyeY, player.z, c.x, targetY, c.z, smokeClouds)
                ) {
                    bestYawDelta = dYaw
                    bestPitchDelta = dPitch
                    found = true
                }
            }
        }
        if (found) {
            player.yawDeg += bestYawDelta * 0.22f
            player.pitchDeg = (player.pitchDeg + bestPitchDelta * 0.22f).coerceIn(-82f, 82f)
        }
    }

    fun firePlayerWeapon() = synchronized(stateLock) {
        if (!player.alive || (paused && !isLanMultiplayer) || roundPhase != RoundPhase.LIVE) return
        if (player.fireCooldownSec > 0f || player.reloadTimerSec > 0f) return

        val weapon = player.activeWeapon()
        if (isClientMirror) {
            if (weapon.type != WeaponType.KNIFE && weapon.type != WeaponType.HE_GRENADE && weapon.type != WeaponType.SMOKE_GRENADE && weapon.clipAmmo <= 0) {
                soundEngine.play(SfxType.DRY_FIRE, 0.7f)
                startReload()
                return
            }
            onClientAction?.invoke(LanActionEvent(LanActionType.FIRE_TAP))
            player.fireCooldownSec = 60f / weapon.type.fireRateRpm
            if (weapon.type != WeaponType.HE_GRENADE && weapon.type != WeaponType.SMOKE_GRENADE) {
                player.muzzleFlashTimer = 0.06f
                player.shootStanceTimer = 0.36f
                soundEngine.playWeaponFire(weapon.type, weapon.silenced, 0.92f)
                player.recoilPitchOffset = (player.recoilPitchOffset + weapon.type.recoilKick * 0.6f).coerceAtMost(8f)
                player.recoilSpreadBonus = (player.recoilSpreadBonus + weapon.type.recoilKick * 0.008f).coerceAtMost(0.09f)
                if ((weapon.type == WeaponType.AWP || weapon.type == WeaponType.SCOUT) && player.scopeLevel > 0) {
                    player.scopeLevel = 0
                }
            }
            return
        }

        if (weapon.type == WeaponType.HE_GRENADE || weapon.type == WeaponType.SMOKE_GRENADE) {
            throwGrenade(player, weapon.type)
            return
        }
        if (weapon.type != WeaponType.KNIFE && weapon.clipAmmo <= 0) {
            soundEngine.play(SfxType.DRY_FIRE, 0.7f)
            startReload()
            return
        }

        val yawRad = Math.toRadians(player.yawDeg.toDouble())
        val pitchRad = Math.toRadians((player.pitchDeg + player.recoilPitchOffset * 0.65f).toDouble())
        val dirX = (sin(yawRad) * cos(pitchRad)).toFloat()
        val dirY = sin(pitchRad).toFloat()
        val dirZ = (cos(yawRad) * cos(pitchRad)).toFloat()

        fireWeaponInternal(player, dirX, dirY, dirZ)

        // Apply recoil kick to player camera
        player.recoilPitchOffset = (player.recoilPitchOffset + weapon.type.recoilKick * 0.6f).coerceAtMost(8f)
        player.recoilSpreadBonus = (player.recoilSpreadBonus + weapon.type.recoilKick * 0.008f).coerceAtMost(0.09f)
        if ((weapon.type == WeaponType.AWP || weapon.type == WeaponType.SCOUT) && player.scopeLevel > 0) {
            player.scopeLevel = 0 // Unscope after bolt-action sniper shot just like CS 1.6!
        }
    }

    private fun fireWeaponInternal(shooter: Combatant, dirX: Float, dirY: Float, dirZ: Float) {
        val weapon = shooter.activeWeapon()
        if (weapon.type != WeaponType.KNIFE) {
            if (weapon.clipAmmo <= 0) return
            weapon.clipAmmo--
        }
        shooter.fireCooldownSec = 60f / weapon.type.fireRateRpm
        shooter.muzzleFlashTimer = 0.06f
        shooter.shootStanceTimer = 0.36f

        val dxToPlayer = shooter.x - player.x
        val dzToPlayer = shooter.z - player.z
        val distToPlayer = sqrt(dxToPlayer * dxToPlayer + dzToPlayer * dzToPlayer)
        val vol = if (shooter.isPlayer) 0.95f else (1f - distToPlayer / 45f).coerceIn(0.15f, 0.75f)
        soundEngine.playWeaponFire(weapon.type, weapon.silenced, vol)
        if (isLanHost) {
            emitWeaponFireFx(weapon.type, weapon.silenced, shooter.x, shooter.y, shooter.z)
        }

        val ox = shooter.x
        val oy = shooter.y + shooter.eyeHeight()
        val oz = shooter.z

        if (weapon.type == WeaponType.KNIFE) {
            val hit = PhysicsAndRaycast.raycastCombatants(ox, oy, oz, dirX, dirY, dirZ, 2.3f, shooter.id, combatants)
            if (hit != null && hit.combatant.team != shooter.team) {
                applyDamage(shooter, hit.combatant, weapon.type.damage, weapon.type.armorPenetration, hit.zone, weapon.type.shortCode)
                spawnHitParticles(hit.hitX, hit.hitY, hit.hitZ, 0.85f, 0.08f, 0.12f, 6)
            }
            return
        }

        val speed = sqrt(shooter.vx * shooter.vx + shooter.vz * shooter.vz)
        val unscopedSniperPenalty = if (shooter.isPlayer && shooter.scopeLevel == 0) {
            when (weapon.type) {
                WeaponType.AWP -> 0.055f
                WeaponType.SCOUT -> 0.025f
                else -> 0f
            }
        } else 0f
        val crouchBonus = if (shooter.crouching) 0.65f else 1.0f
        val adsBonus = if (shooter.scopeLevel > 0 && !weapon.type.hasScope) 0.70f else 1.0f
        val totalSpread = (weapon.type.baseSpread + (speed / 5.4f) * weapon.type.moveSpreadPenalty + shooter.recoilSpreadBonus + unscopedSniperPenalty) * crouchBonus * adsBonus

        for (p in 0 until weapon.type.pellets) {
            val sx = dirX + (rnd.nextFloat() * 2f - 1f) * totalSpread
            val sy = dirY + (rnd.nextFloat() * 2f - 1f) * totalSpread
            val sz = dirZ + (rnd.nextFloat() * 2f - 1f) * totalSpread
            val len = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(0.001f)
            val rx = sx / len
            val ry = sy / len
            val rz = sz / len

            val worldHit = PhysicsAndRaycast.raycastWorld(ox, oy, oz, rx, ry, rz, 90f, mapData.blocks, mapData.objMesh)
            val maxDist = worldHit?.distance ?: 90f
            val charHit = PhysicsAndRaycast.raycastCombatants(ox, oy, oz, rx, ry, rz, maxDist, shooter.id, combatants)

            val endX: Float
            val endY: Float
            val endZ: Float

            if (charHit != null && charHit.combatant.team != shooter.team) {
                endX = charHit.hitX
                endY = charHit.hitY
                endZ = charHit.hitZ
                applyDamage(shooter, charHit.combatant, weapon.type.damage, weapon.type.armorPenetration, charHit.zone, weapon.type.shortCode)
                spawnHitParticles(endX, endY, endZ, 0.9f, 0.08f, 0.14f, 7)
            } else if (worldHit != null) {
                spawnHitParticles(worldHit.hitX, worldHit.hitY, worldHit.hitZ, 1.0f, 0.78f, 0.35f, 4)
                val maxPenThickness = weapon.type.wallPenetrationMaxThickness
                val exit = if (maxPenThickness > 0f) {
                    PhysicsAndRaycast.findPenetrationExit(worldHit, rx, ry, rz, maxPenThickness, mapData.blocks, mapData.objMesh)
                } else null
                if (exit != null) {
                    val remaining = (90f - worldHit.distance - exit.thickness - 0.05f).coerceAtLeast(1f)
                    spawnHitParticles(exit.exitX, exit.exitY, exit.exitZ, 0.92f, 0.80f, 0.56f, 3)
                    val postWorldHit = PhysicsAndRaycast.raycastWorld(
                        exit.exitX, exit.exitY, exit.exitZ, rx, ry, rz, remaining, mapData.blocks, mapData.objMesh
                    )
                    val postMaxDist = postWorldHit?.distance ?: remaining
                    val postCharHit = PhysicsAndRaycast.raycastCombatants(
                        exit.exitX, exit.exitY, exit.exitZ, rx, ry, rz, postMaxDist, shooter.id, combatants
                    )
                    if (postCharHit != null && postCharHit.combatant.team != shooter.team) {
                        endX = postCharHit.hitX
                        endY = postCharHit.hitY
                        endZ = postCharHit.hitZ
                        val penDmg = (weapon.type.damage * weapon.type.wallPenetrationDamageMult).toInt().coerceAtLeast(1)
                        applyDamage(shooter, postCharHit.combatant, penDmg, weapon.type.armorPenetration * 0.9f, postCharHit.zone, weapon.type.shortCode)
                        spawnHitParticles(endX, endY, endZ, 0.9f, 0.08f, 0.14f, 6)
                    } else if (postWorldHit != null) {
                        endX = postWorldHit.hitX
                        endY = postWorldHit.hitY
                        endZ = postWorldHit.hitZ
                        spawnHitParticles(endX, endY, endZ, 1.0f, 0.78f, 0.35f, 3)
                    } else {
                        endX = exit.exitX + rx * 45f
                        endY = exit.exitY + ry * 45f
                        endZ = exit.exitZ + rz * 45f
                    }
                } else {
                    endX = worldHit.hitX
                    endY = worldHit.hitY
                    endZ = worldHit.hitZ
                }
            } else {
                endX = ox + rx * 65f
                endY = oy + ry * 65f
                endZ = oz + rz * 65f
            }

            if (p == 0 || p % 2 == 0) {
                val startOffset = 0.45f
                val sx0 = ox + rx * startOffset
                val sy0 = oy + ry * startOffset - 0.06f
                val sz0 = oz + rz * startOffset
                val isBlue = shooter.team == Team.COUNTER_TERRORIST
                tracers.add(
                    BulletTracer(
                        startX = sx0,
                        startY = sy0,
                        startZ = sz0,
                        endX = endX,
                        endY = endY,
                        endZ = endZ,
                        lifeSec = 0.08f,
                        isTeamBlue = isBlue
                    )
                )
                if (isLanHost) {
                    emitTracerFx(sx0, sy0, sz0, endX, endY, endZ, isBlue)
                }
            }
        }
    }

    private fun applyDamage(
        attacker: Combatant,
        victim: Combatant,
        rawDamage: Int,
        armorPen: Float,
        zone: HitZone,
        weaponCode: String
    ) {
        if (!victim.alive || victim.spawnProtectSec > 0f) return
        val scaled = rawDamage * zone.multiplier
        val armorApplies = (zone != HitZone.HEAD) || victim.hasHelmet
        val finalDamage = if (victim.armor > 0 && armorApplies) {
            val hpDmg = scaled * armorPen
            val armorLoss = ((scaled - hpDmg) * 0.65f).toInt().coerceAtLeast(1)
            victim.armor = (victim.armor - armorLoss).coerceAtLeast(0)
            hpDmg.toInt().coerceAtLeast(1)
        } else {
            scaled.toInt().coerceAtLeast(1)
        }

        victim.health = (victim.health - finalDamage).coerceAtLeast(0)
        victim.hurtFlashTimer = 0.25f

        if (attacker.isPlayer) {
            hitMarkerTimer = 0.18f
            hitMarkerHeadshot = (zone == HitZone.HEAD)
            soundEngine.play(if (zone == HitZone.HEAD) SfxType.HEADSHOT else SfxType.HIT_BODY, 0.85f)
        }

        if (victim.health <= 0) {
            victim.alive = false
            victim.deaths++
            victim.scopeLevel = 0
            victim.deathCorpseTimerSec = 10.0f
            victim.deathElapsedSec = 0f
            val vYawRad = Math.toRadians(victim.bodyYawDeg.toDouble())
            val faceX = sin(vYawRad).toFloat()
            val faceZ = cos(vYawRad).toFloat()
            val toVictimX = victim.x - attacker.x
            val toVictimZ = victim.z - attacker.z
            // If bullet comes from victim's front (dot < 0), victim collapses backward; else forward
            victim.deathFallBackward = (faceX * toVictimX + faceZ * toVictimZ) <= 0f
            victim.deathSideRollDeg = (((victim.id * 47) % 28) - 14).toFloat()
            victim.respawnTimerSec = 10.1f

            if (victim.isPlayer) {
                val pYawRad = Math.toRadians(victim.yawDeg.toDouble())
                spectatorCamYawDeg = victim.yawDeg
                spectatorCamPitchDeg = -18f
                spectatorCamX = (victim.x - sin(pYawRad).toFloat() * 1.35f).coerceIn(mapData.worldMinX + 0.6f, mapData.worldMaxX - 0.6f)
                spectatorCamZ = (victim.z - cos(pYawRad).toFloat() * 1.35f).coerceIn(mapData.worldMinZ + 0.6f, mapData.worldMaxZ - 0.6f)
                spectatorCamY = (victim.y + 1.95f).coerceIn(0.9f, 24.0f)
                spectatorMode = SpectatorMode.FREE_ROAM
                spectatorTargetId = null
                spectatorMoveVertical = 0f
            }

            // Drop victim's currently held gun onto the ground so others can pick it up
            dropWeaponOnDeath(victim)

            // Release any following hostages
            hostages.forEach { h ->
                if (h.followingPlayerId == victim.id) h.followingPlayerId = null
            }

            attacker.kills++
            val reward = attacker.activeWeapon().type.killReward
            attacker.money = (attacker.money + reward).coerceAtMost(16000)

            if (setup.mode == GameMode.DEATHMATCH) {
                if (attacker.team == Team.COUNTER_TERRORIST) ctScore++ else tScore++
                if (ctScore >= setup.fragLimit || tScore >= setup.fragLimit) {
                    roundPhase = RoundPhase.MATCH_END
                    bannerTitle = if (ctScore >= setup.fragLimit) "ĐẶC NHIỆM CHIẾN THẮNG!" else "KHỦNG BỐ CHIẾN THẮNG!"
                    bannerSubtitle = "Đạt giới hạn ${setup.fragLimit} mạng!"
                    soundEngine.play(SfxType.ROUND_WIN, 0.9f)
                }
            }

            killFeed.addFirst(
                KillFeedEntry(
                    id = nextKillId++,
                    killerName = attacker.name,
                    killerTeam = attacker.team,
                    victimName = victim.name,
                    victimTeam = victim.team,
                    weaponCode = weaponCode,
                    isHeadshot = (zone == HitZone.HEAD),
                    timestampMs = System.currentTimeMillis()
                )
            )
            while (killFeed.size > 5) killFeed.removeLast()
        }
    }

    private fun dropWeaponOnDeath(victim: Combatant) {
        val dropped: WeaponInstance = when (victim.activeSlot) {
            WeaponSlot.PRIMARY -> victim.primaryWeapon?.also { victim.primaryWeapon = null }
            WeaponSlot.SECONDARY -> victim.secondaryWeapon?.also { victim.secondaryWeapon = null }
            else -> victim.primaryWeapon?.also { victim.primaryWeapon = null }
                ?: victim.secondaryWeapon?.also { victim.secondaryWeapon = null }
        } ?: return

        if (victim.activeSlot == WeaponSlot.PRIMARY && victim.primaryWeapon == null) {
            victim.activeSlot = if (victim.secondaryWeapon != null) WeaponSlot.SECONDARY else WeaponSlot.KNIFE
        } else if (victim.activeSlot == WeaponSlot.SECONDARY && victim.secondaryWeapon == null) {
            victim.activeSlot = WeaponSlot.KNIFE
        }

        val floorY = PhysicsAndRaycast.findFloorBelow(victim.x, victim.y + 0.5f, victim.z, 0.25f, mapData.blocks, mapData.objMesh)
        val groundYaw = ((victim.bodyYawDeg + 35f) % 360f + 360f) % 360f
        pickups.add(
            PickupEntity(
                id = nextPickupId++,
                x = victim.x,
                y = floorY,
                z = victim.z,
                kind = PickupKind.WEAPON,
                weaponType = dropped.type,
                cooldownSec = 0f,
                isDropped = true,
                clipAmmo = dropped.clipAmmo,
                reserveAmmo = dropped.reserveAmmo,
                silenced = dropped.silenced,
                yawDeg = groundYaw,
                expireSec = if (setup.mode == GameMode.DEATHMATCH) 25f else 0f
            )
        )
    }

    private fun throwGrenade(shooter: Combatant, type: WeaponType = shooter.preferredGrenadeType) {
        val actualType = when (type) {
            WeaponType.SMOKE_GRENADE -> if (shooter.smokeGrenadeCount > 0) WeaponType.SMOKE_GRENADE else if (shooter.heGrenadeCount > 0) WeaponType.HE_GRENADE else return
            else -> if (shooter.heGrenadeCount > 0) WeaponType.HE_GRENADE else if (shooter.smokeGrenadeCount > 0) WeaponType.SMOKE_GRENADE else return
        }
        if (actualType == WeaponType.SMOKE_GRENADE) {
            shooter.smokeGrenadeCount = (shooter.smokeGrenadeCount - 1).coerceAtLeast(0)
        } else {
            shooter.heGrenadeCount = (shooter.heGrenadeCount - 1).coerceAtLeast(0)
        }
        shooter.syncGrenadeSlot()
        if (shooter.grenadeWeapon == null && shooter.activeSlot == WeaponSlot.GRENADE) {
            shooter.activeSlot = if (shooter.primaryWeapon != null) WeaponSlot.PRIMARY else WeaponSlot.SECONDARY
        }

        val yawRad = Math.toRadians(shooter.yawDeg.toDouble())
        val pitchRad = Math.toRadians((shooter.pitchDeg + 18f).coerceIn(-75f, 80f).toDouble())
        val speed = 19.5f
        grenades.add(
            GrenadeEntity(
                id = nextGrenadeId++,
                ownerId = shooter.id,
                ownerTeam = shooter.team,
                type = actualType,
                x = shooter.x,
                y = shooter.y + shooter.eyeHeight() - 0.1f,
                z = shooter.z,
                vx = (sin(yawRad) * cos(pitchRad) * speed).toFloat(),
                vy = (sin(pitchRad) * speed).toFloat(),
                vz = (cos(yawRad) * cos(pitchRad) * speed).toFloat(),
                fuseSec = if (actualType == WeaponType.SMOKE_GRENADE) 1.80f else 1.95f
            )
        )
    }

    private fun updateGrenades(dt: Float) {
        val it = grenades.iterator()
        while (it.hasNext()) {
            val g = it.next()
            g.fuseSec -= dt
            g.vy -= 18f * dt
            val stepX = g.vx * dt
            val stepY = g.vy * dt
            val stepZ = g.vz * dt
            val stepDist = sqrt(stepX * stepX + stepY * stepY + stepZ * stepZ)

            var bounced = false
            if (stepDist > 0.002f) {
                val dirX = stepX / stepDist
                val dirY = stepY / stepDist
                val dirZ = stepZ / stepDist
                val hit = PhysicsAndRaycast.raycastWorld(
                    g.x, g.y, g.z, dirX, dirY, dirZ, stepDist + 0.14f, mapData.blocks, mapData.objMesh
                )
                if (hit != null && hit.distance <= stepDist + 0.14f) {
                    val dot = g.vx * hit.normalX + g.vy * hit.normalY + g.vz * hit.normalZ
                    if (dot < 0f) {
                        g.vx = (g.vx - 2f * dot * hit.normalX) * 0.54f
                        g.vy = (g.vy - 2f * dot * hit.normalY) * 0.45f
                        g.vz = (g.vz - 2f * dot * hit.normalZ) * 0.54f
                        g.x = hit.hitX + hit.normalX * 0.14f
                        g.y = hit.hitY + hit.normalY * 0.14f
                        g.z = hit.hitZ + hit.normalZ * 0.14f
                        bounced = true
                    }
                }
            }

            if (!bounced) {
                val nx = (g.x + stepX).coerceIn(mapData.worldMinX + 0.25f, mapData.worldMaxX - 0.25f)
                val ny = g.y + stepY
                val nz = (g.z + stepZ).coerceIn(mapData.worldMinZ + 0.25f, mapData.worldMaxZ - 0.25f)
                val floor = PhysicsAndRaycast.findFloorBelow(nx, g.y + 0.25f, nz, 0.16f, mapData.blocks, mapData.objMesh)
                if (ny <= floor + 0.13f) {
                    if (kotlin.math.abs(g.vy) > 2.2f) {
                        soundEngine.play(SfxType.GRENADE_BOUNCE, 0.45f)
                        emitSoundFx(SfxType.GRENADE_BOUNCE, g.x, g.y, g.z, 0.45f)
                    }
                    g.x = nx
                    g.y = floor + 0.13f
                    g.z = nz
                    g.vy = -g.vy * 0.40f
                    g.vx *= 0.68f
                    g.vz *= 0.68f
                } else {
                    g.x = nx
                    g.y = ny
                    g.z = nz
                }
            } else {
                soundEngine.play(SfxType.GRENADE_BOUNCE, 0.5f)
                emitSoundFx(SfxType.GRENADE_BOUNCE, g.x, g.y, g.z, 0.5f)
            }

            if (g.fuseSec <= 0f) {
                if (g.type == WeaponType.SMOKE_GRENADE) {
                    val floorY = PhysicsAndRaycast.findFloorBelow(g.x, g.y + 0.4f, g.z, 0.2f, mapData.blocks, mapData.objMesh)
                    soundEngine.play(SfxType.SMOKE_HISS, 0.92f)
                    emitSoundFx(SfxType.SMOKE_HISS, g.x, floorY, g.z, 0.92f)
                    spawnHitParticles(g.x, floorY + 0.35f, g.z, 0.84f, 0.87f, 0.90f, 18)
                    smokeClouds.add(
                        SmokeCloudEntity(
                            id = nextSmokeId++,
                            x = g.x,
                            y = floorY,
                            z = g.z,
                            radius = 4.6f,
                            lifeSec = 15.0f,
                            maxLifeSec = 15.0f
                        )
                    )
                } else {
                    soundEngine.play(SfxType.EXPLOSION, 1.0f)
                    emitSoundFx(SfxType.EXPLOSION, g.x, g.y, g.z, 1.0f)
                    spawnHitParticles(g.x, g.y + 0.2f, g.z, 1.0f, 0.55f, 0.12f, 24)
                    val owner = combatants.firstOrNull { it.id == g.ownerId } ?: player
                    for (c in combatants) {
                        if (!c.alive || (c.team == g.ownerTeam && c.id != g.ownerId)) continue
                        val dx = c.x - g.x
                        val dy = (c.y + 0.9f) - g.y
                        val dz = c.z - g.z
                        val dist = sqrt(dx * dx + dy * dy + dz * dz)
                        if (dist < 6.8f) {
                            val dmg = ((1f - dist / 6.8f) * 98f).toInt().coerceAtLeast(10)
                            applyDamage(owner, c, dmg, 0.65f, HitZone.CHEST, "HE")
                        }
                    }
                }
                it.remove()
            }
        }
    }

    private fun updateSmokeClouds(dt: Float) {
        val it = smokeClouds.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.lifeSec -= dt
            if (s.lifeSec <= 0f) it.remove()
        }
    }

    private fun updatePickups(dt: Float) {
        val it = pickups.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.bobPhase += dt * 3f
            if (p.isDropped && p.expireSec > 0f) {
                p.expireSec -= dt
                if (p.expireSec <= 0f) {
                    it.remove()
                    continue
                }
            }
            if (p.dropperLockSec > 0f) {
                p.dropperLockSec = (p.dropperLockSec - dt).coerceAtLeast(0f)
            }
            if (p.cooldownSec > 0f) {
                p.cooldownSec = (p.cooldownSec - dt).coerceAtLeast(0f)
                continue
            }
            for (c in combatants) {
                if (!c.alive) continue
                if (p.dropperLockSec > 0f && c.id == p.dropperLockId) continue
                val dx = c.x - p.x
                val dy = c.y - p.y
                val dz = c.z - p.z
                if (dx * dx + dz * dz < 1.35f * 1.35f && kotlin.math.abs(dy) < 1.6f) {
                    var picked = false
                    when (p.kind) {
                        PickupKind.MEDKIT -> if (c.health < 100) {
                            c.health = (c.health + 35).coerceAtMost(100)
                            picked = true
                        }
                        PickupKind.ARMOR -> if (c.armor < 100) {
                            c.armor = (c.armor + 40).coerceAtMost(100)
                            c.hasHelmet = true
                            picked = true
                        }
                        PickupKind.WEAPON -> {
                            p.weaponType?.let { wt ->
                                val existing = if (wt.slot == WeaponSlot.PRIMARY) c.primaryWeapon else c.secondaryWeapon
                                if (existing == null) {
                                    val newInst = WeaponInstance(
                                        type = wt,
                                        clipAmmo = p.clipAmmo,
                                        reserveAmmo = p.reserveAmmo,
                                        silenced = p.silenced
                                    )
                                    if (wt.slot == WeaponSlot.PRIMARY) {
                                        c.primaryWeapon = newInst
                                        c.activeSlot = WeaponSlot.PRIMARY
                                        c.reloadTimerSec = 0f
                                        c.scopeLevel = 0
                                    } else {
                                        c.secondaryWeapon = newInst
                                        if (c.primaryWeapon == null && c.activeSlot == WeaponSlot.KNIFE) {
                                            c.activeSlot = WeaponSlot.SECONDARY
                                            c.reloadTimerSec = 0f
                                            c.scopeLevel = 0
                                        }
                                    }
                                    picked = true
                                } else if (existing.type == wt && existing.reserveAmmo < wt.maxReserve) {
                                    if (p.isDropped) {
                                        val transfer = p.clipAmmo + p.reserveAmmo
                                        if (transfer > 0) {
                                            existing.reserveAmmo = (existing.reserveAmmo + transfer).coerceAtMost(wt.maxReserve)
                                            picked = true
                                        }
                                    } else {
                                        existing.reserveAmmo = wt.maxReserve
                                        picked = true
                                    }
                                }
                            }
                        }
                    }
                    if (picked) {
                        if (p.isDropped) {
                            it.remove()
                        } else {
                            p.cooldownSec = 14f
                        }
                        if (c.isPlayer) soundEngine.play(SfxType.BUY_ITEM, 0.65f)
                        break
                    }
                }
            }
        }
    }

    private fun updateHostages(dt: Float) {
        if (setup.mode != GameMode.CLASSIC_RESCUE) return
        val rescueZone = mapData.rescueZone
        for (h in hostages) {
            if (!h.alive || h.rescued) continue
            val leaderId = h.followingPlayerId ?: continue
            val leader = combatants.firstOrNull { it.id == leaderId && it.alive }
            if (leader == null) {
                h.followingPlayerId = null
                continue
            }

            val dx = leader.x - h.x
            val dz = leader.z - h.z
            val dist = sqrt(dx * dx + dz * dz)
            if (dist > 1.75f) {
                val speed = 4.5f
                val nx = h.x + (dx / dist) * speed * dt
                val nz = h.z + (dz / dist) * speed * dt
                h.x = nx
                h.z = nz
                h.y = PhysicsAndRaycast.findFloorBelow(h.x, leader.y + 0.5f, h.z, 0.3f, mapData.blocks, mapData.objMesh)
                h.yawDeg = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
                h.walkCycle += speed * dt * 2.2f
            }

            if (rescueZone != null && rescueZone.contains(h.x, h.y, h.z)) {
                h.rescued = true
                h.followingPlayerId = null
                leader.money = (leader.money + 1000).coerceAtMost(16000)
                soundEngine.play(SfxType.HOSTAGE_RESCUE, 0.9f)
                bannerTitle = "CON TIN ĐÃ ĐƯỢC CỨU!"
                bannerSubtitle = "+$1000 cho ${leader.name}"
            }
        }
    }

    private fun resetChickens() {
        chickens.clear()
        if (setup.map != GameMap.CS_ITALY) return
        fun marketFloor(x: Float, z: Float): Float =
            if (mapData.objMesh != null) {
                PhysicsAndRaycast.findFloorBelow(x, 4.0f, z, 0.22f, mapData.blocks, mapData.objMesh)
            } else 2.24f
        chickens.add(ChickenEntity(1, 5.5f, marketFloor(5.5f, 6.0f), 6.0f, 35f, 8.5f, 12.5f, walkCycle = 0f, pauseSec = 0.4f))
        chickens.add(ChickenEntity(2, 9.0f, marketFloor(9.0f, 13.0f), 13.0f, 220f, 6.2f, 5.5f, walkCycle = 1.6f, pauseSec = 1.1f))
        chickens.add(ChickenEntity(3, 6.5f, marketFloor(6.5f, 11.5f), 11.5f, 130f, 9.5f, 4.5f, walkCycle = 3.1f, pauseSec = 0.0f))
    }

    private fun updateChickens(dt: Float) {
        if (chickens.isEmpty()) return
        val boothX = ItalyMapBuilder.MARKET_CENTER_X
        val boothZ = ItalyMapBuilder.MARKET_CENTER_Z
        for (ch in chickens) {
            if (ch.pauseSec > 0f) {
                ch.pauseSec = (ch.pauseSec - dt).coerceAtLeast(0f)
                ch.peckPhase += dt * 8.0f
                continue
            }
            ch.peckPhase = 0f
            val dx = ch.targetX - ch.x
            val dz = ch.targetZ - ch.z
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < 0.35f) {
                ch.pauseSec = 0.7f + rnd.nextFloat() * 1.8f
                var nx: Float
                var nz: Float
                var tries = 0
                do {
                    nx = 4.5f + rnd.nextFloat() * 6.5f
                    nz = 3.5f + rnd.nextFloat() * 10.5f
                    tries++
                } while ((nx - boothX) * (nx - boothX) + (nz - boothZ) * (nz - boothZ) < 2.5f * 2.5f && tries < 10)
                ch.targetX = nx
                ch.targetZ = nz
            } else {
                val speed = 1.32f
                var stepX = ch.x + (dx / dist) * speed * dt
                var stepZ = ch.z + (dz / dist) * speed * dt
                val fdx = stepX - boothX
                val fdz = stepZ - boothZ
                val fDist = sqrt(fdx * fdx + fdz * fdz)
                if (fDist in 0.01f..2.25f) {
                    stepX = boothX + (fdx / fDist) * 2.28f
                    stepZ = boothZ + (fdz / fDist) * 2.28f
                    ch.targetX = (stepX + (rnd.nextFloat() * 3.0f - 1.5f)).coerceIn(4.5f, 11.0f)
                    ch.targetZ = (stepZ + (rnd.nextFloat() * 3.0f - 1.5f)).coerceIn(3.5f, 14.0f)
                }
                ch.x = stepX.coerceIn(4.2f, 11.2f)
                ch.z = stepZ.coerceIn(3.2f, 14.2f)
                ch.y = if (mapData.objMesh != null) {
                    PhysicsAndRaycast.findFloorBelow(ch.x, 4.0f, ch.z, 0.2f, mapData.blocks, mapData.objMesh)
                } else 2.24f
                ch.yawDeg = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
                ch.walkCycle += dt * 11.5f
            }
        }
    }

    private fun updateItalyRadio(dt: Float) {
        if (setup.map != GameMap.CS_ITALY) return
        radioCooldownSec = (radioCooldownSec - dt).coerceAtLeast(0f)
        if (radioCooldownSec > 0f) return

        val lx = if (player.alive) player.x else spectatorCamX
        val ly = if (player.alive) player.y + player.eyeHeight() else spectatorCamY
        val lz = if (player.alive) player.z else spectatorCamZ
        val dx = lx - ItalyMapBuilder.RADIO_X
        val dy = ly - ItalyMapBuilder.RADIO_Y
        val dz = lz - ItalyMapBuilder.RADIO_Z
        val dist = sqrt(dx * dx + dy * dy + dz * dz)
        if (dist < 14.5f) {
            val vol = (1f - dist / 14.5f).coerceIn(0.06f, 0.36f)
            soundEngine.play(SfxType.OPERA_ARIA, vol)
            radioCooldownSec = 4.2f
        } else {
            radioCooldownSec = 0.5f
        }
    }

    private fun computeItalyZoneName(): String {
        if (setup.map != GameMap.CS_ITALY) return ""
        val px = if (player.alive) player.x else spectatorCamX
        val py = if (player.alive) player.y else spectatorCamY
        val pz = if (player.alive) player.z else spectatorCamZ
        return when {
            px in -23.0f..-11.0f && pz in 33.0f..51.0f && py < 2.0f -> "CT Spawn"
            px in 13.0f..26.5f && pz in -65.0f..-54.0f && py >= 7.8f -> "Nhà Con Tin (Hostage House)"
            px in 1.0f..14.0f && pz in -62.0f..-47.0f && py >= 4.5f -> "T Spawn"
            px in 0.0f..19.5f && pz in 0.0f..17.0f -> "Khu Chợ (Market)"
            px in -14.5f..-6.0f && pz in 18.0f..35.0f -> "Cầu Thang CT (Market Ramp)"
            px in 12.0f..23.5f && pz in -48.0f..1.0f -> "Hành Lang Đông (Long A)"
            px in -39.0f..-26.0f && pz in -35.0f..-2.0f && py >= 2.8f -> "Khu Căn Hộ (Apartments)"
            px in -32.0f..-21.0f && pz in -6.0f..34.0f -> "Hành Lang Tây"
            px in -10.5f..10.5f && pz in -53.0f..-8.0f -> "Đường Giữa (Mid)"
            else -> "Thị Trấn Ý (cs_italy)"
        }
    }

    fun triggerUseAction() = synchronized(stateLock) {
        if (isClientMirror) {
            onClientAction?.invoke(LanActionEvent(LanActionType.USE_ACTION))
            return
        }
        triggerUseActionFor(player)
    }

    private fun triggerUseActionFor(actor: Combatant) {
        if (!actor.alive) return
        if (actor.team == Team.COUNTER_TERRORIST && setup.mode == GameMode.CLASSIC_RESCUE) {
            var toggledHostage = false
            for (h in hostages) {
                if (!h.alive || h.rescued) continue
                val dx = h.x - actor.x
                val dy = h.y - actor.y
                val dz = h.z - actor.z
                if (dx * dx + dz * dz < 2.8f * 2.8f && kotlin.math.abs(dy) < 2.0f) {
                    h.followingPlayerId = if (h.followingPlayerId == actor.id) null else actor.id
                    if (h.followingPlayerId == actor.id) {
                        actor.money = (actor.money + 150).coerceAtMost(16000)
                        if (actor.isPlayer) soundEngine.play(SfxType.HOSTAGE_RESCUE, 0.6f)
                        if (isLanHost) emitSoundFx(SfxType.HOSTAGE_RESCUE, actor.x, actor.y, actor.z, 0.6f)
                    }
                    toggledHostage = true
                }
            }
            if (toggledHostage) return
        }

        // Swap or pick up nearest ground weapon
        var bestIndex = -1
        var bestDistSq = 1.65f * 1.65f
        for (i in pickups.indices) {
            val p = pickups[i]
            if (p.kind != PickupKind.WEAPON || p.cooldownSec > 0f || p.weaponType == null) continue
            val dx = p.x - actor.x
            val dy = p.y - actor.y
            val dz = p.z - actor.z
            val dSq = dx * dx + dz * dz
            if (dSq < bestDistSq && kotlin.math.abs(dy) < 1.6f) {
                val wt = p.weaponType
                val current = if (wt.slot == WeaponSlot.PRIMARY) actor.primaryWeapon else actor.secondaryWeapon
                if (current == null || current.type != wt) {
                    bestDistSq = dSq
                    bestIndex = i
                }
            }
        }
        if (bestIndex >= 0) {
            val ground = pickups[bestIndex]
            val wt = ground.weaponType ?: return
            if (ground.isDropped) {
                pickups.removeAt(bestIndex)
            } else {
                ground.cooldownSec = 14f
            }

            val oldInst = if (wt.slot == WeaponSlot.PRIMARY) actor.primaryWeapon else actor.secondaryWeapon
            if (oldInst != null) {
                val floorY = PhysicsAndRaycast.findFloorBelow(actor.x, actor.y + 0.5f, actor.z, 0.25f, mapData.blocks, mapData.objMesh)
                pickups.add(
                    PickupEntity(
                        id = nextPickupId++,
                        x = actor.x,
                        y = floorY,
                        z = actor.z,
                        kind = PickupKind.WEAPON,
                        weaponType = oldInst.type,
                        cooldownSec = 0f,
                        isDropped = true,
                        clipAmmo = oldInst.clipAmmo,
                        reserveAmmo = oldInst.reserveAmmo,
                        silenced = oldInst.silenced,
                        yawDeg = ((actor.bodyYawDeg + 25f) % 360f + 360f) % 360f,
                        expireSec = if (setup.mode == GameMode.DEATHMATCH) 25f else 0f
                    )
                )
            }

            val equipped = WeaponInstance(wt, ground.clipAmmo, ground.reserveAmmo, ground.silenced)
            if (wt.slot == WeaponSlot.PRIMARY) {
                actor.primaryWeapon = equipped
                actor.activeSlot = WeaponSlot.PRIMARY
            } else {
                actor.secondaryWeapon = equipped
                actor.activeSlot = WeaponSlot.SECONDARY
            }
            actor.reloadTimerSec = 0f
            actor.scopeLevel = 0
            if (actor.isPlayer) soundEngine.play(SfxType.BUY_ITEM, 0.65f)
        }
    }

    fun dropActiveWeapon() = synchronized(stateLock) {
        if (!player.alive) return
        if (isClientMirror) {
            onClientAction?.invoke(LanActionEvent(LanActionType.DROP_WEAPON))
            return
        }
        dropActiveWeaponFor(player)
    }

    private fun dropActiveWeaponFor(actor: Combatant) {
        if (!actor.alive) return
        val dropped: WeaponInstance = when (actor.activeSlot) {
            WeaponSlot.PRIMARY -> actor.primaryWeapon?.also { actor.primaryWeapon = null }
            WeaponSlot.SECONDARY -> actor.secondaryWeapon?.also { actor.secondaryWeapon = null }
            else -> null
        } ?: return

        actor.activeSlot = when {
            actor.primaryWeapon != null -> WeaponSlot.PRIMARY
            actor.secondaryWeapon != null -> WeaponSlot.SECONDARY
            else -> WeaponSlot.KNIFE
        }
        actor.reloadTimerSec = 0f
        actor.scopeLevel = 0

        val yawRad = Math.toRadians(actor.yawDeg.toDouble())
        val fwdX = sin(yawRad).toFloat()
        val fwdZ = cos(yawRad).toFloat()
        val desiredDist = 1.55f
        val wallHit = PhysicsAndRaycast.raycastWorld(
            actor.x, actor.y + 0.7f, actor.z,
            fwdX, 0f, fwdZ,
            desiredDist + 0.35f,
            mapData.blocks,
            mapData.objMesh
        )
        val tossDist = if (wallHit != null) (wallHit.distance - 0.35f).coerceAtLeast(0.25f) else desiredDist
        val dropX = (actor.x + fwdX * tossDist).coerceIn(mapData.worldMinX + 0.4f, mapData.worldMaxX - 0.4f)
        val dropZ = (actor.z + fwdZ * tossDist).coerceIn(mapData.worldMinZ + 0.4f, mapData.worldMaxZ - 0.4f)
        val floorY = PhysicsAndRaycast.findFloorBelow(dropX, actor.y + 0.7f, dropZ, 0.25f, mapData.blocks, mapData.objMesh)
        val groundYaw = ((actor.yawDeg + 28f) % 360f + 360f) % 360f

        pickups.add(
            PickupEntity(
                id = nextPickupId++,
                x = dropX,
                y = floorY,
                z = dropZ,
                kind = PickupKind.WEAPON,
                weaponType = dropped.type,
                cooldownSec = 0f,
                isDropped = true,
                clipAmmo = dropped.clipAmmo,
                reserveAmmo = dropped.reserveAmmo,
                silenced = dropped.silenced,
                yawDeg = groundYaw,
                expireSec = if (setup.mode == GameMode.DEATHMATCH) 25f else 0f,
                dropperLockId = actor.id,
                dropperLockSec = 1.6f
            )
        )
        if (actor.isPlayer) soundEngine.play(SfxType.DRY_FIRE, 0.5f)
    }

    fun startReload() = synchronized(stateLock) {
        if (!player.alive || player.reloadTimerSec > 0f) return
        val w = player.activeWeapon()
        if (w.type == WeaponType.KNIFE || w.type == WeaponType.HE_GRENADE || w.type == WeaponType.SMOKE_GRENADE) return
        if (w.clipAmmo >= w.type.clipSize || w.reserveAmmo <= 0) return
        if (isClientMirror) {
            onClientAction?.invoke(LanActionEvent(LanActionType.RELOAD))
        }
        player.scopeLevel = 0
        player.reloadTimerSec = w.type.reloadTimeSec
        soundEngine.play(SfxType.RELOAD, 0.85f)
    }

    fun toggleScopeOrSilencer() = synchronized(stateLock) {
        if (!player.alive) return
        if (isClientMirror) {
            onClientAction?.invoke(LanActionEvent(LanActionType.TOGGLE_SCOPE_SILENCER))
        }
        toggleScopeOrSilencerFor(player, playSound = true)
    }

    private fun toggleScopeOrSilencerFor(actor: Combatant, playSound: Boolean) {
        if (!actor.alive) return
        val w = actor.activeWeapon()
        if (w.type.slot != WeaponSlot.PRIMARY && w.type.slot != WeaponSlot.SECONDARY) {
            actor.scopeLevel = 0
            return
        }
        actor.scopeLevel = if (w.type == WeaponType.AWP || w.type == WeaponType.SCOUT) {
            (actor.scopeLevel + 1) % 3
        } else {
            (actor.scopeLevel + 1) % 2
        }
        if (playSound) soundEngine.play(SfxType.DRY_FIRE, 0.4f)
    }

    fun toggleSilencer() = synchronized(stateLock) {
        if (!player.alive) return
        if (isClientMirror) {
            onClientAction?.invoke(LanActionEvent(LanActionType.TOGGLE_SILENCER))
        }
        toggleSilencerFor(player, playSound = true)
    }

    private fun toggleSilencerFor(actor: Combatant, playSound: Boolean) {
        if (!actor.alive) return
        val w = actor.activeWeapon()
        if (w.type.hasSilencer) {
            w.silenced = !w.silenced
            if (playSound) soundEngine.play(SfxType.RELOAD, 0.5f)
        }
    }

    fun switchWeaponSlot(slot: WeaponSlot) = synchronized(stateLock) {
        if (!player.alive) return
        if (isClientMirror) {
            onClientAction?.invoke(LanActionEvent(LanActionType.SWITCH_SLOT, slot.ordinal))
        }
        switchWeaponSlotFor(player, slot, playSound = true)
    }

    fun selectGrenadeType(type: WeaponType) = synchronized(stateLock) {
        if (!player.alive) return
        if (type != WeaponType.HE_GRENADE && type != WeaponType.SMOKE_GRENADE) return
        if (isClientMirror) {
            onClientAction?.invoke(LanActionEvent(LanActionType.SELECT_GRENADE, type.ordinal))
        }
        selectGrenadeTypeFor(player, type, playSound = true)
    }

    private fun selectGrenadeTypeFor(actor: Combatant, type: WeaponType, playSound: Boolean) {
        if (!actor.alive) return
        val hasTarget = (type == WeaponType.HE_GRENADE && actor.heGrenadeCount > 0) ||
            (type == WeaponType.SMOKE_GRENADE && actor.smokeGrenadeCount > 0)
        if (!hasTarget) return
        actor.preferredGrenadeType = type
        actor.syncGrenadeSlot()
        actor.activeSlot = WeaponSlot.GRENADE
        actor.reloadTimerSec = 0f
        actor.scopeLevel = 0
        if (playSound) soundEngine.play(SfxType.DRY_FIRE, 0.35f)
    }

    private fun switchWeaponSlotFor(actor: Combatant, slot: WeaponSlot, playSound: Boolean) {
        if (!actor.alive) return
        val available = when (slot) {
            WeaponSlot.PRIMARY -> actor.primaryWeapon != null
            WeaponSlot.SECONDARY -> actor.secondaryWeapon != null
            WeaponSlot.KNIFE -> true
            WeaponSlot.GRENADE -> actor.hasAnyGrenade()
        }
        if (!available) return
        if (slot == WeaponSlot.GRENADE && actor.activeSlot == WeaponSlot.GRENADE) {
            // Cycle between HE and Smoke if holding both
            if (actor.heGrenadeCount > 0 && actor.smokeGrenadeCount > 0) {
                actor.preferredGrenadeType = if (actor.preferredGrenadeType == WeaponType.HE_GRENADE) {
                    WeaponType.SMOKE_GRENADE
                } else {
                    WeaponType.HE_GRENADE
                }
                actor.syncGrenadeSlot()
                if (playSound) soundEngine.play(SfxType.DRY_FIRE, 0.35f)
            }
            return
        }
        if (actor.activeSlot != slot) {
            actor.activeSlot = slot
            actor.reloadTimerSec = 0f
            actor.scopeLevel = 0
            if (playSound) soundEngine.play(SfxType.DRY_FIRE, 0.35f)
        }
    }

    fun canPlayerBuy(): Boolean = synchronized(stateLock) { canCombatantBuy(player) }

    private fun canCombatantBuy(c: Combatant): Boolean {
        if (!c.alive) return false
        if (setup.mode == GameMode.DEATHMATCH) return true
        if (buyTimeLeftSec <= 0f && roundPhase == RoundPhase.LIVE) return false
        return mapData.buyZones.any { z ->
            (z.team == null || z.team == c.team) && z.contains(c.x, c.y, c.z)
        }
    }

    fun buyWeapon(type: WeaponType): Boolean = synchronized(stateLock) {
        if (isClientMirror) {
            if (!canPlayerBuy()) return false
            if (!type.isAvailableFor(player.team, setup.mode == GameMode.DEATHMATCH)) return false
            if (player.money < type.price) return false
            if (type == WeaponType.HE_GRENADE && player.heGrenadeCount >= 1) return false
            if (type == WeaponType.SMOKE_GRENADE && player.smokeGrenadeCount >= 1) return false
            onClientAction?.invoke(LanActionEvent(LanActionType.BUY_WEAPON, type.ordinal))
            soundEngine.play(SfxType.BUY_ITEM, 0.85f)
            return true
        }
        return buyWeaponFor(player, type)
    }

    private fun buyWeaponFor(actor: Combatant, type: WeaponType): Boolean {
        if (!canCombatantBuy(actor)) return false
        if (!type.isAvailableFor(actor.team, setup.mode == GameMode.DEATHMATCH)) return false
        if (actor.money < type.price) return false

        when (type.slot) {
            WeaponSlot.PRIMARY -> {
                actor.money -= type.price
                actor.primaryWeapon = WeaponInstance(type)
                actor.activeSlot = WeaponSlot.PRIMARY
                if (actor.isPlayer) lastBoughtPrimary = type
            }
            WeaponSlot.SECONDARY -> {
                actor.money -= type.price
                actor.secondaryWeapon = WeaponInstance(type)
                actor.activeSlot = WeaponSlot.SECONDARY
                if (actor.isPlayer) lastBoughtSecondary = type
            }
            WeaponSlot.GRENADE -> {
                if (type == WeaponType.SMOKE_GRENADE) {
                    if (actor.smokeGrenadeCount >= 1) return false
                    actor.money -= type.price
                    actor.smokeGrenadeCount = 1
                    actor.preferredGrenadeType = WeaponType.SMOKE_GRENADE
                } else {
                    if (actor.heGrenadeCount >= 1) return false
                    actor.money -= type.price
                    actor.heGrenadeCount = 1
                    actor.preferredGrenadeType = WeaponType.HE_GRENADE
                }
                actor.syncGrenadeSlot()
                actor.activeSlot = WeaponSlot.GRENADE
            }
            WeaponSlot.KNIFE -> Unit
        }
        actor.reloadTimerSec = 0f
        actor.scopeLevel = 0
        if (actor.isPlayer) soundEngine.play(SfxType.BUY_ITEM, 0.85f)
        return true
    }

    fun buyKevlar(withHelmet: Boolean): Boolean = synchronized(stateLock) {
        if (isClientMirror) {
            if (!canPlayerBuy()) return false
            val price = if (withHelmet) 1000 else 650
            if (player.money < price) return false
            onClientAction?.invoke(LanActionEvent(LanActionType.BUY_KEVLAR, if (withHelmet) 1 else 0))
            soundEngine.play(SfxType.BUY_ITEM, 0.85f)
            return true
        }
        return buyKevlarFor(player, withHelmet)
    }

    private fun buyKevlarFor(actor: Combatant, withHelmet: Boolean): Boolean {
        if (!canCombatantBuy(actor)) return false
        val price = if (withHelmet) 1000 else 650
        if (actor.money < price) return false
        actor.money -= price
        actor.armor = 100
        if (withHelmet) actor.hasHelmet = true
        if (actor.isPlayer) soundEngine.play(SfxType.BUY_ITEM, 0.85f)
        return true
    }

    fun buyAmmo(primary: Boolean): Boolean = synchronized(stateLock) {
        if (isClientMirror) {
            if (!canPlayerBuy()) return false
            val inst = if (primary) player.primaryWeapon else player.secondaryWeapon
            if (inst == null || inst.reserveAmmo >= inst.type.maxReserve || player.money < inst.type.ammoPrice) return false
            onClientAction?.invoke(LanActionEvent(LanActionType.BUY_AMMO, if (primary) 1 else 0))
            soundEngine.play(SfxType.BUY_ITEM, 0.7f)
            return true
        }
        return buyAmmoFor(player, primary)
    }

    private fun buyAmmoFor(actor: Combatant, primary: Boolean): Boolean {
        if (!canCombatantBuy(actor)) return false
        val inst = if (primary) actor.primaryWeapon else actor.secondaryWeapon
        if (inst == null || inst.reserveAmmo >= inst.type.maxReserve) return false
        if (actor.money < inst.type.ammoPrice) return false
        actor.money -= inst.type.ammoPrice
        inst.reserveAmmo = (inst.reserveAmmo + inst.type.ammoPerBuy).coerceAtMost(inst.type.maxReserve)
        if (actor.isPlayer) soundEngine.play(SfxType.BUY_ITEM, 0.7f)
        return true
    }

    fun autoBuyForPlayer() = synchronized(stateLock) {
        if (isClientMirror) {
            if (!canPlayerBuy()) return
            onClientAction?.invoke(LanActionEvent(LanActionType.AUTO_BUY))
            soundEngine.play(SfxType.BUY_ITEM, 0.85f)
            return
        }
        autoBuyForCombatant(player)
    }

    private fun autoBuyForCombatant(actor: Combatant) {
        if (!canCombatantBuy(actor)) return
        val preferredRifle = if (actor.team == Team.TERRORIST) WeaponType.AK47 else WeaponType.M4A1
        when {
            actor.money >= preferredRifle.price + 650 -> {
                buyWeaponFor(actor, preferredRifle)
                buyKevlarFor(actor, actor.money >= 1000)
            }
            actor.money >= preferredRifle.price -> buyWeaponFor(actor, preferredRifle)
            actor.money >= WeaponType.MP5_NAVY.price + 650 -> {
                buyWeaponFor(actor, WeaponType.MP5_NAVY)
                buyKevlarFor(actor, false)
            }
            actor.money >= WeaponType.MP5_NAVY.price -> buyWeaponFor(actor, WeaponType.MP5_NAVY)
            actor.money >= WeaponType.DEAGLE.price -> buyWeaponFor(actor, WeaponType.DEAGLE)
            actor.money >= 650 -> buyKevlarFor(actor, false)
        }
        if (actor.money >= 600 && actor.heGrenadeCount == 0) buyWeaponFor(actor, WeaponType.HE_GRENADE)
        if (actor.money >= 600 && actor.smokeGrenadeCount == 0) buyWeaponFor(actor, WeaponType.SMOKE_GRENADE)
    }

    fun reBuyPreviousForPlayer() = synchronized(stateLock) {
        if (isClientMirror) {
            if (!canPlayerBuy()) return
            onClientAction?.invoke(LanActionEvent(LanActionType.REBUY))
            return
        }
        if (!canPlayerBuy()) return
        lastBoughtPrimary?.let { buyWeapon(it) }
        lastBoughtSecondary?.let { buyWeapon(it) }
        if (player.armor < 100) buyKevlar(player.money >= 1000)
    }

    fun switchPlayerTeam(newTeam: Team) = synchronized(stateLock) {
        if (isClientMirror) {
            if (player.team == newTeam) return
            onClientAction?.invoke(LanActionEvent(LanActionType.SWITCH_TEAM, newTeam.ordinal))
            return
        }
        if (player.team == newTeam) return
        player.team = newTeam
        respawnCombatant(player)
    }

    fun restartMatch() = synchronized(stateLock) {
        if (isClientMirror) return
        inputFireHeld = false
        inputJumpQueued = false
        lanJumpPending = false
        inputCrouchToggled = false
        spectatorMoveVertical = 0f
        bannerAutoClearSec = 0f
        hitMarkerTimer = 0f
        autoFireTimer = 0f
        aimingAtEnemy = false
        lockedTargetName = null
        lockedTargetDistance = 0f
        roundNumber = 1
        ctScore = 0
        tScore = 0
        tLossStreak = 0
        ctLossStreak = 0
        killFeed.clear()
        startRound(resetEconomy = true)
    }

    private fun respawnCombatant(c: Combatant) {
        val pool = mapData.spawns.filter { it.team == null || it.team == c.team }.ifEmpty { mapData.spawns }
        val sp = pool[rnd.nextInt(pool.size)]
        c.alive = true
        c.health = 100
        c.armor = if (setup.mode == GameMode.DEATHMATCH) 50 else 0
        c.hasHelmet = setup.mode == GameMode.DEATHMATCH
        c.x = sp.x
        c.y = sp.y
        c.visualY = sp.y
        c.z = sp.z
        c.vx = 0f; c.vy = 0f; c.vz = 0f
        c.moveBlend = 0f
        c.crouchBlend = 0f
        c.strafeLeanDeg = 0f
        c.shootStanceTimer = 0f
        c.deathCorpseTimerSec = 0f
        c.deathElapsedSec = 0f
        c.botCrouchTimerSec = 0f
        c.yawDeg = sp.yawDeg
        c.bodyYawDeg = sp.yawDeg
        c.aimBlend = 0f
        c.pitchDeg = 0f
        c.spawnProtectSec = 1.5f
        c.reloadTimerSec = 0f
        if (c.secondaryWeapon == null) {
            val defaultPistol = if (c.team == Team.COUNTER_TERRORIST) WeaponType.USP45 else WeaponType.GLOCK18
            c.secondaryWeapon = WeaponInstance(defaultPistol)
        }
        if (c.primaryWeapon == null && c.activeSlot == WeaponSlot.PRIMARY) {
            c.activeSlot = WeaponSlot.SECONDARY
        }
        if (c.isPlayer) {
            spectatorMode = SpectatorMode.FREE_ROAM
            spectatorTargetId = null
            spectatorMoveVertical = 0f
            inputCrouchToggled = false
        } else if (!c.isRemoteHuman) {
            c.money = 16000
            botController.botAutoBuy(c, true)
        }
    }

    private fun endRound(winner: Team, reason: String) {
        roundPhase = RoundPhase.ROUND_END
        phaseTimerSec = 4.2f
        if (winner == Team.COUNTER_TERRORIST) {
            ctScore++
            ctLossStreak = 0
            tLossStreak++
            bannerTitle = "COUNTER-TERRORISTS WIN!"
        } else {
            tScore++
            tLossStreak = 0
            ctLossStreak++
            bannerTitle = "TERRORISTS WIN!"
        }
        bannerSubtitle = reason
        soundEngine.play(SfxType.ROUND_WIN, 0.9f)
        emitSoundFx(SfxType.ROUND_WIN, player.x, player.y, player.z, 0.9f)

        // CS 1.0 round economy rewards
        for (c in combatants) {
            val bonus = if (c.team == winner) {
                3250
            } else {
                val streak = if (c.team == Team.TERRORIST) tLossStreak else ctLossStreak
                (1400 + (streak - 1).coerceAtLeast(0) * 500).coerceAtMost(3400)
            }
            c.money = (c.money + bonus).coerceAtMost(16000)
        }
    }

    private fun spawnHitParticles(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        for (i in 0 until count) {
            particles.add(
                ParticleBurst(
                    x = x, y = y, z = z,
                    vx = (rnd.nextFloat() * 2f - 1f) * 2.5f,
                    vy = rnd.nextFloat() * 2.5f + 0.5f,
                    vz = (rnd.nextFloat() * 2f - 1f) * 2.5f,
                    r = r, g = g, b = b,
                    lifeSec = 0.25f + rnd.nextFloat() * 0.2f
                )
            )
        }
        if (isLanHost) {
            emitParticleFx(x, y, z, r, g, b, count)
        }
    }

    // --- Wi-Fi LAN Host/Client Synchronization ---

    fun setRemoteHumanInput(combatantId: Int, input: RemoteHumanInput) {
        val current = remoteHumanInputs[combatantId]
        if (current != null) {
            val keepJump = current.jumpQueued || input.jumpQueued
            remoteHumanInputs[combatantId] = input.copy(jumpQueued = keepJump)
        } else {
            remoteHumanInputs[combatantId] = input
        }
    }

    fun enqueueRemoteHumanAction(combatantId: Int, action: LanActionEvent) {
        pendingRemoteActions.offer(combatantId to action)
    }

    fun submitHostSnapshot(snapshot: HostSnapshotData) {
        pendingHostSnapshot = snapshot
    }

    fun consumeLocalClientInput(): RemoteHumanInput = synchronized(stateLock) {
        val jumped = inputJumpQueued || lanJumpPending
        lanJumpPending = false
        return RemoteHumanInput(
            moveX = inputMoveX,
            moveY = inputMoveY,
            yawDeg = player.yawDeg,
            pitchDeg = player.pitchDeg,
            fireHeld = inputFireHeld,
            jumpQueued = jumped,
            crouchToggled = inputCrouchToggled
        )
    }

    fun captureHostSnapshot(): HostSnapshotData = synchronized(stateLock) {
        val fxList = mutableListOf<LanFxEvent>()
        while (fxList.size < 64) {
            val fx = emittedLanFx.poll() ?: break
            fxList.add(fx)
        }
        return HostSnapshotData(
            roundNumber = roundNumber,
            ctScore = ctScore,
            tScore = tScore,
            roundPhase = roundPhase,
            phaseTimerSec = phaseTimerSec,
            buyTimeLeftSec = buyTimeLeftSec,
            bannerTitle = bannerTitle,
            bannerSubtitle = bannerSubtitle,
            combatants = combatants.map { c ->
                HostCombatantSnapshot(
                    id = c.id,
                    name = c.name,
                    team = c.team,
                    archetype = c.archetype,
                    isRemoteHuman = c.isRemoteHuman,
                    x = c.x,
                    y = c.y,
                    z = c.z,
                    vx = c.vx,
                    vy = c.vy,
                    vz = c.vz,
                    yawDeg = c.yawDeg,
                    pitchDeg = c.pitchDeg,
                    bodyYawDeg = c.bodyYawDeg,
                    onGround = c.onGround,
                    crouching = c.crouching,
                    crouchBlend = c.crouchBlend,
                    moveBlend = c.moveBlend,
                    aimBlend = c.aimBlend,
                    walkCycle = c.walkCycle,
                    alive = c.alive,
                    health = c.health,
                    armor = c.armor,
                    hasHelmet = c.hasHelmet,
                    money = c.money,
                    kills = c.kills,
                    deaths = c.deaths,
                    primaryType = c.primaryWeapon?.type,
                    primaryClip = c.primaryWeapon?.clipAmmo ?: 0,
                    primaryReserve = c.primaryWeapon?.reserveAmmo ?: 0,
                    primarySilenced = c.primaryWeapon?.silenced ?: false,
                    secondaryType = c.secondaryWeapon?.type,
                    secondaryClip = c.secondaryWeapon?.clipAmmo ?: 0,
                    secondaryReserve = c.secondaryWeapon?.reserveAmmo ?: 0,
                    secondarySilenced = c.secondaryWeapon?.silenced ?: false,
                    activeSlot = c.activeSlot,
                    preferredGrenadeType = c.preferredGrenadeType,
                    heCount = c.heGrenadeCount,
                    smokeCount = c.smokeGrenadeCount,
                    scopeLevel = c.scopeLevel,
                    shootStanceTimer = c.shootStanceTimer,
                    muzzleFlashTimer = c.muzzleFlashTimer,
                    hurtFlashTimer = c.hurtFlashTimer,
                    deathCorpseTimerSec = c.deathCorpseTimerSec,
                    deathElapsedSec = c.deathElapsedSec,
                    deathFallBackward = c.deathFallBackward,
                    deathSideRollDeg = c.deathSideRollDeg,
                    reloadTimerSec = c.reloadTimerSec,
                    respawnTimerSec = c.respawnTimerSec
                )
            },
            hostages = hostages.map { h ->
                HostHostageSnapshot(h.id, h.x, h.y, h.z, h.yawDeg, h.followingPlayerId, h.rescued, h.alive, h.walkCycle)
            },
            pickups = pickups.map { p ->
                HostPickupSnapshot(
                    id = p.id,
                    cooldownSec = p.cooldownSec,
                    isDropped = p.isDropped,
                    x = p.x,
                    y = p.y,
                    z = p.z,
                    kind = p.kind,
                    weaponType = p.weaponType,
                    yawDeg = p.yawDeg,
                    clipAmmo = p.clipAmmo,
                    reserveAmmo = p.reserveAmmo,
                    silenced = p.silenced
                )
            },
            grenades = grenades.map { g ->
                HostGrenadeSnapshot(g.id, g.ownerId, g.ownerTeam, g.type, g.x, g.y, g.z, g.vx, g.vy, g.vz, g.fuseSec)
            },
            smokes = smokeClouds.map { s ->
                HostSmokeSnapshot(s.id, s.x, s.y, s.z, s.radius, s.lifeSec, s.maxLifeSec)
            },
            killFeed = killFeed.toList(),
            fxEvents = fxList
        )
    }

    private fun applyHostSnapshotInternal(snap: HostSnapshotData) {
        roundNumber = snap.roundNumber
        ctScore = snap.ctScore
        tScore = snap.tScore
        roundPhase = snap.roundPhase
        phaseTimerSec = snap.phaseTimerSec
        buyTimeLeftSec = snap.buyTimeLeftSec
        bannerTitle = snap.bannerTitle
        bannerSubtitle = snap.bannerSubtitle

        for (sc in snap.combatants) {
            var target = combatants.firstOrNull { it.id == sc.id }
            if (target == null) {
                target = Combatant(sc.id, sc.name, isPlayer = (sc.id == player.id), team = sc.team, archetype = sc.archetype)
                combatants.add(target)
            }
            val wasAlive = target.alive
            target.team = sc.team
            target.isRemoteHuman = sc.isRemoteHuman
            target.alive = sc.alive
            target.health = sc.health
            target.armor = sc.armor
            target.hasHelmet = sc.hasHelmet
            target.money = sc.money
            target.kills = sc.kills
            target.deaths = sc.deaths
            target.onGround = sc.onGround
            target.respawnTimerSec = sc.respawnTimerSec

            if (target.id == player.id) {
                // Local client owns camera yaw/pitch; smoothly reconcile position if drifted
                val dx = sc.x - target.x
                val dy = sc.y - target.y
                val dz = sc.z - target.z
                val distSq = dx * dx + dy * dy + dz * dz
                if (distSq > 3.5f || !sc.alive || (!wasAlive && sc.alive)) {
                    target.x = sc.x; target.y = sc.y; target.z = sc.z; target.visualY = sc.y
                } else if (distSq > 0.04f) {
                    target.x += dx * 0.25f
                    target.y += dy * 0.25f
                    target.z += dz * 0.25f
                }
                if (wasAlive && !sc.alive) {
                    val pYawRad = Math.toRadians(target.yawDeg.toDouble())
                    spectatorCamYawDeg = target.yawDeg
                    spectatorCamPitchDeg = -18f
                    spectatorCamX = (target.x - sin(pYawRad).toFloat() * 1.35f).coerceIn(mapData.worldMinX + 0.6f, mapData.worldMaxX - 0.6f)
                    spectatorCamZ = (target.z - cos(pYawRad).toFloat() * 1.35f).coerceIn(mapData.worldMinZ + 0.6f, mapData.worldMaxZ - 0.6f)
                    spectatorCamY = (target.y + 1.95f).coerceIn(0.9f, 24.0f)
                    spectatorMode = SpectatorMode.FREE_ROAM
                }
            } else {
                target.x = sc.x
                target.y = sc.y
                target.visualY = sc.y
                target.z = sc.z
                target.vx = sc.vx
                target.vy = sc.vy
                target.vz = sc.vz
                target.yawDeg = sc.yawDeg
                target.pitchDeg = sc.pitchDeg
                target.bodyYawDeg = sc.bodyYawDeg
                target.crouching = sc.crouching
                target.crouchBlend = sc.crouchBlend
                target.moveBlend = sc.moveBlend
                target.aimBlend = sc.aimBlend
                target.walkCycle = sc.walkCycle
            }

            target.primaryWeapon = sc.primaryType?.let {
                WeaponInstance(it, sc.primaryClip, sc.primaryReserve, sc.primarySilenced)
            }
            target.secondaryWeapon = sc.secondaryType?.let {
                WeaponInstance(it, sc.secondaryClip, sc.secondaryReserve, sc.secondarySilenced)
            }
            target.heGrenadeCount = sc.heCount
            target.smokeGrenadeCount = sc.smokeCount
            target.preferredGrenadeType = sc.preferredGrenadeType
            target.syncGrenadeSlot()
            target.activeSlot = sc.activeSlot
            if (target.id != player.id) {
                target.scopeLevel = sc.scopeLevel
            }
            if (sc.shootStanceTimer > target.shootStanceTimer) target.shootStanceTimer = sc.shootStanceTimer
            if (sc.muzzleFlashTimer > target.muzzleFlashTimer) target.muzzleFlashTimer = sc.muzzleFlashTimer
            if (sc.hurtFlashTimer > target.hurtFlashTimer) target.hurtFlashTimer = sc.hurtFlashTimer
            target.deathCorpseTimerSec = sc.deathCorpseTimerSec
            target.deathElapsedSec = sc.deathElapsedSec
            target.deathFallBackward = sc.deathFallBackward
            target.deathSideRollDeg = sc.deathSideRollDeg
            target.reloadTimerSec = sc.reloadTimerSec
        }

        hostages.clear()
        snap.hostages.forEach { sh ->
            hostages.add(HostageEntity(sh.id, sh.x, sh.y, sh.z, sh.yawDeg, sh.followingPlayerId, sh.rescued, sh.alive, sh.walkCycle))
        }
        val droppedIds = HashSet<Int>()
        snap.pickups.forEach { sp ->
            if (sp.isDropped) {
                droppedIds.add(sp.id)
                if (pickups.none { it.id == sp.id }) {
                    pickups.add(
                        PickupEntity(
                            id = sp.id,
                            x = sp.x,
                            y = sp.y,
                            z = sp.z,
                            kind = sp.kind,
                            weaponType = sp.weaponType,
                            cooldownSec = sp.cooldownSec,
                            isDropped = true,
                            clipAmmo = sp.clipAmmo,
                            reserveAmmo = sp.reserveAmmo,
                            silenced = sp.silenced,
                            yawDeg = sp.yawDeg
                        )
                    )
                }
            } else {
                pickups.firstOrNull { it.id == sp.id }?.cooldownSec = sp.cooldownSec
            }
        }
        pickups.removeAll { it.isDropped && it.id !in droppedIds }
        grenades.clear()
        snap.grenades.forEach { sg ->
            grenades.add(GrenadeEntity(sg.id, sg.ownerId, sg.ownerTeam, sg.type, sg.x, sg.y, sg.z, sg.vx, sg.vy, sg.vz, sg.fuseSec))
        }
        smokeClouds.clear()
        snap.smokes.forEach { ss ->
            smokeClouds.add(SmokeCloudEntity(ss.id, ss.x, ss.y, ss.z, ss.radius, ss.lifeSec, ss.maxLifeSec))
        }
        killFeed.clear()
        snap.killFeed.forEach { killFeed.addLast(it) }

        for (fx in snap.fxEvents) {
            when (fx.kind) {
                0 -> tracers.add(BulletTracer(fx.x1, fx.y1, fx.z1, fx.x2, fx.y2, fx.z2, 0.085f, isTeamBlue = fx.arg0 == 1))
                1 -> {
                    for (i in 0 until fx.arg0.coerceIn(1, 16)) {
                        particles.add(
                            ParticleBurst(
                                x = fx.x1, y = fx.y1, z = fx.z1,
                                vx = (rnd.nextFloat() * 2f - 1f) * 2.4f,
                                vy = rnd.nextFloat() * 2.4f + 0.5f,
                                vz = (rnd.nextFloat() * 2f - 1f) * 2.4f,
                                r = fx.x2, g = fx.y2, b = fx.z2,
                                lifeSec = 0.25f + rnd.nextFloat() * 0.18f
                            )
                        )
                    }
                }
                2 -> {
                    val dx = fx.x1 - player.x
                    val dz = fx.z1 - player.z
                    val dist = sqrt(dx * dx + dz * dz)
                    val att = (1f - dist / 46f).coerceIn(0.15f, 1.0f)
                    val wOrd = fx.arg1
                    if (wOrd in WeaponType.entries.indices) {
                        soundEngine.playWeaponFire(WeaponType.entries[wOrd], fx.arg0 == 1, fx.volume * att)
                    } else if (fx.arg0 in SfxType.entries.indices) {
                        soundEngine.play(SfxType.entries[fx.arg0], fx.volume * att)
                    }
                }
            }
        }
    }

    private fun updateRemoteHuman(c: Combatant, dt: Float) {
        val inp = remoteHumanInputs[c.id] ?: RemoteHumanInput()
        if (c.fireCooldownSec > 0f) c.fireCooldownSec -= dt
        c.recoilPitchOffset = (c.recoilPitchOffset - 9f * dt).coerceAtLeast(0f)
        c.recoilSpreadBonus = (c.recoilSpreadBonus - 0.14f * dt).coerceAtLeast(0f)
        if (c.reloadTimerSec > 0f) {
            c.reloadTimerSec -= dt
            if (c.reloadTimerSec <= 0f) {
                val w = c.activeWeapon()
                val need = (w.type.clipSize - w.clipAmmo).coerceAtLeast(0)
                val take = minOf(need, w.reserveAmmo)
                w.clipAmmo += take
                w.reserveAmmo -= take
            }
        }
        c.yawDeg = inp.yawDeg
        c.pitchDeg = inp.pitchDeg.coerceIn(-82f, 82f)
        c.crouching = inp.crouchToggled
        val weapon = c.activeWeapon()

        if (roundPhase != RoundPhase.FREEZE_TIME && roundPhase != RoundPhase.MATCH_END) {
            val yawRad = Math.toRadians(c.yawDeg.toDouble())
            val fwdX = sin(yawRad).toFloat()
            val fwdZ = cos(yawRad).toFloat()
            val rightX = -cos(yawRad).toFloat()
            val rightZ = sin(yawRad).toFloat()
            var wishX = fwdX * inp.moveY + rightX * inp.moveX
            var wishZ = fwdZ * inp.moveY + rightZ * inp.moveX
            val mag = sqrt(wishX * wishX + wishZ * wishZ)
            if (mag > 1f) { wishX /= mag; wishZ /= mag }
            val crouchFactor = if (c.crouching) 0.56f else 1.0f
            val scopeFactor = if (c.scopeLevel > 0) 0.65f else 1.0f
            val baseSpeed = 5.4f * weapon.type.moveSpeedMult * crouchFactor * scopeFactor

            val prevX = c.x
            val prevZ = c.z
            PhysicsAndRaycast.moveAndCollide(
                c, wishX * baseSpeed, wishZ * baseSpeed, inp.jumpQueued, dt,
                mapData.blocks, mapData.worldMinX, mapData.worldMaxX, mapData.worldMinZ, mapData.worldMaxZ,
                mapData.objMesh
            )
            inp.jumpQueued = false
            val moved = sqrt((c.x - prevX) * (c.x - prevX) + (c.z - prevZ) * (c.z - prevZ))
            val horizSpeed = sqrt(c.vx * c.vx + c.vz * c.vz)
            c.moveBlend += ((horizSpeed / 5.0f).coerceIn(0f, 1.15f) - c.moveBlend) * (10f * dt).coerceIn(0f, 1f)
            c.walkCycle += moved * 2.5f
        } else {
            inp.jumpQueued = false
            c.moveBlend += (0f - c.moveBlend) * (10f * dt).coerceIn(0f, 1f)
        }
        c.visualY += (c.y - c.visualY) * (20f * dt).coerceIn(0f, 1f)
        c.crouchBlend += ((if (c.crouching) 1f else 0f) - c.crouchBlend) * (12f * dt).coerceIn(0f, 1f)
        c.bodyYawDeg = c.yawDeg
        c.aimBlend += ((if (inp.fireHeld || c.shootStanceTimer > 0f) 1f else 0f) - c.aimBlend) * (8f * dt).coerceIn(0f, 1f)

        var rAuto = (remoteAutoFireTimers[c.id] ?: 0f)
        if (rAuto > 0f) rAuto = (rAuto - dt).coerceAtLeast(0f)
        val isGrenade = weapon.type == WeaponType.HE_GRENADE || weapon.type == WeaponType.SMOKE_GRENADE
        if (inp.fireHeld && roundPhase == RoundPhase.LIVE && !isGrenade) {
            if ((weapon.type.automatic || rAuto <= 0f) && c.fireCooldownSec <= 0f && c.reloadTimerSec <= 0f) {
                fireCombatantShot(c)
                if (!weapon.type.automatic) rAuto = 0.25f
            }
        } else if (!inp.fireHeld) {
            rAuto = 0f
        }
        remoteAutoFireTimers[c.id] = rAuto
    }

    private fun fireCombatantShot(actor: Combatant) {
        if (!actor.alive || roundPhase != RoundPhase.LIVE) return
        if (actor.fireCooldownSec > 0f || actor.reloadTimerSec > 0f) return
        val w = actor.activeWeapon()
        if (w.type == WeaponType.HE_GRENADE || w.type == WeaponType.SMOKE_GRENADE) {
            throwGrenade(actor, w.type)
            return
        }
        if (w.type != WeaponType.KNIFE && w.clipAmmo <= 0) {
            if (w.reserveAmmo > 0) {
                actor.scopeLevel = 0
                actor.reloadTimerSec = w.type.reloadTimeSec
            }
            return
        }
        val yawRad = Math.toRadians(actor.yawDeg.toDouble())
        val pitchRad = Math.toRadians((actor.pitchDeg + actor.recoilPitchOffset * 0.65f).toDouble())
        val dirX = (sin(yawRad) * cos(pitchRad)).toFloat()
        val dirY = sin(pitchRad).toFloat()
        val dirZ = (cos(yawRad) * cos(pitchRad)).toFloat()
        fireWeaponInternal(actor, dirX, dirY, dirZ)
        actor.recoilPitchOffset = (actor.recoilPitchOffset + w.type.recoilKick * 0.55f).coerceAtMost(7f)
        actor.recoilSpreadBonus = (actor.recoilSpreadBonus + w.type.recoilKick * 0.008f).coerceAtMost(0.09f)
        if ((w.type == WeaponType.AWP || w.type == WeaponType.SCOUT) && actor.scopeLevel > 0) actor.scopeLevel = 0
    }

    private fun executeRemoteHumanAction(actor: Combatant, action: LanActionEvent) {
        when (action.type) {
            LanActionType.BUY_WEAPON -> WeaponType.entries.getOrNull(action.arg0)?.let { buyWeaponFor(actor, it) }
            LanActionType.BUY_KEVLAR -> buyKevlarFor(actor, action.arg0 == 1)
            LanActionType.BUY_AMMO -> buyAmmoFor(actor, action.arg0 == 1)
            LanActionType.AUTO_BUY -> autoBuyForCombatant(actor)
            LanActionType.REBUY -> autoBuyForCombatant(actor)
            LanActionType.RELOAD -> {
                if (actor.alive && actor.reloadTimerSec <= 0f) {
                    val w = actor.activeWeapon()
                    if (w.type != WeaponType.KNIFE && w.type != WeaponType.HE_GRENADE && w.type != WeaponType.SMOKE_GRENADE && w.clipAmmo < w.type.clipSize && w.reserveAmmo > 0) {
                        actor.scopeLevel = 0
                        actor.reloadTimerSec = w.type.reloadTimeSec
                    }
                }
            }
            LanActionType.TOGGLE_SCOPE_SILENCER -> toggleScopeOrSilencerFor(actor, playSound = false)
            LanActionType.SWITCH_SLOT -> WeaponSlot.entries.getOrNull(action.arg0)?.let { switchWeaponSlotFor(actor, it, playSound = false) }
            LanActionType.SELECT_GRENADE -> WeaponType.entries.getOrNull(action.arg0)?.let { selectGrenadeTypeFor(actor, it, playSound = false) }
            LanActionType.USE_ACTION -> triggerUseActionFor(actor)
            LanActionType.SWITCH_TEAM -> {
                Team.entries.getOrNull(action.arg0)?.let { newTeam ->
                    if (actor.team != newTeam) {
                        actor.team = newTeam
                        respawnCombatant(actor)
                    }
                }
            }
            LanActionType.RESTART_MATCH -> Unit
            LanActionType.FIRE_TAP -> fireCombatantShot(actor)
            LanActionType.DROP_WEAPON -> dropActiveWeaponFor(actor)
            LanActionType.TOGGLE_SILENCER -> toggleSilencerFor(actor, playSound = false)
        }
    }

    private fun emitWeaponFireFx(weapon: WeaponType, silenced: Boolean, x: Float, y: Float, z: Float) {
        if (emittedLanFx.size >= 64) return
        emittedLanFx.offer(
            LanFxEvent(kind = 2, x1 = x, y1 = y, z1 = z, arg0 = if (silenced) 1 else 0, arg1 = weapon.ordinal, volume = 0.88f)
        )
    }

    private fun emitSoundFx(sfx: SfxType, x: Float, y: Float, z: Float, volume: Float) {
        if (!isLanHost || emittedLanFx.size >= 64) return
        emittedLanFx.offer(
            LanFxEvent(kind = 2, x1 = x, y1 = y, z1 = z, arg0 = sfx.ordinal, arg1 = -1, volume = volume)
        )
    }

    private fun emitTracerFx(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float, isTeamBlue: Boolean) {
        if (emittedLanFx.size >= 64) return
        emittedLanFx.offer(
            LanFxEvent(kind = 0, x1 = x1, y1 = y1, z1 = z1, x2 = x2, y2 = y2, z2 = z2, arg0 = if (isTeamBlue) 1 else 0)
        )
    }

    private fun emitParticleFx(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        if (emittedLanFx.size >= 64) return
        emittedLanFx.offer(
            LanFxEvent(kind = 1, x1 = x, y1 = y, z1 = z, x2 = r, y2 = g, z2 = b, arg0 = count)
        )
    }

    fun buildHudSnapshot(): HudSnapshot = synchronized(stateLock) {
        val activeW = player.activeWeapon()
        val nearHostage = player.team == Team.COUNTER_TERRORIST &&
            setup.mode == GameMode.CLASSIC_RESCUE &&
            hostages.any { h ->
                h.alive && !h.rescued &&
                    (h.x - player.x) * (h.x - player.x) + (h.z - player.z) * (h.z - player.z) < 2.8f * 2.8f
            }
        val nearPickupWeaponName = if (player.alive && !nearHostage) {
            pickups.firstOrNull { p ->
                if (p.kind != PickupKind.WEAPON || p.cooldownSec > 0f || p.weaponType == null) return@firstOrNull false
                val dx = p.x - player.x
                val dy = p.y - player.y
                val dz = p.z - player.z
                if (dx * dx + dz * dz >= 1.65f * 1.65f || kotlin.math.abs(dy) >= 1.6f) return@firstOrNull false
                val current = if (p.weaponType.slot == WeaponSlot.PRIMARY) player.primaryWeapon else player.secondaryWeapon
                current == null || current.type != p.weaponType
            }?.weaponType?.shortCode
        } else null

        val blips = mutableListOf<RadarBlip>()
        for (c in combatants) {
            if (!c.alive) continue
            if (c.isPlayer || c.team == player.team || c.muzzleFlashTimer > 0f) {
                blips.add(RadarBlip(c.x, c.z, c.team, c.isPlayer, yawDeg = c.yawDeg))
            }
        }
        for (h in hostages) {
            if (h.alive && !h.rescued) {
                blips.add(RadarBlip(h.x, h.z, null, isPlayer = false, isHostage = true))
            }
        }
        mapData.rescueZone?.let { rz ->
            blips.add(
                RadarBlip(
                    (rz.minX + rz.maxX) * 0.5f,
                    (rz.minZ + rz.maxZ) * 0.5f,
                    Team.COUNTER_TERRORIST,
                    isPlayer = false,
                    isRescueZone = true
                )
            )
        }

        val rows = combatants.map {
            ScoreboardRow(it.id, it.name, it.team, it.kills, it.deaths, it.money, it.alive, it.isPlayer)
        }.sortedWith(compareByDescending<ScoreboardRow> { it.kills }.thenBy { it.deaths })

        val speed = sqrt(player.vx * player.vx + player.vz * player.vz)
        val rawSpread = activeW.type.baseSpread + (speed / 5.4f) * activeW.type.moveSpreadPenalty + player.recoilSpreadBonus
        val spread = if (player.scopeLevel > 0) {
            rawSpread * (if (activeW.type.hasScope) 0.40f else 0.70f)
        } else {
            rawSpread
        }

        val followedName = if (!player.alive && spectatorMode == SpectatorMode.FOLLOW_TARGET) {
            combatants.firstOrNull { it.id == spectatorTargetId && it.alive }?.name
        } else null

        return HudSnapshot(
            map = setup.map,
            mode = setup.mode,
            roundPhase = roundPhase,
            roundNumber = roundNumber,
            maxRounds = setup.maxRounds,
            ctScore = ctScore,
            tScore = tScore,
            phaseTimeLeftSec = phaseTimerSec.toInt().coerceAtLeast(0),
            buyTimeLeftSec = buyTimeLeftSec.toInt().coerceAtLeast(0),
            inBuyZone = canPlayerBuy(),
            playerTeam = player.team,
            playerAlive = player.alive,
            health = player.health,
            armor = player.armor,
            hasHelmet = player.hasHelmet,
            money = player.money,
            activeSlot = player.activeSlot,
            activeWeapon = activeW.type,
            clipAmmo = activeW.clipAmmo,
            reserveAmmo = activeW.reserveAmmo,
            isReloading = player.reloadTimerSec > 0f,
            reloadProgress = if (activeW.type.reloadTimeSec > 0f && player.reloadTimerSec > 0f) {
                (1f - player.reloadTimerSec / activeW.type.reloadTimeSec).coerceIn(0f, 1f)
            } else 0f,
            silenced = activeW.silenced,
            scopeLevel = player.scopeLevel,
            hasPrimary = player.primaryWeapon != null,
            primaryType = player.primaryWeapon?.type,
            hasSecondary = player.secondaryWeapon != null,
            secondaryType = player.secondaryWeapon?.type,
            hasGrenade = player.hasAnyGrenade(),
            heCount = player.heGrenadeCount,
            smokeCount = player.smokeGrenadeCount,
            activeGrenadeType = player.grenadeWeapon?.type,
            crosshairSpread = spread,
            aimingAtEnemy = aimingAtEnemy,
            autoAimLockEnabled = !isLanMultiplayer && hudConfig.autoAimLock,
            lockedTargetName = if (!isLanMultiplayer && player.alive && roundPhase == RoundPhase.LIVE) lockedTargetName else null,
            lockedTargetDistance = lockedTargetDistance,
            hitMarkerAlpha = (hitMarkerTimer / 0.18f).coerceIn(0f, 1f),
            hitMarkerHeadshot = hitMarkerHeadshot,
            damageFlashAlpha = (player.hurtFlashTimer / 0.25f).coerceIn(0f, 1f),
            nearHostagePrompt = nearHostage,
            nearPickupWeaponName = nearPickupWeaponName,
            hostagesFollowing = hostages.count { it.followingPlayerId == player.id && it.alive && !it.rescued },
            hostagesRescued = hostages.count { it.rescued },
            totalHostages = hostages.size,
            ctAliveCount = combatants.count { it.team == Team.COUNTER_TERRORIST && it.alive },
            tAliveCount = combatants.count { it.team == Team.TERRORIST && it.alive },
            bannerTitle = bannerTitle,
            bannerSubtitle = bannerSubtitle,
            killFeed = killFeed.toList(),
            radarBlips = blips,
            playerYawDeg = if (player.alive) player.yawDeg else spectatorCamYawDeg,
            playerX = if (player.alive) player.x else spectatorCamX,
            playerZ = if (player.alive) player.z else spectatorCamZ,
            worldMinX = mapData.worldMinX,
            worldMaxX = mapData.worldMaxX,
            worldMinZ = mapData.worldMinZ,
            worldMaxZ = mapData.worldMaxZ,
            scoreboard = rows,
            fps = currentFps,
            respawnTimeLeftSec = player.respawnTimerSec.toInt().coerceAtLeast(0),
            fragLimit = setup.fragLimit,
            spectatorMode = spectatorMode,
            spectatorTargetName = followedName,
            isLanMultiplayer = isLanMultiplayer,
            isLanHost = isLanHost,
            lanRoleLabel = lanRoleLabel,
            currentZoneName = computeItalyZoneName()
        )
    }
}
