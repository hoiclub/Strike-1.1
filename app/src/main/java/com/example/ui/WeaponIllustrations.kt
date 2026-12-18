package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.game.model.WeaponType

enum class EquipmentIconKind {
    KEVLAR,
    KEVLAR_HELMET,
    HE_GRENADE,
    SMOKE_GRENADE
}

@Composable
fun WeaponIllustrationCanvas(
    weapon: WeaponType,
    modifier: Modifier = Modifier,
    muted: Boolean = false
) {
    Canvas(
        modifier = modifier.semantics {
            contentDescription = weapon.displayName
        }
    ) {
        val w = size.width
        val h = size.height
        val alpha = if (muted) 0.45f else 1.0f

        when (weapon) {
            WeaponType.KNIFE -> drawKnife(w, h, alpha)
            WeaponType.GLOCK18 -> drawGlock18(w, h, alpha)
            WeaponType.USP45 -> drawUsp45(w, h, alpha)
            WeaponType.P228 -> drawP228(w, h, alpha)
            WeaponType.DEAGLE -> drawDeagle(w, h, alpha)
            WeaponType.FIVESEVEN -> drawFiveSeven(w, h, alpha)
            WeaponType.ELITES -> drawElites(w, h, alpha)
            WeaponType.M3_SHOTGUN -> drawM3Shotgun(w, h, alpha)
            WeaponType.XM1014 -> drawXm1014(w, h, alpha)
            WeaponType.TMP -> drawTmp(w, h, alpha)
            WeaponType.MAC10 -> drawMac10(w, h, alpha)
            WeaponType.MP5_NAVY -> drawMp5(w, h, alpha)
            WeaponType.UMP45 -> drawUmp45(w, h, alpha)
            WeaponType.P90 -> drawP90(w, h, alpha)
            WeaponType.GALIL -> drawGalil(w, h, alpha)
            WeaponType.FAMAS -> drawFamas(w, h, alpha)
            WeaponType.AK47 -> drawAk47(w, h, alpha)
            WeaponType.M4A1 -> drawM4A1(w, h, alpha)
            WeaponType.SG552 -> drawSg552(w, h, alpha)
            WeaponType.AUG -> drawAug(w, h, alpha)
            WeaponType.SCOUT -> drawScout(w, h, alpha)
            WeaponType.AWP -> drawAwp(w, h, alpha)
            WeaponType.M249 -> drawM249(w, h, alpha)
            WeaponType.HE_GRENADE -> drawHeGrenade(w, h, alpha)
            WeaponType.SMOKE_GRENADE -> drawSmokeGrenade(w, h, alpha)
        }
    }
}

@Composable
fun EquipmentIllustrationCanvas(
    kind: EquipmentIconKind,
    modifier: Modifier = Modifier,
    muted: Boolean = false
) {
    Canvas(
        modifier = modifier.semantics {
            contentDescription = kind.name
        }
    ) {
        val w = size.width
        val h = size.height
        val alpha = if (muted) 0.45f else 1.0f
        when (kind) {
            EquipmentIconKind.KEVLAR -> drawKevlarVest(w, h, withHelmet = false, alpha = alpha)
            EquipmentIconKind.KEVLAR_HELMET -> drawKevlarVest(w, h, withHelmet = true, alpha = alpha)
            EquipmentIconKind.HE_GRENADE -> drawHeGrenade(w, h, alpha)
            EquipmentIconKind.SMOKE_GRENADE -> drawSmokeGrenade(w, h, alpha)
        }
    }
}

