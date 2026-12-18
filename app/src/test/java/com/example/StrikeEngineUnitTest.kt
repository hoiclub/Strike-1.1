package com.example

import com.example.game.audio.RetroSoundEngine
import com.example.game.engine.BotController
import com.example.game.engine.GameEngine
import com.example.game.engine.HitZone
import com.example.game.engine.LanActionEvent
import com.example.game.engine.LanActionType
import com.example.game.engine.PhysicsAndRaycast
import com.example.game.engine.RemoteHumanInput
import com.example.game.engine.RoundPhase
import com.example.game.engine.SmokeCloudEntity
import com.example.game.engine.SpectatorMode
import com.example.game.map.AssaultMapBuilder
import com.example.game.map.DeathmatchMapBuilder
import com.example.game.map.Dust2MapBuilder
import com.example.game.map.IceworldMapBuilder
import com.example.game.map.ItalyMapBuilder
import com.example.game.map.MansionMapBuilder
import com.example.game.map.ObjMapLoader
import com.example.game.map.PickupKind
import com.example.game.model.CosplayArchetype
import com.example.game.model.GameMap
import com.example.game.model.GameMode
import com.example.game.model.MatchSetupConfig
import com.example.game.model.Team
import com.example.game.model.WeaponInstance
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponType
import com.example.game.net.LanLobbyPlayer
import com.example.game.net.LanLobbyState
import com.example.game.net.LanProtocol
import com.example.game.render.BodyVariant
import com.example.game.render.DynamicMeshShape
import com.example.game.render.FaceVariant
import com.example.game.render.MeshPrimitives
import org.junit.Assert.*
import org.junit.Test
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.ServerSocket
import java.net.Socket

class StrikeEngineUnitTest {

    @Test
    fun `italy map loads real obj mesh with 0x87CEEB sky, hostages, stairs, and mesh collision`() {
        val objFile = listOf(
            java.io.File("public/assets/aistudio/cs_italy_658e0126.txt"),
            java.io.File("../public/assets/aistudio/cs_italy_658e0126.txt")
        ).first { it.exists() }

        val objMesh = objFile.inputStream().buffered().use { ObjMapLoader.parse(it) }
        assertTrue("Expected > 15000 triangles in cs_italy OBJ", objMesh.triCount > 15_000)
        assertEquals(0.0f, objMesh.minY, 0.001f)
        assertEquals(1.0f, objMesh.scaleApplied, 0.05f)

        val renderBuf = objMesh.createRenderBuffer()
        assertEquals(objMesh.vertexCount * com.example.game.map.ObjMapMesh.OBJ_STRIDE_FLOATS, renderBuf.capacity())
        val matCounts = HashMap<Int, Int>()
        for (vIdx in 0 until objMesh.vertexCount) {
            val base = vIdx * com.example.game.map.ObjMapMesh.OBJ_STRIDE_FLOATS
            val r = renderBuf.get(base + 8)
            val g = renderBuf.get(base + 9)
            val b = renderBuf.get(base + 10)
            val mk = kotlin.math.round(renderBuf.get(base + 11) * 10f).toInt()
            assertTrue("Invalid vertex RGB ($r,$g,$b)", r in 0f..1f && g in 0f..1f && b in 0f..1f)
            matCounts[mk] = (matCounts[mk] ?: 0) + 1
        }
        assertTrue("Expected terracotta roofs", (matCounts[2] ?: 0) > 1500)
        assertTrue("Expected cobblestone streets/plinths", (matCounts[4] ?: 0) > 3000)
        assertTrue("Expected wood crates/stalls/doors", (matCounts[6] ?: 0) > 600)
        assertTrue("Expected indoor hardwood floors/eaves", (matCounts[7] ?: 0) > 80)
        assertTrue("Expected realistic woven market awnings", (matCounts[8] ?: 0) > 50)
        assertTrue("Expected wrought iron railings", (matCounts[9] ?: 0) > 500)
        assertTrue("Expected weathered stone/wood stairs", (matCounts[10] ?: 0) > 500)
        assertTrue("Expected blue Market canopy tarp", (matCounts[11] ?: 0) > 10)
        assertTrue("Expected stucco walls", (matCounts[0] ?: 0) > 3000)
        assertTrue("Expected glowing sconce/lamp geometry", (matCounts[15] ?: 0) > 100)
        assertTrue("Expected Italian wall paintings buffer", objMesh.paintingBatches.isNotEmpty() && objMesh.createPaintingBuffer() != null)

        // Verify multiple distinct stucco house colors exist and all key crates classify as wood (mk == 6)
        val stuccoColors = HashSet<Triple<Int, Int, Int>>()
        val stride = com.example.game.map.ObjMapMesh.OBJ_STRIDE_FLOATS
        var ctCrate1Wood = 0
        var ctMidLWood = 0
        var tSpawnCrateWood = 0
        var aptCrateTopWood = 0
        var aptCrateTopNonWood = 0
        var hostageF2CrateFloorTris = 0
        var lowerMarketRoofTerracottaTris = 0
        var ctRampCobbleTris = 0
        var ctRampStairTris = 0
        var realStairTris = 0
        var ctLeftRampCobbleTris = 0
        var ctLeftRampBadTris = 0
        var nhaHoaTerracottaFloorTris = 0
        var longArchSoffitBadTris = 0
        for (i in 0 until objMesh.triCount) {
            val base = i * stride * 3
            val ax = renderBuf.get(base); val ay = renderBuf.get(base + 1); val az = renderBuf.get(base + 2)
            val bx = renderBuf.get(base + stride); val by = renderBuf.get(base + stride + 1); val bz = renderBuf.get(base + stride + 2)
            val cx = renderBuf.get(base + stride * 2); val cy = renderBuf.get(base + stride * 2 + 1); val cz = renderBuf.get(base + stride * 2 + 2)
            val ny = renderBuf.get(base + 4)
            val r = renderBuf.get(base + 8); val g = renderBuf.get(base + 9); val b = renderBuf.get(base + 10)
            val mk = kotlin.math.round(renderBuf.get(base + 11) * 10f).toInt()
            if (mk == 0) {
                stuccoColors.add(Triple((r * 25f).toInt(), (g * 25f).toInt(), (b * 25f).toInt()))
            }
            val mx = (ax + bx + cx) / 3f
            val my = (ay + by + cy) / 3f
            val mz = (az + bz + cz) / 3f
            if (mx in -28.0f..-25.0f && mz in 60.0f..63.0f && my in 0.5f..2.6f && mk == 6) ctCrate1Wood++
            if (mx in -10.2f..-5.2f && mz in 27.6f..32.6f && my in 2.4f..4.8f && mk == 6) ctMidLWood++
            if (mx in 10.50f..13.05f && mz in -60.20f..-57.65f && my in 6.2f..8.7f && mk == 6) tSpawnCrateWood++
            if (mx in -29.3f..-28.4f && mz in -34.0f..-33.1f && my in 2.95f..3.15f && ny > 0.88f) {
                if (mk == 6) aptCrateTopWood++ else aptCrateTopNonWood++
            }
            if (mx in 14.5f..25.0f && mz in -64.5f..-55.0f && my in 9.1f..9.6f && ny > 0.8f && mk == 6) {
                hostageF2CrateFloorTris++
            }
            if (mx in -15.0f..15.0f && mz in -20.0f..25.0f && my in 4.75f..9.5f && ny in 0.25f..0.99f && mk == 2) {
                lowerMarketRoofTerracottaTris++
            }
            val ux = bx - ax; val uy = by - ay; val uz = bz - az
            val vx = cx - ax; val vy = cy - ay; val vz = cz - az
            val fnx = uy * vz - uz * vy
            val fny = uz * vx - ux * vz
            val fnz = ux * vy - uy * vx
            val fLen = kotlin.math.sqrt(fnx * fnx + fny * fny + fnz * fnz)
            val faceNy = if (fLen > 1e-6f) fny / fLen else ny
            if (mx in -23.0f..-6.0f && mz in -28.0f..-4.0f && my in 5.9f..6.5f && faceNy > 0.8f && mk == 2) {
                nhaHoaTerracottaFloorTris++
            }
            if (mx in 17.5f..21.5f && mz in -13.1f..-11.3f && my in 4.4f..5.8f && faceNy in -0.95f..-0.25f && (mk == 3 || mk == 0)) {
                longArchSoffitBadTris++
            }
            val inCtLeftRamp = mx in -26.0f..-18.0f && mz in 18.0f..34.0f && my in 0.05f..2.0f && faceNy in 0.85f..0.991f
            val inCtRightRamp = mx in -17.0f..-7.0f && mz in 18.0f..34.0f && my in 0.05f..2.0f && faceNy in 0.85f..0.991f
            if (inCtLeftRamp) {
                if (mk == 4) ctLeftRampCobbleTris++ else ctLeftRampBadTris++
            }
            if (inCtLeftRamp || inCtRightRamp) {
                if (mk == 4) ctRampCobbleTris++
                if (mk == 10 || mk == 1) ctRampStairTris++
            }
            if (mk == 10) realStairTris++
        }
        assertEquals("Nhà Hoa floor and bridge must never use terracotta roof tile", 0, nhaHoaTerracottaFloorTris)
        assertEquals("Long A arch soffit must use consistent stone trim, not ceiling/stucco", 0, longArchSoffitBadTris)
        assertTrue("Expected diverse Mediterranean house stucco colors, found ${stuccoColors.size}", stuccoColors.size >= 6)
        assertTrue("Expected CT_CRATE1 faces as wood", ctCrate1Wood >= 6)
        assertTrue("Expected CT_MID_L cluster faces as wood, got $ctMidLWood", ctMidLWood >= 12)
        assertTrue("Expected T_SPAWN_CRATE faces as wood, got $tSpawnCrateWood", tSpawnCrateWood >= 6)
        assertTrue("Expected APT_CRATE top fully wood (wood=$aptCrateTopWood, nonWood=$aptCrateTopNonWood)", aptCrateTopWood >= 2 && aptCrateTopNonWood == 0)
        assertEquals("Indoor Hostage House F2 floor must not use crate wood texture", 0, hostageF2CrateFloorTris)
        assertTrue("Expected Market/Mid roofs (4.75-9.5m) as terracotta, got $lowerMarketRoofTerracottaTris", lowerMarketRoofTerracottaTris >= 30)
        assertTrue("Expected CT left ramp 100% cobblestone (cobble=$ctLeftRampCobbleTris, bad=$ctLeftRampBadTris)", ctLeftRampCobbleTris >= 10 && ctLeftRampBadTris == 0)
        assertTrue("Expected CT sloped ramps to match cobblestone road (cobble=$ctRampCobbleTris, bad=$ctRampStairTris)", ctRampCobbleTris >= 30 && ctRampStairTris == 0)
        assertTrue("Expected genuine staircase triangles, got $realStairTris", realStairTris >= 100)

        val italy = ItalyMapBuilder.build(objMesh)
        assertTrue("Manual block geometry must be removed for cs_italy", italy.blocks.isEmpty())
        assertSame(objMesh, italy.objMesh)
        assertEquals(0.608f, italy.skyTopColor[0], 0.005f)
        assertEquals(0.729f, italy.skyTopColor[1], 0.005f)
        assertEquals(0.820f, italy.skyTopColor[2], 0.005f)

        // 3 upstairs hostages inside Hostage House Floor 2 (X=14..24, Z=-64..-55, Y~9.35m)
        assertEquals(3, italy.hostages.size)
        assertEquals(3, italy.hostages.count { it.y in 9.1f..9.7f && it.x in 14f..24f && it.z in -64f..-55f })
        assertNotNull(italy.rescueZone)
        assertTrue(italy.buyZones.size >= 2)
        assertTrue(italy.waypoints.size >= 34)
        assertTrue(ItalyMapBuilder.radarRegions.size >= 11)

        // Verify BFS reachability of every waypoint from CT Spawn (0) + clear LOS against real OBJ triangles
        val visited = HashSet<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(0)
        visited.add(0)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            italy.waypoints[cur].neighbors.forEach { nid ->
                assertTrue("Invalid neighbor $nid", nid in italy.waypoints.indices)
                assertTrue(
                    "Blocked path between ${italy.waypoints[cur].tag} and ${italy.waypoints[nid].tag}",
                    PhysicsAndRaycast.hasLineOfSight(
                        italy.waypoints[cur].x, italy.waypoints[cur].y + 1.2f, italy.waypoints[cur].z,
                        italy.waypoints[nid].x, italy.waypoints[nid].y + 1.2f, italy.waypoints[nid].z,
                        italy.blocks,
                        italy.objMesh
                    )
                )
                if (visited.add(nid)) queue.add(nid)
            }
        }
        assertEquals(italy.waypoints.size, visited.size)

