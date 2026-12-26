package com.juvenzhu.shortcutsidebar.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.juvenzhu.shortcutsidebar.data.EdgeConfig
import kotlin.math.abs

/**
 * Edge trigger handle that sits on the left or right screen border.
 *
 * - Draws a single clean bar whose visual width equals the exact touch width.
 * - Triggers via Long Hold (200ms) only — zero conflict with Android's edge Back swipe gesture.
 * - Honors [EdgeConfig.stayOpenOnRelease]: when OFF, lifting your finger folds the sidebar back up.
 */
@SuppressLint("ViewConstructor")
class EdgeHandleView(
    context: Context,
    private var edgeConfig: EdgeConfig,
    private var handleColor: Int,
    private var hapticEnabled: Boolean,
    private val onOpenTriggered: (EdgeConfig, Float) -> Unit,
    private val onDragMove: (Float, Float) -> Unit,
    private val onDragUp: (Float, Float, Boolean) -> Unit
) : View(context) {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longHoldDelayMs = 200L

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val barRect = RectF()

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var triggered = false
    private var forwardingDrag = false
    private var isPressedState = false

    private val longHoldRunnable = Runnable {
        if (!triggered && isPressedState) {
            triggered = true
            forwardingDrag = true
            if (hapticEnabled) {
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
            onOpenTriggered(edgeConfig, lastRawY)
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

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if ((barPaint.color ushr 24) == 0) return

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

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
                forwardingDrag = false
                isPressedState = true
                updateVisuals()
                invalidate()

                removeCallbacks(longHoldRunnable)
                postDelayed(longHoldRunnable, longHoldDelayMs)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                lastRawX = event.rawX
                lastRawY = event.rawY

                if (forwardingDrag) {
                    onDragMove(event.rawX, event.rawY)
                    return true
                }

                // If user moves finger significantly before long-hold completes, cancel hold
                if (abs(event.rawX - downRawX) > touchSlop * 2f || abs(event.rawY - downRawY) > touchSlop * 2f) {
                    removeCallbacks(longHoldRunnable)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                removeCallbacks(longHoldRunnable)
                isPressedState = false
                updateVisuals()
                invalidate()

                if (forwardingDrag) {
                    val forceAutoFold = !edgeConfig.stayOpenOnRelease
                    forwardingDrag = false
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
                    val forceAutoFold = !edgeConfig.stayOpenOnRelease
                    forwardingDrag = false
                    onDragUp(-1f, -1f, forceAutoFold)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
