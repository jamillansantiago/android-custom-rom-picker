package com.rompicker.glass.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.rompicker.glass.data.LinkKind
import com.rompicker.glass.data.RomRelease
import com.rompicker.glass.ui.components.AppIconButton
import com.rompicker.glass.ui.components.ChannelBadge
import com.rompicker.glass.ui.components.HairlineDivider
import com.rompicker.glass.ui.components.IconCircle
import com.rompicker.glass.ui.components.SectionLabel
import com.rompicker.glass.ui.components.TagChip
import com.rompicker.glass.ui.theme.Hairline
import com.rompicker.glass.ui.theme.Surface
import com.rompicker.glass.ui.theme.SurfaceElevated
import com.rompicker.glass.ui.theme.TextPrimary
import com.rompicker.glass.ui.theme.TextSecondary
import com.rompicker.glass.ui.theme.color
import com.rompicker.glass.util.fullDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RomDetailSheet(
    release: RomRelease,
    channel: Channel,
    favorite: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: (DownloadLink) -> Unit,
    onOpenChrome: (DownloadLink) -> Unit,
    onOpenTelegram: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = channel.color()
    val channelLinkLabel = stringResource(R.string.detail_channel_link, channel.shortName)
    val downloadLinks = release.links
        .filter { it.kind != LinkKind.TELEGRAM }
        .distinctBy { it.url }
    val telegramLinks = release.links
        .filter { it.kind == LinkKind.TELEGRAM }
        .distinctBy { it.url }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surface,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        dragHandle = null,
        sheetGesturesEnabled = false,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Surface)
                .border(1.dp, Hairline, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(218.dp)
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
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(accent.copy(alpha = 0.62f), Color(0xFF2C2C2E), Color(0xFF1C1C1E))
                                    )
                                )
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                                        center = Offset(size.width * 0.82f, size.height * 0.12f),
                                        radius = size.height
                                    ),
                                    radius = size.height,
                                    center = Offset(size.width * 0.82f, size.height * 0.12f)
                                )
                            }
                            Text(
                                text = release.shortTitle.take(1).uppercase(),
                                color = Color.White.copy(alpha = 0.18f),
                                fontSize = 110.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 24.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.34f),
                                    0.50f to Color.Transparent,
                                    1f to Surface
                                )
                            )
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .size(width = 38.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.42f))
                    )

                    AppIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.detail_close),
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 14.dp, end = 14.dp),
                        size = 36.dp
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelBadge(channel = channel, showDevice = true)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = release.publishedAt.fullDate(LocalContext.current),
                            color = Color.White.copy(alpha = 0.66f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (favorite) accent.copy(alpha = 0.18f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    1.dp,
                                    if (favorite) accent.copy(alpha = 0.4f)
                                    else Color.White.copy(alpha = 0.13f),
                                    CircleShape
                                )
                                .clickable(onClick = onToggleFavorite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.detail_favorite),
                                tint = if (favorite) accent else TextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (release.androidVersion != null) {
                            TagChip(
                                text = stringResource(R.string.detail_android, release.androidVersion),
                                icon = Icons.Rounded.Android,
                                accent = TextPrimary
                            )
                        }
                        TagChip(
                            text = stringResource(R.string.detail_telegram_tag),
                            accent = TextSecondary
                        )
                        release.tags.take(4).forEach { tag ->
                            TagChip(text = "#$tag", accent = accent)
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    SectionLabel(stringResource(R.string.detail_publication))
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(
                            text = release.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary.copy(alpha = 0.82f),
                            lineHeight = 20.sp
                        )
                    }

                    if (downloadLinks.isNotEmpty()) {
                        Spacer(Modifier.height(22.dp))
                        SectionLabel(stringResource(R.string.detail_downloads_links))
                        Spacer(Modifier.height(9.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            downloadLinks.forEach { link ->
                                LinkRow(
                                    link = link,
                                    accent = accent,
                                    onDownload = { onDownload(link) },
                                    onOpenChrome = { onOpenChrome(link) }
                                )
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = stringResource(R.string.detail_links_note),
                            color = TextSecondary.copy(alpha = 0.55f),
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp
                        )
                    }

                    if (telegramLinks.isNotEmpty()) {
                        Spacer(Modifier.height(20.dp))
                        SectionLabel(stringResource(R.string.detail_telegram_links))
                        Spacer(Modifier.height(9.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            telegramLinks.take(6).forEach { link ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(SurfaceElevated)
                                        .border(1.dp, Hairline, RoundedCornerShape(50))
                                        .clickable { onOpenChrome(link) }
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Send,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = link.label,
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(TextPrimary)
                            .clickable(onClick = onOpenTelegram)
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.detail_open_post),
                            color = Color.Black,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(11.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        AppIconButton(
                            icon = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.detail_share),
                            onClick = onShare,
                            size = 44.dp,
                            modifier = Modifier.weight(1f)
                        )
                        AppIconButton(
                            icon = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.detail_copy_link),
                            onClick = onCopyLink,
                            size = 44.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(SurfaceElevated)
                                .border(1.dp, Hairline, RoundedCornerShape(50))
                                .clickable { onOpenChrome(DownloadLink(channelLinkLabel, release.postUrl, LinkKind.TELEGRAM)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.detail_view_channel),
                                color = TextSecondary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Spacer(Modifier.height(26.dp))
                }
            }
        }
    }
}

@Composable
private fun LinkRow(
    link: DownloadLink,
    accent: Color,
    onDownload: () -> Unit,
    onOpenChrome: () -> Unit
) {
    val direct = link.kind == LinkKind.DIRECT
    val externalLabel = stringResource(R.string.detail_external_link)
    val directLabel = stringResource(R.string.detail_direct_download)
    val chromeLabel = stringResource(R.string.detail_open_chrome)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceElevated)
            .border(1.dp, Hairline, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenChrome)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(
            icon = if (direct) Icons.Rounded.Download else Icons.Rounded.OpenInNew,
            tint = if (direct) accent else TextSecondary,
            size = 36.dp
        )
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = link.label,
                color = TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(link.host.ifBlank { externalLabel })
                    append(" · ")
                    append(if (direct) directLabel else chromeLabel)
                },
                color = TextSecondary.copy(alpha = 0.60f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (direct) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f))
                    .clickable(onClick = onDownload),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = stringResource(R.string.detail_download),
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Surface)
                .clickable(onClick = onOpenChrome),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = stringResource(R.string.detail_open_in_chrome),
                tint = TextSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
