package com.onyx.browser.ui.settings

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import com.onyx.browser.autofill.AutofillHelper
import com.onyx.browser.autofill.AutofillVault
import com.onyx.browser.autofill.SavedAddress
import com.onyx.browser.autofill.SavedCard
import com.onyx.browser.autofill.SavedPassword
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.ui.theme.OnyxTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ROUTE_HOME = "home"
private const val ROUTE_PASSWORDS = "passwords"
private const val ROUTE_PASSWORD_DETAIL = "password_detail"
private const val ROUTE_PAYMENTS = "payments"
private const val ROUTE_ADD_CARD = "add_card"
private const val ROUTE_CARD_BENEFITS = "card_benefits"
private const val ROUTE_PAYMENT_APPS = "payment_apps"
private const val ROUTE_CONTACT = "contact"
private const val ROUTE_ADD_ADDRESS = "add_address"
private const val ROUTE_AUTOFILL_SERVICES = "autofill_services"

private val COUNTRIES = listOf(
    "India", "United States", "United Kingdom", "Canada", "Australia",
    "Germany", "France", "Spain", "Italy", "Netherlands", "Brazil", "Japan",
    "Singapore", "United Arab Emirates", "South Africa"
)

private val PAYMENT_APP_CANDIDATES = listOf(
    "com.google.android.apps.nbu.paisa.user" to "Google Pay",
    "com.phonepe.app" to "PhonePe",
    "com.google.android.apps.walletnfcrel" to "Google Wallet"
)

private data class AutofillPalette(
    val background: Color,
    val card: Color,
    val mutedCard: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val outline: Color
)

private data class PaymentAppInfo(
    val packageName: String,
    val label: String
)

private fun groupedCardShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(16.dp)
    index == 0 -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    index == count - 1 -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
    else -> RectangleShape
}

class AutofillSettingsActivity : ComponentActivity() {

    private lateinit var preferences: BrowserPreferences
    private lateinit var vault: AutofillVault

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        preferences = BrowserPreferences.getInstance(this)
        vault = AutofillVault.getInstance(this)

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                AutofillSettingsApp(
                    darkTheme = isDark,
                    vault = vault,
                    onFinish = { finish() },
                    onOpenSystemAutofillSettings = {
                        AutofillHelper.openAutofillServiceSettings(this)
                    }
                )
            }
        }
    }
}

@Composable
private fun rememberAutofillPalette(): AutofillPalette {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        AutofillPalette(
            background = scheme.surfaceContainerHigh,
            card = scheme.surfaceBright,
            mutedCard = scheme.surfaceContainer,
            text = scheme.onSurface,
            muted = scheme.onSurfaceVariant,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            outline = scheme.outlineVariant
        )
    }
}

