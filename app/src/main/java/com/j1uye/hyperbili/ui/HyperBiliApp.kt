package com.j1uye.hyperbili.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.j1uye.hyperbili.HyperBiliApplication
import com.j1uye.hyperbili.data.local.AppSettingsState
import com.j1uye.hyperbili.data.model.HotKeyword
import com.j1uye.hyperbili.data.model.VideoCardItem
import com.j1uye.hyperbili.ui.screens.AboutScreen
import com.j1uye.hyperbili.ui.screens.HomeScreen
import com.j1uye.hyperbili.ui.screens.LoginDialog
import com.j1uye.hyperbili.ui.screens.PlayerScreen
import com.j1uye.hyperbili.ui.screens.ProfileScreen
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
    POPULAR("热门", Icons.Rounded.LocalFireDepartment),
    PROFILE("我的", Icons.Rounded.Person)
}

private enum class PopularSubTab(val label: String) {
    HOT("热门"),
    RANKING("排行榜")
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HyperBiliApp(app: HyperBiliApplication) {
    val settings by app.userPreferences.settingsFlow.collectAsState(initial = AppSettingsState())
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    HyperBiliTheme(
        themeModeKey = settings.themeMode,
        seedColorKey = settings.seedColorKey
    ) {
        var currentTab by remember { mutableStateOf(MainTab.HOME) }
        var popularSubTab by remember { mutableStateOf(PopularSubTab.HOT) }
        var selectedVideo by remember { mutableStateOf<VideoCardItem?>(null) }

        var showSearchScreen by remember { mutableStateOf(false) }
        var showSettingsScreen by remember { mutableStateOf(false) }
        var showAboutScreen by remember { mutableStateOf(false) }
        var showLoginDialog by remember { mutableStateOf(false) }

        // Hoist LazyGridStates above AnimatedContent to preserve scroll position across shared transitions
        val homeGridState = rememberLazyGridState()
        val popularGridState = rememberLazyGridState()
        val rankingGridState = rememberLazyGridState()
        val searchGridState = rememberLazyGridState()

        // Home feed state
        var feedItems by remember { mutableStateOf<List<VideoCardItem>>(emptyList()) }
        var feedNotice by remember { mutableStateOf<String?>(null) }
        var isLoadingFeed by remember { mutableStateOf(false) }
        var isLoadingMore by remember { mutableStateOf(false) }
        var freshIdx by remember { mutableIntStateOf(1) }

        // Popular & Ranking states
        var popularItems by remember { mutableStateOf<List<VideoCardItem>>(emptyList()) }
        var popularNotice by remember { mutableStateOf<String?>(null) }
        var isLoadingPopular by remember { mutableStateOf(false) }
        var isLoadingMorePopular by remember { mutableStateOf(false) }
        var popularPage by remember { mutableIntStateOf(1) }

        var rankingItems by remember { mutableStateOf<List<VideoCardItem>>(emptyList()) }
        var rankingNotice by remember { mutableStateOf<String?>(null) }
        var isLoadingRanking by remember { mutableStateOf(false) }

        // Hoisted search state so returning from PlayerScreen preserves results & shared-element targets
        var searchQuery by remember { mutableStateOf("") }
        var searchHotKeywords by remember { mutableStateOf<List<HotKeyword>>(emptyList()) }
        var searchResults by remember { mutableStateOf<List<VideoCardItem>>(emptyList()) }
        var isSearching by remember { mutableStateOf(false) }
        var hasSearched by remember { mutableStateOf(false) }

        var topBarHeightDp by remember { mutableStateOf(118.dp) }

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

        fun refreshHomeFeed() {
            scope.launch {
                isLoadingFeed = true
                freshIdx = 1
                val result = app.apiService.fetchHomeFeed(freshIdx = 1)
                feedItems = result.items
                feedNotice = result.notice
                isLoadingFeed = false
            }
        }

        fun loadMoreHomeFeed() {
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

        fun refreshPopularFeed() {
            scope.launch {
                isLoadingPopular = true
                popularPage = 1
                val result = app.apiService.fetchPopularFeed(page = 1)
                popularItems = result.items
                popularNotice = result.notice
                isLoadingPopular = false
            }
        }

        fun loadMorePopularFeed() {
            if (isLoadingMorePopular || isLoadingPopular) return
            scope.launch {
                isLoadingMorePopular = true
                val nextPage = popularPage + 1
                val result = app.apiService.fetchPopularFeed(page = nextPage)
                if (!result.isDemoFallback && result.items.isNotEmpty()) {
                    val existing = popularItems.map { it.bvid }.toSet()
                    val appended = result.items.filter { it.bvid !in existing }
                    if (appended.isNotEmpty()) {
                        popularItems = popularItems + appended
                        popularPage = nextPage
                    }
                }
                isLoadingMorePopular = false
            }
        }

        fun refreshRankingFeed() {
            scope.launch {
                isLoadingRanking = true
                val result = app.apiService.fetchRankingFeed()
                rankingItems = result.items
                rankingNotice = result.notice
                isLoadingRanking = false
            }
        }

        LaunchedEffect(Unit) {
            refreshHomeFeed()
            if (searchHotKeywords.isEmpty()) {
                searchHotKeywords = app.apiService.fetchHotSearch()
            }
        }

        LaunchedEffect(currentTab, popularSubTab) {
            if (currentTab == MainTab.POPULAR) {
                if (popularSubTab == PopularSubTab.HOT && popularItems.isEmpty() && !isLoadingPopular) {
                    refreshPopularFeed()
                } else if (popularSubTab == PopularSubTab.RANKING && rankingItems.isEmpty() && !isLoadingRanking) {
                    refreshRankingFeed()
                }
            }
        }

        BackHandler(enabled = selectedVideo != null) {
            selectedVideo = null
        }

        BackHandler(enabled = selectedVideo == null && showAboutScreen) {
            showAboutScreen = false
        }

        BackHandler(enabled = selectedVideo == null && !showAboutScreen && showSettingsScreen) {
            showSettingsScreen = false
        }

        BackHandler(enabled = selectedVideo == null && !showAboutScreen && !showSettingsScreen && showSearchScreen) {
            showSearchScreen = false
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
                            onSelectRelatedVideo = { selectedVideo = it },
                            onBack = { selectedVideo = null }
                        )
                    } else if (showAboutScreen) {
                        AboutScreen(
                            onBack = { showAboutScreen = false }
                        )
                    } else if (showSettingsScreen) {
                        SettingsScreen(
                            settings = settings,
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
                            onOpenAbout = { showAboutScreen = true },
                            onBack = { showSettingsScreen = false }
                        )
                    } else if (showSearchScreen) {
                        SearchScreen(
                            query = searchQuery,
                            hotKeywords = searchHotKeywords,
                            results = searchResults,
                            isSearching = isSearching,
                            hasSearched = hasSearched,
                            gridState = searchGridState,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            animatedVisibilityScope = this@AnimatedContent,
                            onQueryChange = { searchQuery = it },
                            onClearSearch = {
                                searchQuery = ""
                                searchResults = emptyList()
                                hasSearched = false
                            },
                            onSearch = { performSearch(it) },
                            onVideoClick = { selectedVideo = it },
                            onBack = { showSearchScreen = false }
                        )
                    } else {
                        val hazeState = rememberHazeState()
                        val surfaceColor = MiuixTheme.colorScheme.surface
                        val blurRadiusDp = (22f * settings.hazeStrength).dp
                        val topTintAlpha = (0.72f - 0.24f * settings.hazeStrength).coerceIn(0.42f, 0.92f)
                        val bottomTintAlpha = (0.80f - 0.22f * settings.hazeStrength).coerceIn(0.52f, 0.94f)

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
                                        topContentPadding = topBarHeightDp,
                                        bottomContentPadding = 94.dp,
                                        sharedTransitionScope = this@SharedTransitionLayout,
                                        animatedVisibilityScope = this@AnimatedContent,
                                        onRefresh = { refreshHomeFeed() },
                                        onLoadMore = { loadMoreHomeFeed() },
                                        onVideoClick = { selectedVideo = it },
                                        loadingText = "正在加载个性化推荐..."
                                    )

                                    MainTab.POPULAR -> {
                                        if (popularSubTab == PopularSubTab.HOT) {
                                            HomeScreen(
                                                items = popularItems,
                                                isLoading = isLoadingPopular,
                                                isLoadingMore = isLoadingMorePopular,
                                                notice = popularNotice,
                                                gridState = popularGridState,
                                                topContentPadding = topBarHeightDp,
                                                bottomContentPadding = 94.dp,
                                                sharedTransitionScope = this@SharedTransitionLayout,
                                                animatedVisibilityScope = this@AnimatedContent,
                                                onRefresh = { refreshPopularFeed() },
                                                onLoadMore = { loadMorePopularFeed() },
                                                onVideoClick = { selectedVideo = it },
                                                loadingText = "正在加载全站热门..."
                                            )
                                        } else {
                                            HomeScreen(
                                                items = rankingItems,
                                                isLoading = isLoadingRanking,
                                                isLoadingMore = false,
                                                notice = rankingNotice,
                                                gridState = rankingGridState,
                                                topContentPadding = topBarHeightDp,
                                                bottomContentPadding = 94.dp,
                                                sharedTransitionScope = this@SharedTransitionLayout,
                                                animatedVisibilityScope = this@AnimatedContent,
                                                onRefresh = { refreshRankingFeed() },
                                                onLoadMore = {},
                                                onVideoClick = { selectedVideo = it },
                                                enablePagination = false,
                                                loadingText = "正在加载全站排行榜..."
                                            )
                                        }
                                    }

                                    MainTab.PROFILE -> ProfileScreen(
                                        settings = settings,
                                        topContentPadding = topBarHeightDp,
                                        bottomContentPadding = 94.dp,
                                        onOpenLogin = { showLoginDialog = true },
                                        onLogout = {
                                            scope.launch {
                                                app.userPreferences.logout()
                                                app.httpClient.clearAuthCookies()
                                            }
                                        },
                                        onOpenSettings = { showSettingsScreen = true },
                                        onOpenAbout = { showAboutScreen = true }
                                    )
                                }
                            }

