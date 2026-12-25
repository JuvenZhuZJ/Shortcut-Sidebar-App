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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.juvenzhu.shortcutsidebar.data.LayoutStyleConfig
import com.juvenzhu.shortcutsidebar.data.SidebarLayoutStyle
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.data.VisualThemeMode
import com.juvenzhu.shortcutsidebar.overlay.OverlayPalette
import com.juvenzhu.shortcutsidebar.overlay.OverlayThemeResolver
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StyleAndPrivacyTab(
    settings: SidebarSettings,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val context = LocalContext.current
    var selectedLayout by remember { mutableStateOf(SidebarLayoutStyle.GRID_PANEL) }
    val layoutStyle = settings.styleFor(selectedLayout)

    val palette = remember(layoutStyle) {
        OverlayThemeResolver.resolve(context, layoutStyle)
    }

    fun updateStyle(transform: (LayoutStyleConfig) -> LayoutStyleConfig) {
        onUpdateSettings { current ->
            current.withStyle(selectedLayout, transform(current.styleFor(selectedLayout)))
        }
    }

    val bgSwatches = listOf(
        0xFF1C212E, 0xFF0F172A, 0xFF141822, 0xFF1A2E26,
        0xFF2D1B2E, 0xFF312219, 0xFF000000, 0xFFF3F6FB, 0xFFFFFFFF
    )
    val cardSwatches = listOf(
        0xFF283044, 0xFF1E293B, 0xFF2A3B34, 0xFF3D2640,
        0xFF433025, 0xFF1A1A1A, 0xFFE2E8F0, 0xFFF1F5F9
    )
    val accentSwatches = listOf(
        0xFF8AB4F8, 0xFF1A73E8, 0xFF34A853, 0xFFFBBC04,
        0xFFEA4335, 0xFFA855F7, 0xFFEC4899, 0xFF14B8A6, 0xFFFFFFFF
    )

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
                        .background(Color(0xFF0E1218)),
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
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Colors & Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                VisualThemeMode.entries.forEach { mode ->
                    val selected = layoutStyle.visualTheme == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { updateStyle { it.copy(visualTheme = mode) } }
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

                // Curated Trendy Presets
                data class ThemePreset(
                    val name: String,
                    val bg: Long,
                    val card: Long,
                    val accent: Long,
                    val opacity: Float = 0.90f
                )
                val presets = remember {
                    listOf(
                        ThemePreset("Midnight Glass", 0xFF0F172A, 0xFF1E293B, 0xFF38BDF8, 0.88f),
                        ThemePreset("OLED Pitch", 0xFF000000, 0xFF161616, 0xFFFFFFFF, 0.95f),
                        ThemePreset("Nordic Frost", 0xFF2E3440, 0xFF3B4252, 0xFF88C0D0, 0.92f),
                        ThemePreset("Matcha Sage", 0xFF16211B, 0xFF22332A, 0xFF86EFAC, 0.92f),
                        ThemePreset("Cyber Violet", 0xFF171126, 0xFF251B3D, 0xFFC084FC, 0.90f),
                        ThemePreset("Warm Espresso", 0xFF1F1916, 0xFF302621, 0xFFF59E0B, 0.92f),
                        ThemePreset("Frosted Light", 0xFFF4F6FA, 0xFFFFFFFF, 0xFF2563EB, 0.92f)
                    )
                }

                Text("Curated Presets", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val isMatch = layoutStyle.visualTheme == VisualThemeMode.CUSTOM &&
                            layoutStyle.customBgColorArgb == preset.bg &&
                            layoutStyle.customCardColorArgb == preset.card &&
                            layoutStyle.customAccentColorArgb == preset.accent
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isMatch) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (isMatch) 1.5.dp else 0.5.dp,
                                    color = if (isMatch) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    updateStyle {
                                        it.copy(
                                            visualTheme = VisualThemeMode.CUSTOM,
                                            customBgColorArgb = preset.bg,
                                            customCardColorArgb = preset.card,
                                            customAccentColorArgb = preset.accent,
                                            panelOpacity = preset.opacity
                                        )
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(Color(preset.bg)).border(0.5.dp, Color.Gray, CircleShape))
                            Box(Modifier.size(12.dp).clip(CircleShape).background(Color(preset.accent)))
                            Text(preset.name, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                HorizontalDivider()

                ColorSwatchRow(
                    title = "Background Color",
                    swatches = bgSwatches,
                    selectedHex = layoutStyle.customBgColorArgb,
                    onSelect = { hex ->
                        updateStyle { it.copy(visualTheme = VisualThemeMode.CUSTOM, customBgColorArgb = hex) }
                    }
                )

                ColorSwatchRow(
                    title = if (selectedLayout == SidebarLayoutStyle.RADIAL_PIE) "Icon Node Color" else "Tile Surface Color",
                    swatches = cardSwatches,
                    selectedHex = layoutStyle.customCardColorArgb,
                    onSelect = { hex ->
                        updateStyle { it.copy(visualTheme = VisualThemeMode.CUSTOM, customCardColorArgb = hex) }
                    }
                )

                ColorSwatchRow(
                    title = "Accent, Highlight & Handle Color",
                    swatches = accentSwatches,
                    selectedHex = layoutStyle.customAccentColorArgb,
                    onSelect = { hex ->
                        updateStyle { it.copy(visualTheme = VisualThemeMode.CUSTOM, customAccentColorArgb = hex) }
                    }
                )
            }
        }

        // Shape & Sizing Card (tailored to selected layout)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Size & Shape", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                StyleSlider(
                    label = "Opacity (${(layoutStyle.panelOpacity * 100).roundToInt()}%)",
                    value = layoutStyle.panelOpacity,
                    range = 0.35f..1.0f,
                    onChange = { v -> updateStyle { it.copy(panelOpacity = v) } }
                )

                if (selectedLayout == SidebarLayoutStyle.RADIAL_PIE) {
                    StyleSlider(
                        label = "Radial Arc Size (${(layoutStyle.radialScale * 100).roundToInt()}%)",
                        value = layoutStyle.radialScale,
                        range = 0.80f..1.25f,
                        onChange = { v -> updateStyle { it.copy(radialScale = v) } }
                    )
                } else {
                    StyleSlider(
                        label = "Corner Roundness (${layoutStyle.cornerRadiusDp} dp)",
                        value = layoutStyle.cornerRadiusDp.toFloat(),
                        range = 8f..32f,
                        onChange = { v -> updateStyle { it.copy(cornerRadiusDp = v.roundToInt()) } }
                    )
                }

                StyleSlider(
                    label = "Icon Size (${layoutStyle.iconSizeDp} dp)",
                    value = layoutStyle.iconSizeDp.toFloat(),
                    range = 36f..56f,
                    onChange = { v -> updateStyle { it.copy(iconSizeDp = v.roundToInt()) } }
                )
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
        val baseR = (size.height * 0.44f) * style.radialScale.coerceIn(0.8f, 1.25f)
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEach { hex ->
                val isChosen = selectedHex == hex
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
        }
    }
}

@Composable
private fun StyleSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range)
    }
}
