package com.j1uye.hyperbili.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.j1uye.hyperbili.HyperBiliApplication
import com.j1uye.hyperbili.data.local.AppSettingsState
import com.j1uye.hyperbili.data.model.HotKeyword
import com.j1uye.hyperbili.data.model.VideoCardItem
import com.j1uye.hyperbili.ui.screens.AboutScreen
import com.j1uye.hyperbili.ui.screens.HomeScreen
import com.j1uye.hyperbili.ui.screens.LoginDialog
import com.j1uye.hyperbili.ui.screens.PlayerScreen
import com.j1uye.hyperbili.ui.screens.SearchScreen
import com.j1uye.hyperbili.ui.screens.SettingsScreen
import com.j1uye.hyperbili.ui.theme.HyperBiliTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class MainTab(
    val title: String,
    val icon: ImageVector
) {
    HOME("首页", Icons.Rounded.Home),
    SEARCH("搜索", Icons.Rounded.Search),
    SETTINGS("设置", Icons.Rounded.Settings)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HyperBiliApp(app: HyperBiliApplication) {
    val settings by app.userPreferences.settingsFlow.collectAsState(initial = AppSettingsState())
    val scope = rememberCoroutineScope()

    HyperBiliTheme(
        themeModeKey = settings.themeMode,
        seedColorKey = settings.seedColorKey
    ) {
        var currentTab by remember { mutableStateOf(MainTab.HOME) }
        var selectedVideo by remember { mutableStateOf<VideoCardItem?>(null) }
        var showLoginDialog by remember { mutableStateOf(false) }
        var showAboutScreen by remember { mutableStateOf(false) }

        // Hoist LazyGridStates above AnimatedContent to preserve scroll position across shared transitions
        val homeGridState = rememberLazyGridState()
        val searchGridState = rememberLazyGridState()

        // Home feed state
        var feedItems by remember { mutableStateOf<List<VideoCardItem>>(emptyList()) }
        var feedNotice by remember { mutableStateOf<String?>(null) }
        var isLoadingFeed by remember { mutableStateOf(false) }
        var isLoadingMore by remember { mutableStateOf(false) }
        var freshIdx by remember { mutableIntStateOf(1) }

        // Hoisted search state so returning from PlayerScreen preserves results & shared-element targets
        var searchQuery by remember { mutableStateOf("") }
        var searchHotKeywords by remember { mutableStateOf<List<HotKeyword>>(emptyList()) }
        var searchResults by remember { mutableStateOf<List<VideoCardItem>>(emptyList()) }
        var isSearching by remember { mutableStateOf(false) }
        var hasSearched by remember { mutableStateOf(false) }

        fun performSearch(target: String) {
            val trimmed = target.trim()
            if (trimmed.isEmpty()) return
            searchQuery = trimmed
            isSearching = true
            hasSearched = true
            scope.launch {
                searchResults = app.apiService.searchVideos(trimmed, page = 1)
                isSearching = false
            }
        }

        fun refreshFeed() {
            scope.launch {
                isLoadingFeed = true
                freshIdx = 1
                val result = app.apiService.fetchHomeFeed(freshIdx = 1)
                feedItems = result.items
                feedNotice = result.notice
                isLoadingFeed = false
            }
        }

        fun loadMoreFeed() {
            if (isLoadingMore || isLoadingFeed) return
            scope.launch {
                isLoadingMore = true
                val nextIdx = freshIdx + 1
                val result = app.apiService.fetchHomeFeed(freshIdx = nextIdx)
                if (!result.isDemoFallback && result.items.isNotEmpty()) {
                    val existing = feedItems.map { it.bvid }.toSet()
                    val appended = result.items.filter { it.bvid !in existing }
                    if (appended.isNotEmpty()) {
                        feedItems = feedItems + appended
                        freshIdx = nextIdx
                    }
                }
                isLoadingMore = false
            }
        }

        LaunchedEffect(Unit) {
            refreshFeed()
            if (searchHotKeywords.isEmpty()) {
                searchHotKeywords = app.apiService.fetchHotSearch()
            }
        }

        BackHandler(enabled = selectedVideo != null) {
            selectedVideo = null
        }

        BackHandler(enabled = showAboutScreen && selectedVideo == null) {
            showAboutScreen = false
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
        ) {
            SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = selectedVideo,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "HyperBiliRootTransition"
                ) { targetVideo ->
                    if (targetVideo != null) {
                        PlayerScreen(
                            video = targetVideo,
                            apiService = app.apiService,
                            httpClient = app.httpClient,
                            preferredQuality = settings.preferredQuality,
                            danmakuEnabled = settings.danmakuEnabled,
                            isLoggedIn = settings.isLoggedIn,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            onToggleDanmaku = {
                                scope.launch {
                                    app.userPreferences.setDanmakuEnabled(!settings.danmakuEnabled)
                                }
                            },
                            onRequireLogin = { showLoginDialog = true },
                            onBack = { selectedVideo = null }
                        )
                    } else if (showAboutScreen) {
                        AboutScreen(
                            onBack = { showAboutScreen = false }
                        )
                    } else {
                        val hazeState = rememberHazeState()
                        val surfaceColor = MiuixTheme.colorScheme.surface
                        val blurRadiusDp = (22f * settings.hazeStrength).dp
                        val topTintAlpha = (0.72f - 0.24f * settings.hazeStrength).coerceIn(0.42f, 0.92f)
                        val bottomTintAlpha = (0.82f - 0.22f * settings.hazeStrength).coerceIn(0.54f, 0.94f)

                        val topBarBlurStyle = remember(surfaceColor, blurRadiusDp, topTintAlpha) {
                            HazeBlurStyle {
                                blurRadius(blurRadiusDp)
                                colorEffects(
                                    listOf(HazeColorEffect.tint(surfaceColor.copy(alpha = topTintAlpha)))
                                )
                                progressive(
                                    HazeProgressive.verticalGradient(
                                        startIntensity = 1f,
                                        endIntensity = 0f
                                    )
                                )
                            }
                        }

                        val capsuleBlurStyle = remember(surfaceColor, blurRadiusDp, bottomTintAlpha) {
                            HazeBlurStyle {
                                blurRadius(blurRadiusDp)
                                colorEffects(
                                    listOf(HazeColorEffect.tint(surfaceColor.copy(alpha = bottomTintAlpha)))
                                )
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            // Main tab content acting as Haze backdrop source
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .hazeSource(hazeState)
                            ) {
                                when (currentTab) {
                                    MainTab.HOME -> HomeScreen(
                                        items = feedItems,
                                        isLoading = isLoadingFeed,
                                        isLoadingMore = isLoadingMore,
                                        notice = feedNotice,
                                        gridState = homeGridState,
                                        topContentPadding = 92.dp,
                                        bottomContentPadding = 96.dp,
                                        sharedTransitionScope = this@SharedTransitionLayout,
                                        animatedVisibilityScope = this@AnimatedContent,
                                        onRefresh = { refreshFeed() },
                                        onLoadMore = { loadMoreFeed() },
                                        onVideoClick = { selectedVideo = it }
                                    )

                                    MainTab.SEARCH -> SearchScreen(
                                        query = searchQuery,
                                        hotKeywords = searchHotKeywords,
                                        results = searchResults,
                                        isSearching = isSearching,
                                        hasSearched = hasSearched,
                                        gridState = searchGridState,
                                        topContentPadding = 92.dp,
                                        bottomContentPadding = 96.dp,
                                        sharedTransitionScope = this@SharedTransitionLayout,
                                        animatedVisibilityScope = this@AnimatedContent,
                                        onQueryChange = { searchQuery = it },
                                        onClearSearch = {
                                            searchQuery = ""
                                            searchResults = emptyList()
                                            hasSearched = false
                                        },
                                        onSearch = { performSearch(it) },
                                        onVideoClick = { selectedVideo = it }
                                    )

                                    MainTab.SETTINGS -> SettingsScreen(
                                        settings = settings,
                                        topContentPadding = 92.dp,
                                        bottomContentPadding = 96.dp,
                                        onSelectThemeMode = { mode ->
                                            scope.launch { app.userPreferences.setThemeMode(mode) }
                                        },
                                        onSelectSeedColor = { key ->
                                            scope.launch { app.userPreferences.setSeedColorKey(key) }
                                        },
                                        onSelectHazeStrength = { strength ->
                                            scope.launch { app.userPreferences.setHazeStrength(strength) }
                                        },
                                        onSelectQuality = { qn ->
                                            scope.launch { app.userPreferences.setPreferredQuality(qn) }
                                        },
                                        onToggleDanmaku = { enabled ->
                                            scope.launch { app.userPreferences.setDanmakuEnabled(enabled) }
                                        },
                                        onOpenLogin = { showLoginDialog = true },
                                        onLogout = {
                                            scope.launch {
                                                app.userPreferences.logout()
                                                app.httpClient.clearAuthCookies()
                                            }
                                        },
                                        onOpenAbout = { showAboutScreen = true }
                                    )
                                }
                            }

                            // Progressive Haze Top Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .then(
                                        if (settings.hazeStrength > 0.01f) {
                                            Modifier.hazeBlur(
                                                input = HazeInput.Sources(hazeState),
                                                style = topBarBlurStyle
                                            )
                                        } else {
                                            Modifier.background(surfaceColor.copy(alpha = 0.94f))
                                        }
                                    )
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = when (currentTab) {
                                            MainTab.HOME -> "HyperBili"
                                            MainTab.SEARCH -> "探索搜索"
                                            MainTab.SETTINGS -> "我的与设置"
                                        },
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MiuixTheme.colorScheme.onSurface
                                    )

                                    if (currentTab == MainTab.HOME) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f))
                                                .clickable { refreshFeed() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = "刷新推荐",
                                                tint = MiuixTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Floating Capsule Bottom Navigation Bar with Haze Blur
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 14.dp, start = 28.dp, end = 28.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .then(
                                        if (settings.hazeStrength > 0.01f) {
                                            Modifier.hazeBlur(
                                                input = HazeInput.Sources(hazeState),
                                                style = capsuleBlurStyle
                                            )
                                        } else {
                                            Modifier.background(surfaceColor.copy(alpha = 0.95f))
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = tab == currentTab
                                        val pillBg = if (selected) {
                                            MiuixTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        } else {
                                            MiuixTheme.colorScheme.surface.copy(alpha = 0f)
                                        }
                                        val fg = if (selected) {
                                            MiuixTheme.colorScheme.primary
                                        } else {
                                            MiuixTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(pillBg)
                                                .clickable { currentTab = tab }
                                                .padding(horizontal = 16.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.title,
                                                tint = fg,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            if (selected) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = tab.title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = fg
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

            if (showLoginDialog) {
                LoginDialog(
                    apiService = app.apiService,
                    onDismiss = { showLoginDialog = false },
                    onLoginSuccess = {
                        showLoginDialog = false
                        refreshFeed()
                    }
                )
            }
        }
    }
}