private fun DrawScope.drawPistolGrip(
    x: Float,
    y: Float,
    gripW: Float,
    gripH: Float,
    lean: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(x, y)
        lineTo(x + gripW, y)
        lineTo(x + gripW - lean, y + gripH)
        lineTo(x - lean, y + gripH)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawGlock18(w: Float, h: Float, a: Float) {
    val slideDark = Color(0xFF2B313B).copy(alpha = a)
    val slideTop = Color(0xFF475161).copy(alpha = a)
    val polymer = Color(0xFF171A20).copy(alpha = a)
    val accent = Color(0xFF8CA0B8).copy(alpha = a)

    val sx = w * 0.24f
    val sy = h * 0.26f
    val sw = w * 0.52f
    val sh = h * 0.19f

    // Grip + mag baseplate
    drawPistolGrip(sx + sw * 0.08f, sy + sh * 0.9f, sw * 0.22f, h * 0.42f, w * 0.06f, polymer)
    drawRoundRect(
        color = slideDark,
        topLeft = Offset(sx + sw * 0.01f, sy + sh * 0.9f + h * 0.39f),
        size = Size(sw * 0.24f, h * 0.07f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Trigger guard
    drawRect(
        color = polymer,
        topLeft = Offset(sx + sw * 0.27f, sy + sh * 0.95f),
        size = Size(sw * 0.16f, h * 0.16f),
        style = Stroke(width = h * 0.045f)
    )
    // Polymer lower frame
    drawRect(color = polymer, topLeft = Offset(sx + sw * 0.04f, sy + sh * 0.78f), size = Size(sw * 0.88f, sh * 0.45f))
    // Squared Glock slide
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(slideTop, slideDark)),
        topLeft = Offset(sx, sy),
        size = Size(sw, sh),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Ejection port & serrations
    drawRect(color = accent, topLeft = Offset(sx + sw * 0.44f, sy + sh * 0.12f), size = Size(sw * 0.18f, sh * 0.30f))
    for (i in 0..3) {
        val lx = sx + sw * (0.07f + i * 0.04f)
        drawLine(accent.copy(alpha = a * 0.55f), Offset(lx, sy + sh * 0.2f), Offset(lx, sy + sh * 0.8f), strokeWidth = 2f)
    }
    // Front & rear sights
    drawRect(accent, Offset(sx + sw * 0.02f, sy - h * 0.04f), Size(sw * 0.05f, h * 0.04f))
    drawRect(accent, Offset(sx + sw * 0.91f, sy - h * 0.04f), Size(sw * 0.04f, h * 0.04f))
}

private fun DrawScope.drawUsp45(w: Float, h: Float, a: Float) {
    val slide = Color(0xFF39424E).copy(alpha = a)
    val frame = Color(0xFF1F242B).copy(alpha = a)
    val suppressor = Color(0xFF252A32).copy(alpha = a)
    val highlight = Color(0xFF9EB0C6).copy(alpha = a)

    val sx = w * 0.15f
    val sy = h * 0.27f
    val sw = w * 0.43f
    val sh = h * 0.18f

    drawPistolGrip(sx + sw * 0.07f, sy + sh * 0.9f, sw * 0.25f, h * 0.41f, w * 0.045f, frame)
    drawRect(color = frame, topLeft = Offset(sx + sw * 0.28f, sy + sh * 0.92f), size = Size(sw * 0.18f, h * 0.15f), style = Stroke(h * 0.04f))
    drawRect(color = frame, topLeft = Offset(sx + sw * 0.05f, sy + sh * 0.78f), size = Size(sw * 0.9f, sh * 0.48f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(highlight.copy(alpha = a * 0.75f), slide)),
        topLeft = Offset(sx, sy),
        size = Size(sw, sh),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Iconic USP Silencer
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF535D6C).copy(alpha = a), suppressor)),
        topLeft = Offset(sx + sw * 0.98f, sy + sh * 0.10f),
        size = Size(w * 0.29f, sh * 0.76f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawLine(highlight.copy(alpha = a * 0.45f), Offset(sx + sw * 1.04f, sy + sh * 0.35f), Offset(sx + sw * 0.98f + w * 0.27f, sy + sh * 0.35f), strokeWidth = 2f)
}

private fun DrawScope.drawP228(w: Float, h: Float, a: Float) {
    val alloy = Color(0xFF586577).copy(alpha = a)
    val dark = Color(0xFF1D222A).copy(alpha = a)
    val steel = Color(0xFFA2B3C8).copy(alpha = a)

    val sx = w * 0.25f
    val sy = h * 0.28f
    val sw = w * 0.47f
    val sh = h * 0.19f

    drawPistolGrip(sx + sw * 0.08f, sy + sh * 0.9f, sw * 0.26f, h * 0.39f, w * 0.05f, dark)
    drawRect(dark, Offset(sx + sw * 0.28f, sy + sh * 0.92f), Size(sw * 0.17f, h * 0.15f), style = Stroke(h * 0.04f))
    drawRoundRect(dark, Offset(sx + sw * 0.04f, sy + sh * 0.72f), Size(sw * 0.86f, sh * 0.5f), CornerRadius(3f, 3f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(steel, alloy)),
        topLeft = Offset(sx, sy),
        size = Size(sw, sh),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRect(dark, Offset(sx + sw * 0.44f, sy + sh * 0.15f), Size(sw * 0.18f, sh * 0.3f))
}

private fun DrawScope.drawDeagle(w: Float, h: Float, a: Float) {
    val chromeLight = Color(0xFFE6EDF5).copy(alpha = a)
    val chromeMid = Color(0xFF9BA9BA).copy(alpha = a)
    val chromeDark = Color(0xFF606D7E).copy(alpha = a)
    val grip = Color(0xFF1A1D22).copy(alpha = a)

    val sx = w * 0.18f
    val sy = h * 0.24f
    val sw = w * 0.62f
    val sh = h * 0.23f

    drawPistolGrip(sx + sw * 0.05f, sy + sh * 0.9f, sw * 0.21f, h * 0.43f, w * 0.06f, grip)
    drawRect(chromeDark, Offset(sx + sw * 0.23f, sy + sh * 0.95f), Size(sw * 0.14f, h * 0.15f), style = Stroke(h * 0.045f))
    // Heavy Desert Eagle chrome frame + barrel shroud
    drawRect(
        brush = Brush.verticalGradient(listOf(chromeMid, chromeDark)),
        topLeft = Offset(sx + sw * 0.03f, sy + sh * 0.65f),
        size = Size(sw * 0.94f, sh * 0.5f)
    )
    // Tapered triangular barrel tip
    val slidePath = Path().apply {
        moveTo(sx, sy)
        lineTo(sx + sw * 0.96f, sy)
        lineTo(sx + sw, sy + sh * 0.55f)
        lineTo(sx + sw * 0.96f, sy + sh)
        lineTo(sx, sy + sh)
        close()
    }
    drawPath(slidePath, Brush.verticalGradient(listOf(chromeLight, chromeMid, chromeDark)))
    // Cutout top rib
    drawRect(chromeDark, Offset(sx + sw * 0.35f, sy + sh * 0.14f), Size(sw * 0.22f, sh * 0.36f))
    drawRect(grip, Offset(sx + sw * 0.02f, sy - h * 0.04f), Size(sw * 0.045f, h * 0.04f))
}

private fun DrawScope.drawFiveSeven(w: Float, h: Float, a: Float) {
    val slide = Color(0xFF4B5563).copy(alpha = a)
    val frame = Color(0xFF1D2228).copy(alpha = a)
    val steel = Color(0xFF9FB0C4).copy(alpha = a)

    val sx = w * 0.23f
    val sy = h * 0.25f
    val sw = w * 0.54f
    val sh = h * 0.18f

    drawPistolGrip(sx + sw * 0.07f, sy + sh * 0.9f, sw * 0.23f, h * 0.42f, w * 0.05f, frame)
    drawRect(frame, Offset(sx + sw * 0.27f, sy + sh * 0.92f), Size(sw * 0.16f, h * 0.15f), style = Stroke(h * 0.04f))
    drawRoundRect(frame, Offset(sx + sw * 0.04f, sy + sh * 0.72f), Size(sw * 0.90f, sh * 0.52f), CornerRadius(3f, 3f))
    drawRoundRect(Brush.verticalGradient(listOf(steel, slide)), Offset(sx, sy), Size(sw, sh), CornerRadius(4f, 4f))
    drawRect(steel, Offset(sx + sw * 0.44f, sy + sh * 0.14f), Size(sw * 0.18f, sh * 0.28f))
}

private fun DrawScope.drawElites(w: Float, h: Float, a: Float) {
    val slide = Color(0xFF3A4452).copy(alpha = a)
    val steel = Color(0xFFBAC7D6).copy(alpha = a)
    val grip = Color(0xFF1A1E24).copy(alpha = a)

    for (idx in 0..1) {
        val sx = if (idx == 0) w * 0.08f else w * 0.46f
        val sy = if (idx == 0) h * 0.24f else h * 0.34f
        val sw = w * 0.42f
        val sh = h * 0.16f
        drawPistolGrip(sx + sw * 0.07f, sy + sh * 0.85f, sw * 0.22f, h * 0.34f, w * 0.04f, grip)
        drawRoundRect(grip, Offset(sx + sw * 0.04f, sy + sh * 0.65f), Size(sw * 0.78f, sh * 0.42f), CornerRadius(3f, 3f))
        drawRoundRect(Brush.verticalGradient(listOf(steel, slide)), Offset(sx, sy), Size(sw * 0.82f, sh), CornerRadius(4f, 4f))
        drawRect(steel, Offset(sx + sw * 0.72f, sy + sh * 0.20f), Size(sw * 0.26f, sh * 0.55f))
    }
}

private fun DrawScope.drawM3Shotgun(w: Float, h: Float, a: Float) {
    val wood = Color(0xFF8B4F2B).copy(alpha = a)
    val woodDark = Color(0xFF5D3118).copy(alpha = a)
    val metal = Color(0xFF2B313B).copy(alpha = a)
    val steel = Color(0xFF6B7787).copy(alpha = a)

    val rx = w * 0.33f
    val ry = h * 0.35f
    // Stock
    val stock = Path().apply {
        moveTo(w * 0.06f, ry + h * 0.04f)
        lineTo(rx + w * 0.02f, ry + h * 0.02f)
        lineTo(rx + w * 0.02f, ry + h * 0.17f)
        lineTo(w * 0.06f, ry + h * 0.32f)
        close()
    }
    drawPath(stock, Brush.verticalGradient(listOf(wood, woodDark)))
    // Receiver
    drawRoundRect(metal, Offset(rx, ry), Size(w * 0.22f, h * 0.18f), CornerRadius(4f, 4f))
    // Long barrel + under-barrel tube magazine
    drawRect(steel, Offset(rx + w * 0.22f, ry + h * 0.02f), Size(w * 0.39f, h * 0.06f))
    drawRect(metal, Offset(rx + w * 0.22f, ry + h * 0.09f), Size(w * 0.31f, h * 0.065f))
    // Ribbed pump fore-end
    drawRoundRect(wood, Offset(rx + w * 0.25f, ry + h * 0.075f), Size(w * 0.17f, h * 0.11f), CornerRadius(4f, 4f))
    for (i in 0..4) {
        val px = rx + w * (0.27f + i * 0.03f)
        drawLine(woodDark, Offset(px, ry + h * 0.08f), Offset(px, ry + h * 0.18f), strokeWidth = 2f)
    }
}

private fun DrawScope.drawXm1014(w: Float, h: Float, a: Float) {
    val body = Color(0xFF232830).copy(alpha = a)
    val rail = Color(0xFF566272).copy(alpha = a)
    val accent = Color(0xFF8392A6).copy(alpha = a)

    val rx = w * 0.30f
    val ry = h * 0.34f
    // Tactical stock + pistol grip
    drawRect(body, Offset(w * 0.06f, ry + h * 0.02f), Size(w * 0.25f, h * 0.14f))
    drawRect(body, Offset(w * 0.06f, ry + h * 0.12f), Size(w * 0.08f, h * 0.18f))
    drawPistolGrip(rx - w * 0.01f, ry + h * 0.14f, w * 0.07f, h * 0.25f, w * 0.03f, body)
    // Receiver & top Picatinny rail
    drawRoundRect(body, Offset(rx, ry), Size(w * 0.24f, h * 0.18f), CornerRadius(4f, 4f))
    drawRect(rail, Offset(rx + w * 0.02f, ry - h * 0.035f), Size(w * 0.20f, h * 0.035f))
    // Barrel & wide handguard shroud
    drawRect(accent, Offset(rx + w * 0.24f, ry + h * 0.02f), Size(w * 0.40f, h * 0.06f))
    drawRoundRect(rail, Offset(rx + w * 0.23f, ry + h * 0.08f), Size(w * 0.25f, h * 0.10f), CornerRadius(4f, 4f))
}

private fun DrawScope.drawMp5(w: Float, h: Float, a: Float) {
    val dark = Color(0xFF1E232A).copy(alpha = a)
    val mid = Color(0xFF3A4350).copy(alpha = a)
    val steel = Color(0xFF7B8A9C).copy(alpha = a)

    val rx = w * 0.26f
    val ry = h * 0.31f
    // Retractable buttstock
    drawLine(steel, Offset(w * 0.09f, ry + h * 0.04f), Offset(rx, ry + h * 0.04f), strokeWidth = h * 0.05f)
    drawLine(steel, Offset(w * 0.09f, ry + h * 0.14f), Offset(rx, ry + h * 0.14f), strokeWidth = h * 0.04f)
    drawRect(dark, Offset(w * 0.07f, ry + h * 0.02f), Size(w * 0.04f, h * 0.22f))
    // Pistol grip + curved 30rd magazine
    drawPistolGrip(rx + w * 0.04f, ry + h * 0.16f, w * 0.07f, h * 0.27f, w * 0.03f, dark)
    val mag = Path().apply {
        moveTo(rx + w * 0.18f, ry + h * 0.16f)
        lineTo(rx + w * 0.245f, ry + h * 0.16f)
        lineTo(rx + w * 0.295f, ry + h * 0.48f)
        lineTo(rx + w * 0.23f, ry + h * 0.50f)
        close()
    }
    drawPath(mag, mid)
    // Upper receiver & sloped handguard
    drawRoundRect(mid, Offset(rx, ry), Size(w * 0.30f, h * 0.17f), CornerRadius(4f, 4f))
    drawRoundRect(dark, Offset(rx + w * 0.28f, ry + h * 0.05f), Size(w * 0.19f, h * 0.12f), CornerRadius(6f, 6f))
    // Barrel + front hooded sight
    drawRect(steel, Offset(rx + w * 0.45f, ry + h * 0.04f), Size(w * 0.16f, h * 0.055f))
    drawCircle(steel, radius = h * 0.045f, center = Offset(rx + w * 0.53f, ry + h * 0.01f), style = Stroke(2.5f))
}

private fun DrawScope.drawTmp(w: Float, h: Float, a: Float) {
    val oliveDark = Color(0xFF282E28).copy(alpha = a)
    val polymer = Color(0xFF1A1E24).copy(alpha = a)
    val steel = Color(0xFF6B7888).copy(alpha = a)

    val rx = w * 0.17f
    val ry = h * 0.32f
    drawPistolGrip(rx + w * 0.05f, ry + h * 0.15f, w * 0.07f, h * 0.28f, w * 0.02f, polymer)
    drawPistolGrip(rx + w * 0.24f, ry + h * 0.15f, w * 0.06f, h * 0.22f, -w * 0.015f, polymer)
    drawRect(steel, Offset(rx + w * 0.04f, ry + h * 0.40f), Size(w * 0.055f, h * 0.16f))
    drawRoundRect(oliveDark, Offset(rx, ry), Size(w * 0.31f, h * 0.17f), CornerRadius(4f, 4f))
    drawRoundRect(Brush.verticalGradient(listOf(steel, polymer)), Offset(rx + w * 0.30f, ry + h * 0.02f), Size(w * 0.33f, h * 0.12f), CornerRadius(5f, 5f))
}

private fun DrawScope.drawMac10(w: Float, h: Float, a: Float) {
    val body = Color(0xFF2B313B).copy(alpha = a)
    val steel = Color(0xFF7B8899).copy(alpha = a)

    val rx = w * 0.23f
    val ry = h * 0.28f
    drawPistolGrip(rx + w * 0.10f, ry + h * 0.17f, w * 0.075f, h * 0.32f, w * 0.02f, body)
    drawRect(steel, Offset(rx + w * 0.095f, ry + h * 0.45f), Size(w * 0.055f, h * 0.20f))
    drawRoundRect(Brush.verticalGradient(listOf(steel, body)), Offset(rx, ry), Size(w * 0.30f, h * 0.19f), CornerRadius(3f, 3f))
    drawRect(steel, Offset(rx + w * 0.30f, ry + h * 0.045f), Size(w * 0.21f, h * 0.065f))
}

private fun DrawScope.drawUmp45(w: Float, h: Float, a: Float) {
    val body = Color(0xFF21262E).copy(alpha = a)
    val rail = Color(0xFF4A5564).copy(alpha = a)
    val steel = Color(0xFF7D8C9E).copy(alpha = a)

    val rx = w * 0.26f
    val ry = h * 0.31f
    drawRoundRect(body, Offset(w * 0.07f, ry + h * 0.02f), Size(w * 0.20f, h * 0.14f), CornerRadius(3f, 3f))
    drawPistolGrip(rx + w * 0.02f, ry + h * 0.16f, w * 0.065f, h * 0.26f, w * 0.025f, body)
    // Straight .45 mag
    drawRect(rail, Offset(rx + w * 0.17f, ry + h * 0.16f), Size(w * 0.06f, h * 0.34f))
    drawRoundRect(body, Offset(rx, ry), Size(w * 0.36f, h * 0.17f), CornerRadius(4f, 4f))
    drawRect(rail, Offset(rx + w * 0.04f, ry - h * 0.03f), Size(w * 0.24f, h * 0.03f))
    drawRect(steel, Offset(rx + w * 0.36f, ry + h * 0.05f), Size(w * 0.21f, h * 0.055f))
}

private fun DrawScope.drawP90(w: Float, h: Float, a: Float) {
    val body = Color(0xFF282E36).copy(alpha = a)
    val bodyLight = Color(0xFF424B57).copy(alpha = a)
    val magAmber = Color(0xFFD0983A).copy(alpha = a * 0.8f)

    // Futuristic bullpup silhouette
    val frame = Path().apply {
        moveTo(w * 0.14f, h * 0.35f)
        lineTo(w * 0.72f, h * 0.32f)
        lineTo(w * 0.78f, h * 0.48f)
        lineTo(w * 0.65f, h * 0.68f)
        lineTo(w * 0.54f, h * 0.68f)
        lineTo(w * 0.50f, h * 0.52f)
        lineTo(w * 0.36f, h * 0.52f)
        lineTo(w * 0.31f, h * 0.68f)
        lineTo(w * 0.14f, h * 0.68f)
        close()
    }
    drawPath(frame, Brush.verticalGradient(listOf(bodyLight, body)))
    // Thumbhole cutout
    drawRoundRect(Color(0xFF10141B), Offset(w * 0.22f, h * 0.46f), Size(w * 0.10f, h * 0.13f), CornerRadius(6f, 6f))
    // Horizontal top 50rd translucent magazine
    drawRoundRect(magAmber, Offset(w * 0.26f, h * 0.26f), Size(w * 0.38f, h * 0.085f), CornerRadius(4f, 4f))
    // Sight bridge & short barrel
    drawRect(bodyLight, Offset(w * 0.62f, h * 0.19f), Size(w * 0.12f, h * 0.13f))
    drawRect(Color(0xFF8393A7).copy(alpha = a), Offset(w * 0.76f, h * 0.37f), Size(w * 0.09f, h * 0.06f))
}

private fun DrawScope.drawAk47(w: Float, h: Float, a: Float) {
    val woodLight = Color(0xFFB55D2B).copy(alpha = a)
    val woodDark = Color(0xFF7B3715).copy(alpha = a)
    val steel = Color(0xFF2B3038).copy(alpha = a)
    val steelHighlight = Color(0xFF6B7788).copy(alpha = a)

    val rx = w * 0.28f
    val ry = h * 0.33f
    // Mahogany wood buttstock
    val stock = Path().apply {
        moveTo(w * 0.05f, ry + h * 0.05f)
        lineTo(rx, ry + h * 0.01f)
        lineTo(rx, ry + h * 0.16f)
        lineTo(w * 0.05f, ry + h * 0.31f)
        close()
    }
    drawPath(stock, Brush.verticalGradient(listOf(woodLight, woodDark)))
    // Pistol grip
    drawPistolGrip(rx + w * 0.01f, ry + h * 0.15f, w * 0.065f, h * 0.26f, w * 0.03f, woodDark)
    // Iconic curved AK banana magazine
    val mag = Path().apply {
        moveTo(rx + w * 0.15f, ry + h * 0.16f)
        lineTo(rx + w * 0.22f, ry + h * 0.16f)
        lineTo(rx + w * 0.31f, ry + h * 0.50f)
        lineTo(rx + w * 0.23f, ry + h * 0.53f)
        close()
    }
    drawPath(mag, Brush.verticalGradient(listOf(Color(0xFF3E4552).copy(alpha = a), steel)))
    // Receiver
    drawRoundRect(Brush.verticalGradient(listOf(steelHighlight, steel)), Offset(rx, ry), Size(w * 0.25f, h * 0.17f), CornerRadius(3f, 3f))
    // Wooden handguard & gas tube
    drawRoundRect(woodLight, Offset(rx + w * 0.25f, ry + h * 0.02f), Size(w * 0.19f, h * 0.13f), CornerRadius(3f, 3f))
    drawRect(steelHighlight, Offset(rx + w * 0.25f, ry - h * 0.015f), Size(w * 0.16f, h * 0.045f))
    // Long barrel + slanted muzzle brake + front sight post
    drawRect(steelHighlight, Offset(rx + w * 0.44f, ry + h * 0.04f), Size(w * 0.23f, h * 0.055f))
    drawRect(steel, Offset(rx + w * 0.57f, ry - h * 0.05f), Size(w * 0.025f, h * 0.10f))
}

private fun DrawScope.drawM4A1(w: Float, h: Float, a: Float) {
    val body = Color(0xFF262C35).copy(alpha = a)
    val rail = Color(0xFF4F5B6B).copy(alpha = a)
    val steel = Color(0xFF8896A9).copy(alpha = a)

    val rx = w * 0.27f
    val ry = h * 0.34f
    // Collapsible crane stock
    drawRect(rail, Offset(w * 0.14f, ry + h * 0.03f), Size(w * 0.14f, h * 0.06f))
    val stock = Path().apply {
        moveTo(w * 0.06f, ry)
        lineTo(w * 0.22f, ry)
        lineTo(w * 0.22f, ry + h * 0.14f)
        lineTo(w * 0.06f, ry + h * 0.24f)
        close()
    }
    drawPath(stock, body)
    // Grip & curved STANAG mag
    drawPistolGrip(rx + w * 0.01f, ry + h * 0.15f, w * 0.06f, h * 0.25f, w * 0.025f, body)
    val mag = Path().apply {
        moveTo(rx + w * 0.14f, ry + h * 0.15f)
        lineTo(rx + w * 0.205f, ry + h * 0.15f)
        lineTo(rx + w * 0.23f, ry + h * 0.44f)
        lineTo(rx + w * 0.165f, ry + h * 0.45f)
        close()
    }
    drawPath(mag, rail)
    // Upper/lower receiver + carry handle
    drawRoundRect(body, Offset(rx, ry), Size(w * 0.23f, h * 0.16f), CornerRadius(3f, 3f))
    drawRect(rail, Offset(rx + w * 0.03f, ry - h * 0.08f), Size(w * 0.17f, h * 0.075f))
    // Handguard + front triangular sight + silencer
    drawRoundRect(rail, Offset(rx + w * 0.23f, ry + h * 0.02f), Size(w * 0.17f, h * 0.12f), CornerRadius(3f, 3f))
    drawRect(body, Offset(rx + w * 0.40f, ry - h * 0.07f), Size(w * 0.035f, h * 0.11f))
    drawRect(steel, Offset(rx + w * 0.40f, ry + h * 0.045f), Size(w * 0.11f, h * 0.045f))
    // Detachable suppressor
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(steel, body)),
        topLeft = Offset(rx + w * 0.50f, ry + h * 0.02f),
        size = Size(w * 0.17f, h * 0.095f),
        cornerRadius = CornerRadius(4f, 4f)
    )
}

