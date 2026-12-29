package com.onyx.browser.ui.bookmarks

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.onyx.browser.R
import com.onyx.browser.data.model.BookmarkItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class BookmarkPalette(
    val background: Color,
    val rowSelected: Color,
    val iconBg: Color,
    val title: Color,
    val description: Color,
    val folderIcon: Color,
    val folderSpecialBg: Color,
    val folderSpecialTint: Color,
    val accent: Color,
    val iconTint: Color,
    val searchBg: Color,
    val searchHint: Color,
    val popupBg: Color,
    val popupDivider: Color,
    val rowMenuBg: Color,
    val disabledText: Color,
    val disabledBg: Color,
    val disabledOnBg: Color,
    val checkDisabled: Color,
    val outline: Color,
    val fieldHint: Color,
    val dialogBg: Color,
    val dialogScrim: Color,
)

@Composable
private fun rememberBookmarkPalette(): BookmarkPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        BookmarkPalette(
            background = scheme.background,
            rowSelected = scheme.surfaceContainerHigh,
            iconBg = scheme.surfaceVariant,
            title = scheme.onSurface,
            description = scheme.onSurfaceVariant,
            folderIcon = scheme.outline,
            folderSpecialBg = scheme.primaryContainer,
            folderSpecialTint = scheme.onPrimaryContainer,
            accent = scheme.primary,
            iconTint = scheme.onSurfaceVariant,
            searchBg = scheme.surfaceContainerHighest,
            searchHint = scheme.onSurfaceVariant,
            popupBg = scheme.surfaceContainerHigh,
            popupDivider = scheme.outlineVariant,
            rowMenuBg = scheme.surfaceContainerHigh,
            disabledText = scheme.onSurface.copy(alpha = 0.38f),
            disabledBg = scheme.surfaceVariant,
            disabledOnBg = scheme.onSurface.copy(alpha = 0.38f),
            checkDisabled = scheme.onSurface.copy(alpha = 0.38f),
            outline = scheme.outline,
            fieldHint = scheme.onSurfaceVariant,
            dialogBg = scheme.surfaceContainerHigh,
            dialogScrim = scheme.scrim.copy(alpha = 0.32f)
        )
    }
}

private val LocalBookmarkPalette = staticCompositionLocalOf<BookmarkPalette?> { null }

private enum class BookmarkSortOrder {
    MANUAL, NEWEST, OLDEST, LAST_OPENED, ALPHA, REVERSE_ALPHA
}

private enum class BookmarkViewMode { COMPACT, VISUAL }

private data class BookmarkFolderCrumb(val id: Long, val title: String)

private const val MOBILE_BOOKMARKS_ID = -1L
private const val READING_LIST_ID = -2L

