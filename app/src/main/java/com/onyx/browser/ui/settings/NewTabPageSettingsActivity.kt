package com.onyx.browser.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.OnyxTheme

private data class NtpPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color
)

private val NtpLightPalette = NtpPalette(
    background = Color(0xFFFEE2D8),
    card = Color(0xFFFFF8F6),
    text = Color(0xFF271812),
    icon = Color(0xFFA33E00),
    section = Color(0xFF584239)
)

private val NtpDarkPalette = NtpPalette(
    background = Color(0xFF362620),
    card = Color(0xFF47352E),
    text = Color(0xFFF9DDD2),
    icon = Color(0xFFFFB596),
    section = Color(0xFFDFC0B4)
)

private data class NtpRadioOption(
    val value: Int,
    val title: String,
    val iconRes: Int? = null
)

class NewTabPageSettingsActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var showBackgroundImages by mutableStateOf(true)
    private var showNtpAds by mutableStateOf(true)
    private var showBraveStats by mutableStateOf(true)
    private var showTopSites by mutableStateOf(true)
    private var topSitesMode by mutableIntStateOf(BrowserPreferences.NTP_TOP_SITES_FREQUENT)
    private var openingScreenMode by mutableIntStateOf(BrowserPreferences.NTP_OPENING_NEW_TAB_AFTER_INACTIVITY)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        preferences = BrowserPreferences.getInstance(this)
        loadState()

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                NewTabPageSettingsScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },
                    onLearnMoreClick = { openLearnMore() },
                    showBackgroundImages = showBackgroundImages,
                    onShowBackgroundImagesChange = { enabled ->
                        showBackgroundImages = enabled
                        preferences.isShowNtpBackgroundImages = enabled
                    },
                    showNtpAds = showNtpAds,
                    onShowNtpAdsChange = { enabled ->
                        showNtpAds = enabled
                        preferences.isShowNtpAds = enabled
                    },
                    showBraveStats = showBraveStats,
                    onShowBraveStatsChange = { enabled ->
                        showBraveStats = enabled
                        preferences.isShowBraveStatsOnNtp = enabled
                    },
                    showTopSites = showTopSites,
                    onShowTopSitesChange = { enabled ->
                        showTopSites = enabled
                        preferences.isShowShortcutsOnHome = enabled
                    },
                    topSitesMode = topSitesMode,
                    onTopSitesModeChange = { mode ->
                        topSitesMode = mode
                        preferences.ntpTopSitesDisplayMode = mode
                    },
                    openingScreenMode = openingScreenMode,
                    onOpeningScreenModeChange = { mode ->
                        openingScreenMode = mode
                        preferences.ntpOpeningScreenMode = mode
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
        showBackgroundImages = preferences.isShowNtpBackgroundImages
        showNtpAds = preferences.isShowNtpAds
        showBraveStats = preferences.isShowBraveStatsOnNtp
        showTopSites = preferences.isShowShortcutsOnHome
        topSitesMode = preferences.ntpTopSitesDisplayMode
        openingScreenMode = preferences.ntpOpeningScreenMode
    }

    private fun openLearnMore() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(NTP_ADS_LEARN_MORE_URL)))
        } catch (_: ActivityNotFoundException) {
        }
    }

    private companion object {
        const val NTP_ADS_LEARN_MORE_URL =
            "https://support.brave.com/hc/en-us/articles/35182999599501-New-Tab-Page-Ads-Reporting"
    }
}

