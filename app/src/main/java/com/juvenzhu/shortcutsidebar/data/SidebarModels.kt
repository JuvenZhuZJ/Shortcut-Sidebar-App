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
    CUSTOM("Custom Colors")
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

/**
 * A reusable, named collection of shortcuts (e.g. "Default", "Work", "Media", "Gaming").
 * Can be assigned to either edge and/or automatically activated when specific apps are in foreground.
 */
@Serializable
data class ShortcutSet(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val items: List<ShortcutItem> = emptyList(),
    /** Package names of apps that automatically trigger this shortcut set when in the foreground */
    val triggerAppPackages: List<String> = emptyList()
)

@Serializable
data class EdgeConfig(
    val side: EdgeSide,
    val enabled: Boolean = true,
    /** Normalized vertical position along screen height: 0.0f (top) .. 1.0f (bottom) */
    val verticalPositionFraction: Float = 0.50f,
    val handleHeightDp: Int = 128,
    val handleWidthDp: Int = 20,
    val handleAlpha: Float = 0.45f,
    val triggerMode: TriggerMode = TriggerMode.BOTH,
    val layoutStyle: SidebarLayoutStyle = SidebarLayoutStyle.GRID_PANEL,
    val gridColumns: Int = 3,
    val showRecentApps: Boolean = false,
    val recentAppsCount: Int = 4,
    /** ID of the default ShortcutSet assigned to this edge */
    val assignedSetId: String = DEFAULT_SET_ID,
    /** Allow per-app scenario rules to override this edge's default ShortcutSet */
    val enableScenarioAutoSwitch: Boolean = true,
    /** Legacy v0.1-v0.3 items list kept for automatic migration into ShortcutSets */
    val items: List<ShortcutItem> = defaultEdgeItems()
)

const val DEFAULT_SET_ID = "set_default"

fun defaultEdgeItems(): List<ShortcutItem> = listOf(
    ShortcutItem.QuickToggleShortcut(id = "default_flashlight", toggleType = QuickToggleType.FLASHLIGHT),
    ShortcutItem.QuickToggleShortcut(id = "default_wifi", toggleType = QuickToggleType.WIFI_SETTINGS),
    ShortcutItem.QuickToggleShortcut(id = "default_volume", toggleType = QuickToggleType.VOLUME_PANEL),
    ShortcutItem.QuickToggleShortcut(id = "default_bt", toggleType = QuickToggleType.BLUETOOTH_SETTINGS)
)

fun defaultShortcutSets(): List<ShortcutSet> = listOf(
    ShortcutSet(
        id = DEFAULT_SET_ID,
        name = "Default",
        items = defaultEdgeItems()
    )
)

@Serializable
data class SidebarSettings(
    val serviceEnabled: Boolean = false,
    val startOnBoot: Boolean = true,
    val autoHideLandscape: Boolean = true,
    val hapticFeedback: Boolean = true,
    val visualTheme: VisualThemeMode = VisualThemeMode.MATERIAL_YOU,
    /** Main panel / radial arc background color (used in CUSTOM theme) */
    val customBgColorArgb: Long = 0xFF1C212E,
    /** Individual tile / radial node surface color (used in CUSTOM theme) */
    val customCardColorArgb: Long = 0xFF283044,
    /** Accent / highlight ring & edge handle color (used in CUSTOM theme) */
    val customAccentColorArgb: Long = 0xFF8AB4F8,
    val panelOpacity: Float = 0.90f,
    /** Grid/Dock corner roundness in dp (8..32) */
    val panelCornerRadiusDp: Int = 24,
    /** Radial Pie menu scale factor (0.80f..1.25f) */
    val radialScale: Float = 1.0f,
    val iconSizeDp: Int = 46,
    val shortcutSets: List<ShortcutSet> = defaultShortcutSets(),
    /** When true, layout, trigger, handle geometry, recent apps, and Shortcut Set stay synced across Left & Right edges */
    val mirrorEdges: Boolean = false,
    val rightEdge: EdgeConfig = EdgeConfig(side = EdgeSide.RIGHT, enabled = true, assignedSetId = DEFAULT_SET_ID),
    val leftEdge: EdgeConfig = EdgeConfig(side = EdgeSide.LEFT, enabled = false, assignedSetId = DEFAULT_SET_ID),
    /** Optional read-only GitHub token for checking updates when the repo is private */
    val githubToken: String = ""
) {
    fun edge(side: EdgeSide): EdgeConfig = if (side == EdgeSide.LEFT) leftEdge else rightEdge

    fun withEdge(edge: EdgeConfig): SidebarSettings {
        if (!mirrorEdges) {
            return if (edge.side == EdgeSide.LEFT) copy(leftEdge = edge) else copy(rightEdge = edge)
        }
        val other = if (edge.side == EdgeSide.LEFT) rightEdge else leftEdge
        val mirroredOther = edge.copy(side = other.side, enabled = other.enabled)
        return if (edge.side == EdgeSide.LEFT) {
            copy(leftEdge = edge, rightEdge = mirroredOther)
        } else {
            copy(rightEdge = edge, leftEdge = mirroredOther)
        }
    }

    fun enableMirrorFrom(sourceSide: EdgeSide): SidebarSettings {
        val source = edge(sourceSide)
        val other = if (sourceSide == EdgeSide.LEFT) rightEdge else leftEdge
        val mirroredOther = source.copy(side = other.side, enabled = other.enabled)
        return if (sourceSide == EdgeSide.LEFT) {
            copy(mirrorEdges = true, leftEdge = source, rightEdge = mirroredOther)
        } else {
            copy(mirrorEdges = true, rightEdge = source, leftEdge = mirroredOther)
        }
    }

    /** Ensures at least one ShortcutSet exists and migrates legacy v0.1-v0.3 items cleanly */
    fun normalized(): SidebarSettings {
        if (shortcutSets.isNotEmpty()) return this
        val migratedSets = mutableListOf<ShortcutSet>()
        val rightSet = ShortcutSet(
            id = DEFAULT_SET_ID,
            name = "Default",
            items = rightEdge.items
        )
        migratedSets.add(rightSet)
        val leftId = if (leftEdge.items != rightEdge.items && leftEdge.items.isNotEmpty()) {
            val leftSet = ShortcutSet(
                id = "set_left_migrated",
                name = "Left Edge Set",
                items = leftEdge.items
            )
            migratedSets.add(leftSet)
            leftSet.id
        } else {
            DEFAULT_SET_ID
        }
        return copy(
            shortcutSets = migratedSets,
            rightEdge = rightEdge.copy(assignedSetId = DEFAULT_SET_ID),
            leftEdge = leftEdge.copy(assignedSetId = leftId)
        )
    }

    /**
     * Resolves which ShortcutSet should be shown for [edge] given the optional [foregroundPackage].
     * Returns (ShortcutSet, isAutoMatchedByScenario).
     */
    fun resolveShortcutSet(edge: EdgeConfig, foregroundPackage: String?): Pair<ShortcutSet, Boolean> {
        val sets = normalized().shortcutSets
        if (edge.enableScenarioAutoSwitch && !foregroundPackage.isNullOrBlank()) {
            val scenarioMatch = sets.firstOrNull { set ->
                set.triggerAppPackages.any { it.equals(foregroundPackage, ignoreCase = true) }
            }
            if (scenarioMatch != null) {
                return scenarioMatch to true
            }
        }
        val assigned = sets.firstOrNull { it.id == edge.assignedSetId } ?: sets.first()
        return assigned to false
    }
}