private fun DrawScope.drawSg552(w: Float, h: Float, a: Float) {
    val olive = Color(0xFF475842).copy(alpha = a)
    val dark = Color(0xFF20252C).copy(alpha = a)
    val steel = Color(0xFF7D8B9D).copy(alpha = a)

    val rx = w * 0.27f
    val ry = h * 0.36f
    // Folding skeleton stock
    drawRect(dark, Offset(w * 0.08f, ry + h * 0.02f), Size(w * 0.19f, h * 0.14f), style = Stroke(width = h * 0.04f))
    drawRect(dark, Offset(w * 0.07f, ry), Size(w * 0.035f, h * 0.22f))
    drawPistolGrip(rx + w * 0.02f, ry + h * 0.15f, w * 0.06f, h * 0.25f, w * 0.025f, olive)
    // Translucent smoked mag
    drawRect(Color(0xFF56606C).copy(alpha = a * 0.8f), Offset(rx + w * 0.14f, ry + h * 0.15f), Size(w * 0.065f, h * 0.27f))
    // Receiver & olive handguard
    drawRoundRect(dark, Offset(rx, ry), Size(w * 0.24f, h * 0.16f), CornerRadius(3f, 3f))
    drawRoundRect(olive, Offset(rx + w * 0.24f, ry + h * 0.02f), Size(w * 0.18f, h * 0.12f), CornerRadius(4f, 4f))
    // Compact ACOG Scope
    drawRoundRect(steel, Offset(rx + w * 0.06f, ry - h * 0.11f), Size(w * 0.16f, h * 0.09f), CornerRadius(4f, 4f))
    drawCircle(Color(0xFF63D2FF).copy(alpha = a), radius = h * 0.03f, center = Offset(rx + w * 0.21f, ry - h * 0.065f))
    // Barrel
    drawRect(steel, Offset(rx + w * 0.42f, ry + h * 0.045f), Size(w * 0.22f, h * 0.05f))
}

