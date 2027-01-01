import Foundation
import Combine

final class GameEngine: ObservableObject {
    let setup: MatchSetupConfig
    let soundEngine: RetroSoundEngine
    let isClientMirror: Bool
    let isLanMultiplayer: Bool
    let isLanHost: Bool
    let lanRoleLabel: String
    let mapData: GameMapData

    var onClientAction: ((LanActionEvent) -> Void)?

    var combatants: [Combatant] = []
    var player: Combatant
    var hostages: [HostageEntity] = []
    var chickens: [ChickenEntity] = []
    var pickups: [PickupEntity] = []
    var grenades: [GrenadeEntity] = []
    var smokeClouds: [SmokeCloudEntity] = []
    var tracers: [BulletTracer] = []
    var particles: [HitParticle] = []
    var killFeed: [KillFeedEntry] = []

    var roundPhase: RoundPhase = .freezeTime
    var roundNumber: Int = 1
    var ctScore: Int = 0
    var tScore: Int = 0
    var phaseTimerSec: Float = 4.0
    var buyTimeLeftSec: Float = 45.0
    var bannerTitle: String = ""
    var bannerSubtitle: String = ""
    var bannerTimerSec: Float = 0

    // Input state
    var moveInputX: Float = 0
    var moveInputY: Float = 0
    var fireHeld: Bool = false
    var autoAimLockEnabled: Bool = true
    var hitMarkerAlpha: Float = 0
    var hitMarkerHeadshot: Bool = false
    var damageFlashAlpha: Float = 0
    var paused: Bool = false

    var spectatorMode: SpectatorMode = .followTarget
    var spectatorTargetId: Int? = nil
    var spectatorCamX: Float = 0
    var spectatorCamY: Float = 6
    var spectatorCamZ: Float = 0
    var spectatorCamYawDeg: Float = 0
    var spectatorCamPitchDeg: Float = 15
    var spectatorVerticalMove: Float = 0

    private var jumpQueued = false
    private var footstepTimer: Float = 0
    private var nextEntityId: Int = 100
    private var nextKillId: Int64 = 1
    private var pendingLanFx: [LanFxEvent] = []
    private var remoteInputs: [Int: RemoteHumanInput] = [:]
    private var lastAutoBuyWeapon: WeaponType? = nil

    init(
        setup: MatchSetupConfig,
        soundEngine: RetroSoundEngine,
        isClientMirror: Bool = false,
        localPlayerIdOverride: Int? = nil,
        customCombatants: [Combatant]? = nil,
        isLanMultiplayer: Bool = false,
        isLanHost: Bool = false,
        lanRoleLabel: String = "",
        preloadedObjMesh: ObjMapMesh? = nil
    ) {
        self.setup = setup
        self.soundEngine = soundEngine
        self.isClientMirror = isClientMirror
        self.isLanMultiplayer = isLanMultiplayer
        self.isLanHost = isLanHost
        self.lanRoleLabel = lanRoleLabel
        self.mapData = MapBuilderFactory.build(map: setup.map, objMesh: preloadedObjMesh)

        let localId = localPlayerIdOverride ?? 1
        if let customCombatants, !customCombatants.isEmpty {
            self.combatants = customCombatants
        } else {
            let pArch: CosplayArchetype = setup.playerTeam == .counterTerrorist ? .ctSwatCaptain : .tCrimsonIdol
            self.combatants.append(Combatant(id: localId, name: "Bạn", isPlayer: true, team: setup.playerTeam, archetype: pArch))
        }

        // Add bots when not pure mirror
        if !isClientMirror {
            var nextId = (combatants.map(\.id).max() ?? 1) + 1
            let existingT = combatants.filter { $0.team == .terrorist }.count
            let existingCT = combatants.filter { $0.team == .counterTerrorist }.count
            let tNeeded = max(0, setup.terroristBots - (setup.playerTeam == .terrorist && customCombatants == nil ? 0 : max(0, existingT - 1)))
            let ctNeeded = max(0, setup.ctBots - (setup.playerTeam == .counterTerrorist && customCombatants == nil ? 0 : max(0, existingCT - 1)))

            let tNames = ["Phoenix", "Viper", "Krieg", "Guerilla", "Balkan", "Cobra"]
            let ctNames = ["SEAL-6", "GSG-9", "SAS-Alpha", "GIGN", "Ranger", "Ghost"]
            let tArchs: [CosplayArchetype] = [.tCrimsonIdol, .tNeonKitty, .tVelvetRebel]
            let ctArchs: [CosplayArchetype] = [.ctSwatCaptain, .ctCyberEnforcer, .ctTacticalAce]

            for i in 0..<tNeeded {
                let bot = Combatant(id: nextId, name: tNames[i % tNames.count], isPlayer: false, team: .terrorist, archetype: tArchs[i % tArchs.count])
                bot.money = setup.startingMoney
                combatants.append(bot)
                nextId += 1
            }
            for i in 0..<ctNeeded {
                let bot = Combatant(id: nextId, name: ctNames[i % ctNames.count], isPlayer: false, team: .counterTerrorist, archetype: ctArchs[i % ctArchs.count])
                bot.money = setup.startingMoney
                combatants.append(bot)
                nextId += 1
            }
        }

        self.player = combatants.first(where: { $0.id == localId }) ?? combatants[0]
        for c in combatants { c.money = setup.startingMoney }

        if setup.map == .csItaly {
            chickens = [
                ChickenEntity(id: 1, x: 7.5, y: 2.08, z: 8.5, yawDeg: 40, targetX: 10.5, targetZ: 10.0),
                ChickenEntity(id: 2, x: 9.5, y: 2.08, z: 10.5, yawDeg: 180, targetX: 6.5, targetZ: 7.5),
                ChickenEntity(id: 3, x: 6.5, y: 2.08, z: 6.0, yawDeg: 290, targetX: 9.0, targetZ: 11.0)
            ]
        }

        resetRound(isFirstRound: true)
    }

    // MARK: - Controls

    func addLookDelta(dxDeg: Float, dyDeg: Float) {
        if paused { return }
        if !player.alive && spectatorMode == .freeRoam {
            spectatorCamYawDeg = (spectatorCamYawDeg + dxDeg).truncatingRemainder(dividingBy: 360)
            spectatorCamPitchDeg = min(max(spectatorCamPitchDeg + dyDeg, -82), 82)
            return
        }
        player.yawDeg = (player.yawDeg + dxDeg).truncatingRemainder(dividingBy: 360)
        player.pitchDeg = min(max(player.pitchDeg + dyDeg, -82), 82)
    }

    func setSpectatorFreeRoam() {
        spectatorMode = .freeRoam
        spectatorTargetId = nil
    }

    func cycleSpectatorTarget() {
        let aliveOthers = combatants.filter { $0.alive && $0.id != player.id }
        guard !aliveOthers.isEmpty else {
            spectatorMode = .freeRoam
            spectatorTargetId = nil
            return
        }
        spectatorMode = .followTarget
        if let cur = spectatorTargetId, let idx = aliveOthers.firstIndex(where: { $0.id == cur }) {
            spectatorTargetId = aliveOthers[(idx + 1) % aliveOthers.count].id
        } else {
            let teammates = aliveOthers.filter { $0.team == player.team }
            spectatorTargetId = (teammates.first ?? aliveOthers.first)?.id
        }
    }

    func currentSpectatorTarget() -> Combatant? {
        guard !player.alive, spectatorMode == .followTarget else { return nil }
        if let tid = spectatorTargetId, let found = combatants.first(where: { $0.id == tid && $0.alive }) {
            return found
        }
        let aliveOthers = combatants.filter { $0.alive && $0.id != player.id }
        let fallback = aliveOthers.first(where: { $0.team == player.team }) ?? aliveOthers.first
        spectatorTargetId = fallback?.id
        return fallback
    }

    func queueJump() {
        jumpQueued = true
    }

    func toggleCrouch() {
        player.crouching.toggle()
    }

