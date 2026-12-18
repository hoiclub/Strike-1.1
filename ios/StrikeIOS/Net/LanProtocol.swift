import Foundation

enum LanProtocol {
    static let magic: Int32 = 0x484C3130 // "HL10"
    static let maxPacketBytes: Int = 1_048_576

    static let msgJoinReq: UInt8 = 1
    static let msgJoinAccept: UInt8 = 2
    static let msgLobbyState: UInt8 = 3
    static let msgTeamChange: UInt8 = 4
    static let msgStartMatch: UInt8 = 5
    static let msgClientInput: UInt8 = 6
    static let msgClientAction: UInt8 = 7
    static let msgSnapshot: UInt8 = 8
    static let msgPing: UInt8 = 9
    static let msgPong: UInt8 = 10
    static let msgLeave: UInt8 = 11

    static func framePacket(type: UInt8, payload: Data) -> Data {
        var out = Data(capacity: 9 + payload.count)
        appendInt32(&out, magic)
        out.append(type)
        appendInt32(&out, Int32(payload.count))
        if !payload.isEmpty {
            out.append(payload)
        }
        return out
    }

    static func popPacket(from buffer: inout Data) -> (type: UInt8, payload: Data)? {
        guard buffer.count >= 9 else { return nil }
        let start = buffer.startIndex
        let pktMagic = readInt32(buffer, offset: start)
        if pktMagic != magic {
            buffer.removeAll()
            return nil
        }
        let type = buffer[start + 4]
        let len = Int(readInt32(buffer, offset: start + 5))
        guard len >= 0 && len <= maxPacketBytes else {
            buffer.removeAll()
            return nil
        }
        let total = 9 + len
        guard buffer.count >= total else { return nil }
        let payload = buffer.subdata(in: (start + 9)..<(start + total))
        buffer.removeFirst(total)
        return (type, payload)
    }

    // MARK: - Lobby & Setup Payloads

    static func encodeJoinReq(name: String, preferredTeam: Team) -> Data {
        var w = BinaryWriter()
        w.writeUTF(String(name.prefix(24)))
        w.writeByte(UInt8(preferredTeam.rawValue))
        return w.data
    }

    static func decodeJoinReq(_ data: Data) -> (String, Team)? {
        var r = BinaryReader(data: data)
        guard let rawName = r.readUTF(), let teamOrd = r.readUnsignedByte() else { return nil }
        let name = rawName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "Player" : rawName
        return (name, Team(rawValue: Int(teamOrd)) ?? .counterTerrorist)
    }

    static func encodeIntPayload(_ value: Int) -> Data {
        var w = BinaryWriter()
        w.writeInt(Int32(value))
        return w.data
    }

    static func decodeIntPayload(_ data: Data) -> Int? {
        var r = BinaryReader(data: data)
        return r.readInt().map(Int.init)
    }

    static func encodeLobbyState(_ state: LanLobbyState) -> Data {
        var w = BinaryWriter()
        w.writeUTF(state.roomName)
        w.writeUTF(state.hostIp)
        w.writeInt(Int32(state.tcpPort))
        writeMatchSetup(&w, state.setup)
        writeLobbyPlayers(&w, state.players)
        return w.data
    }

    static func decodeLobbyState(_ data: Data) -> LanLobbyState? {
        var r = BinaryReader(data: data)
        guard let roomName = r.readUTF(),
              let hostIp = r.readUTF(),
              let port = r.readInt(),
              let setup = readMatchSetup(&r),
              let players = readLobbyPlayers(&r) else { return nil }
        return LanLobbyState(
            roomName: roomName.isEmpty ? "Phòng Strike 1.0" : roomName,
            hostIp: hostIp.isEmpty ? "127.0.0.1" : hostIp,
            tcpPort: Int(port),
            setup: setup,
            players: players
        )
    }

