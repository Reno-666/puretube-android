package com.puretube.android.data.youtube

import com.puretube.android.data.model.ChannelDetails
import com.puretube.android.data.model.ChannelSummary
import com.puretube.android.data.model.SearchPageResult
import com.puretube.android.data.model.VideoDetails
import com.puretube.android.data.model.VideoItem
import com.puretube.android.data.model.VideoQualityOption
import com.puretube.android.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream

class YouTubeRepository(
    val downloader: PureTubeDownloader = PureTubeDownloader()
) {
    @Volatile
    private var initialized = false

    fun initialize(regionCode: String = "VN") {
        val localization = localizationForRegion(regionCode)
        val country = ContentCountry(regionCode)
        if (!initialized) {
            NewPipe.init(downloader, localization, country)
            initialized = true
        } else {
            NewPipe.setupLocalization(localization, country)
        }
    }

    fun updateRegion(regionCode: String) {
        initialize(regionCode)
    }

    suspend fun getTrendingVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        ensureInitialized()
        val youtube = ServiceList.YouTube
        val kioskExtractor = youtube.kioskList.defaultKioskExtractor
        kioskExtractor.fetchPage()
        val kioskInfo = KioskInfo.getInfo(kioskExtractor)
        kioskInfo.relatedItems
            .filterIsInstance<StreamInfoItem>()
            .map { it.toVideoItem() }
    }

    suspend fun getSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        ensureInitialized()
        runCatching {
            ServiceList.YouTube.suggestionExtractor.suggestionList(query)
        }.getOrDefault(emptyList())
    }

    suspend fun search(query: String, nextPage: Page? = null): SearchPageResult =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val youtube = ServiceList.YouTube
            val queryHandler = youtube.searchQHFactory.fromQuery(query)
            if (nextPage == null) {
                val info = SearchInfo.getInfo(youtube, queryHandler)
                val videos = info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .map { it.toVideoItem() }
                val channels = info.relatedItems
                    .filterIsInstance<ChannelInfoItem>()
                    .map { it.toChannelSummary() }
                SearchPageResult(
                    videos = videos,
                    channels = channels,
                    nextPage = if (info.hasNextPage()) info.nextPage else null
                )
            } else {
                val page = SearchInfo.getMoreItems(youtube, queryHandler, nextPage)
                val videos = page.items
                    .filterIsInstance<StreamInfoItem>()
                    .map { it.toVideoItem() }
                val channels = page.items
                    .filterIsInstance<ChannelInfoItem>()
                    .map { it.toChannelSummary() }
                SearchPageResult(
                    videos = videos,
                    channels = channels,
                    nextPage = if (page.hasNextPage()) page.nextPage else null
                )
            }
        }

    suspend fun getVideoDetails(videoUrl: String): VideoDetails = withContext(Dispatchers.IO) {
        ensureInitialized()
        val normalizedUrl = if (videoUrl.startsWith("http")) {
            videoUrl
        } else {
            Formatters.buildWatchUrl(videoUrl)
        }
        val info = StreamInfo.getInfo(ServiceList.YouTube, normalizedUrl)
        val isLive = info.streamType == StreamType.LIVE_STREAM ||
            info.streamType == StreamType.AUDIO_LIVE_STREAM

        val bestAudio = selectBestAudioStream(info.audioStreams)
        val audioUrl = bestAudio?.takeIf { it.isUrl }?.content

        val qualityOptions = buildQualityOptions(
            videoOnlyStreams = info.videoOnlyStreams.orEmpty(),
            muxedStreams = info.videoStreams.orEmpty(),
            bestAudioUrl = audioUrl
        )

        val audioOnlyOption = audioUrl?.let { url ->
            VideoQualityOption(
                id = "audio_only",
                label = "Chỉ âm thanh (${bestAudio.averageBitrate.takeIf { it > 0 } ?: 128} kbps)",
                height = 0,
                fps = 0,
                videoUrl = null,
                audioUrl = url,
                isMuxed = false,
                isAudioOnly = true,
                bitrate = bestAudio.averageBitrate
            )
        }

        val related = info.relatedItems
            .orEmpty()
            .filterIsInstance<StreamInfoItem>()
            .map { it.toVideoItem() }

        val videoId = Formatters.extractVideoId(info.url) ?: info.id

        VideoDetails(
            id = videoId,
            url = info.url,
            title = info.name.orEmpty(),
            description = info.description?.content.orEmpty(),
            channelName = info.uploaderName.orEmpty(),
            channelUrl = info.uploaderUrl.orEmpty(),
            channelAvatarUrl = bestImageUrl(info.uploaderAvatars),
            subscriberCount = info.uploaderSubscriberCount,
            isVerified = info.isUploaderVerified,
            thumbnailUrl = bestImageUrl(info.thumbnails),
            durationSeconds = info.duration,
            viewCount = info.viewCount,
            likeCount = info.likeCount,
            uploadDate = info.textualUploadDate.orEmpty(),
            isLive = isLive,
            hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() },
            qualityOptions = qualityOptions,
            audioOnlyOption = audioOnlyOption,
            relatedVideos = related
        )
    }

    suspend fun getChannelDetails(channelUrl: String): ChannelDetails = withContext(Dispatchers.IO) {
        ensureInitialized()
        val youtube = ServiceList.YouTube
        val channelInfo = ChannelInfo.getInfo(youtube, channelUrl)
        val videos = mutableListOf<VideoItem>()

        val firstTab = channelInfo.tabs.firstOrNull()
        if (firstTab != null) {
            runCatching {
                val tabInfo = ChannelTabInfo.getInfo(youtube, firstTab)
                tabInfo.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .mapTo(videos) { it.toVideoItem() }
            }
        }

        ChannelDetails(
            url = channelInfo.url,
            name = channelInfo.name.orEmpty(),
            description = channelInfo.description.orEmpty(),
            avatarUrl = bestImageUrl(channelInfo.avatars),
            bannerUrl = bestImageUrl(channelInfo.banners),
            subscriberCount = channelInfo.subscriberCount,
            isVerified = channelInfo.isVerified,
            videos = videos
        )
    }

    private fun ensureInitialized() {
        if (!initialized) {
            initialize("VN")
        }
    }

    private fun localizationForRegion(regionCode: String): Localization {
        return when (regionCode.uppercase()) {
            "VN" -> Localization("vi", "VN")
            "US" -> Localization("en", "US")
            "GB" -> Localization("en", "GB")
            "JP" -> Localization("ja", "JP")
            "KR" -> Localization("ko", "KR")
            else -> Localization("en", regionCode.uppercase())
        }
    }

    private fun selectBestAudioStream(streams: List<AudioStream>?): AudioStream? {
        if (streams.isNullOrEmpty()) return null
        val urlStreams = streams.filter { it.isUrl && !it.content.isNullOrBlank() }
        if (urlStreams.isEmpty()) return null

        // Prefer M4A (AAC) for universal Android hardware decoding, then WebM/Opus, highest bitrate
        return urlStreams.sortedWith(
            compareByDescending<AudioStream> { it.format == MediaFormat.M4A }
                .thenByDescending { it.format == MediaFormat.WEBMA_OPUS || it.format == MediaFormat.WEBMA }
                .thenByDescending { it.averageBitrate }
        ).firstOrNull()
    }

    private fun buildQualityOptions(
        videoOnlyStreams: List<VideoStream>,
        muxedStreams: List<VideoStream>,
        bestAudioUrl: String?
    ): List<VideoQualityOption> {
        val candidates = mutableListOf<VideoQualityOption>()

        // Video-only streams paired with best audio enable 480p, 720p60, 1080p, 1440p, 4K
        if (!bestAudioUrl.isNullOrBlank()) {
            videoOnlyStreams
                .filter { it.isUrl && !it.content.isNullOrBlank() }
                .filter { it.format == MediaFormat.MPEG_4 || it.format == MediaFormat.WEBM }
                .sortedWith(
                    compareByDescending<VideoStream> { resolveHeight(it) }
                        .thenByDescending { it.fps }
                        .thenByDescending { it.format == MediaFormat.MPEG_4 }
                        .thenByDescending { it.bitrate }
                )
                .forEach { stream ->
                    val height = resolveHeight(stream)
                    if (height > 0) {
                        val fps = stream.fps.takeIf { it > 0 } ?: 30
                        val fpsSuffix = if (fps >= 50) "${fps}" else ""
                        val label = "${height}p$fpsSuffix"
                        candidates.add(
                            VideoQualityOption(
                                id = "dash_${height}_${fps}_${stream.itag}",
                                label = label,
                                height = height,
                                fps = fps,
                                videoUrl = stream.content,
                                audioUrl = bestAudioUrl,
                                isMuxed = false,
                                bitrate = stream.bitrate
                            )
                        )
                    }
                }
        }

        // Muxed progressive streams (usually 360p or 720p) as fallback or primary when audio-only unavailable
        muxedStreams
            .filter { it.isUrl && !it.content.isNullOrBlank() }
            .sortedWith(
                compareByDescending<VideoStream> { resolveHeight(it) }
                    .thenByDescending { it.bitrate }
            )
            .forEach { stream ->
                val height = resolveHeight(stream)
                if (height > 0) {
                    val fps = stream.fps.takeIf { it > 0 } ?: 30
                    val label = "${height}p"
                    candidates.add(
                        VideoQualityOption(
                            id = "muxed_${height}_${stream.itag}",
                            label = label,
                            height = height,
                            fps = fps,
                            videoUrl = stream.content,
                            audioUrl = null,
                            isMuxed = true,
                            bitrate = stream.bitrate
                        )
                    )
                }
            }

        // Deduplicate by display label (e.g. keep best 1080p60, 1080p, 720p, 480p, 360p)
        val seenLabels = LinkedHashMap<String, VideoQualityOption>()
        for (option in candidates) {
            if (!seenLabels.containsKey(option.label)) {
                seenLabels[option.label] = option
            }
        }

        return seenLabels.values
            .sortedWith(compareByDescending<VideoQualityOption> { it.height }.thenByDescending { it.fps })
    }

    private fun resolveHeight(stream: VideoStream): Int {
        if (stream.height > 0) return stream.height
        return Formatters.parseResolutionHeight(stream.resolution)
    }

    private fun StreamInfoItem.toVideoItem(): VideoItem {
        val videoId = Formatters.extractVideoId(url) ?: url.hashCode().toString()
        val isLive = streamType == StreamType.LIVE_STREAM || streamType == StreamType.AUDIO_LIVE_STREAM
        return VideoItem(
            id = videoId,
            url = url,
            title = name,
            channelName = uploaderName.orEmpty(),
            channelUrl = uploaderUrl.orEmpty(),
            channelAvatarUrl = bestImageUrl(uploaderAvatars),
            thumbnailUrl = bestImageUrl(thumbnails),
            durationSeconds = if (isLive) -1L else duration,
            viewCount = viewCount,
            uploadDate = textualUploadDate.orEmpty(),
            isLive = isLive,
            isShort = isShortFormContent
        )
    }

    private fun ChannelInfoItem.toChannelSummary(): ChannelSummary = ChannelSummary(
        url = url,
        name = name,
        avatarUrl = bestImageUrl(thumbnails),
        subscriberCount = subscriberCount,
        isVerified = isVerified
    )

    private fun bestImageUrl(images: List<Image>?): String {
        if (images.isNullOrEmpty()) return ""
        return images.maxByOrNull { it.width.coerceAtLeast(it.height) }?.url
            ?: images.last().url
    }
}
