package com.onyx.browser.ui.downloads

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.text.format.DateUtils
import android.text.format.Formatter
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.WebSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import com.onyx.browser.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.onyx.browser.MainActivity
import com.onyx.browser.data.local.AppDatabase
import com.onyx.browser.data.model.DownloadItem
import com.onyx.browser.data.preferences.BrowserPreferences
import com.onyx.browser.download.DownloadEngineManager
import com.onyx.browser.download.DownloadHandler
import com.onyx.browser.download.DownloadTaskSnapshot
import com.onyx.browser.download.FileUtils
import com.onyx.browser.ui.components.AppAlertDialog
import com.onyx.browser.ui.settings.DownloadSettingsActivity
import com.onyx.browser.ui.theme.OnyxTheme
import com.onyx.browser.ui.viewmodel.DownloadsViewModel
import com.onyx.browser.web.LocalFileLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DownloadsActivity : ComponentActivity() {

    companion object {
        const val EXTRA_INSTALL_APK_PATH = "com.onyx.browser.extra.INSTALL_APK_PATH"
    }

    private lateinit var viewModel: DownloadsViewModel
    private lateinit var preferences: BrowserPreferences
    private lateinit var database: AppDatabase
    private var pendingApkInstallPath: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        viewModel = ViewModelProvider(this)[DownloadsViewModel::class.java]
        preferences = BrowserPreferences.getInstance(this)
        database = AppDatabase.getInstance(this)

        handleIncomingIntent(intent)

        setContent {
            val isDark = when (preferences.themeMode) {
                BrowserPreferences.THEME_DARK -> true
                BrowserPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            val allDownloads by viewModel.allDownloads.collectAsState()
            val filteredDownloads by viewModel.filteredDownloads.collectAsState()
            val categoryFilter by viewModel.categoryFilter.collectAsState()
            val searchQuery by viewModel.searchQuery.collectAsState()
            val activeSnapshots by DownloadEngineManager.snapshotsFlow.collectAsState()

            var selectedIds by remember { mutableStateOf(setOf<Long>()) }
            var itemForOptions by remember { mutableStateOf<DownloadItem?>(null) }
            var activeDownloadForOptions by remember { mutableStateOf<DownloadItem?>(null) }
            var itemDetailsToShow by remember { mutableStateOf<DownloadItem?>(null) }
            var itemToRename by remember { mutableStateOf<DownloadItem?>(null) }
            var itemToDelete by remember { mutableStateOf<DownloadItem?>(null) }
            var showBatchDeleteDialog by remember { mutableStateOf(false) }

            OnyxTheme(darkTheme = isDark, isAmoled = false) {
                DownloadsScreen(
                    darkTheme = isDark,
                    downloads = filteredDownloads,
                    allDownloads = allDownloads,
                    activeSnapshots = activeSnapshots,
                    categoryFilter = categoryFilter,
                    onCategorySelect = { viewModel.setCategoryFilter(it) },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                    selectedIds = selectedIds,
                    onToggleSelect = { item ->
                        selectedIds = if (selectedIds.contains(item.id)) {
                            selectedIds - item.id
                        } else {
                            selectedIds + item.id
                        }
                    },
                    onSelectAll = {
                        selectedIds = if (selectedIds.size == filteredDownloads.size && filteredDownloads.isNotEmpty()) {
                            emptySet()
                        } else {
                            filteredDownloads.map { it.id }.toSet()
                        }
                    },
                    onClearSelection = { selectedIds = emptySet() },
                    onShareSelected = { ids ->
                        val itemsToShare = allDownloads.filter { ids.contains(it.id) }
                        shareMultipleFiles(itemsToShare)
                    },
                    onDeleteSelected = { showBatchDeleteDialog = true },
                    onBackClick = { finish() },
                    onSettingsClick = {
                        startActivity(Intent(this@DownloadsActivity, DownloadSettingsActivity::class.java))
                    },
                    onOpenSystemDownloads = { openSystemDownloadsFolder() },
                    onItemClick = { item -> openFile(item) },
                    onItemLongClick = { item -> selectedIds = setOf(item.id) },
                    onOptionsClick = { item ->
                        val snapshot = DownloadEngineManager.snapshotsFlow.value[item.id]
                        val isActive = if (snapshot != null) {
                            snapshot.status == DownloadItem.STATUS_RUNNING ||
                                snapshot.status == DownloadItem.STATUS_PAUSED ||
                                snapshot.status == DownloadItem.STATUS_PENDING
                        } else {
                            item.status == DownloadItem.STATUS_PAUSED ||
                                item.status == DownloadItem.STATUS_RUNNING
                        }
                        if (isActive) {
                            activeDownloadForOptions = item
                        } else {
                            itemForOptions = item
                        }
                    },
                    onActionClick = { item -> toggleDownloadAction(item) },
                    onCancelClick = { item -> cancelOngoingDownload(item) }
                )

                if (activeDownloadForOptions != null) {
                    val activeItem = activeDownloadForOptions!!
                    ActiveDownloadOptionsDialog(
                        item = activeItem,
                        onDismiss = { activeDownloadForOptions = null },
                        onShare = {
                            activeDownloadForOptions = null
                            shareFile(activeItem)
                        },
                        onRename = {
                            activeDownloadForOptions = null
                            itemToRename = activeItem
                        },
                        onDelete = {
                            activeDownloadForOptions = null
                            itemToDelete = activeItem
                        }
                    )
                }

                // ── 3-Dot Options Bottom Sheet ─────────────────────────────────
                if (itemForOptions != null) {
                    val currentItem = itemForOptions!!
                    DownloadItemOptionsMenuSheet(
                        item = currentItem,
                        onDismiss = { itemForOptions = null },
                        onOpenOrInstall = {
                            itemForOptions = null
                            openFile(currentItem)
                        },
                        onOpenInFolder = {
                            itemForOptions = null
                            openInFileManager(currentItem)
                        },
                        onShare = {
                            itemForOptions = null
                            shareFile(currentItem)
                        },
                        onDownloadAgain = {
                            itemForOptions = null
                            redownloadItem(currentItem)
                        },
                        onCopyLink = {
                            itemForOptions = null
                            copyUrl(currentItem.url)
                        },
                        onOpenWebsite = {
                            itemForOptions = null
                            openOriginalSite(currentItem)
                        },
                        onRename = {
                            itemForOptions = null
                            itemToRename = currentItem
                        },
                        onViewDetails = {
                            itemForOptions = null
                            itemDetailsToShow = currentItem
                        },
                        onDelete = {
                            itemForOptions = null
                            val fileExists = FileUtils.doesFileExist(currentItem.filePath, this@DownloadsActivity)
                            if (fileExists) {
                                itemToDelete = currentItem
                            } else {
                                deleteDownload(currentItem)
                            }
                        }
                    )
                }

                // ── File Details Bottom Sheet ──────────────────────────────────
                if (itemDetailsToShow != null) {
                    val currentDetails = itemDetailsToShow!!
                    DownloadDetailsSheet(
                        item = currentDetails,
                        onDismiss = { itemDetailsToShow = null },
                        onCopyToClipboard = { label, text -> copyToClipboard(label, text) },
                        onShareLink = { url ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, url)
                            }
                            startActivity(Intent.createChooser(shareIntent, "Share Download Link"))
                        },
                        onChecksumsComputed = { sha256, md5 ->
                            lifecycleScope.launch(Dispatchers.IO) {
                                try {
                                    val updated = currentDetails.copy(sha256 = sha256, md5 = md5)
                                    database.downloadDao().updateDownload(updated)
                                } catch (_: Exception) {}
                            }
                        },
                        computeChecksums = { path -> computeFileChecksums(path) }
                    )
                }

                // ── Rename File Dialog ─────────────────────────────────────────
                if (itemToRename != null) {
                    val toRename = itemToRename!!
                    var newNameInput by remember(toRename) { mutableStateOf(toRename.fileName) }
                    AppAlertDialog(
                        title = "Rename File",
                        text = {
                            Column {
                                Text(
                                    text = "Enter a new file name:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = newNameInput,
                                    onValueChange = { newNameInput = it },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButtonText = "Rename",
                        onConfirm = {
                            val trimmed = newNameInput.trim()
                            if (trimmed.isNotBlank() && trimmed != toRename.fileName) {
                                renameFile(toRename, trimmed)
                            }
                            itemToRename = null
                        },
                        onDismissRequest = { itemToRename = null }
                    )
                }

                // ── Single Item Delete Dialog ──────────────────────────────────
                if (itemToDelete != null) {
                    val toDelete = itemToDelete!!
                    AppAlertDialog(
                        title = "Delete download?",
                        text = {
                            Text("Are you sure you want to delete '${toDelete.fileName}'? This will permanently remove the file from storage and download history.")
                        },
                        confirmButtonText = "Delete",
                        isDestructive = true,
                        onConfirm = {
                            deleteDownload(toDelete)
                            itemToDelete = null
                        },
                        onDismissRequest = { itemToDelete = null }
                    )
                }

                // ── Batch Delete Dialog ────────────────────────────────────────
                if (showBatchDeleteDialog) {
                    val count = selectedIds.size
                    AppAlertDialog(
                        title = "Delete $count downloads?",
                        text = {
                            Text("Are you sure you want to delete $count selected items? Physical files will be removed from storage and history.")
                        },
                        confirmButtonText = "Delete All",
                        isDestructive = true,
                        onConfirm = {
                            val itemsToDelete = allDownloads.filter { selectedIds.contains(it.id) }
                            deleteMultipleDownloads(itemsToDelete)
                            selectedIds = emptySet()
                            showBatchDeleteDialog = false
                        },
                        onDismissRequest = { showBatchDeleteDialog = false }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val pendingPath = pendingApkInstallPath
        if (pendingPath != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && packageManager.canRequestPackageInstalls()) {
                pendingApkInstallPath = null
                ApkInstallerHelper.launchPackageInstaller(this, pendingPath)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val apkPath = intent?.getStringExtra(EXTRA_INSTALL_APK_PATH) ?: return
        intent.removeExtra(EXTRA_INSTALL_APK_PATH)
        if (apkPath.isNotBlank()) {
            ApkInstallerHelper.installApk(
                activity = this,
                filePath = apkPath,
                fileName = File(apkPath).name,
                onPermissionNeeded = { pendingPath ->
                    pendingApkInstallPath = pendingPath
                }
            )
        }
    }

    private fun openSystemDownloadsFolder() {
        try {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Could not open system downloads", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openFile(item: DownloadItem) {
        val resolvedPath = FileUtils.resolveExistingPath(item.filePath, this)
        if (resolvedPath == null) {
            Toast.makeText(this, "File not found or deleted", Toast.LENGTH_SHORT).show()
            return
        }

        val targetItem = if (resolvedPath != item.filePath) {
            val realFile = File(resolvedPath)
            val realName = realFile.name
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    database.downloadDao().markCompleted(
                        id = item.id,
                        status = item.status,
                        fileName = realName,
                        filePath = resolvedPath,
                        fileSize = item.fileSize,
                        downloadedBytes = item.downloadedBytes,
                        sha256 = item.sha256,
                        md5 = item.md5
                    )
                } catch (_: Exception) {}
            }
            item.copy(fileName = realName, filePath = resolvedPath)
        } else {
            item
        }

        if (ApkInstallerHelper.isApkFile(targetItem.fileName, targetItem.mimeType)) {
            ApkInstallerHelper.installApk(
                activity = this,
                filePath = targetItem.filePath,
                fileName = targetItem.fileName,
                onPermissionNeeded = { pendingPath ->
                    pendingApkInstallPath = pendingPath
                }
            )
            return
        }

        if (LocalFileLoader.isWebDocument(targetItem.fileName, targetItem.mimeType)) {
            val target = targetItem.filePath
            val uri = if (target.startsWith("content://", ignoreCase = true) || target.startsWith("file://", ignoreCase = true)) {
                Uri.parse(target)
            } else {
                Uri.fromFile(File(target))
            }
            val intent = Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = uri
                putExtra(MainActivity.EXTRA_FROM_DOWNLOADS, true)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
            finish()
            return
        }

        if (targetItem.filePath.startsWith("content://", ignoreCase = true)) {
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(targetItem.filePath), targetItem.mimeType.ifEmpty { "*/*" })
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
                return
            } catch (e: Exception) {
                Toast.makeText(this, "Cannot open file: ${e.message}", Toast.LENGTH_SHORT).show()
                return
            }
        }

        val file = File(targetItem.filePath)
        if (!file.exists()) {
            Toast.makeText(this, "File does not exist: ${targetItem.fileName}", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                val resolvedMime = targetItem.mimeType.ifBlank {
                    val ext = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
                    MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
                }
                setDataAndType(uri, resolvedMime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openInFileManager(item: DownloadItem) {
        val resolvedPath = FileUtils.resolveExistingPath(item.filePath, this)
        if (resolvedPath == null) {
            Toast.makeText(this, "File not found or deleted", Toast.LENGTH_SHORT).show()
            return
        }
        openFileManagerFolder(resolvedPath)
    }

    private fun openFileManagerFolder(targetFilePath: String? = null) {
        val parentFolder: File? = try {
            if (!targetFilePath.isNullOrBlank() && !targetFilePath.startsWith("content://", ignoreCase = true)) {
                val clean = if (targetFilePath.startsWith("file://", ignoreCase = true)) {
                    Uri.parse(targetFilePath).path ?: targetFilePath.removePrefix("file://")
                } else {
                    targetFilePath
                }
                File(clean).parentFile?.takeIf { it.exists() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }

        val downloadsDir: File = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val targetDir = parentFolder ?: downloadsDir

        try {
            val downloadsIntent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (downloadsIntent.resolveActivity(packageManager) != null) {
                startActivity(downloadsIntent)
                return
            }
        } catch (_: Exception) {}

        try {
            val downloadsDocUri = Uri.parse("content://com.android.externalstorage.documents/document/primary:Download")
            val docIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(downloadsDocUri, "vnd.android.document/directory")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (docIntent.resolveActivity(packageManager) != null) {
                startActivity(docIntent)
                return
            }
        } catch (_: Exception) {}

        try {
            val rootUri = Uri.parse("content://com.android.externalstorage.documents/root/primary")
            val rootIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(rootUri, "vnd.android.document/root")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (rootIntent.resolveActivity(packageManager) != null) {
                startActivity(rootIntent)
                return
            }
        } catch (_: Exception) {}

        try {
            val folderUri = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    FileProvider.getUriForFile(this, "$packageName.fileprovider", targetDir)
                } else {
                    Uri.fromFile(targetDir)
                }
            } catch (_: Exception) {
                Uri.fromFile(targetDir)
            }

            val folderIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(folderUri, "vnd.android.document/directory")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (folderIntent.resolveActivity(packageManager) != null) {
                startActivity(folderIntent)
                return
            }
        } catch (_: Exception) {}

        val fileManagerPackages = listOf(
            "com.google.android.apps.nbu.files",
            "com.sec.android.app.myfiles",
            "com.mi.android.globalFileexplorer",
            "com.coloros.filemanager",
            "com.oneplus.filemanager",
            "com.huawei.hidisk",
            "com.lenovo.filebrowser",
            "pl.solidexplorer2",
            "com.mixplorer",
            "nextapp.fx",
            "ru.zdevs.zarchiver",
            "com.ghisler.android.TotalCommander",
            "com.google.android.documentsui",
            "com.android.documentsui"
        )

        for (pkg in fileManagerPackages) {
            try {
                val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                    return
                }
            } catch (_: Exception) {}
        }

        try {
            val pickerIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(Intent.createChooser(pickerIntent, "Open in file manager"))
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open file manager: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openOriginalSite(item: DownloadItem) {
        val rawUrl = item.url.trim()
        if (rawUrl.isBlank() || rawUrl.startsWith("data:", ignoreCase = true) || rawUrl.startsWith("blob:", ignoreCase = true)) {
            Toast.makeText(this, "Original website not available for locally generated file", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(rawUrl)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
        finish()
    }

    private fun shareFile(item: DownloadItem) {
        val resolvedPath = FileUtils.resolveExistingPath(item.filePath, this)
        if (resolvedPath == null) {
            Toast.makeText(this, "File not found or deleted", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val uri: Uri = if (resolvedPath.startsWith("content://")) {
                Uri.parse(resolvedPath)
            } else {
                val file = File(resolvedPath)
                if (file.exists()) {
                    FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
                } else {
                    Toast.makeText(this, "File not found or deleted", Toast.LENGTH_SHORT).show()
                    return
                }
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                val ext = MimeTypeMap.getFileExtensionFromUrl(resolvedPath)
                val resolvedMime = item.mimeType.ifBlank {
                    MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
                }
                type = resolvedMime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share ${item.fileName}"))
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot share file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareMultipleFiles(items: List<DownloadItem>) {
        val uris = ArrayList<Uri>()
        for (item in items) {
            val resolvedPath = FileUtils.resolveExistingPath(item.filePath, this) ?: continue
            val uri = if (resolvedPath.startsWith("content://")) {
                Uri.parse(resolvedPath)
            } else {
                val file = File(resolvedPath)
                if (file.exists()) {
                    FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
                } else null
            }
            if (uri != null) uris.add(uri)
        }
        if (uris.isEmpty()) {
            Toast.makeText(this, "Selected files are deleted or missing from storage", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_STREAM, uris[0])
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            startActivity(Intent.createChooser(intent, "Share ${uris.size} files"))
        } catch (e: Exception) {
            Toast.makeText(this, "Could not share files: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun redownloadItem(item: DownloadItem) {
        val rawUrl = item.url.trim()
        if (rawUrl.isBlank()) {
            Toast.makeText(this, "Cannot re-download: missing URL", Toast.LENGTH_SHORT).show()
            return
        }
        val isLocalData = rawUrl.startsWith("data:", ignoreCase = true) || rawUrl.startsWith("blob:", ignoreCase = true)
        if (isLocalData) {
            Toast.makeText(this, "Cannot re-download locally generated file directly", Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, "Starting download: ${item.fileName}", Toast.LENGTH_SHORT).show()
        DownloadHandler.handleDownload(
            activity = this,
            coroutineScope = lifecycleScope,
            url = rawUrl,
            userAgent = WebSettings.getDefaultUserAgent(this),
            contentDisposition = "",
            mimeType = item.mimeType,
            contentLength = item.fileSize,
            cookies = CookieManager.getInstance().getCookie(rawUrl).orEmpty(),
            referer = rawUrl
        )
    }

    private fun copyUrl(url: String) {
        if (url.isBlank()) {
            Toast.makeText(this, "Download link not available", Toast.LENGTH_SHORT).show()
            return
        }
        copyToClipboard("Download Link", url)
    }

    private fun copyToClipboard(label: String, text: String) {
        if (text.isBlank()) return
        val clip = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clip.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(this, "$label copied", Toast.LENGTH_SHORT).show()
    }

    private fun renameFile(item: DownloadItem, newName: String) {
        val illegalChars = Regex("[\\\\/:*?\"<>|]")
        if (illegalChars.containsMatchIn(newName)) {
            Toast.makeText(this, "Invalid characters in file name", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val resolvedOldPath = FileUtils.resolveExistingPath(item.filePath, this@DownloadsActivity) ?: item.filePath
            var newPath = resolvedOldPath

            if (resolvedOldPath.startsWith("content://")) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
                        }
                        contentResolver.update(Uri.parse(resolvedOldPath), values, null, null)
                    }
                } catch (_: Exception) {}
            } else {
                try {
                    val oldFile = File(resolvedOldPath)
                    if (oldFile.exists()) {
                        val newFile = File(oldFile.parentFile, newName)
                        if (newFile.exists()) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(this@DownloadsActivity, "A file with this name already exists", Toast.LENGTH_SHORT).show()
                            }
                            return@launch
                        }
                        if (oldFile.renameTo(newFile)) {
                            newPath = newFile.absolutePath
                            MediaScannerConnection.scanFile(this@DownloadsActivity, arrayOf(newPath), null, null)
                        }
                    }
                } catch (_: Exception) {}
            }

            DownloadEngineManager.getTask(item.id)?.let { task ->
                task.fileName = newName
            }

            val updatedItem = item.copy(
                fileName = newName,
                filePath = newPath
            )
            database.downloadDao().updateDownload(updatedItem)

            withContext(Dispatchers.Main) {
                Toast.makeText(this@DownloadsActivity, "Renamed to $newName", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteDownload(item: DownloadItem) {
        DownloadEngineManager.cancelDownload(item.id)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val resolvedPath = FileUtils.resolveExistingPath(item.filePath, this@DownloadsActivity) ?: item.filePath
                if (resolvedPath.startsWith("content://")) {
                    contentResolver.delete(Uri.parse(resolvedPath), null, null)
                } else {
                    val file = File(resolvedPath)
                    if (file.exists()) file.delete()
                }
            } catch (_: Exception) {}

            try {
                val tempDir = File(cacheDir, "onyx_downloads")
                File(tempDir, "task_${item.id}.part").delete()
                File(tempDir, "task_${item.id}.part.chunks").delete()
            } catch (_: Exception) {}

            try {
                database.downloadDao().deleteDownload(item)
                database.downloadDao().deleteById(item.id)
            } catch (_: Exception) {}

            withContext(Dispatchers.Main) {
                Toast.makeText(this@DownloadsActivity, "Deleted ${item.fileName}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteMultipleDownloads(items: List<DownloadItem>) {
        lifecycleScope.launch(Dispatchers.IO) {
            var count = 0
            for (item in items) {
                DownloadEngineManager.cancelDownload(item.id)
                try {
                    val resolvedPath = FileUtils.resolveExistingPath(item.filePath, this@DownloadsActivity) ?: item.filePath
                    if (resolvedPath.startsWith("content://")) {
                        contentResolver.delete(Uri.parse(resolvedPath), null, null)
                    } else {
                        val file = File(resolvedPath)
                        if (file.exists()) file.delete()
                    }
                } catch (_: Exception) {}

                try {
                    val tempDir = File(cacheDir, "onyx_downloads")
                    File(tempDir, "task_${item.id}.part").delete()
                    File(tempDir, "task_${item.id}.part.chunks").delete()
                } catch (_: Exception) {}

                try {
                    database.downloadDao().deleteDownload(item)
                    database.downloadDao().deleteById(item.id)
                    count++
                } catch (_: Exception) {}
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(this@DownloadsActivity, "Deleted $count downloads", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun toggleDownloadAction(item: DownloadItem) {
        val snapshot = DownloadEngineManager.snapshotsFlow.value[item.id]
        if (snapshot != null) {
            if (snapshot.status == DownloadItem.STATUS_RUNNING) {
                DownloadEngineManager.pauseDownload(item.id)
            } else if (snapshot.status == DownloadItem.STATUS_PAUSED) {
                DownloadEngineManager.resumeDownload(item.id)
            } else if (snapshot.status == DownloadItem.STATUS_FAILED) {
                DownloadEngineManager.retryDownload(item.id)
            }
        } else {
            if (item.status == DownloadItem.STATUS_PAUSED || item.status == DownloadItem.STATUS_FAILED || item.status == DownloadItem.STATUS_RUNNING) {
                DownloadEngineManager.resumeExistingDownload(this, item)
            }
        }
    }

    private fun cancelOngoingDownload(item: DownloadItem) {
        DownloadEngineManager.cancelDownload(item.id)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                database.downloadDao().deleteById(item.id)
            } catch (_: Exception) {}
            withContext(Dispatchers.Main) {
                Toast.makeText(this@DownloadsActivity, "Download cancelled", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun computeFileChecksums(filePath: String): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val resolvedPath = FileUtils.resolveExistingPath(filePath, this@DownloadsActivity) ?: filePath
            val inputStream = if (resolvedPath.startsWith("content://")) {
                contentResolver.openInputStream(Uri.parse(resolvedPath))
            } else {
                val file = File(resolvedPath)
                if (file.exists() && file.canRead()) FileInputStream(file) else null
            } ?: return@withContext null

            val sha256Digest = MessageDigest.getInstance("SHA-256")
            val md5Digest = MessageDigest.getInstance("MD5")
            val buffer = ByteArray(64 * 1024)
            inputStream.use { stream ->
                var bytesRead: Int
                while (stream.read(buffer).also { bytesRead = it } != -1) {
                    sha256Digest.update(buffer, 0, bytesRead)
                    md5Digest.update(buffer, 0, bytesRead)
                }
            }
            val sha256 = sha256Digest.digest().joinToString("") { "%02x".format(it) }
            val md5 = md5Digest.digest().joinToString("") { "%02x".format(it) }
            Pair(sha256, md5)
        } catch (_: Exception) {
            null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    darkTheme: Boolean,
    downloads: List<DownloadItem>,
    allDownloads: List<DownloadItem>,
    activeSnapshots: Map<Long, DownloadTaskSnapshot>,
    categoryFilter: Int,
    onCategorySelect: (Int) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedIds: Set<Long>,
    onToggleSelect: (DownloadItem) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onShareSelected: (Set<Long>) -> Unit,
    onDeleteSelected: () -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOpenSystemDownloads: () -> Unit,
    onItemClick: (DownloadItem) -> Unit,
    onItemLongClick: (DownloadItem) -> Unit,
    onOptionsClick: (DownloadItem) -> Unit,
    onActionClick: (DownloadItem) -> Unit,
    onCancelClick: (DownloadItem) -> Unit
) {
    var isSearchActive by remember { mutableStateOf(false) }
    val isSelectionMode = selectedIds.isNotEmpty()
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = LocalView.current
    val background = MaterialTheme.colorScheme.background

    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        window.statusBarColor = background.toArgb()
        window.navigationBarColor = background.toArgb()
    }

    BackHandler(enabled = isSelectionMode || isSearchActive) {
        if (isSelectionMode) {
            onClearSelection()
        } else {
            isSearchActive = false
            onSearchQueryChange("")
        }
    }

    val usedBytes = remember(allDownloads) {
        allDownloads.sumOf { it.fileSize.coerceAtLeast(0L) }
    }
    val usedStorageText = remember(context, usedBytes) {
        Formatter.formatFileSize(context, usedBytes)
    }
    val totalStorageText = remember(context) {
        val totalBytes = try {
            StatFs(Environment.getExternalStorageDirectory().absolutePath).totalBytes
        } catch (_: Exception) {
            0L
        }
        Formatter.formatFileSize(context, totalBytes)
    }
    val activeDownloadIds = remember(activeSnapshots) {
        activeSnapshots.values
            .filter {
                it.status == DownloadItem.STATUS_RUNNING ||
                        it.status == DownloadItem.STATUS_PAUSED ||
                        it.status == DownloadItem.STATUS_PENDING
            }
            .map { it.id }
            .toSet()
    }
    val downloadEntries = remember(downloads, activeDownloadIds) {
        buildDownloadEntries(downloads, activeDownloadIds)
    }

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    title = {
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onClearSelection) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close selection mode",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onSelectAll) {
                            Icon(
                                imageVector = Icons.Default.SelectAll,
                                contentDescription = if (selectedIds.size == downloads.size && downloads.isNotEmpty()) "Deselect all" else "Select all",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(onClick = { onShareSelected(selectedIds) }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share selected",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(onClick = onDeleteSelected) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete selected",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = background
                    )
                )
            } else if (isSearchActive) {
                DownloadsSearchTopBar(
                    darkTheme = darkTheme,
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onCloseSearch = {
                        isSearchActive = false
                        onSearchQueryChange("")
                    },
                    placeholder = stringResource(R.string.search_downloads_hint)
                )
            } else {
                DownloadsTopBar(
                    background = background,
                    onSettingsClick = onSettingsClick,
                    onSearchClick = { isSearchActive = true },
                    onCloseClick = onBackClick,
                    showSearchAction = allDownloads.isNotEmpty()
                )
            }
        },
        containerColor = background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Text(
                text = "Using $usedStorageText of $totalStorageText",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            if (downloads.isEmpty()) {
                if (searchQuery.isBlank()) {
                    DownloadEmptyState(darkTheme = darkTheme)
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No results for '$searchQuery'",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 0.dp, bottom = 16.dp)
                ) {
                    items(downloadEntries, key = { it.key }) { entry ->
                        when (entry) {
                            is DownloadListEntry.Header -> DownloadDateHeader(entry.title)
                            is DownloadListEntry.ImageRow -> DownloadImageRow(
                                items = entry.items,
                                activeSnapshots = activeSnapshots,
                                selectedIds = selectedIds,
                                isSelectionMode = isSelectionMode,
                                onItemClick = { item ->
                                    if (isSelectionMode) onToggleSelect(item) else onItemClick(item)
                                },
                                onItemLongClick = { item ->
                                    if (isSelectionMode) onToggleSelect(item) else onItemLongClick(item)
                                },
                                onToggleSelect = onToggleSelect,
                                onActionClick = onActionClick,
                                onCancelClick = onCancelClick
                            )
                            is DownloadListEntry.FileRow -> {
                                val item = entry.item
                                DownloadItemRow(
                                    item = item,
                                    snapshot = activeSnapshots[item.id],
                                    isSelectionMode = isSelectionMode,
                                    isSelected = selectedIds.contains(item.id),
                                    onClick = {
                                        if (isSelectionMode) {
                                            onToggleSelect(item)
                                        } else {
                                            onItemClick(item)
                                        }
                                    },
                                    onLongClick = {
                                        if (isSelectionMode) {
                                            onToggleSelect(item)
                                        } else {
                                            onItemLongClick(item)
                                        }
                                    },
                                    onToggleSelect = { onToggleSelect(item) },
                                    onOptionsClick = { onOptionsClick(item) },
                                    onActionClick = { onActionClick(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadEmptyState(darkTheme: Boolean) {
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(bottom = 56.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(
                    if (darkTheme) R.drawable.ic_downloads_empty_night else R.drawable.ic_downloads_empty_day
                ),
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = "You’ll find your downloads here",
                color = textColor,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 18.dp)
                    .widthIn(max = 341.dp)
            )
            Text(
                text = "You can save images and files to view offline or share in other apps",
                color = textColor,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 341.dp)
            )
        }
    }
}

@Composable
private fun DownloadsSearchTopBar(
    darkTheme: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    placeholder: String
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val fieldColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val textColor = MaterialTheme.colorScheme.onSurface
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(fieldColor)
                .padding(end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onCloseSearch,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = textColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = hintColor,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    ),
                    cursorBrush = SolidColor(textColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { focusManager.clearFocus() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.clear),
                        tint = hintColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadsTopBar(
    background: Color,
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCloseClick: () -> Unit,
    showSearchAction: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .statusBarsPadding()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Downloads",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp)
        )
        Row(modifier = Modifier.padding(end = 8.dp)) {
            DownloadsBarButton(
                iconRes = R.drawable.brave_menu_settings,
                label = "Settings",
                onClick = onSettingsClick
            )
            if (showSearchAction) {
                DownloadsBarButton(
                    iconRes = R.drawable.brave_settings_search,
                    label = "Search",
                    onClick = onSearchClick
                )
            }
            DownloadsBarButton(
                iconRes = R.drawable.brave_settings_close,
                label = "Close",
                onClick = onCloseClick
            )
        }
    }
}

@Composable
private fun DownloadsBarButton(
    iconRes: Int,
    label: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
    }
}

private sealed interface DownloadListEntry {
    val key: String

    data class Header(val title: String) : DownloadListEntry {
        override val key: String get() = "header:$title"
    }

    data class ImageRow(val items: List<DownloadItem>) : DownloadListEntry {
        override val key: String get() = "images:" + items.joinToString("_") { it.id.toString() }
    }

    data class FileRow(val item: DownloadItem) : DownloadListEntry {
        override val key: String get() = "file:${item.id}"
    }
}

private fun buildDownloadEntries(
    downloads: List<DownloadItem>,
    activeDownloadIds: Set<Long> = emptySet()
): List<DownloadListEntry> {
    val entries = ArrayList<DownloadListEntry>()
    fun isActive(item: DownloadItem): Boolean =
        item.id in activeDownloadIds ||
                item.status == DownloadItem.STATUS_PAUSED ||
                item.status == DownloadItem.STATUS_RUNNING

    downloads.groupBy { formatDownloadDateHeader(it.downloadTime) }.forEach { (header, groupItems) ->
        entries.add(DownloadListEntry.Header(header))
        var index = 0
        while (index < groupItems.size) {
            val item = groupItems[index]
            if (!isActive(item) && DownloadsViewModel.isImageFile(item.fileName, item.mimeType)) {
                val images = ArrayList<DownloadItem>()
                while (
                    index < groupItems.size &&
                    !isActive(groupItems[index]) &&
                    DownloadsViewModel.isImageFile(groupItems[index].fileName, groupItems[index].mimeType)
                ) {
                    images.add(groupItems[index])
                    index++
                }
                images.chunked(2).forEach { pair ->
                    entries.add(DownloadListEntry.ImageRow(pair))
                }
            } else {
                entries.add(DownloadListEntry.FileRow(item))
                index++
            }
        }
    }
    return entries
}

@Composable
private fun DownloadDateHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 8.dp)
    )
}

private fun formatDownloadDateHeader(downloadTime: Long): String {
    val date = Calendar.getInstance().apply { timeInMillis = downloadTime }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val formatted = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(downloadTime))
    fun isSameDay(first: Calendar, second: Calendar): Boolean {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
                first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
    }
    return when {
        isSameDay(date, today) -> "Today - $formatted"
        isSameDay(date, yesterday) -> "Yesterday - $formatted"
        else -> formatted
    }
}

private fun extractDownloadHost(url: String): String {
    if (url.isBlank()) return ""
    if (url.startsWith("data:", ignoreCase = true) || url.startsWith("blob:", ignoreCase = true)) return ""
    return try {
        Uri.parse(url).host?.takeIf { it.isNotBlank() } ?: ""
    } catch (_: Exception) {
        ""
    }
}

private fun formatDownloadTimeLeft(seconds: Long): String {
    if (seconds < 60L) return "$seconds sec left"
    val totalMinutes = seconds / 60L
    if (totalMinutes < 60L) return "$totalMinutes min left"
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (minutes == 0L) "$hours hr left" else "$hours hr $minutes min left"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadItemRow(
    item: DownloadItem,
    snapshot: DownloadTaskSnapshot?,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onOptionsClick: () -> Unit,
    onActionClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    val isOngoing = snapshot != null && (snapshot.status == DownloadItem.STATUS_RUNNING ||
            snapshot.status == DownloadItem.STATUS_PAUSED ||
            snapshot.status == DownloadItem.STATUS_PENDING)

    val isDbPausedOrRunning = snapshot == null && (item.status == DownloadItem.STATUS_PAUSED ||
            item.status == DownloadItem.STATUS_RUNNING)
    val isActiveDownload = isOngoing || isDbPausedOrRunning
    val isPaused = snapshot?.status == DownloadItem.STATUS_PAUSED ||
            snapshot?.isWifiWaiting == true ||
            isDbPausedOrRunning
    val progress = when {
        snapshot != null && snapshot.totalBytes > 0L ->
            (snapshot.downloadedBytes.toFloat() / snapshot.totalBytes.toFloat()).coerceIn(0f, 1f)
        snapshot == null && item.fileSize > 0L ->
            (item.downloadedBytes.toFloat() / item.fileSize.toFloat()).coerceIn(0f, 1f)
        else -> null
    }

    val fileExists = remember(item.filePath) { FileUtils.doesFileExist(item.filePath, context) }
    val isDeleted = !fileExists && item.status == DownloadItem.STATUS_COMPLETED

    val contentAlpha = if (isDeleted) 0.55f else 1.0f
    val detailsAlpha = if (isDeleted) 0.75f else 1.0f

    val rowBackground = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectionMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                modifier = Modifier.padding(end = 8.dp)
            )
        }

        if (isActiveDownload) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onActionClick),
                contentAlignment = Alignment.Center
            ) {
                if (progress != null) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(42.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        strokeWidth = 3.dp
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(42.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        strokeWidth = 3.dp
                    )
                }
                Icon(
                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (isPaused) "Resume" else "Pause",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_download_file),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = item.fileName,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                fontSize = 16.sp,
                lineHeight = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (isOngoing && snapshot != null) {
                val downloadedStr = Formatter.formatFileSize(context, snapshot.downloadedBytes)
                val totalStr = if (snapshot.totalBytes > 0L) Formatter.formatFileSize(context, snapshot.totalBytes) else ""
                val amountText = if (totalStr.isNotEmpty()) "$downloadedStr / $totalStr" else downloadedStr
                val stateText = when {
                    snapshot.isWifiWaiting -> "waiting for Wi-Fi"
                    snapshot.status == DownloadItem.STATUS_PAUSED -> "paused"
                    snapshot.status == DownloadItem.STATUS_PENDING -> "starting…"
                    snapshot.etaSeconds > 0L -> formatDownloadTimeLeft(snapshot.etaSeconds)
                    snapshot.speedBytesPerSec > 0L -> "${Formatter.formatFileSize(context, snapshot.speedBytesPerSec)}/s"
                    else -> "downloading…"
                }

                Text(
                    text = "$amountText • $stateText",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else if (isDbPausedOrRunning) {
                val downloadedStr = Formatter.formatFileSize(context, item.downloadedBytes)
                val totalStr = if (item.fileSize > 0L) Formatter.formatFileSize(context, item.fileSize) else ""
                val amountText = if (totalStr.isNotEmpty()) "$downloadedStr / $totalStr" else downloadedStr

                Text(
                    text = "$amountText • paused",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val sizeFormatted = if (item.fileSize > 0) {
                    Formatter.formatFileSize(context, item.fileSize)
                } else ""

                val host = remember(item.url) { extractDownloadHost(item.url) }

                val statusPrefix = when {
                    isDeleted -> "File deleted • "
                    item.status == DownloadItem.STATUS_FAILED -> "Failed • "
                    item.status == DownloadItem.STATUS_CANCELLED -> "Cancelled • "
                    item.status == DownloadItem.STATUS_PAUSED -> "Paused • "
                    else -> ""
                }

                val details = listOfNotNull(
                    sizeFormatted.ifEmpty { null },
                    host.ifBlank { null }
                ).joinToString(" • ")

                Text(
                    text = "$statusPrefix$details",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = detailsAlpha),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        if (!isSelectionMode) {
            IconButton(onClick = onOptionsClick, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "${item.fileName} Options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloadOptionsDialog(
    item: DownloadItem,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .widthIn(max = 340.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = item.fileName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                ActiveDownloadOptionRow(
                    icon = Icons.Default.Share,
                    title = "Share",
                    onClick = onShare
                )
                ActiveDownloadOptionRow(
                    icon = Icons.Default.Edit,
                    title = "Rename",
                    onClick = onRename
                )
                ActiveDownloadOptionRow(
                    icon = Icons.Default.Delete,
                    title = "Delete",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloadOptionRow(
    icon: ImageVector,
    title: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            color = tint,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadItemOptionsMenuSheet(
    item: DownloadItem,
    onDismiss: () -> Unit,
    onOpenOrInstall: () -> Unit,
    onOpenInFolder: () -> Unit,
    onShare: () -> Unit,
    onDownloadAgain: () -> Unit,
    onCopyLink: () -> Unit,
    onOpenWebsite: () -> Unit,
    onRename: () -> Unit,
    onViewDetails: () -> Unit,
    onDelete: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val fileExists = remember(item.filePath) { FileUtils.doesFileExist(item.filePath, context) }
    val isLocalData = item.url.startsWith("data:", ignoreCase = true) || item.url.startsWith("blob:", ignoreCase = true)
    val displayUrl = when {
        item.url.isNotBlank() && !isLocalData -> item.url
        else -> "Locally generated / page data"
    }

    val (openLabel, openIcon) = getFileTypeOpenLabel(item.fileName, item.mimeType)
    val fileIcon = getFileIcon(item.fileName, item.mimeType)

    val sizeFormatted = if (item.fileSize > 0) Formatter.formatFileSize(context, item.fileSize) else ""
    val timeFormatted = DateUtils.getRelativeTimeSpanString(item.downloadTime, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    val headerSubtitle = listOfNotNull(sizeFormatted.ifEmpty { null }, timeFormatted).joinToString(" • ")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = fileIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = displayUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!fileExists) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "File deleted from device",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // Action Items
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (fileExists) {
                    MenuActionRow(
                        icon = openIcon,
                        title = openLabel,
                        onClick = onOpenOrInstall
                    )
                    MenuActionRow(
                        icon = Icons.Default.Folder,
                        title = "Open in file manager",
                        onClick = onOpenInFolder
                    )
                    MenuActionRow(
                        icon = Icons.Default.Share,
                        title = "Share file",
                        onClick = onShare
                    )
                }

                if (!isLocalData && item.url.isNotBlank()) {
                    MenuActionRow(
                        icon = Icons.Default.Refresh,
                        title = "Download again",
                        onClick = onDownloadAgain
                    )
                }

                if (item.url.isNotBlank()) {
                    MenuActionRow(
                        icon = Icons.Default.ContentCopy,
                        title = "Copy link",
                        onClick = onCopyLink
                    )
                }

                if (!isLocalData && item.url.isNotBlank()) {
                    MenuActionRow(
                        icon = Icons.Default.Language,
                        title = "Open website",
                        onClick = onOpenWebsite
                    )
                }

                if (fileExists) {
                    MenuActionRow(
                        icon = Icons.Default.Edit,
                        title = "Rename file",
                        onClick = onRename
                    )
                }

                MenuActionRow(
                    icon = Icons.Default.Info,
                    title = "View details",
                    onClick = onViewDetails
                )

                MenuActionRow(
                    icon = Icons.Default.Delete,
                    title = if (fileExists) "Delete" else "Remove from list",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    title: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadDetailsSheet(
    item: DownloadItem,
    onDismiss: () -> Unit,
    onCopyToClipboard: (label: String, text: String) -> Unit,
    onShareLink: (url: String) -> Unit,
    onChecksumsComputed: (sha256: String, md5: String) -> Unit,
    computeChecksums: suspend (filePath: String) -> Pair<String, String>?
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fileExists = remember(item.filePath) { FileUtils.doesFileExist(item.filePath, context) }

    var currentSha256 by remember(item.sha256) { mutableStateOf(item.sha256) }
    var currentMd5 by remember(item.md5) { mutableStateOf(item.md5) }
    var isComputingChecksums by remember { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        if (fileExists && (currentSha256.isBlank() || currentMd5.isBlank())) {
            isComputingChecksums = true
            val computed = computeChecksums(item.filePath)
            if (computed != null) {
                currentSha256 = computed.first
                currentMd5 = computed.second
                onChecksumsComputed(computed.first, computed.second)
            }
            isComputingChecksums = false
        }
    }

    val isLocalData = item.url.startsWith("data:", ignoreCase = true) || item.url.startsWith("blob:", ignoreCase = true)
    val displayUrl = when {
        item.url.isNotBlank() && !isLocalData -> item.url
        isLocalData -> "Locally generated data"
        else -> "Not available"
    }

    val sizeFormatted = if (item.fileSize > 0) {
        "${Formatter.formatFileSize(context, item.fileSize)} (${item.fileSize} bytes)"
    } else {
        "Unknown size"
    }

    val dateFormatted = try {
        val sdf = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
        sdf.format(Date(item.downloadTime))
    } catch (_: Exception) {
        DateUtils.getRelativeTimeSpanString(item.downloadTime, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
    }

    var verifyInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "File Details",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
            ) {
                DetailPropertyRow(
                    label = "File Name",
                    value = item.fileName,
                    onCopy = { onCopyToClipboard("File Name", item.fileName) }
                )

                DetailPropertyRow(
                    label = "File Size",
                    value = sizeFormatted
                )

                DetailPropertyRow(
                    label = "File Status",
                    value = if (fileExists) "Available on storage" else "File deleted or moved",
                    valueColor = if (fileExists) colorResource(R.color.systemfeedback_success_text) else MaterialTheme.colorScheme.error
                )

                DetailPropertyRow(
                    label = "Download Date",
                    value = dateFormatted
                )

                DetailPropertyRow(
                    label = "File Path",
                    value = item.filePath,
                    onCopy = { onCopyToClipboard("File Path", item.filePath) }
                )

                DetailPropertyRow(
                    label = "Download URL",
                    value = displayUrl,
                    onCopy = if (!isLocalData && item.url.isNotBlank()) { { onCopyToClipboard("Download URL", item.url) } } else null
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                // Checksums Section
                Text(
                    text = "Cryptographic Hashes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))

                if (currentSha256.isNotBlank() || currentMd5.isNotBlank()) {
                    if (currentSha256.isNotBlank()) {
                        DetailPropertyRow(
                            label = "SHA-256",
                            value = currentSha256,
                            onCopy = { onCopyToClipboard("SHA-256", currentSha256) }
                        )
                    }
                    if (currentMd5.isNotBlank()) {
                        DetailPropertyRow(
                            label = "MD5",
                            value = currentMd5,
                            onCopy = { onCopyToClipboard("MD5", currentMd5) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = verifyInput,
                        onValueChange = { verifyInput = it.trim() },
                        label = { Text("Verify checksum (paste hash)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            if (verifyInput.isNotEmpty()) {
                                IconButton(onClick = { verifyInput = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        }
                    )

                    if (verifyInput.isNotEmpty()) {
                        val isMatch = verifyInput.equals(currentSha256, ignoreCase = true) ||
                                verifyInput.equals(currentMd5, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isMatch) colorResource(R.color.systemfeedback_success_background) else MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = if (isMatch) "✓ Checksum MATCHES successfully" else "✗ Checksum MISMATCH — hash does not match",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isMatch) colorResource(R.color.systemfeedback_success_text) else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                } else if (isComputingChecksums) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Calculating cryptographic checksums...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = if (!fileExists) "Checksums unavailable (file not present on device)" else "Checksums not computed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!isLocalData && item.url.isNotBlank()) {
                    Button(
                        onClick = { onShareLink(item.url) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Share Download Link")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun DetailPropertyRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onCopy: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = valueColor,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onCopy != null) {
            IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun getFileIcon(fileName: String, mimeType: String): ImageVector {
    val lowerName = fileName.lowercase()
    val lowerMime = mimeType.lowercase()
    return when {
        ApkInstallerHelper.isApkFile(fileName, mimeType) -> Icons.Default.Android
        lowerName.endsWith(".mht") || lowerName.endsWith(".mhtml") ||
                lowerName.endsWith(".html") || lowerName.endsWith(".htm") ||
                lowerMime.contains("html") || lowerMime.contains("multipart") -> Icons.Default.Language
        lowerMime.startsWith("image/") || lowerName.endsWith(".png") || lowerName.endsWith(".jpg") ||
                lowerName.endsWith(".jpeg") || lowerName.endsWith(".webp") || lowerName.endsWith(".gif") ||
                lowerName.endsWith(".svg") || lowerName.endsWith(".bmp") -> Icons.Default.Image
        lowerMime.startsWith("video/") || lowerName.endsWith(".mp4") || lowerName.endsWith(".mkv") ||
                lowerName.endsWith(".webm") || lowerName.endsWith(".mov") || lowerName.endsWith(".avi") ||
                lowerName.endsWith(".flv") -> Icons.Default.PlayCircle
        lowerMime.startsWith("text/") || lowerMime.contains("pdf") || lowerMime.contains("document") ||
                lowerMime.contains("sheet") || lowerName.endsWith(".pdf") || lowerName.endsWith(".doc") ||
                lowerName.endsWith(".docx") || lowerName.endsWith(".xls") || lowerName.endsWith(".xlsx") ||
                lowerName.endsWith(".ppt") || lowerName.endsWith(".pptx") || lowerName.endsWith(".txt") ||
                lowerName.endsWith(".md") || lowerName.endsWith(".markdown") || lowerName.endsWith(".epub") ||
                lowerName.endsWith(".zip") || lowerName.endsWith(".tar") || lowerName.endsWith(".gz") -> Icons.Default.Description
        else -> Icons.Default.FileDownload
    }
}

private fun getFileTypeOpenLabel(fileName: String, mimeType: String): Pair<String, ImageVector> {
    val lowerName = fileName.lowercase()
    val lowerMime = mimeType.lowercase()
    return when {
        ApkInstallerHelper.isApkFile(fileName, mimeType) -> Pair("Install", Icons.Default.Android)
        lowerName.endsWith(".mht") || lowerName.endsWith(".mhtml") ||
                lowerName.endsWith(".html") || lowerName.endsWith(".htm") ||
                lowerMime.contains("html") || lowerMime.contains("multipart") -> Pair("Open in browser", Icons.Default.Language)
        lowerMime.startsWith("video/") || lowerName.endsWith(".mp4") || lowerName.endsWith(".mkv") ||
                lowerName.endsWith(".webm") || lowerName.endsWith(".mov") || lowerName.endsWith(".avi") ||
                lowerName.endsWith(".flv") -> Pair("Play video", Icons.Default.PlayCircle)
        else -> Pair("Open file", Icons.Default.OpenInNew)
    }
}
