package com.example.game.engine

import com.example.game.map.GameMapData
import com.example.game.map.Waypoint
import com.example.game.model.BotDifficulty
import com.example.game.model.GameMode
import com.example.game.model.Team
import com.example.game.model.WeaponSlot
import com.example.game.model.WeaponType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class BotController(
    private val mapData: GameMapData,
    private val difficulty: BotDifficulty
) {
    private val rnd = Random(System.nanoTime())

    fun botAutoBuy(bot: Combatant, isDeathmatch: Boolean) {
        val m = bot.money
        if (bot.primaryWeapon == null || isDeathmatch) {
            val roll = rnd.nextFloat()
            val desiredPrimary = when {
                m >= 4900 && roll < 0.16f -> WeaponType.AWP
                m >= 3600 && roll < 0.28f -> if (bot.team == Team.TERRORIST) WeaponType.SG552 else WeaponType.AUG
                m >= 3100 && bot.team == Team.COUNTER_TERRORIST ->
                    if (roll < 0.62f) WeaponType.M4A1 else WeaponType.FAMAS
                m >= 2850 && roll < 0.42f -> WeaponType.SCOUT
                m >= 2500 && bot.team == Team.TERRORIST ->
                    if (roll < 0.68f) WeaponType.AK47 else WeaponType.GALIL
                m >= 2500 -> if (bot.team == Team.TERRORIST) WeaponType.AK47 else WeaponType.M4A1
                m >= 2250 && bot.team == Team.COUNTER_TERRORIST -> WeaponType.FAMAS
                m >= 2000 && bot.team == Team.TERRORIST -> WeaponType.GALIL
                m >= 1700 && roll < 0.24f -> WeaponType.M3_SHOTGUN
                m >= 1700 && roll < 0.52f -> WeaponType.UMP45
                m >= 1500 && roll < 0.78f -> WeaponType.MP5_NAVY
                m >= 1400 && bot.team == Team.TERRORIST -> WeaponType.MAC10
                m >= 1250 && bot.team == Team.COUNTER_TERRORIST -> WeaponType.TMP
                else -> null
            }
            if (desiredPrimary != null && bot.money >= desiredPrimary.price) {
                bot.money -= desiredPrimary.price
                bot.primaryWeapon = com.example.game.model.WeaponInstance(desiredPrimary)
                bot.activeSlot = WeaponSlot.PRIMARY
            }
        }
        if (bot.primaryWeapon == null && bot.money >= 650 && bot.secondaryWeapon?.type != WeaponType.DEAGLE) {
            val sidearm = when {
                bot.money >= 800 && bot.team == Team.TERRORIST && rnd.nextFloat() < 0.35f -> WeaponType.ELITES
                bot.money >= 750 && bot.team == Team.COUNTER_TERRORIST && rnd.nextFloat() < 0.35f -> WeaponType.FIVESEVEN
                else -> WeaponType.DEAGLE
            }
            bot.money -= sidearm.price
            bot.secondaryWeapon = com.example.game.model.WeaponInstance(sidearm)
            bot.activeSlot = WeaponSlot.SECONDARY
        }
        if (bot.armor < 75 && bot.money >= 650) {
            if (bot.money >= 1000) {
                bot.money -= 1000
                bot.armor = 100
                bot.hasHelmet = true
            } else {
                bot.money -= 650
                bot.armor = 100
            }
        }
        if (bot.money >= 600 && bot.heGrenadeCount == 0 && rnd.nextFloat() < 0.55f) {
            bot.money -= WeaponType.HE_GRENADE.price
            bot.heGrenadeCount = 1
        }
        if (bot.money >= 500 && bot.smokeGrenadeCount == 0 && rnd.nextFloat() < 0.45f) {
            bot.money -= WeaponType.SMOKE_GRENADE.price
            bot.smokeGrenadeCount = 1
        }
        bot.syncGrenadeSlot()
        bot.primaryWeapon?.let { w -> w.reserveAmmo = w.type.maxReserve }
        bot.secondaryWeapon?.let { w -> w.reserveAmmo = w.type.maxReserve }
    }

    fun updateBot(
        bot: Combatant,
        dt: Float,
        allCombatants: List<Combatant>,
        hostages: List<HostageEntity>,
        smokeClouds: List<SmokeCloudEntity> = emptyList(),
        mode: GameMode,
        freezeTime: Boolean,
        onFireShot: (Combatant, Float, Float, Float) -> Unit,
        onThrowGrenade: (Combatant, WeaponType) -> Unit = { _, _ -> },
        onReload: (Combatant) -> Unit
    ) {
        if (!bot.alive || bot.isRemoteHuman) return

        // Update timers
        if (bot.fireCooldownSec > 0f) bot.fireCooldownSec -= dt
        if (bot.reloadTimerSec > 0f) {
            bot.reloadTimerSec -= dt
            if (bot.reloadTimerSec <= 0f) {
                finishReload(bot)
            }
        }

        if (freezeTime) {
            bot.vx = 0f
            bot.vz = 0f
            bot.crouching = false
            bot.botCrouchTimerSec = 0f
            bot.moveBlend += (0f - bot.moveBlend) * (10f * dt).coerceIn(0f, 1f)
            bot.strafeLeanDeg += (0f - bot.strafeLeanDeg) * (10f * dt).coerceIn(0f, 1f)
            bot.crouchBlend += (0f - bot.crouchBlend) * (10f * dt).coerceIn(0f, 1f)
            bot.aimBlend += (0f - bot.aimBlend) * (8f * dt).coerceIn(0f, 1f)
            bot.bodyYawDeg = approachAngle(bot.bodyYawDeg, bot.yawDeg, 160f * dt)
            bot.visualY += (bot.y - bot.visualY) * (18f * dt).coerceIn(0f, 1f)
            return
        }

        // Reload if clip empty
        val weapon = bot.activeWeapon()
        if (weapon.type != WeaponType.KNIFE &&
            weapon.type != WeaponType.HE_GRENADE &&
            weapon.type != WeaponType.SMOKE_GRENADE &&
            weapon.clipAmmo <= 0 &&
            bot.reloadTimerSec <= 0f
        ) {
            if (weapon.reserveAmmo > 0) {
                bot.reloadTimerSec = weapon.type.reloadTimeSec
                onReload(bot)
            } else if (bot.activeSlot == WeaponSlot.PRIMARY && (bot.secondaryWeapon?.clipAmmo ?: 0) > 0) {
                bot.activeSlot = WeaponSlot.SECONDARY
            } else {
                bot.activeSlot = WeaponSlot.KNIFE
            }
        }

        // Find nearest visible enemy
        var nearestEnemy: Combatant? = null
        var nearestDist = 999f
        for (other in allCombatants) {
            if (!other.alive || other.id == bot.id) continue
            val isEnemy = if (mode == GameMode.DEATHMATCH && mapData.mapType.name == "DM_CROSSFIRE") {
                // Keep team-vs-team in DM or allow team check cleanly:
                other.team != bot.team
            } else {
                other.team != bot.team
            }
            if (!isEnemy) continue

            val dx = other.x - bot.x
            val dy = (other.y + other.eyeHeight()) - (bot.y + bot.eyeHeight())
            val dz = other.z - bot.z
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            if (d < nearestDist && d < 48f) {
                val eyeY = bot.y + bot.eyeHeight()
                val targetY = other.y + other.eyeHeight() - 0.15f
                if (PhysicsAndRaycast.hasLineOfSight(
                        bot.x, eyeY, bot.z,
                        other.x, targetY, other.z,
                        mapData.blocks,
                        mapData.objMesh
                    ) &&
                    !PhysicsAndRaycast.isBlockedBySmoke(
                        bot.x, eyeY, bot.z,
                        other.x, targetY, other.z,
                        smokeClouds
                    )
                ) {
                    nearestDist = d
                    nearestEnemy = other
                }
            }
        }

        var wishSpeedX = 0f
        var wishSpeedZ = 0f
        var jump = false
        if (bot.botCrouchTimerSec > 0f) bot.botCrouchTimerSec = (bot.botCrouchTimerSec - dt).coerceAtLeast(0f)

        if (nearestEnemy != null) {
            // Aim toward enemy
            val tx = nearestEnemy.x - bot.x
            val ty = (nearestEnemy.y + nearestEnemy.eyeHeight() - 0.18f) - (bot.y + bot.eyeHeight())
            val tz = nearestEnemy.z - bot.z
            val horiz = sqrt(tx * tx + tz * tz).coerceAtLeast(0.01f)
            val desiredYaw = Math.toDegrees(atan2(tx.toDouble(), tz.toDouble())).toFloat()
            val desiredPitch = Math.toDegrees(atan2(ty.toDouble(), horiz.toDouble())).toFloat()

            val turnRate = 320f * dt
            bot.yawDeg = approachAngle(bot.yawDeg, desiredYaw, turnRate)
            bot.pitchDeg = approachAngle(bot.pitchDeg, desiredPitch, turnRate).coerceIn(-65f, 65f)

            bot.reactionTimerSec -= dt
            if (bot.reactionTimerSec <= 0f && bot.reloadTimerSec <= 0f && bot.fireCooldownSec <= 0f) {
                if (bot.hasAnyGrenade() &&
                    nearestDist in 6.5f..25f &&
                    rnd.nextFloat() < (1.25f * dt).coerceAtMost(0.20f)
                ) {
                    val gType = when {
                        bot.smokeGrenadeCount > 0 && (bot.heGrenadeCount == 0 || rnd.nextFloat() < 0.45f) -> WeaponType.SMOKE_GRENADE
                        bot.heGrenadeCount > 0 -> WeaponType.HE_GRENADE
                        else -> WeaponType.SMOKE_GRENADE
                    }
                    bot.pitchDeg = (desiredPitch + 8f).coerceIn(-45f, 45f)
                    onThrowGrenade(bot, gType)
                    bot.fireCooldownSec = 0.85f
                } else if (weapon.type == WeaponType.KNIFE && nearestDist > 2.2f) {
                    bot.crouching = false
                    val knifeSpeed = 4.6f * weapon.type.moveSpeedMult * difficulty.moveSpeedFactor
                    wishSpeedX = (tx / horiz) * knifeSpeed
                    wishSpeedZ = (tz / horiz) * knifeSpeed
                } else if ((weapon.type != WeaponType.KNIFE &&
                        weapon.type != WeaponType.HE_GRENADE &&
                        weapon.type != WeaponType.SMOKE_GRENADE) ||
                    nearestDist <= 2.2f
                ) {
                    // Crouch down tactically when opening fire at ranged targets
                    if (weapon.type != WeaponType.KNIFE && nearestDist in 2.6f..28f && bot.botCrouchTimerSec <= 0f) {
                        bot.botCrouchTimerSec = 0.85f + rnd.nextFloat() * 0.70f
                    }
                    // Fire burst with difficulty inaccuracy
                    val yawErr = (rnd.nextFloat() * 2f - 1f) * difficulty.aimInaccuracyDeg
                    val pitchErr = (rnd.nextFloat() * 2f - 1f) * difficulty.aimInaccuracyDeg * 0.8f
                    val shotYaw = Math.toRadians((bot.yawDeg + yawErr).toDouble())
                    val shotPitch = Math.toRadians((bot.pitchDeg + pitchErr).toDouble())
                    val dirX = (sin(shotYaw) * cos(shotPitch)).toFloat()
                    val dirY = sin(shotPitch).toFloat()
                    val dirZ = (cos(shotYaw) * cos(shotPitch)).toFloat()
                    onFireShot(bot, dirX, dirY, dirZ)

                    bot.botBurstRemaining--
                    if (bot.botBurstRemaining <= 0) {
                        bot.botBurstRemaining = difficulty.burstLength
                        bot.reactionTimerSec = 0.15f + rnd.nextFloat() * 0.25f
                    }
                }
            }

            bot.crouching = weapon.type != WeaponType.KNIFE && (bot.botCrouchTimerSec > 0f || bot.reloadTimerSec > 0f)
            val crouchSpeedMult = if (bot.crouching) 0.54f else 1.0f
            val combatSpeed = 4.6f * weapon.type.moveSpeedMult * difficulty.moveSpeedFactor * crouchSpeedMult

            // Tactical combat strafe
            bot.botStrafeTimer -= dt
            if (bot.botStrafeTimer <= 0f) {
                bot.botStrafeDir = if (rnd.nextBoolean()) 1f else -1f
                bot.botStrafeTimer = 0.7f + rnd.nextFloat() * 0.9f
            }
            if (nearestDist > 8f) {
                val strafeX = -tz / horiz * bot.botStrafeDir * 0.65f + (tx / horiz) * 0.45f
                val strafeZ = tx / horiz * bot.botStrafeDir * 0.65f + (tz / horiz) * 0.45f
                wishSpeedX = strafeX * combatSpeed
                wishSpeedZ = strafeZ * combatSpeed
            } else if (nearestDist > 2.5f) {
                wishSpeedX = (-tz / horiz) * bot.botStrafeDir * combatSpeed * 0.75f
                wishSpeedZ = (tx / horiz) * bot.botStrafeDir * combatSpeed * 0.75f
            }
        } else {
            bot.crouching = false
            bot.botCrouchTimerSec = 0f
            val moveSpeed = 4.6f * weapon.type.moveSpeedMult * difficulty.moveSpeedFactor
            // Reset reaction delay for next encounter
            bot.reactionTimerSec = difficulty.reactionTimeSec
            bot.botBurstRemaining = difficulty.burstLength

            // Navigate along waypoint graph
            bot.botPathRefreshTimer -= dt
            val wp = pickTargetWaypoint(bot, hostages, mode)
            if (wp != null) {
                val dx = wp.x - bot.x
                val dz = wp.z - bot.z
                val distSq = dx * dx + dz * dz
                if (distSq < 1.9f * 1.9f || bot.botPathRefreshTimer <= 0f) {
                    if (distSq < 1.9f * 1.9f) {
                        bot.targetWaypointId = chooseNextNeighbor(wp, bot, hostages, mode)
                    } else if (bot.botPathRefreshTimer <= 0f) {
                        bot.targetWaypointId = findNearestWaypointId(bot.x, bot.y, bot.z)
                    }
                    bot.botPathRefreshTimer = 4.5f
                }

                val targetWp = mapData.waypoints.getOrNull(bot.targetWaypointId) ?: wp
                val tx = targetWp.x - bot.x
                val tz = targetWp.z - bot.z
                val d = sqrt(tx * tx + tz * tz).coerceAtLeast(0.01f)
                wishSpeedX = (tx / d) * moveSpeed
                wishSpeedZ = (tz / d) * moveSpeed

                val desiredYaw = Math.toDegrees(atan2(tx.toDouble(), tz.toDouble())).toFloat()
                bot.yawDeg = approachAngle(bot.yawDeg, desiredYaw, 200f * dt)
                bot.pitchDeg = approachAngle(bot.pitchDeg, 0f, 160f * dt)

                // Jump occasionally if stuck against a ledge
                val horizSpeed = sqrt(bot.vx * bot.vx + bot.vz * bot.vz)
                if (horizSpeed < 0.8f && bot.onGround && rnd.nextFloat() < 0.04f) {
                    jump = true
                }
            }
        }

        val prevX = bot.x
        val prevZ = bot.z
        PhysicsAndRaycast.moveAndCollide(
            bot, wishSpeedX, wishSpeedZ, jump, dt,
            mapData.blocks,
            mapData.worldMinX, mapData.worldMaxX,
            mapData.worldMinZ, mapData.worldMaxZ,
            mapData.objMesh
        )
        val moved = sqrt((bot.x - prevX) * (bot.x - prevX) + (bot.z - prevZ) * (bot.z - prevZ))
        val horizSpeed = sqrt(bot.vx * bot.vx + bot.vz * bot.vz)
        val yawRad = Math.toRadians(bot.yawDeg.toDouble())
        val fwdX = sin(yawRad).toFloat()
        val fwdZ = cos(yawRad).toFloat()
        val rightX = -cos(yawRad).toFloat()
        val rightZ = sin(yawRad).toFloat()
        val localFwd = bot.vx * fwdX + bot.vz * fwdZ
        val localStrafe = bot.vx * rightX + bot.vz * rightZ

        val targetMoveBlend = (horizSpeed / 4.2f).coerceIn(0f, 1.15f)
        val animBlend = (10f * dt).coerceIn(0f, 1f)
        bot.moveBlend += (targetMoveBlend - bot.moveBlend) * animBlend
        val targetStrideSign = if (localFwd < -0.45f) -1f else 1f
        bot.strideSign += (targetStrideSign - bot.strideSign) * (8f * dt).coerceIn(0f, 1f)
        val targetLean = (localStrafe / 4.5f).coerceIn(-1f, 1f) * 6.5f
        bot.strafeLeanDeg += (targetLean - bot.strafeLeanDeg) * (9f * dt).coerceIn(0f, 1f)
        bot.crouchBlend += ((if (bot.crouching) 1f else 0f) - bot.crouchBlend) * (12f * dt).coerceIn(0f, 1f)
        bot.visualY += (bot.y - bot.visualY) * (18f * dt).coerceIn(0f, 1f)
        bot.walkCycle += moved * 2.55f * (if (localFwd < -0.35f) -1f else 1f)

        // Head/aim leads while lower body follows organically
        val bodyTurnRate = if (nearestEnemy != null) 220f * dt else 155f * dt
        bot.bodyYawDeg = approachAngle(bot.bodyYawDeg, bot.yawDeg, bodyTurnRate)
        val targetAim = if (nearestEnemy != null || bot.muzzleFlashTimer > 0f || bot.reloadTimerSec > 0f) 1f else 0f
        bot.aimBlend += (targetAim - bot.aimBlend) * (6.5f * dt).coerceIn(0f, 1f)
    }

    private fun finishReload(bot: Combatant) {
        val w = bot.activeWeapon()
        val needed = (w.type.clipSize - w.clipAmmo).coerceAtLeast(0)
        val take = minOf(needed, w.reserveAmmo)
        w.clipAmmo += take
        w.reserveAmmo -= take
    }

    private fun pickTargetWaypoint(
        bot: Combatant,
        hostages: List<HostageEntity>,
        mode: GameMode
    ): Waypoint? {
        if (mapData.waypoints.isEmpty()) return null
        if (bot.targetWaypointId !in mapData.waypoints.indices) {
            bot.targetWaypointId = findNearestWaypointId(bot.x, bot.y, bot.z)
        }
        return mapData.waypoints.getOrNull(bot.targetWaypointId)
    }

    private fun chooseNextNeighbor(
        current: Waypoint,
        bot: Combatant,
        hostages: List<HostageEntity>,
        mode: GameMode
    ): Int {
        if (current.neighbors.isEmpty()) return current.id
        // Objective bias for cs_italy
        if (mode == GameMode.CLASSIC_RESCUE && bot.team == Team.COUNTER_TERRORIST) {
            val activeHostage = hostages.firstOrNull { it.alive && !it.rescued }
            if (activeHostage != null && rnd.nextFloat() < 0.7f) {
                var bestId = current.neighbors.first()
                var bestD = Float.MAX_VALUE
                for (nid in current.neighbors) {
                    val nw = mapData.waypoints[nid]
                    val d = (nw.x - activeHostage.x) * (nw.x - activeHostage.x) +
                        (nw.z - activeHostage.z) * (nw.z - activeHostage.z)
                    if (d < bestD) {
                        bestD = d
                        bestId = nid
                    }
                }
                return bestId
            }
        }
        return current.neighbors[rnd.nextInt(current.neighbors.size)]
    }

    private fun findNearestWaypointId(x: Float, y: Float, z: Float): Int {
        var bestId = 0
        var bestDist = Float.MAX_VALUE
        for (wp in mapData.waypoints) {
            val dx = wp.x - x
            val dy = (wp.y - y) * 2.2f
            val dz = wp.z - z
            val d = dx * dx + dy * dy + dz * dz
            if (d < bestDist) {
                bestDist = d
                bestId = wp.id
            }
        }
        return bestId
    }

    private fun approachAngle(current: Float, target: Float, maxDelta: Float): Float {
        var diff = ((target - current + 540f) % 360f) - 180f
        if (diff > maxDelta) diff = maxDelta
        if (diff < -maxDelta) diff = -maxDelta
        return current + diff
    }
}