                            // Progressive Haze Top Bar (BiliPai-style: Avatar + Search Capsule + Refresh + Channel Pills)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .onSizeChanged { size ->
                                        val measured = with(density) { size.height.toDp() }
                                        if (measured > 40.dp) topBarHeightDp = measured
                                    }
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
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                if (currentTab == MainTab.PROFILE) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "我的",
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MiuixTheme.colorScheme.onSurface
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
                                                .clickable { showSettingsScreen = true },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Settings,
                                                contentDescription = "打开设置",
                                                tint = MiuixTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            // Avatar entry
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f))
                                                    .clickable {
                                                        if (settings.isLoggedIn) {
                                                            currentTab = MainTab.PROFILE
                                                        } else {
                                                            showLoginDialog = true
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (settings.isLoggedIn && settings.faceUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = settings.faceUrl,
                                                        contentDescription = settings.uname,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = "账号登录",
                                                        tint = MiuixTheme.colorScheme.primary,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }

                                            // Clickable search capsule
                                            val searchHint = searchHotKeywords.firstOrNull()?.showName
                                                ?.let { "热搜：$it" }
                                                ?: "搜索视频、UP 主或 BV 号"
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(36.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
                                                    .border(
                                                        width = 0.6.dp,
                                                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                                        shape = RoundedCornerShape(18.dp)
                                                    )
                                                    .clickable { showSearchScreen = true }
                                                    .padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = "搜索",
                                                    tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = searchHint,
                                                    fontSize = 12.sp,
                                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            // Refresh action
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
                                                    .clickable {
                                                        when {
                                                            currentTab == MainTab.HOME -> refreshHomeFeed()
                                                            popularSubTab == PopularSubTab.HOT -> refreshPopularFeed()
                                                            else -> refreshRankingFeed()
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = "刷新",
                                                    tint = MiuixTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        // Channel pills synced cleanly with bottom MainTab + PopularSubTab
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ChannelPill(
                                                label = "推荐",
                                                selected = currentTab == MainTab.HOME,
                                                onClick = { currentTab = MainTab.HOME }
                                            )
                                            ChannelPill(
                                                label = "热门",
                                                selected = currentTab == MainTab.POPULAR && popularSubTab == PopularSubTab.HOT,
                                                onClick = {
                                                    popularSubTab = PopularSubTab.HOT
                                                    currentTab = MainTab.POPULAR
                                                }
                                            )
                                            ChannelPill(
                                                label = "排行榜",
                                                selected = currentTab == MainTab.POPULAR && popularSubTab == PopularSubTab.RANKING,
                                                onClick = {
                                                    popularSubTab = PopularSubTab.RANKING
                                                    currentTab = MainTab.POPULAR
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Floating Liquid Glass Capsule Bottom Navigation Bar (3 Primary Tabs)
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
                                    .border(
                                        width = 0.75.dp,
                                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(30.dp)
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
                        refreshHomeFeed()
                    }
                )
            }
        }
    }
}

@Composable
private fun ChannelPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) {
        MiuixTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.52f)
    }
    val textColor = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor
        )
    }
}
