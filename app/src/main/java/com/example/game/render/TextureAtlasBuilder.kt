package com.example.game.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.game.map.BlockTexture
import kotlin.math.abs
import kotlin.random.Random

enum class FaceVariant {
    TERRORIST_MODEL,
    TERRORIST_MASKED,
    TERRORIST_FEMALE,
    CT_POLICE_MODEL,
    HOSTAGE
}

enum class HairVariant {
    SILKY_RAVEN,
    CHESTNUT_SILK,
    CRIMSON_OMBRE
}

enum class BodyVariant {
    SKIN_WARM,
    COSPLAY_CLOTH,
    TACTICAL_WEAVE,
    MATTE_LEATHER,
    URBAN_CAMO_GREY
}

enum class WeaponTexVariant {
    GUNMETAL,
    BRUSHED_STEEL,
    WALNUT_WOOD,
    POLYMER_MATTE,
    BRASS_AMMO
}

object TextureAtlasBuilder {

    fun buildAllTextures(): Map<BlockTexture, Int> {
        val map = HashMap<BlockTexture, Int>()
        BlockTexture.entries.forEach { tex ->
            val bmp = generateBitmap(tex)
            map[tex] = uploadTexture(bmp, repeat = true, smooth = false)
            bmp.recycle()
        }
        return map
    }

    fun buildFaceTextures(): Map<FaceVariant, Int> {
        val map = HashMap<FaceVariant, Int>()
        FaceVariant.entries.forEach { variant ->
            val bmp = generateModelFaceBitmap(variant)
            map[variant] = uploadTexture(bmp, repeat = false, smooth = true)
            bmp.recycle()
        }
        return map
    }

    fun buildHairTextures(): Map<HairVariant, Int> {
        val map = HashMap<HairVariant, Int>()
        HairVariant.entries.forEach { variant ->
            val bmp = generateHairBitmap(variant)
            map[variant] = uploadTexture(bmp, repeat = true, smooth = true)
            bmp.recycle()
        }
        return map
    }

    fun buildBodyTextures(): Map<BodyVariant, Int> {
        val map = HashMap<BodyVariant, Int>()
        BodyVariant.entries.forEach { variant ->
            val bmp = generateBodyBitmap(variant)
            map[variant] = uploadTexture(bmp, repeat = true, smooth = true)
            bmp.recycle()
        }
        return map
    }

    fun buildWeaponTextures(): Map<WeaponTexVariant, Int> {
        val map = HashMap<WeaponTexVariant, Int>()
        WeaponTexVariant.entries.forEach { variant ->
            val bmp = generateWeaponBitmap(variant)
            map[variant] = uploadTexture(bmp, repeat = true, smooth = true)
            bmp.recycle()
        }
        return map
    }

