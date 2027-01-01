package com.anxinkong.launcher.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.anxinkong.launcher.data.security.PreferencesStore
import com.anxinkong.launcher.data.security.SessionUnlockManager

class ScreenOffReceiver(
    private val preferencesStore: PreferencesStore,
    private val sessionUnlockManager: SessionUnlockManager
) : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_SCREEN_OFF) {
            sessionUnlockManager.clearOnScreenOff(preferencesStore.settings.value.relockPolicy)
        }
    }
}
