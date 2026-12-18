import Foundation

enum RoundPhase: Int, CaseIterable {
    case freezeTime = 0
    case live = 1
    case roundEnd = 2
    case matchEnd = 3
}

enum SpectatorMode: Int {
    case freeRoam = 0
    case followTarget = 1
}

enum HitZone: Int {
    case head = 0
    case chest = 1
    case legs = 2

    var multiplier: Float {
        switch self {
        case .head: return 4.0
        case .chest: return 1.0
        case .legs: return 0.75
        }
    }

    var label: String {
        switch self {
        case .head: return "HEADSHOT"
        case .chest: return "BODY"
        case .legs: return "LEGS"
        }
    }
}

enum PickupKind: Int, CaseIterable {
    case weapon = 0
    case medkit = 1
    case armor = 2
}

struct RemoteHumanInput {
    var moveX: Float = 0
    var moveY: Float = 0
    var yawDeg: Float = 0
    var pitchDeg: Float = 0
    var fireHeld: Bool = false
    var jumpQueued: Bool = false
    var crouchToggled: Bool = false
}

enum LanActionType: Int, CaseIterable {
    case buyWeapon = 0
    case buyKevlar = 1
    case buyAmmo = 2
    case autoBuy = 3
    case rebuy = 4
    case reload = 5
    case toggleScopeSilencer = 6
    case switchSlot = 7
    case selectGrenade = 8
    case useAction = 9
    case switchTeam = 10
    case restartMatch = 11
    case fireTap = 12
    case dropWeapon = 13
    case toggleSilencer = 14
}

struct LanActionEvent {
    let type: LanActionType
    let arg0: Int
    init(type: LanActionType, arg0: Int = 0) {
        self.type = type
        self.arg0 = arg0
    }
}

struct LanFxEvent {
    let kind: Int // 0=tracer, 1=particles, 2=sound
    let x1: Float
    let y1: Float
    let z1: Float
    let x2: Float
    let y2: Float
    let z2: Float
    let arg0: Int
    let arg1: Int
    let volume: Float
}

struct HostCombatantSnapshot {
    let id: Int
    let name: String
    let team: Team
    let archetype: CosplayArchetype
    let isRemoteHuman: Bool
    let x: Float
    let y: Float
    let z: Float
    let vx: Float
    let vy: Float
    let vz: Float
    let yawDeg: Float
    let pitchDeg: Float
    let bodyYawDeg: Float
    let onGround: Bool
    let crouching: Bool
    let crouchBlend: Float
    let moveBlend: Float
    let aimBlend: Float
    let walkCycle: Float
    let alive: Bool
    let health: Int
    let armor: Int
    let hasHelmet: Bool
    let money: Int
    let kills: Int
    let deaths: Int
    let primaryType: WeaponType?
    let primaryClip: Int
    let primaryReserve: Int
    let primarySilenced: Bool
    let secondaryType: WeaponType?
    let secondaryClip: Int
    let secondaryReserve: Int
    let secondarySilenced: Bool
    let activeSlot: WeaponSlot
    let preferredGrenadeType: WeaponType
    let heCount: Int
    let smokeCount: Int
    let scopeLevel: Int
    let shootStanceTimer: Float
    let muzzleFlashTimer: Float
    let hurtFlashTimer: Float
    let deathCorpseTimerSec: Float
    let deathElapsedSec: Float
    let deathFallBackward: Bool
    let deathSideRollDeg: Float
    let reloadTimerSec: Float
    let respawnTimerSec: Float
}

struct HostHostageSnapshot {
    let id: Int
    let x: Float
    let y: Float
    let z: Float
    let yawDeg: Float
    let followingPlayerId: Int?
    let rescued: Bool
    let alive: Bool
    let walkCycle: Float
}

struct HostPickupSnapshot {
    let id: Int
    let cooldownSec: Float
    var isDropped: Bool = false
    var x: Float = 0
    var y: Float = 0
    var z: Float = 0
    var kind: PickupKind = .medkit
    var weaponType: WeaponType? = nil
    var yawDeg: Float = 0
    var clipAmmo: Int = 0
    var reserveAmmo: Int = 0
    var silenced: Bool = false
}

