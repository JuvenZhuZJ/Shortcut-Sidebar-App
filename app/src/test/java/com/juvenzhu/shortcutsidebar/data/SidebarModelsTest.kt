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
    fun settingsRoundTripSerializationPreservesPerLayoutStylesAndPieHoverSwitch() {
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
            gridPanelStyle = LayoutStyleConfig(
                visualTheme = VisualThemeMode.CUSTOM,
                customBgColorArgb = 0xFF0F172A,
                cornerRadiusDp = 16
            ),
            slimDockStyle = LayoutStyleConfig(
                visualTheme = VisualThemeMode.DARK_GLASS,
                cornerRadiusDp = 28
            ),
            radialPieStyle = LayoutStyleConfig(
                visualTheme = VisualThemeMode.CUSTOM,
                customAccentColorArgb = 0xFFA855F7,
                radialScale = 1.15f
            ),
            mirrorEdges = true,
            shortcutSets = listOf(
                ShortcutSet(id = DEFAULT_SET_ID, name = "Default", items = defaultEdgeItems()),
                workSet
            ),
            rightEdge = EdgeConfig(
                side = EdgeSide.RIGHT,
                enabled = true,
                handleTopFraction = 0.20f,
                handleBottomFraction = 0.85f,
                stayOpenOnRelease = false,
                assignedSetId = DEFAULT_SET_ID,
                radialHoverSwitchSetId = "set-work",
                radialHoverSwitchDelayMs = 400,
                layoutStyle = SidebarLayoutStyle.RADIAL_PIE
            )
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<SidebarSettings>(encoded)

        assertEquals(original, decoded)
        assertEquals(0.20f, decoded.rightEdge.handleTopFraction, 0.001f)
        assertEquals(0.85f, decoded.rightEdge.handleBottomFraction, 0.001f)
        assertFalse(decoded.rightEdge.stayOpenOnRelease)
        assertEquals("set-work", decoded.rightEdge.radialHoverSwitchSetId)
        assertEquals(0xFFA855F7, decoded.radialPieStyle.customAccentColorArgb)
        assertEquals(16, decoded.gridPanelStyle.cornerRadiusDp)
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
    fun mirrorEdgesSyncsTopBottomRangeAndHoverSwitchWhileKeepingEnabledIndependent() {
        val base = SidebarSettings(
            rightEdge = EdgeConfig(
                side = EdgeSide.RIGHT,
                enabled = true,
                handleTopFraction = 0.10f,
                handleBottomFraction = 0.90f,
                stayOpenOnRelease = false,
                layoutStyle = SidebarLayoutStyle.RADIAL_PIE,
                radialHoverSwitchSetId = "set-gaming"
            ),
            leftEdge = EdgeConfig(
                side = EdgeSide.LEFT,
                enabled = false,
                handleTopFraction = 0.40f,
                handleBottomFraction = 0.60f,
                layoutStyle = SidebarLayoutStyle.GRID_PANEL
            )
        )

        val mirrored = base.enableMirrorFrom(EdgeSide.RIGHT)
        assertTrue(mirrored.mirrorEdges)
        assertEquals(EdgeSide.LEFT, mirrored.leftEdge.side)
        assertFalse(mirrored.leftEdge.enabled)
        assertEquals(0.10f, mirrored.leftEdge.handleTopFraction, 0.001f)
        assertEquals(0.90f, mirrored.leftEdge.handleBottomFraction, 0.001f)
        assertFalse(mirrored.leftEdge.stayOpenOnRelease)
        assertEquals("set-gaming", mirrored.leftEdge.radialHoverSwitchSetId)
    }

    @Test
    fun backupExportStripsTokenAndRestorePreservesLocalState() {
        val theme = SavedTheme(
            id = "theme-1",
            name = "Ocean Night",
            bgColorArgb = 0xFF0A192F,
            cardColorArgb = 0xFF172A45,
            accentColorArgb = 0xFF64FFDA,
            opacity = 1.0f
        )
        val original = SidebarSettings(
            serviceEnabled = true,
            githubToken = "secret-gh-token-123",
            savedThemes = listOf(theme),
            radialPieStyle = LayoutStyleConfig(
                visualTheme = VisualThemeMode.CUSTOM,
                customBgColorArgb = 0xFF0A192F,
                radialScale = 0.25f,
                iconSizeDp = 52
            )
        )

        val exportedJson = SettingsBackupManager.exportToJson(original)
        assertFalse(exportedJson.contains("secret-gh-token-123"))

        val parsed = SettingsBackupManager.parseBackupJson(exportedJson).getOrThrow()
        assertEquals("", parsed.githubToken)
        assertEquals(1, parsed.savedThemes.size)
        assertEquals("Ocean Night", parsed.savedThemes.first().name)
        assertEquals(0.25f, parsed.radialPieStyle.radialScale, 0.001f)
        assertEquals(52, parsed.radialPieStyle.iconSizeDp)

        val currentLocal = SidebarSettings(serviceEnabled = true, githubToken = "local-token-xyz")
        val merged = SettingsBackupManager.mergeRestored(currentLocal, parsed)
        assertTrue(merged.serviceEnabled)
        assertEquals("local-token-xyz", merged.githubToken)
        assertEquals("Ocean Night", merged.savedThemes.first().name)
    }
}