private fun DrawScope.drawAug(w: Float, h: Float, a: Float) {
    val augOlive = Color(0xFF566B43).copy(alpha = a)
    val augLight = Color(0xFF728C5A).copy(alpha = a)
    val metal = Color(0xFF242931).copy(alpha = a)
    val barrel = Color(0xFF7F8E9F).copy(alpha = a)

    // Bullpup green chassis
    val chassis = Path().apply {
        moveTo(w * 0.10f, h * 0.35f)
        lineTo(w * 0.63f, h * 0.33f)
        lineTo(w * 0.65f, h * 0.49f)
        lineTo(w * 0.43f, h * 0.50f)
        lineTo(w * 0.39f, h * 0.72f)
        lineTo(w * 0.33f, h * 0.72f)
        lineTo(w * 0.34f, h * 0.52f)
        lineTo(w * 0.10f, h * 0.64f)
        close()
    }
    drawPath(chassis, Brush.verticalGradient(listOf(augLight, augOlive)))
    // Rear bullpup magazine + vertical foregrip
    drawRect(Color(0xFFB58A4A).copy(alpha = a * 0.85f), Offset(w * 0.18f, h * 0.50f), Size(w * 0.06f, h * 0.23f))
    drawPistolGrip(w * 0.56f, h * 0.49f, w * 0.045f, h * 0.20f, -w * 0.01f, metal)
    // Integrated Swarovski optic carry handle
    drawRect(metal, Offset(w * 0.36f, h * 0.25f), Size(w * 0.03f, h * 0.09f))
    drawRect(metal, Offset(w * 0.50f, h * 0.25f), Size(w * 0.03f, h * 0.09f))
    drawRoundRect(metal, Offset(w * 0.33f, h * 0.18f), Size(w * 0.24f, h * 0.08f), CornerRadius(5f, 5f))
    // Long barrel
    drawRect(barrel, Offset(w * 0.63f, h * 0.36f), Size(w * 0.26f, h * 0.055f))
}

