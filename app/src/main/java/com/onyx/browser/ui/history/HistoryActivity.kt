package com.onyx.browser.ui.history

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.onyx.browser.ui.components.SearchTopAppBar
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.onyx.browser.R
import com.onyx.browser.data.model.HistoryItem
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.browser.TabCoordinator
import com.onyx.browser.ui.home.rememberFavicon
import com.onyx.browser.ui.tabs.ClearBrowsingDataDialog
import com.onyx.browser.ui.theme.AccentColorManager
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.ui.viewmodel.HistoryViewModel
import com.onyx.browser.web.LocalFileLoader

class HistoryActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_URL = "com.onyx.browser.extra.URL"
    }

    private lateinit var viewModel: HistoryViewModel
    private lateinit var preferences: BrowserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        viewModel = ViewModelProvider(this)[HistoryViewModel::class.java]
        preferences = BrowserPreferences.getInstance(this)

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }
            val isAmoled = preferences.themeMode == BrowserPreferences.THEME_DARK
            val accentColor = remember(preferences.accentColorHex, preferences.accentColorPreset) {
                androidx.compose.ui.graphics.Color(AccentColorManager.getAccentColor(preferences))
            }

            val rawHistory by viewModel.rawHistory.collectAsState()
            val searchQuery by viewModel.searchQuery.collectAsState()

            OnyxTheme(darkTheme = isDark, isAmoled = isAmoled, accentColor = accentColor) {
                HistoryScreen(
                    historyItems = rawHistory,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                    onBackClick = { finish() },
                    onItemClick = { item ->
                        val resultIntent = Intent().apply { putExtra(EXTRA_URL, item.url) }
                        setResult(Activity.RESULT_OK, resultIntent)
                        finish()
                    },
                    onItemDelete = { item ->
                        viewModel.deleteHistoryItem(item)
                    },
                    onItemsDelete = { items ->
                        viewModel.deleteHistoryItems(items)
                    },
                    onClearBrowsingDataClick = {
                        openClearBrowsingDataDialog()
                    }
                )
            }
        }
    }

    private fun openClearBrowsingDataDialog() {
        if (isFinishing || isDestroyed || supportFragmentManager.isStateSaved || supportFragmentManager.isDestroyed) {
            return
        }
        val tm = TabCoordinator.activeInstance
        val dialog = ClearBrowsingDataDialog(
            tabManager = tm,
            onDataCleared = {}
        )
        dialog.show(supportFragmentManager, ClearBrowsingDataDialog.TAG)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    historyItems: List<HistoryItem>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onItemClick: (HistoryItem) -> Unit,
    onItemDelete: (HistoryItem) -> Unit,
    onItemsDelete: (List<HistoryItem>) -> Unit,
    onClearBrowsingDataClick: () -> Unit
) {
    val context = LocalContext.current
    var isSearchActive by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    val isSearch = searchQuery.isNotBlank()
    val isSelectionMode = selectedIds.isNotEmpty()

    BackHandler(enabled = isSelectionMode || isSearchActive) {
        if (isSelectionMode) {
            selectedIds = emptySet()
        } else {
            isSearchActive = false
            onSearchQueryChange("")
        }
    }

    LaunchedEffect(historyItems) {
        if (selectedIds.isNotEmpty()) {
            val existingIds = historyItems.map { it.id }.toSet()
            selectedIds = selectedIds.filterTo(mutableSetOf()) { it in existingIds }
        }
    }

    val grouped = remember(historyItems) {
        val map = LinkedHashMap<String, MutableList<HistoryItem>>()
        for (item in historyItems) {
            val key = HistoryDateUtils.getDayKey(item.visitTime)
            map.getOrPut(key) { mutableListOf() }.add(item)
        }
        map
    }

    val toggleSelection: (HistoryItem) -> Unit = { item ->
        selectedIds = if (selectedIds.contains(item.id)) {
            selectedIds - item.id
        } else {
            selectedIds + item.id
        }
    }

    Scaffold(
        topBar = {
            when {
                isSelectionMode -> TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.history_selected_count, selectedIds.size),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Cancel selection",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val itemsToDelete = historyItems.filter { it.id in selectedIds }
                                selectedIds = emptySet()
                                onItemsDelete(itemsToDelete)
                            }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(
                                    R.string.history_remove_selected,
                                    selectedIds.size
                                ),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
                isSearchActive -> SearchTopAppBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onCloseSearch = {
                        isSearchActive = false
                        onSearchQueryChange("")
                    },
                    placeholder = stringResource(R.string.search_history)
                )
                else -> TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.history),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Normal
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = stringResource(R.string.search),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (historyItems.isEmpty()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                HistoryIntroAndClear(
                    isSelectionMode = isSelectionMode,
                    onClearBrowsingDataClick = onClearBrowsingDataClick
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isBlank()) {
                                stringResource(R.string.no_history)
                            } else {
                                "No results found for '$searchQuery'"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                item(key = "history_intro") {
                    HistoryIntroAndClear(
                        isSelectionMode = isSelectionMode,
                        onClearBrowsingDataClick = onClearBrowsingDataClick
                    )
                }
                grouped.forEach { (dayKey, items) ->
                    val title = HistoryDateUtils.formatDayGroupTitle(context, items.first().visitTime)
                    item(key = "header_$dayKey") {
                        HistoryDayHeader(title)
                    }
                    items(items, key = { it.id }) { item ->
                        val isSelected = selectedIds.contains(item.id)
                        HistoryItemRow(
                            item = item,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) toggleSelection(item) else onItemClick(item)
                            },
                            onLongClick = {
                                if (!isSelectionMode) {
                                    selectedIds = selectedIds + item.id
                                } else {
                                    toggleSelection(item)
                                }
                            },
                            onDelete = { onItemDelete(item) }
                        )
                    }
                }
                item(key = "history_bottom_spacer") {
                    Spacer(
                        Modifier
                            .navigationBarsPadding()
                            .height(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryIntroAndClear(
    isSelectionMode: Boolean,
    onClearBrowsingDataClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = stringResource(R.string.history_external_note),
        color = colors.onSurfaceVariant,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
    )
    Text(
        text = stringResource(R.string.delete_browsing_data) + "…",
        color = if (isSelectionMode) colors.onSurfaceVariant.copy(alpha = 0.5f) else colors.primary,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isSelectionMode, onClick = onClearBrowsingDataClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    )
    HorizontalDivider(
        thickness = 1.dp,
        color = colors.outlineVariant.copy(alpha = 0.6f)
    )
}

@Composable
private fun HistoryDayHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryItemRow(
    item: HistoryItem,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val isLocal = remember(item.url) {
        LocalFileLoader.isLocalFile(context, item.url) || LocalFileLoader.isPreviewUrl(item.url)
    }
    val favicon = if (!isLocal) rememberFavicon(item.url) else null

    val displayTitle = remember(item.title, item.url, isLocal) {
        if (isLocal) {
            item.title.ifBlank { "Local Document" }
        } else {
            item.title.ifBlank { item.url }
        }
    }
    val displayHost = remember(item.url, isLocal) {
        if (isLocal) {
            item.url
        } else {
            Uri.parse(item.url).host?.removePrefix("www.") ?: item.url
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            } else if (favicon != null) {
                Image(
                    bitmap = favicon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else if (isLocal) {
                Icon(
                    painter = painterResource(R.drawable.ic_file),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_web),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = displayTitle,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = displayHost,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        if (!isSelectionMode) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
    }
}
