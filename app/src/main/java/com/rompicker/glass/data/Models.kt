package com.rompicker.glass.data

import androidx.annotation.StringRes
import com.rompicker.glass.R

/** A public Telegram channel that is scraped for builds. */
data class Channel(
    val id: String,
    val handle: String,
    val shortName: String,
    val device: String?,
    val codename: String?,
    val accent: Long,
    val description: String,
    val avatarUrl: String? = null,
    val isBuiltIn: Boolean = true,
    @StringRes val descriptionRes: Int? = null
) {
    /** Device label when known, otherwise the public handle. */
    val deviceLabel: String
        get() = device ?: "@$handle"
}

object Channels {
    val ginkgo = Channel(
        id = "ginkgo",
        handle = "GinkgoUpdates",
        shortName = "Ginkgo",
        device = "Redmi Note 8 / 8T",
        codename = "ginkgo · willow",
        accent = 0xFF0A84FF,
        description = "ROMs, kernels y guías para el Redmi Note 8 / 8T.",
        descriptionRes = R.string.channel_desc_ginkgo
    )

    val rn9 = Channel(
        id = "rn9",
        handle = "RN9Update",
        shortName = "RN9",
        device = "Redmi Note 9",
        codename = "merlin",
        accent = 0xFFFF9F0A,
        description = "Actualizaciones y builds para el Redmi Note 9 Merlin.",
        descriptionRes = R.string.channel_desc_rn9
    )

    val vince = Channel(
        id = "vince",
        handle = "VinceUpdate",
        shortName = "Vince",
        device = "Redmi 5 Plus",
        codename = "vince",
        accent = 0xFFBF5AF2,
        description = "ROMs, kernels y archivos para el Redmi 5 Plus.",
        descriptionRes = R.string.channel_desc_vince
    )

    val all: List<Channel> = listOf(ginkgo, rn9, vince)
    val defaultEnabled: Set<String> = all.map { it.id }.toSet()

    fun byHandle(handle: String): Channel? =
        all.firstOrNull { it.handle.equals(handle, ignoreCase = true) }

    fun byId(id: String): Channel? = all.firstOrNull { it.id.equals(id, ignoreCase = true) }
}

enum class LinkKind {
    /** A link that can be handed directly to Android's DownloadManager. */
    DIRECT,

    /** A landing page / cloud drive: open it in Chrome and let the site handle the download. */
    CHROME,

    /** A Telegram user, group or post. */
    TELEGRAM
}

data class DownloadLink(
    val label: String,
    val url: String,
    val kind: LinkKind
) {
    val host: String
        get() = runCatching {
            java.net.URI(url).host?.removePrefix("www.") ?: ""
        }.getOrDefault("")

    val isDirect: Boolean get() = kind == LinkKind.DIRECT
}

data class RomRelease(
    val id: String,
    val channelId: String,
    val channelHandle: String,
    val messageId: Long,
    val publishedAt: Long,
    val title: String,
    val androidVersion: String?,
    val body: String,
    val tags: List<String>,
    val imageUrl: String?,
    val links: List<DownloadLink>,
    val isRom: Boolean,
    val views: String? = null
) {
    val postUrl: String get() = "https://t.me/$channelHandle/$messageId"

    val shortTitle: String
        get() = title.substringBefore('|').trim().ifBlank { title }

    val primaryLink: DownloadLink?
        get() = links.firstOrNull { it.kind == LinkKind.DIRECT }
            ?: links.firstOrNull { it.kind == LinkKind.CHROME }

    /** Links worth showing as quick actions on a card. */
    val actionLinks: List<DownloadLink>
        get() = links
            .filter { it.kind != LinkKind.TELEGRAM }
            .filter { link ->
                link.kind == LinkKind.DIRECT || link.label.lowercase() in CARD_LABEL_WORDS
            }
            .distinctBy { it.url }
            .take(4)

    companion object {
        private val CARD_LABEL_WORDS = setOf(
            "download", "descargar", "descarga", "vanilla", "gapps", "gms", "core",
            "mirror", "espejo", "rom", "ota", "full", "lite", "micro", "official",
            "unofficial", "fastboot", "recovery", "boot", "zip", "build"
        )
    }
}
