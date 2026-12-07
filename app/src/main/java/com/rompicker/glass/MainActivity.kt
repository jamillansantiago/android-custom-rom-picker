package com.rompicker.glass

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rompicker.glass.data.DownloadItem
import com.rompicker.glass.data.DownloadLink
import com.rompicker.glass.data.LinkKind
import com.rompicker.glass.data.RomRelease
import com.rompicker.glass.ui.RomViewModel
import com.rompicker.glass.ui.components.AddChannelDialog
import com.rompicker.glass.ui.components.AppBottomBar
import com.rompicker.glass.ui.screens.DownloadsScreen
import com.rompicker.glass.ui.screens.FeedScreen
import com.rompicker.glass.ui.screens.RomDetailSheet
import com.rompicker.glass.ui.screens.SettingsScreen
import com.rompicker.glass.ui.theme.Ink
import com.rompicker.glass.ui.theme.RomPickerTheme
import com.rompicker.glass.ui.theme.SurfaceElevated
import com.rompicker.glass.ui.theme.TextPrimary
import com.rompicker.glass.util.AppIntents
import com.rompicker.glass.util.AppLocale
import com.rompicker.glass.util.GitHubRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            RomPickerTheme {
                RomPickerApp()
            }
        }
    }
}

@Composable
private fun RomPickerApp() {
    val context = LocalContext.current
    val vm: RomViewModel = viewModel()
    val state by vm.ui.collectAsStateWithLifecycle()
    val addChannelState by vm.addChannel.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddChannel by rememberSaveable { mutableStateOf(false) }
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingPermissionAction?.invoke()
        } else {
            scope.launch {
                snackbar.showSnackbar(AppLocale.string(context, R.string.permission_denied))
            }
        }
        pendingPermissionAction = null
    }

    fun showMessage(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    fun startDownloadWithPermission(release: RomRelease, link: DownloadLink) {
        val action = { vm.startDownload(release, link) }
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            pendingPermissionAction = action
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    fun openLink(release: RomRelease, link: DownloadLink) {
        when (link.kind) {
            LinkKind.DIRECT -> startDownloadWithPermission(release, link)
            LinkKind.CHROME, LinkKind.TELEGRAM -> {
                if (!AppIntents.openInChrome(context, link.url)) {
                    showMessage(AppLocale.string(context, R.string.error_no_browser))
                }
            }
        }
    }

    fun openDownload(item: DownloadItem) {
        val opened = runCatching {
            AppIntents.openDownloaded(context, item, vm.downloadRepository)
        }.getOrDefault(false)
        if (!opened && !AppIntents.openDownloadsFolder(context)) {
            showMessage(AppLocale.string(context, R.string.error_open_file))
        }
    }

    LaunchedEffect(Unit) {
        vm.events.collect { message ->
            snackbar.showSnackbar(message)
        }
    }

    LaunchedEffect(addChannelState.success) {
        if (addChannelState.success) {
            showAddChannel = false
            vm.clearAddChannelState()
        }
    }

    LaunchedEffect(tab) {
        if (tab == 1) vm.refreshDownloads()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbar) { data ->
                    Snackbar(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        containerColor = SurfaceElevated,
                        contentColor = TextPrimary,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
                    ) {
                        Text(data.visuals.message)
                    }
                }
            },
            bottomBar = {
                AppBottomBar(
                    selected = tab,
                    onSelect = { tab = it },
                    downloadCount = downloads.size,
                    hasActiveDownloads = downloads.any { it.isActive }
                )
            }
        ) { _ ->
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                },
                label = "tabs"
            ) { selectedTab ->
                when (selectedTab) {
                    0 -> FeedScreen(
                        state = state,
                        onRefresh = vm::refresh,
                        onQueryChange = vm::setQuery,
                        onSelectChannel = vm::selectChannel,
                        onToggleFavoritesOnly = vm::toggleFavoritesOnly,
                        onClearFilters = {
                            vm.setQuery("")
                            if (state.favoritesOnly) vm.toggleFavoritesOnly()
                            if (state.selectedChannelId != null) vm.selectChannel(null)
                        },
                        onToggleFavorite = vm::toggleFavorite,
                        onOpenDetail = { detailId = it.id },
                        onLoadMore = vm::loadMore,
                        onOpenLink = { release, link -> openLink(release, link) },
                        onOpenTelegram = { release ->
                            if (!AppIntents.openTelegramPost(context, release)) {
                                showMessage(AppLocale.string(context, R.string.error_open_telegram))
                            }
                        },
                        onAddChannel = {
                            vm.clearAddChannelState()
                            showAddChannel = true
                        }
                    )

                    1 -> DownloadsScreen(
                        downloads = downloads,
                        onRefresh = vm::refreshDownloads,
                        onOpen = ::openDownload,
                        onRemove = vm::removeDownload,
                        onOpenFolder = {
                            if (!AppIntents.openDownloadsFolder(context)) {
                                showMessage(AppLocale.string(context, R.string.error_open_downloads))
                            }
                        }
                    )

                    else -> SettingsScreen(
                        state = state,
                        onToggleChannel = vm::toggleChannel,
                        onToggleRefreshOnOpen = vm::setRefreshOnOpen,
                        onClearCache = vm::clearCache,
                        onOpenChannel = { channel ->
                            if (!AppIntents.openChannel(context, channel.handle)) {
                                showMessage(AppLocale.string(context, R.string.error_open_telegram))
                            }
                        },
                        onAddChannel = {
                            vm.clearAddChannelState()
                            showAddChannel = true
                        },
                        onRemoveChannel = { channel -> vm.removeChannel(channel.id) },
                        currentLanguage = AppLocale.currentTag(context),
                        onLanguageChange = { tag ->
                            AppLocale.setLanguage(context, tag)
                            (context as? android.app.Activity)?.recreate()
                        }
                    )
                }
            }
        }
    }

    if (showAddChannel) {
        AddChannelDialog(
            state = addChannelState,
            onDismiss = {
                showAddChannel = false
                vm.clearAddChannelState()
            },
            onSubmit = vm::addChannel
        )
    }

    val detailRelease = detailId?.let { id -> state.releases.firstOrNull { it.id == id } }
    if (detailRelease != null) {
        val channel = state.channelById(detailRelease.channelId)
        if (channel != null) {
            RomDetailSheet(
                release = detailRelease,
                channel = channel,
                favorite = detailRelease.id in state.favorites,
                onDismiss = { detailId = null },
                onToggleFavorite = { vm.toggleFavorite(detailRelease.id) },
                onDownload = { link -> startDownloadWithPermission(detailRelease, link) },
                onOpenChrome = { link ->
                    if (!AppIntents.openInChrome(context, link.url)) {
                        showMessage(AppLocale.string(context, R.string.error_open_chrome))
                    }
                },
                onOpenTelegram = {
                    if (!AppIntents.openTelegramPost(context, detailRelease)) {
                        AppIntents.openInChrome(context, detailRelease.postUrl)
                    }
                },
                onShare = {
                    AppIntents.shareText(
                        context,
                        "${detailRelease.title}\n${detailRelease.postUrl}\n\n" +
                            AppLocale.string(context, R.string.share_via)
                    )
                },
                onCopyLink = {
                    AppIntents.copyToClipboard(
                        context,
                        AppLocale.string(context, R.string.clipboard_label),
                        detailRelease.postUrl
                    )
                    showMessage(AppLocale.string(context, R.string.link_copied))
                }
            )
        }
    }
}
