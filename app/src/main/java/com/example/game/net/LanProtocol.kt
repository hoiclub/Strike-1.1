package com.example.game.net

import com.example.game.engine.HostCombatantSnapshot
import com.example.game.engine.HostGrenadeSnapshot
import com.example.game.engine.HostHostageSnapshot
import com.example.game.engine.HostPickupSnapshot
import com.example.game.engine.HostSmokeSnapshot
import com.example.game.engine.HostSnapshotData
import com.example.game.engine.KillFeedEntry
import com.example.game.engine.LanActionEvent
import com.example.game.engine.LanActionType
import com.example.game.engine.LanFxEvent
import com.example.game.engine.RemoteHumanInput
import com.example.game.engine.RoundPhase
import com.example.game.model.BotDifficulty
import com.example.game.model.CosplayArchetype
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException

object LanProtocol {
    const val MAGIC = 0x484C3130 // "HL10"
    private const val MAX_PACKET_BYTES = 1_048_576

    const val MSG_JOIN_REQ = 1
    const val MSG_JOIN_ACCEPT = 2
    const val MSG_LOBBY_STATE = 3
    const val MSG_TEAM_CHANGE = 4
    const val MSG_START_MATCH = 5
    const val MSG_CLIENT_INPUT = 6
    const val MSG_CLIENT_ACTION = 7
    const val MSG_SNAPSHOT = 8
    const val MSG_PING = 9
    const val MSG_PONG = 10
    const val MSG_LEAVE = 11

    fun writePacket(out: DataOutputStream, type: Int, payload: ByteArray) {
        synchronized(out) {
            out.writeInt(MAGIC)
            out.writeByte(type)
            out.writeInt(payload.size)
            if (payload.isNotEmpty()) {
                out.write(payload)
            }
            out.flush()
        }
    }

    fun readPacket(inp: DataInputStream): Pair<Int, ByteArray>? {
        return try {
            val magic = inp.readInt()
            if (magic != MAGIC) throw IOException("Invalid LAN packet magic: $magic")
            val type = inp.readUnsignedByte()
            val len = inp.readInt()
            if (len < 0 || len > MAX_PACKET_BYTES) {
                throw IOException("Invalid LAN packet length: $len")
            }
            val payload = ByteArray(len)
            if (len > 0) {
                inp.readFully(payload)
            }
            type to payload
        } catch (_: EOFException) {
            null
        }
    }

    fun encodeJoinReq(name: String, preferredTeam: Team): ByteArray {
        val baos = ByteArrayOutputStream(64)
        DataOutputStream(baos).use { d ->
            d.writeUTF(name.take(24))
            d.writeByte(preferredTeam.ordinal)
        }
        return baos.toByteArray()
    }

    fun decodeJoinReq(bytes: ByteArray): Pair<String, Team> {
        return DataInputStream(ByteArrayInputStream(bytes)).use { d ->
            val name = d.readUTF().ifBlank { "Player" }
            val ord = d.readUnsignedByte()
            val team = Team.entries.getOrElse(ord) { Team.COUNTER_TERRORIST }
            name to team
        }
    }

    fun encodeIntPayload(value: Int): ByteArray {
        val baos = ByteArrayOutputStream(4)
        DataOutputStream(baos).use { it.writeInt(value) }
        return baos.toByteArray()
    }

    fun decodeIntPayload(bytes: ByteArray): Int {
        return DataInputStream(ByteArrayInputStream(bytes)).use { it.readInt() }
    }

    fun encodeLobbyState(state: LanLobbyState): ByteArray {
        val baos = ByteArrayOutputStream(512)
        DataOutputStream(baos).use { d ->
            d.writeUTF(state.roomName)
            d.writeUTF(state.hostIp)
            d.writeInt(state.tcpPort)
            writeMatchSetup(d, state.setup)
            writeLobbyPlayers(d, state.players)
        }
        return baos.toByteArray()
    }

    fun decodeLobbyState(bytes: ByteArray): LanLobbyState {
        return DataInputStream(ByteArrayInputStream(bytes)).use { d ->
            val roomName = d.readUTF().ifBlank { "Phòng Half-life 1.0" }
            val hostIp = d.readUTF().ifBlank { "127.0.0.1" }
            val tcpPort = d.readInt()
            val setup = readMatchSetup(d)
            val players = readLobbyPlayers(d)
            LanLobbyState(
                roomName = roomName,
                hostIp = hostIp,
                tcpPort = tcpPort,
                setup = setup,
                players = players
            )
        }
    }

