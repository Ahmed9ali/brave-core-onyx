package com.onyx.browser.ui.settings

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.text.Html
import android.text.format.Formatter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.update.AppUpdateManager
import com.onyx.browser.update.AppUpdatePromptHelper
import com.onyx.browser.update.UpdateCheckResult
import com.onyx.browser.update.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class AboutActivity : AppCompatActivity() {

    private var isCheckingUpdate by mutableStateOf(false)
    private var updateStatusText by mutableStateOf("")

    private var versionFullText by mutableStateOf("")
    private var versionSummaryText by mutableStateOf("")
    private var buildTypeText by mutableStateOf("")
    private var osVersionText by mutableStateOf("")
    private var osSummaryText by mutableStateOf("")
    private var buildNumberText by mutableStateOf("")
    private var deviceModelText by mutableStateOf("")
    private var abiText by mutableStateOf("")
    private var webViewVersionText by mutableStateOf("")
    private var webViewPackageText by mutableStateOf("")
    private var copyrightText by mutableStateOf("")
    private var aboutDialog by mutableStateOf<AboutDialogState?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val prefs = BrowserPreferences.getInstance(this)
        updateStatusText = getString(R.string.check_for_updates_desc)
        loadAppAndSystemInfo()

        setContent {
            val isDark = when (prefs.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            AboutScreen(
                darkTheme = isDark,
                versionFull = versionFullText,
                versionSummary = versionSummaryText,
                buildType = buildTypeText,
                packageNameText = packageName,
                osVersion = osVersionText,
                osSummary = osSummaryText,
                buildNumber = buildNumberText,
                deviceModel = deviceModelText,
                abi = abiText,
                webViewVersion = webViewVersionText,
                webViewPackage = webViewPackageText,
                copyrightSummary = copyrightText,
                updateStatus = updateStatusText,
                isCheckingUpdate = isCheckingUpdate,
                onCopy = { label, value -> copyToClipboard(label, value) },
                onCheckUpdatesClick = { performUpdateCheck(manual = true) },
                onContactDeveloperClick = { openUrl("https://t.me/abidhasansojib") },
                onReportBugClick = { openUrl("https://github.com/abidhasansojib/onyx-browser/issues") },
                onOpenUrl = { openUrl(it) },
                onClose = { finish() },
                dialogState = aboutDialog,
                onDismissDialog = { aboutDialog = null },
                onDownloadUpdate = { info ->
                    aboutDialog = null
                    AppUpdatePromptHelper.startUpdateDownload(this, info)
                }
            )
        }

        performUpdateCheck(manual = false)
    }

    override fun onResume() {
        super.onResume()
        AppUpdatePromptHelper.handleResumeInstall(this)
    }

    private fun loadAppAndSystemInfo() {
        val versionName = AppUpdateManager.getInstalledVersionName(this)
        val packageInfo = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
        } catch (_: Exception) {
            null
        }

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo?.longVersionCode ?: 1L
        } else {
            @Suppress("DEPRECATION")
            packageInfo?.versionCode?.toLong() ?: 1L
        }

        versionFullText = "$versionName (Build $versionCode)"

        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Universal"
        val buildType = if (AppUpdateManager.isPrerelease(this)) "Prerelease" else "Release"
        buildTypeText = "$buildType • $abi"
        abiText = abi

        osVersionText = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        buildNumberText = "Build/${Build.DISPLAY.ifBlank { Build.ID }}"
        deviceModelText = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        osSummaryText = "Android ${Build.VERSION.RELEASE}; $buildNumberText"

        val webViewPackage = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WebView.getCurrentWebViewPackage()
        } else {
            null
        }

        webViewVersionText = webViewPackage?.versionName ?: run {
            try {
                packageManager.getPackageInfo("com.google.android.webview", 0).versionName ?: "Unknown"
            } catch (_: Exception) {
                try {
                    packageManager.getPackageInfo("com.android.chrome", 0).versionName ?: "Unknown"
                } catch (_: Exception) {
                    "Unknown"
                }
            }
        }
        webViewPackageText = webViewPackage?.packageName ?: "Android System WebView"

        val appName = getString(R.string.about_app_name)
        versionSummaryText = if (webViewVersionText != "Unknown") {
            "$appName $versionName, Chromium $webViewVersionText"
        } else {
            "$appName $versionName (Build $versionCode)"
        }
        copyrightText = getString(R.string.about_copyright, Calendar.getInstance().get(Calendar.YEAR))
    }

    private fun performUpdateCheck(manual: Boolean) {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        updateStatusText = getString(R.string.checking_for_updates)

        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                AppUpdateManager.checkForUpdate(this@AboutActivity)
            }

            withContext(Dispatchers.Main) {
                isCheckingUpdate = false

                when (result) {
                    is UpdateCheckResult.Available -> {
                        updateStatusText = "${getString(R.string.update_available)} (${result.updateInfo.tagName})"
                        if (manual) {
                            aboutDialog = AboutDialogState.UpdateAvailable(result.updateInfo)
                        } else {
                            AppUpdatePromptHelper.showUpdateAvailableDialog(this@AboutActivity, result.updateInfo)
                        }
                    }
                    is UpdateCheckResult.UpToDate -> {
                        updateStatusText = getString(R.string.app_up_to_date)
                        if (manual) {
                            aboutDialog = AboutDialogState.UpToDate("v${result.currentVersion}")
                        }
                    }
                    is UpdateCheckResult.RateLimited -> {
                        updateStatusText = "Check limit reached"
                        if (manual) {
                            aboutDialog = AboutDialogState.RateLimited(result.message)
                        }
                    }
                    is UpdateCheckResult.Error -> {
                        updateStatusText = getString(R.string.check_for_updates_desc)
                        if (manual) {
                            Toast.makeText(this@AboutActivity, result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun copyToClipboard(label: String, text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, getString(R.string.copied_to_clipboard, label), Toast.LENGTH_SHORT).show()
    }

    private fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Could not open link: $url", Toast.LENGTH_SHORT).show()
        }
    }
}

private enum class AboutPage {
    MAIN,
    VERSION,
    OS,
    LEGAL,
    LICENSE,
    OPEN_SOURCE
}

private data class AboutPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color,
    val divider: Color
)

