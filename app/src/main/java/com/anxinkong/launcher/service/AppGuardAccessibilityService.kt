package com.anxinkong.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import com.anxinkong.launcher.AnXinKongApplication
import com.anxinkong.launcher.domain.LaunchDecision
import com.anxinkong.launcher.ui.security.GuardOverlayActivity

/**
 * Monitors foreground window switches so time-window rules and app locks are enforced
 * even when an app is opened from notifications, recents, or share sheets.
 */
class AppGuardAccessibilityService : AccessibilityService() {

    private var lastHandledPkg: String? = null
    private var lastHandledMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg.isBlank() || pkg == packageName || isSystemIgnoredPackage(pkg)) return

        val now = System.currentTimeMillis()
        if (pkg == lastHandledPkg && now - lastHandledMs < 800L) return

        val app = application as? AnXinKongApplication ?: return
        val decision = app.container.launchCoordinator.evaluateLaunch(pkg)
        when (decision) {
            is LaunchDecision.LaunchNow -> {
                lastHandledPkg = pkg
                lastHandledMs = now
            }
            is LaunchDecision.BlockedBySchedule -> {
                lastHandledPkg = pkg
                lastHandledMs = now
                val intent = Intent(this, GuardOverlayActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(GuardOverlayActivity.EXTRA_PACKAGE_NAME, pkg)
                    putExtra(GuardOverlayActivity.EXTRA_MODE, GuardOverlayActivity.MODE_SCHEDULE_BLOCKED)
                    putExtra(GuardOverlayActivity.EXTRA_CAN_OVERRIDE, decision.canOverride)
                }
                startActivity(intent)
            }
            is LaunchDecision.RequireAuth -> {
                lastHandledPkg = pkg
                lastHandledMs = now
                val intent = Intent(this, GuardOverlayActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(GuardOverlayActivity.EXTRA_PACKAGE_NAME, pkg)
                    putExtra(GuardOverlayActivity.EXTRA_MODE, GuardOverlayActivity.MODE_APP_LOCK)
                    putExtra(GuardOverlayActivity.EXTRA_USE_BIOMETRIC, decision.useBiometric)
                }
                startActivity(intent)
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun isSystemIgnoredPackage(pkg: String): Boolean {
        return pkg == "android" ||
            pkg == "com.android.systemui" ||
            pkg == "com.android.launcher3" ||
            pkg == "com.google.android.apps.nexuslauncher" ||
            pkg == "com.android.settings" ||
            pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("honeyboard", ignoreCase = true) ||
            pkg.contains("gboard", ignoreCase = true)
    }

    companion object {
        fun isServiceEnabled(context: Context): Boolean {
            val expected = ComponentName(context, AppGuardAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':').apply {
                setString(enabledServices)
            }
            while (splitter.hasNext()) {
                val component = ComponentName.unflattenFromString(splitter.next())
                if (component == expected) return true
            }
            return false
        }
    }
}
