package com.onyx.browser.download

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import java.io.File

object FileUtils {

    /**
     * Checks if a MIME type is a generic binary stream, wildcard, or unknown type
     * that should NEVER overwrite or replace a legitimate file extension (e.g. .zip, .apk).
     */
    fun isGenericMimeType(mimeType: String?): Boolean {
        if (mimeType.isNullOrBlank()) return true
        val clean = mimeType.substringBefore(';').trim().lowercase()
        return clean in setOf(
            "application/octet-stream",
            "binary/octet-stream",
            "application/x-download",
            "application/download",
            "application/x-octet-stream",
            "application/unknown",
            "application/force-download",
            "application/x-unknown",
            "application/octet_stream",
            "application/binary",
            "*/*",
            "*"
        )
    }

    /**
     * Resolves a known, specific file extension from a server Content-Type header.
     * Returns null if the MIME type is generic (e.g. octet-stream), wildcard, or unrecognized.
     */
    fun resolveExtensionFromMimeType(serverMime: String?): String? {
        if (serverMime.isNullOrBlank() || isGenericMimeType(serverMime)) return null
        val cleanMime = serverMime.substringBefore(';').trim().lowercase()
        when (cleanMime) {
            "application/vnd.android.package-archive" -> return "apk"
            "application/zip", "application/x-zip-compressed", "application/x-zip" -> return "zip"
            "application/x-7z-compressed" -> return "7z"
            "application/x-rar-compressed", "application/rar", "application/x-rar" -> return "rar"
            "application/x-tar", "application/tar" -> return "tar"
            "application/gzip", "application/x-gzip" -> return "gz"
            "application/x-bzip2", "application/bzip2" -> return "bz2"
            "application/x-xz", "application/xz" -> return "xz"
            "application/pdf" -> return "pdf"
            "application/epub+zip" -> return "epub"
            "text/markdown", "text/x-markdown" -> return "md"
            "application/json" -> return "json"
            "application/xml", "text/xml" -> return "xml"
            "text/html" -> return "html"
            "text/plain" -> return "txt"
            "image/jpeg" -> return "jpg"
            "image/png" -> return "png"
            "image/webp" -> return "webp"
            "image/gif" -> return "gif"
            "image/svg+xml" -> return "svg"
            "video/mp4" -> return "mp4"
            "video/x-matroska" -> return "mkv"
            "video/webm" -> return "webm"
            "audio/mpeg" -> return "mp3"
            "audio/flac" -> return "flac"
            "audio/wav", "audio/x-wav" -> return "wav"
            "audio/ogg" -> return "ogg"
            "audio/mp4" -> return "m4a"
            "application/wasm" -> return "wasm"
        }
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(cleanMime)?.lowercase()
    }

    /**
     * Resolves the safest and most accurate MIME type for a file download.
     * Prevents Android MediaStore and external downloaders from corrupting filenames
     * (such as appending .bin or .txt to .zip, .apk, .md, or code files)
     * when web servers return generic "text/plain" or "application/octet-stream" headers.
     */
    fun resolveMimeTypeForDownload(fileName: String, serverMime: String?): String {
        val cleanMime = serverMime?.substringBefore(';')?.trim()?.lowercase() ?: ""
        val extension = fileName.substringAfterLast('.', "").lowercase()

        // 1. If extension is empty, use server MIME or octet-stream
        if (extension.isEmpty()) {
            return if (cleanMime.isNotBlank() && !isGenericMimeType(cleanMime)) cleanMime else "application/octet-stream"
        }

        // 2. Explicit extension-to-MIME overrides for types commonly misreported by servers
        when (extension) {
            "apk" -> return "application/vnd.android.package-archive"
            "zip" -> return "application/zip"
            "7z" -> return "application/x-7z-compressed"
            "rar" -> return "application/x-rar-compressed"
            "tar" -> return "application/x-tar"
            "gz", "tgz" -> return "application/gzip"
            "bz2" -> return "application/x-bzip2"
            "xz" -> return "application/x-xz"
            "iso" -> return "application/x-iso9660-image"
            "dmg" -> return "application/x-apple-diskimage"
            "pdf" -> return "application/pdf"
            "epub" -> return "application/epub+zip"
            "md", "markdown", "mdown", "mkd" -> return "text/markdown"
            "mht", "mhtml" -> return "multipart/related"
            "json" -> return "application/json"
            "xml" -> return "text/xml"
            "csv" -> return "text/csv"
            "tsv" -> return "text/tab-separated-values"
            "js", "mjs" -> return "application/javascript"
            "css" -> return "text/css"
            "svg" -> return "image/svg+xml"
            "webp" -> return "image/webp"
            "png" -> return "image/png"
            "jpg", "jpeg" -> return "image/jpeg"
            "gif" -> return "image/gif"
            "mp4" -> return "video/mp4"
            "mkv" -> return "video/x-matroska"
            "webm" -> return "video/webm"
            "mp3" -> return "audio/mpeg"
            "flac" -> return "audio/flac"
            "wav" -> return "audio/wav"
            "ogg" -> return "audio/ogg"
            "m4a" -> return "audio/mp4"
            "doc" -> return "application/msword"
            "docx" -> return "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> return "application/vnd.ms-excel"
            "xlsx" -> return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> return "application/vnd.ms-powerpoint"
            "pptx" -> return "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "txt", "log" -> return "text/plain"
            "yaml", "yml" -> return "text/yaml"
            "html", "htm" -> return "text/html"
            "wasm" -> return "application/wasm"
        }

        // 3. System MimeTypeMap lookup based on file extension
        val extMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
        if (!extMime.isNullOrBlank()) {
            // If server sent generic text/plain, octet-stream, or wildcard, prefer the specific extension MIME
            if (cleanMime.isBlank() || cleanMime == "text/plain" || isGenericMimeType(cleanMime)) {
                return extMime
            }
            return cleanMime
        }

        // 4. For developer/code extensions not recognized by Android MimeTypeMap (e.g. .kt, .py, .rs, .go, .c, .cpp, .sh):
        // If server sent text/plain, MediaStore MediaProvider will force-append .txt to the file!
        // Returning "application/octet-stream" stops MediaStore from altering the file extension.
        if (cleanMime == "text/plain") {
            return "application/octet-stream"
        }

        return if (cleanMime.isNotBlank() && !isGenericMimeType(cleanMime)) cleanMime else "application/octet-stream"
    }

