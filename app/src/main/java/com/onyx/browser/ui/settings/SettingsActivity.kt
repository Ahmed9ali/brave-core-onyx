package com.onyx.browser.ui.settings

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.AccentColorManager
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.update.AppUpdateManager

class SettingsActivity : AppCompatActivity() {

    private lateinit var preferences: BrowserPreferences

    private var hasUpdateBadge by mutableStateOf(false)
    private var homepageEnabled by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        AccentColorManager.applyThemeOverlay(this)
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
                BraveSettingsScreen(
                    onBackClick = { finish() },
                    onSearchEngineClick = { SettingsNavigator.navigate(this, SettingsDestination.SEARCH_ENGINE) },
                    onAppearanceClick = { SettingsNavigator.navigate(this, SettingsDestination.APPEARANCE) },
                    onNewTabPageClick = { SettingsNavigator.navigate(this, SettingsDestination.NEW_TAB_PAGE) },
                    onHomepageClick = { SettingsNavigator.navigate(this, SettingsDestination.HOMEPAGE) },
                    onHomeScreenWidgetClick = { SettingsNavigator.navigate(this, SettingsDestination.HOME_SCREEN_WIDGET) },
                    onAutofillClick = { SettingsNavigator.navigate(this, SettingsDestination.AUTOFILL) },
                    onVideoOptionsClick = { SettingsNavigator.navigate(this, SettingsDestination.VIDEO_PLAYBACK) },
                    onDownloadSettingsClick = { SettingsNavigator.navigate(this, SettingsDestination.DOWNLOADS) },
                    onAccessibilityClick = { SettingsNavigator.navigate(this, SettingsDestination.ACCESSIBILITY) },
                    onLanguagesClick = { SettingsNavigator.navigate(this, SettingsDestination.LANGUAGES) },
                    onShieldsClick = { SettingsNavigator.navigate(this, SettingsDestination.SHIELDS) },
                    onUserAgentClick = {
                        UserAgentPickerBottomSheet().show(
                            supportFragmentManager,
                            UserAgentPickerBottomSheet.TAG
                        )
                    },
                    onSitePermissionsClick = { SettingsNavigator.navigate(this, SettingsDestination.SITE_SETTINGS) },
                    onUserScriptsClick = { SettingsNavigator.navigate(this, SettingsDestination.USER_SCRIPTS) },
                    onAboutClick = { SettingsNavigator.navigate(this, SettingsDestination.ABOUT) },
                    hasUpdateBadge = hasUpdateBadge,
                    darkTheme = isDark,
                    homepageEnabled = homepageEnabled
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadState()
    }

    private fun loadState() {
        hasUpdateBadge = AppUpdateManager.getCachedUpdate(this) != null
        homepageEnabled = preferences.isHomepageEnabled
    }
}
