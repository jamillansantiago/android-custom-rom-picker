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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rompicker.glass.R
import com.rompicker.glass.data.DownloadItem
import com.rompicker.glass.ui.components.AppCard
import com.rompicker.glass.ui.components.AppIconButton
import com.rompicker.glass.ui.components.EmptyState
import com.rompicker.glass.ui.components.IconCircle
import com.rompicker.glass.ui.components.SectionLabel
import com.rompicker.glass.ui.theme.Danger
import com.rompicker.glass.ui.theme.Surface
import com.rompicker.glass.ui.theme.TextPrimary
import com.rompicker.glass.ui.theme.TextSecondary
import com.rompicker.glass.util.formatBytes
import kotlinx.coroutines.delay

@Composable
fun DownloadsScreen(
    downloads: List<DownloadItem>,
    onRefresh: () -> Unit,
    onOpen: (DownloadItem) -> Unit,
    onRemove: (Long) -> Unit,
    onOpenFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        while (true) {
            onRefresh()
            delay(1200)
        }
    }

    var pendingDelete by remember { mutableStateOf<DownloadItem?>(null) }
    val active = downloads.filter { it.isActive }
    val finished = downloads.filter { !it.isActive }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.downloads_title),
                        color = TextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.downloads_subtitle),
                        color = TextSecondary.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                AppIconButton(
                    icon = Icons.Rounded.FolderOpen,
                    contentDescription = stringResource(R.string.downloads_open_folder),
                    onClick = onOpenFolder
                )
            }
        }

        if (downloads.isNotEmpty()) {
            item(key = "summary") {
                DownloadSummary(active = active, finished = finished)
            }
        }

        if (downloads.isEmpty()) {
            item(key = "empty") {
                Spacer(Modifier.height(10.dp))
                EmptyState(
                    icon = Icons.Rounded.CloudDownload,
                    title = stringResource(R.string.downloads_empty_title),
                    message = stringResource(R.string.downloads_empty_message),
                    actionLabel = stringResource(R.string.downloads_open_folder),
                    onAction = onOpenFolder
                )
            }
        }

        if (active.isNotEmpty()) {
            item(key = "active-label") {
                SectionLabel(
                    stringResource(R.string.downloads_section_active),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            items(active, key = { "active-${it.id}" }) { item ->
                DownloadRow(
                    item = item,
                    onOpen = { onOpen(item) },
                    onRemove = { pendingDelete = item }
                )
            }
        }

        if (finished.isNotEmpty()) {
            item(key = "finished-label") {
                SectionLabel(
                    stringResource(R.string.downloads_section_recent),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            items(finished, key = { "finished-${it.id}" }) { item ->
                DownloadRow(
                    item = item,
                    onOpen = { onOpen(item) },
                    onRemove = { pendingDelete = item }
                )
            }
        }

        item(key = "note") {
            Text(
                text = stringResource(R.string.downloads_note),
                color = TextSecondary.copy(alpha = 0.38f),
                fontSize = 10.sp,
                lineHeight = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.downloads_delete_title)) },
            text = {
                Text(stringResource(R.string.downloads_delete_message, toDelete.title))
            },
            confirmButton = {
                TextButton(onClick = {
                    onRemove(toDelete.id)
                    pendingDelete = null
                }) {
                    Text(stringResource(R.string.action_delete), color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DownloadSummary(active: List<DownloadItem>, finished: List<DownloadItem>) {
    val totalProgress = if (active.isEmpty()) 100 else {
        active.map { it.progress }.average().toInt().coerceIn(0, 100)
    }
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(
                icon = if (active.isNotEmpty()) Icons.Rounded.Download else Icons.Rounded.CheckCircle,
                tint = if (active.isNotEmpty()) TextPrimary else TextSecondary,
                size = 44.dp
            )
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (active.isNotEmpty()) {
                        stringResource(R.string.downloads_summary_active, active.size)
                    } else {
                        stringResource(
                            R.string.downloads_summary_complete,
                            finished.count { it.isComplete }
                        )
                    },
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (active.isNotEmpty()) {
                        stringResource(R.string.downloads_summary_active_sub)
                    } else {
                        stringResource(R.string.downloads_summary_done_sub)
                    },
                    color = TextSecondary.copy(alpha = 0.62f),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.07f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(totalProgress / 100f)
                            .fillMaxHeight()
                            .background(TextPrimary)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = "$totalProgress%",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DownloadRow(
    item: DownloadItem,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val extension = item.title.substringAfterLast('.', "").uppercase().take(4).ifBlank { "FILE" }
    val accent = when {
        item.isComplete -> TextPrimary
        item.isFailed -> Danger
        else -> TextSecondary
    }

    AppCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.13f))
                        .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = extension,
                        color = accent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!item.description.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.description,
                            color = TextSecondary.copy(alpha = 0.58f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))

                when {
                    item.isActive -> {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable(onClick = onRemove),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = stringResource(R.string.downloads_cancel),
                                tint = TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    item.isComplete -> {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(TextSecondary.copy(alpha = 0.18f))
                                .clickable(onClick = onOpen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.downloads_open_file),
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable(onClick = onRemove),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.downloads_delete),
                                tint = TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(11.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.07f))
            ) {
                if (item.isComplete) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(TextPrimary)
                    )
                } else if (item.isFailed) {
                    Box(Modifier.fillMaxSize().background(Danger.copy(alpha = 0.35f)))
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.progress / 100f)
                            .fillMaxHeight()
                            .background(TextSecondary)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.statusLabel(context),
                    color = accent.copy(alpha = 0.92f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = when {
                        item.isComplete && item.totalBytes > 0 -> formatBytes(item.totalBytes)
                        item.totalBytes > 0 -> "${formatBytes(item.downloadedBytes)} / ${formatBytes(item.totalBytes)}"
                        item.isActive -> "${item.progress}%"
                        else -> ""
                    },
                    color = TextSecondary.copy(alpha = 0.55f),
                    fontSize = 10.sp
                )
                if (item.isActive) {
                    Spacer(Modifier.width(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(11.dp),
                        strokeWidth = 1.5.dp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