    fun encodeStartPayload(payload: LanMatchStartPayload): ByteArray {
        val baos = ByteArrayOutputStream(512)
        DataOutputStream(baos).use { d ->
            d.writeInt(payload.assignedPlayerId)
            writeMatchSetup(d, payload.setup)
            writeLobbyPlayers(d, payload.lobbyPlayers)
        }
        return baos.toByteArray()
    }

    fun decodeStartPayload(bytes: ByteArray): LanMatchStartPayload {
        return DataInputStream(ByteArrayInputStream(bytes)).use { d ->
            val assignedId = d.readInt()
            val setup = readMatchSetup(d)
            val players = readLobbyPlayers(d)
            LanMatchStartPayload(
                assignedPlayerId = assignedId,
                setup = setup,
                lobbyPlayers = players
            )
        }
    }

    private fun writeMatchSetup(d: DataOutputStream, s: MatchSetupConfig) {
        d.writeByte(s.map.ordinal)
        d.writeByte(s.mode.ordinal)
        d.writeByte(s.playerTeam.ordinal)
        d.writeByte(s.difficulty.ordinal)
        d.writeInt(s.ctBots)
        d.writeInt(s.terroristBots)
        d.writeInt(s.startingMoney)
        d.writeInt(s.roundTimeSec)
        d.writeInt(s.maxRounds)
        d.writeInt(s.fragLimit)
    }

    private fun readMatchSetup(d: DataInputStream): MatchSetupConfig {
        val mapOrd = d.readUnsignedByte()
        val modeOrd = d.readUnsignedByte()
        val teamOrd = d.readUnsignedByte()
        val diffOrd = d.readUnsignedByte()
        val ctBots = d.readInt()
        val tBots = d.readInt()
        val money = d.readInt()
        val roundSec = d.readInt()
        val maxRounds = d.readInt()
        val fragLimit = d.readInt()
        return MatchSetupConfig(
            map = GameMap.entries.getOrElse(mapOrd) { GameMap.CS_ITALY },
            mode = GameMode.entries.getOrElse(modeOrd) { GameMode.CLASSIC_RESCUE },
            playerTeam = Team.entries.getOrElse(teamOrd) { Team.COUNTER_TERRORIST },
            difficulty = BotDifficulty.entries.getOrElse(diffOrd) { BotDifficulty.NORMAL },
            ctBots = ctBots,
            terroristBots = tBots,
            startingMoney = money,
            roundTimeSec = roundSec,
            maxRounds = maxRounds,
            fragLimit = fragLimit
        )
    }

    private fun writeLobbyPlayers(d: DataOutputStream, players: List<LanLobbyPlayer>) {
        d.writeInt(players.size)
        for (p in players) {
            d.writeInt(p.playerId)
            d.writeUTF(p.name)
            d.writeByte(p.team.ordinal)
            d.writeBoolean(p.isHost)
        }
    }

    private fun readLobbyPlayers(d: DataInputStream): List<LanLobbyPlayer> {
        val count = d.readInt().coerceIn(0, 64)
        val list = ArrayList<LanLobbyPlayer>(count)
        for (i in 0 until count) {
            val id = d.readInt()
            val name = d.readUTF().ifBlank { "Player" }
            val teamOrd = d.readUnsignedByte()
            val isHost = d.readBoolean()
            list.add(
                LanLobbyPlayer(
                    playerId = id,
                    name = name,
                    team = Team.entries.getOrElse(teamOrd) { Team.COUNTER_TERRORIST },
                    isHost = isHost
                )
            )
        }
        return list
    }

    fun encodeClientInput(inp: RemoteHumanInput): ByteArray {
        val baos = ByteArrayOutputStream(20)
        DataOutputStream(baos).use { d ->
            d.writeFloat(inp.moveX)
            d.writeFloat(inp.moveY)
            d.writeFloat(inp.yawDeg)
            d.writeFloat(inp.pitchDeg)
            val flags = (if (inp.fireHeld) 1 else 0) or
                (if (inp.jumpQueued) 2 else 0) or
                (if (inp.crouchToggled) 4 else 0)
            d.writeByte(flags)
        }
        return baos.toByteArray()
    }

