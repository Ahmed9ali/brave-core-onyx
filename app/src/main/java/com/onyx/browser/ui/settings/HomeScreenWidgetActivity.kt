package com.onyx.browser.ui.settings

import android.os.Bundle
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.ui.widget.SearchWidgetManager
import com.onyx.browser.ui.widget.SearchWidgetProvider

private data class WidgetPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val accent: Color,
    val section: Color
)

class HomeScreenWidgetActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var isAddToHomeScreenEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        preferences = BrowserPreferences.getInstance(this)
        isAddToHomeScreenEnabled = preferences.isAddToHomeScreenEnabled

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                HomeScreenWidgetScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },
                    isAddToHomeScreen = isAddToHomeScreenEnabled,
                    onAddToHomeScreenChange = { enabled ->
                        isAddToHomeScreenEnabled = enabled
                        preferences.isAddToHomeScreenEnabled = enabled
                    },
                    onPinWidgetClick = { SearchWidgetManager.requestPinSearchWidget(this) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isAddToHomeScreenEnabled = preferences.isAddToHomeScreenEnabled
        SearchWidgetProvider.updateAllWidgets(this)
    }
}

@Composable
fun HomeScreenWidgetScreen(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    isAddToHomeScreen: Boolean,
    onAddToHomeScreenChange: (Boolean) -> Unit,
    onPinWidgetClick: () -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val palette = remember(darkTheme, scheme) {
        WidgetPalette(
            background = scheme.surfaceContainerHigh,
            card = scheme.surfaceBright,
            text = scheme.onSurface,
            icon = scheme.onSurface,
            accent = scheme.primary,
            section = scheme.onSurfaceVariant
        )
    }

    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        HomeScreenWidgetTopBar(
            palette = palette,
            onBackClick = onBackClick
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            HomeScreenWidgetSectionHeader(title = "Home screen", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                HomeScreenWidgetActionRow(
                    title = "Pin Search Widget",
                    summary = "Add Manta quick search bar to your Android home screen",
                    iconRes = R.drawable.brave_settings_widget,
                    onClick = onPinWidgetClick,
                    palette = palette,
                    topRadius = 16.dp,
                    bottomRadius = 4.dp
                )
                HomeScreenWidgetSwitchRow(
                    title = "Add to Home Screen in Menu",
                    summary = "Show shortcut option in browser menu for quick access",
                    iconRes = R.drawable.ic_add_to_home_screen,
                    checked = isAddToHomeScreen,
                    onCheckedChange = onAddToHomeScreenChange,
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 16.dp
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun HomeScreenWidgetTopBar(
    palette: WidgetPalette,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(56.dp)) {
            Icon(
                painter = painterResource(R.drawable.brave_settings_arrow_left),
                contentDescription = "Navigate up",
                modifier = Modifier.size(24.dp),
                tint = palette.text
            )
        }
        Text(
            text = "Home screen widget",
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        IconButton(onClick = onBackClick, modifier = Modifier.size(48.dp)) {
            Icon(
                painter = painterResource(R.drawable.brave_settings_close),
                contentDescription = "Close settings",
                modifier = Modifier.size(24.dp),
                tint = palette.text
            )
        }
    }
}

@Composable
private fun HomeScreenWidgetSectionHeader(
    title: String,
    palette: WidgetPalette
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(35.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = title,
            color = palette.section,
            fontSize = 14.sp,
            lineHeight = 19.sp
        )
    }
    Spacer(modifier = Modifier.height(17.dp))
}

@Composable
private fun HomeScreenWidgetActionRow(
    title: String,
    summary: String,
    iconRes: Int,
    onClick: () -> Unit,
    palette: WidgetPalette,
    topRadius: Dp,
    bottomRadius: Dp
) {
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(palette.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = palette.icon
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun HomeScreenWidgetSwitchRow(
    title: String,
    summary: String,
    iconRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: WidgetPalette,
    topRadius: Dp,
    bottomRadius: Dp
) {
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(palette.card)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = palette.icon
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summary,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = palette.accent,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = palette.section,
                uncheckedTrackColor = palette.card,
                uncheckedBorderColor = palette.section.copy(alpha = 0.7f)
            )
        )
    }
}