@Composable
fun NewTabPageSettingsScreen(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    onLearnMoreClick: () -> Unit,
    showBackgroundImages: Boolean,
    onShowBackgroundImagesChange: (Boolean) -> Unit,
    showNtpAds: Boolean,
    onShowNtpAdsChange: (Boolean) -> Unit,
    showBraveStats: Boolean,
    onShowBraveStatsChange: (Boolean) -> Unit,
    showTopSites: Boolean,
    onShowTopSitesChange: (Boolean) -> Unit,
    topSitesMode: Int,
    onTopSitesModeChange: (Int) -> Unit,
    openingScreenMode: Int,
    onOpeningScreenModeChange: (Int) -> Unit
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
            NtpPalette(
                background = scheme.surfaceContainerHigh,
                card = scheme.surfaceBright,
                text = scheme.onSurface,
                icon = scheme.primary,
                section = scheme.onSurfaceVariant
            )
        } else if (darkTheme) {
            NtpDarkPalette
        } else {
            NtpLightPalette
        }
    }

    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    val topSitesOptions = listOf(
        NtpRadioOption(
            value = BrowserPreferences.NTP_TOP_SITES_FAVORITES,
            title = "Show favorites",
            iconRes = R.drawable.ic_star_border
        ),
        NtpRadioOption(
            value = BrowserPreferences.NTP_TOP_SITES_FREQUENT,
            title = "Show frequently visited sites",
            iconRes = R.drawable.ic_history
        )
    )

    val openingOptions = listOf(
        NtpRadioOption(
            value = BrowserPreferences.NTP_OPENING_LAST_OPEN_TAB,
            title = "Last open tab"
        ),
        NtpRadioOption(
            value = BrowserPreferences.NTP_OPENING_NEW_TAB_AFTER_INACTIVITY,
            title = "New tab after 12 hours of inactivity"
        ),
        NtpRadioOption(
            value = BrowserPreferences.NTP_OPENING_NEW_TAB,
            title = "New tab"
        )
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        NewTabPageTopBar(
            palette = palette,
            onBackClick = onBackClick,
            onCloseClick = onBackClick
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            NtpSectionHeader("Background Images", palette, first = true)
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                NtpSwitchRow(
                    title = "Show Background Images",
                    checked = showBackgroundImages,
                    onCheckedChange = onShowBackgroundImagesChange,
                    palette = palette,
                    topRadius = 16.dp,
                    bottomRadius = 4.dp
                )
                NtpSwitchRow(
                    title = "Show New Tab Page Ads",
                    checked = showNtpAds,
                    onCheckedChange = onShowNtpAdsChange,
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 4.dp
                )
                NtpLinkRow(
                    title = "Learn more about new tab page ads",
                    onClick = onLearnMoreClick,
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 16.dp
                )
            }

            NtpSectionHeader("Widgets", palette)
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                NtpSwitchRow(
                    title = "Show Brave Stats",
                    checked = showBraveStats,
                    onCheckedChange = onShowBraveStatsChange,
                    palette = palette,
                    topRadius = 16.dp,
                    bottomRadius = 4.dp
                )
                NtpSwitchRow(
                    title = "Show Top Sites",
                    checked = showTopSites,
                    onCheckedChange = onShowTopSitesChange,
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 4.dp
                )
                NtpRadioGroupCard(
                    options = topSitesOptions,
                    selectedValue = topSitesMode,
                    onSelect = onTopSitesModeChange,
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 16.dp
                )
            }

            NtpSectionHeader("Opening Screen", palette)
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
            ) {
                NtpRadioGroupCard(
                    options = openingOptions,
                    selectedValue = openingScreenMode,
                    onSelect = onOpeningScreenModeChange,
                    palette = palette
                )
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun NewTabPageTopBar(
    palette: NtpPalette,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NtpBarButton(
            iconRes = R.drawable.brave_settings_arrow_left,
            label = "Navigate up",
            tint = palette.text,
            onClick = onBackClick,
            size = 56
        )
        Text(
            "New Tab Page",
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        NtpBarButton(
            iconRes = R.drawable.brave_settings_close,
            label = "Close",
            tint = palette.text,
            onClick = onCloseClick,
            size = 48
        )
    }
}

@Composable
private fun NtpBarButton(
    iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    size: Int
) {
    IconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier.size(24.dp),
            tint = tint
        )
    }
}

@Composable
private fun NtpSectionHeader(
    title: String,
    palette: NtpPalette,
    first: Boolean = false
) {
    if (!first) {
        Spacer(Modifier.height(9.dp))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(35.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            title,
            color = palette.section,
            fontSize = 14.sp,
            lineHeight = 19.sp
        )
    }
    Spacer(Modifier.height(17.dp))
}

@Composable
private fun NtpSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: NtpPalette,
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
            .heightIn(min = 58.dp)
            .clip(shape)
            .background(palette.card)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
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

@Composable
private fun NtpLinkRow(
    title: String,
    onClick: () -> Unit,
    palette: NtpPalette,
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
            .heightIn(min = 54.dp)
            .clip(shape)
            .background(palette.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = palette.icon,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NtpRadioGroupCard(
    options: List<NtpRadioOption>,
    selectedValue: Int,
    onSelect: (Int) -> Unit,
    palette: NtpPalette,
    topRadius: Dp = 16.dp,
    bottomRadius: Dp = 16.dp
) {
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .padding(top = 1.dp, bottom = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { option ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onSelect(option.value) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                option.iconRes?.let { iconRes ->
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = palette.text
                    )
                    Spacer(Modifier.width(16.dp))
                }
                Text(
                    option.title,
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                RadioButton(
                    selected = selectedValue == option.value,
                    onClick = null,
                    modifier = Modifier.size(32.dp),
                    colors = RadioButtonDefaults.colors(
                        selectedColor = palette.icon,
                        unselectedColor = palette.section
                    )
                )
            }
        }
    }
}
