package com.anxinkong.launcher.ui.stealth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Pinch
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anxinkong.launcher.data.repo.InstalledAppsRepository
import com.anxinkong.launcher.ui.components.AppIconView
import com.anxinkong.launcher.ui.home.HomeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StealthSpaceScreen(
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onLaunchApp: (String) -> Unit,
    onHideApp: (String) -> Unit,
    onUnhideApp: (String) -> Unit,
    onSetupStealthCode: () -> Unit,
    onTogglePinchGesture: (Boolean) -> Unit,
    onToggleDecoyCalculator: (Boolean) -> Unit,
    onOpenDecoyCalculator: () -> Unit,
    onBack: () -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    val hiddenApps = remember(uiState.allApps, uiState.hiddenPackages) {
        uiState.allApps.filter { it.packageName in uiState.hiddenPackages }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("隐蔽空间 · 防截屏保护") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showPicker = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "添加隐藏应用")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Entry configuration card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "隐蔽入口方式",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ListItem(
                        headlineContent = { Text(if (uiState.settings.hasStealthCodeConfigured) "修改隐蔽暗码" else "设置隐蔽暗码") },
                        supportingContent = { Text("在桌面/抽屉搜索框输入 #暗码# 直达") },
                        leadingContent = { Icon(Icons.Rounded.Key, null) },
                        modifier = Modifier.clickable(onClick = onSetupStealthCode)
                    )
                    ListItem(
                        headlineContent = { Text("双指外扩手势进入") },
                        supportingContent = { Text("在主屏双指张开触发解锁") },
                        leadingContent = { Icon(Icons.Rounded.Pinch, null) },
                        trailingContent = {
                            Switch(
                                checked = uiState.settings.stealthPinchEnabled,
                                onCheckedChange = onTogglePinchGesture
                            )
                        }
                    )
                    ListItem(
                        headlineContent = { Text("伪装计算器桌面入口") },
                        supportingContent = { Text("在桌面添加真实计算器，输入暗码按 = 进入") },
                        leadingContent = { Icon(Icons.Rounded.Calculate, null) },
                        trailingContent = {
                            Switch(
                                checked = uiState.settings.decoyCalculatorEnabled,
                                onCheckedChange = onToggleDecoyCalculator
                            )
                        },
                        modifier = Modifier.clickable {
                            if (uiState.settings.decoyCalculatorEnabled) onOpenDecoyCalculator()
                        }
                    )
                }
            }

            Text(
                text = "已隐藏应用（${hiddenApps.size}）",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (hiddenApps.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("暂无隐藏应用", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "点击右下角 + 或在桌面长按应用即可移入此空间",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(hiddenApps, key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .clickable { onLaunchApp(app.packageName) }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppIconView(
                                packageName = app.packageName,
                                appsRepository = appsRepository,
                                size = 54.dp,
                                showBadges = false
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier
                                    .clickable { onUnhideApp(app.packageName) }
                                    .padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.RestoreFromTrash,
                                    contentDescription = "恢复显示",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    "移出",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        val candidates = uiState.visibleApps
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("选择要隐藏的应用") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(candidates, key = { it.packageName }) { app ->
                        ListItem(
                            headlineContent = { Text(app.label) },
                            supportingContent = { Text(app.packageName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingContent = {
                                AppIconView(
                                    packageName = app.packageName,
                                    appsRepository = appsRepository,
                                    size = 38.dp,
                                    showBadges = false
                                )
                            },
                            modifier = Modifier.clickable {
                                onHideApp(app.packageName)
                                showPicker = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text("关闭") }
            }
        )
    }
}
