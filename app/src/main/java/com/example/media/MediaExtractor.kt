package com.example.media

import android.app.Notification
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.example.data.MediaAttachment
import com.example.domain.model.MediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URL
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Extracts and stores media files strictly inside app-private local storage:
 *   filesDir/notification_media/{Images,Videos,Documents,Others}/
 * Also supports manual selection/share-sheet saving, safe FileProvider viewing,
 * and zero-permission MediaStore export to device gallery/Downloads.
 */
object MediaExtractor {

    private const val MEDIA_DIR_NAME = "notification_media"
    private const val MAX_FILE_BYTES = 50L * 1024L * 1024L // 50 MB safety guard
    private const val MAX_URLS_PER_NOTIFICATION = 5
    private const val MAX_REDIRECTS = 3

    private val MEDIA_URL_REGEX = Regex(
        pattern = """https://[^\s<>"')\]]+?\.(?:jpe?g|png|webp|gif|bmp|mp4|mkv|webm|mov|mp3|wav|ogg|m4a|aac|pdf|docx?|xlsx?|pptx?|zip|txt)(?:\?[^\s<>"')\]]*)?""",
        option = RegexOption.IGNORE_CASE,
    )

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    fun getMediaRootDir(context: Context): File {
        val dir = File(context.filesDir, MEDIA_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getCategoryDir(context: Context, mediaType: MediaType): File {
        val dir = File(getMediaRootDir(context), mediaType.folderName)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun extractAttachments(
        context: Context,
        sbn: StatusBarNotification,
        notificationId: String,
        appName: String,
        deleteAt: Long,
    ): List<MediaAttachment> {
        val notification = sbn.notification ?: return emptyList()
        val extras = notification.extras ?: return emptyList()
        val results = mutableListOf<MediaAttachment>()
        val pkg = sbn.packageName.orEmpty()

        // 1. BigPictureStyle image bitmap (EXTRA_PICTURE)
        val pictureBitmap = extractPictureBitmap(context, extras)
        if (pictureBitmap != null) {
            saveBitmap(
                context = context,
                bitmap = pictureBitmap,
                fileNamePrefix = "img_${notificationId}",
            )?.let { file ->
                results.add(
                    MediaAttachment(
                        mediaId = newMediaId(),
                        notificationId = notificationId,
                        packageName = pkg,
                        appName = appName,
                        originalFileName = file.name,
                        mimeType = "image/jpeg",
                        mediaType = MediaType.IMAGE.name,
                        fileSize = file.length(),
                        localPath = file.absolutePath,
                        uploadStatus = "LOCAL",
                        uploadedAt = System.currentTimeMillis(),
                        deleteAt = deleteAt,
                    )
                )
            }
        }

        // 2. MessagingStyle dataUri attachments (messages + historicMessages)
        val seenUris = mutableSetOf<String>()
        try {
            val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
            val allMessages = buildList {
                if (style != null) {
                    addAll(style.messages)
                    addAll(style.historicMessages)
                }
            }
            allMessages.forEach { message ->
                val uri = message.dataUri ?: return@forEach
                if (!seenUris.add(uri.toString())) return@forEach
                val mime = message.dataMimeType ?: context.contentResolver.getType(uri) ?: "application/octet-stream"
                saveFromUri(
                    context = context,
                    uri = uri,
                    notificationId = notificationId,
                    packageName = pkg,
                    appName = appName,
                    deleteAt = deleteAt,
                    fallbackMime = mime,
                )?.let { results.add(it) }
            }
        } catch (_: Exception) {
            // Gracefully ignore unparseable MessagingStyle
        }

        // 3. Background image URI / audio contents URI when exposed
        listOf(
            Notification.EXTRA_BACKGROUND_IMAGE_URI,
            Notification.EXTRA_AUDIO_CONTENTS_URI,
        ).forEach { key ->
            val uriStr = extras.getString(key)
            if (!uriStr.isNullOrBlank() && seenUris.add(uriStr)) {
                runCatching { Uri.parse(uriStr) }.getOrNull()?.let { uri ->
                    saveFromUri(
                        context = context,
                        uri = uri,
                        notificationId = notificationId,
                        packageName = pkg,
                        appName = appName,
                        deleteAt = deleteAt,
                    )?.let { results.add(it) }
                }
            }
        }

        return results
    }

    /**
     * Scans notification text for direct HTTPS media links and downloads them automatically
     * into app-private local storage with SSRF protection, HTTPS enforcement, and size caps.
     */
    fun downloadMediaFromUrls(
        context: Context,
        text: String,
        notificationId: String,
        packageName: String,
        appName: String,
        deleteAt: Long,
        wifiOnly: Boolean,
    ): List<MediaAttachment> {
        if (text.isBlank()) return emptyList()
        if (wifiOnly && !isOnWifi(context)) return emptyList()

        val urls = MEDIA_URL_REGEX.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ')', ']') }
            .distinct()
            .take(MAX_URLS_PER_NOTIFICATION)
            .toList()
        if (urls.isEmpty()) return emptyList()

        val results = mutableListOf<MediaAttachment>()
        urls.forEach { rawUrl ->
            downloadSingleHttpsMedia(
                context = context,
                rawUrl = rawUrl,
                notificationId = notificationId,
                packageName = packageName,
                appName = appName,
                deleteAt = deleteAt,
            )?.let { results.add(it) }
        }
        return results
    }

    private fun downloadSingleHttpsMedia(
        context: Context,
        rawUrl: String,
        notificationId: String,
        packageName: String,
        appName: String,
        deleteAt: Long,
    ): MediaAttachment? {
        var currentUrl = rawUrl
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            val parsed = runCatching { URL(currentUrl) }.getOrNull() ?: return null
            if (!parsed.protocol.equals("https", ignoreCase = true)) return null
            val host = parsed.host ?: return null
            if (!isSafePublicHost(host)) return null

            val request = Request.Builder()
                .url(currentUrl)
                .get()
                .build()

            try {
                downloadClient.newCall(request).execute().use { response ->
                    if (response.code in 300..399) {
                        val location = response.header("Location") ?: return null
                        currentUrl = URL(parsed, location).toString()
                        redirects++
                        return@use
                    }
                    if (!response.isSuccessful) return null

                    val body = response.body ?: return null
                    val contentLength = body.contentLength()
                    if (contentLength > MAX_FILE_BYTES) return null

                    val rawMime = response.header("Content-Type")
                        ?.substringBefore(';')
                        ?.trim()
                        ?.lowercase()
                        .orEmpty()
                    val mime = resolveDownloadMime(rawMime, parsed.path) ?: return null
                    val mediaType = MediaType.fromMimeType(mime)
                    val categoryDir = getCategoryDir(context, mediaType)

                    val urlFileName = parsed.path.substringAfterLast('/').takeIf { it.isNotBlank() && it.contains('.') }
                        ?: "media_${System.currentTimeMillis()}.${guessExtension(mime)}"
                    val safeName = sanitizeFileName("${notificationId}_$urlFileName")
                    val target = resolveConfinedFile(categoryDir, safeName) ?: return null

                    var totalBytes = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(target).use { output ->
                            val buffer = ByteArray(8192)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                totalBytes += read
                                if (totalBytes > MAX_FILE_BYTES) {
                                    target.delete()
                                    return null
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    }

                    if (target.length() <= 0L) {
                        target.delete()
                        return null
                    }

                    return MediaAttachment(
                        mediaId = newMediaId(),
                        notificationId = notificationId,
                        packageName = packageName,
                        appName = appName,
                        originalFileName = urlFileName,
                        mimeType = mime,
                        mediaType = mediaType.name,
                        fileSize = target.length(),
                        localPath = target.absolutePath,
                        uploadStatus = "LOCAL",
                        uploadedAt = System.currentTimeMillis(),
                        deleteAt = deleteAt,
                    )
                }
            } catch (_: Exception) {
                return null
            }
        }
        return null
    }

    private fun resolveDownloadMime(contentType: String, path: String): String? {
        if (contentType.startsWith("image/") ||
            contentType.startsWith("video/") ||
            contentType.startsWith("audio/") ||
            contentType == "application/pdf" ||
            contentType == "application/zip" ||
            contentType == "text/plain" ||
            contentType.startsWith("application/vnd.") ||
            contentType == "application/msword"
        ) {
            return contentType
        }
        if (contentType.isBlank() || contentType == "application/octet-stream") {
            val ext = path.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                "bmp" -> "image/bmp"
                "mp4" -> "video/mp4"
                "mkv" -> "video/x-matroska"
                "webm" -> "video/webm"
                "mov" -> "video/quicktime"
                "mp3" -> "audio/mpeg"
                "wav" -> "audio/wav"
                "ogg" -> "audio/ogg"
                "m4a" -> "audio/mp4"
                "aac" -> "audio/aac"
                "pdf" -> "application/pdf"
                "zip" -> "application/zip"
                "txt" -> "text/plain"
                "doc" -> "application/msword"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "xls" -> "application/vnd.ms-excel"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "ppt" -> "application/vnd.ms-powerpoint"
                "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                else -> null
            }
        }
        return null
    }

