package com.puretube.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.puretube.android.BuildConfig
import com.puretube.android.data.local.AppSettings
import com.puretube.android.data.model.SponsorCategory
import com.puretube.android.ui.theme.PureAccent
import com.puretube.android.ui.theme.PureBackground
import com.puretube.android.ui.theme.PureSurface
import com.puretube.android.ui.theme.PureSurfaceVariant
import com.puretube.android.ui.theme.PureTextPrimary
import com.puretube.android.ui.theme.PureTextSecondary

@Composable
fun SettingsOverlay(
    settings: AppSettings,
    onClose: () -> Unit,
    onSelectQuality: (Int) -> Unit,
    onToggleBackgroundPlayback: (Boolean) -> Unit,
    onToggleAutoPip: (Boolean) -> Unit,
    onToggleSponsorBlock: (Boolean) -> Unit,
    onToggleSponsorCategory: (SponsorCategory) -> Unit,
    onSelectRegion: (String) -> Unit
) {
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
                text = "Cài đặt PureTube",
                color = PureTextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Playback section
            item {
                SettingsCard(title = "Phát video & Âm thanh") {
                    Text(
                        text = "Chất lượng mặc định",
                        color = PureTextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val qualities = listOf(0 to "Tự động", 360 to "360p", 480 to "480p", 720 to "720p", 1080 to "1080p")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        qualities.forEach { (height, label) ->
                            val selected = settings.preferredQualityHeight == height
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectQuality(height) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PureAccent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = PureSurfaceVariant)

                    SettingsSwitchRow(
                        title = "Phát trong nền",
                        subtitle = "Tiếp tục phát âm thanh khi tắt màn hình hoặc chuyển ứng dụng",
                        checked = settings.backgroundPlaybackEnabled,
                        onCheckedChange = onToggleBackgroundPlayback
                    )

                    HorizontalDivider(color = PureSurfaceVariant)

                    SettingsSwitchRow(
                        title = "Tự động thu nhỏ cửa sổ (PiP)",
                        subtitle = "Tự chuyển sang cửa sổ nổi Picture-in-Picture khi bấm nút Home",
                        checked = settings.autoPipEnabled,
                        onCheckedChange = onToggleAutoPip
                    )
                }
            }

            // SponsorBlock section
            item {
                SettingsCard(title = "SponsorBlock (Tự bỏ qua đoạn quảng cáo trong video)") {
                    SettingsSwitchRow(
                        title = "Bật SponsorBlock",
                        subtitle = "Tự động tua qua đoạn tài trợ, intro, outro theo dữ liệu cộng đồng",
                        checked = settings.sponsorBlockEnabled,
                        onCheckedChange = onToggleSponsorBlock
                    )

                    if (settings.sponsorBlockEnabled) {
                        HorizontalDivider(color = PureSurfaceVariant)
                        SponsorCategory.entries.forEach { category ->
                            val enabled = category in settings.enabledSponsorCategories
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleSponsorCategory(category) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(category.colorHex))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = category.labelVi,
                                    color = PureTextPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { onToggleSponsorCategory(category) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = PureAccent)
                                )
                            }
                        }
                    }
                }
            }

            // Region section
            item {
                SettingsCard(title = "Khu vực bảng tin thịnh hành") {
                    val regions = listOf(
                        "VN" to "Việt Nam",
                        "US" to "Hoa Kỳ",
                        "JP" to "Nhật Bản",
                        "KR" to "Hàn Quốc",
                        "GB" to "Anh"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        regions.forEach { (code, name) ->
                            val selected = settings.regionCode.equals(code, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectRegion(code) },
                                label = { Text("$name ($code)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PureAccent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // About section
            item {
                SettingsCard(title = "Về PureTube") {
                    Text(
                        text = "PureTube v${BuildConfig.VERSION_NAME}",
                        color = PureTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Trình xem YouTube mã nguồn mở cho Android: 100% không quảng cáo, tích hợp SponsorBlock, phát nền, Picture-in-Picture, lưu lịch sử & playlist hoàn toàn trên thiết bị mà không cần đăng nhập.",
                        color = PureTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = PureSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = PureAccent,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = PureTextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = PureTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = PureAccent)
        )
    }
}
