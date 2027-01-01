package com.anxinkong.launcher.data.model

enum class WallpaperStyle(val label: String, val subtitle: String) {
    FLUID_MESH("灵动流体", "ColorOS 柔雾渐变光斑"),
    ALPINE_MIST("晨雾山岚", "Pixel 极简层峦剪影"),
    AURORA_RIBBON("极光丝带", "OLED 暗夜柔光弧带"),
    LIQUID_GLASS("液态玻璃", "折射棱镜与磨砂光影"),
    COSMIC_NEBULA("星云深空", "低饱和深邃微粒星海"),
    ZEN_INK("东方墨韵", "留白水墨晕染意境")
}

enum class WallpaperEngineType(val label: String) {
    LOCAL_PROCEDURAL("本地智能引擎"),
    CLOUD_GEMINI_IMAGEN("Gemini Imagen"),
    CLOUD_OPENAI_COMPAT("OpenAI 兼容接口")
}

enum class WallpaperTarget(val label: String) {
    HOME("仅主屏幕"),
    LOCK("仅锁屏"),
    BOTH("主屏与锁屏")
}

data class CloudAiConfig(
    val engineType: WallpaperEngineType = WallpaperEngineType.LOCAL_PROCEDURAL,
    val apiBaseUrl: String = "https://api.openai.com/v1",
    val modelName: String = "imagen-3.0-generate-002",
    val apiKey: String = ""
)

data class WallpaperPromptSpec(
    val prompt: String,
    val style: WallpaperStyle,
    val paletteArgb: List<Int>,
    val isDarkMood: Boolean,
    val accentGlowStrength: Float,
    val grainStrength: Float,
    val seed: Long
)
