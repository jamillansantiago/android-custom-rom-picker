package com.rompicker.glass.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.rompicker.glass.R
import com.rompicker.glass.util.AppLocale
import java.util.Locale

data class DownloadItem(
    val id: Long,
    val title: String,
    val description: String?,
    val status: Int,
    val progress: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val reason: Int,
    val localUri: String?,
    val mime: String?
) {
    val isActive: Boolean
        get() = status == DownloadManager.STATUS_PENDING ||
            status == DownloadManager.STATUS_RUNNING ||
            status == DownloadManager.STATUS_PAUSED

    val isComplete: Boolean get() = status == DownloadManager.STATUS_SUCCESSFUL

    val isFailed: Boolean get() = status == DownloadManager.STATUS_FAILED

    fun statusLabel(context: Context): String = when (status) {
        DownloadManager.STATUS_PENDING -> AppLocale.string(context, R.string.download_status_pending)
        DownloadManager.STATUS_RUNNING -> AppLocale.string(context, R.string.download_status_running)
        DownloadManager.STATUS_PAUSED -> AppLocale.string(context, R.string.download_status_paused)
        DownloadManager.STATUS_SUCCESSFUL -> AppLocale.string(context, R.string.download_status_successful)
        DownloadManager.STATUS_FAILED -> when (reason) {
            DownloadManager.ERROR_INSUFFICIENT_SPACE -> AppLocale.string(context, R.string.download_error_space)
            DownloadManager.ERROR_FILE_ALREADY_EXISTS -> AppLocale.string(context, R.string.download_error_exists)
            DownloadManager.ERROR_CANNOT_RESUME -> AppLocale.string(context, R.string.download_error_resume)
            DownloadManager.ERROR_HTTP_DATA_ERROR -> AppLocale.string(context, R.string.download_error_network)
            DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> AppLocale.string(context, R.string.download_error_http)
            DownloadManager.ERROR_FILE_ERROR -> AppLocale.string(context, R.string.download_error_file)
            else -> AppLocale.string(context, R.string.download_error_generic)
        }
        else -> AppLocale.string(context, R.string.download_status_unknown)
    }
}

class DownloadRepository(
    private val context: Context,
    private val prefs: AppPreferences
) {
    private val manager = context.getSystemService(DownloadManager::class.java)

    fun start(release: RomRelease, link: DownloadLink): Long {
        val manager = manager
            ?: throw IllegalStateException(
                AppLocale.string(context, R.string.download_manager_unavailable)
            )
        val url = LinkTools.normalizeForDownload(link.url)
        val fileName = LinkTools.suggestedFileName(release, link)
        val device = release.channelHandle

        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("$device · ${release.shortTitle}")
            .setMimeType(mimeFor(fileName))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .addRequestHeader(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
            )
            .setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                "ROM Picker/$fileName"
            )

        val id = manager.enqueue(request)
        prefs.addDownload(id)
        return id
    }

    fun items(): List<DownloadItem> {
        val manager = manager ?: return emptyList()
        val ids = runCatching {
            prefs.downloadIds.mapNotNull { it.toLongOrNull() }.toLongArray()
        }.getOrDefault(longArrayOf())
        if (ids.isEmpty()) return emptyList()

        return runCatching {
            val result = mutableListOf<DownloadItem>()
            val query = DownloadManager.Query().setFilterById(*ids)
            manager.query(query).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_ID))
                    val total = cursor.getLong(
                        cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    )
                    val downloaded = cursor.getLong(
                        cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    )
                    val progress = if (total > 0) {
                        ((downloaded * 100f) / total).toInt().coerceIn(0, 100)
                    } else {
                        0
                    }
                    result += DownloadItem(
                        id = id,
                        title = cursor.getString(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)
                        ) ?: AppLocale.string(context, R.string.download_default_title),
                        description = cursor.getString(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_DESCRIPTION)
                        ),
                        status = cursor.getInt(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                        ),
                        progress = progress,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        reason = cursor.getInt(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
                        ),
                        localUri = cursor.getString(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI)
                        ),
                        mime = cursor.getString(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_MEDIA_TYPE)
                        )
                    )
                }
            }
            result.sortedByDescending { it.id }
        }.getOrDefault(emptyList())
    }

    fun remove(id: Long) {
        runCatching { manager?.remove(id) }
        runCatching { prefs.removeDownload(id) }
    }

    fun uriFor(id: Long): Uri? = runCatching {
        manager?.getUriForDownloadedFile(id)
    }.getOrNull()

    private fun mimeFor(fileName: String): String = when (
        fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    ) {
        "zip" -> "application/zip"
        "apk" -> "application/vnd.android.package-archive"
        "7z" -> "application/x-7z-compressed"
        "img" -> "application/octet-stream"
        "iso" -> "application/x-iso9660-image"
        "gz", "tgz" -> "application/gzip"
        else -> "application/octet-stream"
    }
}
