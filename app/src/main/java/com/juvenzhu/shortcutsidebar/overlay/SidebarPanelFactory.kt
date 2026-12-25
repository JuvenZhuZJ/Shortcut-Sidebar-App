package com.juvenzhu.shortcutsidebar.overlay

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
import com.juvenzhu.shortcutsidebar.MainActivity
import com.juvenzhu.shortcutsidebar.data.EdgeConfig
import com.juvenzhu.shortcutsidebar.data.EdgeSide
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.SidebarLayoutStyle
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppInfo

object SidebarPanelFactory {

    fun createPanelOverlay(
        context: Context,
        edge: EdgeConfig,
        items: List<ShortcutItem>,
        setName: String,
        isAutoScenario: Boolean,
        style: com.juvenzhu.shortcutsidebar.data.LayoutStyleConfig,
        hapticFeedback: Boolean,
        palette: OverlayPalette,
        recentApps: List<InstalledAppInfo>,
        onItemClicked: (ShortcutItem) -> Unit,
        onRecentAppClicked: (InstalledAppInfo) -> Unit,
        onDismiss: () -> Unit
    ): View {
        val density = context.resources.displayMetrics.density
        val dp = { v: Int -> (v * density).toInt() }

        // Fullscreen scrim container so tapping anywhere outside dismisses cleanly
        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#44000000"))
            setOnClickListener { onDismiss() }
        }

        val isSlim = edge.layoutStyle == SidebarLayoutStyle.SLIM_DOCK
        val panelRadius = dp(style.cornerRadiusDp.coerceIn(8, 32)).toFloat()

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true // consume taps inside panel
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = panelRadius
                setColor(palette.panelBackground)
                setStroke(dp(1), palette.borderColor)
            }
            elevation = dp(10).toFloat()
            val padH = if (isSlim) dp(8) else dp(14)
            val padV = dp(14)
            setPadding(padH, padV, padH, padV)
        }

        val contentHolder = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        fun renderItems(
            displayItems: List<ShortcutItem>,
            folderTitle: String? = null
        ) {
            contentHolder.removeAllViews()

            // Header row (Folder back button or active Shortcut Set title + settings button)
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
                    setPadding(dp(4), 0, dp(4), dp(8))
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
                    textSize = 16f
                    setPadding(dp(8), dp(2), dp(2), dp(2))
                    setOnClickListener {
                        onDismiss()
                        context.startActivity(
                            Intent(context, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                })
                contentHolder.addView(header)
            }

            val scroll = ScrollView(context).apply {
                isVerticalScrollBarEnabled = false
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }

            val scrollInner = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }

            // Recent Apps section (only at top level when enabled & available)
            if (folderTitle == null && edge.showRecentApps && recentApps.isNotEmpty()) {
                if (!isSlim) {
                    scrollInner.addView(TextView(context).apply {
                        text = "RECENT"
                        setTextColor(palette.secondaryTextColor)
                        textSize = 10f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        setPadding(dp(4), dp(2), dp(4), dp(4))
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    })
                }
                val recentGrid = GridLayout(context).apply {
                    columnCount = if (isSlim) 1 else edge.gridColumns.coerceIn(2, 4)
                }
                recentApps.forEach { app ->
                    val shortcut = ShortcutItem.AppShortcut(
                        id = "recent_${app.packageName}",
                        packageName = app.packageName,
                        label = app.label
                    )
                    recentGrid.addView(
                        createShortcutCell(
                            context = context,
                            item = shortcut,
                            palette = palette,
                            iconSizeDp = style.iconSizeDp,
                            showLabel = !isSlim,
                            hapticEnabled = hapticFeedback
                        ) {
                            onRecentAppClicked(app)
                        }
                    )
                }
                scrollInner.addView(recentGrid)

                // Divider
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
                }
                displayItems.forEach { item ->
                    grid.addView(
                        createShortcutCell(
                            context = context,
                            item = item,
                            palette = palette,
                            iconSizeDp = style.iconSizeDp,
                            showLabel = !isSlim,
                            hapticEnabled = hapticFeedback
                        ) {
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

        val maxPanelHeight = (context.resources.displayMetrics.heightPixels * 0.72f).toInt()
        val cardLp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = (if (edge.side == EdgeSide.RIGHT) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL
            setMargins(dp(12), dp(48), dp(12), dp(48))
        }
        card.post {
            if (card.height > maxPanelHeight) {
                card.layoutParams = card.layoutParams.apply { height = maxPanelHeight }
            }
        }

        root.addView(card, cardLp)

        // Smooth slide-in animation from the active edge
        val startOffset = (if (edge.side == EdgeSide.RIGHT) 80f else -80f) * density
        card.translationX = startOffset
        card.alpha = 0f
        card.animate()
            .translationX(0f)
            .alpha(1f)
            .setDuration(170L)
            .setInterpolator(DecelerateInterpolator())
            .start()

        return root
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
            val cellWidth = if (showLabel) dp(iconSizeDp + 28) else dp(iconSizeDp + 16)
            layoutParams = GridLayout.LayoutParams().apply {
                width = cellWidth
                height = ViewGroup.LayoutParams.WRAP_CONTENT
                setMargins(dp(3), dp(4), dp(3), dp(4))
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
