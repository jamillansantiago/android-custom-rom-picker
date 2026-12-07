package com.rompicker.glass.data

import android.net.Uri
import java.util.Locale

/**
 * Utilities that decide where a Telegram link should be sent:
 * - [LinkKind.DIRECT] to the system DownloadManager
 * - [LinkKind.CHROME] to Google Chrome (landing pages, Drive, Mega, etc.)
 * - [LinkKind.TELEGRAM] to the Telegram app (or its web preview)
 */
object LinkTools {

    private val directExtensions = setOf(
        "zip", "7z", "img", "apk", "iso", "jar", "bin", "tar", "gz", "xz", "tgz", "exe"
    )

    fun classify(rawUrl: String): LinkKind {
        val url = rawUrl.trim()
        if (url.startsWith("tg://", ignoreCase = true)) return LinkKind.TELEGRAM

        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return LinkKind.CHROME
        val host = uri.host?.lowercase(Locale.ROOT) ?: return LinkKind.CHROME
        val path = uri.path.orEmpty().lowercase(Locale.ROOT)

        if (host == "t.me" || host == "telegram.me" || host.endsWith(".telegram.me")) {
            return LinkKind.TELEGRAM
        }

        if (host.contains("pixeldrain.com") && uri.pathSegments.firstOrNull() == "u") {
            return LinkKind.DIRECT
        }
        if (host.contains("sourceforge.net") && path.endsWith("/download")) {
            return LinkKind.DIRECT
        }
        if (host == "github.com" && path.contains("/releases/download/")) {
            return LinkKind.DIRECT
        }
        if (host == "raw.githubusercontent.com") {
            return LinkKind.DIRECT
        }
        if (host.contains("drive.usercontent.google.com")) {
            return LinkKind.DIRECT
        }
        if (host.contains("mirrorbits.lineageos.org")) {
            return LinkKind.DIRECT
        }

        val lastSegment = uri.lastPathSegment?.lowercase(Locale.ROOT).orEmpty()
        val extension = lastSegment.substringAfterLast('.', "")
        if (extension in directExtensions) return LinkKind.DIRECT

        // Cloud drives and file landing pages are best handled by Chrome.
        return LinkKind.CHROME
    }

    fun normalizeForDownload(rawUrl: String): String {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return rawUrl
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        if (host.contains("pixeldrain.com")) {
            val segments = uri.pathSegments
            if (segments.size >= 2 && segments[0] == "u") {
                return "https://pixeldrain.com/api/file/${segments[1]}?download"
            }
        }
        return rawUrl
    }

    fun cleanLabel(raw: String, url: String, fallback: String = "Link"): String {
        var label = raw
            .replace('\u200B', ' ')
            .replace('\uFE0F', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('▪', '️', '•', '●', '·', '|', '-', ' ', '\n', '\t')

        if (label.isBlank() || label.none { it.isLetterOrDigit() }) {
            val uri = runCatching { Uri.parse(url) }.getOrNull()
            val file = uri?.lastPathSegment?.substringBefore('?')
            label = when {
                !file.isNullOrBlank() && file.contains('.') -> Uri.decode(file)
                !uri?.host.isNullOrBlank() -> uri.host!!.removePrefix("www.")
                else -> fallback
            }
        }
        return label.take(64)
    }

    fun suggestedFileName(release: RomRelease, link: DownloadLink): String {
        val url = normalizeForDownload(link.url)
        val uri = runCatching { Uri.parse(url) }.getOrNull()
        var name = uri?.lastPathSegment?.substringBefore('?').orEmpty()
        name = runCatching { Uri.decode(name) }.getOrDefault(name)

        if (name.isBlank() || name.equals("download", true) || name.equals("file", true) || !name.contains('.')) {
            val pathName = uri?.pathSegments
                ?.lastOrNull { it.contains('.') && it.length in 4..120 && it != "download" }
            if (!pathName.isNullOrBlank()) {
                name = runCatching { Uri.decode(pathName) }.getOrDefault(pathName)
            }
        }

        if (name.isBlank() || !name.contains('.')) {
            val title = slug(release.shortTitle).take(56).ifBlank { "rom" }
            val variant = slug(link.label).take(24).ifBlank { "download" }
            name = "$title-$variant.zip"
        }

        name = name
            .replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "-")
            .replace(Regex("\\s+"), " ")
            .trim('.', ' ', '-')
            .take(120)

        return name.ifBlank { "rom-download.zip" }
    }

    fun slug(value: String): String = value
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
}
