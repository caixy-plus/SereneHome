package com.anxinkong.launcher.domain

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.provider.Settings
import com.anxinkong.launcher.data.model.ScheduleEvaluation
import com.anxinkong.launcher.data.repo.PolicyRepository
import com.anxinkong.launcher.data.security.PreferencesStore
import com.anxinkong.launcher.data.security.SessionUnlockManager
import java.time.ZonedDateTime

sealed interface LaunchDecision {
    data object LaunchNow : LaunchDecision
    data class BlockedBySchedule(
        val packageName: String,
        val evaluation: ScheduleEvaluation,
        val canOverride: Boolean
    ) : LaunchDecision
    data class RequireAuth(
        val packageName: String,
        val useBiometric: Boolean,
        val reason: AuthReason
    ) : LaunchDecision
}

enum class AuthReason {
    LOCKED_APP,
    STEALTH_SPACE,
    EMERGENCY_OVERRIDE,
    SETTINGS_PROTECTED
}

class AppLaunchCoordinator(
    private val context: Context,
    private val policyRepository: PolicyRepository,
    private val preferencesStore: PreferencesStore,
    private val sessionUnlockManager: SessionUnlockManager
) {
    fun evaluateLaunch(packageName: String, now: ZonedDateTime = ZonedDateTime.now()): LaunchDecision {
        val rule = policyRepository.getScheduleRule(packageName)
        val tempUntil = sessionUnlockManager.getTempOverrideUntilMs(packageName)
        val evaluation = TimeWindowEvaluator.evaluate(rule, now, tempUntil)

        if (!evaluation.isAllowed) {
            return LaunchDecision.BlockedBySchedule(
                packageName = packageName,
                evaluation = evaluation,
                canOverride = rule?.allowEmergencyOverride == true
            )
        }

        val lock = policyRepository.getAppLock(packageName)
        val settings = preferencesStore.settings.value
        if (lock != null && lock.locked && !sessionUnlockManager.isUnlocked(packageName, settings.relockPolicy)) {
            return LaunchDecision.RequireAuth(
                packageName = packageName,
                useBiometric = lock.useBiometric && settings.biometricEnabled,
                reason = AuthReason.LOCKED_APP
            )
        }

        return LaunchDecision.LaunchNow
    }

    fun launchAppDirect(packageName: String, activityName: String? = null): Boolean {
        val settings = preferencesStore.settings.value
        sessionUnlockManager.consumeIfImmediate(packageName, settings.relockPolicy)

        return runCatching {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            if (launcherApps != null && !activityName.isNullOrBlank()) {
                launcherApps.startMainActivity(
                    ComponentName(packageName, activityName),
                    Process.myUserHandle(),
                    null,
                    null
                )
                true
            } else {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            }
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
