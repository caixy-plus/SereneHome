package com.anxinkong.launcher.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.anxinkong.launcher.data.model.WallpaperPromptSpec
import com.anxinkong.launcher.data.model.WallpaperStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates crisp, OLED-friendly Material-You / ColorOS style wallpapers completely on-device.
 * Default size 1080x2400 matches Pixel 8 Pro's tall aspect ratio cleanly.
 */
object ProceduralWallpaperGenerator {

    fun generate(
        spec: WallpaperPromptSpec,
        width: Int = 1080,
        height: Int = 2400
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val random = Random(spec.seed)
        val colors = spec.paletteArgb.ifEmpty {
            listOf(0xFF0E1B2E.toInt(), 0xFF1D4068.toInt(), 0xFF4785B8.toInt(), 0xFF8FD0F5.toInt(), 0xFFEAF7FF.toInt())
        }

        when (spec.style) {
            WallpaperStyle.FLUID_MESH -> drawFluidMesh(canvas, width, height, colors, random, spec)
            WallpaperStyle.ALPINE_MIST -> drawAlpineMist(canvas, width, height, colors, random)
            WallpaperStyle.AURORA_RIBBON -> drawAuroraRibbon(canvas, width, height, colors, random)
            WallpaperStyle.LIQUID_GLASS -> drawLiquidGlass(canvas, width, height, colors, random)
            WallpaperStyle.COSMIC_NEBULA -> drawCosmicNebula(canvas, width, height, colors, random)
            WallpaperStyle.ZEN_INK -> drawZenInk(canvas, width, height, colors, random)
        }

        applyMicroGrain(bitmap, spec.grainStrength, random)
        return bitmap
    }