@Composable
fun BookmarkScreen(
    isDark: Boolean,
    bookmarks: List<BookmarkItem>,
    openAddOnStart: Boolean = false,
    onOpenAddHandled: () -> Unit = {},
    onBack: () -> Unit,
    onOpenBookmark: (BookmarkItem) -> Unit,
    onOpenInNewTab: (BookmarkItem) -> Unit,
    onOpenIncognito: (BookmarkItem) -> Unit,
    onCopyLink: (BookmarkItem) -> Unit,
    onAddBookmark: (title: String, url: String, parentId: Long) -> Unit,
    onUpdateBookmark: (id: Long, title: String, url: String) -> Unit,
    onAddFolder: (title: String, parentId: Long) -> Unit,
    onUpdateFolder: (id: Long, title: String) -> Unit,
    onDeleteBookmark: (BookmarkItem) -> Unit,
    onDeleteBookmarks: (Set<Long>) -> Unit,
    onMoveBookmark: (id: Long, parentId: Long, position: Int) -> Unit,
    onImportHtml: (String) -> Unit,
    onExport: () -> Unit,
    onToast: (String) -> Unit,
) {
    val palette = rememberBookmarkPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var folderIds by remember { mutableStateOf(listOf(0L)) }
    val rootRows = remember {
        listOf(
            BookmarkItem(
                id = MOBILE_BOOKMARKS_ID,
                url = "",
                title = "Mobile bookmarks",
                parentId = 0L,
                position = 0,
                isFolder = true,
            ),
            BookmarkItem(
                id = READING_LIST_ID,
                url = "",
                title = "Reading list",
                parentId = 0L,
                position = 1,
                isFolder = true,
            ),
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(BookmarkSortOrder.NEWEST) }
    var viewMode by remember { mutableStateOf(BookmarkViewMode.COMPACT) }
    var selectedItems by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isSelectionMode by remember { mutableStateOf(false) }

    var showFilterMenu by remember { mutableStateOf(false) }
    var filterAnchorY by remember { mutableStateOf(0) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var moreAnchorTop by remember { mutableStateOf(0) }
    var moreAnchorRight by remember { mutableStateOf(0) }
    var rowMenuBookmark by remember { mutableStateOf<BookmarkItem?>(null) }
    var rowMenuTop by remember { mutableStateOf(0) }
    var rowMenuRight by remember { mutableStateOf(0) }

    var showAddFolder by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<BookmarkItem?>(null) }
    var showNewBookmark by remember { mutableStateOf(openAddOnStart) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var moveIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    LaunchedEffect(Unit) {
        if (openAddOnStart) onOpenAddHandled()
    }

    LaunchedEffect(bookmarks) {
        val existingIds = bookmarks.map { it.id }.toSet()
        if (selectedItems.any { it !in existingIds }) {
            val remaining = selectedItems.intersect(existingIds)
            selectedItems = remaining
            if (remaining.isEmpty()) isSelectionMode = false
        }
        if (showMoveDialog && moveIds.any { it !in existingIds }) {
            showMoveDialog = false
            moveIds = emptySet()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val html = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (html != null) {
                    onImportHtml(html)
                } else {
                    onToast("Bookmark import failed. Please try again.")
                }
            }
        }
    }

    val currentFolderId = folderIds.last()
    val isAtRoot = folderIds.size == 1
    val folderPath = folderIds.map { id ->
        when (id) {
            0L -> BookmarkFolderCrumb(0L, "Bookmarks")
            MOBILE_BOOKMARKS_ID -> BookmarkFolderCrumb(id, "Mobile bookmarks")
            READING_LIST_ID -> BookmarkFolderCrumb(id, "Reading list")
            else -> {
                val folder = bookmarks.firstOrNull { it.id == id }
                BookmarkFolderCrumb(id, folder?.title ?: "Bookmarks")
            }
        }
    }
    val currentTitle = folderPath.last().title
    val currentStorageFolderId = when (currentFolderId) {
        MOBILE_BOOKMARKS_ID, READING_LIST_ID -> 0L
        else -> currentFolderId
    }

    val isSearching = searchQuery.isNotEmpty()
    val sourceItems = when {
        isAtRoot -> rootRows
        currentFolderId == MOBILE_BOOKMARKS_ID -> bookmarks.filter { it.parentId == 0L }
        currentFolderId == READING_LIST_ID -> emptyList()
        else -> bookmarks.filter { it.parentId == currentFolderId }
    }
    val baseItems = if (isAtRoot) {
        sourceItems
    } else {
        sourceItems.sortedWith(compareBy<BookmarkItem> { it.position }.thenBy { it.createdAt })
    }
    val visibleItems = if (isSearching) {
        baseItems.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.url.contains(searchQuery, ignoreCase = true)
        }
    } else {
        baseItems
    }
    val sortedItems = if (isAtRoot) visibleItems else applySort(visibleItems, sortOrder)
    val isVisual = viewMode == BookmarkViewMode.VISUAL

    fun collectDescendants(rootIds: Set<Long>): Set<Long> {
        val result = mutableSetOf<Long>()
        val queue = ArrayDeque(rootIds)
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            if (result.add(id)) {
                bookmarks.filter { it.parentId == id }.forEach { queue.addLast(it.id) }
            }
        }
        return result
    }

    fun openFolder(folder: BookmarkItem) {
        folderIds = folderIds + folder.id
        searchQuery = ""
        selectedItems = emptySet()
        isSelectionMode = false
    }

    fun navigateUp() {
        if (folderIds.size > 1) {
            folderIds = folderIds.dropLast(1)
            selectedItems = emptySet()
            isSelectionMode = false
        } else {
            onBack()
        }
    }

    fun toggleSelection(id: Long) {
        if (id < 0L) return
        val selection = if (selectedItems.contains(id)) selectedItems - id else selectedItems + id
        selectedItems = selection
        isSelectionMode = selection.isNotEmpty()
    }

    fun deleteSelected() {
        val ids = selectedItems
        selectedItems = emptySet()
        isSelectionMode = false
        onDeleteBookmarks(ids)
    }

    if (editTarget != null || showNewBookmark) {
        val editing = editTarget
        CompositionLocalProvider(LocalBookmarkPalette provides palette) {
            BookmarkEditScreen(
                bookmark = editing,
                initialParentId = editing?.parentId ?: currentStorageFolderId,
                allBookmarks = bookmarks,
                onClose = {
                    editTarget = null
                    showNewBookmark = false
                },
                onSave = { title, url, parentId ->
                    if (editing == null) {
                        onAddBookmark(title, url, parentId)
                    } else if (editing.isFolder) {
                        onUpdateFolder(editing.id, title)
                    } else {
                        onUpdateBookmark(editing.id, title, url)
                    }
                    editTarget = null
                    showNewBookmark = false
                },
                onDelete = {
                    if (editing != null) {
                        onDeleteBookmark(editing)
                        editTarget = null
                        showNewBookmark = false
                    }
                },
                onMove = { id, folderId ->
                    onMoveBookmark(id, folderId, 0)
                },
                onToast = onToast,
            )
        }
        return
    }

    if (showMoveDialog) {
        val excludedIds = collectDescendants(moveIds.filter { id ->
            bookmarks.any { it.id == id && it.isFolder }
        }.toSet())
        CompositionLocalProvider(LocalBookmarkPalette provides palette) {
            BookmarkMoveScreen(
                allBookmarks = bookmarks,
                excludedIds = excludedIds,
                onDismiss = {
                    showMoveDialog = false
                    moveIds = emptySet()
                    if (!isSelectionMode) selectedItems = emptySet()
                },
                onMove = { folderId ->
                    moveIds.forEach { id -> onMoveBookmark(id, folderId, 0) }
                    selectedItems = emptySet()
                    isSelectionMode = false
                    moveIds = emptySet()
                    showMoveDialog = false
                },
            )
        }
        return
    }

    CompositionLocalProvider(LocalBookmarkPalette provides palette) {
        BackHandler {
            when {
                isSelectionMode -> {
                    selectedItems = emptySet()
                    isSelectionMode = false
                }
                else -> navigateUp()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .navigationBarsPadding()
        ) {
            BookmarkTopBar(
                isSelectionMode = isSelectionMode,
                selectedCount = selectedItems.size,
                title = if (isSearching) "Search" else currentTitle,
                inFolder = folderIds.size > 1,
                canCreateFolder = folderIds.size > 1 && currentTitle != "Reading list" && !isSearching,
                onBack = ::navigateUp,
                onMenu = { showFilterMenu = true },
                onMenuAnchor = { filterAnchorY = it },
                onMore = { showMoreMenu = true },
                onMoreAnchor = { top, right ->
                    moreAnchorTop = top
                    moreAnchorRight = right
                },
                onAddFolder = { showAddFolder = true },
                onCancelSelection = {
                    selectedItems = emptySet()
                    isSelectionMode = false
                },
                onDeleteSelected = ::deleteSelected,
                onMoveSelected = {
                    if (selectedItems.isNotEmpty()) {
                        moveIds = selectedItems
                        showMoveDialog = true
                    }
                },
            )

            BookmarkSearchRow(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onClose = {
                    searchQuery = ""
                },
            )
            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (sortedItems.isEmpty()) {
                    BookmarkEmptyState(isReadingList = currentTitle == "Reading list")
                } else {
                    BookmarkList(
                        items = sortedItems,
                        allBookmarks = bookmarks,
                        isVisual = isVisual,
                        selectedItems = selectedItems,
                        selectionMode = isSelectionMode,
                        onItemClick = { bookmark ->
                            when {
                                isSelectionMode -> toggleSelection(bookmark.id)
                                bookmark.isFolder -> openFolder(bookmark)
                                else -> onOpenBookmark(bookmark)
                            }
                        },
                        onItemLongClick = { toggleSelection(it.id) },
                        onMoreClick = { bookmark, top, right ->
                            rowMenuBookmark = bookmark
                            rowMenuTop = top
                            rowMenuRight = right
                        },
                    )
                }
            }
        }

        if (showFilterMenu) {
            BookmarkFilterPopup(
                anchorTop = filterAnchorY,
                sortEnabled = currentTitle != "Reading list",
                currentSort = sortOrder,
                currentView = viewMode,
                onDismiss = { showFilterMenu = false },
                onSort = { order ->
                    sortOrder = order
                    showFilterMenu = false
                },
                onView = { mode ->
                    viewMode = mode
                    showFilterMenu = false
                },
            )
        }

        if (showMoreMenu) {
            BookmarkMorePopup(
                anchorTop = moreAnchorTop,
                anchorRight = moreAnchorRight,
                onDismiss = { showMoreMenu = false },
                onImport = {
                    showMoreMenu = false
                    importLauncher.launch(arrayOf("text/html"))
                },
                onExport = {
                    showMoreMenu = false
                    onExport()
                },
            )
        }

        rowMenuBookmark?.let { bookmark ->
            BookmarkRowMenuPopup(
                bookmark = bookmark,
                anchorTop = rowMenuTop,
                anchorRight = rowMenuRight,
                moveDownEnabled = sortOrder == BookmarkSortOrder.MANUAL,
                onDismiss = { rowMenuBookmark = null },
                onSelect = {
                    selectedItems = setOf(bookmark.id)
                    isSelectionMode = true
                    rowMenuBookmark = null
                },
                onEdit = {
                    editTarget = bookmark
                    rowMenuBookmark = null
                },
                onCopyLink = {
                    onCopyLink(bookmark)
                    rowMenuBookmark = null
                },
                onMove = {
                    selectedItems = setOf(bookmark.id)
                    moveIds = setOf(bookmark.id)
                    showMoveDialog = true
                    rowMenuBookmark = null
                },
                onDelete = {
                    onDeleteBookmark(bookmark)
                    rowMenuBookmark = null
                },
                onMoveDown = {
                    val idx = baseItems.indexOfFirst { it.id == bookmark.id }
                    if (idx >= 0 && idx < baseItems.lastIndex) {
                        onMoveBookmark(bookmark.id, currentStorageFolderId, idx + 1)
                    }
                    rowMenuBookmark = null
                },
                onOpenInNewTab = {
                    onOpenInNewTab(bookmark)
                    rowMenuBookmark = null
                },
                onOpenIncognito = {
                    onOpenIncognito(bookmark)
                    rowMenuBookmark = null
                },
            )
        }

        if (showAddFolder) {
            BookmarkCreateFolderDialog(
                onDismiss = { showAddFolder = false },
                onSave = { title ->
                    if (title.isNotBlank()) {
                        onAddFolder(title.trim(), currentStorageFolderId)
                    }
                    showAddFolder = false
                },
            )
        }
    }
}

