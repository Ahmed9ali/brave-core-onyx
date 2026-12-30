package com.onyx.browser.ui.settings.site

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.data.preferences.SitePermissionState
import com.onyx.browser.ui.components.AppAlertDialog
import com.onyx.browser.ui.settings.DeleteBrowsingDataActivity
import com.onyx.browser.ui.theme.OnyxTheme

private data class SitePalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val accent: Color,
    val section: Color
)

private data class SiteItem(
    val title: String,
    val subtitle: String?,
    val iconRes: Int,
    val onClick: () -> Unit
)

private enum class SiteCategory(val titleRes: Int, val iconRes: Int) {
    CAMERA(R.string.camera_settings_title, R.drawable.ic_camera),
    MICROPHONE(R.string.mic_settings_title, R.drawable.ic_mic),
    LOCATION(R.string.location_settings_title, R.drawable.ic_location),
    NOTIFICATIONS(R.string.notifications_settings_title, R.drawable.ic_bell),
    SENSORS(R.string.sensors_settings_title, R.drawable.ic_sensors),
    CLIPBOARD(R.string.clipboard_settings_title, R.drawable.ic_clipboard),
    JAVASCRIPT(R.string.javascript_settings_title, R.drawable.ic_code),
    POPUPS(R.string.popups_settings_title, R.drawable.ic_open_in_new),
    AUTOPLAY(R.string.autoplay_settings_title, R.drawable.ic_play_circle),
    IMAGES(R.string.images_settings_title, R.drawable.ic_image),
    SOUND(R.string.sound_settings_title, R.drawable.ic_volume),
    DESKTOP(R.string.desktop_site_settings_title, R.drawable.ic_desktop),
    AUTO_DOWNLOADS(R.string.auto_downloads_settings_title, R.drawable.ic_download),
    PROTECTED_CONTENT(R.string.protected_content_settings_title, R.drawable.ic_lock),
    ZOOM(R.string.zoom_settings_title, R.drawable.ic_aspect_ratio),
    MIXED_CONTENT(R.string.mixed_content_settings_title, R.drawable.ic_lock),
    GOOGLE_SIGN_IN(R.string.google_signin_settings_title, R.drawable.ic_brand_google),
    AUTO_SHRED(R.string.auto_shred_settings_title, R.drawable.ic_broom),
    WAKE_LOCK(R.string.wake_lock_settings_title, R.drawable.ic_sun),
    WEBRTC(R.string.webrtc_settings_title, R.drawable.ic_network)
}

class SiteSettingsActivity : AppCompatActivity() {

    private lateinit var prefs: BrowserPreferences

    private var allSitesCount by mutableStateOf(0)
    private var cameraStatus by mutableStateOf("Ask before accessing")
    private var micStatus by mutableStateOf("Ask before accessing")
    private var locationStatus by mutableStateOf("Ask before accessing")
    private var notificationsStatus by mutableStateOf("Ask before accessing")
    private var sensorsStatus by mutableStateOf("Allowed")
    private var clipboardStatus by mutableStateOf("Ask before accessing")
    private var javascriptStatus by mutableStateOf("Allowed")
    private var popupsStatus by mutableStateOf("Blocked (Recommended)")
    private var autoplayStatus by mutableStateOf("Allowed")
    private var imagesStatus by mutableStateOf("Allowed")
    private var soundStatus by mutableStateOf("Allowed")
    private var desktopStatus by mutableStateOf("Mobile (Default)")
    private var autoDownloadsStatus by mutableStateOf("Ask first")
    private var protectedContentStatus by mutableStateOf("Allowed")
    private var zoomStatus by mutableStateOf("Allowed")
    private var mixedContentStatus by mutableStateOf("Blocked (Recommended)")
    private var googleSignInStatus by mutableStateOf("Blocked (Recommended)")
    private var autoShredStatus by mutableStateOf("Forget configured sites on close")
    private var wakeLockStatus by mutableStateOf("Allowed")
    private var webRtcStatus by mutableStateOf("Protected (Recommended)")

    private var activeCategory by mutableStateOf<SiteCategory?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        prefs = BrowserPreferences.getInstance(this)
        loadStatuses()

