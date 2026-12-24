package com.juvenzhu.shortcutsidebar.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.juvenzhu.shortcutsidebar.data.QuickToggleType
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.SystemActionType
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppsProvider

object ShortcutIconFactory {

    fun getDrawable(context: Context, item: ShortcutItem, sizePx: Int): Drawable {
        return when (item) {
            is ShortcutItem.AppShortcut -> {
                InstalledAppsProvider.getAppIcon(context, item.packageName)
                    ?: createBadgeDrawable(context, item.label.take(2).uppercase(), Color.parseColor("#4A6572"), sizePx)
            }
            is ShortcutItem.FolderShortcut -> {
                createFolderDrawable(context, item, sizePx)
            }
            is ShortcutItem.QuickToggleShortcut -> {
                val (glyph, color) = when (item.toggleType) {
                    QuickToggleType.FLASHLIGHT -> "⚡" to Color.parseColor("#F9AB00")
                    QuickToggleType.WIFI_SETTINGS -> "Wi" to Color.parseColor("#1A73E8")
                    QuickToggleType.BLUETOOTH_SETTINGS -> "BT" to Color.parseColor("#3F51B5")
                    QuickToggleType.VOLUME_PANEL -> "♪" to Color.parseColor("#0F9D58")
                    QuickToggleType.SOUND_MODE -> "🔔" to Color.parseColor("#9334E6")
                }
                createBadgeDrawable(context, glyph, color, sizePx)
            }
            is ShortcutItem.SystemActionShortcut -> {
                val (glyph, color) = when (item.actionType) {
                    SystemActionType.BACK -> "◀" to Color.parseColor("#546E7A")
                    SystemActionType.HOME -> "●" to Color.parseColor("#1E88E5")
                    SystemActionType.RECENTS -> "■" to Color.parseColor("#43A047")
                    SystemActionType.LOCK_SCREEN -> "🔒" to Color.parseColor("#E53935")
                    SystemActionType.SCREENSHOT -> "⬚" to Color.parseColor("#FB8C00")
                    SystemActionType.NOTIFICATIONS -> "▾" to Color.parseColor("#8E24AA")
                }
                createBadgeDrawable(context, glyph, color, sizePx)
            }
        }
    }

    private fun createBadgeDrawable(context: Context, text: String, bgColor: Int, sizePx: Int): Drawable {
        val sz = sizePx.coerceAtLeast(64)
        val bitmap = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val radius = sz * 0.28f
        canvas.drawRoundRect(RectF(2f, 2f, sz - 2f, sz - 2f), radius, radius, bgPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = if (text.length <= 1) sz * 0.46f else sz * 0.34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val baseline = sz / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, sz / 2f, baseline, textPaint)

        return BitmapDrawable(context.resources, bitmap)
    }

    private fun createFolderDrawable(
        context: Context,
        folder: ShortcutItem.FolderShortcut,
        sizePx: Int
    ): Drawable {
        val sz = sizePx.coerceAtLeast(64)
        val bitmap = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#37474F")
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#90CAF9")
            style = Paint.Style.STROKE
            strokeWidth = sz * 0.04f
        }
        val rect = RectF(3f, 3f, sz - 3f, sz - 3f)
        canvas.drawRoundRect(rect, sz * 0.28f, sz * 0.28f, bgPaint)
        canvas.drawRoundRect(rect, sz * 0.28f, sz * 0.28f, strokePaint)

        // Draw mini 2x2 icons of up to 4 items inside the folder
        val miniApps = folder.items.take(4)
        if (miniApps.isEmpty()) {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B0BEC5") }
            val r = sz * 0.08f
            canvas.drawCircle(sz * 0.36f, sz * 0.36f, r, dotPaint)
            canvas.drawCircle(sz * 0.64f, sz * 0.36f, r, dotPaint)
            canvas.drawCircle(sz * 0.36f, sz * 0.64f, r, dotPaint)
            canvas.drawCircle(sz * 0.64f, sz * 0.64f, r, dotPaint)
        } else {
            val pad = (sz * 0.16f).toInt()
            val gap = (sz * 0.06f).toInt()
            val cell = (sz - pad * 2 - gap) / 2
            miniApps.forEachIndexed { idx, child ->
                val col = idx % 2
                val row = idx / 2
                val left = pad + col * (cell + gap)
                val top = pad + row * (cell + gap)
                val d = when (child) {
                    is ShortcutItem.AppShortcut -> InstalledAppsProvider.getAppIcon(context, child.packageName)
                    else -> null
                } ?: createBadgeDrawable(context, child.label.take(1).uppercase(), Color.parseColor("#5C6BC0"), cell)
                d.setBounds(left, top, left + cell, top + cell)
                d.draw(canvas)
            }
        }
        return BitmapDrawable(context.resources, bitmap)
    }
}
