package com.onyx.browser.data.repository

import android.content.Context
import com.onyx.browser.data.local.AppDatabase
import com.onyx.browser.data.local.BookmarkDao
import com.onyx.browser.data.model.BookmarkItem
import kotlinx.coroutines.flow.Flow

class BookmarkRepository(
    private val bookmarkDao: BookmarkDao
) {
    fun getAllBookmarksFlow(): Flow<List<BookmarkItem>> = bookmarkDao.getAllBookmarksFlow()

    fun getAllItemsFlow(): Flow<List<BookmarkItem>> = bookmarkDao.getAllItemsFlow()

    fun searchBookmarksFlow(query: String): Flow<List<BookmarkItem>> = bookmarkDao.searchAllBookmarksFlow(query)

    suspend fun insertBookmark(item: BookmarkItem): Long = bookmarkDao.insertBookmark(item)

    suspend fun updateBookmark(id: Long, title: String, url: String) = bookmarkDao.updateBookmark(id, title, url)

    suspend fun updateBookmarkTitle(id: Long, title: String) = bookmarkDao.updateBookmarkTitle(id, title)

    suspend fun deleteBookmark(item: BookmarkItem) = bookmarkDao.deleteBookmark(item)

    suspend fun isBookmarked(url: String): Boolean = bookmarkDao.isBookmarked(url)

    suspend fun addBookmark(title: String, url: String, parentId: Long = 0L): Long {
        val now = System.currentTimeMillis()
        val position = bookmarkDao.getMaxPosition(parentId) + 1
        return bookmarkDao.insertBookmark(
            BookmarkItem(
                url = url,
                title = title,
                createdAt = now,
                dateModified = now,
                parentId = parentId,
                position = position
            )
        )
    }

    suspend fun addFolder(title: String, parentId: Long = 0L): Long {
        val now = System.currentTimeMillis()
        val position = bookmarkDao.getMaxPosition(parentId) + 1
        return bookmarkDao.insertBookmark(
            BookmarkItem(
                url = "",
                title = title,
                createdAt = now,
                dateModified = now,
                parentId = parentId,
                position = position,
                isFolder = true
            )
        )
    }

    suspend fun deleteBookmarkTree(id: Long) {
        bookmarkDao.getChildIds(id).forEach { childId -> deleteBookmarkTree(childId) }
        bookmarkDao.deleteById(id)
    }

    suspend fun moveBookmark(id: Long, newParentId: Long, newPosition: Int) {
        val all = bookmarkDao.getAllItems()
        val item = all.firstOrNull { it.id == id } ?: return
        if (newParentId == item.id || isDescendant(all, candidate = newParentId, ancestor = item.id)) return

        val oldParentId = item.parentId
        val oldSiblings = all.filter { it.parentId == oldParentId && it.id != id }
            .sortedWith(compareBy<BookmarkItem> { it.position }.thenBy { it.createdAt })
        oldSiblings.forEachIndexed { index, sibling ->
            bookmarkDao.updateBookmarkPosition(sibling.id, index)
        }
        val newSiblings = all.filter { it.parentId == newParentId && it.id != id }
            .sortedWith(compareBy<BookmarkItem> { it.position }.thenBy { it.createdAt })
            .toMutableList()
        val target = newPosition.coerceIn(0, newSiblings.size)
        newSiblings.add(target, item)
        newSiblings.forEachIndexed { index, sibling ->
            if (sibling.id == id) {
                bookmarkDao.moveBookmark(id, newParentId, index)
            } else {
                bookmarkDao.updateBookmarkPosition(sibling.id, index)
            }
        }
    }

    private fun isDescendant(all: List<BookmarkItem>, candidate: Long, ancestor: Long): Boolean {
        var current = all.firstOrNull { it.id == candidate } ?: return false
        var guard = 0
        while (guard++ < 1000) {
            if (current.parentId == ancestor) return true
            if (current.parentId == 0L) return false
            current = all.firstOrNull { it.id == current.parentId } ?: return false
        }
        return false
    }

    companion object {
        @Volatile
        private var INSTANCE: BookmarkRepository? = null

        fun getInstance(context: Context): BookmarkRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: BookmarkRepository(
                    AppDatabase.getInstance(context.applicationContext).bookmarkDao()
                ).also { INSTANCE = it }
            }
        }
    }
}
