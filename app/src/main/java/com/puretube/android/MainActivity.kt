package com.puretube.android

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.puretube.android.ui.MainViewModel
import com.puretube.android.ui.player.FullPlayerScreen
import com.puretube.android.ui.player.MiniPlayerBar
import com.puretube.android.ui.screens.ChannelDetailOverlay
import com.puretube.android.ui.screens.HomeScreen
import com.puretube.android.ui.screens.LibraryScreen
import com.puretube.android.ui.screens.SearchScreen
import com.puretube.android.ui.screens.SettingsOverlay
import com.puretube.android.ui.screens.SubscriptionsScreen
import com.puretube.android.ui.theme.PureAccent
import com.puretube.android.ui.theme.PureBackground
import com.puretube.android.ui.theme.PureSurface
import com.puretube.android.ui.theme.PureTextPrimary
import com.puretube.android.ui.theme.PureTextSecondary
import com.puretube.android.ui.theme.PureTubeTheme
import com.puretube.android.util.Formatters

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val isInPipModeState = mutableStateOf(false)
    private val isFullscreenState = mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission granted or denied gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleIncomingIntent(intent)

        setContent {
            PureTubeTheme {
                PureTubeRootApp(
                    viewModel = viewModel,
                    isInPipMode = isInPipModeState.value,
                    isFullscreen = isFullscreenState.value,
                    onToggleFullscreen = ::toggleFullscreen,
                    onExitFullscreen = { setFullscreen(false) },
                    onEnterPip = ::enterPipIfSupported
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = viewModel.playerState.value
        val settings = viewModel.settings.value
        if (settings.autoPipEnabled && state.isPlayerVisible && state.isPlaying && !state.isAudioOnly) {
            enterPipIfSupported()
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.playerEngine.onAppMovedToBackground(isEnteringPip = isInPictureInPictureMode)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState.value = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            viewModel.expandPlayer()
        }
    }

    private fun enterPipIfSupported() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setSeamlessResizeEnabled(true)
        }
        viewModel.expandPlayer()
        runCatching {
            enterPictureInPictureMode(builder.build())
        }
    }

    private fun toggleFullscreen() {
        setFullscreen(!isFullscreenState.value)
    }

    private fun setFullscreen(fullscreen: Boolean) {
        isFullscreenState.value = fullscreen
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (fullscreen) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val rawText = when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        } ?: return

        val videoId = Formatters.extractVideoId(rawText) ?: return
        viewModel.playVideo(Formatters.buildWatchUrl(videoId))
    }
}

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Trang chủ", Icons.Default.Home),
    SEARCH("Tìm kiếm", Icons.Default.Search),
    SUBSCRIPTIONS("Kênh", Icons.Default.Subscriptions),
    LIBRARY("Thư viện", Icons.Default.VideoLibrary)
}

