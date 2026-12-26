package com.puretube.android.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.puretube.android.data.local.FavoriteVideoEntity
import com.puretube.android.data.local.PlaylistEntity
import com.puretube.android.data.local.WatchHistoryEntity
import com.puretube.android.data.model.VideoItem
import com.puretube.android.ui.MainViewModel
import com.puretube.android.ui.components.CompactVideoRow
import com.puretube.android.ui.components.EmptyStateMessage
import com.puretube.android.ui.theme.PureAccent
import com.puretube.android.ui.theme.PureBackground
import com.puretube.android.ui.theme.PureSurface
import com.puretube.android.ui.theme.PureSurfaceVariant
import com.puretube.android.ui.theme.PureTextPrimary
import com.puretube.android.ui.theme.PureTextSecondary

@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    history: List<WatchHistoryEntity>,
    favorites: List<FavoriteVideoEntity>,
    playlists: List<PlaylistEntity>,
    onPlayUrl: (String, List<VideoItem>?) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val openedPlaylist = selectedPlaylist
    if (openedPlaylist != null) {
        PlaylistDetailView(
            viewModel = viewModel,
            playlist = openedPlaylist,
            onBack = { selectedPlaylist = null },
            onPlayQueue = { url, queue -> onPlayUrl(url, queue) }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Thư viện cá nhân",
                color = PureTextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (selectedTab == 0 && history.isNotEmpty()) {
                TextButton(onClick = viewModel::clearHistory) {
                    Text("Xóa lịch sử", color = PureAccent)
                }
            }
            if (selectedTab == 2) {
                TextButton(onClick = { showCreatePlaylistDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = PureAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tạo mới", color = PureAccent)
                }
            }
        }

        val tabs = listOf("Lịch sử", "Yêu thích", "Playlist")
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = PureBackground,
            contentColor = PureTextPrimary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = PureAccent
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            color = if (selectedTab == index) PureTextPrimary else PureTextSecondary,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (history.isEmpty()) {
                    EmptyStateMessage(
                        title = "Chưa có lịch sử xem",
                        subtitle = "Các video bạn xem sẽ được lưu cục bộ trên máy và tự động ghi nhớ vị trí phát."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(history, key = { it.videoId }) { item ->
                            val fraction = if (item.durationSeconds > 0) {
                                (item.watchedPositionMs.toFloat() / (item.durationSeconds * 1000f))
                            } else {
                                null
                            }
                            CompactVideoRow(
                                title = item.title,
                                channelName = item.channelName,
                                thumbnailUrl = item.thumbnailUrl,
                                durationSeconds = item.durationSeconds,
                                progressFraction = fraction,
                                onClick = { onPlayUrl(item.url, null) },
                                onRemoveClick = { viewModel.deleteHistoryItem(item.videoId) }
                            )
                        }
                    }
                }
            }

            1 -> {
                if (favorites.isEmpty()) {
                    EmptyStateMessage(
                        title = "Chưa có video yêu thích",
                        subtitle = "Nhấn nút Yêu thích trong trình phát để lưu video xem lại bất cứ lúc nào."
                    )
                } else {
                    val queue = remember(favorites) {
                        favorites.map {
                            VideoItem(
                                id = it.videoId,
                                url = it.url,
                                title = it.title,
                                channelName = it.channelName,
                                channelUrl = it.channelUrl,
                                channelAvatarUrl = "",
                                thumbnailUrl = it.thumbnailUrl,
                                durationSeconds = it.durationSeconds,
                                viewCount = -1,
                                uploadDate = ""
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        item {
                            Button(
                                onClick = { onPlayUrl(queue.first().url, queue) },
                                colors = ButtonDefaults.buttonColors(containerColor = PureAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Phát tất cả (${favorites.size})")
                            }
                        }
                        items(favorites, key = { it.videoId }) { fav ->
                            CompactVideoRow(
                                title = fav.title,
                                channelName = fav.channelName,
                                thumbnailUrl = fav.thumbnailUrl,
                                durationSeconds = fav.durationSeconds,
                                onClick = { onPlayUrl(fav.url, queue) },
                                onRemoveClick = { viewModel.removeFavorite(fav.videoId) }
                            )
                        }
                    }
                }
            }

            2 -> {
                if (playlists.isEmpty()) {
                    EmptyStateMessage(
                        title = "Chưa có danh sách phát",
                        subtitle = "Tạo playlist cá nhân ngay trên máy để gom nhạc, podcast hoặc bài học."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(playlists, key = { it.id }) { playlist ->
                            val count by remember(playlist.id) {
                                viewModel.observePlaylistCount(playlist.id)
                            }.collectAsState(initial = 0)

                            Surface(
                                color = PureSurface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPlaylist = playlist }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(PureSurfaceVariant, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlaylistPlay,
                                            contentDescription = null,
                                            tint = PureAccent,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            color = PureTextPrimary,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "$count video",
                                            color = PureTextSecondary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deletePlaylist(playlist.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Xóa playlist",
                                            tint = PureTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = PureSurface,
            title = { Text("Tạo danh sách phát", color = PureTextPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nhập tên playlist...") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.createPlaylist(name)
                            showCreatePlaylistDialog = false
                        }
                    }
                ) {
                    Text("Tạo")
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
private fun PlaylistDetailView(
    viewModel: MainViewModel,
    playlist: PlaylistEntity,
    onBack: () -> Unit,
    onPlayQueue: (String, List<VideoItem>) -> Unit
) {
    val items by remember(playlist.id) {
        viewModel.observePlaylistItems(playlist.id)
    }.collectAsState(initial = emptyList())

    val queue = remember(items) {
        items.map {
            VideoItem(
                id = it.videoId,
                url = it.url,
                title = it.title,
                channelName = it.channelName,
                channelUrl = it.channelUrl,
                channelAvatarUrl = "",
                thumbnailUrl = it.thumbnailUrl,
                durationSeconds = it.durationSeconds,
                viewCount = -1,
                uploadDate = ""
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = PureTextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    color = PureTextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${items.size} video",
                    color = PureTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (items.isEmpty()) {
            EmptyStateMessage(
                title = "Playlist trống",
                subtitle = "Mở một video bất kỳ và nhấn \"Lưu Playlist\" để thêm vào đây."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Button(
                        onClick = { onPlayQueue(queue.first().url, queue) },
                        colors = ButtonDefaults.buttonColors(containerColor = PureAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Phát toàn bộ Playlist", color = Color.White)
                    }
                }
                items(items, key = { it.videoId }) { entry ->
                    CompactVideoRow(
                        title = entry.title,
                        channelName = entry.channelName,
                        thumbnailUrl = entry.thumbnailUrl,
                        durationSeconds = entry.durationSeconds,
                        onClick = { onPlayQueue(entry.url, queue) },
                        onRemoveClick = { viewModel.removeVideoFromPlaylist(playlist.id, entry.videoId) }
                    )
                }
            }
        }
    }
}
