package com.anxinkong.launcher.data.security

import android.content.Context
import android.content.SharedPreferences
import com.anxinkong.launcher.data.model.CloudAiConfig
import com.anxinkong.launcher.data.model.GridSpec
import com.anxinkong.launcher.data.model.RelockPolicy
import com.anxinkong.launcher.data.model.WallpaperEngineType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LauncherSettings(
    val gridSpec: GridSpec = GridSpec.GRID_4X5,
    val relockPolicy: RelockPolicy = RelockPolicy.ONE_MIN,
    val biometricEnabled: Boolean = true,
    val stealthPinchEnabled: Boolean = true,
    val decoyCalculatorEnabled: Boolean = false,
    val autoWallpaperEnabled: Boolean = false,
    val autoWallpaperIntervalHours: Int = 24,
    val wallpaperEngineType: WallpaperEngineType = WallpaperEngineType.LOCAL_PROCEDURAL,
    val apiBaseUrl: String = "https://api.openai.com/v1",
    val modelName: String = "imagen-3.0-generate-002",
    val hasApiKey: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val hasStealthCodeConfigured: Boolean = false,
    val homeSeeded: Boolean = false
)

class PreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun loadSettings(): LauncherSettings {
        val grid = runCatching {
            GridSpec.valueOf(prefs.getString(KEY_GRID_SPEC, GridSpec.GRID_4X5.name) ?: GridSpec.GRID_4X5.name)
        }.getOrDefault(GridSpec.GRID_4X5)
        val relock = runCatching {
            RelockPolicy.valueOf(prefs.getString(KEY_RELOCK_POLICY, RelockPolicy.ONE_MIN.name) ?: RelockPolicy.ONE_MIN.name)
        }.getOrDefault(RelockPolicy.ONE_MIN)
        val engine = runCatching {
            WallpaperEngineType.valueOf(
                prefs.getString(KEY_WALLPAPER_ENGINE, WallpaperEngineType.LOCAL_PROCEDURAL.name)
                    ?: WallpaperEngineType.LOCAL_PROCEDURAL.name
            )
        }.getOrDefault(WallpaperEngineType.LOCAL_PROCEDURAL)

        return LauncherSettings(
            gridSpec = grid,
            relockPolicy = relock,
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true),
            stealthPinchEnabled = prefs.getBoolean(KEY_STEALTH_PINCH, true),
            decoyCalculatorEnabled = prefs.getBoolean(KEY_DECOY_CALCULATOR, false),
            autoWallpaperEnabled = prefs.getBoolean(KEY_AUTO_WALLPAPER, false),
            autoWallpaperIntervalHours = prefs.getInt(KEY_AUTO_WALLPAPER_HOURS, 24),
            wallpaperEngineType = engine,
            apiBaseUrl = prefs.getString(KEY_API_BASE_URL, "https://api.openai.com/v1") ?: "https://api.openai.com/v1",
            modelName = prefs.getString(KEY_MODEL_NAME, "imagen-3.0-generate-002") ?: "imagen-3.0-generate-002",
            hasApiKey = !prefs.getString(KEY_API_KEY_ENC, null).isNullOrBlank(),
            hasPinConfigured = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank(),
            hasStealthCodeConfigured = !prefs.getString(KEY_STEALTH_HASH, null).isNullOrBlank(),
            homeSeeded = prefs.getBoolean(KEY_HOME_SEEDED, false)
        )
    }

    private fun refresh() {
        _settings.value = loadSettings()
    }

    fun getPinHash(): String? = prefs.getString(KEY_PIN_HASH, null)

    fun setPinHash(hash: String) {
        prefs.edit().putString(KEY_PIN_HASH, hash).apply()
        refresh()
    }

    fun getStealthCodeHash(): String? = prefs.getString(KEY_STEALTH_HASH, null)

    fun setStealthCodeHash(hash: String) {
        prefs.edit().putString(KEY_STEALTH_HASH, hash).apply()
        refresh()
    }

    fun setGridSpec(spec: GridSpec) {
        prefs.edit().putString(KEY_GRID_SPEC, spec.name).apply()
        refresh()
    }

    fun setRelockPolicy(policy: RelockPolicy) {
        prefs.edit().putString(KEY_RELOCK_POLICY, policy.name).apply()
        refresh()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        refresh()
    }

    fun setStealthPinchEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STEALTH_PINCH, enabled).apply()
        refresh()
    }

    fun setDecoyCalculatorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DECOY_CALCULATOR, enabled).apply()
        refresh()
    }

    fun setAutoWallpaper(enabled: Boolean, intervalHours: Int = _settings.value.autoWallpaperIntervalHours) {
        prefs.edit()
            .putBoolean(KEY_AUTO_WALLPAPER, enabled)
            .putInt(KEY_AUTO_WALLPAPER_HOURS, intervalHours)
            .apply()
        refresh()
    }

    fun setHomeSeeded(seeded: Boolean) {
        prefs.edit().putBoolean(KEY_HOME_SEEDED, seeded).apply()
        refresh()
    }

    fun saveCloudAiConfig(config: CloudAiConfig, encryptedApiKey: String) {
        prefs.edit()
            .putString(KEY_WALLPAPER_ENGINE, config.engineType.name)
            .putString(KEY_API_BASE_URL, config.apiBaseUrl.trim())
            .putString(KEY_MODEL_NAME, config.modelName.trim())
            .apply {
                if (encryptedApiKey.isNotEmpty()) {
                    putString(KEY_API_KEY_ENC, encryptedApiKey)
                }
            }
            .apply()
        refresh()
    }

    fun setWallpaperEngine(engine: WallpaperEngineType) {
        prefs.edit().putString(KEY_WALLPAPER_ENGINE, engine.name).apply()
        refresh()
    }

    fun clearCloudApiKey() {
        prefs.edit().remove(KEY_API_KEY_ENC).apply()
        refresh()
    }

    fun getEncryptedApiKey(): String = prefs.getString(KEY_API_KEY_ENC, "") ?: ""

    fun getCloudAiConfig(securityManager: SecurityManager): CloudAiConfig {
        val current = _settings.value
        val decryptedKey = securityManager.decryptString(getEncryptedApiKey())
        return CloudAiConfig(
            engineType = current.wallpaperEngineType,
            apiBaseUrl = current.apiBaseUrl,
            modelName = current.modelName,
            apiKey = decryptedKey
        )
    }

    companion object {
        private const val PREFS_NAME = "anxinkong_prefs"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_STEALTH_HASH = "stealth_code_hash"
        private const val KEY_GRID_SPEC = "grid_spec"
        private const val KEY_RELOCK_POLICY = "relock_policy"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_STEALTH_PINCH = "stealth_pinch_enabled"
        private const val KEY_DECOY_CALCULATOR = "decoy_calculator_enabled"
        private const val KEY_AUTO_WALLPAPER = "auto_wallpaper_enabled"
        private const val KEY_AUTO_WALLPAPER_HOURS = "auto_wallpaper_hours"
        private const val KEY_WALLPAPER_ENGINE = "wallpaper_engine"
        private const val KEY_API_BASE_URL = "api_base_url"
        private const val KEY_MODEL_NAME = "model_name"
        private const val KEY_API_KEY_ENC = "api_key_encrypted"
        private const val KEY_HOME_SEEDED = "home_seeded"
    }
}
