package com.onyx.browser.ui.browser

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.LifecycleCoroutineScope
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.roundToLong
import com.onyx.browser.MainActivity
import com.onyx.browser.R
import com.onyx.browser.data.local.AppDatabase
import com.onyx.browser.data.model.ShortcutItem
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.databinding.ActivityMainBinding
import com.onyx.browser.ui.common.SearchEngineIconHelper
import com.onyx.browser.ui.home.AdjustQuickActionsBottomSheet
import com.onyx.browser.ui.home.EditShortcutDialog
import com.onyx.browser.ui.home.ManageShortcutsBottomSheet
import com.onyx.browser.ui.home.ShortcutsAdapter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val homeWallpapers = listOf(
    R.drawable.bg_ntp_sebastian,
    R.drawable.bg_ntp_steve,
    R.drawable.bg_ntp_alexander,
    R.drawable.bg_ntp_mariano,
    R.drawable.bg_ntp_nik,
    R.drawable.bg_ntp_ahmet,
    R.drawable.bg_ntp_queensland
)

/**
 * Manages the browser home screen shortcuts grid, drag-and-drop reordering,
 * shortcut add/edit dialogs, quick actions, and incognito branding state.
 */
class HomeScreenController(
    private val activity: MainActivity,
    private val binding: ActivityMainBinding,
    private val preferences: BrowserPreferences,
    private val coroutineScope: LifecycleCoroutineScope,
    private val onNavigateToUrl: (String) -> Unit
) {
    lateinit var shortcutsAdapter: ShortcutsAdapter
        private set

    private var isDragging = false
    private var statsHidden = false
    private var bookmarkedUrls: Set<String> = emptySet()
    private var bookmarkPopupWindow: PopupWindow? = null
    private var lastBookmarkIconState: Boolean? = null
    private var lastBookmarkIsWebPage: Boolean? = null
    private var lastBookmarkAccentHex: String? = null
    private var currentWallpaperIndex = 0
    private val wallpaperIndexByTabId = mutableMapOf<String, Int>()

    fun setup() {
        setupQuickActions()
        setupShortcuts()
        setupPrivacyStats()
        setupHomeBottomBar()
        observeBookmarkState()
        binding.homeLayout.tvIncognitoLearnMore.setOnClickListener {
            onNavigateToUrl("https://support.brave.com/hc/en-us/articles/360018185612")
        }
        applyNormalHomeChrome()
    }

    /**
     * Unified browser chrome: the search bar removes Home, Tabs, and 3-Dots (keeping only the search/URL field,
     * plus the Back button while actively searching), while the bottom navigation bar displays
     * Home, Bookmark, Search, Tabs, and 3-Dots from left to right on both the Home page and WebView.
     */
    private fun setupHomeBottomBar() {
        binding.btnBottomHome.setOnClickListener {
            if (binding.homeLayout.root.visibility == View.VISIBLE) {
                binding.homeLayout.root.smoothScrollTo(0, 0)
                activity.showHomeScreen()
            } else {
                activity.navigateToHomepage()
            }
        }
        binding.btnBottomHome.setOnLongClickListener { binding.btnHome.performLongClick() }
        binding.btnBottomBookmarks.setOnClickListener {
            val currentUrl = getCurrentWebPageUrl()
            if (currentUrl == null) {
                activity.openBookmarks()
            } else {
                binding.btnBottomBookmarks.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                activity.toggleBookmarkForCurrentPage { isNowBookmarked ->
                    applyBottomBookmarkIcon(isBookmarked = isNowBookmarked, isWebPage = true)
                }
            }
        }
        binding.btnBottomBookmarks.setOnLongClickListener {
            showBookmarkQuickMenu(binding.btnBottomBookmarks)
        }
        binding.btnBottomSearch.setOnClickListener { activity.enterSearchMode() }
        binding.btnBottomTabs.setOnClickListener { binding.btnTabSwitcher.performClick() }
        binding.btnBottomTabs.setOnLongClickListener { activity.showTabSwitcherQuickMenu(binding.btnBottomTabs) }
        binding.btnBottomMenu.setOnClickListener { activity.showMenuBottomSheet() }

        binding.tvBottomTabCount.text = binding.tvTabCount.text
        binding.tvTabCount.doAfterTextChanged { binding.tvBottomTabCount.text = it }

        // Keep top search bar actions and bottom navigation bar synchronized across layout passes.
        binding.root.viewTreeObserver.addOnGlobalLayoutListener { syncHomeBars() }
        syncHomeBars()
    }

    private fun observeBookmarkState() {
        coroutineScope.launch {
            AppDatabase.getInstance(activity).bookmarkDao().getAllBookmarksFlow().collectLatest { items ->
                bookmarkedUrls = items.mapTo(HashSet(items.size)) { it.url }
                syncBottomBookmarkState()
            }
        }
        coroutineScope.launch {
            activity.tabManager.activeTab.collectLatest {
                syncBottomBookmarkState()
            }
        }
    }

    private fun getCurrentWebPageUrl(): String? {
        if (binding.homeLayout.root.visibility == View.VISIBLE) return null
        val activeWebView = activity.tabManager.getActiveWebView()
        val activeTab = activity.tabManager.activeTab.value
        return activeWebView?.url?.takeIf { it.isNotBlank() && !it.startsWith("about:blank", ignoreCase = true) }
            ?: activeTab?.url?.takeIf { it.isNotBlank() && !it.startsWith("about:blank", ignoreCase = true) }
    }

    fun syncBottomBookmarkState() {
        val currentUrl = getCurrentWebPageUrl()
        val isWebPage = currentUrl != null
        val isBookmarked = isWebPage && currentUrl in bookmarkedUrls
        applyBottomBookmarkIcon(isBookmarked = isBookmarked, isWebPage = isWebPage)
    }

    private fun applyBottomBookmarkIcon(isBookmarked: Boolean, isWebPage: Boolean) {
        val effectiveBookmarked = isWebPage && isBookmarked
        val currentAccent = preferences.accentColorHex
        if (lastBookmarkIconState == effectiveBookmarked &&
            lastBookmarkIsWebPage == isWebPage &&
            lastBookmarkAccentHex == currentAccent
        ) {
            return
        }
        lastBookmarkIconState = effectiveBookmarked
        lastBookmarkIsWebPage = isWebPage
        lastBookmarkAccentHex = currentAccent

        val btn = binding.btnBottomBookmarks
        if (effectiveBookmarked) {
            btn.setImageResource(R.drawable.ic_bottom_bookmark_checked)
            btn.contentDescription = activity.getString(R.string.bookmark_menu_remove)
            val accentTint = try {
                Color.parseColor(currentAccent)
            } catch (_: Throwable) {
                ContextCompat.getColor(activity, R.color.primary)
            }
            ImageViewCompat.setImageTintList(btn, ColorStateList.valueOf(accentTint))
        } else {
            btn.setImageResource(R.drawable.ic_bottom_bookmark)
            btn.contentDescription = activity.getString(
                if (isWebPage) R.string.bookmark_menu_add else R.string.bookmarks
            )
            val typedValue = TypedValue()
            val resolved = activity.theme.resolveAttribute(android.R.attr.colorControlNormal, typedValue, true)
            val normalTint = if (resolved) {
                if (typedValue.resourceId != 0) {
                    ContextCompat.getColor(activity, typedValue.resourceId)
                } else {
                    typedValue.data
                }
            } else {
                ContextCompat.getColor(activity, R.color.tab_text_primary)
            }
            ImageViewCompat.setImageTintList(btn, ColorStateList.valueOf(normalTint))
        }
    }

    private fun showBookmarkQuickMenu(anchor: View): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        anchor.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        bookmarkPopupWindow?.dismiss()

        val contentView = LayoutInflater.from(activity).inflate(R.layout.popup_bookmark_menu, null)
        val itemAddRemove = contentView.findViewById<View>(R.id.itemAddRemoveBookmark)
        val ivAddRemove = contentView.findViewById<AppCompatImageView>(R.id.ivAddRemoveBookmark)
        val tvAddRemove = contentView.findViewById<TextView>(R.id.tvAddRemoveBookmark)
        val itemViewBookmarks = contentView.findViewById<View>(R.id.itemViewBookmarks)

        val currentUrl = getCurrentWebPageUrl()
        val isWebPage = currentUrl != null
        val isBookmarked = isWebPage && currentUrl in bookmarkedUrls

        if (isBookmarked) {
            ivAddRemove.setImageResource(R.drawable.ic_bookmark_remove)
            tvAddRemove.setText(R.string.bookmark_menu_remove)
        } else {
            ivAddRemove.setImageResource(R.drawable.ic_bookmark_add)
            tvAddRemove.setText(R.string.bookmark_menu_add)
        }

        val density = activity.resources.displayMetrics.density
        val shadowPad = (8 * density).toInt()
        val wrapper = FrameLayout(activity).apply {
            clipChildren = false
            clipToPadding = false
            setPadding(shadowPad, shadowPad, shadowPad, shadowPad)
            addView(contentView)
        }

        wrapper.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val popupWidth = wrapper.measuredWidth
        val popupHeight = wrapper.measuredHeight

        val popup = PopupWindow(
            wrapper,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            elevation = 12f * density
            animationStyle = android.R.style.Animation_Dialog
        }

        itemAddRemove.setOnClickListener {
            popup.dismiss()
            if (isWebPage) {
                activity.toggleBookmarkForCurrentPage { isNowBookmarked ->
                    applyBottomBookmarkIcon(isBookmarked = isNowBookmarked, isWebPage = true)
                }
            } else {
                activity.openBookmarks(openAddDialog = true)
            }
        }

        itemViewBookmarks.setOnClickListener {
            popup.dismiss()
            activity.openBookmarks()
        }

        val loc = IntArray(2)
        anchor.getLocationOnScreen(loc)
        val screenWidth = activity.resources.displayMetrics.widthPixels
        val edgeMargin = (12 * density).toInt()
        val desiredX = loc[0] + (anchor.width / 2) - (popupWidth / 2)
        val maxX = (screenWidth - popupWidth - edgeMargin + shadowPad).coerceAtLeast(edgeMargin - shadowPad)
        val clampedX = desiredX.coerceIn(edgeMargin - shadowPad, maxX)
        val gapAboveBar = (8 * density).toInt()
        val popupY = (loc[1] - popupHeight - gapAboveBar + shadowPad).coerceAtLeast(edgeMargin)

        bookmarkPopupWindow = popup
        popup.showAtLocation(anchor, Gravity.NO_GRAVITY, clampedX, popupY)
        return true
    }

    fun syncHomeBars() {
        val inPip = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
            activity.isInPictureInPictureMode
        val inFullscreen = binding.fullscreenCustomViewContainer.visibility == View.VISIBLE
        if (inPip || inFullscreen) {
            if (binding.homeBottomBar.visibility != View.GONE) {
                binding.homeBottomBar.visibility = View.GONE
            }
            return
        }

        val searching = binding.searchOverlay.visibility == View.VISIBLE
        val showBottom = !searching
        val isHome = binding.homeLayout.root.visibility == View.VISIBLE
        val showHomeChrome = isHome && !searching

        val bottomVis = if (showBottom) View.VISIBLE else View.GONE
        if (binding.homeBottomBar.visibility != bottomVis) {
            binding.homeBottomBar.visibility = bottomVis
        }
        if (binding.ivHomeLion.visibility != if (showHomeChrome) View.VISIBLE else View.GONE) {
            binding.ivHomeLion.visibility = if (showHomeChrome) View.VISIBLE else View.GONE
        }
        if (binding.btnBraveShield.visibility != if (searching) View.GONE else View.VISIBLE) {
            binding.btnBraveShield.visibility = if (searching) View.GONE else View.VISIBLE
        }
        syncBottomBookmarkState()

        if (binding.flNavAction.visibility != View.GONE) binding.flNavAction.visibility = View.GONE
        if (binding.btnHome.visibility != View.GONE) binding.btnHome.visibility = View.GONE
        if (binding.llTopActions.visibility != View.GONE) binding.llTopActions.visibility = View.GONE
        if (binding.btnTabSwitcher.visibility != View.GONE) binding.btnTabSwitcher.visibility = View.GONE
        if (binding.btnMenu.visibility != View.GONE) binding.btnMenu.visibility = View.GONE
    }

    /** Brave-style "Privacy Stats" card: trackers & ads blocked, estimated data and time saved. */
    private fun setupPrivacyStats() {
        val home = binding.homeLayout
        home.btnHideStats.setOnClickListener {
            statsHidden = true
            home.statsCard.visibility = View.GONE
        }
        coroutineScope.launch {
            preferences.blockedRequestsFlow.collectLatest { count ->
                val (blockedValue, blockedUnit) = splitNumber(count)
                home.tvStatBlocked.text = blockedValue
                setStatUnit(home.tvStatBlockedUnit, blockedUnit)

                val (dataValue, dataUnit) = splitBytes(count * BYTES_SAVED_PER_BLOCK)
                home.tvStatData.text = dataValue
                setStatUnit(home.tvStatDataUnit, dataUnit)

                val (timeValue, timeUnit) = splitTime(count * MILLIS_SAVED_PER_BLOCK)
                home.tvStatTime.text = timeValue
                setStatUnit(home.tvStatTimeUnit, timeUnit)
            }
        }
    }

    private fun setStatUnit(view: TextView, unit: String) {
        view.text = unit
        view.visibility = if (unit.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun splitNumber(count: Long): Pair<String, String> {
        var value = count.coerceAtLeast(0).toDouble()
        if (value < 1000.0) return value.roundToLong().toString() to ""
        val suffixes = listOf("K", "M", "B", "T")
        var index = -1
        while (value >= 1000.0 && index < suffixes.lastIndex) {
            value /= 1000.0
            index++
        }
        return trimDecimal(value) to suffixes[index]
    }

    private fun splitBytes(bytes: Long): Pair<String, String> {
        var value = bytes.coerceAtLeast(0).toDouble()
        val units = listOf("B", "KB", "MB", "GB", "TB")
        var index = 0
        while (value >= 1024.0 && index < units.lastIndex) {
            value /= 1024.0
            index++
        }
        if (index == 0) return value.roundToLong().toString() to units[index]
        return trimDecimal(value) to units[index]
    }

    private fun splitTime(millis: Long): Pair<String, String> {
        val seconds = millis.coerceAtLeast(0) / 1000.0
        return when {
            seconds > 86_400.0 -> trimDecimal(seconds / 86_400.0) to "d"
            seconds > 3_600.0 -> trimDecimal(seconds / 3_600.0) to "h"
            seconds > 60.0 -> splitNumber((seconds / 60.0).roundToLong()).let { (v, _) -> v to "m" }
            else -> seconds.roundToLong().toString() to "s"
        }
    }

    private fun trimDecimal(value: Double): String =
        String.format(java.util.Locale.US, "%.1f", value).removeSuffix(".0")

    private companion object {
        // Rough per-request estimates (same ballpark Brave uses)
        const val BYTES_SAVED_PER_BLOCK = 35_000L
        const val MILLIS_SAVED_PER_BLOCK = 40L
    }

    fun setupShortcuts() {
        val home = binding.homeLayout

        shortcutsAdapter = ShortcutsAdapter(
            onShortcutClick = { shortcut ->
                if (shortcut.id == ShortcutItem.ID_ADD_SHORTCUT || shortcut.url == ShortcutItem.URL_ADD_SHORTCUT) {
                    showAddShortcutDialog()
                } else {
                    onNavigateToUrl(shortcut.url)
                }
            }
        )

        home.rvShortcuts.layoutManager = LinearLayoutManager(activity, RecyclerView.HORIZONTAL, false)
        home.rvShortcuts.adapter = shortcutsAdapter
        home.rvShortcuts.itemAnimator = DefaultItemAnimator().apply {
            moveDuration = 180
            changeDuration = 120
        }

        var hasDragged = false
        var draggedShortcut: ShortcutItem? = null

        val touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN or ItemTouchHelper.START or ItemTouchHelper.END,
            0
        ) {
            override fun getDragDirs(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
                val pos = viewHolder.bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION || pos >= shortcutsAdapter.getItems().size) {
                    return 0 // Add button cannot be dragged
                }
                return super.getDragDirs(recyclerView, viewHolder)
            }

            override fun canDropOver(
                recyclerView: RecyclerView,
                current: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val targetPos = target.bindingAdapterPosition
                return targetPos != RecyclerView.NO_POSITION && targetPos < shortcutsAdapter.getItems().size
            }

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.bindingAdapterPosition
                val to = target.bindingAdapterPosition
                if (from != RecyclerView.NO_POSITION && to != RecyclerView.NO_POSITION && to < shortcutsAdapter.getItems().size) {
                    hasDragged = true
                    viewHolder.itemView.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE)
                    return shortcutsAdapter.onItemMove(from, to)
                }
                return false
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}

            override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(viewHolder, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
                    isDragging = true
                    hasDragged = false
                    val pos = viewHolder?.bindingAdapterPosition ?: RecyclerView.NO_POSITION
                    if (pos != RecyclerView.NO_POSITION && pos < shortcutsAdapter.getItems().size) {
                        draggedShortcut = shortcutsAdapter.getItems()[pos]
                    }
                    viewHolder?.itemView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    viewHolder?.itemView?.animate()
                        ?.scaleX(1.12f)
                        ?.scaleY(1.12f)
                        ?.translationZ(16f)
                        ?.setDuration(150)
                        ?.start()
                }
            }

            override fun clearView(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder
            ) {
                super.clearView(recyclerView, viewHolder)
                viewHolder.itemView.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .translationZ(0f)
                    .setDuration(150)
                    .start()

                if (hasDragged) {
                    preferences.saveShortcuts(shortcutsAdapter.getItems())
                }
                // Long-press without movement does nothing: edits live in ManageShortcutsBottomSheet.
                draggedShortcut = null
                hasDragged = false
                isDragging = false
            }
        })
        touchHelper.attachToRecyclerView(home.rvShortcuts)

        coroutineScope.launch {
            preferences.shortcutsFlow.collectLatest { shortcuts ->
                if (!isDragging) {
                    shortcutsAdapter.submitList(shortcuts)
                }
            }
        }
    }

    fun refreshShortcuts() {
        if (::shortcutsAdapter.isInitialized) {
            shortcutsAdapter.submitList(preferences.getShortcuts())
        }
    }

    fun showAddShortcutDialog() {
        if (activity.isFinishing || activity.isDestroyed) return
        val sheet = ManageShortcutsBottomSheet()
        sheet.show(activity.supportFragmentManager, ManageShortcutsBottomSheet.TAG)
    }

    fun showEditShortcutDialog(shortcut: ShortcutItem) {
        if (activity.isFinishing || activity.isDestroyed) return
        val dialog = EditShortcutDialog(shortcut) { updated ->
            preferences.updateShortcut(updated)
            Toast.makeText(activity, R.string.shortcut_updated, Toast.LENGTH_SHORT).show()
        }
        dialog.show(activity.supportFragmentManager, EditShortcutDialog.TAG)
    }

    fun setupQuickActions() {
        // Quick actions are integrated with the home shortcuts grid and ManageShortcutsBottomSheet /
        // AdjustQuickActionsBottomSheet.
    }

    fun showAdjustQuickActionsSheet() {
        if (activity.isFinishing || activity.isDestroyed) return
        val sheet = AdjustQuickActionsBottomSheet()
        sheet.show(activity.supportFragmentManager, AdjustQuickActionsBottomSheet.TAG)
    }

    fun updateIncognitoUI(isIncognito: Boolean) {
        val home = binding.homeLayout
        if (isIncognito) {
            home.statsCard.visibility = View.GONE
            home.shortcutsCard.visibility = View.GONE
            home.incognitoHeader.visibility = View.VISIBLE
            home.root.setBackgroundColor(ContextCompat.getColor(activity, R.color.primitive_private_window_10))
            binding.etUrl.hint = activity.getString(R.string.search_or_type_url)
            binding.etUrl.imeOptions = binding.etUrl.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        } else {
            home.incognitoHeader.visibility = View.GONE
            binding.etUrl.hint = activity.getString(R.string.search_or_type_url)
            binding.etUrl.imeOptions = binding.etUrl.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING.inv()
            applyNormalHomeChrome()
        }
        updateHomeSearchEngineIcon(isIncognito)
    }

    private fun updateHomeSearchEngineIcon(isIncognito: Boolean) {
        val engine = if (isIncognito) preferences.privateSearchEngine else preferences.searchEngine
        binding.ivHomeLion.contentDescription = engine.displayName
        SearchEngineIconHelper.loadSearchEngineIcon(activity, binding.ivHomeLion, engine)
    }

    fun onHomeTabShown(tabId: String?) {
        if (tabId == null) return
        val existing = wallpaperIndexByTabId[tabId]
        if (existing != null) {
            currentWallpaperIndex = existing
            return
        }
        val nextIndex = if (homeWallpapers.size <= 1) {
            0
        } else {
            var candidate = kotlin.random.Random.nextInt(homeWallpapers.size)
            if (candidate == currentWallpaperIndex) {
                candidate = (currentWallpaperIndex + 1 +
                    kotlin.random.Random.nextInt(homeWallpapers.size - 1)) % homeWallpapers.size
            }
            candidate
        }
        wallpaperIndexByTabId[tabId] = nextIndex
        currentWallpaperIndex = nextIndex
    }

    fun applyHomePreview(tabId: String?, isIncognito: Boolean): Int {
        val previousWallpaperIndex = currentWallpaperIndex
        if (!isIncognito) {
            onHomeTabShown(tabId)
        }
        updateIncognitoUI(isIncognito)
        return previousWallpaperIndex
    }

    fun restoreHomePreview(previousWallpaperIndex: Int, isIncognito: Boolean) {
        currentWallpaperIndex = previousWallpaperIndex
        updateIncognitoUI(isIncognito)
    }

    private fun applyNormalHomeChrome() {
        val home = binding.homeLayout
        home.statsCard.visibility =
            if (statsHidden || !preferences.isShowBraveStatsOnNtp) View.GONE else View.VISIBLE
        home.shortcutsCard.visibility =
            if (preferences.isShowShortcutsOnHome) View.VISIBLE else View.GONE
        val showBackgroundImages = preferences.isShowNtpBackgroundImages
        if (showBackgroundImages) {
            val wallpaperRes = homeWallpapers[currentWallpaperIndex.coerceIn(homeWallpapers.indices)]
            home.root.setBackgroundResource(wallpaperRes)
        } else {
            home.root.setBackgroundResource(R.drawable.bg_home_wallpaper)
        }
    }
}
