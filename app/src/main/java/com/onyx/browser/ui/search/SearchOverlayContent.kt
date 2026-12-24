package com.onyx.browser.ui.search

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onyx.browser.R
import com.onyx.browser.data.model.SearchSuggestion

internal val defaultSearchHistory = listOf(
    "weather",
    "Google",
    "YouTube",
    "Translate",
    "news",
    "speed test",
    "calculator",
    "time",
    "facebook",
)

internal val defaultTrendingSearches = listOf(
    "ChatGPT",
    "Weather",
    "YouTube",
    "Google Translate",
    "Temp Mail",
)

data class SearchOverlayState(
    val query: String = "",
    val pageUrl: String? = null,
    val pageTitle: String? = null,
    val recentSearches: List<String> = defaultSearchHistory,
    val suggestions: List<SearchSuggestion> = emptyList(),
    val clipboardAvailable: Boolean = false,
    val clipboardText: String? = null,
    val clipboardIsLink: Boolean = true,
    val clipboardExpanded: Boolean = false,
)

private data class SearchOverlayPalette(
    val background: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val accent: Color,
)

private enum class TypedRowKind { HISTORY, BOOKMARK, DOMAIN, SEARCH }

private data class TypedSuggestionRow(
    val text: String,
    val kind: TypedRowKind,
    val suggestion: SearchSuggestion?,
)

@Composable
fun SearchOverlayContent(
    state: SearchOverlayState,
    darkTheme: Boolean,
    accentColor: Color,
    onSuggestionSelected: (SearchSuggestion) -> Unit,
    onTextSelected: (String) -> Unit,
    onTextRefined: (String) -> Unit,
    onClipboardToggle: () -> Unit,
    onClipboardSelected: () -> Unit,
    onPageShare: () -> Unit,
    onPageCopy: () -> Unit,
    onPageEdit: () -> Unit,
) {
    val palette = remember(darkTheme, accentColor) {
        if (darkTheme) {
            SearchOverlayPalette(
                background = Color(0xFF121214),
                card = Color(0xFF1C1C1E),
                textPrimary = Color(0xFFF2F2F7),
                textSecondary = Color(0xFFA1A1A6),
                divider = Color(0xFF121214),
                accent = accentColor,
            )
        } else {
            SearchOverlayPalette(
                background = Color(0xFFF3F1F1),
                card = Color(0xFFFFFFFF),
                textPrimary = Color(0xFF1C1C1D),
                textSecondary = Color(0xFF47454F),
                divider = Color(0xFFF3F1F1),
                accent = accentColor,
            )
        }
    }

    val trimmedQuery = state.query.trim()
    val showUrlCard = state.pageUrl != null && trimmedQuery.isEmpty()
    val showEmptyLists = trimmedQuery.isEmpty()
    val hasRecentCard = state.clipboardAvailable || state.recentSearches.isNotEmpty()
    val typedRows = if (trimmedQuery.isEmpty()) {
        emptyList()
    } else {
        buildList {
            state.recentSearches
                .filter { it.contains(trimmedQuery, ignoreCase = true) }
                .forEach { add(TypedSuggestionRow(it, TypedRowKind.HISTORY, suggestion = null)) }
            state.suggestions.forEach { suggestion ->
                val text = suggestion.title.ifBlank { suggestion.queryOrUrl }
                if (text.isNotBlank() && none { it.text.equals(text, ignoreCase = true) }) {
                    val kind = when {
                        suggestion.isHistory -> TypedRowKind.HISTORY
                        suggestion.isBookmark -> TypedRowKind.BOOKMARK
                        suggestion.isDomain -> TypedRowKind.DOMAIN
                        else -> TypedRowKind.SEARCH
                    }
                    add(TypedSuggestionRow(text, kind, suggestion))
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            if (showUrlCard) {
                item(key = "url_edit_card") {
                    UrlEditSuggestionCard(
                        title = state.pageTitle.orEmpty(),
                        url = state.pageUrl.orEmpty(),
                        palette = palette,
                        onShare = onPageShare,
                        onCopy = onPageCopy,
                        onEdit = onPageEdit,
                    )
                }
            }
            if (showEmptyLists) {
                if (showUrlCard && hasRecentCard) {
                    item(key = "recent_header") {
                        OmniboxSectionHeader(
                            title = stringResource(R.string.search_recent_searches),
                            palette = palette,
                        )
                    }
                }
                if (hasRecentCard) {
                    item(key = "recent") {
                        EmptySearchSuggestionsCard(
                            state = state,
                            palette = palette,
                            onRecentSelected = onTextSelected,
                            onRecentRefined = onTextRefined,
                            onClipboardSelected = onClipboardSelected,
                            onClipboardToggle = onClipboardToggle,
                        )
                    }
                }
                item(key = "trending_header") {
                    OmniboxSectionHeader(
                        title = stringResource(R.string.search_trending_searches),
                        palette = palette,
                    )
                }
                item(key = "trending") {
                    SearchSuggestionCard(
                        suggestions = defaultTrendingSearches,
                        iconRes = R.drawable.ic_search_trending,
                        iconSize = 24.dp,
                        iconTint = palette.textSecondary,
                        palette = palette,
                        onSelect = onTextSelected,
                        onRefine = onTextRefined,
                    )
                }
            } else if (typedRows.isNotEmpty()) {
                item(key = "typed_suggestions") {
                    TypedSuggestionsCard(
                        query = trimmedQuery,
                        rows = typedRows,
                        palette = palette,
                        onSuggestionSelected = onSuggestionSelected,
                        onTextSelected = onTextSelected,
                        onTextRefined = onTextRefined,
                    )
                }
            }
        }
    }
}

@Composable
private fun OmniboxSectionHeader(title: String, palette: SearchOverlayPalette) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(start = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = title,
            color = palette.textSecondary,
            fontSize = 14.sp,
            letterSpacing = 0.25.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.offset(y = 0.8.dp),
        )
    }
}