    static func encodeStartPayload(_ payload: LanMatchStartPayload) -> Data {
        var w = BinaryWriter()
        w.writeInt(Int32(payload.assignedPlayerId))
        writeMatchSetup(&w, payload.setup)
        writeLobbyPlayers(&w, payload.lobbyPlayers)
        return w.data
    }

    static func decodeStartPayload(_ data: Data) -> LanMatchStartPayload? {
        var r = BinaryReader(data: data)
        guard let assignedId = r.readInt(),
              let setup = readMatchSetup(&r),
              let players = readLobbyPlayers(&r) else { return nil }
        return LanMatchStartPayload(assignedPlayerId: Int(assignedId), setup: setup, lobbyPlayers: players)
    }

    private static func writeMatchSetup(_ w: inout BinaryWriter, _ s: MatchSetupConfig) {
        w.writeByte(UInt8(s.map.rawValue))
        w.writeByte(UInt8(s.mode.rawValue))
        w.writeByte(UInt8(s.playerTeam.rawValue))
        w.writeByte(UInt8(s.difficulty.rawValue))
        w.writeInt(Int32(s.ctBots))
        w.writeInt(Int32(s.terroristBots))
        w.writeInt(Int32(s.startingMoney))
        w.writeInt(Int32(s.roundTimeSec))
        w.writeInt(Int32(s.maxRounds))
        w.writeInt(Int32(s.fragLimit))
    }

    private static func readMatchSetup(_ r: inout BinaryReader) -> MatchSetupConfig? {
        guard let mapOrd = r.readUnsignedByte(),
              let modeOrd = r.readUnsignedByte(),
              let teamOrd = r.readUnsignedByte(),
              let diffOrd = r.readUnsignedByte(),
              let ctBots = r.readInt(),
              let tBots = r.readInt(),
              let money = r.readInt(),
              let roundSec = r.readInt(),
              let maxRounds = r.readInt(),
              let fragLimit = r.readInt() else { return nil }
        return MatchSetupConfig(
            map: GameMap(rawValue: Int(mapOrd)) ?? .csItaly,
            mode: GameMode(rawValue: Int(modeOrd)) ?? .classicRescue,
            playerTeam: Team(rawValue: Int(teamOrd)) ?? .counterTerrorist,
            terroristBots: Int(tBots),
            ctBots: Int(ctBots),
            difficulty: BotDifficulty(rawValue: Int(diffOrd)) ?? .normal,
            startingMoney: Int(money),
            roundTimeSec: Int(roundSec),
            maxRounds: Int(maxRounds),
            fragLimit: Int(fragLimit)
        )
    }

    private static func writeLobbyPlayers(_ w: inout BinaryWriter, _ players: [LanLobbyPlayer]) {
        w.writeInt(Int32(players.count))
        for p in players {
            w.writeInt(Int32(p.playerId))
            w.writeUTF(p.name)
            w.writeByte(UInt8(p.team.rawValue))
            w.writeBool(p.isHost)
        }
    }

    private static func readLobbyPlayers(_ r: inout BinaryReader) -> [LanLobbyPlayer]? {
        guard let rawCount = r.readInt() else { return nil }
        let count = min(max(Int(rawCount), 0), 64)
        var list: [LanLobbyPlayer] = []
        list.reserveCapacity(count)
        for _ in 0..<count {
            guard let id = r.readInt(),
                  let name = r.readUTF(),
                  let teamOrd = r.readUnsignedByte(),
                  let isHost = r.readBool() else { return nil }
            list.append(LanLobbyPlayer(
                playerId: Int(id),
                name: name.isEmpty ? "Player" : name,
                team: Team(rawValue: Int(teamOrd)) ?? .counterTerrorist,
                isHost: isHost
            ))
        }
        return list
    }

    // MARK: - Client Input & Actions