struct HostGrenadeSnapshot {
    let id: Int
    let ownerId: Int
    let ownerTeam: Team
    let type: WeaponType
    let x: Float
    let y: Float
    let z: Float
    let vx: Float
    let vy: Float
    let vz: Float
    let fuseSec: Float
}

struct HostSmokeSnapshot {
    let id: Int
    let x: Float
    let y: Float
    let z: Float
    let radius: Float
    let lifeSec: Float
    let maxLifeSec: Float
}

struct HostSnapshotData {
    let roundNumber: Int
    let ctScore: Int
    let tScore: Int
    let roundPhase: RoundPhase
    let phaseTimerSec: Float
    let buyTimeLeftSec: Float
    let bannerTitle: String
    let bannerSubtitle: String
    let combatants: [HostCombatantSnapshot]
    let hostages: [HostHostageSnapshot]
    let pickups: [HostPickupSnapshot]
    let grenades: [HostGrenadeSnapshot]
    let smokes: [HostSmokeSnapshot]
    let killFeed: [KillFeedEntry]
    let fxEvents: [LanFxEvent]
}

final class Combatant {
    let id: Int
    let name: String
    let isPlayer: Bool
    var team: Team
    var archetype: CosplayArchetype

    var x: Float = 0
    var y: Float = 0
    var z: Float = 0
    var vx: Float = 0
    var vy: Float = 0
    var vz: Float = 0
    var yawDeg: Float = 0
    var pitchDeg: Float = 0
    var onGround: Bool = true
    var crouching: Bool = false

    var health: Int = 100
    var armor: Int = 0
    var hasHelmet: Bool = false
    var alive: Bool = true
    var money: Int = 800
    var kills: Int = 0
    var deaths: Int = 0

    var primaryWeapon: WeaponInstance? = nil
    var secondaryWeapon: WeaponInstance? = WeaponInstance(type: .glock18)
    var knifeWeapon: WeaponInstance = WeaponInstance(type: .knife)
    var grenadeWeapon: WeaponInstance? = nil
    var heGrenadeCount: Int = 0
    var smokeGrenadeCount: Int = 0
    var preferredGrenadeType: WeaponType = .heGrenade
    var activeSlot: WeaponSlot = .secondary

    var isRemoteHuman: Bool = false
    var fireCooldownSec: Float = 0
    var reloadTimerSec: Float = 0
    var recoilPitchOffset: Float = 0
    var recoilSpreadBonus: Float = 0
    var scopeLevel: Int = 0
    var muzzleFlashTimer: Float = 0
    var hurtFlashTimer: Float = 0
    var shootStanceTimer: Float = 0
    var walkCycle: Float = 0
    var moveBlend: Float = 0
    var aimBlend: Float = 0
    var crouchBlend: Float = 0
    var bodyYawDeg: Float = 0
    var visualY: Float = 0
    var strafeLeanDeg: Float = 0
    var idlePhase: Float = Float.random(in: 0...(2 * .pi))
    var deathCorpseTimerSec: Float = 0
    var deathElapsedSec: Float = 0
    var deathFallBackward: Bool = true
    var deathSideRollDeg: Float = 0
    var respawnTimerSec: Float = 0
    var spawnProtectSec: Float = 0

    // Bot AI state
    var targetWaypointId: Int = -1
    var reactionTimerSec: Float = 0
    var botBurstRemaining: Int = 0
    var botStrafeDir: Float = 1
    var botStrafeTimer: Float = 0
    var botCrouchTimerSec: Float = 0
    var botPathRefreshTimer: Float = 0

    init(id: Int, name: String, isPlayer: Bool, team: Team, archetype: CosplayArchetype) {
        self.id = id
        self.name = name
        self.isPlayer = isPlayer
        self.team = team
        self.archetype = archetype
    }

    func hasAnyGrenade() -> Bool { heGrenadeCount > 0 || smokeGrenadeCount > 0 }

    func syncGrenadeSlot() {
        let chosen: WeaponType?
        if preferredGrenadeType == .heGrenade && heGrenadeCount > 0 {
            chosen = .heGrenade
        } else if preferredGrenadeType == .smokeGrenade && smokeGrenadeCount > 0 {
            chosen = .smokeGrenade
        } else if heGrenadeCount > 0 {
            chosen = .heGrenade
        } else if smokeGrenadeCount > 0 {
            chosen = .smokeGrenade
        } else {
            chosen = nil
        }
        if let chosen {
            preferredGrenadeType = chosen
            if grenadeWeapon?.type != chosen {
                grenadeWeapon = WeaponInstance(type: chosen)
            }
        } else {
            grenadeWeapon = nil
        }
    }