    /**
     * Resolves the actual, accessible filesystem path or URI for a file.
     * Handles:
     * 1. Direct file existence
     * 2. Android MediaStore Scoped Storage renaming (e.g. .md.txt fallback)
     * 3. Reverse .txt removal fallback
     * 4. MediaStore queries on Android 10+
     */
    fun resolveExistingPath(filePath: String?, context: Context? = null): String? {
        if (filePath.isNullOrBlank()) return null
        val resolver = context?.contentResolver

        if (filePath.startsWith("content://", ignoreCase = true)) {
            val uri = Uri.parse(filePath)
            if (canOpenUri(resolver, uri)) return filePath
            // A provider can reject direct descriptor opening while the row still exists.
            // Keep the URI instead of falsely flagging the download as deleted.
            if (resolver != null && contentUriExists(resolver, uri)) return filePath
            return null
        }

        val cleanPath = if (filePath.startsWith("file://", ignoreCase = true)) {
            Uri.parse(filePath).path ?: filePath.removePrefix("file://")
        } else {
            filePath
        }

        val candidates = buildList {
            add(cleanPath)
            add("$cleanPath.txt")
            if (cleanPath.endsWith(".txt", ignoreCase = true)) {
                add(cleanPath.substringBeforeLast(".txt"))
            }
        }.distinct()

        // 1. Direct paths on disk
        for (candidate in candidates) {
            val file = File(candidate)
            if (file.exists()) return file.absolutePath
        }

        // 2. MediaStore lookup for scoped storage (Android 10+). Raw paths to Downloads
        // can be hidden from File.exists() even when the app owns the file.
        if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            findInMediaStore(context, candidates)?.let { return it }
        }

        return null
    }

    private fun canOpenUri(resolver: android.content.ContentResolver?, uri: Uri): Boolean {
        if (resolver == null) return false
        return try {
            resolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun contentUriExists(resolver: android.content.ContentResolver, uri: Uri): Boolean {
        return try {
            resolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns._ID),
                null,
                null,
                null
            )?.use { cursor -> cursor.moveToFirst() } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun findInMediaStore(context: Context, candidates: List<String>): String? {
        val resolver = context.contentResolver

        // Prefer the Downloads collection by DISPLAY_NAME. DATA-only queries miss
        // app-owned files on newer Android releases and can return paths that
        // File.exists() cannot stat without broad storage permission.
        for (candidate in candidates) {
            val displayName = File(candidate).name
            if (displayName.isBlank()) continue
            try {
                val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                val projection = arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.RELATIVE_PATH
                )
                resolver.query(
                    collection,
                    projection,
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf(displayName),
                    null
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                    val relativeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                    if (idIdx == -1) return@use
                    var fallbackUri: String? = null
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idIdx)
                        val uri = ContentUris.withAppendedId(collection, id)
                        val relativePath = if (relativeIdx != -1) cursor.getString(relativeIdx).orEmpty() else ""
                        val inDownloads = relativePath.isBlank() ||
                            relativePath.contains(Environment.DIRECTORY_DOWNLOADS, ignoreCase = true)
                        val accessible = canOpenUri(resolver, uri)
                        if (inDownloads && accessible) return uri.toString()
                        if (accessible && fallbackUri == null) fallbackUri = uri.toString()
                        if (inDownloads && fallbackUri == null) fallbackUri = uri.toString()
                    }
                    if (fallbackUri != null) return fallbackUri
                }
            } catch (_: Exception) {}
        }

        // Fallback for providers where the DATA column still resolves the row.
        for (candidate in candidates) {
            try {
                val queryUri = MediaStore.Files.getContentUri("external")
                val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATA)
                resolver.query(
                    queryUri,
                    projection,
                    "${MediaStore.MediaColumns.DATA} = ?",
                    arrayOf(candidate),
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                        val dataIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                        val realData = if (dataIdx != -1) cursor.getString(dataIdx) else null
                        if (!realData.isNullOrBlank() && File(realData).exists()) return realData
                        if (idIdx != -1) {
                            val id = cursor.getLong(idIdx)
                            val downloadsUri = ContentUris.withAppendedId(
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                                id
                            )
                            if (canOpenUri(resolver, downloadsUri)) return downloadsUri.toString()
                            val filesUri = ContentUris.withAppendedId(queryUri, id)
                            if (canOpenUri(resolver, filesUri)) return filesUri.toString()
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        return null
    }

    /**
     * Determines whether a downloaded file actually exists on the filesystem or storage.
     * Safely handles content:// URIs, file:// URIs, raw filesystem paths, Scoped Storage MediaStore queries,
     * and automatic .txt extension reconciliation.
     */
    fun doesFileExist(filePath: String?, context: Context? = null): Boolean {
        return resolveExistingPath(filePath, context) != null
    }
}
