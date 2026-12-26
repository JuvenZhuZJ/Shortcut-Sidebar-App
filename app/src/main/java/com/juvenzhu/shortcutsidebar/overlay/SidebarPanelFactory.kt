package com.juvenzhu.shortcutsidebar.overlay

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.juvenzhu.shortcutsidebar.MainActivity
import com.juvenzhu.shortcutsidebar.data.EdgeConfig
import com.juvenzhu.shortcutsidebar.data.EdgeSide
import com.juvenzhu.shortcutsidebar.data.LayoutStyleConfig
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.SidebarLayoutStyle

class PanelOverlayController(
    val rootView: View,
    private val stayOpenOnRelease: Boolean,
    private val hapticEnabled: Boolean,
    private val onDragMoveAction: (Float, Float) -> Unit,
    private val onDragUpAction: (Float, Float) -> Boolean,
    private val onDismiss: () -> Unit
) {
    fun handleExternalDragMove(rawX: Float, rawY: Float) {
        onDragMoveAction(rawX, rawY)
    }

    /** Returns true if the overlay should remain open (not auto-folding and no item launched). */
    fun handleExternalDragUp(rawX: Float, rawY: Float, forceAutoFold: Boolean = false): Boolean {
        val launched = onDragUpAction(rawX, rawY)
        if (launched) return false
        if (forceAutoFold || !stayOpenOnRelease) {
            onDismiss()
            return false
        }
        return true
    }
}

object SidebarPanelFactory {

    private data class InteractiveCell(
        val view: View,
        val baseColor: Int,
        val highlightColor: Int,
        val cornerRadiusPx: Float,
        val onTrigger: () -> Unit
    )

