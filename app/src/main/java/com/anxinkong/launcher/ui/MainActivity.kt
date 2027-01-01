package com.anxinkong.launcher.ui

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import com.anxinkong.launcher.AnXinKongApplication
import com.anxinkong.launcher.ui.control.AppLockManagerScreen
import com.anxinkong.launcher.ui.control.TimeControlScreen
import com.anxinkong.launcher.ui.home.LauncherHomeScreen
import com.anxinkong.launcher.ui.home.LauncherRoute
import com.anxinkong.launcher.ui.home.LauncherViewModel
import com.anxinkong.launcher.ui.home.PendingAuthState
import com.anxinkong.launcher.ui.security.PinSetupDialog
import com.anxinkong.launcher.ui.security.PinVerifyDialog
import com.anxinkong.launcher.ui.security.TimeBlockedDialog
import com.anxinkong.launcher.ui.settings.LauncherSettingsScreen
import com.anxinkong.launcher.ui.stealth.DecoyCalculatorScreen
import com.anxinkong.launcher.ui.stealth.StealthSpaceScreen
import com.anxinkong.launcher.ui.theme.AnXinKongTheme
import com.anxinkong.launcher.ui.wallpaper.AiWallpaperScreen

class MainActivity : FragmentActivity() {

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory((application as AnXinKongApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appsRepository = (application as AnXinKongApplication).container.installedAppsRepository
        val coordinator = (application as AnXinKongApplication).container.launchCoordinator

        setContent {
            AnXinKongTheme {
                val uiState by viewModel.homeUiState.collectAsState()
                val pendingAuth by viewModel.pendingAuth.collectAsState()
                val blockedPrompt by viewModel.blockedPrompt.collectAsState()
                val expandedFolder by viewModel.expandedFolder.collectAsState()
                val contextTarget by viewModel.contextMenuTarget.collectAsState()
                val generatedWall by viewModel.generatedWallpaper.collectAsState()
                val wallBusy by viewModel.wallpaperBusy.collectAsState()
                val wallHistory by viewModel.wallpaperHistory.collectAsState()

                // Prevent screenshots on sensitive screens
                val needsSecureFlag = uiState.route == LauncherRoute.STEALTH_SPACE || pendingAuth != null
                LaunchedEffect(needsSecureFlag) {
                    if (needsSecureFlag) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                // Surface transient toasts
                LaunchedEffect(uiState.toastMessage) {
                    val msg = uiState.toastMessage ?: return@LaunchedEffect
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    viewModel.clearToast()
                }

                // Keep home button / back button UX native to a launcher
                BackHandler(enabled = uiState.route != LauncherRoute.HOME || uiState.drawerOpen) {
                    if (uiState.drawerOpen) {
                        viewModel.setDrawerOpen(false)
                    } else {
                        viewModel.returnHome()
                    }
                }

                when (uiState.route) {
                    LauncherRoute.HOME -> LauncherHomeScreen(
                        uiState = uiState,
                        appsRepository = appsRepository,
                        expandedFolder = expandedFolder,
                        contextMenuTarget = contextTarget,
                        onLaunchApp = viewModel::requestLaunchApp,
                        onOpenFolder = viewModel::openFolder,
                        onDismissFolder = viewModel::dismissFolder,
                        onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                        onRenameFolder = viewModel::renameFolder,
                        onOpenContextMenu = viewModel::openContextMenu,
                        onDismissContextMenu = viewModel::dismissContextMenu,
                        onSetDrawerOpen = viewModel::setDrawerOpen,
                        onStealthSearchCheck = viewModel::onSearchStealthCheck,
                        onRequestStealthSpace = viewModel::requestStealthSpaceAccess,
                        onNavigate = viewModel::navigate,
                        onOpenAppInfo = coordinator::openAppInfo,
                        onToggleLock = viewModel::toggleAppLock,
                        onHideApp = viewModel::hideApp,
                        onRemoveFromHome = viewModel::removeFromHome,
                        onAddAppToFolder = viewModel::addAppToFolder
                    )

                    LauncherRoute.TIME_CONTROL -> TimeControlScreen(
                        uiState = uiState,
                        appsRepository = appsRepository,
                        onSaveSchedule = viewModel::saveSchedule,
                        onRemoveSchedule = viewModel::removeSchedule,
                        onApplyPresetToAll = viewModel::applyPresetToApps,
                        onBack = viewModel::returnHome
                    )

                    LauncherRoute.APP_LOCK -> AppLockManagerScreen(
                        uiState = uiState,
                        appsRepository = appsRepository,
                        onToggleAppLock = viewModel::toggleAppLock,
                        onBatchLock = viewModel::setBatchLocked,
                        onToggleBiometric = viewModel::setBiometricEnabled,
                        onChangeRelockPolicy = viewModel::setRelockPolicy,
                        onSetupMasterPin = { viewModel.openSetupPin(isStealthCode = false) },
                        onBack = viewModel::returnHome
                    )

                    LauncherRoute.STEALTH_SPACE -> StealthSpaceScreen(
                        uiState = uiState,
                        appsRepository = appsRepository,
                        onLaunchApp = viewModel::requestLaunchApp,
                        onHideApp = viewModel::hideApp,
                        onUnhideApp = viewModel::unhideApp,
                        onSetupStealthCode = { viewModel.openSetupPin(isStealthCode = true) },
                        onTogglePinchGesture = viewModel::setStealthPinchEnabled,
                        onToggleDecoyCalculator = viewModel::setDecoyCalculatorEnabled,
                        onOpenDecoyCalculator = { viewModel.navigate(LauncherRoute.DECOY_CALCULATOR) },
                        onBack = viewModel::returnHome
                    )

                    LauncherRoute.DECOY_CALCULATOR -> DecoyCalculatorScreen(
                        matchesStealthCode = viewModel::matchesStealthCodeDigits,
                        onUnlockStealthSpace = { viewModel.navigate(LauncherRoute.STEALTH_SPACE) },
                        onBack = viewModel::returnHome
                    )

                    LauncherRoute.AI_WALLPAPER -> AiWallpaperScreen(
                        uiState = uiState,
                        generated = generatedWall,
                        isBusy = wallBusy,
                        history = wallHistory,
                        onGenerate = viewModel::generateWallpaper,
                        onApply = viewModel::applyCurrentWallpaper,
                        onLoadHistory = viewModel::loadHistoryWallpaper,
                        onDeleteHistory = viewModel::deleteHistoryWallpaper,
                        onSaveCloudConfig = viewModel::saveCloudAiConfig,
                        onSelectEngine = viewModel::setWallpaperEngine,
                        onClearApiKey = viewModel::clearCloudApiKey,
                        onToggleAutoWallpaper = { enabled -> viewModel.setAutoWallpaper(enabled, 24) },
                        onBack = viewModel::returnHome
                    )

                    LauncherRoute.SETTINGS -> LauncherSettingsScreen(
                        uiState = uiState,
                        onSelectGrid = viewModel::setGridSpec,
                        onCreateLargeFolder = viewModel::createLargeFolder,
                        onNavigate = viewModel::navigate,
                        onRequestStealthSpace = viewModel::requestStealthSpaceAccess,
                        onBack = viewModel::returnHome
                    )
                }

                // Shared modal: Time Window Blocked
                blockedPrompt?.let { blocked ->
                    TimeBlockedDialog(
                        appLabel = blocked.appLabel,
                        evaluation = blocked.evaluation,
                        rule = blocked.rule,
                        canOverride = blocked.canOverride,
                        onRequestOverride = { viewModel.requestEmergencyOverride(blocked.packageName) },
                        onDismiss = viewModel::dismissBlockedPrompt
                    )
                }

                // Shared modal: PIN Verify / PIN Setup
                when (val auth = pendingAuth) {
                    is PendingAuthState.Verify -> PinVerifyDialog(
                        title = auth.title,
                        subtitle = auth.subtitle,
                        useBiometric = auth.useBiometric,
                        onVerifyPin = viewModel::verifyPin,
                        onBiometricSuccess = viewModel::onBiometricSucceeded,
                        onDismiss = viewModel::dismissAuth
                    )
                    is PendingAuthState.SetupPin -> PinSetupDialog(
                        isStealthCode = auth.isStealthCode,
                        onComplete = { secret -> viewModel.completePinSetup(secret, auth.isStealthCode) },
                        onDismiss = viewModel::dismissAuth
                    )
                    null -> Unit
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.returnHome()
        }
    }
}