    static func encodeClientInput(_ inp: RemoteHumanInput) -> Data {
        var w = BinaryWriter()
        w.writeFloat(inp.moveX)
        w.writeFloat(inp.moveY)
        w.writeFloat(inp.yawDeg)
        w.writeFloat(inp.pitchDeg)
        let flags: UInt8 =
            (inp.fireHeld ? 1 : 0) |
            (inp.jumpQueued ? 2 : 0) |
            (inp.crouchToggled ? 4 : 0)
        w.writeByte(flags)
        return w.data
    }

    static func decodeClientInput(_ data: Data) -> RemoteHumanInput? {
        var r = BinaryReader(data: data)
        guard let mx = r.readFloat(),
              let my = r.readFloat(),
              let yaw = r.readFloat(),
              let pitch = r.readFloat(),
              let flags = r.readUnsignedByte() else { return nil }
        return RemoteHumanInput(
            moveX: mx,
            moveY: my,
            yawDeg: yaw,
            pitchDeg: pitch,
            fireHeld: (flags & 1) != 0,
            jumpQueued: (flags & 2) != 0,
            crouchToggled: (flags & 4) != 0
        )
    }

    static func encodeClientAction(_ action: LanActionEvent) -> Data {
        var w = BinaryWriter()
        w.writeInt(Int32(action.type.rawValue))
        w.writeInt(Int32(action.arg0))
        return w.data
    }

    static func decodeClientAction(_ data: Data) -> LanActionEvent? {
        var r = BinaryReader(data: data)
        guard let ord = r.readInt(), let arg0 = r.readInt() else { return nil }
        let clamped = min(max(Int(ord), 0), LanActionType.allCases.count - 1)
        return LanActionEvent(type: LanActionType(rawValue: clamped) ?? .fireTap, arg0: Int(arg0))
    }

    // MARK: - Host Snapshot (100% Bit-for-Bit Compatible with Android)

