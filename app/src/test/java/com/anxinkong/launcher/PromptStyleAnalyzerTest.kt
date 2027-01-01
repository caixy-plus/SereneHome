package com.anxinkong.launcher

import com.anxinkong.launcher.data.model.WallpaperStyle
import com.anxinkong.launcher.domain.PromptStyleAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptStyleAnalyzerTest {

    @Test
    fun detectsAllSixStylesAcrossChineseAndEnglish() {
        assertEquals(WallpaperStyle.AURORA_RIBBON, PromptStyleAnalyzer.analyze("极光丝带暗夜").style)
        assertEquals(WallpaperStyle.AURORA_RIBBON, PromptStyleAnalyzer.analyze("northern aurora ribbon").style)
        assertEquals(WallpaperStyle.ALPINE_MIST, PromptStyleAnalyzer.analyze("清晨雾蓝色雪山日出").style)
        assertEquals(WallpaperStyle.LIQUID_GLASS, PromptStyleAnalyzer.analyze("liquid glass prism").style)
        assertEquals(WallpaperStyle.COSMIC_NEBULA, PromptStyleAnalyzer.analyze("深空银河星云").style)
        assertEquals(WallpaperStyle.ZEN_INK, PromptStyleAnalyzer.analyze("东方水墨留白").style)
        assertEquals(WallpaperStyle.FLUID_MESH, PromptStyleAnalyzer.analyze("柔和莫奈渐变").style)
    }

    @Test
    fun detectsMoodAndProducesDeterministicSeed() {
        val bright = PromptStyleAnalyzer.analyze("清晨阳光薄荷森林")
        assertFalse(bright.isDarkMood)
        assertEquals(5, bright.paletteArgb.size)

        val dark = PromptStyleAnalyzer.analyze("OLED dark midnight ocean")
        assertTrue(dark.isDarkMood)
        assertEquals(5, dark.paletteArgb.size)

        val s1 = PromptStyleAnalyzer.analyze("落日琥珀晚霞")
        val s2 = PromptStyleAnalyzer.analyze("落日琥珀晚霞")
        assertEquals(s1.seed, s2.seed)
    }

    @Test
    fun emptyPromptFallsBackGracefully() {
        val spec = PromptStyleAnalyzer.analyze("   ")
        assertEquals(WallpaperStyle.FLUID_MESH, spec.style)
        assertTrue(spec.prompt.isNotBlank())
        assertTrue(spec.paletteArgb.isNotEmpty())
    }
}