private fun DrawScope.drawGalil(w: Float, h: Float, a: Float) {
    val body = Color(0xFF282E37).copy(alpha = a)
    val rail = Color(0xFF536071).copy(alpha = a)
    val steel = Color(0xFF7D8B9D).copy(alpha = a)

    val rx = w * 0.27f
    val ry = h * 0.34f
    // Folding tubular stock
    drawRect(rail, Offset(w * 0.07f, ry + h * 0.02f), Size(w * 0.20f, h * 0.12f), style = Stroke(h * 0.035f))
    drawPistolGrip(rx + w * 0.01f, ry + h * 0.15f, w * 0.06f, h * 0.25f, w * 0.025f, body)
    val mag = Path().apply {
        moveTo(rx + w * 0.15f, ry + h * 0.16f)
        lineTo(rx + w * 0.215f, ry + h * 0.16f)
        lineTo(rx + w * 0.285f, ry + h * 0.48f)
        lineTo(rx + w * 0.215f, ry + h * 0.50f)
        close()
    }
    drawPath(mag, rail)
    drawRoundRect(body, Offset(rx, ry), Size(w * 0.25f, h * 0.16f), CornerRadius(3f, 3f))
    drawRoundRect(rail, Offset(rx + w * 0.25f, ry + h * 0.02f), Size(w * 0.18f, h * 0.12f), CornerRadius(3f, 3f))
    drawRect(steel, Offset(rx + w * 0.43f, ry + h * 0.045f), Size(w * 0.23f, h * 0.055f))
}

