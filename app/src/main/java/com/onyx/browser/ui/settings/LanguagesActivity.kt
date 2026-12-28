package com.onyx.browser.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.components.groupPositionFor
import com.onyx.browser.ui.components.toShape
import com.onyx.browser.ui.menu.LanguageSelectionDialog
import com.onyx.browser.ui.theme.OnyxTheme
import java.util.Locale

class LanguagesActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var isTranslateEnabled by mutableStateOf(true)
    private var deviceLanguage by mutableStateOf("")
    private val preferredLanguages = mutableStateListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        preferences = BrowserPreferences.getInstance(this)
        loadState()

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                LanguagesSettingsScreen(
                    darkTheme = isDark,
                    deviceLanguage = deviceLanguage,
                    isTranslateEnabled = isTranslateEnabled,
                    onTranslateEnabledChange = {
                        isTranslateEnabled = it
                        preferences.isTranslateEnabled = it
                    },
                    preferredLanguages = preferredLanguages,
                    onMoveLanguage = { from, to ->
                        if (from in preferredLanguages.indices && to in preferredLanguages.indices) {
                            val language = preferredLanguages.removeAt(from)
                            preferredLanguages.add(to, language)
                            preferences.preferredLanguageTags = preferredLanguages.toList()
                        }
                    },
                    onRemoveLanguage = { index ->
                        if (preferredLanguages.size > 1 && index in preferredLanguages.indices) {
                            preferredLanguages.removeAt(index)
                            preferences.preferredLanguageTags = preferredLanguages.toList()
                        }
                    },
                    onAddLanguage = { tag ->
                        val cleanTag = tag.trim()
                        if (cleanTag.isNotBlank() && preferredLanguages.none { it.equals(cleanTag, ignoreCase = true) }) {
                            preferredLanguages.add(cleanTag)
                            preferences.preferredLanguageTags = preferredLanguages.toList()
                        }
                    },
                    onDeviceLanguageClick = { openDeviceLanguageSettings() },
                    onBackClick = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        deviceLanguage = currentDeviceLanguageName()
    }

    private fun loadState() {
        isTranslateEnabled = preferences.isTranslateEnabled
        deviceLanguage = currentDeviceLanguageName()
        preferredLanguages.clear()
        preferredLanguages.addAll(preferences.preferredLanguageTags)
    }

    private fun currentDeviceLanguageName(): String {
        val locale = Locale.getDefault()
        return locale.getDisplayName(locale).ifBlank { locale.toLanguageTag() }
    }

    private fun openDeviceLanguageSettings() {
        val packageUri = Uri.parse("package:$packageName")
        val appLocaleIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Intent(Settings.ACTION_APP_LOCALE_SETTINGS, packageUri)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
        }
        try {
            startActivity(appLocaleIntent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
            } catch (_: Exception) {
            }
        }
    }
}

private data class LanguagePalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color,
    val divider: Color
)

private val LanguageLightPalette = LanguagePalette(
    background = Color(0xFFE8E7EF),
    card = Color(0xFFFAF8FF),
    text = Color(0xFF1A1B20),
    icon = Color(0xFF475D92),
    section = Color(0xFF44464F),
    divider = Color(0xFFDCDAE0)
)

private val LanguageDarkPalette = LanguagePalette(
    background = Color(0xFF2B2930),
    card = Color(0xFF3B383E),
    text = Color(0xFFE6E0E9),
    icon = Color(0xFFB4C5FF),
    section = Color(0xFFCAC4D0),
    divider = Color(0xFF49454F)
)

@Composable
private fun rememberLanguagePalette(darkTheme: Boolean): LanguagePalette {
    val context = LocalContext.current
    return remember(darkTheme, context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            LanguagePalette(
                background = scheme.surfaceContainerHigh,
                card = scheme.surfaceBright,
                text = scheme.onSurface,
                icon = scheme.primary,
                section = scheme.onSurfaceVariant,
                divider = scheme.outlineVariant
            )
        } else if (darkTheme) {
            LanguageDarkPalette
        } else {
            LanguageLightPalette
        }
    }
}

