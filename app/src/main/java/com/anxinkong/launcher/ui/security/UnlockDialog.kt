package com.anxinkong.launcher.ui.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.anxinkong.launcher.data.security.PinVerifyResult
import kotlinx.coroutines.delay

@Composable
fun PinVerifyDialog(
    title: String,
    subtitle: String,
    useBiometric: Boolean,
    onVerifyPin: (String) -> PinVerifyResult,
    onBiometricSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds -= 1
            if (lockoutSeconds == 0) errorText = null
        }
    }

    val triggerBiometric: () -> Unit = {
        val activity = context as? FragmentActivity
        if (activity != null && canUseBiometric(activity)) {
            showBiometricPrompt(
                activity = activity,
                title = title,
                subtitle = subtitle,
                onSuccess = onBiometricSuccess
            )
        }
    }

    LaunchedEffect(useBiometric) {
        if (useBiometric) triggerBiometric()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            tonalElevation = 10.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭")
                    }
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))
                PinDotsRow(length = input.length.coerceAtMost(6), maxDots = 6)

                Spacer(Modifier.height(10.dp))
                Text(
                    text = when {
                        lockoutSeconds > 0 -> "尝试次数过多，请 ${lockoutSeconds} 秒后再试"
                        errorText != null -> errorText!!
                        else -> "输入 4–6 位数字密码"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (lockoutSeconds > 0 || errorText != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                Spacer(Modifier.height(16.dp))
                NumericKeypad(
                    enabled = lockoutSeconds == 0,
                    showBiometricKey = useBiometric,
                    onDigit = { digit ->
                        if (input.length < 6) {
                            input += digit
                            errorText = null
                        }
                    },
                    onBackspace = {
                        if (input.isNotEmpty()) input = input.dropLast(1)
                    },
                    onBiometric = triggerBiometric
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消")
                    }
                    TextButton(
                        enabled = lockoutSeconds == 0 && input.length >= 4,
                        onClick = {
                            when (val res = onVerifyPin(input)) {
                                is PinVerifyResult.Success -> Unit
                                is PinVerifyResult.Failure -> {
                                    errorText = "密码错误，还可尝试 ${res.attemptsRemaining} 次"
                                    input = ""
                                }
                                is PinVerifyResult.LockedOut -> {
                                    lockoutSeconds = res.secondsRemaining
                                    input = ""
                                }
                                is PinVerifyResult.NotConfigured -> {
                                    errorText = "尚未设置主密码"
                                }
                            }
                        }
                    ) {
                        Text("确认解锁", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun PinSetupDialog(
    isStealthCode: Boolean,
    onComplete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) } // 0 = enter, 1 = confirm
    var firstPin by remember { mutableStateOf("") }
    var currentInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val title = if (isStealthCode) {
        if (step == 0) "设置隐蔽空间暗码" else "再次确认暗码"
    } else {
        if (step == 0) "设置安心控主密码" else "再次确认主密码"
    }
    val subtitle = if (isStealthCode) {
        "可在搜索栏输入 #暗码# 或在伪装计算器按 = 进入"
    } else {
        "用于解锁加密应用、进入隐蔽空间与临时放行"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            tonalElevation = 10.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                PinDotsRow(length = currentInput.length, maxDots = 6)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = errorText ?: "支持 4–6 位数字",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                NumericKeypad(
                    enabled = true,
                    showBiometricKey = false,
                    onDigit = { digit ->
                        if (currentInput.length < 6) {
                            currentInput += digit
                            errorText = null
                        }
                    },
                    onBackspace = {
                        if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
                    },
                    onBiometric = {}
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(
                        enabled = currentInput.length >= 4,
                        onClick = {
                            if (step == 0) {
                                firstPin = currentInput
                                currentInput = ""
                                step = 1
                            } else if (currentInput == firstPin) {
                                onComplete(currentInput)
                            } else {
                                errorText = "两次输入不一致，请重试"
                                currentInput = ""
                                step = 0
                                firstPin = ""
                            }
                        }
                    ) {
                        Text(if (step == 0) "下一步" else "保存", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDotsRow(length: Int, maxDots: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (i in 0 until maxDots) {
            val filled = i < length
            val color by animateColorAsState(
                targetValue = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                label = "dotColor"
            )
            Box(
                modifier = Modifier
                    .size(if (filled) 14.dp else 12.dp)
                    .clip(CircleShape)
                    .background(if (filled) color else MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.5.dp, color, CircleShape)
            )
        }
    }
}

@Composable
private fun NumericKeypad(
    enabled: Boolean,
    showBiometricKey: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometric: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { digit ->
                    KeypadButton(enabled = enabled, onClick = { onDigit(digit) }) {
                        Text(digit, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            if (showBiometricKey) {
                KeypadButton(enabled = true, onClick = onBiometric) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "指纹解锁",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                Spacer(Modifier.size(68.dp))
            }
            KeypadButton(enabled = enabled, onClick = { onDigit("0") }) {
                Text("0", fontSize = 24.sp, fontWeight = FontWeight.Medium)
            }
            KeypadButton(enabled = enabled, onClick = onBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "删除",
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun KeypadButton(
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun canUseBiometric(activity: FragmentActivity): Boolean {
    val manager = BiometricManager.from(activity)
    return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
        BiometricManager.BIOMETRIC_SUCCESS
}

private fun showBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText("使用密码")
        .build()
    runCatching { prompt.authenticate(info) }
}
