package com.onyx.browser.ui.theme

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import java.util.Locale

fun nalaColorInt(context: Context, colorRes: Int, darkTheme: Boolean): Int {
    val configuration = Configuration(context.resources.configuration)
    val nightMode = if (darkTheme) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
    configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
    return context.createConfigurationContext(configuration).getColor(colorRes)
}

fun nalaColorHex(context: Context, colorRes: Int, darkTheme: Boolean): String =
    String.format(Locale.US, "#%06X", 0xFFFFFF and nalaColorInt(context, colorRes, darkTheme))

fun nalaColorRgba(context: Context, colorRes: Int, alpha: Float, darkTheme: Boolean): String {
    val color = nalaColorInt(context, colorRes, darkTheme)
    return String.format(
        Locale.US,
        "rgba(%d, %d, %d, %.2f)",
        (color shr 16) and 0xFF,
        (color shr 8) and 0xFF,
        color and 0xFF,
        alpha
    )
}

fun populateNalaTemplate(template: String, context: Context, darkTheme: Boolean, accentHex: String): String {
    val replacements = mapOf(
        "{{ACCENT}}" to accentHex,
        "{{ON_PRIMARY}}" to nalaColorHex(context, R.color.primitive_neutral_100, darkTheme),
        "{{SURFACE}}" to nalaColorHex(context, R.color.schemes_surface, darkTheme),
        "{{SURFACE_HIGH}}" to nalaColorHex(context, R.color.schemes_surface_container_high, darkTheme),
        "{{ON_SURFACE}}" to nalaColorHex(context, R.color.schemes_on_surface, darkTheme),
        "{{ON_SURFACE_VARIANT}}" to nalaColorHex(context, R.color.schemes_on_surface_variant, darkTheme),
        "{{OUTLINE}}" to nalaColorHex(context, R.color.schemes_outline_variant, darkTheme),
        "{{ERROR}}" to nalaColorHex(context, R.color.primitive_red_40, darkTheme),
        "{{WARNING}}" to nalaColorHex(context, R.color.primitive_yellow_40, darkTheme),
        "{{SUCCESS}}" to nalaColorHex(context, R.color.primitive_green_40, darkTheme),
        "{{INFO}}" to nalaColorHex(context, R.color.primitive_blue_40, darkTheme),
        "{{MUTED}}" to nalaColorHex(context, R.color.primitive_neutral_40, darkTheme),
        "{{SHADOW_08}}" to nalaColorRgba(context, R.color.schemes_shadow, 0.08f, darkTheme),
        "{{SHADOW_15}}" to nalaColorRgba(context, R.color.schemes_shadow, 0.15f, darkTheme),
        "{{SHADOW_30}}" to nalaColorRgba(context, R.color.schemes_shadow, 0.30f, darkTheme),
        "{{SHADOW_35}}" to nalaColorRgba(context, R.color.schemes_shadow, 0.35f, darkTheme),
        "{{SHADOW_45}}" to nalaColorRgba(context, R.color.schemes_shadow, 0.45f, darkTheme),
        "{{SHADOW_55}}" to nalaColorRgba(context, R.color.schemes_shadow, 0.55f, darkTheme)
    )
    return replacements.entries.fold(template) { html, (token, value) -> html.replace(token, value) }
}

@Composable
private fun nalaColorScheme(
    darkTheme: Boolean,
    isAmoled: Boolean,
    dynamicColor: Boolean
): ColorScheme {
    val context = LocalContext.current
    val resContext = remember(context, darkTheme) {
        val configuration = Configuration(context.resources.configuration)
        val nightMode = if (darkTheme) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
        context.createConfigurationContext(configuration)
    }

    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = Color(resContext.getColor(R.color.schemes_primary)),
        onPrimary = Color(resContext.getColor(R.color.schemes_on_primary)),
        primaryContainer = Color(resContext.getColor(R.color.schemes_primary_container)),
        onPrimaryContainer = Color(resContext.getColor(R.color.schemes_on_primary_container)),
        inversePrimary = Color(resContext.getColor(R.color.schemes_inverse_primary)),
        secondary = Color(resContext.getColor(R.color.schemes_secondary)),
        onSecondary = Color(resContext.getColor(R.color.schemes_on_secondary)),
        secondaryContainer = Color(resContext.getColor(R.color.schemes_secondary_container)),
        onSecondaryContainer = Color(resContext.getColor(R.color.schemes_on_secondary_container)),
        tertiary = Color(resContext.getColor(R.color.schemes_tertiary)),
        onTertiary = Color(resContext.getColor(R.color.schemes_on_tertiary)),
        tertiaryContainer = Color(resContext.getColor(R.color.schemes_tertiary_container)),
        onTertiaryContainer = Color(resContext.getColor(R.color.schemes_on_tertiary_container)),
        error = Color(resContext.getColor(R.color.schemes_error)),
        onError = Color(resContext.getColor(R.color.schemes_on_error)),
        errorContainer = Color(resContext.getColor(R.color.schemes_error_container)),
        onErrorContainer = Color(resContext.getColor(R.color.schemes_on_error_container)),
        background = Color(resContext.getColor(R.color.schemes_background)),
        onBackground = Color(resContext.getColor(R.color.schemes_on_background)),
        surface = Color(resContext.getColor(R.color.schemes_surface)),
        onSurface = Color(resContext.getColor(R.color.schemes_on_surface)),
        surfaceVariant = Color(resContext.getColor(R.color.schemes_surface_variant)),
        onSurfaceVariant = Color(resContext.getColor(R.color.schemes_on_surface_variant)),
        outline = Color(resContext.getColor(R.color.schemes_outline)),
        outlineVariant = Color(resContext.getColor(R.color.schemes_outline_variant)),
        scrim = Color(resContext.getColor(R.color.schemes_scrim)),
        inverseSurface = Color(resContext.getColor(R.color.schemes_inverse_surface)),
        inverseOnSurface = Color(resContext.getColor(R.color.schemes_inverse_on_surface)),
        surfaceDim = Color(resContext.getColor(R.color.schemes_surface_dim)),
        surfaceBright = Color(resContext.getColor(R.color.schemes_surface_bright)),
        surfaceContainerLowest = Color(resContext.getColor(R.color.schemes_surface_container_lowest)),
        surfaceContainerLow = Color(resContext.getColor(R.color.schemes_surface_container_low)),
        surfaceContainer = Color(resContext.getColor(R.color.schemes_surface_container)),
        surfaceContainerHigh = Color(resContext.getColor(R.color.schemes_surface_container_high)),
        surfaceContainerHighest = Color(resContext.getColor(R.color.schemes_surface_container_highest)),
        surfaceTint = Color(resContext.getColor(R.color.schemes_surface_tint))
    )

    if (isAmoled && darkTheme) {
        val black = Color(resContext.getColor(R.color.primitive_neutral_0))
        return scheme.copy(
            background = black,
            surface = black,
            surfaceContainerLowest = black,
            surfaceContainerLow = black,
            surfaceContainer = black,
            surfaceContainerHigh = black,
            surfaceContainerHighest = black
        )
    }
    return scheme
}

@Composable
fun OnyxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isAmoled: Boolean = false,
    dynamicColor: Boolean = false,
    accentColor: Color? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = nalaColorScheme(darkTheme, isAmoled, dynamicColor)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OnyxTypography,
        shapes = OnyxShapes,
        content = content
    )
}
