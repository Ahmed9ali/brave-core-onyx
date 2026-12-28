package com.onyx.browser.ui.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.automation.AutomationActivity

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

private data class SettingsItem(
    val title: String,
    val iconRes: Int,
    val onClick: () -> Unit,
    val summary: String? = null,
    val badge: Boolean = false
)

@Composable
fun BraveSettingsScreen(
    onBackClick: () -> Unit,
    onSearchEngineClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onNewTabPageClick: () -> Unit = {},
    onAutofillClick: () -> Unit,
    onVideoOptionsClick: () -> Unit,
    onDownloadSettingsClick: () -> Unit,
    onAccessibilityClick: () -> Unit,
    onLanguagesClick: () -> Unit,
    onShieldsClick: () -> Unit,
    onUserAgentClick: () -> Unit = {},
    onSitePermissionsClick: () -> Unit = {},
    onUserScriptsClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
    onBraveItemClick: (String) -> Unit = {},
    hasUpdateBadge: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme()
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
    var query by rememberSaveable { mutableStateOf("") }

    fun soon(key: String, title: String): () -> Unit = {
        onBraveItemClick(key)
        Toast.makeText(context, "$title is coming soon", Toast.LENGTH_SHORT).show()
    }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    val sections = listOf(
        "Features" to listOf(
            SettingsItem("Account", R.drawable.brave_settings_wallet, soon("account", "Account")),
            SettingsItem("Shields & privacy", R.drawable.brave_settings_shield_done, onShieldsClick),
            SettingsItem("Brave News", R.drawable.brave_settings_news, soon("brave_news_v2", "Brave News")),
            SettingsItem("Proxy", R.drawable.brave_settings_vpn, soon("proxy", "Proxy")),
            SettingsItem("Automation", R.drawable.brave_settings_leo, { context.startActivity(Intent(context, AutomationActivity::class.java)) })
        ),
        "General" to listOf(
            SettingsItem("Search engines", R.drawable.brave_settings_search, onSearchEngineClick),
            SettingsItem("Homepage", R.drawable.brave_settings_home, soon("homepage", "Homepage"), summary = "On"),
            SettingsItem("Home screen widget", R.drawable.brave_settings_widget, soon("home_screen_widget", "Home screen widget")),
            SettingsItem("Sync", R.drawable.brave_settings_sync, soon("brave_sync_layout", "Sync")),
            SettingsItem("Privacy Report", R.drawable.brave_settings_privacy_report, soon("privacy_report", "Privacy Report"), summary = "Off"),
            SettingsItem("Notifications", R.drawable.brave_settings_notifications, soon("notifications", "Notifications")),
            SettingsItem("Site settings", R.drawable.brave_settings_tune, onSitePermissionsClick),
            SettingsItem("Downloads", R.drawable.brave_settings_download, onDownloadSettingsClick),
            SettingsItem("Brave Origin", R.drawable.brave_settings_origin, soon("brave_origin", "Brave Origin")),
            SettingsItem("Default browser", R.drawable.brave_settings_default_browser, soon("default_browser", "Default browser"))
        ),
        "Display" to listOf(
            SettingsItem("Tabs and tab groups", R.drawable.brave_settings_tabs, soon("tabs", "Tabs and tab groups")),
            SettingsItem("Media", R.drawable.brave_settings_media_player, onVideoOptionsClick),
            SettingsItem("Appearance", R.drawable.brave_settings_appearance, onAppearanceClick),
            SettingsItem("New Tab Page", R.drawable.brave_settings_new_tab, onNewTabPageClick),
            SettingsItem("Accessibility", R.drawable.brave_settings_accessibility, onAccessibilityClick),
            SettingsItem("Languages", R.drawable.brave_settings_languages, onLanguagesClick),
            SettingsItem("Autofill and passwords", R.drawable.brave_settings_autofill, onAutofillClick)
        ),
        "Support" to listOf(
            SettingsItem("Rate Brave", R.drawable.brave_settings_rate, soon("rate_brave", "Rate Brave"))
        ),
        "About" to listOf(
            SettingsItem("About Brave", R.drawable.brave_settings_info_outline, onAboutClick, badge = hasUpdateBadge)
        )
    )

    val visible = sections
        .map { (title, items) ->
            title to items.filter { it.title.contains(query.trim(), ignoreCase = true) }
        }
        .filter { it.second.isNotEmpty() }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        TopBar(palette, onBackClick, soon("help_feedback", "Help & feedback"))
        SearchField(query, { query = it }, palette)
        Spacer(Modifier.height(3.dp))

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            if (visible.isEmpty()) {
                Text(
                    "No settings found",
                    color = palette.section,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 96.dp)
                )
            }
            visible.forEach { (title, items) ->
                SectionHeader(title, palette)
                Column(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items.forEachIndexed { index, item ->
                        SettingsRow(
                            item = item,
                            palette = palette,
                            topRadius = if (index == 0) 16.dp else 4.dp,
                            bottomRadius = if (index == items.lastIndex) 16.dp else 4.dp
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun TopBar(palette: Palette, onBack: () -> Unit, onHelp: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarButton(R.drawable.brave_settings_arrow_left, "Navigate up", palette.text, onBack, 56)
        Text(
            "Settings",
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        BarButton(R.drawable.brave_settings_close, "Close settings", palette.text, onBack, 48)
        BarButton(R.drawable.brave_settings_help, "Help & feedback", palette.section, onHelp, 48)
    }
}

@Composable
private fun BarButton(icon: Int, label: String, tint: Color, onClick: () -> Unit, size: Int) {
    IconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(painterResource(icon), label, Modifier.size(24.dp), tint = tint)
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, palette: Palette) {
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 4.dp)
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.brave_settings_search),
            null,
            Modifier.size(24.dp),
            tint = palette.icon
        )
        Spacer(Modifier.width(16.dp))
        BasicTextField(
            value = query,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(color = palette.text, fontSize = 16.sp, lineHeight = 22.sp),
            cursorBrush = SolidColor(palette.icon),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("Search settings", color = palette.text, fontSize = 16.sp, lineHeight = 22.sp)
                    }
                    field()
                }
            }
        )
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
private fun SettingsRow(
    item: SettingsItem,
    palette: Palette,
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
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(shape)
            .background(palette.card)
            .clickable(onClick = item.onClick)
            .padding(horizontal = 16.dp),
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            item.summary?.let {
                Text(it, color = palette.section, fontSize = 14.sp, lineHeight = 19.sp)
            }
        }
        if (item.badge) {
            Text(
                "Update",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFB542B))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