    fun decodeClientInput(bytes: ByteArray): RemoteHumanInput {
        return DataInputStream(ByteArrayInputStream(bytes)).use { d ->
            val mx = d.readFloat()
            val my = d.readFloat()
            val yaw = d.readFloat()
            val pitch = d.readFloat()
            val flags = d.readUnsignedByte()
            RemoteHumanInput(
                moveX = mx,
                moveY = my,
                yawDeg = yaw,
                pitchDeg = pitch,
                fireHeld = (flags and 1) != 0,
                jumpQueued = (flags and 2) != 0,
                crouchToggled = (flags and 4) != 0
            )
        }
    }

    fun encodeClientAction(action: LanActionEvent): ByteArray {
        val baos = ByteArrayOutputStream(8)
        DataOutputStream(baos).use { d ->
            d.writeInt(action.type.ordinal)
            d.writeInt(action.arg0)
        }
        return baos.toByteArray()
    }

    fun decodeClientAction(bytes: ByteArray): LanActionEvent {
        return DataInputStream(ByteArrayInputStream(bytes)).use { d ->
            val ord = d.readInt().coerceIn(0, LanActionType.entries.lastIndex)
            val arg0 = d.readInt()
            LanActionEvent(LanActionType.entries[ord], arg0)
        }
    }

