package com.juvenzhu.shortcutsidebar.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class SidebarLayoutStyle(val displayName: String, val description: String) {
    GRID_PANEL("Grid Side Panel", "Expandable side panel with rows & columns of shortcuts"),
    SLIM_DOCK("Slim Floating Dock", "Minimal single-column vertical strip along the edge"),
    RADIAL_PIE("Radial / Pie Menu", "Arc menu around the edge — swipe, drag to icon, release")
}

@Serializable
enum class TriggerMode(val displayName: String) {
    SWIPE_IN("Swipe inward"),
    TAP("Tap handle"),
    BOTH("Swipe or Tap")
}

@Serializable
enum class VisualThemeMode(val displayName: String) {
    MATERIAL_YOU("Material You (Dynamic)"),
    DARK_GLASS("Dark Translucent Glass"),
    CUSTOM("Custom Color & Opacity")
}

@Serializable
enum class EdgeSide(val displayName: String) {
    LEFT("Left Edge"),
    RIGHT("Right Edge")
}

@Serializable
enum class QuickToggleType(val displayName: String) {
    FLASHLIGHT("Flashlight"),
    WIFI_SETTINGS("Wi-Fi Panel"),
    BLUETOOTH_SETTINGS("Bluetooth"),
    VOLUME_PANEL("Volume"),
    SOUND_MODE("Ring / Vibrate")
}

@Serializable
enum class SystemActionType(val displayName: String) {
    BACK("Back"),
    HOME("Home"),
    RECENTS("Recents"),
    LOCK_SCREEN("Lock Screen"),
    SCREENSHOT("Screenshot"),
    NOTIFICATIONS("Notifications")
}

@Serializable
sealed class ShortcutItem {
    abstract val id: String
    abstract val label: String

    @Serializable
    @SerialName("app")
    data class AppShortcut(
        override val id: String = UUID.randomUUID().toString(),
        val packageName: String,
        override val label: String
    ) : ShortcutItem()

    @Serializable
    @SerialName("folder")
    data class FolderShortcut(
        override val id: String = UUID.randomUUID().toString(),
        override val label: String,
        val items: List<ShortcutItem> = emptyList()
    ) : ShortcutItem()

    @Serializable
    @SerialName("toggle")
    data class QuickToggleShortcut(
        override val id: String = UUID.randomUUID().toString(),
        val toggleType: QuickToggleType,
        override val label: String = toggleType.displayName
    ) : ShortcutItem()

    @Serializable
    @SerialName("system")
    data class SystemActionShortcut(
        override val id: String = UUID.randomUUID().toString(),
        val actionType: SystemActionType,
        override val label: String = actionType.displayName
    ) : ShortcutItem()
}

@Serializable
data class EdgeConfig(
    val side: EdgeSide,
    val enabled: Boolean = true,
    /** Normalized vertical center along screen height: 0.15f (top) .. 0.85f (bottom) */
    val verticalPositionFraction: Float = 0.50f,
    /** Clamped <= 196dp so Android's 200dp system gesture exclusion covers the full handle */
    val handleHeightDp: Int = 128,
    val handleWidthDp: Int = 20,
    val handleAlpha: Float = 0.45f,
    val triggerMode: TriggerMode = TriggerMode.BOTH,
    val layoutStyle: SidebarLayoutStyle = SidebarLayoutStyle.GRID_PANEL,
    val gridColumns: Int = 3,
    val showRecentApps: Boolean = false,
    val recentAppsCount: Int = 4,
    val items: List<ShortcutItem> = defaultEdgeItems()
)

fun defaultEdgeItems(): List<ShortcutItem> = listOf(
    ShortcutItem.QuickToggleShortcut(id = "default_flashlight", toggleType = QuickToggleType.FLASHLIGHT),
    ShortcutItem.QuickToggleShortcut(id = "default_wifi", toggleType = QuickToggleType.WIFI_SETTINGS),
    ShortcutItem.QuickToggleShortcut(id = "default_volume", toggleType = QuickToggleType.VOLUME_PANEL),
    ShortcutItem.QuickToggleShortcut(id = "default_bt", toggleType = QuickToggleType.BLUETOOTH_SETTINGS)
)

@Serializable
data class SidebarSettings(
    val serviceEnabled: Boolean = false,
    val startOnBoot: Boolean = true,
    val autoHideLandscape: Boolean = true,
    val hapticFeedback: Boolean = true,
    val visualTheme: VisualThemeMode = VisualThemeMode.MATERIAL_YOU,
    val customBgColorArgb: Long = 0xFF1C212E,
    val panelOpacity: Float = 0.90f,
    val iconSizeDp: Int = 46,
    val rightEdge: EdgeConfig = EdgeConfig(side = EdgeSide.RIGHT, enabled = true),
    val leftEdge: EdgeConfig = EdgeConfig(side = EdgeSide.LEFT, enabled = false),
    /** Optional read-only GitHub token for checking updates when the repo is private */
    val githubToken: String = ""
) {
    fun edge(side: EdgeSide): EdgeConfig = if (side == EdgeSide.LEFT) leftEdge else rightEdge

    fun withEdge(edge: EdgeConfig): SidebarSettings =
        if (edge.side == EdgeSide.LEFT) copy(leftEdge = edge) else copy(rightEdge = edge)
}
