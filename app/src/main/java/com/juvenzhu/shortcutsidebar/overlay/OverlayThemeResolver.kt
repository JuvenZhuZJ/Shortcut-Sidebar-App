package com.juvenzhu.shortcutsidebar.overlay

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.juvenzhu.shortcutsidebar.data.LayoutStyleConfig
import com.juvenzhu.shortcutsidebar.data.VisualThemeMode

data class OverlayPalette(
    val panelBackground: Int,
    val cardBackground: Int,
    val borderColor: Int,
    val textColor: Int,
    val secondaryTextColor: Int,
    val accentColor: Int,
    val handleColor: Int
)

object OverlayThemeResolver {

    fun resolve(context: Context, style: LayoutStyleConfig): OverlayPalette {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val rawOpacity = style.panelOpacity.coerceIn(0f, 1f)
        val alpha = if (rawOpacity >= 0.99f) 255 else (rawOpacity * 255f).toInt().coerceIn(0, 255)
        val cardAlpha = when {
            alpha == 0 -> 0
            alpha >= 254 -> 255
            else -> (alpha * 0.92f).toInt().coerceIn(24, 255)
        }
        val borderAlphaScale = rawOpacity

        return when (style.visualTheme) {
            VisualThemeMode.MATERIAL_YOU -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val bgBase = ContextCompat.getColor(
                        context,
                        if (isDark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_50
                    )
                    val cardBase = ContextCompat.getColor(
                        context,
                        if (isDark) android.R.color.system_neutral2_800 else android.R.color.system_neutral2_100
                    )
                    val accent = ContextCompat.getColor(
                        context,
                        if (isDark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600
                    )
                    val text = if (isDark) Color.parseColor("#ECEFF4") else Color.parseColor("#1A1C1E")
                    val secondary = ColorUtils.setAlphaComponent(text, 175)
                    val border = ColorUtils.setAlphaComponent(accent, ((if (isDark) 75 else 65) * borderAlphaScale).toInt())
                    OverlayPalette(
                        panelBackground = ColorUtils.setAlphaComponent(bgBase, alpha),
                        cardBackground = ColorUtils.setAlphaComponent(cardBase, cardAlpha),
                        borderColor = border,
                        textColor = text,
                        secondaryTextColor = secondary,
                        accentColor = accent,
                        handleColor = accent
                    )
                } else {
                    resolveDarkGlass(alpha, cardAlpha, borderAlphaScale)
                }
            }
            VisualThemeMode.DARK_GLASS -> resolveDarkGlass(alpha, cardAlpha, borderAlphaScale)
            VisualThemeMode.CUSTOM -> {
                val bgTransparent = (style.customBgColorArgb ushr 24) == 0L
                val cardTransparent = (style.customCardColorArgb ushr 24) == 0L
                val accentTransparent = (style.customAccentColorArgb ushr 24) == 0L

                val baseRgb = (style.customBgColorArgb and 0xFFFFFF).toInt() or (0xFF shl 24)
                val cardRgb = (style.customCardColorArgb and 0xFFFFFF).toInt() or (0xFF shl 24)
                val accentRgb = (style.customAccentColorArgb and 0xFFFFFF).toInt() or (0xFF shl 24)

                val isLightSurface = when {
                    !bgTransparent -> ColorUtils.calculateLuminance(baseRgb) > 0.5
                    !cardTransparent -> ColorUtils.calculateLuminance(cardRgb) > 0.5
                    else -> false
                }
                val text = if (isLightSurface) Color.parseColor("#14171F") else Color.parseColor("#F5F7FA")

                OverlayPalette(
                    panelBackground = if (bgTransparent) Color.TRANSPARENT else ColorUtils.setAlphaComponent(baseRgb, alpha),
                    cardBackground = if (cardTransparent) Color.TRANSPARENT else ColorUtils.setAlphaComponent(cardRgb, cardAlpha),
                    borderColor = if (accentTransparent || bgTransparent) {
                        Color.TRANSPARENT
                    } else {
                        ColorUtils.setAlphaComponent(accentRgb, (95 * borderAlphaScale).toInt())
                    },
                    textColor = text,
                    secondaryTextColor = ColorUtils.setAlphaComponent(text, 175),
                    accentColor = if (accentTransparent) Color.TRANSPARENT else accentRgb,
                    handleColor = if (accentTransparent) Color.TRANSPARENT else accentRgb
                )
            }
        }
    }

    private fun resolveDarkGlass(alpha: Int, cardAlpha: Int, borderAlphaScale: Float): OverlayPalette {
        val bgBase = Color.parseColor("#141822")
        val cardBase = Color.parseColor("#222838")
        return OverlayPalette(
            panelBackground = ColorUtils.setAlphaComponent(bgBase, alpha),
            cardBackground = ColorUtils.setAlphaComponent(cardBase, cardAlpha),
            borderColor = ColorUtils.setAlphaComponent(Color.WHITE, (64 * borderAlphaScale).toInt()),
            textColor = Color.parseColor("#F2F5FA"),
            secondaryTextColor = Color.parseColor("#B0B9C8"),
            accentColor = Color.parseColor("#8AB4F8"),
            handleColor = Color.parseColor("#8AB4F8")
        )
    }
}
