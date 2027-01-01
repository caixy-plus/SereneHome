package com.anxinkong.launcher.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.anxinkong.launcher.data.model.HomeItemType
import com.anxinkong.launcher.data.model.ScheduleMode
import com.anxinkong.launcher.data.model.TimeWindow
import com.anxinkong.launcher.data.model.WallpaperEngineType
import com.anxinkong.launcher.data.model.WallpaperStyle

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: HomeItemType,
    val pageIndex: Int,
    val position: Int,
    val packageName: String? = null,
    val folderId: Long? = null,
    val isDock: Boolean = false
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val appPackages: List<String> = emptyList()
)

@Entity(tableName = "app_schedules")
data class AppScheduleEntity(
    @PrimaryKey val packageName: String,
    val enabled: Boolean = true,
    val mode: ScheduleMode = ScheduleMode.ALLOW_ONLY_IN_WINDOWS,
    val windows: List<TimeWindow> = emptyList(),
    val allowEmergencyOverride: Boolean = true
)

@Entity(tableName = "app_locks")
data class AppLockEntity(
    @PrimaryKey val packageName: String,
    val locked: Boolean = true,
    val useBiometric: Boolean = true
)

@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(
    @PrimaryKey val packageName: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallpaper_history")
data class WallpaperHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prompt: String,
    val style: WallpaperStyle,
    val engineType: WallpaperEngineType,
    val filePath: String,
    val createdAtMs: Long = System.currentTimeMillis()
)
