package com.anxinkong.launcher.ui.wallpaper

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anxinkong.launcher.data.db.WallpaperHistoryEntity
import com.anxinkong.launcher.data.model.CloudAiConfig
import com.anxinkong.launcher.data.model.WallpaperEngineType
import com.anxinkong.launcher.data.model.WallpaperStyle
import com.anxinkong.launcher.data.model.WallpaperTarget
import com.anxinkong.launcher.data.repo.GeneratedWallpaper
import com.anxinkong.launcher.domain.PromptStyleAnalyzer
import com.anxinkong.launcher.ui.home.HomeUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiWallpaperScreen(
    uiState: HomeUiState,
    generated: GeneratedWallpaper?,
    isBusy: Boolean,
    history: List<WallpaperHistoryEntity>,
    onGenerate: (prompt: String, style: WallpaperStyle?, engine: WallpaperEngineType, randomize: Boolean) -> Unit,
    onApply: (WallpaperTarget) -> Unit,
    onLoadHistory: (WallpaperHistoryEntity) -> Unit,
    onDeleteHistory: (WallpaperHistoryEntity) -> Unit,
    onSaveCloudConfig: (CloudAiConfig) -> Unit,
    onSelectEngine: (WallpaperEngineType) -> Unit,
    onClearApiKey: () -> Unit,
    onToggleAutoWallpaper: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    var prompt by remember { mutableStateOf(PromptStyleAnalyzer.INSPIRATION_PROMPTS.first()) }
    var selectedStyle by remember { mutableStateOf<WallpaperStyle?>(null) }
    var showPreviewOverlay by remember { mutableStateOf(true) }
    var showCloudDialog by remember { mutableStateOf(false) }

    val activeEngine = uiState.settings.wallpaperEngineType

    LaunchedEffect(Unit) {
        if (generated == null) {
            onGenerate(prompt, selectedStyle, WallpaperEngineType.LOCAL_PROCEDURAL, false)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("智能 AI 壁纸工坊") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { showCloudDialog = true }) {
                        Icon(Icons.Rounded.Cloud, contentDescription = "云端 AI 设置")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Pixel 8 Pro Framed Live Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 42.dp)
                    .aspectRatio(9f / 19.5f)
                    .clip(RoundedCornerShape(34.dp))
                    .border(5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(34.dp))
                    .background(Color(0xFF0E141E))
                    .clickable { showPreviewOverlay = !showPreviewOverlay },
                contentAlignment = Alignment.Center
            ) {
                if (generated != null) {
                    Image(
                        bitmap = remember(generated.filePath) { generated.bitmap.asImageBitmap() },
                        contentDescription = "壁纸预览",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (showPreviewOverlay) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(10.dp))
                            Text("14:30", fontSize = 36.sp, fontWeight = FontWeight.Light, color = Color.White)
                            Text("12月31日 · 安心控", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                        }
                        // Simulated Pixel dock bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Color.White.copy(alpha = 0.65f))
                                )
                            }
                        }
                    }
                }

                if (isBusy) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x88000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }

            Text(
                text = "轻点预览图可切换桌面图标模拟",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // Prompt input + Inspiration chips
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("描述你想要的壁纸意境（支持中英文）") },
                trailingIcon = {
                    IconButton(onClick = {
                        prompt = PromptStyleAnalyzer.INSPIRATION_PROMPTS.random()
                        onGenerate(prompt, selectedStyle, activeEngine, true)
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "随机灵感")
                    }
                },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PromptStyleAnalyzer.INSPIRATION_PROMPTS.forEach { sample ->
                    FilterChip(
                        selected = prompt == sample,
                        onClick = { prompt = sample },
                        label = { Text(sample.take(8) + if (sample.length > 8) "…" else "") }
                    )
                }
            }

            // Style chips
            Text("视觉风格", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedStyle == null,
                    onClick = { selectedStyle = null },
                    label = { Text("AI 自动识别") }
                )
                WallpaperStyle.entries.forEach { st ->
                    FilterChip(
                        selected = selectedStyle == st,
                        onClick = { selectedStyle = st },
                        label = { Text(st.label) }
                    )
                }
            }

            // Engine selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WallpaperEngineType.entries.forEach { engine ->
                    FilterChip(
                        selected = activeEngine == engine,
                        onClick = {
                            if (engine != WallpaperEngineType.LOCAL_PROCEDURAL && !uiState.settings.hasApiKey) {
                                onSelectEngine(engine)
                                showCloudDialog = true
                            } else {
                                onSelectEngine(engine)
                            }
                        },
                        label = {
                            Text(
                                when (engine) {
                                    WallpaperEngineType.LOCAL_PROCEDURAL -> "本地秒出"
                                    WallpaperEngineType.CLOUD_GEMINI_IMAGEN -> "Gemini"
                                    WallpaperEngineType.CLOUD_OPENAI_COMPAT -> "OpenAI"
                                }
                            )
                        }
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showCloudDialog = true }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "配置 API")
                }
            }

            // Generate + Apply buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    enabled = !isBusy,
                    onClick = { onGenerate(prompt, selectedStyle, activeEngine, true) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("生成壁纸")
                }
                FilledTonalButton(
                    enabled = !isBusy && generated != null,
                    onClick = { onApply(WallpaperTarget.BOTH) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Wallpaper, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("设为双屏")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = !isBusy && generated != null,
                    onClick = { onApply(WallpaperTarget.HOME) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("仅设主屏") }
                OutlinedButton(
                    enabled = !isBusy && generated != null,
                    onClick = { onApply(WallpaperTarget.LOCK) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("仅设锁屏") }
            }

            // Auto wallpaper switch
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("每日智能换壁纸", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "根据早晚时段自动生成柔和 OLED 风格壁纸",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.settings.autoWallpaperEnabled,
                        onCheckedChange = onToggleAutoWallpaper
                    )
                }
            }

            // History gallery
            if (history.isNotEmpty()) {
                Text("最近生成", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(history, key = { it.id }) { item ->
                        val thumb = remember(item.filePath) {
                            val file = File(item.filePath)
                            if (file.exists()) {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 6 }
                                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                            } else null
                        }
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(150.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(listOf(Color(0xFF203048), Color(0xFF101824)))
                                )
                                .clickable { onLoadHistory(item) }
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb,
                                    contentDescription = item.prompt,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x88000000))
                                    .clickable { onDeleteHistory(item) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "删除",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = item.style.label,
                                fontSize = 10.sp,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color(0x66000000))
                                    .padding(vertical = 3.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showCloudDialog) {
        CloudAiConfigDialog(
            currentEngine = uiState.settings.wallpaperEngineType,
            currentBaseUrl = uiState.settings.apiBaseUrl,
            currentModel = uiState.settings.modelName,
            hasKey = uiState.settings.hasApiKey,
            onSave = { config ->
                onSaveCloudConfig(config)
                showCloudDialog = false
            },
            onClearKey = onClearApiKey,
            onDismiss = { showCloudDialog = false }
        )
    }
}

