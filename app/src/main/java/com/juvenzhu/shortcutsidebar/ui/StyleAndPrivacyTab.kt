package com.juvenzhu.shortcutsidebar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.graphics.Color as AndroidColor
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.viewinterop.AndroidView
import com.juvenzhu.shortcutsidebar.data.LayoutStyleConfig
import com.juvenzhu.shortcutsidebar.data.SavedTheme
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.SidebarLayoutStyle
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.data.VisualThemeMode
import com.juvenzhu.shortcutsidebar.overlay.OverlayPalette
import com.juvenzhu.shortcutsidebar.overlay.OverlayThemeResolver
import com.juvenzhu.shortcutsidebar.overlay.RadialMenuView
import com.juvenzhu.shortcutsidebar.overlay.SidebarPanelFactory
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppsProvider
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class ThemePreset(
    val name: String,
    val bg: Long,
    val card: Long,
    val accent: Long,
    val opacity: Float = 0.90f
)

private data class LivePreviewState(
    val layout: SidebarLayoutStyle,
    val style: LayoutStyleConfig,
    val dimScreen: Boolean,
    val dimAmount: Float
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StyleAndPrivacyTab(
    settings: SidebarSettings,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val context = LocalContext.current
    var selectedLayout by remember {
        mutableStateOf(
            when {
                settings.rightEdge.enabled -> settings.rightEdge.layoutStyle
                settings.leftEdge.enabled -> settings.leftEdge.layoutStyle
                else -> SidebarLayoutStyle.RADIAL_PIE
            }
        )
    }
    var showSaveThemeDialog by remember { mutableStateOf(false) }
    var livePreview by remember { mutableStateOf<LivePreviewState?>(null) }
    var previewAutoHideToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(previewAutoHideToken) {
        if (previewAutoHideToken > 0) {
            delay(1800L)
            livePreview = null
        }
    }

    val layoutStyle = settings.styleFor(selectedLayout)
    val palette = remember(layoutStyle) {
        OverlayThemeResolver.resolve(context, layoutStyle)
    }

    fun updateStyle(transform: (LayoutStyleConfig) -> LayoutStyleConfig) {
        onUpdateSettings { current ->
            current.withStyle(selectedLayout, transform(current.styleFor(selectedLayout)))
        }
    }

    fun updateStyleWithPreview(transform: (LayoutStyleConfig) -> LayoutStyleConfig) {
        val next = transform(layoutStyle)
        updateStyle(transform)
        livePreview = LivePreviewState(
            layout = selectedLayout,
            style = next,
            dimScreen = false,
            dimAmount = 0f
        )
        previewAutoHideToken++
    }

    // Even number (8) of curated trendy presets
    val presets = remember {
        listOf(
            ThemePreset("Midnight Glass", 0xFF0F172A, 0xFF1E293B, 0xFF38BDF8, 0.88f),
            ThemePreset("OLED Pitch", 0xFF000000, 0xFF161616, 0xFFFFFFFF, 0.95f),
            ThemePreset("Nordic Frost", 0xFF2E3440, 0xFF3B4252, 0xFF88C0D0, 0.92f),
            ThemePreset("Matcha Sage", 0xFF16211B, 0xFF22332A, 0xFF86EFAC, 0.92f),
            ThemePreset("Cyber Violet", 0xFF171126, 0xFF251B3D, 0xFFC084FC, 0.90f),
            ThemePreset("Warm Espresso", 0xFF1F1916, 0xFF302621, 0xFFF59E0B, 0.92f),
            ThemePreset("Frosted Light", 0xFFF4F6FA, 0xFFFFFFFF, 0xFF2563EB, 0.92f),
            ThemePreset("Rose Quartz", 0xFF24161D, 0xFF38222D, 0xFFFB7185, 0.92f)
        )
    }

    val bgSwatches = listOf(
        0xFF1C212E, 0xFF0F172A, 0xFF141822, 0xFF1A2E26, 0xFF2D1B2E,
        0xFF312219, 0xFF24161D, 0xFF000000, 0xFFF3F6FB, 0xFFFFFFFF
    )
    val cardSwatches = listOf(
        0xFF283044, 0xFF1E293B, 0xFF2A3B34, 0xFF3D2640, 0xFF433025,
        0xFF38222D, 0xFF1A1A1A, 0xFFCBD5E1, 0xFFE2E8F0, 0xFFFFFFFF
    )
    val accentSwatches = listOf(
        0xFF8AB4F8, 0xFF1A73E8, 0xFF34A853, 0xFFFBBC04, 0xFFF97316,
        0xFFEA4335, 0xFFA855F7, 0xFFFB7185, 0xFF14B8A6, 0xFFFFFFFF
    )

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 3-Way Separate Layout Selector
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val labels = listOf("Grid Panel", "Slim Dock", "Radial Pie")
            SidebarLayoutStyle.entries.forEachIndexed { idx, style ->
                SegmentedButton(
                    selected = selectedLayout == style,
                    onClick = { selectedLayout = style },
                    shape = SegmentedButtonDefaults.itemShape(idx, SidebarLayoutStyle.entries.size)
                ) {
                    Text(labels[idx], maxLines = 1)
                }
            }
        }

        val activeEdgesForLayout = buildList {
            if (settings.leftEdge.enabled && settings.leftEdge.layoutStyle == selectedLayout) add("Left Edge")
            if (settings.rightEdge.enabled && settings.rightEdge.layoutStyle == selectedLayout) add("Right Edge")
        }
        Text(
            text = if (activeEdgesForLayout.isNotEmpty()) {
                "Editing ${selectedLayout.displayName} · Active on ${activeEdgesForLayout.joinToString(" & ")}"
            } else {
                "Editing ${selectedLayout.displayName} · Not currently assigned to an edge (change in Edges tab)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (activeEdgesForLayout.isNotEmpty()) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )

        // Dedicated Live Preview for the Selected Layout
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${selectedLayout.displayName} Preview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF2B3548))
                        .background(
                            if (settings.dimScreenOnOpen) {
                                Color.Black.copy(alpha = settings.screenDimAmount.coerceIn(0f, 1f))
                            } else {
                                Color.Transparent
                            }
                        ),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    when (selectedLayout) {
                        SidebarLayoutStyle.GRID_PANEL -> GridPanelPreview(layoutStyle, palette)
                        SidebarLayoutStyle.SLIM_DOCK -> SlimDockPreview(layoutStyle, palette)
                        SidebarLayoutStyle.RADIAL_PIE -> RadialPiePreview(layoutStyle, palette)
                    }
                }
            }
        }

        // Theme & Colors Card (independent per layout)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Colors & Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                VisualThemeMode.entries.forEach { mode ->
                    val selected = layoutStyle.visualTheme == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { updateStyleWithPreview { it.copy(visualTheme = mode) } }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mode.displayName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        if (selected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                HorizontalDivider()

                // 8 Bigger Curated Presets in a clean 2-column grid
                Text("Curated Presets", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    presets.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { preset ->
                                val isMatch = layoutStyle.visualTheme == VisualThemeMode.CUSTOM &&
                                    layoutStyle.customBgColorArgb == preset.bg &&
                                    layoutStyle.customCardColorArgb == preset.card &&
                                    layoutStyle.customAccentColorArgb == preset.accent
                                PresetTileButton(
                                    modifier = Modifier.weight(1f),
                                    name = preset.name,
                                    bg = preset.bg,
                                    card = preset.card,
                                    accent = preset.accent,
                                    selected = isMatch,
                                    onClick = {
                                        updateStyleWithPreview {
                                            it.copy(
                                                visualTheme = VisualThemeMode.CUSTOM,
                                                customBgColorArgb = preset.bg,
                                                customCardColorArgb = preset.card,
                                                customAccentColorArgb = preset.accent,
                                                panelOpacity = preset.opacity
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // User's Saved Custom Themes
                if (settings.savedThemes.isNotEmpty()) {
                    HorizontalDivider()
                    Text("My Saved Themes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        settings.savedThemes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { saved ->
                                    val isMatch = layoutStyle.visualTheme == VisualThemeMode.CUSTOM &&
                                        layoutStyle.customBgColorArgb == saved.bgColorArgb &&
                                        layoutStyle.customCardColorArgb == saved.cardColorArgb &&
                                        layoutStyle.customAccentColorArgb == saved.accentColorArgb
                                    PresetTileButton(
                                        modifier = Modifier.weight(1f),
                                        name = saved.name,
                                        bg = saved.bgColorArgb,
                                        card = saved.cardColorArgb,
                                        accent = saved.accentColorArgb,
                                        selected = isMatch,
                                        onDelete = {
                                            onUpdateSettings { cur ->
                                                cur.copy(savedThemes = cur.savedThemes.filterNot { it.id == saved.id })
                                            }
                                        },
                                        onClick = {
                                            updateStyleWithPreview {
                                                it.copy(
                                                    visualTheme = VisualThemeMode.CUSTOM,
                                                    customBgColorArgb = saved.bgColorArgb,
                                                    customCardColorArgb = saved.cardColorArgb,
                                                    customAccentColorArgb = saved.accentColorArgb,
                                                    panelOpacity = saved.opacity
                                                )
                                            }
                                        }
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                ColorSwatchRow(
                    title = "Background Color",
                    swatches = bgSwatches,
                    selectedHex = layoutStyle.customBgColorArgb,
                    onSelect = { hex ->
                        updateStyleWithPreview { it.copy(visualTheme = VisualThemeMode.CUSTOM, customBgColorArgb = hex) }
                    }
                )

                ColorSwatchRow(
                    title = if (selectedLayout == SidebarLayoutStyle.RADIAL_PIE) "Icon Node Color" else "Tile Surface Color",
                    swatches = cardSwatches,
                    selectedHex = layoutStyle.customCardColorArgb,
                    onSelect = { hex ->
                        updateStyleWithPreview { it.copy(visualTheme = VisualThemeMode.CUSTOM, customCardColorArgb = hex) }
                    }
                )

                ColorSwatchRow(
                    title = "Accent, Highlight & Handle Color",
                    swatches = accentSwatches,
                    selectedHex = layoutStyle.customAccentColorArgb,
                    onSelect = { hex ->
                        updateStyleWithPreview { it.copy(visualTheme = VisualThemeMode.CUSTOM, customAccentColorArgb = hex) }
                    }
                )

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showSaveThemeDialog = true }
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Current Colors as Custom Theme")
                }
            }
        }

        // Shape, Sizing & Screen Dimming Card
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Size, Opacity & Dimming", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Hold and drag any slider to preview the real sidebar live on screen",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                StyleSlider(
                    label = "Opacity (${(layoutStyle.panelOpacity * 100).roundToInt()}%)",
                    value = layoutStyle.panelOpacity,
                    range = 0f..1f,
                    onChange = { v ->
                        val opacity = if (v < 0.01f) 0f else if (v > 0.99f) 1f else v
                        val nextStyle = layoutStyle.copy(panelOpacity = opacity)
                        updateStyle { it.copy(panelOpacity = opacity) }
                        livePreview = LivePreviewState(
                            layout = selectedLayout,
                            style = nextStyle,
                            dimScreen = false,
                            dimAmount = 0f
                        )
                    },
                    onFinished = { livePreview = null }
                )

                if (selectedLayout == SidebarLayoutStyle.RADIAL_PIE) {
                    val arcRatio = layoutStyle.radialScale.coerceIn(0f, 1f)
                    StyleSlider(
                        label = "Radial Arc Size (${(arcRatio * 100).roundToInt()}%)",
                        value = arcRatio,
                        range = 0f..1f,
                        onChange = { v ->
                            val snapped = if (v < 0.01f) 0f else if (v > 0.99f) 1f else v
                            val nextStyle = layoutStyle.copy(radialScale = snapped)
                            updateStyle { it.copy(radialScale = snapped) }
                            livePreview = LivePreviewState(
                                layout = selectedLayout,
                                style = nextStyle,
                                dimScreen = false,
                                dimAmount = 0f
                            )
                        },
                        onFinished = { livePreview = null }
                    )
                } else {
                    StyleSlider(
                        label = "Corner Roundness (${layoutStyle.cornerRadiusDp} dp)",
                        value = layoutStyle.cornerRadiusDp.toFloat(),
                        range = 8f..32f,
                        onChange = { v ->
                            val radius = v.roundToInt()
                            val nextStyle = layoutStyle.copy(cornerRadiusDp = radius)
                            updateStyle { it.copy(cornerRadiusDp = radius) }
                            livePreview = LivePreviewState(
                                layout = selectedLayout,
                                style = nextStyle,
                                dimScreen = false,
                                dimAmount = 0f
                            )
                        },
                        onFinished = { livePreview = null }
                    )
                }

                StyleSlider(
                    label = "Icon Size (${layoutStyle.iconSizeDp} dp)",
                    value = layoutStyle.iconSizeDp.toFloat(),
                    range = 28f..64f,
                    onChange = { v ->
                        val sizeDp = v.roundToInt()
                        val nextStyle = layoutStyle.copy(iconSizeDp = sizeDp)
                        updateStyle { it.copy(iconSizeDp = sizeDp) }
                        livePreview = LivePreviewState(
                            layout = selectedLayout,
                            style = nextStyle,
                            dimScreen = false,
                            dimAmount = 0f
                        )
                    },
                    onFinished = { livePreview = null }
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Dim Screen When Sidebar Opens", fontWeight = FontWeight.Medium)
                        Text(
                            "Softly darkens the background screen while the sidebar is open",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.dimScreenOnOpen,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(dimScreenOnOpen = enabled) }
                        }
                    )
                }

                if (settings.dimScreenOnOpen) {
                    StyleSlider(
                        label = "Screen Dim Strength (${(settings.screenDimAmount * 100).roundToInt()}%)",
                        value = settings.screenDimAmount,
                        range = 0f..1f,
                        onChange = { v ->
                            val dim = if (v < 0.01f) 0f else if (v > 0.99f) 1f else v
                            onUpdateSettings { it.copy(screenDimAmount = dim) }
                            livePreview = LivePreviewState(
                                layout = selectedLayout,
                                style = layoutStyle,
                                dimScreen = true,
                                dimAmount = dim
                            )
                        },
                        onFinished = { livePreview = null }
                    )
                }
            }
        }
    }

    val activePreview = livePreview
    if (activePreview != null) {
        InAppSidebarLivePreview(
            settings = settings,
            preview = activePreview,
            modifier = Modifier.fillMaxSize()
        )
    }
    }

    if (showSaveThemeDialog) {
        var themeName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveThemeDialog = false },
            title = { Text("Save Custom Theme") },
            text = {
                OutlinedTextField(
                    value = themeName,
                    onValueChange = { themeName = it },
                    placeholder = { Text("e.g. My Neon Dark") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                FilledTonalButton(
                    enabled = themeName.trim().isNotEmpty(),
                    onClick = {
                        val saved = SavedTheme(
                            id = UUID.randomUUID().toString(),
                            name = themeName.trim(),
                            bgColorArgb = layoutStyle.customBgColorArgb,
                            cardColorArgb = layoutStyle.customCardColorArgb,
                            accentColorArgb = layoutStyle.customAccentColorArgb,
                            opacity = layoutStyle.panelOpacity
                        )
                        onUpdateSettings { it.copy(savedThemes = it.savedThemes + saved) }
                        showSaveThemeDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveThemeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PresetTileButton(
    modifier: Modifier = Modifier,
    name: String,
    bg: Long,
    card: Long,
    accent: Long,
    selected: Boolean,
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                width = if (selected) 2.dp else 0.75.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(13.dp).clip(CircleShape).background(Color(bg)).border(0.5.dp, Color.Gray, CircleShape))
                Box(Modifier.size(13.dp).clip(CircleShape).background(Color(card)).border(0.5.dp, Color.Gray, CircleShape))
                Box(Modifier.size(13.dp).clip(CircleShape).background(Color(accent)))
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Delete theme", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun GridPanelPreview(style: LayoutStyleConfig, palette: OverlayPalette) {
    val radius = (style.cornerRadiusDp * 0.65f).dp
    Column(
        modifier = Modifier
            .padding(end = 16.dp)
            .clip(RoundedCornerShape(radius))
            .background(Color(palette.panelBackground))
            .border(1.dp, Color(palette.borderColor), RoundedCornerShape(radius))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(2) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { col ->
                    Box(
                        modifier = Modifier
                            .size((style.iconSizeDp * 0.65f).dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(palette.cardBackground)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (row == 0 && col == 0) Color(palette.accentColor)
                                    else Color(palette.textColor).copy(alpha = 0.68f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlimDockPreview(style: LayoutStyleConfig, palette: OverlayPalette) {
    val radius = (style.cornerRadiusDp * 0.65f).dp
    Column(
        modifier = Modifier
            .padding(end = 14.dp)
            .clip(RoundedCornerShape(radius))
            .background(Color(palette.panelBackground))
            .border(1.dp, Color(palette.borderColor), RoundedCornerShape(radius))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(4) { idx ->
            Box(
                modifier = Modifier
                    .size((style.iconSizeDp * 0.56f).dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(palette.cardBackground)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx == 1) Color(palette.accentColor)
                            else Color(palette.textColor).copy(alpha = 0.68f)
                        )
                )
            }
        }
    }
}

@Composable
private fun RadialPiePreview(style: LayoutStyleConfig, palette: OverlayPalette) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val anchorX = size.width
        val anchorY = size.height / 2f
        val ratio = style.radialScale.coerceIn(0f, 1f)
        val baseR = size.height * (0.30f + 0.18f * ratio)
        drawArc(
            color = Color(palette.panelBackground),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(anchorX - baseR, anchorY - baseR),
            size = Size(baseR * 2f, baseR * 2f)
        )
        drawArc(
            color = Color(palette.borderColor),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(anchorX - baseR, anchorY - baseR),
            size = Size(baseR * 2f, baseR * 2f),
            style = Stroke(width = 2.dp.toPx())
        )
        val nodeDist = baseR * 0.68f
        val nodeR = (style.iconSizeDp * 0.28f).dp.toPx()
        val angles = listOf(120.0, 155.0, 195.0, 235.0)
        angles.forEachIndexed { idx, deg ->
            val rad = Math.toRadians(deg)
            val cx = anchorX + (nodeDist * cos(rad)).toFloat()
            val cy = anchorY + (nodeDist * sin(rad)).toFloat()
            val isHighlighted = idx == 1
            drawCircle(
                color = if (isHighlighted) Color(palette.accentColor).copy(alpha = 0.35f) else Color(palette.cardBackground),
                radius = nodeR,
                center = Offset(cx, cy)
            )
            if (isHighlighted) {
                drawCircle(
                    color = Color(palette.accentColor),
                    radius = nodeR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            drawCircle(
                color = Color(palette.textColor).copy(alpha = 0.78f),
                radius = nodeR * 0.36f,
                center = Offset(cx, cy)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
    title: String,
    swatches: List<Long>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    var showCustomPicker by remember { mutableStateOf(false) }
    val isTransparentSelected = (selectedHex ushr 24) == 0L
    val normalizedSelected = if (isTransparentSelected) 0x00000000L else ((selectedHex and 0x00FFFFFFL) or 0xFF000000L)
    val isCustomActive = !isTransparentSelected &&
        swatches.none { ((it and 0x00FFFFFFL) or 0xFF000000L) == normalizedSelected }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge)
                if (isTransparentSelected) {
                    Text(
                        "· None",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            TextButton(
                onClick = { showCustomPicker = true },
                modifier = Modifier.height(30.dp)
            ) {
                Text("Custom", style = MaterialTheme.typography.labelMedium)
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Transparent / No Color swatch (white circle with diagonal red slash)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF3F4F6))
                    .border(
                        width = if (isTransparentSelected) 3.dp else 1.dp,
                        color = if (isTransparentSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                        shape = CircleShape
                    )
                    .clickable { onSelect(0x00000000L) }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pad = 5.dp.toPx()
                    drawLine(
                        color = Color(0xFFEF4444),
                        start = Offset(pad, size.height - pad),
                        end = Offset(size.width - pad, pad),
                        strokeWidth = 2.5.dp.toPx()
                    )
                }
            }

            swatches.forEach { hex ->
                val isChosen = !isTransparentSelected &&
                    ((hex and 0x00FFFFFFL) or 0xFF000000L) == normalizedSelected
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isChosen) 3.dp else 1.dp,
                            color = if (isChosen) MaterialTheme.colorScheme.primary else Color.Gray,
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }

            // Custom Color swatch button
            val rainbowBrush = Brush.sweepGradient(
                listOf(
                    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                )
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .then(
                        if (isCustomActive) {
                            Modifier.background(Color(normalizedSelected))
                        } else {
                            Modifier.background(rainbowBrush)
                        }
                    )
                    .border(
                        width = if (isCustomActive) 3.dp else 1.dp,
                        color = if (isCustomActive) MaterialTheme.colorScheme.primary else Color.Gray,
                        shape = CircleShape
                    )
                    .clickable { showCustomPicker = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Customize $title",
                    tint = Color.White,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(2.dp)
                )
            }
        }
    }

    if (showCustomPicker) {
        CustomColorPickerDialog(
            title = "Customize $title",
            initialColorArgb = if (isTransparentSelected) 0xFF38BDF8L else normalizedSelected,
            onDismiss = { showCustomPicker = false },
            onConfirm = { pickedArgb ->
                onSelect(pickedArgb)
                showCustomPicker = false
            }
        )
    }
}

@Composable
private fun CustomColorPickerDialog(
    title: String,
    initialColorArgb: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialHsv = remember(initialColorArgb) {
        FloatArray(3).also { hsv ->
            AndroidColor.colorToHSV(initialColorArgb.toInt(), hsv)
        }
    }
    var hue by remember(initialColorArgb) { mutableStateOf(initialHsv[0]) }
    var saturation by remember(initialColorArgb) { mutableStateOf(initialHsv[1]) }
    var value by remember(initialColorArgb) { mutableStateOf(initialHsv[2]) }

    val currentColorInt = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
    val currentArgbLong = (currentColorInt.toLong() and 0x00FFFFFFL) or 0xFF000000L
    val formattedHex = String.format("#%06X", currentColorInt and 0xFFFFFF)

    var hexInput by remember(initialColorArgb) { mutableStateOf(formattedHex) }

    fun syncHexFromHsv() {
        val c = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        hexInput = String.format("#%06X", c and 0xFFFFFF)
    }

    val hueGradient = remember {
        Brush.horizontalGradient(
            listOf(
                Color(0xFFFF0000),
                Color(0xFFFFFF00),
                Color(0xFF00FF00),
                Color(0xFF00FFFF),
                Color(0xFF0000FF),
                Color(0xFFFF00FF),
                Color(0xFFFF0000)
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Live color preview bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(currentArgbLong))
                            .border(1.dp, Color.Gray.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val cleaned = raw.trim().uppercase()
                            hexInput = cleaned
                            val hexDigits = cleaned.removePrefix("#")
                            if (hexDigits.length == 6 && hexDigits.all { it in '0'..'9' || it in 'A'..'F' }) {
                                runCatching {
                                    val parsed = AndroidColor.parseColor("#$hexDigits")
                                    val hsv = FloatArray(3)
                                    AndroidColor.colorToHSV(parsed, hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    value = hsv[2]
                                }
                            }
                        },
                        label = { Text("Hex Color") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Hue slider with rainbow bar
                Column {
                    Text("Hue (${hue.roundToInt()}°)", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(hueGradient)
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            syncHexFromHsv()
                        },
                        valueRange = 0f..360f
                    )
                }

                // Saturation slider
                Column {
                    Text("Saturation (${(saturation * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = saturation,
                        onValueChange = {
                            saturation = it
                            syncHexFromHsv()
                        },
                        valueRange = 0f..1f
                    )
                }

                // Brightness slider
                Column {
                    Text("Brightness (${(value * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = value,
                        onValueChange = {
                            value = it
                            syncHexFromHsv()
                        },
                        valueRange = 0f..1f
                    )
                }
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = { onConfirm(currentArgbLong) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun StyleSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit = {}
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(
            value = value.coerceIn(range),
            onValueChange = onChange,
            onValueChangeFinished = onFinished,
            valueRange = range
        )
    }
}

@Composable
private fun InAppSidebarLivePreview(
    settings: SidebarSettings,
    preview: LivePreviewState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val baseEdge = if (settings.rightEdge.enabled) settings.rightEdge else settings.leftEdge
    val previewEdge = baseEdge.copy(layoutStyle = preview.layout)
    val resolvedSet = remember(settings, previewEdge.assignedSetId) {
        settings.resolveShortcutSet(previewEdge, null).first
    }
    val resolvedItems = remember(resolvedSet) {
        if (resolvedSet.isRecentAppsSet) {
            InstalledAppsProvider.getRecentApps(context, resolvedSet.recentAppsCount).map { app ->
                ShortcutItem.AppShortcut(
                    id = "recent_${app.packageName}",
                    packageName = app.packageName,
                    label = app.label
                )
            }
        } else {
            resolvedSet.items
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            object : FrameLayout(ctx) {
                override fun dispatchTouchEvent(ev: MotionEvent?): Boolean = false
            }.apply {
                isClickable = false
                isFocusable = false
            }
        },
        update = { container ->
            val palette = OverlayThemeResolver.resolve(container.context, preview.style)
            val scrimAlpha = if (preview.dimScreen) {
                (preview.dimAmount.coerceIn(0f, 1f) * 255f).toInt()
            } else {
                0
            }
            val anchorYRaw = container.resources.displayMetrics.heightPixels * 0.28f

            val existingChild = if (container.childCount > 0) container.getChildAt(0) else null
            if (preview.layout == SidebarLayoutStyle.RADIAL_PIE && existingChild is RadialMenuView) {
                existingChild.updateLiveStyle(
                    newPalette = palette,
                    newScrimAlpha = scrimAlpha,
                    newIconSizeDp = preview.style.iconSizeDp,
                    newRadialScale = preview.style.radialScale
                )
                return@AndroidView
            }

            val childView = if (preview.layout == SidebarLayoutStyle.RADIAL_PIE) {
                RadialMenuView(
                    context = container.context,
                    side = previewEdge.side,
                    anchorYRaw = anchorYRaw,
                    anchorToTouchPoint = true,
                    primarySetName = resolvedSet.name,
                    primaryItems = resolvedItems,
                    recentItems = emptyList(),
                    secondarySetName = null,
                    secondaryItems = emptyList(),
                    hoverSwitchDelayMs = previewEdge.radialHoverSwitchDelayMs,
                    stayOpenOnRelease = true,
                    palette = palette,
                    scrimAlpha = scrimAlpha,
                    iconSizeDp = preview.style.iconSizeDp,
                    radialScale = preview.style.radialScale,
                    hapticEnabled = false,
                    onItemSelected = {},
                    onDismiss = {}
                )
            } else {
                SidebarPanelFactory.createPanelOverlay(
                    context = container.context,
                    edge = previewEdge,
                    anchorYRaw = anchorYRaw,
                    items = resolvedItems,
                    setName = resolvedSet.name,
                    isAutoScenario = false,
                    style = preview.style,
                    hapticFeedback = false,
                    palette = palette,
                    scrimAlpha = scrimAlpha,
                    animateEntry = false,
                    onItemClicked = {},
                    onDismiss = {}
                ).rootView
            }

            container.removeAllViews()
            container.addView(
                childView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
    )
}

