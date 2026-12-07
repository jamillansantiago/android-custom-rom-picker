package com.rompicker.glass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rompicker.glass.R
import com.rompicker.glass.data.DownloadLink
import com.rompicker.glass.data.RomRelease
import com.rompicker.glass.ui.UiState
import com.rompicker.glass.ui.components.AppCard
import com.rompicker.glass.ui.components.AppIconButton
import com.rompicker.glass.ui.components.EmptyState
import com.rompicker.glass.ui.components.ErrorBanner
import com.rompicker.glass.ui.components.FeedSkeleton
import com.rompicker.glass.ui.components.RomCard
import com.rompicker.glass.ui.components.SearchField
import com.rompicker.glass.ui.components.StatusDot
import com.rompicker.glass.ui.theme.Danger
import com.rompicker.glass.ui.theme.Hairline
import com.rompicker.glass.ui.theme.Surface
import com.rompicker.glass.ui.theme.SurfaceElevated
import com.rompicker.glass.ui.theme.TextPrimary
import com.rompicker.glass.ui.theme.TextSecondary
import com.rompicker.glass.ui.theme.Warning
import com.rompicker.glass.ui.theme.color
import com.rompicker.glass.util.relativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    state: UiState,
    onRefresh: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectChannel: (String?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenDetail: (RomRelease) -> Unit,
    onLoadMore: () -> Unit,
    onOpenLink: (RomRelease, DownloadLink) -> Unit,
    onOpenTelegram: (RomRelease) -> Unit,
    onAddChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channelMap = remember(state.channels) { state.channels.associateBy { it.id } }
    val filtered = remember(
        state.releases,
        state.query,
        state.selectedChannelId,
        state.favoritesOnly,
        state.favorites,
        state.enabledChannels,
        channelMap
    ) {
        val query = state.query.trim().lowercase()
        state.releases
            .filter { it.channelId in state.enabledChannels }
            .filter { state.selectedChannelId == null || it.channelId == state.selectedChannelId }
            .filter { !state.favoritesOnly || it.id in state.favorites }
            .filter { release ->
                if (query.isEmpty()) true
                else {
                    buildString {
                        append(release.title).append(' ')
                        append(release.body).append(' ')
                        append(release.tags.joinToString(" ")).append(' ')
                        append(release.androidVersion.orEmpty()).append(' ')
                        append(channelMap[release.channelId]?.deviceLabel.orEmpty()).append(' ')
                        append(release.links.joinToString(" ") { it.label })
                    }.lowercase().contains(query)
                }
            }
    }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = onRefresh,
        indicator = {},
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        LazyColumn(
            state = rememberLazyListState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                FeedHeader(state = state, onRefresh = onRefresh)
            }

            item(key = "search") {
                SearchField(
                    value = state.query,
                    onValueChange = onQueryChange
                )
            }

            item(key = "filters") {
                ChannelFilters(
                    state = state,
                    onSelectChannel = onSelectChannel,
                    onToggleFavoritesOnly = onToggleFavoritesOnly,
                    onAddChannel = onAddChannel
                )
            }

            item(key = "status") {
                StatusLine(state = state, resultCount = filtered.size)
            }

            if (state.error != null && state.releases.isNotEmpty()) {
                item(key = "error-banner") {
                    ErrorBanner(
                        message = state.error,
                        onRetry = onRefresh
                    )
                }
            }

            when {
                state.loading && state.releases.isEmpty() -> {
                    item(key = "skeleton") { FeedSkeleton() }
                }

                filtered.isEmpty() -> {
                    item(key = "empty") {
                        val hasData = state.releases.isNotEmpty()
                        EmptyState(
                            icon = when {
                                !hasData -> Icons.Rounded.CloudOff
                                state.favoritesOnly -> Icons.Rounded.Favorite
                                else -> Icons.Rounded.SearchOff
                            },
                            title = when {
                                !hasData -> stringResource(R.string.empty_no_data_title)
                                state.favoritesOnly -> stringResource(R.string.empty_no_favorites_title)
                                else -> stringResource(R.string.empty_no_results_title)
                            },
                            message = when {
                                !hasData && state.error != null -> state.error
                                !hasData -> stringResource(R.string.empty_no_data_message)
                                state.favoritesOnly -> stringResource(R.string.empty_no_favorites_message)
                                else -> stringResource(R.string.empty_no_results_message)
                            },
                            actionLabel = if (hasData) {
                                stringResource(R.string.action_clear_filters)
                            } else {
                                stringResource(R.string.action_refresh)
                            },
                            onAction = if (hasData) onClearFilters else onRefresh
                        )
                    }
                }

                else -> {
                    items(filtered, key = { it.id }) { release ->
                        val channel = channelMap[release.channelId] ?: return@items
                        RomCard(
                            release = release,
                            channel = channel,
                            favorite = release.id in state.favorites,
                            onOpen = { onOpenDetail(release) },
                            onToggleFavorite = { onToggleFavorite(release.id) },
                            onOpenLink = { onOpenLink(release, it) },
                            onOpenTelegram = { onOpenTelegram(release) },
                            modifier = Modifier.animateItem()
                        )
                    }

                    item(key = "load-more") {
                        LoadMoreFooter(
                            canLoadMore = state.canLoadMore,
                            loadingMore = state.loadingMore,
                            onLoadMore = onLoadMore
                        )
                    }
                }
            }

            item(key = "source-note") {
                val sources = state.channels
                    .filter { it.id in state.enabledChannels }
                    .joinToString(" · ") { it.shortName }
                Text(
                    text = stringResource(R.string.source_note, sources),
                    color = TextSecondary.copy(alpha = 0.40f),
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun FeedHeader(state: UiState, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(SurfaceElevated)
                .border(1.dp, Hairline, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Android,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(Modifier.width(13.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.feed_title),
                color = TextPrimary,
                fontSize = 27.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.feed_brand_subtitle),
                color = TextSecondary.copy(alpha = 0.62f),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.9.sp
            )
        }

        Box(contentAlignment = Alignment.Center) {
            if (state.refreshing) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.dp, Hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = TextPrimary
                    )
                }
            } else {
                AppIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    onClick = onRefresh
                )
            }
        }
    }
}

