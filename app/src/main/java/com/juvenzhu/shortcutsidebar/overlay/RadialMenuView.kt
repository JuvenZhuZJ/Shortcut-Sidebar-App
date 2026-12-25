package com.juvenzhu.shortcutsidebar.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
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
 * Supports both:
 *  - One-motion drag from edge handle -> hover icon -> release to launch
 *  - Tap-to-open -> tap icon to launch (tap outside to dismiss)
 */
@SuppressLint("ViewConstructor")
class RadialMenuView(
    context: Context,
    private val side: EdgeSide,
    private val anchorYRaw: Float,
    private val items: List<ShortcutItem>,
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
    private val nodes: List<RadialNode> = items.take(12).map { item ->
        RadialNode(
            item = item,
            drawable = ShortcutIconFactory.getDrawable(context, item, iconPx)
        )
    }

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

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val scale = radialScale.coerceIn(0.80f, 1.25f)
        anchorX = if (side == EdgeSide.RIGHT) w.toFloat() else 0f
        val minY = 170f * density * scale
        val maxY = (h - 170f * density * scale).coerceAtLeast(minY)
        anchorY = anchorYRaw.coerceIn(minY, maxY)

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
        // Subtle dim scrim
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)

        // Semicircle radial backdrop
        val arcRect = RectF(
            anchorX - outerBgRadius,
            anchorY - outerBgRadius,
            anchorX + outerBgRadius,
            anchorY + outerBgRadius
        )
        val sweepStart = if (side == EdgeSide.RIGHT) 90f else -90f
        canvas.drawArc(arcRect, sweepStart, 180f, true, arcBgPaint)
        canvas.drawArc(arcRect, sweepStart, 180f, false, arcBorderPaint)

        // Nodes
        nodes.forEachIndexed { idx, node ->
            val selected = idx == hoveredIndex
            val drawRadius = if (selected) node.radius * 1.14f else node.radius
            canvas.drawCircle(node.cx, node.cy, drawRadius, if (selected) highlightPaint else nodeBgPaint)
            if (selected) {
                canvas.drawCircle(node.cx, node.cy, drawRadius, highlightStrokePaint)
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

        // Floating label pill for hovered item
        val hovered = nodes.getOrNull(hoveredIndex)
        if (hovered != null) {
            val label = hovered.item.label
            val textWidth = labelTextPaint.measureText(label)
            val pillW = textWidth + 32f * density
            val pillH = 36f * density
            val pillX = (width / 2f).coerceIn(pillW / 2f + 16f * density, width - pillW / 2f - 16f * density)
            val pillY = (anchorY - outerBgRadius - 28f * density).coerceAtLeast(64f * density)
            val rect = RectF(pillX - pillW / 2f, pillY - pillH / 2f, pillX + pillW / 2f, pillY + pillH / 2f)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, labelBgPaint)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, arcBorderPaint)
            val fm = labelTextPaint.fontMetrics
            canvas.drawText(label, pillX, pillY - (fm.ascent + fm.descent) / 2f, labelTextPaint)
        }
    }

    fun handleExternalDragMove(rawX: Float, rawY: Float) {
        updateHover(rawX, rawY)
    }

    fun handleExternalDragUp(rawX: Float, rawY: Float) {
        if (rawX >= 0f && rawY >= 0f) {
            updateHover(rawX, rawY)
        }
        val selected = nodes.getOrNull(hoveredIndex)
        if (selected != null) {
            onItemSelected(selected.item)
        } else {
            onDismiss()
        }
    }

    private fun updateHover(x: Float, y: Float) {
        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        nodes.forEachIndexed { idx, node ->
            val d = hypot(x - node.cx, y - node.cy)
            if (d <= node.radius * 1.45f && d < bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        if (bestIdx != hoveredIndex) {
            hoveredIndex = bestIdx
            if (bestIdx >= 0 && hapticEnabled) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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
                onDismiss()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
