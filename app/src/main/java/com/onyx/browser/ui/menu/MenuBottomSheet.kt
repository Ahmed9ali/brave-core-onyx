package com.onyx.browser.ui.menu

import android.app.role.RoleManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.onyx.browser.MainActivity
import com.onyx.browser.R
import com.onyx.browser.data.local.AppDatabase
import com.onyx.browser.data.model.BookmarkItem
import com.onyx.browser.data.model.TabGroupItem
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.bookmarks.BookmarksActivity
import com.onyx.browser.ui.browser.TabCoordinator
import com.onyx.browser.ui.components.appSwitchColors
import com.onyx.browser.ui.downloads.DownloadsActivity
import com.onyx.browser.ui.history.HistoryActivity
import com.onyx.browser.ui.settings.SettingsActivity
import com.onyx.browser.ui.theme.AccentColorManager
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.update.AppUpdateManager
import com.onyx.browser.update.AppUpdatePromptHelper
import com.onyx.browser.update.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Right-anchored floating rounded browser popup menu (replaces the full-width bottom sheet).
 * Preserves the [MenuBottomSheet] class name and [TAG] for existing coordinator call sites.
 */
class MenuBottomSheet : DialogFragment() {

    companion object {
        const val TAG = "MenuBottomSheet"
    }

    var isHomePage: Boolean = true
    var currentUrl: String = ""
    var currentTitle: String = ""
    var isDesktopSiteEnabled: Boolean = false
    var canGoForward: Boolean = false
    var canReload: Boolean = false
    var activeTabId: String? = null
    var activeTabGroupId: String? = null
    var isActiveTabIncognito: Boolean = false

    var onForwardClicked: (() -> Unit)? = null
    var onReloadClicked: (() -> Unit)? = null
    var onOpenTabsClicked: (() -> Unit)? = null
    var onSiteShieldClicked: (() -> Unit)? = null
    var onCloseTabClicked: (() -> Unit)? = null
    var onDesktopSiteToggled: ((Boolean) -> Unit)? = null
    var onFindInPageClicked: (() -> Unit)? = null
    var onTranslateClicked: ((String) -> Unit)? = null
    var onAddToHomeScreenClicked: (() -> Unit)? = null
    var onDeveloperToolsClicked: (() -> Unit)? = null
    var onBlockElementClicked: (() -> Unit)? = null
    var onSavePageClicked: (() -> Unit)? = null
    var onSiteShieldWhitelistChanged: ((Boolean) -> Unit)? = null

