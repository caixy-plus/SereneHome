package com.anxinkong.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.anxinkong.launcher.data.model.HomeItemType
import com.anxinkong.launcher.data.model.HomeSlotItem
import com.anxinkong.launcher.data.model.InstalledApp
import com.anxinkong.launcher.data.model.LargeFolder
import com.anxinkong.launcher.data.repo.InstalledAppsRepository
import com.anxinkong.launcher.domain.TimeWindowEvaluator
import com.anxinkong.launcher.ui.components.AppIconView
import com.anxinkong.launcher.ui.theme.LocalGlassTokens
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.hypot

@Composable
fun LauncherHomeScreen(
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    expandedFolder: LargeFolder?,
    contextMenuTarget: Pair<InstalledApp, Long?>?,
    onLaunchApp: (String) -> Unit,
    onOpenFolder: (LargeFolder) -> Unit,
    onDismissFolder: () -> Unit,
    onRemoveAppFromFolder: (Long, String) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onOpenContextMenu: (InstalledApp, Long?) -> Unit,
    onDismissContextMenu: () -> Unit,
    onSetDrawerOpen: (Boolean) -> Unit,
    onStealthSearchCheck: (String) -> Boolean,
    onRequestStealthSpace: () -> Unit,
    onNavigate: (LauncherRoute) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onToggleLock: (String, Boolean) -> Unit,
    onHideApp: (String) -> Unit,
    onRemoveFromHome: (Long) -> Unit,
    onAddAppToFolder: (Long, String) -> Unit
) {
    val glass = LocalGlassTokens.current
    val maxPage = (uiState.homeItems.maxOfOrNull { it.pageIndex } ?: 0).coerceAtLeast(1)
    val pageCount = maxPage + 1
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    var searchQuery by remember { mutableStateOf("") }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        glass.scrimTop,
                        Color.Transparent,
                        Color.Transparent,
                        glass.scrimBottom
                    )
                )
            )
            // Two-finger pinch-out gesture for Stealth Space
            .pointerInput(uiState.settings.stealthPinchEnabled) {
                if (!uiState.settings.stealthPinchEnabled) return@pointerInput
                awaitPointerEventScope {
                    var startDistance = 0f
                    var triggered = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size == 2) {
                            val p1 = pressed[0].position
                            val p2 = pressed[1].position
                            val dist = hypot((p1.x - p2.x).toDouble(), (p1.y - p2.y).toDouble()).toFloat()
                            if (startDistance == 0f) {
                                startDistance = dist
                                triggered = false
                            } else if (!triggered && dist - startDistance > 210f) {
                                triggered = true
                                onRequestStealthSpace()
                            }
                        } else {
                            startDistance = 0f
                            triggered = false
                        }
                    }
                }
            }
            // Double tap empty space -> AI Wallpaper Studio
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onNavigate(LauncherRoute.AI_WALLPAPER) })
            }
            // Swipe up -> App Drawer
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                        if (dragAccumulator < -90f) {
                            onSetDrawerOpen(true)
                            dragAccumulator = 0f
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Pixel At-a-Glance × ColorOS Fluid Cloud Pill
            FluidGlanceHeader(
                uiState = uiState,
                onOpenTimeControl = { onNavigate(LauncherRoute.TIME_CONTROL) },
                onOpenAiWallpaper = { onNavigate(LauncherRoute.AI_WALLPAPER) },
                onOpenAppLock = { onNavigate(LauncherRoute.APP_LOCK) }
            )

            Spacer(Modifier.height(14.dp))

            // Main Workspace Horizontal Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val pageSlots = uiState.homeItems.filter { it.pageIndex == page }
                HomeWorkspacePage(
                    slots = pageSlots,
                    uiState = uiState,
                    appsRepository = appsRepository,
                    onLaunchApp = onLaunchApp,
                    onOpenFolder = onOpenFolder,
                    onOpenDecoyCalculator = { onNavigate(LauncherRoute.DECOY_CALCULATOR) },
                    onOpenContextMenu = onOpenContextMenu
                )
            }

            // Minimal Page Indicator Dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(if (selected) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) Color.White else Color.White.copy(alpha = 0.42f)
                            )
                    )
                }
            }

            // Pixel Signature Search Pill (also supports #stealth# code)
            PixelSearchPill(
                query = searchQuery,
                onQueryChange = { q ->
                    searchQuery = q
                    if (onStealthSearchCheck(q)) {
                        searchQuery = ""
                    }
                },
                onOpenDrawerWithSearch = {
                    if (!onStealthSearchCheck(searchQuery)) {
                        onSetDrawerOpen(true)
                    } else {
                        searchQuery = ""
                    }
                },
                onOpenAiWallpaper = { onNavigate(LauncherRoute.AI_WALLPAPER) },
                onOpenSettings = { onNavigate(LauncherRoute.SETTINGS) }
            )

            Spacer(Modifier.height(12.dp))

            // ColorOS × Pixel Frosted Glass Dock
            FrostedDockBar(
                dockItems = uiState.dockItems,
                uiState = uiState,
                appsRepository = appsRepository,
                onLaunchApp = onLaunchApp,
                onOpenContextMenu = onOpenContextMenu
            )
        }

        // Slide-up App Drawer Overlay
        AnimatedVisibility(
            visible = uiState.drawerOpen,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            AppDrawerOverlay(
                initialQuery = searchQuery,
                uiState = uiState,
                appsRepository = appsRepository,
                onQueryStealthCheck = {
                    val triggered = onStealthSearchCheck(it)
                    if (triggered) searchQuery = ""
                    triggered
                },
                onLaunchApp = onLaunchApp,
                onLongPressApp = { onOpenContextMenu(it, null) },
                onDismiss = {
                    searchQuery = ""
                    onSetDrawerOpen(false)
                }
            )
        }

        // ColorOS Large Folder Expanded Dialog
        if (expandedFolder != null) {
            val latestFolder = uiState.folders[expandedFolder.id] ?: expandedFolder
            LargeFolderExpandedDialog(
                folder = latestFolder,
                uiState = uiState,
                appsRepository = appsRepository,
                onLaunchApp = onLaunchApp,
                onRemoveApp = { pkg -> onRemoveAppFromFolder(latestFolder.id, pkg) },
                onRename = { title -> onRenameFolder(latestFolder.id, title) },
                onDismiss = onDismissFolder
            )
        }

        // App Long-press Context Menu
        if (contextMenuTarget != null) {
            val (targetApp, homeSlotId) = contextMenuTarget
            AppContextMenuSheet(
                app = targetApp,
                homeSlotId = homeSlotId,
                isLocked = uiState.locks[targetApp.packageName]?.locked == true,
                hasSchedule = uiState.schedules[targetApp.packageName]?.enabled == true,
                folders = uiState.folders.values.toList(),
                onLaunch = {
                    onDismissContextMenu()
                    onLaunchApp(targetApp.packageName)
                },
                onOpenTimeControl = {
                    onDismissContextMenu()
                    onNavigate(LauncherRoute.TIME_CONTROL)
                },
                onToggleLock = { lock ->
                    onDismissContextMenu()
                    onToggleLock(targetApp.packageName, lock)
                },
                onHideApp = {
                    onDismissContextMenu()
                    onHideApp(targetApp.packageName)
                },
                onAddToFolder = { folderId ->
                    onDismissContextMenu()
                    onAddAppToFolder(folderId, targetApp.packageName)
                },
                onRemoveFromHome = {
                    onDismissContextMenu()
                    if (homeSlotId != null) onRemoveFromHome(homeSlotId)
                },
                onOpenInfo = {
                    onDismissContextMenu()
                    onOpenAppInfo(targetApp.packageName)
                },
                onDismiss = onDismissContextMenu
            )
        }
    }
}

