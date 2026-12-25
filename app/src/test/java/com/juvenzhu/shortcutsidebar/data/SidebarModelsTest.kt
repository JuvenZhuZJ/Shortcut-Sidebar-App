package com.juvenzhu.shortcutsidebar.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SidebarModelsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun settingsRoundTripSerializationPreservesSetsMirrorAndCustomStyles() {
        val workSet = ShortcutSet(
            id = "set-work",
            name = "Work",
            triggerAppPackages = listOf("com.slack", "com.google.android.gm"),
            items = listOf(
                ShortcutItem.AppShortcut(id = "app-1", packageName = "com.example.docs", label = "Docs"),
                ShortcutItem.QuickToggleShortcut(id = "tog-1", toggleType = QuickToggleType.FLASHLIGHT)
            )
        )
        val original = SidebarSettings(
            serviceEnabled = true,
            visualTheme = VisualThemeMode.CUSTOM,
            customBgColorArgb = 0xFF0F172A,
            customCardColorArgb = 0xFF1E293B,
            customAccentColorArgb = 0xFFA855F7,
            panelCornerRadiusDp = 20,
            radialScale = 1.15f,
            mirrorEdges = true,
            shortcutSets = listOf(
                ShortcutSet(id = DEFAULT_SET_ID, name = "Default", items = defaultEdgeItems()),
                workSet
            ),
            rightEdge = EdgeConfig(
                side = EdgeSide.RIGHT,
                enabled = true,
                assignedSetId = DEFAULT_SET_ID,
                layoutStyle = SidebarLayoutStyle.RADIAL_PIE
            )
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<SidebarSettings>(encoded)

        assertEquals(original, decoded)
        assertEquals(2, decoded.shortcutSets.size)
        assertEquals(0xFFA855F7, decoded.customAccentColorArgb)
        assertTrue(decoded.mirrorEdges)
    }

    @Test
    fun resolveShortcutSetAutoSwitchesOnMatchingScenarioApp() {
        val defaultSet = ShortcutSet(id = DEFAULT_SET_ID, name = "Default")
        val mediaSet = ShortcutSet(
            id = "set-media",
            name = "Media",
            triggerAppPackages = listOf("com.google.android.youtube")
        )
        val settings = SidebarSettings(
            shortcutSets = listOf(defaultSet, mediaSet),
            rightEdge = EdgeConfig(
                side = EdgeSide.RIGHT,
                assignedSetId = DEFAULT_SET_ID,
                enableScenarioAutoSwitch = true
            )
        )

        val (matched, isAuto) = settings.resolveShortcutSet(settings.rightEdge, "com.google.android.youtube")
        assertEquals("Media", matched.name)
        assertTrue(isAuto)

        val (fallback, isAutoFallback) = settings.resolveShortcutSet(settings.rightEdge, "com.android.settings")
        assertEquals("Default", fallback.name)
        assertFalse(isAutoFallback)
    }

    @Test
    fun mirrorEdgesSyncsLayoutGeometryAndSetWhileKeepingSideAndEnabledIndependent() {
        val base = SidebarSettings(
            rightEdge = EdgeConfig(
                side = EdgeSide.RIGHT,
                enabled = true,
                handleHeightDp = 300,
                layoutStyle = SidebarLayoutStyle.RADIAL_PIE,
                assignedSetId = "set-gaming"
            ),
            leftEdge = EdgeConfig(
                side = EdgeSide.LEFT,
                enabled = false,
                handleHeightDp = 100,
                layoutStyle = SidebarLayoutStyle.GRID_PANEL
            )
        )

        val mirrored = base.enableMirrorFrom(EdgeSide.RIGHT)
        assertTrue(mirrored.mirrorEdges)
        assertEquals(EdgeSide.LEFT, mirrored.leftEdge.side)
        assertFalse(mirrored.leftEdge.enabled)
        assertEquals(300, mirrored.leftEdge.handleHeightDp)
        assertEquals(SidebarLayoutStyle.RADIAL_PIE, mirrored.leftEdge.layoutStyle)
        assertEquals("set-gaming", mirrored.leftEdge.assignedSetId)

        val afterEdit = mirrored.withEdge(mirrored.leftEdge.copy(handleWidthDp = 32))
        assertEquals(32, afterEdit.rightEdge.handleWidthDp)
        assertEquals(32, afterEdit.leftEdge.handleWidthDp)
    }
}