private fun DrawScope.drawFamas(w: Float, h: Float, a: Float) {
    val chassis = Color(0xFF21262E).copy(alpha = a)
    val mid = Color(0xFF3E4754).copy(alpha = a)
    val steel = Color(0xFF7D8B9D).copy(alpha = a)

    // FAMAS bullpup silhouette + tall carry handle
    drawRoundRect(chassis, Offset(w * 0.11f, h * 0.38f), Size(w * 0.52f, h * 0.17f), CornerRadius(4f, 4f))
    drawRect(mid, Offset(w * 0.19f, h * 0.25f), Size(w * 0.34f, h * 0.06f))
    drawRect(mid, Offset(w * 0.20f, h * 0.25f), Size(w * 0.04f, h * 0.14f))
    drawRect(mid, Offset(w * 0.48f, h * 0.25f), Size(w * 0.04f, h * 0.14f))
    drawPistolGrip(w * 0.46f, h * 0.54f, w * 0.055f, h * 0.22f, w * 0.02f, chassis)
    // Rear bullpup straight mag + forward barrel
    drawRect(mid, Offset(w * 0.21f, h * 0.54f), Size(w * 0.065f, h * 0.26f))
    drawRect(steel, Offset(w * 0.63f, h * 0.41f), Size(w * 0.25f, h * 0.055f))
}