@Composable
private fun UrlEditSuggestionCard(
    title: String,
    url: String,
    palette: SearchOverlayPalette,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
) {
    val displayTitle = if (title.isNotBlank() && title != url) title else displayUrlText(url)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(16.dp))
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            SiteFavicon(url, palette)
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = displayTitle,
            color = palette.textPrimary,
            fontSize = 16.sp,
            letterSpacing = 0.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .offset(y = 1.dp),
        )
        OmniboxCardActionButton(
            iconRes = R.drawable.ic_search_share,
            description = stringResource(R.string.search_share_link),
            palette = palette,
            onClick = onShare,
        )
        OmniboxCardActionButton(
            iconRes = R.drawable.ic_search_copy,
            description = stringResource(R.string.search_copy_link),
            palette = palette,
            onClick = onCopy,
        )
        OmniboxCardActionButton(
            iconRes = R.drawable.ic_search_edit,
            description = stringResource(R.string.search_edit_url),
            palette = palette,
            onClick = onEdit,
        )
    }
}

@Composable
private fun OmniboxCardActionButton(
    iconRes: Int,
    description: String,
    palette: SearchOverlayPalette,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(48.dp)
            .fillMaxHeight()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = palette.textSecondary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun EmptySearchSuggestionsCard(
    state: SearchOverlayState,
    palette: SearchOverlayPalette,
    onRecentSelected: (String) -> Unit,
    onRecentRefined: (String) -> Unit,
    onClipboardSelected: () -> Unit,
    onClipboardToggle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card),
    ) {
        if (state.clipboardAvailable) {
            ClipboardSuggestionRow(
                isLink = state.clipboardIsLink,
                text = state.clipboardText,
                expanded = state.clipboardExpanded,
                palette = palette,
                onToggle = onClipboardToggle,
                onClick = onClipboardSelected,
            )
            if (state.recentSearches.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
        }
        state.recentSearches.forEachIndexed { index, query ->
            OmniboxSuggestionRow(
                text = query,
                iconRes = R.drawable.ic_search_history,
                iconSize = 22.dp,
                iconTint = palette.textSecondary,
                palette = palette,
                onClick = { onRecentSelected(query) },
                onRefine = { onRecentRefined(query) },
            )
            if (index < state.recentSearches.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
        }
        Spacer(Modifier.height(1.dp))
    }
}

@Composable
private fun ClipboardSuggestionRow(
    isLink: Boolean,
    text: String?,
    expanded: Boolean,
    palette: SearchOverlayPalette,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (expanded) 60.dp else 55.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(16.dp))
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isLink) {
                SiteFavicon(text.orEmpty(), palette)
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_search_clipboard),
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isLink) {
                    stringResource(R.string.search_link_that_you_copied)
                } else {
                    stringResource(R.string.search_text_that_you_copied)
                },
                color = palette.textPrimary,
                fontSize = 16.sp,
                letterSpacing = 0.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (expanded && !text.isNullOrBlank()) {
                Text(
                    text = text,
                    color = palette.accent,
                    fontSize = 14.sp,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .width(48.dp)
                .fillMaxHeight()
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(
                    if (expanded) R.drawable.ic_search_eye_off else R.drawable.ic_search_eye
                ),
                contentDescription = stringResource(
                    if (expanded) R.string.search_hide_clipboard_contents
                    else R.string.search_show_clipboard_contents
                ),
                tint = palette.textPrimary,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun OmniboxSuggestionRow(
    text: String,
    iconRes: Int,
    iconSize: androidx.compose.ui.unit.Dp,
    iconTint: Color,
    palette: SearchOverlayPalette,
    onClick: () -> Unit,
    onRefine: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(55.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(16.dp))
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = text,
            color = palette.textPrimary,
            fontSize = 16.sp,
            letterSpacing = 0.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .offset(y = 1.dp),
        )
        if (onRefine != null) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .clickable { onRefine() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search_arrow),
                    contentDescription = stringResource(R.string.search_refine),
                    tint = palette.textPrimary,
                    modifier = Modifier
                        .size(24.dp)
                        .offset(x = 1.dp, y = 1.dp),
                )
            }
        }
    }
}

