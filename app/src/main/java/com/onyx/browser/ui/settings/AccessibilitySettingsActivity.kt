package com.onyx.browser.ui.settings

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.common.BiometricAuthHelper
import com.onyx.browser.ui.theme.OnyxTheme

private data class AccessibilityPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val accent: Color,
    val section: Color
)

class AccessibilitySettingsActivity : FragmentActivity() {

    private lateinit var preferences: BrowserPreferences

    private var isScrollToTopEnabled by mutableStateOf(false)
    private var isPullToRefreshEnabled by mutableStateOf(false)
    private var isBiometricIncognitoEnabled by mutableStateOf(false)
    private var tabAutoArchiveHours by mutableIntStateOf(BrowserPreferences.TAB_ARCHIVE_7_DAYS)
    private var showTabArchiveScreen by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        preferences = BrowserPreferences.getInstance(this)
        loadPreferencesState()

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                val palette = rememberAccessibilityPalette()

                BackHandler(enabled = showTabArchiveScreen) {
                    showTabArchiveScreen = false
                }

                if (showTabArchiveScreen) {
                    TabAutoArchiveScreen(
                        selectedHours = tabAutoArchiveHours,
                        palette = palette,
                        onBackClick = { showTabArchiveScreen = false },
                        onCloseClick = { finish() },
                        onSelect = { hours ->
                            tabAutoArchiveHours = hours
                            preferences.tabAutoArchiveHours = hours
                            com.onyx.browser.ui.browser.TabCoordinator.activeInstance?.autoArchiveIdleTabs()
                            showTabArchiveScreen = false
                        }
                    )
                } else {
                    AccessibilitySettingsScreen(
                        darkTheme = isDark,
                        palette = palette,
                        onBackClick = { finish() },
                        isScrollToTop = isScrollToTopEnabled,
                        onScrollToTopChange = { enabled ->
                            isScrollToTopEnabled = enabled
                            preferences.isScrollToTopEnabled = enabled
                        },
                        isPullToRefresh = isPullToRefreshEnabled,
                        onPullToRefreshChange = { enabled ->
                            isPullToRefreshEnabled = enabled
                            preferences.isPullToRefreshEnabled = enabled
                        },
                        isBiometric = isBiometricIncognitoEnabled,
                        onBiometricRowClick = { handleBiometricToggle() },
                        tabAutoArchiveLabel = preferences.getTabAutoArchiveDisplayLabel(),
                        onTabAutoArchiveClick = { showTabArchiveScreen = true }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadPreferencesState()
    }

    private fun loadPreferencesState() {
        isScrollToTopEnabled = preferences.isScrollToTopEnabled
        isPullToRefreshEnabled = preferences.isPullToRefreshEnabled
        isBiometricIncognitoEnabled = preferences.isBiometricIncognitoEnabled
        tabAutoArchiveHours = preferences.tabAutoArchiveHours
    }

    private fun handleBiometricToggle() {
        val currentlyEnabled = preferences.isBiometricIncognitoEnabled
        val executor = ContextCompat.getMainExecutor(this)

        if (!currentlyEnabled) {
            if (BiometricAuthHelper.canAuthenticate(this)) {
                val prompt = androidx.biometric.BiometricPrompt(
                    this,
                    executor,
                    object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            preferences.isBiometricIncognitoEnabled = true
                            isBiometricIncognitoEnabled = true
                            Toast.makeText(this@AccessibilitySettingsActivity, "Biometric Incognito Protection enabled", Toast.LENGTH_SHORT).show()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            super.onAuthenticationError(errorCode, errString)
                            isBiometricIncognitoEnabled = preferences.isBiometricIncognitoEnabled
                        }
                    }
                )
                val promptInfo = BiometricAuthHelper.createPromptInfo(
                    title = "Biometric Incognito Setup",
                    subtitle = "Confirm fingerprint or screen lock to enable"
                )
                prompt.authenticate(promptInfo)
            } else {
                Toast.makeText(this, "Please set up a screen lock or fingerprint in Android Settings first", Toast.LENGTH_LONG).show()
            }
        } else {
            val prompt = androidx.biometric.BiometricPrompt(
                this,
                executor,
                object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        preferences.isBiometricIncognitoEnabled = false
                        isBiometricIncognitoEnabled = false
                        Toast.makeText(this@AccessibilitySettingsActivity, "Biometric Incognito Protection disabled", Toast.LENGTH_SHORT).show()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        isBiometricIncognitoEnabled = preferences.isBiometricIncognitoEnabled
                    }
                }
            )
            val promptInfo = BiometricAuthHelper.createPromptInfo(
                title = "Confirm Identity",
                subtitle = "Confirm identity to disable Biometric Incognito Protection"
            )
            prompt.authenticate(promptInfo)
        }
    }
}

