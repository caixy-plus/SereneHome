package com.anxinkong.launcher.data.model

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isSystemApp: Boolean = false
)
