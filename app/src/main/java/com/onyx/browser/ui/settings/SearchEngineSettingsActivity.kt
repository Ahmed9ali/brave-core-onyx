package com.onyx.browser.ui.settings

import android.os.Bundle
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.model.SearchEngine
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.common.SearchEngineIcon
import com.onyx.browser.ui.components.AppAlertDialog
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.ui.widget.SearchWidgetProvider
import java.util.UUID

class SearchEngineSettingsActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var activeEngineId by mutableStateOf("")
    private val customEngines = mutableStateListOf<SearchEngine>()

    private var editingEngine by mutableStateOf<SearchEngine?>(null)
    private var isBottomSheetOpen by mutableStateOf(false)
    private var engineToDelete by mutableStateOf<SearchEngine?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        preferences = BrowserPreferences.getInstance(this)
        loadEngines()

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                SearchEngineSettingsScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },
                    activeEngineId = activeEngineId,
                    onEngineSelected = { engine ->
                        preferences.searchEngine = engine
                        activeEngineId = engine.id
                        SearchWidgetProvider.updateAllWidgets(this)
                        Toast.makeText(this, "Default search engine set to ${engine.displayName}", Toast.LENGTH_SHORT).show()
                    },
                    customEngines = customEngines,
                    onAddEngineClick = {
                        editingEngine = null
                        isBottomSheetOpen = true
                    },
                    onEditEngineClick = { engine ->
                        editingEngine = engine
                        isBottomSheetOpen = true
                    },
                    onDeleteEngineClick = { engine ->
                        engineToDelete = engine
                    }
                )

                if (isBottomSheetOpen) {
                    AddEditSearchEngineSheet(
                        existingEngine = editingEngine,
                        onDismiss = { isBottomSheetOpen = false },
                        onSave = { newEngine ->
                            if (editingEngine != null) {
                                preferences.updateCustomSearchEngine(newEngine)
                                if (activeEngineId == newEngine.id) {
                                    preferences.searchEngine = newEngine
                                }
                            } else {
                                preferences.addCustomSearchEngine(newEngine)
                            }
                            loadEngines()
                            isBottomSheetOpen = false
                        }
                    )
                }

                if (engineToDelete != null) {
                    val toDelete = engineToDelete!!
                    AppAlertDialog(
                        title = "Delete search engine?",
                        text = {
                            Text("Are you sure you want to delete '${toDelete.displayName}'?")
                        },
                        confirmButtonText = "Delete",
                        isDestructive = true,
                        onConfirm = {
                            preferences.deleteCustomSearchEngine(toDelete.id)
                            loadEngines()
                            engineToDelete = null
                        },
                        onDismissRequest = { engineToDelete = null }
                    )
                }
            }
        }
    }

    private fun loadEngines() {
        activeEngineId = preferences.searchEngine.id
        customEngines.clear()
        customEngines.addAll(preferences.getCustomSearchEngines())
    }
}

private data class SearchPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color,
    val error: Color
)

private val SearchLightPalette = SearchPalette(
    background = Color(0xFFFEE2D8),
    card = Color(0xFFFFF8F6),
    text = Color(0xFF271812),
    icon = Color(0xFFA33E00),
    section = Color(0xFF584239),
    error = Color(0xFFBA1A1A)
)

private val SearchDarkPalette = SearchPalette(
    background = Color(0xFF362620),
    card = Color(0xFF47352E),
    text = Color(0xFFF9DDD2),
    icon = Color(0xFFFFB596),
    section = Color(0xFFDFC0B4),
    error = Color(0xFFFFB4AB)
)