    func activeWeapon() -> WeaponInstance {
        switch activeSlot {
        case .primary: return primaryWeapon ?? secondaryWeapon ?? knifeWeapon
        case .secondary: return secondaryWeapon ?? knifeWeapon
        case .grenade: return grenadeWeapon ?? secondaryWeapon ?? knifeWeapon
        case .knife: return knifeWeapon
        }
    }

    func eyeHeight() -> Float { crouching ? 1.12 : 1.70 }
    func bodyHeight() -> Float { crouching ? 1.28 : 1.90 }
}

final class HostageEntity {
    let id: Int
    var x: Float
    var y: Float
    var z: Float
    var yawDeg: Float
    var followingPlayerId: Int? = nil
    var rescued: Bool = false
    var alive: Bool = true
    var walkCycle: Float = 0

    init(id: Int, x: Float, y: Float, z: Float, yawDeg: Float) {
        self.id = id; self.x = x; self.y = y; self.z = z; self.yawDeg = yawDeg
    }
}

final class ChickenEntity {
    let id: Int
    var x: Float
    var y: Float
    var z: Float
    var yawDeg: Float
    var targetX: Float
    var targetZ: Float
    var walkCycle: Float = 0
    var pauseSec: Float = 0
    var peckPhase: Float = 0

    init(id: Int, x: Float, y: Float, z: Float, yawDeg: Float, targetX: Float, targetZ: Float) {
        self.id = id; self.x = x; self.y = y; self.z = z; self.yawDeg = yawDeg
        self.targetX = targetX; self.targetZ = targetZ
    }
}

final class PickupEntity {
    let id: Int
    let x: Float
    let y: Float
    let z: Float
    let kind: PickupKind
    let weaponType: WeaponType?
    var cooldownSec: Float = 0
    let isDropped: Bool
    var clipAmmo: Int
    var reserveAmmo: Int
    var silenced: Bool
    var yawDeg: Float
    var expireSec: Float = 0
    var dropperLockId: Int = -1
    var dropperLockSec: Float = 0

    init(
        id: Int, x: Float, y: Float, z: Float,
        kind: PickupKind, weaponType: WeaponType? = nil,
        isDropped: Bool = false,
        clipAmmo: Int? = nil, reserveAmmo: Int? = nil,
        silenced: Bool? = nil, yawDeg: Float = 0
    ) {
        self.id = id; self.x = x; self.y = y; self.z = z
        self.kind = kind; self.weaponType = weaponType; self.isDropped = isDropped
        self.clipAmmo = clipAmmo ?? (weaponType?.spec.clipSize ?? 0)
        self.reserveAmmo = reserveAmmo ?? (weaponType?.spec.maxReserve ?? 0)
        self.silenced = silenced ?? (weaponType == .usp45 || weaponType == .m4a1 || weaponType == .tmp)
        self.yawDeg = yawDeg
    }
}

final class GrenadeEntity {
    let id: Int
    let ownerId: Int
    let ownerTeam: Team
    let type: WeaponType
    var x: Float
    var y: Float
    var z: Float
    var vx: Float
    var vy: Float
    var vz: Float
    var fuseSec: Float

    init(id: Int, ownerId: Int, ownerTeam: Team, type: WeaponType, x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float, fuseSec: Float = 1.65) {
        self.id = id; self.ownerId = ownerId; self.ownerTeam = ownerTeam; self.type = type
        self.x = x; self.y = y; self.z = z; self.vx = vx; self.vy = vy; self.vz = vz; self.fuseSec = fuseSec
    }
}

final class SmokeCloudEntity {
    let id: Int
    let x: Float
    let y: Float
    let z: Float
    var radius: Float
    var lifeSec: Float
    let maxLifeSec: Float

    init(id: Int, x: Float, y: Float, z: Float, radius: Float = 4.6, lifeSec: Float = 15.0, maxLifeSec: Float = 15.0) {
        self.id = id; self.x = x; self.y = y; self.z = z
        self.radius = radius; self.lifeSec = lifeSec; self.maxLifeSec = maxLifeSec
    }
}

