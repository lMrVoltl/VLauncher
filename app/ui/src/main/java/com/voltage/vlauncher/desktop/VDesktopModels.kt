package com.voltage.vlauncher.desktop

import java.util.UUID

enum class FolderSize(val subW: Int, val subH: Int, val label: String) {
    SMALL_1X1(2, 2, "1×1"),
    WIDE_2X1(4, 2, "2×1"),
    LARGE_2X2(4, 4, "2×2")
}

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String
)

sealed class DesktopItem {
    abstract val id: String
    abstract val page: Int
    abstract val subX: Int
    abstract val subY: Int
    abstract val subW: Int
    abstract val subH: Int

    data class AppItem(
        override val id: String = UUID.randomUUID().toString(),
        override val page: Int,
        override val subX: Int,
        override val subY: Int,
        val packageName: String,
        val activityName: String,
        val label: String
    ) : DesktopItem() {
        override val subW: Int = 2
        override val subH: Int = 2
    }

    data class FolderItem(
        override val id: String = UUID.randomUUID().toString(),
        override val page: Int,
        override val subX: Int,
        override val subY: Int,
        val title: String,
        val size: FolderSize = FolderSize.LARGE_2X2,
        val apps: List<InstalledApp>
    ) : DesktopItem() {
        override val subW: Int get() = size.subW
        override val subH: Int get() = size.subH
    }
}

data class DesktopState(
    val pageCount: Int = 2,
    val items: List<DesktopItem> = emptyList()
)
