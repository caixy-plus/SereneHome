package com.anxinkong.launcher.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.anxinkong.launcher.AppContainer
import com.anxinkong.launcher.data.db.AppLockEntity
import com.anxinkong.launcher.data.db.WallpaperHistoryEntity
import com.anxinkong.launcher.data.model.AppScheduleRule
import com.anxinkong.launcher.data.model.CloudAiConfig
import com.anxinkong.launcher.data.model.GridSpec
import com.anxinkong.launcher.data.model.HomeItemType
import com.anxinkong.launcher.data.model.HomeSlotItem
import com.anxinkong.launcher.data.model.InstalledApp
import com.anxinkong.launcher.data.model.LargeFolder
import com.anxinkong.launcher.data.model.RelockPolicy
import com.anxinkong.launcher.data.model.ScheduleEvaluation
import com.anxinkong.launcher.data.model.SchedulePreset
import com.anxinkong.launcher.data.model.WallpaperEngineType
import com.anxinkong.launcher.data.model.WallpaperStyle
import com.anxinkong.launcher.data.model.WallpaperTarget
import com.anxinkong.launcher.data.repo.GeneratedWallpaper
import com.anxinkong.launcher.data.security.LauncherSettings
import com.anxinkong.launcher.data.security.PinVerifyResult
import com.anxinkong.launcher.domain.AuthReason
import com.anxinkong.launcher.domain.LaunchDecision
import com.anxinkong.launcher.domain.TimeWindowEvaluator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

enum class LauncherRoute {
    HOME,
    TIME_CONTROL,
    APP_LOCK,
    STEALTH_SPACE,
    DECOY_CALCULATOR,
    AI_WALLPAPER,
    SETTINGS
}

sealed interface PendingAuthState {
    val reason: AuthReason
    val targetPackage: String?
    val useBiometric: Boolean

    data class Verify(
        override val reason: AuthReason,
        override val targetPackage: String? = null,
        override val useBiometric: Boolean = true,
        val title: String,
        val subtitle: String
    ) : PendingAuthState

    data class SetupPin(
        val isStealthCode: Boolean = false,
        val onConfiguredRoute: LauncherRoute? = null,
        val pendingLaunchPkg: String? = null
    ) : PendingAuthState {
        override val reason: AuthReason = if (isStealthCode) AuthReason.STEALTH_SPACE else AuthReason.LOCKED_APP
        override val targetPackage: String? = pendingLaunchPkg
        override val useBiometric: Boolean = false
    }
}

data class BlockedPromptState(
    val packageName: String,
    val appLabel: String,
    val evaluation: ScheduleEvaluation,
    val rule: AppScheduleRule?,
    val canOverride: Boolean
)

data class HomeUiState(
    val route: LauncherRoute = LauncherRoute.HOME,
    val drawerOpen: Boolean = false,
    val homeItems: List<HomeSlotItem> = emptyList(),
    val dockItems: List<HomeSlotItem> = emptyList(),
    val folders: Map<Long, LargeFolder> = emptyMap(),
    val visibleApps: List<InstalledApp> = emptyList(),
    val allApps: List<InstalledApp> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val schedules: Map<String, AppScheduleRule> = emptyMap(),
    val locks: Map<String, AppLockEntity> = emptyMap(),
    val settings: LauncherSettings = LauncherSettings(),
    val now: ZonedDateTime = ZonedDateTime.now(),
    val blockedCountNow: Int = 0,
    val lockedCount: Int = 0,
    val toastMessage: String? = null
)

