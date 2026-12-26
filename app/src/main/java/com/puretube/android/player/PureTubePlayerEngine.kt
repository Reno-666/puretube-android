package com.puretube.android.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.puretube.android.data.local.PureTubeDao
import com.puretube.android.data.local.SettingsRepository
import com.puretube.android.data.local.WatchHistoryEntity
import com.puretube.android.data.model.SponsorSegment
import com.puretube.android.data.model.VideoDetails
import com.puretube.android.data.model.VideoItem
import com.puretube.android.data.model.VideoQualityOption
import com.puretube.android.data.sponsorblock.SponsorBlockClient
import com.puretube.android.data.youtube.PureTubeDownloader
import com.puretube.android.data.youtube.YouTubeRepository
import com.puretube.android.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SkippedSponsorNotice(
    val segment: SponsorSegment,
    val previousPositionMs: Long
)

data class PlayerUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val currentVideo: VideoDetails? = null,
    val selectedQuality: VideoQualityOption? = null,
    val isAudioOnly: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val sponsorSegments: List<SponsorSegment> = emptyList(),
    val lastSkippedNotice: SkippedSponsorNotice? = null,
    val queue: List<VideoItem> = emptyList(),
    val isPlayerVisible: Boolean = false,
    val isExpanded: Boolean = false
)