@Composable
fun SearchEngineSettingsScreen(
    onBackClick: () -> Unit,
    activeEngineId: String,
    onEngineSelected: (SearchEngine) -> Unit,
    customEngines: List<SearchEngine>,
    onAddEngineClick: () -> Unit,
    onEditEngineClick: (SearchEngine) -> Unit,
    onDeleteEngineClick: (SearchEngine) -> Unit,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = remember(darkTheme, context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            SearchPalette(
                background = scheme.surfaceContainerHigh,
                card = scheme.surfaceBright,
                text = scheme.onSurface,
                icon = scheme.primary,
                section = scheme.onSurfaceVariant,
                error = scheme.error
            )
        } else if (darkTheme) {
            SearchDarkPalette
        } else {
            SearchLightPalette
        }
    }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        SearchTopBar(
            palette = palette,
            title = "Search engines",
            onBack = onBackClick,
            onClose = onBackClick
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            SearchSectionHeader("Standard Search Engines", palette)
            SearchEngineGroup(palette) {
                SearchEngine.BUILT_IN.forEachIndexed { index, engine ->
                    SearchEngineRow(
                        engine = engine,
                        isSelected = engine.id == activeEngineId,
                        palette = palette,
                        topRadius = if (index == 0) 16.dp else 4.dp,
                        bottomRadius = if (index == SearchEngine.BUILT_IN.lastIndex) 16.dp else 4.dp,
                        onClick = { onEngineSelected(engine) }
                    )
                }
            }

            SearchSectionHeader(
                title = "Custom Search Engines",
                palette = palette,
                trailingContent = {
                    Surface(
                        shape = CircleShape,
                        color = palette.icon.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onAddEngineClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add",
                                tint = palette.icon,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Add",
                                color = palette.icon,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            )

            Text(
                text = "Add any search provider with a %s query placeholder. Type the shortcut keyword followed by space in the address bar to quickly search with it.",
                color = palette.section,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )

            if (customEngines.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.card)
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_web),
                            contentDescription = null,
                            tint = palette.icon,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No custom search engines",
                        color = palette.text,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap '+ Add' above to add Ecosia, Kagi, Perplexity, etc.",
                        color = palette.section,
                        fontSize = 14.sp,
                        lineHeight = 19.sp
                    )
                }
            } else {
                SearchEngineGroup(palette) {
                    customEngines.forEachIndexed { index, engine ->
                        SearchEngineRow(
                            engine = engine,
                            isSelected = engine.id == activeEngineId,
                            palette = palette,
                            topRadius = if (index == 0) 16.dp else 4.dp,
                            bottomRadius = if (index == customEngines.lastIndex) 16.dp else 4.dp,
                            onClick = { onEngineSelected(engine) },
                            onEdit = { onEditEngineClick(engine) },
                            onDelete = { onDeleteEngineClick(engine) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun SearchTopBar(
    palette: SearchPalette,
    title: String,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchBarButton(R.drawable.brave_settings_arrow_left, "Navigate up", palette.text, onBack, 56)
        Text(
            title,
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        SearchBarButton(R.drawable.brave_settings_close, "Close settings", palette.text, onClose, 48)
    }
}

@Composable
private fun SearchBarButton(icon: Int, label: String, tint: Color, onClick: () -> Unit, size: Int) {
    IconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(painterResource(icon), label, Modifier.size(24.dp), tint = tint)
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    palette: SearchPalette,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Spacer(Modifier.height(18.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .height(35.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = palette.section,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f)
        )
        if (trailingContent != null) {
            trailingContent()
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SearchEngineGroup(
    palette: SearchPalette,
    content: @Composable () -> Unit
) {
    Column(
        Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        content()
    }
}

@Composable
private fun SearchEngineRow(
    engine: SearchEngine,
    isSelected: Boolean,
    palette: SearchPalette,
    topRadius: Dp,
    bottomRadius: Dp,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(palette.card)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = null,
            modifier = Modifier.size(24.dp),
            colors = RadioButtonDefaults.colors(
                selectedColor = palette.icon,
                unselectedColor = palette.section
            )
        )

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.background),
            contentAlignment = Alignment.Center
        ) {
            SearchEngineIcon(
                engine = engine,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = engine.displayName,
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (engine.keyword.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val formattedKeyword = if (engine.keyword.startsWith(":")) engine.keyword else ":${engine.keyword}"
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) palette.icon.copy(alpha = 0.16f) else palette.background
                    ) {
                        Text(
                            text = formattedKeyword,
                            color = if (isSelected) palette.icon else palette.section,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = engine.homeUrl.ifBlank { engine.queryUrl },
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (onEdit != null) {
            IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit",
                    tint = palette.section,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = palette.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditSearchEngineSheet(
    existingEngine: SearchEngine?,
    onDismiss: () -> Unit,
    onSave: (SearchEngine) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(existingEngine?.displayName ?: "") }
    var keyword by remember { mutableStateOf(existingEngine?.keyword ?: "") }
    var queryUrl by remember { mutableStateOf(existingEngine?.queryUrl ?: "") }

    val suggestions = listOf(
        Triple("Ecosia", "eco", "https://www.ecosia.org/search?q=%s"),
        Triple("Kagi", "k", "https://kagi.com/search?q=%s"),
        Triple("Perplexity", "px", "https://www.perplexity.ai/search?q=%s"),
        Triple("Startpage", "sp", "https://www.startpage.com/do/dsearch?query=%s"),
        Triple("Searx", "sx", "https://searx.be/search?q=%s"),
        Triple("Qwant", "qw", "https://www.qwant.com/?q=%s")
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = if (existingEngine != null) "Edit Search Engine" else "Add Custom Search Engine",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (existingEngine == null) {
                Text(
                    text = "Quick Suggestions",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(suggestions) { (sName, sKey, sUrl) ->
                        AssistChip(
                            onClick = {
                                name = sName
                                keyword = sKey
                                queryUrl = sUrl
                            },
                            label = { Text(sName) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Engine Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = keyword,
                onValueChange = { keyword = it },
                label = { Text("Shortcut Keyword (e.g. g, d, k)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = queryUrl,
                onValueChange = { queryUrl = it },
                label = { Text("Search URL with %s (e.g. https://example.com?q=%s)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        if (name.isNotBlank() && queryUrl.isNotBlank()) {
                            val id = existingEngine?.id ?: UUID.randomUUID().toString()
                            onSave(
                                SearchEngine(
                                    id = id,
                                    displayName = name.trim(),
                                    queryUrl = queryUrl.trim(),
                                    homeUrl = "",
                                    keyword = keyword.trim(),
                                    isCustom = true
                                )
                            )
                        }
                    },
                    enabled = name.isNotBlank() && queryUrl.isNotBlank()
                ) {
                    Text(if (existingEngine != null) "Save" else "Add")
                }
            }
        }
    }
}
