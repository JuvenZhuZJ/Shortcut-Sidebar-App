package com.juvenzhu.shortcutsidebar.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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
    private var palette: OverlayPalette,
    private var scrimAlpha: Int = 85,
    private var iconSizeDp: Int,
    private var radialScale: Float = 1.0f,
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
    private var baseIconPx = (iconSizeDp.coerceIn(28, 64) * density).toInt()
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
        color = if (palette.accentColor == Color.TRANSPARENT) Color.TRANSPARENT else ColorUtils.setAlphaComponent(palette.accentColor, 110)
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * density
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (palette.accentColor == Color.TRANSPARENT) Color.TRANSPARENT else ColorUtils.setAlphaComponent(palette.accentColor, 95)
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

    /** Updates style properties in-place for zero-flicker live preview while dragging sliders. */
    fun updateLiveStyle(
        newPalette: OverlayPalette,
        newScrimAlpha: Int,
        newIconSizeDp: Int,
        newRadialScale: Float
    ) {
        palette = newPalette
        scrimAlpha = newScrimAlpha
        iconSizeDp = newIconSizeDp
        radialScale = newRadialScale
        baseIconPx = (iconSizeDp.coerceIn(28, 64) * density).toInt()

        scrimPaint.color = Color.argb(scrimAlpha.coerceIn(0, 255), 0, 0, 0)
        arcBgPaint.color = palette.panelBackground
        arcBorderPaint.color = palette.borderColor
        nodeBgPaint.color = palette.cardBackground
        recentPetalBorderPaint.color = if (palette.accentColor == Color.TRANSPARENT) {
            Color.TRANSPARENT
        } else {
            ColorUtils.setAlphaComponent(palette.accentColor, 110)
        }
        highlightPaint.color = if (palette.accentColor == Color.TRANSPARENT) {
            Color.TRANSPARENT
        } else {
            ColorUtils.setAlphaComponent(palette.accentColor, 95)
        }
        highlightStrokePaint.color = palette.accentColor
        holdProgressPaint.color = palette.accentColor

        if (width > 0 && height > 0) {
            layoutCurrentNodes(width, height)
        }
        invalidate()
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
        // radialScale is a true 0.0f..1.0f relative ratio:
        // 0% = tightest non-overlapping arc for current icon size & count, 100% = widest screen-safe arc
        val ratio = radialScale.coerceIn(0f, 1f)
        val hasOuter = outerPetalNodes.isNotEmpty()

        val safeTop = 64f * density
        val safeBottom = 56f * density
        val edgePad = 8f * density
        var nodeR = (baseIconPx * 0.56f).coerceAtLeast(15f * density)
        var outerNodeR = nodeR * 0.86f

        val spanDeg = 156.0
        val startDeg = if (side == EdgeSide.RIGHT) 258.0 else -78.0
        val endDeg = if (side == EdgeSide.RIGHT) 102.0 else 78.0
        val endCosAbs = kotlin.math.abs(cos(Math.toRadians(startDeg))).toFloat()

        val innerCount = innerNodes.size
        // 1. Tightest non-overlapping inner radius (0% on slider) based on icon size & count
        val minChordGap = nodeR * 1.62f
        val minInnerRadius = if (innerCount > 1) {
            val stepRad = Math.toRadians(spanDeg) / (innerCount - 1)
            (minChordGap / (2f * sin(stepRad / 2.0).toFloat().coerceAtLeast(0.08f)))
                .coerceAtLeast(nodeR * 1.45f)
        } else {
            nodeR * 1.8f
        }

        // 2. Maximum comfortable screen-safe inner radius (100% on slider)
        val extraOuterReach = if (hasOuter) (nodeR + outerNodeR) * 0.72f + outerNodeR else nodeR
        val maxTotalRadius = min(w * 0.86f, ((h - safeTop - safeBottom) / 2f).coerceAtLeast(110f * density))
        val screenMaxInner = (maxTotalRadius - extraOuterReach - 12f * density).coerceAtLeast(minInnerRadius)
        val maxInnerRadius = min(screenMaxInner, minInnerRadius + 135f * density).coerceAtLeast(minInnerRadius)

        var innerRadius = minInnerRadius + (maxInnerRadius - minInnerRadius) * ratio

        // 3. Compute compact "flower petal" outer radius nestled in the gaps between inner icons
        var outerRadius = if (hasOuter) {
            val flowerStep = (nodeR + outerNodeR) * 0.72f
            var r = innerRadius + flowerStep
            if (outerPetalNodes.size > 1) {
                val outerSpan = Math.toRadians(if (innerCount > 2) spanDeg else 140.0)
                val outerStepRad = outerSpan / (outerPetalNodes.size - 1)
                val reqOuterR = (outerNodeR * 1.62f) / (2f * sin(outerStepRad / 2.0).toFloat().coerceAtLeast(0.08f))
                r = max(r, reqOuterR)
            }
            r
        } else {
            innerRadius
        }

        // 4. Relative horizontal anchor inset so top/bottom arc icons are NEVER cropped by the screen edge
        val iconVisualRadius = nodeR * 0.78f + edgePad
        var inwardShift = (iconVisualRadius - innerRadius * endCosAbs).coerceAtLeast(0f)
        val availWidthRadius = (w - inwardShift - edgePad).coerceAtLeast(100f * density)
        val effectiveMaxTotal = min(maxTotalRadius, availWidthRadius)

        val desiredOuterBg = outerRadius + (if (hasOuter) outerNodeR else nodeR) + 12f * density
        if (desiredOuterBg > effectiveMaxTotal && desiredOuterBg > 0f) {
            val shrink = effectiveMaxTotal / desiredOuterBg
            innerRadius *= shrink
            outerRadius *= shrink
            nodeR *= shrink
            outerNodeR *= shrink
            outerBgRadius = effectiveMaxTotal
            val shrunkVisualR = nodeR * 0.78f + edgePad
            inwardShift = (shrunkVisualR - innerRadius * endCosAbs).coerceAtLeast(0f)
        } else {
            outerBgRadius = desiredOuterBg
        }

        val winLoc = IntArray(2)
        getLocationOnScreen(winLoc)
        val localAnchorY = anchorYRaw - winLoc[1].toFloat()

        anchorX = if (side == EdgeSide.RIGHT) w.toFloat() - inwardShift else inwardShift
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

    private val arcFillPath = Path()
    private val arcBorderPath = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)

        val arcRect = RectF(
            anchorX - outerBgRadius,
            anchorY - outerBgRadius,
            anchorX + outerBgRadius,
            anchorY + outerBgRadius
        )
        arcFillPath.reset()
        arcBorderPath.reset()
        if (side == EdgeSide.RIGHT) {
            val rightEdge = width.toFloat()
            arcBorderPath.moveTo(rightEdge, anchorY - outerBgRadius)
            if (anchorX < rightEdge) {
                arcBorderPath.lineTo(anchorX, anchorY - outerBgRadius)
            }
            arcBorderPath.arcTo(arcRect, 270f, -180f, false)
            if (anchorX < rightEdge) {
                arcBorderPath.lineTo(rightEdge, anchorY + outerBgRadius)
            }
            arcFillPath.set(arcBorderPath)
            arcFillPath.close()
        } else {
            arcBorderPath.moveTo(0f, anchorY - outerBgRadius)
            if (anchorX > 0f) {
                arcBorderPath.lineTo(anchorX, anchorY - outerBgRadius)
            }
            arcBorderPath.arcTo(arcRect, -90f, 180f, false)
            if (anchorX > 0f) {
                arcBorderPath.lineTo(0f, anchorY + outerBgRadius)
            }
            arcFillPath.set(arcBorderPath)
            arcFillPath.close()
        }
        canvas.drawPath(arcFillPath, arcBgPaint)
        canvas.drawPath(arcBorderPath, arcBorderPaint)

        // Draw clean app icons directly on the arc without redundant overlapping circular halos
        allNodes.forEachIndexed { idx, node ->
            val selected = idx == hoveredIndex
            val drawRadius = if (selected) node.iconHalfPx * 1.24f else node.iconHalfPx * 1.08f
            if (selected) {
                canvas.drawCircle(node.cx, node.cy, drawRadius, highlightPaint)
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

        // Return to default set when finger slides back to the trigger screen edge (never on empty space between icons)
        if (showingSecondary) {
            val edgeReturnStripPx = 28f * density
            val atEdge = if (side == EdgeSide.RIGHT) {
                width > 0 && x >= width - edgeReturnStripPx
            } else {
                x <= edgeReturnStripPx
            }
            if (atEdge) {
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
