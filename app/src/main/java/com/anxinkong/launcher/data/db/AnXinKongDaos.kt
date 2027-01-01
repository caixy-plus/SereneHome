package com.anxinkong.launcher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeItemDao {
    @Query("SELECT * FROM home_items ORDER BY isDock ASC, pageIndex ASC, position ASC")
    fun observeAll(): Flow<List<HomeItemEntity>>

    @Query("SELECT COUNT(*) FROM home_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HomeItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<HomeItemEntity>)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM home_items WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM home_items WHERE type = 'DECOY_CALCULATOR'")
    suspend fun deleteDecoyCalculators()
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY id ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity): Long

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AppScheduleDao {
    @Query("SELECT * FROM app_schedules")
    fun observeAll(): Flow<List<AppScheduleEntity>>

    @Query("SELECT * FROM app_schedules WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AppScheduleEntity>)

    @Query("DELETE FROM app_schedules WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface AppLockDao {
    @Query("SELECT * FROM app_locks")
    fun observeAll(): Flow<List<AppLockEntity>>

    @Query("SELECT * FROM app_locks WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppLockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppLockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AppLockEntity>)

    @Query("DELETE FROM app_locks WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface HiddenAppDao {
    @Query("SELECT * FROM hidden_apps ORDER BY addedAtMs DESC")
    fun observeAll(): Flow<List<HiddenAppEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM hidden_apps WHERE packageName = :packageName)")
    suspend fun isHidden(packageName: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HiddenAppEntity)

    @Query("DELETE FROM hidden_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface WallpaperHistoryDao {
    @Query("SELECT * FROM wallpaper_history ORDER BY createdAtMs DESC LIMIT 30")
    fun observeRecent(): Flow<List<WallpaperHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WallpaperHistoryEntity): Long

    @Query("DELETE FROM wallpaper_history WHERE id = :id")
    suspend fun deleteById(id: Long)
}