@Composable
private fun ChannelFilters(
    state: UiState,
    onSelectChannel: (String?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onAddChannel: () -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 1.dp)
    ) {
        item(key = "all") {
            FilterPill(
                label = stringResource(R.string.filter_all),
                count = state.releases.count { it.channelId in state.enabledChannels },
                selected = state.selectedChannelId == null,
                onClick = { onSelectChannel(null) }
            )
        }
        item(key = "add-channel") {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Surface)
                    .border(1.dp, Hairline, RoundedCornerShape(50))
                    .clickable(onClick = onAddChannel)
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.filter_add),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        items(state.channels.filter { it.id in state.enabledChannels }, key = { it.id }) { channel ->
            FilterPill(
                label = channel.shortName,
                count = state.releases.count { it.channelId == channel.id },
                selected = state.selectedChannelId == channel.id,
                dotColor = channel.color(),
                showDot = true,
                onClick = { onSelectChannel(channel.id) }
            )
        }
        item(key = "favorites") {
            FilterPill(
                label = stringResource(R.string.filter_favorites),
                count = state.favorites.size,
                selected = state.favoritesOnly,
                icon = Icons.Rounded.Favorite,
                onClick = onToggleFavoritesOnly
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    dotColor: Color = TextSecondary,
    showDot: Boolean = false,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) TextPrimary else SurfaceElevated)
            .border(
                1.dp,
                if (selected) TextPrimary else Hairline,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(
                Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.Black.copy(alpha = 0.55f) else dotColor)
            )
            Spacer(Modifier.width(6.dp))
        }
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.Black else TextSecondary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = if (selected) Color.Black else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
        if (count > 0) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) Color.Black.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = count.toString(),
                    color = if (selected) Color.Black.copy(alpha = 0.75f) else TextSecondary.copy(alpha = 0.75f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StatusLine(state: UiState, resultCount: Int) {
    val context = LocalContext.current
    val filterActive = state.query.isNotBlank() || state.favoritesOnly ||
        state.selectedChannelId != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.refreshing) {
            StatusDot(color = Warning)
            Spacer(Modifier.width(7.dp))
            Text(
                text = stringResource(R.string.status_syncing),
                color = TextSecondary.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            StatusDot(color = if (state.error != null) Danger else TextSecondary)
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (filterActive) {
                    stringResource(R.string.status_results, resultCount)
                } else {
                    stringResource(
                        R.string.status_builds,
                        resultCount,
                        state.enabledChannelObjects.size
                    )
                },
                color = TextSecondary.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.weight(1f))
        if (!state.refreshing) {
            Text(
                text = state.lastUpdated.relativeTime(context),
                color = TextSecondary.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun LoadMoreFooter(
    canLoadMore: Boolean,
    loadingMore: Boolean,
    onLoadMore: () -> Unit
) {
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canLoadMore && !loadingMore, onClick = onLoadMore),
        contentPadding = PaddingValues(vertical = 15.dp, horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loadingMore) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = TextPrimary
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = stringResource(R.string.load_more_loading),
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            } else if (canLoadMore) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.load_more),
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            } else {
                Text(
                    text = stringResource(R.string.load_more_end),
                    color = TextSecondary.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
