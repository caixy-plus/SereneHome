package com.anxinkong.launcher.data.repo

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.anxinkong.launcher.data.db.WallpaperHistoryDao
import com.anxinkong.launcher.data.db.WallpaperHistoryEntity
import com.anxinkong.launcher.data.model.WallpaperEngineType
import com.anxinkong.launcher.data.model.WallpaperStyle
import com.anxinkong.launcher.data.model.WallpaperTarget
import com.anxinkong.launcher.data.security.PreferencesStore
import com.anxinkong.launcher.data.security.SecurityManager
import com.anxinkong.launcher.domain.PromptStyleAnalyzer
import com.anxinkong.launcher.wallpaper.CloudAiWallpaperClient
import com.anxinkong.launcher.wallpaper.DailyWallpaperWorker
import com.anxinkong.launcher.wallpaper.ProceduralWallpaperGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class GeneratedWallpaper(
    val bitmap: Bitmap,
    val filePath: String,
    val prompt: String,
    val style: WallpaperStyle,
    val engineType: WallpaperEngineType
)

class WallpaperRepository(
    private val context: Context,
    private val historyDao: WallpaperHistoryDao,
    private val preferencesStore: PreferencesStore,
    private val securityManager: SecurityManager,
    private val cloudClient: CloudAiWallpaperClient = CloudAiWallpaperClient()
) {
    private val storageDir: File = File(context.filesDir, "wallpapers").apply { mkdirs() }

    val history: Flow<List<WallpaperHistoryEntity>> = historyDao.observeRecent()

    suspend fun generateWallpaper(
        prompt: String,
        style: WallpaperStyle?,
        engineType: WallpaperEngineType,
        seedOverride: Long? = null
    ): Result<GeneratedWallpaper> = withContext(Dispatchers.IO) {
        val spec = PromptStyleAnalyzer.analyze(prompt, explicitStyle = style, seedOverride = seedOverride)

        val bitmapResult: Result<Bitmap> = when (engineType) {
            WallpaperEngineType.LOCAL_PROCEDURAL -> runCatching {
                ProceduralWallpaperGenerator.generate(spec)
            }
            WallpaperEngineType.CLOUD_GEMINI_IMAGEN,
            WallpaperEngineType.CLOUD_OPENAI_COMPAT -> {
                val config = preferencesStore.getCloudAiConfig(securityManager).copy(engineType = engineType)
                cloudClient.generate(spec.prompt, config)
            }
        }

        bitmapResult.mapCatching { bitmap ->
            val file = File(storageDir, "axk_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            historyDao.insert(
                WallpaperHistoryEntity(
                    prompt = spec.prompt,
                    style = spec.style,
                    engineType = engineType,
                    filePath = file.absolutePath
                )
            )
            GeneratedWallpaper(
                bitmap = bitmap,
                filePath = file.absolutePath,
                prompt = spec.prompt,
                style = spec.style,
                engineType = engineType
            )
        }
    }

    suspend fun applyWallpaper(bitmap: Bitmap, target: WallpaperTarget): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val wm = WallpaperManager.getInstance(context)
                val flags = when (target) {
                    WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                wm.setBitmap(bitmap, null, true, flags)
                Unit
            }
        }

    suspend fun loadBitmapFromFile(filePath: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }.getOrNull()
    }

    suspend fun deleteHistory(item: WallpaperHistoryEntity) = withContext(Dispatchers.IO) {
        historyDao.deleteById(item.id)
        runCatching { File(item.filePath).delete() }
    }

    fun updateAutoWallpaperSchedule(enabled: Boolean, intervalHours: Int = 24) {
        preferencesStore.setAutoWallpaper(enabled, intervalHours)
        val wm = WorkManager.getInstance(context)
        if (enabled) {
            val request = PeriodicWorkRequestBuilder<DailyWallpaperWorker>(
                intervalHours.toLong().coerceAtLeast(1L),
                TimeUnit.HOURS
            ).build()
            wm.enqueueUniquePeriodicWork(
                DailyWallpaperWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            wm.cancelUniqueWork(DailyWallpaperWorker.WORK_NAME)
        }
    }
}
