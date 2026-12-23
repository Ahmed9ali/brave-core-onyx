package com.onyx.browser.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.onyx.browser.data.model.BookmarkItem
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE isFolder = 0 ORDER BY position ASC, createdAt ASC")
    fun getAllBookmarksFlow(): Flow<List<BookmarkItem>>

    @Query("SELECT * FROM bookmarks ORDER BY position ASC, createdAt ASC")
    fun getAllItemsFlow(): Flow<List<BookmarkItem>>

    @Query("SELECT * FROM bookmarks WHERE isFolder = 0 AND (title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%') ORDER BY position ASC, createdAt ASC")
    fun searchAllBookmarksFlow(query: String): Flow<List<BookmarkItem>>

    @Query("SELECT * FROM bookmarks WHERE parentId = :parentId ORDER BY position ASC, createdAt ASC")
    suspend fun getBookmarksByParent(parentId: Long): List<BookmarkItem>

    @Query("SELECT * FROM bookmarks WHERE parentId = :parentId ORDER BY position ASC, createdAt ASC")
    fun getBookmarksByParentFlow(parentId: Long): Flow<List<BookmarkItem>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllItems(): List<BookmarkItem>

    @Query("SELECT * FROM bookmarks WHERE id = :id LIMIT 1")
    suspend fun getBookmarkById(id: Long): BookmarkItem?

    @Query("SELECT id FROM bookmarks WHERE parentId = :parentId")
    suspend fun getChildIds(parentId: Long): List<Long>

    @Query("SELECT COALESCE(MAX(position), -1) FROM bookmarks WHERE parentId = :parentId")
    suspend fun getMaxPosition(parentId: Long): Int

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun getBookmarkByUrl(url: String): BookmarkItem?

    @Query("SELECT * FROM bookmarks WHERE isFolder = 0 AND (title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%') LIMIT :limit")
    suspend fun searchBookmarks(query: String, limit: Int = 5): List<BookmarkItem>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE url = :url LIMIT 1)")
    suspend fun isBookmarked(url: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(item: BookmarkItem): Long

    @Query("UPDATE bookmarks SET title = :title, url = :url, dateModified = :modifiedAt WHERE id = :id")
    suspend fun updateBookmarkWithDate(id: Long, title: String, url: String, modifiedAt: Long)

    suspend fun updateBookmark(id: Long, title: String, url: String) {
        updateBookmarkWithDate(id, title, url, System.currentTimeMillis())
    }

    @Query("UPDATE bookmarks SET title = :title, dateModified = :modifiedAt WHERE id = :id")
    suspend fun updateBookmarkTitle(id: Long, title: String, modifiedAt: Long = System.currentTimeMillis())

    @Query("UPDATE bookmarks SET parentId = :parentId, position = :position, dateModified = :modifiedAt WHERE id = :id")
    suspend fun moveBookmark(id: Long, parentId: Long, position: Int, modifiedAt: Long = System.currentTimeMillis())

    @Query("UPDATE bookmarks SET position = :position WHERE id = :id")
    suspend fun updateBookmarkPosition(id: Long, position: Int)

    @Query("DELETE FROM bookmarks WHERE parentId = :parentId")
    suspend fun deleteByParentId(parentId: Long)

    @Delete
    suspend fun deleteBookmark(item: BookmarkItem)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
