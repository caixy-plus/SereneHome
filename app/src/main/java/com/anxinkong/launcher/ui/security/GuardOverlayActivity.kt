package com.anxinkong.launcher.ui.security

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.fragment.app.FragmentActivity
import com.anxinkong.launcher.AnXinKongApplication
import com.anxinkong.launcher.data.security.PinVerifyResult
import com.anxinkong.launcher.domain.TimeWindowEvaluator
import com.anxinkong.launcher.ui.theme.AnXinKongTheme
import java.time.ZonedDateTime

/**
 * Translucent FLAG_SECURE overlay launched by [AppGuardAccessibilityService] whenever
 * a restricted or locked app is opened outside the launcher (e.g. from notifications/recents).
 */
class GuardOverlayActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        val app = application as AnXinKongApplication
        val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: run {
            finish()
            return
        }
        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_APP_LOCK
        val canOverride = intent.getBooleanExtra(EXTRA_CAN_OVERRIDE, false)
        val useBiometric = intent.getBooleanExtra(EXTRA_USE_BIOMETRIC, true)
        val label = app.container.installedAppsRepository.getLabel(pkg)

        setContent {
            AnXinKongTheme {
                var showAuthForOverride by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x9905080F))
                ) {
                    if (mode == MODE_SCHEDULE_BLOCKED && !showAuthForOverride) {
                        val rule = app.container.policyRepository.getScheduleRule(pkg)
                        val evaluation = TimeWindowEvaluator.evaluate(rule, ZonedDateTime.now())
                        TimeBlockedDialog(
                            appLabel = label,
                            evaluation = evaluation,
                            rule = rule,
                            canOverride = canOverride,
                            onRequestOverride = { showAuthForOverride = true },
                            onDismiss = { goHomeAndFinish() }
                        )
                    } else {
                        val isOverride = showAuthForOverride
                        PinVerifyDialog(
                            title = if (isOverride) "临时放行 · $label" else "安心控 · $label",
                            subtitle = if (isOverride) "验证后允许短暂使用 5 分钟" else "请输入密码或使用指纹继续",
                            useBiometric = useBiometric && app.container.preferencesStore.settings.value.biometricEnabled,
                            onVerifyPin = { pin ->
                                val res = app.container.securityManager.verifyMasterPin(pin)
                                if (res is PinVerifyResult.Success) {
                                    grantAndFinish(app, pkg, isOverride)
                                }
                                res
                            },
                            onBiometricSuccess = {
                                grantAndFinish(app, pkg, isOverride)
                            },
                            onDismiss = { goHomeAndFinish() }
                        )
                    }
                }
            }
        }
    }

    private fun grantAndFinish(app: AnXinKongApplication, pkg: String, isOverride: Boolean) {
        if (isOverride) {
            app.container.sessionUnlockManager.grantTemporaryOverride(pkg)
        } else {
            app.container.sessionUnlockManager.markUnlocked(pkg)
        }
        finish()
    }

    private fun goHomeAndFinish() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "pkg"
        const val EXTRA_MODE = "mode"
        const val EXTRA_CAN_OVERRIDE = "can_override"
        const val EXTRA_USE_BIOMETRIC = "use_biometric"

        const val MODE_APP_LOCK = "app_lock"
        const val MODE_SCHEDULE_BLOCKED = "schedule_blocked"
    }
}
