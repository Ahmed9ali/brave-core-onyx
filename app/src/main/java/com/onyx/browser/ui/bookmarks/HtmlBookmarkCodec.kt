package com.onyx.browser.ui.bookmarks

import com.onyx.browser.data.model.BookmarkItem

/**
 * Brave/Chromium Netscape Bookmark File Format codec.
 * Used for importing and exporting bookmarks from the bookmark manager.
 */
object HtmlBookmarkCodec {

    private val HEADER: String = """
        <!DOCTYPE NETSCAPE-Bookmark-file-1>
        <!-- This is an automatically generated file.
             It will be read and overwritten.
             DO NOT EDIT! -->
        <META HTTP-EQUIV="Content-Type" CONTENT="text/html; charset=UTF-8">
        <TITLE>Bookmarks</TITLE>
        <H1>Bookmarks</H1>
        <DL><p>
    """.trimIndent()

    private const val FOLDER_START = "<DT><H3 ADD_DATE=\""
    private const val LAST_MODIFIED = "\" LAST_MODIFIED=\""
    private const val BOOKMARK_BAR = "\" PERSONAL_TOOLBAR_FOLDER=\"true\">"
    private const val FOLDER_ATTR_END = "\">"
    private const val FOLDER_END = "</H3>"
    private const val FOLDER_CHILDREN = "<DL><p>"
    private const val FOLDER_CHILDREN_END = "</DL><p>"
    private const val BOOKMARK_START = "<DT><A HREF=\""
    private const val ADD_DATE = "\" ADD_DATE=\""
    private const val BOOKMARK_ATTR_END = "\">"
    private const val BOOKMARK_END = "</A>"
    private const val INDENT = 4

    fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    fun escapeAttr(text: String): String = text.replace("\"", "&quot;")

    fun encode(
        bookmarks: List<BookmarkItem>,
        bookmarkBarTitle: String = "Bookmarks Bar",
        childrenProvider: ((BookmarkItem) -> List<BookmarkItem>)? = null,
    ): String {
        val sb = StringBuilder()
        sb.append(HEADER).append("\r\n")

        val barItems = bookmarks.filter { it.parentId == 0L && !it.isFolder }
        val now = System.currentTimeMillis() / 1000
        sb.append("<DT><H3 ADD_DATE=\"$now\" LAST_MODIFIED=\"$now\" PERSONAL_TOOLBAR_FOLDER=\"true\">")
            .append(escapeHtml(bookmarkBarTitle))
            .append("</H3>\r\n")
        sb.append("<DL><p>\r\n")
        barItems.forEach { bookmark ->
            sb.append(encodeBookmark(bookmark, INDENT)).append("\r\n")
        }
        sb.append("</DL><p>\r\n")

        val otherItems = bookmarks.filter { it.parentId == 0L && it.isFolder }
        if (otherItems.isNotEmpty()) {
            sb.append("<DT><H3 ADD_DATE=\"$now\" LAST_MODIFIED=\"$now\">Other Bookmarks</H3>\r\n")
            sb.append("<DL><p>\r\n")
            val visited = mutableSetOf<Long>()
            otherItems.forEach { folder ->
                sb.append(encodeFolder(folder, INDENT, childrenProvider, visited)).append("\r\n")
            }
            sb.append("</DL><p>\r\n")
        }

        sb.append("</DL><p>\r\n")
        return sb.toString()
    }

    private fun encodeBookmark(bookmark: BookmarkItem, indent: Int): String {
        val pad = " ".repeat(indent)
        val addedAt = bookmark.createdAt / 1000
        return "$pad$BOOKMARK_START${escapeAttr(bookmark.url)}$ADD_DATE$addedAt$BOOKMARK_ATTR_END${escapeHtml(bookmark.title)}$BOOKMARK_END"
    }

    private fun encodeFolder(
        folder: BookmarkItem,
        indent: Int,
        childrenProvider: ((BookmarkItem) -> List<BookmarkItem>)?,
        visited: MutableSet<Long>,
    ): String {
        if (!visited.add(folder.id)) return ""
        val pad = " ".repeat(indent)
        val addedAt = folder.createdAt / 1000
        val modifiedAt = folder.dateModified / 1000
        val sb = StringBuilder()
        sb.append(pad)
            .append(FOLDER_START).append(addedAt)
            .append(LAST_MODIFIED).append(modifiedAt)
            .append(FOLDER_ATTR_END)
            .append(escapeHtml(folder.title))
            .append(FOLDER_END).append("\r\n")
        sb.append(pad).append(FOLDER_CHILDREN).append("\r\n")
        val children = childrenProvider?.invoke(folder) ?: emptyList()
        children.forEach { child ->
            if (child.isFolder) {
                sb.append(encodeFolder(child, indent + INDENT, childrenProvider, visited)).append("\r\n")
            } else {
                sb.append(encodeBookmark(child, indent + INDENT)).append("\r\n")
            }
        }
        sb.append(pad).append(FOLDER_CHILDREN_END)
        return sb.toString()
    }

    fun decode(html: String): List<BookmarkItem> {
        val result = mutableListOf<BookmarkItem>()
        var nextId = 1L
        val stack = ArrayDeque<Pair<Long, Int>>()
        var currentParentId = 0L
        var currentPos = 0
        val now = System.currentTimeMillis()

        for (line in html.lines()) {
            val trimmed = line.trim()

            if (trimmed.startsWith("<DT><H3")) {
                val title = extractBetween(trimmed, ">", "</H3>") ?: "Folder"
                val addDate = extractAttribute(trimmed, "ADD_DATE")
                val isBar = trimmed.contains("PERSONAL_TOOLBAR_FOLDER")
                if (!isBar) {
                    val id = nextId++
                    result.add(
                        BookmarkItem(
                            id = id,
                            url = "",
                            title = unescapeHtml(title),
                            createdAt = (addDate?.toLongOrNull() ?: (now / 1000)) * 1000,
                            parentId = currentParentId,
                            position = currentPos++,
                            dateModified = now,
                            isFolder = true,
                        )
                    )
                    stack.addLast(Pair(currentParentId, currentPos))
                    currentParentId = id
                    currentPos = 0
                }
            } else if (trimmed.startsWith("</DL>")) {
                if (stack.isNotEmpty()) {
                    val (parent, pos) = stack.removeLast()
                    currentParentId = parent
                    currentPos = pos
                }
            } else if (trimmed.startsWith("<DT><A")) {
                val href = extractAttribute(trimmed, "HREF") ?: continue
                val title = extractBetween(trimmed, ">", "</A>") ?: href
                val addDate = extractAttribute(trimmed, "ADD_DATE")
                result.add(
                    BookmarkItem(
                        id = nextId++,
                        url = href,
                        title = unescapeHtml(title),
                        createdAt = (addDate?.toLongOrNull() ?: (now / 1000)) * 1000,
                        parentId = currentParentId,
                        position = currentPos++,
                        dateModified = now,
                        isFolder = false,
                    )
                )
            }
        }
        return result
    }

    private fun extractAttribute(line: String, attr: String): String? {
        val pattern = Regex("$attr=\"([^\"]*)\"")
        return pattern.find(line)?.groupValues?.get(1)
    }

    private fun extractBetween(line: String, start: String, end: String): String? {
        val startIdx = line.indexOf(start)
        if (startIdx < 0) return null
        val endIdx = line.indexOf(end, startIdx + start.length)
        if (endIdx < 0) return null
        return line.substring(startIdx + start.length, endIdx)
    }

    fun unescapeHtml(text: String): String {
        return text
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
    }
}
