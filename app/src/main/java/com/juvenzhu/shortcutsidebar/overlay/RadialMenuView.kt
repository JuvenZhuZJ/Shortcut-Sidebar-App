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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Dynamic, non-overlapping Canvas Radial / Pie Menu overlay.
 *
 * - Dynamically computes ring radii & node sizes from chord geometry so icons NEVER overlap
 *   regardless of icon size or shortcut count.
 * - Places Recent Apps (and overflow items) in a compact "flower petal" outer ring staggered
 *   between the inner Shortcut Set icons.
 * - Supports Stay-Open vs. Release-to-Close, Touch-Point vs. Centered anchoring, and
 *   Hover-Hold secondary Shortcut Set switching with move-away revert.
 */
@SuppressLint("ViewConstructor")
class RadialMenuView(
    context: Context,
    private val side: EdgeSide,
    private val anchorYRaw: Float,
    private val anchorToTouchPoint: Boolean = true,
    private val primarySetName: String,
    private val primaryItems: List<ShortcutItem>,
    private val recentItems: List<ShortcutItem> = emptyList(),
    private val secondarySetName: String? = null,
    private val secondaryItems: List<ShortcutItem> = emptyList(),
    private val hoverSwitchDelayMs: Int = 450,
    private val stayOpenOnRelease: Boolean = true,
    private val palette: OverlayPalette,
    private val scrimAlpha: Int = 85,
    private val iconSizeDp: Int,
    private val radialScale: Float = 1.0f,
    private val hapticEnabled: Boolean,
    private val onItemSelected: (ShortcutItem) -> Unit,
    private val onDismiss: () -> Unit
) : View(context) {

    private data class RadialNode(
        val item: ShortcutItem,
        val drawable: Drawable,
        val isRecentPetal: Boolean = false,
        var cx: Float = 0f,
        var cy: Float = 0f,
        var radius: Float = 0f,
        var iconHalfPx: Int = 0
    )

    private val density = resources.displayMetrics.density
    private val baseIconPx = (iconSizeDp.coerceIn(34, 56) * density).toInt()
    private val hasSecondarySet = !secondarySetName.isNullOrBlank() && secondaryItems.isNotEmpty()

    private var showingSecondary = false
    private var innerNodes: List<RadialNode> = emptyList()
    private var outerPetalNodes: List<RadialNode> = emptyList()
    private var allNodes: List<RadialNode> = emptyList()

    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(scrimAlpha.coerceIn(0, 255), 0, 0, 0)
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
    private val recentPetalBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(palette.accentColor, 110)
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * density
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
            val triggerNode = allNodes.getOrNull(hoveredIndex)
            if (triggerNode != null) {
                triggerAnchorX = triggerNode.cx
                triggerAnchorY = triggerNode.cy
                triggerAnchorRadius = triggerNode.radius
            }
            switchToSet(secondary = true)
        }
    }

    init {
        rebuildNodes(secondary = false)
    }

    private fun rebuildNodes(secondary: Boolean) {
        val activeSetItems = if (secondary) secondaryItems else primaryItems
        val innerCap = 7
        val primaryInner = activeSetItems.take(innerCap)
        val overflow = activeSetItems.drop(innerCap).take(6)

        val uniqueRecents = if (!secondary) {
            recentItems.filter { r ->
                val rPkg = (r as? ShortcutItem.AppShortcut)?.packageName
                rPkg == null || activeSetItems.none { (it as? ShortcutItem.AppShortcut)?.packageName == rPkg }
            }.take(6)
        } else {
            emptyList()
        }

        innerNodes = primaryInner.map { item ->
            RadialNode(
                item = item,
                drawable = ShortcutIconFactory.getDrawable(context, item, baseIconPx),
                isRecentPetal = false
            )
        }
        val outerList = buildList {
            overflow.forEach { item ->
                add(
                    RadialNode(
                        item = item,
                        drawable = ShortcutIconFactory.getDrawable(context, item, baseIconPx),
                        isRecentPetal = false
                    )
                )
            }
            uniqueRecents.forEach { item ->
                add(
                    RadialNode(
                        item = item,
                        drawable = ShortcutIconFactory.getDrawable(context, item, baseIconPx),
                        isRecentPetal = true
                    )
                )
            }
        }
        outerPetalNodes = outerList
        allNodes = innerNodes + outerPetalNodes
    }

    private fun switchToSet(secondary: Boolean) {
        if (showingSecondary == secondary) return
        showingSecondary = secondary
        removeCallbacks(hoverSwitchRunnable)
        hoverTargetIndex = -1
        hoverStartMs = 0L
        rebuildNodes(secondary)
        if (width > 0 && height > 0) {
            layoutCurrentNodes(width, height)
        }
        if (hapticEnabled) {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        hoveredIndex = if (lastTouchX >= 0f && lastTouchY >= 0f) {
            findHoveredIndex(lastTouchX, lastTouchY)
        } else {
            -1
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hoverSwitchRunnable)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        layoutCurrentNodes(w, h)
    }

    private fun layoutCurrentNodes(w: Int, h: Int) {
        val scale = radialScale.coerceIn(0.80f, 1.25f)
        val hasOuter = outerPetalNodes.isNotEmpty()

        // Max allowable total radius so the menu never clips off screen horizontally or vertically
        val safeTop = 64f * density
        val safeBottom = 56f * density
        val maxTotalRadius = min(w * 0.86f, ((h - safeTop - safeBottom) / 2f).coerceAtLeast(110f * density))
        var nodeR = (baseIconPx * 0.58f).coerceAtLeast(22f * density)
        var outerNodeR = nodeR * 0.88f

        val spanDeg = 144.0
        val startDeg = if (side == EdgeSide.RIGHT) 252.0 else -72.0
        val endDeg = if (side == EdgeSide.RIGHT) 108.0 else 72.0

        // 1. Compute dynamic inner radius guaranteed to have zero overlap for any icon size/count
        val innerCount = innerNodes.size
        val minChordGap = nodeR * 2.24f
        var innerRadius = 96f * density * scale
        if (innerCount > 1) {
            val stepRad = Math.toRadians(spanDeg) / (innerCount - 1)
            val requiredR = minChordGap / (2f * sin(stepRad / 2.0).toFloat().coerceAtLeast(0.08f))
            innerRadius = max(innerRadius, requiredR)
        }

        // 2. Compute compact "flower petal" outer radius nestled in the gaps between inner icons
        var outerRadius = if (hasOuter) {
            val flowerStep = (nodeR + outerNodeR) * 0.86f
            var r = innerRadius + flowerStep
            if (outerPetalNodes.size > 1) {
                val outerSpan = Math.toRadians(if (innerCount > 2) spanDeg else 132.0)
                val outerStepRad = outerSpan / (outerPetalNodes.size - 1)
                val reqOuterR = (outerNodeR * 2.20f) / (2f * sin(outerStepRad / 2.0).toFloat().coerceAtLeast(0.08f))
                r = max(r, reqOuterR)
            }
            r
        } else {
            innerRadius
        }

        val desiredOuterBg = outerRadius + (if (hasOuter) outerNodeR else nodeR) + 14f * density

        if (desiredOuterBg > maxTotalRadius && desiredOuterBg > 0f) {
            val shrink = maxTotalRadius / desiredOuterBg
            innerRadius *= shrink
            outerRadius *= shrink
            nodeR *= shrink
            outerNodeR *= shrink
            outerBgRadius = maxTotalRadius
        } else {
            outerBgRadius = desiredOuterBg
        }

        val winLoc = IntArray(2)
        getLocationOnScreen(winLoc)
        val localAnchorY = anchorYRaw - winLoc[1].toFloat()

        anchorX = if (side == EdgeSide.RIGHT) w.toFloat() else 0f
        val minY = (safeTop + outerBgRadius).coerceAtMost(h / 2f)
        val maxY = (h - safeBottom - outerBgRadius).coerceAtLeast(minY)
        anchorY = if (anchorToTouchPoint) {
            localAnchorY.coerceIn(minY, maxY)
        } else {
            h / 2f
        }

        // Place inner ring nodes & record their angles
        val innerAngles = DoubleArray(innerCount)
        for (i in 0 until innerCount) {
            val frac = if (innerCount == 1) 0.5 else i.toDouble() / (innerCount - 1).toDouble()
            val deg = startDeg + (endDeg - startDeg) * frac
            innerAngles[i] = deg
            val rad = Math.toRadians(deg)
            val node = innerNodes[i]
            node.cx = anchorX + (innerRadius * cos(rad)).toFloat()
            node.cy = anchorY + (innerRadius * sin(rad)).toFloat()
            node.radius = nodeR
            node.iconHalfPx = (nodeR * 0.72f).toInt()
        }

        // Place outer "flower petal" nodes staggered between the inner ring angles
        if (hasOuter) {
            val petalAngles = mutableListOf<Double>()
            if (innerCount >= 2) {
                for (i in 0 until innerCount - 1) {
                    petalAngles.add((innerAngles[i] + innerAngles[i + 1]) / 2.0)
                }
                // If there are more petals than inner gaps, add symmetric end petals
                val step = (endDeg - startDeg) / (innerCount - 1)
                var extraIdx = 1
                while (petalAngles.size < outerPetalNodes.size) {
                    val before = startDeg - step * 0.5 * extraIdx
                    val after = endDeg + step * 0.5 * extraIdx
                    if (petalAngles.size < outerPetalNodes.size) petalAngles.add(0, before)
                    if (petalAngles.size < outerPetalNodes.size) petalAngles.add(after)
                    extraIdx++
                }
                // Center-select if we have fewer petals than gaps so the flower stays balanced
                val trimmed = if (petalAngles.size > outerPetalNodes.size) {
                    val drop = (petalAngles.size - outerPetalNodes.size) / 2
                    petalAngles.subList(drop, drop + outerPetalNodes.size)
                } else {
                    petalAngles
                }
                outerPetalNodes.forEachIndexed { idx, node ->
                    val rad = Math.toRadians(trimmed[idx])
                    node.cx = anchorX + (outerRadius * cos(rad)).toFloat()
                    node.cy = anchorY + (outerRadius * sin(rad)).toFloat()
                    node.radius = outerNodeR
                    node.iconHalfPx = (outerNodeR * 0.72f).toInt()
                }
            } else {
                val pStart = if (side == EdgeSide.RIGHT) 245.0 else -65.0
                val pEnd = if (side == EdgeSide.RIGHT) 115.0 else 65.0
                outerPetalNodes.forEachIndexed { idx, node ->
                    val frac = if (outerPetalNodes.size == 1) 0.5 else idx.toDouble() / (outerPetalNodes.size - 1).toDouble()
                    val rad = Math.toRadians(pStart + (pEnd - pStart) * frac)
                    node.cx = anchorX + (outerRadius * cos(rad)).toFloat()
                    node.cy = anchorY + (outerRadius * sin(rad)).toFloat()
                    node.radius = outerNodeR
                    node.iconHalfPx = (outerNodeR * 0.72f).toInt()
                }
            }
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
        allNodes.forEachIndexed { idx, node ->
            val selected = idx == hoveredIndex
            val drawRadius = if (selected) node.radius * 1.14f else node.radius
            canvas.drawCircle(node.cx, node.cy, drawRadius, if (selected) highlightPaint else nodeBgPaint)
            if (selected) {
                canvas.drawCircle(node.cx, node.cy, drawRadius, highlightStrokePaint)
            } else if (node.isRecentPetal) {
                canvas.drawCircle(node.cx, node.cy, drawRadius, recentPetalBorderPaint)
            }

            // Draw circular hover-hold progress ring when counting down to secondary set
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

            val halfIcon = if (selected) (node.iconHalfPx * 1.12f).toInt() else node.iconHalfPx
            node.drawable.alpha = 255
            node.drawable.setBounds(
                (node.cx - halfIcon).toInt(),
                (node.cy - halfIcon).toInt(),
                (node.cx + halfIcon).toInt(),
                (node.cy + halfIcon).toInt()
            )
            node.drawable.draw(canvas)
        }

        // Floating label pill
        val hovered = allNodes.getOrNull(hoveredIndex)
        val pillText = when {
            hovered != null && showingSecondary -> "${secondarySetName}: ${hovered.item.label}"
            hovered != null && hovered.isRecentPetal -> "Recent · ${hovered.item.label}"
            hovered != null -> hovered.item.label
            showingSecondary -> secondarySetName ?: primarySetName
            else -> null
        }
        if (pillText != null) {
            val textWidth = labelTextPaint.measureText(pillText)
            val pillW = textWidth + 32f * density
            val pillH = 36f * density
            val pillX = (width / 2f).coerceIn(pillW / 2f + 16f * density, width - pillW / 2f - 16f * density)
            val pillY = (anchorY - outerBgRadius - 24f * density).coerceAtLeast(56f * density)
            val rect = RectF(pillX - pillW / 2f, pillY - pillH / 2f, pillX + pillW / 2f, pillY + pillH / 2f)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, labelBgPaint)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, arcBorderPaint)
            val fm = labelTextPaint.fontMetrics
            canvas.drawText(pillText, pillX, pillY - (fm.ascent + fm.descent) / 2f, labelTextPaint)
        }
    }

    private val screenLoc = IntArray(2)

    fun handleExternalDragMove(rawX: Float, rawY: Float) {
        getLocationOnScreen(screenLoc)
        updateHover(rawX - screenLoc[0], rawY - screenLoc[1])
    }

    fun handleExternalDragUp(rawX: Float, rawY: Float, forceAutoFold: Boolean = false) {
        removeCallbacks(hoverSwitchRunnable)
        hoverStartMs = 0L
        hoverTargetIndex = -1
        if (rawX >= 0f && rawY >= 0f) {
            getLocationOnScreen(screenLoc)
            updateHover(rawX - screenLoc[0], rawY - screenLoc[1])
        }
        val selected = allNodes.getOrNull(hoveredIndex)
        if (selected != null) {
            onItemSelected(selected.item)
        } else if (forceAutoFold || !stayOpenOnRelease) {
            onDismiss()
        } else {
            hoveredIndex = -1
            invalidate()
        }
    }

    private fun findHoveredIndex(x: Float, y: Float): Int {
        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        allNodes.forEachIndexed { idx, node ->
            val d = hypot(x - node.cx, y - node.cy)
            if (d <= node.radius * 1.35f && d < bestDist) {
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
                val selected = allNodes.getOrNull(hoveredIndex)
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
