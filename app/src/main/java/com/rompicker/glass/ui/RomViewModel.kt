package com.rompicker.glass.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rompicker.glass.R
import com.rompicker.glass.data.AppPreferences
import com.rompicker.glass.data.CachedFeed
import com.rompicker.glass.data.Channel
import com.rompicker.glass.data.ChannelException
import com.rompicker.glass.data.Channels
import com.rompicker.glass.data.DownloadItem
import com.rompicker.glass.data.DownloadLink
import com.rompicker.glass.data.DownloadRepository
import com.rompicker.glass.data.FetchResult
import com.rompicker.glass.data.RomRelease
import com.rompicker.glass.data.TelegramRepository
import com.rompicker.glass.ui.theme.accentFor
import com.rompicker.glass.util.AppLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val releases: List<RomRelease> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val selectedChannelId: String? = null,
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val favorites: Set<String> = emptySet(),
    val enabledChannels: Set<String> = Channels.defaultEnabled,
    val customChannels: List<Channel> = emptyList(),
    val refreshOnOpen: Boolean = true,
    val lastUpdated: Long = 0L,
    val error: String? = null,
    val canLoadMore: Boolean = false
) {
    /** Built-in channels followed by the ones added by the user. */
    val channels: List<Channel>
        get() = Channels.all + customChannels

    val enabledChannelObjects: List<Channel>
        get() = channels.filter { it.id in enabledChannels }

    fun channelById(id: String?): Channel? = channels.firstOrNull { it.id == id }
}

data class AddChannelUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false
)

class RomViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val repository = TelegramRepository(application)
    val downloadRepository = DownloadRepository(application, prefs)
    private val appContext = application

    private val _ui = MutableStateFlow(
        UiState(
            favorites = prefs.favorites,
            enabledChannels = prefs.enabledChannels,
            customChannels = prefs.customChannels,
            refreshOnOpen = prefs.refreshOnOpen
        )
    )
    val ui = _ui.asStateFlow()

    private val _addChannel = MutableStateFlow(AddChannelUiState())
    val addChannel = _addChannel.asStateFlow()

    private val _downloads = MutableStateFlow<List<DownloadItem>>(emptyList())
    val downloads = _downloads.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private val cursors = mutableMapOf<String, Long>()
    private val finishedChannels = mutableSetOf<String>()

    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        val cached = repository.cachedFeed()
        if (cached != null) {
            cursors.putAll(cached.cursors)
            finishedChannels.addAll(cached.reachedEnd)
            _ui.update {
                it.copy(
                    releases = cached.releases,
                    lastUpdated = cached.updatedAt,
                    loading = cached.releases.isEmpty(),
                    canLoadMore = computeCanLoadMore(it, cached.releases)
                )
            }
        }

        refreshDownloads()

        val shouldRefresh = prefs.refreshOnOpen &&
            (cached == null || System.currentTimeMillis() - cached.updatedAt > FRESHNESS_MS)
        if (shouldRefresh) refresh()
    }

    fun refresh() {
        if (refreshJob?.isActive == true) return

        refreshJob = viewModelScope.launch {
            val channels = _ui.value.enabledChannelObjects
            if (channels.isEmpty()) {
                _ui.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = AppLocale.string(appContext, R.string.error_activate_channel)
                    )
                }
                return@launch
            }

            _ui.update {
                it.copy(
                    refreshing = true,
                    loading = it.releases.isEmpty(),
                    error = null
                )
            }

            val existing = _ui.value.releases
            val results = channels.map { channel ->
                async(Dispatchers.IO) {
                    val result = runCatching { repository.fetchLatest(channel, FIRST_PAGE_COUNT) }
                        .getOrElse { error ->
                            FetchResult(
                                releases = emptyList(),
                                cursor = null,
                                reachedEnd = false,
                                error = error.message ?: AppLocale.string(appContext, R.string.error_read_channel)
                            )
                        }
                    channel to result
                }
            }.awaitAll()

            val merged = LinkedHashMap<String, RomRelease>()
            existing.forEach { merged[it.id] = it }

            var success = false
            var firstError: String? = null

            results.forEach { (channel, result) ->
                if (result.error == null) success = true
                else if (firstError == null) firstError = result.error
                if (result.releases.isNotEmpty()) {
                    result.releases.forEach { merged[it.id] = it }
                }
                result.cursor?.let { cursor ->
                    cursors[channel.id] = minOf(cursors[channel.id] ?: cursor, cursor)
                }
                if (result.reachedEnd) finishedChannels.add(channel.id)
            }

            val now = System.currentTimeMillis()
            val sorted = merged.values
                .sortedByDescending { it.publishedAt }
                .take(MAX_CACHED_RELEASES)

            _ui.update { state ->
                val updatedAt = if (success) now else state.lastUpdated
                state.copy(
                    releases = sorted,
                    loading = false,
                    refreshing = false,
                    lastUpdated = updatedAt,
                    error = if (!success && sorted.isEmpty()) firstError else null,
                    canLoadMore = computeCanLoadMore(state, sorted)
                )
            }

            if (success) {
                withContext(Dispatchers.IO) {
                    repository.saveFeed(
                        CachedFeed(
                            releases = sorted,
                            cursors = cursors.toMap(),
                            reachedEnd = finishedChannels.toSet(),
                            updatedAt = now
                        )
                    )
                }
            }

            when {
                !success && sorted.isEmpty() ->
                    _events.tryEmit(firstError ?: AppLocale.string(appContext, R.string.error_update))
                !success -> _events.tryEmit(AppLocale.string(appContext, R.string.offline_saved))
                else -> persistQuietly()
            }
        }
    }

    fun loadMore() {
        if (loadMoreJob?.isActive == true) return

        loadMoreJob = viewModelScope.launch {
            val selected = _ui.value.selectedChannelId
            val targets = _ui.value.enabledChannelObjects
                .filter { selected == null || it.id == selected }
                .filter { cursors[it.id] != null && it.id !in finishedChannels }

            if (targets.isEmpty()) {
                _events.tryEmit(AppLocale.string(appContext, R.string.no_more_posts))
                _ui.update { it.copy(loadingMore = false) }
                return@launch
            }

            _ui.update { it.copy(loadingMore = true) }

            val existing = _ui.value.releases
            val results = targets.map { channel ->
                async(Dispatchers.IO) {
                    val result = runCatching {
                        repository.fetchOlder(channel, cursors.getValue(channel.id), MORE_PAGE_COUNT)
                    }.getOrElse { error ->
                        FetchResult(
                            releases = emptyList(),
                            cursor = null,
                            reachedEnd = false,
                            error = error.message ?: AppLocale.string(appContext, R.string.error_read_channel)
                        )
                    }
                    channel to result
                }
            }.awaitAll()

            val merged = LinkedHashMap<String, RomRelease>()
            existing.forEach { merged[it.id] = it }

            var success = false
            var firstError: String? = null

            results.forEach { (channel, result) ->
                if (result.error == null) success = true
                else if (firstError == null) firstError = result.error

                result.releases.forEach { merged[it.id] = it }
                result.cursor?.let { cursor ->
                    cursors[channel.id] = minOf(cursors[channel.id] ?: cursor, cursor)
                }
                if (result.reachedEnd || result.releases.isEmpty()) {
                    finishedChannels.add(channel.id)
                }
            }

            val sorted = merged.values
                .sortedByDescending { it.publishedAt }
                .take(MAX_CACHED_RELEASES)

            _ui.update { state ->
                state.copy(
                    releases = sorted,
                    loadingMore = false,
                    canLoadMore = computeCanLoadMore(state, sorted)
                )
            }

            if (!success && firstError != null) {
                _events.tryEmit(firstError)
            } else {
                persistQuietly()
            }
        }
    }

    fun addChannel(input: String) {
        if (_addChannel.value.loading) return
        if (input.isBlank()) {
            _addChannel.value = AddChannelUiState(
                error = AppLocale.string(appContext, R.string.channel_invalid)
            )
            return
        }

        _addChannel.value = AddChannelUiState(loading = true)

        viewModelScope.launch {
            try {
                val info = repository.fetchChannelInfo(input)
                val existing = _ui.value.channels.firstOrNull {
                    it.handle.equals(info.handle, ignoreCase = true)
                }
                if (existing != null) {
                    _addChannel.value = AddChannelUiState(
                        error = AppLocale.string(appContext, R.string.channel_already_added)
                    )
                    return@launch
                }

                val channel = Channel(
                    id = "custom_${info.handle.lowercase()}",
                    handle = info.handle,
                    shortName = info.title.take(22).trim().ifBlank { info.handle },
                    device = null,
                    codename = null,
                    accent = accentFor(info.handle),
                    description = info.description,
                    avatarUrl = info.avatarUrl,
                    isBuiltIn = false
                )

                prefs.customChannels = prefs.customChannels + channel
                val enabled = _ui.value.enabledChannels + channel.id
                prefs.enabledChannels = enabled

                _ui.update { state ->
                    state.copy(
                        customChannels = state.customChannels + channel,
                        enabledChannels = enabled
                    )
                }
                _addChannel.value = AddChannelUiState(success = true)
                _events.tryEmit(
                    AppLocale.string(appContext, R.string.channel_added, channel.shortName)
                )
                refresh()
            } catch (error: ChannelException) {
                _addChannel.value = AddChannelUiState(
                    error = error.message ?: AppLocale.string(appContext, R.string.channel_add_failed)
                )
            } catch (error: Exception) {
                _addChannel.value = AddChannelUiState(
                    error = error.message?.takeIf { it.isNotBlank() }
                        ?: AppLocale.string(appContext, R.string.channel_add_failed)
                )
            }
        }
    }

    fun clearAddChannelState() {
        _addChannel.value = AddChannelUiState()
    }

    fun removeChannel(channelId: String) {
        val channel = _ui.value.customChannels.firstOrNull { it.id == channelId } ?: return

        prefs.customChannels = prefs.customChannels.filterNot { it.id == channelId }
        val enabled = (_ui.value.enabledChannels - channelId)
            .ifEmpty { Channels.defaultEnabled }
        prefs.enabledChannels = enabled

        cursors.remove(channelId)
        finishedChannels.remove(channelId)

        _ui.update { state ->
            val releases = state.releases.filterNot { it.channelId == channelId }
            state.copy(
                customChannels = state.customChannels.filterNot { it.id == channelId },
                enabledChannels = enabled,
                releases = releases,
                selectedChannelId = state.selectedChannelId?.takeIf { it != channelId },
                canLoadMore = computeCanLoadMore(state.copy(enabledChannels = enabled), releases)
            )
        }

        persistQuietly()
        _events.tryEmit(
            AppLocale.string(appContext, R.string.channel_removed, channel.shortName)
        )
    }

    fun selectChannel(channelId: String?) {
        _ui.update { it.copy(selectedChannelId = channelId) }
    }

    fun setQuery(query: String) {
        _ui.update { it.copy(query = query) }
    }

    fun toggleFavoritesOnly() {
        _ui.update { it.copy(favoritesOnly = !it.favoritesOnly) }
    }

    fun toggleFavorite(releaseId: String) {
        val favorites = _ui.value.favorites.toMutableSet()
        if (!favorites.add(releaseId)) favorites.remove(releaseId)
        prefs.favorites = favorites
        _ui.update { it.copy(favorites = favorites) }
    }

    fun toggleChannel(channelId: String) {
        val current = _ui.value.enabledChannels.toMutableSet()
        if (current.contains(channelId)) {
            if (current.size == 1) {
                _events.tryEmit(AppLocale.string(appContext, R.string.keep_one_channel))
                return
            }
            current.remove(channelId)
        } else {
            current.add(channelId)
        }
        prefs.enabledChannels = current

        _ui.update { state ->
            state.copy(
                enabledChannels = current,
                selectedChannelId = state.selectedChannelId?.takeIf { it in current },
                canLoadMore = computeCanLoadMore(state.copy(enabledChannels = current), state.releases)
            )
        }

        val hasData = _ui.value.releases.any { it.channelId == channelId }
        if (current.contains(channelId) && !hasData) refresh()
    }

    fun setRefreshOnOpen(enabled: Boolean) {
        prefs.refreshOnOpen = enabled
        _ui.update { it.copy(refreshOnOpen = enabled) }
    }

    fun clearCache() {
        repository.clearCache()
        cursors.clear()
        finishedChannels.clear()
        _ui.update {
            it.copy(
                releases = emptyList(),
                lastUpdated = 0L,
                loading = true,
                error = null,
                canLoadMore = false
            )
        }
        _events.tryEmit(AppLocale.string(appContext, R.string.cache_cleared))
        refresh()
    }

    fun startDownload(release: RomRelease, link: DownloadLink) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val fileName = com.rompicker.glass.data.LinkTools.suggestedFileName(release, link)
                downloadRepository.start(release, link)
                _downloads.value = downloadRepository.items()
                _events.tryEmit(
                    AppLocale.string(appContext, R.string.download_started, fileName)
                )
            } catch (error: Exception) {
                _events.tryEmit(
                    error.message?.takeIf { it.isNotBlank() }
                        ?: AppLocale.string(appContext, R.string.download_start_failed)
                )
            }
        }
    }

    fun refreshDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { downloadRepository.items() }
                .onSuccess { _downloads.value = it }
        }
    }

    fun removeDownload(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                downloadRepository.remove(id)
                downloadRepository.items()
            }.onSuccess {
                _downloads.value = it
                _events.tryEmit(AppLocale.string(appContext, R.string.download_removed))
            }.onFailure {
                _events.tryEmit(AppLocale.string(appContext, R.string.download_remove_failed))
            }
        }
    }

    private fun persistQuietly() {
        val state = _ui.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveFeed(
                CachedFeed(
                    releases = state.releases,
                    cursors = cursors.toMap(),
                    reachedEnd = finishedChannels.toSet(),
                    updatedAt = state.lastUpdated
                )
            )
        }
    }

    private fun computeCanLoadMore(state: UiState, releases: List<RomRelease>): Boolean {
        if (releases.isEmpty()) return false
        return state.channels
            .filter { it.id in state.enabledChannels }
            .any { channel ->
                cursors[channel.id] != null && channel.id !in finishedChannels
            }
    }

    private companion object {
        const val FRESHNESS_MS = 15 * 60 * 1000L
        const val MAX_CACHED_RELEASES = 700
        const val FIRST_PAGE_COUNT = 1
        const val MORE_PAGE_COUNT = 1
    }
}
