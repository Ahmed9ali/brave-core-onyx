package com.onyx.browser.ui.viewmodel

import android.app.Application
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.onyx.browser.data.model.BookmarkItem
import com.onyx.browser.data.repository.BookmarkRepository
import com.onyx.browser.ui.bookmarks.HtmlBookmarkCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class BookmarksViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: BookmarkRepository = BookmarkRepository.getInstance(application)
) : AndroidViewModel(application) {

    private val _items = MutableStateFlow<List<BookmarkItem>>(emptyList())
    val items: StateFlow<List<BookmarkItem>> = _items.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllItemsFlow().collectLatest { list ->
                _items.value = list
            }
        }
    }

    fun addBookmark(title: String, url: String, parentId: Long = 0L, onSaved: () -> Unit = {}) {
        runDb({
            repository.addBookmark(
                title = title.ifBlank {
                    if (url.startsWith("javascript:", ignoreCase = true)) "Bookmarklet" else url
                },
                url = url,
                parentId = parentId
            )
        }, onSaved)
    }

    fun addFolder(title: String, parentId: Long = 0L, onSaved: () -> Unit = {}) {
        runDb({
            repository.addFolder(title.trim().ifBlank { "New folder" }, parentId)
        }, onSaved)
    }

    fun updateBookmark(id: Long, title: String, url: String, onSaved: () -> Unit = {}) {
        runDb({
            repository.updateBookmark(
                id = id,
                title = title.ifBlank {
                    if (url.startsWith("javascript:", ignoreCase = true)) "Bookmarklet" else url
                },
                url = url
            )
        }, onSaved)
    }

    fun updateFolder(id: Long, title: String, onSaved: () -> Unit = {}) {
        runDb({
            repository.updateBookmarkTitle(id, title.trim().ifBlank { "New folder" })
        }, onSaved)
    }

    fun deleteBookmark(item: BookmarkItem, onDone: () -> Unit = {}) {
        runDb({ repository.deleteBookmarkTree(item.id) }, onDone)
    }

    fun deleteBookmarks(ids: Set<Long>, onDone: () -> Unit = {}) {
        runDb({
            ids.forEach { id -> repository.deleteBookmarkTree(id) }
        }, onDone)
    }

    fun moveBookmark(id: Long, parentId: Long, position: Int, onDone: () -> Unit = {}) {
        runDb({ repository.moveBookmark(id, parentId, position) }, onDone)
    }

    fun importHtml(html: String, onResult: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO + NonCancellable) {
            val message = try {
                val decoded = HtmlBookmarkCodec.decode(html)
                val idMap = mutableMapOf<Long, Long>()
                decoded.forEach { b ->
                    val realParent = idMap[b.parentId] ?: 0L
                    idMap[b.id] = if (b.isFolder) {
                        repository.addFolder(b.title, realParent)
                    } else {
                        repository.addBookmark(b.title, b.url, realParent)
                    }
                }
                "Bookmarks imported successfully."
            } catch (_: Exception) {
                "Bookmark import failed. Please try again."
            }
            withContext(Dispatchers.Main) { onResult(message) }
        }
    }

    fun exportHtml(onResult: (String) -> Unit) {
        val snapshot = _items.value
        viewModelScope.launch(Dispatchers.IO + NonCancellable) {
            val message = try {
                val html = HtmlBookmarkCodec.encode(
                    bookmarks = snapshot,
                    childrenProvider = { folder ->
                        snapshot.filter { it.parentId == folder.id }
                            .sortedWith(compareBy<BookmarkItem> { it.position }.thenBy { it.createdAt })
                    }
                )
                writeExportFile(html)
            } catch (_: Exception) {
                "Bookmarks export failed. Please try again."
            }
            withContext(Dispatchers.Main) { onResult(message) }
        }
    }

    private fun writeExportFile(html: String): String {
        val context = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "bookmarks.html")
                put(MediaStore.Downloads.MIME_TYPE, "text/html")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri: Uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create download")
            try {
                resolver.openOutputStream(uri)?.use { it.write(html.toByteArray(Charsets.UTF_8)) }
                    ?: throw IllegalStateException("Unable to open download")
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
            return "Bookmarks exported to bookmarks.html"
        }
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val file = File(dir, "bookmarks.html")
        FileOutputStream(file).use { it.write(html.toByteArray(Charsets.UTF_8)) }
        return "Bookmarks exported to ${file.name}"
    }

    private fun runDb(
        block: suspend () -> Unit,
        onDone: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO + NonCancellable) {
            try {
                block()
            } finally {
                withContext(Dispatchers.Main) { onDone() }
            }
        }
    }
}