@Composable
private fun AutofillSettingsApp(
    darkTheme: Boolean,
    vault: AutofillVault,
    onFinish: () -> Unit,
    onOpenSystemAutofillSettings: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = rememberAutofillPalette()
    val help = {
        Toast.makeText(context, "Help & feedback is coming soon", Toast.LENGTH_SHORT).show()
    }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = palette.background.toArgb()
        window.navigationBarColor = palette.background.toArgb()
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    var route by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    var selectedPasswordId by rememberSaveable { mutableStateOf(-1L) }
    var editingAddressId by rememberSaveable { mutableStateOf(-1L) }

    var savePasswords by remember { mutableStateOf(vault.savePasswords) }
    var autoSignIn by remember { mutableStateOf(vault.autoSignIn) }
    var saveAndFillPayments by remember { mutableStateOf(vault.saveAndFillPayments) }
    var verifyPaymentAutofill by remember { mutableStateOf(vault.verifyPaymentAutofill) }
    var saveSecurityCodes by remember { mutableStateOf(vault.saveSecurityCodes) }
    var saveAndFillAddresses by remember { mutableStateOf(vault.saveAndFillAddresses) }
    var autofillWithBrave by remember { mutableStateOf(vault.autofillWithBrave) }
    var autofillInPrivateTabs by remember { mutableStateOf(vault.autofillInPrivateTabs) }

    var passwords by remember { mutableStateOf(vault.getPasswords()) }
    var cards by remember { mutableStateOf(vault.getCards()) }
    var addresses by remember { mutableStateOf(vault.getAddresses()) }

    val navigateBack: () -> Unit = {
        when (route) {
            ROUTE_PASSWORD_DETAIL -> route = ROUTE_PASSWORDS
            ROUTE_ADD_CARD, ROUTE_CARD_BENEFITS, ROUTE_PAYMENT_APPS -> route = ROUTE_PAYMENTS
            ROUTE_ADD_ADDRESS -> route = ROUTE_CONTACT
            ROUTE_PASSWORDS, ROUTE_PAYMENTS, ROUTE_CONTACT, ROUTE_AUTOFILL_SERVICES -> route = ROUTE_HOME
            else -> onFinish()
        }
    }

    BackHandler(enabled = route != ROUTE_HOME) {
        route = when (route) {
            ROUTE_PASSWORD_DETAIL -> ROUTE_PASSWORDS
            ROUTE_ADD_CARD, ROUTE_CARD_BENEFITS, ROUTE_PAYMENT_APPS -> ROUTE_PAYMENTS
            ROUTE_ADD_ADDRESS -> ROUTE_CONTACT
            else -> ROUTE_HOME
        }
    }

    when (route) {
        ROUTE_HOME -> AutofillHomeScreen(
            palette = palette,
            onBack = onFinish,
            onHelp = help,
            onOpenPasswords = { route = ROUTE_PASSWORDS },
            onOpenPayments = { route = ROUTE_PAYMENTS },
            onOpenContact = { route = ROUTE_CONTACT },
            onOpenAutofillServices = { route = ROUTE_AUTOFILL_SERVICES }
        )

        ROUTE_PASSWORDS -> PasswordManagerScreen(
            palette = palette,
            passwords = passwords,
            savePasswords = savePasswords,
            autoSignIn = autoSignIn,
            onSavePasswordsChange = {
                savePasswords = it
                vault.savePasswords = it
            },
            onAutoSignInChange = {
                autoSignIn = it
                vault.autoSignIn = it
            },
            onBack = navigateBack,
            onHelp = help,
            onOpenPassword = { password ->
                selectedPasswordId = password.id
                route = ROUTE_PASSWORD_DETAIL
            },
            onImportCsv = { csv ->
                val count = vault.importPasswordsCsv(csv)
                passwords = vault.getPasswords()
                count
            },
            onExportCsv = { vault.exportPasswordsCsv() }
        )

        ROUTE_PASSWORD_DETAIL -> {
            val selected = passwords.firstOrNull { it.id == selectedPasswordId }
            if (selected == null) {
                PasswordManagerScreen(
                    palette = palette,
                    passwords = passwords,
                    savePasswords = savePasswords,
                    autoSignIn = autoSignIn,
                    onSavePasswordsChange = {
                        savePasswords = it
                        vault.savePasswords = it
                    },
                    onAutoSignInChange = {
                        autoSignIn = it
                        vault.autoSignIn = it
                    },
                    onBack = navigateBack,
                    onHelp = help,
                    onOpenPassword = { password ->
                        selectedPasswordId = password.id
                        route = ROUTE_PASSWORD_DETAIL
                    },
                    onImportCsv = { csv ->
                        val count = vault.importPasswordsCsv(csv)
                        passwords = vault.getPasswords()
                        count
                    },
                    onExportCsv = { vault.exportPasswordsCsv() }
                )
            } else {
                PasswordDetailScreen(
                    palette = palette,
                    password = selected,
                    onBack = navigateBack,
                    onHelp = help,
                    onSave = { username, passwordText ->
                        vault.savePassword(selected.copy(username = username, password = passwordText))
                        passwords = vault.getPasswords()
                        route = ROUTE_PASSWORDS
                    },
                    onDelete = {
                        vault.deletePassword(selected.id)
                        passwords = vault.getPasswords()
                        route = ROUTE_PASSWORDS
                    }
                )
            }
        }

        ROUTE_PAYMENTS -> PaymentsScreen(
            palette = palette,
            cards = cards,
            saveAndFillPayments = saveAndFillPayments,
            verifyPaymentAutofill = verifyPaymentAutofill,
            saveSecurityCodes = saveSecurityCodes,
            onSaveAndFillPaymentsChange = {
                saveAndFillPayments = it
                vault.saveAndFillPayments = it
            },
            onVerifyPaymentAutofillChange = {
                verifyPaymentAutofill = it
                vault.verifyPaymentAutofill = it
            },
            onSaveSecurityCodesChange = {
                saveSecurityCodes = it
                vault.saveSecurityCodes = it
            },
            onBack = navigateBack,
            onHelp = help,
            onOpenCardBenefits = { route = ROUTE_CARD_BENEFITS },
            onAddCard = { route = ROUTE_ADD_CARD },
            onOpenPaymentApps = { route = ROUTE_PAYMENT_APPS },
            onDeleteCard = { card ->
                vault.deleteCard(card.id)
                cards = vault.getCards()
            }
        )

        ROUTE_ADD_CARD -> AddCardScreen(
            palette = palette,
            addresses = addresses,
            onBack = navigateBack,
            onHelp = help,
            onSave = { card ->
                vault.saveCard(card)
                cards = vault.getCards()
                route = ROUTE_PAYMENTS
            }
        )

        ROUTE_CARD_BENEFITS -> CardBenefitsScreen(
            palette = palette,
            onBack = navigateBack,
            onHelp = help
        )

        ROUTE_PAYMENT_APPS -> PaymentAppsScreen(
            palette = palette,
            onBack = navigateBack,
            onExit = onFinish
        )

        ROUTE_CONTACT -> ContactInfoScreen(
            palette = palette,
            addresses = addresses,
            saveAndFillAddresses = saveAndFillAddresses,
            onSaveAndFillAddressesChange = {
                saveAndFillAddresses = it
                vault.saveAndFillAddresses = it
            },
            onBack = navigateBack,
            onHelp = help,
            onAddAddress = {
                editingAddressId = -1L
                route = ROUTE_ADD_ADDRESS
            },
            onEditAddress = { address ->
                editingAddressId = address.id
                route = ROUTE_ADD_ADDRESS
            },
            onDeleteAddress = { address ->
                vault.deleteAddress(address.id)
                addresses = vault.getAddresses()
            }
        )

        ROUTE_ADD_ADDRESS -> {
            val editing = addresses.firstOrNull { it.id == editingAddressId }
            AddAddressScreen(
                palette = palette,
                existing = editing,
                onBack = navigateBack,
                onHelp = help,
                onSave = { address ->
                    vault.saveAddress(address)
                    addresses = vault.getAddresses()
                    route = ROUTE_CONTACT
                }
            )
        }

        ROUTE_AUTOFILL_SERVICES -> AutofillServicesScreen(
            palette = palette,
            autofillWithBrave = autofillWithBrave,
            autofillInPrivateTabs = autofillInPrivateTabs,
            onSelectBrave = {
                autofillWithBrave = true
                vault.autofillWithBrave = true
            },
            onSelectOther = {
                autofillWithBrave = false
                vault.autofillWithBrave = false
                onOpenSystemAutofillSettings()
            },
            onAutofillInPrivateTabsChange = {
                autofillInPrivateTabs = it
                vault.autofillInPrivateTabs = it
            },
            onBack = navigateBack,
            onHelp = help,
            onOpenSystemSettings = onOpenSystemAutofillSettings
        )
    }
}