@Composable
private fun FluidGlanceHeader(
    uiState: HomeUiState,
    onOpenTimeControl: () -> Unit,
    onOpenAiWallpaper: () -> Unit,
    onOpenAppLock: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val dateFmt = remember { DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Signature ColorOS Fluid Cloud pill
        Row(
            modifier = Modifier
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = uiState.now.format(timeFmt),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Light,
                    color = glass.onWallpaper,
                    letterSpacing = (-1).sp
                )
                Text(
                    text = "${uiState.now.format(dateFmt)} · 安心控",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.onWallpaperMuted
                )
            }

            // Fluid Cloud status capsule
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = glass.surface,
                modifier = Modifier
                    .border(1.dp, glass.border, RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenTimeControl)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (uiState.blockedCountNow > 0) glass.warnAmber else glass.okGreen)
                    )
                    Column {
                        Text(
                            text = if (uiState.blockedCountNow > 0) {
                                "${uiState.blockedCountNow} 款应用休息中"
                            } else {
                                "守护运行中"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.onWallpaper,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "已加密 ${uiState.lockedCount} 款",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.onWallpaperMuted
                        )
                    }
                }
            }
        }

        // Quick action micro-chips row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickGlanceChip(
                icon = Icons.Rounded.Schedule,
                label = "时段控制",
                onClick = onOpenTimeControl,
                modifier = Modifier.weight(1f)
            )
            QuickGlanceChip(
                icon = Icons.Rounded.Lock,
                label = "加密访问",
                onClick = onOpenAppLock,
                modifier = Modifier.weight(1f)
            )
            QuickGlanceChip(
                icon = Icons.Rounded.AutoAwesome,
                label = "AI 壁纸",
                onClick = onOpenAiWallpaper,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickGlanceChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(glass.surface)
            .border(0.8.dp, glass.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = glass.onWallpaper,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = glass.onWallpaper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeWorkspacePage(
    slots: List<HomeSlotItem>,
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onLaunchApp: (String) -> Unit,
    onOpenFolder: (LargeFolder) -> Unit,
    onOpenDecoyCalculator: () -> Unit,
    onOpenContextMenu: (InstalledApp, Long?) -> Unit
) {
    val cols = uiState.settings.gridSpec.columns
    val foldersOnPage = slots.filter { it.type == HomeItemType.LARGE_FOLDER }
        .mapNotNull { slot -> uiState.folders[slot.folderId]?.let { slot to it } }
    val appsOnPage = slots.filter { it.type == HomeItemType.APP || it.type == HomeItemType.DECOY_CALCULATOR }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ColorOS signature 2-up Large Folders row
        if (foldersOnPage.isNotEmpty()) {
            foldersOnPage.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { (_, folder) ->
                        LargeFolderCard(
                            folder = folder,
                            uiState = uiState,
                            appsRepository = appsRepository,
                            onLaunchApp = onLaunchApp,
                            onExpandFolder = { onOpenFolder(folder) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // Standard App Icon Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            userScrollEnabled = false
        ) {
            items(appsOnPage, key = { it.id }) { slot ->
                if (slot.type == HomeItemType.DECOY_CALCULATOR) {
                    DecoyCalculatorShortcutTile(onClick = onOpenDecoyCalculator)
                } else {
                    val pkg = slot.packageName ?: return@items
                    val app = uiState.visibleApps.firstOrNull { it.packageName == pkg } ?: return@items
                    HomeAppTile(
                        app = app,
                        slotId = slot.id,
                        uiState = uiState,
                        appsRepository = appsRepository,
                        onLaunch = { onLaunchApp(pkg) },
                        onLongPress = { onOpenContextMenu(app, slot.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LargeFolderCard(
    folder: LargeFolder,
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onLaunchApp: (String) -> Unit,
    onExpandFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val previewApps = folder.appPackages.take(3)
    val hasOverflow = folder.appPackages.size > 3

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = glass.surface,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .border(1.dp, glass.border, RoundedCornerShape(28.dp))
                .clickable(onClick = onExpandFolder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (i in 0..1) {
                        val pkg = previewApps.getOrNull(i)
                        if (pkg != null) {
                            FolderMiniAppIcon(pkg, uiState, appsRepository, onLaunchApp)
                        } else {
                            Spacer(Modifier.size(52.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pkg2 = previewApps.getOrNull(2)
                    if (pkg2 != null) {
                        FolderMiniAppIcon(pkg2, uiState, appsRepository, onLaunchApp)
                    } else {
                        Spacer(Modifier.size(52.dp))
                    }

                    // Bottom-right expand indicator (ColorOS signature)
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onExpandFolder),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasOverflow) {
                            Text(
                                text = "+${folder.appPackages.size - 3}",
                                color = glass.onWallpaper,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = "展开文件夹",
                                tint = glass.onWallpaperMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = folder.title,
            style = MaterialTheme.typography.labelMedium,
            color = glass.onWallpaper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FolderMiniAppIcon(
    packageName: String,
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onLaunchApp: (String) -> Unit
) {
    val rule = uiState.schedules[packageName]
    val eval = TimeWindowEvaluator.evaluate(rule, uiState.now)
    val locked = uiState.locks[packageName]?.locked == true

    AppIconView(
        packageName = packageName,
        appsRepository = appsRepository,
        size = 52.dp,
        isBlockedBySchedule = rule?.enabled == true && !eval.isAllowed,
        hasScheduleRule = rule?.enabled == true,
        isLocked = locked,
        showBadges = true,
        modifier = Modifier.clickable { onLaunchApp(packageName) }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppTile(
    app: InstalledApp,
    slotId: Long?,
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val rule = uiState.schedules[app.packageName]
    val eval = TimeWindowEvaluator.evaluate(rule, uiState.now)
    val locked = uiState.locks[app.packageName]?.locked == true

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onLaunch,
                onLongClick = onLongPress
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconView(
            packageName = app.packageName,
            appsRepository = appsRepository,
            size = 54.dp,
            isBlockedBySchedule = rule?.enabled == true && !eval.isAllowed,
            hasScheduleRule = rule?.enabled == true,
            isLocked = locked
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = glass.onWallpaper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DecoyCalculatorShortcutTile(onClick: () -> Unit) {
    val glass = LocalGlassTokens.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF3E638E), Color(0xFF1E324B)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = "计算器",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = "计算器",
            style = MaterialTheme.typography.labelSmall,
            color = glass.onWallpaper,
            maxLines = 1
        )
    }
}

@Composable
private fun PixelSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenDrawerWithSearch: () -> Unit,
    onOpenAiWallpaper: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val glass = LocalGlassTokens.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = glass.surfaceStrong,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .border(1.dp, glass.border, RoundedCornerShape(28.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "搜索",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(22.dp)
                    .clickable(onClick = onOpenDrawerWithSearch)
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "搜索应用 · 上滑抽屉",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onOpenDrawerWithSearch)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onOpenDrawerWithSearch() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(onClick = onOpenAiWallpaper, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI 壁纸",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "设置",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FrostedDockBar(
    dockItems: List<HomeSlotItem>,
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onLaunchApp: (String) -> Unit,
    onOpenContextMenu: (InstalledApp, Long?) -> Unit
) {
    val glass = LocalGlassTokens.current
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = glass.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, glass.border, RoundedCornerShape(30.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            dockItems.take(5).forEach { slot ->
                val pkg = slot.packageName ?: return@forEach
                val app = uiState.visibleApps.firstOrNull { it.packageName == pkg } ?: return@forEach
                val rule = uiState.schedules[pkg]
                val eval = TimeWindowEvaluator.evaluate(rule, uiState.now)
                val locked = uiState.locks[pkg]?.locked == true

                AppIconView(
                    packageName = pkg,
                    appsRepository = appsRepository,
                    size = 52.dp,
                    isBlockedBySchedule = rule?.enabled == true && !eval.isAllowed,
                    hasScheduleRule = rule?.enabled == true,
                    isLocked = locked,
                    modifier = Modifier.combinedClickable(
                        onClick = { onLaunchApp(pkg) },
                        onLongClick = { onOpenContextMenu(app, slot.id) }
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerOverlay(
    initialQuery: String,
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onQueryStealthCheck: (String) -> Boolean,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var filterTab by remember { mutableIntStateOf(0) } // 0=all, 1=scheduled, 2=locked

    val filteredApps = remember(uiState.visibleApps, query, filterTab, uiState.schedules, uiState.locks) {
        uiState.visibleApps.filter { app ->
            val matchQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchFilter = when (filterTab) {
                1 -> uiState.schedules[app.packageName]?.enabled == true
                2 -> uiState.locks[app.packageName]?.locked == true
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { newVal ->
                        query = newVal
                        if (onQueryStealthCheck(newVal)) {
                            query = ""
                        }
                    },
                    placeholder = { Text("搜索全部应用（或输入 #暗码#）") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "关闭抽屉")
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterTab == 0,
                    onClick = { filterTab = 0 },
                    label = { Text("全部 (${uiState.visibleApps.size})") }
                )
                FilterChip(
                    selected = filterTab == 1,
                    onClick = { filterTab = 1 },
                    label = { Text("时段受控") }
                )
                FilterChip(
                    selected = filterTab == 2,
                    onClick = { filterTab = 2 },
                    label = { Text("已加密") }
                )
            }

            Spacer(Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(uiState.settings.gridSpec.columns),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val rule = uiState.schedules[app.packageName]
                    val eval = TimeWindowEvaluator.evaluate(rule, uiState.now)
                    val locked = uiState.locks[app.packageName]?.locked == true

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { onLongPressApp(app) }
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppIconView(
                            packageName = app.packageName,
                            appsRepository = appsRepository,
                            size = 54.dp,
                            isBlockedBySchedule = rule?.enabled == true && !eval.isAllowed,
                            hasScheduleRule = rule?.enabled == true,
                            isLocked = locked
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LargeFolderExpandedDialog(
    folder: LargeFolder,
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onLaunchApp: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingTitle by remember { mutableStateOf(false) }
    var draftTitle by remember(folder.title) { mutableStateOf(folder.title) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            tonalElevation = 8.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (editingTitle) {
                        OutlinedTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            onRename(draftTitle)
                            editingTitle = false
                        }) { Text("保存") }
                    } else {
                        Text(
                            text = folder.title,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { editingTitle = true }
                        )
                        IconButton(onClick = { editingTitle = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "重命名")
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                if (folder.appPackages.isEmpty()) {
                    Text(
                        text = "文件夹暂无应用，长按桌面图标可添加到这里",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(260.dp)
                    ) {
                        items(folder.appPackages, key = { it }) { pkg ->
                            val app = uiState.allApps.firstOrNull { it.packageName == pkg }
                            val label = app?.label ?: appsRepository.getLabel(pkg)
                            val rule = uiState.schedules[pkg]
                            val eval = TimeWindowEvaluator.evaluate(rule, uiState.now)
                            val locked = uiState.locks[pkg]?.locked == true

                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = { onLaunchApp(pkg) },
                                        onLongClick = { onRemoveApp(pkg) }
                                    )
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AppIconView(
                                    packageName = pkg,
                                    appsRepository = appsRepository,
                                    size = 52.dp,
                                    isBlockedBySchedule = rule?.enabled == true && !eval.isAllowed,
                                    hasScheduleRule = rule?.enabled == true,
                                    isLocked = locked
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "长按文件夹内图标可移出",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppContextMenuSheet(
    app: InstalledApp,
    homeSlotId: Long?,
    isLocked: Boolean,
    hasSchedule: Boolean,
    folders: List<LargeFolder>,
    onLaunch: () -> Unit,
    onOpenTimeControl: () -> Unit,
    onToggleLock: (Boolean) -> Unit,
    onHideApp: () -> Unit,
    onAddToFolder: (Long) -> Unit,
    onRemoveFromHome: () -> Unit,
    onOpenInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(app.label, style = MaterialTheme.typography.titleMedium)
                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("打开应用") },
                leadingContent = { Icon(Icons.Rounded.OpenInNew, null) },
                modifier = Modifier.clickable(onClick = onLaunch)
            )
            ListItem(
                headlineContent = { Text(if (hasSchedule) "编辑可用时段规则" else "设置可用时段控制") },
                leadingContent = { Icon(Icons.Rounded.Schedule, null) },
                modifier = Modifier.clickable(onClick = onOpenTimeControl)
            )
            ListItem(
                headlineContent = { Text(if (isLocked) "解除加密访问锁" else "开启加密访问锁") },
                leadingContent = { Icon(Icons.Rounded.Lock, null) },
                modifier = Modifier.clickable { onToggleLock(!isLocked) }
            )
            ListItem(
                headlineContent = { Text("移入隐蔽空间（桌面隐藏）") },
                leadingContent = { Icon(Icons.Rounded.VisibilityOff, null) },
                modifier = Modifier.clickable(onClick = onHideApp)
            )
            folders.forEach { folder ->
                if (app.packageName !in folder.appPackages) {
                    ListItem(
                        headlineContent = { Text("加入大文件夹「${folder.title}」") },
                        leadingContent = { Icon(Icons.Rounded.FolderOpen, null) },
                        modifier = Modifier.clickable { onAddToFolder(folder.id) }
                    )
                }
            }
            if (homeSlotId != null) {
                ListItem(
                    headlineContent = { Text("从主屏幕移除") },
                    leadingContent = { Icon(Icons.Rounded.DeleteOutline, null) },
                    modifier = Modifier.clickable(onClick = onRemoveFromHome)
                )
            }
            ListItem(
                headlineContent = { Text("应用详情") },
                leadingContent = { Icon(Icons.Rounded.Info, null) },
                modifier = Modifier.clickable(onClick = onOpenInfo)
            )
        }
    }
}