    @SuppressLint("RtlHardcoded")
    fun createPanelOverlay(
        context: Context,
        edge: EdgeConfig,
        anchorYRaw: Float,
        items: List<ShortcutItem>,
        setName: String,
        isAutoScenario: Boolean,
        style: LayoutStyleConfig,
        hapticFeedback: Boolean,
        palette: OverlayPalette,
        scrimAlpha: Int = 85,
        animateEntry: Boolean = true,
        onItemClicked: (ShortcutItem) -> Unit,
        onDismiss: () -> Unit
    ): PanelOverlayController {
        val dm = context.resources.displayMetrics
        val density = dm.density
        val dp = { v: Int -> (v * density).toInt() }
        val screenHeight = dm.heightPixels
        val maxScrollHeight = (screenHeight * 0.66f).toInt()

        val interactiveCells = mutableListOf<InteractiveCell>()
        var hoveredCell: InteractiveCell? = null

        fun setCellHighlight(cell: InteractiveCell?, highlighted: Boolean) {
            cell ?: return
            cell.view.background = GradientDrawable().apply {
                cornerRadius = cell.cornerRadiusPx
                setColor(if (highlighted) cell.highlightColor else cell.baseColor)
                if (highlighted) {
                    setStroke(dp(2), palette.accentColor)
                }
            }
        }

        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.argb(scrimAlpha.coerceIn(0, 255), 0, 0, 0))
            setOnClickListener { onDismiss() }
        }

        val isSlim = edge.layoutStyle == SidebarLayoutStyle.SLIM_DOCK
        val panelRadius = dp(style.cornerRadiusDp.coerceIn(8, 32)).toFloat()

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = panelRadius
                setColor(palette.panelBackground)
                setStroke(dp(1), palette.borderColor)
            }
            elevation = dp(10).toFloat()
            val padH = if (isSlim) dp(8) else dp(12)
            val padV = dp(12)
            setPadding(padH, padV, padH, padV)
        }

        val contentHolder = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        fun openAppSettings() {
            onDismiss()
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            val pi = PendingIntent.getActivity(
                context,
                1002,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching { pi.send() }.onFailure {
                runCatching { context.startActivity(intent) }
            }
        }

        fun makeCell(
            item: ShortcutItem,
            showLabel: Boolean,
            onClick: () -> Unit
        ): View {
            val cellView = createShortcutCell(
                context = context,
                item = item,
                palette = palette,
                iconSizeDp = style.iconSizeDp,
                showLabel = showLabel,
                hapticEnabled = hapticFeedback,
                onClick = onClick
            )
            interactiveCells.add(
                InteractiveCell(
                    view = cellView,
                    baseColor = palette.cardBackground,
                    highlightColor = ColorUtils.setAlphaComponent(palette.accentColor, 95),
                    cornerRadiusPx = dp(14).toFloat(),
                    onTrigger = onClick
                )
            )
            return cellView
        }

        fun renderItems(
            displayItems: List<ShortcutItem>,
            folderTitle: String? = null
        ) {
            contentHolder.removeAllViews()
            interactiveCells.clear()
            hoveredCell = null

            if (folderTitle != null) {
                val header = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(4), 0, dp(4), dp(8))
                    setOnClickListener {
                        if (hapticFeedback) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        renderItems(items, null)
                    }
                }
                header.addView(TextView(context).apply {
                    text = "← $folderTitle"
                    setTextColor(palette.accentColor)
                    textSize = 14f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                contentHolder.addView(header)
            } else if (!isSlim) {
                val header = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(4), 0, 0, dp(6))
                }
                header.addView(TextView(context).apply {
                    text = if (isAutoScenario) "$setName · Auto" else setName
                    setTextColor(if (isAutoScenario) palette.accentColor else palette.secondaryTextColor)
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                })
                header.addView(TextView(context).apply {
                    text = "⚙"
                    setTextColor(palette.accentColor)
                    textSize = 18f
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(36))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(ColorUtils.setAlphaComponent(palette.cardBackground, 140))
                    }
                    setOnClickListener {
                        if (hapticFeedback) {
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        openAppSettings()
                    }
                })
                contentHolder.addView(header)
            }

            // Bounded ScrollView so dock/panel NEVER overflows off screen
            val scroll = object : ScrollView(context) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val cappedSpec = MeasureSpec.makeMeasureSpec(maxScrollHeight, MeasureSpec.AT_MOST)
                    super.onMeasure(widthMeasureSpec, cappedSpec)
                }
            }.apply {
                isVerticalScrollBarEnabled = false
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }

            val scrollInner = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = if (edge.side == EdgeSide.RIGHT) Gravity.RIGHT else Gravity.LEFT
            }

            if (displayItems.isEmpty()) {
                scrollInner.addView(TextView(context).apply {
                    text = if (folderTitle != null) "Empty folder" else "No shortcuts yet.\nTap ⚙ to configure."
                    setTextColor(palette.secondaryTextColor)
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(16), dp(12), dp(16))
                })
            } else {
                val cols = if (isSlim) 1 else edge.gridColumns.coerceIn(2, 4)
                val grid = GridLayout(context).apply {
                    columnCount = cols
                    if (!isSlim && edge.side == EdgeSide.RIGHT) {
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                    }
                }
                displayItems.forEach { item ->
                    grid.addView(
                        makeCell(item, showLabel = !isSlim) {
                            if (item is ShortcutItem.FolderShortcut) {
                                renderItems(item.items, item.label)
                            } else {
                                onItemClicked(item)
                            }
                        }
                    )
                }
                scrollInner.addView(grid)
            }

            scroll.addView(scrollInner)
            contentHolder.addView(scroll)
        }

        renderItems(items, null)
        card.addView(contentHolder)

        val horizontalGravity = if (edge.side == EdgeSide.RIGHT) Gravity.RIGHT else Gravity.LEFT
        // Move Slim Floating Dock inward (34dp) so the finger holding the edge never covers it; Grid Panel sits cleanly at 12dp
        val edgeMargin = if (isSlim) dp(34) else dp(12)
        val safeTop = dp(56)
        val safeBottom = dp(56)

        val cardLp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = horizontalGravity or Gravity.TOP
            setMargins(edgeMargin, 0, edgeMargin, 0)
        }

        root.addView(card, cardLp)

        // Always center vertically on the finger trigger point (converted to root-local coords),
        // strictly clamped inside safe top/bottom bounds
        val rootLoc = IntArray(2)
        fun clampCardVertically(containerH: Int, cardH: Int) {
            if (containerH <= 0 || cardH <= 0) return
            root.getLocationOnScreen(rootLoc)
            val localAnchorY = anchorYRaw - rootLoc[1].toFloat()
            val minY = safeTop.toFloat()
            val maxY = (containerH - cardH - safeBottom).toFloat().coerceAtLeast(minY)
            val targetY = (localAnchorY - cardH / 2f).coerceIn(minY, maxY)
            card.translationY = targetY
        }

        card.measure(
            View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec((screenHeight - safeTop - safeBottom).coerceAtLeast(dp(120)), View.MeasureSpec.AT_MOST)
        )
        clampCardVertically(screenHeight, card.measuredHeight)

        card.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
            val actualCardH = bottom - top
            val actualRootH = if (root.height > 0) root.height else screenHeight
            clampCardVertically(actualRootH, actualCardH)
        }

        if (animateEntry) {
            val startOffset = (if (edge.side == EdgeSide.RIGHT) 64f else -64f) * density
            card.translationX = startOffset
            card.alpha = 0f
            card.animate()
                .translationX(0f)
                .alpha(1f)
                .setDuration(150L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        } else {
            card.translationX = 0f
            card.alpha = 1f
        }

        val loc = IntArray(2)
        fun findCellAt(rawX: Float, rawY: Float): InteractiveCell? {
            for (cell in interactiveCells) {
                cell.view.getLocationOnScreen(loc)
                val left = loc[0].toFloat()
                val top = loc[1].toFloat()
                val right = left + cell.view.width
                val bottom = top + cell.view.height
                if (rawX in left..right && rawY in top..bottom) {
                    return cell
                }
            }
            return null
        }

        return PanelOverlayController(
            rootView = root,
            stayOpenOnRelease = edge.stayOpenOnRelease,
            hapticEnabled = hapticFeedback,
            onDragMoveAction = { rawX, rawY ->
                val hit = findCellAt(rawX, rawY)
                if (hit != hoveredCell) {
                    setCellHighlight(hoveredCell, false)
                    hoveredCell = hit
                    setCellHighlight(hoveredCell, true)
                    if (hit != null && hapticFeedback) {
                        root.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
            },
            onDragUpAction = { rawX, rawY ->
                val hit = if (rawX >= 0f && rawY >= 0f) findCellAt(rawX, rawY) else hoveredCell
                setCellHighlight(hoveredCell, false)
                hoveredCell = null
                if (hit != null) {
                    if (hapticFeedback) root.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    hit.onTrigger()
                    true
                } else {
                    false
                }
            },
            onDismiss = onDismiss
        )
    }

    private fun createShortcutCell(
        context: Context,
        item: ShortcutItem,
        palette: OverlayPalette,
        iconSizeDp: Int,
        showLabel: Boolean,
        hapticEnabled: Boolean,
        onClick: () -> Unit
    ): View {
        val density = context.resources.displayMetrics.density
        val dp = { v: Int -> (v * density).toInt() }
        val iconPx = dp(iconSizeDp.coerceIn(28, 64))

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            val cellWidth = if (showLabel) dp(iconSizeDp + 24) else dp(iconSizeDp + 14)
            layoutParams = LinearLayout.LayoutParams(cellWidth, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            setPadding(dp(4), dp(6), dp(4), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(palette.cardBackground)
            }
            setOnClickListener {
                if (hapticEnabled) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onClick()
            }

            addView(ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                scaleType = ImageView.ScaleType.FIT_CENTER
                alpha = 1f
                imageAlpha = 255
                val drawable = ShortcutIconFactory.getDrawable(context, item, iconPx)
                drawable.alpha = 255
                setImageDrawable(drawable)
            })

            if (showLabel) {
                addView(TextView(context).apply {
                    text = item.label
                    setTextColor(palette.textColor)
                    textSize = 11f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dp(4)
                    }
                })
            }
        }
    }
}
