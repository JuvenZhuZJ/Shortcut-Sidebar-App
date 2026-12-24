package com.juvenzhu.shortcutsidebar.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SidebarModelsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun settingsRoundTripSerializationPreservesAllShortcutTypesAndEdges() {
        val folder = ShortcutItem.FolderShortcut(
            id = "folder-1",
            label = "Social",
            items = listOf(
                ShortcutItem.AppShortcut(id = "app-1", packageName = "com.example.chat", label = "Chat"),
                ShortcutItem.QuickToggleShortcut(id = "tog-1", toggleType = QuickToggleType.FLASHLIGHT)
            )
        )
        val original = SidebarSettings(
            serviceEnabled = true,
            startOnBoot = true,
            autoHideLandscape = true,
            hapticFeedback = true,
            visualTheme = VisualThemeMode.CUSTOM,
            customBgColorArgb = 0xFF0F172A,
            panelOpacity = 0.85f,
            iconSizeDp = 50,
            rightEdge = EdgeConfig(
                side = EdgeSide.RIGHT,
                enabled = true,
                layoutStyle = SidebarLayoutStyle.RADIAL_PIE,
                triggerMode = TriggerMode.SWIPE_IN,
                showRecentApps = true,
                items = listOf(
                    folder,
                    ShortcutItem.SystemActionShortcut(id = "sys-1", actionType = SystemActionType.BACK)
                )
            ),
            leftEdge = EdgeConfig(
                side = EdgeSide.LEFT,
                enabled = true,
                layoutStyle = SidebarLayoutStyle.SLIM_DOCK,
                triggerMode = TriggerMode.TAP,
                items = listOf(
                    ShortcutItem.QuickToggleShortcut(id = "tog-2", toggleType = QuickToggleType.VOLUME_PANEL)
                )
            )
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<SidebarSettings>(encoded)

        assertEquals(original, decoded)
        assertTrue(decoded.leftEdge.enabled)
        assertEquals(SidebarLayoutStyle.RADIAL_PIE, decoded.rightEdge.layoutStyle)
        assertEquals(2, (decoded.rightEdge.items.first() as ShortcutItem.FolderShortcut).items.size)
    }
}
