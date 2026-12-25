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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.data.VisualThemeMode
import com.juvenzhu.shortcutsidebar.overlay.OverlayThemeResolver
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StyleAndPrivacyTab(
    settings: SidebarSettings,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val context = LocalContext.current
    val palette = remember(
        settings.visualTheme,
        settings.customBgColorArgb,
        settings.customCardColorArgb,
        settings.customAccentColorArgb,
        settings.panelOpacity
    ) {
        OverlayThemeResolver.resolve(context, settings)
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
        // Live Preview Card (Grid Side Panel + Radial / Pie Menu)
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Live Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mini Grid Panel Preview
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0E1218)),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .clip(RoundedCornerShape((settings.panelCornerRadiusDp * 0.6f).dp))
                                    .background(Color(palette.panelBackground))
                                    .border(
                                        1.dp,
                                        Color(palette.borderColor),
                                        RoundedCornerShape((settings.panelCornerRadiusDp * 0.6f).dp)
                                    )
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                repeat(2) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        repeat(3) { idx ->
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(palette.cardBackground)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (idx == 0) Color(palette.accentColor)
                                                            else Color(palette.textColor).copy(alpha = 0.65f)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Grid Side Panel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // Mini Radial / Pie Menu Preview
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0E1218))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val anchorX = size.width
                                val anchorY = size.height / 2f
                                val baseR = (size.height * 0.44f) * settings.radialScale.coerceIn(0.8f, 1.25f)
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
                                val angles = listOf(125.0, 160.0, 200.0, 235.0)
                                angles.forEachIndexed { idx, deg ->
                                    val rad = Math.toRadians(deg)
                                    val cx = anchorX + (nodeDist * cos(rad)).toFloat()
                                    val cy = anchorY + (nodeDist * sin(rad)).toFloat()
                                    val isHighlighted = idx == 1
                                    drawCircle(
                                        color = if (isHighlighted) Color(palette.accentColor).copy(alpha = 0.35f) else Color(palette.cardBackground),
                                        radius = 12.dp.toPx(),
                                        center = Offset(cx, cy)
                                    )
                                    if (isHighlighted) {
                                        drawCircle(
                                            color = Color(palette.accentColor),
                                            radius = 12.dp.toPx(),
                                            center = Offset(cx, cy),
                                            style = Stroke(width = 2.dp.toPx())
                                        )
                                    }
                                    drawCircle(
                                        color = Color(palette.textColor).copy(alpha = 0.75f),
                                        radius = 4.dp.toPx(),
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Radial / Pie Menu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Theme & Colors Card
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Colors & Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                VisualThemeMode.entries.forEach { mode ->
                    val selected = settings.visualTheme == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { onUpdateSettings { it.copy(visualTheme = mode) } }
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

                // Picking any custom color swatch automatically switches to CUSTOM mode
                ColorSwatchRow(
                    title = "Panel & Radial Background Color",
                    swatches = bgSwatches,
                    selectedHex = settings.customBgColorArgb,
                    onSelect = { hex ->
                        onUpdateSettings {
                            it.copy(visualTheme = VisualThemeMode.CUSTOM, customBgColorArgb = hex)
                        }
                    }
                )

                ColorSwatchRow(
                    title = "Tile / Radial Node Surface Color",
                    swatches = cardSwatches,
                    selectedHex = settings.customCardColorArgb,
                    onSelect = { hex ->
                        onUpdateSettings {
                            it.copy(visualTheme = VisualThemeMode.CUSTOM, customCardColorArgb = hex)
                        }
                    }
                )

                ColorSwatchRow(
                    title = "Accent, Highlight Ring & Handle Color",
                    swatches = accentSwatches,
                    selectedHex = settings.customAccentColorArgb,
                    onSelect = { hex ->
                        onUpdateSettings {
                            it.copy(visualTheme = VisualThemeMode.CUSTOM, customAccentColorArgb = hex)
                        }
                    }
                )
            }
        }

        // Shape & Sizing Card
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Layout Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                StyleSlider(
                    label = "Panel & Radial Opacity (${(settings.panelOpacity * 100).roundToInt()}%)",
                    value = settings.panelOpacity,
                    range = 0.35f..1.0f,
                    onChange = { v -> onUpdateSettings { it.copy(panelOpacity = v) } }
                )
                StyleSlider(
                    label = "Grid / Dock Corner Roundness (${settings.panelCornerRadiusDp} dp)",
                    value = settings.panelCornerRadiusDp.toFloat(),
                    range = 8f..32f,
                    onChange = { v -> onUpdateSettings { it.copy(panelCornerRadiusDp = v.roundToInt()) } }
                )
                StyleSlider(
                    label = "Radial / Pie Menu Size (${(settings.radialScale * 100).roundToInt()}%)",
                    value = settings.radialScale,
                    range = 0.80f..1.25f,
                    onChange = { v -> onUpdateSettings { it.copy(radialScale = v) } }
                )
                StyleSlider(
                    label = "Shortcut Icon Size (${settings.iconSizeDp} dp)",
                    value = settings.iconSizeDp.toFloat(),
                    range = 36f..56f,
                    onChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v.roundToInt()) } }
                )
            }
        }

        // Privacy Guarantee Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Privacy & Safety Guarantee", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text("• On-demand network only: INTERNET is used exclusively when you tap Check/Download Update to contact api.github.com (with SHA-256 verification). Zero background requests.", style = MaterialTheme.typography.bodySmall)
                Text("• Zero analytics, ads, trackers, or third-party SDKs.", style = MaterialTheme.typography.bodySmall)
                Text("• All configuration is stored locally on-device with cloud auto-backup disabled.", style = MaterialTheme.typography.bodySmall)
                Text("• Optional Accessibility service sets canRetrieveWindowContent=\"false\" so it can never inspect screen text or passwords.", style = MaterialTheme.typography.bodySmall)
            }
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