    static func encodeHostSnapshot(_ snap: HostSnapshotData) -> Data {
        var w = BinaryWriter()
        w.writeInt(Int32(snap.roundNumber))
        w.writeInt(Int32(snap.ctScore))
        w.writeInt(Int32(snap.tScore))
        w.writeByte(UInt8(snap.roundPhase.rawValue))
        w.writeFloat(snap.phaseTimerSec)
        w.writeFloat(snap.buyTimeLeftSec)
        w.writeUTF(snap.bannerTitle)
        w.writeUTF(snap.bannerSubtitle)

        w.writeShort(Int16(clamping: snap.combatants.count))
        for c in snap.combatants {
            w.writeInt(Int32(c.id))
            w.writeUTF(c.name)
            w.writeByte(UInt8(c.team.rawValue))
            w.writeByte(UInt8(c.archetype.rawValue))
            w.writeBool(c.isRemoteHuman)
            w.writeFloat(c.x); w.writeFloat(c.y); w.writeFloat(c.z)
            w.writeFloat(c.vx); w.writeFloat(c.vy); w.writeFloat(c.vz)
            w.writeFloat(c.yawDeg); w.writeFloat(c.pitchDeg); w.writeFloat(c.bodyYawDeg)
            let flags: UInt8 =
                (c.onGround ? 1 : 0) |
                (c.crouching ? 2 : 0) |
                (c.alive ? 4 : 0) |
                (c.hasHelmet ? 8 : 0) |
                (c.primarySilenced ? 16 : 0) |
                (c.secondarySilenced ? 32 : 0) |
                (c.deathFallBackward ? 64 : 0)
            w.writeByte(flags)
            w.writeFloat(c.crouchBlend)
            w.writeFloat(c.moveBlend)
            w.writeFloat(c.aimBlend)
            w.writeFloat(c.walkCycle)
            w.writeShort(Int16(clamping: c.health))
            w.writeShort(Int16(clamping: c.armor))
            w.writeInt(Int32(c.money))
            w.writeShort(Int16(clamping: c.kills))
            w.writeShort(Int16(clamping: c.deaths))
            w.writeSignedByte(Int8(c.primaryType?.rawValue ?? -1))
            w.writeShort(Int16(clamping: c.primaryClip))
            w.writeShort(Int16(clamping: c.primaryReserve))
            w.writeSignedByte(Int8(c.secondaryType?.rawValue ?? -1))
            w.writeShort(Int16(clamping: c.secondaryClip))
            w.writeShort(Int16(clamping: c.secondaryReserve))
            w.writeByte(UInt8(c.activeSlot.rawValue))
            w.writeByte(UInt8(c.preferredGrenadeType.rawValue))
            w.writeByte(UInt8(clamping: c.heCount))
            w.writeByte(UInt8(clamping: c.smokeCount))
            w.writeByte(UInt8(clamping: c.scopeLevel))
            w.writeFloat(c.shootStanceTimer)
            w.writeFloat(c.muzzleFlashTimer)
            w.writeFloat(c.hurtFlashTimer)
            w.writeFloat(c.deathCorpseTimerSec)
            w.writeFloat(c.deathElapsedSec)
            w.writeFloat(c.deathSideRollDeg)
            w.writeFloat(c.reloadTimerSec)
            w.writeFloat(c.respawnTimerSec)
        }

        w.writeShort(Int16(clamping: snap.hostages.count))
        for h in snap.hostages {
            w.writeInt(Int32(h.id))
            w.writeFloat(h.x); w.writeFloat(h.y); w.writeFloat(h.z)
            w.writeFloat(h.yawDeg)
            w.writeInt(Int32(h.followingPlayerId ?? -1))
            w.writeBool(h.rescued)
            w.writeBool(h.alive)
            w.writeFloat(h.walkCycle)
        }

        w.writeShort(Int16(clamping: snap.pickups.count))
        for p in snap.pickups {
            w.writeInt(Int32(p.id))
            w.writeFloat(p.cooldownSec)
            w.writeBool(p.isDropped)
            if p.isDropped {
                w.writeFloat(p.x); w.writeFloat(p.y); w.writeFloat(p.z)
                w.writeByte(UInt8(p.kind.rawValue))
                w.writeSignedByte(Int8(p.weaponType?.rawValue ?? -1))
                w.writeFloat(p.yawDeg)
                w.writeShort(Int16(clamping: p.clipAmmo))
                w.writeShort(Int16(clamping: p.reserveAmmo))
                w.writeBool(p.silenced)
            }
        }

        w.writeShort(Int16(clamping: snap.grenades.count))
        for g in snap.grenades {
            w.writeInt(Int32(g.id))
            w.writeInt(Int32(g.ownerId))
            w.writeByte(UInt8(g.ownerTeam.rawValue))
            w.writeByte(UInt8(g.type.rawValue))
            w.writeFloat(g.x); w.writeFloat(g.y); w.writeFloat(g.z)
            w.writeFloat(g.vx); w.writeFloat(g.vy); w.writeFloat(g.vz)
            w.writeFloat(g.fuseSec)
        }

        w.writeShort(Int16(clamping: snap.smokes.count))
        for s in snap.smokes {
            w.writeInt(Int32(s.id))
            w.writeFloat(s.x); w.writeFloat(s.y); w.writeFloat(s.z)
            w.writeFloat(s.radius)
            w.writeFloat(s.lifeSec)
            w.writeFloat(s.maxLifeSec)
        }

        w.writeShort(Int16(clamping: snap.killFeed.count))
        for kf in snap.killFeed {
            w.writeLong(kf.id)
            w.writeUTF(kf.killerName)
            w.writeByte(UInt8(kf.killerTeam.rawValue))
            w.writeUTF(kf.victimName)
            w.writeByte(UInt8(kf.victimTeam.rawValue))
            w.writeUTF(kf.weaponCode)
            w.writeBool(kf.isHeadshot)
            w.writeLong(kf.timestampMs)
        }

        w.writeShort(Int16(clamping: snap.fxEvents.count))
        for fx in snap.fxEvents {
            w.writeByte(UInt8(clamping: fx.kind))
            w.writeFloat(fx.x1); w.writeFloat(fx.y1); w.writeFloat(fx.z1)
            w.writeFloat(fx.x2); w.writeFloat(fx.y2); w.writeFloat(fx.z2)
            w.writeInt(Int32(fx.arg0))
            w.writeInt(Int32(fx.arg1))
            w.writeFloat(fx.volume)
        }
        return w.data
    }

