package com.juvenzhu.shortcutsidebar.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.core.graphics.ColorUtils
import com.juvenzhu.shortcutsidebar.data.EdgeSide
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * High-FPS Canvas radial/pie menu overlay.
 *
 * Features:
 *  - Stay-open-on-release OR auto-fold-on-release mode
 *  - Hover-hold on an icon for [hoverSwitchDelayMs] to switch to [secondaryItems],
 *    with a visual circular progress ring; moving finger away reverts back to the default set.
 */
@SuppressLint("ViewConstructor")
class RadialMenuView(
    context: Context,
    private val side: EdgeSide,
    private val anchorYRaw: Float,
    private val primarySetName: String,
    private val primaryItems: List<ShortcutItem>,
    private val secondarySetName: String? = null,
    private val secondaryItems: List<ShortcutItem> = emptyList(),
    private val hoverSwitchDelayMs: Int = 450,
    private val stayOpenOnRelease: Boolean = true,
    private val palette: OverlayPalette,
    private val iconSizeDp: Int,
    private val radialScale: Float = 1.0f,
    private val hapticEnabled: Boolean,
    private val onItemSelected: (ShortcutItem) -> Unit,
    private val onDismiss: () -> Unit
) : View(context) {

    private data class RadialNode(
        val item: ShortcutItem,
        val drawable: Drawable,
        var cx: Float = 0f,
        var cy: Float = 0f,
        var radius: Float = 0f
    )

    private val density = resources.displayMetrics.density
    private val iconPx = (iconSizeDp.coerceIn(36, 56) * density).toInt()
    private val hasSecondarySet = !secondarySetName.isNullOrBlank() && secondaryItems.isNotEmpty()

    private var showingSecondary = false
    private var nodes: List<RadialNode> = buildNodes(primaryItems)

    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#55000000")
    }
    private val arcBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.panelBackground
        style = Paint.Style.FILL
    }
    private val arcBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.borderColor
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }
    private val nodeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.cardBackground
        style = Paint.Style.FILL
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(palette.accentColor, 95)
        style = Paint.Style.FILL
    }
    private val highlightStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accentColor
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    private val holdProgressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accentColor
        style = Paint.Style.STROKE
        strokeWidth = 3.5f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.panelBackground
        style = Paint.Style.FILL
    }
    private val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textColor
        textSize = 14f * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private var anchorX = 0f
    private var anchorY = 0f
    private var outerBgRadius = 0f
    private var hoveredIndex = -1

    // Hover-hold state for switching to secondary ShortcutSet
    private var hoverStartMs = 0L
    private var hoverTargetIndex = -1
    private var triggerAnchorX = 0f
    private var triggerAnchorY = 0f
    private var triggerAnchorRadius = 0f
    private var lastTouchX = -1f
    private var lastTouchY = -1f

    private val hoverSwitchRunnable = Runnable {
        if (!showingSecondary && hasSecondarySet && hoveredIndex == hoverTargetIndex && hoveredIndex >= 0) {
            val triggerNode = nodes.getOrNull(hoveredIndex)
            if (triggerNode != null) {
                triggerAnchorX = triggerNode.cx
                triggerAnchorY = triggerNode.cy
                triggerAnchorRadius = triggerNode.radius
            }
            switchToSet(secondary = true)
        }
    }

    private fun buildNodes(items: List<ShortcutItem>): List<RadialNode> =
        items.take(12).map { item ->
            RadialNode(
                item = item,
                drawable = ShortcutIconFactory.getDrawable(context, item, iconPx)
            )
        }

    private fun switchToSet(secondary: Boolean) {
        if (showingSecondary == secondary) return
        showingSecondary = secondary
        removeCallbacks(hoverSwitchRunnable)
        hoverTargetIndex = -1
        hoverStartMs = 0L
        nodes = buildNodes(if (secondary) secondaryItems else primaryItems)
        layoutCurrentNodes()
        if (hapticEnabled) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        if (lastTouchX >= 0f && lastTouchY >= 0f) {
            hoveredIndex = findHoveredIndex(lastTouchX, lastTouchY)
        } else {
            hoveredIndex = -1
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hoverSwitchRunnable)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val scale = radialScale.coerceIn(0.80f, 1.25f)
        anchorX = if (side == EdgeSide.RIGHT) w.toFloat() else 0f
        val minY = 170f * density * scale
        val maxY = (h - 170f * density * scale).coerceAtLeast(minY)
        anchorY = anchorYRaw.coerceIn(minY, maxY)
        layoutCurrentNodes()
    }

    private fun layoutCurrentNodes() {
        val scale = radialScale.coerceIn(0.80f, 1.25f)
        val innerCount = nodes.size.coerceAtMost(6)
        val outerCount = (nodes.size - innerCount).coerceAtLeast(0)
        val innerRadius = 112f * density * scale
        val outerRadius = 186f * density * scale
        outerBgRadius = (if (outerCount > 0) 226f else 154f) * density * scale
        val nodeRadius = (iconPx * 0.62f).coerceAtLeast(26f * density)

        layoutArc(0, innerCount, innerRadius, nodeRadius)
        if (outerCount > 0) {
            layoutArc(innerCount, outerCount, outerRadius, nodeRadius)
        }
    }

    private fun layoutArc(startIdx: Int, count: Int, radius: Float, nodeRadius: Float) {
        if (count <= 0) return
        val startDeg = if (side == EdgeSide.RIGHT) 115.0 else -65.0
        val endDeg = if (side == EdgeSide.RIGHT) 245.0 else 65.0
        for (i in 0 until count) {
            val fraction = if (count == 1) 0.5 else i.toDouble() / (count - 1).toDouble()
            val angleRad = Math.toRadians(startDeg + (endDeg - startDeg) * fraction)
            val node = nodes[startIdx + i]
            node.cx = anchorX + (radius * cos(angleRad)).toFloat()
            node.cy = anchorY + (radius * sin(angleRad)).toFloat()
            node.radius = nodeRadius
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)

        val arcRect = RectF(
            anchorX - outerBgRadius,
            anchorY - outerBgRadius,
            anchorX + outerBgRadius,
            anchorY + outerBgRadius
        )
        val sweepStart = if (side == EdgeSide.RIGHT) 90f else -90f
        canvas.drawArc(arcRect, sweepStart, 180f, true, arcBgPaint)
        canvas.drawArc(arcRect, sweepStart, 180f, false, arcBorderPaint)

        // Draw nodes
        nodes.forEachIndexed { idx, node ->
            val selected = idx == hoveredIndex
            val drawRadius = if (selected) node.radius * 1.14f else node.radius
            canvas.drawCircle(node.cx, node.cy, drawRadius, if (selected) highlightPaint else nodeBgPaint)
            if (selected) {
                canvas.drawCircle(node.cx, node.cy, drawRadius, highlightStrokePaint)
            }

            // Draw circular hover-hold progress ring if counting down to secondary set
            if (!showingSecondary && hasSecondarySet && selected && hoverTargetIndex == idx && hoverStartMs > 0L) {
                val elapsed = SystemClock.uptimeMillis() - hoverStartMs
                val progress = (elapsed.toFloat() / hoverSwitchDelayMs.coerceAtLeast(150)).coerceIn(0f, 1f)
                val ringR = drawRadius + 4f * density
                val ringRect = RectF(node.cx - ringR, node.cy - ringR, node.cx + ringR, node.cy + ringR)
                canvas.drawArc(ringRect, -90f, 360f * progress, false, holdProgressPaint)
                if (progress < 1f) {
                    postInvalidateOnAnimation()
                }
            }

            val halfIcon = (iconPx * (if (selected) 0.56f else 0.48f)).toInt()
            node.drawable.setBounds(
                (node.cx - halfIcon).toInt(),
                (node.cy - halfIcon).toInt(),
                (node.cx + halfIcon).toInt(),
                (node.cy + halfIcon).toInt()
            )
            node.drawable.draw(canvas)
        }

        // Floating pill label (hovered item name or active set indicator when in secondary set)
        val hovered = nodes.getOrNull(hoveredIndex)
        val pillText = when {
            hovered != null && showingSecondary -> "${secondarySetName}: ${hovered.item.label}"
            hovered != null -> hovered.item.label
            showingSecondary -> secondarySetName ?: primarySetName
            else -> null
        }
        if (pillText != null) {
            val textWidth = labelTextPaint.measureText(pillText)
            val pillW = textWidth + 32f * density
            val pillH = 36f * density
            val pillX = (width / 2f).coerceIn(pillW / 2f + 16f * density, width - pillW / 2f - 16f * density)
            val pillY = (anchorY - outerBgRadius - 28f * density).coerceAtLeast(64f * density)
            val rect = RectF(pillX - pillW / 2f, pillY - pillH / 2f, pillX + pillW / 2f, pillY + pillH / 2f)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, labelBgPaint)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, arcBorderPaint)
            val fm = labelTextPaint.fontMetrics
            canvas.drawText(pillText, pillX, pillY - (fm.ascent + fm.descent) / 2f, labelTextPaint)
        }
    }

    fun handleExternalDragMove(rawX: Float, rawY: Float) {
        updateHover(rawX, rawY)
    }

    fun handleExternalDragUp(rawX: Float, rawY: Float) {
        removeCallbacks(hoverSwitchRunnable)
        hoverStartMs = 0L
        hoverTargetIndex = -1
        if (rawX >= 0f && rawY >= 0f) {
            updateHover(rawX, rawY)
        }
        val selected = nodes.getOrNull(hoveredIndex)
        if (selected != null) {
            onItemSelected(selected.item)
        } else if (!stayOpenOnRelease) {
            onDismiss()
        } else {
            // Stay open on screen even after finger is lifted!
            hoveredIndex = -1
            invalidate()
        }
    }

    private fun findHoveredIndex(x: Float, y: Float): Int {
        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        nodes.forEachIndexed { idx, node ->
            val d = hypot(x - node.cx, y - node.cy)
            if (d <= node.radius * 1.45f && d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        return bestIdx
    }

    private fun updateHover(x: Float, y: Float) {
        lastTouchX = x
        lastTouchY = y
        val bestIdx = findHoveredIndex(x, y)

        // If currently showing secondary set and finger moved away from both trigger spot & secondary icons -> revert to default set!
        if (showingSecondary && bestIdx == -1) {
            val distFromTrigger = hypot(x - triggerAnchorX, y - triggerAnchorY)
            if (distFromTrigger > triggerAnchorRadius * 1.45f) {
                switchToSet(secondary = false)
                return
            }
        }

        if (bestIdx != hoveredIndex) {
            hoveredIndex = bestIdx
            removeCallbacks(hoverSwitchRunnable)
            hoverStartMs = 0L
            hoverTargetIndex = -1

            if (bestIdx >= 0) {
                if (hapticEnabled) {
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                if (!showingSecondary && hasSecondarySet) {
                    hoverTargetIndex = bestIdx
                    hoverStartMs = SystemClock.uptimeMillis()
                    postDelayed(hoverSwitchRunnable, hoverSwitchDelayMs.coerceIn(150, 2000).toLong())
                }
            }
            invalidate()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                updateHover(event.x, event.y)
                return true
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(hoverSwitchRunnable)
                hoverStartMs = 0L
                hoverTargetIndex = -1
                updateHover(event.x, event.y)
                val selected = nodes.getOrNull(hoveredIndex)
                if (selected != null) {
                    if (hapticEnabled) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onItemSelected(selected.item)
                } else {
                    onDismiss()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(hoverSwitchRunnable)
                onDismiss()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
