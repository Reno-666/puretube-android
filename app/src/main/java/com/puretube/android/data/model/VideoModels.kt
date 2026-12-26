package com.puretube.android.data.model

import org.schabi.newpipe.extractor.Page

data class VideoItem(
    val id: String,
    val url: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val channelAvatarUrl: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val uploadDate: String,
    val isLive: Boolean = false,
    val isShort: Boolean = false
)

data class ChannelSummary(
    val url: String,
    val name: String,
    val avatarUrl: String,
    val subscriberCount: Long,
    val isVerified: Boolean
)

data class VideoQualityOption(
    val id: String,
    val label: String,
    val height: Int,
    val fps: Int,
    val videoUrl: String?,
    val audioUrl: String?,
    val isMuxed: Boolean,
    val isAudioOnly: Boolean = false,
    val bitrate: Int = 0
)

data class VideoDetails(
    val id: String,
    val url: String,
    val title: String,
    val description: String,
    val channelName: String,
    val channelUrl: String,
    val channelAvatarUrl: String,
    val subscriberCount: Long,
    val isVerified: Boolean,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long,
    val likeCount: Long,
    val uploadDate: String,
    val isLive: Boolean,
    val hlsUrl: String?,
    val qualityOptions: List<VideoQualityOption>,
    val audioOnlyOption: VideoQualityOption?,
    val relatedVideos: List<VideoItem>
)

data class SearchPageResult(
    val videos: List<VideoItem>,
    val channels: List<ChannelSummary>,
    val nextPage: Page?
)

data class ChannelDetails(
    val url: String,
    val name: String,
    val description: String,
    val avatarUrl: String,
    val bannerUrl: String,
    val subscriberCount: Long,
    val isVerified: Boolean,
    val videos: List<VideoItem>
)

enum class SponsorCategory(val apiKey: String, val labelVi: String, val colorHex: Long) {
    SPONSOR("sponsor", "Tài trợ", 0xFF00D400),
    SELF_PROMO("selfpromo", "Tự quảng bá", 0xFFFFFF00),
    INTRO("intro", "Mở đầu / Intro", 0xFF00FFFF),
    OUTRO("outro", "Kết thúc / Outro", 0xFF0202ED),
    INTERACTION("interaction", "Kêu gọi Like/Sub", 0xFFCC00FF);

    companion object {
        fun fromApiKey(key: String): SponsorCategory? =
            entries.firstOrNull { it.apiKey.equals(key, ignoreCase = true) }
    }
}

data class SponsorSegment(
    val uuid: String,
    val startMs: Long,
    val endMs: Long,
    val category: SponsorCategory
)