    fun buildItalyObjTextures(): Map<Int, Int> {
        val codes = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21)
        val map = HashMap<Int, Int>(codes.size)
        for (code in codes) {
            val bmp = generateItalyCs16Bitmap(code)
            val isFramedArt = code >= 12
            map[code] = uploadTexture(bmp, repeat = !isFramedArt, smooth = isFramedArt)
            bmp.recycle()
        }
        return map
    }

    fun buildWhiteTexture(): Int {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        val id = uploadTexture(bmp, repeat = false, smooth = false)
        bmp.recycle()
        return id
    }

    private fun uploadTexture(bmp: Bitmap, repeat: Boolean, smooth: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            if (smooth) GLES20.GL_LINEAR_MIPMAP_LINEAR else GLES20.GL_LINEAR_MIPMAP_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MAG_FILTER,
            if (smooth) GLES20.GL_LINEAR else GLES20.GL_NEAREST
        )
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        return id
    }

    private fun generateModelFaceBitmap(variant: FaceVariant): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val isMaskedBalaclava = (variant == FaceVariant.CT_POLICE_MODEL || variant == FaceVariant.TERRORIST_MASKED)

        val baseSkin = when (variant) {
            FaceVariant.TERRORIST_MODEL -> Color.rgb(218, 174, 144)
            FaceVariant.TERRORIST_MASKED -> Color.rgb(216, 172, 142)
            FaceVariant.TERRORIST_FEMALE -> Color.rgb(248, 214, 198)
            FaceVariant.CT_POLICE_MODEL -> Color.rgb(226, 184, 156)
            FaceVariant.HOSTAGE -> Color.rgb(234, 196, 170)
        }
        val warmShadow = when (variant) {
            FaceVariant.TERRORIST_MODEL -> Color.rgb(174, 128, 102)
            FaceVariant.TERRORIST_MASKED -> Color.rgb(170, 124, 98)
            FaceVariant.TERRORIST_FEMALE -> Color.rgb(224, 176, 158)
            FaceVariant.CT_POLICE_MODEL -> Color.rgb(180, 134, 108)
            FaceVariant.HOSTAGE -> Color.rgb(192, 148, 124)
        }

        if (isMaskedBalaclava) {
            // CS 1.6 Tactical Knit Ski-Mask Balaclava covering head/jaw with realistic eye-window opening
            val maskDark = if (variant == FaceVariant.CT_POLICE_MODEL) Color.rgb(22, 25, 30) else Color.rgb(26, 26, 30)
            val maskMid = if (variant == FaceVariant.CT_POLICE_MODEL) Color.rgb(38, 42, 50) else Color.rgb(42, 42, 48)
            canvas.drawColor(maskDark)
            paint.shader = RadialGradient(
                128f, 124f, 96f,
                intArrayOf(maskMid, maskDark),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawOval(RectF(44f, 40f, 212f, 240f), paint)
            paint.shader = null

            // Subtle ribbed knit texture lines across the balaclava
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            for (y in 44 until 236 step 5) {
                paint.color = if ((y / 5) % 2 == 0) Color.argb(38, 0, 0, 0) else Color.argb(22, 255, 255, 255)
                canvas.drawLine(46f, y.toFloat(), 210f, y.toFloat(), paint)
            }
            paint.style = Paint.Style.FILL

            // Exposed eye-window skin cutout (u ~ 0.35..0.65, v ~ 0.42..0.54)
            paint.color = Color.rgb(16, 16, 20)
            canvas.drawRoundRect(RectF(86f, 104f, 170f, 141f), 14f, 14f, paint)
            paint.shader = RadialGradient(
                128f, 122f, 44f,
                intArrayOf(baseSkin, warmShadow),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(RectF(89f, 107f, 167f, 138f), 11f, 11f, paint)
            paint.shader = null

            // Nose bridge shadow inside eye cutout
            paint.color = Color.argb(64, 120, 74, 52)
            canvas.drawRect(124f, 118f, 132f, 137f, paint)
        } else if (variant == FaceVariant.TERRORIST_FEMALE) {
            canvas.drawColor(warmShadow)
            paint.shader = RadialGradient(
                128f, 128f, 92f,
                intArrayOf(Color.rgb(255, 228, 216), baseSkin, warmShadow),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawOval(RectF(56f, 52f, 200f, 234f), paint)
            paint.shader = null
            // Soft rosy cheek blush
            paint.shader = RadialGradient(92f, 148f, 22f, Color.argb(62, 228, 120, 126), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawCircle(92f, 148f, 22f, paint)
            paint.shader = RadialGradient(164f, 148f, 22f, Color.argb(62, 228, 120, 126), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawCircle(164f, 148f, 22f, paint)
            paint.shader = null
            // Delicate nose bridge highlight
            paint.color = Color.argb(80, 255, 242, 232)
            canvas.drawRoundRect(RectF(125.5f, 118f, 130.5f, 148f), 2f, 2f, paint)
            paint.color = Color.argb(38, 150, 96, 82)
            canvas.drawOval(RectF(122f, 146f, 134f, 154f), paint)
        } else {
            canvas.drawColor(warmShadow)

            // Masculine facial lighting gradient
            paint.shader = RadialGradient(
                128f, 130f, 90f,
                intArrayOf(Color.rgb(236, 198, 172), baseSkin, warmShadow),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawOval(RectF(56f, 52f, 200f, 234f), paint)
            paint.shader = null

            // Strong square male jaw & cheekbone shading
            paint.color = Color.argb(56, 124, 76, 56)
            canvas.drawRect(78f, 186f, 178f, 232f, paint)
            paint.color = Color.argb(40, 120, 72, 54)
            canvas.drawOval(RectF(62f, 108f, 84f, 172f), paint)
            canvas.drawOval(RectF(172f, 108f, 194f, 172f), paint)

            // Subtle forehead brow ridge highlight
            paint.color = Color.argb(40, 255, 236, 218)
            canvas.drawRoundRect(RectF(94f, 98f, 162f, 110f), 4f, 4f, paint)

            // Nose bridge, stronger masculine tip & nostrils
            paint.color = Color.argb(72, 255, 236, 220)
            canvas.drawRoundRect(RectF(124.5f, 116f, 131.5f, 150f), 2.5f, 2.5f, paint)
            paint.color = Color.argb(54, 136, 82, 62)
            canvas.drawOval(RectF(119.5f, 148f, 136.5f, 157f), paint)
            paint.color = Color.argb(145, 92, 52, 42)
            canvas.drawCircle(123f, 153f, 1.8f, paint)
            canvas.drawCircle(133f, 153f, 1.8f, paint)
        }

        // Stern CS 1.6 Male Eyes (centered at x = 112 and 144, y = 123)
        val eyeCenters = floatArrayOf(112f, 144f)
        for ((idx, ex) in eyeCenters.withIndex()) {
            val isLeft = idx == 0

            // Deep brow shadow
            paint.shader = RadialGradient(
                ex, 120f, 11f,
                Color.argb(58, 110, 66, 52),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(ex, 120f, 11f, paint)
            paint.shader = null

            // Sclera (narrower intense tactical squint)
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(236, 234, 232)
            val scleraPath = Path().apply {
                moveTo(ex - 7.4f, 123.0f)
                quadTo(ex, 119.4f, ex + 7.4f, 123.0f)
                quadTo(ex, 125.8f, ex - 7.4f, 123.0f)
                close()
            }
            canvas.drawPath(scleraPath, paint)

            // Iris
            val irisColor = when (variant) {
                FaceVariant.TERRORIST_MODEL, FaceVariant.TERRORIST_MASKED -> Color.rgb(54, 42, 32)
                FaceVariant.TERRORIST_FEMALE -> Color.rgb(56, 98, 124)
                FaceVariant.CT_POLICE_MODEL -> Color.rgb(46, 64, 82)
                FaceVariant.HOSTAGE -> Color.rgb(66, 54, 42)
            }
            paint.color = irisColor
            canvas.drawCircle(ex, 122.8f, 3.0f, paint)

            // Pupil
            paint.color = Color.rgb(16, 14, 14)
            canvas.drawCircle(ex, 122.8f, 1.5f, paint)

            // Subtle upper eyelid line
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.6f
            paint.color = Color.rgb(34, 24, 20)
            val lid = Path().apply {
                moveTo(ex - 7.5f, 122.8f)
                quadTo(ex, 119.0f, ex + 7.5f, 122.8f)
            }
            canvas.drawPath(lid, paint)

            // Thick straight masculine eyebrows
            paint.strokeWidth = 3.2f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.rgb(38, 26, 20)
            val brow = Path().apply {
                if (isLeft) {
                    moveTo(ex - 8.5f, 113.8f)
                    lineTo(ex + 6.5f, 114.8f)
                } else {
                    moveTo(ex - 6.5f, 114.8f)
                    lineTo(ex + 8.5f, 113.8f)
                }
            }
            canvas.drawPath(brow, paint)
            paint.style = Paint.Style.FILL
        }

        if (!isMaskedBalaclava) {
            if (variant == FaceVariant.TERRORIST_FEMALE) {
                // Soft rosy feminine lips
                paint.color = Color.rgb(206, 98, 108)
                val lipPath = Path().apply {
                    moveTo(116f, 173f)
                    quadTo(128f, 169f, 140f, 173f)
                    quadTo(128f, 181f, 116f, 173f)
                    close()
                }
                canvas.drawPath(lipPath, paint)
                paint.color = Color.argb(90, 255, 224, 228)
                canvas.drawOval(RectF(122f, 174f, 134f, 177f), paint)
            } else {
                // Subtle 5-o'clock beard/stubble + classic CS 1.6 Elite goatee for Male Terrorists
                if (variant == FaceVariant.TERRORIST_MODEL) {
                    paint.color = Color.argb(66, 48, 36, 30)
                    canvas.drawOval(RectF(86f, 166f, 170f, 226f), paint)
                    paint.color = Color.argb(148, 32, 24, 20)
                    canvas.drawRoundRect(RectF(114f, 164f, 142f, 170f), 3f, 3f, paint)
                    canvas.drawOval(RectF(116f, 180f, 140f, 210f), paint)
                }
                // Neutral natural male mouth (no lipstick)
                paint.color = Color.rgb(154, 106, 94)
                canvas.drawRoundRect(RectF(115f, 172f, 141f, 177.5f), 3f, 3f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.4f
                paint.color = Color.rgb(92, 54, 46)
                canvas.drawLine(115f, 174.5f, 141f, 174.5f, paint)
                paint.style = Paint.Style.FILL
            }
        }

        return bmp
    }

    private fun generateHairBitmap(variant: HairVariant): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(variant.ordinal * 4099 + 77)

        val rootColor = when (variant) {
            HairVariant.SILKY_RAVEN -> Color.rgb(18, 16, 22)
            HairVariant.CHESTNUT_SILK -> Color.rgb(42, 24, 18)
            HairVariant.CRIMSON_OMBRE -> Color.rgb(34, 14, 22)
        }
        val midColor = when (variant) {
            HairVariant.SILKY_RAVEN -> Color.rgb(36, 32, 42)
            HairVariant.CHESTNUT_SILK -> Color.rgb(88, 52, 34)
            HairVariant.CRIMSON_OMBRE -> Color.rgb(112, 26, 46)
        }
        val tipColor = when (variant) {
            HairVariant.SILKY_RAVEN -> Color.rgb(26, 24, 34)
            HairVariant.CHESTNUT_SILK -> Color.rgb(118, 72, 46)
            HairVariant.CRIMSON_OMBRE -> Color.rgb(174, 42, 72)
        }
        val highlightColor = when (variant) {
            HairVariant.SILKY_RAVEN -> Color.rgb(122, 128, 152)
            HairVariant.CHESTNUT_SILK -> Color.rgb(198, 144, 96)
            HairVariant.CRIMSON_OMBRE -> Color.rgb(245, 132, 164)
        }

        // Base silky vertical root-to-tip gradient
        paint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(rootColor, midColor, tipColor),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null

        // Draw 380 fine combed Bezier hair strands wrapping seamlessly across X
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 380) {
            val baseX = rnd.nextFloat() * w
            val sway1 = (rnd.nextFloat() * 2f - 1f) * 5.5f
            val sway2 = (rnd.nextFloat() * 2f - 1f) * 6.5f
            val isDarkStrand = rnd.nextFloat() < 0.45f
            val isBrightStrand = !isDarkStrand && rnd.nextFloat() < 0.35f

            paint.strokeWidth = 0.7f + rnd.nextFloat() * 1.6f
            paint.color = when {
                isDarkStrand -> Color.argb(120 + rnd.nextInt(80), Color.red(rootColor), Color.green(rootColor), Color.blue(rootColor))
                isBrightStrand -> Color.argb(65 + rnd.nextInt(70), Color.red(highlightColor), Color.green(highlightColor), Color.blue(highlightColor))
                else -> Color.argb(95 + rnd.nextInt(80), Color.red(tipColor), Color.green(tipColor), Color.blue(tipColor))
            }

            for (dxWrap in floatArrayOf(0f, -w.toFloat(), w.toFloat())) {
                val sx = baseX + dxWrap
                if (sx < -16f || sx > w + 16f) continue
                val p = Path().apply {
                    moveTo(sx, -4f)
                    cubicTo(
                        sx + sway1, h * 0.33f,
                        sx + sway2, h * 0.68f,
                        sx + (sway1 * 0.4f), h + 4f
                    )
                }
                canvas.drawPath(p, paint)
            }
        }

        // Anisotropic silk sheen band across upper-mid hair (characteristic realistic hair gloss)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 58f, 0f, 132f,
            intArrayOf(
                Color.TRANSPARENT,
                Color.argb(82, Color.red(highlightColor), Color.green(highlightColor), Color.blue(highlightColor)),
                Color.argb(128, 255, 245, 248),
                Color.argb(72, Color.red(highlightColor), Color.green(highlightColor), Color.blue(highlightColor)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.28f, 0.50f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 58f, w.toFloat(), 132f, paint)
        paint.shader = null

        // Fine dark strands breaking up the sheen band so it reads as individual silky fibers
        paint.style = Paint.Style.STROKE
        for (i in 0 until 140) {
            val sx = rnd.nextFloat() * w
            val sway = (rnd.nextFloat() * 2f - 1f) * 3.5f
            paint.strokeWidth = 0.8f + rnd.nextFloat() * 1.1f
            paint.color = Color.argb(115, Color.red(rootColor), Color.green(rootColor), Color.blue(rootColor))
            val p = Path().apply {
                moveTo(sx, 54f)
                quadTo(sx + sway, 95f, sx, 138f)
            }
            canvas.drawPath(p, paint)
        }

        // Subtle root depth shadow at top & delicate strand darkening at tips
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, 0f, 44f,
            Color.argb(145, 8, 6, 10),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), 44f, paint)
        paint.shader = null

        return bmp
    }

    private fun generateBodyBitmap(variant: BodyVariant): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(variant.ordinal * 3191 + 19)

        when (variant) {
            BodyVariant.SKIN_WARM -> {
                // Natural matte-velvet human skin shading with subtle micro-tone (no vinyl/doll gloss)
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        Color.rgb(242, 224, 216),
                        Color.rgb(252, 242, 238),
                        Color.rgb(248, 232, 226),
                        Color.rgb(236, 216, 208)
                    ),
                    floatArrayOf(0f, 0.30f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                for (i in 0 until 220) {
                    val px = rnd.nextFloat() * w
                    val py = rnd.nextFloat() * h
                    paint.color = if (i % 2 == 0) Color.argb(10, 214, 152, 138) else Color.argb(8, 255, 246, 242)
                    canvas.drawCircle(px, py, 1.5f + rnd.nextFloat() * 2.5f, paint)
                }
            }
            BodyVariant.COSPLAY_CLOTH -> {
                // Crisp neutral tailored matte-cotton fabric weave (keeps white medic dress clean neutral white)
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        Color.rgb(242, 244, 246),
                        Color.rgb(255, 255, 255),
                        Color.rgb(238, 240, 244),
                        Color.rgb(222, 226, 232)
                    ),
                    floatArrayOf(0f, 0.28f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.4f
                for (x in 0 until w step 10) {
                    val alpha = if ((x / 10) % 2 == 0) 14 else 7
                    paint.color = Color.argb(alpha, 160, 170, 184)
                    canvas.drawLine(x.toFloat(), 0f, x.toFloat(), h.toFloat(), paint)
                }
                paint.style = Paint.Style.FILL
            }
            BodyVariant.TACTICAL_WEAVE -> {
                canvas.drawColor(Color.rgb(236, 238, 242))
                for (y in 0 until h step 6) {
                    paint.color = if ((y / 6) % 2 == 0) Color.argb(22, 40, 48, 60) else Color.argb(12, 255, 255, 255)
                    canvas.drawRect(0f, y.toFloat(), w.toFloat(), (y + 3).toFloat(), paint)
                }
                for (x in 0 until w step 6) {
                    paint.color = Color.argb(14, 30, 36, 48)
                    canvas.drawRect(x.toFloat(), 0f, (x + 1.5f), h.toFloat(), paint)
                }
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.argb(46, 255, 255, 255),
                    Color.argb(52, 24, 28, 36),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
            }
            BodyVariant.MATTE_LEATHER -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(Color.rgb(220, 220, 228), Color.rgb(254, 254, 255), Color.rgb(198, 198, 208)),
                    floatArrayOf(0f, 0.34f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                for (i in 0 until 120) {
                    val gx = rnd.nextFloat() * w
                    val gy = rnd.nextFloat() * h
                    paint.color = Color.argb(16, 30, 30, 38)
                    canvas.drawCircle(gx, gy, 1.8f + rnd.nextFloat() * 1.8f, paint)
                }
            }
            BodyVariant.URBAN_CAMO_GREY -> {
                // Classic CS 1.1 Arctic/Urban grey-white-charcoal camouflage jacket pattern
                canvas.drawColor(Color.rgb(226, 230, 234))
                val camoColors = intArrayOf(
                    Color.rgb(156, 162, 170),
                    Color.rgb(92, 98, 108),
                    Color.rgb(242, 245, 248),
                    Color.rgb(62, 68, 76),
                    Color.rgb(184, 190, 198)
                )
                for (i in 0 until 44) {
                    paint.color = camoColors[i % camoColors.size]
                    val cx = rnd.nextFloat() * w
                    val cy = rnd.nextFloat() * h
                    val rx = 18f + rnd.nextFloat() * 32f
                    val ry = 10f + rnd.nextFloat() * 20f
                    for (dxWrap in floatArrayOf(0f, -w.toFloat(), w.toFloat())) {
                        for (dyWrap in floatArrayOf(0f, -h.toFloat(), h.toFloat())) {
                            val px = cx + dxWrap
                            val py = cy + dyWrap
                            if (px < -rx || px > w + rx || py < -ry || py > h + ry) continue
                            canvas.save()
                            canvas.rotate((rnd.nextFloat() - 0.5f) * 45f, px, py)
                            canvas.drawRoundRect(RectF(px - rx, py - ry, px + rx, py + ry), 8f, 8f, paint)
                            canvas.restore()
                        }
                    }
                }
                // Subtle GoldSrc pixelated cloth shading
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.argb(24, 255, 255, 255),
                    Color.argb(46, 20, 24, 30),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
            }
        }
        return bmp
    }

    private fun generateWeaponBitmap(variant: WeaponTexVariant): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(variant.ordinal * 4817 + 73)

        when (variant) {
            WeaponTexVariant.GUNMETAL -> {
                // Machined blued/parkerized steel: subtle anisotropic brush lines + satin oil gradient
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        Color.rgb(218, 222, 230),
                        Color.rgb(248, 250, 255),
                        Color.rgb(210, 215, 224),
                        Color.rgb(235, 238, 245)
                    ),
                    floatArrayOf(0f, 0.28f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null

                paint.style = Paint.Style.STROKE
                for (i in 0 until 260) {
                    val y = rnd.nextFloat() * h
                    paint.strokeWidth = 0.7f + rnd.nextFloat() * 1.1f
                    paint.color = if (i % 3 == 0) Color.argb(30, 255, 255, 255) else Color.argb(34, 65, 72, 84)
                    canvas.drawLine(0f, y, w.toFloat(), y + (rnd.nextFloat() - 0.5f) * 2.5f, paint)
                }
                // Crisp machined edge bevel highlights at borders
                paint.strokeWidth = 2.5f
                paint.color = Color.argb(56, 255, 255, 255)
                canvas.drawLine(0f, 2f, w.toFloat(), 2f, paint)
                canvas.drawLine(0f, h - 2f, w.toFloat(), h - 2f, paint)
                paint.style = Paint.Style.FILL
            }
            WeaponTexVariant.BRUSHED_STEEL -> {
                // Bright satin stainless steel & combat knife grind grain
                paint.shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.rgb(214, 220, 228),
                        Color.rgb(255, 255, 255),
                        Color.rgb(198, 206, 216),
                        Color.rgb(246, 250, 255),
                        Color.rgb(218, 224, 232)
                    ),
                    floatArrayOf(0f, 0.24f, 0.52f, 0.78f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null

                paint.style = Paint.Style.STROKE
                for (i in 0 until 320) {
                    val y = rnd.nextFloat() * h
                    paint.strokeWidth = 0.6f + rnd.nextFloat() * 0.9f
                    paint.color = if (i % 2 == 0) Color.argb(38, 255, 255, 255) else Color.argb(30, 90, 102, 118)
                    canvas.drawLine(0f, y, w.toFloat(), y, paint)
                }
                // Diagonal blade grind gleam
                paint.style = Paint.Style.FILL
                paint.shader = LinearGradient(
                    0f, 0f, w.toFloat(), 0f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(60, 255, 255, 255), Color.TRANSPARENT),
                    floatArrayOf(0.25f, 0.5f, 0.75f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
            }
            WeaponTexVariant.WALNUT_WOOD -> {
                // Oiled walnut wood stock & handguard grain (keeps tint bright for uColor multiplication)
                paint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        Color.rgb(244, 226, 206),
                        Color.rgb(228, 198, 172),
                        Color.rgb(248, 230, 210),
                        Color.rgb(214, 184, 156)
                    ),
                    floatArrayOf(0f, 0.35f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null

                paint.style = Paint.Style.STROKE
                for (i in 0 until 130) {
                    val baseY = rnd.nextFloat() * h
                    val amp = 3f + rnd.nextFloat() * 8f
                    paint.strokeWidth = 0.9f + rnd.nextFloat() * 2.2f
                    paint.color = if (i % 4 == 0) Color.argb(62, 112, 62, 28) else Color.argb(38, 148, 86, 42)
                    val p = Path().apply {
                        moveTo(0f, baseY)
                        cubicTo(w * 0.33f, baseY + amp, w * 0.66f, baseY - amp, w.toFloat(), baseY)
                    }
                    canvas.drawPath(p, paint)
                }
                paint.style = Paint.Style.FILL
            }
            WeaponTexVariant.POLYMER_MATTE -> {
                // Fine tactical stippled grip / matte fiberglass stock texture
                canvas.drawColor(Color.rgb(232, 235, 240))
                for (y in 0 until h step 4) {
                    for (x in 0 until w step 4) {
                        val shade = if (((x / 4) + (y / 4)) % 2 == 0) 244 else 210
                        paint.color = Color.rgb(shade, shade + 2, shade + 4)
                        canvas.drawRect(x.toFloat(), y.toFloat(), (x + 3).toFloat(), (y + 3).toFloat(), paint)
                    }
                }
                for (i in 0 until 320) {
                    val px = rnd.nextFloat() * w
                    val py = rnd.nextFloat() * h
                    paint.color = Color.argb(26, 20, 24, 30)
                    canvas.drawCircle(px, py, 1.0f + rnd.nextFloat() * 1.4f, paint)
                }
            }
            WeaponTexVariant.BRASS_AMMO -> {
                // Warm satin metallic brass for cartridges & belt links
                paint.shader = LinearGradient(
                    0f, 0f, w.toFloat(), 0f,
                    intArrayOf(
                        Color.rgb(218, 198, 142),
                        Color.rgb(255, 246, 205),
                        Color.rgb(238, 214, 150),
                        Color.rgb(206, 180, 122)
                    ),
                    floatArrayOf(0f, 0.35f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
            }
        }
        return bmp
    }

    private fun generateBitmap(tex: BlockTexture): Bitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rnd = Random(tex.ordinal * 917 + 13)

        for (y in 0 until size) {
            for (x in 0 until size) {
                val n = rnd.nextInt(-10, 11)
                val color = when (tex) {
                    BlockTexture.COBBLESTONE -> {
                        val row = y / 8
                        val shift = if (row % 2 == 0) 0 else 5
                        val bx = (x + shift) % 10
                        val by = y % 8
                        val mortar = (bx == 0 || by == 0)
                        val stoneTone = (((x + shift) / 10 + row * 7) % 4) * 9
                        if (mortar) rgb(62 + n, 58 + n, 55 + n)
                        else rgb(118 + stoneTone + n, 112 + stoneTone + n, 106 + stoneTone + n)
                    }
                    BlockTexture.ITALY_STUCCO -> {
                        val grit = rnd.nextInt(-6, 7)
                        val bottomWeather = if (y > 54) -12 else 0
                        rgb(228 + grit + bottomWeather, 222 + grit + bottomWeather, 210 + grit + bottomWeather)
                    }
                    BlockTexture.TERRACOTTA -> {
                        val ridge = (x % 8)
                        val shade = if (ridge < 2) -24 else if (ridge > 6) 14 else 0
                        val row = if (y % 16 == 0) -28 else 0
                        rgb(186 + shade + row + n / 2, 82 + shade / 2 + row + n / 2, 52 + row + n / 2)
                    }
                    BlockTexture.WOOD_CRATE -> {
                        val border = x < 5 || x >= size - 5 || y < 5 || y >= size - 5
                        val diag = abs(x - y) <= 3 && x in 6..(size - 7)
                        val plank = (y % 16 == 0)
                        val grain = ((x * 3 + y) % 9 == 0)
                        when {
                            border || diag -> rgb(146 + n, 104 + n, 62 + n)
                            plank -> rgb(96 + n, 68 + n, 38 + n)
                            grain -> rgb(162 + n, 120 + n, 72 + n)
                            else -> rgb(178 + n, 134 + n, 82 + n)
                        }
                    }
                    BlockTexture.STONE_ARCH -> {
                        val row = y / 16
                        val shift = if (row % 2 == 0) 0 else 16
                        val bx = (x + shift) % 32
                        val by = y % 16
                        if (bx <= 1 || by <= 1) rgb(122 + n, 114 + n, 100 + n)
                        else rgb(176 + n, 166 + n, 146 + n)
                    }
                    BlockTexture.WATER -> {
                        val wave = if (((x + y * 2) % 16) < 4) 24 else 0
                        rgb(38 + wave, 128 + wave, 186 + wave)
                    }
                    BlockTexture.AWNING_RED -> {
                        if ((x / 8) % 2 == 0) rgb(198 + n, 44 + n, 44 + n)
                        else rgb(242 + n / 2, 236 + n / 2, 224 + n / 2)
                    }
                    BlockTexture.AWNING_GREEN -> {
                        if ((x / 8) % 2 == 0) rgb(42 + n, 142 + n, 68 + n)
                        else rgb(242 + n / 2, 236 + n / 2, 224 + n / 2)
                    }
                    BlockTexture.CONCRETE_FLOOR -> {
                        val seam = (x % 32 == 0 || y % 32 == 0)
                        if (seam) rgb(64, 68, 72)
                        else rgb(108 + n, 112 + n, 116 + n)
                    }
                    BlockTexture.BUNKER_WALL -> {
                        val panel = (x % 32 == 0 || y % 32 == 0)
                        val rivet = (x % 32 == 4 || x % 32 == 28) && (y % 32 == 4 || y % 32 == 28)
                        when {
                            rivet -> rgb(54, 58, 64)
                            panel -> rgb(70, 76, 82)
                            else -> rgb(96 + n / 2, 102 + n / 2, 108 + n / 2)
                        }
                    }
                    BlockTexture.HAZARD_STRIPE -> {
                        val stripe = ((x + y) / 10) % 2 == 0
                        if (stripe) rgb(235 + n / 2, 180 + n / 2, 16)
                        else rgb(28 + n / 2, 30 + n / 2, 34 + n / 2)
                    }
                    BlockTexture.METAL_GRATE -> {
                        val hole = (x % 8 in 2..5) && (y % 8 in 2..5)
                        if (hole) rgb(42 + n / 2, 48 + n / 2, 54 + n / 2)
                        else rgb(118 + n / 2, 126 + n / 2, 134 + n / 2)
                    }
                    BlockTexture.WOOD_FLOOR -> {
                        val plank = (y % 12 == 0)
                        val endJoint = (x + (y / 12) * 23) % 48 == 0
                        if (plank || endJoint) rgb(78 + n, 52 + n, 32 + n)
                        else rgb(138 + n, 96 + n, 58 + n)
                    }
                    BlockTexture.RESCUE_PAD -> {
                        val border = x < 4 || x >= size - 4 || y < 4 || y >= size - 4
                        val cross = (abs(x - size / 2) < 6 && y in 16..48) || (abs(y - size / 2) < 6 && x in 16..48)
                        when {
                            border -> rgb(245, 185, 20)
                            cross -> rgb(80, 235, 120)
                            else -> rgb(32, 92, 54)
                        }
                    }
                    BlockTexture.SANDSTONE -> {
                        val blockRow = y / 16
                        val shift = if (blockRow % 2 == 0) 0 else 16
                        val bx = (x + shift) % 32
                        val by = y % 16
                        val seam = (bx == 0 || by == 0)
                        val weather = if (y > 52) -14 else 0
                        if (seam) rgb(164 + n, 134 + n, 92 + n)
                        else rgb(216 + weather + n, 184 + weather + n, 132 + weather + n)
                    }
                    BlockTexture.SAND_FLOOR -> {
                        val ripple = if (((x + y * 2) % 14) < 3) 8 else 0
                        rgb(220 + ripple + n, 194 + ripple + n, 142 + ripple + n)
                    }
                    BlockTexture.DESERT_DOOR -> {
                        val frame = x < 4 || x >= size - 4 || y < 4 || y >= size - 4
                        val panel = (x in 10..26 || x in 38..54) && (y in 10..54)
                        val plank = (x % 8 == 0)
                        when {
                            frame -> rgb(66 + n, 44 + n, 26 + n)
                            plank -> rgb(86 + n, 58 + n, 34 + n)
                            panel -> rgb(124 + n, 86 + n, 50 + n)
                            else -> rgb(104 + n, 70 + n, 40 + n)
                        }
                    }
                    BlockTexture.BRICK_WAREHOUSE -> {
                        val row = y / 8
                        val shift = if (row % 2 == 0) 0 else 8
                        val bx = (x + shift) % 16
                        val by = y % 8
                        val mortar = (bx == 0 || by == 0)
                        val tint = (((x + shift) / 16 + row * 5) % 3) * 8
                        if (mortar) rgb(88 + n / 2, 84 + n / 2, 80 + n / 2)
                        else rgb(148 + tint + n, 74 + tint / 2 + n, 58 + n)
                    }
                    BlockTexture.ROLLUP_DOOR -> {
                        val rib = (y % 6 < 2)
                        val frame = (x < 3 || x >= size - 3)
                        when {
                            frame -> rgb(54, 60, 68)
                            rib -> rgb(74 + n / 2, 84 + n / 2, 96 + n / 2)
                            else -> rgb(108 + n / 2, 118 + n / 2, 130 + n / 2)
                        }
                    }
                    BlockTexture.ICE_FLOOR -> {
                        val tile = (x % 32 == 0 || y % 32 == 0)
                        val glint = if (((x * 3 + y * 5) % 29) < 3) 18 else 0
                        if (tile) rgb(146, 198, 224)
                        else rgb(206 + glint + n / 2, 234 + glint + n / 2, 248)
                    }
                    BlockTexture.ICE_BLOCK -> {
                        val border = x < 3 || x >= size - 3 || y < 3 || y >= size - 3
                        val diag = abs((x - y + 64) % 32 - 16) <= 1
                        when {
                            border -> rgb(198, 236, 252)
                            diag -> rgb(172 + n / 2, 222 + n / 2, 246)
                            else -> rgb(124 + n / 2, 196 + n / 2, 232)
                        }
                    }
                    BlockTexture.SNOW_WALL -> {
                        val drift = if (y < 14) 14 else 0
                        rgb(224 + drift + n / 2, 234 + drift + n / 2, 246)
                    }
                    BlockTexture.ITALY_WALL_YELLOW -> {
                        val baseWear = if (y > 50) -22 else 0
                        val stonePatch = (y > 54) && ((x / 10 + y / 5) % 2 == 0)
                        val plaster = ((x * 3 + y * 5) % 23 == 0)
                        when {
                            stonePatch -> rgb(146 + n, 140 + n, 130 + n)
                            plaster -> rgb(212 + baseWear + n, 200 + baseWear + n, 174 + baseWear + n)
                            else -> rgb(226 + baseWear + n, 214 + baseWear + n, 188 + baseWear + n)
                        }
                    }
                    BlockTexture.ITALY_WALL_SALMON -> {
                        val baseWear = if (y > 50) -20 else 0
                        val damp = if (y > 56) -14 else 0
                        val fleck = ((x * 7 + y * 3) % 19 == 0)
                        if (fleck) rgb(188 + baseWear + n, 122 + baseWear + n, 94 + baseWear + n)
                        else rgb(212 + baseWear + damp + n, 146 + baseWear + damp + n, 114 + baseWear + damp + n)
                    }
                    BlockTexture.ITALY_WINE_BARREL -> {
                        val hoop = y in 10..14 || y in 49..53
                        val rivet = hoop && (x % 12 == 6)
                        val stave = (x % 8 == 0)
                        val curveShade = (abs(x - 32) / 3)
                        when {
                            rivet -> rgb(96, 98, 104)
                            hoop -> rgb(42 + n / 2, 44 + n / 2, 48 + n / 2)
                            stave -> rgb(66 + n / 2, 38 + n / 2, 20 + n / 2)
                            else -> rgb(124 - curveShade + n, 76 - curveShade / 2 + n, 40 + n)
                        }
                    }
                    BlockTexture.ITALY_FRUIT_CRATE -> {
                        val frame = x < 5 || x >= size - 5 || y < 5 || y >= size - 5
                        val fx = (x - 5) % 11
                        val fy = (y - 5) % 11
                        val distSq = (fx - 5) * (fx - 5) + (fy - 5) * (fy - 5)
                        val kind = ((x - 5) / 11 + (y - 5) / 11 * 3) % 3
                        when {
                            frame -> rgb(144 + n, 104 + n, 60 + n)
                            distSq <= 18 -> when (kind) {
                                0 -> rgb(242 + n / 2, 138 + n / 2, 24)  // Italian oranges
                                1 -> rgb(208 + n / 2, 44 + n / 2, 36)   // Red apples
                                else -> rgb(240 + n / 2, 212 + n / 2, 42) // Amalfi lemons
                            }
                            else -> rgb(62, 42, 24)
                        }
                    }
                    BlockTexture.ITALY_VEG_CRATE -> {
                        val frame = x < 5 || x >= size - 5 || y < 5 || y >= size - 5
                        val fx = (x - 5) % 12
                        val fy = (y - 5) % 12
                        val distSq = (fx - 6) * (fx - 6) + (fy - 6) * (fy - 6)
                        val stripe = (fx % 3 == 0)
                        when {
                            frame -> rgb(138 + n, 98 + n, 58 + n)
                            distSq <= 22 -> if (stripe) rgb(44 + n / 2, 118 + n / 2, 48 + n / 2)
                                else rgb(76 + n / 2, 168 + n / 2, 68 + n / 2)
                            else -> rgb(48, 38, 22)
                        }
                    }
                    BlockTexture.ITALY_SHUTTER -> {
                        val outerFrame = x < 4 || x >= size - 4 || y < 4 || y >= size - 4
                        val midBar = abs(x - 32) <= 2
                        val louver = (y % 5 < 2)
                        val glassPane = (x in 18..46 && y in 12..52 && !midBar)
                        when {
                            outerFrame || midBar -> rgb(34 + n / 2, 74 + n / 2, 48 + n / 2)
                            glassPane -> {
                                val paneMuntin = (y == 32)
                                if (paneMuntin) rgb(40, 82, 54)
                                else rgb(36 + (y / 6), 54 + (y / 5), 68 + (x / 8))
                            }
                            louver -> rgb(30 + n / 2, 66 + n / 2, 42 + n / 2)
                            else -> rgb(48 + n / 2, 102 + n / 2, 66 + n / 2)
                        }
                    }
                    BlockTexture.ITALY_CARPET -> {
                        val border1 = x < 5 || x >= size - 5 || y < 5 || y >= size - 5
                        val border2 = x in 7..9 || x in (size - 10)..(size - 8) || y in 7..9 || y in (size - 10)..(size - 8)
                        val diamond = (abs(x - 32) + abs(y - 32)) % 14 < 2
                        when {
                            border1 -> rgb(104 + n / 2, 22 + n / 2, 24 + n / 2)
                            border2 -> rgb(206 + n / 2, 164 + n / 2, 68 + n / 2)
                            diamond -> rgb(186 + n / 2, 138 + n / 2, 58 + n / 2)
                            else -> rgb(146 + n / 2, 32 + n / 2, 34 + n / 2)
                        }
                    }
                    BlockTexture.ITALY_PAINTING -> {
                        val goldFrame = x < 6 || x >= size - 6 || y < 6 || y >= size - 6
                        val innerTrim = x in 6..7 || x in (size - 8)..(size - 7) || y in 6..7 || y in (size - 8)..(size - 7)
                        val hillY = 38 + ((x - 32) * (x - 32)) / 90
                        val cypress = (x in 18..21 && y in 24..46) || (x in 44..47 && y in 28..48)
                        when {
                            goldFrame -> rgb(196 + n / 2, 158 + n / 2, 62 + n / 2)
                            innerTrim -> rgb(112, 82, 32)
                            cypress -> rgb(38 + n / 2, 74 + n / 2, 34 + n / 2)
                            y < hillY -> rgb(142 + y / 2 + n / 2, 184 + n / 2, 224)
                            else -> rgb(124 + n / 2, 148 + n / 2, 76 + n / 2)
                        }
                    }
                    BlockTexture.ITALY_RADIO -> {
                        val woodCase = x < 5 || x >= size - 5 || y < 5 || y >= size - 5
                        val dial = x in 10..54 && y in 12..24
                        val dialNeedle = dial && x in 30..31
                        val grille = x in 10..54 && y in 30..54
                        val slat = grille && (y % 4 < 2)
                        when {
                            woodCase -> rgb(92 + n / 2, 52 + n / 2, 26 + n / 2)
                            dialNeedle -> rgb(236, 60, 42)
                            dial -> rgb(248, 212, 118)
                            slat -> rgb(54, 42, 30)
                            grille -> rgb(168, 144, 102)
                            else -> rgb(68 + n / 2, 40 + n / 2, 22 + n / 2)
                        }
                    }
                    BlockTexture.ITALY_WOOD_DOOR -> {
                        val frame = x < 5 || x >= size - 5 || y < 4 || y >= size - 4
                        val centerSeam = abs(x - 32) <= 1
                        val panel = ((x in 10..26) || (x in 38..54)) && ((y in 10..28) || (y in 36..54))
                        val handle = (x in 27..29 || x in 35..37) && y in 31..35
                        val plank = x % 7 == 0
                        when {
                            handle -> rgb(198, 168, 76)
                            frame || centerSeam -> rgb(64 + n / 2, 38 + n / 2, 20 + n / 2)
                            panel -> rgb(118 + n / 2, 74 + n / 2, 40 + n / 2)
                            plank -> rgb(82 + n / 2, 50 + n / 2, 28 + n / 2)
                            else -> rgb(98 + n / 2, 62 + n / 2, 34 + n / 2)
                        }
                    }
                    BlockTexture.ITALY_STONE_BASE -> {
                        // CS 1.6 cs_italy rough stacked stone masonry wainscot foundation
                        val row = y / 10
                        val rowOffset = (row * 17) % 24
                        val blockW = 14 + (row % 3) * 4
                        val bx = (x + rowOffset) % blockW
                        val by = y % 10
                        val crevice = (bx <= 1 || by <= 1 || (bx == 2 && y % 3 == 0))
                        val stoneHash = (((x + rowOffset) / blockW) * 13 + row * 7) % 5
                        val baseR = 110 + stoneHash * 11
                        val baseG = 104 + stoneHash * 10
                        val baseB = 94 + stoneHash * 9
                        val topLip = if (y < 4) 18 else 0
                        if (crevice) rgb(48 + n / 2, 44 + n / 2, 40 + n / 2)
                        else rgb(baseR + topLip + n, baseG + topLip + n, baseB + topLip + n)
                    }
                    BlockTexture.ITALY_WHITE_CURB -> {
                        // Clean off-white stone curbstone & gable rosette trim seen along Mid ramp in CS 1.6
                        val seam = (x % 32 == 0) || (y < 2) || (y > size - 3)
                        if (seam) rgb(176 + n / 2, 174 + n / 2, 168 + n / 2)
                        else rgb(228 + n / 2, 224 + n / 2, 214 + n / 2)
                    }
                    BlockTexture.ITALY_FLEUR_CREST -> {
                        // Carved stone fleur-de-lis emblem from the CT V-fork building in CS 1.6
                        val border = x < 5 || x >= size - 5 || y < 5 || y >= size - 5
                        val cx = x - 32
                        val cy = y - 32
                        val topPetal = abs(cx) < (14 - abs(y - 24)) * 0.55f && y in 11..34
                        val leftPetal = (cx + 11) * (cx + 11) + (cy + 2) * (cy + 2) < 62 && cx < -3
                        val rightPetal = (cx - 11) * (cx - 11) + (cy + 2) * (cy + 2) < 62 && cx > 3
                        val band = y in 34..38 && abs(cx) < 12
                        val baseStem = abs(cx) < 5 && y in 39..51
                        when {
                            border -> rgb(118 + n / 2, 114 + n / 2, 106 + n / 2)
                            topPetal || leftPetal || rightPetal || band || baseStem ->
                                rgb(224 + n / 2, 218 + n / 2, 206 + n / 2)
                            else -> rgb(146 + n / 2, 140 + n / 2, 130 + n / 2)
                        }
                    }
                    BlockTexture.ITALY_FLOWER_WINDOW -> {
                        // Shuttered window with white window box & red geraniums seen at the V-fork nose
                        val outerFrame = x < 5 || x >= size - 5 || y < 5 || y >= size - 5
                        val sill = y in 52..59 && x in 10..54
                        val planter = y in 42..52 && x in 14..50
                        val flowerRed = y in 33..43 && x in 16..48 && ((x * 5 + y * 3) % 7 < 3)
                        val leafGreen = y in 34..45 && x in 15..49 && ((x * 3 + y * 7) % 5 < 2)
                        val muntin = (abs(x - 32) <= 1 || y == 24) && y < 42
                        when {
                            outerFrame || muntin -> rgb(38 + n / 2, 34 + n / 2, 28 + n / 2)
                            planter -> rgb(222 + n / 2, 216 + n / 2, 206 + n / 2)
                            flowerRed -> rgb(216 + n / 2, 42 + n / 2, 42 + n / 2)
                            leafGreen -> rgb(48 + n / 2, 128 + n / 2, 52 + n / 2)
                            sill -> rgb(138 + n / 2, 132 + n / 2, 122 + n / 2)
                            else -> rgb(24 + (y / 8), 32 + (y / 7), 42 + (x / 10))
                        }
                    }
                    BlockTexture.AWNING_BLUE -> {
                        if ((x / 8) % 2 == 0) rgb(44 + n, 92 + n, 178 + n)
                        else rgb(236 + n / 2, 236 + n / 2, 230 + n / 2)
                    }
                }
                bmp.setPixel(x, y, color)
            }
        }
        return bmp
    }

    private fun generateItalyCs16Bitmap(matCode: Int): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply { isAntiAlias = false }
        val rnd = Random(matCode * 7919 + 1616)

        when (matCode) {
            // 4: Outdoor Rounded River-Cobblestone Street & Plaza (authentic multi-tone CS 1.6 cs_italy cobbles)
            4 -> {
                canvas.drawColor(Color.parseColor("#2D2721"))
                val cobblePalette = intArrayOf(
                    0x7A7D80, 0x8E7F6D, 0x9B9183, 0x685C50,
                    0xA8A194, 0x58524B, 0x7F766B, 0x858A8C
                )
                val rows = 10
                val cols = 6
                val cellH = size.toFloat() / rows
                val cellW = size.toFloat() / cols
                val aaPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (r in 0 until rows) {
                    val shift = if (r % 2 == 0) 0f else cellW * 0.5f
                    for (c in -1..cols) {
                        val cx = c * cellW + shift + cellW * 0.5f + rnd.nextInt(-3, 4)
                        val cy = r * cellH + cellH * 0.5f + rnd.nextInt(-2, 3)
                        val rx = cellW * (0.41f + rnd.nextFloat() * 0.07f)
                        val ry = cellH * (0.39f + rnd.nextFloat() * 0.07f)
                        val hex = cobblePalette[rnd.nextInt(cobblePalette.size)]
                        val j = rnd.nextInt(-10, 11)
                        val br = ((hex ushr 16) and 0xFF) + j
                        val bg = ((hex ushr 8) and 0xFF) + j
                        val bb = (hex and 0xFF) + j
                        for (ox in intArrayOf(0, -size, size)) {
                            for (oy in intArrayOf(0, -size, size)) {
                                val px = cx + ox
                                val py = cy + oy
                                if (px + rx < 0 || px - rx > size || py + ry < 0 || py - ry > size) continue
                                // Soft dark mortar rim shadow
                                aaPaint.color = rgb(br - 28, bg - 26, bb - 24)
                                canvas.drawRoundRect(RectF(px - rx, py - ry + 1.5f, px + rx, py + ry + 1.5f), 7f, 7f, aaPaint)
                                // Main rounded river stone
                                aaPaint.color = rgb(br, bg, bb)
                                canvas.drawRoundRect(RectF(px - rx, py - ry, px + rx, py + ry), 7f, 7f, aaPaint)
                                // Sunlit dome highlight on upper-left crown
                                aaPaint.color = rgb(br + 24, bg + 22, bb + 18)
                                canvas.drawOval(RectF(px - rx * 0.68f, py - ry * 0.68f, px + rx * 0.34f, py + ry * 0.24f), aaPaint)
                                // Cool lower-right bevel shade
                                aaPaint.color = Color.argb(65, 38, 32, 26)
                                canvas.drawOval(RectF(px - rx * 0.15f, py + ry * 0.15f, px + rx * 0.72f, py + ry * 0.76f), aaPaint)
                            }
                        }
                    }
                }
                addPixelNoise(canvas, paint, size, 2, 1800, 13, rnd)
            }

            // 1: Wine Cellar & Underground Tunnel Floor (rich weathered terracotta-umber brick)
            1 -> {
                canvas.drawColor(Color.parseColor("#3B2F26"))
                val brickPalette = intArrayOf(0x926C53, 0x7D5B47, 0xA37C60, 0x6B5040)
                val rows = 8
                val cols = 4
                val brickH = size / rows
                val brickW = size / cols
                for (r in 0 until rows) {
                    val shift = if (r % 2 == 0) 0 else brickW / 2
                    for (c in -1..cols) {
                        val x0 = c * brickW + shift + 2
                        val y0 = r * brickH + 2
                        val x1 = (c + 1) * brickW + shift - 2
                        val y1 = (r + 1) * brickH - 2
                        val hex = brickPalette[rnd.nextInt(brickPalette.size)]
                        val j = rnd.nextInt(-10, 11)
                        val br = ((hex ushr 16) and 0xFF) + j
                        val bg = ((hex ushr 8) and 0xFF) + j
                        val bb = (hex and 0xFF) + j
                        paint.color = rgb(br, bg, bb)
                        canvas.drawRect(x0.toFloat(), y0.toFloat(), x1.toFloat(), y1.toFloat(), paint)
                        paint.color = rgb(br + 18, bg + 14, bb + 10)
                        canvas.drawRect(x0.toFloat(), y0.toFloat(), x1.toFloat(), (y0 + 2).toFloat(), paint)
                        paint.color = rgb(br - 22, bg - 18, bb - 14)
                        canvas.drawRect(x0.toFloat(), (y1 - 3).toFloat(), x1.toFloat(), y1.toFloat(), paint)
                    }
                }
                addPixelNoise(canvas, paint, size, 2, 1800, 15, rnd)
            }

            // 10: Weathered Amber-Terracotta Flagstone & Dark Timber Stairs (matched to CS 1.6 cs_italy ref #1)
            10 -> {
                canvas.drawColor(Color.parseColor("#2B2118"))
                val steps = 4
                val stepH = size / steps // 64
                val cols = 4
                val treadW = size / cols
                val stepTones = intArrayOf(0xB88446, 0xCC9E5E, 0x746945, 0xD1BC95, 0x9C7343)
                val patchPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (s in 0 until steps) {
                    val yTop = s * stepH
                    val yBot = yTop + stepH
                    val shift = if (s % 2 == 0) 0 else treadW / 2
                    for (c in -1..cols) {
                        val x0 = c * treadW + shift + 2
                        val x1 = (c + 1) * treadW + shift - 2
                        val hex = stepTones[(s * 3 + c + 12) % stepTones.size]
                        val j = rnd.nextInt(-10, 11)
                        val br = ((hex ushr 16) and 0xFF) + j
                        val bg = ((hex ushr 8) and 0xFF) + j
                        val bb = (hex and 0xFF) + j
                        paint.color = rgb(br, bg, bb)
                        canvas.drawRect(x0.toFloat(), (yTop + 10).toFloat(), x1.toFloat(), (yBot - 2).toFloat(), paint)
                        // Irregular mossy-amber & limestone wear blotches across treads
                        for (g in 0 until 7) {
                            val px = x0 + rnd.nextInt((x1 - x0 - 12).coerceAtLeast(4)).toFloat()
                            val py = yTop + 12 + rnd.nextInt((stepH - 22).coerceAtLeast(4)).toFloat()
                            patchPaint.color = when (g % 3) {
                                0 -> Color.argb(95, 92, 82, 46)
                                1 -> Color.argb(80, 224, 200, 152)
                                else -> Color.argb(85, 168, 92, 42)
                            }
                            canvas.drawOval(RectF(px, py, px + 16 + rnd.nextInt(18), py + 8 + rnd.nextInt(10)), patchPaint)
                        }
                    }
                    // Thick dark weathered walnut-timber stair nosing & shadow riser
                    paint.color = Color.parseColor("#2A1F16")
                    canvas.drawRect(0f, yTop.toFloat(), size.toFloat(), (yTop + 3).toFloat(), paint)
                    paint.color = Color.parseColor("#4C3929")
                    canvas.drawRect(0f, (yTop + 3).toFloat(), size.toFloat(), (yTop + 10).toFloat(), paint)
                    paint.color = Color.parseColor("#775D45")
                    canvas.drawRect(0f, (yTop + 3).toFloat(), size.toFloat(), (yTop + 5).toFloat(), paint)
                }
                addPixelNoise(canvas, paint, size, 2, 1800, 14, rnd)
            }

            // 0: Organic Troweled Italian Stucco Plaster (clean pale limestone so building tints stay natural, not yellow)
            0 -> {
                canvas.drawColor(Color.parseColor("#F0ECE4"))
                val plasterPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (i in 0 until 220) {
                    val px = rnd.nextInt(size).toFloat()
                    val py = rnd.nextInt(size).toFloat()
                    val pw = 12f + rnd.nextInt(34)
                    val ph = 10f + rnd.nextInt(26)
                    val shift = rnd.nextInt(-8, 9)
                    plasterPaint.color = when (i % 4) {
                        0 -> Color.argb(92, (0xF7 + shift).coerceIn(0, 255), (0xF4 + shift).coerceIn(0, 255), (0xED + shift).coerceIn(0, 255))
                        1 -> Color.argb(88, (0xE2 + shift).coerceIn(0, 255), (0xDC + shift).coerceIn(0, 255), (0xD1 + shift).coerceIn(0, 255))
                        2 -> Color.argb(72, (0xCE + shift).coerceIn(0, 255), (0xC6 + shift).coerceIn(0, 255), (0xB8 + shift).coerceIn(0, 255))
                        else -> Color.argb(60, (0xD6 + shift).coerceIn(0, 255), (0xD4 + shift).coerceIn(0, 255), (0xCC + shift).coerceIn(0, 255))
                    }
                    for (ox in intArrayOf(0, -size, size)) {
                        for (oy in intArrayOf(0, -size, size)) {
                            val rx = px + ox
                            val ry = py + oy
                            if (rx + pw >= 0 && rx < size && ry + ph >= 0 && ry < size) {
                                canvas.drawOval(RectF(rx, ry, rx + pw, ry + ph), plasterPaint)
                            }
                        }
                    }
                }
                // Delicate plaster hairline cracks & weathered trowel marks (ref #1, #3, #4)
                plasterPaint.style = Paint.Style.STROKE
                plasterPaint.strokeWidth = 1.4f
                plasterPaint.color = Color.argb(54, 118, 102, 82)
                for (i in 0 until 8) {
                    var cx = rnd.nextInt(size).toFloat()
                    var cy = rnd.nextInt(size).toFloat()
                    for (seg in 0 until 5) {
                        val nx = cx + rnd.nextInt(-14, 15)
                        val ny = cy + rnd.nextInt(4, 16)
                        canvas.drawLine(cx, cy, nx, ny, plasterPaint)
                        cx = nx
                        cy = ny
                    }
                }
                // Subtle vertical rain/age streaks
                for (i in 0 until 28) {
                    val sx = rnd.nextInt(size).toFloat()
                    val sy = rnd.nextInt(size).toFloat()
                    val sh = 20f + rnd.nextInt(48)
                    paint.color = Color.argb(26, 128, 112, 92)
                    canvas.drawRect(sx, sy, sx + 3f, sy + sh, paint)
                }
                addPixelNoise(canvas, paint, size, 2, 2400, 12, rnd)
            }

            // 5: Rough Stacked Drystone Rubble Masonry (authentic CS 1.6 cs_italy foundation plinths, ref #1 & #5)
            5 -> {
                canvas.drawColor(Color.parseColor("#292420"))
                val stonePalette = intArrayOf(
                    0x9E9584, 0x7B7668, 0x968368, 0x5C564D,
                    0x84817B, 0xB1A797, 0x6F665B, 0x8F8473
                )
                val rows = 6
                val rowH = size / rows // 42
                val stonePaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (r in 0 until rows) {
                    val yBase = r * rowH
                    val yEnd = if (r == rows - 1) size else yBase + rowH
                    var x = if (r % 2 == 0) 0 else -18
                    while (x < size) {
                        val w = 28 + rnd.nextInt(32)
                        val hJitter = rnd.nextInt(-2, 3)
                        val x0 = x + 2
                        val x1 = x + w - 2
                        val y0 = yBase + 2 + hJitter
                        val y1 = yEnd - 2 - rnd.nextInt(0, 2)
                        val hex = stonePalette[rnd.nextInt(stonePalette.size)]
                        val j = rnd.nextInt(-10, 11)
                        val br = ((hex ushr 16) and 0xFF) + j
                        val bg = ((hex ushr 8) and 0xFF) + j
                        val bb = (hex and 0xFF) + j
                        // Irregular chiseled stone face
                        stonePaint.color = rgb(br, bg, bb)
                        canvas.drawRoundRect(RectF(x0.toFloat(), y0.toFloat(), x1.toFloat(), y1.toFloat()), 4f, 4f, stonePaint)
                        // Top sunlit limestone bevel
                        stonePaint.color = rgb(br + 24, bg + 22, bb + 18)
                        canvas.drawRect((x0 + 2).toFloat(), y0.toFloat(), (x1 - 2).toFloat(), (y0 + 3).toFloat(), stonePaint)
                        // Bottom undercut shadow
                        stonePaint.color = rgb(br - 28, bg - 26, bb - 24)
                        canvas.drawRect((x0 + 1).toFloat(), (y1 - 3).toFloat(), (x1 - 1).toFloat(), y1.toFloat(), stonePaint)
                        // Internal stone facet variation
                        paint.color = Color.argb(46, 55, 48, 38)
                        canvas.drawRect((x0 + 5).toFloat(), (y0 + 8).toFloat(), (x1 - 6).toFloat(), (y0 + 11).toFloat(), paint)
                        x += w
                    }
                }
                addPixelNoise(canvas, paint, size, 2, 2200, 15, rnd)
            }

            // 6: Sunlit Natural Pine Wooden Crates (authentic golden-honey planks, outer mitered frame, Z-brace, knots & iron nails)
            6 -> {
                canvas.drawColor(Color.parseColor("#CFA266"))
                // 1. Recessed horizontal tongue-and-groove pine slats (5 boards)
                val slats = 5
                val slatH = size / slats // 51px
                val baseTones = intArrayOf(0xD8AE74, 0xCE9E5F, 0xDFB77E, 0xC9985A, 0xD4A76C)
                for (s in 0 until slats) {
                    val y0 = s * slatH
                    val y1 = if (s == slats - 1) size else y0 + slatH
                    val hex = baseTones[s % baseTones.size]
                    val br = (hex ushr 16) and 0xFF
                    val bg = (hex ushr 8) and 0xFF
                    val bb = hex and 0xFF
                    paint.color = rgb(br, bg, bb)
                    canvas.drawRect(0f, y0.toFloat(), size.toFloat(), y1.toFloat(), paint)

                    // Rich multi-tone horizontal wood grain fibers
                    for (g in 0 until 26) {
                        val gy = y0 + 5 + rnd.nextInt((y1 - y0 - 8).coerceAtLeast(4))
                        val gx = rnd.nextInt(size)
                        val gw = 20 + rnd.nextInt(110)
                        paint.color = if (g % 3 == 0) {
                            Color.argb(68, (br + 24).coerceAtMost(255), (bg + 20).coerceAtMost(255), (bb + 16).coerceAtMost(255))
                        } else {
                            Color.argb(74, (br - 36).coerceAtLeast(0), (bg - 30).coerceAtLeast(0), (bb - 24).coerceAtLeast(0))
                        }
                        canvas.drawRect(gx.toFloat(), gy.toFloat(), (gx + gw).toFloat(), (gy + 2).toFloat(), paint)
                    }

                    // Occasional subtle pine wood knot
                    if (s == 1 || s == 3) {
                        val kx = (if (s == 1) 82 else 172).toFloat()
                        val ky = (y0 + (y1 - y0) / 2).toFloat()
                        paint.color = Color.argb(120, 118, 76, 36)
                        canvas.drawOval(kx - 10f, ky - 5f, kx + 10f, ky + 5f, paint)
                        paint.color = Color.argb(145, 86, 52, 22)
                        canvas.drawOval(kx - 5f, ky - 2.5f, kx + 5f, ky + 2.5f, paint)
                    }

                    // Crisp dark seam groove & sunny bevel lip between slats
                    paint.color = Color.parseColor("#543617")
                    canvas.drawRect(0f, y0.toFloat(), size.toFloat(), (y0 + 3).toFloat(), paint)
                    paint.color = Color.parseColor("#E8C895")
                    canvas.drawRect(0f, (y0 + 3).toFloat(), size.toFloat(), (y0 + 5).toFloat(), paint)
                }

                // 2. Diagonal timber Z-brace beam across recessed interior (pixel-crisp GoldSrc cross-batten)
                val frameW = 22
                val innerMin = frameW
                val innerMax = size - frameW
                val braceHalf = 11
                for (y in innerMin until innerMax) {
                    val xCenter = y // 45-deg diagonal across square 256x256
                    val bx0 = (xCenter - braceHalf).coerceAtLeast(innerMin)
                    val bx1 = (xCenter + braceHalf).coerceAtMost(innerMax)
                    // Drop shadow below/right of diagonal beam
                    paint.color = Color.argb(125, 62, 38, 16)
                    canvas.drawRect((bx1).toFloat(), (y + 2).toFloat(), (bx1 + 4).coerceAtMost(innerMax).toFloat(), (y + 4).toFloat(), paint)
                    // Brace base amber pine
                    val grain = ((y * 7) % 11) - 5
                    paint.color = rgb(0xC6 + grain, 0x93 + grain, 0x54 + grain / 2)
                    canvas.drawRect(bx0.toFloat(), y.toFloat(), bx1.toFloat(), (y + 1).toFloat(), paint)
                    // Upper-left sunlight highlight & lower-right outline
                    paint.color = Color.parseColor("#E6C38E")
                    canvas.drawRect(bx0.toFloat(), y.toFloat(), (bx0 + 2).coerceAtMost(bx1).toFloat(), (y + 1).toFloat(), paint)
                    paint.color = Color.parseColor("#583918")
                    canvas.drawRect((bx1 - 2).coerceAtLeast(bx0).toFloat(), y.toFloat(), bx1.toFloat(), (y + 1).toFloat(), paint)
                }

                // 3. Sturdy outer shipping crate frame (22px mitred pine timber border + crisp shadow seams)
                val fw = frameW.toFloat()
                val fSize = size.toFloat()
                paint.color = Color.parseColor("#BD8B4E")
                canvas.drawRect(0f, 0f, fSize, fw, paint)
                canvas.drawRect(0f, fSize - fw, fSize, fSize, paint)
                canvas.drawRect(0f, fw, fw, fSize - fw, paint)
                canvas.drawRect(fSize - fw, fw, fSize, fSize - fw, paint)

                // Outer frame edge darkening & inner recessed bezel highlight/shadow
                paint.color = Color.parseColor("#4D3014")
                canvas.drawRect(0f, 0f, fSize, 3f, paint)
                canvas.drawRect(0f, fSize - 3f, fSize, fSize, paint)
                canvas.drawRect(0f, 0f, 3f, fSize, paint)
                canvas.drawRect(fSize - 3f, 0f, fSize, fSize, paint)

                // Inner frame shadow groove (bordering the recessed plank bed)
                paint.color = Color.parseColor("#563616")
                canvas.drawRect(fw - 3f, fw - 3f, fSize - fw + 3f, fw, paint)
                canvas.drawRect(fw - 3f, fSize - fw, fSize - fw + 3f, fSize - fw + 3f, paint)
                canvas.drawRect(fw - 3f, fw, fw, fSize - fw, paint)
                canvas.drawRect(fSize - fw, fw, fSize - fw + 3f, fSize - fw, paint)

                // Sunlit inner edge bevel on frame
                paint.color = Color.parseColor("#E8C996")
                canvas.drawRect(3f, 3f, fSize - 3f, 5f, paint)
                canvas.drawRect(3f, 3f, 5f, fSize - 3f, paint)

                // Corner mitre joints
                paint.color = Color.parseColor("#5A3918")
                for (d in 3 until frameW step 2) {
                    canvas.drawRect(d.toFloat(), d.toFloat(), (d + 2).toFloat(), (d + 2).toFloat(), paint)
                    canvas.drawRect((size - d - 2).toFloat(), d.toFloat(), (size - d).toFloat(), (d + 2).toFloat(), paint)
                    canvas.drawRect(d.toFloat(), (size - d - 2).toFloat(), (d + 2).toFloat(), (size - d).toFloat(), paint)
                    canvas.drawRect((size - d - 2).toFloat(), (size - d - 2).toFloat(), (size - d).toFloat(), (size - d).toFloat(), paint)
                }

                // 4. Forged iron nail heads around frame corners & diagonal brace ends
                val nailCoords = intArrayOf(
                    11, 16, 16, 11,
                    size - 15, 11, size - 11, 16,
                    11, size - 15, 16, size - 11,
                    size - 15, size - 11, size - 11, size - 15,
                    29, 29, size - 33, size - 33,
                    126, 10, 126, size - 14,
                    10, 126, size - 14, 126
                )
                for (i in nailCoords.indices step 2) {
                    val nx = nailCoords[i].toFloat()
                    val ny = nailCoords[i + 1].toFloat()
                    paint.color = Color.parseColor("#35261B")
                    canvas.drawRect(nx, ny, nx + 4f, ny + 4f, paint)
                    paint.color = Color.parseColor("#75604F")
                    canvas.drawRect(nx, ny, nx + 2f, ny + 2f, paint)
                }

                addPixelNoise(canvas, paint, size, 2, 1600, 11, rnd)
            }

            // 7: Warm Aged Indoor Hardwood Floorboards (Hostage House F2 & Apartments — no crate Z-braces)
            7 -> {
                canvas.drawColor(Color.parseColor("#8A5B36"))
                val planks = 8
                val plankH = size / planks // 32px
                val plankTones = intArrayOf(0x8F613B, 0x7E5230, 0x996942, 0x845734)
                for (p in 0 until planks) {
                    val y0 = p * plankH
                    val y1 = y0 + plankH
                    val hex = plankTones[p % plankTones.size]
                    val br = (hex ushr 16) and 0xFF
                    val bg = (hex ushr 8) and 0xFF
                    val bb = hex and 0xFF
                    paint.color = rgb(br, bg, bb)
                    canvas.drawRect(0f, y0.toFloat(), size.toFloat(), y1.toFloat(), paint)
                    for (g in 0 until 20) {
                        val gy = y0 + 3 + rnd.nextInt((plankH - 6).coerceAtLeast(3))
                        val gx = rnd.nextInt(size)
                        val gw = 18 + rnd.nextInt(96)
                        paint.color = Color.argb(56, (br - 26).coerceAtLeast(0), (bg - 20).coerceAtLeast(0), (bb - 14).coerceAtLeast(0))
                        canvas.drawRect(gx.toFloat(), gy.toFloat(), (gx + gw).toFloat(), (gy + 2).toFloat(), paint)
                    }
                    // Staggered plank butt-joint
                    val jointX = ((p * 97 + 41) % (size - 24)) + 12
                    paint.color = Color.parseColor("#472C17")
                    canvas.drawRect(0f, y0.toFloat(), size.toFloat(), (y0 + 2).toFloat(), paint)
                    canvas.drawRect(jointX.toFloat(), y0.toFloat(), (jointX + 2).toFloat(), y1.toFloat(), paint)
                }
                addPixelNoise(canvas, paint, size, 2, 1400, 10, rnd)
            }

            // 2: Terracotta Sloped Roof Tiles (rich sun-baked Tuscan clay matched to refs #2, #3, #4)
            2 -> {
                canvas.drawColor(Color.parseColor("#C24E32"))
                val courses = 4
                val courseH = size / courses // 64
                val barrelW = 32
                for (row in 0 until courses) {
                    val y0 = row * courseH
                    for (x in 0 until size step 2) {
                        val barrelIdx = x / barrelW
                        val tileShift = ((row * 5 + barrelIdx * 7) % 15) - 7
                        val phase = ((x % barrelW).toFloat() / barrelW.toFloat()) * (Math.PI.toFloat() * 2f)
                        val wave = kotlin.math.sin(phase.toDouble()).toFloat()
                        val shade = (wave * 30f).toInt()
                        val j = rnd.nextInt(-5, 6)
                        paint.color = rgb(0xC8 + shade + tileShift + j, 0x54 + shade / 2 + tileShift / 2 + j, 0x35 + shade / 3 + j)
                        canvas.drawRect(x.toFloat(), y0.toFloat(), (x + 2).toFloat(), (y0 + courseH).toFloat(), paint)
                    }
                    // Scalloped dark under-tile overlap shadow at bottom of each course
                    for (x in 0 until size step 2) {
                        val localX = (x % barrelW) - barrelW / 2
                        val archDrop = (6f * (1f - (localX * localX).toFloat() / ((barrelW / 2) * (barrelW / 2)))).toInt()
                        paint.color = Color.parseColor("#5B1D12")
                        canvas.drawRect(
                            x.toFloat(),
                            (y0 + courseH - 6 - archDrop).toFloat(),
                            (x + 2).toFloat(),
                            (y0 + courseH).toFloat(),
                            paint
                        )
                    }
                }
                addPixelNoise(canvas, paint, size, 2, 1500, 14, rnd)
            }

            // 3: Ceiling Timber / Plaster (brightened #786C61 so tunnel/cellar ceilings aren't black)
            3 -> {
                canvas.drawColor(Color.parseColor("#786C61"))
                val planks = 4
                val plankH = size / planks
                for (p in 0 until planks) {
                    val y0 = p * plankH
                    val j = rnd.nextInt(-6, 7)
                    paint.color = rgb(0x78 + j, 0x6C + j, 0x61 + j)
                    canvas.drawRect(0f, y0.toFloat(), size.toFloat(), (y0 + plankH).toFloat(), paint)
                    paint.color = Color.parseColor("#574E46")
                    canvas.drawRect(0f, y0.toFloat(), size.toFloat(), (y0 + 4).toFloat(), paint)
                }
                addPixelNoise(canvas, paint, size, 2, 1400, 10, rnd)
            }

            // 8: Realistic Woven Market Awning Fabric (neutral tinted woven linen/canvas with fold creases & stitched seams)
            8 -> {
                canvas.drawColor(Color.parseColor("#E6DFD2"))
                // Subtle woven fabric panels with gentle sag shading + stitched seams
                val panelW = 64
                for (x in 0 until size step 2) {
                    val localX = (x % panelW).toFloat() / panelW.toFloat()
                    val sag = kotlin.math.sin((localX * Math.PI).toDouble()).toFloat()
                    val shade = ((sag - 0.45f) * 24f).toInt()
                    val weft = if ((x / 2) % 2 == 0) 4 else -4
                    paint.color = rgb(228 + shade + weft, 222 + shade + weft, 209 + shade + weft)
                    canvas.drawRect(x.toFloat(), 0f, (x + 2).toFloat(), size.toFloat(), paint)
                }
                for (y in 0 until size step 4) {
                    paint.color = Color.argb(if ((y / 4) % 2 == 0) 24 else 10, 80, 72, 62)
                    canvas.drawRect(0f, y.toFloat(), size.toFloat(), (y + 2).toFloat(), paint)
                }
                for (sx in 0 until size step panelW) {
                    paint.color = Color.argb(96, 95, 84, 70)
                    canvas.drawRect(sx.toFloat(), 0f, (sx + 3).toFloat(), size.toFloat(), paint)
                }
                addPixelNoise(canvas, paint, size, 2, 1600, 10, rnd)
            }

            // 11: Iconic Cerulean-Cobalt Market Tarpaulin Canopy (matched to ref #4)
            11 -> {
                canvas.drawColor(Color.parseColor("#325EB8"))
                val panelW = 64
                for (x in 0 until size step 2) {
                    val localX = (x % panelW).toFloat() / panelW.toFloat()
                    val fold = kotlin.math.sin((localX * Math.PI).toDouble()).toFloat()
                    val lift = ((fold - 0.35f) * 32f).toInt()
                    val thread = if ((x / 2) % 2 == 0) 5 else -4
                    paint.color = rgb(0x36 + lift / 2 + thread, 0x66 + lift + thread, 0xC4 + lift + thread)
                    canvas.drawRect(x.toFloat(), 0f, (x + 2).toFloat(), size.toFloat(), paint)
                }
                for (y in 0 until size step 4) {
                    paint.color = Color.argb(26, 16, 30, 78)
                    canvas.drawRect(0f, y.toFloat(), size.toFloat(), (y + 2).toFloat(), paint)
                }
                paint.color = Color.argb(120, 22, 42, 98)
                for (sx in 0 until size step panelW) {
                    canvas.drawRect(sx.toFloat(), 0f, (sx + 3).toFloat(), size.toFloat(), paint)
                }
                paint.color = Color.argb(92, 138, 174, 240)
                canvas.drawRect(0f, 3f, size.toFloat(), 6f, paint)
                addPixelNoise(canvas, paint, size, 2, 1600, 10, rnd)
            }

            // 12: Tall Arched Renaissance Fresco (Image 5 T-Spawn wall mural)
            12 -> {
                canvas.drawColor(Color.parseColor("#E8D9B5"))
                // Carved stone arch surround + recessed fresco painting
                val archPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                archPaint.color = Color.parseColor("#8A806C")
                canvas.drawRoundRect(RectF(6f, 6f, 250f, 250f), 116f, 116f, archPaint)
                canvas.drawRect(6f, 122f, 250f, 250f, archPaint)

                // Dark classical fresco background + gold halo sky arch
                archPaint.color = Color.parseColor("#3B352A")
                canvas.drawRoundRect(RectF(14f, 14f, 242f, 244f), 108f, 108f, archPaint)
                canvas.drawRect(14f, 120f, 242f, 244f, archPaint)

                archPaint.shader = LinearGradient(
                    0f, 18f, 0f, 190f,
                    intArrayOf(Color.parseColor("#A67D3F"), Color.parseColor("#5C4C35"), Color.parseColor("#2E281F")),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(RectF(18f, 18f, 238f, 240f), 102f, 102f, archPaint)
                canvas.drawRect(18f, 120f, 238f, 240f, archPaint)
                archPaint.shader = null

                // Classical ochre marble floor & pedestal steps
                archPaint.color = Color.parseColor("#735D3E")
                canvas.drawRect(18f, 196f, 238f, 240f, archPaint)
                archPaint.color = Color.parseColor("#B89864")
                canvas.drawRect(58f, 182f, 198f, 198f, archPaint)

                // Central Renaissance figure + flanking robed figures in chiaroscuro
                archPaint.color = Color.argb(180, 212, 168, 78)
                canvas.drawCircle(128f, 76f, 20f, archPaint) // Golden halo
                archPaint.color = Color.parseColor("#2D4F7A") // Ultramarine mantle
                canvas.drawOval(RectF(94f, 92f, 162f, 188f), archPaint)
                archPaint.color = Color.parseColor("#B84534") // Crimson tunic
                canvas.drawOval(RectF(108f, 96f, 148f, 165f), archPaint)
                archPaint.color = Color.parseColor("#E3BC8E")
                canvas.drawCircle(128f, 77f, 11f, archPaint)

                // Left & right robed saints (warm gold & scarlet robes seen in Image 5)
                archPaint.color = Color.parseColor("#B83B2E")
                canvas.drawOval(RectF(36f, 134f, 84f, 224f), archPaint)
                archPaint.color = Color.parseColor("#E0B98B")
                canvas.drawCircle(60f, 126f, 9f, archPaint)

                archPaint.color = Color.parseColor("#C79238")
                canvas.drawOval(RectF(172f, 136f, 220f, 224f), archPaint)
                archPaint.color = Color.parseColor("#E0B98B")
                canvas.drawCircle(196f, 128f, 9f, archPaint)

                // Stone sill & aged fresco patina
                paint.color = Color.parseColor("#A39982")
                canvas.drawRect(4f, 240f, 252f, 256f, paint)
                addPixelNoise(canvas, paint, size, 2, 1800, 14, rnd)
            }

            // 13: Ornate Gilt-Framed Tuscan Cypress & Hillside Villa Oil Painting
            13 -> {
                canvas.drawColor(Color.parseColor("#6B4A1A"))
                // Carved gilded frame + recessed inner bezel
                paint.color = Color.parseColor("#B88934")
                canvas.drawRect(4f, 4f, 252f, 252f, paint)
                paint.color = Color.parseColor("#E0B962")
                canvas.drawRect(10f, 10f, 246f, 246f, paint)
                paint.color = Color.parseColor("#543A14")
                canvas.drawRect(18f, 18f, 238f, 238f, paint)

                // Golden-hour Italian sky
                val artPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                artPaint.shader = LinearGradient(
                    0f, 24f, 0f, 145f,
                    intArrayOf(Color.parseColor("#6C9BC4"), Color.parseColor("#CBD9C8"), Color.parseColor("#F2D299")),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(24f, 24f, 232f, 150f, artPaint)
                artPaint.shader = null

                // Rolling Tuscan hills
                artPaint.color = Color.parseColor("#6D824E")
                canvas.drawOval(RectF(-10f, 118f, 195f, 232f), artPaint)
                artPaint.color = Color.parseColor("#8A9B5A")
                canvas.drawOval(RectF(78f, 128f, 260f, 246f), artPaint)
                artPaint.color = Color.parseColor("#586B3E")
                canvas.drawRect(24f, 162f, 232f, 232f, artPaint)

                // Stone Tuscan villa & red roof on hillside
                artPaint.color = Color.parseColor("#E2CEAA")
                canvas.drawRect(128f, 128f, 174f, 158f, artPaint)
                artPaint.color = Color.parseColor("#B54B34")
                val roof = Path().apply {
                    moveTo(123f, 128f); lineTo(151f, 112f); lineTo(179f, 128f); close()
                }
                canvas.drawPath(roof, artPaint)

                // Iconic dark-green cypress silhouettes
                artPaint.color = Color.parseColor("#2A4A28")
                canvas.drawOval(RectF(56f, 82f, 76f, 186f), artPaint)
                canvas.drawOval(RectF(80f, 96f, 98f, 188f), artPaint)
                canvas.drawOval(RectF(190f, 94f, 208f, 184f), artPaint)
                addPixelNoise(canvas, paint, size, 2, 1400, 11, rnd)
            }

            // 14: Venetian Carved Walnut Frame with Mediterranean Harbor Arch & Citrus
            14 -> {
                canvas.drawColor(Color.parseColor("#3D2714"))
                paint.color = Color.parseColor("#593B1F")
                canvas.drawRect(5f, 5f, 251f, 251f, paint)
                paint.color = Color.parseColor("#C79B44")
                canvas.drawRect(16f, 16f, 240f, 240f, paint)
                paint.color = Color.parseColor("#2C1C0E")
                canvas.drawRect(21f, 21f, 235f, 235f, paint)

                val artPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                // Warm coastal sky & cobalt Mediterranean sea
                artPaint.shader = LinearGradient(
                    0f, 25f, 0f, 138f,
                    intArrayOf(Color.parseColor("#88B4D6"), Color.parseColor("#EED6A8")),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(25f, 25f, 231f, 138f, artPaint)
                artPaint.shader = null
                artPaint.color = Color.parseColor("#33658A")
                canvas.drawRect(25f, 134f, 231f, 178f, artPaint)

                // Sun-warmed terrace parapet + wine amphora & Italian citrus still life
                artPaint.color = Color.parseColor("#BFA984")
                canvas.drawRect(25f, 174f, 231f, 231f, artPaint)
                artPaint.color = Color.parseColor("#8C6E4B")
                canvas.drawRect(25f, 174f, 231f, 182f, artPaint)

                // Terracotta wine jug
                artPaint.color = Color.parseColor("#A3462D")
                canvas.drawOval(RectF(62f, 134f, 108f, 198f), artPaint)
                canvas.drawRect(78f, 118f, 92f, 140f, artPaint)
                // Oranges & lemons in bowl
                artPaint.color = Color.parseColor("#735334")
                canvas.drawOval(RectF(126f, 168f, 192f, 196f), artPaint)
                artPaint.color = Color.parseColor("#E88623")
                canvas.drawCircle(146f, 166f, 11f, artPaint)
                canvas.drawCircle(172f, 167f, 11f, artPaint)
                artPaint.color = Color.parseColor("#E8CE38")
                canvas.drawCircle(159f, 158f, 10f, artPaint)
                addPixelNoise(canvas, paint, size, 2, 1300, 11, rnd)
            }

            // 9: Warm Chestnut-Bronze Wrought-Iron Balcony Railings (open transparent gaps, matched to refs #1 & #5)
            9 -> {
                bmp.eraseColor(Color.TRANSPARENT)
                for (x in 0 until size step 16) {
                    paint.color = Color.parseColor("#2A1810")
                    canvas.drawRect(x.toFloat(), 0f, (x + 1).toFloat(), size.toFloat(), paint)
                    paint.color = Color.parseColor("#56321D")
                    canvas.drawRect((x + 1).toFloat(), 0f, (x + 4).toFloat(), size.toFloat(), paint)
                    paint.color = Color.parseColor("#7D4B2B")
                    canvas.drawRect((x + 2).toFloat(), 0f, (x + 3).toFloat(), size.toFloat(), paint)
                    paint.color = Color.parseColor("#311C11")
                    canvas.drawRect((x + 4).toFloat(), 0f, (x + 5).toFloat(), size.toFloat(), paint)
                }
            }

            // 15: Decorative Iron Sconce / Hanging Lantern with Luminous Warm Amber-Gold Frosted Glass
            15 -> {
                canvas.drawColor(Color.parseColor("#2B241E"))
                paint.color = Color.parseColor("#5A442E")
                canvas.drawRect(8f, 8f, size - 8f, size - 8f, paint)
                paint.color = Color.parseColor("#221C17")
                canvas.drawRect(18f, 18f, size - 18f, size - 18f, paint)

                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                glowPaint.shader = RadialGradient(
                    size * 0.5f,
                    size * 0.5f,
                    size * 0.44f,
                    intArrayOf(
                        Color.parseColor("#FFFBE6"),
                        Color.parseColor("#FFE08A"),
                        Color.parseColor("#E89C3C")
                    ),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(28f, 28f, size - 28f, size - 28f, glowPaint)
                glowPaint.shader = null

                // Subtle iron mullions & corner bevels so lantern frames look crisp on both sconces & ceiling lamps
                paint.color = Color.parseColor("#352B22")
                canvas.drawRect(28f, 28f, 44f, 44f, paint)
                canvas.drawRect(size - 44f, 28f, size - 28f, 44f, paint)
                canvas.drawRect(28f, size - 44f, 44f, size - 28f, paint)
                canvas.drawRect(size - 44f, size - 44f, size - 28f, size - 28f, paint)
                canvas.drawRect(size * 0.5f - 4f, 28f, size * 0.5f + 4f, size - 28f, paint)
                canvas.drawRect(28f, size * 0.5f - 4f, size - 28f, size * 0.5f + 4f, paint)
                addPixelNoise(canvas, paint, size, 2, 500, 6, rnd)
            }

            // 16 & 17: Classic CS 1.6 Italian Shuttered Faux Window (17 adds white flower box with red geraniums)
            16, 17 -> {
                val hasFlowers = (matCode == 17)
                // Soft warm wall ambient-occlusion border so shutters blend naturally on any stucco color
                canvas.drawColor(Color.parseColor("#8C7A62"))
                val wp = Paint(Paint.ANTI_ALIAS_FLAG)
                paint.color = Color.parseColor("#3B2C20")
                canvas.drawRect(3f, 8f, 253f, 240f, paint)

                // Open dark walnut louvered shutters (left x=6..52, right x=204..250)
                val shutterXs = intArrayOf(6, 204)
                for (sx in shutterXs) {
                    paint.color = Color.parseColor("#473323")
                    canvas.drawRect(sx.toFloat(), 12f, (sx + 46).toFloat(), 230f, paint)
                    // Raised shutter rail border
                    paint.color = Color.parseColor("#5C432F")
                    canvas.drawRect(sx.toFloat(), 12f, (sx + 46).toFloat(), 18f, paint)
                    canvas.drawRect(sx.toFloat(), 222f, (sx + 46).toFloat(), 230f, paint)
                    canvas.drawRect(sx.toFloat(), 114f, (sx + 46).toFloat(), 124f, paint)
                    // Louvered horizontal slats
                    for (ly in 24 until 216 step 9) {
                        if (ly in 110..126) continue
                        paint.color = Color.parseColor("#2A1D13")
                        canvas.drawRect((sx + 5).toFloat(), ly.toFloat(), (sx + 41).toFloat(), (ly + 4).toFloat(), paint)
                        paint.color = Color.parseColor("#654B35")
                        canvas.drawRect((sx + 5).toFloat(), (ly + 4).toFloat(), (sx + 41).toFloat(), (ly + 6).toFloat(), paint)
                    }
                    // Tiny forged iron hinge straps
                    val hx = if (sx < 100) (sx + 40).toFloat() else sx.toFloat()
                    paint.color = Color.parseColor("#1D1916")
                    canvas.drawRect(hx, 38f, hx + 6f, 46f, paint)
                    canvas.drawRect(hx, 192f, hx + 6f, 200f, paint)
                }

                // Deep recessed window jamb & dark multi-pane glass
                paint.color = Color.parseColor("#291E15")
                canvas.drawRect(54f, 12f, 202f, 230f, paint)
                wp.shader = LinearGradient(
                    62f, 20f, 194f, 222f,
                    intArrayOf(
                        Color.parseColor("#3E4B57"),
                        Color.parseColor("#20272E"),
                        Color.parseColor("#2F2721")
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(62f, 20f, 194f, 222f, wp)
                wp.shader = null

                // Faint warm interior linen curtains on left/right edges
                wp.color = Color.argb(66, 212, 194, 158)
                canvas.drawRect(62f, 20f, 84f, 222f, wp)
                canvas.drawRect(172f, 20f, 194f, 222f, wp)
                // Diagonal Mediterranean sky reflection sheen across glass
                val sheen = Path().apply {
                    moveTo(74f, 20f); lineTo(106f, 20f); lineTo(62f, 108f); lineTo(62f, 66f); close()
                }
                wp.color = Color.argb(46, 190, 218, 245)
                canvas.drawPath(sheen, wp)
                val sheen2 = Path().apply {
                    moveTo(126f, 20f); lineTo(148f, 20f); lineTo(76f, 178f); lineTo(62f, 178f); close()
                }
                wp.color = Color.argb(28, 210, 226, 245)
                canvas.drawPath(sheen2, wp)

                // Wooden sash frame & 2x3 cross muntins
                paint.color = Color.parseColor("#3A281A")
                canvas.drawRect(58f, 16f, 198f, 26f, paint)
                canvas.drawRect(58f, 216f, 198f, 226f, paint)
                canvas.drawRect(58f, 16f, 68f, 226f, paint)
                canvas.drawRect(188f, 16f, 198f, 226f, paint)
                canvas.drawRect(123f, 16f, 133f, 226f, paint)
                canvas.drawRect(58f, 84f, 198f, 92f, paint)
                canvas.drawRect(58f, 152f, 198f, 160f, paint)
                // Subtle sunlit highlight on muntin upper edge
                paint.color = Color.parseColor("#6B5038")
                canvas.drawRect(68f, 84f, 188f, 86f, paint)
                canvas.drawRect(68f, 152f, 188f, 154f, paint)

                // Carved pale limestone window sill + underside shadow
                paint.color = Color.parseColor("#DED6C5")
                canvas.drawRect(40f, 226f, 216f, 238f, paint)
                paint.color = Color.parseColor("#F0E9DA")
                canvas.drawRect(40f, 226f, 216f, 230f, paint)
                paint.color = Color.parseColor("#8A8070")
                canvas.drawRect(44f, 238f, 212f, 246f, paint)

                if (hasFlowers) {
                    // White stone window planter overflowing with CS 1.6 red geraniums
                    paint.color = Color.parseColor("#C9C0AF")
                    canvas.drawRect(58f, 198f, 198f, 228f, paint)
                    paint.color = Color.parseColor("#ECE4D4")
                    canvas.drawRect(54f, 192f, 202f, 200f, paint)
                    paint.color = Color.parseColor("#8A8072")
                    canvas.drawRect(58f, 222f, 198f, 228f, paint)
                    // Layered olive-green foliage
                    for (i in 0 until 24) {
                        val lx = 64f + rnd.nextInt(128)
                        val ly = 166f + rnd.nextInt(28)
                        wp.color = if (i % 2 == 0) Color.parseColor("#35682F") else Color.parseColor("#518B3E")
                        canvas.drawCircle(lx, ly, 7f + rnd.nextInt(5), wp)
                    }
                    // Scarlet-crimson geranium blossoms
                    val flowerCols = intArrayOf(0xD9332D, 0xEE594A, 0xB8211E)
                    for (i in 0 until 22) {
                        val fx = 66f + rnd.nextInt(124)
                        val fy = 162f + rnd.nextInt(28)
                        wp.color = (0xFF000000.toInt()) or flowerCols[i % flowerCols.size]
                        canvas.drawCircle(fx, fy, 4.5f + rnd.nextInt(3), wp)
                    }
                }
                addPixelNoise(canvas, paint, size, 2, 1200, 9, rnd)
            }

            // 18: Market CS 1.6 Tactical Poster A — "COUNTER-STRIKE / 1.6 CLASSIC"
            18 -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                // Weathered paper edge & dark tactical border
                canvas.drawColor(Color.parseColor("#CFC7B4"))
                p.color = Color.parseColor("#1D2229")
                canvas.drawRect(8f, 8f, 248f, 248f, p)
                p.color = Color.parseColor("#E39D25")
                canvas.drawRect(13f, 13f, 243f, 243f, p)

                // Deep gunmetal-steel tactical backdrop gradient
                p.shader = LinearGradient(
                    0f, 17f, 0f, 239f,
                    intArrayOf(Color.parseColor("#17202A"), Color.parseColor("#253445"), Color.parseColor("#14191F")),
                    floatArrayOf(0f, 0.56f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(17f, 17f, 239f, 239f, p)
                p.shader = null

                // Subtle tactical radar grid overlay
                p.color = Color.argb(28, 170, 200, 224)
                p.strokeWidth = 1f
                for (g in 36 until 236 step 20) {
                    canvas.drawLine(g.toFloat(), 17f, g.toFloat(), 239f, p)
                    canvas.drawLine(17f, g.toFloat(), 239f, g.toFloat(), p)
                }

                // Iconic golden CS amber burst halo behind operator
                p.shader = RadialGradient(
                    128f, 134f, 76f,
                    intArrayOf(Color.argb(225, 245, 174, 46), Color.argb(120, 214, 128, 22), Color.argb(0, 214, 128, 22)),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(128f, 134f, 76f, p)
                p.shader = null

                // Bold dark amber emblem ring
                p.style = Paint.Style.STROKE
                p.strokeWidth = 5f
                p.color = Color.parseColor("#F0B441")
                canvas.drawCircle(128f, 134f, 58f, p)
                p.style = Paint.Style.FILL

                // Iconic Counter-Terrorist operator silhouette aiming rifle
                p.color = Color.parseColor("#0F141A")
                // Helmet & tactical headphones
                canvas.drawOval(RectF(98f, 78f, 138f, 114f), p)
                canvas.drawRect(94f, 94f, 142f, 106f, p)
                // Goggle visor blue glint
                p.color = Color.parseColor("#5EC2F2")
                canvas.drawRoundRect(RectF(118f, 93f, 137f, 102f), 3f, 3f, p)
                // Torso, vest & shoulder armor
                p.color = Color.parseColor("#0F141A")
                val body = Path().apply {
                    moveTo(76f, 198f)
                    lineTo(84f, 132f)
                    lineTo(100f, 114f)
                    lineTo(140f, 114f)
                    lineTo(158f, 136f)
                    lineTo(168f, 198f)
                    close()
                }
                canvas.drawPath(body, p)
                // Subtle olive vest straps & highlight
                p.color = Color.parseColor("#35453C")
                canvas.drawRect(98f, 122f, 108f, 178f, p)
                canvas.drawRect(132f, 122f, 142f, 178f, p)
                // Tactical M4 rifle held diagonally across chest
                p.color = Color.parseColor("#11161C")
                val rifle = Path().apply {
                    moveTo(86f, 162f)
                    lineTo(198f, 116f)
                    lineTo(203f, 124f)
                    lineTo(92f, 172f)
                    close()
                }
                canvas.drawPath(rifle, p)
                // Carry handle, barrel & front sight
                canvas.drawRect(142f, 124f, 166f, 132f, p)
                canvas.drawRect(194f, 112f, 200f, 122f, p)
                canvas.drawRect(128f, 152f, 138f, 176f, p) // magazine

                // Subtle golden rim highlight along rifle top
                p.strokeWidth = 2f
                p.color = Color.parseColor("#F7CB6A")
                canvas.drawLine(90f, 162f, 200f, 116f, p)

                // Tactical yellow-orange crosshair reticle upper-right
                val rx = 196f
                val ry = 88f
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.5f
                p.color = Color.parseColor("#F7BE38")
                canvas.drawCircle(rx, ry, 18f, p)
                canvas.drawLine(rx - 26f, ry, rx - 10f, ry, p)
                canvas.drawLine(rx + 10f, ry, rx + 26f, ry, p)
                canvas.drawLine(rx, ry - 26f, rx, ry - 10f, p)
                canvas.drawLine(rx, ry + 10f, rx, ry + 26f, p)
                p.style = Paint.Style.FILL
                p.color = Color.parseColor("#FF5733")
                canvas.drawCircle(rx, ry, 3f, p)

                // Masking-tape corner strips so poster looks pasted onto stucco wall
                p.color = Color.argb(190, 224, 214, 188)
                canvas.save(); canvas.rotate(-42f, 22f, 22f); canvas.drawRect(4f, 15f, 42f, 29f, p); canvas.restore()
                canvas.save(); canvas.rotate(42f, 234f, 22f); canvas.drawRect(214f, 15f, 252f, 29f, p); canvas.restore()

                // Bold CS 1.6 typography
                p.textAlign = Paint.Align.CENTER
                p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                p.color = Color.parseColor("#F2A829")
                p.textSize = 11f
                canvas.drawText("STRIKE 1.0 · SPECIAL EDITION", 128f, 38f, p)

                p.color = Color.parseColor("#0D1217")
                p.textSize = 23f
                canvas.drawText("COUNTER-STRIKE", 129f, 64f, p)
                p.color = Color.parseColor("#F5F1E6")
                canvas.drawText("COUNTER-STRIKE", 128f, 63f, p)

                p.color = Color.parseColor("#E39D25")
                canvas.drawRoundRect(RectF(42f, 198f, 214f, 220f), 4f, 4f, p)
                p.color = Color.parseColor("#181E24")
                p.textSize = 14f
                canvas.drawText("1.6 CLASSIC", 128f, 214f, p)

                p.color = Color.parseColor("#D8DEE6")
                p.textSize = 9.5f
                canvas.drawText("CT vs T · TACTICAL SHOOTER", 128f, 234f, p)
                addPixelNoise(canvas, paint, size, 2, 1100, 9, rnd)
            }

            // 19: Market CS 1.6 Poster B — "CS_ITALY / HOSTAGE RESCUE"
            19 -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                canvas.drawColor(Color.parseColor("#CBBFA9"))
                p.color = Color.parseColor("#1E252D")
                canvas.drawRect(8f, 8f, 248f, 248f, p)
                p.color = Color.parseColor("#D96E32")
                canvas.drawRect(13f, 13f, 243f, 243f, p)

                // Crisp Mediterranean twilight-blue to warm dusty-terracotta horizon
                p.shader = LinearGradient(
                    0f, 17f, 0f, 185f,
                    intArrayOf(Color.parseColor("#1C2F4A"), Color.parseColor("#3B5E82"), Color.parseColor("#D49B6A")),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(17f, 17f, 239f, 185f, p)
                p.shader = null

                // Stylized Italian village archway & terracotta roofline silhouette
                p.color = Color.parseColor("#2A211B")
                canvas.drawRect(17f, 142f, 239f, 239f, p)
                canvas.drawRect(30f, 114f, 88f, 148f, p)
                canvas.drawRect(166f, 102f, 224f, 148f, p)
                canvas.drawOval(RectF(108f, 128f, 148f, 186f), p)
                // Terracotta roof triangle on left building
                p.color = Color.parseColor("#B54B32")
                val leftRoof = Path().apply {
                    moveTo(24f, 115f); lineTo(59f, 94f); lineTo(94f, 115f); close()
                }
                canvas.drawPath(leftRoof, p)
                val rightRoof = Path().apply {
                    moveTo(160f, 103f); lineTo(195f, 82f); lineTo(230f, 103f); close()
                }
                canvas.drawPath(rightRoof, p)

                // Large central CS sniper target emblem & orange ring
                p.shader = RadialGradient(
                    128f, 116f, 48f,
                    intArrayOf(Color.argb(180, 238, 124, 52), Color.argb(0, 238, 124, 52)),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawCircle(128f, 116f, 48f, p)
                p.shader = null

                p.style = Paint.Style.STROKE
                p.strokeWidth = 4.5f
                p.color = Color.parseColor("#F2B84B")
                canvas.drawCircle(128f, 116f, 38f, p)
                p.strokeWidth = 2.5f
                p.color = Color.parseColor("#FFFFFF")
                canvas.drawLine(78f, 116f, 106f, 116f, p)
                canvas.drawLine(150f, 116f, 178f, 116f, p)
                canvas.drawLine(128f, 66f, 128f, 94f, p)
                canvas.drawLine(128f, 138f, 128f, 166f, p)
                // Stylized crossed rifle silhouette inside ring
                p.strokeWidth = 5f
                p.color = Color.parseColor("#141920")
                canvas.drawLine(104f, 138f, 152f, 94f, p)
                canvas.drawLine(104f, 94f, 152f, 138f, p)
                p.strokeWidth = 2f
                p.color = Color.parseColor("#FFE094")
                canvas.drawLine(105f, 137f, 151f, 95f, p)
                canvas.drawLine(105f, 95f, 151f, 137f, p)
                p.style = Paint.Style.FILL
                p.color = Color.parseColor("#E3432D")
                canvas.drawCircle(128f, 116f, 5f, p)

                // Diagonal corner tape strips
                p.color = Color.argb(190, 224, 214, 188)
                canvas.save(); canvas.rotate(-42f, 22f, 22f); canvas.drawRect(4f, 15f, 42f, 29f, p); canvas.restore()
                canvas.save(); canvas.rotate(42f, 234f, 22f); canvas.drawRect(214f, 15f, 252f, 29f, p); canvas.restore()

                // Bold CS_ITALY typography
                p.textAlign = Paint.Align.CENTER
                p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                p.color = Color.parseColor("#F5C36A")
                p.textSize = 11f
                canvas.drawText("MAP BRIEFING · MARKET", 128f, 36f, p)

                p.color = Color.parseColor("#0D1218")
                p.textSize = 31f
                canvas.drawText("CS_ITALY", 129f, 68f, p)
                p.color = Color.parseColor("#FFF8E8")
                canvas.drawText("CS_ITALY", 128f, 67f, p)

                p.color = Color.parseColor("#D96E32")
                canvas.drawRoundRect(RectF(36f, 192f, 220f, 216f), 4f, 4f, p)
                p.color = Color.parseColor("#FFF8EE")
                p.textSize = 13.5f
                canvas.drawText("HOSTAGE RESCUE", 128f, 209f, p)

                p.color = Color.parseColor("#E6D3B3")
                p.textSize = 9.5f
                canvas.drawText("COUNTER-STRIKE · PLAY NOW", 128f, 232f, p)
                addPixelNoise(canvas, paint, size, 2, 1100, 9, rnd)
            }

            // 20: Classic Italian Arched Closed Double Oak Street Door
            20 -> {
                val ap = Paint(Paint.ANTI_ALIAS_FLAG)
                // Weathered stone surround backdrop (matches rough wainscot edge)
                canvas.drawColor(Color.parseColor("#6B6357"))
                // Carved pale limestone outer frame & semicircular arch voussoir ring
                ap.color = Color.parseColor("#BFB5A2")
                canvas.drawRect(14f, 68f, 242f, 244f, ap)
                canvas.drawArc(RectF(14f, 8f, 242f, 164f), 180f, 180f, true, ap)
                // Voussoir stone joints & keystone highlight
                ap.color = Color.parseColor("#544B3F")
                ap.style = Paint.Style.STROKE
                ap.strokeWidth = 2f
                for (i in 0..8) {
                    val ang = Math.toRadians(180.0 + i * 22.5)
                    val cx = 128f
                    val cy = 86f
                    canvas.drawLine(
                        cx + (kotlin.math.cos(ang) * 86.0).toFloat(),
                        cy + (kotlin.math.sin(ang) * 56.0).toFloat(),
                        cx + (kotlin.math.cos(ang) * 114.0).toFloat(),
                        cy + (kotlin.math.sin(ang) * 78.0).toFloat(),
                        ap
                    )
                }
                ap.style = Paint.Style.FILL
                ap.color = Color.parseColor("#DCD3C1")
                canvas.drawRect(114f, 6f, 142f, 34f, ap)

                // Dark recessed arched doorway opening
                ap.color = Color.parseColor("#1D1610")
                canvas.drawRect(36f, 76f, 220f, 244f, ap)
                canvas.drawArc(RectF(36f, 28f, 220f, 144f), 180f, 180f, true, ap)

                // Arched transom fanlight with dark twilight glass & wrought-iron radial bars
                ap.color = Color.parseColor("#2A3540")
                canvas.drawArc(RectF(44f, 34f, 212f, 134f), 180f, 180f, true, ap)
                ap.color = Color.parseColor("#1E1915")
                ap.style = Paint.Style.STROKE
                ap.strokeWidth = 3f
                for (i in 0..6) {
                    val ang = Math.toRadians(180.0 + i * 30.0)
                    canvas.drawLine(
                        128f, 84f,
                        128f + (kotlin.math.cos(ang) * 84.0).toFloat(),
                        84f + (kotlin.math.sin(ang) * 50.0).toFloat(),
                        ap
                    )
                }
                ap.style = Paint.Style.FILL

                // Heavy horizontal transom beam
                paint.color = Color.parseColor("#3D2717")
                canvas.drawRect(38f, 82f, 218f, 94f, paint)
                paint.color = Color.parseColor("#5C3D25")
                canvas.drawRect(38f, 82f, 218f, 85f, paint)

                // Double walnut-oak door leaves (left 44..126, right 130..212)
                for (dx in intArrayOf(44, 130)) {
                    paint.color = Color.parseColor("#52341D")
                    canvas.drawRect(dx.toFloat(), 94f, (dx + 82).toFloat(), 240f, paint)
                    // Vertical wood planks & subtle grain
                    for (px in 0 until 82 step 16) {
                        val tone = if ((px / 16) % 2 == 0) 6 else -6
                        paint.color = rgb(0x56 + tone, 0x37 + tone / 2, 0x20 + tone / 2)
                        canvas.drawRect((dx + px).toFloat(), 94f, (dx + px + 14).toFloat(), 240f, paint)
                        paint.color = Color.parseColor("#2B1A0E")
                        canvas.drawRect((dx + px + 14).toFloat(), 94f, (dx + px + 16).toFloat(), 240f, paint)
                    }
                    // Carved recessed upper & lower decorative panels
                    for (py in intArrayOf(108, 174)) {
                        val ph = if (py == 108) 54f else 52f
                        paint.color = Color.parseColor("#2E1C0F")
                        canvas.drawRect((dx + 12).toFloat(), py.toFloat(), (dx + 70).toFloat(), py + ph, paint)
                        paint.color = Color.parseColor("#6A472B")
                        canvas.drawRect((dx + 16).toFloat(), (py + 4).toFloat(), (dx + 66).toFloat(), py + ph - 4f, paint)
                        paint.color = Color.parseColor("#472C19")
                        canvas.drawRect((dx + 20).toFloat(), (py + 8).toFloat(), (dx + 62).toFloat(), py + ph - 8f, paint)
                    }
                }
                // Center meeting astragal shadow seam
                paint.color = Color.parseColor("#1D120A")
                canvas.drawRect(126f, 94f, 130f, 240f, paint)

                // Forged iron strap hinges
                paint.color = Color.parseColor("#1F1C1A")
                for (hy in floatArrayOf(112f, 210f)) {
                    canvas.drawRect(44f, hy, 78f, hy + 8f, paint)
                    canvas.drawRect(178f, hy, 212f, hy + 8f, paint)
                }
                // Brass ring knockers
                ap.color = Color.parseColor("#C99E46")
                ap.style = Paint.Style.STROKE
                ap.strokeWidth = 3f
                canvas.drawCircle(108f, 166f, 7f, ap)
                canvas.drawCircle(148f, 166f, 7f, ap)
                ap.style = Paint.Style.FILL
                ap.color = Color.parseColor("#F0CE74")
                canvas.drawCircle(108f, 160f, 3f, ap)
                canvas.drawCircle(148f, 160f, 3f, ap)

                // Chunky pale limestone threshold step flush with street curb
                paint.color = Color.parseColor("#D9D0BE")
                canvas.drawRect(10f, 240f, 246f, 250f, paint)
                paint.color = Color.parseColor("#8A8070")
                canvas.drawRect(10f, 250f, 246f, 256f, paint)
                addPixelNoise(canvas, paint, size, 2, 1300, 10, rnd)
            }

            // 21: Classic Rectangular Italian Paneled Wooden Street Door with Transom Light
            21 -> {
                canvas.drawColor(Color.parseColor("#6B6357"))
                // Carved pale limestone jamb pilasters & heavy lintel
                paint.color = Color.parseColor("#CBC1AE")
                canvas.drawRect(18f, 14f, 238f, 242f, paint)
                paint.color = Color.parseColor("#EAE2D1")
                canvas.drawRect(14f, 10f, 242f, 28f, paint)
                paint.color = Color.parseColor("#8D8372")
                canvas.drawRect(18f, 28f, 238f, 35f, paint)

                // Dark recessed frame
                paint.color = Color.parseColor("#241911")
                canvas.drawRect(38f, 35f, 218f, 240f, paint)

                // Upper multi-pane dark glazed transom window + iron muntins
                paint.color = Color.parseColor("#2F3B45")
                canvas.drawRect(46f, 41f, 210f, 80f, paint)
                paint.color = Color.parseColor("#201812")
                canvas.drawRect(98f, 41f, 104f, 80f, paint)
                canvas.drawRect(152f, 41f, 158f, 80f, paint)
                paint.color = Color.parseColor("#442B18")
                canvas.drawRect(38f, 80f, 218f, 92f, paint)

                // Weathered dark mahogany/cedar wooden door slab
                paint.color = Color.parseColor("#5C331E")
                canvas.drawRect(44f, 92f, 212f, 240f, paint)
                for (x in 44 until 212 step 14) {
                    val shift = if ((x / 14) % 2 == 0) 5 else -5
                    paint.color = rgb(0x5E + shift, 0x35 + shift / 2, 0x20 + shift / 2)
                    canvas.drawRect(x.toFloat(), 92f, (x + 12).toFloat(), 240f, paint)
                    paint.color = Color.parseColor("#2E180C")
                    canvas.drawRect((x + 12).toFloat(), 92f, (x + 14).toFloat(), 240f, paint)
                }

                // 6 classic raised/recessed rectangular wooden door panels
                for (px in intArrayOf(56, 136)) {
                    for (py in intArrayOf(104, 150, 194)) {
                        val ph = if (py == 194) 36f else 34f
                        paint.color = Color.parseColor("#2C170B")
                        canvas.drawRect(px.toFloat(), py.toFloat(), (px + 64).toFloat(), py + ph, paint)
                        paint.color = Color.parseColor("#754428")
                        canvas.drawRect((px + 4).toFloat(), (py + 4).toFloat(), (px + 60).toFloat(), py + ph - 4f, paint)
                        paint.color = Color.parseColor("#4A2816")
                        canvas.drawRect((px + 8).toFloat(), (py + 8).toFloat(), (px + 56).toFloat(), py + ph - 8f, paint)
                    }
                }

                // Forged iron studs along outer stiles
                paint.color = Color.parseColor("#1D1916")
                for (sy in intArrayOf(100, 144, 188, 232)) {
                    canvas.drawRect(47f, sy.toFloat(), 51f, (sy + 4).toFloat(), paint)
                    canvas.drawRect(205f, sy.toFloat(), 209f, (sy + 4).toFloat(), paint)
                }

                // Brass handle plate & doorknob
                paint.color = Color.parseColor("#C79B42")
                canvas.drawRect(190f, 158f, 200f, 188f, paint)
                paint.color = Color.parseColor("#F0CF78")
                canvas.drawRect(192f, 166f, 198f, 172f, paint)
                paint.color = Color.parseColor("#291E10")
                canvas.drawRect(194f, 178f, 196f, 183f, paint)

                // Pale limestone threshold step flush with street curb
                paint.color = Color.parseColor("#DDD4C2")
                canvas.drawRect(10f, 240f, 246f, 250f, paint)
                paint.color = Color.parseColor("#8A8070")
                canvas.drawRect(10f, 250f, 246f, 256f, paint)
                addPixelNoise(canvas, paint, size, 2, 1300, 10, rnd)
            }

            else -> {
                canvas.drawColor(Color.parseColor("#F0E8D8"))
            }
        }
        return bmp
    }

    private fun addPixelNoise(
        canvas: Canvas,
        paint: Paint,
        size: Int,
        pixelSize: Int,
        count: Int,
        amplitude: Int,
        rnd: Random
    ) {
        for (i in 0 until count) {
            val px = (rnd.nextInt(size / pixelSize) * pixelSize).toFloat()
            val py = (rnd.nextInt(size / pixelSize) * pixelSize).toFloat()
            val dark = rnd.nextBoolean()
            val alpha = 18 + rnd.nextInt(amplitude * 2)
            paint.color = if (dark) Color.argb(alpha, 18, 16, 14) else Color.argb(alpha, 245, 242, 236)
            canvas.drawRect(px, py, px + pixelSize, py + pixelSize, paint)
        }
    }

    private fun rgb(r: Int, g: Int, b: Int): Int {
        return Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    }
}