    static func decodeHostSnapshot(_ data: Data) -> HostSnapshotData? {
        var r = BinaryReader(data: data)
        guard let roundNumber = r.readInt(),
              let ctScore = r.readInt(),
              let tScore = r.readInt(),
              let phaseOrd = r.readUnsignedByte(),
              let phaseTimerSec = r.readFloat(),
              let buyTimeLeftSec = r.readFloat(),
              let bannerTitle = r.readUTF(),
              let bannerSubtitle = r.readUTF(),
              let cCount = r.readUnsignedShort() else { return nil }

        let roundPhase = RoundPhase(rawValue: Int(phaseOrd)) ?? .live
        var combatants: [HostCombatantSnapshot] = []
        combatants.reserveCapacity(Int(cCount))

        for _ in 0..<cCount {
            guard let id = r.readInt(),
                  let name = r.readUTF(),
                  let teamOrd = r.readUnsignedByte(),
                  let archOrd = r.readUnsignedByte(),
                  let isRemoteHuman = r.readBool(),
                  let x = r.readFloat(), let y = r.readFloat(), let z = r.readFloat(),
                  let vx = r.readFloat(), let vy = r.readFloat(), let vz = r.readFloat(),
                  let yawDeg = r.readFloat(), let pitchDeg = r.readFloat(), let bodyYawDeg = r.readFloat(),
                  let flags = r.readUnsignedByte(),
                  let crouchBlend = r.readFloat(),
                  let moveBlend = r.readFloat(),
                  let aimBlend = r.readFloat(),
                  let walkCycle = r.readFloat(),
                  let health = r.readShort(),
                  let armor = r.readShort(),
                  let money = r.readInt(),
                  let kills = r.readShort(),
                  let deaths = r.readShort(),
                  let primOrd = r.readSignedByte(),
                  let primClip = r.readShort(),
                  let primRes = r.readShort(),
                  let secOrd = r.readSignedByte(),
                  let secClip = r.readShort(),
                  let secRes = r.readShort(),
                  let activeSlotOrd = r.readUnsignedByte(),
                  let prefGrenOrd = r.readUnsignedByte(),
                  let heCount = r.readUnsignedByte(),
                  let smokeCount = r.readUnsignedByte(),
                  let scopeLevel = r.readUnsignedByte(),
                  let shootStance = r.readFloat(),
                  let muzzleFlash = r.readFloat(),
                  let hurtFlash = r.readFloat(),
                  let corpseTimer = r.readFloat(),
                  let deathElapsed = r.readFloat(),
                  let deathSideRoll = r.readFloat(),
                  let reloadTimer = r.readFloat(),
                  let respawnTimer = r.readFloat() else { return nil }

            combatants.append(HostCombatantSnapshot(
                id: Int(id),
                name: name,
                team: Team(rawValue: Int(teamOrd)) ?? .counterTerrorist,
                archetype: CosplayArchetype(rawValue: Int(archOrd)) ?? .ctSwatCaptain,
                isRemoteHuman: isRemoteHuman,
                x: x, y: y, z: z, vx: vx, vy: vy, vz: vz,
                yawDeg: yawDeg, pitchDeg: pitchDeg, bodyYawDeg: bodyYawDeg,
                onGround: (flags & 1) != 0,
                crouching: (flags & 2) != 0,
                crouchBlend: crouchBlend,
                moveBlend: moveBlend,
                aimBlend: aimBlend,
                walkCycle: walkCycle,
                alive: (flags & 4) != 0,
                health: Int(health),
                armor: Int(armor),
                hasHelmet: (flags & 8) != 0,
                money: Int(money),
                kills: Int(kills),
                deaths: Int(deaths),
                primaryType: primOrd >= 0 ? WeaponType(rawValue: Int(primOrd)) : nil,
                primaryClip: Int(primClip),
                primaryReserve: Int(primRes),
                primarySilenced: (flags & 16) != 0,
                secondaryType: secOrd >= 0 ? WeaponType(rawValue: Int(secOrd)) : nil,
                secondaryClip: Int(secClip),
                secondaryReserve: Int(secRes),
                secondarySilenced: (flags & 32) != 0,
                activeSlot: WeaponSlot(rawValue: Int(activeSlotOrd)) ?? .secondary,
                preferredGrenadeType: WeaponType(rawValue: Int(prefGrenOrd)) ?? .heGrenade,
                heCount: Int(heCount),
                smokeCount: Int(smokeCount),
                scopeLevel: Int(scopeLevel),
                shootStanceTimer: shootStance,
                muzzleFlashTimer: muzzleFlash,
                hurtFlashTimer: hurtFlash,
                deathCorpseTimerSec: corpseTimer,
                deathElapsedSec: deathElapsed,
                deathFallBackward: (flags & 64) != 0,
                deathSideRollDeg: deathSideRoll,
                reloadTimerSec: reloadTimer,
                respawnTimerSec: respawnTimer
            ))
        }

        guard let hCount = r.readUnsignedShort() else { return nil }
        var hostages: [HostHostageSnapshot] = []
        for _ in 0..<hCount {
            guard let hid = r.readInt(),
                  let hx = r.readFloat(), let hy = r.readFloat(), let hz = r.readFloat(),
                  let hyaw = r.readFloat(),
                  let followRaw = r.readInt(),
                  let rescued = r.readBool(),
                  let alive = r.readBool(),
                  let wc = r.readFloat() else { return nil }
            hostages.append(HostHostageSnapshot(
                id: Int(hid), x: hx, y: hy, z: hz, yawDeg: hyaw,
                followingPlayerId: followRaw < 0 ? nil : Int(followRaw),
                rescued: rescued, alive: alive, walkCycle: wc
            ))
        }

        guard let pCount = r.readUnsignedShort() else { return nil }
        var pickups: [HostPickupSnapshot] = []
        for _ in 0..<pCount {
            guard let pid = r.readInt(), let cd = r.readFloat(), let dropped = r.readBool() else { return nil }
            if dropped {
                guard let px = r.readFloat(), let py = r.readFloat(), let pz = r.readFloat(),
                      let kindOrd = r.readUnsignedByte(),
                      let wOrd = r.readSignedByte(),
                      let yaw = r.readFloat(),
                      let clip = r.readShort(),
                      let res = r.readShort(),
                      let sil = r.readBool() else { return nil }
                pickups.append(HostPickupSnapshot(
                    id: Int(pid), cooldownSec: cd, isDropped: true,
                    x: px, y: py, z: pz,
                    kind: PickupKind(rawValue: Int(kindOrd)) ?? .medkit,
                    weaponType: wOrd >= 0 ? WeaponType(rawValue: Int(wOrd)) : nil,
                    yawDeg: yaw, clipAmmo: Int(clip), reserveAmmo: Int(res), silenced: sil
                ))
            } else {
                pickups.append(HostPickupSnapshot(id: Int(pid), cooldownSec: cd))
            }
        }

        guard let gCount = r.readUnsignedShort() else { return nil }
        var grenades: [HostGrenadeSnapshot] = []
        for _ in 0..<gCount {
            guard let gid = r.readInt(), let oid = r.readInt(),
                  let oteamOrd = r.readUnsignedByte(), let gtypeOrd = r.readUnsignedByte(),
                  let gx = r.readFloat(), let gy = r.readFloat(), let gz = r.readFloat(),
                  let gvx = r.readFloat(), let gvy = r.readFloat(), let gvz = r.readFloat(),
                  let fuse = r.readFloat() else { return nil }
            grenades.append(HostGrenadeSnapshot(
                id: Int(gid), ownerId: Int(oid),
                ownerTeam: Team(rawValue: Int(oteamOrd)) ?? .counterTerrorist,
                type: WeaponType(rawValue: Int(gtypeOrd)) ?? .heGrenade,
                x: gx, y: gy, z: gz, vx: gvx, vy: gvy, vz: gvz, fuseSec: fuse
            ))
        }

        guard let sCount = r.readUnsignedShort() else { return nil }
        var smokes: [HostSmokeSnapshot] = []
        for _ in 0..<sCount {
            guard let sid = r.readInt(),
                  let sx = r.readFloat(), let sy = r.readFloat(), let sz = r.readFloat(),
                  let rad = r.readFloat(), let life = r.readFloat(), let maxLife = r.readFloat() else { return nil }
            smokes.append(HostSmokeSnapshot(id: Int(sid), x: sx, y: sy, z: sz, radius: rad, lifeSec: life, maxLifeSec: maxLife))
        }

        guard let kfCount = r.readUnsignedShort() else { return nil }
        var killFeed: [KillFeedEntry] = []
        for _ in 0..<kfCount {
            guard let kfid = r.readLong(),
                  let killer = r.readUTF(), let kTeamOrd = r.readUnsignedByte(),
                  let victim = r.readUTF(), let vTeamOrd = r.readUnsignedByte(),
                  let wCode = r.readUTF(), let isHs = r.readBool(), let ts = r.readLong() else { return nil }
            killFeed.append(KillFeedEntry(
                id: kfid, killerName: killer,
                killerTeam: Team(rawValue: Int(kTeamOrd)) ?? .counterTerrorist,
                victimName: victim,
                victimTeam: Team(rawValue: Int(vTeamOrd)) ?? .terrorist,
                weaponCode: wCode, isHeadshot: isHs, timestampMs: ts
            ))
        }

        guard let fxCount = r.readUnsignedShort() else { return nil }
        var fxList: [LanFxEvent] = []
        for _ in 0..<fxCount {
            guard let kind = r.readUnsignedByte(),
                  let x1 = r.readFloat(), let y1 = r.readFloat(), let z1 = r.readFloat(),
                  let x2 = r.readFloat(), let y2 = r.readFloat(), let z2 = r.readFloat(),
                  let arg0 = r.readInt(), let arg1 = r.readInt(), let vol = r.readFloat() else { return nil }
            fxList.append(LanFxEvent(kind: Int(kind), x1: x1, y1: y1, z1: z1, x2: x2, y2: y2, z2: z2, arg0: Int(arg0), arg1: Int(arg1), volume: vol))
        }

        return HostSnapshotData(
            roundNumber: Int(roundNumber),
            ctScore: Int(ctScore),
            tScore: Int(tScore),
            roundPhase: roundPhase,
            phaseTimerSec: phaseTimerSec,
            buyTimeLeftSec: buyTimeLeftSec,
            bannerTitle: bannerTitle,
            bannerSubtitle: bannerSubtitle,
            combatants: combatants,
            hostages: hostages,
            pickups: pickups,
            grenades: grenades,
            smokes: smokes,
            killFeed: killFeed,
            fxEvents: fxList
        )
    }

