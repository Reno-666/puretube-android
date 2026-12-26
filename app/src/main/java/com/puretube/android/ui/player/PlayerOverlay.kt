package com.puretube.android.ui.player

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.puretube.android.data.local.PlaylistEntity
import com.puretube.android.data.model.SponsorSegment
import com.puretube.android.data.model.VideoDetails
import com.puretube.android.data.model.VideoQualityOption
import com.puretube.android.player.PlayerUiState
import com.puretube.android.ui.MainViewModel
import com.puretube.android.ui.components.CompactVideoRow
import com.puretube.android.ui.theme.PureAccent
import com.puretube.android.ui.theme.PureBackground
import com.puretube.android.ui.theme.PureSurface
import com.puretube.android.ui.theme.PureSurfaceVariant
import com.puretube.android.ui.theme.PureTextPrimary
import com.puretube.android.ui.theme.PureTextSecondary
import com.puretube.android.util.Formatters
import kotlinx.coroutines.delay

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = playerState.currentVideo
    val title = video?.title ?: if (playerState.isLoading) "Đang tải video..." else ""
    val subtitle = video?.channelName ?: if (playerState.isAudioOnly) "Đang phát nền" else ""
    val progress = if (playerState.durationMs > 0) {
        (playerState.currentPositionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        color = PureSurface,
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(PureSurfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .background(PureAccent)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PureSurfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (!video?.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = video?.thumbnailUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (playerState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PureAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = PureTextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (playerState.isAudioOnly) "$subtitle • Chỉ âm thanh" else subtitle,
                        color = PureTextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onTogglePlayPause) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Phát / Tạm dừng",
                        tint = PureTextPrimary
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Đóng trình phát",
                        tint = PureTextSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerScreen(
    viewModel: MainViewModel,
    playerState: PlayerUiState,
    exoPlayer: ExoPlayer,
    isInPipMode: Boolean,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onMinimize: () -> Unit,
    onOpenChannel: (String) -> Unit
) {
    val context = LocalContext.current
    val video = playerState.currentVideo
    val playlists by viewModel.playlists.collectAsState()

    val isFavorite by remember(video?.id) {
        if (video != null) viewModel.observeIsFavorite(video.id) else kotlinx.coroutines.flow.flowOf(false)
    }.collectAsState(initial = false)

    val isSubscribed by remember(video?.channelUrl) {
        if (!video?.channelUrl.isNullOrBlank()) {
            viewModel.observeIsSubscribed(video!!.channelUrl)
        } else {
            kotlinx.coroutines.flow.flowOf(false)
        }
    }.collectAsState(initial = false)

    var showQualitySheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var descriptionExpanded by remember { mutableStateOf(false) }

    val containerModifier = if (isFullscreen || isInPipMode) {
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    } else {
        Modifier
            .fillMaxSize()
            .background(PureBackground)
            .statusBarsPadding()
    }

    Column(modifier = containerModifier) {
        VideoSurfaceContainer(
            exoPlayer = exoPlayer,
            playerState = playerState,
            isInPipMode = isInPipMode,
            isFullscreen = isFullscreen,
            onMinimize = onMinimize,
            onTogglePlayPause = viewModel::togglePlayPause,
            onSeekTo = viewModel::seekTo,
            onSeekBy = viewModel::seekBy,
            onOpenQuality = { showQualitySheet = true },
            onOpenSpeed = { showSpeedSheet = true },
            onToggleFullscreen = onToggleFullscreen,
            onEnterPip = onEnterPip,
            onUndoSponsorSkip = viewModel::undoSponsorSkip,
            modifier = if (isFullscreen || isInPipMode) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            }
        )

        if (!isFullscreen && !isInPipMode) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (playerState.errorMessage != null) {
                    item {
                        Surface(
                            color = Color(0xFF3A141A),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = playerState.errorMessage,
                                    color = Color(0xFFFFB4BE),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (video != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(onClick = { viewModel.playVideo(video.url) }) {
                                        Text("Thử lại", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                if (video != null) {
                    item {
                        VideoDetailsHeader(
                            video = video,
                            playerState = playerState,
                            isFavorite = isFavorite,
                            isSubscribed = isSubscribed,
                            descriptionExpanded = descriptionExpanded,
                            onToggleDescription = { descriptionExpanded = !descriptionExpanded },
                            onChannelClick = {
                                if (video.channelUrl.isNotBlank()) onOpenChannel(video.channelUrl)
                            },
                            onToggleSubscribe = {
                                viewModel.toggleSubscription(
                                    channelUrl = video.channelUrl,
                                    channelName = video.channelName,
                                    avatarUrl = video.channelAvatarUrl,
                                    subscriberCount = video.subscriberCount,
                                    currentlySubscribed = isSubscribed
                                )
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(video, isFavorite) },
                            onOpenPlaylistSheet = { showPlaylistSheet = true },
                            onToggleAudioOnly = viewModel::toggleAudioOnly,
                            onEnterPip = onEnterPip,
                            onShare = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, video.title)
                                    putExtra(Intent.EXTRA_TEXT, video.url)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Chia sẻ video"))
                            }
                        )
                    }

                    if (video.relatedVideos.isNotEmpty()) {
                        item {
                            HorizontalDivider(color = PureSurfaceVariant)
                            Text(
                                text = "Video đề xuất",
                                color = PureTextPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }

                        items(video.relatedVideos, key = { it.id }) { related ->
                            CompactVideoRow(
                                title = related.title,
                                channelName = related.channelName,
                                thumbnailUrl = related.thumbnailUrl,
                                durationSeconds = related.durationSeconds,
                                subtitleExtra = Formatters.formatViews(related.viewCount),
                                isLive = related.isLive,
                                onClick = { viewModel.playVideo(related.url) }
                            )
                        }
                    }
                } else if (playerState.isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = PureAccent)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Đang trích xuất luồng không quảng cáo...",
                                    color = PureTextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQualitySheet && video != null) {
        ModalBottomSheet(
            onDismissRequest = { showQualitySheet = false },
            containerColor = PureSurface
        ) {
            QualityPickerSheetContent(
                options = buildList {
                    addAll(video.qualityOptions)
                    video.audioOnlyOption?.let { add(it) }
                },
                selected = playerState.selectedQuality,
                onSelect = {
                    viewModel.selectQuality(it)
                    showQualitySheet = false
                }
            )
        }
    }

    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            containerColor = PureSurface
        ) {
            SpeedPickerSheetContent(
                currentSpeed = playerState.playbackSpeed,
                onSelect = {
                    viewModel.setPlaybackSpeed(it)
                    showSpeedSheet = false
                }
            )
        }
    }

    if (showPlaylistSheet && video != null) {
        ModalBottomSheet(
            onDismissRequest = { showPlaylistSheet = false },
            containerColor = PureSurface
        ) {
            PlaylistPickerSheetContent(
                playlists = playlists,
                onSelectPlaylist = { playlist ->
                    viewModel.addVideoToPlaylist(playlist.id, video)
                    showPlaylistSheet = false
                },
                onCreateNewClick = {
                    showPlaylistSheet = false
                    showCreatePlaylistDialog = true
                }
            )
        }
    }

    if (showCreatePlaylistDialog && video != null) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = PureSurface,
            title = { Text("Tạo danh sách phát mới", color = PureTextPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Ví dụ: Nhạc chill, Học tập...") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            viewModel.createPlaylist(newName, initialVideo = video)
                            showCreatePlaylistDialog = false
                        }
                    }
                ) {
                    Text("Tạo & Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun VideoSurfaceContainer(
    exoPlayer: ExoPlayer,
    playerState: PlayerUiState,
    isInPipMode: Boolean,
    isFullscreen: Boolean,
    onMinimize: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onOpenQuality: () -> Unit,
    onOpenSpeed: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onEnterPip: () -> Unit,
    onUndoSponsorSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(controlsVisible, playerState.isPlaying) {
        if (controlsVisible && playerState.isPlaying) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(doubleTapHint) {
        if (doubleTapHint != null) {
            delay(750L)
            doubleTapHint = null
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        val isLeft = offset.x < size.width / 2f
                        if (isLeft) {
                            onSeekBy(-10_000L)
                            doubleTapHint = "-10 giây"
                        } else {
                            onSeekBy(10_000L)
                            doubleTapHint = "+10 giây"
                        }
                    }
                )
            }
    ) {
        if (playerState.isAudioOnly) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF14141A)),
                contentAlignment = Alignment.Center
            ) {
                if (!playerState.currentVideo?.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = playerState.currentVideo?.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.25f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = PureAccent,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Chế độ chỉ âm thanh",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Tắt màn hình vẫn tiếp tục phát",
                        color = PureTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        keepScreenOn = true
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (playerState.isLoading || playerState.isBuffering) {
            CircularProgressIndicator(
                color = PureAccent,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(42.dp)
            )
        }

        if (doubleTapHint != null && !isInPipMode) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 80.dp)
            ) {
                Text(
                    text = doubleTapHint.orEmpty(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // Custom overlay controls (hidden in PiP)
        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(8.dp)
            ) {
                // Top control bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = if (isFullscreen) onToggleFullscreen else onMinimize) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Thu nhỏ",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))

                    OverlayPill(
                        icon = Icons.Default.HighQuality,
                        text = playerState.selectedQuality?.label?.substringBefore(" ") ?: "Auto",
                        onClick = onOpenQuality
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    OverlayPill(
                        icon = Icons.Default.Speed,
                        text = "${playerState.playbackSpeed}x",
                        onClick = onOpenSpeed
                    )
                    IconButton(onClick = onEnterPip) {
                        Icon(
                            imageVector = Icons.Default.PictureInPictureAlt,
                            contentDescription = "Cửa sổ thu nhỏ PiP",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = onToggleFullscreen) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = "Toàn màn hình",
                            tint = Color.White
                        )
                    }
                }

                // Center playback controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSeekBy(-10_000L) }) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = "Lùi 10 giây",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Phát / Tạm dừng",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(onClick = { onSeekBy(10_000L) }) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "Tua 10 giây",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Bottom seekbar + SponsorBlock markers
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = Formatters.formatDurationMs(playerState.currentPositionMs),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (playerState.currentVideo?.isLive == true) {
                                "TRỰC TIẾP"
                            } else {
                                Formatters.formatDurationMs(playerState.durationMs)
                            },
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    SponsorBlockSeekBar(
                        positionMs = playerState.currentPositionMs,
                        durationMs = playerState.durationMs,
                        segments = playerState.sponsorSegments,
                        onSeekTo = onSeekTo
                    )
                }
            }
        }

        // SponsorBlock skip toast banner
        val skipNotice = playerState.lastSkippedNotice
        if (skipNotice != null && !isInPipMode) {
            Surface(
                color = Color(0xE6181822),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 52.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Đã bỏ qua ${skipNotice.segment.category.labelVi}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hoàn tác",
                        color = PureAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onUndoSponsorSkip)
                    )
                }
            }
        }
    }
}

