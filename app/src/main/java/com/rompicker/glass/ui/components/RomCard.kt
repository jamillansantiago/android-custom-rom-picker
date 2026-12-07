package com.rompicker.glass.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rompicker.glass.R
import com.rompicker.glass.data.Channel
import com.rompicker.glass.data.DownloadLink
import com.rompicker.glass.data.RomRelease
import com.rompicker.glass.ui.theme.TextPrimary
import com.rompicker.glass.ui.theme.TextSecondary
import com.rompicker.glass.ui.theme.color
import com.rompicker.glass.util.shortDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RomCard(
    release: RomRelease,
    channel: Channel,
    favorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenLink: (DownloadLink) -> Unit,
    onOpenTelegram: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = channel.color()
    val preview = remember(release.id) { buildPreview(release) }

    AppCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpen
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
            ) {
                if (release.imageUrl != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(release.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.30f),
                                    0.45f to Color.Transparent,
                                    1f to Color(0xFF1C1C1E).copy(alpha = 0.94f)
                                )
                            )
                    )
                } else {
                    GeneratedBanner(release = release, channel = channel)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(13.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ChannelBadge(channel = channel)
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.38f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = release.publishedAt.shortDate(LocalContext.current),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (release.androidVersion != null) {
                        TagChip(
                            text = stringResource(R.string.detail_android, release.androidVersion),
                            icon = Icons.Rounded.Android,
                            accent = Color.White
                        )
                    }
                    if (release.isRom) {
                        TagChip(text = "ROM", accent = accent)
                    }
                }
            }

            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = channel.device?.let { "$it · ${channel.codename}" } ?: "@${channel.handle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    FavoriteButton(
                        favorite = favorite,
                        accent = accent,
                        onClick = onToggleFavorite
                    )
                }

                if (preview.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary.copy(alpha = 0.74f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val tagsToShow = release.tags.take(2)
                if (tagsToShow.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tagsToShow.forEach { tag ->
                            TagChip(text = "#$tag", accent = accent.copy(alpha = 0.75f))
                        }
                    }
                }

                if (release.actionLinks.isNotEmpty()) {
                    Spacer(Modifier.height(13.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        release.actionLinks.forEach { link ->
                            LinkChip(
                                link = link,
                                accent = accent,
                                onClick = { onOpenLink(link) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(13.dp))
                HairlineDivider()
                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpen)
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.rom_details),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    if (!release.views.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = TextSecondary.copy(alpha = 0.45f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = release.views!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary.copy(alpha = 0.5f)
                        )
                        Spacer(Modifier.width(12.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable(onClick = onOpenTelegram),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = stringResource(R.string.open_in_telegram),
                            tint = TextSecondary.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteButton(
    favorite: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (favorite) 1.12f else 1f,
        label = "favorite-scale"
    )
    val tint by animateColorAsState(
        targetValue = if (favorite) accent else TextSecondary.copy(alpha = 0.75f),
        label = "favorite-tint"
    )
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (favorite) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .border(1.dp, tint.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = stringResource(
                if (favorite) R.string.remove_from_favorites else R.string.add_to_favorites
            ),
            tint = tint,
            modifier = Modifier
                .size((16 * scale).dp)
        )
    }
}

@Composable
private fun GeneratedBanner(release: RomRelease, channel: Channel) {
    val accent = channel.color()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.55f),
                        Color(0xFF2C2C2E),
                        Color(0xFF1C1C1E)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width * 0.83f, size.height * 0.18f),
                    radius = size.height * 0.9f
                ),
                center = Offset(size.width * 0.83f, size.height * 0.18f),
                radius = size.height * 0.9f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.width * 0.24f,
                center = Offset(size.width * 0.10f, size.height * 0.92f)
            )
        }

        Text(
            text = release.shortTitle.take(1).uppercase(),
            fontSize = 84.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp)
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = channel.shortName.uppercase(),
                color = Color.White.copy(alpha = 0.28f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp
            )
        }
    }
}

private fun buildPreview(release: RomRelease): String {
    var text = release.body
    text = text.replace(release.title, " ")
    text = text.replace(Regex("#[\\p{L}\\p{N}_]+"), " ")
    text = text.replace(Regex("(?i)released\\s*:.*"), " ")
    text = text.replace(Regex("(?i)download\\s*[|:].*"), " ")
    return text.lines()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(190)
}