    // MARK: - Big-Endian Helpers

    private static func appendInt32(_ data: inout Data, _ val: Int32) {
        var be = val.bigEndian
        withUnsafeBytes(of: &be) { data.append(contentsOf: $0) }
    }

    private static func readInt32(_ data: Data, offset: Int) -> Int32 {
        var val: Int32 = 0
        _ = withUnsafeMutableBytes(of: &val) { dst in
            data.copyBytes(to: dst, from: offset..<(offset + 4))
        }
        return Int32(bigEndian: val)
    }
}

private struct BinaryWriter {
    var data = Data()

    mutating func writeByte(_ v: UInt8) { data.append(v) }
    mutating func writeSignedByte(_ v: Int8) { data.append(UInt8(bitPattern: v)) }
    mutating func writeBool(_ v: Bool) { data.append(v ? 1 : 0) }
    mutating func writeShort(_ v: Int16) {
        var be = v.bigEndian
        withUnsafeBytes(of: &be) { data.append(contentsOf: $0) }
    }
    mutating func writeInt(_ v: Int32) {
        var be = v.bigEndian
        withUnsafeBytes(of: &be) { data.append(contentsOf: $0) }
    }
    mutating func writeLong(_ v: Int64) {
        var be = v.bigEndian
        withUnsafeBytes(of: &be) { data.append(contentsOf: $0) }
    }
    mutating func writeFloat(_ v: Float) {
        var be = v.bitPattern.bigEndian
        withUnsafeBytes(of: &be) { data.append(contentsOf: $0) }
    }
    mutating func writeUTF(_ s: String) {
        let utf8 = Data(s.utf8)
        let len = min(utf8.count, 65535)
        var be = UInt16(len).bigEndian
        withUnsafeBytes(of: &be) { data.append(contentsOf: $0) }
        data.append(utf8.prefix(len))
    }
}

