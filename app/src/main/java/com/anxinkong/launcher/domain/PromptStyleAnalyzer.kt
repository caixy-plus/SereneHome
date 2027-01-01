package com.anxinkong.launcher.domain

import com.anxinkong.launcher.data.model.WallpaperPromptSpec
import com.anxinkong.launcher.data.model.WallpaperStyle
import kotlin.math.abs

/**
 * Pure JVM bilingual (CN/EN) prompt analyzer that maps natural language descriptions
 * into cohesive Material-You-friendly palettes and procedural wallpaper styles.
 */
object PromptStyleAnalyzer {

    fun analyze(
        rawPrompt: String,
        explicitStyle: WallpaperStyle? = null,
        seedOverride: Long? = null
    ): WallpaperPromptSpec {
        val prompt = rawPrompt.trim()
        val lower = prompt.lowercase()
        val style = explicitStyle ?: detectStyle(lower)
        val isDark = detectDarkMood(lower, style)
        val palette = selectPalette(lower, style, isDark)
        val seed = seedOverride ?: computeStableSeed(prompt.ifEmpty { style.name }, style)
        val glow = if (isDark) 0.72f else 0.48f
        val grain = if (style == WallpaperStyle.ZEN_INK) 0.09f else 0.045f

        return WallpaperPromptSpec(
            prompt = prompt.ifEmpty { style.label },
            style = style,
            paletteArgb = palette,
            isDarkMood = isDark,
            accentGlowStrength = glow,
            grainStrength = grain,
            seed = seed
        )
    }

    private fun detectStyle(lower: String): WallpaperStyle = when {
        hasAny(lower, "极光", "aurora", "northern", "丝带", "ribbon") -> WallpaperStyle.AURORA_RIBBON
        hasAny(lower, "山", "晨雾", "雾", "峰", "mountain", "alpine", "mist", "valley", "海岛", "日出", "sunrise") -> WallpaperStyle.ALPINE_MIST
        hasAny(lower, "玻璃", "棱镜", "水晶", "透明", "折", "glass", "prism", "liquid", "crystal", "pixel") -> WallpaperStyle.LIQUID_GLASS
        hasAny(lower, "星", "宇宙", "银河", "深空", "月", "nebula", "cosmos", "space", "galaxy", "star", "赛博", "cyber") -> WallpaperStyle.COSMIC_NEBULA
        hasAny(lower, "水墨", "墨", "禅", "东方", "竹", "宣纸", "山水", "ink", "zen", "minimal", "留白") -> WallpaperStyle.ZEN_INK
        else -> WallpaperStyle.FLUID_MESH
    }

    private fun detectDarkMood(lower: String, style: WallpaperStyle): Boolean {
        if (hasAny(lower, "亮", "浅", "晨", "白", "晴", "阳光", "pastel", "light", "bright", "morning", "day")) {
            return false
        }
        if (hasAny(lower, "暗", "夜", "深", "黑", "oled", "极光", "星", "赛博", "dark", "night", "noir", "nebula", "midnight")) {
            return true
        }
        return style == WallpaperStyle.AURORA_RIBBON || style == WallpaperStyle.COSMIC_NEBULA
    }

    private fun selectPalette(lower: String, style: WallpaperStyle, isDark: Boolean): List<Int> {
        return when {
            hasAny(lower, "落日", "日落", "夕阳", "晚霞", "琥珀", "橙", "暖", "sunset", "amber", "peach", "warm") -> {
                if (isDark) listOf(0xFF1D1426.toInt(), 0xFF4C2342.toInt(), 0xFFAA4252.toInt(), 0xFFE88D67.toInt(), 0xFFF7CFA0.toInt())
                else listOf(0xFFFDF0E2.toInt(), 0xFFF8CBA6.toInt(), 0xFFF09D7E.toInt(), 0xFFD9727B.toInt(), 0xFF6B4E71.toInt())
            }
            hasAny(lower, "海", "蓝", "冰", "雪", "天空", "ocean", "sea", "blue", "ice", "azure", "frost") -> {
                if (isDark) listOf(0xFF0A1424.toInt(), 0xFF142D4C.toInt(), 0xFF1F5B82.toInt(), 0xFF4BA3C7.toInt(), 0xFFA6E3F5.toInt())
                else listOf(0xFFEAF5FD.toInt(), 0xFFC5E3F6.toInt(), 0xFF83BEE5.toInt(), 0xFF3E83B8.toInt(), 0xFF1B456B.toInt())
            }
            hasAny(lower, "森", "绿", "薄荷", "翡翠", "竹", "苔", "forest", "green", "sage", "mint", "emerald", "nature") -> {
                if (isDark) listOf(0xFF0B1815.toInt(), 0xFF15322C.toInt(), 0xFF215B4E.toInt(), 0xFF4A9D82.toInt(), 0xFFA4DFC6.toInt())
                else listOf(0xFFEDF6F0.toInt(), 0xFFC8E3D2.toInt(), 0xFF8BC1A4.toInt(), 0xFF4A8C70.toInt(), 0xFF214A3B.toInt())
            }
            hasAny(lower, "紫", "薰衣草", "霓虹", "赛博", "dream", "purple", "violet", "lavender", "cyber", "neon") -> {
                if (isDark) listOf(0xFF0E0B1E.toInt(), 0xFF251A48.toInt(), 0xFF56328A.toInt(), 0xFF9E5FD4.toInt(), 0xFF6CE5FF.toInt())
                else listOf(0xFFF3EEFA.toInt(), 0xFFD9C7F2.toInt(), 0xFFA988DC.toInt(), 0xFF7053B0.toInt(), 0xFF352459.toInt())
            }
            hasAny(lower, "金", "沙", "米", "莫兰迪", "奶油", "gold", "sand", "beige", "champagne") -> {
                if (isDark) listOf(0xFF1A1612.toInt(), 0xFF352C22.toInt(), 0xFF6D573B.toInt(), 0xFFB89763.toInt(), 0xFFE8D5AF.toInt())
                else listOf(0xFFF8F3EA.toInt(), 0xFFECE0CB.toInt(), 0xFFD4BEA0.toInt(), 0xFFA38867.toInt(), 0xFF4B3D2E.toInt())
            }
            else -> defaultPaletteFor(style, isDark)
        }
    }

