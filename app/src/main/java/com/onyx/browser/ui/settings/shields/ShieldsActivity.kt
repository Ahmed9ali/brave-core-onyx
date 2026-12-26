package com.onyx.browser.ui.settings.shields

import android.content.Intent
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.onyx.browser.R
import com.onyx.browser.data.filter.FilterListManager
import com.onyx.browser.data.preferences.BrowserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.onyx.browser.ui.components.CardContainer
import com.onyx.browser.ui.components.RadioPreference
import com.onyx.browser.ui.settings.userscript.UserScriptsActivity
import com.onyx.browser.ui.theme.OnyxTheme

class ShieldsActivity : ComponentActivity() {

    private lateinit var prefs: BrowserPreferences

    private var isAdBlockEnabled by mutableStateOf(true)

    private var isAmpRedirectEnabled by mutableStateOf(true)
    private var isTrackingRedirectEnabled by mutableStateOf(true)
    private var httpsUpgradeMode by mutableIntStateOf(1)

    private var isGlobalScriptBlocked by mutableStateOf(false)
    private var cookieMode by mutableIntStateOf(1)
    private var isClearOnExitEnabled by mutableStateOf(false)
    private var clearOnExitSummary by mutableStateOf("")

    private var isFingerprintEnabled by mutableStateOf(true)
    private var isFingerprintLangEnabled by mutableStateOf(true)
    private var isWebRtcProtected by mutableStateOf(true)

    private var isBlockElementEnabled by mutableStateOf(true)
    private var isElementInPrivateEnabled by mutableStateOf(true)
    private var blockedElementsSummary by mutableStateOf("")

    private var isSocialMediaBlockingEnabled by mutableStateOf(false)
    private var isGoogleSignInAllowed by mutableStateOf(true)
    private var isFacebookAllowed by mutableStateOf(false)
    private var isTwitterAllowed by mutableStateOf(false)
    private var isLinkedInAllowed by mutableStateOf(false)

    private var isSecureDnsEnabled by mutableStateOf(false)
    private var secureDnsProvider by mutableStateOf("https://cloudflare-dns.com/dns-query")

    private var isBlockAppBannerEnabled by mutableStateOf(true)
    private var isDoNotTrackEnabled by mutableStateOf(true)

    // BottomSheet states
    private var showHttpsModePicker by mutableStateOf(false)
    private var showCookieModePicker by mutableStateOf(false)
    private var showDnsProviderPicker by mutableStateOf(false)
    private var showClearOnExitPicker by mutableStateOf(false)
    private var showManageBlockedElementsSheet by mutableStateOf(false)
    private var recompileJob: Job? = null

