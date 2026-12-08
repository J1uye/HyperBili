package com.j1uye.hyperbili.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.j1uye.hyperbili.data.model.DanmakuItem
import com.j1uye.hyperbili.data.model.ReplyItem
import com.j1uye.hyperbili.data.model.VideoCardItem
import com.j1uye.hyperbili.data.model.VideoDetail
import com.j1uye.hyperbili.data.model.formatCount
import com.j1uye.hyperbili.data.network.BiliApiService
import com.j1uye.hyperbili.data.network.BiliHttpClient
import com.j1uye.hyperbili.player.HyperPlayerManager
import com.j1uye.hyperbili.player.VideoPlayerView
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PlayerScreen(
    video: VideoCardItem,
    apiService: BiliApiService,
    httpClient: BiliHttpClient,
    preferredQuality: Int,
    danmakuEnabled: Boolean,
    isLoggedIn: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onToggleDanmaku: () -> Unit,
    onRequireLogin: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playerManager = remember(video.bvid) { HyperPlayerManager(context, httpClient) }

    var detail by remember(video.bvid) { mutableStateOf<VideoDetail?>(null) }
    var replies by remember(video.bvid) { mutableStateOf<List<ReplyItem>>(emptyList()) }
    var danmakuList by remember(video.bvid) { mutableStateOf<List<DanmakuItem>>(emptyList()) }
    var streamReady by remember(video.bvid) { mutableStateOf(false) }
    var streamError by remember(video.bvid) { mutableStateOf<String?>(null) }
    var actionFeedback by remember(video.bvid) { mutableStateOf<String?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }

    var liked by remember(video.bvid) { mutableStateOf(false) }
    var coined by remember(video.bvid) { mutableStateOf(false) }
    var faved by remember(video.bvid) { mutableStateOf(false) }

    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
    }

    DisposableEffect(playerManager) {
        onDispose {
            playerManager.release()
        }
    }

    LaunchedEffect(video.bvid, preferredQuality) {
        streamReady = false
        streamError = null

        val fetchedDetail = apiService.fetchVideoDetail(video.bvid)
        detail = fetchedDetail

        val resolvedCid = fetchedDetail?.cid?.takeIf { it > 0L } ?: video.cid
        val resolvedAid = fetchedDetail?.aid?.takeIf { it > 0L } ?: video.aid

        launch {
            danmakuList = apiService.fetchDanmaku(resolvedCid, isDemo = video.isDemo)
        }
        launch {
            replies = apiService.fetchReplies(resolvedAid, isDemo = video.isDemo)
        }

        val stream = apiService.fetchPlayUrl(
            bvid = video.bvid,
            cid = resolvedCid,
            qn = preferredQuality,
            demoStreamUrl = video.demoStreamUrl
        )
        if (stream != null) {
            playerManager.loadStream(stream, autoPlay = true)
            streamReady = true
        } else {
            streamError = "暂未获取到可播放视频流，可尝试扫码登录后重试"
        }
    }

    val displayTitle = detail?.title?.ifBlank { video.title } ?: video.title
    val displayAuthor = detail?.authorName?.ifBlank { video.authorName } ?: video.authorName
    val displayAuthorFace = detail?.authorFace?.ifBlank { video.authorFace } ?: video.authorFace
    val resolvedAid = detail?.aid?.takeIf { it > 0L } ?: video.aid

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
    ) {
        with(sharedTransitionScope) {
            Box(
                modifier = Modifier
                    .then(
                        if (isFullscreen) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        }
                    )
                    .sharedElement(
                        sharedContentState = rememberSharedContentState(key = "video-cover-${video.bvid}"),
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                    .background(Color.Black)
            ) {
                VideoPlayerView(
                    playerManager = playerManager,
                    title = displayTitle,
                    posterUrl = video.coverUrl,
                    showPoster = !streamReady,
                    danmakuList = danmakuList,
                    danmakuEnabled = danmakuEnabled,
                    onToggleDanmaku = onToggleDanmaku,
                    isFullscreen = isFullscreen,
                    onToggleFullscreen = { isFullscreen = it },
                    onBack = onBack,
                    modifier = Modifier.fillMaxSize()
                )

                if (!streamError.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = streamError.orEmpty(),
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (!isFullscreen) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding()
            ) {
                // Video title & author card
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (displayAuthorFace.isNotBlank()) {
                                        AsyncImage(
                                            model = displayAuthorFace,
                                            contentDescription = displayAuthor,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayAuthor,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${formatCount(detail?.viewCount ?: video.viewCount)} 播放 · ${formatCount(detail?.danmakuCount ?: video.danmakuCount)} 弹幕",
                                        fontSize = 11.sp,
                                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = displayTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 22.sp,
                                color = MiuixTheme.colorScheme.onSurface
                            )

                            val desc = detail?.description.orEmpty().trim()
                            if (desc.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = desc,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Like / Coin / Favorite quick actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ActionPillButton(
                                    icon = Icons.Rounded.ThumbUp,
                                    label = detail?.let { formatCount(it.likeCount) } ?: "点赞",
                                    active = liked,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (video.isDemo) {
                                            liked = !liked
                                            actionFeedback = if (liked) "演示模式：已点赞" else "演示模式：已取消点赞"
                                        } else if (!isLoggedIn) {
                                            onRequireLogin()
                                        } else {
                                            scope.launch {
                                                val res = apiService.likeVideo(resolvedAid, like = !liked)
                                                if (res.success) liked = !liked
                                                actionFeedback = res.message
                                            }
                                        }
                                    }
                                )
                                ActionPillButton(
                                    icon = Icons.Rounded.MonetizationOn,
                                    label = detail?.let { formatCount(it.coinCount) } ?: "投币",
                                    active = coined,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (video.isDemo) {
                                            coined = true
                                            actionFeedback = "演示模式：已投币 +1"
                                        } else if (!isLoggedIn) {
                                            onRequireLogin()
                                        } else {
                                            scope.launch {
                                                val res = apiService.coinVideo(resolvedAid, multiply = 1)
                                                if (res.success) coined = true
                                                actionFeedback = res.message
                                            }
                                        }
                                    }
                                )
                                ActionPillButton(
                                    icon = Icons.Rounded.BookmarkBorder,
                                    label = detail?.let { formatCount(it.favoriteCount) } ?: "收藏",
                                    active = faved,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (video.isDemo) {
                                            faved = true
                                            actionFeedback = "演示模式：已收藏"
                                        } else if (!isLoggedIn) {
                                            onRequireLogin()
                                        } else {
                                            scope.launch {
                                                val res = apiService.favVideo(resolvedAid)
                                                if (res.success) faved = true
                                                actionFeedback = res.message
                                            }
                                        }
                                    }
                                )
                            }

                            if (!actionFeedback.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = actionFeedback.orEmpty(),
                                    fontSize = 12.sp,
                                    color = MiuixTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Replies header
                item {
                    SmallTitle(text = "热门评论 (${replies.size})")
                }

                if (replies.isEmpty()) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "暂无评论",
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                } else {
                    items(items = replies, key = { it.rpid }) { reply ->
                        ReplyCard(reply = reply)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPillButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) {
        MiuixTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MiuixTheme.colorScheme.surface
    }
    val fgColor = if (active) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onSurface.copy(alpha = 0.8f)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fgColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = fgColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ReplyCard(reply: ReplyItem) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (reply.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = reply.avatarUrl,
                        contentDescription = reply.uname,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = reply.uname,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formatCount(reply.likeCount)} 赞",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = reply.message,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                )
            }
        }
    }
}
