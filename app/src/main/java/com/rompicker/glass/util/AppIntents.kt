package com.rompicker.glass.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.rompicker.glass.R
import com.rompicker.glass.data.DownloadItem
import com.rompicker.glass.data.DownloadRepository
import com.rompicker.glass.data.RomRelease

object AppIntents {

    private const val CHROME_PACKAGE = "com.android.chrome"

    private val telegramPackages = listOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.telegram.messenger.beta",
        "org.thunderdog.challegram",
        "com.nekox.messenger"
    )

    /** Opens a URL in Google Chrome, falling back to any browser if Chrome is missing. */
    fun openInChrome(context: Context, url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val chrome = Intent(Intent.ACTION_VIEW, uri)
            .setPackage(CHROME_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (tryStart(context, chrome)) return true

        val generic = Intent(Intent.ACTION_VIEW, uri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return tryStart(context, generic)
    }

    fun openTelegramPost(context: Context, release: RomRelease): Boolean {
        val deepLink = "tg://resolve?domain=${release.channelHandle}&post=${release.messageId}"
        for (pkg in telegramPackages) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink))
                .setPackage(pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStart(context, intent)) return true
        }
        return openInChrome(context, release.postUrl)
    }

    fun openChannel(context: Context, handle: String): Boolean {
        val deepLink = "tg://resolve?domain=$handle"
        for (pkg in telegramPackages) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink))
                .setPackage(pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStart(context, intent)) return true
        }
        return openInChrome(context, "https://t.me/$handle")
    }

    fun openDownloaded(context: Context, item: DownloadItem, repository: DownloadRepository): Boolean {
        val uri = repository.uriFor(item.id) ?: return false
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, item.mime ?: "*/*")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (tryStart(context, intent)) return true

        val generic = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "*/*")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return tryStart(context, generic)
    }

    fun openDownloadsFolder(context: Context): Boolean {
        val intent = Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return tryStart(context, intent)
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        tryStart(context, Intent.createChooser(intent, AppLocale.string(context, R.string.share_chooser)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = ContextCompat.getSystemService(context, android.content.ClipboardManager::class.java)
        clipboard?.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
    }

    fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    private fun tryStart(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
