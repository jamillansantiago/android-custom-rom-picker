package com.rompicker.glass.data

import android.content.Context
import com.rompicker.glass.R
import com.rompicker.glass.util.AppLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.OffsetDateTime
import java.util.Locale
import java.util.concurrent.TimeUnit

data class FetchResult(
    val releases: List<RomRelease>,
    val cursor: Long?,
    val reachedEnd: Boolean,
    val error: String? = null
)

data class ChannelInfo(
    val handle: String,
    val title: String,
    val description: String,
    val avatarUrl: String?
)

class ChannelException(message: String) : Exception(message)

/** Parses the formats accepted in the add-channel dialog. */
object ChannelLinks {
    private val VALID = Regex("^[A-Za-z][A-Za-z0-9_]{2,31}$")
    private val PREFIX = Regex(
        "^(https?://)?(www\\.)?(t\\.me|telegram\\.me|telegram\\.dog)/",
        RegexOption.IGNORE_CASE
    )
    private val RESERVED = setOf(
        "joinchat", "addstickers", "share", "iv", "proxy", "socks", "login",
        "setlanguage", "confirmphone", "bg", "s", "c", "addemoji", "addtheme", "contact"
    )

    fun isPrivateLink(raw: String): Boolean {
        val value = raw.trim().lowercase()
        return value.startsWith("+") ||
            value.contains("t.me/+") ||
            value.contains("telegram.me/+") ||
            value.contains("joinchat")
    }

    fun parse(raw: String): String? {
        var value = raw.trim()
        if (value.isEmpty()) return null

        value = value.substringBefore('#').substringBefore('?')
        value = value.replace(PREFIX, "")
        if (value.startsWith("@")) value = value.substring(1)
        value = value.trim('/')

        if (isPrivateLink(value)) return null
        if (value.startsWith("s/", ignoreCase = true)) value = value.substring(2)
        value = value.substringBefore('/').trim()

        if (!VALID.matches(value)) return null
        if (value.lowercase() in RESERVED) return null
        return value
    }
}

class TelegramRepository(context: Context) {

    private val appContext = context.applicationContext

