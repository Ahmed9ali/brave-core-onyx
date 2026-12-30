package com.onyx.browser.ui.settings

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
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
import com.onyx.browser.media.MediaPlaybackBridge
import com.onyx.browser.media.MediaPlaybackService
import com.onyx.browser.ui.theme.OnyxTheme

private data class MediaPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val accent: Color,
    val section: Color
)

class VideoSettingsActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var pendingPipEnable: Boolean = false

    private var isBackgroundPlayEnabled by mutableStateOf(false)
    private var isPipEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        preferences = BrowserPreferences.getInstance(this)
        isBackgroundPlayEnabled = preferences.isBackgroundPlayEnabled
        updatePipSwitchState()

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                VideoSettingsScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },
                    isBackgroundPlay = isBackgroundPlayEnabled,
                    onBackgroundPlayChange = { enabled ->
                        isBackgroundPlayEnabled = enabled
                        preferences.isBackgroundPlayEnabled = enabled
                        if (!enabled) {
                            MediaPlaybackService.stopNotificationOnly(this)
                        }
                    },
                    isPip = isPipEnabled,
                    onPipChange = { enabled ->
                        if (enabled) {
                            if (!isPipPermissionAllowed()) {
                                Toast.makeText(this, "Please enable Picture-in-Picture permission", Toast.LENGTH_SHORT).show()
                                pendingPipEnable = true
                                openPipSystemSettings()
                            } else {
                                preferences.isPipEnabled = true
                                isPipEnabled = true
                            }
                        } else {
                            preferences.isPipEnabled = false
                            isPipEnabled = false
                            MediaPlaybackBridge.isVideoPlaying = false
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updatePipSwitchState()
    }

    private fun updatePipSwitchState() {
        val hasPipPerm = isPipPermissionAllowed()
        if (pendingPipEnable) {
            pendingPipEnable = false
            if (hasPipPerm) {
                preferences.isPipEnabled = true
                Toast.makeText(this, "Picture-in-Picture enabled", Toast.LENGTH_SHORT).show()
            } else {
                preferences.isPipEnabled = false
            }
        } else if (preferences.isPipEnabled && !hasPipPerm) {
            preferences.isPipEnabled = false
        }
        isPipEnabled = preferences.isPipEnabled && hasPipPerm
    }

    private fun isPipPermissionAllowed(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
        }
    }

    private fun openPipSystemSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val pipIntent = Intent(
                    "android.settings.PICTURE_IN_PICTURE_SETTINGS",
                    Uri.parse("package:$packageName")
                )
                startActivity(pipIntent)
                return
            } catch (_: Exception) {}

            try {
                val pipIntent = Intent("android.settings.PICTURE_IN_PICTURE_SETTINGS")
                startActivity(pipIntent)
                return
            } catch (_: Exception) {}
        }

        try {
            val overlayIntent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(overlayIntent)
            return
        } catch (_: Exception) {}

        try {
            val appDetailsIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            )
            startActivity(appDetailsIntent)
        } catch (_: Exception) {
            Toast.makeText(this, "Could not open system settings", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun VideoSettingsScreen(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    isBackgroundPlay: Boolean,
    onBackgroundPlayChange: (Boolean) -> Unit,
    isPip: Boolean,
    onPipChange: (Boolean) -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val palette = remember(darkTheme, scheme) {
        MediaPalette(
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
        MediaTopBar(
            palette = palette,
            onBackClick = onBackClick
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            MediaSectionHeader(title = "Playback", palette = palette)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                MediaSwitchRow(
                    title = "Background playback",
                    summary = "Continue playing media when minimizing the app or locking the screen",
                    iconRes = R.drawable.ic_headphones,
                    checked = isBackgroundPlay,
                    onCheckedChange = onBackgroundPlayChange,
                    palette = palette,
                    topRadius = 16.dp,
                    bottomRadius = 4.dp
                )
                MediaSwitchRow(
                    title = "Picture-in-Picture",
                    summary = "Automatically pop out video into a floating window when navigating home",
                    iconRes = R.drawable.ic_picture_in_picture,
                    checked = isPip,
                    onCheckedChange = onPipChange,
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
private fun MediaTopBar(
    palette: MediaPalette,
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
            text = "Media",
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
private fun MediaSectionHeader(
    title: String,
    palette: MediaPalette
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
private fun MediaSwitchRow(
    title: String,
    summary: String,
    iconRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: MediaPalette,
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
