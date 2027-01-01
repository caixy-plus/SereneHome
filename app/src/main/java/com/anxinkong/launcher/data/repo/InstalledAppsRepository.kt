package com.anxinkong.launcher.data.repo

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.anxinkong.launcher.data.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

class InstalledAppsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val packageManager = appContext.packageManager
    private val ownPackage = appContext.packageName

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val iconCache = LruCache<String, ImageBitmap>(180)

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            if (packageName != null) iconCache.remove(packageName)
            refreshNow()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            refreshNow()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            if (packageName != null) iconCache.remove(packageName)
            refreshNow()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            refreshNow()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            refreshNow()
        }
    }

    init {
        refreshNow()
        runCatching { launcherApps.registerCallback(callback) }
    }

    fun refreshNow() {
        val collator = Collator.getInstance(Locale.CHINA)
        val activities = runCatching {
            launcherApps.getActivityList(null, Process.myUserHandle())
        }.getOrDefault(emptyList())

        val seenPackages = mutableSetOf<String>()
        val loaded = activities.mapNotNull { info ->
            val pkg = info.applicationInfo.packageName
            if (pkg == ownPackage || !seenPackages.add(pkg)) return@mapNotNull null
            val isSystem = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            InstalledApp(
                packageName = pkg,
                activityName = info.name,
                label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg,
                isSystemApp = isSystem
            )
        }.sortedWith(compareBy(collator) { it.label })

        _apps.value = loaded
    }

    fun getApp(packageName: String): InstalledApp? =
        _apps.value.firstOrNull { it.packageName == packageName }

    fun getLabel(packageName: String): String {
        getApp(packageName)?.let { return it.label }
        return runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)
    }

    fun getCachedIcon(packageName: String): ImageBitmap? = iconCache.get(packageName)

    suspend fun loadIcon(packageName: String, sizePx: Int = 144): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                val drawable = packageManager.getApplicationIcon(packageName)
                drawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
            }.getOrNull()
            if (bitmap != null) {
                iconCache.put(packageName, bitmap)
            }
            bitmap
        }
    }

    fun unregister() {
        runCatching { launcherApps.unregisterCallback(callback) }
    }
}