private struct BinaryReader {
    let data: Data
    var offset: Int = 0

    mutating func readUnsignedByte() -> UInt8? {
        guard offset < data.count else { return nil }
        let b = data[data.startIndex + offset]
        offset += 1
        return b
    }

    mutating func readSignedByte() -> Int8? {
        readUnsignedByte().map { Int8(bitPattern: $0) }
    }

    mutating func readBool() -> Bool? {
        readUnsignedByte().map { $0 != 0 }
    }

    mutating func readShort() -> Int16? {
        guard offset + 2 <= data.count else { return nil }
        var v: Int16 = 0
        _ = withUnsafeMutableBytes(of: &v) { data.copyBytes(to: $0, from: (data.startIndex + offset)..<(data.startIndex + offset + 2)) }
        offset += 2
        return Int16(bigEndian: v)
    }

    mutating func readUnsignedShort() -> UInt16? {
        guard offset + 2 <= data.count else { return nil }
        var v: UInt16 = 0
        _ = withUnsafeMutableBytes(of: &v) { data.copyBytes(to: $0, from: (data.startIndex + offset)..<(data.startIndex + offset + 2)) }
        offset += 2
        return UInt16(bigEndian: v)
    }

    mutating func readInt() -> Int32? {
        guard offset + 4 <= data.count else { return nil }
        var v: Int32 = 0
        _ = withUnsafeMutableBytes(of: &v) { data.copyBytes(to: $0, from: (data.startIndex + offset)..<(data.startIndex + offset + 4)) }
        offset += 4
        return Int32(bigEndian: v)
    }

    mutating func readLong() -> Int64? {
        guard offset + 8 <= data.count else { return nil }
        var v: Int64 = 0
        _ = withUnsafeMutableBytes(of: &v) { data.copyBytes(to: $0, from: (data.startIndex + offset)..<(data.startIndex + offset + 8)) }
        offset += 8
        return Int64(bigEndian: v)
    }

    mutating func readFloat() -> Float? {
        guard offset + 4 <= data.count else { return nil }
        var bits: UInt32 = 0
        _ = withUnsafeMutableBytes(of: &bits) { data.copyBytes(to: $0, from: (data.startIndex + offset)..<(data.startIndex + offset + 4)) }
        offset += 4
        return Float(bitPattern: UInt32(bigEndian: bits))
    }

    mutating func readUTF() -> String? {
        guard let len = readUnsignedShort() else { return nil }
        let count = Int(len)
        guard offset + count <= data.count else { return nil }
        let sub = data.subdata(in: (data.startIndex + offset)..<(data.startIndex + offset + count))
        offset += count
        return String(data: sub, encoding: .utf8) ?? ""
    }
}
