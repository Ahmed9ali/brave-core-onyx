package com.onyx.browser.ui.browser

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import com.onyx.browser.R
import com.onyx.browser.data.model.SearchSuggestion
import com.onyx.browser.data.model.TabItem
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.data.search.SearchSuggestionRepository
import com.onyx.browser.databinding.ActivityMainBinding
import com.onyx.browser.ui.search.SearchOverlayContent
import com.onyx.browser.ui.search.SearchOverlayState
import com.onyx.browser.ui.search.defaultSearchHistory
import com.onyx.browser.ui.theme.AccentColorManager
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.web.LocalFileLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Encapsulates the search overlay lifecycle, suggestions queries with debounce,
 * clipboard suggestions, webpage info card (share/copy/edit), and toolbar search-mode transitions.
 */
class SearchController(
    private val activity: Activity,
    private val binding: ActivityMainBinding,
    private val preferences: BrowserPreferences,
    private val suggestionRepository: SearchSuggestionRepository,
    private val coroutineScope: CoroutineScope,
    private val getActivePageUrl: () -> String,
    private val getActiveTab: () -> TabItem?,
    private val performSearchOrLoad: (String) -> Unit,
    private val updateAddressBarDisplay: (String) -> Unit,
    private val showSoftKeyboard: () -> Unit,
    private val hideSoftKeyboard: () -> Unit,
    private val isLikelyUrl: (String) -> Boolean
) {

    var isSearchMode: Boolean = false
        private set

    internal val overlayState = mutableStateOf(
        SearchOverlayState(recentSearches = defaultSearchHistory)
    )

    private var suggestionJob: Job? = null

    private var savedTopBarPaddingTop: Int? = null
    private var savedTopBarPaddingBottom: Int? = null
    private var savedTopBarPaddingLeft: Int? = null
    private var savedTopBarPaddingRight: Int? = null
    private var savedTopBarBoxHeight: Int? = null
    private var savedUrlTextSize: Float? = null
    private var savedUrlTextColors: ColorStateList? = null
    private var savedUrlHintColors: ColorStateList? = null

    private fun getActiveTabOrNull(): TabItem? = getActiveTab()

    fun setup() {
        binding.searchOverlayContent.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        binding.searchOverlayContent.setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val accentColor = remember(preferences.accentColorHex, preferences.accentColorPreset) {
                Color(AccentColorManager.getAccentColor(preferences))
            }
            OnyxTheme(darkTheme = isDark, isAmoled = false, accentColor = accentColor) {
                SearchOverlayContent(
                    state = overlayState.value,
                    darkTheme = isDark,
                    accentColor = accentColor,
                    onSuggestionSelected = { submitSuggestion(it) },
                    onTextSelected = { submitText(it) },
                    onTextRefined = { setSearchQuery(it) },
                    onClipboardToggle = { toggleClipboardExpanded() },
                    onClipboardSelected = { submitClipboard() },
                    onPageShare = { shareCurrentPage() },
                    onPageCopy = { copyCurrentPage() },
                    onPageEdit = { editCurrentPage() },
                )
            }
        }
    }

    private fun shareCurrentPage() {
        val url = getActivePageUrl()
        if (url.isNotBlank()) {
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, url)
                type = "text/plain"
            }
            activity.startActivity(Intent.createChooser(sendIntent, activity.getString(R.string.share)))
        }
    }

    private fun copyCurrentPage() {
        val url = getActivePageUrl()
        if (url.isNotBlank()) {
            val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText("URL", url)
            clipboard?.setPrimaryClip(clip)
            Toast.makeText(activity, activity.getString(R.string.link_copied), Toast.LENGTH_SHORT).show()
        }
    }

    private fun editCurrentPage() {
        val url = getActivePageUrl()
        if (url.isNotBlank()) {
            val cleanUrl = if (LocalFileLoader.isLocalFile(activity, url)) {
                try {
                    val parsed = Uri.parse(url)
                    if (parsed.scheme == "file" && parsed.path != null) parsed.path!! else url
                } catch (_: Exception) {
                    url
                }
            } else {
                url
            }
            setSearchQuery(cleanUrl)
        }
    }

    private fun updateState(transform: (SearchOverlayState) -> SearchOverlayState) {
        overlayState.value = transform(overlayState.value)
    }

    fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || SearchSuggestionRepository.isLikelyDomainOrUrl(trimmed)) return
        updateState { state ->
            val updated = (listOf(trimmed) + state.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) })
                .take(10)
            state.copy(recentSearches = updated)
        }
    }

    private fun setSearchQuery(query: String) {
        binding.etUrl.setText(query)
        binding.etUrl.setSelection(binding.etUrl.text?.length ?: 0)
        binding.etUrl.requestFocus()
        showSoftKeyboard()
    }

    private fun resolveSuggestionTarget(suggestion: SearchSuggestion): String {
        return if (suggestion.isDomain || suggestion.isUrl) {
            val raw = suggestion.queryOrUrl.trim()
            if (raw.startsWith("http://", ignoreCase = true) ||
                raw.startsWith("https://", ignoreCase = true) ||
                raw.startsWith("file://", ignoreCase = true) ||
                raw.startsWith("about:", ignoreCase = true) ||
                raw.startsWith("data:", ignoreCase = true) ||
                raw.startsWith("javascript:", ignoreCase = true)
            ) {
                raw
            } else {
                "https://$raw"
            }
        } else {
            suggestion.queryOrUrl
        }
    }

    private fun submitSuggestion(suggestion: SearchSuggestion) {
        val target = resolveSuggestionTarget(suggestion)
        if (!suggestion.isDomain && !suggestion.isUrl && !suggestion.isBookmark && !suggestion.isHistory) {
            recordSearchQuery(suggestion.title.ifBlank { target })
        }
        performSearchOrLoad(target)
        hideSoftKeyboard()
    }

    private fun submitText(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        recordSearchQuery(trimmed)
        performSearchOrLoad(trimmed)
        hideSoftKeyboard()
    }

    private fun submitClipboard() {
        val text = getResolvedClipboardText()
        if (text.isNullOrBlank()) {
            updateState { it.copy(clipboardAvailable = false, clipboardExpanded = false) }
            return
        }
        updateState {
            it.copy(
                clipboardAvailable = true,
                clipboardText = text,
                clipboardIsLink = looksLikeUrlText(text)
            )
        }
        submitText(text)
    }

    private fun toggleClipboardExpanded() {
        if (overlayState.value.clipboardExpanded) {
            updateState { it.copy(clipboardExpanded = false) }
            return
        }
        val text = getResolvedClipboardText()
        if (!text.isNullOrBlank()) {
            updateState {
                it.copy(
                    clipboardAvailable = true,
                    clipboardText = text,
                    clipboardIsLink = looksLikeUrlText(text),
                    clipboardExpanded = true
                )
            }
        } else {
            updateState { it.copy(clipboardAvailable = false, clipboardExpanded = false) }
        }
    }

    private fun getResolvedClipboardText(): String? {
        val cached = cachedClipboardSuggestion
        if (cached != null && !cached.isClipboardLazy && cached.queryOrUrl.isNotBlank()) {
            return cached.queryOrUrl
        }
        return resolveClipboardText()
    }

    private fun applySearchChrome() {
        val density = activity.resources.displayMetrics.density
        val searchBg = ContextCompat.getColor(activity, R.color.search_page_bg)

        binding.statusBarSpace.setBackgroundColor(searchBg)
        binding.topBar.setBackgroundColor(searchBg)
        binding.topBarBox.setBackgroundResource(R.drawable.bg_search_page_field)

        if (savedTopBarBoxHeight == null) {
            savedTopBarBoxHeight = binding.topBarBox.layoutParams.height
        }
        binding.topBarBox.layoutParams = binding.topBarBox.layoutParams.apply {
            height = (48 * density).toInt()
        }

        if (savedTopBarPaddingTop == null) {
            savedTopBarPaddingTop = binding.topBar.paddingTop
            savedTopBarPaddingBottom = binding.topBar.paddingBottom
            savedTopBarPaddingLeft = binding.topBar.paddingLeft
            savedTopBarPaddingRight = binding.topBar.paddingRight
        }
        val normalVerticalPadding = (8 * density).toInt()
        val extraBottom = ((savedTopBarPaddingBottom ?: normalVerticalPadding) - normalVerticalPadding).coerceAtLeast(0)
        binding.topBar.setPadding(
            savedTopBarPaddingLeft ?: binding.topBar.paddingLeft,
            (4 * density).toInt(),
            savedTopBarPaddingRight ?: binding.topBar.paddingRight,
            (4 * density).toInt() + extraBottom
        )

        if (savedUrlTextSize == null) {
            savedUrlTextSize = binding.etUrl.textSize
            savedUrlTextColors = binding.etUrl.textColors
            savedUrlHintColors = binding.etUrl.hintTextColors
        }
        binding.etUrl.setTextSize(TypedValue.COMPLEX_UNIT_PX, 16f * activity.resources.displayMetrics.scaledDensity)
        binding.etUrl.setTextColor(ContextCompat.getColor(activity, R.color.search_page_text_primary))
        binding.etUrl.setHintTextColor(ContextCompat.getColor(activity, R.color.search_page_text_secondary))
    }

    private fun restoreSearchChrome() {
        binding.statusBarSpace.setBackgroundResource(R.color.home_top_bar_bg)
        binding.topBar.setBackgroundResource(R.color.home_top_bar_bg)
        binding.topBarBox.setBackgroundResource(R.drawable.bg_home_search_pill)

        savedTopBarBoxHeight?.let { height ->
            binding.topBarBox.layoutParams = binding.topBarBox.layoutParams.apply { this.height = height }
        }
        savedTopBarPaddingTop?.let { top ->
            binding.topBar.setPadding(
                savedTopBarPaddingLeft ?: binding.topBar.paddingLeft,
                top,
                savedTopBarPaddingRight ?: binding.topBar.paddingRight,
                savedTopBarPaddingBottom ?: binding.topBar.paddingBottom
            )
        }
        savedUrlTextSize?.let { size ->
            binding.etUrl.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        }
        savedUrlTextColors?.let { binding.etUrl.setTextColor(it) }
        savedUrlHintColors?.let { binding.etUrl.setHintTextColor(it) }

        savedTopBarBoxHeight = null
        savedTopBarPaddingTop = null
        savedTopBarPaddingBottom = null
        savedTopBarPaddingLeft = null
        savedTopBarPaddingRight = null
        savedUrlTextSize = null
        savedUrlTextColors = null
        savedUrlHintColors = null
    }

    fun enterSearchMode() {
        if (isSearchMode) return
        isSearchMode = true

        val lp = binding.topBar.layoutParams as? ViewGroup.MarginLayoutParams
        if (lp != null && (lp.topMargin != 0 || lp.bottomMargin != 0)) {
            lp.topMargin = 0
            lp.bottomMargin = 0
            binding.topBar.layoutParams = lp
        }
        (activity as? com.onyx.browser.MainActivity)?.showToolbar(animated = false)

        // 1. Transform top toolbar into search mode & hide home bottom bar
        binding.flNavAction.visibility = View.GONE
        binding.btnHome.visibility = View.GONE
        binding.llTopActions.visibility = View.GONE
        binding.btnTabSwitcher.visibility = View.GONE
        binding.btnMenu.visibility = View.GONE
        binding.ivSslLock.visibility = View.GONE
        binding.homeBottomBar.visibility = View.GONE

        applySearchChrome()

        // 2. Open Search Overlay Page & strictly hide bottom Tab Group bar in search mode
        binding.searchOverlay.visibility = View.VISIBLE
        binding.tabGroupBottomBar.visibility = View.GONE

        updateState {
            it.copy(
                query = "",
                suggestions = emptyList(),
                clipboardExpanded = false,
                clipboardText = null
            )
        }

        // 3. Configure Current Webpage Card under search bar
        updateCurrentPageCard(getActivePageUrl())

        // Clean search bar for fresh input as requested
        binding.etUrl.setText("")
        binding.etUrl.hint = activity.getString(R.string.search_or_type_url)
        binding.btnClearUrl.visibility = View.GONE
        binding.btnQrScanner.visibility = View.VISIBLE
        binding.btnVoiceSearch.visibility = View.VISIBLE
        binding.btnAutomation.visibility = View.GONE

        // 4. Focus search bar & show keyboard
        val isIncognito = getActiveTabOrNull()?.isIncognito == true
        if (isIncognito) {
            binding.etUrl.imeOptions = binding.etUrl.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        } else {
            binding.etUrl.imeOptions = binding.etUrl.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING.inv()
        }
        binding.etUrl.requestFocus()
        showSoftKeyboard()

        // 5. Inject clipboard suggestion if available
        val clipboardOpt = getClipboardSuggestion(forceRefresh = true)
        syncClipboardState(clipboardOpt)
    }

    fun exitSearchMode() {
        if (!isSearchMode) return
        isSearchMode = false
        cachedClipboardSuggestion = null

        suggestionJob?.cancel()

        // 1. Restore top search bar (without Home, Tabs, 3-Dots) and show bottom navigation bar
        binding.flNavAction.visibility = View.GONE
        binding.btnHome.visibility = View.GONE
        binding.llTopActions.visibility = View.GONE
        binding.btnTabSwitcher.visibility = View.GONE
        binding.btnMenu.visibility = View.GONE
        binding.homeBottomBar.visibility = View.VISIBLE
        binding.btnClearUrl.visibility = View.GONE
        binding.btnQrScanner.visibility = View.GONE
        // Mic is only shown inside the search bar while in search mode
        binding.btnVoiceSearch.visibility = View.GONE

        restoreSearchChrome()

        // 2. Hide search overlay & restore bottom Tab Group bar
        binding.searchOverlay.visibility = View.GONE
        binding.tabGroupBottomBar.visibility = View.VISIBLE
        updateState {
            SearchOverlayState(recentSearches = it.recentSearches)
        }

        // 3. Hide keyboard & clear focus
        hideSoftKeyboard()
        binding.etUrl.clearFocus()

        // 4. Restore address bar host display
        updateAddressBarDisplay(getActivePageUrl())
    }

    fun onQueryTextChanged(text: CharSequence?) {
        val query = text?.toString() ?: ""
        val trimmed = query.trim()
        val hasText = trimmed.isNotEmpty()
        binding.btnClearUrl.visibility = if (hasText) View.VISIBLE else View.GONE
        binding.btnQrScanner.visibility = View.VISIBLE
        binding.btnVoiceSearch.visibility = if (hasText || !isSearchMode) View.GONE else View.VISIBLE

        updateState { it.copy(query = query) }

        if (hasText) {
            fetchSearchSuggestions(trimmed)
        } else {
            suggestionJob?.cancel()
            updateCurrentPageCard(getActivePageUrl())
            updateState { it.copy(suggestions = emptyList()) }
            val clipboardOpt = getClipboardSuggestion()
            syncClipboardState(clipboardOpt)
        }
    }

    fun updateCurrentPageCard(curUrl: String) {
        if (curUrl.isNotBlank()) {
            val isLocal = LocalFileLoader.isLocalFile(activity, curUrl) || LocalFileLoader.isPreviewUrl(curUrl)
            val host = if (isLocal) {
                LocalFileLoader.getDisplayName(activity, LocalFileLoader.parseUri(curUrl))
            } else {
                try {
                    Uri.parse(curUrl).host?.removePrefix("www.") ?: curUrl
                } catch (_: Exception) {
                    curUrl
                }
            }
            val currentTab = getActiveTabOrNull()
            val displayTitle = currentTab?.title?.takeIf {
                it.isNotBlank() && !it.startsWith("data:") && !it.startsWith("net::") && it != "Page Not Available"
            } ?: host
            updateState {
                it.copy(
                    pageUrl = curUrl,
                    pageTitle = displayTitle
                )
            }
        } else {
            updateState {
                it.copy(
                    pageUrl = null,
                    pageTitle = null
                )
            }
        }
    }

    fun fetchSearchSuggestions(query: String) {
        suggestionJob?.cancel()
        val trimmed = query.trim()
        // Require at least 2 chars — single char gives irrelevant results and
        // wastes network bandwidth. Repository enforces the same guard.
        if (trimmed.length < 2) {
            updateState { it.copy(suggestions = emptyList()) }
            return
        }

        // Fast-path: When typing a domain or URL, display it immediately without waiting for debounce
        if (SearchSuggestionRepository.isLikelyDomainOrUrl(trimmed)) {
            val isCompleteUrl = trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("file://", ignoreCase = true)
            val fullNavUrl = if (isCompleteUrl) trimmed else "https://$trimmed"
            val instantDomain = SearchSuggestion(
                title = trimmed,
                queryOrUrl = fullNavUrl,
                isDomain = !isCompleteUrl,
                isUrl = true
            )
            updateState { it.copy(suggestions = listOf(instantDomain)) }
        }

        suggestionJob = coroutineScope.launch {
            // 180ms debounce: highly responsive keystroke feel while preventing request storms
            delay(180)
            val isIncog = getActiveTabOrNull()?.isIncognito == true
            val engine = if (isIncog) preferences.privateSearchEngine else preferences.searchEngine
            val suggestions = suggestionRepository.getSuggestions(
                query = trimmed,
                engine = engine,
                isIncognito = isIncog,
                includeBrowserSuggestions = preferences.isShowHistorySuggestions,
                includeSearchSuggestions = preferences.isSearchSuggestionsEnabled
            )
            if (isSearchMode && binding.etUrl.text?.toString()?.trim() == trimmed) {
                updateState { it.copy(suggestions = suggestions) }
            }
        }
    }

    private fun syncClipboardState(suggestion: SearchSuggestion?) {
        val resolved = suggestion?.takeIf { !it.isClipboardLazy && it.queryOrUrl.isNotBlank() }
        updateState { state ->
            state.copy(
                clipboardAvailable = suggestion != null,
                clipboardText = resolved?.queryOrUrl,
                clipboardIsLink = resolved?.isUrl ?: if (suggestion != null) true else state.clipboardIsLink
            )
        }
    }

    private fun looksLikeUrlText(text: String): Boolean {
        val raw = text.trim()
        if (raw.isEmpty()) return false
        return android.util.Patterns.WEB_URL.matcher(raw).matches() ||
            raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true) ||
            raw.startsWith("www.", ignoreCase = true) ||
            isLikelyUrl(raw)
    }

    private fun cleanUrlForComparison(url: String): String {
        return url.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .trimEnd('/')
    }

    private var cachedClipboardSuggestion: SearchSuggestion? = null
    private var lastClipboardQueryTime: Long = 0L

    /**
     * Resolves the actual clipboard content when the user explicitly taps the clipboard card,
     * eye reveal button, or paste arrow. This triggers Android 12+'s clipboard toast only
     * upon explicit user intent.
     */
    fun resolveClipboardText(): String? {
        try {
            val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
            if (!clipboard.hasPrimaryClip()) return null
            val clipData = clipboard.primaryClip ?: return null
            if (clipData.itemCount > 0) {
                val rawText = clipData.getItemAt(0).text?.toString()?.trim()
                if (!rawText.isNullOrBlank()) {
                    // Suppress if identical to active page URL (Brave/Chromium standard)
                    val activeUrl = getActivePageUrl().trim()
                    if (activeUrl.isNotBlank()) {
                        val cleanActive = cleanUrlForComparison(activeUrl)
                        val cleanRaw = cleanUrlForComparison(rawText)
                        if (cleanActive.equals(cleanRaw, ignoreCase = true)) {
                            cachedClipboardSuggestion = null
                            return null
                        }
                    }

                    val isLink = looksLikeUrlText(rawText)
                    val title = if (isLink) activity.getString(R.string.link_you_copied) else activity.getString(R.string.text_you_copied)
                    val suggestion = SearchSuggestion(
                        title = title,
                        queryOrUrl = rawText,
                        isUrl = isLink,
                        isDomain = isLink && !rawText.startsWith("http://", ignoreCase = true) && !rawText.startsWith("https://", ignoreCase = true),
                        isClipboard = true,
                        isClipboardLazy = false
                    )
                    cachedClipboardSuggestion = suggestion
                    return rawText
                }
            }
        } catch (_: Exception) {}
        return null
    }

    fun getClipboardSuggestion(forceRefresh: Boolean = false): SearchSuggestion? {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedClipboardSuggestion != null && (now - lastClipboardQueryTime < 10_000L)) {
            return cachedClipboardSuggestion
        }
        lastClipboardQueryTime = now
        try {
            val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
            if (!clipboard.hasPrimaryClip()) {
                cachedClipboardSuggestion = null
                return null
            }
            // Check primaryClipDescription only — does NOT trigger Android 12+ privacy toast
            val desc = clipboard.primaryClipDescription ?: run {
                cachedClipboardSuggestion = null
                return null
            }
            if (!desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) && !desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)) {
                cachedClipboardSuggestion = null
                return null
            }

            // If we already resolved the actual text recently, reuse it
            val existing = cachedClipboardSuggestion
            if (existing != null && !existing.isClipboardLazy && existing.queryOrUrl.isNotBlank()) {
                return existing
            }

            // Return clean lazy suggestion (Chromium standard): NO clipboard.primaryClip call, so ZERO toast on search bar open!
            val lazySuggestion = SearchSuggestion(
                title = activity.getString(R.string.link_you_copied),
                queryOrUrl = "",
                isUrl = false,
                isClipboard = true,
                isClipboardLazy = true
            )
            cachedClipboardSuggestion = lazySuggestion
            return lazySuggestion
        } catch (_: Exception) {}
        cachedClipboardSuggestion = null
        return null
    }
}
