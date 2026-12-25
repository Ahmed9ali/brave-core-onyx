package com.onyx.browser.ui.settings

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R

private data class BraveSettingsPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color
)

private val LightBraveSettingsPalette = BraveSettingsPalette(
    background = Color(0xFFEBE7E9),
    card = Color(0xFFFDF8FA),
    text = Color(0xFF1C1B1D),
    icon = Color(0xFF605C6C),
    section = Color(0xFF5E5C5D)
)

private val DarkBraveSettingsPalette = BraveSettingsPalette(
    background = Color(0xFF1C1B1D),
    card = Color(0xFF2C2C30),
    text = Color(0xFFF2EFF1),
    icon = Color(0xFFC8C4CE),
    section = Color(0xFFB8B4BC)
)

private val BravePromoPurple = Color(0xFF381E85)
private val BravePromoOrange = Color(0xFFFB542B)

private data class BraveSettingsItem(
    val title: String,
    val iconRes: Int,
    val onClick: () -> Unit,
    val badge: Boolean = false
)

private data class BraveSettingsSection(
    val title: String,
    val items: List<BraveSettingsItem>
)

@Composable
fun BraveSettingsScreen(
    onBackClick: () -> Unit,
    onSearchEngineClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onAutofillClick: () -> Unit,
    onVideoOptionsClick: () -> Unit,
    onDownloadSettingsClick: () -> Unit,
    onAccessibilityClick: () -> Unit,
    onShieldsClick: () -> Unit,
    onUserAgentClick: () -> Unit,
    onSitePermissionsClick: () -> Unit,
    onUserScriptsClick: () -> Unit,
    onAboutClick: () -> Unit,
    hasUpdateBadge: Boolean,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val palette = if (darkTheme) DarkBraveSettingsPalette else LightBraveSettingsPalette
    val context = LocalContext.current
    val view = LocalView.current
    val scrollState = rememberScrollState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showPromo by rememberSaveable { mutableStateOf(true) }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    val sections = listOf(
        BraveSettingsSection(
            title = "Features",
            items = listOf(
                BraveSettingsItem(
                    title = "Shields & privacy",
                    iconRes = R.drawable.brave_settings_shield_done,
                    onClick = onShieldsClick
                ),
                BraveSettingsItem(
                    title = "User scripts",
                    iconRes = R.drawable.brave_settings_code,
                    onClick = onUserScriptsClick
                )
            )
        ),
        BraveSettingsSection(
            title = "General",
            items = listOf(
                BraveSettingsItem(
                    title = "Search engines",
                    iconRes = R.drawable.brave_settings_search,
                    onClick = onSearchEngineClick
                ),
                BraveSettingsItem(
                    title = "User-Agent client",
                    iconRes = R.drawable.brave_settings_user_agent,
                    onClick = onUserAgentClick
                ),
                BraveSettingsItem(
                    title = "Site settings",
                    iconRes = R.drawable.brave_settings_site_settings,
                    onClick = onSitePermissionsClick
                ),
                BraveSettingsItem(
                    title = "Downloads",
                    iconRes = R.drawable.brave_settings_download,
                    onClick = onDownloadSettingsClick
                )
            )
        ),
        BraveSettingsSection(
            title = "Display",
            items = listOf(
                BraveSettingsItem(
                    title = "Media",
                    iconRes = R.drawable.brave_settings_media,
                    onClick = onVideoOptionsClick
                ),
                BraveSettingsItem(
                    title = "Appearance",
                    iconRes = R.drawable.brave_settings_appearance,
                    onClick = onAppearanceClick
                ),
                BraveSettingsItem(
                    title = "Accessibility",
                    iconRes = R.drawable.brave_settings_accessibility,
                    onClick = onAccessibilityClick
                ),
                BraveSettingsItem(
                    title = "Autofill and passwords",
                    iconRes = R.drawable.brave_settings_autofill,
                    onClick = onAutofillClick
                )
            )
        ),
        BraveSettingsSection(
            title = "About",
            items = listOf(
                BraveSettingsItem(
                    title = "About Manta Browser",
                    iconRes = R.drawable.brave_settings_info,
                    onClick = onAboutClick,
                    badge = hasUpdateBadge
                )
            )
        )
    )

    val normalizedQuery = searchQuery.trim()
    val visibleSections = if (normalizedQuery.isEmpty()) {
        sections
    } else {
        sections.mapNotNull { section ->
            val matches = section.items.filter { item ->
                item.title.contains(normalizedQuery, ignoreCase = true)
            }
            if (matches.isEmpty()) null else section.copy(items = matches)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                BraveSettingsTopBar(
                    palette = palette,
                    onBackClick = onBackClick,
                    onCloseClick = onBackClick,
                    onHelpClick = {
                        Toast.makeText(context, "Help & feedback is coming soon", Toast.LENGTH_SHORT).show()
                    }
                )
                BraveSettingsSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    palette = palette,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
            ) {
                Spacer(modifier = Modifier.height(1.dp))

                if (showPromo && normalizedQuery.isEmpty()) {
                    BraveVpnPromoCard(
                        palette = palette,
                        onDismiss = { showPromo = false },
                        onTryClick = {
                            Toast.makeText(context, "Manta VPN is coming soon", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                if (visibleSections.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No settings found",
                            color = palette.section,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    visibleSections.forEach { section ->
                        BraveSettingsSectionHeader(
                            title = section.title,
                            palette = palette
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            section.items.forEach { item ->
                                BraveSettingsRow(
                                    item = item,
                                    palette = palette
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.navigationBarsPadding())
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun BraveSettingsTopBar(
    palette: BraveSettingsPalette,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit,
    onHelpClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(56.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.brave_settings_arrow_left),
                contentDescription = "Navigate up",
                tint = palette.text,
                modifier = Modifier.size(24.dp)
            )
        }

        Text(
            text = "Settings",
            color = palette.text,
            fontSize = 22.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 60.dp)
        )

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.brave_settings_close),
                    contentDescription = "Settings exit",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(
                onClick = onHelpClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.brave_settings_help),
                    contentDescription = "Help & feedback",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun BraveSettingsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    palette: BraveSettingsPalette,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card)
            .padding(start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.brave_settings_search),
            contentDescription = "Search settings",
            tint = palette.icon,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(
                color = palette.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
            ),
            cursorBrush = SolidColor(palette.icon),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search settings",
                            color = palette.section,
                            fontSize = 16.sp
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

@Composable
private fun BraveVpnPromoCard(
    palette: BraveSettingsPalette,
    onDismiss: () -> Unit,
    onTryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.card)
            .padding(horizontal = 15.dp, vertical = 20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BravePromoPurple)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawBravePromoPattern()
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 15.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                ) {
                    Text(
                        text = "Manta VPN",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Upgrade to a VPN to protect your connection and block invasive trackers everywhere.",
                    color = Color.White,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .width(132.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(BravePromoOrange)
                        .clickable(onClick = onTryClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Try for FREE",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Powered by",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        painter = painterResource(id = R.drawable.brave_settings_shield),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Manta",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(56.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.brave_settings_close),
                    contentDescription = "Dismiss",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun BraveSettingsSectionHeader(
    title: String,
    palette: BraveSettingsPalette
) {
    Spacer(modifier = Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(35.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = title,
            color = palette.section,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun BraveSettingsRow(
    item: BraveSettingsItem,
    palette: BraveSettingsPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(palette.card)
            .clickable(onClick = item.onClick)
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = item.iconRes),
            contentDescription = null,
            tint = palette.icon,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(32.dp))
        Text(
            text = item.title,
            color = palette.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (item.badge) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(BravePromoOrange)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Update",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
        }
    }
}

private fun DrawScope.drawBravePromoPattern() {
    val strokeWidth = 2.4.dp.toPx()
    val outline = Stroke(width = strokeWidth)
    val w = size.width
    val h = size.height

    val shieldColor = Color(0xFF8B5CF6).copy(alpha = 0.55f)
    val shield = Path().apply {
        moveTo(w * 0.10f, h * 0.09f)
        lineTo(w * 0.20f, h * 0.04f)
        lineTo(w * 0.28f, h * 0.12f)
        lineTo(w * 0.27f, h * 0.28f)
        quadraticBezierTo(w * 0.25f, h * 0.37f, w * 0.17f, h * 0.41f)
        quadraticBezierTo(w * 0.09f, h * 0.37f, w * 0.07f, h * 0.28f)
        close()
    }
    drawPath(path = shield, color = shieldColor, style = outline)
    drawLine(
        color = shieldColor,
        start = Offset(w * 0.13f, h * 0.20f),
        end = Offset(w * 0.16f, h * 0.24f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = shieldColor,
        start = Offset(w * 0.16f, h * 0.24f),
        end = Offset(w * 0.22f, h * 0.16f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )

    drawSlashedCircle(
        centerX = w * 0.01f,
        centerY = h * 0.50f,
        radius = 18.dp.toPx(),
        color = Color(0xFFA855F7).copy(alpha = 0.55f),
        strokeWidth = strokeWidth
    )
    drawSlashedCircle(
        centerX = w * 0.03f,
        centerY = h * 0.86f,
        radius = 15.dp.toPx(),
        color = Color(0xFF8B5CF6).copy(alpha = 0.50f),
        strokeWidth = strokeWidth
    )
    drawSlashedCircle(
        centerX = w * 0.99f,
        centerY = h * 0.78f,
        radius = 17.dp.toPx(),
        color = Color(0xFF7C3AED).copy(alpha = 0.50f),
        strokeWidth = strokeWidth
    )
}

private fun DrawScope.drawSlashedCircle(
    centerX: Float,
    centerY: Float,
    radius: Float,
    color: Color,
    strokeWidth: Float
) {
    val center = Offset(centerX, centerY)
    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = Stroke(width = strokeWidth)
    )
    val diag = radius * 0.82f
    drawLine(
        color = color,
        start = Offset(center.x - diag, center.y + diag),
        end = Offset(center.x + diag, center.y - diag),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
}