        // Verify real OBJ floor elevations at key cs_italy areas
        val ctFloor = PhysicsAndRaycast.findFloorBelow(-17.0f, 1.5f, 42.0f, 0.35f, italy.blocks, italy.objMesh)
        assertEquals(0.0f, ctFloor, 0.15f)
        val marketFloor = PhysicsAndRaycast.findFloorBelow(8.0f, 3.5f, 8.0f, 0.35f, italy.blocks, italy.objMesh)
        assertTrue("Expected Market floor ~2.0-2.3m, was $marketFloor", marketFloor in 1.9f..2.4f)
        val tSpawnFloor = PhysicsAndRaycast.findFloorBelow(6.0f, 7.5f, -54.0f, 0.35f, italy.blocks, italy.objMesh)
        assertTrue("Expected T Spawn floor ~6.1m, was $tSpawnFloor", tSpawnFloor in 5.9f..6.3f)
        val hostageF2Floor = PhysicsAndRaycast.findFloorBelow(20.0f, 10.5f, -60.0f, 0.35f, italy.blocks, italy.objMesh)
        assertTrue("Expected Hostage House F2 ~9.35m, was $hostageF2Floor", hostageF2Floor in 9.1f..9.6f)

        // Physically walk a combatant along cs_italy OBJ routes & stairs
        fun assertCanWalkRoute(routeIds: List<Int>, label: String) {
            val start = italy.waypoints[routeIds.first()]
            val walker = com.example.game.engine.Combatant(
                id = 999,
                name = "Walker",
                isPlayer = false,
                team = Team.COUNTER_TERRORIST,
                archetype = CosplayArchetype.CT_SWAT_CAPTAIN
            ).apply {
                x = start.x
                y = start.y
                z = start.z
            }
            for (targetId in routeIds.drop(1)) {
                val target = italy.waypoints[targetId]
                var steps = 0
                while (steps < 600) {
                    val dx = target.x - walker.x
                    val dz = target.z - walker.z
                    val dist = kotlin.math.hypot(dx.toDouble(), dz.toDouble()).toFloat()
                    if (dist < 0.85f) break
                    PhysicsAndRaycast.moveAndCollide(
                        walker, (dx / dist) * 5.0f, (dz / dist) * 5.0f, false, 0.05f,
                        italy.blocks, italy.worldMinX, italy.worldMaxX, italy.worldMinZ, italy.worldMaxZ,
                        italy.objMesh
                    )
                    steps++
                }
                val rem = kotlin.math.hypot((target.x - walker.x).toDouble(), (target.z - walker.z).toDouble())
                assertTrue("$label stuck before ${target.tag} (rem=$rem, pos=${walker.x},${walker.y},${walker.z})", rem < 1.0f)
            }
        }
        assertCanWalkRoute(listOf(0, 1, 4, 5, 6, 7, 8, 9), "CT_To_Market_Ramp")
        assertCanWalkRoute(listOf(9, 10, 11, 13, 14, 15, 16, 17, 18, 19), "Market_LongA_TSpawn")
        assertCanWalkRoute(listOf(19, 44, 45, 46, 47, 48, 49, 50, 51), "TSpawn_HostageStairs_F2")
        assertCanWalkRoute(listOf(2, 28, 29, 30, 31, 32, 33), "CT_West_Apartments")