private sealed interface AboutDialogState {
    data class UpdateAvailable(val info: UpdateInfo) : AboutDialogState
    data class UpToDate(val currentVersion: String) : AboutDialogState
    data class RateLimited(val message: String) : AboutDialogState
}

private val AboutLightPalette = AboutPalette(
    background = Color(0xFFE8E7EF),
    card = Color(0xFFFAF8FF),
    text = Color(0xFF1A1B20),
    icon = Color(0xFF475D92),
    section = Color(0xFF44464F),
    divider = Color(0xFFDCDAE0)
)

private val AboutDarkPalette = AboutPalette(
    background = Color(0xFF2B2930),
    card = Color(0xFF3B383E),
    text = Color(0xFFE6E0E9),
    icon = Color(0xFFB4C5FF),
    section = Color(0xFFCAC4D0),
    divider = Color(0xFF49454F)
)

@Composable
private fun rememberAboutPalette(darkTheme: Boolean): AboutPalette {
    val context = LocalContext.current
    return remember(darkTheme, context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            AboutPalette(
                background = scheme.surfaceContainerHigh,
                card = scheme.surfaceBright,
                text = scheme.onSurface,
                icon = scheme.primary,
                section = scheme.onSurfaceVariant,
                divider = scheme.outlineVariant
            )
        } else if (darkTheme) {
            AboutDarkPalette
        } else {
            AboutLightPalette
        }
    }
}

@Composable
private fun ApplyAboutSystemBars(palette: AboutPalette, darkTheme: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
}