@Composable
private fun rememberAccessibilityPalette(): AccessibilityPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        AccessibilityPalette(
            background = scheme.surfaceContainerHigh,
            card = scheme.surfaceBright,
            text = scheme.onSurface,
            icon = scheme.onSurface,
            accent = scheme.primary,
            section = scheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AccessibilitySettingsScreen(
    darkTheme: Boolean,
    palette: AccessibilityPalette,
    onBackClick: () -> Unit,
    isScrollToTop: Boolean,
    onScrollToTopChange: (Boolean) -> Unit,
    isPullToRefresh: Boolean,
    onPullToRefreshChange: (Boolean) -> Unit,
    isBiometric: Boolean,
    onBiometricRowClick: () -> Unit,
    tabAutoArchiveLabel: String = "After 7 days",
    onTabAutoArchiveClick: () -> Unit = {}
) {
    val view = LocalView.current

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
        AccessibilityTopBar(
            title = "Accessibility",
            palette = palette,
            onBackClick = onBackClick
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(4.dp))

            AccessibilitySectionHeader(title = "Tabs & Organization", palette = palette)
            AccessibilityGroup {
                AccessibilityActionRow(
                    title = "Auto-Archive Inactive Tabs",
                    subtitle = "$tabAutoArchiveLabel • Moves idle background tabs to Archived Tabs",
                    iconRes = R.drawable.ic_history,
                    onClick = onTabAutoArchiveClick,
                    palette = palette,
                    topRadius = 16.dp,
                    bottomRadius = 16.dp
                )
            }

            AccessibilitySectionHeader(title = "Browsing Controls & Gestures", palette = palette)
            AccessibilityGroup {
                AccessibilitySwitchRow(
                    title = "Scroll to Top Button",
                    subtitle = "Quickly jump back to page top with floating indicator",
                    iconRes = R.drawable.ic_keyboard_arrow_up,
                    checked = isScrollToTop,
                    onCheckedChange = onScrollToTopChange,
                    palette = palette,
                    topRadius = 16.dp,
                    bottomRadius = 4.dp
                )
                AccessibilitySwitchRow(
                    title = "Pull to Refresh",
                    subtitle = "Swipe down from top of webpage to reload",
                    iconRes = R.drawable.ic_refresh,
                    checked = isPullToRefresh,
                    onCheckedChange = onPullToRefreshChange,
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 16.dp
                )
            }

            AccessibilitySectionHeader(title = "Privacy & Lock", palette = palette)
            AccessibilityGroup {
                AccessibilitySwitchRow(
                    title = "Biometric Incognito Protection",
                    subtitle = "Require fingerprint or screen lock to open private tabs",
                    iconRes = R.drawable.ic_lock,
                    checked = isBiometric,
                    onCheckedChange = { onBiometricRowClick() },
                    palette = palette,
                    topRadius = 16.dp,
                    bottomRadius = 16.dp
                )
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun AccessibilityTopBar(
    title: String,
    palette: AccessibilityPalette,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit = onBackClick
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
            text = title,
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        IconButton(onClick = onCloseClick, modifier = Modifier.size(48.dp)) {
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
private fun AccessibilitySectionHeader(
    title: String,
    palette: AccessibilityPalette
) {
    Spacer(modifier = Modifier.height(18.dp))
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
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun AccessibilityGroup(
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        content()
    }
}

private fun accessibilityRowShape(topRadius: Dp, bottomRadius: Dp) = RoundedCornerShape(
    topStart = topRadius,
    topEnd = topRadius,
    bottomEnd = bottomRadius,
    bottomStart = bottomRadius
)

@Composable
private fun AccessibilityActionRow(
    title: String,
    subtitle: String,
    iconRes: Int,
    onClick: () -> Unit,
    palette: AccessibilityPalette,
    topRadius: Dp,
    bottomRadius: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(accessibilityRowShape(topRadius, bottomRadius))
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
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AccessibilitySwitchRow(
    title: String,
    subtitle: String,
    iconRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: AccessibilityPalette,
    topRadius: Dp,
    bottomRadius: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(accessibilityRowShape(topRadius, bottomRadius))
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
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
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

@Composable
private fun AccessibilityRadioRow(
    title: String,
    selected: Boolean,
    palette: AccessibilityPalette,
    topRadius: Dp,
    bottomRadius: Dp,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(accessibilityRowShape(topRadius, bottomRadius))
            .background(palette.card)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = palette.accent,
                unselectedColor = palette.section
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TabAutoArchiveScreen(
    selectedHours: Int,
    palette: AccessibilityPalette,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val options = listOf(
        BrowserPreferences.TAB_ARCHIVE_NEVER to "Never (Keep all tabs active)",
        BrowserPreferences.TAB_ARCHIVE_1_DAY to "After 1 day of inactivity",
        BrowserPreferences.TAB_ARCHIVE_3_DAYS to "After 3 days of inactivity",
        BrowserPreferences.TAB_ARCHIVE_7_DAYS to "After 7 days of inactivity (Recommended)",
        BrowserPreferences.TAB_ARCHIVE_14_DAYS to "After 14 days of inactivity",
        BrowserPreferences.TAB_ARCHIVE_30_DAYS to "After 30 days of inactivity"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        AccessibilityTopBar(
            title = "Auto-Archive Tabs",
            palette = palette,
            onBackClick = onBackClick,
            onCloseClick = onCloseClick
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(4.dp))
            AccessibilitySectionHeader(title = "Archive after", palette = palette)
            AccessibilityGroup {
                options.forEachIndexed { index, (hours, label) ->
                    AccessibilityRadioRow(
                        title = label,
                        selected = selectedHours == hours,
                        palette = palette,
                        topRadius = if (index == 0) 16.dp else 4.dp,
                        bottomRadius = if (index == options.lastIndex) 16.dp else 4.dp,
                        onClick = { onSelect(hours) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Tabs not opened for this duration are automatically hibernated and moved to Archived Tabs so your tab grid stays clean.",
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}
