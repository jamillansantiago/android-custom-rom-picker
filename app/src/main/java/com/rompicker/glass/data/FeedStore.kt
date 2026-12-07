package com.rompicker.glass.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CachedFeed(
    val releases: List<RomRelease>,
    val cursors: Map<String, Long>,
    val reachedEnd: Set<String>,
    val updatedAt: Long
)

/**
 * Small file-backed cache so the feed opens instantly (and still works offline).
 */
class FeedStore(context: Context) {

    private val file = File(context.filesDir, "rom_feed_cache.json")

    @Synchronized
    fun load(): CachedFeed? {
        if (!file.exists()) return null
        return runCatching {
            val root = JSONObject(file.readText())
            val releasesJson = root.optJSONArray("releases") ?: JSONArray()
            val releases = buildList {
                for (i in 0 until releasesJson.length()) {
                    releasesJson.optJSONObject(i)?.let { add(it.toRelease()) }
                }
            }
            val cursorsJson = root.optJSONObject("cursors") ?: JSONObject()
            val cursors = buildMap {
                val keys = cursorsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, cursorsJson.optLong(key))
                }
            }
            val reachedJson = root.optJSONArray("reachedEnd") ?: JSONArray()
            val reached = buildSet {
                for (i in 0 until reachedJson.length()) add(reachedJson.optString(i))
            }
            CachedFeed(
                releases = releases,
                cursors = cursors,
                reachedEnd = reached,
                updatedAt = root.optLong("updatedAt")
            )
        }.getOrNull()
    }

    @Synchronized
    fun save(feed: CachedFeed) {
        runCatching {
            val root = JSONObject()
            root.put("version", 1)
            root.put("updatedAt", feed.updatedAt)
            root.put("releases", JSONArray(feed.releases.map { it.toJson() }))
            root.put("cursors", JSONObject().apply {
                feed.cursors.forEach { (key, value) -> put(key, value) }
            })
            root.put("reachedEnd", JSONArray(feed.reachedEnd.toList()))

            val temp = File(file.parentFile, "${file.name}.tmp")
            temp.writeText(root.toString())
            if (file.exists()) file.delete()
            if (!temp.renameTo(file)) {
                file.writeText(root.toString())
                temp.delete()
            }
        }
    }

    @Synchronized
    fun clear() {
        runCatching { file.delete() }
    }
}

private fun RomRelease.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("channelId", channelId)
    put("channelHandle", channelHandle)
    put("messageId", messageId)
    put("publishedAt", publishedAt)
    put("title", title)
    put("androidVersion", androidVersion ?: "")
    put("body", body)
    put("tags", JSONArray(tags))
    put("imageUrl", imageUrl ?: "")
    put("isRom", isRom)
    put("views", views ?: "")
    put("links", JSONArray(links.map { link ->
        JSONObject().apply {
            put("label", link.label)
            put("url", link.url)
            put("kind", link.kind.name)
        }
    }))
}

private fun JSONObject.toRelease(): RomRelease {
    val tagsJson = optJSONArray("tags") ?: JSONArray()
    val tags = buildList {
        for (i in 0 until tagsJson.length()) add(tagsJson.optString(i))
    }
    val linksJson = optJSONArray("links") ?: JSONArray()
    val links = buildList {
        for (i in 0 until linksJson.length()) {
            val obj = linksJson.optJSONObject(i) ?: continue
            add(
                DownloadLink(
                    label = obj.optString("label"),
                    url = obj.optString("url"),
                    kind = runCatching { LinkKind.valueOf(obj.optString("kind")) }
                        .getOrDefault(LinkKind.CHROME)
                )
            )
        }
    }
    return RomRelease(
        id = optString("id"),
        channelId = optString("channelId"),
        channelHandle = optString("channelHandle"),
        messageId = optLong("messageId"),
        publishedAt = optLong("publishedAt"),
        title = optString("title"),
        androidVersion = optString("androidVersion").takeIf { it.isNotBlank() },
        body = optString("body"),
        tags = tags,
        imageUrl = optString("imageUrl").takeIf { it.isNotBlank() },
        links = links,
        isRom = optBoolean("isRom", true),
        views = optString("views").takeIf { it.isNotBlank() }
    )
}