private fun DrawScope.drawScout(w: Float, h: Float, a: Float) {
    val stock = Color(0xFF565E68).copy(alpha = a)
    val dark = Color(0xFF232830).copy(alpha = a)
    val steel = Color(0xFF8C9AA8).copy(alpha = a)

    val y = h * 0.42f
    val chassis = Path().apply {
        moveTo(w * 0.05f, y)
        lineTo(w * 0.54f, y)
        lineTo(w * 0.54f, y + h * 0.12f)
        lineTo(w * 0.24f, y + h * 0.14f)
        lineTo(w * 0.18f, y + h * 0.27f)
        lineTo(w * 0.05f, y + h * 0.25f)
        close()
    }
    drawPath(chassis, stock)
    drawRect(steel, Offset(w * 0.54f, y + h * 0.015f), Size(w * 0.36f, h * 0.05f))
    drawRect(dark, Offset(w * 0.34f, y - h * 0.05f), Size(w * 0.02f, h * 0.05f))
    drawRect(dark, Offset(w * 0.45f, y - h * 0.05f), Size(w * 0.02f, h * 0.05f))
    drawRoundRect(dark, Offset(w * 0.28f, y - h * 0.14f), Size(w * 0.25f, h * 0.09f), CornerRadius(5f, 5f))
    drawCircle(Color(0xFF5CD1FF).copy(alpha = a), radius = h * 0.030f, center = Offset(w * 0.52f, y - h * 0.095f))
}

private fun DrawScope.drawAwp(w: Float, h: Float, a: Float) {
    val awpGreen = Color(0xFF4C6842).copy(alpha = a)
    val awpDark = Color(0xFF2E4229).copy(alpha = a)
    val barrel = Color(0xFF1F242B).copy(alpha = a)
    val steel = Color(0xFF7B899B).copy(alpha = a)

    val y = h * 0.41f
    // Iconic L96 thumbhole chassis
    val stock = Path().apply {
        moveTo(w * 0.04f, y)
        lineTo(w * 0.54f, y)
        lineTo(w * 0.54f, y + h * 0.15f)
        lineTo(w * 0.22f, y + h * 0.16f)
        lineTo(w * 0.17f, y + h * 0.28f)
        lineTo(w * 0.04f, y + h * 0.28f)
        close()
    }
    drawPath(stock, Brush.verticalGradient(listOf(awpGreen, awpDark)))
    // Thumbhole cutout
    drawRoundRect(Color(0xFF10141B), Offset(w * 0.09f, y + h * 0.06f), Size(w * 0.07f, h * 0.12f), CornerRadius(5f, 5f))
    // Magazine & Bipod
    drawRect(barrel, Offset(w * 0.33f, y + h * 0.15f), Size(w * 0.075f, h * 0.12f))
    drawLine(steel, Offset(w * 0.52f, y + h * 0.14f), Offset(w * 0.57f, y + h * 0.32f), strokeWidth = 3f)
    // Long heavy sniper barrel + muzzle brake
    drawRect(barrel, Offset(w * 0.54f, y + h * 0.01f), Size(w * 0.37f, h * 0.06f))
    drawRect(steel, Offset(w * 0.89f, y), Size(w * 0.055f, h * 0.08f))
    // Magnified sniper scope
    drawRect(steel, Offset(w * 0.30f, y - h * 0.06f), Size(w * 0.025f, h * 0.06f))
    drawRect(steel, Offset(w * 0.42f, y - h * 0.06f), Size(w * 0.025f, h * 0.06f))
    drawRoundRect(barrel, Offset(w * 0.23f, y - h * 0.17f), Size(w * 0.27f, h * 0.11f), CornerRadius(6f, 6f))
    drawCircle(Color(0xFF42C5FF).copy(alpha = a), radius = h * 0.038f, center = Offset(w * 0.49f, y - h * 0.115f))
}

private fun DrawScope.drawM249(w: Float, h: Float, a: Float) {
    val body = Color(0xFF282F38).copy(alpha = a)
    val oliveBox = Color(0xFF4E6240).copy(alpha = a)
    val steel = Color(0xFF8190A3).copy(alpha = a)
    val brass = Color(0xFFE0B446).copy(alpha = a)

    val rx = w * 0.24f
    val ry = h * 0.30f
    // Heavy LMG stock
    drawRect(body, Offset(w * 0.05f, ry + h * 0.02f), Size(w * 0.20f, h * 0.19f))
    drawPistolGrip(rx + w * 0.02f, ry + h * 0.20f, w * 0.065f, h * 0.25f, w * 0.02f, body)
    // Bulky receiver & feed cover
    drawRoundRect(body, Offset(rx, ry), Size(w * 0.34f, h * 0.22f), CornerRadius(4f, 4f))
    // 100-round olive ammo box + visible brass cartridge belt
    drawRoundRect(oliveBox, Offset(rx + w * 0.14f, ry + h * 0.22f), Size(w * 0.16f, h * 0.27f), CornerRadius(4f, 4f))
    for (i in 0..3) {
        drawRect(brass, Offset(rx + w * (0.16f + i * 0.03f), ry + h * 0.17f), Size(w * 0.018f, h * 0.06f))
    }
    // Perforated shroud & heavy barrel + bipod
    drawRoundRect(steel, Offset(rx + w * 0.33f, ry + h * 0.03f), Size(w * 0.22f, h * 0.14f), CornerRadius(3f, 3f))
    drawRect(body, Offset(rx + w * 0.55f, ry + h * 0.06f), Size(w * 0.15f, h * 0.06f))
    drawLine(steel, Offset(rx + w * 0.50f, ry + h * 0.18f), Offset(rx + w * 0.56f, ry + h * 0.39f), strokeWidth = 3f)
}

private fun DrawScope.drawKnife(w: Float, h: Float, a: Float) {
    val handle = Color(0xFF47573D).copy(alpha = a)
    val bladeLight = Color(0xFFDCE4EE).copy(alpha = a)
    val bladeDark = Color(0xFF7D8B9B).copy(alpha = a)

    drawRoundRect(handle, Offset(w * 0.16f, h * 0.42f), Size(w * 0.24f, h * 0.16f), CornerRadius(5f, 5f))
    drawRect(Color(0xFF242931).copy(alpha = a), Offset(w * 0.39f, h * 0.36f), Size(w * 0.04f, h * 0.28f))
    val blade = Path().apply {
        moveTo(w * 0.43f, h * 0.40f)
        lineTo(w * 0.82f, h * 0.40f)
        lineTo(w * 0.87f, h * 0.50f)
        lineTo(w * 0.72f, h * 0.60f)
        lineTo(w * 0.43f, h * 0.58f)
        close()
    }
    drawPath(blade, Brush.verticalGradient(listOf(bladeLight, bladeDark)))
}

