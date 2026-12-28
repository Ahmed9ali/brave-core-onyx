package com.onyx.browser.ui.settings

import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.OnyxTheme

private data class DownloadPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color
)

private val DownloadLightPalette = DownloadPalette(
    background = Color(0xFFFEE2D8),
    card = Color(0xFFFFF8F6),
    text = Color(0xFF271812),
    icon = Color(0xFFA33E00),
    section = Color(0xFF584239)
)

private val DownloadDarkPalette = DownloadPalette(
    background = Color(0xFF362620),
    card = Color(0xFF47352E),
    text = Color(0xFFF9DDD2),
    icon = Color(0xFFFFB596),
    section = Color(0xFFDFC0B4)
)

class DownloadSettingsActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences

    private var askWhereToSave by mutableStateOf(true)
    private var autoOpenDownloads by mutableStateOf(true)
    private var showDownloadNotifications by mutableStateOf(true)
    private var parallelDownloading by mutableStateOf(true)
    private var showLocationDialog by mutableStateOf(false)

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
                DownloadSettingsScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },
                    onLocationClick = { showLocationDialog = true },
                    showLocationDialog = showLocationDialog,
                    onLocationDialogDismiss = { showLocationDialog = false },
                    askWhereToSave = askWhereToSave,
                    onAskWhereToSaveChange = { enabled ->
                        askWhereToSave = enabled
                        preferences.isAskBeforeDownload = enabled
                    },
                    autoOpenDownloads = autoOpenDownloads,
                    onAutoOpenDownloadsChange = { enabled ->
                        autoOpenDownloads = enabled
                        preferences.isAutoOpenDownloads = enabled
                    },
                    showDownloadNotifications = showDownloadNotifications,
                    onShowDownloadNotificationsChange = { enabled ->
                        showDownloadNotifications = enabled
                        preferences.isShowDownloadProgressNotifications = enabled
                    },
                    parallelDownloading = parallelDownloading,
                    onParallelDownloadingChange = { enabled ->
                        parallelDownloading = enabled
                        preferences.isParallelDownloadingEnabled = enabled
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
        askWhereToSave = preferences.isAskBeforeDownload
        autoOpenDownloads = preferences.isAutoOpenDownloads
        showDownloadNotifications = preferences.isShowDownloadProgressNotifications
        parallelDownloading = preferences.isParallelDownloadingEnabled
    }
}

@Composable
fun DownloadSettingsScreen(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    onLocationClick: () -> Unit,
    showLocationDialog: Boolean,
    onLocationDialogDismiss: () -> Unit,
    askWhereToSave: Boolean,
    onAskWhereToSaveChange: (Boolean) -> Unit,
    autoOpenDownloads: Boolean,
    onAutoOpenDownloadsChange: (Boolean) -> Unit,
    showDownloadNotifications: Boolean,
    onShowDownloadNotificationsChange: (Boolean) -> Unit,
    parallelDownloading: Boolean,
    onParallelDownloadingChange: (Boolean) -> Unit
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
            DownloadPalette(
                background = scheme.surfaceContainerHigh,
                card = scheme.surfaceBright,
                text = scheme.onSurface,
                icon = scheme.primary,
                section = scheme.onSurfaceVariant
            )
        } else if (darkTheme) {
            DownloadDarkPalette
        } else {
            DownloadLightPalette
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

    val downloadLocationPath = remember {
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
    }
    val availableStorageText = remember {
        val availableBytes = try {
            StatFs(Environment.getExternalStorageDirectory().absolutePath).availableBytes
        } catch (_: Exception) {
            0L
        }
        Formatter.formatFileSize(context, availableBytes)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        DownloadTopBar(
            palette = palette,
            onBackClick = onBackClick
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 8.dp, end = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            DownloadLocationCard(
                locationPath = downloadLocationPath,
                onClick = onLocationClick,
                palette = palette,
                topRadius = 16.dp,
                bottomRadius = 4.dp
            )
            DownloadSwitchRow(
                title = "Ask where to save files",
                summary = if (askWhereToSave) "On" else "Off",
                checked = askWhereToSave,
                onCheckedChange = onAskWhereToSaveChange,
                palette = palette,
                topRadius = 4.dp,
                bottomRadius = 4.dp
            )
            DownloadSwitchRow(
                title = "Automatically open when possible",
                summary = if (autoOpenDownloads) "On" else "Off",
                checked = autoOpenDownloads,
                onCheckedChange = onAutoOpenDownloadsChange,
                palette = palette,
                topRadius = 4.dp,
                bottomRadius = 4.dp
            )
            DownloadSwitchRow(
                title = "Show download progress notifications",
                summary = if (showDownloadNotifications) "On" else "Off",
                checked = showDownloadNotifications,
                onCheckedChange = onShowDownloadNotificationsChange,
                palette = palette,
                topRadius = 4.dp,
                bottomRadius = 4.dp
            )
            DownloadSwitchRow(
                title = "Parallel Downloading",
                summary = "Enable parallel downloading to accelerate download speed",
                checked = parallelDownloading,
                onCheckedChange = onParallelDownloadingChange,
                palette = palette,
                topRadius = 4.dp,
                bottomRadius = 16.dp
            )
            Spacer(Modifier.navigationBarsPadding())
        }
    }

    if (showLocationDialog) {
        DownloadLocationDialog(
            availableStorageText = availableStorageText,
            palette = palette,
            onDismiss = onLocationDialogDismiss
        )
    }
}

@Composable
private fun DownloadTopBar(
    palette: DownloadPalette,
    onBackClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DownloadBarButton(
            iconRes = R.drawable.brave_settings_arrow_left,
            label = "Navigate up",
            tint = palette.text,
            onClick = onBackClick,
            size = 56
        )
        Text(
            "Downloads",
            color = palette.text,
            fontSize = 22.sp,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        DownloadBarButton(
            iconRes = R.drawable.brave_settings_close,
            label = "Close",
            tint = palette.text,
            onClick = onBackClick,
            size = 48
        )
    }
}

@Composable
private fun DownloadBarButton(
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
private fun DownloadLocationCard(
    locationPath: String,
    onClick: () -> Unit,
    palette: DownloadPalette,
    topRadius: Dp,
    bottomRadius: Dp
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
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            "Download location",
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append("Downloads")
                }
                append(" $locationPath")
            },
            color = palette.section,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun DownloadSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: DownloadPalette,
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
            .clip(shape)
            .background(palette.card)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                summary,
                color = palette.section,
                fontSize = 15.sp,
                lineHeight = 20.sp
            )
        }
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
private fun DownloadLocationDialog(
    availableStorageText: String,
    palette: DownloadPalette,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                "Download location",
                color = palette.text,
                fontSize = 22.sp,
                lineHeight = 28.sp
            )
        },
        text = {
            Column {
                Text(
                    "Downloads",
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                )
                Text(
                    "$availableStorageText available",
                    color = palette.section,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "Done",
                    color = palette.icon,
                    fontSize = 15.sp
                )
            }
        }
    )
}