@Composable
private fun ApplyLanguageSystemBars(palette: LanguagePalette, darkTheme: Boolean) {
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
fun LanguagesSettingsScreen(
    darkTheme: Boolean,
    deviceLanguage: String,
    isTranslateEnabled: Boolean,
    onTranslateEnabledChange: (Boolean) -> Unit,
    preferredLanguages: List<String>,
    onMoveLanguage: (Int, Int) -> Unit,
    onRemoveLanguage: (Int) -> Unit,
    onAddLanguage: (String) -> Unit,
    onDeviceLanguageClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val palette = rememberLanguagePalette(darkTheme)
    ApplyLanguageSystemBars(palette, darkTheme)
    var showAddLanguage by remember { mutableStateOf(false) }
    BackHandler(enabled = showAddLanguage) { showAddLanguage = false }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        if (showAddLanguage) {
            LanguageTopBar(
                palette = palette,
                title = "Add language",
                onBack = { showAddLanguage = false },
                onClose = onBackClick
            )
            AddLanguagePage(
                modifier = Modifier.weight(1f),
                existingLanguages = preferredLanguages,
                palette = palette,
                onLanguageSelected = { tag ->
                    onAddLanguage(tag)
                    showAddLanguage = false
                }
            )
        } else {
            LanguageTopBar(
                palette = palette,
                title = "Languages",
                onBack = onBackClick,
                onClose = onBackClick
            )

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                LanguageSectionHeader("Brave’s language", palette)
                Column(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DeviceLanguageCard(deviceLanguage, palette, onDeviceLanguageClick)
                    TranslateToggleCard(isTranslateEnabled, onTranslateEnabledChange, palette)
                }

                Spacer(Modifier.height(10.dp))
                LanguageSectionHeader("Preferred languages", palette)
                Column(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PreferredLanguagesDescription(palette)
                    PreferredLanguagesCard(
                        languages = preferredLanguages,
                        palette = palette,
                        onMoveLanguage = onMoveLanguage,
                        onRemoveLanguage = onRemoveLanguage,
                        onAddClick = { showAddLanguage = true }
                    )
                }

                Spacer(Modifier.height(24.dp))
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun LanguageTopBar(
    palette: LanguagePalette,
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
        LanguageBarButton(R.drawable.brave_settings_arrow_left, "Navigate up", palette.text, onBack, 56)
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
        LanguageBarButton(R.drawable.brave_settings_close, "Close settings", palette.text, onClose, 48)
    }
}

@Composable
private fun LanguageBarButton(icon: Int, label: String, tint: Color, onClick: () -> Unit, size: Int) {
    IconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(painterResource(icon), label, Modifier.size(24.dp), tint = tint)
    }
}

@Composable
private fun LanguageSectionHeader(title: String, palette: LanguagePalette) {
    Text(
        title,
        color = palette.section,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp)
    )
}

@Composable
private fun DeviceLanguageCard(
    deviceLanguage: String,
    palette: LanguagePalette,
    onClick: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            "Current device language",
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
        Text(
            deviceLanguage,
            color = palette.section,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TranslateToggleCard(
    isTranslateEnabled: Boolean,
    onTranslateEnabledChange: (Boolean) -> Unit,
    palette: LanguagePalette
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card)
            .clickable { onTranslateEnabledChange(!isTranslateEnabled) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Use Brave Translate",
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = isTranslateEnabled,
            onCheckedChange = onTranslateEnabledChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.icon,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = palette.section,
                uncheckedTrackColor = palette.card,
                uncheckedBorderColor = palette.section.copy(alpha = 0.7f)
            )
        )
    }
}

@Composable
private fun PreferredLanguagesDescription(palette: LanguagePalette) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            "Let websites know the languages you speak. They’ll show content in those languages, when possible.",
            color = palette.section,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun PreferredLanguagesCard(
    languages: List<String>,
    palette: LanguagePalette,
    onMoveLanguage: (Int, Int) -> Unit,
    onRemoveLanguage: (Int) -> Unit,
    onAddClick: () -> Unit
) {
    var draggingTag by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }

    Column(
        Modifier
            .fillMaxWidth()
            .background(palette.card, RoundedCornerShape(16.dp))
    ) {
        languages.forEachIndexed { index, tag ->
            key(tag) {
                val isDragging = draggingTag == tag
                PreferredLanguageRow(
                    tag = tag,
                    index = index,
                    count = languages.size,
                    palette = palette,
                    isDragging = isDragging,
                    dragTranslationY = if (isDragging) dragOffsetY else 0f,
                    onDragStart = {
                        draggingTag = tag
                        dragOffsetY = 0f
                    },
                    onDrag = { deltaY ->
                        if (draggingTag == tag) {
                            dragOffsetY += deltaY
                            val currentIndex = languages.indexOf(tag)
                            if (currentIndex >= 0) {
                                if (dragOffsetY > rowHeightPx / 2f && currentIndex < languages.lastIndex) {
                                    onMoveLanguage(currentIndex, currentIndex + 1)
                                    dragOffsetY -= rowHeightPx
                                } else if (dragOffsetY < -rowHeightPx / 2f && currentIndex > 0) {
                                    onMoveLanguage(currentIndex, currentIndex - 1)
                                    dragOffsetY += rowHeightPx
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        if (draggingTag == tag) {
                            draggingTag = null
                            dragOffsetY = 0f
                        }
                    },
                    onMoveLanguage = onMoveLanguage,
                    onRemoveLanguage = onRemoveLanguage
                )
            }
            HorizontalDivider(thickness = 1.dp, color = palette.divider)
        }
        AddLanguageRow(palette, onAddClick)
    }
}

@Composable
private fun PreferredLanguageRow(
    tag: String,
    index: Int,
    count: Int,
    palette: LanguagePalette,
    isDragging: Boolean,
    dragTranslationY: Float,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMoveLanguage: (Int, Int) -> Unit,
    onRemoveLanguage: (Int) -> Unit
) {
    var showOptions by remember { mutableStateOf(false) }
    val displayName = languageDisplayName(tag)
    val density = LocalDensity.current

    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = dragTranslationY
                shadowElevation = if (isDragging) with(density) { 6.dp.toPx() } else 0f
                shape = RoundedCornerShape(16.dp)
                clip = isDragging
            }
            .background(
                color = if (isDragging) palette.card else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LanguageDragHandle(
            tag = tag,
            palette = palette,
            onDragStart = onDragStart,
            onDrag = onDrag,
            onDragEnd = onDragEnd
        )
        Spacer(Modifier.width(16.dp))
        Text(
            displayName,
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = { showOptions = true },
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = "$displayName Options",
                tint = palette.text,
                modifier = Modifier.size(24.dp)
            )
        }
    }

    if (showOptions) {
        LanguageOptionsDialog(
            displayName = displayName,
            palette = palette,
            canMoveUp = index > 0,
            canMoveDown = index < count - 1,
            canRemove = count > 1,
            onMoveUp = {
                showOptions = false
                onMoveLanguage(index, index - 1)
            },
            onMoveDown = {
                showOptions = false
                onMoveLanguage(index, index + 1)
            },
            onRemove = {
                showOptions = false
                onRemoveLanguage(index)
            },
            onDismiss = { showOptions = false }
        )
    }
}

