package com.puretube.android.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.puretube.android.PureTubeApp
import com.puretube.android.data.local.AppSettings
import com.puretube.android.data.local.FavoriteVideoEntity
import com.puretube.android.data.local.PlaylistEntity
import com.puretube.android.data.local.PlaylistItemEntity
import com.puretube.android.data.local.SubscriptionEntity
import com.puretube.android.data.local.WatchHistoryEntity
import com.puretube.android.data.model.ChannelDetails
import com.puretube.android.data.model.ChannelSummary
import com.puretube.android.data.model.SponsorCategory
import com.puretube.android.data.model.VideoDetails
import com.puretube.android.data.model.VideoItem
import com.puretube.android.data.model.VideoQualityOption
import com.puretube.android.player.PlayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

data class HomeUiState(
    val videos: List<VideoItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

data class SearchUiState(
    val query: String = "",
    val suggestions: List<String> = emptyList(),
    val videos: List<VideoItem> = emptyList(),
    val channels: List<ChannelSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null
)

data class ChannelUiState(
    val isOpen: Boolean = false,
    val isLoading: Boolean = false,
    val details: ChannelDetails? = null,
    val error: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PureTubeApp
    private val youTubeRepository = app.youTubeRepository
    private val settingsRepository = app.settingsRepository
    private val dao = app.database.dao()
    val playerEngine = app.playerEngine

    val playerState: StateFlow<PlayerUiState> = playerEngine.state
    val settings: StateFlow<AppSettings> = settingsRepository.settings

    val history: StateFlow<List<WatchHistoryEntity>> = dao.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteVideoEntity>> = dao.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<SubscriptionEntity>> = dao.observeSubscriptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = dao.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _homeState = MutableStateFlow(HomeUiState(isLoading = true))
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _channelState = MutableStateFlow(ChannelUiState())
    val channelState: StateFlow<ChannelUiState> = _channelState.asStateFlow()

    private var searchNextPage: Page? = null
    private var suggestionJob: Job? = null

    init {
        loadTrending()
    }

    fun loadTrending() {
        viewModelScope.launch {
            _homeState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                youTubeRepository.getTrendingVideos()
            }.onSuccess { list ->
                _homeState.value = HomeUiState(videos = list, isLoading = false, error = null)
            }.onFailure { throwable ->
                _homeState.update {
                    it.copy(
                        isLoading = false,
                        error = throwable.message ?: "Không thể tải danh sách thịnh hành. Hãy kiểm tra kết nối mạng."
                    )
                }
            }
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchState.update { it.copy(query = newQuery) }
        suggestionJob?.cancel()
        if (newQuery.isBlank()) {
            _searchState.update { it.copy(suggestions = emptyList()) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(250L)
            val list = youTubeRepository.getSearchSuggestions(newQuery)
            _searchState.update { it.copy(suggestions = list.take(8)) }
        }
    }

    fun submitSearch(queryOverride: String? = null) {
        val q = (queryOverride ?: _searchState.value.query).trim()
        if (q.isEmpty()) return
        suggestionJob?.cancel()
        settingsRepository.addRecentSearch(q)
        searchNextPage = null

        _searchState.update {
            it.copy(
                query = q,
                suggestions = emptyList(),
                isLoading = true,
                hasSearched = true,
                error = null
            )
        }

        viewModelScope.launch {
            runCatching {
                youTubeRepository.search(q, null)
            }.onSuccess { result ->
                searchNextPage = result.nextPage
                _searchState.update {
                    it.copy(
                        videos = result.videos,
                        channels = result.channels,
                        isLoading = false,
                        hasMore = result.nextPage != null
                    )
                }
            }.onFailure { throwable ->
                _searchState.update {
                    it.copy(
                        isLoading = false,
                        error = throwable.message ?: "Tìm kiếm thất bại"
                    )
                }
            }
        }
    }

    fun loadMoreSearchResults() {
        val page = searchNextPage ?: return
        val q = _searchState.value.query.trim()
        if (q.isEmpty() || _searchState.value.isLoadingMore) return

        _searchState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            runCatching {
                youTubeRepository.search(q, page)
            }.onSuccess { result ->
                searchNextPage = result.nextPage
                _searchState.update {
                    it.copy(
                        videos = (it.videos + result.videos).distinctBy { v -> v.id },
                        channels = (it.channels + result.channels).distinctBy { c -> c.url },
                        isLoadingMore = false,
                        hasMore = result.nextPage != null
                    )
                }
            }.onFailure {
                _searchState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    fun removeRecentSearch(query: String) {
        settingsRepository.removeRecentSearch(query)
    }

    fun clearSearchInput() {
        suggestionJob?.cancel()
        searchNextPage = null
        _searchState.value = SearchUiState()
    }

    fun openChannel(channelUrl: String) {
        if (channelUrl.isBlank()) return
        playerEngine.minimizePlayer()
        _channelState.value = ChannelUiState(isOpen = true, isLoading = true)
        viewModelScope.launch {
            runCatching {
                youTubeRepository.getChannelDetails(channelUrl)
            }.onSuccess { details ->
                _channelState.value = ChannelUiState(isOpen = true, isLoading = false, details = details)
            }.onFailure { throwable ->
                _channelState.value = ChannelUiState(
                    isOpen = true,
                    isLoading = false,
                    error = throwable.message ?: "Không thể tải thông tin kênh"
                )
            }
        }
    }

    fun closeChannel() {
        _channelState.value = ChannelUiState(isOpen = false)
    }

    // Player actions
    fun playVideo(url: String, queue: List<VideoItem>? = null) {
        playerEngine.playVideo(url, expandPlayer = true, queue = queue)
    }

    fun selectQuality(option: VideoQualityOption) = playerEngine.selectQuality(option)
    fun toggleAudioOnly() = playerEngine.toggleAudioOnlyMode()
    fun togglePlayPause() = playerEngine.togglePlayPause()
    fun seekTo(ms: Long) = playerEngine.seekTo(ms)
    fun seekBy(deltaMs: Long) = playerEngine.seekBy(deltaMs)
    fun setPlaybackSpeed(speed: Float) = playerEngine.setPlaybackSpeed(speed)
    fun undoSponsorSkip() = playerEngine.undoLastSponsorSkip()
    fun expandPlayer() = playerEngine.expandPlayer()
    fun minimizePlayer() = playerEngine.minimizePlayer()
    fun closePlayer() = playerEngine.closePlayer()

    // Local Library actions
    fun observeIsFavorite(videoId: String): Flow<Boolean> = dao.observeIsFavorite(videoId)
    fun observeIsSubscribed(channelUrl: String): Flow<Boolean> = dao.observeIsSubscribed(channelUrl)
    fun observePlaylistItems(playlistId: Long): Flow<List<PlaylistItemEntity>> =
        dao.observePlaylistItems(playlistId)
    fun observePlaylistCount(playlistId: Long): Flow<Int> = dao.observePlaylistCount(playlistId)

    fun toggleFavorite(video: VideoDetails, currentlyFavorite: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (currentlyFavorite) {
                dao.removeFavorite(video.id)
            } else {
                dao.addFavorite(
                    FavoriteVideoEntity(
                        videoId = video.id,
                        url = video.url,
                        title = video.title,
                        channelName = video.channelName,
                        channelUrl = video.channelUrl,
                        thumbnailUrl = video.thumbnailUrl,
                        durationSeconds = video.durationSeconds,
                        addedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun removeFavorite(videoId: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.removeFavorite(videoId) }
    }

    fun toggleSubscription(
        channelUrl: String,
        channelName: String,
        avatarUrl: String,
        subscriberCount: Long,
        currentlySubscribed: Boolean
    ) {
        if (channelUrl.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            if (currentlySubscribed) {
                dao.unsubscribe(channelUrl)
            } else {
                dao.subscribe(
                    SubscriptionEntity(
                        channelUrl = channelUrl,
                        channelName = channelName,
                        avatarUrl = avatarUrl,
                        subscriberCount = subscriberCount,
                        subscribedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun deleteHistoryItem(videoId: String) {
        viewModelScope.launch(Dispatchers.IO) { dao.deleteHistoryItem(videoId) }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) { dao.clearHistory() }
    }

    fun createPlaylist(name: String, initialVideo: VideoDetails? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val id = dao.createPlaylist(PlaylistEntity(name = trimmed, createdAt = System.currentTimeMillis()))
            if (initialVideo != null) {
                dao.addToPlaylist(
                    PlaylistItemEntity(
                        playlistId = id,
                        videoId = initialVideo.id,
                        url = initialVideo.url,
                        title = initialVideo.title,
                        channelName = initialVideo.channelName,
                        channelUrl = initialVideo.channelUrl,
                        thumbnailUrl = initialVideo.thumbnailUrl,
                        durationSeconds = initialVideo.durationSeconds,
                        addedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch(Dispatchers.IO) { dao.deletePlaylist(playlistId) }
    }

    fun addVideoToPlaylist(playlistId: Long, video: VideoDetails) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.addToPlaylist(
                PlaylistItemEntity(
                    playlistId = playlistId,
                    videoId = video.id,
                    url = video.url,
                    title = video.title,
                    channelName = video.channelName,
                    channelUrl = video.channelUrl,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    addedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun removeVideoFromPlaylist(playlistId: Long, videoId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.removeFromPlaylist(playlistId, videoId)
        }
    }

    // Settings actions
    fun setPreferredQuality(height: Int) = settingsRepository.setPreferredQuality(height)
    fun setBackgroundPlayback(enabled: Boolean) = settingsRepository.setBackgroundPlayback(enabled)
    fun setAutoPip(enabled: Boolean) = settingsRepository.setAutoPip(enabled)

    fun setSponsorBlockEnabled(enabled: Boolean) {
        settingsRepository.setSponsorBlockEnabled(enabled)
        playerEngine.refreshSponsorSegmentsForSettings()
    }

    fun toggleSponsorCategory(category: SponsorCategory) {
        settingsRepository.toggleSponsorCategory(category)
        playerEngine.refreshSponsorSegmentsForSettings()
    }

    fun setRegionCode(regionCode: String) {
        settingsRepository.setRegionCode(regionCode)
        youTubeRepository.updateRegion(regionCode)
        loadTrending()
    }
}
