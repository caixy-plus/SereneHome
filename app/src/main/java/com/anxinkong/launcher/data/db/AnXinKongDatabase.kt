package com.anxinkong.launcher.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        HomeItemEntity::class,
        FolderEntity::class,
        AppScheduleEntity::class,
        AppLockEntity::class,
        HiddenAppEntity::class,
        WallpaperHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AnXinKongDatabase : RoomDatabase() {
    abstract fun homeItemDao(): HomeItemDao
    abstract fun folderDao(): FolderDao
    abstract fun appScheduleDao(): AppScheduleDao
    abstract fun appLockDao(): AppLockDao
    abstract fun hiddenAppDao(): HiddenAppDao
    abstract fun wallpaperHistoryDao(): WallpaperHistoryDao

    companion object {
        @Volatile
        private var instance: AnXinKongDatabase? = null

        fun getInstance(context: Context): AnXinKongDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnXinKongDatabase::class.java,
                    "anxinkong.db"
                ).build().also { instance = it }
            }
        }
    }
}
