package com.anxinkong.launcher

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import com.anxinkong.launcher.data.db.AnXinKongDatabase
import com.anxinkong.launcher.data.repo.InstalledAppsRepository
import com.anxinkong.launcher.data.repo.PolicyRepository
import com.anxinkong.launcher.data.repo.WallpaperRepository
import com.anxinkong.launcher.data.security.PreferencesStore
import com.anxinkong.launcher.data.security.SecurityManager
import com.anxinkong.launcher.data.security.SessionUnlockManager
import com.anxinkong.launcher.domain.AppLaunchCoordinator
import com.anxinkong.launcher.service.ScreenOffReceiver

class AppContainer(application: Application) {
    val database = AnXinKongDatabase.getInstance(application)
    val preferencesStore = PreferencesStore(application)
    val securityManager = SecurityManager(preferencesStore)
    val sessionUnlockManager = SessionUnlockManager()
    val installedAppsRepository = InstalledAppsRepository(application)
    val policyRepository = PolicyRepository(database, preferencesStore)
    val wallpaperRepository = WallpaperRepository(
        context = application,
        historyDao = database.wallpaperHistoryDao(),
        preferencesStore = preferencesStore,
        securityManager = securityManager
    )
    val launchCoordinator = AppLaunchCoordinator(
        context = application,
        policyRepository = policyRepository,
        preferencesStore = preferencesStore,
        sessionUnlockManager = sessionUnlockManager
    )
}

class AnXinKongApplication : Application() {
    lateinit var container: AppContainer
        private set

    private var screenOffReceiver: ScreenOffReceiver? = null

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        val receiver = ScreenOffReceiver(
            preferencesStore = container.preferencesStore,
            sessionUnlockManager = container.sessionUnlockManager
        )
        screenOffReceiver = receiver
        registerReceiver(receiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }

    override fun onTerminate() {
        screenOffReceiver?.let { runCatching { unregisterReceiver(it) } }
        container.installedAppsRepository.unregister()
        super.onTerminate()
    }
}
