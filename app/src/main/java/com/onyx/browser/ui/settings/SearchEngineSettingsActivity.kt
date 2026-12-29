package com.onyx.browser.ui.settings

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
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

private enum class SearchEnginePickerTarget { STANDARD, PRIVATE }

class SearchEngineSettingsActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var standardEngineId by mutableStateOf("")
    private var privateEngineId by mutableStateOf("")
    private val customEngines = mutableStateListOf<SearchEngine>()
    private var editingEngine by mutableStateOf<SearchEngine?>(null)
    private var isEditorOpen by mutableStateOf(false)
    private var pickerTarget by mutableStateOf<SearchEnginePickerTarget?>(null)
    private var engineToDelete by mutableStateOf<SearchEngine?>(null)
    private var isShowBrowserSuggestions by mutableStateOf(true)
    private var isShowSearchSuggestions by mutableStateOf(true)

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
                BackHandler(enabled = isEditorOpen || pickerTarget != null) {
                    if (isEditorOpen) {
                        isEditorOpen = false
                    } else {
                        pickerTarget = null
                    }
                }

                when {
                    isEditorOpen -> AddEditSearchEngineScreen(
                        darkTheme = isDark,
                        existingEngine = editingEngine,
                        onBack = { isEditorOpen = false },
                        onSave = { newEngine ->
                            if (editingEngine != null) {
                                preferences.updateCustomSearchEngine(newEngine)
                            } else {
                                preferences.addCustomSearchEngine(newEngine)
                            }
                            loadEngines()
                            isEditorOpen = false
                        }
                    )

                    pickerTarget != null -> {
                        val target = pickerTarget!!
                        SearchEnginePickerScreen(
                            darkTheme = isDark,
                            activeEngineId = if (target == SearchEnginePickerTarget.STANDARD) standardEngineId else privateEngineId,
                            engines = SearchEngine.BUILT_IN + customEngines,
                            onBack = { pickerTarget = null },
                            onEngineSelected = { engine ->
                                when (target) {
                                    SearchEnginePickerTarget.STANDARD -> {
                                        preferences.searchEngine = engine
                                        standardEngineId = preferences.searchEngine.id
                                        privateEngineId = preferences.privateSearchEngine.id
                                        SearchWidgetProvider.updateAllWidgets(this)
                                        Toast.makeText(this, "Standard search engine set to ${engine.displayName}", Toast.LENGTH_SHORT).show()
                                    }
                                    SearchEnginePickerTarget.PRIVATE -> {
                                        preferences.privateSearchEngine = engine
                                        privateEngineId = preferences.privateSearchEngine.id
                                        Toast.makeText(this, "Private search engine set to ${engine.displayName}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                pickerTarget = null
                            }
                        )
                    }

                    else -> SearchEngineSettingsScreen(
                        darkTheme = isDark,
                        onBackClick = { finish() },
                        activeStandardEngineId = standardEngineId,
                        activePrivateEngineId = privateEngineId,
                        onStandardTabClick = { pickerTarget = SearchEnginePickerTarget.STANDARD },
                        onPrivateTabClick = { pickerTarget = SearchEnginePickerTarget.PRIVATE },
                        isShowBrowserSuggestions = isShowBrowserSuggestions,
                        onShowBrowserSuggestionsChange = {
                            isShowBrowserSuggestions = it
                            preferences.isShowHistorySuggestions = it
                        },
                        isShowSearchSuggestions = isShowSearchSuggestions,
                        onShowSearchSuggestionsChange = {
                            isShowSearchSuggestions = it
                            preferences.isSearchSuggestionsEnabled = it
                        },
                        customEngines = customEngines,
                        onAddEngineClick = {
                            editingEngine = null
                            isEditorOpen = true
                        },
                        onEditEngineClick = { engine ->
                            editingEngine = engine
                            isEditorOpen = true
                        },
                        onDeleteEngineClick = { engine ->
                            engineToDelete = engine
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
        standardEngineId = preferences.searchEngine.id
        privateEngineId = preferences.privateSearchEngine.id
        customEngines.clear()
        customEngines.addAll(preferences.getCustomSearchEngines())
        isShowBrowserSuggestions = preferences.isShowHistorySuggestions
        isShowSearchSuggestions = preferences.isSearchSuggestionsEnabled
    }
}

private data class SearchPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val accent: Color,
    val section: Color,
    val error: Color
)

@Composable
private fun rememberSearchPalette(darkTheme: Boolean): SearchPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(darkTheme, scheme) {
        SearchPalette(
            background = scheme.surfaceContainerHigh,
            card = scheme.surfaceBright,
            text = scheme.onSurface,
            icon = scheme.onSurface,
            accent = scheme.primary,
            section = scheme.onSurfaceVariant,
            error = scheme.error
        )
    }
}

@Composable
private fun ApplySearchSystemBars(palette: SearchPalette, darkTheme: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
}

@Composable
fun SearchEngineSettingsScreen(
    onBackClick: () -> Unit,
    activeStandardEngineId: String,
    activePrivateEngineId: String,
    onStandardTabClick: () -> Unit,
    onPrivateTabClick: () -> Unit,
    isShowBrowserSuggestions: Boolean,
    onShowBrowserSuggestionsChange: (Boolean) -> Unit,
    isShowSearchSuggestions: Boolean,
    onShowSearchSuggestionsChange: (Boolean) -> Unit,
    customEngines: List<SearchEngine>,
    onAddEngineClick: () -> Unit,
    onEditEngineClick: (SearchEngine) -> Unit,
    onDeleteEngineClick: (SearchEngine) -> Unit,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val palette = rememberSearchPalette(darkTheme)
    ApplySearchSystemBars(palette, darkTheme)
    val allEngines = SearchEngine.BUILT_IN + customEngines
    val standardEngineName = allEngines
        .firstOrNull { it.id == activeStandardEngineId }
        ?.displayName
        ?: SearchEngine.BRAVE.displayName
    val privateEngineName = allEngines
        .firstOrNull { it.id == activePrivateEngineId }
        ?.displayName
        ?: SearchEngine.BRAVE.displayName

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
            SearchSectionHeader("Currently used search engines", palette)
            SearchEngineGroup(palette) {
                SearchClickableTextRow(
                    title = "Standard Tab",
                    summary = standardEngineName,
                    palette = palette,
                    topRadius = 16.dp,
                    bottomRadius = 4.dp,
                    onClick = onStandardTabClick
                )
                SearchClickableTextRow(
                    title = "Private Tab",
                    summary = privateEngineName,
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 4.dp,
                    onClick = onPrivateTabClick
                )
                SearchToggleRow(
                    title = "Show browser suggestions",
                    summary = "Displays website suggestions based on your bookmarks and browsing history.",
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 4.dp,
                    switchState = isShowBrowserSuggestions,
                    onSwitchChange = onShowBrowserSuggestionsChange
                )
                SearchToggleRow(
                    title = "Show search suggestions",
                    summary = "When you type in the address bar or search box, Brave sends what you type to your default search engine to get better suggestions. This is off in Private.",
                    palette = palette,
                    topRadius = 4.dp,
                    bottomRadius = 16.dp,
                    switchState = isShowSearchSuggestions,
                    onSwitchChange = onShowSearchSuggestionsChange
                )
            }

            SearchSectionHeader("Custom search engines", palette)
            SearchEngineGroup(palette) {
                customEngines.forEachIndexed { index, engine ->
                    CustomSearchEngineRow(
                        engine = engine,
                        palette = palette,
                        topRadius = if (index == 0) 16.dp else 4.dp,
                        bottomRadius = 4.dp,
                        onEdit = { onEditEngineClick(engine) },
                        onDelete = { onDeleteEngineClick(engine) }
                    )
                }
                AddCustomSearchEngineRow(
                    palette = palette,
                    topRadius = if (customEngines.isEmpty()) 16.dp else 4.dp,
                    bottomRadius = 16.dp,
                    onClick = onAddEngineClick
                )
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun SearchEnginePickerScreen(
    darkTheme: Boolean,
    activeEngineId: String,
    engines: List<SearchEngine>,
    onBack: () -> Unit,
    onEngineSelected: (SearchEngine) -> Unit
) {
    val palette = rememberSearchPalette(darkTheme)
    ApplySearchSystemBars(palette, darkTheme)

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        SearchTopBar(
            palette = palette,
            title = "Search engine",
            onBack = onBack,
            onClose = onBack
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(8.dp))
            SearchEngineGroup(palette) {
                engines.forEachIndexed { index, engine ->
                    SearchEnginePickerRow(
                        engine = engine,
                        isSelected = engine.id == activeEngineId,
                        palette = palette,
                        topRadius = if (index == 0) 16.dp else 4.dp,
                        bottomRadius = if (index == engines.lastIndex) 16.dp else 4.dp,
                        onClick = { onEngineSelected(engine) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun AddEditSearchEngineScreen(
    darkTheme: Boolean,
    existingEngine: SearchEngine?,
    onBack: () -> Unit,
    onSave: (SearchEngine) -> Unit
) {
    val palette = rememberSearchPalette(darkTheme)
    ApplySearchSystemBars(palette, darkTheme)
    val isEdit = existingEngine != null
    var name by remember { mutableStateOf(existingEngine?.displayName ?: "") }
    var url by remember { mutableStateOf(existingEngine?.queryUrl ?: "https://") }
    val titleFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        if (!isEdit) {
            titleFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    val isValid = name.trim().isNotBlank() &&
        url.trim().contains("%s") &&
        (url.trim().startsWith("https://", ignoreCase = true) ||
            url.trim().startsWith("http://", ignoreCase = true))

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        SearchTopBar(
            palette = palette,
            title = if (isEdit) "Edit custom search engine" else "Add a custom search engine",
            onBack = onBack,
            onClose = onBack
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.card)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Title") },
                    placeholder = { Text("Enter name of search engine") },
                    textStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = searchFieldColors(palette),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    placeholder = { Text("https://") },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
                    shape = RoundedCornerShape(12.dp),
                    colors = searchFieldColors(palette),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                Column(Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = buildAnnotatedString {
                            append("Write the search url and replace the query with ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append("%s")
                            }
                            append(".")
                        },
                        color = palette.section,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = buildAnnotatedString {
                            append("For example: ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append("https://youtube.com/search?q=%s")
                            }
                        },
                        color = palette.section,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp)
        ) {
            Button(
                onClick = {
                    val keyword = name.trim().lowercase().replace(" ", "_")
                    onSave(
                        SearchEngine(
                            id = existingEngine?.id ?: UUID.randomUUID().toString(),
                            displayName = name.trim(),
                            queryUrl = url.trim(),
                            homeUrl = existingEngine?.homeUrl ?: "",
                            keyword = keyword,
                            isCustom = true
                        )
                    )
                },
                enabled = isValid,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = palette.section.copy(alpha = 0.25f),
                    disabledContentColor = palette.section.copy(alpha = 0.7f)
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    focusedElevation = 0.dp,
                    hoveredElevation = 0.dp,
                    disabledElevation = 0.dp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (isEdit) "Save changes" else "Add search engine",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            TextButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Cancel",
                    color = palette.section,
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun searchFieldColors(palette: SearchPalette) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = palette.text,
    unfocusedTextColor = palette.text,
    focusedContainerColor = palette.card,
    unfocusedContainerColor = palette.card,
    focusedBorderColor = palette.accent,
    unfocusedBorderColor = palette.section.copy(alpha = 0.5f),
    focusedLabelColor = palette.accent,
    unfocusedLabelColor = palette.section,
    cursorColor = palette.accent,
    focusedPlaceholderColor = palette.section.copy(alpha = 0.7f),
    unfocusedPlaceholderColor = palette.section.copy(alpha = 0.7f)
)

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
            overflow = TextOverflow.Ellipsis,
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
private fun SearchSectionHeader(title: String, palette: SearchPalette) {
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
private fun SearchClickableTextRow(
    title: String,
    summary: String?,
    palette: SearchPalette,
    topRadius: Dp,
    bottomRadius: Dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(palette.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        SearchRowText(title, summary, palette)
    }
}

@Composable
private fun SearchToggleRow(
    title: String,
    summary: String,
    palette: SearchPalette,
    topRadius: Dp,
    bottomRadius: Dp,
    switchState: Boolean,
    onSwitchChange: (Boolean) -> Unit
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
            .clickable { onSwitchChange(!switchState) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            SearchRowText(title, summary, palette)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = switchState,
            onCheckedChange = onSwitchChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = palette.accent,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = palette.section,
                uncheckedTrackColor = palette.card,
                uncheckedBorderColor = palette.section.copy(alpha = 0.7f)
            )
        )
    }
}

@Composable
private fun SearchRowText(title: String, summary: String?, palette: SearchPalette) {
    Column {
        Text(
            title,
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        summary?.let {
            Text(
                it,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SearchEnginePickerRow(
    engine: SearchEngine,
    isSelected: Boolean,
    palette: SearchPalette,
    topRadius: Dp,
    bottomRadius: Dp,
    onClick: () -> Unit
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchEngineIcon(
            engine = engine,
            modifier = Modifier.size(32.dp)
        )

        Spacer(Modifier.width(16.dp))

        Text(
            text = engine.displayName,
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        RadioButton(
            selected = isSelected,
            onClick = null,
            modifier = Modifier.size(24.dp),
            colors = RadioButtonDefaults.colors(
                selectedColor = palette.accent,
                unselectedColor = palette.section
            )
        )
    }
}

@Composable
private fun CustomSearchEngineRow(
    engine: SearchEngine,
    palette: SearchPalette,
    topRadius: Dp,
    bottomRadius: Dp,
    onEdit: () -> Unit,
    onDelete: () -> Unit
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
            .clickable(onClick = onEdit)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchEngineIcon(
            engine = engine,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = engine.displayName,
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete",
                tint = palette.section,
                modifier = Modifier.size(24.dp)
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(palette.section.copy(alpha = 0.3f))
        )

        IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit",
                tint = palette.section,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun AddCustomSearchEngineRow(
    palette: SearchPalette,
    topRadius: Dp,
    bottomRadius: Dp,
    onClick: () -> Unit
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Add a custom search engine",
            color = palette.accent,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
