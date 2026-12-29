package com.onyx.browser.ui.menu

import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.net.http.SslCertificate
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.DialogFragment
import com.onyx.browser.R
import com.onyx.browser.data.local.AppDatabase
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.components.AppAlertDialog
import com.onyx.browser.ui.home.rememberFavicon
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.web.SiteDataManager
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class PageInfoPage {
    MAIN,
    COOKIES,
    SECURITY
}

class PageInfoBottomSheet @JvmOverloads constructor(
    private val currentUrl: String = "",
    private val sslCertificate: SslCertificate? = null,
    private val isIncognito: Boolean = false
) : DialogFragment() {

    companion object {
        const val TAG = "PageInfoBottomSheet"

        fun newInstance(
            currentUrl: String,
            sslCertificate: SslCertificate? = null,
            isIncognito: Boolean = false
        ): PageInfoBottomSheet = PageInfoBottomSheet(currentUrl, sslCertificate, isIncognito)
    }

    private var page by mutableStateOf(PageInfoPage.MAIN)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (currentUrl.isBlank()) {
            dismissAllowingStateLoss()
        }
    }

    override fun getTheme(): Int = R.style.Theme_OnyxBrowser_PageInfoDialog

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val prefs = BrowserPreferences.getInstance(requireContext())
                val isDark = when (prefs.themeMode) {
                    BrowserPreferences.THEME_DARK -> true
                    BrowserPreferences.THEME_LIGHT -> false
                    else -> isSystemInDarkTheme()
                }
                OnyxTheme(darkTheme = isDark, isAmoled = false) {
                    PageInfoSheetContent(
                        currentUrl = currentUrl,
                        sslCertificate = sslCertificate,
                        isIncognito = isIncognito,
                        page = page,
                        onPageChange = { page = it }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setGravity(Gravity.TOP)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = 0.35f }
        }
        dialog?.setOnKeyListener { _, keyCode, event ->
            val isBack = keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE
            if (isBack && page != PageInfoPage.MAIN) {
                if (event.action == KeyEvent.ACTION_UP) {
                    page = PageInfoPage.MAIN
                }
                true
            } else {
                false
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return super.onCreateDialog(savedInstanceState).apply {
            setCanceledOnTouchOutside(true)
        }
    }
}