@Composable
private fun CloudAiConfigDialog(
    currentEngine: WallpaperEngineType,
    currentBaseUrl: String,
    currentModel: String,
    hasKey: Boolean,
    onSave: (CloudAiConfig) -> Unit,
    onClearKey: () -> Unit,
    onDismiss: () -> Unit
) {
    var engine by remember {
        mutableStateOf(
            if (currentEngine == WallpaperEngineType.LOCAL_PROCEDURAL) WallpaperEngineType.CLOUD_GEMINI_IMAGEN
            else currentEngine
        )
    }
    var baseUrl by remember { mutableStateOf(currentBaseUrl) }
    var model by remember { mutableStateOf(currentModel) }
    var apiKey by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("云端 AI 生图接口配置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "API Key 使用 Android Keystore AES-256-GCM 加密保存在本机，永不硬编码。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = engine == WallpaperEngineType.CLOUD_GEMINI_IMAGEN,
                        onClick = {
                            engine = WallpaperEngineType.CLOUD_GEMINI_IMAGEN
                            model = "imagen-3.0-generate-002"
                        },
                        label = { Text("Gemini Imagen") }
                    )
                    FilterChip(
                        selected = engine == WallpaperEngineType.CLOUD_OPENAI_COMPAT,
                        onClick = {
                            engine = WallpaperEngineType.CLOUD_OPENAI_COMPAT
                            model = "gpt-image-1"
                        },
                        label = { Text("OpenAI 兼容") }
                    )
                }
                if (engine == WallpaperEngineType.CLOUD_OPENAI_COMPAT) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("API Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("模型名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(if (hasKey) "新 API Key（留空保持不变）" else "API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasKey) {
                    TextButton(onClick = onClearKey) {
                        Text("清除已保存的 Key", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(CloudAiConfig(engine, baseUrl, model, apiKey))
            }) { Text("加密保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
