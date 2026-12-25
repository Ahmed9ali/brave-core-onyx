package com.onyx.browser.ui.settings

import android.app.Activity
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R

private data class BraveSettingsPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color
)

private val LightBraveSettingsPalette = BraveSettingsPalette(
    background = Color(0xFFEBE7E9),
    card = Color(0xFFFDF8FA),
    text = Color(0xFF1C1B1D),
    icon = Color(0xFF605C6C),
    section = Color(0xFF5E5C5D)
)

private val DarkBraveSettingsPalette = BraveSettingsPalette(
    background = Color(0xFF1C1B1D),
    card = Color(0xFF2C2C30),
    text = Color(0xFFF2EFF1),
    icon = Color(0xFFC8C4CE),
    section = Color(0xFFB8B4BC)
)

private data class BraveSettingsItem(
    val title: String,
    val iconRes: Int,
    val onClick: () -> Unit,
    val subtitle: String? = null,
    val badge: Boolean = false
)

private data class BraveSettingsSection(
    val title: String,
    val items: List<BraveSettingsItem>
)

@Composable
fun BraveSettingsScreen(
    onBackClick: () -> Unit,
    onSearchEngineClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onAutofillClick: () -> Unit,
    onVideoOptionsClick: () -> Unit,
    onDownloadSettingsClick: () -> Unit,
    onAccessibilityClick: () -> Unit,
    onShieldsClick: () -> Unit,
    onUserAgentClick: () -> Unit,
    onSitePermissionsClick: () -> Unit,
    onUserScriptsClick: () -> Unit,
    onAboutClick: () -> Unit,
    onBraveItemClick: (String) -> Unit = {},
    hasUpdateBadge: Boolean,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val palette = if (darkTheme) DarkBraveSettingsPalette else LightBraveSettingsPalette
    val context = LocalContext.current
    val view = LocalView.current
    val scrollState = rememberScrollState()
    var searchQuery by rememberSaveable { mutableStateOf("") }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    // Order per BraveMainPreferencesBase.rearrangePreferenceOrders().
    // Keys in comments are the exact Brave preference keys.
    val sections = listOf(
        BraveSettingsSection(
            title = "Features",
            items = listOf(
                BraveSettingsItem(
                    title = "Brave Shields & privacy",   // brave_shields_and_privacy
                    iconRes = R.drawable.brave_settings_shield_done,
                    onClick = onShieldsClick
                ),
                BraveSettingsItem(
                    title = "Brave News",                // brave_news_v2
                    iconRes = R.drawable.brave_settings_media,
                    onClick = { onBraveItemClick("brave_news_v2") }
                ),
                BraveSettingsItem(
                    title = "Brave Wallet",              // brave_wallet
                    iconRes = R.drawable.brave_settings_autofill,
                    onClick = { onBraveItemClick("brave_wallet") }
                ),
                BraveSettingsItem(
                    title = "Brave Firewall + VPN",      // brave_vpn
                    iconRes = R.drawable.brave_settings_shield,
                    onClick = { onBraveItemClick("brave_vpn") }
                ),
                BraveSettingsItem(
                    title = "Leo AI",                    // brave_leo
                    iconRes = R.drawable.brave_settings_code,
                    onClick = { onBraveItemClick("brave_leo") }
                )
            )
        ),
        BraveSettingsSection(
            title = "General",
            items = listOf(
                BraveSettingsItem(
                    title = "Search engines",            // brave_search_engines
                    iconRes = R.drawable.brave_settings_search,
                    onClick = onSearchEngineClick
                ),
                BraveSettingsItem(
                    title = "Homepage",                  // PREF_HOMEPAGE
                    subtitle = "On",
                    iconRes = R.drawable.brave_settings_site_settings,
                    onClick = { onBraveItemClick("homepage") }
                ),
                BraveSettingsItem(
                    title = "Home screen widget",        // home_screen_widget
                    iconRes = R.drawable.brave_settings_appearance,
                    onClick = { onBraveItemClick("home_screen_widget") }
                ),
                BraveSettingsItem(
                    title = "Sync",                      // brave_sync_layout
                    iconRes = R.drawable.brave_settings_site_settings,
                    onClick = { onBraveItemClick("brave_sync_layout") }
                ),
                BraveSettingsItem(
                    title = "Brave Stats",               // brave_stats
                    iconRes = R.drawable.brave_settings_info,
                    onClick = { onBraveItemClick("brave_stats") }
                ),
                BraveSettingsItem(
                    title = "Notifications",             // notifications
                    iconRes = R.drawable.brave_settings_info,
                    onClick = { onBraveItemClick("notifications") }
                ),
                BraveSettingsItem(
                    title = "Site settings",             // content_settings
                    iconRes = R.drawable.brave_settings_site_settings,
                    onClick = onSitePermissionsClick
                ),
                BraveSettingsItem(
                    title = "Extensions",                // brave_extensions
                    iconRes = R.drawable.brave_settings_code,
                    onClick = { onBraveItemClick("brave_extensions") }
                ),
                BraveSettingsItem(
                    title = "Downloads",                 // brave_downloads
                    iconRes = R.drawable.brave_settings_download,
                    onClick = onDownloadSettingsClick
                ),
                BraveSettingsItem(
                    title = "Browser lock",              // brave_browser_lock
                    iconRes = R.drawable.brave_settings_shield_done,
                    onClick = { onBraveItemClick("brave_browser_lock") }
                ),
                BraveSettingsItem(
                    title = "Closing all tabs closes Brave", // closing_all_tabs_closes_brave
                    iconRes = R.drawable.brave_settings_close,
                    onClick = { onBraveItemClick("closing_all_tabs_closes_brave") }
                ),
                BraveSettingsItem(
                    title = "Brave Origin",              // brave_origin
                    iconRes = R.drawable.brave_settings_info,
                    onClick = { onBraveItemClick("brave_origin") }
                ),
                BraveSettingsItem(
                    title = "Set as default browser",    // PREF_DEFAULT_BROWSER
                    iconRes = R.drawable.brave_settings_site_settings,
                    onClick = { onBraveItemClick("default_browser") }
                )
            )
        ),
        BraveSettingsSection(
            title = "Display",
            items = listOf(
                BraveSettingsItem(
                    title = "Tabs",                      // tabs
                    iconRes = R.drawable.brave_settings_appearance,
                    onClick = { onBraveItemClick("tabs") }
                ),
                BraveSettingsItem(
                    title = "Media",                     // media
                    iconRes = R.drawable.brave_settings_media,
                    onClick = onVideoOptionsClick
                ),
                BraveSettingsItem(
                    title = "Appearance",                // brave_appearance
                    iconRes = R.drawable.brave_settings_appearance,
                    onClick = onAppearanceClick
                ),
                BraveSettingsItem(
                    title = "Change app icon",           // app_icon
                    iconRes = R.drawable.brave_settings_appearance,
                    onClick = { onBraveItemClick("app_icon") }
                ),
                BraveSettingsItem(
                    title = "New Tab Page",              // background_images
                    iconRes = R.drawable.brave_settings_appearance,
                    onClick = { onBraveItemClick("background_images") }
                ),
                BraveSettingsItem(
                    title = "Accessibility",             // accessibility
                    iconRes = R.drawable.brave_settings_accessibility,
                    onClick = onAccessibilityClick
                ),
                BraveSettingsItem(
                    title = "Languages",                 // brave_languages
                    iconRes = R.drawable.brave_settings_search,
                    onClick = { onBraveItemClick("brave_languages") }
                )
            )
        ),
        BraveSettingsSection(
            title = "Passwords and autofill",
            items = listOf(
                BraveSettingsItem(
                    title = "Autofill and passwords",    // autofill_and_passwords
                    iconRes = R.drawable.brave_settings_autofill,
                    onClick = onAutofillClick
                ),
                BraveSettingsItem(
                    title = "Email aliases",             // email_aliases
                    iconRes = R.drawable.brave_settings_code,
                    onClick = { onBraveItemClick("email_aliases") }
                )
            )
        ),
        BraveSettingsSection(
            title = "Support",
            items = listOf(
                BraveSettingsItem(
                    title = "Rate Brave",                // rate_brave
                    iconRes = R.drawable.brave_settings_info,
                    onClick = { onBraveItemClick("rate_brave") }
                )
            )
        ),
        BraveSettingsSection(
            title = "About",
            items = listOf(
                BraveSettingsItem(
                    title = "About Brave",               // about_chrome
                    iconRes = R.drawable.brave_settings_info,
                    onClick = onAboutClick,
                    badge = hasUpdateBadge
                )
            )
        )
    )

    val normalizedQuery = searchQuery.trim()
    val visibleSections = if (normalizedQuery.isEmpty()) {
        sections
    } else {
        sections.mapNotNull { section ->
            val matches = section.items.filter { item ->
                item.title.contains(normalizedQuery, ignoreCase = true)
            }
            if (matches.isEmpty()) null else section.copy(items = matches)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                BraveSettingsTopBar(
                    palette = palette,
                    onBackClick = onBackClick,
                    onCloseClick = onBackClick,
                    onHelpClick = {
                        Toast.makeText(context, "Help & feedback is coming soon", Toast.LENGTH_SHORT).show()
                    }
                )
                BraveSettingsSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    palette = palette,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
            ) {
                if (visibleSections.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No settings found",
                            color = palette.section,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    visibleSections.forEach { section ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(35.dp)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = section.title,
                                color = palette.section,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            section.items.forEach { item ->
                                BraveSettingsRow(
                                    item = item,
                                    palette = palette
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                Spacer(modifier = Modifier.navigationBarsPadding())
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun BraveSettingsRow(
    item: BraveSettingsItem,
    palette: BraveSettingsPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (item.subtitle != null) 72.dp else 64.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(palette.card)
            .clickable(onClick = item.onClick)
            .padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = item.iconRes),
            contentDescription = null,
            tint = palette.icon,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(32.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = palette.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.subtitle != null) {
                Text(
                    text = item.subtitle,
                    color = palette.section,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (item.badge) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFB542B))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Update",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BraveSettingsTopBar(
    palette: BraveSettingsPalette,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit,
    onHelpClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(56.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.brave_settings_arrow_left),
                contentDescription = "Navigate up",
                tint = palette.text,
                modifier = Modifier.size(24.dp)
            )
        }

        Text(
            text = "Settings",
            color = palette.text,
            fontSize = 22.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 60.dp)
        )

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.brave_settings_close),
                    contentDescription = "Settings exit",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(
                onClick = onHelpClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.brave_settings_help),
                    contentDescription = "Help & feedback",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun BraveSettingsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    palette: BraveSettingsPalette,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card)
            .padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.brave_settings_search),
            contentDescription = "Search settings",
            tint = palette.icon,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(
                color = palette.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
            ),
            cursorBrush = SolidColor(palette.icon),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search settings",
                            color = palette.section,
                            fontSize = 16.sp
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}