    private fun defaultPaletteFor(style: WallpaperStyle, isDark: Boolean): List<Int> = when (style) {
        WallpaperStyle.FLUID_MESH -> if (isDark) {
            listOf(0xFF0C1220.toInt(), 0xFF1B2E4E.toInt(), 0xFF315E8F.toInt(), 0xFF5FA8D3.toInt(), 0xFFBDE0FE.toInt())
        } else {
            listOf(0xFFF2F6FC.toInt(), 0xFFD0E3FA.toInt(), 0xFF9EC5F2.toInt(), 0xFF6A9EDB.toInt(), 0xFFDCEEF8.toInt())
        }
        WallpaperStyle.ALPINE_MIST -> if (isDark) {
            listOf(0xFF0F1926.toInt(), 0xFF1F344D.toInt(), 0xFF3A5A78.toInt(), 0xFF6B8EAA.toInt(), 0xFFB4C9DB.toInt())
        } else {
            listOf(0xFFEEF4F8.toInt(), 0xFFCDE0EE.toInt(), 0xFF8EB0C9.toInt(), 0xFF517492.toInt(), 0xFF28425B.toInt())
        }
        WallpaperStyle.AURORA_RIBBON -> listOf(
            0xFF050B14.toInt(), 0xFF0D2838.toInt(), 0xFF147D73.toInt(), 0xFF5CE1B5.toInt(), 0xFF8A7BFF.toInt()
        )
        WallpaperStyle.LIQUID_GLASS -> if (isDark) {
            listOf(0xFF0D111A.toInt(), 0xFF1E2942.toInt(), 0xFF3D5A80.toInt(), 0xFF7FC8F8.toInt(), 0xFFE0FBFC.toInt())
        } else {
            listOf(0xFFF0F4FA.toInt(), 0xFFDCE8F8.toInt(), 0xFFB6D2F5.toInt(), 0xFF7EAEE5.toInt(), 0xFFFFFFFF.toInt())
        }
        WallpaperStyle.COSMIC_NEBULA -> listOf(
            0xFF070812.toInt(), 0xFF19193D.toInt(), 0xFF3E2A6E.toInt(), 0xFF6D7CE8.toInt(), 0xFFE8F1FF.toInt()
        )
        WallpaperStyle.ZEN_INK -> if (isDark) {
            listOf(0xFF141618.toInt(), 0xFF282D32.toInt(), 0xFF4B535A.toInt(), 0xFF889299.toInt(), 0xFFDCE1E3.toInt())
        } else {
            listOf(0xFFF4F2ED.toInt(), 0xFFE1DDD4.toInt(), 0xFFB5B2A8.toInt(), 0xFF6B6E6D.toInt(), 0xFF252829.toInt())
        }
    }

    private fun hasAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }

    private fun computeStableSeed(text: String, style: WallpaperStyle): Long {
        var hash = 1125899906842597L xor style.ordinal.toLong()
        for (ch in text) {
            hash = 31L * hash + ch.code.toLong()
        }
        return abs(hash)
    }

    val INSPIRATION_PROMPTS = listOf(
        "清晨雾蓝色雪山日出，极简通透",
        "深邃 OLED 暗夜极光丝带，薄荷青与紫",
        "ColorOS 灵动流体，柔和蓝白磨砂光斑",
        "东方水墨山水留白，宣纸质感",
        "液态玻璃棱镜折射，Pixel 莫奈蓝调",
        "落日琥珀晚霞，温暖柔雾渐变"
    )
}