    func triggerFireTap() {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .fireTap))
            return
        }
        fireCombatantShot(player)
    }

    func reloadPlayer() {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .reload))
            return
        }
        startReload(for: player, playSound: true)
    }

    func toggleScopeOrSilencer() {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .toggleScopeSilencer))
            return
        }
        toggleScopeOrSilencerFor(player, playSound: true)
    }

    func toggleSilencerOnly() {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .toggleSilencer))
            return
        }
        let inst = player.activeWeapon()
        if inst.type.spec.hasSilencer {
            inst.silenced.toggle()
            soundEngine.play(.reload, volume: 0.5)
        }
    }

    func switchSlot(_ slot: WeaponSlot) {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .switchSlot, arg0: slot.rawValue))
            return
        }
        switchWeaponSlotFor(player, slot: slot, playSound: true)
    }

    func cycleWeaponSlot() {
        let order: [WeaponSlot] = [.primary, .secondary, .knife, .grenade]
        guard let idx = order.firstIndex(of: player.activeSlot) else { return }
        for offset in 1...order.count {
            let candidate = order[(idx + offset) % order.count]
            switch candidate {
            case .primary where player.primaryWeapon != nil: switchSlot(.primary); return
            case .secondary where player.secondaryWeapon != nil: switchSlot(.secondary); return
            case .knife: switchSlot(.knife); return
            case .grenade where player.hasAnyGrenade(): switchSlot(.grenade); return
            default: continue
            }
        }
    }

    func selectGrenade(_ type: WeaponType) {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .selectGrenade, arg0: type.rawValue))
            return
        }
        selectGrenadeTypeFor(player, type: type, playSound: true)
    }

    func triggerUseAction() {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .useAction))
            return
        }
        triggerUseActionFor(player)
    }

    func dropActiveWeapon() {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .dropWeapon))
            return
        }
        dropActiveWeaponFor(player)
    }

    func buyWeapon(_ type: WeaponType) {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .buyWeapon, arg0: type.rawValue))
            return
        }
        buyWeaponFor(player, type: type)
    }

    func buyKevlar(withHelmet: Bool) {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .buyKevlar, arg0: withHelmet ? 1 : 0))
            return
        }
        buyKevlarFor(player, withHelmet: withHelmet)
    }

    func buyAmmo(primary: Bool) {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .buyAmmo, arg0: primary ? 1 : 0))
            return
        }
        buyAmmoFor(player, primary: primary)
    }

    func autoBuy() {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .autoBuy))
            return
        }
        autoBuyForCombatant(player)
    }

    func isPlayerInBuyZone() -> Bool {
        if setup.mode == .deathmatch { return true }
        return mapData.buyZones.contains {
            ($0.team == nil || $0.team == player.team) && $0.contains(x: player.x, y: player.y, z: player.z)
        }
    }

    func restartMatch() {
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .restartMatch))
            return
        }
        roundNumber = 1
        ctScore = 0
        tScore = 0
        killFeed.removeAll()
        tracers.removeAll()
        particles.removeAll()
        for c in combatants {
            c.kills = 0
            c.deaths = 0
            c.money = setup.startingMoney
            c.primaryWeapon = nil
            c.heGrenadeCount = 0
            c.smokeGrenadeCount = 0
            c.armor = 0
            c.hasHelmet = false
            c.alive = true
        }
        resetRound(isFirstRound: true)
    }

    func switchPlayerTeam(_ newTeam: Team) {
        guard player.team != newTeam else { return }
        if isClientMirror {
            onClientAction?(LanActionEvent(type: .switchTeam, arg0: newTeam.rawValue))
            return
        }
        player.team = newTeam
        player.archetype = newTeam == .counterTerrorist ? .ctSwatCaptain : .tCrimsonIdol
        player.primaryWeapon = nil
        player.secondaryWeapon = WeaponInstance(type: newTeam == .counterTerrorist ? .usp45 : .glock18)
        player.activeSlot = .secondary
        player.heGrenadeCount = 0
        player.smokeGrenadeCount = 0
        player.scopeLevel = 0
        respawnCombatant(player)
        player.visualY = player.y
    }

    // MARK: - Main Simulation Tick

    func step(dt rawDt: Float) {
        if paused { return }
        let dt = min(max(rawDt, 0.001), 0.05)

        if hitMarkerAlpha > 0 { hitMarkerAlpha = max(0, hitMarkerAlpha - dt * 3.2) }
        if damageFlashAlpha > 0 { damageFlashAlpha = max(0, damageFlashAlpha - dt * 2.4) }
        if bannerTimerSec > 0 {
            bannerTimerSec -= dt
            if bannerTimerSec <= 0 { bannerTitle = ""; bannerSubtitle = "" }
        }
        tracers.removeAll { $0.lifeSec <= 0 }
        for i in tracers.indices { tracers[i].lifeSec -= dt }
        particles.removeAll { $0.lifeSec <= 0 }
        for i in particles.indices {
            particles[i].lifeSec -= dt
            particles[i].vy -= 14.0 * dt
            particles[i].x += particles[i].vx * dt
            particles[i].y += particles[i].vy * dt
            particles[i].z += particles[i].vz * dt
        }

        if !player.alive {
            updateSpectatorCamera(dt: dt)
        }

        if isClientMirror {
            for c in combatants {
                c.visualY += (c.y - c.visualY) * min(1, dt * 18.0)
            }
            updateChickens(dt: dt)
            return
        }

        // Phase timers
        if setup.mode == .classicRescue {
            phaseTimerSec -= dt
            if buyTimeLeftSec > 0 { buyTimeLeftSec = max(0, buyTimeLeftSec - dt) }
            switch roundPhase {
            case .freezeTime:
                if phaseTimerSec <= 0 {
                    roundPhase = .live
                    phaseTimerSec = Float(setup.roundTimeSec)
                    soundEngine.play(.roundStart, volume: 0.75)
                    emitSoundFx(x: player.x, y: player.y, z: player.z, sfx: .roundStart, volume: 0.75)
                    bannerTitle = "GO! GO! GO!"
                    bannerSubtitle = "Vòng \(roundNumber)"
                    bannerTimerSec = 2.0
                }
            case .live:
                checkRoundConditions()
            case .roundEnd:
                if phaseTimerSec <= 0 {
                    if ctScore + tScore >= setup.maxRounds {
                        roundPhase = .matchEnd
                        bannerTitle = ctScore >= tScore ? "CT THẮNG CHUNG CUỘC!" : "TERRORIST THẮNG!"
                        bannerSubtitle = "Tỉ số \(ctScore) - \(tScore)"
                        bannerTimerSec = 6.0
                    } else {
                        roundNumber += 1
                        resetRound(isFirstRound: false)
                    }
                }
            case .matchEnd:
                break
            }
        } else {
            // Deathmatch respawn
            for c in combatants where !c.alive {
                c.respawnTimerSec -= dt
                if c.respawnTimerSec <= 0 {
                    respawnCombatant(c)
                }
            }
        }

        // Combatants update
        for c in combatants {
            if c.muzzleFlashTimer > 0 { c.muzzleFlashTimer = max(0, c.muzzleFlashTimer - dt) }
            if c.hurtFlashTimer > 0 { c.hurtFlashTimer = max(0, c.hurtFlashTimer - dt) }
            if c.shootStanceTimer > 0 { c.shootStanceTimer = max(0, c.shootStanceTimer - dt) }
            if c.spawnProtectSec > 0 { c.spawnProtectSec = max(0, c.spawnProtectSec - dt) }
            if c.fireCooldownSec > 0 { c.fireCooldownSec = max(0, c.fireCooldownSec - dt) }
            c.recoilPitchOffset = max(0, c.recoilPitchOffset - dt * 12.0)
            c.recoilSpreadBonus = max(0, c.recoilSpreadBonus - dt * 0.14)

            if !c.alive {
                c.deathElapsedSec += dt
                continue
            }

            if c.reloadTimerSec > 0 {
                c.reloadTimerSec -= dt
                if c.reloadTimerSec <= 0 {
                    finishReload(for: c)
                }
            }

            c.crouchBlend += ((c.crouching ? 1.0 : 0.0) - c.crouchBlend) * min(1, dt * 12)
            let targetAim: Float = (c.shootStanceTimer > 0 || c.scopeLevel > 0) ? 1.0 : 0.0
            c.aimBlend += (targetAim - c.aimBlend) * min(1, dt * 10.0)
            let speedHoriz = sqrt(c.vx * c.vx + c.vz * c.vz)
            c.moveBlend = min(1, speedHoriz / 5.2)
            if speedHoriz > 0.35 && c.onGround {
                c.walkCycle += speedHoriz * dt * 2.1
            }
            let yawRadLean = c.bodyYawDeg * .pi / 180.0
            let sideSpeed = c.vx * cos(yawRadLean) + c.vz * sin(yawRadLean)
            let targetLean = min(max(sideSpeed * 1.4, -7.0), 7.0)
            c.strafeLeanDeg += (targetLean - c.strafeLeanDeg) * min(1, dt * 10.0)

            if roundPhase == .freezeTime {
                c.vx = 0; c.vz = 0
                c.visualY += (c.y - c.visualY) * min(1, dt * 18.0)
                continue
            }

            if c.isPlayer {
                updatePlayerMovement(dt: dt)
                if fireHeld && c.activeWeapon().type.spec.automatic {
                    fireCombatantShot(c)
                }
            } else if c.isRemoteHuman {
                updateRemoteHuman(c, dt: dt)
            } else {
                updateBotAI(c, dt: dt)
            }
            c.visualY += (c.y - c.visualY) * min(1, dt * 18.0)
        }

        updateHostages(dt: dt)
        updatePickups(dt: dt)
        updateGrenades(dt: dt)
        updateSmokeClouds(dt: dt)
        updateChickens(dt: dt)
    }

    private func updateSpectatorCamera(dt: Float) {
        if spectatorMode == .followTarget, let target = currentSpectatorTarget() {
            spectatorCamX = target.x
            spectatorCamY = target.visualY + target.eyeHeight()
            spectatorCamZ = target.z
            spectatorCamYawDeg = target.yawDeg
            spectatorCamPitchDeg = target.pitchDeg
            return
        }
        spectatorMode = .freeRoam
        let yr = spectatorCamYawDeg * .pi / 180.0
        let pr = spectatorCamPitchDeg * .pi / 180.0
        let fwdX = sin(yr) * cos(pr)
        let fwdY = -sin(pr)
        let fwdZ = -cos(yr) * cos(pr)
        let rightX = cos(yr)
        let rightZ = sin(yr)
        let flySpeed: Float = 11.5
        spectatorCamX += (fwdX * moveInputY + rightX * moveInputX) * flySpeed * dt
        spectatorCamY += (fwdY * moveInputY + spectatorVerticalMove) * flySpeed * dt
        spectatorCamZ += (fwdZ * moveInputY + rightZ * moveInputX) * flySpeed * dt
        spectatorCamX = min(max(spectatorCamX, mapData.worldMinX - 4), mapData.worldMaxX + 4)
        spectatorCamY = min(max(spectatorCamY, 1.0), 38.0)
        spectatorCamZ = min(max(spectatorCamZ, mapData.worldMinZ - 4), mapData.worldMaxZ + 4)
    }

    private func updatePlayerMovement(dt: Float) {
        let weaponMult = player.activeWeapon().type.spec.moveSpeedMult
        let crouchMult: Float = player.crouching ? 0.52 : 1.0
        let baseSpeed: Float = 5.6 * weaponMult * crouchMult
        let yawRad = player.yawDeg * .pi / 180.0
        let fwdX = sin(yawRad), fwdZ = -cos(yawRad)
        let rightX = cos(yawRad), rightZ = sin(yawRad)

        let wishVx = (fwdX * moveInputY + rightX * moveInputX) * baseSpeed
        let wishVz = (fwdZ * moveInputY + rightZ * moveInputX) * baseSpeed
        let jump = jumpQueued
        jumpQueued = false

        PhysicsAndRaycast.moveAndCollide(entity: player, wishVx: wishVx, wishVz: wishVz, jumpPressed: jump, dt: dt, map: mapData)
        player.bodyYawDeg = player.yawDeg

        if player.onGround && (abs(moveInputX) > 0.2 || abs(moveInputY) > 0.2) && !player.crouching {
            footstepTimer -= dt
            if footstepTimer <= 0 {
                footstepTimer = 0.36
                soundEngine.play(.footstep, volume: 0.42)
            }
        }
    }

    private func updateRemoteHuman(_ c: Combatant, dt: Float) {
        var inp = remoteInputs[c.id] ?? RemoteHumanInput()
        c.yawDeg = inp.yawDeg
        c.pitchDeg = min(max(inp.pitchDeg, -82), 82)
        c.crouching = inp.crouchToggled
        c.bodyYawDeg = c.yawDeg

        let speed: Float = 5.6 * c.activeWeapon().type.spec.moveSpeedMult * (c.crouching ? 0.52 : 1.0)
        let yawRad = c.yawDeg * .pi / 180.0
        let wishVx = (sin(yawRad) * inp.moveY + cos(yawRad) * inp.moveX) * speed
        let wishVz = (-cos(yawRad) * inp.moveY + sin(yawRad) * inp.moveX) * speed
        PhysicsAndRaycast.moveAndCollide(entity: c, wishVx: wishVx, wishVz: wishVz, jumpPressed: inp.jumpQueued, dt: dt, map: mapData)
        inp.jumpQueued = false
        remoteInputs[c.id] = inp

        if inp.fireHeld && c.activeWeapon().type.spec.automatic {
            fireCombatantShot(c)
        }
    }

    private func updateBotAI(_ bot: Combatant, dt: Float) {
        // Find closest visible enemy
        var visibleEnemy: Combatant? = nil
        var bestDist: Float = 45.0
        for other in combatants where other.alive && other.team != bot.team {
            let dx = other.x - bot.x, dy = other.y - bot.y, dz = other.z - bot.z
            let d = sqrt(dx * dx + dy * dy + dz * dz)
            if d < bestDist && PhysicsAndRaycast.hasLineOfSight(
                x1: bot.x, y1: bot.y + bot.eyeHeight(), z1: bot.z,
                x2: other.x, y2: other.y + other.eyeHeight(), z2: other.z,
                map: mapData
            ) {
                bestDist = d
                visibleEnemy = other
            }
        }

        if let enemy = visibleEnemy {
            let dx = enemy.x - bot.x
            let dz = enemy.z - bot.z
            let dy = (enemy.y + enemy.eyeHeight() * 0.88) - (bot.y + bot.eyeHeight())
            let horiz = max(0.01, sqrt(dx * dx + dz * dz))
            let targetYaw = atan2(dx, -dz) * 180.0 / .pi
            let targetPitch = -atan2(dy, horiz) * 180.0 / .pi
            bot.yawDeg = targetYaw
            bot.bodyYawDeg = targetYaw
            bot.pitchDeg = min(max(targetPitch, -65), 65)

            bot.botStrafeTimer -= dt
            if bot.botStrafeTimer <= 0 {
                bot.botStrafeDir = Bool.random() ? 1 : -1
                bot.botStrafeTimer = Float.random(in: 0.7...1.5)
            }
            let strafeSpeed: Float = (bestDist < 9 ? 2.4 : 3.2) * setup.difficulty.moveSpeedFactor * bot.botStrafeDir
            let yawRad = bot.yawDeg * .pi / 180.0
            PhysicsAndRaycast.moveAndCollide(entity: bot, wishVx: cos(yawRad) * strafeSpeed, wishVz: sin(yawRad) * strafeSpeed, jumpPressed: false, dt: dt, map: mapData)

            bot.reactionTimerSec -= dt
            if bot.reactionTimerSec <= 0 {
                fireCombatantShot(bot)
                bot.reactionTimerSec = setup.difficulty.reactionTimeSec * 0.5
            }
        } else {
            bot.reactionTimerSec = setup.difficulty.reactionTimeSec
            // Waypoint patrol
            if !mapData.waypoints.isEmpty {
                if bot.targetWaypointId < 0 || bot.targetWaypointId >= mapData.waypoints.count {
                    bot.targetWaypointId = nearestWaypoint(to: bot)?.id ?? 0
                }
                let wp = mapData.waypoints[bot.targetWaypointId]
                let dx = wp.x - bot.x, dz = wp.z - bot.z
                let dist = sqrt(dx * dx + dz * dz)
                if dist < 1.3 {
                    if let next = wp.neighbors.randomElement() {
                        bot.targetWaypointId = next
                    }
                } else {
                    let yaw = atan2(dx, -dz) * 180.0 / .pi
                    bot.yawDeg = yaw
                    bot.bodyYawDeg = yaw
                    bot.pitchDeg = 0
                    let spd: Float = 4.6 * setup.difficulty.moveSpeedFactor
                    PhysicsAndRaycast.moveAndCollide(entity: bot, wishVx: (dx / dist) * spd, wishVz: (dz / dist) * spd, jumpPressed: false, dt: dt, map: mapData)
                }
            }
        }
    }

    private func nearestWaypoint(to c: Combatant) -> Waypoint? {
        mapData.waypoints.min {
            let d1 = ($0.x - c.x) * ($0.x - c.x) + ($0.y - c.y) * ($0.y - c.y) + ($0.z - c.z) * ($0.z - c.z)
            let d2 = ($1.x - c.x) * ($1.x - c.x) + ($1.y - c.y) * ($1.y - c.y) + ($1.z - c.z) * ($1.z - c.z)
            return d1 < d2
        }
    }

    // MARK: - Combat & Weapons

    func fireCombatantShot(_ shooter: Combatant) {
        guard shooter.alive, roundPhase != .freezeTime, shooter.fireCooldownSec <= 0, shooter.reloadTimerSec <= 0 else { return }
        let inst = shooter.activeWeapon()
        let spec = inst.type.spec

        if inst.type == .heGrenade || inst.type == .smokeGrenade {
            throwGrenade(from: shooter, type: inst.type)
            return
        }

        if spec.slot != .knife && inst.clipAmmo <= 0 {
            if shooter.isPlayer { soundEngine.play(.dryFire, volume: 0.7) }
            startReload(for: shooter, playSound: shooter.isPlayer)
            return
        }

        if spec.slot != .knife {
            inst.clipAmmo -= 1
        }
        shooter.fireCooldownSec = 60.0 / max(1, spec.fireRateRpm)
        shooter.shootStanceTimer = 0.25
        shooter.muzzleFlashTimer = 0.08
        shooter.recoilPitchOffset = min(8.0, shooter.recoilPitchOffset + spec.recoilKick * 0.45)
        shooter.recoilSpreadBonus = min(0.08, shooter.recoilSpreadBonus + spec.recoilKick * 0.005)

        if shooter.isPlayer || !isLanMultiplayer {
            soundEngine.playWeaponShot(inst.type, silenced: inst.silenced, volume: shooter.isPlayer ? 0.92 : 0.45)
        }
        emitWeaponShotFx(x: shooter.x, y: shooter.y + shooter.eyeHeight(), z: shooter.z, weapon: inst.type, silenced: inst.silenced)

        let ox = shooter.x
        let oy = shooter.y + shooter.eyeHeight()
        let oz = shooter.z

        // Apply optional soft auto-aim assist for local mobile touch player
        var effectiveYaw = shooter.yawDeg
        var effectivePitch = shooter.pitchDeg
        if shooter.isPlayer && autoAimLockEnabled && spec.slot != .knife {
            if let lock = findAutoAimCandidateDetail(for: shooter) {
                effectiveYaw = lock.yaw
                effectivePitch = lock.pitch
            }
        }

        let maxRange: Float = spec.slot == .knife ? 2.2 : 120.0
        for _ in 0..<spec.pellets {
            var spread = spec.baseSpread + shooter.recoilSpreadBonus + (shooter.moveBlend * spec.moveSpreadPenalty)
            if inst.type == .awp && shooter.scopeLevel == 0 { spread += 0.055 }
            if !shooter.isPlayer { spread += setup.difficulty.aimInaccuracyDeg * .pi / 180.0 }
            let sy = effectiveYaw + Float.random(in: -spread...spread) * 57.3
            let sp = effectivePitch + Float.random(in: -spread...spread) * 57.3
            let yr = sy * .pi / 180.0
            let pr = sp * .pi / 180.0
            let dx = sin(yr) * cos(pr)
            let dy = -sin(pr)
            let dz = -cos(yr) * cos(pr)

            let worldHit = PhysicsAndRaycast.raycastWorld(ox: ox, oy: oy, oz: oz, dx: dx, dy: dy, dz: dz, maxDist: maxRange, map: mapData)
            let worldDist = worldHit?.distance ?? maxRange
            let cHit = PhysicsAndRaycast.raycastCombatants(ox: ox, oy: oy, oz: oz, dx: dx, dy: dy, dz: dz, maxDist: worldDist, ignoreId: shooter.id, ignoreTeam: shooter.team, combatants: combatants)

            let endX: Float, endY: Float, endZ: Float
            if let ch = cHit {
                endX = ch.hitX; endY = ch.hitY; endZ = ch.hitZ
                spawnHitParticles(x: endX, y: endY, z: endZ, isBlood: true, count: spec.pellets > 1 ? 2 : 5)
                applyDamage(attacker: shooter, victim: ch.combatant, baseDmg: Float(spec.damage), armorPen: spec.armorPenetration, zone: ch.zone, weaponCode: spec.shortCode, killReward: spec.killReward)
            } else if let wh = worldHit {
                if spec.pellets == 1 || Int.random(in: 0..<3) == 0 {
                    spawnHitParticles(x: wh.hitX, y: wh.hitY, z: wh.hitZ, isBlood: false, count: spec.pellets > 1 ? 2 : 4)
                }
                let maxPen = inst.type.wallPenetrationMaxThickness
                if maxPen > 0, let exit = PhysicsAndRaycast.findPenetrationExit(entry: wh, dx: dx, dy: dy, dz: dz, maxThickness: maxPen, map: mapData) {
                    let remaining = max(1.0, maxRange - wh.distance - exit.thickness - 0.05)
                    spawnHitParticles(x: exit.exitX, y: exit.exitY, z: exit.exitZ, isBlood: false, count: 3)
                    let postWorldHit = PhysicsAndRaycast.raycastWorld(ox: exit.exitX, oy: exit.exitY, oz: exit.exitZ, dx: dx, dy: dy, dz: dz, maxDist: remaining, map: mapData)
                    let postMaxDist = postWorldHit?.distance ?? remaining
                    if let postChar = PhysicsAndRaycast.raycastCombatants(ox: exit.exitX, oy: exit.exitY, oz: exit.exitZ, dx: dx, dy: dy, dz: dz, maxDist: postMaxDist, ignoreId: shooter.id, ignoreTeam: shooter.team, combatants: combatants) {
                        endX = postChar.hitX; endY = postChar.hitY; endZ = postChar.hitZ
                        let penDmg = max(1.0, Float(spec.damage) * inst.type.wallPenetrationDamageMult)
                        spawnHitParticles(x: endX, y: endY, z: endZ, isBlood: true, count: 5)
                        applyDamage(attacker: shooter, victim: postChar.combatant, baseDmg: penDmg, armorPen: spec.armorPenetration * 0.9, zone: postChar.zone, weaponCode: spec.shortCode, killReward: spec.killReward)
                    } else if let pwh = postWorldHit {
                        endX = pwh.hitX; endY = pwh.hitY; endZ = pwh.hitZ
                        spawnHitParticles(x: endX, y: endY, z: endZ, isBlood: false, count: 3)
                    } else {
                        endX = exit.exitX + dx * 45.0; endY = exit.exitY + dy * 45.0; endZ = exit.exitZ + dz * 45.0
                    }
                } else {
                    endX = wh.hitX; endY = wh.hitY; endZ = wh.hitZ
                }
            } else {
                endX = ox + dx * maxRange; endY = oy + dy * maxRange; endZ = oz + dz * maxRange
            }

            if spec.slot != .knife {
                let startX = ox + cos(yr) * 0.16
                let startZ = oz + sin(yr) * 0.16
                tracers.append(BulletTracer(startX: startX, startY: oy - 0.10, startZ: startZ, endX: endX, endY: endY, endZ: endZ, lifeSec: 0.085, isTeamBlue: shooter.team == .counterTerrorist))
                emitTracerFx(x1: startX, y1: oy - 0.10, z1: startZ, x2: endX, y2: endY, z2: endZ, isTeamBlue: shooter.team == .counterTerrorist)
            }
        }
    }

    private func spawnHitParticles(x: Float, y: Float, z: Float, isBlood: Bool, count: Int) {
        for _ in 0..<count {
            let p = HitParticle(
                x: x, y: y, z: z,
                vx: Float.random(in: -2.4...2.4),
                vy: Float.random(in: 0.6...3.4),
                vz: Float.random(in: -2.4...2.4),
                lifeSec: Float.random(in: 0.16...0.34),
                maxLifeSec: 0.34,
                size: isBlood ? Float.random(in: 0.032...0.055) : Float.random(in: 0.025...0.045),
                r: isBlood ? 0.78 : 0.96,
                g: isBlood ? 0.08 : 0.78,
                b: isBlood ? 0.10 : 0.42
            )
            particles.append(p)
        }
        if particles.count > 90 {
            particles.removeFirst(particles.count - 90)
        }
    }

    private func findAutoAimCandidateDetail(for shooter: Combatant) -> (yaw: Float, pitch: Float, name: String, dist: Float)? {
        let oy = shooter.y + shooter.eyeHeight()
        let yawRad = shooter.yawDeg * .pi / 180.0
        let pitchRad = shooter.pitchDeg * .pi / 180.0
        let fx = sin(yawRad) * cos(pitchRad)
        let fy = -sin(pitchRad)
        let fz = -cos(yawRad) * cos(pitchRad)

        var bestDot: Float = 0.965 // ~15 deg cone
        var bestResult: (yaw: Float, pitch: Float, name: String, dist: Float)? = nil
        for enemy in combatants where enemy.alive && enemy.team != shooter.team {
            let tx = enemy.x - shooter.x
            let ty = (enemy.y + enemy.eyeHeight() * 0.85) - oy
            let tz = enemy.z - shooter.z
            let d = sqrt(tx * tx + ty * ty + tz * tz)
            if d > 55 || d < 0.5 { continue }
            let dot = (tx * fx + ty * fy + tz * fz) / d
            if dot > bestDot && PhysicsAndRaycast.hasLineOfSight(x1: shooter.x, y1: oy, z1: shooter.z, x2: enemy.x, y2: enemy.y + enemy.eyeHeight() * 0.85, z2: enemy.z, map: mapData) {
                bestDot = dot
                let horiz = max(0.01, sqrt(tx * tx + tz * tz))
                bestResult = (atan2(tx, -tz) * 180.0 / .pi, -atan2(ty, horiz) * 180.0 / .pi, enemy.name, d)
            }
        }
        return bestResult
    }

    private func applyDamage(attacker: Combatant?, victim: Combatant, baseDmg: Float, armorPen: Float, zone: HitZone, weaponCode: String, killReward: Int) {
        guard victim.alive, victim.spawnProtectSec <= 0 else { return }
        var dmg = baseDmg * zone.multiplier
        if victim.armor > 0 && !(zone == .head && !victim.hasHelmet) {
            let absorbed = dmg * (1.0 - armorPen) * 0.5
            victim.armor = max(0, victim.armor - Int(absorbed * 0.5))
            dmg -= absorbed
        }
        let finalDmg = max(1, Int(dmg))
        victim.health -= finalDmg
        victim.hurtFlashTimer = 0.22

        if victim.isPlayer {
            damageFlashAlpha = min(0.85, damageFlashAlpha + 0.45)
        }
        if let att = attacker, att.isPlayer {
            hitMarkerAlpha = 1.0
            hitMarkerHeadshot = (zone == .head)
            soundEngine.play(zone == .head ? .headshot : .hitBody, volume: 0.75)
        }

        if victim.health <= 0 {
            victim.health = 0
            victim.alive = false
            victim.deaths += 1
            victim.deathElapsedSec = 0
            victim.deathCorpseTimerSec = 10.0
            victim.deathFallBackward = Bool.random()
            victim.deathSideRollDeg = Float.random(in: -22...22)
            if setup.mode == .deathmatch { victim.respawnTimerSec = 3.0 }
            if victim.isPlayer {
                spectatorCamX = victim.x
                spectatorCamY = victim.y + 2.4
                spectatorCamZ = victim.z
                spectatorCamYawDeg = victim.yawDeg
                spectatorCamPitchDeg = 18
                spectatorMode = .followTarget
                spectatorTargetId = nil
                _ = currentSpectatorTarget()
            }

            if let att = attacker, att.id != victim.id {
                att.kills += 1
                att.money = min(16000, att.money + killReward)
                killFeed.insert(KillFeedEntry(
                    id: nextKillId,
                    killerName: att.name, killerTeam: att.team,
                    victimName: victim.name, victimTeam: victim.team,
                    weaponCode: weaponCode, isHeadshot: zone == .head,
                    timestampMs: Int64(Date().timeIntervalSince1970 * 1000)
                ), at: 0)
                nextKillId += 1
                if killFeed.count > 6 { killFeed.removeLast() }
            }
            dropWeaponOnDeath(victim)
        }
    }

    private func throwGrenade(from c: Combatant, type: WeaponType) {
        if type == .heGrenade { c.heGrenadeCount = max(0, c.heGrenadeCount - 1) }
        else { c.smokeGrenadeCount = max(0, c.smokeGrenadeCount - 1) }
        c.syncGrenadeSlot()
        if !c.hasAnyGrenade() { c.activeSlot = c.primaryWeapon != nil ? .primary : .secondary }

        let yr = c.yawDeg * .pi / 180.0
        let pr = c.pitchDeg * .pi / 180.0
        let spd: Float = 22.0
        let vx = sin(yr) * cos(pr) * spd
        let vy = -sin(pr) * spd + 4.8
        let vz = -cos(yr) * cos(pr) * spd
        let fuse: Float = (type == .smokeGrenade) ? 1.80 : 1.95
        grenades.append(GrenadeEntity(id: nextEntityId, ownerId: c.id, ownerTeam: c.team, type: type, x: c.x, y: c.y + c.eyeHeight() - 0.1, z: c.z, vx: vx, vy: vy, vz: vz, fuseSec: fuse))
        nextEntityId += 1
    }

    private func updateGrenades(dt: Float) {
        var remaining: [GrenadeEntity] = []
        for g in grenades {
            g.fuseSec -= dt
            g.vy -= PhysicsAndRaycast.gravity * dt
            let nx = g.x + g.vx * dt
            let ny = g.y + g.vy * dt
            let nz = g.z + g.vz * dt
            let floorY = PhysicsAndRaycast.findFloorBelow(x: nx, y: ny + 0.3, z: nz, radius: 0.15, map: mapData)
            if ny <= floorY + 0.08 {
                g.y = floorY + 0.08
                g.vy = abs(g.vy) * 0.42
                g.vx *= 0.68
                g.vz *= 0.68
                if g.vy > 1.2 { soundEngine.play(.grenadeBounce, volume: 0.5) }
            } else {
                g.x = nx; g.y = ny; g.z = nz
            }

            if g.fuseSec <= 0 {
                if g.type == .heGrenade {
                    soundEngine.play(.explosion, volume: 0.95)
                    emitSoundFx(x: g.x, y: g.y, z: g.z, sfx: .explosion, volume: 0.95)
                    let owner = combatants.first(where: { $0.id == g.ownerId })
                    for c in combatants where c.alive {
                        let d = sqrt((c.x - g.x)*(c.x - g.x) + (c.y - g.y)*(c.y - g.y) + (c.z - g.z)*(c.z - g.z))
                        if d < 7.5 {
                            let dmg = max(8, 95 * (1.0 - d / 7.5))
                            applyDamage(attacker: owner, victim: c, baseDmg: dmg, armorPen: 0.65, zone: .chest, weaponCode: "HE", killReward: 300)
                        }
                    }
                } else {
                    soundEngine.play(.smokeHiss, volume: 0.75)
                    emitSoundFx(x: g.x, y: g.y, z: g.z, sfx: .smokeHiss, volume: 0.75)
                    smokeClouds.append(SmokeCloudEntity(id: nextEntityId, x: g.x, y: g.y, z: g.z))
                    nextEntityId += 1
                }
            } else {
                remaining.append(g)
            }
        }
        grenades = remaining
    }

    private func updateSmokeClouds(dt: Float) {
        smokeClouds.removeAll { $0.lifeSec <= 0 }
        for s in smokeClouds { s.lifeSec -= dt }
    }

    private func updateHostages(dt: Float) {
        guard !hostages.isEmpty else { return }
        for h in hostages where h.alive && !h.rescued {
            if let fid = h.followingPlayerId, let leader = combatants.first(where: { $0.id == fid && $0.alive }) {
                let dx = leader.x - h.x, dz = leader.z - h.z
                let d = sqrt(dx * dx + dz * dz)
                if d > 2.2 {
                    let spd: Float = min(4.8, d * 2.1)
                    h.x += (dx / d) * spd * dt
                    h.z += (dz / d) * spd * dt
                    h.y = PhysicsAndRaycast.findFloorBelow(x: h.x, y: h.y + 0.6, z: h.z, radius: 0.25, map: mapData)
                    h.yawDeg = atan2(dx, -dz) * 180.0 / .pi
                    h.walkCycle += spd * dt * 2.0
                }
                if let rz = mapData.rescueZone, rz.contains(x: h.x, y: h.y, z: h.z) {
                    h.rescued = true
                    h.followingPlayerId = nil
                    leader.money = min(16000, leader.money + 1000)
                    soundEngine.play(.hostageRescue, volume: 0.85)
                    emitSoundFx(x: h.x, y: h.y, z: h.z, sfx: .hostageRescue, volume: 0.85)
                }
            }
        }
    }

    private func updatePickups(dt: Float) {
        for p in pickups {
            if p.cooldownSec > 0 { p.cooldownSec = max(0, p.cooldownSec - dt) }
            if p.dropperLockSec > 0 { p.dropperLockSec = max(0, p.dropperLockSec - dt) }
            guard p.cooldownSec <= 0 else { continue }
            for c in combatants where c.alive {
                if p.dropperLockId == c.id && p.dropperLockSec > 0 { continue }
                let d = sqrt((c.x - p.x)*(c.x - p.x) + (c.y - p.y)*(c.y - p.y) + (c.z - p.z)*(c.z - p.z))
                if d < 1.15 {
                    var picked = false
                    switch p.kind {
                    case .medkit where c.health < 100:
                        c.health = min(100, c.health + 45)
                        picked = true
                    case .armor where c.armor < 100:
                        c.armor = 100; c.hasHelmet = true
                        picked = true
                    case .weapon:
                        if let wt = p.weaponType {
                            if wt.spec.slot == .primary && c.primaryWeapon == nil {
                                c.primaryWeapon = WeaponInstance(type: wt, clipAmmo: p.clipAmmo, reserveAmmo: p.reserveAmmo, silenced: p.silenced)
                                c.activeSlot = .primary
                                picked = true
                            } else if wt.spec.slot == .secondary && c.secondaryWeapon == nil {
                                c.secondaryWeapon = WeaponInstance(type: wt, clipAmmo: p.clipAmmo, reserveAmmo: p.reserveAmmo, silenced: p.silenced)
                                picked = true
                            }
                        }
                    default: break
                    }
                    if picked {
                        if c.isPlayer { soundEngine.play(.buyItem, volume: 0.7) }
                        if p.isDropped {
                            pickups.removeAll { $0.id == p.id }
                        } else {
                            p.cooldownSec = 14.0
                        }
                        break
                    }
                }
            }
        }
    }

    private func updateChickens(dt: Float) {
        for ch in chickens {
            if ch.pauseSec > 0 {
                ch.pauseSec -= dt
                ch.peckPhase += dt * 4.5
                continue
            }
            let dx = ch.targetX - ch.x, dz = ch.targetZ - ch.z
            let d = sqrt(dx * dx + dz * dz)
            if d < 0.3 {
                ch.pauseSec = Float.random(in: 0.8...2.5)
                ch.targetX = Float.random(in: 4.5...12.0)
                ch.targetZ = Float.random(in: 3.5...13.5)
            } else {
                let spd: Float = 1.15
                ch.x += (dx / d) * spd * dt
                ch.z += (dz / d) * spd * dt
                ch.yawDeg = atan2(dx, -dz) * 180.0 / .pi
                ch.walkCycle += spd * dt * 6.0
            }
        }
    }

    private func checkRoundConditions() {
        let ctAlive = combatants.filter { $0.team == .counterTerrorist && $0.alive }.count
        let tAlive = combatants.filter { $0.team == .terrorist && $0.alive }.count
        let allRescued = !hostages.isEmpty && hostages.allSatisfy { $0.rescued }

        if allRescued || tAlive == 0 {
            ctScore += 1
            endRound(winner: .counterTerrorist, subtitle: allRescued ? "Đã giải cứu toàn bộ con tin!" : "Đã tiêu diệt toàn bộ Terrorist")
        } else if ctAlive == 0 {
            tScore += 1
            endRound(winner: .terrorist, subtitle: "Đã tiêu diệt toàn bộ Đặc Nhiệm")
        } else if phaseTimerSec <= 0 {
            tScore += 1
            endRound(winner: .terrorist, subtitle: "Hết giờ giải cứu con tin")
        }
    }

    private func endRound(winner: Team, subtitle: String) {
        roundPhase = .roundEnd
        phaseTimerSec = 4.2
        bannerTitle = winner == .counterTerrorist ? "COUNTER-TERRORISTS WIN!" : "TERRORISTS WIN!"
        bannerSubtitle = subtitle
        bannerTimerSec = 4.0
        soundEngine.play(.roundWin, volume: 0.85)
        emitSoundFx(x: player.x, y: player.y, z: player.z, sfx: .roundWin, volume: 0.85)
        for c in combatants {
            let bonus = (c.team == winner) ? 3250 : 1400
            c.money = min(16000, c.money + bonus)
        }
    }

    private func resetRound(isFirstRound: Bool) {
        roundPhase = setup.mode == .classicRescue ? .freezeTime : .live
        phaseTimerSec = setup.mode == .classicRescue ? 4.0 : 0
        buyTimeLeftSec = 45.0
        grenades.removeAll()
        smokeClouds.removeAll()

        let ctSpawns = mapData.spawns.filter { $0.team == .counterTerrorist || $0.team == nil }
        let tSpawns = mapData.spawns.filter { $0.team == .terrorist || $0.team == nil }
        var ctIdx = 0, tIdx = 0

        for c in combatants {
            let sp: SpawnPoint
            if c.team == .counterTerrorist {
                sp = ctSpawns[ctIdx % max(1, ctSpawns.count)]
                ctIdx += 1
            } else {
                sp = tSpawns[tIdx % max(1, tSpawns.count)]
                tIdx += 1
            }
            c.x = sp.x; c.y = sp.y; c.visualY = sp.y; c.z = sp.z; c.yawDeg = sp.yawDeg; c.bodyYawDeg = sp.yawDeg; c.pitchDeg = 0
            c.vx = 0; c.vy = 0; c.vz = 0; c.onGround = true; c.crouching = false
            c.aimBlend = 0; c.strafeLeanDeg = 0
            c.health = 100; c.alive = true; c.reloadTimerSec = 0; c.scopeLevel = 0
            if isFirstRound || !c.alive {
                c.secondaryWeapon = WeaponInstance(type: c.team == .counterTerrorist ? .usp45 : .glock18)
                if !c.isPlayer && !c.isRemoteHuman {
                    autoBuyForCombatant(c)
                }
            }
            c.activeSlot = c.primaryWeapon != nil ? .primary : .secondary
        }

        hostages = mapData.hostages.map { HostageEntity(id: $0.id, x: $0.x, y: $0.y, z: $0.z, yawDeg: $0.yawDeg) }
        pickups = mapData.pickups.map { PickupEntity(id: $0.id, x: $0.x, y: $0.y, z: $0.z, kind: $0.kind, weaponType: $0.weaponType) }
    }

    private func respawnCombatant(_ c: Combatant) {
        let pool = mapData.spawns.filter { $0.team == nil || $0.team == c.team }
        let sp = pool.randomElement() ?? mapData.spawns[0]
        c.x = sp.x; c.y = sp.y; c.visualY = sp.y; c.z = sp.z; c.yawDeg = sp.yawDeg; c.bodyYawDeg = sp.yawDeg; c.pitchDeg = 0
        c.vx = 0; c.vy = 0; c.vz = 0; c.aimBlend = 0; c.strafeLeanDeg = 0; c.health = 100; c.alive = true; c.spawnProtectSec = 1.5
        if !c.isPlayer && !c.isRemoteHuman { autoBuyForCombatant(c) }
    }

    // MARK: - Actions & Economy

    private func startReload(for c: Combatant, playSound: Bool) {
        let inst = c.activeWeapon()
        guard inst.type.spec.slot != .knife, inst.type.spec.slot != .grenade, c.reloadTimerSec <= 0 else { return }
        guard inst.clipAmmo < inst.type.spec.clipSize, inst.reserveAmmo > 0 else { return }
        c.reloadTimerSec = inst.type.spec.reloadTimeSec
        c.scopeLevel = 0
        if playSound { soundEngine.play(.reload, volume: 0.75) }
    }

    private func finishReload(for c: Combatant) {
        let inst = c.activeWeapon()
        let need = inst.type.spec.clipSize - inst.clipAmmo
        let take = min(need, inst.reserveAmmo)
        inst.clipAmmo += take
        inst.reserveAmmo -= take
    }

    private func toggleScopeOrSilencerFor(_ c: Combatant, playSound: Bool) {
        let inst = c.activeWeapon()
        if inst.type.spec.hasScope {
            c.scopeLevel = (c.scopeLevel + 1) % 3
            if playSound { soundEngine.play(.buyItem, volume: 0.4) }
        } else if inst.type.spec.hasSilencer {
            inst.silenced.toggle()
            if playSound { soundEngine.play(.reload, volume: 0.5) }
        }
    }

    private func switchWeaponSlotFor(_ c: Combatant, slot: WeaponSlot, playSound: Bool) {
        c.reloadTimerSec = 0
        c.scopeLevel = 0
        c.activeSlot = slot
        if playSound { soundEngine.play(.buyItem, volume: 0.35) }
    }

    private func selectGrenadeTypeFor(_ c: Combatant, type: WeaponType, playSound: Bool) {
        c.preferredGrenadeType = type
        c.syncGrenadeSlot()
        if c.hasAnyGrenade() { c.activeSlot = .grenade }
        if playSound { soundEngine.play(.buyItem, volume: 0.35) }
    }

    private func triggerUseActionFor(_ c: Combatant) {
        for h in hostages where h.alive && !h.rescued {
            let d = sqrt((h.x - c.x)*(h.x - c.x) + (h.y - c.y)*(h.y - c.y) + (h.z - c.z)*(h.z - c.z))
            if d < 2.6 && c.team == .counterTerrorist {
                h.followingPlayerId = (h.followingPlayerId == c.id) ? nil : c.id
                soundEngine.play(.hostageRescue, volume: 0.65)
                return
            }
        }
        // Swap / pick up nearby dropped or map weapon
        if let p = nearestWeaponPickup(for: c) {
            guard let wt = p.weaponType else { return }
            if wt.spec.slot == .primary {
                if let old = c.primaryWeapon {
                    let drop = PickupEntity(id: nextEntityId, x: c.x, y: c.y + 0.35, z: c.z, kind: .weapon, weaponType: old.type, isDropped: true, clipAmmo: old.clipAmmo, reserveAmmo: old.reserveAmmo, silenced: old.silenced, yawDeg: c.yawDeg)
                    drop.dropperLockId = c.id
                    drop.dropperLockSec = 1.0
                    nextEntityId += 1
                    pickups.append(drop)
                }
                c.primaryWeapon = WeaponInstance(type: wt, clipAmmo: p.clipAmmo, reserveAmmo: p.reserveAmmo, silenced: p.silenced)
                c.activeSlot = .primary
            } else if wt.spec.slot == .secondary {
                if let old = c.secondaryWeapon {
                    let drop = PickupEntity(id: nextEntityId, x: c.x, y: c.y + 0.35, z: c.z, kind: .weapon, weaponType: old.type, isDropped: true, clipAmmo: old.clipAmmo, reserveAmmo: old.reserveAmmo, silenced: old.silenced, yawDeg: c.yawDeg)
                    drop.dropperLockId = c.id
                    drop.dropperLockSec = 1.0
                    nextEntityId += 1
                    pickups.append(drop)
                }
                c.secondaryWeapon = WeaponInstance(type: wt, clipAmmo: p.clipAmmo, reserveAmmo: p.reserveAmmo, silenced: p.silenced)
                c.activeSlot = .secondary
            }
            if c.isPlayer { soundEngine.play(.buyItem, volume: 0.7) }
            if p.isDropped {
                pickups.removeAll { $0.id == p.id }
            } else {
                p.cooldownSec = 14.0
            }
        }
    }

    private func nearestWeaponPickup(for c: Combatant) -> PickupEntity? {
        pickups.filter { p in
            guard p.kind == .weapon, p.weaponType != nil, p.cooldownSec <= 0 else { return false }
            let dx = p.x - c.x, dy = p.y - c.y, dz = p.z - c.z
            return sqrt(dx * dx + dy * dy + dz * dz) < 2.4
        }.min { a, b in
            let da = (a.x - c.x)*(a.x - c.x) + (a.z - c.z)*(a.z - c.z)
            let db = (b.x - c.x)*(b.x - c.x) + (b.z - c.z)*(b.z - c.z)
            return da < db
        }
    }

    private func dropActiveWeaponFor(_ c: Combatant) {
        guard c.activeSlot == .primary || c.activeSlot == .secondary else { return }
        let inst = c.activeWeapon()
        let drop = PickupEntity(id: nextEntityId, x: c.x, y: c.y + 0.35, z: c.z, kind: .weapon, weaponType: inst.type, isDropped: true, clipAmmo: inst.clipAmmo, reserveAmmo: inst.reserveAmmo, silenced: inst.silenced, yawDeg: c.yawDeg)
        drop.dropperLockId = c.id
        drop.dropperLockSec = 1.2
        nextEntityId += 1
        pickups.append(drop)
        if c.activeSlot == .primary { c.primaryWeapon = nil } else { c.secondaryWeapon = nil }
        c.activeSlot = c.secondaryWeapon != nil ? .secondary : .knife
    }

    private func dropWeaponOnDeath(_ c: Combatant) {
        if let prim = c.primaryWeapon {
            pickups.append(PickupEntity(id: nextEntityId, x: c.x, y: c.y + 0.25, z: c.z, kind: .weapon, weaponType: prim.type, isDropped: true, clipAmmo: prim.clipAmmo, reserveAmmo: prim.reserveAmmo, silenced: prim.silenced))
            nextEntityId += 1
        }
    }

    private func buyWeaponFor(_ c: Combatant, type: WeaponType) {
        guard setup.mode == .deathmatch || buyTimeLeftSec > 0 else { return }
        guard type.isAvailableFor(team: c.team, isDeathmatch: setup.mode == .deathmatch) else { return }
        guard c.money >= type.spec.price else { return }

        if type == .heGrenade {
            if c.heGrenadeCount < 2 {
                c.money -= type.spec.price
                c.heGrenadeCount += 1
                c.preferredGrenadeType = .heGrenade
                c.syncGrenadeSlot()
                if c.isPlayer { soundEngine.play(.buyItem, volume: 0.75) }
            }
            return
        }
        if type == .smokeGrenade {
            if c.smokeGrenadeCount < 1 {
                c.money -= type.spec.price
                c.smokeGrenadeCount += 1
                c.preferredGrenadeType = .smokeGrenade
                c.syncGrenadeSlot()
                if c.isPlayer { soundEngine.play(.buyItem, volume: 0.75) }
            }
            return
        }

        c.money -= type.spec.price
        if type.spec.slot == .primary {
            c.primaryWeapon = WeaponInstance(type: type)
            c.activeSlot = .primary
        } else if type.spec.slot == .secondary {
            c.secondaryWeapon = WeaponInstance(type: type)
            c.activeSlot = .secondary
        }
        if c.isPlayer {
            lastAutoBuyWeapon = type
            soundEngine.play(.buyItem, volume: 0.75)
        }
    }

    private func buyKevlarFor(_ c: Combatant, withHelmet: Bool) {
        let price = withHelmet ? 1000 : 650
        guard c.money >= price else { return }
        c.money -= price
        c.armor = 100
        if withHelmet { c.hasHelmet = true }
        if c.isPlayer { soundEngine.play(.buyItem, volume: 0.75) }
    }

    private func buyAmmoFor(_ c: Combatant, primary: Bool) {
        guard let inst = primary ? c.primaryWeapon : c.secondaryWeapon else { return }
        let spec = inst.type.spec
        guard inst.reserveAmmo < spec.maxReserve, c.money >= spec.ammoPrice else { return }
        c.money -= spec.ammoPrice
        inst.reserveAmmo = min(spec.maxReserve, inst.reserveAmmo + spec.ammoPerBuy)
        if c.isPlayer { soundEngine.play(.buyItem, volume: 0.7) }
    }

    private func autoBuyForCombatant(_ c: Combatant) {
        let preferredPrimary: [WeaponType] = c.team == .counterTerrorist ? [.m4a1, .famas, .mp5Navy] : [.ak47, .galil, .mp5Navy]
        for w in preferredPrimary where c.money >= w.spec.price {
            buyWeaponFor(c, type: w)
            break
        }
        if c.money >= 1000 { buyKevlarFor(c, withHelmet: true) }
    }

    // MARK: - LAN Host / Client Sync

    func applyRemoteInput(playerId: Int, input: RemoteHumanInput) {
        remoteInputs[playerId] = input
    }

    func applyRemoteAction(playerId: Int, action: LanActionEvent) {
        guard let actor = combatants.first(where: { $0.id == playerId }) else { return }
        switch action.type {
        case .buyWeapon: if let w = WeaponType(rawValue: action.arg0) { buyWeaponFor(actor, type: w) }
        case .buyKevlar: buyKevlarFor(actor, withHelmet: action.arg0 == 1)
        case .buyAmmo: buyAmmoFor(actor, primary: action.arg0 == 1)
        case .autoBuy, .rebuy: autoBuyForCombatant(actor)
        case .reload: startReload(for: actor, playSound: false)
        case .toggleScopeSilencer: toggleScopeOrSilencerFor(actor, playSound: false)
        case .switchSlot: if let s = WeaponSlot(rawValue: action.arg0) { switchWeaponSlotFor(actor, slot: s, playSound: false) }
        case .selectGrenade: if let w = WeaponType(rawValue: action.arg0) { selectGrenadeTypeFor(actor, type: w, playSound: false) }
        case .useAction: triggerUseActionFor(actor)
        case .fireTap: fireCombatantShot(actor)
        case .dropWeapon: dropActiveWeaponFor(actor)
        case .toggleSilencer:
            let inst = actor.activeWeapon()
            if inst.type.spec.hasSilencer { inst.silenced.toggle() }
        default: break
        }
    }

    func exportLocalInputForLan() -> RemoteHumanInput {
        let j = jumpQueued
        jumpQueued = false
        return RemoteHumanInput(moveX: moveInputX, moveY: moveInputY, yawDeg: player.yawDeg, pitchDeg: player.pitchDeg, fireHeld: fireHeld, jumpQueued: j, crouchToggled: player.crouching)
    }

    func exportHostSnapshot() -> HostSnapshotData {
        let fx = pendingLanFx
        pendingLanFx.removeAll()
        let cSnaps = combatants.map { c in
            HostCombatantSnapshot(
                id: c.id, name: c.name, team: c.team, archetype: c.archetype, isRemoteHuman: c.isRemoteHuman,
                x: c.x, y: c.y, z: c.z, vx: c.vx, vy: c.vy, vz: c.vz,
                yawDeg: c.yawDeg, pitchDeg: c.pitchDeg, bodyYawDeg: c.bodyYawDeg,
                onGround: c.onGround, crouching: c.crouching, crouchBlend: c.crouchBlend, moveBlend: c.moveBlend, aimBlend: c.aimBlend, walkCycle: c.walkCycle,
                alive: c.alive, health: c.health, armor: c.armor, hasHelmet: c.hasHelmet, money: c.money, kills: c.kills, deaths: c.deaths,
                primaryType: c.primaryWeapon?.type, primaryClip: c.primaryWeapon?.clipAmmo ?? 0, primaryReserve: c.primaryWeapon?.reserveAmmo ?? 0, primarySilenced: c.primaryWeapon?.silenced ?? false,
                secondaryType: c.secondaryWeapon?.type, secondaryClip: c.secondaryWeapon?.clipAmmo ?? 0, secondaryReserve: c.secondaryWeapon?.reserveAmmo ?? 0, secondarySilenced: c.secondaryWeapon?.silenced ?? false,
                activeSlot: c.activeSlot, preferredGrenadeType: c.preferredGrenadeType,
                heCount: c.heGrenadeCount, smokeCount: c.smokeGrenadeCount, scopeLevel: c.scopeLevel,
                shootStanceTimer: c.shootStanceTimer, muzzleFlashTimer: c.muzzleFlashTimer, hurtFlashTimer: c.hurtFlashTimer,
                deathCorpseTimerSec: c.deathCorpseTimerSec, deathElapsedSec: c.deathElapsedSec, deathFallBackward: c.deathFallBackward, deathSideRollDeg: c.deathSideRollDeg,
                reloadTimerSec: c.reloadTimerSec, respawnTimerSec: c.respawnTimerSec
            )
        }
        return HostSnapshotData(
            roundNumber: roundNumber, ctScore: ctScore, tScore: tScore, roundPhase: roundPhase, phaseTimerSec: phaseTimerSec, buyTimeLeftSec: buyTimeLeftSec,
            bannerTitle: bannerTitle, bannerSubtitle: bannerSubtitle,
            combatants: cSnaps,
            hostages: hostages.map { HostHostageSnapshot(id: $0.id, x: $0.x, y: $0.y, z: $0.z, yawDeg: $0.yawDeg, followingPlayerId: $0.followingPlayerId, rescued: $0.rescued, alive: $0.alive, walkCycle: $0.walkCycle) },
            pickups: pickups.map { HostPickupSnapshot(id: $0.id, cooldownSec: $0.cooldownSec, isDropped: $0.isDropped, x: $0.x, y: $0.y, z: $0.z, kind: $0.kind, weaponType: $0.weaponType, yawDeg: $0.yawDeg, clipAmmo: $0.clipAmmo, reserveAmmo: $0.reserveAmmo, silenced: $0.silenced) },
            grenades: grenades.map { HostGrenadeSnapshot(id: $0.id, ownerId: $0.ownerId, ownerTeam: $0.ownerTeam, type: $0.type, x: $0.x, y: $0.y, z: $0.z, vx: $0.vx, vy: $0.vy, vz: $0.vz, fuseSec: $0.fuseSec) },
            smokes: smokeClouds.map { HostSmokeSnapshot(id: $0.id, x: $0.x, y: $0.y, z: $0.z, radius: $0.radius, lifeSec: $0.lifeSec, maxLifeSec: $0.maxLifeSec) },
            killFeed: killFeed, fxEvents: fx
        )
    }

    func applyHostSnapshot(_ snap: HostSnapshotData) {
        roundNumber = snap.roundNumber; ctScore = snap.ctScore; tScore = snap.tScore
        roundPhase = snap.roundPhase; phaseTimerSec = snap.phaseTimerSec; buyTimeLeftSec = snap.buyTimeLeftSec
        bannerTitle = snap.bannerTitle; bannerSubtitle = snap.bannerSubtitle; killFeed = snap.killFeed

        for cs in snap.combatants {
            let existing = combatants.first(where: { $0.id == cs.id })
            let wasNew = (existing == nil)
            let oldAlive = existing?.alive ?? false
            let target = existing ?? {
                let nc = Combatant(id: cs.id, name: cs.name, isPlayer: cs.id == player.id, team: cs.team, archetype: cs.archetype)
                nc.visualY = cs.y
                combatants.append(nc)
                return nc
            }()
            target.team = cs.team
            target.x = cs.x; target.y = cs.y; target.z = cs.z
            if wasNew || (!oldAlive && cs.alive) {
                target.visualY = cs.y
            }
            target.vx = cs.vx; target.vy = cs.vy; target.vz = cs.vz
            if !target.isPlayer { target.yawDeg = cs.yawDeg; target.pitchDeg = cs.pitchDeg }
            target.bodyYawDeg = cs.bodyYawDeg; target.onGround = cs.onGround; target.crouching = cs.crouching
            target.crouchBlend = cs.crouchBlend; target.moveBlend = cs.moveBlend; target.aimBlend = cs.aimBlend; target.walkCycle = cs.walkCycle
            target.alive = cs.alive; target.health = cs.health; target.armor = cs.armor; target.hasHelmet = cs.hasHelmet
            target.money = cs.money; target.kills = cs.kills; target.deaths = cs.deaths
            target.primaryWeapon = cs.primaryType.map { WeaponInstance(type: $0, clipAmmo: cs.primaryClip, reserveAmmo: cs.primaryReserve, silenced: cs.primarySilenced) }
            target.secondaryWeapon = cs.secondaryType.map { WeaponInstance(type: $0, clipAmmo: cs.secondaryClip, reserveAmmo: cs.secondaryReserve, silenced: cs.secondarySilenced) }
            target.activeSlot = cs.activeSlot; target.preferredGrenadeType = cs.preferredGrenadeType
            target.heGrenadeCount = cs.heCount; target.smokeGrenadeCount = cs.smokeCount; target.scopeLevel = cs.scopeLevel
            target.muzzleFlashTimer = cs.muzzleFlashTimer; target.hurtFlashTimer = cs.hurtFlashTimer
            target.deathElapsedSec = cs.deathElapsedSec; target.reloadTimerSec = cs.reloadTimerSec; target.respawnTimerSec = cs.respawnTimerSec
        }

        hostages = snap.hostages.map { hs in
            let h = HostageEntity(id: hs.id, x: hs.x, y: hs.y, z: hs.z, yawDeg: hs.yawDeg)
            h.followingPlayerId = hs.followingPlayerId; h.rescued = hs.rescued; h.alive = hs.alive; h.walkCycle = hs.walkCycle
            return h
        }
        grenades = snap.grenades.map { gs in
            GrenadeEntity(id: gs.id, ownerId: gs.ownerId, ownerTeam: gs.ownerTeam, type: gs.type, x: gs.x, y: gs.y, z: gs.z, vx: gs.vx, vy: gs.vy, vz: gs.vz, fuseSec: gs.fuseSec)
        }
        smokeClouds = snap.smokes.map { ss in
            SmokeCloudEntity(id: ss.id, x: ss.x, y: ss.y, z: ss.z, radius: ss.radius, lifeSec: ss.lifeSec, maxLifeSec: ss.maxLifeSec)
        }

        for fx in snap.fxEvents {
            if fx.kind == 0 {
                tracers.append(BulletTracer(startX: fx.x1, startY: fx.y1, startZ: fx.z1, endX: fx.x2, endY: fx.y2, endZ: fx.z2, lifeSec: 0.085, isTeamBlue: fx.arg0 == 1))
            } else if fx.kind == 2 {
                if fx.arg1 >= 0, let wt = WeaponType(rawValue: fx.arg1) {
                    soundEngine.playWeaponShot(wt, silenced: fx.arg0 == 1, volume: fx.volume)
                } else if let sfx = SfxType(rawValue: fx.arg0) {
                    soundEngine.play(sfx, volume: fx.volume)
                }
            }
        }
    }

    private func emitWeaponShotFx(x: Float, y: Float, z: Float, weapon: WeaponType, silenced: Bool) {
        guard isLanHost else { return }
        pendingLanFx.append(LanFxEvent(kind: 2, x1: x, y1: y, z1: z, x2: 0, y2: 0, z2: 0, arg0: silenced ? 1 : 0, arg1: weapon.rawValue, volume: 0.88))
    }

    private func emitSoundFx(x: Float, y: Float, z: Float, sfx: SfxType, volume: Float) {
        guard isLanHost else { return }
        pendingLanFx.append(LanFxEvent(kind: 2, x1: x, y1: y, z1: z, x2: 0, y2: 0, z2: 0, arg0: sfx.rawValue, arg1: -1, volume: volume))
    }

    private func emitTracerFx(x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float, isTeamBlue: Bool) {
        guard isLanHost else { return }
        pendingLanFx.append(LanFxEvent(kind: 0, x1: x1, y1: y1, z1: z1, x2: x2, y2: y2, z2: z2, arg0: isTeamBlue ? 1 : 0, arg1: 0, volume: 1.0))
    }

    // MARK: - HUD Snapshot

    func buildHudSnapshot(fps: Int = 60) -> HudSnapshot {
        let activeInst = player.activeWeapon()
        let spec = activeInst.type.spec
        let relProg: Float = (spec.reloadTimeSec > 0 && player.reloadTimerSec > 0) ? max(0, min(1, 1.0 - player.reloadTimerSec / spec.reloadTimeSec)) : 0
        let nearHostage = player.team == .counterTerrorist && hostages.contains { h in
            h.alive && !h.rescued && sqrt((h.x - player.x)*(h.x - player.x) + (h.z - player.z)*(h.z - player.z)) < 2.6
        }
        let nearWeaponName = player.alive ? nearestWeaponPickup(for: player)?.weaponType?.shortCode : nil
        let lockDetail = (player.alive && autoAimLockEnabled && spec.slot != .knife) ? findAutoAimCandidateDetail(for: player) : nil
        let specTargetName = currentSpectatorTarget()?.name

        var blips: [RadarBlip] = []
        for c in combatants where c.alive {
            if c.id == player.id || c.team == player.team {
                blips.append(RadarBlip(x: c.x, z: c.z, team: c.team, isPlayer: c.id == player.id, yawDeg: c.yawDeg))
            }
        }
        for h in hostages where h.alive && !h.rescued {
            blips.append(RadarBlip(x: h.x, z: h.z, team: nil, isPlayer: false, isHostage: true))
        }
        if let rz = mapData.rescueZone {
            blips.append(RadarBlip(x: (rz.minX + rz.maxX) * 0.5, z: (rz.minZ + rz.maxZ) * 0.5, team: .counterTerrorist, isPlayer: false, isRescueZone: true))
        }

        let sb = combatants.sorted {
            if $0.kills != $1.kills { return $0.kills > $1.kills }
            return $0.deaths < $1.deaths
        }.map {
            ScoreboardRow(id: $0.id, name: $0.name, team: $0.team, kills: $0.kills, deaths: $0.deaths, money: $0.money, alive: $0.alive, isPlayer: $0.id == player.id)
        }

        return HudSnapshot(
            map: setup.map, mode: setup.mode, roundPhase: roundPhase, roundNumber: roundNumber, maxRounds: setup.maxRounds,
            ctScore: ctScore, tScore: tScore, phaseTimeLeftSec: max(0, Int(ceil(phaseTimerSec))), buyTimeLeftSec: max(0, Int(ceil(buyTimeLeftSec))),
            inBuyZone: isPlayerInBuyZone(), playerTeam: player.team, playerAlive: player.alive,
            health: player.health, armor: player.armor, hasHelmet: player.hasHelmet, money: player.money,
            activeSlot: player.activeSlot, activeWeapon: activeInst.type, clipAmmo: activeInst.clipAmmo, reserveAmmo: activeInst.reserveAmmo,
            isReloading: player.reloadTimerSec > 0, reloadProgress: relProg, silenced: activeInst.silenced, scopeLevel: player.scopeLevel,
            hasPrimary: player.primaryWeapon != nil, primaryType: player.primaryWeapon?.type,
            hasSecondary: player.secondaryWeapon != nil, secondaryType: player.secondaryWeapon?.type,
            hasGrenade: player.hasAnyGrenade(), heCount: player.heGrenadeCount, smokeCount: player.smokeGrenadeCount, activeGrenadeType: player.grenadeWeapon?.type,
            crosshairSpread: spec.baseSpread + player.recoilSpreadBonus + player.moveBlend * spec.moveSpreadPenalty,
            aimingAtEnemy: lockDetail != nil, autoAimLockEnabled: autoAimLockEnabled,
            lockedTargetName: lockDetail?.name, lockedTargetDistance: lockDetail?.dist ?? 0,
            hitMarkerAlpha: hitMarkerAlpha, hitMarkerHeadshot: hitMarkerHeadshot, damageFlashAlpha: damageFlashAlpha,
            nearHostagePrompt: nearHostage, nearPickupWeaponName: nearWeaponName,
            hostagesFollowing: hostages.filter { $0.followingPlayerId == player.id }.count,
            hostagesRescued: hostages.filter(\.rescued).count, totalHostages: hostages.count,
            ctAliveCount: combatants.filter { $0.team == .counterTerrorist && $0.alive }.count,
            tAliveCount: combatants.filter { $0.team == .terrorist && $0.alive }.count,
            bannerTitle: bannerTitle, bannerSubtitle: bannerSubtitle,
            killFeed: killFeed, radarBlips: blips,
            playerYawDeg: player.alive ? player.yawDeg : spectatorCamYawDeg,
            playerX: player.alive ? player.x : spectatorCamX,
            playerZ: player.alive ? player.z : spectatorCamZ,
            worldMinX: mapData.worldMinX, worldMaxX: mapData.worldMaxX, worldMinZ: mapData.worldMinZ, worldMaxZ: mapData.worldMaxZ,
            scoreboard: sb, respawnTimeLeftSec: max(0, Int(ceil(player.respawnTimerSec))), fragLimit: setup.fragLimit,
            spectatorMode: spectatorMode, spectatorTargetName: specTargetName,
            isLanMultiplayer: isLanMultiplayer, isLanHost: isLanHost, lanRoleLabel: lanRoleLabel,
            currentZoneName: computeCurrentZoneName(),
            fps: fps
        )
    }

    private func computeCurrentZoneName() -> String {
        guard setup.map == .csItaly else { return setup.map.title }
        if player.x >= -22 && player.x <= -12 && player.z >= 33 { return "CT Spawn" }
        if player.x >= 0 && player.x <= 19 && player.z >= 1 && player.z <= 18 { return "Khu Chợ (Market)" }
        if player.x >= 13 && player.z <= -54 && player.y >= 8.5 { return "Nhà Con Tin (Hostage House)" }
        if player.x >= 13.5 && player.z >= -50 && player.z <= 2 { return "Hành Lang Đông (Long A)" }
        if player.x <= -14 { return "Hẻm Tây / Nhà Hoa" }
        if player.z <= -48 { return "T Spawn" }
        return "Quảng Trường Mid"
    }
}
