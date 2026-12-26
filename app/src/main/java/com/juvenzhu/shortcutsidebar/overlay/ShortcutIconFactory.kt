package com.juvenzhu.shortcutsidebar.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.juvenzhu.shortcutsidebar.data.QuickToggleType
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.SystemActionType
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppsProvider
import kotlin.math.cos
import kotlin.math.sin

object ShortcutIconFactory {

    fun getDrawable(context: Context, item: ShortcutItem, sizePx: Int): Drawable {
        return when (item) {
            is ShortcutItem.AppShortcut -> {
                InstalledAppsProvider.getAppIcon(context, item.packageName)
                    ?: createTextFallbackDrawable(context, item.label.take(2).uppercase(), Color.parseColor("#475569"), sizePx)
            }
            is ShortcutItem.FolderShortcut -> createFolderDrawable(context, item, sizePx)
            is ShortcutItem.QuickToggleShortcut -> createQuickToggleDrawable(context, item.toggleType, sizePx)
            is ShortcutItem.SystemActionShortcut -> createSystemActionDrawable(context, item.actionType, sizePx)
        }
    }

    private fun createVectorBadge(
        context: Context,
        topColor: Int,
        bottomColor: Int,
        sizePx: Int,
        drawSymbol: (Canvas, Float, Paint, Paint) -> Unit
    ): Drawable {
        val sz = sizePx.coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = sz.toFloat()

        // Smooth circular gradient badge matching modern Pixel / Material adaptive icons
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, s, s, topColor, bottomColor, Shader.TileMode.CLAMP)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(s / 2f, s / 2f, s * 0.47f, bgPaint)

