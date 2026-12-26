package com.juvenzhu.shortcutsidebar.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.view.ViewCompat
import com.juvenzhu.shortcutsidebar.data.EdgeConfig
import com.juvenzhu.shortcutsidebar.data.EdgeSide
import com.juvenzhu.shortcutsidebar.data.SidebarLayoutStyle
import com.juvenzhu.shortcutsidebar.data.TriggerMode
import kotlin.math.abs

/**
 * Edge trigger handle that sits on the left or right screen border.
 *
 * - Draws a single clean bar whose visual width equals the exact touch width (no double-layer box).
 * - Supports inward swipe and/or long-hold (240ms) triggering.
 * - Long-hold always forwards drag and automatically folds back up when the finger lifts.
 */
@SuppressLint("ViewConstructor")
class EdgeHandleView(
    context: Context,
    private var edgeConfig: EdgeConfig,
    private var handleColor: Int,
    private var hapticEnabled: Boolean,
    private val onOpenSwiped: (EdgeConfig, Float, Boolean) -> Unit,
    private val onDragMove: (Float, Float) -> Unit,
    private val onDragUp: (Float, Float, Boolean) -> Unit
) : View(context) {

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val swipeThresholdPx = 14f * density
    private val longHoldDelayMs = 240L

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val barRect = RectF()
    private val exclusionRects = listOf(Rect())

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var triggered = false
    private var triggeredByLongHold = false
    private var forwardingDrag = false
    private var isPressedState = false

    private val longHoldRunnable = Runnable {
        if (!triggered && isPressedState && edgeConfig.triggerMode != TriggerMode.SWIPE_IN) {
            triggered = true
            triggeredByLongHold = true
            forwardingDrag = true
            if (hapticEnabled) {
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
            onOpenSwiped(edgeConfig, lastRawY, true)
            onDragMove(lastRawX, lastRawY)
        }
    }

    init {
        isClickable = true
        isFocusable = false
        updateVisuals()
    }

    fun updateConfig(newEdge: EdgeConfig, newHandleColor: Int, newHaptic: Boolean) {
        edgeConfig = newEdge
        handleColor = newHandleColor
        hapticEnabled = newHaptic
        updateVisuals()
        invalidate()
    }

    private fun updateVisuals() {
        val baseAlpha = edgeConfig.handleAlpha.coerceIn(0f, 1f)
        val effectiveAlpha = when {
            baseAlpha <= 0.001f -> if (isPressedState) 0.25f else 0f
            isPressedState -> (baseAlpha + 0.30f).coerceAtMost(1f)
            else -> baseAlpha
        }
        val alphaInt = (effectiveAlpha * 255f).toInt().coerceIn(0, 255)
        barPaint.color = (handleColor and 0x00FFFFFF) or (alphaInt shl 24)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longHoldRunnable)
        super.onDetachedFromWindow()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        exclusionRects[0].set(0, 0, width, height)
        ViewCompat.setSystemGestureExclusionRects(this, exclusionRects)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if ((barPaint.color ushr 24) == 0) return

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // Single clean bar filling the exact touch width (no lighter outer zone)
        val radius = (w / 2f).coerceAtMost(h / 2f)
        barRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(barRect, radius, radius, barPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                triggered = false
                triggeredByLongHold = false
                forwardingDrag = false
                isPressedState = true
                updateVisuals()
                invalidate()

                removeCallbacks(longHoldRunnable)
                if (edgeConfig.triggerMode != TriggerMode.SWIPE_IN) {
                    postDelayed(longHoldRunnable, longHoldDelayMs)
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                lastRawX = event.rawX
                lastRawY = event.rawY

                if (forwardingDrag) {
                    onDragMove(event.rawX, event.rawY)
                    return true
                }

                // Cancel pending long-hold if finger moves vertically away from start
                if (abs(event.rawY - downRawY) > touchSlop * 2f) {
                    removeCallbacks(longHoldRunnable)
                }

                if (!triggered && edgeConfig.triggerMode != TriggerMode.TAP) {
                    val dx = event.rawX - downRawX
                    val inwardDx = if (edgeConfig.side == EdgeSide.RIGHT) -dx else dx
                    if (inwardDx >= swipeThresholdPx) {
                        removeCallbacks(longHoldRunnable)
                        triggered = true
                        triggeredByLongHold = false
                        if (hapticEnabled) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        val willForward = edgeConfig.layoutStyle == SidebarLayoutStyle.RADIAL_PIE || !edgeConfig.stayOpenOnRelease
                        onOpenSwiped(edgeConfig, event.rawY, false)
                        if (willForward) {
                            forwardingDrag = true
                            onDragMove(event.rawX, event.rawY)
                        }
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                removeCallbacks(longHoldRunnable)
                isPressedState = false
                updateVisuals()
                invalidate()

                if (forwardingDrag) {
                    val forceAutoFold = triggeredByLongHold || !edgeConfig.stayOpenOnRelease
                    forwardingDrag = false
                    triggeredByLongHold = false
                    onDragUp(event.rawX, event.rawY, forceAutoFold)
                    return true
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longHoldRunnable)
                isPressedState = false
                updateVisuals()
                invalidate()
                if (forwardingDrag) {
                    val forceAutoFold = triggeredByLongHold || !edgeConfig.stayOpenOnRelease
                    forwardingDrag = false
                    triggeredByLongHold = false
                    onDragUp(-1f, -1f, forceAutoFold)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