@Composable
private fun SponsorBlockSeekBar(
    positionMs: Long,
    durationMs: Long,
    segments: List<SponsorSegment>,
    onSeekTo: (Long) -> Unit
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val currentFraction = if (dragging) {
        dragFraction
    } else if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        contentAlignment = Alignment.Center
    ) {
        if (segments.isNotEmpty() && durationMs > 0L) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .height(4.dp)
            ) {
                for (seg in segments) {
                    val startFrac = (seg.startMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    val endFrac = (seg.endMs.toFloat() / durationMs.toFloat()).coerceIn(startFrac, 1f)
                    val segWidth = ((endFrac - startFrac) * size.width).coerceAtLeast(3f)
                    drawRoundRect(
                        color = Color(seg.category.colorHex),
                        topLeft = Offset(startFrac * size.width, 0f),
                        size = Size(segWidth, size.height),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }
        }

        Slider(
            value = currentFraction,
            onValueChange = {
                dragging = true
                dragFraction = it
            },
            onValueChangeFinished = {
                dragging = false
                if (durationMs > 0L) {
                    onSeekTo((dragFraction * durationMs).toLong())
                }
            },
            colors = SliderDefaults.colors(
                thumbColor = PureAccent,
                activeTrackColor = PureAccent,
                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OverlayPill(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun VideoDetailsHeader(
    video: VideoDetails,
    playerState: PlayerUiState,
    isFavorite: Boolean,
    isSubscribed: Boolean,
    descriptionExpanded: Boolean,
    onToggleDescription: () -> Unit,
    onChannelClick: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenPlaylistSheet: () -> Unit,
    onToggleAudioOnly: () -> Unit,
    onEnterPip: () -> Unit,
    onShare: () -> Unit
) {
    Column(modifier = Modifier.padding(14.dp)) {
        Text(
            text = video.title,
            color = PureTextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        val meta = listOf(
            Formatters.formatViews(video.viewCount),
            video.uploadDate,
            if (playerState.sponsorSegments.isNotEmpty()) {
                "SponsorBlock: ${playerState.sponsorSegments.size} đoạn"
            } else {
                ""
            }
        ).filter { it.isNotBlank() }.joinToString(" • ")

        Text(
            text = meta,
            color = PureTextSecondary,
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Channel row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onChannelClick),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PureSurfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (video.channelAvatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = video.channelAvatarUrl,
                            contentDescription = video.channelName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = video.channelName.take(1).uppercase(),
                            color = PureTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = video.channelName,
                            color = PureTextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (video.isVerified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Đã xác minh",
                                tint = PureTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    val subs = Formatters.formatSubscribers(video.subscriberCount)
                    if (subs.isNotBlank()) {
                        Text(
                            text = subs,
                            color = PureTextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Button(
                onClick = onToggleSubscribe,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSubscribed) PureSurfaceVariant else PureAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isSubscribed) "Đã đăng ký" else "Đăng ký",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action chips row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActionChipButton(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = if (isFavorite) "Đã thích" else "Yêu thích",
                active = isFavorite,
                onClick = onToggleFavorite
            )
            ActionChipButton(
                icon = Icons.Default.PlaylistAdd,
                label = "Lưu Playlist",
                active = false,
                onClick = onOpenPlaylistSheet
            )
            ActionChipButton(
                icon = Icons.Default.Headphones,
                label = if (playerState.isAudioOnly) "Xem Video" else "Chỉ âm thanh",
                active = playerState.isAudioOnly,
                onClick = onToggleAudioOnly
            )
            ActionChipButton(
                icon = Icons.Default.PictureInPictureAlt,
                label = "PiP",
                active = false,
                onClick = onEnterPip
            )
            ActionChipButton(
                icon = Icons.Default.Share,
                label = "Chia sẻ",
                active = false,
                onClick = onShare
            )
        }

        if (video.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = PureSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleDescription)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = video.description.replace(Regex("<[^>]*>"), " ").trim(),
                        color = PureTextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = if (descriptionExpanded) 40 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (descriptionExpanded) "Thu gọn" else "Xem thêm mô tả",
                        color = PureTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionChipButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) PureAccent.copy(alpha = 0.22f) else PureSurfaceVariant,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) PureAccent else PureTextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = if (active) PureAccent else PureTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun QualityPickerSheetContent(
    options: List<VideoQualityOption>,
    selected: VideoQualityOption?,
    onSelect: (VideoQualityOption) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = "Chọn chất lượng video",
            color = PureTextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        options.forEach { option ->
            val isSelected = option.id == selected?.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(option) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = option.label,
                    color = if (isSelected) PureAccent else PureTextPrimary,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = PureAccent
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun SpeedPickerSheetContent(
    currentSpeed: Float,
    onSelect: (Float) -> Unit
) {
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = "Tốc độ phát",
            color = PureTextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        speeds.forEach { speed ->
            val isSelected = kotlin.math.abs(speed - currentSpeed) < 0.01f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(speed) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (speed == 1.0f) "1.0x (Bình thường)" else "${speed}x",
                    color = if (isSelected) PureAccent else PureTextPrimary,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = PureAccent
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun PlaylistPickerSheetContent(
    playlists: List<PlaylistEntity>,
    onSelectPlaylist: (PlaylistEntity) -> Unit,
    onCreateNewClick: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Lưu vào danh sách phát",
                color = PureTextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCreateNewClick) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tạo mới")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (playlists.isEmpty()) {
            Text(
                text = "Chưa có danh sách phát nào. Nhấn \"Tạo mới\" để lưu video này.",
                color = PureTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            playlists.forEach { playlist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectPlaylist(playlist) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.PlaylistAdd,
                        contentDescription = null,
                        tint = PureTextSecondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = playlist.name,
                        color = PureTextPrimary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}
