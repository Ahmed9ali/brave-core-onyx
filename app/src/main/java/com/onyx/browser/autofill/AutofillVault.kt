package com.onyx.browser.autofill

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore

data class SavedPassword(
    val id: Long = 0L,
    val site: String,
    val username: String,
    val password: String,
    val note: String = ""
)

data class SavedCard(
    val id: Long = 0L,
    val cardNumber: String,
    val expiration: String,
    val securityCode: String = "",
    val nameOnCard: String = "",
    val billingAddress: String = "",
    val nickname: String = ""
)

data class SavedAddress(
    val id: Long = 0L,
    val country: String = "India",
    val name: String = "",
    val organization: String = "",
    val street: String = "",
    val city: String = "",
    val pinCode: String = "",
    val state: String = "",
    val phone: String = "",
    val email: String = ""
)

class AutofillVault private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = openPrefs(appContext)

    var savePasswords: Boolean
        get() = prefs.getBoolean(KEY_SAVE_PASSWORDS, true)
        set(value) = prefs.edit().putBoolean(KEY_SAVE_PASSWORDS, value).apply()

    var autoSignIn: Boolean
        get() = prefs.getBoolean(KEY_AUTO_SIGN_IN, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_SIGN_IN, value).apply()

    var saveAndFillPayments: Boolean
        get() = prefs.getBoolean(KEY_SAVE_AND_FILL_PAYMENTS, true)
        set(value) = prefs.edit().putBoolean(KEY_SAVE_AND_FILL_PAYMENTS, value).apply()

    var verifyPaymentAutofill: Boolean
        get() = prefs.getBoolean(KEY_VERIFY_PAYMENT_AUTOFILL, false)
        set(value) = prefs.edit().putBoolean(KEY_VERIFY_PAYMENT_AUTOFILL, value).apply()

    var saveSecurityCodes: Boolean
        get() = prefs.getBoolean(KEY_SAVE_SECURITY_CODES, true)
        set(value) = prefs.edit().putBoolean(KEY_SAVE_SECURITY_CODES, value).apply()

    var saveAndFillAddresses: Boolean
        get() = prefs.getBoolean(KEY_SAVE_AND_FILL_ADDRESSES, true)
        set(value) = prefs.edit().putBoolean(KEY_SAVE_AND_FILL_ADDRESSES, value).apply()

    var autofillWithBrave: Boolean
        get() = prefs.getBoolean(KEY_AUTOFILL_WITH_BRAVE, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTOFILL_WITH_BRAVE, value).apply()

    var autofillInPrivateTabs: Boolean
        get() = prefs.getBoolean(KEY_AUTOFILL_PRIVATE_TABS, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTOFILL_PRIVATE_TABS, value).apply()

    fun getPasswords(): List<SavedPassword> {
        val raw = prefs.getString(KEY_PASSWORDS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        SavedPassword(
                            id = item.optLong("id"),
                            site = item.optString("site"),
                            username = item.optString("username"),
                            password = item.optString("password"),
                            note = item.optString("note")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePassword(password: SavedPassword): SavedPassword {
        val list = getPasswords().toMutableList()
        if (password.id == 0L) {
            val item = password.copy(id = nextId(list.map { it.id }))
            list.add(item)
            writePasswords(list)
            return item
        }
        val index = list.indexOfFirst { it.id == password.id }
        if (index >= 0) {
            list[index] = password
        } else {
            list.add(password)
        }
        writePasswords(list)
        return password
    }

    fun deletePassword(id: Long) {
        writePasswords(getPasswords().filterNot { it.id == id })
    }

    fun clearPasswords() {
        prefs.edit().remove(KEY_PASSWORDS).apply()
    }

    fun getCards(): List<SavedCard> {
        val raw = prefs.getString(KEY_CARDS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        SavedCard(
                            id = item.optLong("id"),
                            cardNumber = item.optString("cardNumber"),
                            expiration = item.optString("expiration"),
                            securityCode = item.optString("securityCode"),
                            nameOnCard = item.optString("nameOnCard"),
                            billingAddress = item.optString("billingAddress"),
                            nickname = item.optString("nickname")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCard(card: SavedCard): SavedCard {
        val list = getCards().toMutableList()
        if (card.id == 0L) {
            val item = card.copy(id = nextId(list.map { it.id }))
            list.add(item)
            writeCards(list)
            return item
        }
        val index = list.indexOfFirst { it.id == card.id }
        if (index >= 0) {
            list[index] = card
        } else {
            list.add(card)
        }
        writeCards(list)
        return card
    }

    fun deleteCard(id: Long) {
        writeCards(getCards().filterNot { it.id == id })
    }

    fun getAddresses(): List<SavedAddress> {
        val raw = prefs.getString(KEY_ADDRESSES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        SavedAddress(
                            id = item.optLong("id"),
                            country = item.optString("country", "India"),
                            name = item.optString("name"),
                            organization = item.optString("organization"),
                            street = item.optString("street"),
                            city = item.optString("city"),
                            pinCode = item.optString("pinCode"),
                            state = item.optString("state"),
                            phone = item.optString("phone"),
                            email = item.optString("email")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveAddress(address: SavedAddress): SavedAddress {
        val list = getAddresses().toMutableList()
        if (address.id == 0L) {
            val item = address.copy(id = nextId(list.map { it.id }))
            list.add(item)
            writeAddresses(list)
            return item
        }
        val index = list.indexOfFirst { it.id == address.id }
        if (index >= 0) {
            list[index] = address
        } else {
            list.add(address)
        }
        writeAddresses(list)
        return address
    }

    fun deleteAddress(id: Long) {
        writeAddresses(getAddresses().filterNot { it.id == id })
    }

    fun clearPayments() {
        prefs.edit().remove(KEY_CARDS).apply()
    }

    fun clearAddresses() {
        prefs.edit().remove(KEY_ADDRESSES).apply()
    }

    fun importPasswordsCsv(csv: String): Int {
        val rows = parseCsv(csv)
        if (rows.isEmpty()) return 0

        val header = rows.first().map { it.trim().lowercase() }
        val hasHeader = header.any { it in HEADER_NAMES } &&
            (header.any { it == "password" } || (header.any { it == "url" } && header.any { it == "username" }))

        val headerIndex = header.withIndex().associate { it.value to it.index }
        val urlIndex = if (hasHeader) {
            headerIndex["url"] ?: headerIndex["origin"] ?: headerIndex["hostname"] ?: headerIndex["site"] ?: 0
        } else 0
        val usernameIndex = if (hasHeader) {
            headerIndex["username"] ?: headerIndex["login"] ?: headerIndex["email"] ?: 1
        } else 1
        val passwordIndex = if (hasHeader) headerIndex["password"] ?: headerIndex["pass"] ?: 2 else 2
        val nameIndex = if (hasHeader) headerIndex["name"] ?: headerIndex["title"] ?: -1 else -1
        val noteIndex = if (hasHeader) headerIndex["note"] ?: headerIndex["notes"] ?: -1 else -1

        val existing = getPasswords().toMutableList()
        var nextId = (existing.maxOfOrNull { it.id } ?: 0L) + 1L
        var imported = 0

        for (i in if (hasHeader) 1 until rows.size else 0 until rows.size) {
            val row = rows[i]
            val rawUrl = row.getOrNull(urlIndex)?.trim().orEmpty()
            val username = row.getOrNull(usernameIndex)?.trim().orEmpty()
            val password = row.getOrNull(passwordIndex).orEmpty()
            if (username.isBlank() || password.isBlank()) continue

            var site = siteFromUrl(rawUrl)
            if (site.isBlank() && nameIndex >= 0) {
                site = siteFromUrl(row.getOrNull(nameIndex)?.trim().orEmpty())
            }
            if (site.isBlank()) continue

            val note = if (noteIndex >= 0) row.getOrNull(noteIndex).orEmpty() else ""
            val index = existing.indexOfFirst {
                it.site.equals(site, ignoreCase = true) &&
                    it.username.equals(username, ignoreCase = true)
            }
            if (index >= 0) {
                existing[index] = existing[index].copy(password = password, note = note)
            } else {
                existing.add(
                    SavedPassword(
                        id = nextId++,
                        site = site,
                        username = username,
                        password = password,
                        note = note
                    )
                )
            }
            imported++
        }

        if (imported > 0) {
            writePasswords(existing)
        }
        return imported
    }

    fun exportPasswordsCsv(): String {
        val builder = StringBuilder("name,url,username,password,note\n")
        getPasswords().forEach { item ->
            val url = if (item.site.contains("://")) item.site else "https://${item.site}"
            builder
                .append(csvEscape(item.site)).append(',')
                .append(csvEscape(url)).append(',')
                .append(csvEscape(item.username)).append(',')
                .append(csvEscape(item.password)).append(',')
                .append(csvEscape(item.note)).append('\n')
        }
        return builder.toString()
    }

    private fun writePasswords(list: List<SavedPassword>) {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("site", item.site)
                    .put("username", item.username)
                    .put("password", item.password)
                    .put("note", item.note)
            )
        }
        prefs.edit().putString(KEY_PASSWORDS, array.toString()).apply()
    }

    private fun writeCards(list: List<SavedCard>) {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("cardNumber", item.cardNumber)
                    .put("expiration", item.expiration)
                    .put("securityCode", item.securityCode)
                    .put("nameOnCard", item.nameOnCard)
                    .put("billingAddress", item.billingAddress)
                    .put("nickname", item.nickname)
            )
        }
        prefs.edit().putString(KEY_CARDS, array.toString()).apply()
    }

    private fun writeAddresses(list: List<SavedAddress>) {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("country", item.country)
                    .put("name", item.name)
                    .put("organization", item.organization)
                    .put("street", item.street)
                    .put("city", item.city)
                    .put("pinCode", item.pinCode)
                    .put("state", item.state)
                    .put("phone", item.phone)
                    .put("email", item.email)
            )
        }
        prefs.edit().putString(KEY_ADDRESSES, array.toString()).apply()
    }

    private fun nextId(ids: List<Long>): Long = (ids.maxOrNull() ?: 0L) + 1L

    private fun siteFromUrl(raw: String): String {
        val value = raw.trim()
        if (value.isBlank()) return ""
        return try {
            val withScheme = if (value.contains("://")) value else "https://$value"
            val uri = Uri.parse(withScheme)
            val host = uri.host?.removePrefix("www.")?.trim().orEmpty()
            host.ifBlank { value.removePrefix("www.").substringBefore('/') }
        } catch (_: Exception) {
            value.removePrefix("www.").substringBefore('/')
        }
    }

    companion object {
        private const val TAG = "AutofillVault"
        private const val PREFS_FILE = "onyx_autofill_vault"
        private const val FALLBACK_PREFS_FILE = "onyx_autofill_vault_fallback"
        private const val MASTER_KEY_ALIAS = "onyx_autofill_master_key"

        private const val KEY_PASSWORDS = "passwords_json"
        private const val KEY_CARDS = "cards_json"
        private const val KEY_ADDRESSES = "addresses_json"
        private const val KEY_SAVE_PASSWORDS = "save_passwords"
        private const val KEY_AUTO_SIGN_IN = "auto_sign_in"
        private const val KEY_SAVE_AND_FILL_PAYMENTS = "save_and_fill_payments"
        private const val KEY_VERIFY_PAYMENT_AUTOFILL = "verify_payment_autofill"
        private const val KEY_SAVE_SECURITY_CODES = "save_security_codes"
        private const val KEY_SAVE_AND_FILL_ADDRESSES = "save_and_fill_addresses"
        private const val KEY_AUTOFILL_WITH_BRAVE = "autofill_with_brave"
        private const val KEY_AUTOFILL_PRIVATE_TABS = "autofill_private_tabs"

        private val HEADER_NAMES = setOf(
            "name", "url", "origin", "hostname", "site",
            "username", "login", "email", "password", "pass", "note", "notes", "title"
        )

        @Volatile
        private var instance: AutofillVault? = null

        fun getInstance(context: Context): AutofillVault {
            return instance ?: synchronized(this) {
                instance ?: AutofillVault(context.applicationContext).also { instance = it }
            }
        }

        private fun openPrefs(context: Context): SharedPreferences {
            return try {
                createEncryptedPrefs(context)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open encrypted autofill preferences; attempting reset", e)
                try {
                    context.deleteSharedPreferences(PREFS_FILE)
                    val keyStore = KeyStore.getInstance("AndroidKeyStore")
                    keyStore.load(null)
                    keyStore.deleteEntry(MASTER_KEY_ALIAS)
                    createEncryptedPrefs(context)
                } catch (fallbackError: Exception) {
                    Log.e(TAG, "Encrypted autofill preferences unavailable; using fallback", fallbackError)
                    context.getSharedPreferences(FALLBACK_PREFS_FILE, Context.MODE_PRIVATE)
                }
            }
        }

        private fun createEncryptedPrefs(context: Context): SharedPreferences {
            val spec = KeyGenParameterSpec.Builder(
                MASTER_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build()
            val masterKey = MasterKey.Builder(context, MASTER_KEY_ALIAS)
                .setKeyGenParameterSpec(spec)
                .build()
            return EncryptedSharedPreferences.create(
                context,
                PREFS_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }

        private fun parseCsv(input: String): List<List<String>> {
            val text = input.removePrefix("\uFEFF")
            val rows = mutableListOf<List<String>>()
            val row = mutableListOf<String>()
            val field = StringBuilder()
            var inQuotes = false
            var index = 0

            while (index < text.length) {
                val c = text[index]
                if (inQuotes) {
                    if (c == '"') {
                        if (index + 1 < text.length && text[index + 1] == '"') {
                            field.append('"')
                            index++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(c)
                    }
                } else {
                    when (c) {
                        '"' -> inQuotes = true
                        ',' -> {
                            row.add(field.toString())
                            field.clear()
                        }
                        '\r' -> Unit
                        '\n' -> {
                            row.add(field.toString())
                            field.clear()
                            if (row.any { it.isNotBlank() }) rows.add(row.toList())
                            row.clear()
                        }
                        else -> field.append(c)
                    }
                }
                index++
            }

            if (field.isNotEmpty() || row.isNotEmpty()) {
                row.add(field.toString())
                if (row.any { it.isNotBlank() }) rows.add(row.toList())
            }
            return rows
        }

        private fun csvEscape(value: String): String {
            if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
                return "\"${value.replace("\"", "\"\"")}\""
            }
            return value
        }
    }
}
