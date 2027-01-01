package com.anxinkong.launcher.ui.control

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.anxinkong.launcher.data.model.RelockPolicy
import com.anxinkong.launcher.data.repo.InstalledAppsRepository
import com.anxinkong.launcher.ui.components.AppIconView
import com.anxinkong.launcher.ui.home.HomeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockManagerScreen(
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onToggleAppLock: (String, Boolean) -> Unit,
    onBatchLock: (Collection<String>, Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onChangeRelockPolicy: (RelockPolicy) -> Unit,
    onSetupMasterPin: () -> Unit,
    onBack: () -> Unit
) {
    var search by remember { mutableStateOf("") }

    val filtered = remember(uiState.allApps, search) {
        uiState.allApps.filter {
            search.isBlank() ||
                it.label.contains(search, ignoreCase = true) ||
                it.packageName.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("应用加密访问") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ListItem(
                            headlineContent = { Text(if (uiState.settings.hasPinConfigured) "修改主解锁密码" else "设置主解锁密码（必需）") },
                            supportingContent = { Text("PBKDF2 慢哈希 + 防暴力破解 30 秒锁定") },
                            leadingContent = { Icon(Icons.Rounded.Key, null) },
                            modifier = Modifier.clickable(onClick = onSetupMasterPin)
                        )
                        ListItem(
                            headlineContent = { Text("指纹 / 生物识别快捷解锁") },
                            supportingContent = { Text("Pixel 超声/光学指纹秒开") },
                            leadingContent = { Icon(Icons.Rounded.Fingerprint, null) },
                            trailingContent = {
                                Switch(
                                    checked = uiState.settings.biometricEnabled,
                                    onCheckedChange = onToggleBiometric
                                )
                            }
                        )
                        Text(
                            text = "重新上锁时机",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RelockPolicy.entries.forEach { policy ->
                                FilterChip(
                                    selected = uiState.settings.relockPolicy == policy,
                                    onClick = { onChangeRelockPolicy(policy) },
                                    label = { Text(policy.label) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onBatchLock(
                                uiState.allApps.filterNot { it.isSystemApp }.map { it.packageName },
                                true
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("锁定第三方应用")
                    }
                    OutlinedButton(
                        onClick = { onBatchLock(uiState.locks.keys.toList(), false) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("全部解锁")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("搜索应用") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            items(filtered, key = { it.packageName }) { app ->
                val locked = uiState.locks[app.packageName]?.locked == true
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconView(
                            packageName = app.packageName,
                            appsRepository = appsRepository,
                            size = 42.dp,
                            isLocked = locked,
                            showBadges = false
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (locked) "已开启加密保护" else "未锁定",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (locked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = locked,
                            onCheckedChange = { onToggleAppLock(app.packageName, it) }
                        )
                    }
                }
            }
        }
    }
}
