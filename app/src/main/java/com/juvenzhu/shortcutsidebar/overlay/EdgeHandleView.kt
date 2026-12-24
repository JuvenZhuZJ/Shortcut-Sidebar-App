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
 * Uses [ViewCompat.setSystemGestureExclusionRects] so Android's edge Back gesture on Pixel
 * does not intercept inward swipes on the handle strip.
 */
@SuppressLint("ViewConstructor")
class EdgeHandleView(
    context: Context,
    private var edgeConfig: EdgeConfig,
    private var handleColor: Int,
    private var hapticEnabled: Boolean,
    private val onOpenTapped: (EdgeConfig, Float) -> Unit,
    private val onOpenSwiped: (EdgeConfig, Float) -> Unit,
    private val onRadialDragMove: (Float, Float) -> Unit,
    private val onRadialDragUp: (Float, Float) -> Unit
) : View(context) {

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val swipeThresholdPx = 18f * density

    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pillRect = RectF()
    private val exclusionRects = listOf(Rect())

    private var downRawX = 0f
    private var downRawY = 0f
    private var triggeredSwipe = false
    private var forwardingRadialDrag = false
    private var isPressedState = false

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
        val alphaInt = ((if (isPressedState) 0.9f else edgeConfig.handleAlpha) * 255)
            .toInt()
            .coerceIn(12, 255)
        pillPaint.color = (handleColor and 0x00FFFFFF) or (alphaInt shl 24)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        exclusionRects[0].set(0, 0, width, height)
        ViewCompat.setSystemGestureExclusionRects(this, exclusionRects)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val visualWidth = (5f * density).coerceAtMost(width * 0.45f)
        val verticalPad = 6f * density
        val radius = visualWidth / 2f

        if (edgeConfig.side == EdgeSide.RIGHT) {
            pillRect.set(
                width - visualWidth - 1.5f * density,
                verticalPad,
                width - 1.5f * density,
                height - verticalPad
            )
        } else {
            pillRect.set(
                1.5f * density,
                verticalPad,
                1.5f * density + visualWidth,
                height - verticalPad
            )
        }
        canvas.drawRoundRect(pillRect, radius, radius, pillPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                triggeredSwipe = false
                forwardingRadialDrag = false
                isPressedState = true
                updateVisuals()
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (forwardingRadialDrag) {
                    onRadialDragMove(event.rawX, event.rawY)
                    return true
                }
                if (!triggeredSwipe && edgeConfig.triggerMode != TriggerMode.TAP) {
                    val dx = event.rawX - downRawX
                    val inwardDx = if (edgeConfig.side == EdgeSide.RIGHT) -dx else dx
                    if (inwardDx >= swipeThresholdPx) {
                        triggeredSwipe = true
                        if (hapticEnabled) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        onOpenSwiped(edgeConfig, event.rawY)
                        if (edgeConfig.layoutStyle == SidebarLayoutStyle.RADIAL_PIE) {
                            forwardingRadialDrag = true
                            onRadialDragMove(event.rawX, event.rawY)
                        }
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                isPressedState = false
                updateVisuals()
                invalidate()

                if (forwardingRadialDrag) {
                    forwardingRadialDrag = false
                    onRadialDragUp(event.rawX, event.rawY)
                    return true
                }

                if (!triggeredSwipe && edgeConfig.triggerMode != TriggerMode.SWIPE_IN) {
                    val moved = abs(event.rawX - downRawX) + abs(event.rawY - downRawY)
                    if (moved < touchSlop * 2f) {
                        if (hapticEnabled) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        onOpenTapped(edgeConfig, event.rawY)
                    }
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                isPressedState = false
                updateVisuals()
                invalidate()
                if (forwardingRadialDrag) {
                    forwardingRadialDrag = false
                    onRadialDragUp(-1f, -1f)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
