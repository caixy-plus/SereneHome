package com.anxinkong.launcher.wallpaper

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.anxinkong.launcher.AnXinKongApplication
import com.anxinkong.launcher.data.model.WallpaperEngineType
import com.anxinkong.launcher.data.model.WallpaperTarget
import java.time.LocalTime

class DailyWallpaperWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AnXinKongApplication ?: return Result.failure()
        val hour = LocalTime.now().hour
        val prompt = when (hour) {
            in 5..9 -> "清晨雾蓝色雪山日出，极简通透"
            in 10..16 -> "液态玻璃棱镜折射，Pixel 莫奈浅蓝"
            in 17..19 -> "落日琥珀晚霞，温暖柔雾渐变"
            else -> "深邃 OLED 暗夜极光丝带，薄荷青与紫"
        }
        val generated = app.container.wallpaperRepository.generateWallpaper(
            prompt = prompt,
            style = null,
            engineType = WallpaperEngineType.LOCAL_PROCEDURAL,
            seedOverride = System.currentTimeMillis()
        )
        return generated.fold(
            onSuccess = { wall ->
                app.container.wallpaperRepository.applyWallpaper(wall.bitmap, WallpaperTarget.BOTH)
                Result.success()
            },
            onFailure = { Result.retry() }
        )
    }

    companion object {
        const val WORK_NAME = "anxinkong_daily_wallpaper"
    }
}