@Composable
private fun PureTubeRootApp(
    viewModel: MainViewModel,
    isInPipMode: Boolean,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    onEnterPip: () -> Unit
) {
    val homeState by viewModel.homeState.collectAsState()
    val searchState by viewModel.searchState.collectAsState()
    val channelState by viewModel.channelState.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val history by viewModel.history.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    var currentTabIndex by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    // Exit fullscreen automatically if player closes
    LaunchedEffect(playerState.isPlayerVisible, playerState.isExpanded) {
        if ((!playerState.isPlayerVisible || !playerState.isExpanded) && isFullscreen) {
            onExitFullscreen()
        }
    }

    // Smart back navigation
    BackHandler(
        enabled = isFullscreen ||
            (playerState.isPlayerVisible && playerState.isExpanded) ||
            showSettings ||
            channelState.isOpen ||
            currentTabIndex != 0
    ) {
        when {
            isFullscreen -> onExitFullscreen()
            playerState.isPlayerVisible && playerState.isExpanded -> viewModel.minimizePlayer()
            showSettings -> showSettings = false
            channelState.isOpen -> viewModel.closeChannel()
            currentTabIndex != 0 -> currentTabIndex = 0
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBackground)
    ) {
        if (!isInPipMode) {
            Scaffold(
                containerColor = PureBackground,
                bottomBar = {
                    Column {
                        if (playerState.isPlayerVisible && !playerState.isExpanded) {
                            MiniPlayerBar(
                                playerState = playerState,
                                onExpand = viewModel::expandPlayer,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onClose = viewModel::closePlayer
                            )
                        }
                        NavigationBar(
                            containerColor = PureSurface,
                            contentColor = PureTextPrimary
                        ) {
                            NavTab.entries.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = currentTabIndex == index,
                                    onClick = {
                                        showSettings = false
                                        viewModel.closeChannel()
                                        currentTabIndex = index
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PureAccent,
                                        selectedTextColor = PureAccent,
                                        unselectedIconColor = PureTextSecondary,
                                        unselectedTextColor = PureTextSecondary,
                                        indicatorColor = PureAccent.copy(alpha = 0.16f)
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (NavTab.entries[currentTabIndex]) {
                        NavTab.HOME -> HomeScreen(
                            homeState = homeState,
                            regionCode = settings.regionCode,
                            onRefresh = viewModel::loadTrending,
                            onVideoClick = { viewModel.playVideo(it.url) },
                            onChannelClick = viewModel::openChannel,
                            onOpenSearch = { currentTabIndex = NavTab.SEARCH.ordinal },
                            onOpenSettings = { showSettings = true }
                        )

                        NavTab.SEARCH -> SearchScreen(
                            searchState = searchState,
                            recentSearches = settings.recentSearches,
                            onQueryChanged = viewModel::onSearchQueryChanged,
                            onSubmitSearch = viewModel::submitSearch,
                            onClearSearch = viewModel::clearSearchInput,
                            onRemoveRecent = viewModel::removeRecentSearch,
                            onLoadMore = viewModel::loadMoreSearchResults,
                            onVideoClick = { viewModel.playVideo(it.url) },
                            onChannelClick = viewModel::openChannel
                        )

                        NavTab.SUBSCRIPTIONS -> SubscriptionsScreen(
                            subscriptions = subscriptions,
                            onChannelClick = viewModel::openChannel,
                            onUnsubscribe = { sub ->
                                viewModel.toggleSubscription(
                                    channelUrl = sub.channelUrl,
                                    channelName = sub.channelName,
                                    avatarUrl = sub.avatarUrl,
                                    subscriberCount = sub.subscriberCount,
                                    currentlySubscribed = true
                                )
                            }
                        )

                        NavTab.LIBRARY -> LibraryScreen(
                            viewModel = viewModel,
                            history = history,
                            favorites = favorites,
                            playlists = playlists,
                            onPlayUrl = { url, queue -> viewModel.playVideo(url, queue) }
                        )
                    }
                }
            }
        }

        // Channel Detail Overlay
        if (channelState.isOpen && !isInPipMode) {
            ChannelDetailOverlay(
                viewModel = viewModel,
                channelState = channelState,
                onClose = viewModel::closeChannel,
                onVideoClick = { viewModel.playVideo(it.url) }
            )
        }

        // Settings Overlay
        if (showSettings && !isInPipMode) {
            SettingsOverlay(
                settings = settings,
                onClose = { showSettings = false },
                onSelectQuality = viewModel::setPreferredQuality,
                onToggleBackgroundPlayback = viewModel::setBackgroundPlayback,
                onToggleAutoPip = viewModel::setAutoPip,
                onToggleSponsorBlock = viewModel::setSponsorBlockEnabled,
                onToggleSponsorCategory = viewModel::toggleSponsorCategory,
                onSelectRegion = viewModel::setRegionCode
            )
        }

        // Fullscreen / Expanded Video Player Overlay (also fills window in PiP mode)
        if (playerState.isPlayerVisible && (playerState.isExpanded || isInPipMode)) {
            FullPlayerScreen(
                viewModel = viewModel,
                playerState = playerState,
                exoPlayer = viewModel.playerEngine.exoPlayer,
                isInPipMode = isInPipMode,
                isFullscreen = isFullscreen,
                onToggleFullscreen = onToggleFullscreen,
                onEnterPip = onEnterPip,
                onMinimize = {
                    if (isFullscreen) onExitFullscreen()
                    viewModel.minimizePlayer()
                },
                onOpenChannel = { channelUrl ->
                    if (isFullscreen) onExitFullscreen()
                    viewModel.openChannel(channelUrl)
                }
            )
        }
    }
}