class LauncherViewModel(
    val container: AppContainer
) : ViewModel() {

    private val _route = MutableStateFlow(LauncherRoute.HOME)
    private val _drawerOpen = MutableStateFlow(false)
    private val _nowTick = MutableStateFlow(ZonedDateTime.now())
    private val _pendingAuth = MutableStateFlow<PendingAuthState?>(null)
    val pendingAuth: StateFlow<PendingAuthState?> = _pendingAuth.asStateFlow()

    private val _blockedPrompt = MutableStateFlow<BlockedPromptState?>(null)
    val blockedPrompt: StateFlow<BlockedPromptState?> = _blockedPrompt.asStateFlow()

    private val _expandedFolder = MutableStateFlow<LargeFolder?>(null)
    val expandedFolder: StateFlow<LargeFolder?> = _expandedFolder.asStateFlow()

    private val _contextMenuTarget = MutableStateFlow<Pair<InstalledApp, Long?>?>(null)
    val contextMenuTarget: StateFlow<Pair<InstalledApp, Long?>?> = _contextMenuTarget.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)

    private val _generatedWallpaper = MutableStateFlow<GeneratedWallpaper?>(null)
    val generatedWallpaper: StateFlow<GeneratedWallpaper?> = _generatedWallpaper.asStateFlow()

    private val _wallpaperBusy = MutableStateFlow(false)
    val wallpaperBusy: StateFlow<Boolean> = _wallpaperBusy.asStateFlow()

    val wallpaperHistory: StateFlow<List<WallpaperHistoryEntity>> =
        container.wallpaperRepository.history.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val homeUiState: StateFlow<HomeUiState> = combine(
        container.installedAppsRepository.apps,
        container.policyRepository.homeItems,
        container.policyRepository.folders,
        container.policyRepository.schedulesMap,
        container.policyRepository.locksMap,
        container.policyRepository.hiddenPackages,
        container.preferencesStore.settings,
        _route,
        _drawerOpen,
        _nowTick,
        _toastMessage
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val allApps = args[0] as List<InstalledApp>
        @Suppress("UNCHECKED_CAST")
        val allHomeSlots = args[1] as List<HomeSlotItem>
        @Suppress("UNCHECKED_CAST")
        val folderList = args[2] as List<LargeFolder>
        @Suppress("UNCHECKED_CAST")
        val schedules = args[3] as Map<String, AppScheduleRule>
        @Suppress("UNCHECKED_CAST")
        val locks = args[4] as Map<String, AppLockEntity>
        @Suppress("UNCHECKED_CAST")
        val hidden = args[5] as Set<String>
        val settings = args[6] as LauncherSettings
        val route = args[7] as LauncherRoute
        val drawerOpen = args[8] as Boolean
        val now = args[9] as ZonedDateTime
        val toast = args[10] as String?

        val visibleApps = allApps.filterNot { it.packageName in hidden }
        val filteredSlots = allHomeSlots.filter { slot ->
            slot.type != HomeItemType.APP || (slot.packageName != null && slot.packageName !in hidden)
        }
        val dock = filteredSlots.filter { it.isDock }.sortedBy { it.position }
        val workspace = filteredSlots.filterNot { it.isDock }.sortedWith(compareBy({ it.pageIndex }, { it.position }))
        val folderMap = folderList.associate { f ->
            f.id to f.copy(appPackages = f.appPackages.filterNot { it in hidden })
        }

        val blockedNow = schedules.values.count { rule ->
            rule.enabled && !TimeWindowEvaluator.evaluate(
                rule,
                now,
                container.sessionUnlockManager.getTempOverrideUntilMs(rule.packageName)
            ).isAllowed
        }

        HomeUiState(
            route = route,
            drawerOpen = drawerOpen,
            homeItems = workspace,
            dockItems = dock,
            folders = folderMap,
            visibleApps = visibleApps,
            allApps = allApps,
            hiddenPackages = hidden,
            schedules = schedules,
            locks = locks,
            settings = settings,
            now = now,
            blockedCountNow = blockedNow,
            lockedCount = locks.values.count { it.locked },
            toastMessage = toast
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState())

    init {
        viewModelScope.launch {
            container.installedAppsRepository.apps.collect { apps ->
                if (apps.isNotEmpty()) {
                    container.policyRepository.ensureHomeSeeded(apps)
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(20_000L)
                _nowTick.value = ZonedDateTime.now()
            }
        }
    }

    fun navigate(route: LauncherRoute) {
        _drawerOpen.value = false
        _expandedFolder.value = null
        _contextMenuTarget.value = null
        _route.value = route
    }

    fun returnHome() {
        _drawerOpen.value = false
        _expandedFolder.value = null
        _contextMenuTarget.value = null
        _pendingAuth.value = null
        _blockedPrompt.value = null
        _route.value = LauncherRoute.HOME
    }

    fun setDrawerOpen(open: Boolean) {
        _drawerOpen.value = open
    }

    fun openFolder(folder: LargeFolder) {
        _expandedFolder.value = folder
    }

    fun dismissFolder() {
        _expandedFolder.value = null
    }

    fun openContextMenu(app: InstalledApp, homeItemId: Long? = null) {
        _contextMenuTarget.value = app to homeItemId
    }

    fun dismissContextMenu() {
        _contextMenuTarget.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun evaluateSchedule(packageName: String): ScheduleEvaluation {
        val rule = container.policyRepository.getScheduleRule(packageName)
        return TimeWindowEvaluator.evaluate(
            rule = rule,
            now = _nowTick.value,
            tempUnlockUntilMs = container.sessionUnlockManager.getTempOverrideUntilMs(packageName)
        )
    }

    fun onSearchStealthCheck(query: String): Boolean {
        if (!container.securityManager.hasStealthCode()) return false
        val trimmed = query.trim()
        if (trimmed.length >= 4 && trimmed.startsWith("#") && trimmed.endsWith("#")) {
            if (container.securityManager.matchesStealthCode(trimmed)) {
                _drawerOpen.value = false
                requestStealthSpaceAccess()
                return true
            }
        }
        return false
    }

    fun matchesStealthCodeDigits(digits: String): Boolean {
        return container.securityManager.matchesStealthCode(digits)
    }

    fun requestStealthSpaceAccess() {
        if (!container.securityManager.hasMasterPin()) {
            _pendingAuth.value = PendingAuthState.SetupPin(
                isStealthCode = false,
                onConfiguredRoute = LauncherRoute.STEALTH_SPACE
            )
            return
        }
        _pendingAuth.value = PendingAuthState.Verify(
            reason = AuthReason.STEALTH_SPACE,
            useBiometric = container.preferencesStore.settings.value.biometricEnabled,
            title = "进入隐蔽空间",
            subtitle = "验证安心控安全密码或指纹"
        )
    }

    fun openSetupPin(isStealthCode: Boolean) {
        _pendingAuth.value = PendingAuthState.SetupPin(isStealthCode = isStealthCode)
    }

    fun requestLaunchApp(packageName: String) {
        val app = container.installedAppsRepository.getApp(packageName)
        val label = app?.label ?: container.installedAppsRepository.getLabel(packageName)
        when (val decision = container.launchCoordinator.evaluateLaunch(packageName)) {
            is LaunchDecision.LaunchNow -> {
                _expandedFolder.value = null
                _drawerOpen.value = false
                container.launchCoordinator.launchAppDirect(packageName, app?.activityName)
            }
            is LaunchDecision.BlockedBySchedule -> {
                _blockedPrompt.value = BlockedPromptState(
                    packageName = packageName,
                    appLabel = label,
                    evaluation = decision.evaluation,
                    rule = container.policyRepository.getScheduleRule(packageName),
                    canOverride = decision.canOverride
                )
            }
            is LaunchDecision.RequireAuth -> {
                if (!container.securityManager.hasMasterPin()) {
                    _pendingAuth.value = PendingAuthState.SetupPin(
                        isStealthCode = false,
                        pendingLaunchPkg = packageName
                    )
                } else {
                    _pendingAuth.value = PendingAuthState.Verify(
                        reason = decision.reason,
                        targetPackage = packageName,
                        useBiometric = decision.useBiometric,
                        title = "已加密应用 · $label",
                        subtitle = "请输入安心控密码或使用指纹解锁"
                    )
                }
            }
        }
    }

    fun requestEmergencyOverride(packageName: String) {
        _blockedPrompt.value = null
        if (!container.securityManager.hasMasterPin()) {
            container.sessionUnlockManager.grantTemporaryOverride(packageName)
            _nowTick.value = ZonedDateTime.now()
            showToast("已临时放行 5 分钟（建议先设置主密码）")
            requestLaunchApp(packageName)
            return
        }
        _pendingAuth.value = PendingAuthState.Verify(
            reason = AuthReason.EMERGENCY_OVERRIDE,
            targetPackage = packageName,
            useBiometric = container.preferencesStore.settings.value.biometricEnabled,
            title = "临时放行 5 分钟",
            subtitle = "验证身份后允许短暂打开"
        )
    }

    fun dismissBlockedPrompt() {
        _blockedPrompt.value = null
    }

    fun dismissAuth() {
        _pendingAuth.value = null
    }

    fun verifyPin(pin: String): PinVerifyResult {
        val result = container.securityManager.verifyMasterPin(pin)
        if (result is PinVerifyResult.Success) {
            onAuthSucceeded()
        }
        return result
    }

    fun onBiometricSucceeded() {
        onAuthSucceeded()
    }

    private fun onAuthSucceeded() {
        val current = _pendingAuth.value ?: return
        _pendingAuth.value = null
        when (current.reason) {
            AuthReason.STEALTH_SPACE -> {
                _drawerOpen.value = false
                _route.value = LauncherRoute.STEALTH_SPACE
            }
            AuthReason.EMERGENCY_OVERRIDE -> {
                val pkg = current.targetPackage ?: return
                container.sessionUnlockManager.grantTemporaryOverride(pkg)
                _nowTick.value = ZonedDateTime.now()
                showToast("已临时放行 5 分钟")
                requestLaunchApp(pkg)
            }
            AuthReason.LOCKED_APP -> {
                val pkg = current.targetPackage ?: return
                container.sessionUnlockManager.markUnlocked(pkg)
                val app = container.installedAppsRepository.getApp(pkg)
                _expandedFolder.value = null
                _drawerOpen.value = false
                container.launchCoordinator.launchAppDirect(pkg, app?.activityName)
            }
            AuthReason.SETTINGS_PROTECTED -> Unit
        }
    }

    fun completePinSetup(secret: String, isStealthCode: Boolean) {
        val current = _pendingAuth.value as? PendingAuthState.SetupPin
        if (isStealthCode) {
            container.securityManager.setStealthCode(secret)
            showToast("隐蔽暗码已保存")
        } else {
            container.securityManager.setMasterPin(secret)
            showToast("安心控主密码已设置")
        }
        _pendingAuth.value = null

        val routeAfter = current?.onConfiguredRoute
        val launchPkg = current?.pendingLaunchPkg
        if (routeAfter != null) {
            _route.value = routeAfter
        } else if (launchPkg != null) {
            container.sessionUnlockManager.markUnlocked(launchPkg)
            val app = container.installedAppsRepository.getApp(launchPkg)
            container.launchCoordinator.launchAppDirect(launchPkg, app?.activityName)
        }
    }

    // --- Policy Mutations ---

    fun saveSchedule(rule: AppScheduleRule) {
        viewModelScope.launch {
            container.policyRepository.saveSchedule(rule)
            _nowTick.value = ZonedDateTime.now()
            showToast("时段规则已生效")
        }
    }

    fun removeSchedule(packageName: String) {
        viewModelScope.launch {
            container.policyRepository.removeSchedule(packageName)
            _nowTick.value = ZonedDateTime.now()
            showToast("已恢复全天可用")
        }
    }

    fun applyPresetToApps(preset: SchedulePreset, packages: Collection<String>) {
        viewModelScope.launch {
            container.policyRepository.applyPresetToPackages(preset, packages)
            _nowTick.value = ZonedDateTime.now()
            showToast("已为 ${packages.size} 个应用应用「${preset.title}」")
        }
    }

    fun toggleAppLock(packageName: String, locked: Boolean) {
        if (locked && !container.securityManager.hasMasterPin()) {
            _pendingAuth.value = PendingAuthState.SetupPin(isStealthCode = false)
            showToast("请先设置安心控主密码")
            return
        }
        viewModelScope.launch {
            container.policyRepository.setAppLocked(packageName, locked, container.preferencesStore.settings.value.biometricEnabled)
            showToast(if (locked) "已开启加密访问" else "已解除加密锁")
        }
    }

    fun setBatchLocked(packages: Collection<String>, locked: Boolean) {
        if (locked && !container.securityManager.hasMasterPin()) {
            _pendingAuth.value = PendingAuthState.SetupPin(isStealthCode = false)
            showToast("请先设置安心控主密码")
            return
        }
        viewModelScope.launch {
            container.policyRepository.setBatchLocked(packages, locked)
            showToast(if (locked) "已批量加密 ${packages.size} 个应用" else "已批量解除加密")
        }
    }

    fun hideApp(packageName: String) {
        if (!container.securityManager.hasMasterPin()) {
            _pendingAuth.value = PendingAuthState.SetupPin(isStealthCode = false)
            showToast("请先设置安心控主密码再隐藏应用")
            return
        }
        viewModelScope.launch {
            container.policyRepository.hideApp(packageName)
            showToast("已移入隐蔽空间")
        }
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch {
            container.policyRepository.unhideApp(packageName)
            showToast("已移出隐蔽空间")
        }
    }

    fun removeFromHome(itemId: Long) {
        viewModelScope.launch {
            container.policyRepository.removeHomeItem(itemId)
            showToast("已从桌面移除（仍可在抽屉找到）")
        }
    }

    fun addAppToFolder(folderId: Long, packageName: String) {
        viewModelScope.launch {
            container.policyRepository.addAppToFolder(folderId, packageName)
            showToast("已加入大文件夹")
        }
    }

    fun removeAppFromFolder(folderId: Long, packageName: String) {
        viewModelScope.launch {
            container.policyRepository.removeAppFromFolder(folderId, packageName)
            _expandedFolder.value = _expandedFolder.value?.let { current ->
                if (current.id == folderId) current.copy(appPackages = current.appPackages - packageName) else current
            }
        }
    }

    fun renameFolder(folderId: Long, newTitle: String) {
        viewModelScope.launch {
            container.policyRepository.renameFolder(folderId, newTitle)
            _expandedFolder.value = _expandedFolder.value?.let { current ->
                if (current.id == folderId) current.copy(title = newTitle) else current
            }
        }
    }

    fun createLargeFolder(title: String) {
        viewModelScope.launch {
            container.policyRepository.createLargeFolder(title)
            showToast("已创建大文件夹「$title」")
        }
    }

    // --- Settings ---

    fun setGridSpec(spec: GridSpec) = container.preferencesStore.setGridSpec(spec)
    fun setRelockPolicy(policy: RelockPolicy) = container.preferencesStore.setRelockPolicy(policy)
    fun setBiometricEnabled(enabled: Boolean) = container.preferencesStore.setBiometricEnabled(enabled)
    fun setStealthPinchEnabled(enabled: Boolean) = container.preferencesStore.setStealthPinchEnabled(enabled)
    fun setDecoyCalculatorEnabled(enabled: Boolean) {
        container.preferencesStore.setDecoyCalculatorEnabled(enabled)
        viewModelScope.launch {
            container.policyRepository.syncDecoyCalculatorTile(enabled)
            showToast(if (enabled) "已在桌面添加伪装计算器入口" else "已移除伪装计算器入口")
        }
    }

    fun setAutoWallpaper(enabled: Boolean, hours: Int = 24) {
        container.wallpaperRepository.updateAutoWallpaperSchedule(enabled, hours)
        showToast(if (enabled) "已开启每日智能换壁纸" else "已关闭自动换壁纸")
    }

    fun setWallpaperEngine(engineType: WallpaperEngineType) {
        container.preferencesStore.setWallpaperEngine(engineType)
    }

    fun saveCloudAiConfig(config: CloudAiConfig) {
        val encryptedKey = if (config.apiKey.isNotBlank()) {
            container.securityManager.encryptString(config.apiKey.trim())
        } else {
            ""
        }
        container.preferencesStore.saveCloudAiConfig(config, encryptedKey)
        showToast("云端 AI 配置已加密保存")
    }

    fun clearCloudApiKey() {
        container.preferencesStore.clearCloudApiKey()
        showToast("已清除 API Key")
    }

    // --- AI Wallpaper ---

    fun generateWallpaper(
        prompt: String,
        style: WallpaperStyle?,
        engineType: WallpaperEngineType,
        randomize: Boolean = false
    ) {
        viewModelScope.launch {
            _wallpaperBusy.value = true
            val seed = if (randomize) System.currentTimeMillis() else null
            val result = container.wallpaperRepository.generateWallpaper(prompt, style, engineType, seed)
            _wallpaperBusy.value = false
            result.fold(
                onSuccess = { wall ->
                    _generatedWallpaper.value = wall
                    showToast("已生成「${wall.style.label}」壁纸")
                },
                onFailure = { err ->
                    showToast(err.message ?: "生成失败，请检查配置")
                }
            )
        }
    }

    fun applyCurrentWallpaper(target: WallpaperTarget) {
        val wall = _generatedWallpaper.value ?: return
        viewModelScope.launch {
            _wallpaperBusy.value = true
            val result = container.wallpaperRepository.applyWallpaper(wall.bitmap, target)
            _wallpaperBusy.value = false
            result.fold(
                onSuccess = { showToast("已设为${target.label}") },
                onFailure = { showToast("应用壁纸失败：${it.message}") }
            )
        }
    }

    fun loadHistoryWallpaper(item: WallpaperHistoryEntity) {
        viewModelScope.launch {
            val bmp = container.wallpaperRepository.loadBitmapFromFile(item.filePath)
            if (bmp != null) {
                _generatedWallpaper.value = GeneratedWallpaper(
                    bitmap = bmp,
                    filePath = item.filePath,
                    prompt = item.prompt,
                    style = item.style,
                    engineType = item.engineType
                )
            } else {
                showToast("历史壁纸文件已不存在")
            }
        }
    }

    fun deleteHistoryWallpaper(item: WallpaperHistoryEntity) {
        viewModelScope.launch {
            container.wallpaperRepository.deleteHistory(item)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(container) as T
        }
    }
}
