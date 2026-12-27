package com.weatheraqi.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.core.content.ContextCompat
import com.weatheraqi.app.data.model.WeatherConditionKind
import com.weatheraqi.app.data.model.WidgetScrimDensity
import com.weatheraqi.app.ui.components.aqiSpectrumFraction
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object WidgetGraphics {

    private const val DEFAULT_WALLPAPER_TINT = 0xFF524A44.toInt()

    /**
     * Reads the phone's Material You wallpaper dynamic palette on Android 12+ (API 31+) with zero permissions.
     * Falls back to a warm muted neutral charcoal on older Android versions.
     */
    fun extractWallpaperThemeColor(context: Context): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return runCatching {
                val neutral = ContextCompat.getColor(context, android.R.color.system_neutral2_700)
                val accent = ContextCompat.getColor(context, android.R.color.system_accent2_700)
                blendColor(neutral, accent, 0.30f)
            }.getOrDefault(DEFAULT_WALLPAPER_TINT)
        }
        return DEFAULT_WALLPAPER_TINT
    }

    private fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t).toInt()
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t).toInt()
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t).toInt()
        return Color.rgb(r, g, b)
    }

    /**
     * Style 1: Recognizable atmospheric weather scene + Material You wallpaper-harmonized dark frosted scrim
     * at user-selected density (LIGHT / MEDIUM / DEEP).
     */
    fun createWeatherScenicBitmap(
        kind: WeatherConditionKind,
        isNight: Boolean,
        wallpaperTintArgb: Int,
        scrimDensity: WidgetScrimDensity,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val minDim = min(w, h)
        val useNightSky = isNight && kind != WeatherConditionKind.RAIN && kind != WeatherConditionKind.THUNDER

        // 1. Base sky gently harmonized (36%) with phone wallpaper theme color so it never clashes
        val rawSky = when {
            kind == WeatherConditionKind.RAIN -> intArrayOf(0xFF22344C.toInt(), 0xFF344A66.toInt(), 0xFF4A627E.toInt())
            kind == WeatherConditionKind.THUNDER -> intArrayOf(0xFF1A243F.toInt(), 0xFF2B385C.toInt(), 0xFF3E4B70.toInt())
            useNightSky -> intArrayOf(0xFF10162E.toInt(), 0xFF1C2648.toInt(), 0xFF2C385E.toInt())
            kind == WeatherConditionKind.CLEAR -> intArrayOf(0xFF307ACE.toInt(), 0xFF62A6E8.toInt(), 0xFFACD0F0.toInt())
            kind == WeatherConditionKind.PARTLY_CLOUDY -> intArrayOf(0xFF56769E.toInt(), 0xFF829EBE.toInt(), 0xFFBAC8DA.toInt())
            kind == WeatherConditionKind.CLOUDY -> intArrayOf(0xFF647A94.toInt(), 0xFF8FA2B8.toInt(), 0xFFC2CEDB.toInt())
            kind == WeatherConditionKind.FOG -> intArrayOf(0xFF7D8FA2.toInt(), 0xFFA2B2C2.toInt(), 0xFFCBD5DF.toInt())
            else -> intArrayOf(0xFF6080A6.toInt(), 0xFF94B0CE.toInt(), 0xFFCEDCEC.toInt()) // SNOW
        }
        val harmonizedSky = IntArray(rawSky.size) { i -> blendColor(rawSky[i], wallpaperTintArgb, 0.36f) }
        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h, harmonizedSky, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, skyPaint)

        fun drawSoftRadial(cx: Float, cy: Float, radius: Float, centerArgb: Int) {
            if (radius <= 1f) return
            val transparent = Color.argb(0, Color.red(centerArgb), Color.green(centerArgb), Color.blue(centerArgb))
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(cx, cy, radius, intArrayOf(centerArgb, transparent), null, Shader.TileMode.CLAMP)
            }
            canvas.drawCircle(cx, cy, radius, p)
        }

        fun drawSculptedCloud(cx: Float, cy: Float, scale: Float, bodyAlpha: Int, shadowAlpha: Int) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(shadowAlpha, 148, 166, 190)
            }
            canvas.drawOval(
                RectF(cx - 38f * scale, cy + 2f * scale, cx + 38f * scale, cy + 22f * scale),
                shadowPaint
            )
            val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(bodyAlpha, 248, 252, 255)
            }
            canvas.drawOval(RectF(cx - 22f * scale, cy - 22f * scale, cx + 16f * scale, cy + 14f * scale), cloudPaint)
            canvas.drawOval(RectF(cx - 38f * scale, cy - 8f * scale, cx - 4f * scale, cy + 18f * scale), cloudPaint)
            canvas.drawOval(RectF(cx + 4f * scale, cy - 10f * scale, cx + 38f * scale, cy + 18f * scale), cloudPaint)
            canvas.drawRoundRect(
                RectF(cx - 34f * scale, cy - 2f * scale, cx + 34f * scale, cy + 18f * scale),
                10f * scale,
                10f * scale,
                cloudPaint
            )
        }

        val rng = Random(kind.ordinal * 37 + if (isNight) 13 else 5)
        val cloudUnit = minDim / 120f

        // 2. Crisp, recognizable weather artwork
        when {
            useNightSky -> {
                val mx = w * 0.78f
                val my = h * 0.26f
                drawSoftRadial(mx, my, minDim * 0.42f, Color.argb(105, 210, 224, 255))

                // Crisp crescent moon via offscreen layer
                val mr = minDim * 0.125f
                val moonLayer = canvas.saveLayer(mx - mr * 2f, my - mr * 2f, mx + mr * 2f, my + mr * 2f, null)
                val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(242, 246, 242, 218)
                }
                canvas.drawCircle(mx, my, mr, moonPaint)
                val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                }
                canvas.drawCircle(mx + mr * 0.48f, my - mr * 0.30f, mr * 0.88f, cutPaint)
                canvas.restoreToCount(moonLayer)

                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                val starCount = if (w > h * 1.3f) 26 else 13
                repeat(starCount) {
                    val sx = w * (0.06f + rng.nextFloat() * 0.88f)
                    val sy = h * (0.06f + rng.nextFloat() * 0.66f)
                    val sr = minDim * (0.006f + rng.nextFloat() * 0.008f)
                    starPaint.color = Color.argb(135 + rng.nextInt(100), 245, 248, 255)
                    canvas.drawCircle(sx, sy, sr, starPaint)
                }
            }

            kind == WeatherConditionKind.CLEAR -> {
                val sx = w * 0.78f
                val sy = h * 0.26f
                drawSoftRadial(sx, sy, minDim * 0.62f, Color.argb(135, 255, 224, 132))
                drawSoftRadial(sx, sy, minDim * 0.34f, Color.argb(190, 255, 230, 146))

                // 12 subtle golden sunbeams
                val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(128, 255, 234, 156)
                    strokeWidth = (minDim * 0.014f).coerceAtLeast(2.2f)
                    strokeCap = Paint.Cap.ROUND
                }
                val r0 = minDim * 0.16f
                val r1 = minDim * 0.30f
                for (deg in 0 until 360 step 30) {
                    val rad = deg * PI / 180.0
                    canvas.drawLine(
                        sx + (cos(rad) * r0).toFloat(),
                        sy + (sin(rad) * r0).toFloat(),
                        sx + (cos(rad) * r1).toFloat(),
                        sy + (sin(rad) * r1).toFloat(),
                        rayPaint
                    )
                }
                val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(238, 255, 218, 92)
                }
                canvas.drawCircle(sx, sy, minDim * 0.13f, sunPaint)
                drawSoftRadial(w * 0.24f, h * 0.80f, minDim * 0.40f, Color.argb(110, 255, 255, 255))
            }

            kind == WeatherConditionKind.PARTLY_CLOUDY -> {
                val sx = w * 0.76f
                val sy = h * 0.24f
                drawSoftRadial(sx, sy, minDim * 0.36f, Color.argb(150, 255, 226, 146))
                val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(220, 255, 216, 108)
                }
                canvas.drawCircle(sx, sy, minDim * 0.11f, sunPaint)
                drawSculptedCloud(w * 0.70f, h * 0.34f, cloudUnit * 0.95f, bodyAlpha = 185, shadowAlpha = 95)
                drawSculptedCloud(w * 0.26f, h * 0.78f, cloudUnit * 1.15f, bodyAlpha = 165, shadowAlpha = 85)
            }

            kind == WeatherConditionKind.CLOUDY || kind == WeatherConditionKind.FOG -> {
                drawSculptedCloud(w * 0.72f, h * 0.28f, cloudUnit * 1.05f, bodyAlpha = 165, shadowAlpha = 85)
                drawSculptedCloud(w * 0.28f, h * 0.76f, cloudUnit * 1.15f, bodyAlpha = 155, shadowAlpha = 80)
                if (kind == WeatherConditionKind.FOG) {
                    val mistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(115, 240, 246, 252)
                        strokeWidth = minDim * 0.045f
                        strokeCap = Paint.Cap.ROUND
                    }
                    canvas.drawLine(w * 0.12f, h * 0.56f, w * 0.88f, h * 0.56f, mistPaint)
                    canvas.drawLine(w * 0.20f, h * 0.72f, w * 0.82f, h * 0.72f, mistPaint)
                }
            }

            kind == WeatherConditionKind.RAIN || kind == WeatherConditionKind.THUNDER -> {
                drawSoftRadial(w * 0.30f, h * 0.18f, minDim * 0.48f, Color.argb(135, 36, 52, 74))
                drawSoftRadial(w * 0.74f, h * 0.22f, minDim * 0.52f, Color.argb(130, 32, 46, 68))
                if (kind == WeatherConditionKind.THUNDER) {
                    drawSoftRadial(w * 0.70f, h * 0.32f, minDim * 0.42f, Color.argb(95, 175, 190, 255))
                }
                val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeWidth = (minDim * 0.011f).coerceAtLeast(1.8f)
                    strokeCap = Paint.Cap.ROUND
                }
                val streakCount = if (w > h * 1.3f) 32 else 18
                repeat(streakCount) {
                    val rx = w * (0.06f + rng.nextFloat() * 0.88f)
                    val ry = h * (0.04f + rng.nextFloat() * 0.86f)
                    val len = minDim * (0.11f + rng.nextFloat() * 0.12f)
                    rainPaint.color = Color.argb(115 + rng.nextInt(85), 205, 232, 255)
                    canvas.drawLine(rx, ry, rx - len * 0.32f, ry + len, rainPaint)
                }
            }

            kind == WeatherConditionKind.SNOW -> {
                drawSoftRadial(w * 0.74f, h * 0.24f, minDim * 0.48f, Color.argb(135, 240, 248, 255))
                val flakePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeWidth = (minDim * 0.010f).coerceAtLeast(1.6f)
                    strokeCap = Paint.Cap.ROUND
                }
                val starFlakeCount = if (w > h * 1.3f) 16 else 9
                repeat(starFlakeCount) {
                    val fx = w * (0.08f + rng.nextFloat() * 0.84f)
                    val fy = h * (0.08f + rng.nextFloat() * 0.84f)
                    val fr = minDim * (0.032f + rng.nextFloat() * 0.025f)
                    flakePaint.color = Color.argb(150 + rng.nextInt(75), 255, 255, 255)
                    for (deg in intArrayOf(0, 60, 120)) {
                        val rad = deg * PI / 180.0
                        val dx = (cos(rad) * fr).toFloat()
                        val dy = (sin(rad) * fr).toFloat()
                        canvas.drawLine(fx - dx, fy - dy, fx + dx, fy + dy, flakePaint)
                    }
                }
                val bokehCount = if (w > h * 1.3f) 10 else 6
                repeat(bokehCount) {
                    drawSoftRadial(
                        rng.nextFloat() * w,
                        rng.nextFloat() * h,
                        minDim * (0.035f + rng.nextFloat() * 0.035f),
                        Color.argb(120, 255, 255, 255)
                    )
                }
            }
        }

        // 3. Wallpaper-harmonized dark glass scrim at user-selected density (LIGHT / MEDIUM / DEEP)
        val baseScrim = blendColor(0xFF16181E.toInt(), wallpaperTintArgb, 0.50f)
        val sr = Color.red(baseScrim)
        val sg = Color.green(baseScrim)
        val sb = Color.blue(baseScrim)
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                h,
                Color.argb(scrimDensity.alphaTop, sr, sg, sb),
                Color.argb(scrimDensity.alphaBottom, sr, sg, sb),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, scrimPaint)

        return bitmap
    }

    fun createSpectrumBarBitmap(
        aqi: Int?,
        knobColorArgb: Long,
        widthPx: Int = 520,
        heightPx: Int = 34
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val barH = heightPx * 0.42f
        val barTop = (heightPx - barH) / 2f
        val padH = heightPx * 0.5f
        val barRect = RectF(padH, barTop, widthPx - padH, barTop + barH)
        val radius = barH / 2f

        val gradient = LinearGradient(
            barRect.left,
            0f,
            barRect.right,
            0f,
            intArrayOf(
                0xFF22C55E.toInt(),
                0xFFFACC15.toInt(),
                0xFFF97316.toInt(),
                0xFFEF4444.toInt(),
                0xFFA855F7.toInt(),
                0xFF881337.toInt()
            ),
            null,
            Shader.TileMode.CLAMP
        )

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = gradient
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(barRect, radius, radius, barPaint)

        if (aqi != null) {
            val fraction = aqiSpectrumFraction(aqi)
            val cx = barRect.left + (barRect.width() * fraction)
            val cy = heightPx / 2f
            val outerR = heightPx * 0.42f
            val innerR = heightPx * 0.27f

            val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = knobColorArgb.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, outerR, whitePaint)
            canvas.drawCircle(cx, cy, innerR, knobPaint)
        }
        return bitmap
    }

    fun createPillBarBitmap(
        accentArgb: Long,
        widthPx: Int = 180,
        heightPx: Int = 14
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb.toInt()
            style = Paint.Style.FILL
        }
        val pad = heightPx * 0.15f
        val rect = RectF(pad, pad, widthPx - pad, heightPx - pad)
        val r = rect.height() / 2f
        canvas.drawRoundRect(rect, r, r, paint)
        return bitmap
    }

    fun createWaveAccentBitmap(
        accentArgb: Long,
        widthPx: Int = 220,
        heightPx: Int = 24
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val path = Path()
        val steps = 36
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = 8f + (widthPx - 16f) * t
            val env = sin(t * PI).toFloat()
            val wave = (sin(t * PI * 3.0) * 0.34 + sin(t * PI * 5.5) * 0.14).toFloat() * env
            val y = heightPx * 0.62f - wave * heightPx
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(path, paint)
        return bitmap
    }
}