@Composable
private fun AutofillPage(
    title: String,
    palette: AutofillPalette,
    onBack: () -> Unit,
    onHelp: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .imePadding()
            .navigationBarsPadding()
    ) {
        AutofillTopBar(
            title = title,
            palette = palette,
            onBack = onBack,
            onHelp = onHelp,
            actions = actions
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            content = content
        )
    }
}

@Composable
private fun AutofillTopBar(
    title: String,
    palette: AutofillPalette,
    onBack: () -> Unit,
    onHelp: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(56.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Navigate up",
                tint = palette.text,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = title,
            color = palette.text,
            fontSize = 22.sp,
            lineHeight = 27.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp, end = 4.dp)
        )
        actions()
        if (onHelp != null) {
            IconButton(
                onClick = onHelp,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.HelpOutline,
                    contentDescription = "Help & feedback",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun AutofillHomeScreen(
    palette: AutofillPalette,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onOpenPasswords: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenAutofillServices: () -> Unit
) {
    AutofillPage(
        title = "Autofill and passwords",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp
    ) {
        Spacer(Modifier.height(1.dp))
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AutofillNavCard(
                icon = Icons.Default.Key,
                title = "Brave Password Manager",
                subtitle = "Passwords",
                palette = palette,
                shape = groupedCardShape(0, 4),
                onClick = onOpenPasswords
            )
            AutofillNavCard(
                icon = Icons.Default.CreditCard,
                title = "Payments",
                subtitle = "Credit & debit cards · IBANs · Loyalty cards",
                palette = palette,
                shape = groupedCardShape(1, 4),
                onClick = onOpenPayments
            )
            AutofillNavCard(
                icon = Icons.Default.LocationOn,
                title = "Contact info",
                subtitle = "Addresses",
                palette = palette,
                shape = groupedCardShape(2, 4),
                onClick = onOpenContact
            )
            AutofillNavCard(
                icon = Icons.Default.Tune,
                title = "Autofill services",
                subtitle = "Change autofill provider and other settings",
                palette = palette,
                shape = groupedCardShape(3, 4),
                onClick = onOpenAutofillServices
            )
        }
    }
}

@Composable
private fun AutofillNavCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    palette: AutofillPalette,
    onClick: (() -> Unit)?,
    shape: Shape = RoundedCornerShape(16.dp),
    trailing: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.card
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.text,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(32.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Normal
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = palette.muted,
                        fontSize = 14.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
private fun AutofillTextActionCard(
    title: String,
    subtitle: String?,
    palette: AutofillPalette,
    onClick: () -> Unit,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    val verticalPadding = if (subtitle.isNullOrBlank()) 16.dp else 12.dp
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = verticalPadding)
        ) {
            Text(
                text = title,
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.muted,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun AutofillSwitchCard(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: AutofillPalette,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.card
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 22.sp
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = palette.muted,
                        fontSize = 14.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = palette.accent,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = palette.muted,
                    uncheckedTrackColor = palette.mutedCard,
                    uncheckedBorderColor = palette.muted.copy(alpha = 0.65f)
                )
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String, palette: AutofillPalette) {
    Text(
        text = text,
        color = palette.muted,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 2.dp)
    )
}

@Composable
private fun PasswordManagerScreen(
    palette: AutofillPalette,
    passwords: List<SavedPassword>,
    savePasswords: Boolean,
    autoSignIn: Boolean,
    onSavePasswordsChange: (Boolean) -> Unit,
    onAutoSignInChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onOpenPassword: (SavedPassword) -> Unit,
    onImportCsv: (String) -> Int,
    onExportCsv: () -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (csv == null) {
                    Toast.makeText(context, "Could not read password file", Toast.LENGTH_SHORT).show()
                } else {
                    val count = onImportCsv(csv)
                    val message = if (count > 0) {
                        "Imported $count password${if (count == 1) "" else "s"}"
                    } else {
                        "No passwords found to import"
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val success = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                            it.write(onExportCsv())
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    if (success) "Passwords exported" else "Could not export passwords",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val filtered = if (query.isBlank()) {
        passwords
    } else {
        passwords.filter {
            it.site.contains(query.trim(), ignoreCase = true) ||
                it.username.contains(query.trim(), ignoreCase = true)
        }
    }

    AutofillPage(
        title = "Brave Password Manager",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp,
        actions = {
            IconButton(
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) query = ""
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (searchOpen) "Close search" else "Search passwords",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) {
        if (searchOpen) {
            Spacer(Modifier.height(4.dp))
            AutofillSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search passwords",
                palette = palette
            )
            Spacer(Modifier.height(8.dp))
        } else {
            Spacer(Modifier.height(1.dp))
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AutofillSwitchCard(
                title = "Save passwords",
                subtitle = if (savePasswords) "On" else "Off",
                checked = savePasswords,
                onCheckedChange = onSavePasswordsChange,
                palette = palette,
                shape = groupedCardShape(0, 4)
            )
            AutofillSwitchCard(
                title = "Auto Sign-in",
                subtitle = "Automatically sign in to websites using stored credentials. When the feature is off, you’ll be asked for verification every time before signing in to a website.",
                checked = autoSignIn,
                onCheckedChange = onAutoSignInChange,
                palette = palette,
                shape = groupedCardShape(1, 4)
            )
            AutofillActionCard(
                icon = Icons.Default.FileDownload,
                title = "Import passwords",
                subtitle = "Select a .csv file that contains your passwords to import them to Brave's password manager.",
                palette = palette,
                shape = groupedCardShape(2, 4),
                onClick = {
                    importLauncher.launch(
                        arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")
                    )
                }
            )
            AutofillActionCard(
                icon = Icons.Default.FileUpload,
                title = "Export passwords…",
                subtitle = "Export passwords stored with Brave",
                palette = palette,
                shape = groupedCardShape(3, 4),
                onClick = { exportLauncher.launch("brave_passwords.csv") }
            )
        }

        Spacer(Modifier.height(12.dp))
        SectionLabel("Passwords", palette)

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (filtered.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.card
                ) {
                    Text(
                        text = if (query.isNotBlank()) "No passwords found" else "No saved passwords yet",
                        color = palette.muted,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            } else {
                filtered.forEachIndexed { index, password ->
                    SavedPasswordRow(
                        password = password,
                        palette = palette,
                        onClick = { onOpenPassword(password) },
                        shape = groupedCardShape(index, filtered.size)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SectionLabel("Never saved", palette)
    }
}

@Composable
private fun AutofillActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    palette: AutofillPalette,
    onClick: () -> Unit,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.card
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.text,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(32.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 22.sp
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = palette.muted,
                        fontSize = 14.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AutofillSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    palette: AutofillPalette
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = palette.card
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 16.sp, color = palette.text),
                cursorBrush = SolidColor(palette.accent),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = palette.muted,
                                fontSize = 16.sp
                            )
                        }
                        inner()
                    }
                }
            )
        }
    }
}

