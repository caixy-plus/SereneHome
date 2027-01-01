package com.anxinkong.launcher.data.model

enum class HomeItemType {
    APP,
    LARGE_FOLDER,
    DECOY_CALCULATOR
}

enum class RelockPolicy(val label: String, val timeoutMs: Long?) {
    IMMEDIATE("离开即锁", 0L),
    ONE_MIN("1 分钟后", 60_000L),
    FIVE_MIN("5 分钟后", 300_000L),
    SCREEN_OFF("息屏后重锁", null)
}

enum class GridSpec(val label: String, val columns: Int, val rows: Int) {
    GRID_4X5("4 × 5 舒展", 4, 5),
    GRID_5X5("5 × 5 均衡", 5, 5),
    GRID_5X6("5 × 6 紧凑", 5, 6);

    val slotsPerPage: Int
        get() = columns * rows
}

data class HomeSlotItem(
    val id: Long,
    val type: HomeItemType,
    val pageIndex: Int,
    val position: Int,
    val packageName: String? = null,
    val folderId: Long? = null,
    val isDock: Boolean = false
)

data class LargeFolder(
    val id: Long,
    val title: String,
    val appPackages: List<String>
)