        setContent {
            val isDark = when (prefs.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                val palette = rememberSitePalette()
                BackHandler(enabled = activeCategory != null) {
                    activeCategory = null
                }

                val category = activeCategory
                if (category == null) {
                    SiteSettingsScreen(
                        darkTheme = isDark,
                        palette = palette,
                        onBackClick = { finish() },
                        allSitesCount = allSitesCount,
                        onAllSitesClick = {
                            AllSitesBottomSheet { loadStatuses() }.show(supportFragmentManager, AllSitesBottomSheet.TAG)
                        },
                        onClearAllDataClick = {
                            startActivity(Intent(this@SiteSettingsActivity, DeleteBrowsingDataActivity::class.java))
                        },
                        cameraStatus = cameraStatus,
                        onCameraClick = { activeCategory = SiteCategory.CAMERA },
                        micStatus = micStatus,
                        onMicClick = { activeCategory = SiteCategory.MICROPHONE },
                        locationStatus = locationStatus,
                        onLocationClick = { activeCategory = SiteCategory.LOCATION },
                        notificationsStatus = notificationsStatus,
                        onNotificationsClick = { activeCategory = SiteCategory.NOTIFICATIONS },
                        sensorsStatus = sensorsStatus,
                        onSensorsClick = { activeCategory = SiteCategory.SENSORS },
                        clipboardStatus = clipboardStatus,
                        onClipboardClick = { activeCategory = SiteCategory.CLIPBOARD },
                        javascriptStatus = javascriptStatus,
                        onJavascriptClick = { activeCategory = SiteCategory.JAVASCRIPT },
                        popupsStatus = popupsStatus,
                        onPopupsClick = { activeCategory = SiteCategory.POPUPS },
                        autoplayStatus = autoplayStatus,
                        onAutoplayClick = { activeCategory = SiteCategory.AUTOPLAY },
                        imagesStatus = imagesStatus,
                        onImagesClick = { activeCategory = SiteCategory.IMAGES },
                        soundStatus = soundStatus,
                        onSoundClick = { activeCategory = SiteCategory.SOUND },
                        desktopStatus = desktopStatus,
                        onDesktopClick = { activeCategory = SiteCategory.DESKTOP },
                        autoDownloadsStatus = autoDownloadsStatus,
                        onAutoDownloadsClick = { activeCategory = SiteCategory.AUTO_DOWNLOADS },
                        protectedContentStatus = protectedContentStatus,
                        onProtectedContentClick = { activeCategory = SiteCategory.PROTECTED_CONTENT },
                        zoomStatus = zoomStatus,
                        onZoomClick = { activeCategory = SiteCategory.ZOOM },
                        mixedContentStatus = mixedContentStatus,
                        onMixedContentClick = { activeCategory = SiteCategory.MIXED_CONTENT },
                        googleSignInStatus = googleSignInStatus,
                        onGoogleSignInClick = { activeCategory = SiteCategory.GOOGLE_SIGN_IN },
                        autoShredStatus = autoShredStatus,
                        onAutoShredClick = { activeCategory = SiteCategory.AUTO_SHRED },
                        wakeLockStatus = wakeLockStatus,
                        onWakeLockClick = { activeCategory = SiteCategory.WAKE_LOCK },
                        webRtcStatus = webRtcStatus,
                        onWebRtcClick = { activeCategory = SiteCategory.WEBRTC }
                    )
                } else {
                    PermissionCategoryScreen(
                        category = category,
                        selectedIndex = getSelectedOptionIndex(category),
                        prefs = prefs,
                        palette = palette,
                        onBackClick = { activeCategory = null },
                        onCloseClick = { finish() },
                        onOptionSelected = {
                            handleCategoryOptionChange(category, it)
                            loadStatuses()
                        },
                        onExceptionsChanged = { loadStatuses() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadStatuses()
    }

    private fun loadStatuses() {
        allSitesCount = prefs.getAllConfiguredDomains().size
        cameraStatus = if (prefs.isCameraEnabledGlobal) "Ask before accessing" else "Blocked globally"
        micStatus = if (prefs.isMicEnabledGlobal) "Ask before accessing" else "Blocked globally"
        locationStatus = if (prefs.isLocationEnabledGlobal) "Ask before accessing" else "Blocked globally"
        notificationsStatus = if (prefs.isNotificationsEnabledGlobal) "Ask before accessing" else "Blocked globally"
        sensorsStatus = if (!prefs.isSensorsBlockedGlobal) "Allowed" else "Blocked"
        clipboardStatus = if (!prefs.isClipboardBlockedGlobal) "Ask before accessing" else "Blocked"
        javascriptStatus = if (prefs.isJavaScriptEnabledGlobal) "Allowed (Recommended)" else "Blocked globally"
        popupsStatus = if (prefs.isPopupsBlockedGlobal) "Blocked (Recommended)" else "Allowed"
        autoplayStatus = if (prefs.isAutoplayBlockedGlobal) "Blocked" else "Allowed"
        imagesStatus = if (prefs.isImagesEnabledGlobal) "Allowed" else "Blocked"
        soundStatus = if (!prefs.isSoundMutedGlobal) "Allowed" else "Blocked"
        desktopStatus = if (prefs.isDesktopMode) "Desktop" else "Mobile (Default)"
        autoDownloadsStatus = if (prefs.isAutoDownloadsBlockedGlobal) "Blocked" else "Ask first"
        protectedContentStatus = if (prefs.isProtectedContentEnabledGlobal) "Allowed" else "Blocked"
        zoomStatus = if (prefs.isZoomEnabledGlobal) "Allowed" else "Blocked"
        mixedContentStatus = if (prefs.isMixedContentBlockedGlobal) "Blocked (Recommended)" else "Allowed"
        googleSignInStatus = if (prefs.isGoogleSignInBlockedGlobal) "Blocked (Recommended)" else "Allowed"
        autoShredStatus = if (prefs.isCookieAutoclearOnCloseEnabled) "Forget all sites on close" else "Forget configured sites on close"
        wakeLockStatus = if (!prefs.isWakeLockBlockedGlobal) "Allowed" else "Blocked"
        webRtcStatus = if (prefs.isWebRtcProtectedGlobal) "Protected (Recommended)" else "Unprotected"
    }

    private fun getSelectedOptionIndex(category: SiteCategory): Int = when (category) {
        SiteCategory.CAMERA -> if (prefs.isCameraEnabledGlobal) 0 else 1
        SiteCategory.MICROPHONE -> if (prefs.isMicEnabledGlobal) 0 else 1
        SiteCategory.LOCATION -> if (prefs.isLocationEnabledGlobal) 0 else 1
        SiteCategory.NOTIFICATIONS -> if (prefs.isNotificationsEnabledGlobal) 0 else 1
        SiteCategory.SENSORS -> if (!prefs.isSensorsBlockedGlobal) 0 else 1
        SiteCategory.CLIPBOARD -> if (!prefs.isClipboardBlockedGlobal) 0 else 1
        SiteCategory.JAVASCRIPT -> if (prefs.isJavaScriptEnabledGlobal) 0 else 1
        SiteCategory.POPUPS -> if (prefs.isPopupsBlockedGlobal) 0 else 1
        SiteCategory.AUTOPLAY -> if (prefs.isAutoplayBlockedGlobal) 1 else 0
        SiteCategory.IMAGES -> if (prefs.isImagesEnabledGlobal) 0 else 1
        SiteCategory.SOUND -> if (!prefs.isSoundMutedGlobal) 0 else 1
        SiteCategory.DESKTOP -> if (prefs.isDesktopMode) 1 else 0
        SiteCategory.AUTO_DOWNLOADS -> if (prefs.isAutoDownloadsBlockedGlobal) 1 else 0
        SiteCategory.PROTECTED_CONTENT -> if (prefs.isProtectedContentEnabledGlobal) 0 else 1
        SiteCategory.ZOOM -> if (prefs.isZoomEnabledGlobal) 0 else 1
        SiteCategory.MIXED_CONTENT -> if (prefs.isMixedContentBlockedGlobal) 0 else 1
        SiteCategory.GOOGLE_SIGN_IN -> if (prefs.isGoogleSignInBlockedGlobal) 0 else 1
        SiteCategory.AUTO_SHRED -> if (prefs.isCookieAutoclearOnCloseEnabled) 0 else 1
        SiteCategory.WAKE_LOCK -> if (!prefs.isWakeLockBlockedGlobal) 0 else 1
        SiteCategory.WEBRTC -> if (prefs.isWebRtcProtectedGlobal) 0 else 1
    }

    private fun handleCategoryOptionChange(category: SiteCategory, optionIndex: Int) {
        when (category) {
            SiteCategory.CAMERA -> prefs.isCameraEnabledGlobal = (optionIndex == 0)
            SiteCategory.MICROPHONE -> prefs.isMicEnabledGlobal = (optionIndex == 0)
            SiteCategory.LOCATION -> prefs.isLocationEnabledGlobal = (optionIndex == 0)
            SiteCategory.NOTIFICATIONS -> prefs.isNotificationsEnabledGlobal = (optionIndex == 0)
            SiteCategory.SENSORS -> prefs.isSensorsBlockedGlobal = (optionIndex != 0)
            SiteCategory.CLIPBOARD -> prefs.isClipboardBlockedGlobal = (optionIndex != 0)
            SiteCategory.JAVASCRIPT -> prefs.isJavaScriptEnabledGlobal = (optionIndex == 0)
            SiteCategory.POPUPS -> prefs.isPopupsBlockedGlobal = (optionIndex == 0)
            SiteCategory.AUTOPLAY -> prefs.isAutoplayBlockedGlobal = (optionIndex == 1)
            SiteCategory.IMAGES -> prefs.isImagesEnabledGlobal = (optionIndex == 0)
            SiteCategory.SOUND -> prefs.isSoundMutedGlobal = (optionIndex != 0)
            SiteCategory.DESKTOP -> prefs.isDesktopMode = (optionIndex == 1)
            SiteCategory.AUTO_DOWNLOADS -> prefs.isAutoDownloadsBlockedGlobal = (optionIndex == 1)
            SiteCategory.PROTECTED_CONTENT -> prefs.isProtectedContentEnabledGlobal = (optionIndex == 0)
            SiteCategory.ZOOM -> prefs.isZoomEnabledGlobal = (optionIndex == 0)
            SiteCategory.MIXED_CONTENT -> prefs.isMixedContentBlockedGlobal = (optionIndex == 0)
            SiteCategory.GOOGLE_SIGN_IN -> prefs.isGoogleSignInBlockedGlobal = (optionIndex == 0)
            SiteCategory.AUTO_SHRED -> prefs.isCookieAutoclearOnCloseEnabled = (optionIndex == 0)
            SiteCategory.WAKE_LOCK -> prefs.isWakeLockBlockedGlobal = (optionIndex != 0)
            SiteCategory.WEBRTC -> prefs.isWebRtcProtectedGlobal = (optionIndex == 0)
        }
    }
}

@Composable
private fun rememberSitePalette(): SitePalette {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        SitePalette(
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
private fun SiteTopBar(
    title: String,
    palette: SitePalette,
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
private fun SiteSectionHeader(title: String, palette: SitePalette) {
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
private fun SiteGroup(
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

private fun siteRowShape(topRadius: Dp, bottomRadius: Dp) = RoundedCornerShape(
    topStart = topRadius,
    topEnd = topRadius,
    bottomEnd = bottomRadius,
    bottomStart = bottomRadius
)

@Composable
private fun SitePreferenceRow(
    item: SiteItem,
    palette: SitePalette,
    topRadius: Dp,
    bottomRadius: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(siteRowShape(topRadius, bottomRadius))
            .background(palette.card)
            .clickable(onClick = item.onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(item.iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = palette.icon
        )
        Spacer(modifier = Modifier.width(32.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = item.title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!item.subtitle.isNullOrEmpty()) {
                Text(
                    text = item.subtitle,
                    color = palette.section,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SiteSettingsScreen(
    darkTheme: Boolean,
    palette: SitePalette,
    onBackClick: () -> Unit,
    allSitesCount: Int,
    onAllSitesClick: () -> Unit,
    onClearAllDataClick: () -> Unit,
    cameraStatus: String,
    onCameraClick: () -> Unit,
    micStatus: String,
    onMicClick: () -> Unit,
    locationStatus: String,
    onLocationClick: () -> Unit,
    notificationsStatus: String,
    onNotificationsClick: () -> Unit,
    sensorsStatus: String,
    onSensorsClick: () -> Unit,
    clipboardStatus: String,
    onClipboardClick: () -> Unit,
    javascriptStatus: String,
    onJavascriptClick: () -> Unit,
    popupsStatus: String,
    onPopupsClick: () -> Unit,
    autoplayStatus: String,
    onAutoplayClick: () -> Unit,
    imagesStatus: String,
    onImagesClick: () -> Unit,
    soundStatus: String,
    onSoundClick: () -> Unit,
    desktopStatus: String,
    onDesktopClick: () -> Unit,
    autoDownloadsStatus: String,
    onAutoDownloadsClick: () -> Unit,
    protectedContentStatus: String,
    onProtectedContentClick: () -> Unit,
    zoomStatus: String,
    onZoomClick: () -> Unit,
    mixedContentStatus: String,
    onMixedContentClick: () -> Unit,
    googleSignInStatus: String,
    onGoogleSignInClick: () -> Unit,
    autoShredStatus: String,
    onAutoShredClick: () -> Unit,
    wakeLockStatus: String,
    onWakeLockClick: () -> Unit,
    webRtcStatus: String,
    onWebRtcClick: () -> Unit
) {
    val view = LocalView.current
    val allSitesSubtitle = if (allSitesCount == 0) {
        "Manage permissions and data across all sites"
    } else if (allSitesCount == 1) {
        "1 site with custom permissions"
    } else {
        "$allSitesCount sites with custom permissions"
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
        "General" to listOf(
            SiteItem(
                title = stringResource(R.string.all_sites_title),
                subtitle = allSitesSubtitle,
                iconRes = R.drawable.ic_web,
                onClick = onAllSitesClick
            ),
            SiteItem(
                title = "Clear cookies & site data",
                subtitle = "Wipe all stored cookies, local storage, and exceptions",
                iconRes = R.drawable.ic_delete,
                onClick = onClearAllDataClick
            )
        ),
        "Device permissions" to listOf(
            SiteItem(stringResource(R.string.camera_settings_title), cameraStatus, R.drawable.ic_camera, onCameraClick),
            SiteItem(stringResource(R.string.mic_settings_title), micStatus, R.drawable.ic_mic, onMicClick),
            SiteItem(stringResource(R.string.location_settings_title), locationStatus, R.drawable.ic_location, onLocationClick),
            SiteItem(stringResource(R.string.notifications_settings_title), notificationsStatus, R.drawable.ic_bell, onNotificationsClick),
            SiteItem(stringResource(R.string.sensors_settings_title), sensorsStatus, R.drawable.ic_sensors, onSensorsClick),
            SiteItem(stringResource(R.string.clipboard_settings_title), clipboardStatus, R.drawable.ic_clipboard, onClipboardClick),
            SiteItem(stringResource(R.string.wake_lock_settings_title), wakeLockStatus, R.drawable.ic_sun, onWakeLockClick)
        ),
        "Content" to listOf(
            SiteItem(stringResource(R.string.javascript_settings_title), javascriptStatus, R.drawable.ic_code, onJavascriptClick),
            SiteItem(stringResource(R.string.popups_settings_title), popupsStatus, R.drawable.ic_open_in_new, onPopupsClick),
            SiteItem(stringResource(R.string.autoplay_settings_title), autoplayStatus, R.drawable.ic_play_circle, onAutoplayClick),
            SiteItem(stringResource(R.string.images_settings_title), imagesStatus, R.drawable.ic_image, onImagesClick),
            SiteItem(stringResource(R.string.sound_settings_title), soundStatus, R.drawable.ic_volume, onSoundClick),
            SiteItem(stringResource(R.string.zoom_settings_title), zoomStatus, R.drawable.ic_aspect_ratio, onZoomClick),
            SiteItem(stringResource(R.string.mixed_content_settings_title), mixedContentStatus, R.drawable.ic_lock, onMixedContentClick),
            SiteItem(stringResource(R.string.auto_downloads_settings_title), autoDownloadsStatus, R.drawable.ic_download, onAutoDownloadsClick),
            SiteItem(stringResource(R.string.protected_content_settings_title), protectedContentStatus, R.drawable.ic_lock, onProtectedContentClick),
            SiteItem(
                stringResource(R.string.google_signin_settings_title),
                googleSignInStatus,
                R.drawable.ic_brand_google,
                onGoogleSignInClick
            )
        ),
        "Browsing" to listOf(
            SiteItem(stringResource(R.string.desktop_site_settings_title), desktopStatus, R.drawable.ic_desktop, onDesktopClick),
            SiteItem(stringResource(R.string.auto_shred_settings_title), autoShredStatus, R.drawable.ic_broom, onAutoShredClick),
            SiteItem(stringResource(R.string.webrtc_settings_title), webRtcStatus, R.drawable.ic_network, onWebRtcClick)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        SiteTopBar(
            title = stringResource(R.string.site_settings_title),
            palette = palette,
            onBackClick = onBackClick
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            sections.forEach { (title, items) ->
                SiteSectionHeader(title = title, palette = palette)
                SiteGroup {
                    items.forEachIndexed { index, item ->
                        SitePreferenceRow(
                            item = item,
                            palette = palette,
                            topRadius = if (index == 0) 16.dp else 4.dp,
                            bottomRadius = if (index == items.lastIndex) 16.dp else 4.dp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

private fun optionsForCategory(category: SiteCategory): List<String> = when (category) {
    SiteCategory.CAMERA,
    SiteCategory.MICROPHONE,
    SiteCategory.LOCATION,
    SiteCategory.NOTIFICATIONS,
    SiteCategory.CLIPBOARD -> listOf("Ask first (Recommended)", "Blocked globally")

    SiteCategory.SENSORS,
    SiteCategory.IMAGES,
    SiteCategory.SOUND,
    SiteCategory.JAVASCRIPT,
    SiteCategory.ZOOM,
    SiteCategory.WAKE_LOCK -> listOf("Allowed (Recommended)", "Blocked globally")

    SiteCategory.POPUPS,
    SiteCategory.MIXED_CONTENT,
    SiteCategory.GOOGLE_SIGN_IN -> listOf("Blocked (Recommended)", "Allowed")

    SiteCategory.AUTOPLAY -> listOf("Allow video autoplay", "Block autoplay")
    SiteCategory.DESKTOP -> listOf("Mobile layout (Default)", "Desktop mode (Request desktop site)")
    SiteCategory.AUTO_DOWNLOADS -> listOf("Ask first (Recommended)", "Blocked")
    SiteCategory.PROTECTED_CONTENT -> listOf("Allowed (Play protected DRM content)", "Blocked")
    SiteCategory.AUTO_SHRED -> listOf("Forget all sites on close", "Forget configured sites on close")
    SiteCategory.WEBRTC -> listOf("Protect local IP (Recommended)", "Allow local IP (unprotected)")
}

@Composable
private fun SiteRadioRow(
    title: String,
    selected: Boolean,
    palette: SitePalette,
    topRadius: Dp,
    bottomRadius: Dp,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(siteRowShape(topRadius, bottomRadius))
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
private fun SiteExceptionRow(
    domain: String,
    subtitle: String,
    palette: SitePalette,
    topRadius: Dp,
    bottomRadius: Dp,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(siteRowShape(topRadius, bottomRadius))
            .background(palette.card)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = domain,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = "Remove exception",
                modifier = Modifier.size(24.dp),
                tint = palette.icon
            )
        }
    }
}

@Composable
private fun PermissionCategoryScreen(
    category: SiteCategory,
    selectedIndex: Int,
    prefs: BrowserPreferences,
    palette: SitePalette,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit,
    onOptionSelected: (Int) -> Unit,
    onExceptionsChanged: () -> Unit
) {
    var currentSelectedIndex by remember(category, selectedIndex) { mutableIntStateOf(selectedIndex) }
    val options = optionsForCategory(category)
    val scrollState = rememberScrollState()

    var desktopExceptions by remember(category) { mutableStateOf(prefs.desktopDomains) }
    var mobileExceptions by remember(category) { mutableStateOf(prefs.mobileDomains) }
    var showAddExceptionDialog by remember(category) { mutableStateOf(false) }
    var newDomainInput by remember(category) { mutableStateOf("") }
    var newDomainModeDesktop by remember(category) { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        SiteTopBar(
            title = stringResource(category.titleRes),
            palette = palette,
            onBackClick = onBackClick,
            onCloseClick = onCloseClick
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
        ) {
            SiteSectionHeader(title = "Default behavior", palette = palette)
            SiteGroup {
                options.forEachIndexed { index, option ->
                    SiteRadioRow(
                        title = option,
                        selected = index == currentSelectedIndex,
                        palette = palette,
                        topRadius = if (index == 0) 16.dp else 4.dp,
                        bottomRadius = if (index == options.lastIndex) 16.dp else 4.dp,
                        onClick = {
                            currentSelectedIndex = index
                            onOptionSelected(index)
                        }
                    )
                }
            }

            if (category == SiteCategory.DESKTOP) {
                SiteSectionHeader(title = "Site exceptions", palette = palette)
                SiteGroup {
                    SitePreferenceRow(
                        item = SiteItem(
                            title = "Add site exception",
                            subtitle = "Choose desktop or mobile for a specific site",
                            iconRes = R.drawable.ic_add,
                            onClick = { showAddExceptionDialog = true }
                        ),
                        palette = palette,
                        topRadius = 16.dp,
                        bottomRadius = 16.dp
                    )
                }

                if (desktopExceptions.isNotEmpty()) {
                    SiteSectionHeader(title = "Always desktop", palette = palette)
                    val domains = desktopExceptions.sorted()
                    SiteGroup {
                        domains.forEachIndexed { index, domain ->
                            SiteExceptionRow(
                                domain = domain,
                                subtitle = "Desktop mode forced",
                                palette = palette,
                                topRadius = if (index == 0) 16.dp else 4.dp,
                                bottomRadius = if (index == domains.lastIndex) 16.dp else 4.dp,
                                onRemove = {
                                    prefs.setSiteDesktopModeState(domain, SitePermissionState.ASK)
                                    desktopExceptions = prefs.desktopDomains
                                    mobileExceptions = prefs.mobileDomains
                                    onExceptionsChanged()
                                }
                            )
                        }
                    }
                }

                if (mobileExceptions.isNotEmpty()) {
                    SiteSectionHeader(title = "Always mobile", palette = palette)
                    val domains = mobileExceptions.sorted()
                    SiteGroup {
                        domains.forEachIndexed { index, domain ->
                            SiteExceptionRow(
                                domain = domain,
                                subtitle = "Mobile layout forced",
                                palette = palette,
                                topRadius = if (index == 0) 16.dp else 4.dp,
                                bottomRadius = if (index == domains.lastIndex) 16.dp else 4.dp,
                                onRemove = {
                                    prefs.setSiteDesktopModeState(domain, SitePermissionState.ASK)
                                    desktopExceptions = prefs.desktopDomains
                                    mobileExceptions = prefs.mobileDomains
                                    onExceptionsChanged()
                                }
                            )
                        }
                    }
                }

                if (desktopExceptions.isEmpty() && mobileExceptions.isEmpty()) {
                    Text(
                        text = "No site exceptions configured",
                        color = palette.section,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }

    if (showAddExceptionDialog) {
        AppAlertDialog(
            title = "Add desktop exception",
            confirmButtonText = "Add",
            onConfirm = {
                val clean = prefs.cleanDomain(newDomainInput.trim())
                if (clean.isNotBlank()) {
                    val state = if (newDomainModeDesktop) SitePermissionState.ALLOWED else SitePermissionState.BLOCKED
                    prefs.setSiteDesktopModeState(clean, state)
                    desktopExceptions = prefs.desktopDomains
                    mobileExceptions = prefs.mobileDomains
                    onExceptionsChanged()
                }
                showAddExceptionDialog = false
                newDomainInput = ""
            },
            onDismissRequest = {
                showAddExceptionDialog = false
                newDomainInput = ""
            },
            text = {
                Column {
                    Text(
                        text = "Enter a website domain to override the global desktop site setting:",
                        color = palette.section,
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newDomainInput,
                        onValueChange = { newDomainInput = it },
                        placeholder = { Text("example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { newDomainModeDesktop = true }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = newDomainModeDesktop,
                            onClick = { newDomainModeDesktop = true }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Always desktop",
                            color = palette.text,
                            fontSize = 16.sp
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { newDomainModeDesktop = false }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = !newDomainModeDesktop,
                            onClick = { newDomainModeDesktop = false }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Always mobile",
                            color = palette.text,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        )
    }
}