private fun DrawScope.drawHeGrenade(w: Float, h: Float, a: Float) {
    val olive = Color(0xFF4D633A).copy(alpha = a)
    val oliveDark = Color(0xFF2D3C22).copy(alpha = a)
    val metal = Color(0xFF98A6B8).copy(alpha = a)
    val stripe = Color(0xFFF5B324).copy(alpha = a)

    val cx = w * 0.50f
    val cy = h * 0.56f
    val rx = minOf(w, h) * 0.25f
    val ry = minOf(w, h) * 0.30f

    // Fuse top + spoon lever + safety ring
    drawRect(metal, Offset(cx - rx * 0.35f, cy - ry * 1.38f), Size(rx * 0.7f, ry * 0.45f))
    drawLine(metal, Offset(cx + rx * 0.25f, cy - ry * 1.30f), Offset(cx + rx * 1.05f, cy - ry * 0.2f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawCircle(metal, radius = rx * 0.32f, center = Offset(cx - rx * 0.65f, cy - ry * 1.10f), style = Stroke(3f))

    // Grenade body
    drawOval(
        brush = Brush.radialGradient(listOf(olive, oliveDark), center = Offset(cx - rx * 0.2f, cy - ry * 0.2f)),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    // Classic yellow frag band
    drawRect(stripe, Offset(cx - rx * 0.94f, cy - ry * 0.22f), Size(rx * 1.88f, ry * 0.22f))
}

private fun DrawScope.drawSmokeGrenade(w: Float, h: Float, a: Float) {
    val bodyLight = Color(0xFF8391A0).copy(alpha = a)
    val bodyDark = Color(0xFF434D59).copy(alpha = a)
    val metal = Color(0xFFB0BCCB).copy(alpha = a)
    val cyanBand = Color(0xFF39C5EB).copy(alpha = a)
    val wisp = Color(0xFFDCE6F2).copy(alpha = a * 0.42f)

    val cx = w * 0.50f
    val topY = h * 0.30f
    val cw = minOf(w, h) * 0.36f
    val ch = minOf(w, h) * 0.56f

    // Subtle smoke puffs behind canister
    drawCircle(wisp, radius = cw * 0.45f, center = Offset(cx - cw * 0.85f, topY + ch * 0.22f))
    drawCircle(wisp, radius = cw * 0.55f, center = Offset(cx + cw * 0.90f, topY + ch * 0.30f))

    // Fuse head, safety ring & spoon lever
    drawRect(metal, Offset(cx - cw * 0.28f, topY - ch * 0.22f), Size(cw * 0.56f, ch * 0.24f))
    drawLine(metal, Offset(cx + cw * 0.22f, topY - ch * 0.16f), Offset(cx + cw * 0.72f, topY + ch * 0.48f), strokeWidth = 4f, cap = StrokeCap.Round)
    drawCircle(metal, radius = cw * 0.24f, center = Offset(cx - cw * 0.52f, topY - ch * 0.08f), style = Stroke(2.8f))

    // Cylindrical M18 Smoke Canister
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(bodyDark, bodyLight, bodyDark)),
        topLeft = Offset(cx - cw * 0.5f, topY),
        size = Size(cw, ch),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Cyan identification band
    drawRect(cyanBand, Offset(cx - cw * 0.5f, topY + ch * 0.30f), Size(cw, ch * 0.16f))
}

private fun DrawScope.drawKevlarVest(w: Float, h: Float, withHelmet: Boolean, alpha: Float) {
    val vestMain = Color(0xFF2C4D72).copy(alpha = alpha)
    val vestDark = Color(0xFF1A2F48).copy(alpha = alpha)
    val trim = Color(0xFF5FA8E8).copy(alpha = alpha)

    val cyShift = if (withHelmet) h * 0.14f else 0f
    val vestPath = Path().apply {
        moveTo(w * 0.28f, h * 0.20f + cyShift)
        lineTo(w * 0.38f, h * 0.20f + cyShift)
        lineTo(w * 0.43f, h * 0.31f + cyShift)
        lineTo(w * 0.57f, h * 0.31f + cyShift)
        lineTo(w * 0.62f, h * 0.20f + cyShift)
        lineTo(w * 0.72f, h * 0.20f + cyShift)
        lineTo(w * 0.77f, h * 0.42f + cyShift)
        lineTo(w * 0.74f, h * 0.78f + cyShift * 0.4f)
        lineTo(w * 0.26f, h * 0.78f + cyShift * 0.4f)
        lineTo(w * 0.23f, h * 0.42f + cyShift)
        close()
    }
    drawPath(vestPath, Brush.verticalGradient(listOf(vestMain, vestDark)))
    drawPath(vestPath, trim, style = Stroke(2f))
    // Chest armor plate
    drawRoundRect(
        color = vestDark,
        topLeft = Offset(w * 0.35f, h * 0.40f + cyShift),
        size = Size(w * 0.30f, h * 0.24f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    if (withHelmet) {
        val helmetPath = Path().apply {
            moveTo(w * 0.30f, h * 0.24f)
            quadraticTo(w * 0.50f, h * 0.02f, w * 0.70f, h * 0.24f)
            lineTo(w * 0.74f, h * 0.29f)
            lineTo(w * 0.26f, h * 0.29f)
            close()
        }
        drawPath(helmetPath, Brush.verticalGradient(listOf(trim, vestMain)))
        // Tactical visor rim
        drawRect(Color(0xFF9DD0FF).copy(alpha = alpha), Offset(w * 0.32f, h * 0.24f), Size(w * 0.36f, h * 0.045f))
    }
}