    private val roleRequestLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) {
        val ctx = context
        if (ctx != null && isDefaultBrowser()) {
            Toast.makeText(ctx, "Manta Browser set as default browser", Toast.LENGTH_SHORT).show()
        }
        dismissAllowingStateLoss()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.Theme_OnyxBrowser_TabSwitcher)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            setDimAmount(0f)
            statusBarColor = android.graphics.Color.TRANSPARENT
            navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.setDecorFitsSystemWindows(this, false)

            val prefs = BrowserPreferences.getInstance(context)
            val isDark = when (prefs.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            }
            val controller = WindowCompat.getInsetsController(this, decorView)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val prefs = remember { BrowserPreferences.getInstance(requireContext()) }
                val isDark = when (prefs.themeMode) {
                    BrowserPreferences.THEME_DARK -> true
                    BrowserPreferences.THEME_LIGHT -> false
                    else -> isSystemInDarkTheme()
                }
                val accentColor = remember(prefs.accentColorHex, prefs.accentColorPreset) {
                    try {
                        Color(AccentColorManager.getAccentColor(prefs))
                    } catch (_: Exception) {
                        null
                    }
                }

                var isBookmarked by remember { mutableStateOf(false) }
                var showGroupPicker by remember { mutableStateOf(false) }
                val db = remember { AppDatabase.getInstance(requireContext()) }
                val cachedUpdate = remember { AppUpdateManager.getCachedUpdate(requireContext()) }
                val isDefault = remember { isDefaultBrowser() }

                LaunchedEffect(currentUrl) {
                    if (currentUrl.isNotBlank()) {
                        val exists = withContext(Dispatchers.IO) {
                            db.bookmarkDao().isBookmarked(currentUrl)
                        }
                        isBookmarked = exists
                    }
                }

                val tabCoordinator = remember { TabCoordinator.activeInstance }
                val availableGroups = remember(showGroupPicker, isActiveTabIncognito) {
                    if (tabCoordinator == null) {
                        emptyList()
                    } else if (isActiveTabIncognito) {
                        tabCoordinator.incognitoTabGroups.value
                    } else {
                        tabCoordinator.tabGroups.value
                    }
                }

                OnyxTheme(darkTheme = isDark, isAmoled = false, accentColor = accentColor) {
                    BrowserFloatingMenuLayout(
                        isDark = isDark,
                        isHomePage = isHomePage,
                        isBookmarked = isBookmarked,
                        isDefaultBrowser = isDefault,
                        canGoForward = canGoForward,
                        canReload = canReload,
                        hasActiveTab = activeTabId != null && tabCoordinator != null,
                        isTabInGroup = !activeTabGroupId.isNullOrBlank(),
                        cachedUpdate = cachedUpdate,
                        translateTargetLanguageName = prefs.targetTranslateLanguageName.ifBlank { "English" },
                        isTranslateEnabled = prefs.isTranslateEnabled,
                        onDismiss = { dismissAllowingStateLoss() },
                        onUpdateClick = {
                            val act = activity as? AppCompatActivity
                            dismissAllowingStateLoss()
                            if (act != null && cachedUpdate != null) {
                                AppUpdatePromptHelper.showUpdateAvailableDialog(act, cachedUpdate)
                            }
                        },
                        onSetDefaultBrowserClick = { promptSetDefaultBrowser() },
                        onNewTabClick = {
                            (activity as? MainActivity)?.openNewTab(isIncognito = false)
                            dismissAllowingStateLoss()
                        },
                        onNewIncognitoTabClick = {
                            (activity as? MainActivity)?.openNewTab(isIncognito = true)
                            dismissAllowingStateLoss()
                        },
                        onAddTabToGroupClick = {
                            if (activeTabId != null && tabCoordinator != null) {
                                showGroupPicker = true
                            }
                        },
                        onHistoryClick = { openHistory() },
                        onSiteControlsClick = { openSiteControls() },
                        onDownloadsClick = { openDownloads() },
                        onBookmarksClick = { openBookmarks() },
                        onToggleBookmark = {
                            if (currentUrl.isNotBlank()) {
                                viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                                    val exists = db.bookmarkDao().isBookmarked(currentUrl)
                                    if (exists) {
                                        db.bookmarkDao().deleteByUrl(currentUrl)
                                    } else {
                                        val title = currentTitle.ifBlank { currentUrl }
                                        db.bookmarkDao().insertBookmark(BookmarkItem(url = currentUrl, title = title))
                                    }
                                    withContext(Dispatchers.Main) {
                                        isBookmarked = !exists
                                        Toast.makeText(
                                            requireContext(),
                                            if (!exists) R.string.bookmark_added else R.string.bookmark_removed,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        dismissAllowingStateLoss()
                                    }
                                }
                            } else {
                                openBookmarks()
                            }
                        },
                        onOpenTabsClick = {
                            dismissAllowingStateLoss()
                            onOpenTabsClicked?.invoke()
                        },
                        onFindInPageClick = {
                            dismissAllowingStateLoss()
                            onFindInPageClicked?.invoke()
                        },
                        onTranslateClick = {
                            dismissAllowingStateLoss()
                            onTranslateClicked?.invoke(prefs.targetTranslateLanguage)
                        },
                        onTranslateSettingsClick = {
                            dismissAllowingStateLoss()
                            (activity as? MainActivity)?.browserMenuCoordinator?.showLanguageSelectionDialog()
                        },
                        isDesktop = isDesktopSiteEnabled,
                        onDesktopToggle = {
                            isDesktopSiteEnabled = it
                            dismissAllowingStateLoss()
                            onDesktopSiteToggled?.invoke(it)
                        },
                        isAddToHomeScreenVisible = prefs.isAddToHomeScreenEnabled,
                        onAddToHomeScreenClick = {
                            dismissAllowingStateLoss()
                            onAddToHomeScreenClicked?.invoke()
                        },
                        onDevToolsClick = {
                            dismissAllowingStateLoss()
                            onDeveloperToolsClicked?.invoke()
                        },
                        isBlockElementVisible = prefs.isBlockElementEnabled,
                        onBlockElementClick = {
                            dismissAllowingStateLoss()
                            onBlockElementClicked?.invoke()
                        },
                        onCloseTabClick = onCloseTabClicked?.let { cb ->
                            {
                                dismissAllowingStateLoss()
                                cb.invoke()
                            }
                        },
                        onSettingsClick = {
                            startActivity(Intent(requireContext(), SettingsActivity::class.java))
                            dismissAllowingStateLoss()
                        },
                        onForwardClick = {
                            if (canGoForward) {
                                dismissAllowingStateLoss()
                                onForwardClicked?.invoke()
                            }
                        },
                        onShareClick = { sharePage() },
                        onSaveOrDownloadClick = {
                            if (!isHomePage) {
                                dismissAllowingStateLoss()
                                onSavePageClicked?.invoke()
                            } else {
                                openDownloads()
                            }
                        },
                        onReloadClick = {
                            if (canReload) {
                                dismissAllowingStateLoss()
                                onReloadClicked?.invoke()
                            }
                        }
                    )

                    if (showGroupPicker && activeTabId != null && tabCoordinator != null) {
                        AddTabToGroupDialog(
                            isDark = isDark,
                            groups = availableGroups,
                            currentGroupId = activeTabGroupId,
                            tabCountForGroup = { gid -> tabCoordinator.getGroupTabCount(gid) },
                            onDismiss = { showGroupPicker = false },
                            onSelectGroup = { group ->
                                tabCoordinator.assignTabToGroup(activeTabId!!, group.id)
                                activeTabGroupId = group.id
                                Toast.makeText(
                                    requireContext(),
                                    getString(R.string.menu_tab_added_to_group, group.title),
                                    Toast.LENGTH_SHORT
                                ).show()
                                showGroupPicker = false
                                dismissAllowingStateLoss()
                            },
                            onRemoveFromGroup = {
                                tabCoordinator.assignTabToGroup(activeTabId!!, null)
                                activeTabGroupId = null
                                Toast.makeText(
                                    requireContext(),
                                    R.string.menu_tab_removed_from_group,
                                    Toast.LENGTH_SHORT
                                ).show()
                                showGroupPicker = false
                                dismissAllowingStateLoss()
                            },
                            onCreateGroup = { title, colorHex ->
                                val created = tabCoordinator.createTabGroup(
                                    title = title,
                                    colorHex = colorHex,
                                    initialTabIds = listOf(activeTabId!!),
                                    isIncognito = isActiveTabIncognito
                                )
                                activeTabGroupId = created.id
                                Toast.makeText(
                                    requireContext(),
                                    getString(R.string.menu_tab_added_to_group, created.title),
                                    Toast.LENGTH_SHORT
                                ).show()
                                showGroupPicker = false
                                dismissAllowingStateLoss()
                            }
                        )
                    }
                }
            }
        }
    }

    private fun isDefaultBrowser(): Boolean {
        return try {
            val ctx = context ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = ctx.getSystemService(RoleManager::class.java)
                if (roleManager?.isRoleHeld(RoleManager.ROLE_BROWSER) == true) {
                    return true
                }
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            val resolveInfo = ctx.packageManager.resolveActivity(intent, 0)
            resolveInfo?.activityInfo?.packageName == ctx.packageName
        } catch (_: Exception) {
            false
        }
    }

    private fun promptSetDefaultBrowser() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = requireContext().getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                try {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_BROWSER)
                    roleRequestLauncher.launch(intent)
                    return
                } catch (_: Exception) {
                }
            }
        }

        val fallbackIntents = listOf(
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", requireContext().packageName, null)
            },
            Intent(Settings.ACTION_SETTINGS)
        )

        for (intent in fallbackIntents) {
            try {
                startActivity(intent)
                dismissAllowingStateLoss()
                return
            } catch (_: Exception) {
            }
        }
        dismissAllowingStateLoss()
    }

    private fun openBookmarks() {
        (activity as? MainActivity)?.openBookmarks() ?: startActivity(Intent(requireContext(), BookmarksActivity::class.java))
        dismissAllowingStateLoss()
    }

    private fun openHistory() {
        (activity as? MainActivity)?.openHistory() ?: startActivity(Intent(requireContext(), HistoryActivity::class.java))
        dismissAllowingStateLoss()
    }

    private fun openDownloads() {
        (activity as? MainActivity)?.openDownloads() ?: startActivity(Intent(requireContext(), DownloadsActivity::class.java))
        dismissAllowingStateLoss()
    }

    private fun sharePage() {
        val url = currentUrl.ifBlank { "https://github.com/abidhasansojib/onyx-browser" }
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, url)
            type = "text/plain"
        }
        startActivity(Intent.createChooser(sendIntent, getString(R.string.share)))
        dismissAllowingStateLoss()
    }

    private fun openSiteControls() {
        val main = activity as? MainActivity
        val callback = onSiteShieldClicked
        dismissAllowingStateLoss()
        if (callback != null) {
            callback.invoke()
            return
        }
        if (main != null && !main.isFinishing && !main.isDestroyed) {
            val activeWv = main.getActiveWebView()
            val dialog = SiteShieldBottomSheet(
                currentUrl = currentUrl,
                pageBlockedCount = activeWv?.pageBlockedCount ?: 0,
                isIncognito = activeWv?.isIncognito ?: false,
                sslCertificate = activeWv?.certificate
            ) {
                onSiteShieldWhitelistChanged?.invoke(true)
            }
            dialog.show(main.supportFragmentManager, SiteShieldBottomSheet.TAG)
        }
    }
}

