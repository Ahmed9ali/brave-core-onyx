package com.onyx.browser.ui.downloads

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onyx.browser.data.model.DownloadItem
import com.onyx.browser.download.DownloadTaskSnapshot
import com.onyx.browser.download.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

private const val THUMBNAIL_MAX_DIMENSION = 512
private const val THUMBNAIL_CACHE_BYTES = 24 * 1024 * 1024

internal object DownloadThumbnailLoader {
    private val cache = object : LruCache<String, Bitmap>(THUMBNAIL_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun peek(filePath: String): Bitmap? = cache.get(cacheKey(filePath))

    fun load(context: Context, filePath: String): Bitmap? {
        val key = cacheKey(filePath)
        cache.get(key)?.let { if (!it.isRecycled) return it }

        val resolved = FileUtils.resolveExistingPath(filePath, context) ?: return null
        val uri = if (resolved.startsWith("content://", ignoreCase = true)) Uri.parse(resolved) else null
        val resolver = context.contentResolver

        fun openStream(): InputStream? = try {
            if (uri != null) resolver.openInputStream(uri) else FileInputStream(File(resolved))
        } catch (_: Exception) {
            null
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val size = Size(THUMBNAIL_MAX_DIMENSION, THUMBNAIL_MAX_DIMENSION)
                    val thumbnail = resolver.loadThumbnail(uri, size, null)
                    if (thumbnail != null) cache.put(key, thumbnail)
                    return thumbnail
                } catch (_: Exception) {
                    return null
                }
            }
            return null
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                THUMBNAIL_MAX_DIMENSION
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = openStream()?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        cache.put(key, bitmap)
        return bitmap
    }

    private fun cacheKey(filePath: String): String = "$filePath#$THUMBNAIL_MAX_DIMENSION"

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sampleSize = 1
        var sampleWidth = width
        var sampleHeight = height
        while (sampleWidth / 2 >= maxDimension || sampleHeight / 2 >= maxDimension) {
            sampleSize *= 2
            sampleWidth /= 2
            sampleHeight /= 2
        }
        return sampleSize
    }
}

@Composable
internal fun DownloadImageRow(
    items: List<DownloadItem>,
    activeSnapshots: Map<Long, DownloadTaskSnapshot>,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    onItemClick: (DownloadItem) -> Unit,
    onItemLongClick: (DownloadItem) -> Unit,
    onToggleSelect: (DownloadItem) -> Unit,
    onActionClick: (DownloadItem) -> Unit,
    onCancelClick: (DownloadItem) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { item ->
            key(item.id) {
                DownloadImageCard(
                    item = item,
                    snapshot = activeSnapshots[item.id],
                    isSelectionMode = isSelectionMode,
                    isSelected = selectedIds.contains(item.id),
                    modifier = Modifier.weight(1f),
                    onClick = { onItemClick(item) },
                    onLongClick = { onItemLongClick(item) },
                    onToggleSelect = { onToggleSelect(item) },
                    onActionClick = { onActionClick(item) },
                    onCancelClick = { onCancelClick(item) }
                )
            }
        }
        if (items.size == 1) {
            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadImageCard(
    item: DownloadItem,
    snapshot: DownloadTaskSnapshot?,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onActionClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val context = LocalContext.current
    val isOngoing = snapshot != null && (
        snapshot.status == DownloadItem.STATUS_RUNNING ||
            snapshot.status == DownloadItem.STATUS_PAUSED ||
            snapshot.status == DownloadItem.STATUS_PENDING
        )
    val isDbPausedOrRunning = snapshot == null && (
        item.status == DownloadItem.STATUS_PAUSED ||
            item.status == DownloadItem.STATUS_RUNNING
        )
    val isActive = isOngoing || isDbPausedOrRunning
    val fileExists = remember(item.filePath) { FileUtils.doesFileExist(item.filePath, context) }
    val isDeleted = !isActive && item.status == DownloadItem.STATUS_COMPLETED && !fileExists
    val shape = RoundedCornerShape(4.dp)
    val borderModifier = if (isSelected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .then(borderModifier)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        if (isActive) {
            ActiveImageCardContent(
                item = item,
                snapshot = snapshot,
                onActionClick = onActionClick,
                onCancelClick = onCancelClick
            )
        } else if (fileExists) {
            DownloadImageThumbnail(item = item, modifier = Modifier.fillMaxSize())
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(48.dp)
                )
                val placeholderLabel = when {
                    isDeleted -> "File deleted"
                    item.status == DownloadItem.STATUS_FAILED -> "Failed"
                    item.status == DownloadItem.STATUS_CANCELLED -> "Cancelled"
                    else -> null
                }
                if (placeholderLabel != null) {
                    Text(
                        text = placeholderLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        if (isSelectionMode) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
private fun DownloadImageThumbnail(
    item: DownloadItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val thumbnail by produceState<Bitmap?>(
        initialValue = DownloadThumbnailLoader.peek(item.filePath),
        key1 = item.filePath
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                DownloadThumbnailLoader.load(context, item.filePath)
            }
        }
    }

    val bitmap = thumbnail
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = item.fileName,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

@Composable
private fun BoxScope.ActiveImageCardContent(
    item: DownloadItem,
    snapshot: DownloadTaskSnapshot?,
    onActionClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val downloadedBytes = snapshot?.downloadedBytes ?: item.downloadedBytes
    val totalBytes = snapshot?.totalBytes?.takeIf { it > 0L } ?: item.fileSize
    val progress = if (totalBytes > 0L) {
        (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }
    val isPaused = snapshot?.status == DownloadItem.STATUS_PAUSED ||
        snapshot?.isWifiWaiting == true ||
        (snapshot == null && (
            item.status == DownloadItem.STATUS_PAUSED ||
                item.status == DownloadItem.STATUS_RUNNING
            ))
    val statusText = when {
        snapshot?.isWifiWaiting == true -> "Waiting for Wi-Fi"
        isPaused -> "Paused"
        snapshot?.status == DownloadItem.STATUS_PENDING -> "Starting…"
        snapshot != null && snapshot.etaSeconds > 0L -> formatRemainingTime(snapshot.etaSeconds)
        downloadedBytes > 0L -> "Downloading…"
        else -> "Starting…"
    }

    Icon(
        imageVector = Icons.Default.Image,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .align(Alignment.Center)
            .size(64.dp)
    )

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp)
    ) {
        IconButton(
            onClick = onCancelClick,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Cancel download",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }

    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = statusText,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onActionClick,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (isPaused) "Resume" else "Pause",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

private fun formatRemainingTime(seconds: Long): String {
    if (seconds < 60L) return "<1 min left"
    val totalMinutes = (seconds + 59L) / 60L
    if (totalMinutes < 60L) return "$totalMinutes min left"
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (minutes == 0L) "$hours hr left" else "$hours hr $minutes min left"
}