    private fun drawFluidMesh(
        canvas: Canvas,
        w: Int,
        h: Int,
        colors: List<Int>,
        random: Random,
        spec: WallpaperPromptSpec
    ) {
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(colors[0], colors.getOrElse(1) { colors[0] }, colors.getOrElse(2) { colors[0] }),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), basePaint)

        val blobCount = 7
        val alphaBoost = if (spec.isDarkMood) 150 else 185
        for (i in 0 until blobCount) {
            val cx = w * (0.12f + random.nextFloat() * 0.78f)
            val cy = h * (0.1f + random.nextFloat() * 0.82f)
            val radius = w * (0.55f + random.nextFloat() * 0.65f)
            val tint = colors[(i + 1) % colors.size]
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(withAlpha(tint, alphaBoost), withAlpha(tint, 0)),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, radius, paint)
        }

        // Subtle sweeping silk arc
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.24f
            strokeCap = Paint.Cap.ROUND
            color = withAlpha(colors.last(), if (spec.isDarkMood) 42 else 82)
        }
        val path = Path().apply {
            moveTo(-w * 0.15f, h * 0.62f)
            cubicTo(w * 0.2f, h * 0.36f, w * 0.75f, h * 0.74f, w * 1.15f, h * 0.32f)
        }
        canvas.drawPath(path, ribbonPaint)
    }

    private fun drawAlpineMist(canvas: Canvas, w: Int, h: Int, colors: List<Int>, random: Random) {
        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(colors[0], colors.getOrElse(1) { colors[0] }, colors.getOrElse(2) { colors[0] }),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)

        // Soft glowing sun/moon disc
        val sunX = w * (0.28f + random.nextFloat() * 0.44f)
        val sunY = h * (0.24f + random.nextFloat() * 0.12f)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sunX, sunY, w * 0.55f,
                intArrayOf(withAlpha(colors.last(), 175), withAlpha(colors.last(), 35), Color.TRANSPARENT),
                floatArrayOf(0f, 0.4f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(sunX, sunY, w * 0.55f, glowPaint)

        val sunCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(0xFFFFFFFF.toInt(), 210)
        }
        canvas.drawCircle(sunX, sunY, w * 0.085f, sunCore)

        // Layered mountain ridges with mist fade between layers
        val ridgeCount = 5
        for (layer in 0 until ridgeCount) {
            val baseY = h * (0.43f + layer * 0.105f)
            val amp = h * (0.045f + (ridgeCount - layer) * 0.01f)
            val phase = random.nextFloat() * 6.28f
            val freq = 1.6f + layer * 0.35f
            val path = Path().apply {
                moveTo(0f, h.toFloat())
                lineTo(0f, baseY)
                val steps = 48
                for (s in 0..steps) {
                    val t = s.toFloat() / steps
                    val x = t * w
                    val y = baseY -
                        (sin(t * freq * PI.toFloat() + phase) * amp * 0.65f) -
                        (sin(t * freq * 2.1f * PI.toFloat() + phase * 1.7f) * amp * 0.25f) -
                        (cos(t * 5.2f + layer) * amp * 0.12f)
                    lineTo(x, y)
                }
                lineTo(w.toFloat(), h.toFloat())
                close()
            }
            val colorIdx = (layer).coerceIn(0, colors.lastIndex)
            val ridgeTop = lerpColor(colors[colorIdx], colors.last(), 0.22f * (ridgeCount - layer) / ridgeCount)
            val ridgeBottom = lerpColor(colors[colors.lastIndex - (layer % 2)], colors[0], 0.55f)
            val ridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, baseY - amp, 0f, h.toFloat(),
                    intArrayOf(withAlpha(ridgeTop, 240), withAlpha(ridgeBottom, 255)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(path, ridgePaint)

            // Subtle valley mist band
            val mistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, baseY - h * 0.04f, 0f, baseY + h * 0.08f,
                    intArrayOf(Color.TRANSPARENT, withAlpha(colors.last(), 36), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, baseY - h * 0.04f, w.toFloat(), baseY + h * 0.08f, mistPaint)
        }
    }

    private fun drawAuroraRibbon(canvas: Canvas, w: Int, h: Int, colors: List<Int>, random: Random) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w * 0.3f, h.toFloat(),
                intArrayOf(colors[0], lerpColor(colors[0], colors[1], 0.8f), colors[0]),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // Subtle star dust
        drawStars(canvas, w, h, 90, random, maxAlpha = 150)

        // Flowing luminous ribbons
        for (i in 0 until 6) {
            val yCenter = h * (0.2f + i * 0.11f)
            val strokeColor = colors[(i + 2) % colors.size]
            val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * (0.22f - i * 0.015f).coerceAtLeast(w * 0.08f)
                strokeCap = Paint.Cap.ROUND
                color = withAlpha(strokeColor, 46)
            }
            val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.045f
                strokeCap = Paint.Cap.ROUND
                color = withAlpha(lerpColor(strokeColor, Color.WHITE, 0.35f), 85)
            }
            val phase = random.nextFloat() * 3.14f
            val path = Path().apply {
                moveTo(-w * 0.18f, yCenter + sin(phase) * h * 0.08f)
                cubicTo(
                    w * 0.25f, yCenter - h * 0.14f + cos(phase) * h * 0.06f,
                    w * 0.72f, yCenter + h * 0.15f,
                    w * 1.18f, yCenter - h * 0.05f
                )
            }
            canvas.drawPath(path, outer)
            canvas.drawPath(path, inner)
        }
    }

    private fun drawLiquidGlass(canvas: Canvas, w: Int, h: Int, colors: List<Int>, random: Random) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(colors[0], colors.getOrElse(1) { colors[0] }, colors.getOrElse(2) { colors[0] }),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // Ambient refraction glow behind glass panels
        val ambient = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.42f, w * 0.9f,
                intArrayOf(withAlpha(colors.getOrElse(3) { colors.last() }, 165), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.5f, h * 0.42f, w * 0.9f, ambient)

        // Frosted prism panes
        repeat(6) { idx ->
            val cx = w * (0.18f + random.nextFloat() * 0.64f)
            val cy = h * (0.16f + random.nextFloat() * 0.68f)
            val halfW = w * (0.28f + random.nextFloat() * 0.25f)
            val halfH = h * (0.16f + random.nextFloat() * 0.18f)
            val skew = (random.nextFloat() - 0.5f) * w * 0.22f

            val path = Path().apply {
                moveTo(cx - halfW + skew, cy - halfH)
                lineTo(cx + halfW, cy - halfH * 0.8f)
                lineTo(cx + halfW - skew, cy + halfH)
                lineTo(cx - halfW, cy + halfH * 0.85f)
                close()
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cx - halfW, cy - halfH, cx + halfW, cy + halfH,
                    intArrayOf(
                        withAlpha(colors.last(), 42 + idx * 5),
                        withAlpha(colors[(idx + 2) % colors.size], 28),
                        withAlpha(colors.last(), 18)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = withAlpha(Color.WHITE, 92)
            }
            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, edgePaint)
        }
    }

    private fun drawCosmicNebula(canvas: Canvas, w: Int, h: Int, colors: List<Int>, random: Random) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(colors[0], lerpColor(colors[0], colors[1], 0.65f), colors[0]),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        for (i in 0 until 6) {
            val cx = w * (0.15f + random.nextFloat() * 0.7f)
            val cy = h * (0.18f + random.nextFloat() * 0.64f)
            val r = w * (0.45f + random.nextFloat() * 0.5f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r,
                    intArrayOf(withAlpha(colors[(i + 2) % colors.size], 115), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, r, paint)
        }

        drawStars(canvas, w, h, 240, random, maxAlpha = 235)
    }

    private fun drawZenInk(canvas: Canvas, w: Int, h: Int, colors: List<Int>, random: Random) {
        val paper = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(colors[0], colors.getOrElse(1) { colors[0] }),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paper)

        // Subtle ink wash circles (enso inspiration)
        val cx = w * (0.45f + (random.nextFloat() - 0.5f) * 0.14f)
        val cy = h * 0.36f
        val r = w * 0.28f
        val ensoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.045f
            strokeCap = Paint.Cap.ROUND
            color = withAlpha(colors.last(), 64)
        }
        canvas.drawArc(cx - r, cy - r, cx + r, cy + r, -40f, 290f, false, ensoPaint)

        // Soft distant ink mountain washes
        for (layer in 0 until 4) {
            val baseY = h * (0.58f + layer * 0.095f)
            val amp = h * (0.06f - layer * 0.008f)
            val path = Path().apply {
                moveTo(0f, h.toFloat())
                lineTo(0f, baseY)
                for (s in 0..40) {
                    val t = s / 40f
                    val y = baseY - sin(t * PI.toFloat() * (1.2f + layer * 0.4f) + layer) * amp -
                        cos(t * 7f + layer * 2f) * amp * 0.25f
                    lineTo(t * w, y)
                }
                lineTo(w.toFloat(), h.toFloat())
                close()
            }
            val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, baseY - amp, 0f, baseY + h * 0.22f,
                    intArrayOf(
                        withAlpha(colors[(layer + 2) % colors.size], 95 + layer * 28),
                        withAlpha(colors[0], 0)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(path, washPaint)
        }
    }

    private fun drawStars(
        canvas: Canvas,
        w: Int,
        h: Int,
        count: Int,
        random: Random,
        maxAlpha: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(count) {
            val x = random.nextFloat() * w
            val y = random.nextFloat() * h * 0.85f
            val r = 0.9f + random.nextFloat() * 2.4f
            paint.color = Color.argb(40 + random.nextInt((maxAlpha - 40).coerceAtLeast(1)), 235, 244, 255)
            canvas.drawCircle(x, y, r, paint)
        }
    }

    private fun applyMicroGrain(bitmap: Bitmap, strength: Float, random: Random) {
        if (strength <= 0f) return
        val w = bitmap.width
        val h = bitmap.height
        val step = 2
        val maxDelta = (strength * 255f).toInt().coerceIn(2, 18)
        val row = IntArray(w)
        for (y in 0 until h step step) {
            bitmap.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w step step) {
                val c = row[x]
                val d = random.nextInt(-maxDelta, maxDelta + 1)
                val r = (Color.red(c) + d).coerceIn(0, 255)
                val g = (Color.green(c) + d).coerceIn(0, 255)
                val b = (Color.blue(c) + d).coerceIn(0, 255)
                row[x] = Color.argb(255, r, g, b)
            }
            bitmap.setPixels(row, 0, w, 0, y, w, 1)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun lerpColor(start: Int, end: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val r = (Color.red(start) + (Color.red(end) - Color.red(start)) * f).toInt()
        val g = (Color.green(start) + (Color.green(end) - Color.green(start)) * f).toInt()
        val b = (Color.blue(start) + (Color.blue(end) - Color.blue(start)) * f).toInt()
        return Color.argb(255, r, g, b)
    }
}
