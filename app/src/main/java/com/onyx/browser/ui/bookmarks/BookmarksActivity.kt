package com.onyx.browser.ui.bookmarks

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.onyx.browser.data.model.BookmarkItem
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.ui.viewmodel.BookmarksViewModel

class BookmarksActivity : ComponentActivity() {

    companion object {
        const val EXTRA_URL = "com.onyx.browser.extra.URL"
        const val EXTRA_TITLE = "com.onyx.browser.extra.TITLE"
        const val EXTRA_IS_BOOKMARKLET = "com.onyx.browser.extra.IS_BOOKMARKLET"
        const val EXTRA_ACTION = "com.onyx.browser.extra.ACTION"
        const val EXTRA_OPEN_ADD_DIALOG = "com.onyx.browser.extra.OPEN_ADD_DIALOG"
        const val ACTION_OPEN = "OPEN"
        const val ACTION_OPEN_NEW_TAB = "OPEN_NEW_TAB"
        const val ACTION_OPEN_INCOGNITO = "OPEN_INCOGNITO"
        const val ACTION_RUN_BOOKMARKLET = "RUN_BOOKMARKLET"
    }

    private lateinit var viewModel: BookmarksViewModel
    private lateinit var preferences: BrowserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        viewModel = ViewModelProvider(this)[BookmarksViewModel::class.java]
        preferences = BrowserPreferences.getInstance(this)

        var openAddRequested by mutableStateOf(
            savedInstanceState == null && intent.getBooleanExtra(EXTRA_OPEN_ADD_DIALOG, false)
        )

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }
            val bookmarks by viewModel.items.collectAsState()

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                val view = LocalView.current
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    window.statusBarColor = AndroidColor.TRANSPARENT
                    window.navigationBarColor = AndroidColor.TRANSPARENT
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }

                BookmarkScreen(
                    isDark = isDark,
                    bookmarks = bookmarks,
                    openAddOnStart = openAddRequested,
                    onOpenAddHandled = {
                        openAddRequested = false
                        intent.removeExtra(EXTRA_OPEN_ADD_DIALOG)
                    },
                    onBack = { finish() },
                    onOpenBookmark = { item ->
                        finishWithAction(
                            item = item,
                            action = if (item.isBookmarklet) ACTION_RUN_BOOKMARKLET else ACTION_OPEN,
                            isBookmarklet = item.isBookmarklet
                        )
                    },
                    onOpenInNewTab = { item ->
                        finishWithAction(item, ACTION_OPEN_NEW_TAB, isBookmarklet = false)
                    },
                    onOpenIncognito = { item ->
                        finishWithAction(item, ACTION_OPEN_INCOGNITO, isBookmarklet = false)
                    },
                    onCopyLink = { item ->
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("URL", item.url))
                        Toast.makeText(this@BookmarksActivity, "Link copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    onAddBookmark = { title, url, parentId ->
                        viewModel.addBookmark(title, url, parentId)
                    },
                    onUpdateBookmark = { id, title, url ->
                        viewModel.updateBookmark(id, title, url)
                    },
                    onAddFolder = { title, parentId ->
                        viewModel.addFolder(title, parentId)
                    },
                    onUpdateFolder = { id, title ->
                        viewModel.updateFolder(id, title)
                    },
                    onDeleteBookmark = { item ->
                        viewModel.deleteBookmark(item)
                    },
                    onDeleteBookmarks = { ids ->
                        viewModel.deleteBookmarks(ids)
                    },
                    onMoveBookmark = { id, parentId, position ->
                        viewModel.moveBookmark(id, parentId, position)
                    },
                    onImportHtml = { html ->
                        viewModel.importHtml(html) { message ->
                            Toast.makeText(this@BookmarksActivity, message, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onExport = {
                        viewModel.exportHtml { message ->
                            Toast.makeText(this@BookmarksActivity, message, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onToast = { message ->
                        Toast.makeText(this@BookmarksActivity, message, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    private fun finishWithAction(item: BookmarkItem, action: String, isBookmarklet: Boolean) {
        val resultIntent = Intent().apply {
            putExtra(EXTRA_URL, item.url)
            putExtra(EXTRA_TITLE, item.title)
            putExtra(EXTRA_IS_BOOKMARKLET, isBookmarklet)
            putExtra(EXTRA_ACTION, action)
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }
}
