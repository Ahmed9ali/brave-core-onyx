package com.onyx.browser.ui.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.onyx.browser.R
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.OnyxTheme

private data class HomepagePalette(
    val background: Color,
    val card: Color,
    val text: Color,
    val icon: Color,
    val section: Color
)

class HomepageSettingsActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private var homepageEnabled by mutableStateOf(true)
    private var homepageType by mutableIntStateOf(BrowserPreferences.HOMEPAGE_TYPE_DEFAULT)
    private var customUrl by mutableStateOf("")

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
                HomepageSettingsScreen(
                    darkTheme = isDark,
                    onBackClick = { finish() },
                    homepageEnabled = homepageEnabled,
                    onHomepageEnabledChange = { enabled ->
                        homepageEnabled = enabled
                        preferences.isHomepageEnabled = enabled
                    },
                    homepageType = homepageType,
                    onHomepageTypeChange = { type ->
                        homepageType = type
                        preferences.homepageType = type
                    },
                    customUrl = customUrl,
                    onCustomUrlChange = { url ->
                        customUrl = url
                        preferences.homepageCustomUrl = url
                        if (homepageType != BrowserPreferences.HOMEPAGE_TYPE_CUSTOM) {
                            homepageType = BrowserPreferences.HOMEPAGE_TYPE_CUSTOM
                            preferences.homepageType = BrowserPreferences.HOMEPAGE_TYPE_CUSTOM
                        }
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
        homepageEnabled = preferences.isHomepageEnabled
        homepageType = preferences.homepageType
        customUrl = preferences.homepageCustomUrl
    }
}

@Composable
fun HomepageSettingsScreen(
    darkTheme: Boolean,
    onBackClick: () -> Unit,
    homepageEnabled: Boolean,
    onHomepageEnabledChange: (Boolean) -> Unit,
    homepageType: Int,
    onHomepageTypeChange: (Int) -> Unit,
    customUrl: String,
    onCustomUrlChange: (String) -> Unit
) {
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val palette = remember(darkTheme, scheme) {
        HomepagePalette(
            background = if (darkTheme) scheme.surfaceContainerLow else scheme.surfaceContainer,
            card = if (darkTheme) scheme.surfaceContainer else scheme.surfaceContainerLowest,
            text = scheme.onSurface,
            icon = scheme.primary,
            section = scheme.onSurfaceVariant
        )
    }

    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    val disabledText = palette.text.copy(alpha = 0.38f)
    val disabledRadio = palette.section.copy(alpha = 0.38f)

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick, modifier = Modifier.size(56.dp)) {
                Icon(
                    painter = painterResource(R.drawable.brave_settings_arrow_left),
                    contentDescription = "Navigate up",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = "Homepage",
                color = palette.text,
                fontSize = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
            IconButton(onClick = onBackClick, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(R.drawable.brave_settings_close),
                    contentDescription = "Close",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.card)
                    .clickable { onHomepageEnabledChange(!homepageEnabled) }
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (homepageEnabled) "On" else "Off",
                    color = palette.text,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = homepageEnabled,
                    onCheckedChange = onHomepageEnabledChange,
                    modifier = Modifier.scale(0.8f),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = scheme.onPrimary,
                        checkedTrackColor = palette.icon,
                        checkedBorderColor = Color.Transparent,
                        uncheckedThumbColor = palette.section,
                        uncheckedTrackColor = palette.card,
                        uncheckedBorderColor = palette.section.copy(alpha = 0.7f)
                    )
                )
            }

            Text(
                text = "Open this page",
                color = if (homepageEnabled) palette.section else palette.section.copy(alpha = 0.5f),
                fontSize = 16.sp,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 11.dp)
            )

            HomepageRadioRow(
                title = "Brave\u2019s homepage",
                selected = homepageType == BrowserPreferences.HOMEPAGE_TYPE_DEFAULT,
                enabled = homepageEnabled,
                textColor = if (homepageEnabled) palette.text else disabledText,
                radioSelectedColor = if (homepageEnabled) palette.icon else disabledRadio,
                radioUnselectedColor = if (homepageEnabled) palette.section else disabledRadio,
                onClick = { onHomepageTypeChange(BrowserPreferences.HOMEPAGE_TYPE_DEFAULT) }
            )
            HomepageRadioRow(
                title = "Mobile bookmarks",
                selected = homepageType == BrowserPreferences.HOMEPAGE_TYPE_BOOKMARKS,
                enabled = homepageEnabled,
                textColor = if (homepageEnabled) palette.text else disabledText,
                radioSelectedColor = if (homepageEnabled) palette.icon else disabledRadio,
                radioUnselectedColor = if (homepageEnabled) palette.section else disabledRadio,
                onClick = { onHomepageTypeChange(BrowserPreferences.HOMEPAGE_TYPE_BOOKMARKS) }
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = homepageEnabled) {
                        onHomepageTypeChange(BrowserPreferences.HOMEPAGE_TYPE_CUSTOM)
                    }
                    .padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = homepageType == BrowserPreferences.HOMEPAGE_TYPE_CUSTOM,
                    onClick = null,
                    enabled = homepageEnabled,
                    modifier = Modifier.size(32.dp),
                    colors = RadioButtonDefaults.colors(
                        selectedColor = if (homepageEnabled) palette.icon else disabledRadio,
                        unselectedColor = if (homepageEnabled) palette.section else disabledRadio,
                        disabledSelectedColor = disabledRadio,
                        disabledUnselectedColor = disabledRadio
                    )
                )
                Spacer(Modifier.width(20.dp))
                Column(
                    Modifier.weight(1f)
                ) {
                    BasicTextField(
                        value = customUrl,
                        onValueChange = onCustomUrlChange,
                        enabled = homepageEnabled,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = if (homepageEnabled) palette.text else disabledText,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        ),
                        cursorBrush = SolidColor(if (homepageEnabled) palette.icon else disabledRadio),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                if (state.isFocused && homepageEnabled &&
                                    homepageType != BrowserPreferences.HOMEPAGE_TYPE_CUSTOM
                                ) {
                                    onHomepageTypeChange(BrowserPreferences.HOMEPAGE_TYPE_CUSTOM)
                                }
                            },
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (customUrl.isEmpty()) {
                                    Text(
                                        text = "Enter custom web address",
                                        color = if (homepageEnabled) palette.section else disabledText,
                                        fontSize = 16.sp,
                                        lineHeight = 22.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.section.copy(alpha = if (homepageEnabled) 0.7f else 0.35f))
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun HomepageRadioRow(
    title: String,
    selected: Boolean,
    enabled: Boolean,
    textColor: Color,
    radioSelectedColor: Color,
    radioUnselectedColor: Color,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            modifier = Modifier.size(32.dp),
            colors = RadioButtonDefaults.colors(
                selectedColor = radioSelectedColor,
                unselectedColor = radioUnselectedColor,
                disabledSelectedColor = radioUnselectedColor,
                disabledUnselectedColor = radioUnselectedColor
            )
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            color = textColor,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