@OptIn(UnstableApi::class)
class PureTubePlayerEngine(
    private val context: Context,
    private val youTubeRepository: YouTubeRepository,
    private val sponsorBlockClient: SponsorBlockClient,
    private val settingsRepository: SettingsRepository,
    private val dao: PureTubeDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val dataSourceFactory = OkHttpDataSource.Factory(youTubeRepository.downloader.okHttpClient)
        .setUserAgent(PureTubeDownloader.USER_AGENT)

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val skippedSegmentUuids = mutableSetOf<String>()
    private var loadJob: Job? = null
    private var sponsorNoticeDismissJob: Job? = null
    private var lastSavedHistoryMs = 0L

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                val duration = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                    ?: _state.value.durationMs
                _state.update {
                    it.copy(
                        isBuffering = buffering,
                        durationMs = duration
                    )
                }
                if (playbackState == Player.STATE_ENDED) {
                    playNextInQueueOrRelated()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        isBuffering = false,
                        errorMessage = "Không thể phát luồng video (${error.errorCodeName}). Thử đổi chất lượng khác."
                    )
                }
            }
        })

        startPositionTicker()
    }

    fun playVideo(videoUrl: String, expandPlayer: Boolean = true, queue: List<VideoItem>? = null) {
        loadJob?.cancel()
        skippedSegmentUuids.clear()
        lastSavedHistoryMs = 0L

        _state.update { current ->
            current.copy(
                isLoading = true,
                errorMessage = null,
                isPlayerVisible = true,
                isExpanded = expandPlayer,
                sponsorSegments = emptyList(),
                lastSkippedNotice = null,
                queue = queue ?: current.queue
            )
        }

        loadJob = scope.launch {
            runCatching {
                youTubeRepository.getVideoDetails(videoUrl)
            }.onSuccess { details ->
                val settings = settingsRepository.settings.value
                val resumePositionMs = runCatching {
                    val history = dao.getHistoryItem(details.id)
                    val savedPos = history?.watchedPositionMs ?: 0L
                    val totalMs = details.durationSeconds * 1000L
                    if (!details.isLive && savedPos in 5_000L..(totalMs - 15_000L).coerceAtLeast(5_000L)) {
                        savedPos
                    } else {
                        0L
                    }
                }.getOrDefault(0L)

                val chosenQuality = selectInitialQuality(details, settings.preferredQualityHeight)
                val isAudioMode = _state.value.isAudioOnly && details.audioOnlyOption != null

                _state.update {
                    it.copy(
                        isLoading = false,
                        currentVideo = details,
                        selectedQuality = if (isAudioMode) details.audioOnlyOption else chosenQuality,
                        durationMs = if (details.durationSeconds > 0) details.durationSeconds * 1000L else 0L,
                        currentPositionMs = resumePositionMs
                    )
                }

                startPlayback(
                    details = details,
                    quality = if (isAudioMode) details.audioOnlyOption else chosenQuality,
                    startPositionMs = resumePositionMs,
                    playImmediately = true
                )

                // Record in local watch history
                launch(Dispatchers.IO) {
                    dao.upsertHistory(
                        WatchHistoryEntity(
                            videoId = details.id,
                            url = details.url,
                            title = details.title,
                            channelName = details.channelName,
                            channelUrl = details.channelUrl,
                            thumbnailUrl = details.thumbnailUrl,
                            durationSeconds = details.durationSeconds,
                            watchedPositionMs = resumePositionMs,
                            watchedAt = System.currentTimeMillis()
                        )
                    )
                }

                // Fetch SponsorBlock segments asynchronously
                if (settings.sponsorBlockEnabled && !details.isLive) {
                    launch {
                        val segments = sponsorBlockClient.getSkipSegments(
                            videoId = details.id,
                            categories = settings.enabledSponsorCategories
                        )
                        if (_state.value.currentVideo?.id == details.id) {
                            _state.update { it.copy(sponsorSegments = segments) }
                        }
                    }
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Không thể tải video từ YouTube"
                    )
                }
            }
        }
    }

    fun selectQuality(option: VideoQualityOption) {
        val details = _state.value.currentVideo ?: return
        val currentPos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val wasPlaying = exoPlayer.playWhenReady

        _state.update {
            it.copy(
                selectedQuality = option,
                isAudioOnly = option.isAudioOnly,
                errorMessage = null
            )
        }

        startPlayback(
            details = details,
            quality = option,
            startPositionMs = currentPos,
            playImmediately = wasPlaying
        )
    }

    fun toggleAudioOnlyMode() {
        val details = _state.value.currentVideo ?: return
        if (_state.value.isAudioOnly) {
            val preferred = settingsRepository.settings.value.preferredQualityHeight
            val videoQuality = selectInitialQuality(details, preferred) ?: return
            selectQuality(videoQuality)
        } else {
            val audioOption = details.audioOnlyOption ?: return
            selectQuality(audioOption)
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            ensurePlaybackServiceStarted()
            exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(clamped)
        _state.update { it.copy(currentPositionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(exoPlayer.currentPosition + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.5f)
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun undoLastSponsorSkip() {
        val notice = _state.value.lastSkippedNotice ?: return
        seekTo(notice.previousPositionMs)
        _state.update { it.copy(lastSkippedNotice = null) }
    }

    fun expandPlayer() {
        _state.update { it.copy(isExpanded = true) }
    }

    fun minimizePlayer() {
        _state.update { it.copy(isExpanded = false) }
    }

    fun closePlayer() {
        saveCurrentWatchPosition()
        loadJob?.cancel()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _state.update {
            PlayerUiState(playbackSpeed = it.playbackSpeed)
        }
    }

    fun playNextInQueueOrRelated() {
        val currentState = _state.value
        val currentId = currentState.currentVideo?.id
        val queue = currentState.queue
        if (queue.isNotEmpty() && currentId != null) {
            val idx = queue.indexOfFirst { it.id == currentId }
            if (idx >= 0 && idx + 1 < queue.size) {
                playVideo(queue[idx + 1].url, expandPlayer = currentState.isExpanded, queue = queue)
                return
            }
        }
        val nextRelated = currentState.currentVideo?.relatedVideos?.firstOrNull()
        if (nextRelated != null) {
            playVideo(nextRelated.url, expandPlayer = currentState.isExpanded)
        }
    }

    fun onAppMovedToBackground(isEnteringPip: Boolean) {
        saveCurrentWatchPosition()
        val allowBackground = settingsRepository.settings.value.backgroundPlaybackEnabled
        if (!isEnteringPip && !allowBackground && exoPlayer.isPlaying) {
            exoPlayer.pause()
        }
    }

    fun refreshSponsorSegmentsForSettings() {
        val currentVideo = _state.value.currentVideo ?: return
        val settings = settingsRepository.settings.value
        if (!settings.sponsorBlockEnabled) {
            _state.update { it.copy(sponsorSegments = emptyList()) }
            return
        }
        scope.launch {
            val segments = sponsorBlockClient.getSkipSegments(
                videoId = currentVideo.id,
                categories = settings.enabledSponsorCategories
            )
            if (_state.value.currentVideo?.id == currentVideo.id) {
                _state.update { it.copy(sponsorSegments = segments) }
            }
        }
    }

    private fun startPlayback(
        details: VideoDetails,
        quality: VideoQualityOption?,
        startPositionMs: Long,
        playImmediately: Boolean
    ) {
        val metadata = MediaMetadata.Builder()
            .setTitle(details.title)
            .setArtist(details.channelName)
            .setArtworkUri(details.thumbnailUrl.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
            .build()

        val mediaSource: MediaSource? = when {
            details.isLive && !details.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setUri(details.hlsUrl)
                    .setMediaMetadata(metadata)
                    .build()
                HlsMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }

            quality != null && quality.isAudioOnly && !quality.audioUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setUri(quality.audioUrl)
                    .setMediaMetadata(metadata)
                    .build()
                ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }

            quality != null && !quality.isMuxed && !quality.videoUrl.isNullOrBlank() && !quality.audioUrl.isNullOrBlank() -> {
                val videoItem = MediaItem.Builder()
                    .setUri(quality.videoUrl)
                    .setMediaMetadata(metadata)
                    .build()
                val audioItem = MediaItem.Builder()
                    .setUri(quality.audioUrl)
                    .build()
                val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(videoItem)
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(audioItem)
                MergingMediaSource(true, videoSource, audioSource)
            }

            quality != null && !quality.videoUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setUri(quality.videoUrl)
                    .setMediaMetadata(metadata)
                    .build()
                ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }

            !details.hlsUrl.isNullOrBlank() -> {
                val item = MediaItem.Builder()
                    .setUri(details.hlsUrl)
                    .setMediaMetadata(metadata)
                    .build()
                HlsMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }

            else -> null
        }

        if (mediaSource == null) {
            _state.update {
                it.copy(errorMessage = "Không tìm thấy nguồn phát tương thích cho video này.")
            }
            return
        }

        ensurePlaybackServiceStarted()
        exoPlayer.setMediaSource(mediaSource, startPositionMs)
        exoPlayer.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = playImmediately
    }

    private fun ensurePlaybackServiceStarted() {
        runCatching {
            val intent = Intent(context, PlaybackService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun selectInitialQuality(details: VideoDetails, preferredHeight: Int): VideoQualityOption? {
        if (details.qualityOptions.isEmpty()) return details.audioOnlyOption
        val heights = details.qualityOptions.map { it.height }
        val index = Formatters.selectBestQualityIndex(heights, preferredHeight)
        return details.qualityOptions.getOrNull(index) ?: details.qualityOptions.first()
    }

    private fun startPositionTicker() {
        scope.launch {
            while (isActive) {
                val current = _state.value
                if (current.isPlayerVisible && current.currentVideo != null) {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val buffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                    val duration = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                        ?: current.durationMs

                    _state.update {
                        it.copy(
                            currentPositionMs = pos,
                            bufferedPositionMs = buffered,
                            durationMs = duration
                        )
                    }

                    // Check SponsorBlock segments
                    val settings = settingsRepository.settings.value
                    if (settings.sponsorBlockEnabled && exoPlayer.isPlaying && current.sponsorSegments.isNotEmpty()) {
                        val hit = SponsorBlockClient.findActiveSegment(
                            positionMs = pos,
                            segments = current.sponsorSegments,
                            enabledCategories = settings.enabledSponsorCategories,
                            alreadySkippedUuids = skippedSegmentUuids
                        )
                        if (hit != null) {
                            skippedSegmentUuids.add(hit.uuid)
                            exoPlayer.seekTo(hit.endMs)
                            showSponsorSkipNotice(hit, pos)
                        }
                    }

                    // Periodically save resume position every 10 seconds
                    if (exoPlayer.isPlaying && kotlin.math.abs(pos - lastSavedHistoryMs) >= 10_000L) {
                        lastSavedHistoryMs = pos
                        saveCurrentWatchPosition()
                    }
                }
                delay(500L)
            }
        }
    }

    private fun showSponsorSkipNotice(segment: SponsorSegment, previousPositionMs: Long) {
        sponsorNoticeDismissJob?.cancel()
        _state.update {
            it.copy(lastSkippedNotice = SkippedSponsorNotice(segment, previousPositionMs))
        }
        sponsorNoticeDismissJob = scope.launch {
            delay(4_500L)
            _state.update { it.copy(lastSkippedNotice = null) }
        }
    }

    private fun saveCurrentWatchPosition() {
        val video = _state.value.currentVideo ?: return
        if (video.isLive) return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        scope.launch(Dispatchers.IO) {
            dao.updateWatchPosition(video.id, pos, System.currentTimeMillis())
        }
    }
}
