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
 * does not intercept inward swipes on the handle strip (up to Android's 200dp edge budget).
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

    private val touchZonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val zoneRect = RectF()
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
        val baseAlpha = edgeConfig.handleAlpha.coerceIn(0f, 1f)
        val effectiveAlpha = when {
            baseAlpha <= 0.001f -> if (isPressedState) 0.25f else 0f
            isPressedState -> (baseAlpha + 0.35f).coerceAtMost(1f)
            else -> baseAlpha
        }
        val pillAlphaInt = (effectiveAlpha * 255f).toInt().coerceIn(0, 255)
        val zoneAlphaInt = (effectiveAlpha * 0.26f * 255f).toInt().coerceIn(0, 255)
        val rgb = handleColor and 0x00FFFFFF
        pillPaint.color = rgb or (pillAlphaInt shl 24)
        touchZonePaint.color = rgb or (zoneAlphaInt shl 24)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        exclusionRects[0].set(0, 0, width, height)
        ViewCompat.setSystemGestureExclusionRects(this, exclusionRects)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if ((pillPaint.color ushr 24) == 0) return

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // Draw subtle touch-zone strip so Touch Width changes are immediately visible
        val zoneRadius = (w * 0.4f).coerceAtMost(h * 0.5f)
        zoneRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(zoneRect, zoneRadius, zoneRadius, touchZonePaint)

        // Draw core edge bar pill that scales smoothly with Touch Width and handles tiny heights (down to 6dp)
        val pillWidth = (w * 0.32f).coerceIn(3f * density, (w - 2f * density).coerceAtLeast(3f * density))
        val verticalPad = (3f * density).coerceAtMost(h * 0.12f)
        val pillHeight = (h - verticalPad * 2f).coerceAtLeast(2f * density)
        val radius = (pillWidth / 2f).coerceAtMost(pillHeight / 2f)
        val edgeInset = (1f * density).coerceAtMost((w - pillWidth).coerceAtLeast(0f))

        if (edgeConfig.side == EdgeSide.RIGHT) {
            pillRect.set(
                w - pillWidth - edgeInset,
                verticalPad,
                w - edgeInset,
                verticalPad + pillHeight
            )
        } else {
            pillRect.set(
                edgeInset,
                verticalPad,
                edgeInset + pillWidth,
                verticalPad + pillHeight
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

                // When auto-fold mode (stayOpenOnRelease == false) is active with TAP trigger,
                // open immediately on touch-down so lifting the finger folds it right back up.
                if (!edgeConfig.stayOpenOnRelease && edgeConfig.triggerMode == TriggerMode.TAP) {
                    triggeredSwipe = true
                    forwardingRadialDrag = true
                    if (hapticEnabled) {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    onOpenSwiped(edgeConfig, event.rawY)
                    onRadialDragMove(event.rawX, event.rawY)
                }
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
                    val threshold = if (!edgeConfig.stayOpenOnRelease) 12f * density else swipeThresholdPx
                    if (inwardDx >= threshold) {
                        triggeredSwipe = true
                        if (hapticEnabled) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        onOpenSwiped(edgeConfig, event.rawY)
                        if (edgeConfig.layoutStyle == SidebarLayoutStyle.RADIAL_PIE || !edgeConfig.stayOpenOnRelease) {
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

                // Only allow tap-to-open-and-stay on ACTION_UP when stayOpenOnRelease is enabled!
                if (!triggeredSwipe && edgeConfig.stayOpenOnRelease && edgeConfig.triggerMode != TriggerMode.SWIPE_IN) {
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
