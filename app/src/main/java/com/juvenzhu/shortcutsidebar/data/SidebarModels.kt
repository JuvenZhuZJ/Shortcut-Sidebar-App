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
    TAP("Long hold handle"),
    BOTH("Swipe or Long hold")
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
    WIFI_SETTINGS("Wi-Fi / Internet"),
    BLUETOOTH_SETTINGS("Bluetooth"),
    VOLUME_PANEL("Volume"),
    SOUND_MODE("Ring / Vibrate"),
    DO_NOT_DISTURB("Do Not Disturb"),
    AUTO_ROTATE("Auto-Rotate"),
    AIRPLANE_MODE("Airplane Mode"),
    LOCATION("Location / GPS"),
    NFC("NFC"),
    HOTSPOT("Hotspot"),
    DISPLAY_BRIGHTNESS("Display & Brightness"),
    BATTERY_SAVER("Battery Saver"),
    CAMERA("Camera")
}

@Serializable
enum class SystemActionType(val displayName: String) {
    BACK("Back"),
    HOME("Home"),
    RECENTS("Recents"),
    NOTIFICATIONS("Notifications"),
    QUICK_SETTINGS("Quick Settings"),
    LOCK_SCREEN("Lock Screen"),
    SCREENSHOT("Screenshot"),
    POWER_DIALOG("Power Menu"),
    ALL_APPS("App Drawer"),
    SPLIT_SCREEN("Split Screen"),
    DISMISS_SHADE("Close Shade"),
    MEDIA_PLAY_PAUSE("Play / Pause Media"),
    MEDIA_NEXT("Next Track"),
    MEDIA_PREVIOUS("Previous Track"),
    VOLUME_UP("Volume Up"),
    VOLUME_DOWN("Volume Down"),
    VOICE_ASSISTANT("Voice Assistant")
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
    val triggerAppPackages: List<String> = emptyList(),
    /** When true, this set dynamically populates from recently used apps instead of static items */
    val isRecentAppsSet: Boolean = false,
    /** Number of recent apps to display when isRecentAppsSet is true */
    val recentAppsCount: Int = 6
)

/**
 * Independent visual style configuration for a specific sidebar layout (Grid Panel, Slim Dock, or Radial Pie).
 */
@Serializable
data class LayoutStyleConfig(
    val visualTheme: VisualThemeMode = VisualThemeMode.MATERIAL_YOU,
    val customBgColorArgb: Long = 0xFF1C212E,
    val customCardColorArgb: Long = 0xFF283044,
    val customAccentColorArgb: Long = 0xFF8AB4F8,
    val panelOpacity: Float = 0.90f,
    val cornerRadiusDp: Int = 24,
    val radialScale: Float = 0.35f,
    val iconSizeDp: Int = 46
)

@Serializable
data class EdgeConfig(
    val side: EdgeSide,
    val enabled: Boolean = true,
    /** Primary trigger zone top/bottom as fractions of screen height (0.0f..1.0f) */
    val handleTopFraction: Float = 0.40f,
    val handleBottomFraction: Float = 0.60f,
    /** Optional 2nd independent trigger zone on the same edge */
    val secondaryZoneEnabled: Boolean = false,
    val secondaryTopFraction: Float = 0.72f,
    val secondaryBottomFraction: Float = 0.88f,
    val handleWidthDp: Int = 20,
    val handleAlpha: Float = 0.45f,
    val triggerMode: TriggerMode = TriggerMode.BOTH,
    val layoutStyle: SidebarLayoutStyle = SidebarLayoutStyle.GRID_PANEL,
    /**
     * When true, the Pie Menu / Panel / Dock stays on screen after lifting your finger.
     * When false, lifting your finger launches the hovered item or folds the menu back up automatically.
     */
    val stayOpenOnRelease: Boolean = true,
    val anchorToTouchPoint: Boolean = true,
    val gridColumns: Int = 3,
    val showRecentApps: Boolean = false,
    val recentAppsCount: Int = 4,
    /** ID of the default ShortcutSet assigned to this edge */
    val assignedSetId: String = DEFAULT_SET_ID,
    /** Allow per-app scenario rules to override this edge's default ShortcutSet */
    val enableScenarioAutoSwitch: Boolean = true,
    /** Optional secondary ShortcutSet triggered when holding a finger over a Pie Menu icon */
    val radialHoverSwitchSetId: String? = null,
    /** Milliseconds to hold finger over an icon in Pie Menu before switching to radialHoverSwitchSetId */
    val radialHoverSwitchDelayMs: Int = 450,
    /** Legacy v0.1-v0.3 items list kept for automatic migration into ShortcutSets */
    val items: List<ShortcutItem> = defaultEdgeItems()
)