    private val store = FeedStore(context)

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(22, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    fun cachedFeed(): CachedFeed? = store.load()

    fun saveFeed(feed: CachedFeed) = store.save(feed)

    fun clearCache() = store.clear()

    suspend fun fetchChannelInfo(input: String): ChannelInfo = withContext(Dispatchers.IO) {
        if (ChannelLinks.isPrivateLink(input)) {
            throw ChannelException(AppLocale.string(appContext, R.string.channel_private))
        }
        val handle = ChannelLinks.parse(input)
            ?: throw ChannelException(AppLocale.string(appContext, R.string.channel_invalid))

        val request = Request.Builder()
            .url("https://t.me/s/$handle")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
            .header("Accept", "text/html,application/xhtml+xml")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    throw ChannelException(AppLocale.string(appContext, R.string.channel_not_found))
                }
                if (!response.isSuccessful) {
                    throw ChannelException(
                        AppLocale.string(appContext, R.string.channel_http, response.code)
                    )
                }

                val html = response.body?.string().orEmpty()
                val doc = Jsoup.parse(html, "https://t.me/")
                val ogType = doc.selectFirst("meta[property=og:type]")?.attr("content").orEmpty()
                val ogTitle = doc.selectFirst("meta[property=og:title]")
                    ?.attr("content")
                    ?.trim()
                    .orEmpty()
                val ogDescription = doc.selectFirst("meta[property=og:description]")
                    ?.attr("content")
                    ?.trim()
                    .orEmpty()
                val ogImage = doc.selectFirst("meta[property=og:image]")
                    ?.attr("content")
                    ?.trim()
                    .orEmpty()

                val looksLikeChannel = doc.selectFirst(".tgme_channel_info") != null ||
                    doc.selectFirst("div.tgme_widget_message") != null
                if (!looksLikeChannel || ogType.equals("profile", ignoreCase = true)) {
                    throw ChannelException(AppLocale.string(appContext, R.string.channel_not_found))
                }

                val title = ogTitle.ifBlank {
                    doc.selectFirst(".tgme_channel_info_header_title")?.text()?.trim().orEmpty()
                }
                if (title.isBlank() || title.startsWith("Telegram:", ignoreCase = true)) {
                    throw ChannelException(AppLocale.string(appContext, R.string.channel_not_found))
                }

                ChannelInfo(
                    handle = handle,
                    title = title,
                    description = ogDescription
                        .take(240)
                        .ifBlank { AppLocale.string(appContext, R.string.channel_public_default) },
                    avatarUrl = ogImage.takeIf { it.startsWith("http") }
                )
            }
        } catch (error: ChannelException) {
            throw error
        } catch (error: UnknownHostException) {
            throw ChannelException(AppLocale.string(appContext, R.string.channel_network))
        } catch (error: SocketTimeoutException) {
            throw ChannelException(AppLocale.string(appContext, R.string.channel_network))
        } catch (error: IOException) {
            throw ChannelException(AppLocale.string(appContext, R.string.channel_network))
        }
    }

    suspend fun fetchLatest(channel: Channel, pages: Int): FetchResult =
        fetch(channel, startBefore = null, pages = pages)

    suspend fun fetchOlder(channel: Channel, before: Long, pages: Int): FetchResult =
        fetch(channel, startBefore = before, pages = pages)

    private suspend fun fetch(channel: Channel, startBefore: Long?, pages: Int): FetchResult =
        withContext(Dispatchers.IO) {
            val collected = LinkedHashMap<Long, RomRelease>()
            var before = startBefore
            var cursor: Long? = startBefore
            var reachedEnd = false
            var error: String? = null

            for (page in 0 until pages) {
                try {
                    val html = requestPage(channel, before)
                    val parsed = parsePage(html, channel)
                    if (parsed.releases.isEmpty()) {
                        reachedEnd = true
                        break
                    }

                    parsed.releases.forEach { collected[it.messageId] = it }

                    val oldest = parsed.oldestId
                    if (oldest == null) {
                        reachedEnd = true
                        break
                    }
                    if (cursor == null || oldest < cursor) cursor = oldest

                    if (parsed.reachedEnd) {
                        reachedEnd = true
                        break
                    }
                    if (before != null && oldest >= before) {
                        reachedEnd = true
                        break
                    }
                    before = oldest
                } catch (e: Exception) {
                    error = friendlyError(e)
                    break
                }
            }

            FetchResult(
                releases = collected.values.sortedByDescending { it.publishedAt },
                cursor = cursor,
                reachedEnd = reachedEnd,
                error = error
            )
        }

    private fun requestPage(channel: Channel, before: Long?): String {
        val url = buildString {
            append("https://t.me/s/")
            append(channel.handle)
            if (before != null) append("?before=").append(before)
        }
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
            .header("Accept", "text/html,application/xhtml+xml")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException(AppLocale.string(appContext, R.string.fetch_http, response.code))
            }
            return response.body?.string()
                ?: throw IOException(AppLocale.string(appContext, R.string.fetch_empty))
        }
    }

    private fun parsePage(html: String, channel: Channel): ParsedPage {
        val doc = Jsoup.parse(html, "https://t.me/")
        val nodes = doc.select("div.tgme_widget_message[data-post]")
        if (nodes.isEmpty()) {
            return ParsedPage(emptyList(), null, reachedEnd = true)
        }

        val releases = mutableListOf<RomRelease>()
        var oldestId: Long? = null

        for (node in nodes) {
            val post = node.attr("data-post")
            val messageId = post.substringAfterLast('/').toLongOrNull() ?: continue
            if (oldestId == null || messageId < oldestId) oldestId = messageId

            val textEl = node.selectFirst(".tgme_widget_message_text") ?: continue
            val body = htmlToText(textEl)
            if (body.length < 8) continue

            val dateMillis = parseDate(
                node.selectFirst(".tgme_widget_message_date time")?.attr("datetime")
            )

            val links = extractLinks(textEl)
            val externalLinks = links.filter { it.kind != LinkKind.TELEGRAM }
            if (externalLinks.isEmpty() && links.isEmpty()) continue

            val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val title = extractTitle(lines, channel, body)
            val tags = extractTags(body)
            val isRom = looksLikeRom(title, body, links)

            if (externalLinks.isEmpty() && !isRom) continue

            val imageUrl = extractImageUrl(node)
            val views = node.selectFirst(".tgme_widget_message_views")?.text()?.trim()

            releases += RomRelease(
                id = "${channel.id}_$messageId",
                channelId = channel.id,
                channelHandle = channel.handle,
                messageId = messageId,
                publishedAt = dateMillis,
                title = title,
                androidVersion = extractAndroidVersion(title) ?: extractAndroidVersion(body.take(500)),
                body = body,
                tags = tags,
                imageUrl = imageUrl,
                links = links,
                isRom = isRom,
                views = views?.takeIf { it.isNotBlank() }
            )
        }

        return ParsedPage(
            releases = releases,
            oldestId = oldestId,
            reachedEnd = nodes.size < 15
        )
    }

    private fun extractLinks(textEl: Element): List<DownloadLink> {
        val result = LinkedHashMap<String, DownloadLink>()

        textEl.select("a[href]").forEach { anchor ->
            val href = anchor.attr("href").trim()
            if (href.isBlank()) return@forEach
            if (href.startsWith("?") || href.startsWith("#")) return@forEach
            if (href.startsWith("javascript:", ignoreCase = true)) return@forEach

            val absolute = anchor.absUrl("href").ifBlank {
                when {
                    href.startsWith("http", ignoreCase = true) -> href
                    href.startsWith("tg://", ignoreCase = true) -> href
                    else -> return@forEach
                }
            }
            if (absolute.contains("?q=")) return@forEach
            if (!absolute.startsWith("http", ignoreCase = true) &&
                !absolute.startsWith("tg://", ignoreCase = true)
            ) return@forEach

            val kind = LinkTools.classify(absolute)
            val label = LinkTools.cleanLabel(
                anchor.text(),
                absolute,
                AppLocale.string(appContext, R.string.link_fallback)
            )
            val key = absolute.substringBefore('#')

            val candidate = DownloadLink(label = label, url = absolute, kind = kind)
            val previous = result[key]
            if (previous == null || previous.label.length < 3) {
                result[key] = candidate
            }
        }

        return result.values.toList()
    }

    private fun extractImageUrl(node: Element): String? {
        val wrap = node.selectFirst(".tgme_widget_message_photo_wrap") ?: return null
        val style = wrap.attr("style")
        val raw = Regex("""url\(['"]?([^'")]+)['"]?\)""")
            .find(style)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?: return null
        return when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http") -> raw
            else -> null
        }
    }

    private fun extractTitle(lines: List<String>, channel: Channel, body: String): String {
        for (rawLine in lines) {
            var line = rawLine
                .replace(Regex("^(#[\\p{L}\\p{N}_]+\\s*)+"), "")
                .trim()
                .trim('▪', '️', '•', '●', '·', '|', '-', ' ')

            if (line.length < 2) continue
            if (line.none { it.isLetterOrDigit() }) continue

            val lower = line.lowercase(Locale.ROOT)
            if (lower.startsWith("released") || lower.startsWith("fecha de")) continue
            if (lower == "download" || lower == "descargar" || lower == "notes" || lower == "notas") continue
            if (line.startsWith("http://") || line.startsWith("https://")) continue

            if (line.length > 110) line = line.take(107).trimEnd() + "…"
            return line
        }

        val firstUseful = body.lines()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length > 4 && line.any { it.isLetter() } &&
                    !line.startsWith("#") && !line.startsWith("http")
            }
        return firstUseful?.take(100)
            ?: AppLocale.string(appContext, R.string.new_post, channel.shortName)
    }

    private fun extractTags(body: String): List<String> {
        return Regex("#([\\p{L}\\p{N}_]{2,24})")
            .findAll(body)
            .map { it.groupValues[1] }
            .filterNot { it.all(Char::isDigit) }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(7)
            .toList()
    }

    private fun extractAndroidVersion(text: String): String? {
        val match = Regex("(?i)\\bandroid\\s*(\\d{1,2}(?:\\.\\d)?)").find(text)
        return match?.groupValues?.getOrNull(1)
    }

    private fun looksLikeRom(title: String, body: String, links: List<DownloadLink>): Boolean {
        val haystack = "$title $body".lowercase(Locale.ROOT)
        val keywords = listOf(
            "rom", "lineage", "evolution", "crdroid", "pixel", "infinity", "axion",
            "rising", "superior", "derp", "spark", "aosp", "pixelos", "unofficial",
            "official", "gapps", "vanilla", "recovery", "kernel", "boot", "hyperos",
            "miui", "ota", "build", "firmware"
        )
        return keywords.any { haystack.contains(it) } || links.any { it.kind == LinkKind.DIRECT }
    }

    private fun htmlToText(element: Element): String {
        val clone = element.clone()
        clone.select("br").forEach { it.replaceWith(TextNode("\n")) }
        return clone.wholeText()
            .replace('\u00A0', ' ')
            .replace('\u200B', ' ')
            .lines()
            .joinToString("\n") { it.trim() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun parseDate(value: String?): Long {
        if (value.isNullOrBlank()) return System.currentTimeMillis()
        return runCatching {
            OffsetDateTime.parse(value).toInstant().toEpochMilli()
        }.getOrDefault(System.currentTimeMillis())
    }

    private fun friendlyError(error: Exception): String = when (error) {
        is UnknownHostException -> AppLocale.string(appContext, R.string.fetch_no_internet)
        is SocketTimeoutException -> AppLocale.string(appContext, R.string.fetch_timeout)
        else -> error.message?.takeIf { it.isNotBlank() }
            ?: AppLocale.string(appContext, R.string.fetch_failed)
    }

    private data class ParsedPage(
        val releases: List<RomRelease>,
        val oldestId: Long?,
        val reachedEnd: Boolean
    )
}