private fun applySort(items: List<BookmarkItem>, order: BookmarkSortOrder): List<BookmarkItem> =
    when (order) {
        BookmarkSortOrder.MANUAL -> items
        BookmarkSortOrder.NEWEST -> items.sortedByDescending { it.createdAt }
        BookmarkSortOrder.OLDEST -> items.sortedBy { it.createdAt }
        BookmarkSortOrder.ALPHA -> items.sortedBy { it.title.lowercase() }
        BookmarkSortOrder.REVERSE_ALPHA -> items.sortedByDescending { it.title.lowercase() }
        BookmarkSortOrder.LAST_OPENED -> items
    }

@Composable
private fun BookmarkTopBar(
    isSelectionMode: Boolean,
    selectedCount: Int,
    title: String,
    inFolder: Boolean,
    canCreateFolder: Boolean,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    onMenuAnchor: (Int) -> Unit,
    onMore: () -> Unit,
    onMoreAnchor: (Int, Int) -> Unit,
    onAddFolder: () -> Unit,
    onCancelSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onMoveSelected: () -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    Column(
        Modifier
            .fillMaxWidth()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        if (isSelectionMode) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(4.dp))
                BookmarkBarAction(
                    icon = R.drawable.ic_bm_close,
                    description = "Cancel",
                    onClick = onCancelSelection,
                    modifier = Modifier
                        .width(56.dp)
                        .fillMaxHeight(),
                )
                Text(
                    "$selectedCount selected",
                    color = palette.title,
                    fontSize = 22.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BookmarkBarAction(
                    icon = R.drawable.ic_move,
                    description = "Move",
                    onClick = onMoveSelected,
                )
                BookmarkBarAction(
                    icon = R.drawable.ic_bm_delete,
                    description = "Delete",
                    onClick = onDeleteSelected,
                )
                Spacer(Modifier.width(4.dp))
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (inFolder) {
                    Spacer(Modifier.width(4.dp))
                    BookmarkBarAction(
                        icon = R.drawable.ic_bm_arrow_back,
                        description = "Go back",
                        onClick = onBack,
                        modifier = Modifier
                            .width(56.dp)
                            .fillMaxHeight(),
                    )
                    Text(
                        title,
                        color = palette.title,
                        fontSize = 22.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp, end = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        title,
                        color = palette.title,
                        fontSize = 22.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 16.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BookmarkBarAction(
                    icon = R.drawable.ic_filter_list,
                    description = "Sort and view options",
                    onClick = onMenu,
                    modifier = Modifier
                        .size(48.dp)
                        .onGloballyPositioned {
                            onMenuAnchor(it.positionInWindow().y.toInt())
                        },
                )
                BookmarkBarAction(
                    icon = R.drawable.ic_create_new_folder,
                    description = "Create new folder",
                    onClick = onAddFolder,
                    enabled = canCreateFolder,
                )
                BookmarkBarAction(
                    icon = R.drawable.ic_bm_close,
                    description = "Close dialogue",
                    onClick = onBack,
                )
                BookmarkBarAction(
                    icon = R.drawable.ic_bm_more_vert,
                    description = "More options",
                    onClick = onMore,
                    modifier = Modifier
                        .width(40.dp)
                        .height(48.dp)
                        .onGloballyPositioned {
                            val bounds = it.boundsInWindow()
                            onMoreAnchor(bounds.top.toInt(), bounds.right.toInt())
                        },
                )
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}

@Composable
private fun BookmarkBarAction(
    icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.size(48.dp),
    enabled: Boolean = true,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    val tint = if (enabled) palette.iconTint else palette.disabledText
    Box(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            description,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun BookmarkSearchRow(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    Row(
        Modifier
            .fillMaxWidth()
            .background(palette.background)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.searchBg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                singleLine = true,
                textStyle = TextStyle(
                    color = palette.title,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    letterSpacing = 0.sp,
                ),
                cursorBrush = SolidColor(palette.accent),
                decorationBox = { innerTextField ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .offset(y = 0.75.dp)
                            .padding(start = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                "Search your bookmarks",
                                color = palette.searchHint,
                                fontSize = 16.sp,
                                lineHeight = 21.sp,
                                letterSpacing = 0.sp,
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_bm_close),
                        "Clear search",
                        tint = palette.iconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookmarkList(
    items: List<BookmarkItem>,
    allBookmarks: List<BookmarkItem>,
    isVisual: Boolean,
    selectedItems: Set<Long>,
    selectionMode: Boolean,
    onItemClick: (BookmarkItem) -> Unit,
    onItemLongClick: (BookmarkItem) -> Unit,
    onMoreClick: (BookmarkItem, Int, Int) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(items, key = { it.id }) { bookmark ->
            val childCount = when {
                bookmark.id == MOBILE_BOOKMARKS_ID -> allBookmarks.count { it.parentId == 0L }
                bookmark.id == READING_LIST_ID -> 0
                bookmark.isFolder -> allBookmarks.count { it.parentId == bookmark.id }
                else -> 0
            }
            BookmarkRow(
                bookmark = bookmark,
                isVisual = isVisual,
                isSpecialFolder = bookmark.isFolder && bookmark.parentId == 0L,
                childCount = childCount,
                selected = selectedItems.contains(bookmark.id),
                selectionMode = selectionMode,
                onClick = { onItemClick(bookmark) },
                onLongClick = { onItemLongClick(bookmark) },
                onMoreClick = { top, right -> onMoreClick(bookmark, top, right) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookmarkRow(
    bookmark: BookmarkItem,
    isVisual: Boolean,
    isSpecialFolder: Boolean,
    childCount: Int,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: (Int, Int) -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    val rowCorner = if (isVisual) 16.dp else 8.dp
    val iconSize = if (isVisual) 80.dp else 48.dp
    val iconCorner = if (isVisual) 16.dp else 24.dp
    val verticalPad = if (isVisual) 6.dp else 8.dp
    val iconBg = if (isSpecialFolder) palette.folderSpecialBg else palette.iconBg
    val iconTint = if (isSpecialFolder) palette.folderSpecialTint else palette.iconTint
    val favicon = if (!bookmark.isFolder && !isVisual) bookmarkFaviconFor(bookmark.url) else null
    val folderIcon = folderIconFor(bookmark.title, isVisual)

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(rowCorner))
            .background(if (selected) palette.rowSelected else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 6.dp, top = verticalPad, bottom = verticalPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(iconSize)
                .clip(RoundedCornerShape(iconCorner))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            if (favicon != null) {
                Image(
                    painter = painterResource(favicon),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else if (bookmark.isFolder) {
                Icon(
                    painterResource(folderIcon),
                    null,
                    tint = iconTint,
                    modifier = Modifier.size(if (isVisual) 44.dp else 24.dp),
                )
            } else {
                BookmarkSiteIcon(
                    title = bookmark.title,
                    url = bookmark.url,
                    size = if (isVisual) 44.dp else 24.dp,
                )
            }
            if (bookmark.isFolder && isVisual && childCount > 0) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.background)
                        .border(1.dp, iconTint, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (childCount > 99) "99+" else "$childCount",
                        color = iconTint,
                        fontSize = 10.sp,
                        letterSpacing = 0.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Spacer(Modifier.width(16.dp))

        Column(Modifier.weight(1f)) {
            val title = if (bookmark.isFolder && !isVisual) {
                "${bookmark.title} ($childCount)"
            } else {
                bookmark.title.ifBlank { bookmark.url }
            }
            Text(
                title,
                color = palette.title,
                fontSize = 16.sp,
                lineHeight = 21.5.sp,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!bookmark.isFolder && bookmark.url.isNotBlank()) {
                Text(
                    urlHost(bookmark.url),
                    color = palette.description,
                    fontSize = 14.sp,
                    lineHeight = 19.3.sp,
                    letterSpacing = 0.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(16.dp))

        if (selectionMode) {
            if (selected) {
                Icon(
                    painterResource(R.drawable.ic_check_circle),
                    null,
                    tint = palette.accent,
                    modifier = Modifier
                        .size(48.dp)
                        .padding(12.dp),
                )
            } else {
                Spacer(Modifier.size(48.dp))
            }
        } else if (!isSpecialFolder) {
            var moreTop by remember { mutableStateOf(0) }
            var moreRight by remember { mutableStateOf(0) }
            IconButton(
                onClick = { onMoreClick(moreTop, moreRight) },
                modifier = Modifier
                    .size(48.dp)
                    .onGloballyPositioned {
                        val bounds = it.boundsInWindow()
                        moreTop = bounds.top.toInt()
                        moreRight = bounds.right.toInt()
                    },
            ) {
                Icon(
                    painterResource(R.drawable.ic_bm_more_vert),
                    "More",
                    tint = palette.iconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun BookmarkSiteIcon(
    title: String,
    url: String,
    size: androidx.compose.ui.unit.Dp,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    val res = brandIconFor(url)
    val shape = RoundedCornerShape(size * 0.28f)
    val tileColors = listOf(
        colorResource(R.color.primitive_primary_40),
        colorResource(R.color.primitive_orange_50),
        colorResource(R.color.primitive_green_40),
        colorResource(R.color.primitive_tertiary_35),
        colorResource(R.color.primitive_yellow_40),
        colorResource(R.color.primitive_blue_40),
        colorResource(R.color.primitive_red_40),
        colorResource(R.color.primitive_secondary_40)
    )
    val seed = url.ifEmpty { title }
    val tileColor = tileColors[Math.floorMod(seed.hashCode(), tileColors.size)]
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(if (res == null) tileColor else colorResource(R.color.primitive_neutral_100).copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center,
    ) {
        if (res != null) {
            Image(
                painter = painterResource(res),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(if (res == R.drawable.ic_brave_lion) 0.84f else 0.64f),
                contentScale = ContentScale.Fit,
            )
        } else {
            val letter = title.trim().firstOrNull()?.uppercaseChar()
                ?: urlHost(url).firstOrNull()?.uppercaseChar()
                ?: '?'
            Text(
                text = letter.toString(),
                color = colorResource(R.color.primitive_neutral_100),
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BookmarkEmptyState(isReadingList: Boolean) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    val title = if (isReadingList) {
        "You’ll find your reading list here"
    } else {
        "You'll find your bookmarks here"
    }
    val description = if (isReadingList) {
        "You can save pages to read later or offline"
    } else {
        "You can get back to a page that's important to you by adding a bookmark"
    }
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(bottom = 56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.bookmark_empty_state_illustration),
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                contentScale = ContentScale.Fit,
            )
            Text(
                title,
                color = palette.title,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 18.dp)
                    .widthIn(max = 341.dp),
            )
            Text(
                description,
                color = palette.description,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 341.dp),
            )
        }
    }
}

@Composable
private fun BookmarkFilterPopup(
    anchorTop: Int,
    sortEnabled: Boolean,
    currentSort: BookmarkSortOrder,
    currentView: BookmarkViewMode,
    onDismiss: () -> Unit,
    onSort: (BookmarkSortOrder) -> Unit,
    onView: (BookmarkViewMode) -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    val topOffset = 1
    val provider = remember(anchorTop) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: androidx.compose.ui.unit.IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset = IntOffset(
                x = windowSize.width - popupContentSize.width,
                y = anchorTop + topOffset,
            )
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, clippingEnabled = false),
    ) {
        val shape = RoundedCornerShape(4.dp)
        Column(
            Modifier
                .width(196.dp)
                .shadow(8.dp, shape)
                .clip(shape)
                .background(palette.popupBg)
                .padding(vertical = 8.dp),
        ) {
            FilterRow("Sort by manual order", sortEnabled, currentSort == BookmarkSortOrder.MANUAL) {
                onSort(BookmarkSortOrder.MANUAL)
            }
            FilterRow("Sort by newest", sortEnabled, currentSort == BookmarkSortOrder.NEWEST) {
                onSort(BookmarkSortOrder.NEWEST)
            }
            FilterRow("Sort by oldest", sortEnabled, currentSort == BookmarkSortOrder.OLDEST) {
                onSort(BookmarkSortOrder.OLDEST)
            }
            FilterRow("Sort by last opened", sortEnabled, currentSort == BookmarkSortOrder.LAST_OPENED) {
                onSort(BookmarkSortOrder.LAST_OPENED)
            }
            FilterRow("Sort by A to Z", sortEnabled, currentSort == BookmarkSortOrder.ALPHA) {
                onSort(BookmarkSortOrder.ALPHA)
            }
            FilterRow("Sort by Z to A", sortEnabled, currentSort == BookmarkSortOrder.REVERSE_ALPHA) {
                onSort(BookmarkSortOrder.REVERSE_ALPHA)
            }
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(thickness = 1.dp, color = palette.popupDivider)
            Spacer(Modifier.height(4.dp))
            FilterRow("Visual view", true, currentView == BookmarkViewMode.VISUAL) {
                onView(BookmarkViewMode.VISUAL)
            }
            FilterRow("Compact view", true, currentView == BookmarkViewMode.COMPACT) {
                onView(BookmarkViewMode.COMPACT)
            }
        }
    }
}

@Composable
private fun FilterRow(label: String, enabled: Boolean, checked: Boolean, onClick: () -> Unit) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (enabled) palette.title else palette.disabledText,
            fontSize = 16.sp,
            lineHeight = 21.sp,
            letterSpacing = 0.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (checked) {
            Icon(
                painterResource(R.drawable.ic_bm_check),
                null,
                tint = if (enabled) palette.accent else palette.checkDisabled,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun BookmarkMorePopup(
    anchorTop: Int,
    anchorRight: Int,
    onDismiss: () -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    val provider = remember(anchorTop, anchorRight) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: androidx.compose.ui.unit.IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset = IntOffset(
                x = anchorRight - 11 - popupContentSize.width,
                y = anchorTop + 3,
            )
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, clippingEnabled = false),
    ) {
        val shape = RoundedCornerShape(4.dp)
        Column(
            Modifier
                .width(196.dp)
                .shadow(8.dp, shape)
                .clip(shape)
                .background(palette.popupBg)
                .padding(vertical = 8.dp),
        ) {
            FilterRow("Import bookmarks", true, false) { onImport() }
            FilterRow("Export bookmarks", true, false) { onExport() }
        }
    }
}

@Composable
private fun BookmarkRowMenuPopup(
    bookmark: BookmarkItem,
    anchorTop: Int,
    anchorRight: Int,
    moveDownEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onCopyLink: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onMoveDown: () -> Unit,
    onOpenInNewTab: () -> Unit,
    onOpenIncognito: () -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    val provider = remember(anchorTop, anchorRight) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: androidx.compose.ui.unit.IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = anchorRight - 17 - popupContentSize.width
                val y = minOf(anchorTop + 7, windowSize.height - popupContentSize.height - 8)
                return IntOffset(x, y)
            }
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, clippingEnabled = false),
    ) {
        val shape = RoundedCornerShape(16.dp)
        Column(
            Modifier
                .width(188.dp)
                .shadow(8.dp, shape)
                .clip(shape)
                .background(palette.rowMenuBg)
                .padding(vertical = 8.dp),
        ) {
            RowMenuRow("Select", true, onSelect)
            RowMenuRow("Edit", true, onEdit)
            if (!bookmark.isFolder) {
                RowMenuRow("Copy link", true, onCopyLink)
            }
            RowMenuRow("Move to...", true, onMove)
            RowMenuRow("Delete", true, onDelete)
            RowMenuRow("Move down", moveDownEnabled, onMoveDown)
            if (!bookmark.isFolder) {
                RowMenuRow("Open in new tab", true, onOpenInNewTab)
                RowMenuRow("Open in Private tab", true, onOpenIncognito)
                RowMenuRow("Open in new window", true, onOpenInNewTab)
            }
        }
    }
}

@Composable
private fun RowMenuRow(label: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (enabled) palette.title else palette.disabledText,
            fontSize = 16.sp,
            lineHeight = 21.sp,
            letterSpacing = 0.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun BookmarkCreateFolderDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    var title by remember { mutableStateOf("") }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(palette.dialogScrim)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            val shape = RoundedCornerShape(28.dp)
            Column(
                Modifier
                    .width(373.dp)
                    .shadow(10.dp, shape)
                    .clip(shape)
                    .background(palette.dialogBg)
                    .padding(top = 24.dp, bottom = 16.dp),
            ) {
                Text(
                    "Create new folder",
                    color = palette.title,
                    fontSize = 22.25.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp,
                    modifier = Modifier.padding(horizontal = 30.dp),
                )
                Spacer(Modifier.height(32.5.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 30.dp)
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = palette.title,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            letterSpacing = 0.sp,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .offset(y = 8.dp)
                            .padding(start = 4.dp),
                        decorationBox = { inner ->
                            Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                if (title.isEmpty()) {
                                    Text(
                                        "Title",
                                        color = palette.fieldHint,
                                        fontSize = 16.sp,
                                        lineHeight = 21.sp,
                                        letterSpacing = 0.sp,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    Spacer(Modifier.height(9.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.outline)
                    )
                    Spacer(Modifier.height(9.dp))
                }
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 22.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .width(88.dp)
                            .height(48.dp),
                    ) {
                        Text(
                            "Cancel",
                            color = palette.accent,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    BookmarkPillButton(
                        label = "Add",
                        enabled = true,
                        width = 88.dp,
                        onClick = { onSave(title.trim()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BookmarkPillButton(
    label: String,
    enabled: Boolean,
    width: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    Box(
        Modifier
            .width(width)
            .height(48.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(if (enabled) palette.accent else palette.disabledBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = if (enabled) MaterialTheme.colorScheme.onPrimary else palette.disabledOnBg,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BookmarkEditScreen(
    bookmark: BookmarkItem?,
    initialParentId: Long,
    allBookmarks: List<BookmarkItem>,
    onClose: () -> Unit,
    onSave: (title: String, url: String, parentId: Long) -> Unit,
    onDelete: () -> Unit,
    onMove: (id: Long, folderId: Long) -> Unit,
    onToast: (String) -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    val isNew = bookmark == null
    val isFolder = bookmark?.isFolder == true
    var titleText by remember(bookmark?.id) { mutableStateOf(bookmark?.title.orEmpty()) }
    var urlText by remember(bookmark?.id) { mutableStateOf(bookmark?.url.orEmpty()) }
    var parentId by remember(bookmark?.id) { mutableStateOf(initialParentId) }
    var showMove by remember(bookmark?.id) { mutableStateOf(false) }

    fun commitAndClose() {
        if (isFolder) {
            val title = titleText.trim()
            if (title.isNotEmpty()) {
                onSave(title, "", parentId)
            }
        } else {
            val url = urlText.trim()
            if (url.isNotEmpty()) {
                onSave(titleText.trim(), url, parentId)
            } else if (!isNew) {
                onToast("URL is required")
            }
        }
        onClose()
    }

    if (showMove) {
        val excluded = if (bookmark?.isFolder == true) {
            val descendants = mutableSetOf<Long>()
            val queue = ArrayDeque(listOf(bookmark.id))
            while (queue.isNotEmpty()) {
                val id = queue.removeFirst()
                if (descendants.add(id)) {
                    allBookmarks.filter { it.parentId == id }.forEach { queue.addLast(it.id) }
                }
            }
            descendants
        } else {
            emptySet()
        }
        BookmarkMoveScreen(
            allBookmarks = allBookmarks,
            excludedIds = excluded,
            onDismiss = { showMove = false },
            onMove = { folderId ->
                if (bookmark != null) {
                    onMove(bookmark.id, folderId)
                }
                parentId = folderId
                showMove = false
            },
        )
        return
    }

    BackHandler { commitAndClose() }

    val parentTitle = if (parentId == 0L) {
        "Mobile bookmarks"
    } else {
        allBookmarks.firstOrNull { it.id == parentId }?.title ?: "Bookmarks"
    }
    val parentCount = allBookmarks.count { it.parentId == parentId }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .imePadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(palette.background)
                .statusBarsPadding()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookmarkBarAction(
                icon = R.drawable.ic_bm_arrow_back,
                description = "Navigate up",
                onClick = { commitAndClose() },
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight(),
            )
            Text(
                when {
                    isNew -> "New bookmark"
                    isFolder -> "Edit folder"
                    else -> "Edit bookmark"
                },
                color = palette.title,
                fontSize = 22.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (bookmark != null) {
                BookmarkBarAction(
                    icon = R.drawable.ic_bm_delete,
                    description = "Delete bookmarks",
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        Spacer(Modifier.height(27.5.dp))
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.outline,
            focusedLabelColor = palette.accent,
            unfocusedLabelColor = palette.outline,
            focusedTextColor = palette.title,
            unfocusedTextColor = palette.title,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            cursorColor = palette.accent,
        )
        OutlinedTextField(
            value = titleText,
            onValueChange = { titleText = it },
            label = { Text("Name", letterSpacing = 0.sp) },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            textStyle = TextStyle(fontSize = 16.sp, letterSpacing = 0.sp),
        )
        if (!isFolder) {
            Spacer(Modifier.height(29.dp))
            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                label = { Text("URL", letterSpacing = 0.sp) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                textStyle = TextStyle(fontSize = 16.sp, letterSpacing = 0.sp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Folder",
            color = palette.fieldHint,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp,
            modifier = Modifier.padding(start = 19.dp),
        )
        Spacer(Modifier.height(5.25.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 1.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { showMove = true }
                .padding(start = 6.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val folderIcon = folderIconFor(parentTitle, isVisual = false)
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.folderSpecialBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(folderIcon),
                    null,
                    tint = palette.folderSpecialTint,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Text(
                "$parentTitle ($parentCount)",
                color = palette.title,
                fontSize = 16.sp,
                lineHeight = 21.5.sp,
                letterSpacing = 0.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                painterResource(R.drawable.ic_bm_chevron_right),
                null,
                tint = palette.iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun BookmarkMoveScreen(
    allBookmarks: List<BookmarkItem>,
    excludedIds: Set<Long>,
    onDismiss: () -> Unit,
    onMove: (Long) -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    var selectedId by remember { mutableStateOf<Long?>(null) }
    val rootFolders = allBookmarks
        .filter { it.isFolder && it.parentId == 0L && it.id !in excludedIds }
        .sortedWith(compareBy<BookmarkItem> { it.position }.thenBy { it.createdAt })

    BackHandler { onDismiss() }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(palette.background)
                .statusBarsPadding()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookmarkBarAction(
                icon = R.drawable.ic_bm_arrow_back,
                description = "Navigate up",
                onClick = onDismiss,
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight(),
            )
            Text(
                "Move to…",
                color = palette.title,
                fontSize = 22.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BookmarkBarAction(
                icon = R.drawable.ic_create_new_folder,
                description = "Create new folder",
                onClick = {},
                enabled = false,
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            MoveFolderRow(
                title = "Mobile bookmarks",
                count = allBookmarks.count { it.parentId == 0L },
                icon = R.drawable.ic_folder_blue,
                selected = selectedId == 0L,
                onClick = { selectedId = 0L },
            )
            rootFolders.forEach { folder ->
                MoveFolderRow(
                    title = folder.title,
                    count = allBookmarks.count { it.parentId == folder.id },
                    icon = folderIconFor(folder.title, isVisual = false),
                    selected = selectedId == folder.id,
                    onClick = { selectedId = folder.id },
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .width(88.dp)
                    .height(48.dp),
            ) {
                Text(
                    "Cancel",
                    color = palette.accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                )
            }
            Spacer(Modifier.width(4.dp))
            BookmarkPillButton(
                label = "Move here",
                enabled = selectedId != null,
                width = 115.dp,
                onClick = { selectedId?.let { onMove(it) } },
            )
        }
    }
}

@Composable
private fun MoveFolderRow(
    title: String,
    count: Int,
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalBookmarkPalette.current ?: rememberBookmarkPalette()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 1.dp, bottom = 1.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) palette.rowSelected else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 22.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.folderSpecialBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                null,
                tint = palette.folderSpecialTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(
            "$title ($count)",
            color = palette.title,
            fontSize = 16.sp,
            lineHeight = 21.5.sp,
            letterSpacing = 0.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            painterResource(R.drawable.ic_bm_chevron_right),
            null,
            tint = palette.iconTint,
            modifier = Modifier.size(24.dp),
        )
    }
}

private fun folderIconFor(title: String, isVisual: Boolean): Int = when {
    title == "Bookmarks bar" -> R.drawable.ic_bookmarks_bar
    title == "Reading list" -> R.drawable.ic_reading_list
    isVisual -> R.drawable.ic_folder_outline
    else -> R.drawable.ic_folder_blue
}

private fun bookmarkFaviconFor(url: String): Int? {
    val host = Uri.parse(url).host?.lowercase()?.removePrefix("www.") ?: return null
    return when (host) {
        "alpha123.uk" -> R.drawable.bm_fav_alpha
        "pahe.win" -> R.drawable.bm_fav_anime
        "toolground.in" -> R.drawable.bm_fav_best
        "bombitup.net" -> R.drawable.bm_fav_bombit
        "try.braze.com" -> R.drawable.bm_fav_braze
        "ubuntu-mate.community" -> R.drawable.bm_fav_customize
        "chat.deepseek.com" -> R.drawable.bm_fav_deepseek
        "console.firebase.google.com" -> R.drawable.bm_fav_dex
        "aistudio.google.com" -> R.drawable.bm_fav_googleai
        "docs.google.com" -> R.drawable.bm_fav_how
        "chat.qwen.ai" -> R.drawable.bm_fav_qwen
        "esendex.co.uk" -> R.drawable.bm_fav_take
        "gocharting.com" -> R.drawable.bm_fav_bar_gocharting
        "unizone.one" -> R.drawable.bm_fav_bar_unizone
        "ivasms.com" -> R.drawable.bm_fav_bar_ivasms
        "kimi.ai" -> R.drawable.bm_fav_bar_kimi
        "matrix-panel.tech" -> R.drawable.bm_fav_bar_matrix
        "claude.ai" -> R.drawable.bm_fav_bar_claude
        "myaccess.unhcr.org" -> R.drawable.bm_fav_bar_unhcr
        "github.com" -> R.drawable.bm_fav_bar_github
        "in.tradingview.com", "tradingview.com" -> R.drawable.bm_fav_bar_tradingview
        else -> null
    }
}

private fun brandIconFor(url: String): Int? {
    val host = urlHost(url)
    return when {
        host.contains("brave.com") -> R.drawable.ic_brave_lion
        host.contains("google.com") -> R.drawable.ic_brand_google
        host.contains("youtube.com") -> R.drawable.ic_brand_youtube
        host.contains("reddit.com") -> R.drawable.ic_brand_reddit
        host.contains("wikipedia.org") -> R.drawable.ic_brand_wikipedia
        host.contains("github.com") -> R.drawable.ic_brand_github
        host.contains("facebook.com") -> R.drawable.ic_brand_facebook
        host == "t.me" || host.endsWith(".telegram.org") -> R.drawable.ic_brand_telegram
        else -> null
    }
}

private fun urlHost(url: String): String {
    val trimmed = url.trim()
    val afterScheme = if (trimmed.contains("://")) trimmed.substringAfter("://") else trimmed
    return afterScheme
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .substringAfterLast('@')
        .substringBefore(':')
        .lowercase()
}