@Composable
private fun PageInfoSheetContent(
    currentUrl: String,
    sslCertificate: SslCertificate?,
    isIncognito: Boolean,
    page: PageInfoPage,
    onPageChange: (PageInfoPage) -> Unit
) {
    val actualContext = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { BrowserPreferences.getInstance(actualContext) }
    val uri = remember(currentUrl) {
        try {
            Uri.parse(currentUrl)
        } catch (_: Throwable) {
            null
        }
    }
    val host = remember(uri, currentUrl) {
        uri?.host?.takeIf { it.isNotBlank() }
            ?: prefs.cleanDomain(currentUrl).ifBlank { currentUrl }
    }
    val isHttps = currentUrl.startsWith("https://", ignoreCase = true)
    val favicon = rememberFavicon(currentUrl)

    var cookieMode by remember { mutableStateOf(prefs.cookieBlockingMode) }
    var lastVisited by remember { mutableStateOf<String?>(null) }
    var storedDataBytes by remember { mutableLongStateOf(estimateStoredDataBytes(currentUrl)) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showCertificateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(host, isIncognito) {
        lastVisited = if (isIncognito) {
            null
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val timestamp = AppDatabase.getInstance(actualContext)
                        .historyDao()
                        .getLastVisitTimeForHost(host)
                    timestamp?.let { formatLastVisited(it) }
                } catch (_: Throwable) {
                    null
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            PageInfoHeader(host = host, favicon = favicon)

            when (page) {
                PageInfoPage.MAIN -> {
                    PageInfoActionRow(
                        icon = Icons.Default.Lock,
                        title = if (isHttps) "Connection is secure" else "Connection is not secure",
                        onClick = { onPageChange(PageInfoPage.SECURITY) }
                    )
                    PageInfoDivider()
                    PageInfoActionRow(
                        icon = Icons.Default.Cookie,
                        title = "Cookies and site data",
                        subtitle = cookieSummary(cookieMode),
                        onClick = { onPageChange(PageInfoPage.COOKIES) }
                    )
                    if (lastVisited != null) {
                        PageInfoDivider()
                        PageInfoActionRow(
                            icon = Icons.Default.History,
                            title = lastVisited.orEmpty(),
                            onClick = null
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PageInfoPage.COOKIES -> {
                    PageInfoSubpageHeader(
                        title = "Cookies and site data",
                        onBack = { onPageChange(PageInfoPage.MAIN) }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 18.dp)
                    ) {
                        Text(
                            text = "Cookies and other site data are used to remember you, for example to sign you in or to personalize ads. To manage cookies for all sites, see Settings.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showClearDataDialog = true }
                                .heightIn(min = 54.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cookie,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(32.dp))
                            Text(
                                text = formatStoredData(storedDataBytes),
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { showClearDataDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete site data",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        PageInfoDivider()

                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Site not working?",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try allowing third-party cookies, which means less browsing protection but site features are more likely to work as expected.",
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            val thirdPartyAllowed = cookieMode == BrowserPreferences.COOKIE_BLOCK_NONE
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 72.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cookie,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(32.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Third-party cookies",
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (thirdPartyAllowed) "Allowed" else "Blocked",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = thirdPartyAllowed,
                                    onCheckedChange = { allowed ->
                                        val newMode = if (allowed) {
                                            BrowserPreferences.COOKIE_BLOCK_NONE
                                        } else {
                                            BrowserPreferences.COOKIE_BLOCK_THIRD_PARTY
                                        }
                                        prefs.cookieBlockingMode = newMode
                                        cookieMode = newMode
                                    }
                                )
                            }
                        }
                    }
                }

                PageInfoPage.SECURITY -> {
                    PageInfoSubpageHeader(
                        title = "Security",
                        onBack = { onPageChange(PageInfoPage.MAIN) }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHttps) "Connection is secure" else "Connection is not secure",
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isHttps) {
                                        "Your information (for example, passwords or credit card numbers) is private when it is sent to this site. Learn more"
                                    } else {
                                        "Your information is not private when it is sent to this site."
                                    },
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        PageInfoDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = sslCertificate != null) {
                                    if (sslCertificate != null) showCertificateDialog = true
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(24.dp))
                            Text(
                                text = "Certificate details",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = "Open certificate details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }

        if (showClearDataDialog) {
            AppAlertDialog(
                title = "Delete site data?",
                onDismissRequest = { showClearDataDialog = false },
                confirmButtonText = "Delete",
                onConfirm = {
                    showClearDataDialog = false
                    val appContext = actualContext.applicationContext
                    SiteDataManager.clearSiteData(appContext, host) {
                        storedDataBytes = 0L
                        Toast.makeText(appContext, "Site data deleted", Toast.LENGTH_SHORT).show()
                    }
                },
                dismissButtonText = "Cancel",
                isDestructive = true,
                text = {
                    Text("Cookies and other site data for $host will be deleted.")
                }
            )
        }

        if (showCertificateDialog && sslCertificate != null) {
            val issuedTo = sslCertificate.issuedTo?.cName?.takeIf { it.isNotBlank() } ?: host
            val issuedBy = sslCertificate.issuedBy?.cName?.takeIf { it.isNotBlank() } ?: "Unknown"
            val validFrom = sslCertificate.validNotBeforeDate?.let {
                java.text.SimpleDateFormat("MMM d, yyyy", Locale.US).format(it)
            }.orEmpty()
            val validTo = sslCertificate.validNotAfterDate?.let {
                java.text.SimpleDateFormat("MMM d, yyyy", Locale.US).format(it)
            }.orEmpty()
            AppAlertDialog(
                title = "Certificate details",
                onDismissRequest = { showCertificateDialog = false },
                confirmButtonText = "OK",
                onConfirm = { showCertificateDialog = false },
                dismissButtonText = null,
                text = {
                    Text(
                        "Issued to: $issuedTo\n\nIssued by: $issuedBy\n\nValid from: $validFrom\n\nValid until: $validTo"
                    )
                }
            )
        }
    }
}

@Composable
private fun PageInfoHeader(host: String, favicon: androidx.compose.ui.graphics.ImageBitmap?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (favicon != null) {
            Image(
                bitmap = favicon,
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = Icons.Default.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = host,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PageInfoSubpageHeader(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PageInfoActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = if (subtitle == null) 48.dp else 66.dp)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PageInfoDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    )
}

private fun cookieSummary(mode: Int): String = when (mode) {
    BrowserPreferences.COOKIE_BLOCK_NONE -> "Third-party cookies allowed"
    BrowserPreferences.COOKIE_BLOCK_ALL -> "Cookies blocked"
    else -> "Third-party cookies blocked"
}

private fun formatLastVisited(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = (now - timestamp).coerceAtLeast(0L)
    if (diff < TimeUnit.MINUTES.toMillis(1)) {
        return "Last visited just now"
    }
    if (diff < TimeUnit.HOURS.toMillis(1)) {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff).toInt()
        return "Last visited $minutes minute${if (minutes == 1) "" else "s"} ago"
    }
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val visitedDay = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val dayDiff = ((today.timeInMillis - visitedDay.timeInMillis) / TimeUnit.DAYS.toMillis(1)).toInt()
    return when {
        dayDiff <= 0 -> "Last visited today"
        dayDiff == 1 -> "Last visited yesterday"
        else -> "Last visited $dayDiff days ago"
    }
}

private fun estimateStoredDataBytes(url: String): Long {
    return try {
        val cookies = CookieManager.getInstance().getCookie(url).orEmpty()
        cookies.toByteArray().size.toLong()
    } catch (_: Throwable) {
        0L
    }
}

private fun formatStoredData(bytes: Long): String {
    if (bytes <= 0L) return "0 B stored data"
    if (bytes < 1024L) return "$bytes B stored data"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f kB stored data", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB stored data", mb)
}
