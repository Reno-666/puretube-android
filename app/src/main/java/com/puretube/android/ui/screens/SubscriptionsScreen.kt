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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.puretube.android.data.local.SubscriptionEntity
import com.puretube.android.data.model.VideoItem
import com.puretube.android.ui.ChannelUiState
import com.puretube.android.ui.MainViewModel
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
fun SubscriptionsScreen(
    subscriptions: List<SubscriptionEntity>,
    onChannelClick: (String) -> Unit,
    onUnsubscribe: (SubscriptionEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBackground)
    ) {
        Text(
            text = "Kênh đã theo dõi",
            color = PureTextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )

        if (subscriptions.isEmpty()) {
            EmptyStateMessage(
                title = "Chưa theo dõi kênh nào",
                subtitle = "Nhấn \"Đăng ký\" khi xem video để lưu kênh ngay trên máy mà không cần tài khoản Google."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(subscriptions, key = { it.channelUrl }) { sub ->
                    Surface(
                        color = PureSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onChannelClick(sub.channelUrl) }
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
                                if (sub.avatarUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = sub.avatarUrl,
                                        contentDescription = sub.channelName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = sub.channelName.take(1).uppercase(),
                                        color = PureTextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sub.channelName,
                                    color = PureTextPrimary,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subsText = Formatters.formatSubscribers(sub.subscriberCount)
                                if (subsText.isNotBlank()) {
                                    Text(
                                        text = subsText,
                                        color = PureTextSecondary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            IconButton(onClick = { onUnsubscribe(sub) }) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsOff,
                                    contentDescription = "Hủy đăng ký",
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

@Composable
fun ChannelDetailOverlay(
    viewModel: MainViewModel,
    channelState: ChannelUiState,
    onClose: () -> Unit,
    onVideoClick: (VideoItem) -> Unit
) {
    val details = channelState.details
    val isSubscribed by remember(details?.url) {
        if (!details?.url.isNullOrBlank()) {
            viewModel.observeIsSubscribed(details!!.url)
        } else {
            kotlinx.coroutines.flow.flowOf(false)
        }
    }.collectAsState(initial = false)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = PureTextPrimary
                )
            }
            Text(
                text = details?.name ?: "Kênh YouTube",
                color = PureTextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        when {
            channelState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PureAccent)
                }
            }

            channelState.error != null -> {
                EmptyStateMessage(
                    title = "Không thể mở kênh",
                    subtitle = channelState.error
                )
            }

            details != null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        if (details.bannerUrl.isNotBlank()) {
                            AsyncImage(
                                model = details.bannerUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(PureSurfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                if (details.avatarUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = details.avatarUrl,
                                        contentDescription = details.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(details.name.take(1).uppercase(), color = PureTextPrimary)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = details.name,
                                        color = PureTextPrimary,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (details.isVerified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = PureTextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                val subs = Formatters.formatSubscribers(details.subscriberCount)
                                if (subs.isNotBlank()) {
                                    Text(subs, color = PureTextSecondary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Button(
                                onClick = {
                                    viewModel.toggleSubscription(
                                        channelUrl = details.url,
                                        channelName = details.name,
                                        avatarUrl = details.avatarUrl,
                                        subscriberCount = details.subscriberCount,
                                        currentlySubscribed = isSubscribed
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSubscribed) PureSurfaceVariant else PureAccent
                                ),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(if (isSubscribed) "Đã đăng ký" else "Đăng ký", color = Color.White)
                            }
                        }
                        if (details.description.isNotBlank()) {
                            Text(
                                text = details.description,
                                color = PureTextSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    items(details.videos, key = { it.id }) { video ->
                        VideoCard(
                            video = video,
                            onClick = { onVideoClick(video) }
                        )
                    }
                }
            }
        }
    }
}
