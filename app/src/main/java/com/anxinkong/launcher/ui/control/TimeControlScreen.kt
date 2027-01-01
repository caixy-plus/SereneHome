package com.anxinkong.launcher.ui.control

import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.anxinkong.launcher.data.model.AppScheduleRule
import com.anxinkong.launcher.data.model.InstalledApp
import com.anxinkong.launcher.data.model.ScheduleMode
import com.anxinkong.launcher.data.model.SchedulePreset
import com.anxinkong.launcher.data.model.TimeWindow
import com.anxinkong.launcher.data.repo.InstalledAppsRepository
import com.anxinkong.launcher.domain.TimeWindowEvaluator
import com.anxinkong.launcher.service.AppGuardAccessibilityService
import com.anxinkong.launcher.ui.components.AppIconView
import com.anxinkong.launcher.ui.home.HomeUiState
import com.anxinkong.launcher.ui.theme.LocalGlassTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeControlScreen(
    uiState: HomeUiState,
    appsRepository: InstalledAppsRepository,
    onSaveSchedule: (AppScheduleRule) -> Unit,
    onRemoveSchedule: (String) -> Unit,
    onApplyPresetToAll: (SchedulePreset, Collection<String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalGlassTokens.current

    var guardEnabled by remember { mutableStateOf(AppGuardAccessibilityService.isServiceEnabled(context)) }
    var search by remember { mutableStateOf("") }
    var filterControlledOnly by remember { mutableStateOf(false) }
    var editingApp by remember { mutableStateOf<InstalledApp?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                guardEnabled = AppGuardAccessibilityService.isServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val filteredApps = remember(uiState.allApps, search, filterControlledOnly, uiState.schedules) {
        uiState.allApps.filter { app ->
            val matchQuery = search.isBlank() ||
                app.label.contains(search, ignoreCase = true) ||
                app.packageName.contains(search, ignoreCase = true)
            val matchFilter = !filterControlledOnly || uiState.schedules[app.packageName]?.enabled == true
            matchQuery && matchFilter
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("应用可用时段控制") },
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
            // Accessibility Guard Status Banner
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (guardEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (guardEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                            contentDescription = null,
                            tint = if (guardEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (guardEnabled) "全局无障碍守护已开启" else "建议开启无障碍守护",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (guardEnabled) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                }
                            )
                            Text(
                                text = if (guardEnabled) {
                                    "从通知栏、多任务切换同样会被安心控拦截"
                                } else {
                                    "点击前往系统设置开启「安心控 · 应用守护」"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (guardEnabled) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                }
                            )
                        }
                    }
                }
            }

            // Quick Presets Row (batch apply to non-system apps)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "一键应用预设到第三方应用",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SchedulePreset.entries.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.clickable {
                                    val targets = uiState.allApps
                                        .filterNot { it.isSystemApp }
                                        .map { it.packageName }
                                    if (targets.isNotEmpty()) {
                                        onApplyPresetToAll(preset, targets)
                                    }
                                }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(preset.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Search & Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("搜索应用名称或包名") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !filterControlledOnly,
                            onClick = { filterControlledOnly = false },
                            label = { Text("全部 (${uiState.allApps.size})") }
                        )
                        FilterChip(
                            selected = filterControlledOnly,
                            onClick = { filterControlledOnly = true },
                            label = { Text("已受控 (${uiState.schedules.values.count { it.enabled }})") }
                        )
                    }
                }
            }

            items(filteredApps, key = { it.packageName }) { app ->
                val rule = uiState.schedules[app.packageName]
                val eval = TimeWindowEvaluator.evaluate(rule, uiState.now)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingApp = app }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppIconView(
                            packageName = app.packageName,
                            appsRepository = appsRepository,
                            size = 44.dp,
                            isBlockedBySchedule = rule?.enabled == true && !eval.isAllowed,
                            hasScheduleRule = rule?.enabled == true,
                            showBadges = false
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (rule?.enabled == true) {
                                    "${eval.statusText} · ${eval.nextTransitionText}"
                                } else {
                                    "全天可用（点击配置时段）"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (rule?.enabled == true && !eval.isAllowed) {
                                    glass.blockRed
                                } else if (rule?.enabled == true) {
                                    glass.okGreen
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        rule?.enabled != true -> MaterialTheme.colorScheme.outlineVariant
                                        eval.isAllowed -> glass.okGreen
                                        else -> glass.blockRed
                                    }
                                )
                        )
                    }
                }
            }
        }
    }

    if (editingApp != null) {
        val target = editingApp!!
        ScheduleEditorSheet(
            app = target,
            initialRule = uiState.schedules[target.packageName],
            onSave = { rule ->
                onSaveSchedule(rule)
                editingApp = null
            },
            onRemove = {
                onRemoveSchedule(target.packageName)
                editingApp = null
            },
            onDismiss = { editingApp = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorSheet(
    app: InstalledApp,
    initialRule: AppScheduleRule?,
    onSave: (AppScheduleRule) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(initialRule?.enabled ?: true) }
    var mode by remember { mutableStateOf(initialRule?.mode ?: ScheduleMode.ALLOW_ONLY_IN_WINDOWS) }
    var allowOverride by remember { mutableStateOf(initialRule?.allowEmergencyOverride ?: true) }
    val windows = remember {
        mutableStateListOf<TimeWindow>().apply {
            if (initialRule != null && initialRule.windows.isNotEmpty()) {
                addAll(initialRule.windows)
            } else {
                add(TimeWindow(9 * 60, 21 * 60, TimeWindow.ALL_DAYS))
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.label, style = MaterialTheme.typography.headlineSmall)
                    Text("配置可用时段与跨夜拦截规则", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            // Mode selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScheduleMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = { mode = option },
                        label = { Text(option.label) }
                    )
                }
            }

            // Quick preset apply inside editor
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SchedulePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            mode = preset.mode
                            windows.clear()
                            windows.addAll(preset.windows)
                            enabled = true
                        },
                        label = { Text(preset.title) }
                    )
                }
            }

            // Windows editor
            windows.forEachIndexed { idx, w ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(16.dp))
                                TextButton(onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m -> windows[idx] = w.copy(startMinuteOfDay = h * 60 + m) },
                                        w.startMinuteOfDay / 60,
                                        w.startMinuteOfDay % 60,
                                        true
                                    ).show()
                                }) {
                                    Text(TimeWindow.formatMinute(w.startMinuteOfDay), fontWeight = FontWeight.SemiBold)
                                }
                                Text("至")
                                TextButton(onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m -> windows[idx] = w.copy(endMinuteOfDay = h * 60 + m) },
                                        w.endMinuteOfDay / 60,
                                        w.endMinuteOfDay % 60,
                                        true
                                    ).show()
                                }) {
                                    Text(TimeWindow.formatMinute(w.endMinuteOfDay), fontWeight = FontWeight.SemiBold)
                                }
                                if (w.isCrossMidnight) {
                                    Text(
                                        "次日",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (windows.size > 1) {
                                IconButton(onClick = { windows.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除时段")
                                }
                            }
                        }

                        // Weekday pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (day in 1..7) {
                                val selected = day in w.daysOfWeek
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                        .clickable {
                                            val updated = if (selected) w.daysOfWeek - day else w.daysOfWeek + day
                                            if (updated.isNotEmpty()) {
                                                windows[idx] = w.copy(daysOfWeek = updated)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = TimeWindow.DAY_LABELS[day] ?: "$day",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { windows.add(TimeWindow(19 * 60, 22 * 60, TimeWindow.ALL_DAYS)) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("添加时段区间")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("允许密码验证后临时解锁 5 分钟", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = allowOverride, onCheckedChange = { allowOverride = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialRule != null) {
                    OutlinedButton(
                        onClick = onRemove,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("清除规则")
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            AppScheduleRule(
                                packageName = app.packageName,
                                enabled = enabled,
                                mode = mode,
                                windows = windows.toList(),
                                allowEmergencyOverride = allowOverride
                            )
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("保存生效")
                }
            }
        }
    }
}
