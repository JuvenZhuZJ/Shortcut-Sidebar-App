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
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppInfo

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

    /** Returns true if the overlay should remain open (stayOpenOnRelease == true and no item launched). */
    fun handleExternalDragUp(rawX: Float, rawY: Float): Boolean {
        val launched = onDragUpAction(rawX, rawY)
        if (launched) return false
        if (!stayOpenOnRelease) {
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
        recentApps: List<InstalledAppInfo>,
        onItemClicked: (ShortcutItem) -> Unit,
        onRecentAppClicked: (InstalledAppInfo) -> Unit,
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
            setBackgroundColor(Color.argb(scrimAlpha.coerceIn(0, 220), 0, 0, 0))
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

            // Header row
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
                // Generous 40dp x 40dp clickable target for the gear icon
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

            // SLIM FLOATING DOCK with 2 columns when Recent Apps is enabled:
            // Inside column = Shortcut Set, Outside column (closest to edge) = Recent Apps
            if (isSlim && folderTitle == null && edge.showRecentApps && recentApps.isNotEmpty()) {
                val twoColRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.TOP
                }

                val setCol = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                }
                displayItems.forEach { item ->
                    setCol.addView(
                        makeCell(item, showLabel = false) {
                            if (item is ShortcutItem.FolderShortcut) {
                                renderItems(item.items, item.label)
                            } else {
                                onItemClicked(item)
                            }
                        }
                    )
                }

                val recentCol = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                }
                recentApps.forEach { app ->
                    val shortcut = ShortcutItem.AppShortcut(
                        id = "recent_${app.packageName}",
                        packageName = app.packageName,
                        label = app.label
                    )
                    recentCol.addView(
                        makeCell(shortcut, showLabel = false) {
                            onRecentAppClicked(app)
                        }
                    )
                }

                val divider = View(context).apply {
                    setBackgroundColor(palette.borderColor)
                    layoutParams = LinearLayout.LayoutParams(dp(1), ViewGroup.LayoutParams.MATCH_PARENT).apply {
                        setMargins(dp(4), dp(6), dp(4), dp(6))
                    }
                }

                if (edge.side == EdgeSide.RIGHT) {
                    // Right edge: inside (left) = Shortcut Set, outside (right) = Recent Apps
                    twoColRow.addView(setCol)
                    twoColRow.addView(divider)
                    twoColRow.addView(recentCol)
                } else {
                    // Left edge: outside (left) = Recent Apps, inside (right) = Shortcut Set
                    twoColRow.addView(recentCol)
                    twoColRow.addView(divider)
                    twoColRow.addView(setCol)
                }

                scroll.addView(twoColRow)
                contentHolder.addView(scroll)
                return
            }

            // Standard Grid Panel or single-column Slim Dock
            val scrollInner = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = if (edge.side == EdgeSide.RIGHT) Gravity.RIGHT else Gravity.LEFT
            }

            // Recent Apps header section for Grid Panel
            if (folderTitle == null && edge.showRecentApps && recentApps.isNotEmpty()) {
                scrollInner.addView(TextView(context).apply {
                    text = "RECENT"
                    setTextColor(palette.secondaryTextColor)
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    gravity = if (edge.side == EdgeSide.RIGHT) Gravity.RIGHT else Gravity.LEFT
                    setPadding(dp(4), dp(2), dp(4), dp(4))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                })
                val recentGrid = GridLayout(context).apply {
                    columnCount = edge.gridColumns.coerceIn(2, 4)
                    if (edge.side == EdgeSide.RIGHT) {
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                    }
                }
                recentApps.forEach { app ->
                    val shortcut = ShortcutItem.AppShortcut(
                        id = "recent_${app.packageName}",
                        packageName = app.packageName,
                        label = app.label
                    )
                    recentGrid.addView(
                        makeCell(shortcut, showLabel = true) {
                            onRecentAppClicked(app)
                        }
                    )
                }
                scrollInner.addView(recentGrid)

                scrollInner.addView(View(context).apply {
                    setBackgroundColor(palette.borderColor)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(1)
                    ).apply {
                        setMargins(dp(4), dp(8), dp(4), dp(8))
                    }
                })
            }

            if (displayItems.isEmpty()) {
                scrollInner.addView(TextView(context).apply {
                    text = if (folderTitle != null) "Empty folder" else "No shortcuts yet.\nTap ⚙ to add."
                    setTextColor(palette.secondaryTextColor)
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setPadding(dp(12), dp(16), dp(12), dp(16))
                })
            } else {
                val cols = if (isSlim) 1 else edge.gridColumns.coerceIn(2, 4)
                val grid = GridLayout(context).apply {
                    columnCount = cols
                    // Right-edge grid fills right-to-left so icons stay close to your right thumb!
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
        val edgeMargin = dp(4)
        val safeTop = dp(52)
        val safeBottom = dp(56)

        val cardLp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            if (edge.anchorToTouchPoint) {
                gravity = horizontalGravity or Gravity.TOP
                setMargins(edgeMargin, safeTop, edgeMargin, safeBottom)
            } else {
                gravity = horizontalGravity or Gravity.CENTER_VERTICAL
                setMargins(edgeMargin, safeTop, edgeMargin, safeBottom)
            }
        }

        root.addView(card, cardLp)

        // Position vertically at finger touch point, strictly clamped so top & bottom NEVER get cropped
        if (edge.anchorToTouchPoint) {
            fun clampCardVertically(containerH: Int, cardH: Int) {
                if (containerH <= 0 || cardH <= 0) return
                val maxTop = (containerH - cardH - safeBottom).coerceAtLeast(safeTop)
                val desiredTop = (anchorYRaw - cardH / 2f).toInt().coerceIn(safeTop, maxTop)
                val lp = card.layoutParams as? FrameLayout.LayoutParams ?: return
                if (lp.topMargin != desiredTop) {
                    lp.topMargin = desiredTop
                    card.layoutParams = lp
                }
            }

            // Initial pre-measure pass so first frame is already positioned accurately
            card.measure(
                View.MeasureSpec.makeMeasureSpec(dm.widthPixels, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec((screenHeight - safeTop - safeBottom).coerceAtLeast(dp(120)), View.MeasureSpec.AT_MOST)
            )
            clampCardVertically(screenHeight, card.measuredHeight)

            // Exact post-layout pass using real window & card height so nothing can ever clip
            card.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
                val actualCardH = bottom - top
                val actualRootH = if (root.height > 0) root.height else screenHeight
                clampCardVertically(actualRootH, actualCardH)
            }
        }

        // Smooth slide-in animation from the active edge
        val startOffset = (if (edge.side == EdgeSide.RIGHT) 64f else -64f) * density
        card.translationX = startOffset
        card.alpha = 0f
        card.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(150L)
            .setInterpolator(DecelerateInterpolator())
            .start()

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
        val iconPx = dp(iconSizeDp.coerceIn(34, 58))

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
                setImageDrawable(ShortcutIconFactory.getDrawable(context, item, iconPx))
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