const val DEFAULT_SET_ID = "set_default"
const val RECENT_APPS_SET_ID = "set_recent_apps"

fun defaultEdgeItems(): List<ShortcutItem> = listOf(
    ShortcutItem.QuickToggleShortcut(id = "default_flashlight", toggleType = QuickToggleType.FLASHLIGHT),
    ShortcutItem.QuickToggleShortcut(id = "default_wifi", toggleType = QuickToggleType.WIFI_SETTINGS),
    ShortcutItem.QuickToggleShortcut(id = "default_volume", toggleType = QuickToggleType.VOLUME_PANEL),
    ShortcutItem.QuickToggleShortcut(id = "default_bt", toggleType = QuickToggleType.BLUETOOTH_SETTINGS)
)

fun defaultRecentAppsSet(): ShortcutSet = ShortcutSet(
    id = RECENT_APPS_SET_ID,
    name = "Recent Apps",
    isRecentAppsSet = true,
    recentAppsCount = 6
)

fun defaultShortcutSets(): List<ShortcutSet> = listOf(
    ShortcutSet(
        id = DEFAULT_SET_ID,
        name = "Default",
        items = defaultEdgeItems()
    ),
    defaultRecentAppsSet()
)

@Serializable
data class SavedTheme(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val bgColorArgb: Long,
    val cardColorArgb: Long,
    val accentColorArgb: Long,
    val opacity: Float = 0.90f
)

@Serializable
data class SidebarSettings(
    val serviceEnabled: Boolean = false,
    val startOnBoot: Boolean = true,
    val autoHideLandscape: Boolean = true,
    val hapticFeedback: Boolean = true,
    /** When true, dims the background screen while any sidebar overlay is open */
    val dimScreenOnOpen: Boolean = true,
    /** Background dim intensity when dimScreenOnOpen is true (0.0f..1.0f) */
    val screenDimAmount: Float = 0.35f,
    /** Independent style configs for each of the 3 layouts */
    val gridPanelStyle: LayoutStyleConfig = LayoutStyleConfig(),
    val slimDockStyle: LayoutStyleConfig = LayoutStyleConfig(cornerRadiusDp = 28),
    val radialPieStyle: LayoutStyleConfig = LayoutStyleConfig(),
    /** User-saved custom color themes */
    val savedThemes: List<SavedTheme> = emptyList(),
    val shortcutSets: List<ShortcutSet> = defaultShortcutSets(),
    /** When true, layout, trigger, handle range, and Shortcut Set stay synced across Left & Right edges */
    val mirrorEdges: Boolean = false,
    val rightEdge: EdgeConfig = EdgeConfig(side = EdgeSide.RIGHT, enabled = true, assignedSetId = DEFAULT_SET_ID),
    val leftEdge: EdgeConfig = EdgeConfig(side = EdgeSide.LEFT, enabled = false, assignedSetId = DEFAULT_SET_ID),
    /** Optional read-only GitHub token for checking updates when the repo is private */
    val githubToken: String = ""
) {
    fun edge(side: EdgeSide): EdgeConfig = if (side == EdgeSide.LEFT) leftEdge else rightEdge

    fun styleFor(layout: SidebarLayoutStyle): LayoutStyleConfig = when (layout) {
        SidebarLayoutStyle.GRID_PANEL -> gridPanelStyle
        SidebarLayoutStyle.SLIM_DOCK -> slimDockStyle
        SidebarLayoutStyle.RADIAL_PIE -> radialPieStyle
    }

    fun withStyle(layout: SidebarLayoutStyle, style: LayoutStyleConfig): SidebarSettings = when (layout) {
        SidebarLayoutStyle.GRID_PANEL -> copy(gridPanelStyle = style)
        SidebarLayoutStyle.SLIM_DOCK -> copy(slimDockStyle = style)
        SidebarLayoutStyle.RADIAL_PIE -> copy(radialPieStyle = style)
    }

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

    /** Ensures at least one static ShortcutSet AND the built-in Recent Apps ShortcutSet exist */
    fun normalized(): SidebarSettings {
        val base = if (shortcutSets.isNotEmpty()) {
            this
        } else {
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
            copy(
                shortcutSets = migratedSets,
                rightEdge = rightEdge.copy(assignedSetId = DEFAULT_SET_ID),
                leftEdge = leftEdge.copy(assignedSetId = leftId)
            )
        }
        return if (base.shortcutSets.any { it.isRecentAppsSet || it.id == RECENT_APPS_SET_ID }) {
            base
        } else {
            base.copy(shortcutSets = base.shortcutSets + defaultRecentAppsSet())
        }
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

    fun findSetById(setId: String?): ShortcutSet? {
        if (setId.isNullOrBlank()) return null
        return normalized().shortcutSets.firstOrNull { it.id == setId }
    }
}