@Composable
private fun AboutScreen(
    darkTheme: Boolean,
    versionFull: String,
    versionSummary: String,
    buildType: String,
    packageNameText: String,
    osVersion: String,
    osSummary: String,
    buildNumber: String,
    deviceModel: String,
    abi: String,
    webViewVersion: String,
    webViewPackage: String,
    copyrightSummary: String,
    updateStatus: String,
    isCheckingUpdate: Boolean,
    onCopy: (String, String) -> Unit,
    onCheckUpdatesClick: () -> Unit,
    onContactDeveloperClick: () -> Unit,
    onReportBugClick: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onClose: () -> Unit,
    dialogState: AboutDialogState?,
    onDismissDialog: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit
) {
    val palette = rememberAboutPalette(darkTheme)
    ApplyAboutSystemBars(palette, darkTheme)

    val context = LocalContext.current
    val licenseText = remember(context) {
        context.resources.openRawResource(R.raw.brave_license).bufferedReader().use { it.readText() }
    }
    val openSourceText = remember(context) {
        context.resources.openRawResource(R.raw.open_source_licenses).bufferedReader().use { it.readText() }
    }

    var page by remember { mutableStateOf(AboutPage.MAIN) }
    BackHandler(enabled = page != AboutPage.MAIN) { page = AboutPage.MAIN }

    val title = when (page) {
        AboutPage.MAIN -> stringResource(R.string.about_title)
        AboutPage.VERSION -> stringResource(R.string.about_application_version)
        AboutPage.OS -> stringResource(R.string.about_operating_system)
        AboutPage.LEGAL -> stringResource(R.string.about_legal_information)
        AboutPage.LICENSE -> stringResource(R.string.about_brave_license)
        AboutPage.OPEN_SOURCE -> stringResource(R.string.about_open_source_licenses)
    }
    val handleBack: () -> Unit = {
        if (page == AboutPage.MAIN) onClose() else page = AboutPage.MAIN
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        AboutTopBar(
            palette = palette,
            title = title,
            onBack = handleBack,
            onClose = if (page == AboutPage.MAIN) onClose else null
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            when (page) {
                AboutPage.MAIN -> AboutMainContent(
                    palette = palette,
                    versionSummary = versionSummary,
                    osSummary = osSummary,
                    copyrightSummary = copyrightSummary,
                    updateStatus = updateStatus,
                    isCheckingUpdate = isCheckingUpdate,
                    onVersionClick = { page = AboutPage.VERSION },
                    onOsClick = { page = AboutPage.OS },
                    onLegalClick = { page = AboutPage.LEGAL },
                    onCheckUpdatesClick = onCheckUpdatesClick,
                    onContactDeveloperClick = onContactDeveloperClick,
                    onReportBugClick = onReportBugClick
                )
                AboutPage.VERSION -> AboutVersionContent(
                    palette = palette,
                    versionFull = versionFull,
                    packageNameText = packageNameText,
                    buildType = buildType,
                    webViewVersion = webViewVersion,
                    webViewPackage = webViewPackage,
                    onCopy = onCopy
                )
                AboutPage.OS -> AboutOsContent(
                    palette = palette,
                    osVersion = osVersion,
                    buildNumber = buildNumber,
                    deviceModel = deviceModel,
                    abi = abi,
                    onCopy = onCopy
                )
                AboutPage.LEGAL -> AboutLegalContent(
                    palette = palette,
                    onOpenSourceClick = { page = AboutPage.OPEN_SOURCE },
                    onTermsClick = { onOpenUrl("https://brave.com/terms_of_use") },
                    onPrivacyClick = { onOpenUrl("https://brave.com/privacy_android") },
                    onLicenseClick = { page = AboutPage.LICENSE }
                )
                AboutPage.LICENSE -> AboutTextContent(
                    palette = palette,
                    text = licenseText
                )
                AboutPage.OPEN_SOURCE -> AboutTextContent(
                    palette = palette,
                    text = openSourceText
                )
            }
            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }

    if (dialogState != null) {
        when (dialogState) {
            is AboutDialogState.UpdateAvailable -> AboutUpdateAvailableDialog(
                palette = palette,
                info = dialogState.info,
                currentVersion = "v${versionFull.substringBefore(" (").removePrefix("v")}",
                onDismiss = onDismissDialog,
                onDownload = { onDownloadUpdate(dialogState.info) }
            )
            is AboutDialogState.UpToDate -> AboutMessageDialog(
                palette = palette,
                iconRes = R.drawable.ic_about_refresh,
                title = stringResource(R.string.app_up_to_date),
                message = stringResource(
                    R.string.app_up_to_date_desc,
                    dialogState.currentVersion
                ),
                confirmText = stringResource(android.R.string.ok),
                onConfirm = onDismissDialog,
                onDismiss = onDismissDialog
            )
            is AboutDialogState.RateLimited -> AboutMessageDialog(
                palette = palette,
                iconRes = R.drawable.ic_about_refresh,
                title = "Update check",
                message = dialogState.message,
                confirmText = stringResource(R.string.view_on_github),
                onConfirm = {
                    onDismissDialog()
                    onOpenUrl("https://github.com/abidhasansojib/onyx-browser/releases")
                },
                dismissText = stringResource(R.string.cancel),
                onDismiss = onDismissDialog
            )
        }
    }
}

@Composable
private fun AboutMessageDialog(
    palette: AboutPalette,
    iconRes: Int,
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.card)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = palette.icon,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                title,
                color = palette.text,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                color = palette.section,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
            if (dismissText != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AboutDialogButton(
                        text = dismissText,
                        palette = palette,
                        primary = false,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    AboutDialogButton(
                        text = confirmText,
                        palette = palette,
                        primary = true,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                AboutDialogButton(
                    text = confirmText,
                    palette = palette,
                    primary = true,
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun AboutUpdateAvailableDialog(
    palette: AboutPalette,
    info: UpdateInfo,
    currentVersion: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    val context = LocalContext.current
    val assetSize = remember(info.matchingAsset.size, context) {
        if (info.matchingAsset.size > 0L) {
            Formatter.formatFileSize(context, info.matchingAsset.size)
        } else {
            ""
        }
    }
    val assetInfo = remember(info.matchingAsset.name, assetSize) {
        if (assetSize.isNotBlank()) "${info.matchingAsset.name} • $assetSize" else info.matchingAsset.name
    }
    val notes = remember(info.releaseNotes) {
        if (info.releaseNotes.isBlank()) {
            ""
        } else {
            val spanned = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Html.fromHtml(info.releaseNotes, Html.FROM_HTML_MODE_LEGACY)
            } else {
                @Suppress("DEPRECATION")
                Html.fromHtml(info.releaseNotes)
            }
            spanned.toString().trim()
        }
    }
    val displayNotes = notes.ifBlank { stringResource(R.string.no_release_notes) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.card)
                .padding(24.dp)
        ) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.background)
                    .align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_about_refresh),
                    contentDescription = null,
                    tint = palette.icon,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.update_available_title),
                color = palette.text,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            if (info.releaseTitle.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    info.releaseTitle,
                    color = palette.section,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.align(Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AboutVersionBadge(currentVersion, palette, highlighted = false)
                Text("→", color = palette.icon, fontSize = 14.sp)
                AboutVersionBadge(info.tagName, palette, highlighted = true)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                assetInfo,
                color = palette.section,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(thickness = 1.dp, color = palette.divider)
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(R.string.whats_new),
                color = palette.text,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    displayNotes,
                    color = palette.section,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AboutDialogButton(
                    text = stringResource(R.string.later),
                    palette = palette,
                    primary = false,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                AboutDialogButton(
                    text = stringResource(R.string.download_and_install),
                    palette = palette,
                    primary = true,
                    onClick = onDownload,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AboutVersionBadge(
    text: String,
    palette: AboutPalette,
    highlighted: Boolean
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.background)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text,
            color = if (highlighted) palette.icon else palette.section,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AboutDialogButton(
    text: String,
    palette: AboutPalette,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (primary) palette.icon else palette.background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (primary) Color.White else palette.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun AboutTopBar(
    palette: AboutPalette,
    title: String,
    onBack: () -> Unit,
    onClose: (() -> Unit)?
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AboutBarButton(R.drawable.brave_settings_arrow_left, "Navigate up", palette.text, onBack, 56)
        Text(
            title,
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        if (onClose != null) {
            AboutBarButton(R.drawable.brave_settings_close, "Close settings", palette.text, onClose, 48)
        } else {
            Spacer(Modifier.width(16.dp))
        }
    }
}

@Composable
private fun AboutBarButton(icon: Int, label: String, tint: Color, onClick: () -> Unit, size: Int) {
    IconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(painterResource(icon), label, Modifier.size(24.dp), tint = tint)
    }
}

@Composable
private fun AboutSectionHeader(title: String, palette: AboutPalette) {
    Text(
        title,
        color = palette.section,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp)
    )
}

@Composable
private fun AboutGroup(
    palette: AboutPalette,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card),
        content = content
    )
}

@Composable
private fun AboutDivider(palette: AboutPalette) {
    HorizontalDivider(thickness = 1.dp, color = palette.divider)
}

@Composable
private fun AboutMainContent(
    palette: AboutPalette,
    versionSummary: String,
    osSummary: String,
    copyrightSummary: String,
    updateStatus: String,
    isCheckingUpdate: Boolean,
    onVersionClick: () -> Unit,
    onOsClick: () -> Unit,
    onLegalClick: () -> Unit,
    onCheckUpdatesClick: () -> Unit,
    onContactDeveloperClick: () -> Unit,
    onReportBugClick: () -> Unit
) {
    Spacer(Modifier.height(8.dp))
    Column(Modifier.padding(horizontal = 16.dp)) {
        AboutGroup(palette) {
            AboutNavigationRow(
                title = stringResource(R.string.about_application_version),
                subtitle = versionSummary,
                iconRes = R.drawable.brave_settings_info_outline,
                palette = palette,
                onClick = onVersionClick
            )
            AboutDivider(palette)
            AboutNavigationRow(
                title = stringResource(R.string.about_operating_system),
                subtitle = osSummary,
                iconRes = R.drawable.ic_about_smartphone,
                palette = palette,
                onClick = onOsClick
            )
            AboutDivider(palette)
            AboutNavigationRow(
                title = stringResource(R.string.about_legal_information),
                subtitle = copyrightSummary,
                iconRes = R.drawable.brave_settings_shield,
                palette = palette,
                onClick = onLegalClick
            )
        }
    }

    AboutSectionHeader(stringResource(R.string.about_updates_support), palette)
    Column(Modifier.padding(horizontal = 16.dp)) {
        AboutGroup(palette) {
            AboutActionRow(
                title = stringResource(R.string.check_for_updates),
                subtitle = updateStatus,
                iconRes = R.drawable.ic_about_refresh,
                palette = palette,
                onClick = onCheckUpdatesClick,
                trailingContent = if (isCheckingUpdate) {
                    {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = palette.icon
                        )
                    }
                } else null
            )
            AboutDivider(palette)
            AboutActionRow(
                title = stringResource(R.string.about_contact_dev),
                subtitle = stringResource(R.string.about_contact_dev_desc),
                iconRes = R.drawable.ic_about_chat,
                palette = palette,
                onClick = onContactDeveloperClick,
                trailingContent = { AboutLinkIcon(palette) }
            )
            AboutDivider(palette)
            AboutActionRow(
                title = stringResource(R.string.about_report_bug),
                subtitle = stringResource(R.string.about_report_bug_desc),
                iconRes = R.drawable.ic_about_bug,
                palette = palette,
                onClick = onReportBugClick,
                trailingContent = { AboutLinkIcon(palette) }
            )
        }
    }
}

@Composable
private fun AboutVersionContent(
    palette: AboutPalette,
    versionFull: String,
    packageNameText: String,
    buildType: String,
    webViewVersion: String,
    webViewPackage: String,
    onCopy: (String, String) -> Unit
) {
    Spacer(Modifier.height(8.dp))
    Column(Modifier.padding(horizontal = 16.dp)) {
        AboutGroup(palette) {
            AboutDetailRow(
                title = stringResource(R.string.about_application_version),
                value = versionFull,
                iconRes = R.drawable.brave_settings_info_outline,
                palette = palette,
                onCopy = onCopy
            )
            AboutDivider(palette)
            AboutDetailRow(
                title = stringResource(R.string.about_package_name),
                value = packageNameText,
                iconRes = R.drawable.brave_settings_code,
                palette = palette,
                onCopy = onCopy
            )
            AboutDivider(palette)
            AboutDetailRow(
                title = stringResource(R.string.about_build_type),
                value = buildType,
                iconRes = R.drawable.brave_settings_smartphone_laptop,
                palette = palette,
                onCopy = onCopy
            )
            AboutDivider(palette)
            AboutDetailRow(
                title = stringResource(R.string.about_webview_engine),
                value = "$webViewVersion ($webViewPackage)",
                iconRes = R.drawable.ic_about_link,
                palette = palette,
                onCopy = onCopy
            )
        }
    }
}

@Composable
private fun AboutOsContent(
    palette: AboutPalette,
    osVersion: String,
    buildNumber: String,
    deviceModel: String,
    abi: String,
    onCopy: (String, String) -> Unit
) {
    Spacer(Modifier.height(8.dp))
    Column(Modifier.padding(horizontal = 16.dp)) {
        AboutGroup(palette) {
            AboutDetailRow(
                title = stringResource(R.string.about_android_version),
                value = osVersion,
                iconRes = R.drawable.ic_about_smartphone,
                palette = palette,
                onCopy = onCopy
            )
            AboutDivider(palette)
            AboutDetailRow(
                title = stringResource(R.string.about_build_number),
                value = buildNumber,
                iconRes = R.drawable.ic_about_file_text,
                palette = palette,
                onCopy = onCopy
            )
            AboutDivider(palette)
            AboutDetailRow(
                title = stringResource(R.string.about_device),
                value = deviceModel,
                iconRes = R.drawable.brave_settings_smartphone_laptop,
                palette = palette,
                onCopy = onCopy
            )
            AboutDivider(palette)
            AboutDetailRow(
                title = stringResource(R.string.about_supported_abi),
                value = abi,
                iconRes = R.drawable.brave_settings_code,
                palette = palette,
                onCopy = onCopy
            )
        }
    }
}

@Composable
private fun AboutLegalContent(
    palette: AboutPalette,
    onOpenSourceClick: () -> Unit,
    onTermsClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onLicenseClick: () -> Unit
) {
    Spacer(Modifier.height(8.dp))
    Column(Modifier.padding(horizontal = 16.dp)) {
        AboutGroup(palette) {
            AboutNavigationRow(
                title = stringResource(R.string.about_open_source_licenses),
                subtitle = null,
                iconRes = R.drawable.brave_settings_code,
                palette = palette,
                onClick = onOpenSourceClick
            )
            AboutDivider(palette)
            AboutNavigationRow(
                title = stringResource(R.string.about_terms_of_service),
                subtitle = null,
                iconRes = R.drawable.ic_about_file_text,
                palette = palette,
                onClick = onTermsClick
            )
            AboutDivider(palette)
            AboutNavigationRow(
                title = stringResource(R.string.about_privacy_policy),
                subtitle = null,
                iconRes = R.drawable.brave_settings_shield,
                palette = palette,
                onClick = onPrivacyClick
            )
            AboutDivider(palette)
            AboutNavigationRow(
                title = stringResource(R.string.about_brave_license),
                subtitle = null,
                iconRes = R.drawable.ic_about_book,
                palette = palette,
                onClick = onLicenseClick
            )
        }
    }
}

@Composable
private fun AboutTextContent(
    palette: AboutPalette,
    text: String
) {
    Text(
        text = text,
        color = palette.section,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun AboutNavigationRow(
    title: String,
    subtitle: String?,
    iconRes: Int,
    palette: AboutPalette,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = palette.icon,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = palette.section,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            painter = painterResource(R.drawable.brave_settings_arrow_left),
            contentDescription = null,
            tint = palette.section,
            modifier = Modifier
                .size(20.dp)
                .rotate(180f)
        )
    }
}

@Composable
private fun AboutActionRow(
    title: String,
    subtitle: String,
    iconRes: Int,
    palette: AboutPalette,
    onClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = palette.icon,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            Text(
                subtitle,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingContent != null) {
            Spacer(Modifier.width(12.dp))
            trailingContent()
        }
    }
}

@Composable
private fun AboutDetailRow(
    title: String,
    value: String,
    iconRes: Int,
    palette: AboutPalette,
    onCopy: (String, String) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onCopy(title, value) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = palette.icon,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            Text(
                value,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            painter = painterResource(R.drawable.ic_about_copy),
            contentDescription = stringResource(R.string.about_copy),
            tint = palette.section,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AboutLinkIcon(palette: AboutPalette) {
    Icon(
        painter = painterResource(R.drawable.ic_about_link),
        contentDescription = null,
        tint = palette.section,
        modifier = Modifier.size(20.dp)
    )
}
