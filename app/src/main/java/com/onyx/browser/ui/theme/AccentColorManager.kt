package com.onyx.browser.ui.theme

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.StyleRes
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import kotlin.math.pow
import kotlin.math.sqrt

data class AccentPreset(
    val id: String,
    val name: String,
    @ColorRes val colorRes: Int,
    @StyleRes val overlayResId: Int
)

object AccentColorManager {

    val PRESETS = listOf(
        AccentPreset(BrowserPreferences.ACCENT_PRESET_ORANGE, "Orange", R.color.primitive_orange_50, R.style.ThemeOverlay_Onyx_Accent_Orange),
        AccentPreset(BrowserPreferences.ACCENT_PRESET_CRIMSON, "Crimson", R.color.schemes_error, R.style.ThemeOverlay_Onyx_Accent_Crimson),
        AccentPreset(BrowserPreferences.ACCENT_PRESET_AMBER, "Amber", R.color.systemfeedback_warning_text, R.style.ThemeOverlay_Onyx_Accent_Amber),
        AccentPreset(BrowserPreferences.ACCENT_PRESET_GREEN, "Green", R.color.systemfeedback_success_text, R.style.ThemeOverlay_Onyx_Accent_Green),
        AccentPreset(BrowserPreferences.ACCENT_PRESET_CYAN, "Cyan", R.color.systemfeedback_info_text, R.style.ThemeOverlay_Onyx_Accent_Cyan),
        AccentPreset(BrowserPreferences.ACCENT_PRESET_BLUE, "Blue", R.color.schemes_primary, R.style.ThemeOverlay_Onyx_Accent_Blue),
        AccentPreset(BrowserPreferences.ACCENT_PRESET_VIOLET, "Violet", R.color.schemes_secondary, R.style.ThemeOverlay_Onyx_Accent_Violet),
        AccentPreset(BrowserPreferences.ACCENT_PRESET_PINK, "Pink", R.color.schemes_tertiary, R.style.ThemeOverlay_Onyx_Accent_Pink)
    )

    fun applyThemeOverlay(activity: Activity) {
        val prefs = BrowserPreferences.getInstance(activity)
        val overlayResId = getThemeOverlayRes(prefs)
        activity.theme.applyStyle(overlayResId, true)
    }

    fun applyThemeOverlay(context: Context) {
        if (context is Activity) {
            applyThemeOverlay(context)
        } else {
            val prefs = BrowserPreferences.getInstance(context)
            val overlayResId = getThemeOverlayRes(prefs)
            context.theme?.applyStyle(overlayResId, true)
        }
    }

    @StyleRes
    fun getThemeOverlayRes(prefs: BrowserPreferences): Int {
        val presetId = prefs.accentColorPreset
        if (presetId != BrowserPreferences.ACCENT_PRESET_CUSTOM) {
            if (presetId.equals(BrowserPreferences.ACCENT_PRESET_SLATE, ignoreCase = true)) {
                PRESETS.find { it.id == BrowserPreferences.ACCENT_PRESET_CYAN }?.let { return it.overlayResId }
            }
            val preset = PRESETS.find { it.id.equals(presetId, ignoreCase = true) }
            if (preset != null) return preset.overlayResId
        }
        val fallback = prefs.appContext.getColor(R.color.schemes_primary)
        val customColor = parseColorOrFallback(prefs.accentColorHex, fallback)
        return findClosestPreset(prefs.appContext, customColor).overlayResId
    }

    @ColorInt
    fun getAccentColorContainer(context: Context): Int {
        val accent = getAccentColor(context)
        return Color.argb(0x26, Color.red(accent), Color.green(accent), Color.blue(accent))
    }

    @ColorInt
    fun getAccentColor(context: Context): Int {
        val prefs = BrowserPreferences.getInstance(context)
        return getAccentColor(prefs)
    }

    @ColorInt
    fun getAccentColor(prefs: BrowserPreferences): Int {
        val context = prefs.appContext
        val presetId = prefs.accentColorPreset
        if (presetId != BrowserPreferences.ACCENT_PRESET_CUSTOM) {
            if (presetId.equals(BrowserPreferences.ACCENT_PRESET_SLATE, ignoreCase = true)) {
                PRESETS.find { it.id == BrowserPreferences.ACCENT_PRESET_CYAN }?.let { return context.getColor(it.colorRes) }
            }
            val preset = PRESETS.find { it.id.equals(presetId, ignoreCase = true) }
            if (preset != null) return context.getColor(preset.colorRes)
        }
        return parseColorOrFallback(prefs.accentColorHex, context.getColor(R.color.schemes_primary))
    }

    fun getDefaultAccentHex(context: Context): String {
        val color = 0xFFFFFF and context.getColor(R.color.schemes_primary)
        return "#" + color.toString(16).padStart(6, '0').uppercase()
    }

    fun parseColorOrFallback(hex: String, @ColorInt fallback: Int): Int {
        return try {
            val formatted = if (hex.startsWith("#")) hex else "#$hex"
            Color.parseColor(formatted)
        } catch (_: Exception) {
            fallback
        }
    }

    fun getAccentColorStateList(context: Context): ColorStateList {
        return ColorStateList.valueOf(getAccentColor(context))
    }

    fun isValidHex(hex: String): Boolean {
        val cleaned = hex.trim().removePrefix("#")
        return cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    }

    fun getAccentName(prefs: BrowserPreferences): String {
        val presetId = prefs.accentColorPreset
        if (presetId == BrowserPreferences.ACCENT_PRESET_CUSTOM) {
            return prefs.accentColorHex
        }
        val preset = PRESETS.find { it.id.equals(presetId, ignoreCase = true) }
        return preset?.name ?: getDefaultAccentHex(prefs.appContext)
    }

    private fun findClosestPreset(context: Context, @ColorInt color: Int): AccentPreset {
        var minDistance = Double.MAX_VALUE
        var closest = PRESETS.first()

        val r1 = Color.red(color)
        val g1 = Color.green(color)
        val b1 = Color.blue(color)

        for (preset in PRESETS) {
            val presetColor = context.getColor(preset.colorRes)
            val r2 = Color.red(presetColor)
            val g2 = Color.green(presetColor)
            val b2 = Color.blue(presetColor)

            val distance = sqrt(
                (r1 - r2).toDouble().pow(2) +
                (g1 - g2).toDouble().pow(2) +
                (b1 - b2).toDouble().pow(2)
            )

            if (distance < minDistance) {
                minDistance = distance
                closest = preset
            }
        }
        return closest
    }
}