        // Verify chickens & zone HUD on CS_ITALY engine backed by real OBJ mesh
        val sound = RetroSoundEngine().apply { enabled = false }
        val italyEngine = GameEngine(
            MatchSetupConfig(map = GameMap.CS_ITALY, mode = GameMode.CLASSIC_RESCUE, terroristBots = 1, ctBots = 1),
            sound,
            preloadedObjMesh = objMesh
        )
        assertEquals(1.70f, italyEngine.player.eyeHeight(), 0.001f)
        assertEquals(3, italyEngine.chickens.size)
        assertTrue(italyEngine.chickens.all { it.x in 4.0f..12.0f && it.z in 3.0f..14.5f })
        assertEquals("CT Spawn", italyEngine.buildHudSnapshot().currentZoneName)

        italyEngine.player.x = 8.0f
        italyEngine.player.y = 2.08f
        italyEngine.player.z = 8.0f
        assertEquals("Khu Chợ (Market)", italyEngine.buildHudSnapshot().currentZoneName)

        italyEngine.player.x = 20.0f
        italyEngine.player.y = 9.38f
        italyEngine.player.z = -60.0f
        assertEquals("Nhà Con Tin (Hostage House)", italyEngine.buildHudSnapshot().currentZoneName)
    }

    @Test
    fun `deathmatch map has weapon and medkit pickups`() {
        val dm = DeathmatchMapBuilder.build()
        assertTrue(dm.pickups.any { it.weaponType == WeaponType.AWP })
        assertTrue(dm.pickups.size >= 8)
    }

    @Test
    fun `classic pc maps dust2, assault, and iceworld have valid spawns, buyzones, and waypoints`() {
        val dust2 = Dust2MapBuilder.build()
        val assault = AssaultMapBuilder.build()
        val iceworld = IceworldMapBuilder.build()

        listOf(dust2, assault, iceworld).forEach { map ->
            assertTrue("${map.mapType} missing T spawns", map.spawns.any { it.team == Team.TERRORIST })
            assertTrue("${map.mapType} missing CT spawns", map.spawns.any { it.team == Team.COUNTER_TERRORIST })
            assertTrue("${map.mapType} missing buy zones", map.buyZones.size >= 2)
            assertTrue("${map.mapType} insufficient waypoints", map.waypoints.size >= 12)
            map.waypoints.forEach { wp ->
                wp.neighbors.forEach { nid ->
                    assertTrue("Invalid neighbor $nid in ${map.mapType}", nid in map.waypoints.indices)
                }
            }
        }
        assertEquals(3, assault.hostages.size)
        assertNotNull(assault.rescueZone)
        assertTrue(iceworld.pickups.size >= 10)

        val sound = RetroSoundEngine().apply { enabled = false }
        GameMap.entries.forEach { mapEnum ->
            val engine = GameEngine(MatchSetupConfig(map = mapEnum, mode = mapEnum.defaultMode, terroristBots = 1, ctBots = 1), sound)
            assertEquals(mapEnum, engine.mapData.mapType)
        }
    }

    @Test
    fun `mansion map has 3 elevation layers, 4 hostages, pickups, and fully connected waypoints`() {
        val mansion = MansionMapBuilder.build()
        assertEquals(GameMap.CS_MANSION, mansion.mapType)
        assertEquals(4, mansion.hostages.size)
        assertTrue(mansion.hostages.any { it.y < -1.0f })
        assertTrue(mansion.hostages.any { it.y > 2.5f })
        assertNotNull(mansion.rescueZone)
        assertTrue(mansion.pickups.size >= 12)
        assertTrue(mansion.waypoints.size >= 38)

        // Verify all waypoint IDs are sequential and every node is reachable from CT Spawn (0)
        val visited = HashSet<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(0)
        visited.add(0)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (nid in mansion.waypoints[cur].neighbors) {
                assertTrue("Invalid neighbor $nid", nid in mansion.waypoints.indices)
                if (visited.add(nid)) queue.add(nid)
            }
        }
        assertEquals(mansion.waypoints.size, visited.size)

        // Verify underground floor detection returns -3.0f cleanly
        val ugFloor = PhysicsAndRaycast.findFloorBelow(0f, -2.5f, 10f, 0.35f, mansion.blocks)
        assertEquals(-3.0f, ugFloor, 0.05f)
    }

    @Test
    fun `classic economy buy menu enforces team restrictions and deducts cash`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 2,
                ctBots = 2,
                startingMoney = 16000
            ),
            sound
        )

        assertTrue(engine.canPlayerBuy())
        // CT cannot buy AK-47 in Classic mode
        assertFalse(engine.buyWeapon(WeaponType.AK47))
        // CT can buy M4A1 ($3100)
        assertTrue(engine.buyWeapon(WeaponType.M4A1))
        assertEquals(16000 - WeaponType.M4A1.price, engine.player.money)
        assertEquals(WeaponSlot.PRIMARY, engine.player.activeSlot)
        assertTrue(engine.buyKevlar(withHelmet = true))
        assertEquals(100, engine.player.armor)
        assertTrue(engine.player.hasHelmet)
    }

    @Test
    fun `raycast detects head vs chest hitbox accurately`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.DM_CROSSFIRE,
                mode = GameMode.DEATHMATCH,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            sound
        )
        val bot = engine.combatants.first { !it.isPlayer }
        bot.x = 0f
        bot.y = 0f
        bot.z = 5f
        bot.alive = true

        val headHit = PhysicsAndRaycast.raycastCombatants(
            0f, 1.60f, 0f,
            0f, 0f, 1f,
            20f,
            engine.player.id,
            engine.combatants
        )
        assertNotNull(headHit)
        assertEquals(HitZone.HEAD, headHit?.zone)

        val chestHit = PhysicsAndRaycast.raycastCombatants(
            0f, 1.05f, 0f,
            0f, 0f, 1f,
            20f,
            engine.player.id,
            engine.combatants
        )
        assertNotNull(chestHit)
        assertEquals(HitZone.CHEST, chestHit?.zone)
    }

    @Test
    fun `simulation advances from freeze time to live round`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                terroristBots = 1,
                ctBots = 1
            ),
            sound
        )
        assertEquals(RoundPhase.FREEZE_TIME, engine.roundPhase)
        repeat(120) {
            engine.step(0.05f)
        }
        assertEquals(RoundPhase.LIVE, engine.roundPhase)
    }

    @Test
    fun `pubg auto aim locks onto visible enemy within cone and exposes lock hud`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.DM_CROSSFIRE,
                mode = GameMode.DEATHMATCH,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            sound
        )
        engine.hudConfig = engine.hudConfig.copy(autoAimLock = true)
        engine.player.x = 12f
        engine.player.y = 0f
        engine.player.z = -5f
        engine.player.yawDeg = 0f
        engine.player.pitchDeg = 0f

        val enemy = engine.combatants.first { !it.isPlayer }
        // Place enemy unobstructed ~10m ahead and ~10 deg to the right (+X)
        enemy.x = 13.8f
        enemy.y = 0f
        enemy.z = 5f
        enemy.alive = true
        enemy.vx = 0f
        enemy.vz = 0f

        repeat(15) {
            engine.step(0.03f)
        }

        val hud = engine.buildHudSnapshot()
        assertEquals(enemy.name, hud.lockedTargetName)
        assertTrue("Expected yaw to track toward enemy (+X), was ${engine.player.yawDeg}", engine.player.yawDeg > 4f)

        engine.hudConfig = engine.hudConfig.copy(autoAimLock = false)
        engine.step(0.03f)
        assertNull(engine.buildHudSnapshot().lockedTargetName)
    }

    @Test
    fun `bot locomotion blends smoothly when moving and stopping`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                terroristBots = 1,
                ctBots = 1
            ),
            sound
        )
        val bot = engine.combatants.first { !it.isPlayer }
        // Advance past 5s freeze time so bot starts moving
        repeat(150) {
            engine.step(0.04f)
        }
        assertTrue("Expected bot moveBlend to increase while moving", bot.moveBlend > 0.05f)
        assertEquals(bot.y, bot.visualY, 0.25f)

        // Verify bodyYawDeg lags naturally toward yawDeg
        bot.bodyYawDeg = 0f
        bot.yawDeg = 90f
        engine.step(0.05f)
        val angleDelta = kotlin.math.abs(bot.bodyYawDeg)
        assertTrue("Expected bodyYawDeg to turn smoothly toward yawDeg without snapping instantly, was ${bot.bodyYawDeg}", angleDelta in 1f..45f)
    }

    @Test
    fun `killed combatant lies down at death position for 10 seconds before disappearing`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.DM_CROSSFIRE,
                mode = GameMode.DEATHMATCH,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            sound
        )
        // Advance past freeze time
        repeat(60) { engine.step(0.05f) }

        val target = engine.combatants.first { !it.isPlayer }
        target.x = 13.5f
        target.y = 0f
        target.z = 5f
        target.alive = true
        target.health = 25
        target.armor = 0
        target.spawnProtectSec = 0f
        target.crouching = false
        target.botCrouchTimerSec = 0f
        target.vx = 0f
        target.vz = 0f

        engine.player.x = 13.5f
        engine.player.y = 0f
        engine.player.z = 0f
        engine.player.vx = 0f
        engine.player.vz = 0f
        engine.player.alive = true
        engine.player.health = 100
        engine.player.crouching = false
        engine.player.yawDeg = 0f
        engine.player.pitchDeg = -1.5f
        engine.player.recoilPitchOffset = 0f
        engine.player.recoilSpreadBonus = 0f
        engine.player.fireCooldownSec = 0f
        engine.player.reloadTimerSec = 0f
        engine.player.secondaryWeapon = WeaponInstance(WeaponType.USP45)
        engine.player.activeSlot = WeaponSlot.SECONDARY
        engine.firePlayerWeapon()

        assertFalse("Target should be dead after lethal shot", target.alive)
        assertEquals(10.0f, target.deathCorpseTimerSec, 0.05f)
        val deathX = target.x
        val deathZ = target.z

        // Advance 8.5 seconds: corpse must still be lying at the exact death coordinates
        repeat(170) { engine.step(0.05f) }
        assertFalse("Corpse should still be lying before 10s completes", target.alive)
        assertTrue("Expected corpse timer > 1.0s at 8.5s, was ${target.deathCorpseTimerSec}", target.deathCorpseTimerSec in 1.2f..1.8f)
        assertEquals(deathX, target.x, 0.01f)
        assertEquals(deathZ, target.z, 0.01f)

        // Advance another 1.7 seconds (total 10.2s): corpse expires and Deathmatch respawns combatant
        repeat(34) { engine.step(0.05f) }
        assertEquals(0f, target.deathCorpseTimerSec, 0.01f)
        assertTrue("Expected Deathmatch combatant to respawn after 10s corpse window", target.alive)
    }

    @Test
    fun `bot crouches and triggers shoot stance when engaging enemy in ranged gunfight`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.DM_CROSSFIRE,
                mode = GameMode.DEATHMATCH,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            sound
        )
        // Advance past freeze time
        repeat(60) { engine.step(0.05f) }

        val bot = engine.combatants.first { !it.isPlayer }
        bot.x = -15f
        bot.y = 0f
        bot.z = 5f
        bot.yawDeg = 180f
        bot.alive = true
        bot.health = 1000
        bot.activeSlot = WeaponSlot.SECONDARY
        bot.heGrenadeCount = 0
        bot.smokeGrenadeCount = 0
        bot.activeWeapon().clipAmmo = 20
        bot.reactionTimerSec = 0f
        bot.fireCooldownSec = 0f
        bot.reloadTimerSec = 0f
        bot.botCrouchTimerSec = 0f

        engine.player.x = -15f
        engine.player.y = 0f
        engine.player.z = -5f
        engine.player.alive = true
        engine.player.health = 1000
        engine.player.spawnProtectSec = 0f

        repeat(8) { engine.step(0.05f) }

        assertTrue("Expected bot to crouch during ranged gunfight", bot.crouching)
        assertTrue("Expected crouchBlend to ramp up", bot.crouchBlend > 0.25f)
        assertTrue("Expected bot shootStanceTimer to activate", bot.shootStanceTimer > 0f)
    }

    @Test
    fun `dead player can rotate and fly spectator camera freely or follow alive bots`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 2,
                ctBots = 1
            ),
            sound
        )
        // Advance past freeze time
        repeat(120) { engine.step(0.05f) }

        val killer = engine.combatants.first { !it.isPlayer }
        engine.player.alive = false
        engine.player.health = 0

        val startX = engine.spectatorCamX
        val startZ = engine.spectatorCamZ
        val startYaw = engine.spectatorCamYawDeg

        // Drag screen to rotate spectator camera
        engine.rotatePlayer(-80f, -20f)
        assertNotEquals(startYaw, engine.spectatorCamYawDeg, 0.5f)

        // Move joystick forward + lift vertically to fly spectator camera away from old spot
        engine.inputMoveY = 1f
        engine.spectatorMoveVertical = 1f
        repeat(15) { engine.step(0.05f) }

        val movedDist = kotlin.math.hypot((engine.spectatorCamX - startX).toDouble(), (engine.spectatorCamZ - startZ).toDouble())
        assertTrue("Expected spectator camera to move freely when joystick pushed, moved=$movedDist", movedDist > 1.5)
        assertTrue("Expected spectator camera altitude to rise", engine.spectatorCamY > 2.2f)

        // Stop joystick and switch to follow an alive bot
        engine.inputMoveY = 0f
        engine.spectatorMoveVertical = 0f
        engine.cycleSpectatorTarget()
        assertEquals(SpectatorMode.FOLLOW_TARGET, engine.spectatorMode)
        assertNotNull(engine.buildHudSnapshot().spectatorTargetName)

        // Moving joystick while following smoothly returns to FREE_ROAM
        engine.inputMoveX = 1f
        engine.step(0.05f)
        assertEquals(SpectatorMode.FREE_ROAM, engine.spectatorMode)
        assertNotNull(killer)
    }

    @Test
    fun `player can hold both HE and Smoke grenades, throw smoke, and block auto aim and bot LoS`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.DM_CROSSFIRE,
                mode = GameMode.DEATHMATCH,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0,
                startingMoney = 16000
            ),
            sound
        )
        engine.hudConfig = engine.hudConfig.copy(autoAimLock = true)

        assertTrue(engine.buyWeapon(WeaponType.HE_GRENADE))
        assertFalse("Should not buy a 2nd HE grenade", engine.buyWeapon(WeaponType.HE_GRENADE))
        assertTrue(engine.buyWeapon(WeaponType.SMOKE_GRENADE))
        assertFalse("Should not buy a 2nd Smoke grenade", engine.buyWeapon(WeaponType.SMOKE_GRENADE))
        assertEquals(16000 - 600, engine.player.money)
        assertEquals(1, engine.player.heGrenadeCount)
        assertEquals(1, engine.player.smokeGrenadeCount)
        assertEquals(WeaponSlot.GRENADE, engine.player.activeSlot)
        assertEquals(WeaponType.SMOKE_GRENADE, engine.player.activeWeapon().type)

        // Tapping Slot 4 cycles between Smoke and HE when holding both
        engine.switchWeaponSlot(WeaponSlot.GRENADE)
        assertEquals(WeaponType.HE_GRENADE, engine.player.activeWeapon().type)
        engine.selectGrenadeType(WeaponType.SMOKE_GRENADE)
        assertEquals(WeaponType.SMOKE_GRENADE, engine.player.activeWeapon().type)

        // Position player & enemy on an open lane and throw smoke in front
        engine.player.x = 12f
        engine.player.y = 0f
        engine.player.z = -6f
        engine.player.yawDeg = 0f
        engine.player.pitchDeg = -4f
        val enemy = engine.combatants.first { !it.isPlayer }
        enemy.x = 12f
        enemy.y = 0f
        enemy.z = 8f
        enemy.alive = true
        enemy.vx = 0f
        enemy.vz = 0f
        enemy.heGrenadeCount = 0
        enemy.smokeGrenadeCount = 0
        enemy.syncGrenadeSlot()
        enemy.fireCooldownSec = 3.0f

        engine.firePlayerWeapon()
        assertEquals(0, engine.player.smokeGrenadeCount)
        assertEquals(1, engine.player.heGrenadeCount)
        assertEquals(1, engine.grenades.size)

        // Step 2.2s until smoke fuse expires and deploys SmokeCloudEntity
        repeat(45) { engine.step(0.05f) }
        assertEquals(0, engine.grenades.size)
        assertEquals(1, engine.smokeClouds.size)

        // Put smoke directly between player (12, -6) and enemy (12, 8) and let it expand
        enemy.x = 12f
        enemy.y = 0f
        enemy.z = 8f
        val cloud = SmokeCloudEntity(id = 99, x = 12f, y = 0f, z = 1f, radius = 4.6f, lifeSec = 13.5f, maxLifeSec = 15.0f)
        engine.smokeClouds.clear()
        engine.smokeClouds.add(cloud)

        assertTrue(
            "Smoke cloud should block ray between player and enemy",
            PhysicsAndRaycast.isBlockedBySmoke(12f, 1.5f, -6f, 12f, 1.4f, 8f, engine.smokeClouds)
        )

        engine.step(0.03f)
        assertNull("PUBG Auto-Aim must not lock onto enemy obscured by smoke", engine.buildHudSnapshot().lockedTargetName)

        // Verify BotController also cannot fire through smoke
        var botFired = false
        val botCtrl = BotController(engine.mapData, engine.setup.difficulty)
        enemy.reactionTimerSec = 0f
        enemy.fireCooldownSec = 0f
        botCtrl.updateBot(
            bot = enemy,
            dt = 0.05f,
            allCombatants = engine.combatants,
            hostages = engine.hostages,
            smokeClouds = engine.smokeClouds,
            mode = engine.setup.mode,
            freezeTime = false,
            onFireShot = { _, _, _, _ -> botFired = true },
            onThrowGrenade = { _, _ -> },
            onReload = {}
        )
        assertFalse("Bot must not acquire or shoot target obscured by smoke", botFired)
    }

    @Test
    fun `lan protocol serializes packets over tcp socket and syncs client mirror engine`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val setup = MatchSetupConfig(
            map = GameMap.DE_DUST2,
            mode = GameMode.CLASSIC_RESCUE,
            playerTeam = Team.COUNTER_TERRORIST,
            terroristBots = 1,
            ctBots = 0,
            startingMoney = 3200
        )

        val lobby = LanLobbyState(
            roomName = "Phòng Test Wi-Fi",
            hostIp = "192.168.1.10",
            tcpPort = 27015,
            setup = setup,
            players = listOf(
                LanLobbyPlayer(1, "HostA", Team.COUNTER_TERRORIST, isHost = true),
                LanLobbyPlayer(2, "ClientB", Team.TERRORIST, isHost = false)
            )
        )
        val decodedLobby = LanProtocol.decodeLobbyState(LanProtocol.encodeLobbyState(lobby))
        assertEquals(lobby.roomName, decodedLobby.roomName)
        assertEquals(2, decodedLobby.players.size)
        assertEquals("ClientB", decodedLobby.players[1].name)

        val inp = RemoteHumanInput(moveX = 0.5f, moveY = -1.0f, yawDeg = 135f, pitchDeg = -12f, fireHeld = true, jumpQueued = true, crouchToggled = true)
        val decodedInp = LanProtocol.decodeClientInput(LanProtocol.encodeClientInput(inp))
        assertEquals(0.5f, decodedInp.moveX, 0.001f)
        assertEquals(135f, decodedInp.yawDeg, 0.001f)
        assertTrue(decodedInp.fireHeld)
        assertTrue(decodedInp.jumpQueued)
        assertTrue(decodedInp.crouchToggled)

        val act = LanActionEvent(LanActionType.BUY_WEAPON, WeaponType.SMOKE_GRENADE.ordinal)
        val decodedAct = LanProtocol.decodeClientAction(LanProtocol.encodeClientAction(act))
        assertEquals(LanActionType.BUY_WEAPON, decodedAct.type)
        assertEquals(WeaponType.SMOKE_GRENADE.ordinal, decodedAct.arg0)

        // Build Host engine and Client mirror engine
        val hostCombatants = listOf(
            com.example.game.engine.Combatant(1, "HostA", isPlayer = true, team = Team.COUNTER_TERRORIST, archetype = CosplayArchetype.CT_SWAT_CAPTAIN),
            com.example.game.engine.Combatant(2, "ClientB", isPlayer = false, team = Team.TERRORIST, archetype = CosplayArchetype.T_CRIMSON_IDOL).apply { isRemoteHuman = true }
        )
        val hostEngine = GameEngine(setup, sound, isClientMirror = false, localPlayerIdOverride = 1, customCombatants = hostCombatants, isLanMultiplayer = true, isLanHost = true, lanRoleLabel = "HOST")

        val clientCombatants = listOf(
            com.example.game.engine.Combatant(1, "HostA", isPlayer = false, team = Team.COUNTER_TERRORIST, archetype = CosplayArchetype.CT_SWAT_CAPTAIN).apply { isRemoteHuman = true },
            com.example.game.engine.Combatant(2, "ClientB", isPlayer = true, team = Team.TERRORIST, archetype = CosplayArchetype.T_CRIMSON_IDOL)
        )
        val clientEngine = GameEngine(setup, sound, isClientMirror = true, localPlayerIdOverride = 2, customCombatants = clientCombatants, isLanMultiplayer = true, isLanHost = false, lanRoleLabel = "LAN")

        // Advance host out of freeze time and enqueue remote buy Smoke Grenade from ClientB (id=2)
        repeat(120) { hostEngine.step(0.05f) }
        hostEngine.enqueueRemoteHumanAction(2, LanActionEvent(LanActionType.BUY_WEAPON, WeaponType.SMOKE_GRENADE.ordinal))
        hostEngine.step(0.05f)
        val snapBytes = LanProtocol.encodeHostSnapshot(hostEngine.captureHostSnapshot())

        // Verify framing over actual loopback TCP socket
        val server = ServerSocket(0)
        val clientSock = Socket("127.0.0.1", server.localPort)
        val accepted = server.accept()
        val out = DataOutputStream(BufferedOutputStream(accepted.getOutputStream()))
        val cin = DataInputStream(BufferedInputStream(clientSock.getInputStream()))
        LanProtocol.writePacket(out, LanProtocol.MSG_SNAPSHOT, snapBytes)
        val received = LanProtocol.readPacket(cin)
        accepted.close()
        clientSock.close()
        server.close()

        assertNotNull(received)
        assertEquals(LanProtocol.MSG_SNAPSHOT, received!!.first)
        val decodedSnap = LanProtocol.decodeHostSnapshot(received.second)

        clientEngine.submitHostSnapshot(decodedSnap)
        clientEngine.step(0.03f)
        assertEquals(RoundPhase.LIVE, clientEngine.roundPhase)
        assertEquals(1, clientEngine.player.smokeGrenadeCount)
        assertEquals(3200 - WeaponType.SMOKE_GRENADE.price, clientEngine.player.money)
    }

    @Test
    fun `auto aim is completely disabled in wifi lan multiplayer matches`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.DM_CROSSFIRE,
                mode = GameMode.DEATHMATCH,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            soundEngine = sound,
            isLanMultiplayer = true,
            isLanHost = true,
            lanRoleLabel = "HOST"
        )
        engine.hudConfig = engine.hudConfig.copy(autoAimLock = true, aimAssist = true)
        engine.player.x = 12f
        engine.player.y = 0f
        engine.player.z = -5f
        engine.player.yawDeg = 0f
        engine.player.pitchDeg = 0f

        val enemy = engine.combatants.first { !it.isPlayer }
        enemy.x = 13.8f
        enemy.y = 0f
        enemy.z = 5f
        enemy.alive = true
        enemy.vx = 0f
        enemy.vz = 0f

        repeat(15) {
            engine.step(0.03f)
        }

        val hud = engine.buildHudSnapshot()
        assertFalse("Auto-aim lock must be disabled in Wi-Fi LAN matches", hud.autoAimLockEnabled)
        assertNull("Locked target name must be null in Wi-Fi LAN matches", hud.lockedTargetName)
        assertEquals("Player yaw must not auto-rotate toward enemy in Wi-Fi LAN matches", 0f, engine.player.yawDeg, 0.01f)
    }

    @Test
    fun `smooth sculpted characters include female terrorists and use 1_8m by 0_6m cylindrical hitbox`() {
        val smoothShapes = listOf(
            DynamicMeshShape.HEAD_SPHERE,
            DynamicMeshShape.SCULPTED_TORSO,
            DynamicMeshShape.SCULPTED_MIDRIFF,
            DynamicMeshShape.SCULPTED_PELVIS,
            DynamicMeshShape.LIMB_CAPSULE,
            DynamicMeshShape.ANATOMICAL_CALF,
            DynamicMeshShape.SCULPTED_SHOE,
            DynamicMeshShape.FITTED_MINISKIRT,
            DynamicMeshShape.PLEATED_SKIRT,
            DynamicMeshShape.ARMOR_PAD,
            DynamicMeshShape.BEVELED_BOX,
            DynamicMeshShape.CYLINDER,
            DynamicMeshShape.TAPERED_DOWN
        )
        for (shape in smoothShapes) {
            val tris = MeshPrimitives.triangleCount(shape)
            assertTrue("Smooth shape $shape must be non-empty and sculpted (> 24 tris), was $tris", tris > 24)
        }
        assertTrue(FaceVariant.entries.contains(FaceVariant.TERRORIST_FEMALE))
        assertTrue(BodyVariant.entries.contains(BodyVariant.URBAN_CAMO_GREY))

        val sound = RetroSoundEngine().apply { enabled = false }
        val tTeamEngine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 3,
                ctBots = 0
            ),
            sound
        )
        val tArchetypes = tTeamEngine.combatants.filter { it.team == Team.TERRORIST }.map { it.archetype }
        assertTrue(tArchetypes.contains(CosplayArchetype.T_CRIMSON_IDOL))
        assertTrue(tArchetypes.contains(CosplayArchetype.T_NEON_KITTY))
        assertTrue(tArchetypes.contains(CosplayArchetype.T_VELVET_REBEL))

        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.DM_CROSSFIRE,
                mode = GameMode.DEATHMATCH,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            sound
        )
        val bot = engine.combatants.first { !it.isPlayer }
        bot.x = 0f
        bot.y = 0f
        bot.z = 6f
        bot.crouching = false
        bot.alive = true

        assertEquals(0.30f, PhysicsAndRaycast.PLAYER_RADIUS, 0.001f)
        assertEquals(1.90f, bot.bodyHeight(), 0.001f)
        assertEquals(1.70f, bot.eyeHeight(), 0.001f)

        // Within 0.60m width (±0.29m) and 1.90m height (y = 1.78m) -> Hit
        val edgeHit = PhysicsAndRaycast.raycastCombatants(
            0.29f, 1.78f, 0f,
            0f, 0f, 1f,
            20f, engine.player.id, engine.combatants
        )
        assertNotNull(edgeHit)
        assertEquals(HitZone.HEAD, edgeHit!!.zone)

        val legHit = PhysicsAndRaycast.raycastCombatants(
            -0.28f, 0.25f, 0f,
            0f, 0f, 1f,
            20f, engine.player.id, engine.combatants
        )
        assertNotNull(legHit)
        assertEquals(HitZone.LEGS, legHit!!.zone)

        // Outside 0.60m width (±0.32m) -> Miss
        val wideMiss = PhysicsAndRaycast.raycastCombatants(
            0.32f, 1.10f, 0f,
            0f, 0f, 1f,
            20f, engine.player.id, engine.combatants
        )
        assertNull(wideMiss)

        // Above 1.90m height (y = 1.92m) -> Miss
        val highMiss = PhysicsAndRaycast.raycastCombatants(
            0f, 1.92f, 0f,
            0f, 0f, 1f,
            20f, engine.player.id, engine.combatants
        )
        assertNull(highMiss)
    }

    @Test
    fun `killing enemy drops held weapon with remaining ammo and supports auto-pickup, E swap, and LAN sync`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            sound
        )
        // Advance past 5s freeze time into RoundPhase.LIVE
        repeat(110) { engine.step(0.05f) }
        assertEquals(RoundPhase.LIVE, engine.buildHudSnapshot().roundPhase)

        val bot = engine.combatants.first { !it.isPlayer }
        bot.alive = true
        bot.health = 10
        bot.armor = 0
        bot.hasHelmet = false
        bot.x = -17.0f
        bot.y = 0f
        bot.z = 45.0f
        bot.vx = 0f
        bot.vz = 0f
        bot.primaryWeapon = WeaponInstance(WeaponType.GALIL, clipAmmo = 19, reserveAmmo = 77)
        bot.activeSlot = WeaponSlot.PRIMARY

        // Position player aiming straight at bot chest in open CT Courtyard (Y = 0.0m)
        engine.player.alive = true
        engine.player.health = 100
        engine.player.x = -17.0f
        engine.player.y = 0f
        engine.player.z = 42.0f
        engine.player.yawDeg = 0f
        engine.player.pitchDeg = 0f
        engine.player.fireCooldownSec = 0f
        engine.player.reloadTimerSec = 0f
        engine.player.primaryWeapon = WeaponInstance(WeaponType.FAMAS, clipAmmo = 25, reserveAmmo = 90)
        engine.player.activeSlot = WeaponSlot.PRIMARY

        engine.inputFireHeld = true
        engine.step(0.03f)
        engine.inputFireHeld = false

        assertFalse("Bot should be dead after lethal shot", bot.alive)
        assertNull("Dead victim's held primary slot must be cleared on drop", bot.primaryWeapon)

        val dropped = engine.pickups.firstOrNull { it.isDropped && it.weaponType == WeaponType.GALIL }
        assertNotNull("Killed enemy must drop held GALIL on the floor", dropped)
        assertEquals(PickupKind.WEAPON, dropped!!.kind)
        assertEquals(19, dropped.clipAmmo)
        assertEquals(77, dropped.reserveAmmo)
        assertEquals(0f, dropped.cooldownSec, 0.001f)

        // Verify LAN protocol preserves dropped weapon fields
        val hostSnap = engine.captureHostSnapshot()
        val encoded = LanProtocol.encodeHostSnapshot(hostSnap)
        val decoded = LanProtocol.decodeHostSnapshot(encoded)
        val decodedDropped = decoded.pickups.firstOrNull { it.id == dropped.id }
        assertNotNull("LAN snapshot must serialize dropped weapons", decodedDropped)
        assertTrue(decodedDropped!!.isDropped)
        assertEquals(WeaponType.GALIL, decodedDropped.weaponType)
        assertEquals(19, decodedDropped.clipAmmo)
        assertEquals(77, decodedDropped.reserveAmmo)

        // Standing near dropped weapon with different primary shows [E] pickup prompt without auto-replacing
        engine.player.x = dropped.x
        engine.player.y = dropped.y
        engine.player.z = dropped.z + 0.3f
        engine.step(0.02f)

        val hudNear = engine.buildHudSnapshot()
        assertEquals(WeaponType.GALIL.shortCode, hudNear.nearPickupWeaponName)
        assertEquals(WeaponType.FAMAS, engine.player.primaryWeapon?.type)

        engine.triggerUseAction()
        assertEquals(WeaponType.GALIL, engine.player.primaryWeapon?.type)
        assertEquals(19, engine.player.primaryWeapon?.clipAmmo)
        assertEquals(77, engine.player.primaryWeapon?.reserveAmmo)
        assertTrue(engine.pickups.any { it.isDropped && it.weaponType == WeaponType.FAMAS })
    }

    @Test
    fun `dropped weapon auto-equips into empty slot and swaps via E action when slot occupied`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            sound
        )
        repeat(110) { engine.step(0.05f) }
        assertEquals(RoundPhase.LIVE, engine.buildHudSnapshot().roundPhase)

        val bot = engine.combatants.first { !it.isPlayer }
        bot.alive = true
        bot.health = 5
        bot.armor = 0
        bot.hasHelmet = false
        bot.x = -17.0f
        bot.y = 0f
        bot.z = 45.0f
        bot.vx = 0f
        bot.vz = 0f
        bot.primaryWeapon = WeaponInstance(WeaponType.SCOUT, clipAmmo = 7, reserveAmmo = 40)
        bot.activeSlot = WeaponSlot.PRIMARY

        engine.player.alive = true
        engine.player.health = 100
        engine.player.x = -17.0f
        engine.player.y = 0f
        engine.player.z = 42.0f
        engine.player.yawDeg = 0f
        engine.player.pitchDeg = 0f
        engine.player.fireCooldownSec = 0f
        engine.player.reloadTimerSec = 0f
        engine.player.primaryWeapon = null
        engine.player.secondaryWeapon = WeaponInstance(WeaponType.USP45)
        engine.player.activeSlot = WeaponSlot.SECONDARY

        engine.inputFireHeld = true
        engine.step(0.03f)
        engine.inputFireHeld = false
        assertFalse(bot.alive)

        val dropped = engine.pickups.first { it.isDropped && it.weaponType == WeaponType.SCOUT }

        // 1) With empty primary slot, walking onto dropped SCOUT auto-equips it with exact ammo
        engine.player.x = dropped.x
        engine.player.y = dropped.y
        engine.player.z = dropped.z
        engine.step(0.02f)

        assertEquals(WeaponType.SCOUT, engine.player.primaryWeapon?.type)
        assertEquals(7, engine.player.primaryWeapon?.clipAmmo)
        assertEquals(40, engine.player.primaryWeapon?.reserveAmmo)
        assertEquals(WeaponSlot.PRIMARY, engine.player.activeSlot)
        assertFalse("Consumed dropped pickup must be removed", engine.pickups.any { it.id == dropped.id })

        // 2) Put an AK47 drop next to player who now holds SCOUT; should prompt [E] and swap cleanly
        val akDropId = 99_999
        engine.pickups.add(
            com.example.game.engine.PickupEntity(
                id = akDropId,
                x = engine.player.x + 0.4f,
                y = engine.player.y,
                z = engine.player.z,
                kind = PickupKind.WEAPON,
                weaponType = WeaponType.AK47,
                cooldownSec = 0f,
                isDropped = true,
                clipAmmo = 22,
                reserveAmmo = 60,
                silenced = false,
                yawDeg = 45f
            )
        )
        engine.step(0.02f)

        val hud = engine.buildHudSnapshot()
        assertEquals(WeaponType.AK47.shortCode, hud.nearPickupWeaponName)
        assertEquals(WeaponType.SCOUT, engine.player.primaryWeapon?.type)

        engine.triggerUseAction()

        assertEquals(WeaponType.AK47, engine.player.primaryWeapon?.type)
        assertEquals(22, engine.player.primaryWeapon?.clipAmmo)
        assertEquals(60, engine.player.primaryWeapon?.reserveAmmo)
        val swappedScout = engine.pickups.firstOrNull { it.isDropped && it.weaponType == WeaponType.SCOUT }
        assertNotNull("Swapping must drop previous primary weapon onto the floor", swappedScout)
        assertEquals(7, swappedScout!!.clipAmmo)
        assertEquals(40, swappedScout.reserveAmmo)
    }

    @Test
    fun `new classic CS weapons enforce team restrictions, TMP integral silencer, and Scout scope`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val ctEngine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 1,
                ctBots = 0
            ),
            sound
        )
        ctEngine.player.money = 16000

        // CT-only weapons allowed for CT, T-only rejected
        assertTrue(ctEngine.buyWeapon(WeaponType.FIVESEVEN))
        assertTrue(ctEngine.buyWeapon(WeaponType.TMP))
        assertTrue("TMP must be integrally silenced by default", ctEngine.player.primaryWeapon?.silenced == true)
        assertTrue(ctEngine.buyWeapon(WeaponType.FAMAS))
        assertTrue(ctEngine.buyWeapon(WeaponType.UMP45))
        assertFalse(ctEngine.buyWeapon(WeaponType.ELITES))
        assertFalse(ctEngine.buyWeapon(WeaponType.MAC10))
        assertFalse(ctEngine.buyWeapon(WeaponType.GALIL))

        // Scout 2-step scope & auto-unscope after shot
        assertTrue(ctEngine.buyWeapon(WeaponType.SCOUT))
        assertEquals(0, ctEngine.player.scopeLevel)
        ctEngine.toggleScopeOrSilencer()
        assertEquals(1, ctEngine.player.scopeLevel)
        ctEngine.toggleScopeOrSilencer()
        assertEquals(2, ctEngine.player.scopeLevel)
        repeat(110) { ctEngine.step(0.05f) }
        assertEquals(RoundPhase.LIVE, ctEngine.buildHudSnapshot().roundPhase)
        ctEngine.player.fireCooldownSec = 0f
        ctEngine.inputFireHeld = true
        ctEngine.step(0.03f)
        ctEngine.inputFireHeld = false
        assertEquals(0, ctEngine.player.scopeLevel)

        val tEngine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.TERRORIST,
                terroristBots = 0,
                ctBots = 1
            ),
            sound
        )
        tEngine.player.money = 16000
        assertTrue(tEngine.buyWeapon(WeaponType.ELITES))
        assertTrue(tEngine.buyWeapon(WeaponType.MAC10))
        assertTrue(tEngine.buyWeapon(WeaponType.GALIL))
        assertTrue(tEngine.buyWeapon(WeaponType.UMP45))
        assertTrue(tEngine.buyWeapon(WeaponType.SCOUT))
        assertFalse(tEngine.buyWeapon(WeaponType.FIVESEVEN))
        assertFalse(tEngine.buyWeapon(WeaponType.TMP))
        assertFalse(tEngine.buyWeapon(WeaponType.FAMAS))
    }

    @Test
    fun `manual dropActiveWeapon drops held firearm forward without immediate self-pickup and all guns can aim`() {
        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 0,
                ctBots = 0
            ),
            sound
        )
        engine.player.money = 16000
        assertTrue(engine.buyWeapon(WeaponType.M4A1))
        assertEquals(WeaponSlot.PRIMARY, engine.player.activeSlot)
        assertTrue("M4A1 starts silenced", engine.player.primaryWeapon?.silenced == true)

        // M4A1 can both toggle tactical ADS aim AND toggle silencer independently
        assertEquals(0, engine.player.scopeLevel)
        engine.toggleScopeOrSilencer()
        assertEquals("Non-sniper firearm M4A1 should toggle ADS scopeLevel=1", 1, engine.player.scopeLevel)
        engine.toggleSilencer()
        assertFalse("toggleSilencer should detach M4A1 silencer", engine.player.primaryWeapon?.silenced == true)
        engine.toggleScopeOrSilencer()
        assertEquals(0, engine.player.scopeLevel)

        // Other firearms (e.g., DEAGLE) also toggle ADS aim, while KNIFE does not
        engine.switchWeaponSlot(WeaponSlot.SECONDARY)
        engine.toggleScopeOrSilencer()
        assertEquals("Pistol should support ADS aim", 1, engine.player.scopeLevel)
        engine.switchWeaponSlot(WeaponSlot.KNIFE)
        assertEquals(0, engine.player.scopeLevel)
        engine.toggleScopeOrSilencer()
        assertEquals("Knife must not enter ADS aim", 0, engine.player.scopeLevel)

        // Advance to LIVE and manually drop M4A1
        repeat(110) { engine.step(0.05f) }
        engine.switchWeaponSlot(WeaponSlot.PRIMARY)
        engine.player.yawDeg = 0f
        engine.dropActiveWeapon()

        assertNull("Primary slot must be cleared after manual drop", engine.player.primaryWeapon)
        assertEquals("Active slot must fall back to secondary after dropping primary", WeaponSlot.SECONDARY, engine.player.activeSlot)

        val droppedM4 = engine.pickups.firstOrNull { it.isDropped && it.weaponType == WeaponType.M4A1 }
        assertNotNull("Dropped M4A1 must exist on the floor", droppedM4)
        assertEquals(0f, droppedM4!!.cooldownSec, 0.001f)
        assertFalse("Silencer state must be preserved on drop", droppedM4.silenced)
        assertTrue("Dropper lock must prevent instant auto-pickup", droppedM4.dropperLockSec > 0f)

        // Stepping forward briefly should NOT auto-grab our own freshly dropped gun
        engine.player.x = droppedM4.x
        engine.player.y = droppedM4.y
        engine.player.z = droppedM4.z
        engine.step(0.03f)
        assertNull("Player must not auto-grab own dropped gun while dropperLockSec > 0", engine.player.primaryWeapon)

        // Pressing [E] intentionally picks it right back up
        engine.triggerUseAction()
        assertEquals(WeaponType.M4A1, engine.player.primaryWeapon?.type)
        assertFalse(engine.player.primaryWeapon?.silenced ?: true)
    }

    @Test
    fun `bundled cs_italy asset parses cleanly and restartMatch is thread-safe under concurrent render reads`() {
        val assetFile = listOf(
            java.io.File("src/main/assets/cs_italy.obj"),
            java.io.File("app/src/main/assets/cs_italy.obj")
        ).firstOrNull { it.exists() }
        assertNotNull("cs_italy.obj must be bundled inside app/src/main/assets/", assetFile)
        val mesh = assetFile!!.inputStream().buffered().use { ObjMapLoader.parse(it) }
        assertTrue(mesh.triCount > 15_000)

        val sound = RetroSoundEngine().apply { enabled = false }
        val engine = GameEngine(
            MatchSetupConfig(
                map = GameMap.CS_ITALY,
                mode = GameMode.CLASSIC_RESCUE,
                playerTeam = Team.COUNTER_TERRORIST,
                terroristBots = 3,
                ctBots = 2,
                startingMoney = 16000
            ),
            sound,
            preloadedObjMesh = mesh
        )

        repeat(120) { engine.step(0.05f) }
        engine.buyWeapon(WeaponType.M4A1)
        engine.firePlayerWeapon()

        val errorRef = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
        val running = java.util.concurrent.atomic.AtomicBoolean(true)

        val glReaderThread = Thread {
            try {
                while (running.get()) {
                    engine.runWithStateLock {
                        engine.step(0.016f)
                        engine.buildHudSnapshot()
                        for (c in engine.combatants) { c.activeWeapon().type }
                        for (h in engine.hostages) { h.x }
                        for (ch in engine.chickens) { ch.x }
                        for (p in engine.pickups) { p.x }
                        for (g in engine.grenades) { g.x }
                        for (t in engine.tracers) { t.startX }
                        for (pt in engine.particles) { pt.x }
                        for (sm in engine.smokeClouds) { sm.x }
                    }
                }
            } catch (t: Throwable) {
                errorRef.compareAndSet(null, t)
            }
        }
        glReaderThread.start()

        try {
            repeat(80) { i ->
                engine.paused = (i % 2 == 0)
                engine.restartMatch()
                engine.paused = false
                if (i % 5 == 0) {
                    engine.switchPlayerTeam(if (engine.player.team == Team.COUNTER_TERRORIST) Team.TERRORIST else Team.COUNTER_TERRORIST)
                }
                Thread.sleep(2)
            }
        } finally {
            running.set(false)
            glReaderThread.join(3000)
        }

        assertNull("Concurrent restartMatch + render iteration threw ${errorRef.get()}", errorRef.get())
        assertEquals(1, engine.roundNumber)
        assertEquals(0, engine.ctScore)
        assertEquals(0, engine.tScore)
        assertTrue(engine.player.alive)
        assertEquals(3, engine.hostages.size)
        assertEquals(3, engine.chickens.size)
    }
}