@Composable
private fun LanguageDragHandle(
    tag: String,
    palette: LanguagePalette,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    Box(
        modifier = Modifier
            .size(48.dp)
            .pointerInput(tag) {
                detectDragGestures(
                    onDragStart = { currentOnDragStart() },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentOnDrag(dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(
                Modifier
                    .width(16.dp)
                    .height(2.dp)
                    .background(palette.text, RoundedCornerShape(1.dp))
            )
            Box(
                Modifier
                    .width(16.dp)
                    .height(2.dp)
                    .background(palette.text, RoundedCornerShape(1.dp))
            )
        }
    }
}

@Composable
private fun LanguageOptionsDialog(
    displayName: String,
    palette: LanguagePalette,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.card)
        ) {
            Text(
                displayName,
                color = palette.text,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp)
            )
            if (canMoveUp) {
                LanguageDialogOption("Move up", palette, onClick = onMoveUp)
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
            if (canMoveDown) {
                LanguageDialogOption("Move down", palette, onClick = onMoveDown)
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
            if (canRemove) {
                LanguageDialogOption("Remove", palette, onClick = onRemove)
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
            LanguageDialogOption("Cancel", palette, onClick = onDismiss, textColor = palette.icon)
        }
    }
}

@Composable
private fun LanguageDialogOption(
    label: String,
    palette: LanguagePalette,
    textColor: Color = palette.text,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Text(
            label,
            color = textColor,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun AddLanguageRow(
    palette: LanguagePalette,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
            .clickable(onClick = onClick)
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add_24),
                contentDescription = null,
                tint = palette.icon,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            "Add language",
            color = palette.text,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun AddLanguagePage(
    modifier: Modifier = Modifier,
    existingLanguages: List<String>,
    palette: LanguagePalette,
    onLanguageSelected: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val existing = existingLanguages.map { it.lowercase(Locale.ROOT) }.toSet()
    val candidates = remember(query, existing) {
        val trimmed = query.trim()
        LanguageSelectionDialog.supportedLanguages.filter { language ->
            language.code.lowercase(Locale.ROOT) !in existing &&
                (trimmed.isBlank() ||
                    language.name.contains(trimmed, ignoreCase = true) ||
                    language.code.contains(trimmed, ignoreCase = true))
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search languages") },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.brave_settings_search),
                    contentDescription = null,
                    tint = palette.section,
                    modifier = Modifier.size(20.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.text,
                unfocusedTextColor = palette.text,
                focusedContainerColor = palette.card,
                unfocusedContainerColor = palette.card,
                focusedBorderColor = palette.icon,
                unfocusedBorderColor = palette.divider,
                cursorColor = palette.icon,
                focusedPlaceholderColor = palette.section.copy(alpha = 0.7f),
                unfocusedPlaceholderColor = palette.section.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (candidates.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.card)
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No languages found",
                    color = palette.section,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.navigationBarsPadding())
        } else {
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
            ) {
                itemsIndexed(candidates, key = { _, language -> language.code }) { index, language ->
                    val shape = groupPositionFor(index, candidates.size)
                        .toShape(outerRadius = 16.dp, innerRadius = 0.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(palette.card)
                            .clickable { onLanguageSelected(language.code) }
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                language.name,
                                color = palette.text,
                                fontSize = 16.sp,
                                lineHeight = 22.sp
                            )
                        }
                        if (index < candidates.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = palette.divider)
                        }
                    }
                }
            }
        }
    }
}

private fun languageDisplayName(tag: String): String {
    val locale = Locale.forLanguageTag(tag)
    if (locale.language.isBlank()) return tag
    return locale.getDisplayName(Locale.getDefault()).ifBlank { tag }
}
