package com.onyx.browser.ui.settings.appearance

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.OnyxTheme

private data class Palette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color
)

private val LightPalette = Palette(
    background = Color(0xFFFEE2D8),
    card = Color(0xFFFFF8F6),
    text = Color(0xFF271812),
    icon = Color(0xFFA33E00),
    section = Color(0xFF584239)
)

private val DarkPalette = Palette(
    background = Color(0xFF362620),
    card = Color(0xFF47352E),
    text = Color(0xFFF9DDD2),
    icon = Color(0xFFFFB596),
    section = Color(0xFFDFC0B4)
)

private data class AppearanceItem(
    val title: String,
    val iconRes: Int,
    val summary: String? = null,
    val onClick: (() -> Unit)? = null,
    val switchState: Boolean? = null,
    val onSwitchChange: ((Boolean) -> Unit)? = null
)

class AppearanceActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var selectedThemeMode by mutableIntStateOf(BrowserPreferences.THEME_SYSTEM)
    private var isForceDarkMode by mutableStateOf(false)
    private var isAddressBarAtBottom by mutableStateOf(false)
    private var isBottomToolbarEnabled by mutableStateOf(false)
    private var isDynamicColorsEnabled by mutableStateOf(false)
    private var isMultipleWindowsEnabled by mutableStateOf(true)
    private var isShowRewardsIconEnabled by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        preferences = BrowserPreferences.getInstance(this)
        loadState()

        setContent {
            val isDark = when (selectedThemeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                AppearanceScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },
                    selectedTheme = selectedThemeMode,
                    onThemeSelect = { mode ->
                        if (preferences.themeMode != mode) {
                            preferences.themeMode = mode
                            preferences.applyTheme()
                            selectedThemeMode = mode
                        }
                    },
                    isDynamicColorsEnabled = isDynamicColorsEnabled,
                    onDynamicColorsChange = { enabled ->
                        isDynamicColorsEnabled = enabled
                        preferences.isDynamicColorsEnabled = enabled
                    },
                    onCustomizeMenuClick = { comingSoon("Customize menu") },
                    onToolbarShortcutClick = { comingSoon("Toolbar shortcut") },
                    addressBarSummary = if (isAddressBarAtBottom) "Bottom" else "Top",
                    onAddressBarClick = {
                        startActivity(Intent(this, AddressBarSettingsActivity::class.java))
                    },
                    isBottomToolbarEnabled = isBottomToolbarEnabled,
                    onBottomToolbarChange = { enabled ->
                        isBottomToolbarEnabled = enabled
                        isAddressBarAtBottom = enabled
                        preferences.isAddressBarAtBottom = enabled
                    },
                    isMultipleWindowsEnabled = isMultipleWindowsEnabled,
                    onMultipleWindowsChange = { enabled ->
                        isMultipleWindowsEnabled = enabled
                        preferences.isMultipleWindowsEnabled = enabled
                    },
                    isForceDarkMode = isForceDarkMode,
                    onForceDarkModeChange = { enabled ->
                        isForceDarkMode = enabled
                        preferences.isForceDarkModeEnabled = enabled
                    },
                    isShowRewardsIconEnabled = isShowRewardsIconEnabled,
                    onShowRewardsIconChange = { enabled ->
                        isShowRewardsIconEnabled = enabled
                        preferences.isShowRewardsIconEnabled = enabled
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadState()
    }

    private fun loadState() {
        selectedThemeMode = preferences.themeMode
        isForceDarkMode = preferences.isForceDarkModeEnabled
        isAddressBarAtBottom = preferences.isAddressBarAtBottom
        isBottomToolbarEnabled = preferences.isBottomToolbarEnabled
        isDynamicColorsEnabled = preferences.isDynamicColorsEnabled
        isMultipleWindowsEnabled = preferences.isMultipleWindowsEnabled
        isShowRewardsIconEnabled = preferences.isShowRewardsIconEnabled
    }

    private fun comingSoon(label: String) {
        Toast.makeText(this, "$label is coming soon", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun AppearanceScreen(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    selectedTheme: Int,
    onThemeSelect: (Int) -> Unit,
    isDynamicColorsEnabled: Boolean,
    onDynamicColorsChange: (Boolean) -> Unit,
    onCustomizeMenuClick: () -> Unit,
    onToolbarShortcutClick: () -> Unit,
    addressBarSummary: String,
    onAddressBarClick: () -> Unit,
    isBottomToolbarEnabled: Boolean,
    onBottomToolbarChange: (Boolean) -> Unit,
    isMultipleWindowsEnabled: Boolean,
    onMultipleWindowsChange: (Boolean) -> Unit,
    isForceDarkMode: Boolean,
    onForceDarkModeChange: (Boolean) -> Unit,
    isShowRewardsIconEnabled: Boolean,
    onShowRewardsIconChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = remember(darkTheme, context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            Palette(
                background = scheme.surfaceContainerHigh,
                card = scheme.surfaceBright,
                text = scheme.onSurface,
                icon = scheme.primary,
                section = scheme.onSurfaceVariant
            )
        } else if (darkTheme) {
            DarkPalette
        } else {
            LightPalette
        }
    }
    var showThemeScreen by rememberSaveable { mutableStateOf(false) }

    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    if (showThemeScreen) {
        ThemeScreen(
            palette = palette,
            selectedTheme = selectedTheme,
            onSelect = onThemeSelect,
            onBack = { showThemeScreen = false },
            onClose = onBackClick
        )
        return
    }

    val navigationItems = remember(
        selectedTheme,
        isDynamicColorsEnabled,
        addressBarSummary,
        isBottomToolbarEnabled,
        isMultipleWindowsEnabled
    ) {
        listOf(
            AppearanceItem(
                title = "Theme",
                iconRes = R.drawable.brave_settings_theme_system,
                summary = themeModeLabel(selectedTheme),
                onClick = { showThemeScreen = true }
            ),
            AppearanceItem(
                title = "Dynamic colors",
                iconRes = R.drawable.brave_settings_themes,
                summary = "App theme matches wallpaper colors",
                switchState = isDynamicColorsEnabled,
                onSwitchChange = onDynamicColorsChange
            ),
            AppearanceItem(
                title = "Customize menu",
                iconRes = R.drawable.ic_menu_customise,
                onClick = onCustomizeMenuClick
            ),
            AppearanceItem(
                title = "Toolbar shortcut",
                iconRes = R.drawable.brave_settings_tune,
                onClick = onToolbarShortcutClick
            ),
            AppearanceItem(
                title = "Address bar",
                iconRes = R.drawable.brave_settings_address_bar,
                summary = addressBarSummary,
                onClick = onAddressBarClick
            ),
            AppearanceItem(
                title = "Bottom navigation toolbar",
                iconRes = R.drawable.ic_bottom_tabs,
                summary = "Show a bottom bar for quick access to home, bookmarks, and search",
                switchState = isBottomToolbarEnabled,
                onSwitchChange = onBottomToolbarChange
            ),
            AppearanceItem(
                title = "Multiple windows",
                iconRes = R.drawable.ic_floating_window,
                summary = "Open up to 5 windows at a time and move tabs from one window to another",
                switchState = isMultipleWindowsEnabled,
                onSwitchChange = onMultipleWindowsChange
            )
        )
    }

    val generalItems = remember(
        isForceDarkMode,
        isShowRewardsIconEnabled
    ) {
        listOf(
            AppearanceItem(
                title = "Night Mode",
                iconRes = R.drawable.brave_settings_theme_dark,
                summary = "Force dark mode for web content",
                switchState = isForceDarkMode,
                onSwitchChange = onForceDarkModeChange
            ),
            AppearanceItem(
                title = "Automation",
                iconRes = R.drawable.brave_settings_leo,
                summary = "Show Brave Rewards icon in address bar",
                switchState = isShowRewardsIconEnabled,
                onSwitchChange = onShowRewardsIconChange
            )
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        AppearanceTopBar(
            palette = palette,
            title = "Appearance",
            onBack = onBackClick,
            onClose = onBackClick
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            SectionHeader("Navigation", palette)
            AppearanceGroup(navigationItems, palette)

            SectionHeader("General", palette)
            AppearanceGroup(generalItems, palette)

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun ThemeScreen(
    palette: Palette,
    selectedTheme: Int,
    onSelect: (Int) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        AppearanceTopBar(
            palette = palette,
            title = "Theme",
            onBack = onBack,
            onClose = onClose
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            val themeOptions = listOf(
                Triple("System default", "Turn on dark theme when your device\u2019s dark theme is on", BrowserPreferences.THEME_SYSTEM),
                Triple("Light", null, BrowserPreferences.THEME_LIGHT),
                Triple("Dark", null, BrowserPreferences.THEME_DARK)
            )
            Column(
                Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                themeOptions.forEachIndexed { index, (title, summary, mode) ->
                    ThemeOptionRow(
                        title = title,
                        summary = summary,
                        selected = selectedTheme == mode,
                        palette = palette,
                        topRadius = if (index == 0) 16.dp else 4.dp,
                        bottomRadius = if (index == themeOptions.lastIndex) 16.dp else 4.dp,
                        onClick = { onSelect(mode) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun ThemeOptionRow(
    title: String,
    summary: String? = null,
    selected: Boolean,
    palette: Palette,
    topRadius: Dp,
    bottomRadius: Dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(palette.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            modifier = Modifier.size(24.dp),
            colors = RadioButtonDefaults.colors(
                selectedColor = palette.icon,
                unselectedColor = palette.section
            )
        )
        Spacer(Modifier.width(24.dp))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            summary?.let {
                Text(
                    it,
                    color = palette.section,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AppearanceGroup(items: List<AppearanceItem>, palette: Palette) {
    Column(
        Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEachIndexed { index, item ->
            AppearanceRow(
                item = item,
                palette = palette,
                topRadius = if (index == 0) 16.dp else 4.dp,
                bottomRadius = if (index == items.lastIndex) 16.dp else 4.dp
            )
        }
    }
}

@Composable
private fun AppearanceTopBar(
    palette: Palette,
    title: String,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarButton(R.drawable.brave_settings_arrow_left, "Navigate up", palette.text, onBack, 56)
        Text(
            title,
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        BarButton(R.drawable.brave_settings_close, "Close settings", palette.text, onClose, 48)
    }
}

@Composable
private fun BarButton(icon: Int, label: String, tint: Color, onClick: () -> Unit, size: Int) {
    IconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(painterResource(icon), label, Modifier.size(24.dp), tint = tint)
    }
}

@Composable
private fun SectionHeader(title: String, palette: Palette) {
    Spacer(Modifier.height(18.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(35.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(title, color = palette.section, fontSize = 14.sp, lineHeight = 19.sp)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun AppearanceRow(
    item: AppearanceItem,
    palette: Palette,
    topRadius: Dp,
    bottomRadius: Dp
) {
    val switchState = item.switchState
    val rowClick: (() -> Unit)? = when {
        item.onClick != null -> item.onClick
        switchState != null && item.onSwitchChange != null -> {
            { item.onSwitchChange.invoke(!switchState) }
        }
        else -> null
    }

    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(palette.card)
            .then(
                if (rowClick != null) {
                    Modifier.clickable(onClick = rowClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(item.iconRes), null, Modifier.size(24.dp), tint = palette.icon)
        Spacer(Modifier.width(32.dp))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                item.title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            item.summary?.let {
                Text(
                    it,
                    color = palette.section,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (switchState != null && item.onSwitchChange != null) {
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = switchState,
                onCheckedChange = item.onSwitchChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.icon,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = palette.section,
                    uncheckedTrackColor = palette.card,
                    uncheckedBorderColor = palette.section.copy(alpha = 0.7f)
                )
            )
        }
    }
}

private fun themeModeLabel(mode: Int): String = when (mode) {
    BrowserPreferences.THEME_DARK -> "Dark"
    BrowserPreferences.THEME_LIGHT -> "Light"
    else -> "System default"
}
