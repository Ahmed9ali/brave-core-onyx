package com.onyx.browser.ui.settings.appearance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.OnyxTheme

private data class AddressBarPalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color
)

private val AddressBarLightPalette = AddressBarPalette(
    background = Color(0xFFFEE2D8),
    card = Color(0xFFFFF8F6),
    text = Color(0xFF271812),
    icon = Color(0xFFA33E00),
    section = Color(0xFF584239)
)

private val AddressBarDarkPalette = AddressBarPalette(
    background = Color(0xFF362620),
    card = Color(0xFF47352E),
    text = Color(0xFFF9DDD2),
    icon = Color(0xFFFFB596),
    section = Color(0xFFDFC0B4)
)

private data class AddressBarRowItem(
    val title: String,
    val iconRes: Int,
    val summary: String,
    val switchState: Boolean,
    val onSwitchChange: (Boolean) -> Unit
)

class AddressBarSettingsActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var isAddressBarAtBottom by mutableStateOf(false)
    private var isHomeReplacedWithRefresh by mutableStateOf(false)
    private var isAutoHideToolbar by mutableStateOf(false)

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
                AddressBarSettingsScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },
                    isBottom = isAddressBarAtBottom,
                    onPositionSelect = { atBottom ->
                        isAddressBarAtBottom = atBottom
                        preferences.isAddressBarAtBottom = atBottom
                    },
                    isHomeRefresh = isHomeReplacedWithRefresh,
                    onHomeRefreshChange = { enabled ->
                        isHomeReplacedWithRefresh = enabled
                        preferences.isHomeReplacedWithRefresh = enabled
                    },
                    isAutoHide = isAutoHideToolbar,
                    onAutoHideChange = { enabled ->
                        isAutoHideToolbar = enabled
                        preferences.isAutoHideToolbarEnabled = enabled
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadState()
    }

    private fun loadState() {
        isAddressBarAtBottom = preferences.isAddressBarAtBottom
        isHomeReplacedWithRefresh = preferences.isHomeReplacedWithRefresh
        isAutoHideToolbar = preferences.isAutoHideToolbarEnabled
    }
}

@Composable
fun AddressBarSettingsScreen(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    isBottom: Boolean,
    onPositionSelect: (Boolean) -> Unit,
    isHomeRefresh: Boolean,
    onHomeRefreshChange: (Boolean) -> Unit,
    isAutoHide: Boolean,
    onAutoHideChange: (Boolean) -> Unit
) {
    val palette = if (darkTheme) AddressBarDarkPalette else AddressBarLightPalette
    val context = LocalContext.current
    val view = LocalView.current

    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    val toolbarItems = listOf(
        AddressBarRowItem(
            title = "Replace Home with Refresh",
            iconRes = R.drawable.ic_refresh,
            summary = "Display reload action instead of home button on the address bar",
            switchState = isHomeRefresh,
            onSwitchChange = onHomeRefreshChange
        ),
        AddressBarRowItem(
            title = "Auto-Hide Toolbar on Scroll",
            iconRes = R.drawable.ic_keyboard_arrow_up,
            summary = "Dynamically collapse the address bar when scrolling down webpages",
            switchState = isAutoHide,
            onSwitchChange = onAutoHideChange
        )
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        AddressBarTopBar(
            palette = palette,
            onBack = onBackClick,
            onHelp = {
                android.widget.Toast.makeText(
                    context,
                    "Address bar help is coming soon",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            AddressBarSectionHeader("Placement", palette)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AddressBarPositionCard(
                    title = "Top",
                    subtitle = "Classic desktop style",
                    isAddressBarBottom = false,
                    isSelected = !isBottom,
                    palette = palette,
                    onClick = { onPositionSelect(false) },
                    modifier = Modifier.weight(1f)
                )
                AddressBarPositionCard(
                    title = "Bottom",
                    subtitle = "One-hand thumb friendly",
                    isAddressBarBottom = true,
                    isSelected = isBottom,
                    palette = palette,
                    onClick = { onPositionSelect(true) },
                    modifier = Modifier.weight(1f)
                )
            }

            AddressBarSectionHeader("Toolbar Controls", palette)
            Column(
                Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                toolbarItems.forEachIndexed { index, item ->
                    AddressBarSwitchRow(
                        item = item,
                        palette = palette,
                        topRadius = if (index == 0) 16.dp else 4.dp,
                        bottomRadius = if (index == toolbarItems.lastIndex) 16.dp else 4.dp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun AddressBarTopBar(
    palette: AddressBarPalette,
    onBack: () -> Unit,
    onHelp: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AddressBarButton(
            R.drawable.brave_settings_arrow_left,
            "Navigate up",
            palette.text,
            onBack,
            56
        )
        Text(
            "Address bar",
            color = palette.text,
            fontSize = 22.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        )
        AddressBarButton(R.drawable.brave_settings_close, "Close settings", palette.text, onBack, 48)
        AddressBarButton(
            R.drawable.brave_settings_help,
            "Help & feedback",
            palette.section,
            onHelp,
            48
        )
    }
}

@Composable
private fun AddressBarButton(
    icon: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    size: Int
) {
    IconButton(onClick = onClick, modifier = Modifier.size(size.dp)) {
        Icon(painterResource(icon), label, Modifier.size(24.dp), tint = tint)
    }
}

@Composable
private fun AddressBarSectionHeader(title: String, palette: AddressBarPalette) {
    Spacer(Modifier.height(18.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(35.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(title, color = palette.section, fontSize = 14.sp, lineHeight = 19.sp)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun AddressBarPositionCard(
    title: String,
    subtitle: String,
    isAddressBarBottom: Boolean,
    isSelected: Boolean,
    palette: AddressBarPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = palette.card,
        border = if (isSelected) {
            BorderStroke(2.dp, palette.icon)
        } else {
            BorderStroke(1.dp, palette.section.copy(alpha = 0.25f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(96.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.section.copy(alpha = 0.15f))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.background)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .align(
                            if (isAddressBarBottom) Alignment.BottomCenter else Alignment.TopCenter
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isSelected) palette.icon else palette.section)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                )
                if (isSelected) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(palette.icon),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Text(
                text = subtitle,
                color = palette.section,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun AddressBarSwitchRow(
    item: AddressBarRowItem,
    palette: AddressBarPalette,
    topRadius: Dp,
    bottomRadius: Dp
) {
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )

    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(shape)
            .background(palette.card)
            .clickable { item.onSwitchChange(!item.switchState) }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(item.iconRes), null, Modifier.size(24.dp), tint = palette.icon)
        Spacer(Modifier.width(32.dp))
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                item.title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                item.summary,
                color = palette.section,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = item.switchState,
            onCheckedChange = item.onSwitchChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.icon,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = palette.section.copy(alpha = 0.35f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