    private fun isSafePublicHost(host: String): Boolean {
        if (host.equals("localhost", ignoreCase = true)) return false
        return try {
            val addresses = InetAddress.getAllByName(host)
            if (addresses.isEmpty()) return false
            addresses.all { addr ->
                val isPrivateCgnat = if (addr is Inet4Address) {
                    val b = addr.address
                    val first = b[0].toInt() and 0xFF
                    val second = b[1].toInt() and 0xFF
                    first == 100 && second in 64..127
                } else {
                    false
                }
                !addr.isAnyLocalAddress &&
                    !addr.isLoopbackAddress &&
                    !addr.isLinkLocalAddress &&
                    !addr.isSiteLocalAddress &&
                    !addr.isMulticastAddress &&
                    !isPrivateCgnat
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isOnWifi(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun saveFromUri(
        context: Context,
        uri: Uri,
        notificationId: String,
        packageName: String,
        appName: String,
        deleteAt: Long,
        fallbackMime: String? = null,
    ): MediaAttachment? {
        return try {
            val mime = fallbackMime
                ?.takeIf { it.isNotBlank() && it != "*/*" }
                ?: context.contentResolver.getType(uri)
                ?: "application/octet-stream"
            val mediaType = MediaType.fromMimeType(mime)
            val categoryDir = getCategoryDir(context, mediaType)
            val originalName = queryDisplayName(context, uri)
                ?: "media_${System.currentTimeMillis()}.${guessExtension(mime)}"
            val safeName = sanitizeFileName("${notificationId}_$originalName")
            val target = resolveConfinedFile(categoryDir, safeName) ?: return null

            var totalBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_FILE_BYTES) {
                            target.delete()
                            return null
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return null

            if (target.length() <= 0L) {
                target.delete()
                return null
            }

            MediaAttachment(
                mediaId = newMediaId(),
                notificationId = notificationId,
                packageName = packageName,
                appName = appName,
                originalFileName = originalName,
                mimeType = mime,
                mediaType = mediaType.name,
                fileSize = target.length(),
                localPath = target.absolutePath,
                uploadStatus = "LOCAL",
                uploadedAt = System.currentTimeMillis(),
                deleteAt = deleteAt,
            )
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun openLocalMedia(context: Context, media: MediaAttachment): Boolean {
        val file = File(media.localPath)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, media.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Silent zero-permission MediaStore export safe for background execution.
     * Copies saved files into public Pictures/Movies/Downloads NotificationSaver folder on API 29+.
     */
    fun exportToDeviceStorageSilent(context: Context, media: MediaAttachment): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return exportViaMediaStore(context, media)
    }

    /**
     * Exports a locally saved file into the device's public Pictures/Movies/Downloads
     * NotificationSaver folder using zero-permission MediaStore (Android 10+).
     */
    fun exportToDeviceStorage(context: Context, media: MediaAttachment): Boolean {
        val sourceFile = File(media.localPath)
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            exportViaMediaStore(context, media)
        } else {
            // On Android 7-9 without legacy storage permission, open share sheet cleanly
            try {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", sourceFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = media.mimeType.ifBlank { "*/*" }
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(shareIntent, media.originalFileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun exportViaMediaStore(context: Context, media: MediaAttachment): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val sourceFile = File(media.localPath)
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return false
        return try {
            val (collection, relativePath) = when (runCatching { MediaType.valueOf(media.mediaType) }.getOrDefault(MediaType.OTHER)) {
                MediaType.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_PICTURES}/NotificationSaver"
                MediaType.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MOVIES}/NotificationSaver"
                else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/NotificationSaver"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, sanitizeFileName(media.originalFileName))
                put(MediaStore.MediaColumns.MIME_TYPE, media.mimeType.ifBlank { "application/octet-stream" })
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val destUri = resolver.insert(collection, values) ?: return false
            resolver.openOutputStream(destUri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: return false
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(destUri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun extractPictureBitmap(context: Context, extras: android.os.Bundle): Bitmap? {
        @Suppress("DEPRECATION")
        val directBitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_PICTURE, Bitmap::class.java)
        } else {
            extras.getParcelable(Notification.EXTRA_PICTURE)
        }
        if (directBitmap != null) return directBitmap

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val picIcon: Icon? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable(Notification.EXTRA_PICTURE_ICON, Icon::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelable(Notification.EXTRA_PICTURE_ICON)
            }
            if (picIcon != null) {
                val drawable = runCatching { picIcon.loadDrawable(context) }.getOrNull()
                if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    return drawable.bitmap
                } else if (drawable != null && drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                    val bmp = Bitmap.createBitmap(
                        drawable.intrinsicWidth.coerceAtMost(2048),
                        drawable.intrinsicHeight.coerceAtMost(2048),
                        Bitmap.Config.ARGB_8888,
                    )
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    return bmp
                }
            }
        }
        return null
    }

    private fun saveBitmap(context: Context, bitmap: Bitmap, fileNamePrefix: String): File? {
        return try {
            val dir = getCategoryDir(context, MediaType.IMAGE)
            val safeName = sanitizeFileName("${fileNamePrefix}_${System.currentTimeMillis()}.jpg")
            val target = resolveConfinedFile(dir, safeName) ?: return null
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (target.length() > 0L) target else null
        } catch (_: Exception) {
            null
        }
    }

    private fun newMediaId(): String =
        "med_${UUID.randomUUID().toString().replace("-", "").take(14)}"

    private fun resolveConfinedFile(baseDir: File, fileName: String): File? {
        val candidate = File(baseDir, fileName)
        val baseCanonical = baseDir.canonicalPath + File.separator
        return if (candidate.canonicalPath.startsWith(baseCanonical)) candidate else null
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(96)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun guessExtension(mimeType: String): String {
        return when {
            mimeType.contains("png") -> "png"
            mimeType.contains("webp") -> "webp"
            mimeType.contains("gif") -> "gif"
            mimeType.contains("jpeg") || mimeType.contains("jpg") -> "jpg"
            mimeType.contains("mp4") -> "mp4"
            mimeType.contains("video/") -> "mp4"
            mimeType.contains("audio/") -> "mp3"
            mimeType.contains("pdf") -> "pdf"
            else -> "bin"
        }
    }
}
