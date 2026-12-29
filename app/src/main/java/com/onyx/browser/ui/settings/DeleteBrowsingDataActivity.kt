package com.onyx.browser.ui.settings

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.text.format.Formatter
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.automation.AutomationScriptRepository
import com.onyx.browser.automation.VaultRepository
import com.onyx.browser.autofill.AutofillVault
import com.onyx.browser.data.filter.FilterListManager
import com.onyx.browser.data.local.AppDatabase
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.browser.TabCoordinator
import com.onyx.browser.ui.theme.AccentColorManager
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.ui.theme.nalaColorInt
import com.onyx.browser.web.LocalFileLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DeleteBrowsingDataActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val prefs = BrowserPreferences.getInstance(this)

        setContent {
            val isDark = when (prefs.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }
            val accentColor = remember(prefs.accentColorHex, prefs.accentColorPreset) {
                Color(AccentColorManager.getAccentColor(prefs))
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false, accentColor = accentColor) {
                DeleteBrowsingDataScreen(
                    darkTheme = isDark,
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeleteBrowsingDataScreen(darkTheme: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val pageBg = Color(nalaColorInt(context, R.color.clear_data_page_bg, darkTheme))
    val cardBg = Color(nalaColorInt(context, R.color.clear_data_card_bg, darkTheme))
    val prefs = remember { BrowserPreferences.getInstance(appContext) }
    val scope = rememberCoroutineScope()

    val timeRanges = listOf(
        stringResource(R.string.time_range_last_15_mins),
        stringResource(R.string.time_range_last_hour),
        stringResource(R.string.time_range_last_24_hours),
        stringResource(R.string.time_range_last_7_days),
        stringResource(R.string.time_range_last_4_weeks),
        stringResource(R.string.time_range_all_time)
    )

    var selectedTimeRangeIndex by remember { mutableIntStateOf(prefs.clearDataTimeRangeIndex) }
    var timeRangeDropdownExpanded by remember { mutableStateOf(false) }

    var clearHistory by remember { mutableStateOf(prefs.clearDataHistory) }
    var clearCookies by remember { mutableStateOf(prefs.clearDataCookies) }
    var clearCache by remember { mutableStateOf(prefs.clearDataCache) }
    var clearTabs by remember { mutableStateOf(prefs.clearDataTabs) }
    var clearPasswords by remember { mutableStateOf(prefs.clearDataPasswords) }
    var clearAutofill by remember { mutableStateOf(prefs.clearDataAutofill) }
    var clearSiteSettings by remember { mutableStateOf(prefs.clearDataSiteSettings) }
    var clearAutomation by remember { mutableStateOf(prefs.clearDataAutomation) }

    var showHelp by remember { mutableStateOf(false) }
    var isClearing by remember { mutableStateOf(false) }

    var historySubtitle by remember { mutableStateOf(context.getString(R.string.clear_data_none)) }
    var cacheSizeBytes by remember { mutableLongStateOf(0L) }

    val configuredSites = remember { prefs.getAllConfiguredDomains().size }
    val siteSettingsSubtitle = if (configuredSites == 0) {
        stringResource(R.string.clear_data_none)
    } else {
        if (configuredSites == 1) "1 site" else "$configuredSites sites"
    }
    val cookiesDesc = stringResource(R.string.clear_data_cookies_desc)
    val cookiesSubtitle = (if (configuredSites > 0) {
        if (configuredSites == 1) "From 1 site. " else "From $configuredSites sites. "
    } else "") + cookiesDesc + "."

    val tabManager = TabCoordinator.activeInstance
    val allTabs = (tabManager?.normalTabs?.value.orEmpty() +
        tabManager?.archivedTabs?.value.orEmpty() +
        tabManager?.incognitoTabs?.value.orEmpty())
    val tabCutoff = getCutoffTime(selectedTimeRangeIndex)
    val matchingTabs = if (tabCutoff == 0L) allTabs else allTabs.filter { it.createdAt >= tabCutoff }
    val tabsSubtitle = when (matchingTabs.size) {
        0 -> stringResource(R.string.clear_data_none)
        1 -> "1 tab on this device"
        else -> "${matchingTabs.size} tabs on this device"
    }
    val cacheSlowDesc = stringResource(R.string.clear_data_cache_slow)
    val cacheSubtitle = if (cacheSizeBytes > 0L) {
        Formatter.formatFileSize(context, cacheSizeBytes) + ". " + cacheSlowDesc
    } else {
        cacheSlowDesc
    }

    LaunchedEffect(selectedTimeRangeIndex) {
        val cutoff = getCutoffTime(selectedTimeRangeIndex)
        val subtitle = withContext(Dispatchers.IO) {
            try {
                val items = AppDatabase.getInstance(appContext).historyDao().getHistorySince(cutoff)
                val hosts = items.mapNotNull { item ->
                    try {
                        Uri.parse(item.url).host?.removePrefix("www.")?.takeIf { it.isNotBlank() }
                    } catch (_: Exception) {
                        null
                    }
                }.distinct()
                when {
                    hosts.isEmpty() -> context.getString(R.string.clear_data_none)
                    hosts.size == 1 -> "From ${hosts[0]}"
                    hosts.size == 2 -> "From ${hosts[0]} + 1 site"
                    else -> "From ${hosts[0]} + ${hosts.size - 1} sites"
                }
            } catch (_: Exception) {
                context.getString(R.string.clear_data_none)
            }
        }
        historySubtitle = subtitle
    }

    LaunchedEffect(Unit) {
        cacheSizeBytes = withContext(Dispatchers.IO) {
            directorySize(appContext.cacheDir)
        }
    }

    val hasSelection = clearHistory || clearCookies || clearCache || clearTabs ||
        clearPasswords || clearAutofill || clearSiteSettings || clearAutomation

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(64.dp)
                    .padding(start = 8.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.brave_settings_arrow_left),
                        contentDescription = "Navigate up",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.delete_browsing_data),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                )
                IconButton(
                    onClick = { showHelp = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.brave_settings_help),
                        contentDescription = "Help",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 112.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { timeRangeDropdownExpanded = true }
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.clear_data_time_range),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 18.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeRanges[selectedTimeRangeIndex],
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(24.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = timeRangeDropdownExpanded,
                            onDismissRequest = { timeRangeDropdownExpanded = false },
                            modifier = Modifier.width(190.dp),
                            offset = DpOffset((-110).dp, 0.dp),
                            shape = RoundedCornerShape(20.dp),
                            containerColor = cardBg
                        ) {
                            timeRanges.forEachIndexed { index, text ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = text,
                                            fontSize = 16.sp,
                                            fontWeight = if (index == selectedTimeRangeIndex) FontWeight.Bold else FontWeight.Normal,
                                            color = if (index == selectedTimeRangeIndex) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    },
                                    onClick = {
                                        selectedTimeRangeIndex = index
                                        timeRangeDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val rowCount = 8
                    ClearDataRow(
                        containerColor = cardBg,
                        shape = clearDataRowShape(0, rowCount),
                        icon = R.drawable.ic_history,
                        title = stringResource(R.string.clear_data_history),
                        subtitle = historySubtitle,
                        checked = clearHistory,
                        onCheckedChange = { clearHistory = it }
                    )
                    ClearDataRow(
                        containerColor = cardBg,
                        shape = clearDataRowShape(1, rowCount),
                        iconVector = Icons.Default.Cookie,
                        title = stringResource(R.string.clear_data_cookies),
                        subtitle = cookiesSubtitle,
                        checked = clearCookies,
                        onCheckedChange = { clearCookies = it }
                    )
                    ClearDataRow(
                        containerColor = cardBg,
                        shape = clearDataRowShape(2, rowCount),
                        iconVector = Icons.Default.Image,
                        title = stringResource(R.string.clear_data_cache),
                        subtitle = cacheSubtitle,
                        checked = clearCache,
                        onCheckedChange = { clearCache = it }
                    )
                    ClearDataRow(
                        containerColor = cardBg,
                        shape = clearDataRowShape(3, rowCount),
                        iconVector = Icons.Default.Tab,
                        title = stringResource(R.string.clear_data_tabs_title),
                        subtitle = tabsSubtitle,
                        checked = clearTabs,
                        onCheckedChange = { clearTabs = it }
                    )
                    ClearDataRow(
                        containerColor = cardBg,
                        shape = clearDataRowShape(4, rowCount),
                        iconVector = Icons.Default.Key,
                        title = stringResource(R.string.clear_data_passwords),
                        subtitle = stringResource(R.string.clear_data_none),
                        checked = clearPasswords,
                        onCheckedChange = { clearPasswords = it }
                    )
                    ClearDataRow(
                        containerColor = cardBg,
                        shape = clearDataRowShape(5, rowCount),
                        iconVector = Icons.Default.Edit,
                        title = stringResource(R.string.clear_data_autofill),
                        subtitle = stringResource(R.string.clear_data_none),
                        checked = clearAutofill,
                        onCheckedChange = { clearAutofill = it }
                    )
                    ClearDataRow(
                        containerColor = cardBg,
                        shape = clearDataRowShape(6, rowCount),
                        iconVector = Icons.Default.Settings,
                        title = stringResource(R.string.clear_data_site_settings),
                        subtitle = siteSettingsSubtitle,
                        checked = clearSiteSettings,
                        onCheckedChange = { clearSiteSettings = it }
                    )
                    ClearDataRow(
                        containerColor = cardBg,
                        shape = clearDataRowShape(7, rowCount),
                        icon = R.drawable.brave_settings_leo,
                        title = stringResource(R.string.clear_data_automation),
                        subtitle = stringResource(R.string.clear_data_automation_desc),
                        checked = clearAutomation,
                        onCheckedChange = { clearAutomation = it }
                    )
                }
            }
        }

        Button(
            onClick = {
                if (isClearing) return@Button
                isClearing = true
                prefs.clearDataTimeRangeIndex = selectedTimeRangeIndex
                prefs.clearDataHistory = clearHistory
                prefs.clearDataTabs = clearTabs
                prefs.clearDataCookies = clearCookies
                prefs.clearDataCache = clearCache
                prefs.clearDataPasswords = clearPasswords
                prefs.clearDataAutofill = clearAutofill
                prefs.clearDataSiteSettings = clearSiteSettings
                prefs.clearDataAutomation = clearAutomation

                scope.launch {
                    try {
                        performClearData(
                            context = appContext,
                            cutoff = getCutoffTime(selectedTimeRangeIndex),
                            prefs = prefs,
                            clearHistory = clearHistory,
                            clearTabs = clearTabs,
                            clearCookies = clearCookies,
                            clearCache = clearCache,
                            clearPasswords = clearPasswords,
                            clearAutofill = clearAutofill,
                            clearSiteSettings = clearSiteSettings,
                            clearAutomation = clearAutomation
                        )
                        Toast.makeText(appContext, R.string.browsing_data_cleared, Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                    } finally {
                        isClearing = false
                        onBack()
                    }
                }
            },
            enabled = hasSelection && !isClearing,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = 20.dp)
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
                disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.38f)
            ),
            contentPadding = PaddingValues(horizontal = 28.dp)
        ) {
            if (isClearing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text = stringResource(R.string.delete_data),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text(stringResource(R.string.delete_browsing_data)) },
            text = { Text("Choose a time range and select the data you want to delete. This action can't be undone.") },
            confirmButton = {
                TextButton(onClick = { showHelp = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun clearDataRowShape(index: Int, count: Int): Shape {
    val outer = 24.dp
    val inner = 4.dp
    val topStart = if (index == 0) outer else inner
    val topEnd = if (index == 0) outer else inner
    val bottomStart = if (index == count - 1) outer else inner
    val bottomEnd = if (index == count - 1) outer else inner
    return RoundedCornerShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomStart = bottomStart,
        bottomEnd = bottomEnd
    )
}

@Composable
private fun ClearDataRow(
    containerColor: Color,
    shape: Shape,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: Int? = null,
    iconVector: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .clickable { onCheckedChange(!checked) }
            .padding(start = 18.dp, top = 14.dp, end = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            iconVector != null -> Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
            icon != null -> Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        )
    }
}

private fun getCutoffTime(selectedIndex: Int): Long {
    val now = System.currentTimeMillis()
    return when (selectedIndex) {
        0 -> now - 15 * 60 * 1000L
        1 -> now - 60 * 60 * 1000L
        2 -> now - 24 * 60 * 60 * 1000L
        3 -> now - 7 * 24 * 60 * 60 * 1000L
        4 -> now - 28L * 24 * 60 * 60 * 1000L
        else -> 0L
    }
}

private fun directorySize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return try {
        dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
    } catch (_: Exception) {
        0L
    }
}

private suspend fun performClearData(
    context: Context,
    cutoff: Long,
    prefs: BrowserPreferences,
    clearHistory: Boolean,
    clearTabs: Boolean,
    clearCookies: Boolean,
    clearCache: Boolean,
    clearPasswords: Boolean,
    clearAutofill: Boolean,
    clearSiteSettings: Boolean,
    clearAutomation: Boolean
) {
    val database = AppDatabase.getInstance(context)
    val tm = TabCoordinator.activeInstance

    if (clearHistory) {
        withContext(Dispatchers.IO) {
            try {
                if (cutoff == 0L) {
                    database.historyDao().clearAllHistory()
                } else {
                    database.historyDao().deleteHistorySince(cutoff)
                }
            } catch (_: Exception) {
            }
        }
    }

    if (clearTabs) {
        try {
            if (cutoff == 0L) {
                tm?.closeAllTabs(incognitoOnly = true, canUndo = false)
                tm?.closeAllTabs(incognitoOnly = false, canUndo = false)
            } else {
                tm?.closeTabsCreatedSince(cutoff)
            }
        } catch (_: Exception) {
        }
    }

    if (clearCookies) {
        try {
            CookieManager.getInstance().removeAllCookies {
                CookieManager.getInstance().flush()
            }
            CookieManager.getInstance().removeSessionCookies {
                CookieManager.getInstance().flush()
            }
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()

            if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.MULTI_PROFILE)) {
                try {
                    val store = androidx.webkit.ProfileStore.getInstance()
                    val incognitoProfile = store.getProfile(com.onyx.browser.web.BrowserWebView.INCOGNITO_PROFILE_NAME)
                    if (incognitoProfile != null) {
                        incognitoProfile.cookieManager.removeAllCookies(null)
                        incognitoProfile.cookieManager.flush()
                        incognitoProfile.webStorage.deleteAllData()
                    }
                } catch (_: Throwable) {
                }
            }
        } catch (_: Exception) {
        }
    }

    if (clearPasswords) {
        try {
            WebViewDatabase.getInstance(context).clearHttpAuthUsernamePassword()
            AutofillVault.getInstance(context).clearPasswords()
        } catch (_: Exception) {
        }
    }

    if (clearAutofill) {
        try {
            WebViewDatabase.getInstance(context).clearFormData()
            val vault = AutofillVault.getInstance(context)
            vault.clearPayments()
            vault.clearAddresses()
        } catch (_: Exception) {
        }
    }

    if (clearSiteSettings) {
        try {
            prefs.resetAllSiteSettings()
            prefs.clearAllCustomBlockedRules()
        } catch (_: Exception) {
        }
        withContext(Dispatchers.IO) {
            try {
                FilterListManager.recompileFilters(context)
            } catch (_: Exception) {
            }
        }
    }

    if (clearAutomation) {
        try {
            VaultRepository.init(context)
            AutomationScriptRepository.init(context)
            VaultRepository.clearAll()
            AutomationScriptRepository.clearAll()
        } catch (_: Exception) {
        }
    }

    if (clearCache) {
        withContext(Dispatchers.IO) {
            try {
                val archivesDir = File(context.cacheDir, "web_archives")
                if (archivesDir.exists()) {
                    if (cutoff == 0L) {
                        archivesDir.deleteRecursively()
                        LocalFileLoader.cleanupAllPreviews(context)
                    } else {
                        archivesDir.listFiles()?.forEach { f ->
                            if (f.lastModified() >= cutoff) {
                                f.delete()
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }

            if (cutoff == 0L) {
                try {
                    com.onyx.browser.data.favicon.FaviconManager.clearCache(context)
                } catch (_: Exception) {
                }
                try {
                    tm?.clearAllThumbnailsAndCache()
                } catch (_: Exception) {
                }
                try {
                    val apk = File(context.cacheDir, "install_pending.apk")
                    if (apk.exists() && System.currentTimeMillis() - apk.lastModified() > 60_000L) {
                        apk.delete()
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    val webViews = tm?.getAllWebViews().orEmpty()
    if (clearCache) {
        webViews.forEach { wv ->
            try {
                wv.clearCache(true)
                wv.lastOAuthInteractionTimestamp = 0L
            } catch (_: Exception) {
            }
        }
    }
    if (clearAutofill) {
        webViews.forEach { wv ->
            try {
                wv.clearFormData()
            } catch (_: Exception) {
            }
        }
    }
    if (clearSiteSettings) {
        webViews.forEach { wv ->
            try {
                wv.clearSslPreferences()
            } catch (_: Exception) {
            }
        }
    }
    if (clearCookies) {
        try {
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
    }
}
