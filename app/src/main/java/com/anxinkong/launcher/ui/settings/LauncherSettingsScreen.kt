package com.anxinkong.launcher.ui.settings

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.anxinkong.launcher.BuildConfig
import com.anxinkong.launcher.data.model.GridSpec
import com.anxinkong.launcher.service.AppGuardAccessibilityService
import com.anxinkong.launcher.ui.home.HomeUiState
import com.anxinkong.launcher.ui.home.LauncherRoute

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherSettingsScreen(
    uiState: HomeUiState,
    onSelectGrid: (GridSpec) -> Unit,
    onCreateLargeFolder: (String) -> Unit,
    onNavigate: (LauncherRoute) -> Unit,
    onRequestStealthSpace: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
    var showFolderDialog by remember { mutableStateOf(false) }
    var folderTitle by remember { mutableStateOf("") }
    val guardActive = remember { AppGuardAccessibilityService.isServiceEnabled(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("安心控 · 桌面设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    ListItem(
                        headlineContent = { Text("设为系统默认桌面") },
                        supportingContent = { Text("在 Pixel 8 Pro 上按主页键直达安心控") },
                        leadingContent = { Icon(Icons.Rounded.Home, null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.clickable {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val roleManager = context.getSystemService(RoleManager::class.java)
                                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                                    runCatching {
                                        roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                                    }
                                    return@clickable
                                }
                            }
                            runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                        }
                    )
                    ListItem(
                        headlineContent = { Text("无障碍应用守护") },
                        supportingContent = { Text(if (guardActive) "已开启 · 全局拦截生效中" else "未开启 · 点击前往授权") },
                        leadingContent = { Icon(Icons.Rounded.Security, null) },
                        modifier = Modifier.clickable {
                            runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("桌面网格密度", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GridSpec.entries.forEach { spec ->
                            FilterChip(
                                selected = uiState.settings.gridSpec == spec,
                                onClick = { onSelectGrid(spec) },
                                label = { Text(spec.label) }
                            )
                        }
                    }
                    ListItem(
                        headlineContent = { Text("新建 ColorOS 大文件夹") },
                        supportingContent = { Text("支持图标直达与毛玻璃展开") },
                        leadingContent = { Icon(Icons.Rounded.CreateNewFolder, null) },
                        modifier = Modifier.clickable {
                            folderTitle = ""
                            showFolderDialog = true
                        }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    ListItem(
                        headlineContent = { Text("所有应用可用时段控制") },
                        supportingContent = { Text("支持跨夜时段、工作日/周末规则与预设") },
                        leadingContent = { Icon(Icons.Rounded.Schedule, null) },
                        modifier = Modifier.clickable { onNavigate(LauncherRoute.TIME_CONTROL) }
                    )
                    ListItem(
                        headlineContent = { Text("应用加密访问") },
                        supportingContent = { Text("PIN + 指纹解锁、重锁时机与防暴力破解") },
                        leadingContent = { Icon(Icons.Rounded.Lock, null) },
                        modifier = Modifier.clickable { onNavigate(LauncherRoute.APP_LOCK) }
                    )
                    ListItem(
                        headlineContent = { Text("隐蔽空间") },
                        supportingContent = { Text("隐藏私密应用 · #暗码# / 双指外扩 / 伪装计算器") },
                        leadingContent = { Icon(Icons.Rounded.VisibilityOff, null) },
                        modifier = Modifier.clickable(onClick = onRequestStealthSpace)
                    )
                    ListItem(
                        headlineContent = { Text("智能 AI 壁纸工坊") },
                        supportingContent = { Text("本地 6 大风格秒出 + Gemini / OpenAI 云端生图") },
                        leadingContent = { Icon(Icons.Rounded.AutoAwesome, null) },
                        modifier = Modifier.clickable { onNavigate(LauncherRoute.AI_WALLPAPER) }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                ListItem(
                    headlineContent = { Text("关于 安心控") },
                    supportingContent = {
                        Text("版本 ${BuildConfig.VERSION_NAME} · 专为 Pixel 8 Pro 打造的 Material You × ColorOS 桌面")
                    },
                    leadingContent = { Icon(Icons.Rounded.Info, null) }
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("新建大文件夹") },
            text = {
                OutlinedTextField(
                    value = folderTitle,
                    onValueChange = { folderTitle = it },
                    label = { Text("文件夹名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreateLargeFolder(folderTitle.ifBlank { "新建大文件夹" })
                    showFolderDialog = false
                }) { Text("创建") }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("取消") }
            }
        )
    }
}