struct BulletTracer: Identifiable {
    let id = UUID()
    let startX: Float
    let startY: Float
    let startZ: Float
    let endX: Float
    let endY: Float
    let endZ: Float
    var lifeSec: Float
    let maxLifeSec: Float = 0.085
    let isTeamBlue: Bool
}

struct HitParticle: Identifiable {
    let id = UUID()
    var x: Float
    var y: Float
    var z: Float
    var vx: Float
    var vy: Float
    var vz: Float
    var lifeSec: Float
    let maxLifeSec: Float
    let size: Float
    let r: Float
    let g: Float
    let b: Float
}

struct KillFeedEntry: Identifiable {
    let id: Int64
    let killerName: String
    let killerTeam: Team
    let victimName: String
    let victimTeam: Team
    let weaponCode: String
    let isHeadshot: Bool
    let timestampMs: Int64
}

struct RadarBlip: Identifiable {
    let id = UUID()
    let x: Float
    let z: Float
    let team: Team?
    let isPlayer: Bool
    var isHostage: Bool = false
    var isRescueZone: Bool = false
    var yawDeg: Float = 0
}

struct ScoreboardRow: Identifiable {
    let id: Int
    let name: String
    let team: Team
    let kills: Int
    let deaths: Int
    let money: Int
    let alive: Bool
    let isPlayer: Bool
}

struct HudSnapshot {
    var map: GameMap = .csItaly
    var mode: GameMode = .classicRescue
    var roundPhase: RoundPhase = .freezeTime
    var roundNumber: Int = 1
    var maxRounds: Int = 15
    var ctScore: Int = 0
    var tScore: Int = 0
    var phaseTimeLeftSec: Int = 5
    var buyTimeLeftSec: Int = 45
    var inBuyZone: Bool = true
    var playerTeam: Team = .counterTerrorist
    var playerAlive: Bool = true
    var health: Int = 100
    var armor: Int = 0
    var hasHelmet: Bool = false
    var money: Int = 800
    var activeSlot: WeaponSlot = .secondary
    var activeWeapon: WeaponType = .glock18
    var clipAmmo: Int = 20
    var reserveAmmo: Int = 120
    var isReloading: Bool = false
    var reloadProgress: Float = 0
    var silenced: Bool = false
    var scopeLevel: Int = 0
    var hasPrimary: Bool = false
    var primaryType: WeaponType? = nil
    var hasSecondary: Bool = true
    var secondaryType: WeaponType? = .glock18
    var hasGrenade: Bool = false
    var heCount: Int = 0
    var smokeCount: Int = 0
    var activeGrenadeType: WeaponType? = nil
    var crosshairSpread: Float = 0.015
    var aimingAtEnemy: Bool = false
    var autoAimLockEnabled: Bool = true
    var lockedTargetName: String? = nil
    var lockedTargetDistance: Float = 0
    var hitMarkerAlpha: Float = 0
    var hitMarkerHeadshot: Bool = false
    var damageFlashAlpha: Float = 0
    var nearHostagePrompt: Bool = false
    var nearPickupWeaponName: String? = nil
    var hostagesFollowing: Int = 0
    var hostagesRescued: Int = 0
    var totalHostages: Int = 3
    var ctAliveCount: Int = 0
    var tAliveCount: Int = 0
    var bannerTitle: String = ""
    var bannerSubtitle: String = ""
    var killFeed: [KillFeedEntry] = []
    var radarBlips: [RadarBlip] = []
    var playerYawDeg: Float = 0
    var playerX: Float = 0
    var playerZ: Float = 0
    var worldMinX: Float = -28
    var worldMaxX: Float = 28
    var worldMinZ: Float = -32
    var worldMaxZ: Float = 32
    var scoreboard: [ScoreboardRow] = []
    var respawnTimeLeftSec: Int = 0
    var fragLimit: Int = 30
    var spectatorMode: SpectatorMode = .freeRoam
    var spectatorTargetName: String? = nil
    var isLanMultiplayer: Bool = false
    var isLanHost: Bool = false
    var lanRoleLabel: String = ""
    var currentZoneName: String = ""
    var fps: Int = 60
}