@Composable
private fun SearchSuggestionCard(
    suggestions: List<String>,
    iconRes: Int,
    iconSize: androidx.compose.ui.unit.Dp,
    iconTint: Color,
    palette: SearchOverlayPalette,
    onSelect: (String) -> Unit,
    onRefine: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card),
    ) {
        suggestions.forEachIndexed { index, suggestion ->
            OmniboxSuggestionRow(
                text = suggestion,
                iconRes = iconRes,
                iconSize = iconSize,
                iconTint = iconTint,
                palette = palette,
                onClick = { onSelect(suggestion) },
                onRefine = { onRefine(suggestion) },
            )
            if (index < suggestions.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
        }
        Spacer(Modifier.height(1.dp))
    }
}

@Composable
private fun TypedSuggestionsCard(
    query: String,
    rows: List<TypedSuggestionRow>,
    palette: SearchOverlayPalette,
    onSuggestionSelected: (SearchSuggestion) -> Unit,
    onTextSelected: (String) -> Unit,
    onTextRefined: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card),
    ) {
        rows.forEachIndexed { index, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp)
                    .clickable {
                        val suggestion = row.suggestion
                        if (suggestion != null) onSuggestionSelected(suggestion)
                        else onTextSelected(row.text)
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.width(16.dp))
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val iconRes = when (row.kind) {
                        TypedRowKind.HISTORY -> R.drawable.ic_search_history
                        TypedRowKind.BOOKMARK, TypedRowKind.DOMAIN -> R.drawable.ic_search_public
                        TypedRowKind.SEARCH -> R.drawable.ic_search_search
                    }
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(16.dp))
                Text(
                    text = highlightedSuggestion(row.text, query),
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .offset(y = 1.dp),
                )
                if (!row.text.equals(query, ignoreCase = true)) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .fillMaxHeight()
                            .clickable { onTextRefined(row.text) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search_arrow),
                            contentDescription = stringResource(R.string.search_refine),
                            tint = palette.textPrimary,
                            modifier = Modifier
                                .size(24.dp)
                                .offset(x = 1.dp, y = 1.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.width(16.dp))
                }
            }
            if (index < rows.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = palette.divider)
            }
        }
        Spacer(Modifier.height(1.dp))
    }
}

@Composable
private fun SiteFavicon(url: String, palette: SearchOverlayPalette) {
    if (isGoogleUrl(url)) {
        Image(
            painter = painterResource(R.drawable.ic_brand_google),
            contentDescription = null,
            modifier = Modifier.size(15.5.dp),
        )
    } else {
        Icon(
            painter = painterResource(R.drawable.ic_search_public),
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(22.dp),
        )
    }
}

private fun highlightedSuggestion(text: String, query: String): AnnotatedString {
    val trimmed = query.trim()
    val matchIndex = if (trimmed.isEmpty()) -1 else text.indexOf(trimmed, ignoreCase = true)
    if (matchIndex < 0) return buildAnnotatedString { append(text) }
    val matchEnd = (matchIndex + trimmed.length).coerceAtMost(text.length)
    return buildAnnotatedString {
        append(text.substring(0, matchIndex))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(text.substring(matchIndex, matchEnd))
        }
        append(text.substring(matchEnd))
    }
}

private fun isGoogleUrl(url: String): Boolean {
    val host = try {
        Uri.parse(formatUrlText(url)).host
    } catch (_: Exception) {
        null
    } ?: return false
    return host.equals("google.com", ignoreCase = true) ||
        host.endsWith(".google.com", ignoreCase = true)
}

private fun formatUrlText(url: String): String {
    val trimmed = url.trim()
    return if (trimmed.contains("://")) trimmed else "https://$trimmed"
}

private fun displayUrlText(url: String): String {
    return url.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .removeSuffix("/")
}
