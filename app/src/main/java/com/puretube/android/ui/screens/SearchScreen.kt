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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.puretube.android.data.model.ChannelSummary
import com.puretube.android.data.model.VideoItem
import com.puretube.android.ui.SearchUiState
import com.puretube.android.ui.components.EmptyStateMessage
import com.puretube.android.ui.components.VideoCard
import com.puretube.android.ui.theme.PureAccent
import com.puretube.android.ui.theme.PureBackground
import com.puretube.android.ui.theme.PureSurface
import com.puretube.android.ui.theme.PureSurfaceVariant
import com.puretube.android.ui.theme.PureTextPrimary
import com.puretube.android.ui.theme.PureTextSecondary
import com.puretube.android.util.Formatters

@Composable
fun SearchScreen(
    searchState: SearchUiState,
    recentSearches: List<String>,
    onQueryChanged: (String) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onClearSearch: () -> Unit,
    onRemoveRecent: (String) -> Unit,
    onLoadMore: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onChannelClick: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBackground)
    ) {
        // Search Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchState.query,
                onValueChange = onQueryChanged,
                placeholder = { Text("Tìm video, kênh hoặc dán link YouTube...", color = PureTextSecondary) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = PureTextSecondary)
                },
                trailingIcon = {
                    if (searchState.query.isNotEmpty()) {
                        IconButton(onClick = onClearSearch) {
                            Icon(Icons.Default.Close, contentDescription = "Xóa", tint = PureTextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PureSurface,
                    unfocusedContainerColor = PureSurface,
                    focusedBorderColor = PureAccent,
                    unfocusedBorderColor = PureSurfaceVariant,
                    focusedTextColor = PureTextPrimary,
                    unfocusedTextColor = PureTextPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        val directVideoId = Formatters.extractVideoId(searchState.query)
                        if (directVideoId != null) {
                            onVideoClick(
                                VideoItem(
                                    id = directVideoId,
                                    url = Formatters.buildWatchUrl(directVideoId),
                                    title = "",
                                    channelName = "",
                                    channelUrl = "",
                                    channelAvatarUrl = "",
                                    thumbnailUrl = "",
                                    durationSeconds = 0,
                                    viewCount = 0,
                                    uploadDate = ""
                                )
                            )
                        } else {
                            onSubmitSearch(null)
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Autocomplete suggestions when typing
        if (searchState.suggestions.isNotEmpty()) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(searchState.suggestions) { suggestion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                focusManager.clearFocus()
                                onSubmitSearch(suggestion)
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = PureTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = suggestion,
                            color = PureTextPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            return@Column
        }

        // Loading state
        if (searchState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PureAccent)
            }
            return@Column
        }

        // Error state
        if (searchState.error != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Text(searchState.error, color = PureTextSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onSubmitSearch(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = PureAccent)
                    ) {
                        Text("Thử lại")
                    }
                }
            }
            return@Column
        }

        // Before search: show recent searches
        if (!searchState.hasSearched) {
            if (recentSearches.isEmpty()) {
                EmptyStateMessage(
                    title = "Tìm kiếm YouTube không quảng cáo",
                    subtitle = "Nhập từ khóa hoặc dán trực tiếp đường link YouTube để xem ngay."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    item {
                        Text(
                            text = "Tìm kiếm gần đây",
                            color = PureTextSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                    items(recentSearches) { recent ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    onSubmitSearch(recent)
                                }
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = PureTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = recent,
                                color = PureTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onRemoveRecent(recent) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Xóa",
                                    tint = PureTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
            return@Column
        }

        // Search Results
        if (searchState.videos.isEmpty() && searchState.channels.isEmpty()) {
            EmptyStateMessage(
                title = "Không tìm thấy kết quả",
                subtitle = "Hãy thử từ khóa khác."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(searchState.channels, key = { it.url }) { channel ->
                    SearchChannelRow(
                        channel = channel,
                        onClick = { onChannelClick(channel.url) }
                    )
                }

                items(searchState.videos, key = { it.id }) { video ->
                    VideoCard(
                        video = video,
                        onClick = { onVideoClick(video) },
                        onChannelClick = {
                            if (video.channelUrl.isNotBlank()) onChannelClick(video.channelUrl)
                        }
                    )
                }

                if (searchState.hasMore) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (searchState.isLoadingMore) {
                                CircularProgressIndicator(color = PureAccent, modifier = Modifier.size(28.dp))
                            } else {
                                OutlinedButton(onClick = onLoadMore) {
                                    Text("Tải thêm kết quả", color = PureTextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchChannelRow(
    channel: ChannelSummary,
    onClick: () -> Unit
) {
    Surface(
        color = PureSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(PureSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (channel.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.avatarUrl,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(channel.name.take(1).uppercase(), color = PureTextPrimary, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = channel.name,
                        color = PureTextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (channel.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = PureTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                val subs = Formatters.formatSubscribers(channel.subscriberCount)
                if (subs.isNotBlank()) {
                    Text(text = subs, color = PureTextSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
