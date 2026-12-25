package com.juvenzhu.shortcutsidebar.overlay

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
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

    fun resolve(context: Context, settings: SidebarSettings): OverlayPalette {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val alpha = (settings.panelOpacity.coerceIn(0.35f, 1.0f) * 255).toInt()

        return when (settings.visualTheme) {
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
                    val border = ColorUtils.setAlphaComponent(accent, if (isDark) 75 else 65)
                    OverlayPalette(
                        panelBackground = ColorUtils.setAlphaComponent(bgBase, alpha),
                        cardBackground = ColorUtils.setAlphaComponent(cardBase, (alpha * 0.9f).toInt().coerceIn(80, 255)),
                        borderColor = border,
                        textColor = text,
                        secondaryTextColor = secondary,
                        accentColor = accent,
                        handleColor = accent
                    )
                } else {
                    resolveDarkGlass(alpha)
                }
            }
            VisualThemeMode.DARK_GLASS -> resolveDarkGlass(alpha)
            VisualThemeMode.CUSTOM -> {
                val baseRgb = (settings.customBgColorArgb and 0xFFFFFF).toInt() or (0xFF shl 24)
                val cardRgb = (settings.customCardColorArgb and 0xFFFFFF).toInt() or (0xFF shl 24)
                val accentRgb = (settings.customAccentColorArgb and 0xFFFFFF).toInt() or (0xFF shl 24)
                val luminance = ColorUtils.calculateLuminance(baseRgb)
                val isLightBg = luminance > 0.5
                val text = if (isLightBg) Color.parseColor("#14171F") else Color.parseColor("#F5F7FA")
                OverlayPalette(
                    panelBackground = ColorUtils.setAlphaComponent(baseRgb, alpha),
                    cardBackground = ColorUtils.setAlphaComponent(cardRgb, (alpha * 0.94f).toInt().coerceIn(85, 255)),
                    borderColor = ColorUtils.setAlphaComponent(accentRgb, 95),
                    textColor = text,
                    secondaryTextColor = ColorUtils.setAlphaComponent(text, 175),
                    accentColor = accentRgb,
                    handleColor = accentRgb
                )
            }
        }
    }

    private fun resolveDarkGlass(alpha: Int): OverlayPalette {
        val bgBase = Color.parseColor("#141822")
        val cardBase = Color.parseColor("#222838")
        return OverlayPalette(
            panelBackground = ColorUtils.setAlphaComponent(bgBase, alpha),
            cardBackground = ColorUtils.setAlphaComponent(cardBase, (alpha * 0.92f).toInt().coerceIn(90, 255)),
            borderColor = Color.parseColor("#40FFFFFF"),
            textColor = Color.parseColor("#F2F5FA"),
            secondaryTextColor = Color.parseColor("#B0B9C8"),
            accentColor = Color.parseColor("#8AB4F8"),
            handleColor = Color.parseColor("#8AB4F8")
        )
    }
}