        // Subtle inner highlight rim
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = s * 0.022f
        }
        canvas.drawCircle(s / 2f, s / 2f, s * 0.455f, rimPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = s * 0.068f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        drawSymbol(canvas, s, strokePaint, fillPaint)
        return BitmapDrawable(context.resources, bitmap)
    }

    private fun createQuickToggleDrawable(context: Context, type: QuickToggleType, sizePx: Int): Drawable {
        return when (type) {
            QuickToggleType.FLASHLIGHT -> createVectorBadge(
                context, Color.parseColor("#FFB300"), Color.parseColor("#F57C00"), sizePx
            ) { c, s, stroke, fill ->
                // Clean flashlight silhouette + rays
                val p = Path().apply {
                    moveTo(s * 0.37f, s * 0.32f)
                    lineTo(s * 0.63f, s * 0.32f)
                    lineTo(s * 0.56f, s * 0.47f)
                    lineTo(s * 0.56f, s * 0.74f)
                    lineTo(s * 0.44f, s * 0.74f)
                    lineTo(s * 0.44f, s * 0.47f)
                    close()
                }
                c.drawPath(p, fill)
                stroke.strokeWidth = s * 0.055f
                c.drawLine(s * 0.50f, s * 0.24f, s * 0.50f, s * 0.18f, stroke)
                c.drawLine(s * 0.35f, s * 0.26f, s * 0.30f, s * 0.21f, stroke)
                c.drawLine(s * 0.65f, s * 0.26f, s * 0.70f, s * 0.21f, stroke)
            }

            QuickToggleType.WIFI_SETTINGS -> createVectorBadge(
                context, Color.parseColor("#2979FF"), Color.parseColor("#1565C0"), sizePx
            ) { c, s, stroke, fill ->
                val cx = s * 0.50f
                val cy = s * 0.68f
                c.drawCircle(cx, cy, s * 0.055f, fill)
                listOf(0.16f, 0.28f, 0.40f).forEach { rFrac ->
                    val r = s * rFrac
                    c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 228f, 84f, false, stroke)
                }
            }

            QuickToggleType.BLUETOOTH_SETTINGS -> createVectorBadge(
                context, Color.parseColor("#5C6BC0"), Color.parseColor("#283593"), sizePx
            ) { c, s, stroke, _ ->
                val p = Path().apply {
                    moveTo(s * 0.36f, s * 0.37f)
                    lineTo(s * 0.64f, s * 0.63f)
                    lineTo(s * 0.50f, s * 0.76f)
                    lineTo(s * 0.50f, s * 0.24f)
                    lineTo(s * 0.64f, s * 0.37f)
                    lineTo(s * 0.36f, s * 0.63f)
                }
                c.drawPath(p, stroke)
            }

            QuickToggleType.VOLUME_PANEL -> createVectorBadge(
                context, Color.parseColor("#26A69A"), Color.parseColor("#00796B"), sizePx
            ) { c, s, stroke, fill ->
                // Speaker cone + two sound arcs
                val speaker = Path().apply {
                    moveTo(s * 0.25f, s * 0.43f)
                    lineTo(s * 0.37f, s * 0.43f)
                    lineTo(s * 0.52f, s * 0.30f)
                    lineTo(s * 0.52f, s * 0.70f)
                    lineTo(s * 0.37f, s * 0.57f)
                    lineTo(s * 0.25f, s * 0.57f)
                    close()
                }
                c.drawPath(speaker, fill)
                stroke.strokeWidth = s * 0.058f
                c.drawArc(RectF(s * 0.46f, s * 0.38f, s * 0.66f, s * 0.62f), -42f, 84f, false, stroke)
                c.drawArc(RectF(s * 0.48f, s * 0.29f, s * 0.77f, s * 0.71f), -45f, 90f, false, stroke)
            }

            QuickToggleType.SOUND_MODE -> createVectorBadge(
                context, Color.parseColor("#AB47BC"), Color.parseColor("#6A1B9A"), sizePx
            ) { c, s, stroke, fill ->
                // Bell silhouette
                val bell = Path().apply {
                    moveTo(s * 0.50f, s * 0.26f)
                    cubicTo(s * 0.36f, s * 0.26f, s * 0.33f, s * 0.40f, s * 0.33f, s * 0.53f)
                    lineTo(s * 0.27f, s * 0.64f)
                    lineTo(s * 0.73f, s * 0.64f)
                    lineTo(s * 0.67f, s * 0.53f)
                    cubicTo(s * 0.67f, s * 0.40f, s * 0.64f, s * 0.26f, s * 0.50f, s * 0.26f)
                    close()
                }
                c.drawPath(bell, fill)
                c.drawCircle(s * 0.50f, s * 0.71f, s * 0.055f, fill)
                stroke.strokeWidth = s * 0.05f
                c.drawLine(s * 0.50f, s * 0.22f, s * 0.50f, s * 0.27f, stroke)
            }

            QuickToggleType.DO_NOT_DISTURB -> createVectorBadge(
                context, Color.parseColor("#7E57C2"), Color.parseColor("#4527A0"), sizePx
            ) { c, s, stroke, _ ->
                // Classic DND circle with horizontal minus bar
                c.drawCircle(s * 0.50f, s * 0.50f, s * 0.24f, stroke)
                c.drawLine(s * 0.37f, s * 0.50f, s * 0.63f, s * 0.50f, stroke)
            }

            QuickToggleType.AUTO_ROTATE -> createVectorBadge(
                context, Color.parseColor("#26C6DA"), Color.parseColor("#00838F"), sizePx
            ) { c, s, stroke, _ ->
                val r = s * 0.24f
                val rect = RectF(s * 0.50f - r, s * 0.50f - r, s * 0.50f + r, s * 0.50f + r)
                c.drawArc(rect, -60f, 250f, false, stroke)
                // Arrowhead at top-right
                val tipX = s * 0.50f + r * cos(Math.toRadians(-60.0)).toFloat()
                val tipY = s * 0.50f + r * sin(Math.toRadians(-60.0)).toFloat()
                c.drawLine(tipX, tipY, tipX - s * 0.11f, tipY + s * 0.02f, stroke)
                c.drawLine(tipX, tipY, tipX + s * 0.01f, tipY - s * 0.11f, stroke)
            }

            QuickToggleType.AIRPLANE_MODE -> createVectorBadge(
                context, Color.parseColor("#42A5F5"), Color.parseColor("#1976D2"), sizePx
            ) { c, s, _, fill ->
                val plane = Path().apply {
                    moveTo(s * 0.50f, s * 0.22f)
                    lineTo(s * 0.56f, s * 0.43f)
                    lineTo(s * 0.76f, s * 0.54f)
                    lineTo(s * 0.76f, s * 0.61f)
                    lineTo(s * 0.56f, s * 0.55f)
                    lineTo(s * 0.55f, s * 0.70f)
                    lineTo(s * 0.63f, s * 0.75f)
                    lineTo(s * 0.63f, s * 0.80f)
                    lineTo(s * 0.50f, s * 0.76f)
                    lineTo(s * 0.37f, s * 0.80f)
                    lineTo(s * 0.37f, s * 0.75f)
                    lineTo(s * 0.45f, s * 0.70f)
                    lineTo(s * 0.44f, s * 0.55f)
                    lineTo(s * 0.24f, s * 0.61f)
                    lineTo(s * 0.24f, s * 0.54f)
                    lineTo(s * 0.44f, s * 0.43f)
                    close()
                }
                c.drawPath(plane, fill)
            }

            QuickToggleType.LOCATION -> createVectorBadge(
                context, Color.parseColor("#66BB6A"), Color.parseColor("#2E7D32"), sizePx
            ) { c, s, stroke, fill ->
                val pin = Path().apply {
                    moveTo(s * 0.50f, s * 0.76f)
                    cubicTo(s * 0.32f, s * 0.58f, s * 0.30f, s * 0.46f, s * 0.30f, s * 0.42f)
                    cubicTo(s * 0.30f, s * 0.30f, s * 0.39f, s * 0.23f, s * 0.50f, s * 0.23f)
                    cubicTo(s * 0.61f, s * 0.23f, s * 0.70f, s * 0.30f, s * 0.70f, s * 0.42f)
                    cubicTo(s * 0.70f, s * 0.46f, s * 0.68f, s * 0.58f, s * 0.50f, s * 0.76f)
                    close()
                }
                c.drawPath(pin, stroke)
                c.drawCircle(s * 0.50f, s * 0.42f, s * 0.065f, fill)
            }

            QuickToggleType.NFC -> createVectorBadge(
                context, Color.parseColor("#29B6F6"), Color.parseColor("#0277BD"), sizePx
            ) { c, s, stroke, _ ->
                // Clean contactless signal waves
                val cx = s * 0.34f
                val cy = s * 0.50f
                listOf(0.12f, 0.24f, 0.36f).forEach { rFrac ->
                    val r = s * rFrac
                    c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -48f, 96f, false, stroke)
                }
            }

            QuickToggleType.HOTSPOT -> createVectorBadge(
                context, Color.parseColor("#FF7043"), Color.parseColor("#D84315"), sizePx
            ) { c, s, stroke, fill ->
                val cx = s * 0.50f
                val cy = s * 0.52f
                c.drawCircle(cx, cy, s * 0.06f, fill)
                stroke.strokeWidth = s * 0.056f
                listOf(0.17f, 0.28f).forEach { rFrac ->
                    val r = s * rFrac
                    c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -145f, 110f, false, stroke)
                    c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 35f, 110f, false, stroke)
                }
            }

            QuickToggleType.DISPLAY_BRIGHTNESS -> createVectorBadge(
                context, Color.parseColor("#FFA726"), Color.parseColor("#EF6C00"), sizePx
            ) { c, s, stroke, fill ->
                val cx = s * 0.50f
                val cy = s * 0.50f
                c.drawCircle(cx, cy, s * 0.13f, fill)
                stroke.strokeWidth = s * 0.058f
                for (i in 0 until 8) {
                    val rad = Math.toRadians(i * 45.0)
                    val x1 = cx + (s * 0.21f * cos(rad)).toFloat()
                    val y1 = cy + (s * 0.21f * sin(rad)).toFloat()
                    val x2 = cx + (s * 0.29f * cos(rad)).toFloat()
                    val y2 = cy + (s * 0.29f * sin(rad)).toFloat()
                    c.drawLine(x1, y1, x2, y2, stroke)
                }
            }

            QuickToggleType.BATTERY_SAVER -> createVectorBadge(
                context, Color.parseColor("#43A047"), Color.parseColor("#1B5E20"), sizePx
            ) { c, s, stroke, fill ->
                c.drawRoundRect(RectF(s * 0.35f, s * 0.28f, s * 0.65f, s * 0.76f), s * 0.06f, s * 0.06f, stroke)
                c.drawRoundRect(RectF(s * 0.44f, s * 0.20f, s * 0.56f, s * 0.27f), s * 0.02f, s * 0.02f, fill)
                // Plus sign inside battery
                stroke.strokeWidth = s * 0.055f
                c.drawLine(s * 0.50f, s * 0.42f, s * 0.50f, s * 0.62f, stroke)
                c.drawLine(s * 0.41f, s * 0.52f, s * 0.59f, s * 0.52f, stroke)
            }

            QuickToggleType.CAMERA -> createVectorBadge(
                context, Color.parseColor("#546E7A"), Color.parseColor("#263238"), sizePx
            ) { c, s, stroke, fill ->
                c.drawRoundRect(RectF(s * 0.24f, s * 0.35f, s * 0.76f, s * 0.71f), s * 0.09f, s * 0.09f, stroke)
                val bump = Path().apply {
                    moveTo(s * 0.37f, s * 0.35f)
                    lineTo(s * 0.42f, s * 0.27f)
                    lineTo(s * 0.58f, s * 0.27f)
                    lineTo(s * 0.63f, s * 0.35f)
                }
                c.drawPath(bump, stroke)
                c.drawCircle(s * 0.50f, s * 0.53f, s * 0.095f, fill)
            }
        }
    }

    private fun createSystemActionDrawable(context: Context, type: SystemActionType, sizePx: Int): Drawable {
        return when (type) {
            SystemActionType.BACK -> createVectorBadge(
                context, Color.parseColor("#607D8B"), Color.parseColor("#37474F"), sizePx
            ) { c, s, stroke, _ ->
                val p = Path().apply {
                    moveTo(s * 0.57f, s * 0.29f)
                    lineTo(s * 0.36f, s * 0.50f)
                    lineTo(s * 0.57f, s * 0.71f)
                }
                c.drawPath(p, stroke)
            }

            SystemActionType.HOME -> createVectorBadge(
                context, Color.parseColor("#1E88E5"), Color.parseColor("#0D47A1"), sizePx
            ) { c, s, stroke, _ ->
                val roof = Path().apply {
                    moveTo(s * 0.25f, s * 0.50f)
                    lineTo(s * 0.50f, s * 0.27f)
                    lineTo(s * 0.75f, s * 0.50f)
                }
                val body = Path().apply {
                    moveTo(s * 0.33f, s * 0.46f)
                    lineTo(s * 0.33f, s * 0.72f)
                    lineTo(s * 0.67f, s * 0.72f)
                    lineTo(s * 0.67f, s * 0.46f)
                }
                c.drawPath(roof, stroke)
                c.drawPath(body, stroke)
            }

            SystemActionType.RECENTS -> createVectorBadge(
                context, Color.parseColor("#43A047"), Color.parseColor("#1B5E20"), sizePx
            ) { c, s, stroke, _ ->
                // Two layered app cards
                c.drawRoundRect(RectF(s * 0.36f, s * 0.36f, s * 0.72f, s * 0.72f), s * 0.08f, s * 0.08f, stroke)
                val backCard = Path().apply {
                    moveTo(s * 0.28f, s * 0.60f)
                    lineTo(s * 0.28f, s * 0.34f)
                    quadTo(s * 0.28f, s * 0.28f, s * 0.34f, s * 0.28f)
                    lineTo(s * 0.60f, s * 0.28f)
                }
                c.drawPath(backCard, stroke)
            }

            SystemActionType.NOTIFICATIONS -> createVectorBadge(
                context, Color.parseColor("#8E24AA"), Color.parseColor("#4A148C"), sizePx
            ) { c, s, stroke, _ ->
                // Clean shade pull-down bars + chevron
                c.drawLine(s * 0.30f, s * 0.33f, s * 0.70f, s * 0.33f, stroke)
                c.drawLine(s * 0.30f, s * 0.47f, s * 0.70f, s * 0.47f, stroke)
                val chevron = Path().apply {
                    moveTo(s * 0.38f, s * 0.60f)
                    lineTo(s * 0.50f, s * 0.72f)
                    lineTo(s * 0.62f, s * 0.60f)
                }
                c.drawPath(chevron, stroke)
            }

            SystemActionType.QUICK_SETTINGS -> createVectorBadge(
                context, Color.parseColor("#00ACC1"), Color.parseColor("#006064"), sizePx
            ) { c, s, stroke, fill ->
                // Two horizontal toggle sliders
                stroke.strokeWidth = s * 0.056f
                c.drawLine(s * 0.28f, s * 0.38f, s * 0.72f, s * 0.38f, stroke)
                c.drawCircle(s * 0.60f, s * 0.38f, s * 0.075f, fill)
                c.drawLine(s * 0.28f, s * 0.62f, s * 0.72f, s * 0.62f, stroke)
                c.drawCircle(s * 0.40f, s * 0.62f, s * 0.075f, fill)
            }

            SystemActionType.LOCK_SCREEN -> createVectorBadge(
                context, Color.parseColor("#E53935"), Color.parseColor("#B71C1C"), sizePx
            ) { c, s, stroke, fill ->
                c.drawArc(RectF(s * 0.37f, s * 0.24f, s * 0.63f, s * 0.52f), 180f, 180f, false, stroke)
                c.drawRoundRect(RectF(s * 0.30f, s * 0.44f, s * 0.70f, s * 0.74f), s * 0.08f, s * 0.08f, fill)
            }

            SystemActionType.SCREENSHOT -> createVectorBadge(
                context, Color.parseColor("#FB8C00"), Color.parseColor("#E65100"), sizePx
            ) { c, s, stroke, _ ->
                // Clean 4-corner viewfinder crop frame
                val a = s * 0.27f
                val b = s * 0.73f
                val arm = s * 0.14f
                c.drawLine(a, a, a + arm, a, stroke); c.drawLine(a, a, a, a + arm, stroke)
                c.drawLine(b, a, b - arm, a, stroke); c.drawLine(b, a, b, a + arm, stroke)
                c.drawLine(a, b, a + arm, b, stroke); c.drawLine(a, b, a, b - arm, stroke)
                c.drawLine(b, b, b - arm, b, stroke); c.drawLine(b, b, b, b - arm, stroke)
            }

            SystemActionType.POWER_DIALOG -> createVectorBadge(
                context, Color.parseColor("#EC407A"), Color.parseColor("#AD1457"), sizePx
            ) { c, s, stroke, _ ->
                // Classic power symbol
                c.drawArc(RectF(s * 0.28f, s * 0.30f, s * 0.72f, s * 0.74f), -52f, 284f, false, stroke)
                c.drawLine(s * 0.50f, s * 0.23f, s * 0.50f, s * 0.48f, stroke)
            }

            SystemActionType.ALL_APPS -> createVectorBadge(
                context, Color.parseColor("#5C6BC0"), Color.parseColor("#283593"), sizePx
            ) { c, s, _, fill ->
                // 3x3 app drawer dot grid
                val coords = listOf(0.32f, 0.50f, 0.68f)
                val r = s * 0.052f
                coords.forEach { y ->
                    coords.forEach { x ->
                        c.drawCircle(s * x, s * y, r, fill)
                    }
                }
            }

            SystemActionType.SPLIT_SCREEN -> createVectorBadge(
                context, Color.parseColor("#26A69A"), Color.parseColor("#00695C"), sizePx
            ) { c, s, stroke, _ ->
                // Split top/bottom panes with divider
                c.drawRoundRect(RectF(s * 0.28f, s * 0.24f, s * 0.72f, s * 0.46f), s * 0.06f, s * 0.06f, stroke)
                c.drawRoundRect(RectF(s * 0.28f, s * 0.54f, s * 0.72f, s * 0.76f), s * 0.06f, s * 0.06f, stroke)
            }

            SystemActionType.DISMISS_SHADE -> createVectorBadge(
                context, Color.parseColor("#7E57C2"), Color.parseColor("#4527A0"), sizePx
            ) { c, s, stroke, _ ->
                // Upward chevron + top bar
                c.drawLine(s * 0.30f, s * 0.32f, s * 0.70f, s * 0.32f, stroke)
                val up = Path().apply {
                    moveTo(s * 0.35f, s * 0.62f)
                    lineTo(s * 0.50f, s * 0.46f)
                    lineTo(s * 0.65f, s * 0.62f)
                }
                c.drawPath(up, stroke)
            }

            SystemActionType.MEDIA_PLAY_PAUSE -> createVectorBadge(
                context, Color.parseColor("#EF5350"), Color.parseColor("#C62828"), sizePx
            ) { c, s, _, fill ->
                val play = Path().apply {
                    moveTo(s * 0.28f, s * 0.32f)
                    lineTo(s * 0.52f, s * 0.50f)
                    lineTo(s * 0.28f, s * 0.68f)
                    close()
                }
                c.drawPath(play, fill)
                c.drawRoundRect(RectF(s * 0.57f, s * 0.33f, s * 0.64f, s * 0.67f), s * 0.02f, s * 0.02f, fill)
                c.drawRoundRect(RectF(s * 0.68f, s * 0.33f, s * 0.75f, s * 0.67f), s * 0.02f, s * 0.02f, fill)
            }

            SystemActionType.MEDIA_NEXT -> createVectorBadge(
                context, Color.parseColor("#AB47BC"), Color.parseColor("#6A1B9A"), sizePx
            ) { c, s, _, fill ->
                val tri = Path().apply {
                    moveTo(s * 0.30f, s * 0.32f)
                    lineTo(s * 0.58f, s * 0.50f)
                    lineTo(s * 0.30f, s * 0.68f)
                    close()
                }
                c.drawPath(tri, fill)
                c.drawRoundRect(RectF(s * 0.62f, s * 0.32f, s * 0.70f, s * 0.68f), s * 0.02f, s * 0.02f, fill)
            }

            SystemActionType.MEDIA_PREVIOUS -> createVectorBadge(
                context, Color.parseColor("#7E57C2"), Color.parseColor("#4527A0"), sizePx
            ) { c, s, _, fill ->
                c.drawRoundRect(RectF(s * 0.30f, s * 0.32f, s * 0.38f, s * 0.68f), s * 0.02f, s * 0.02f, fill)
                val tri = Path().apply {
                    moveTo(s * 0.70f, s * 0.32f)
                    lineTo(s * 0.42f, s * 0.50f)
                    lineTo(s * 0.70f, s * 0.68f)
                    close()
                }
                c.drawPath(tri, fill)
            }

            SystemActionType.VOLUME_UP -> createVectorBadge(
                context, Color.parseColor("#29B6F6"), Color.parseColor("#0277BD"), sizePx
            ) { c, s, stroke, fill ->
                val speaker = Path().apply {
                    moveTo(s * 0.25f, s * 0.42f)
                    lineTo(s * 0.36f, s * 0.42f)
                    lineTo(s * 0.49f, s * 0.30f)
                    lineTo(s * 0.49f, s * 0.70f)
                    lineTo(s * 0.36f, s * 0.58f)
                    lineTo(s * 0.25f, s * 0.58f)
                    close()
                }
                c.drawPath(speaker, fill)
                c.drawLine(s * 0.58f, s * 0.50f, s * 0.76f, s * 0.50f, stroke)
                c.drawLine(s * 0.67f, s * 0.41f, s * 0.67f, s * 0.59f, stroke)
            }

            SystemActionType.VOLUME_DOWN -> createVectorBadge(
                context, Color.parseColor("#26C6DA"), Color.parseColor("#00838F"), sizePx
            ) { c, s, stroke, fill ->
                val speaker = Path().apply {
                    moveTo(s * 0.25f, s * 0.42f)
                    lineTo(s * 0.36f, s * 0.42f)
                    lineTo(s * 0.49f, s * 0.30f)
                    lineTo(s * 0.49f, s * 0.70f)
                    lineTo(s * 0.36f, s * 0.58f)
                    lineTo(s * 0.25f, s * 0.58f)
                    close()
                }
                c.drawPath(speaker, fill)
                c.drawLine(s * 0.58f, s * 0.50f, s * 0.76f, s * 0.50f, stroke)
            }

            SystemActionType.VOICE_ASSISTANT -> createVectorBadge(
                context, Color.parseColor("#42A5F5"), Color.parseColor("#1565C0"), sizePx
            ) { c, s, stroke, fill ->
                // Clean microphone icon
                c.drawRoundRect(RectF(s * 0.42f, s * 0.24f, s * 0.58f, s * 0.54f), s * 0.08f, s * 0.08f, fill)
                c.drawArc(RectF(s * 0.32f, s * 0.34f, s * 0.68f, s * 0.64f), 0f, 180f, false, stroke)
                c.drawLine(s * 0.50f, s * 0.64f, s * 0.50f, s * 0.75f, stroke)
                c.drawLine(s * 0.40f, s * 0.75f, s * 0.60f, s * 0.75f, stroke)
            }
        }
    }

    private fun createTextFallbackDrawable(context: Context, text: String, bgColor: Int, sizePx: Int): Drawable {
        val sz = sizePx.coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = sz.toFloat()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(s / 2f, s / 2f, s * 0.47f, bgPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = s * 0.34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        canvas.drawText(text, s / 2f, s / 2f - (fm.ascent + fm.descent) / 2f, textPaint)
        return BitmapDrawable(context.resources, bitmap)
    }

    private fun createFolderDrawable(
        context: Context,
        folder: ShortcutItem.FolderShortcut,
        sizePx: Int
    ): Drawable {
        val sz = sizePx.coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = sz.toFloat()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, s, s,
                Color.parseColor("#3B4758"),
                Color.parseColor("#1E293B"),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = s * 0.03f
        }
        canvas.drawCircle(s / 2f, s / 2f, s * 0.47f, bgPaint)
        canvas.drawCircle(s / 2f, s / 2f, s * 0.455f, strokePaint)

        // Draw mini 2x2 icons of up to 4 items inside the folder
        val miniApps = folder.items.take(4)
        if (miniApps.isEmpty()) {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1") }
            val r = s * 0.075f
            canvas.drawCircle(s * 0.37f, s * 0.37f, r, dotPaint)
            canvas.drawCircle(s * 0.63f, s * 0.37f, r, dotPaint)
            canvas.drawCircle(s * 0.37f, s * 0.63f, r, dotPaint)
            canvas.drawCircle(s * 0.63f, s * 0.63f, r, dotPaint)
        } else {
            val pad = (s * 0.21f).toInt()
            val gap = (s * 0.06f).toInt()
            val cell = (sz - pad * 2 - gap) / 2
            miniApps.forEachIndexed { idx, child ->
                val col = idx % 2
                val row = idx / 2
                val left = pad + col * (cell + gap)
                val top = pad + row * (cell + gap)
                val d = when (child) {
                    is ShortcutItem.AppShortcut -> InstalledAppsProvider.getAppIcon(context, child.packageName)
                    else -> null
                } ?: createTextFallbackDrawable(context, child.label.take(1).uppercase(), Color.parseColor("#5C6BC0"), cell)
                d.setBounds(left, top, left + cell, top + cell)
                d.draw(canvas)
            }
        }
        return BitmapDrawable(context.resources, bitmap)
    }
}