    fun encodeHostSnapshot(snap: HostSnapshotData): ByteArray {
        val baos = ByteArrayOutputStream(4096)
        DataOutputStream(baos).use { d ->
            d.writeInt(snap.roundNumber)
            d.writeInt(snap.ctScore)
            d.writeInt(snap.tScore)
            d.writeByte(snap.roundPhase.ordinal)
            d.writeFloat(snap.phaseTimerSec)
            d.writeFloat(snap.buyTimeLeftSec)
            d.writeUTF(snap.bannerTitle)
            d.writeUTF(snap.bannerSubtitle)

            d.writeShort(snap.combatants.size)
            for (c in snap.combatants) {
                d.writeInt(c.id)
                d.writeUTF(c.name)
                d.writeByte(c.team.ordinal)
                d.writeByte(c.archetype.ordinal)
                d.writeBoolean(c.isRemoteHuman)
                d.writeFloat(c.x); d.writeFloat(c.y); d.writeFloat(c.z)
                d.writeFloat(c.vx); d.writeFloat(c.vy); d.writeFloat(c.vz)
                d.writeFloat(c.yawDeg); d.writeFloat(c.pitchDeg); d.writeFloat(c.bodyYawDeg)
                val flags = (if (c.onGround) 1 else 0) or
                    (if (c.crouching) 2 else 0) or
                    (if (c.alive) 4 else 0) or
                    (if (c.hasHelmet) 8 else 0) or
                    (if (c.primarySilenced) 16 else 0) or
                    (if (c.secondarySilenced) 32 else 0) or
                    (if (c.deathFallBackward) 64 else 0)
                d.writeByte(flags)
                d.writeFloat(c.crouchBlend)
                d.writeFloat(c.moveBlend)
                d.writeFloat(c.aimBlend)
                d.writeFloat(c.walkCycle)
                d.writeShort(c.health)
                d.writeShort(c.armor)
                d.writeInt(c.money)
                d.writeShort(c.kills)
                d.writeShort(c.deaths)
                d.writeByte(c.primaryType?.ordinal ?: -1)
                d.writeShort(c.primaryClip)
                d.writeShort(c.primaryReserve)
                d.writeByte(c.secondaryType?.ordinal ?: -1)
                d.writeShort(c.secondaryClip)
                d.writeShort(c.secondaryReserve)
                d.writeByte(c.activeSlot.ordinal)
                d.writeByte(c.preferredGrenadeType.ordinal)
                d.writeByte(c.heCount)
                d.writeByte(c.smokeCount)
                d.writeByte(c.scopeLevel)
                d.writeFloat(c.shootStanceTimer)
                d.writeFloat(c.muzzleFlashTimer)
                d.writeFloat(c.hurtFlashTimer)
                d.writeFloat(c.deathCorpseTimerSec)
                d.writeFloat(c.deathElapsedSec)
                d.writeFloat(c.deathSideRollDeg)
                d.writeFloat(c.reloadTimerSec)
                d.writeFloat(c.respawnTimerSec)
            }

            d.writeShort(snap.hostages.size)
            for (h in snap.hostages) {
                d.writeInt(h.id)
                d.writeFloat(h.x); d.writeFloat(h.y); d.writeFloat(h.z)
                d.writeFloat(h.yawDeg)
                d.writeInt(h.followingPlayerId ?: -1)
                d.writeBoolean(h.rescued)
                d.writeBoolean(h.alive)
                d.writeFloat(h.walkCycle)
            }

            d.writeShort(snap.pickups.size)
            for (p in snap.pickups) {
                d.writeInt(p.id)
                d.writeFloat(p.cooldownSec)
                d.writeBoolean(p.isDropped)
                if (p.isDropped) {
                    d.writeFloat(p.x); d.writeFloat(p.y); d.writeFloat(p.z)
                    d.writeByte(p.kind.ordinal)
                    d.writeByte(p.weaponType?.ordinal ?: -1)
                    d.writeFloat(p.yawDeg)
                    d.writeShort(p.clipAmmo)
                    d.writeShort(p.reserveAmmo)
                    d.writeBoolean(p.silenced)
                }
            }

            d.writeShort(snap.grenades.size)
            for (g in snap.grenades) {
                d.writeInt(g.id)
                d.writeInt(g.ownerId)
                d.writeByte(g.ownerTeam.ordinal)
                d.writeByte(g.type.ordinal)
                d.writeFloat(g.x); d.writeFloat(g.y); d.writeFloat(g.z)
                d.writeFloat(g.vx); d.writeFloat(g.vy); d.writeFloat(g.vz)
                d.writeFloat(g.fuseSec)
            }

            d.writeShort(snap.smokes.size)
            for (s in snap.smokes) {
                d.writeInt(s.id)
                d.writeFloat(s.x); d.writeFloat(s.y); d.writeFloat(s.z)
                d.writeFloat(s.radius)
                d.writeFloat(s.lifeSec)
                d.writeFloat(s.maxLifeSec)
            }

            d.writeShort(snap.killFeed.size)
            for (kf in snap.killFeed) {
                d.writeLong(kf.id)
                d.writeUTF(kf.killerName)
                d.writeByte(kf.killerTeam.ordinal)
                d.writeUTF(kf.victimName)
                d.writeByte(kf.victimTeam.ordinal)
                d.writeUTF(kf.weaponCode)
                d.writeBoolean(kf.isHeadshot)
                d.writeLong(kf.timestampMs)
            }

            d.writeShort(snap.fxEvents.size)
            for (fx in snap.fxEvents) {
                d.writeByte(fx.kind)
                d.writeFloat(fx.x1); d.writeFloat(fx.y1); d.writeFloat(fx.z1)
                d.writeFloat(fx.x2); d.writeFloat(fx.y2); d.writeFloat(fx.z2)
                d.writeInt(fx.arg0)
                d.writeInt(fx.arg1)
                d.writeFloat(fx.volume)
            }
        }
        return baos.toByteArray()
    }

