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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.rompicker.glass.BuildConfig
import com.rompicker.glass.R
import com.rompicker.glass.data.Channel
import com.rompicker.glass.ui.UiState
import com.rompicker.glass.ui.components.AppCard
import com.rompicker.glass.ui.components.IconCircle
import com.rompicker.glass.ui.components.SectionLabel
import com.rompicker.glass.ui.components.StatusDot
import com.rompicker.glass.ui.theme.Danger
import com.rompicker.glass.ui.theme.Hairline
import com.rompicker.glass.ui.theme.Surface
import com.rompicker.glass.ui.theme.SurfaceElevated
import com.rompicker.glass.ui.theme.TextPrimary
import com.rompicker.glass.ui.theme.TextSecondary
import com.rompicker.glass.ui.theme.color
import com.rompicker.glass.util.AppLocale

private fun languageNameRes(code: String): Int = when (code) {
    "es" -> R.string.lang_es
    "fr" -> R.string.lang_fr
    "it" -> R.string.lang_it
    "zh" -> R.string.lang_zh
    "pl" -> R.string.lang_pl
    "pt" -> R.string.lang_pt
    "nl" -> R.string.lang_nl
    else -> R.string.lang_en
}

@Composable
fun SettingsScreen(
    state: UiState,
    onToggleChannel: (String) -> Unit,
    onToggleRefreshOnOpen: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onOpenChannel: (Channel) -> Unit,
    onAddChannel: () -> Unit,
    onRemoveChannel: (Channel) -> Unit,
    currentLanguage: String,
    onLanguageChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmClear by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Channel?>(null) }
    var showLanguage by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = stringResource(R.string.settings_title),
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.8).sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    color = TextSecondary.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        item(key = "hero") {
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(SurfaceElevated)
                            .border(1.dp, Hairline, RoundedCornerShape(19.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Android,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(
                                R.string.settings_version,
                                BuildConfig.VERSION_NAME
                            ),
                            color = TextSecondary.copy(alpha = 0.68f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(color = TextSecondary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.settings_cached_builds,
                                    state.releases.size
                                ),
                                color = TextSecondary.copy(alpha = 0.62f),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        item(key = "channels-label") {
            SectionLabel(
                stringResource(R.string.settings_channels),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }

        item(key = "add-channel") {
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAddChannel),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated)
                            .border(1.dp, Hairline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_add_channel),
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_add_channel_subtitle),
                            color = TextSecondary.copy(alpha = 0.66f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = TextSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        items(state.channels.size, key = { "channel-${state.channels[it].id}" }) { index ->
            val channel = state.channels[index]
            ChannelCard(
                channel = channel,
                enabled = channel.id in state.enabledChannels,
                count = state.releases.count { it.channelId == channel.id },
                onToggle = { onToggleChannel(channel.id) },
                onOpen = { onOpenChannel(channel) },
                onDelete = if (channel.isBuiltIn) null else ({ pendingDelete = channel })
            )
        }

        item(key = "experience-label") {
            SectionLabel(
                stringResource(R.string.settings_experience),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }

        item(key = "experience") {
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
            ) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.settings_refresh_on_open),
                    subtitle = stringResource(R.string.settings_refresh_on_open_subtitle),
                    checked = state.refreshOnOpen,
                    onCheckedChange = onToggleRefreshOnOpen
                )
            }
        }

        item(key = "language") {
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLanguage = true },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(
                        icon = Icons.Rounded.Language,
                        tint = TextSecondary,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_language),
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_language_subtitle),
                            color = TextSecondary.copy(alpha = 0.66f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = stringResource(languageNameRes(currentLanguage)),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = TextSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item(key = "data-label") {
            SectionLabel(
                stringResource(R.string.settings_data),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }

        item(key = "data") {
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { confirmClear = true },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(
                        icon = Icons.Rounded.DeleteOutline,
                        tint = Danger,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_clear_cache),
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_clear_cache_subtitle),
                            color = TextSecondary.copy(alpha = 0.66f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = TextSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item(key = "about-label") {
            SectionLabel(
                stringResource(R.string.settings_about),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }

        item(key = "about") {
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(
                            icon = Icons.Rounded.Verified,
                            tint = TextSecondary,
                            size = 40.dp
                        )
                        Spacer(Modifier.width(11.dp))
                        Text(
                            text = stringResource(R.string.settings_about_title),
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.settings_about_body),
                        color = TextSecondary.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = TextSecondary.copy(alpha = 0.9f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.settings_about_note),
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_about_disclaimer),
                        color = TextSecondary.copy(alpha = 0.48f),
                        fontSize = 9.5.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }
        item(key = "author") {
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "GitHub",
                            color = TextSecondary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(11.dp))
                        Text(
                            text = "jamillansantiago",
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Discord",
                            color = TextSecondary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(11.dp))
                        Text(
                            text = "uh_xd",
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }



        item(key = "footer") {
            Text(
                text = stringResource(R.string.settings_footer),
                color = TextSecondary.copy(alpha = 0.40f),
                fontSize = 10.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.clear_cache_title)) },
            text = { Text(stringResource(R.string.clear_cache_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearCache()
                }) {
                    Text(stringResource(R.string.action_clear), color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.delete_channel_title)) },
            text = {
                Text(stringResource(R.string.delete_channel_message, toDelete.shortName))
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    onRemoveChannel(toDelete)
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

    if (showLanguage) {
        AlertDialog(
            onDismissRequest = { showLanguage = false },
            containerColor = Surface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    AppLocale.supported.forEach { code ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showLanguage = false
                                    if (code != currentLanguage) onLanguageChange(code)
                                }
                                .padding(horizontal = 6.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(languageNameRes(code)),
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.weight(1f))
                            if (code == currentLanguage) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguage = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ChannelCard(
    channel: Channel,
    enabled: Boolean,
    count: Int,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val accent = channel.color()
    val description = if (channel.descriptionRes != null) {
        stringResource(channel.descriptionRes)
    } else {
        channel.description
    }
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChannelAvatar(channel = channel, enabled = enabled, accent = accent)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = channel.shortName,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (channel.codename != null) {
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = channel.codename,
                            color = TextSecondary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.settings_builds_count,
                        channel.deviceLabel,
                        count
                    ),
                    color = TextSecondary.copy(alpha = 0.68f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    color = TextSecondary.copy(alpha = 0.48f),
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(SurfaceElevated)
                    .clickable(onClick = onOpen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Send,
                    contentDescription = stringResource(R.string.settings_open_channel),
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
            if (onDelete != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.settings_delete_channel),
                        tint = Danger,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Switch(
                checked = enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = TextPrimary,
                    checkedBorderColor = TextPrimary,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SurfaceElevated,
                    uncheckedBorderColor = Hairline
                )
            )
        }
    }
}

@Composable
private fun ChannelAvatar(
    channel: Channel,
    enabled: Boolean,
    accent: Color
) {
    val modifier = Modifier
        .size(44.dp)
        .clip(CircleShape)
        .background(SurfaceElevated)
        .border(1.dp, if (enabled) accent.copy(alpha = 0.55f) else Hairline, CircleShape)

    if (channel.avatarUrl != null) {
        AsyncImage(
            model = channel.avatarUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = channel.shortName.take(1).uppercase(),
                color = if (enabled) accent else TextSecondary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(icon = icon, tint = TextSecondary, size = 36.dp)
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = TextSecondary.copy(alpha = 0.62f),
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = TextPrimary,
                checkedBorderColor = TextPrimary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedBorderColor = Hairline
            )
        )
    }
}