    private fun scheduleFilterRecompile() {
        val appCtx = applicationContext
        recompileJob?.cancel()
        recompileJob = lifecycleScope.launch(Dispatchers.IO + NonCancellable) {
            delay(350)
            try {
                FilterListManager.recompileFilters(appCtx)
            } catch (_: Exception) {}
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        prefs = BrowserPreferences.getInstance(this)
        loadState()

        setContent {
            val isDark = when (prefs.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                ShieldsScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },

                    // Trackers & Ads
                    isAdBlock = isAdBlockEnabled,
                    onAdBlockChange = { isAdBlockEnabled = it; prefs.isAdBlockEnabled = it },
                    onFilterListsClick = { startActivity(Intent(this, ContentFiltersActivity::class.java)) },

                    // Connections
                    isAmpRedirect = isAmpRedirectEnabled,
                    onAmpRedirectChange = { isAmpRedirectEnabled = it; prefs.isAutoRedirectAmpEnabled = it },
                    isTrackingRedirect = isTrackingRedirectEnabled,
                    onTrackingRedirectChange = { isTrackingRedirectEnabled = it; prefs.isAutoRedirectTrackingUrlsEnabled = it },
                    httpsModeText = when (httpsUpgradeMode) {
                        BrowserPreferences.HTTPS_MODE_DISABLED -> "Disabled"
                        BrowserPreferences.HTTPS_MODE_STRICT -> "Strict (HTTPS Only)"
                        else -> "When Possible"
                    },
                    onHttpsModeClick = { showHttpsModePicker = true },

                    // Scripts
                    isGlobalScriptBlocked = isGlobalScriptBlocked,
                    onGlobalScriptBlockedChange = { isGlobalScriptBlocked = it; prefs.isGlobalScriptBlockingEnabled = it },
                    onManageUserScriptsClick = { startActivity(Intent(this, UserScriptsActivity::class.java)) },

                    // Cookies & Exit
                    cookieModeText = when (cookieMode) {
                        BrowserPreferences.COOKIE_BLOCK_NONE -> "Allow All Cookies"
                        BrowserPreferences.COOKIE_BLOCK_ALL -> "Block All Cookies"
                        else -> "Block 3rd-Party Cookies"
                    },
                    onCookieModeClick = { showCookieModePicker = true },
                    clearOnExitSummary = clearOnExitSummary,
                    onClearOnExitClick = { showClearOnExitPicker = true },

                    // Fingerprinting
                    isFingerprint = isFingerprintEnabled,
                    onFingerprintChange = { isFingerprintEnabled = it; prefs.isFingerprintProtectionEnabled = it },
                    isFingerprintLang = isFingerprintLangEnabled,
                    onFingerprintLangChange = { isFingerprintLangEnabled = it; prefs.isFingerprintLangEnabled = it },
                    isWebRtc = isWebRtcProtected,
                    onWebRtcChange = { isWebRtcProtected = it; prefs.isWebRtcProtectedGlobal = it },

                    // Element Blocking
                    isBlockElement = isBlockElementEnabled,
                    onBlockElementChange = { isBlockElementEnabled = it; prefs.isBlockElementEnabled = it },
                    isElementInPrivate = isElementInPrivateEnabled,
                    onElementInPrivateChange = { isElementInPrivateEnabled = it; prefs.isElementBlockingInPrivateEnabled = it },
                    blockedElementsSummary = blockedElementsSummary,
                    onManageBlockedElementsClick = { showManageBlockedElementsSheet = true },

                    // Social Media
                    isSocialMedia = isSocialMediaBlockingEnabled,
                    onSocialMediaChange = { isSocialMediaBlockingEnabled = it; prefs.isSocialMediaBlockingEnabled = it; scheduleFilterRecompile() },
                    isGoogleSignIn = isGoogleSignInAllowed,
                    onGoogleSignInChange = { isGoogleSignInAllowed = it; prefs.isGoogleSignInBlockedGlobal = !it },
                    isFacebook = isFacebookAllowed,
                    onFacebookChange = { isFacebookAllowed = it; prefs.allowFacebookLogins = it; scheduleFilterRecompile() },
                    isTwitter = isTwitterAllowed,
                    onTwitterChange = { isTwitterAllowed = it; prefs.allowTwitterEmbeds = it; scheduleFilterRecompile() },
                    isLinkedIn = isLinkedInAllowed,
                    onLinkedInChange = { isLinkedInAllowed = it; prefs.allowLinkedInEmbeds = it; scheduleFilterRecompile() },

                    // DNS & Privacy
                    isSecureDns = isSecureDnsEnabled,
                    onSecureDnsChange = { isSecureDnsEnabled = it; prefs.isSecureDnsEnabled = it },
                    dnsProviderText = getDnsDisplayName(secureDnsProvider),
                    onDnsProviderClick = { showDnsProviderPicker = true },
                    isBlockAppBanner = isBlockAppBannerEnabled,
                    onBlockAppBannerChange = { isBlockAppBannerEnabled = it; prefs.isBlockAppBannerEnabled = it; scheduleFilterRecompile() },
                    isDoNotTrack = isDoNotTrackEnabled,
                    onDoNotTrackChange = { isDoNotTrackEnabled = it; prefs.isDoNotTrackEnabled = it }
                )

                if (showHttpsModePicker) {
                    SingleChoiceBottomSheet(
                        title = "HTTPS Mode",
                        options = listOf("When Possible (Upgrade HTTP)", "Strict (HTTPS Only)", "Disabled"),
                        selectedIndex = when (httpsUpgradeMode) {
                            BrowserPreferences.HTTPS_MODE_STRICT -> 1
                            BrowserPreferences.HTTPS_MODE_DISABLED -> 2
                            else -> 0
                        },
                        onSelect = { idx ->
                            httpsUpgradeMode = when (idx) {
                                1 -> BrowserPreferences.HTTPS_MODE_STRICT
                                2 -> BrowserPreferences.HTTPS_MODE_DISABLED
                                else -> BrowserPreferences.HTTPS_MODE_WHEN_POSSIBLE
                            }
                            prefs.httpsUpgradeMode = httpsUpgradeMode
                            showHttpsModePicker = false
                        },
                        onDismiss = { showHttpsModePicker = false }
                    )
                }

                if (showCookieModePicker) {
                    SingleChoiceBottomSheet(
                        title = "Cookie Blocking Mode",
                        options = listOf("Block 3rd-Party Cookies (Recommended)", "Allow All Cookies", "Block All Cookies"),
                        selectedIndex = when (cookieMode) {
                            BrowserPreferences.COOKIE_BLOCK_NONE -> 1
                            BrowserPreferences.COOKIE_BLOCK_ALL -> 2
                            else -> 0
                        },
                        onSelect = { idx ->
                            cookieMode = when (idx) {
                                1 -> BrowserPreferences.COOKIE_BLOCK_NONE
                                2 -> BrowserPreferences.COOKIE_BLOCK_ALL
                                else -> BrowserPreferences.COOKIE_BLOCK_THIRD_PARTY
                            }
                            prefs.cookieBlockingMode = cookieMode
                            showCookieModePicker = false
                        },
                        onDismiss = { showCookieModePicker = false }
                    )
                }

                if (showDnsProviderPicker) {
                    DnsProviderBottomSheet(
                        currentProviderUrl = secureDnsProvider,
                        currentCustomUrl = prefs.customDnsUrl,
                        onSelectProvider = { selectedUrl, isCustom ->
                            secureDnsProvider = selectedUrl
                            prefs.secureDnsProvider = selectedUrl
                            if (isCustom) {
                                prefs.customDnsUrl = selectedUrl
                            }
                            showDnsProviderPicker = false
                        },
                        onDismiss = { showDnsProviderPicker = false }
                    )
                }

                if (showClearOnExitPicker) {
                    ClearOnExitSheet(
                        prefs = prefs,
                        onDismiss = { showClearOnExitPicker = false },
                        onUpdated = {
                            isClearOnExitEnabled = prefs.isClearOnExitEnabled
                            clearOnExitSummary = prefs.getClearOnExitSummary(this@ShieldsActivity)
                        }
                    )
                }

                if (showManageBlockedElementsSheet) {
                    ManageBlockedElementsSheet(
                        prefs = prefs,
                        onDismiss = { showManageBlockedElementsSheet = false },
                        onUpdated = { updateBlockedElementsSummary() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadState()
    }

    private fun updateBlockedElementsSummary() {
        val map = prefs.getAllDomainsWithCustomBlockedRules()
        val siteCount = map.size
        val ruleCount = map.values.sumOf { it.size }
        blockedElementsSummary = if (siteCount == 0) {
            "No websites with blocked elements"
        } else {
            "$siteCount ${if (siteCount == 1) "website" else "websites"} ($ruleCount ${if (ruleCount == 1) "element" else "elements"} blocked) • Tap to restore"
        }
    }

    private fun loadState() {
        isAdBlockEnabled = prefs.isAdBlockEnabled

        isAmpRedirectEnabled = prefs.isAutoRedirectAmpEnabled
        isTrackingRedirectEnabled = prefs.isAutoRedirectTrackingUrlsEnabled
        httpsUpgradeMode = prefs.httpsUpgradeMode

        isGlobalScriptBlocked = prefs.isGlobalScriptBlockingEnabled
        cookieMode = prefs.cookieBlockingMode
        isClearOnExitEnabled = prefs.isClearOnExitEnabled
        clearOnExitSummary = prefs.getClearOnExitSummary(this)

        isFingerprintEnabled = prefs.isFingerprintProtectionEnabled
        isFingerprintLangEnabled = prefs.isFingerprintLangEnabled
        isWebRtcProtected = prefs.isWebRtcProtectedGlobal

        isBlockElementEnabled = prefs.isBlockElementEnabled
        isElementInPrivateEnabled = prefs.isElementBlockingInPrivateEnabled
        updateBlockedElementsSummary()

        isSocialMediaBlockingEnabled = prefs.isSocialMediaBlockingEnabled
        isGoogleSignInAllowed = !prefs.isGoogleSignInBlockedGlobal
        isFacebookAllowed = prefs.allowFacebookLogins
        isTwitterAllowed = prefs.allowTwitterEmbeds
        isLinkedInAllowed = prefs.allowLinkedInEmbeds

        isSecureDnsEnabled = prefs.isSecureDnsEnabled
        secureDnsProvider = prefs.secureDnsProvider

        isBlockAppBannerEnabled = prefs.isBlockAppBannerEnabled
        isDoNotTrackEnabled = prefs.isDoNotTrackEnabled
    }

    private fun getDnsDisplayName(url: String): String {
        return when (url) {
            DnsProviderPickerBottomSheet.DNS_CLOUDFLARE -> "Cloudflare (1.1.1.1)"
            DnsProviderPickerBottomSheet.DNS_GOOGLE -> "Google (8.8.8.8)"
            DnsProviderPickerBottomSheet.DNS_NEXTDNS -> "NextDNS"
            DnsProviderPickerBottomSheet.DNS_QUAD9 -> "Quad9 (9.9.9.9)"
            DnsProviderPickerBottomSheet.DNS_ADGUARD -> "AdGuard DNS"
            else -> if (url.isNotBlank() && url.startsWith("https://", ignoreCase = true)) {
                url
            } else {
                "Custom URL"
            }
        }
    }
}

private data class ShieldsPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color
)

private val ShieldsLightPalette = ShieldsPalette(
    background = Color(0xFFFEE2D8),
    card = Color(0xFFFFF8F6),
    text = Color(0xFF271812),
    icon = Color(0xFFA33E00),
    section = Color(0xFF584239)
)

private val ShieldsDarkPalette = ShieldsPalette(
    background = Color(0xFF362620),
    card = Color(0xFF47352E),
    text = Color(0xFFF9DDD2),
    icon = Color(0xFFFFB596),
    section = Color(0xFFDFC0B4)
)

private data class ShieldsItem(
    val title: String,
    val icon: ImageVector,
    val subtitle: String? = null,
    val onClick: (() -> Unit)? = null,
    val switchState: Boolean? = null,
    val onSwitchChange: ((Boolean) -> Unit)? = null
)

@Composable
fun ShieldsScreen(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    isAdBlock: Boolean,
    onAdBlockChange: (Boolean) -> Unit,
    onFilterListsClick: () -> Unit,
    isAmpRedirect: Boolean,
    onAmpRedirectChange: (Boolean) -> Unit,
    isTrackingRedirect: Boolean,
    onTrackingRedirectChange: (Boolean) -> Unit,
    httpsModeText: String,
    onHttpsModeClick: () -> Unit,
    isGlobalScriptBlocked: Boolean,
    onGlobalScriptBlockedChange: (Boolean) -> Unit,
    onManageUserScriptsClick: () -> Unit,
    cookieModeText: String,
    onCookieModeClick: () -> Unit,
    clearOnExitSummary: String,
    onClearOnExitClick: () -> Unit,
    isFingerprint: Boolean,
    onFingerprintChange: (Boolean) -> Unit,
    isFingerprintLang: Boolean,
    onFingerprintLangChange: (Boolean) -> Unit,
    isWebRtc: Boolean,
    onWebRtcChange: (Boolean) -> Unit,
    isBlockElement: Boolean,
    onBlockElementChange: (Boolean) -> Unit,
    isElementInPrivate: Boolean,
    onElementInPrivateChange: (Boolean) -> Unit,
    blockedElementsSummary: String,
    onManageBlockedElementsClick: () -> Unit,
    isSocialMedia: Boolean,
    onSocialMediaChange: (Boolean) -> Unit,
    isGoogleSignIn: Boolean,
    onGoogleSignInChange: (Boolean) -> Unit,
    isFacebook: Boolean,
    onFacebookChange: (Boolean) -> Unit,
    isTwitter: Boolean,
    onTwitterChange: (Boolean) -> Unit,
    isLinkedIn: Boolean,
    onLinkedInChange: (Boolean) -> Unit,
    isSecureDns: Boolean,
    onSecureDnsChange: (Boolean) -> Unit,
    dnsProviderText: String,
    onDnsProviderClick: () -> Unit,
    isBlockAppBanner: Boolean,
    onBlockAppBannerChange: (Boolean) -> Unit,
    isDoNotTrack: Boolean,
    onDoNotTrackChange: (Boolean) -> Unit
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
            ShieldsPalette(
                background = scheme.surfaceContainerHigh,
                card = scheme.surfaceBright,
                text = scheme.onSurface,
                icon = scheme.primary,
                section = scheme.onSurfaceVariant
            )
        } else if (darkTheme) {
            ShieldsDarkPalette
        } else {
            ShieldsLightPalette
        }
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
        "Trackers & Ads" to listOf(
            ShieldsItem(
                title = "Manta Shields (AdBlock)",
                subtitle = "Block ads, malicious trackers, and popups natively via Brave adblock-rust",
                icon = Icons.Default.Shield,
                switchState = isAdBlock,
                onSwitchChange = onAdBlockChange
            ),
            ShieldsItem(
                title = "Content Filter Lists & Rules",
                subtitle = "Manage EasyList, EasyPrivacy, uBlock filters, and custom rules",
                icon = Icons.Default.FilterList,
                onClick = onFilterListsClick
            )
        ),
        "Connections & HTTPS" to listOf(
            ShieldsItem(
                title = "Auto-Redirect AMP Pages",
                subtitle = "Bypass Google AMP cache to load canonical websites directly",
                icon = Icons.Default.Https,
                switchState = isAmpRedirect,
                onSwitchChange = onAmpRedirectChange
            ),
            ShieldsItem(
                title = "De-AMP Tracking Links",
                subtitle = "Strip click-tracking query parameters from outgoing URLs",
                icon = Icons.Default.Security,
                switchState = isTrackingRedirect,
                onSwitchChange = onTrackingRedirectChange
            ),
            ShieldsItem(
                title = "HTTPS Upgrade Mode",
                subtitle = httpsModeText,
                icon = Icons.Default.Https,
                onClick = onHttpsModeClick
            )
        ),
        "Scripts & Extensions" to listOf(
            ShieldsItem(
                title = "Block All JavaScript",
                subtitle = "Disable JavaScript execution globally (can break interactive web pages)",
                icon = Icons.Default.Code,
                switchState = isGlobalScriptBlocked,
                onSwitchChange = onGlobalScriptBlockedChange
            ),
            ShieldsItem(
                title = "User Scripts Manager",
                subtitle = "Inject custom Tampermonkey & Violentmonkey scripts into web pages",
                icon = Icons.Default.Code,
                onClick = onManageUserScriptsClick
            )
        ),
        "Cookies & Data Retention" to listOf(
            ShieldsItem(
                title = "Cookie Blocking Policy",
                subtitle = cookieModeText,
                icon = Icons.Default.Security,
                onClick = onCookieModeClick
            ),
            ShieldsItem(
                title = "Clear Data on Exit",
                subtitle = clearOnExitSummary,
                icon = Icons.Default.Shield,
                onClick = onClearOnExitClick
            )
        ),
        "Fingerprinting & Device Protection" to listOf(
            ShieldsItem(
                title = "Fingerprinting Protection",
                subtitle = "Randomize canvas, audio context, and hardware sensor signatures",
                icon = Icons.Default.Security,
                switchState = isFingerprint,
                onSwitchChange = onFingerprintChange
            ),
            ShieldsItem(
                title = "Language Fingerprint Protection",
                subtitle = "Standardize navigator.languages to mask regional device identity",
                icon = Icons.Default.Security,
                switchState = isFingerprintLang,
                onSwitchChange = onFingerprintLangChange
            ),
            ShieldsItem(
                title = "WebRTC IP Leak Protection",
                subtitle = "Prevent local and public IP discovery during WebRTC calls",
                icon = Icons.Default.Shield,
                switchState = isWebRtc,
                onSwitchChange = onWebRtcChange
            )
        ),
        "Element Blocking" to listOf(
            ShieldsItem(
                title = "Cosmetic Element Blocking",
                subtitle = "Collapse ad placeholders and empty banners cleanly",
                icon = Icons.Default.FilterList,
                switchState = isBlockElement,
                onSwitchChange = onBlockElementChange
            ),
            ShieldsItem(
                title = "Element Blocking in Private Tabs",
                subtitle = "Apply cosmetic hides in incognito browsing sessions",
                icon = Icons.Default.FilterList,
                switchState = isElementInPrivate,
                onSwitchChange = onElementInPrivateChange
            ),
            ShieldsItem(
                title = "Manage Blocked Elements",
                subtitle = blockedElementsSummary,
                icon = Icons.Default.FilterList,
                onClick = onManageBlockedElementsClick
            )
        ),
        "Social Media Trackers & Logins" to buildList {
            add(
                ShieldsItem(
                    title = "Block Social Trackers",
                    subtitle = "Block third-party social buttons and cross-site telemetry",
                    icon = Icons.Default.Shield,
                    switchState = isSocialMedia,
                    onSwitchChange = onSocialMediaChange
                )
            )
            if (isSocialMedia) {
                add(
                    ShieldsItem(
                        title = "Allow Google Sign-In",
                        subtitle = "Permit Google authentication dialogs on external sites",
                        icon = Icons.Default.Security,
                        switchState = isGoogleSignIn,
                        onSwitchChange = onGoogleSignInChange
                    )
                )
                add(
                    ShieldsItem(
                        title = "Allow Facebook Logins",
                        subtitle = "Permit Facebook login SDK dialogs",
                        icon = Icons.Default.Security,
                        switchState = isFacebook,
                        onSwitchChange = onFacebookChange
                    )
                )
                add(
                    ShieldsItem(
                        title = "Allow Twitter / X Embeds",
                        subtitle = "Display embedded tweets in articles",
                        icon = Icons.Default.Security,
                        switchState = isTwitter,
                        onSwitchChange = onTwitterChange
                    )
                )
                add(
                    ShieldsItem(
                        title = "Allow LinkedIn Embeds",
                        subtitle = "Display embedded LinkedIn posts",
                        icon = Icons.Default.Security,
                        switchState = isLinkedIn,
                        onSwitchChange = onLinkedInChange
                    )
                )
            }
        },
        "Secure DNS (DNS over HTTPS)" to buildList {
            add(
                ShieldsItem(
                    title = "Enable Secure DNS",
                    subtitle = "Encrypt domain queries with DNS over HTTPS (DoH)",
                    icon = Icons.Default.Dns,
                    switchState = isSecureDns,
                    onSwitchChange = onSecureDnsChange
                )
            )
            if (isSecureDns) {
                add(
                    ShieldsItem(
                        title = "DNS Provider",
                        subtitle = dnsProviderText,
                        icon = Icons.Default.Dns,
                        onClick = onDnsProviderClick
                    )
                )
            }
        },
        "Privacy Flags" to listOf(
            ShieldsItem(
                title = "Block 'Open in App' Banners",
                subtitle = "Defuse annoying prompts asking to open native apps like Reddit or Quora",
                icon = Icons.Default.Shield,
                switchState = isBlockAppBanner,
                onSwitchChange = onBlockAppBannerChange
            ),
            ShieldsItem(
                title = "Send 'Do Not Track' Request",
                subtitle = "Include DNT: 1 header with outgoing HTTP requests",
                icon = Icons.Default.Security,
                switchState = isDoNotTrack,
                onSwitchChange = onDoNotTrackChange
            )
        )
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        ShieldsTopBar(
            palette = palette,
            title = "Shields & Privacy",
            onBack = onBackClick,
            onClose = onBackClick
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            sections.forEach { (title, items) ->
                ShieldsSectionHeader(title, palette)
                ShieldsGroup(items, palette)
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun ShieldsTopBar(
    palette: ShieldsPalette,
    title: String,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShieldsBarButton(R.drawable.brave_settings_arrow_left, "Navigate up", palette.text, onBack, 56)
        Text(
            title,
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        ShieldsBarButton(R.drawable.brave_settings_close, "Close settings", palette.text, onClose, 48)
    }
}

@Composable
private fun ShieldsBarButton(icon: Int, label: String, tint: Color, onClick: () -> Unit, size: Int) {
    IconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(painterResource(icon), label, Modifier.size(24.dp), tint = tint)
    }
}

@Composable
private fun ShieldsSectionHeader(title: String, palette: ShieldsPalette) {
    Spacer(Modifier.height(18.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(35.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(title, color = palette.section, fontSize = 14.sp, lineHeight = 19.sp)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ShieldsGroup(items: List<ShieldsItem>, palette: ShieldsPalette) {
    Column(
        Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEachIndexed { index, item ->
            ShieldsRow(
                item = item,
                palette = palette,
                topRadius = if (index == 0) 16.dp else 4.dp,
                bottomRadius = if (index == items.lastIndex) 16.dp else 4.dp
            )
        }
    }
}

@Composable
private fun ShieldsRow(
    item: ShieldsItem,
    palette: ShieldsPalette,
    topRadius: Dp,
    bottomRadius: Dp
) {
    val switchState = item.switchState
    val rowClick: (() -> Unit)? = when {
        item.onClick != null -> item.onClick
        switchState != null && item.onSwitchChange != null -> {
            { item.onSwitchChange.invoke(!switchState) }
        }
        else -> null
    }

    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(palette.card)
            .then(
                if (rowClick != null) {
                    Modifier.clickable(onClick = rowClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(item.icon, null, Modifier.size(24.dp), tint = palette.icon)
        Spacer(Modifier.width(32.dp))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                item.title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            item.subtitle?.let {
                Text(
                    it,
                    color = palette.section,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (switchState != null && item.onSwitchChange != null) {
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = switchState,
                onCheckedChange = item.onSwitchChange,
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleChoiceBottomSheet(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )

            CardContainer {
                options.forEachIndexed { index, option ->
                    RadioPreference(
                        title = option,
                        selected = index == selectedIndex,
                        position = com.onyx.browser.ui.components.groupPositionFor(index, options.size),
                        onClick = { onSelect(index) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
