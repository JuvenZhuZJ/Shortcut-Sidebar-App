package com.juvenzhu.shortcutsidebar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Single unified trigger-zone bar showing Zone 1 (and optional Zone 2) on the same 0%–100% track.
 * Drag any of the 2 (or 4) thumbs directly to define where the edge sidebar can be triggered.
 */
@Composable
fun UnifiedTriggerZoneBar(
    zone1Top: Float,
    zone1Bottom: Float,
    zone2Enabled: Boolean,
    zone2Top: Float,
    zone2Bottom: Float,
    onZone1Change: (Float, Float) -> Unit,
    onZone2Change: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val zone1Color = MaterialTheme.colorScheme.primary
    val zone2Color = MaterialTheme.colorScheme.tertiary
    val thumbRing = MaterialTheme.colorScheme.surface

    val curZ1Top by rememberUpdatedState(zone1Top.coerceIn(0f, 0.97f))
    val curZ1Bot by rememberUpdatedState(zone1Bottom.coerceIn(curZ1Top + 0.03f, 1f))
    val curZ2Enabled by rememberUpdatedState(zone2Enabled)
    val curZ2Top by rememberUpdatedState(zone2Top.coerceIn(0f, 0.97f))
    val curZ2Bot by rememberUpdatedState(zone2Bottom.coerceIn(curZ2Top + 0.03f, 1f))
    val curOnZone1Change by rememberUpdatedState(onZone1Change)
    val curOnZone2Change by rememberUpdatedState(onZone2Change)

    // 0 = z1Top, 1 = z1Bot, 2 = z2Top, 3 = z2Bot
    var activeThumb by remember { mutableIntStateOf(-1) }

    Column(modifier = modifier.fillMaxWidth()) {
        val z1Label = "Zone 1: ${(curZ1Top * 100).roundToInt()}%–${(curZ1Bot * 100).roundToInt()}%"
        val z2Label = if (curZ2Enabled) "  ·  Zone 2: ${(curZ2Top * 100).roundToInt()}%–${(curZ2Bot * 100).roundToInt()}%" else ""
        Text(
            text = "$z1Label$z2Label",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = zone1Color
        )
        Spacer(Modifier.height(4.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val pad = 14.dp.toPx()
                            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                            val touchFrac = ((offset.x - pad) / usableW).coerceIn(0f, 1f)
                            val candidates = mutableListOf(
                                0 to abs(touchFrac - curZ1Top),
                                1 to abs(touchFrac - curZ1Bot)
                            )
                            if (curZ2Enabled) {
                                candidates.add(2 to abs(touchFrac - curZ2Top))
                                candidates.add(3 to abs(touchFrac - curZ2Bot))
                            }
                            activeThumb = candidates.minByOrNull { it.second }?.first ?: -1
                        },
                        onDragEnd = { activeThumb = -1 },
                        onDragCancel = { activeThumb = -1 },
                        onDrag = { change, _ ->
                            change.consume()
                            val pad = 14.dp.toPx()
                            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
                            val frac = ((change.position.x - pad) / usableW).coerceIn(0f, 1f)
                            val minSpan = 0.03f
                            when (activeThumb) {
                                0 -> curOnZone1Change(frac.coerceAtMost(curZ1Bot - minSpan), curZ1Bot)
                                1 -> curOnZone1Change(curZ1Top, frac.coerceAtLeast(curZ1Top + minSpan))
                                2 -> curOnZone2Change(frac.coerceAtMost(curZ2Bot - minSpan), curZ2Bot)
                                3 -> curOnZone2Change(curZ2Top, frac.coerceAtLeast(curZ2Top + minSpan))
                            }
                        }
                    )
                }
        ) {
            val pad = 14.dp.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val trackH = 10.dp.toPx()
            val thumbR = 11.dp.toPx()

            // Base full-edge track (0% -> 100%)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(pad, centerY - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )

            // Zone 1 segment
            val z1Start = pad + usableW * curZ1Top
            val z1End = pad + usableW * curZ1Bot
            drawRoundRect(
                color = zone1Color.copy(alpha = 0.85f),
                topLeft = Offset(z1Start, centerY - trackH / 2f),
                size = Size((z1End - z1Start).coerceAtLeast(4f), trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )

            // Zone 2 segment (drawn on the exact same bar!)
            if (curZ2Enabled) {
                val z2Start = pad + usableW * curZ2Top
                val z2End = pad + usableW * curZ2Bot
                drawRoundRect(
                    color = zone2Color.copy(alpha = 0.85f),
                    topLeft = Offset(z2Start, centerY - trackH / 2f),
                    size = Size((z2End - z2Start).coerceAtLeast(4f), trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
            }

            fun drawThumb(x: Float, color: Color, active: Boolean) {
                val r = if (active) thumbR * 1.15f else thumbR
                drawCircle(color = thumbRing, radius = r + 2.dp.toPx(), center = Offset(x, centerY))
                drawCircle(color = color, radius = r, center = Offset(x, centerY))
            }

            drawThumb(z1Start, zone1Color, activeThumb == 0)
            drawThumb(z1End, zone1Color, activeThumb == 1)
            if (curZ2Enabled) {
                drawThumb(pad + usableW * curZ2Top, zone2Color, activeThumb == 2)
                drawThumb(pad + usableW * curZ2Bot, zone2Color, activeThumb == 3)
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            Text("0% (Top)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text("100% (Bottom)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
