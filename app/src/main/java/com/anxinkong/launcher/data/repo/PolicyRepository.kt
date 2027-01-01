package com.anxinkong.launcher.data.repo

import com.anxinkong.launcher.data.db.AnXinKongDatabase
import com.anxinkong.launcher.data.db.AppLockEntity
import com.anxinkong.launcher.data.db.AppScheduleEntity
import com.anxinkong.launcher.data.db.FolderEntity
import com.anxinkong.launcher.data.db.HiddenAppEntity
import com.anxinkong.launcher.data.db.HomeItemEntity
import com.anxinkong.launcher.data.model.AppScheduleRule
import com.anxinkong.launcher.data.model.HomeItemType
import com.anxinkong.launcher.data.model.HomeSlotItem
import com.anxinkong.launcher.data.model.InstalledApp
import com.anxinkong.launcher.data.model.LargeFolder
import com.anxinkong.launcher.data.model.SchedulePreset
import com.anxinkong.launcher.data.security.PreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class PolicyRepository(
    database: AnXinKongDatabase,
    private val preferencesStore: PreferencesStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val homeItemDao = database.homeItemDao()
    private val folderDao = database.folderDao()
    private val scheduleDao = database.appScheduleDao()
    private val lockDao = database.appLockDao()
    private val hiddenDao = database.hiddenAppDao()

    val homeItems: Flow<List<HomeSlotItem>> = homeItemDao.observeAll().map { rows ->
        rows.map {
            HomeSlotItem(
                id = it.id,
                type = it.type,
                pageIndex = it.pageIndex,
                position = it.position,
                packageName = it.packageName,
                folderId = it.folderId,
                isDock = it.isDock
            )
        }
    }

    val folders: Flow<List<LargeFolder>> = folderDao.observeAll().map { rows ->
        rows.map { LargeFolder(id = it.id, title = it.title, appPackages = it.appPackages) }
    }

    val schedulesMap: StateFlow<Map<String, AppScheduleRule>> = scheduleDao.observeAll()
        .map { rows ->
            rows.associate {
                it.packageName to AppScheduleRule(
                    packageName = it.packageName,
                    enabled = it.enabled,
                    mode = it.mode,
                    windows = it.windows,
                    allowEmergencyOverride = it.allowEmergencyOverride
                )
            }
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    val locksMap: StateFlow<Map<String, AppLockEntity>> = lockDao.observeAll()
        .map { rows -> rows.associateBy { it.packageName } }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    val hiddenPackages: StateFlow<Set<String>> = hiddenDao.observeAll()
        .map { rows -> rows.mapTo(linkedSetOf()) { it.packageName } }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    fun getScheduleRule(packageName: String): AppScheduleRule? = schedulesMap.value[packageName]

    fun getAppLock(packageName: String): AppLockEntity? = locksMap.value[packageName]

    fun isHidden(packageName: String): Boolean = packageName in hiddenPackages.value

    suspend fun ensureHomeSeeded(installedApps: List<InstalledApp>) {
        if (installedApps.isEmpty()) return
        if (preferencesStore.settings.value.homeSeeded && homeItemDao.count() > 0) return

        val dockPreferred = listOf(
            "com.google.android.dialer",
            "com.android.dialer",
            "com.google.android.apps.messaging",
            "com.android.chrome",
            "com.google.android.GoogleCamera",
            "com.android.camera",
            "com.google.android.apps.photos"
        )

        val dockApps = mutableListOf<InstalledApp>()
        for (pkg in dockPreferred) {
            installedApps.firstOrNull { it.packageName == pkg }?.let { app ->
                if (dockApps.size < 5 && dockApps.none { it.packageName == app.packageName }) {
                    dockApps.add(app)
                }
            }
        }
        for (app in installedApps) {
            if (dockApps.size >= 5) break
            if (dockApps.none { it.packageName == app.packageName }) {
                dockApps.add(app)
            }
        }

        val dockPkgs = dockApps.mapTo(mutableSetOf()) { it.packageName }
        val remaining = installedApps.filterNot { it.packageName in dockPkgs }

        val folder1Apps = remaining.take(4).map { it.packageName }
        val folder2Apps = remaining.drop(4).take(4).map { it.packageName }
        val usedInFolders = (folder1Apps + folder2Apps).toSet()
        val standalone = remaining.filterNot { it.packageName in usedInFolders }

        val homeEntities = mutableListOf<HomeItemEntity>()
        dockApps.forEachIndexed { idx, app ->
            homeEntities.add(
                HomeItemEntity(
                    type = HomeItemType.APP,
                    pageIndex = 0,
                    position = idx,
                    packageName = app.packageName,
                    isDock = true
                )
            )
        }

        var page0Pos = 0
        if (folder1Apps.isNotEmpty()) {
            val id1 = folderDao.upsert(FolderEntity(title = "常用精选", appPackages = folder1Apps))
            homeEntities.add(
                HomeItemEntity(type = HomeItemType.LARGE_FOLDER, pageIndex = 0, position = page0Pos++, folderId = id1)
            )
        }
        if (folder2Apps.isNotEmpty()) {
            val id2 = folderDao.upsert(FolderEntity(title = "效率工具", appPackages = folder2Apps))
            homeEntities.add(
                HomeItemEntity(type = HomeItemType.LARGE_FOLDER, pageIndex = 0, position = page0Pos++, folderId = id2)
            )
        }

        val page0Apps = standalone.take(10)
        page0Apps.forEach { app ->
            homeEntities.add(
                HomeItemEntity(type = HomeItemType.APP, pageIndex = 0, position = page0Pos++, packageName = app.packageName)
            )
        }

        val page1Apps = standalone.drop(10).take(20)
        page1Apps.forEachIndexed { idx, app ->
            homeEntities.add(
                HomeItemEntity(type = HomeItemType.APP, pageIndex = 1, position = idx, packageName = app.packageName)
            )
        }

        homeItemDao.upsertAll(homeEntities)
        preferencesStore.setHomeSeeded(true)
    }

    suspend fun saveSchedule(rule: AppScheduleRule) {
        scheduleDao.upsert(
            AppScheduleEntity(
                packageName = rule.packageName,
                enabled = rule.enabled,
                mode = rule.mode,
                windows = rule.windows,
                allowEmergencyOverride = rule.allowEmergencyOverride
            )
        )
    }

    suspend fun removeSchedule(packageName: String) {
        scheduleDao.deleteByPackage(packageName)
    }

    suspend fun applyPresetToPackages(preset: SchedulePreset, packages: Collection<String>) {
        if (packages.isEmpty()) return
        val entities = packages.map { pkg ->
            AppScheduleEntity(
                packageName = pkg,
                enabled = true,
                mode = preset.mode,
                windows = preset.windows,
                allowEmergencyOverride = true
            )
        }
        scheduleDao.upsertAll(entities)
    }

    suspend fun setAppLocked(packageName: String, locked: Boolean, useBiometric: Boolean = true) {
        if (locked) {
            lockDao.upsert(AppLockEntity(packageName = packageName, locked = true, useBiometric = useBiometric))
        } else {
            lockDao.deleteByPackage(packageName)
        }
    }

    suspend fun setBatchLocked(packages: Collection<String>, locked: Boolean) {
        if (locked) {
            lockDao.upsertAll(packages.map { AppLockEntity(it, locked = true, useBiometric = true) })
        } else {
            packages.forEach { lockDao.deleteByPackage(it) }
        }
    }

    suspend fun hideApp(packageName: String) {
        hiddenDao.upsert(HiddenAppEntity(packageName = packageName))
        homeItemDao.deleteByPackage(packageName)
    }

    suspend fun unhideApp(packageName: String) {
        hiddenDao.deleteByPackage(packageName)
    }

    suspend fun removeHomeItem(itemId: Long) {
        homeItemDao.deleteById(itemId)
    }

    suspend fun addAppToHome(packageName: String, pageIndex: Int = 0) {
        homeItemDao.upsert(
            HomeItemEntity(
                type = HomeItemType.APP,
                pageIndex = pageIndex,
                position = 99,
                packageName = packageName,
                isDock = false
            )
        )
    }

    suspend fun createLargeFolder(title: String, initialPackages: List<String> = emptyList()) {
        val folderId = folderDao.upsert(
            FolderEntity(title = title.ifBlank { "新建大文件夹" }, appPackages = initialPackages)
        )
        homeItemDao.upsert(
            HomeItemEntity(
                type = HomeItemType.LARGE_FOLDER,
                pageIndex = 0,
                position = 0,
                folderId = folderId
            )
        )
    }

    suspend fun addAppToFolder(folderId: Long, packageName: String) {
        val folder = folderDao.getById(folderId) ?: return
        if (packageName in folder.appPackages) return
        folderDao.upsert(folder.copy(appPackages = folder.appPackages + packageName))
    }

    suspend fun removeAppFromFolder(folderId: Long, packageName: String) {
        val folder = folderDao.getById(folderId) ?: return
        folderDao.upsert(folder.copy(appPackages = folder.appPackages - packageName))
    }

    suspend fun renameFolder(folderId: Long, newTitle: String) {
        val folder = folderDao.getById(folderId) ?: return
        folderDao.upsert(folder.copy(title = newTitle.ifBlank { folder.title }))
    }

    suspend fun deleteFolder(folderId: Long, homeItemId: Long) {
        folderDao.deleteById(folderId)
        homeItemDao.deleteById(homeItemId)
    }

    suspend fun syncDecoyCalculatorTile(enabled: Boolean) {
        homeItemDao.deleteDecoyCalculators()
        if (enabled) {
            homeItemDao.upsert(
                HomeItemEntity(
                    type = HomeItemType.DECOY_CALCULATOR,
                    pageIndex = 0,
                    position = 95,
                    packageName = null,
                    isDock = false
                )
            )
        }
    }
}
