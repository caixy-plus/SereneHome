package com.anxinkong.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anxinkong.launcher.data.repo.InstalledAppsRepository
import com.anxinkong.launcher.ui.theme.LocalGlassTokens

@Composable
fun AppIconView(
    packageName: String,
    appsRepository: InstalledAppsRepository,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    isBlockedBySchedule: Boolean = false,
    hasScheduleRule: Boolean = false,
    isLocked: Boolean = false,
    showBadges: Boolean = true
) {
    var iconBitmap by remember(packageName) {
        mutableStateOf<ImageBitmap?>(appsRepository.getCachedIcon(packageName))
    }

    LaunchedEffect(packageName) {
        if (iconBitmap == null) {
            iconBitmap = appsRepository.loadIcon(packageName)
        }
    }

    val grayscaleFilter = remember {
        val matrix = ColorMatrix().apply { setToSaturation(0.18f) }
        ColorFilter.colorMatrix(matrix)
    }
    val glass = LocalGlassTokens.current
    val cornerRadius = (size.value * 0.28f).dp

    Box(modifier = modifier.size(size)) {
        val bmp = iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (isBlockedBySchedule) 0.58f else 1f,
                colorFilter = if (isBlockedBySchedule) grayscaleFilter else null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerRadius))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(size * 0.5f)
                )
            }
        }

        if (showBadges && (isLocked || hasScheduleRule || isBlockedBySchedule)) {
            val badgeBg = when {
                isBlockedBySchedule -> glass.blockRed
                isLocked -> MaterialTheme.colorScheme.primary
                else -> glass.okGreen
            }
            val badgeIcon = when {
                isBlockedBySchedule -> Icons.Rounded.Schedule
                isLocked -> Icons.Rounded.Lock
                else -> Icons.Rounded.Schedule
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.5.dp, Color(0xCC111620), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(11.dp)
                        .padding(0.5.dp)
                )
            }
        }
    }
}