@Composable
private fun SavedPasswordRow(
    password: SavedPassword,
    palette: AutofillPalette,
    onClick: () -> Unit,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    val initial = password.site.firstOrNull()?.uppercase() ?: "•"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.card
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.mutedCard),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    color = palette.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.width(32.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = password.site,
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (password.username.isNotBlank()) {
                    Text(
                        text = password.username,
                        color = palette.muted,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordDetailScreen(
    palette: AutofillPalette,
    password: SavedPassword,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onSave: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var username by remember(password.id) { mutableStateOf(password.username) }
    var passwordText by remember(password.id) { mutableStateOf(password.password) }
    var showPassword by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete password?") },
            text = { Text("This password for ${password.site} will be removed from your saved passwords.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    AutofillPage(
        title = "Edit password",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp,
        actions = {
            IconButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete password",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Site",
                color = palette.muted,
                fontSize = 14.sp
            )
            Text(
                text = password.site,
                color = palette.text,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 18.dp)
            )

            UnderlinedField(
                label = "Username",
                value = username,
                onValueChange = { username = it },
                palette = palette,
                trailing = {
                    IconButton(
                        onClick = { copyToClipboard(context, "Username", username) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy username",
                            tint = palette.text,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )

            Spacer(Modifier.height(24.dp))

            UnderlinedField(
                label = "Password",
                value = passwordText,
                onValueChange = { passwordText = it },
                palette = palette,
                visualTransformation = if (showPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showPassword = !showPassword },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = palette.text,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(
                            onClick = { copyToClipboard(context, "Password", passwordText) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy password",
                                tint = palette.text,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            )

            Spacer(Modifier.height(28.dp))
            Text(
                text = "Make sure the password you are saving matches your password for ${password.site}",
                color = palette.muted,
                fontSize = 14.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "Cancel",
                        color = palette.accent,
                        fontSize = 14.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSave(username.trim(), passwordText) },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("Done", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun UnderlinedField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    palette: AutofillPalette,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = palette.muted,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(2.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 18.sp,
                color = palette.text
            ),
            cursorBrush = SolidColor(palette.accent),
            visualTransformation = visualTransformation,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        inner()
                    }
                    if (trailing != null) {
                        trailing()
                    }
                }
            }
        )
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = palette.outline, thickness = 1.dp)
    }
}

@Composable
private fun PaymentsScreen(
    palette: AutofillPalette,
    cards: List<SavedCard>,
    saveAndFillPayments: Boolean,
    verifyPaymentAutofill: Boolean,
    saveSecurityCodes: Boolean,
    onSaveAndFillPaymentsChange: (Boolean) -> Unit,
    onVerifyPaymentAutofillChange: (Boolean) -> Unit,
    onSaveSecurityCodesChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onOpenCardBenefits: () -> Unit,
    onAddCard: () -> Unit,
    onOpenPaymentApps: () -> Unit,
    onDeleteCard: (SavedCard) -> Unit
) {
    var cardToDelete by remember { mutableStateOf<SavedCard?>(null) }

    cardToDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { cardToDelete = null },
            title = { Text("Delete card?") },
            text = { Text("Remove ${cardTitle(card)} from saved payment methods?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        cardToDelete = null
                        onDeleteCard(card)
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { cardToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    AutofillPage(
        title = "Payments",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp
    ) {
        Spacer(Modifier.height(1.dp))
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AutofillSwitchCard(
                title = "Save and fill payment methods",
                subtitle = "Fills in payment forms with your saved payment methods",
                checked = saveAndFillPayments,
                onCheckedChange = onSaveAndFillPaymentsChange,
                palette = palette,
                shape = groupedCardShape(0, 6)
            )
            AutofillSwitchCard(
                title = "Verify it's you to autofill payment methods",
                subtitle = "For added protection, always use your fingerprint, face, or other screen lock when you pay using autofill",
                checked = verifyPaymentAutofill,
                onCheckedChange = onVerifyPaymentAutofillChange,
                palette = palette,
                shape = groupedCardShape(1, 6)
            )
            AutofillSwitchCard(
                title = "Save security codes",
                subtitle = "Check out faster when your CVCs are saved",
                checked = saveSecurityCodes,
                onCheckedChange = onSaveSecurityCodesChange,
                palette = palette,
                shape = groupedCardShape(2, 6)
            )
            AutofillTextActionCard(
                title = "Card benefits",
                subtitle = "Choose whether you see your card benefits at checkout (bank terms apply)",
                palette = palette,
                shape = groupedCardShape(3, 6),
                onClick = onOpenCardBenefits
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(4, 6),
                color = palette.card
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 20.dp)) {
                    if (cards.isNotEmpty()) {
                        cards.forEach { card ->
                            SavedCardRow(
                                card = card,
                                palette = palette,
                                onDelete = { cardToDelete = card }
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.mutedCard
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = "Check out faster with autofill",
                                color = palette.text,
                                fontSize = 18.sp,
                                lineHeight = 24.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Save a payment method in your Brave sync chain to autofill it for purchases made in Brave",
                                color = palette.muted,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onAddCard,
                                modifier = Modifier.align(Alignment.End),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
                            ) {
                                Text("Add payment method", fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            AutofillTextActionCard(
                title = "Payment apps",
                subtitle = null,
                palette = palette,
                shape = groupedCardShape(5, 6),
                onClick = onOpenPaymentApps
            )
        }
    }
}

@Composable
private fun SavedCardRow(
    card: SavedCard,
    palette: AutofillPalette,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CreditCard,
            contentDescription = null,
            tint = palette.text,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = cardTitle(card),
                color = palette.text,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
            val subtitle = listOf(card.nickname, card.nameOnCard)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = palette.muted,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )
            }
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete card",
                tint = palette.muted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AddCardScreen(
    palette: AutofillPalette,
    addresses: List<SavedAddress>,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onSave: (SavedCard) -> Unit
) {
    var cardNumber by rememberSaveable { mutableStateOf("") }
    var expiration by rememberSaveable { mutableStateOf("") }
    var securityCode by rememberSaveable { mutableStateOf("") }
    var nameOnCard by rememberSaveable { mutableStateOf("") }
    var billingAddress by rememberSaveable { mutableStateOf("") }
    var nickname by rememberSaveable { mutableStateOf("") }
    var billingMenuOpen by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }

    val cardDigits = cardNumber.filter { it.isDigit() }
    val expirationDigits = expiration.filter { it.isDigit() }
    val cardInvalid = attempted && cardDigits.length !in 12..19
    val expirationInvalid = attempted && !isValidExpiration(expirationDigits)

    AutofillPage(
        title = "Add card",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "* Field is required",
                color = palette.muted,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = cardNumber,
                onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }.take(19)
                    cardNumber = digits.chunked(4).joinToString(" ")
                },
                label = { Text("Card number*") },
                singleLine = true,
                isError = cardInvalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            if (cardInvalid) {
                Text(
                    text = "Enter a valid card number",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = expiration,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(4)
                        expiration = if (digits.length > 2) {
                            "${digits.take(2)} / ${digits.drop(2)}"
                        } else {
                            digits
                        }
                    },
                    label = { Text("Expiration date*") },
                    placeholder = { Text("MM / YY") },
                    singleLine = true,
                    isError = expirationInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    colors = autofillFieldColors(palette),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = securityCode,
                    onValueChange = { input ->
                        securityCode = input.filter { it.isDigit() }.take(4)
                    },
                    label = { Text("Security code") },
                    placeholder = { Text("Optional") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    colors = autofillFieldColors(palette),
                    modifier = Modifier.weight(1f)
                )
            }
            if (expirationInvalid) {
                Text(
                    text = "Enter expiration as MM / YY",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = nameOnCard,
                onValueChange = { nameOnCard = it },
                label = { Text("Name on card") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            DropdownField(
                label = "Billing address",
                value = billingAddress.ifBlank { "None" },
                palette = palette,
                expanded = billingMenuOpen,
                onExpandedChange = { billingMenuOpen = it },
                options = buildList {
                    add("" to "None")
                    addresses.forEach { address ->
                        add(address.id.toString() to formatAddressLabel(address))
                    }
                },
                onSelect = {
                    billingAddress = it
                    billingMenuOpen = false
                }
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("Card nickname") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "Cancel",
                        color = palette.accent,
                        fontSize = 14.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        attempted = true
                        if (cardDigits.length in 12..19 && isValidExpiration(expirationDigits)) {
                            onSave(
                                SavedCard(
                                    cardNumber = cardDigits,
                                    expiration = expirationDigits,
                                    securityCode = if (securityCode.isBlank()) "" else securityCode,
                                    nameOnCard = nameOnCard.trim(),
                                    billingAddress = billingAddress,
                                    nickname = nickname.trim()
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("Done", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun CardBenefitsScreen(
    palette: AutofillPalette,
    onBack: () -> Unit,
    onHelp: () -> Unit
) {
    val context = LocalContext.current
    AutofillPage(
        title = "Card benefits",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp
    ) {
        Spacer(Modifier.height(1.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = palette.card
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = "Card benefits",
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 22.sp
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Show available card benefits and rewards at checkout. Issuer terms apply.",
                    color = palette.muted,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "Learn more about card benefits",
                    color = palette.accent,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.clickable {
                        Toast.makeText(
                            context,
                            "Card benefits information is coming soon",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }
}

@Composable
private fun PaymentAppsScreen(
    palette: AutofillPalette,
    onBack: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val apps = remember(context) { supportedPaymentApps(context) }

    AutofillPage(
        title = "Payment apps",
        palette = palette,
        onBack = onBack,
        actions = {
            IconButton(
                onClick = onExit,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Settings exit",
                    tint = palette.text,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) {
        Spacer(Modifier.height(1.dp))
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            apps.forEachIndexed { index, app ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupedCardShape(index, apps.size),
                    color = palette.card
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val launchIntent = context.packageManager
                                    .getLaunchIntentForPackage(app.packageName)
                                if (launchIntent != null) {
                                    context.startActivity(launchIntent)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "${app.label} is not available",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PaymentAppIcon(
                            context = context,
                            packageName = app.packageName,
                            palette = palette
                        )
                        Spacer(Modifier.width(28.dp))
                        Text(
                            text = app.label,
                            color = palette.text,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
            if (apps.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.card
                ) {
                    Text(
                        text = "No supported payment apps found on this device",
                        color = palette.muted,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "On some websites, you can pay with above supported payment apps on your device.",
            color = palette.muted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

@Composable
private fun PaymentAppIcon(
    context: Context,
    packageName: String,
    palette: AutofillPalette
) {
    val bitmap = remember(context, packageName) {
        try {
            context.packageManager.getApplicationIcon(packageName).toBitmap(64, 64).asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(palette.mutedCard),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CreditCard,
                contentDescription = null,
                tint = palette.text,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ContactInfoScreen(
    palette: AutofillPalette,
    addresses: List<SavedAddress>,
    saveAndFillAddresses: Boolean,
    onSaveAndFillAddressesChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onAddAddress: () -> Unit,
    onEditAddress: (SavedAddress) -> Unit,
    onDeleteAddress: (SavedAddress) -> Unit
) {
    AutofillPage(
        title = "Contact info",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp
    ) {
        Spacer(Modifier.height(1.dp))
        val itemCount = addresses.size + 2
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AutofillSwitchCard(
                title = "Save and fill addresses",
                subtitle = "Includes information like phone numbers, email addresses, and shipping addresses",
                checked = saveAndFillAddresses,
                onCheckedChange = onSaveAndFillAddressesChange,
                palette = palette,
                shape = groupedCardShape(0, itemCount)
            )
            addresses.forEachIndexed { index, address ->
                AutofillNavCard(
                    icon = Icons.Default.LocationOn,
                    title = address.name.ifBlank { "Address" },
                    subtitle = listOf(
                        address.street,
                        listOf(address.city, address.state, address.pinCode)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                    )
                        .filter { it.isNotBlank() }
                        .joinToString("\n"),
                    palette = palette,
                    shape = groupedCardShape(index + 1, itemCount),
                    onClick = { onEditAddress(address) },
                    trailing = {
                        IconButton(
                            onClick = { onDeleteAddress(address) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete address",
                                tint = palette.muted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            }
            AutofillNavCard(
                icon = Icons.Default.Add,
                title = "Add address",
                subtitle = null,
                palette = palette,
                shape = groupedCardShape(itemCount - 1, itemCount),
                onClick = onAddAddress
            )
        }
    }
}

@Composable
private fun AddAddressScreen(
    palette: AutofillPalette,
    existing: SavedAddress?,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onSave: (SavedAddress) -> Unit
) {
    var country by rememberSaveable(existing?.id) { mutableStateOf(existing?.country ?: "India") }
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var organization by rememberSaveable(existing?.id) { mutableStateOf(existing?.organization.orEmpty()) }
    var street by rememberSaveable(existing?.id) { mutableStateOf(existing?.street.orEmpty()) }
    var city by rememberSaveable(existing?.id) { mutableStateOf(existing?.city.orEmpty()) }
    var pinCode by rememberSaveable(existing?.id) { mutableStateOf(existing?.pinCode.orEmpty()) }
    var state by rememberSaveable(existing?.id) { mutableStateOf(existing?.state.orEmpty()) }
    var phone by rememberSaveable(existing?.id) { mutableStateOf(existing?.phone.orEmpty()) }
    var email by rememberSaveable(existing?.id) { mutableStateOf(existing?.email.orEmpty()) }
    var countryMenuOpen by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }

    val nameInvalid = attempted && name.isBlank()
    val streetInvalid = attempted && street.isBlank()

    AutofillPage(
        title = if (existing == null) "Add address" else "Edit address",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            DropdownField(
                label = "Country/Region",
                value = country,
                palette = palette,
                expanded = countryMenuOpen,
                onExpandedChange = { countryMenuOpen = it },
                options = COUNTRIES.map { it to it },
                onSelect = {
                    country = it
                    countryMenuOpen = false
                }
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                isError = nameInvalid,
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            if (nameInvalid) {
                Text(
                    text = "Name is required",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = organization,
                onValueChange = { organization = it },
                label = { Text("Organization") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = street,
                onValueChange = { street = it },
                label = { Text("Street address") },
                isError = streetInvalid,
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            if (streetInvalid) {
                Text(
                    text = "Street address is required",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("City") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = pinCode,
                onValueChange = { pinCode = it },
                label = { Text("PIN code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state,
                onValueChange = { state = it },
                label = { Text("State") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(10.dp),
                colors = autofillFieldColors(palette),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "Cancel",
                        color = palette.accent,
                        fontSize = 14.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        attempted = true
                        if (name.isNotBlank() && street.isNotBlank()) {
                            onSave(
                                SavedAddress(
                                    id = existing?.id ?: 0L,
                                    country = country,
                                    name = name.trim(),
                                    organization = organization.trim(),
                                    street = street.trim(),
                                    city = city.trim(),
                                    pinCode = pinCode.trim(),
                                    state = state.trim(),
                                    phone = phone.trim(),
                                    email = email.trim()
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("Done", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun AutofillServicesScreen(
    palette: AutofillPalette,
    autofillWithBrave: Boolean,
    autofillInPrivateTabs: Boolean,
    onSelectBrave: () -> Unit,
    onSelectOther: () -> Unit,
    onAutofillInPrivateTabsChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    AutofillPage(
        title = "Autofill services",
        palette = palette,
        onBack = onBack,
        onHelp = onHelp
    ) {
        Spacer(Modifier.height(1.dp))
        Column(
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AutofillRadioCard(
                    title = "Autofill with Brave",
                    subtitle = "Use info saved in your Brave sync chain to autofill passwords, passkeys, addresses, payment methods, and other info",
                    selected = autofillWithBrave,
                    palette = palette,
                    shape = groupedCardShape(0, 2),
                    onClick = onSelectBrave
                )
                AutofillRadioCard(
                    title = "Autofill using another service",
                    subtitle = "To use another autofill service in Brave, choose your autofill provider in Android settings",
                    selected = !autofillWithBrave,
                    palette = palette,
                    shape = groupedCardShape(1, 2),
                    onClick = onSelectOther
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Autofill services are also managed in Android Settings.",
                color = palette.muted,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSystemSettings)
                    .padding(vertical = 8.dp)
            )
            Spacer(Modifier.height(12.dp))
            AutofillSwitchCard(
                title = "Autofill in private tabs",
                subtitle = "Saved information can be auto-filled in private tabs",
                checked = autofillInPrivateTabs,
                onCheckedChange = onAutofillInPrivateTabsChange,
                palette = palette
            )
        }
    }
}

@Composable
private fun AutofillRadioCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    palette: AutofillPalette,
    onClick: () -> Unit,
    shape: Shape = RoundedCornerShape(16.dp)
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.card
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = palette.accent,
                    unselectedColor = palette.muted
                )
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.text,
                    fontSize = 16.sp,
                    lineHeight = 22.sp
                )
                Text(
                    text = subtitle,
                    color = palette.muted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun DropdownField(
    label: String,
    value: String,
    palette: AutofillPalette,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = palette.muted,
            fontSize = 14.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Box(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, palette.outline, RoundedCornerShape(10.dp))
                    .clickable { onExpandedChange(true) }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    color = palette.text,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Show dropdown menu",
                    tint = palette.muted,
                    modifier = Modifier.size(24.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
                containerColor = palette.card
            ) {
                options.forEach { (optionValue, optionLabel) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = optionLabel,
                                color = palette.text,
                                fontSize = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        onClick = { onSelect(optionValue) }
                    )
                }
            }
        }
    }
}

@Composable
private fun autofillFieldColors(palette: AutofillPalette) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = palette.text,
    unfocusedTextColor = palette.text,
    focusedContainerColor = palette.card,
    unfocusedContainerColor = palette.card,
    focusedBorderColor = palette.accent,
    unfocusedBorderColor = palette.outline,
    focusedLabelColor = palette.accent,
    unfocusedLabelColor = palette.muted,
    cursorColor = palette.accent,
    focusedPlaceholderColor = palette.muted,
    unfocusedPlaceholderColor = palette.muted
)

private fun copyToClipboard(context: Context, label: String, value: String) {
    try {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, "Could not copy $label", Toast.LENGTH_SHORT).show()
    }
}

private fun isValidExpiration(digits: String): Boolean {
    if (digits.length != 4) return false
    val month = digits.take(2).toIntOrNull() ?: return false
    return month in 1..12
}

private fun cardTitle(card: SavedCard): String {
    val digits = card.cardNumber.filter { it.isDigit() }
    val last4 = digits.takeLast(4)
    val brand = when {
        digits.startsWith("4") -> "Visa"
        digits.startsWith("34") || digits.startsWith("37") -> "American Express"
        digits.startsWith("5") || digits.startsWith("2") -> "Mastercard"
        digits.startsWith("6") -> "Discover"
        else -> "Card"
    }
    return "$brand •••• $last4"
}

private fun formatAddressLabel(address: SavedAddress): String {
    return listOf(
        address.name,
        address.street,
        listOf(address.city, address.state, address.pinCode)
            .filter { it.isNotBlank() }
            .joinToString(", ")
    )
        .filter { it.isNotBlank() }
        .joinToString("\n")
        .ifBlank { "Saved address" }
}

private fun supportedPaymentApps(context: Context): List<PaymentAppInfo> {
    val result = mutableListOf<PaymentAppInfo>()
    PAYMENT_APP_CANDIDATES.forEach { (packageName, fallbackLabel) ->
        try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            val label = context.packageManager.getApplicationLabel(info)
                .toString()
                .trim()
                .ifBlank { fallbackLabel }
            result.add(PaymentAppInfo(packageName, label))
        } catch (_: Exception) {
        }
    }
    return result
}