private data class BraveMenuPalette(
    val surface: Color,
    val label: Color,
    val icon: Color,
    val separator: Color,
    val footerBgEnabled: Color,
    val footerBgDisabled: Color,
    val footerIconEnabled: Color,
    val footerIconDisabled: Color
)

@Composable
private fun rememberBraveMenuPalette(): BraveMenuPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        BraveMenuPalette(
            surface = scheme.surfaceContainerHigh,
            label = scheme.onSurface,
            icon = scheme.onSurfaceVariant,
            separator = scheme.outlineVariant,
            footerBgEnabled = scheme.surfaceContainerHighest,
            footerBgDisabled = scheme.surfaceVariant,
            footerIconEnabled = scheme.onSurface,
            footerIconDisabled = scheme.onSurface.copy(alpha = 0.38f)
        )
    }
}

private val LocalBraveMenuPalette = staticCompositionLocalOf<BraveMenuPalette?> { null }

@Composable
fun BrowserFloatingMenuLayout(
    isDark: Boolean,
    isHomePage: Boolean,
    isBookmarked: Boolean,
    isDefaultBrowser: Boolean,
    canGoForward: Boolean,
    canReload: Boolean,
    hasActiveTab: Boolean,
    isTabInGroup: Boolean,
    cachedUpdate: UpdateInfo?,
    translateTargetLanguageName: String,
    isTranslateEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onUpdateClick: () -> Unit,
    onSetDefaultBrowserClick: () -> Unit,
    onNewTabClick: () -> Unit,
    onNewIncognitoTabClick: () -> Unit,
    onAddTabToGroupClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSiteControlsClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onBookmarksClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenTabsClick: () -> Unit,
    onFindInPageClick: () -> Unit,
    onTranslateClick: () -> Unit,
    onTranslateSettingsClick: () -> Unit,
    isDesktop: Boolean,
    onDesktopToggle: (Boolean) -> Unit,
    isAddToHomeScreenVisible: Boolean,
    onAddToHomeScreenClick: () -> Unit,
    onDevToolsClick: () -> Unit,
    isBlockElementVisible: Boolean,
    onBlockElementClick: () -> Unit,
    onCloseTabClick: (() -> Unit)?,
    onSettingsClick: () -> Unit,
    onForwardClick: () -> Unit,
    onShareClick: () -> Unit,
    onSaveOrDownloadClick: () -> Unit,
    onReloadClick: () -> Unit
) {
    val menuAlpha = remember { Animatable(0f) }
    val menuScale = remember { Animatable(0.9f) }
    LaunchedEffect(Unit) {
        menuAlpha.animateTo(1f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        menuScale.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
    }
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val palette = rememberBraveMenuPalette()
    val showUnavailable: (Int) -> Unit = { messageRes ->
        onDismiss()
        Toast.makeText(context.applicationContext, messageRes, Toast.LENGTH_SHORT).show()
    }

    CompositionLocalProvider(LocalBraveMenuPalette provides palette) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f * menuAlpha.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 119.dp, end = 18.dp, bottom = 6.dp)
                    .fillMaxWidth(if (isHomePage) 0.689f else 0.701f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        alpha = menuAlpha.value
                        scaleX = menuScale.value
                        scaleY = menuScale.value
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.surface)
                    .testTag("browser_floating_menu")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val viewportMinHeight = maxHeight
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .heightIn(min = viewportMinHeight)
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_new_tab,
                            title = stringResource(R.string.new_tab),
                            testTag = "menu_new_tab",
                            onClick = onNewTabClick
                        )

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_private_tab,
                            title = stringResource(R.string.new_incognito_tab),
                            testTag = "menu_new_incognito_tab",
                            onClick = onNewIncognitoTabClick
                        )

                        if (hasActiveTab) {
                            BraveMenuRow(
                                iconRes = R.drawable.ic_menu_tab_group,
                                title = stringResource(
                                    if (isTabInGroup) R.string.menu_manage_tab_group
                                    else R.string.menu_add_tab_to_group
                                ),
                                testTag = "menu_add_tab_to_group",
                                onClick = onAddTabToGroupClick
                            )
                        }

                        BraveMenuGroupDivider()

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_history,
                            title = stringResource(R.string.history),
                            testTag = "menu_history",
                            onClick = onHistoryClick
                        )

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_downloads,
                            title = stringResource(R.string.downloads),
                            testTag = "menu_downloads",
                            onClick = onDownloadsClick
                        )

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_wallet,
                            title = stringResource(R.string.menu_wallet),
                            testTag = "menu_wallet",
                            onClick = { showUnavailable(R.string.menu_wallet_unavailable) }
                        )

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_bookmarks,
                            title = stringResource(R.string.bookmarks),
                            testTag = "menu_bookmarks",
                            onClick = onBookmarksClick
                        )

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_recent_tabs,
                            title = stringResource(R.string.menu_recent_tabs),
                            testTag = "menu_open_tabs",
                            onClick = onOpenTabsClick
                        )

                        if (!isHomePage) {
                            BraveMenuRow(
                                iconRes = if (isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark_add,
                                title = stringResource(
                                    if (isBookmarked) R.string.bookmark_menu_remove
                                    else R.string.bookmark_menu_add
                                ),
                                testTag = "menu_toggle_bookmark",
                                onClick = onToggleBookmark
                            )
                        }

                        BraveMenuGroupDivider()

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_automation,
                            title = stringResource(R.string.menu_automation),
                            testTag = "menu_automation",
                            onClick = {
                                onDismiss()
                                context.startActivity(
                                    Intent(
                                        context,
                                        com.onyx.browser.automation.AutomationActivity::class.java
                                    )
                                )
                            }
                        )

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_vpn,
                            title = stringResource(R.string.menu_brave_vpn),
                            testTag = "menu_brave_vpn",
                            onClick = { showUnavailable(R.string.menu_brave_vpn_unavailable) }
                        )

                        if (!isHomePage) {
                            BraveMenuGroupDivider()

                            BraveMenuRow(
                                imageVector = Icons.Outlined.Tune,
                                title = stringResource(R.string.menu_site_controls),
                                testTag = "menu_site_controls",
                                onClick = onSiteControlsClick
                            )

                            BraveMenuRow(
                                imageVector = Icons.Outlined.FindInPage,
                                title = stringResource(R.string.find_in_page),
                                testTag = "menu_find_in_page",
                                onClick = onFindInPageClick
                            )

                            if (isTranslateEnabled) {
                                BraveMenuRow(
                                    iconRes = R.drawable.ic_translate,
                                    title = stringResource(R.string.menu_translate_ellipsis),
                                    testTag = "menu_translate",
                                    trailing = {
                                        IconButton(
                                            onClick = onTranslateSettingsClick,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("menu_translate_settings")
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_settings),
                                                contentDescription = stringResource(R.string.select_translation_language),
                                                tint = palette.icon.copy(alpha = 0.72f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = onTranslateClick
                                )
                            }

                            BraveMenuRow(
                                iconRes = R.drawable.ic_desktop,
                                title = stringResource(R.string.desktop_site),
                                testTag = "menu_desktop_site",
                                trailing = {
                                    Switch(
                                        checked = isDesktop,
                                        onCheckedChange = onDesktopToggle,
                                        colors = appSwitchColors(),
                                        modifier = Modifier.scale(0.84f)
                                    )
                                },
                                onClick = { onDesktopToggle(!isDesktop) }
                            )

                            if (isAddToHomeScreenVisible) {
                                BraveMenuRow(
                                    iconRes = R.drawable.ic_add_to_home_screen,
                                    title = stringResource(R.string.add_to_home_screen),
                                    testTag = "menu_add_to_home_screen",
                                    onClick = onAddToHomeScreenClick
                                )
                            }

                            BraveMenuRow(
                                iconRes = R.drawable.ic_terminal_outline,
                                title = stringResource(R.string.developer_tools),
                                testTag = "menu_developer_tools",
                                onClick = onDevToolsClick
                            )

                            if (isBlockElementVisible) {
                                BraveMenuRow(
                                    iconRes = R.drawable.ic_block_element,
                                    title = stringResource(R.string.block_element),
                                    testTag = "menu_block_element",
                                    onClick = onBlockElementClick
                                )
                            }

                            if (onCloseTabClick != null) {
                                BraveMenuRow(
                                    iconRes = R.drawable.ic_close,
                                    title = stringResource(R.string.close_tab),
                                    testTag = "menu_close_tab",
                                    onClick = onCloseTabClick
                                )
                            }
                        }

                        BraveMenuGroupDivider()

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_settings,
                            title = stringResource(R.string.settings),
                            testTag = "menu_settings",
                            onClick = onSettingsClick
                        )

                        BraveMenuRow(
                            iconRes = R.drawable.ic_menu_customise,
                            title = stringResource(R.string.menu_customise),
                            testTag = "menu_customise",
                            onClick = { showUnavailable(R.string.menu_customise_unavailable) }
                        )

                        if (isHomePage && !isDefaultBrowser) {
                            BraveMenuRow(
                                iconRes = R.drawable.ic_set_as_default_browser,
                                title = stringResource(R.string.set_as_default_browser),
                                iconTint = palette.icon,
                                testTag = "menu_set_default_browser",
                                onClick = onSetDefaultBrowserClick
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        BraveMenuIconAction(
                            iconRes = R.drawable.ic_menu_forward,
                            label = stringResource(R.string.menu_forward),
                            enabled = canGoForward,
                            testTag = "menu_action_forward",
                            onClick = onForwardClick
                        )
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        BraveMenuIconAction(
                            iconRes = R.drawable.ic_menu_share,
                            label = stringResource(R.string.share),
                            enabled = !isHomePage,
                            testTag = "menu_action_share",
                            onClick = onShareClick
                        )
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        BraveMenuIconAction(
                            iconRes = R.drawable.ic_menu_offline,
                            label = stringResource(
                                if (!isHomePage) R.string.menu_save_page else R.string.downloads
                            ),
                            enabled = !isHomePage,
                            testTag = "menu_action_save_page",
                            onClick = onSaveOrDownloadClick
                        )
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        BraveMenuIconAction(
                            iconRes = R.drawable.ic_menu_reload,
                            label = stringResource(R.string.menu_reload),
                            enabled = canReload,
                            testTag = "menu_action_reload",
                            onClick = onReloadClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BraveMenuGroupDivider() {
    val palette = LocalBraveMenuPalette.current ?: rememberBraveMenuPalette()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(11.27.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(1.dp)
                .background(palette.separator)
        )
    }
}

@Composable
private fun BraveMenuRow(
    title: String,
    testTag: String,
    onClick: () -> Unit,
    iconRes: Int? = null,
    imageVector: ImageVector? = null,
    iconTint: Color? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalBraveMenuPalette.current ?: rememberBraveMenuPalette()
    val resolvedIconTint = iconTint ?: palette.icon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = if (trailing != null) 8.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (imageVector != null) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = resolvedIconTint,
                modifier = Modifier.size(24.dp)
            )
        } else if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = resolvedIconTint,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            color = palette.label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .offset(y = 0.75.dp)
        )

        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun BraveMenuIconAction(
    iconRes: Int,
    label: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalBraveMenuPalette.current ?: rememberBraveMenuPalette()
    val background = if (enabled) palette.footerBgEnabled else palette.footerBgDisabled
    val tint = if (enabled) palette.footerIconEnabled else palette.footerIconDisabled
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = label }
            .testTag(testTag)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(background),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun CompactHighlightRow(
    iconRes: Int,
    title: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PopupCircleActionButton(
    contentDescription: String,
    enabled: Boolean,
    backgroundColor: Color,
    iconTint: Color,
    testTag: String,
    iconRes: Int? = null,
    imageVector: ImageVector? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            val effectiveTint = if (enabled) iconTint else iconTint.copy(alpha = 0.34f)
            if (imageVector != null) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = null,
                    tint = effectiveTint,
                    modifier = Modifier.size(21.dp)
                )
            } else if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = effectiveTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun AddTabToGroupDialog(
    isDark: Boolean,
    groups: List<TabGroupItem>,
    currentGroupId: String?,
    tabCountForGroup: (String) -> Int,
    onDismiss: () -> Unit,
    onSelectGroup: (TabGroupItem) -> Unit,
    onRemoveFromGroup: () -> Unit,
    onCreateGroup: (title: String, colorHex: String) -> Unit
) {
    var creatingNew by remember { mutableStateOf(groups.isEmpty()) }
    var newGroupTitle by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableStateOf(TabGroupItem.DEFAULT_COLOR_ORANGE) }

    val dialogSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val accentOutline = MaterialTheme.colorScheme.outlineVariant

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = dialogSurface,
            border = BorderStroke(1.dp, accentOutline),
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = stringResource(
                        if (creatingNew) R.string.menu_create_new_group
                        else R.string.menu_choose_tab_group
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (creatingNew) {
                    OutlinedTextField(
                        value = newGroupTitle,
                        onValueChange = { newGroupTitle = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.menu_group_name_hint)) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_new_group_name_input")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 4x2 Color Swatch Grid matching TabGroupItem.GROUP_COLORS
                    val rows = remember { TabGroupItem.GROUP_COLORS.chunked(4) }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val fallbackColor = MaterialTheme.colorScheme.primary
                        rows.forEach { rowColors ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                rowColors.forEach { hex ->
                                    val swatchColor = remember(hex, fallbackColor) {
                                        try {
                                            Color(android.graphics.Color.parseColor(hex))
                                        } catch (_: Exception) {
                                            fallbackColor
                                        }
                                    }
                                    val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                                    val checkTint = if (swatchColor.luminance() > 0.55f) colorResource(R.color.primitive_neutral_0) else colorResource(R.color.primitive_neutral_100)
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        width = 2.5.dp,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        shape = CircleShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable { selectedColorHex = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = checkTint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                if (groups.isNotEmpty()) {
                                    creatingNew = false
                                } else {
                                    onDismiss()
                                }
                            }
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onCreateGroup(
                                    newGroupTitle.trim().ifBlank { "Tab Group" },
                                    selectedColorHex
                                )
                            },
                            modifier = Modifier.testTag("menu_confirm_create_group")
                        ) {
                            Text(stringResource(R.string.done))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val fallbackGroupColor = MaterialTheme.colorScheme.primary
                        groups.forEach { group ->
                            val dotColor = remember(group.colorHex, fallbackGroupColor) {
                                try {
                                    Color(android.graphics.Color.parseColor(group.colorHex))
                                } catch (_: Exception) {
                                    fallbackGroupColor
                                }
                            }
                            val isCurrent = group.id == currentGroupId
                            val count = tabCountForGroup(group.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectGroup(group) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = group.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isCurrent) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (!currentGroupId.isNullOrBlank()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = accentOutline
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onRemoveFromGroup)
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.remove_from_group),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { creatingNew = true },
                            modifier = Modifier.testTag("menu_switch_to_create_group")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.menu_create_new_group))
                        }

                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                }
            }
        }
    }
}