    fun decodeHostSnapshot(bytes: ByteArray): HostSnapshotData {
        return DataInputStream(ByteArrayInputStream(bytes)).use { d ->
            val roundNumber = d.readInt()
            val ctScore = d.readInt()
            val tScore = d.readInt()
            val roundPhase = RoundPhase.entries[d.readUnsignedByte().coerceIn(0, RoundPhase.entries.lastIndex)]
            val phaseTimerSec = d.readFloat()
            val buyTimeLeftSec = d.readFloat()
            val bannerTitle = d.readUTF()
            val bannerSubtitle = d.readUTF()

            val cCount = d.readUnsignedShort()
            val combatants = ArrayList<HostCombatantSnapshot>(cCount)
            for (i in 0 until cCount) {
                val id = d.readInt()
                val name = d.readUTF()
                val team = Team.entries[d.readUnsignedByte().coerceIn(0, Team.entries.lastIndex)]
                val archetype = CosplayArchetype.entries[d.readUnsignedByte().coerceIn(0, CosplayArchetype.entries.lastIndex)]
                val isRemoteHuman = d.readBoolean()
                val x = d.readFloat(); val y = d.readFloat(); val z = d.readFloat()
                val vx = d.readFloat(); val vy = d.readFloat(); val vz = d.readFloat()
                val yawDeg = d.readFloat(); val pitchDeg = d.readFloat(); val bodyYawDeg = d.readFloat()
                val flags = d.readUnsignedByte()
                val crouchBlend = d.readFloat()
                val moveBlend = d.readFloat()
                val aimBlend = d.readFloat()
                val walkCycle = d.readFloat()
                val health = d.readShort().toInt()
                val armor = d.readShort().toInt()
                val money = d.readInt()
                val kills = d.readShort().toInt()
                val deaths = d.readShort().toInt()
                val primOrd = d.readByte().toInt()
                val primClip = d.readShort().toInt()
                val primRes = d.readShort().toInt()
                val secOrd = d.readByte().toInt()
                val secClip = d.readShort().toInt()
                val secRes = d.readShort().toInt()
                val activeSlot = WeaponSlot.entries[d.readUnsignedByte().coerceIn(0, WeaponSlot.entries.lastIndex)]
                val prefGrenOrd = d.readUnsignedByte().coerceIn(0, WeaponType.entries.lastIndex)
                val heCount = d.readUnsignedByte()
                val smokeCount = d.readUnsignedByte()
                val scopeLevel = d.readUnsignedByte()
                val shootStance = d.readFloat()
                val muzzleFlash = d.readFloat()
                val hurtFlash = d.readFloat()
                val corpseTimer = d.readFloat()
                val deathElapsed = d.readFloat()
                val deathSideRoll = d.readFloat()
                val reloadTimer = d.readFloat()
                val respawnTimer = d.readFloat()

                combatants.add(
                    HostCombatantSnapshot(
                        id = id,
                        name = name,
                        team = team,
                        archetype = archetype,
                        isRemoteHuman = isRemoteHuman,
                        x = x, y = y, z = z,
                        vx = vx, vy = vy, vz = vz,
                        yawDeg = yawDeg, pitchDeg = pitchDeg, bodyYawDeg = bodyYawDeg,
                        onGround = (flags and 1) != 0,
                        crouching = (flags and 2) != 0,
                        crouchBlend = crouchBlend,
                        moveBlend = moveBlend,
                        aimBlend = aimBlend,
                        walkCycle = walkCycle,
                        alive = (flags and 4) != 0,
                        health = health,
                        armor = armor,
                        hasHelmet = (flags and 8) != 0,
                        money = money,
                        kills = kills,
                        deaths = deaths,
                        primaryType = WeaponType.entries.getOrNull(primOrd),
                        primaryClip = primClip,
                        primaryReserve = primRes,
                        primarySilenced = (flags and 16) != 0,
                        secondaryType = WeaponType.entries.getOrNull(secOrd),
                        secondaryClip = secClip,
                        secondaryReserve = secRes,
                        secondarySilenced = (flags and 32) != 0,
                        activeSlot = activeSlot,
                        preferredGrenadeType = WeaponType.entries[prefGrenOrd],
                        heCount = heCount,
                        smokeCount = smokeCount,
                        scopeLevel = scopeLevel,
                        shootStanceTimer = shootStance,
                        muzzleFlashTimer = muzzleFlash,
                        hurtFlashTimer = hurtFlash,
                        deathCorpseTimerSec = corpseTimer,
                        deathElapsedSec = deathElapsed,
                        deathFallBackward = (flags and 64) != 0,
                        deathSideRollDeg = deathSideRoll,
                        reloadTimerSec = reloadTimer,
                        respawnTimerSec = respawnTimer
                    )
                )
            }

            val hCount = d.readUnsignedShort()
            val hostages = ArrayList<HostHostageSnapshot>(hCount)
            for (i in 0 until hCount) {
                val hid = d.readInt()
                val hx = d.readFloat(); val hy = d.readFloat(); val hz = d.readFloat()
                val hyaw = d.readFloat()
                val followId = d.readInt().let { if (it < 0) null else it }
                val rescued = d.readBoolean()
                val alive = d.readBoolean()
                val wc = d.readFloat()
                hostages.add(HostHostageSnapshot(hid, hx, hy, hz, hyaw, followId, rescued, alive, wc))
            }

            val pCount = d.readUnsignedShort()
            val pickups = ArrayList<HostPickupSnapshot>(pCount)
            for (i in 0 until pCount) {
                val pid = d.readInt()
                val cd = d.readFloat()
                val dropped = d.readBoolean()
                if (dropped) {
                    val px = d.readFloat(); val py = d.readFloat(); val pz = d.readFloat()
                    val pKind = com.example.game.map.PickupKind.entries[d.readUnsignedByte().coerceIn(0, com.example.game.map.PickupKind.entries.lastIndex)]
                    val wOrd = d.readByte().toInt()
                    val wt = WeaponType.entries.getOrNull(wOrd)
                    val yaw = d.readFloat()
                    val clip = d.readShort().toInt()
                    val res = d.readShort().toInt()
                    val sil = d.readBoolean()
                    pickups.add(HostPickupSnapshot(pid, cd, true, px, py, pz, pKind, wt, yaw, clip, res, sil))
                } else {
                    pickups.add(HostPickupSnapshot(pid, cd))
                }
            }

            val gCount = d.readUnsignedShort()
            val grenades = ArrayList<HostGrenadeSnapshot>(gCount)
            for (i in 0 until gCount) {
                val gid = d.readInt()
                val oid = d.readInt()
                val oteam = Team.entries[d.readUnsignedByte().coerceIn(0, Team.entries.lastIndex)]
                val gtype = WeaponType.entries[d.readUnsignedByte().coerceIn(0, WeaponType.entries.lastIndex)]
                val gx = d.readFloat(); val gy = d.readFloat(); val gz = d.readFloat()
                val gvx = d.readFloat(); val gvy = d.readFloat(); val gvz = d.readFloat()
                val fuse = d.readFloat()
                grenades.add(HostGrenadeSnapshot(gid, oid, oteam, gtype, gx, gy, gz, gvx, gvy, gvz, fuse))
            }

            val sCount = d.readUnsignedShort()
            val smokes = ArrayList<HostSmokeSnapshot>(sCount)
            for (i in 0 until sCount) {
                smokes.add(
                    HostSmokeSnapshot(
                        id = d.readInt(),
                        x = d.readFloat(), y = d.readFloat(), z = d.readFloat(),
                        radius = d.readFloat(),
                        lifeSec = d.readFloat(),
                        maxLifeSec = d.readFloat()
                    )
                )
            }

            val kfCount = d.readUnsignedShort()
            val killFeed = ArrayList<KillFeedEntry>(kfCount)
            for (i in 0 until kfCount) {
                killFeed.add(
                    KillFeedEntry(
                        id = d.readLong(),
                        killerName = d.readUTF(),
                        killerTeam = Team.entries[d.readUnsignedByte().coerceIn(0, Team.entries.lastIndex)],
                        victimName = d.readUTF(),
                        victimTeam = Team.entries[d.readUnsignedByte().coerceIn(0, Team.entries.lastIndex)],
                        weaponCode = d.readUTF(),
                        isHeadshot = d.readBoolean(),
                        timestampMs = d.readLong()
                    )
                )
            }

            val fxCount = d.readUnsignedShort()
            val fxList = ArrayList<LanFxEvent>(fxCount)
            for (i in 0 until fxCount) {
                fxList.add(
                    LanFxEvent(
                        kind = d.readUnsignedByte(),
                        x1 = d.readFloat(), y1 = d.readFloat(), z1 = d.readFloat(),
                        x2 = d.readFloat(), y2 = d.readFloat(), z2 = d.readFloat(),
                        arg0 = d.readInt(),
                        arg1 = d.readInt(),
                        volume = d.readFloat()
                    )
                )
            }

            HostSnapshotData(
                roundNumber = roundNumber,
                ctScore = ctScore,
                tScore = tScore,
                roundPhase = roundPhase,
                phaseTimerSec = phaseTimerSec,
                buyTimeLeftSec = buyTimeLeftSec,
                bannerTitle = bannerTitle,
                bannerSubtitle = bannerSubtitle,
                combatants = combatants,
                hostages = hostages,
                pickups = pickups,
                grenades = grenades,
                smokes = smokes,
                killFeed = killFeed,
                fxEvents = fxList
            )
        }
    }
}
