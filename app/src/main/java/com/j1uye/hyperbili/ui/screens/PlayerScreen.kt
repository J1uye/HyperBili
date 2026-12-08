package com.j1uye.hyperbili.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.j1uye.hyperbili.data.model.formatDuration
import com.j1uye.hyperbili.data.network.BiliApiService
import com.j1uye.hyperbili.data.network.BiliHttpClient
import com.j1uye.hyperbili.player.HyperPlayerManager
import com.j1uye.hyperbili.player.VideoPlayerView
import com.j1uye.hyperbili.ui.transition.SharedViewMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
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
    onSelectRelatedVideo: (VideoCardItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val playerManager = remember(video.bvid) { HyperPlayerManager(context, httpClient) }

    var detail by remember(video.bvid) { mutableStateOf<VideoDetail?>(null) }
    var relatedVideos by remember(video.bvid) { mutableStateOf<List<VideoCardItem>>(emptyList()) }
    var replies by remember(video.bvid) { mutableStateOf<List<ReplyItem>>(emptyList()) }
    var streamReady by remember(video.bvid) { mutableStateOf(false) }
    var streamError by remember(video.bvid) { mutableStateOf<String?>(null) }
    var actionFeedback by remember(video.bvid) { mutableStateOf<String?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }
    var selectedDetailTab by remember(video.bvid) { mutableIntStateOf(0) }
    var descExpanded by remember(video.bvid) { mutableStateOf(false) }

    var liked by remember(video.bvid) { mutableStateOf(false) }
    var coined by remember(video.bvid) { mutableStateOf(false) }
    var faved by remember(video.bvid) { mutableStateOf(false) }

    // SharedView Kit style follow-finger dismiss state
    var dragOffsetPx by remember(video.bvid) { mutableFloatStateOf(0f) }
    var predictiveBackProgress by remember(video.bvid) { mutableFloatStateOf(0f) }
    val dismissThresholdPx = with(density) { SharedViewMotion.DragDismissThreshold.toPx() }
    val rawProgress = maxOf(
        (dragOffsetPx / dismissThresholdPx).coerceIn(0f, 1f),
        predictiveBackProgress
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (isFullscreen) 1f else 1f - 0.14f * rawProgress,
        animationSpec = SharedViewMotion.exitSpring,
        label = "playerDismissScale"
    )
    val animatedCornerDp = if (isFullscreen) 0.dp else SharedViewMotion.DismissCornerRadius * rawProgress

    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
    }

    PredictiveBackHandler(enabled = !isFullscreen) { progress: Flow<BackEventCompat> ->
        try {
            progress.collect { backEvent ->
                predictiveBackProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            onBack()
        } catch (_: CancellationException) {
            predictiveBackProgress = 0f
        }
    }

    DisposableEffect(playerManager) {
        onDispose {
            playerManager.release()
        }
    }

    var danmakuList by remember(video.bvid) { mutableStateOf<List<DanmakuItem>>(emptyList()) }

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
        launch {
            relatedVideos = apiService.fetchRelatedVideos(video.bvid)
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

    with(sharedTransitionScope) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    translationY = dragOffsetPx * 0.45f
                }
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = SharedViewMotion.containerKey(video.bvid)),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = SharedViewMotion.boundsTransform
                )
                .clip(RoundedCornerShape(animatedCornerDp))
                .background(MiuixTheme.colorScheme.background)
        ) {
            Box(
                modifier = Modifier
                    .then(
                        if (isFullscreen) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .pointerInput(video.bvid, isFullscreen) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            if (dragOffsetPx >= dismissThresholdPx) {
                                                onBack()
                                            } else {
                                                dragOffsetPx = 0f
                                            }
                                        },
                                        onDragCancel = { dragOffsetPx = 0f },
                                        onVerticalDrag = { _, dragAmount ->
                                            if (dragOffsetPx > 0f || dragAmount > 0f) {
                                                dragOffsetPx = (dragOffsetPx + dragAmount)
                                                    .coerceIn(0f, dismissThresholdPx * 1.4f)
                                            }
                                        }
                                    )
                                }
                        }
                    )
                    .sharedElement(
                        sharedContentState = rememberSharedContentState(key = SharedViewMotion.coverKey(video.bvid)),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = SharedViewMotion.boundsTransform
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

            if (!isFullscreen) {
                // BiliPai-style 2-tab switcher (简介 / 评论)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MiuixTheme.colorScheme.surface)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DetailTabChip(
                        label = "简介",
                        selected = selectedDetailTab == 0,
                        onClick = { selectedDetailTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    DetailTabChip(
                        label = "评论 (${replies.size})",
                        selected = selectedDetailTab == 1,
                        onClick = { selectedDetailTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding()
                ) {
                    if (selectedDetailTab == 0) {
                        // Video metadata & compact action bar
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
                                        Text(
                                            text = video.bvid,
                                            fontSize = 11.sp,
                                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.48f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { descExpanded = !descExpanded },
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = displayTitle,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 22.sp,
                                            maxLines = if (descExpanded) Int.MAX_VALUE else 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MiuixTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (descExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = if (descExpanded) "收起简介" else "展开简介",
                                            tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    val desc = detail?.description.orEmpty().trim()
                                    if (descExpanded && desc.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = desc,
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp,
                                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                        ActionPillButton(
                                            icon = Icons.Rounded.ContentCopy,
                                            label = "BV",
                                            active = false,
                                            modifier = Modifier.weight(0.75f),
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("HyperBili BV", video.bvid))
                                                actionFeedback = "已复制 ${video.bvid}"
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

                        if (relatedVideos.isNotEmpty()) {
                            item {
                                SmallTitle(text = "相关推荐")
                            }
                            items(items = relatedVideos, key = { "rel-${it.bvid}" }) { related ->
                                RelatedVideoRowCard(
                                    video = related,
                                    onClick = {
                                        if (related.bvid != video.bvid) {
                                            onSelectRelatedVideo(related)
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        item {
                            SmallTitle(text = "热门评论 (${replies.size})")
                        }
                        if (replies.isEmpty()) {
                            item {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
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
    }
}

@Composable
private fun DetailTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MiuixTheme.colorScheme.background
    }
    val fgColor = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fgColor,
            maxLines = 1
        )
    }
}

@Composable
private fun RelatedVideoRowCard(
    video: VideoCardItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MiuixTheme.colorScheme.surface)
            ) {
                AsyncImage(
                    model = video.coverUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (video.durationSec > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = formatDuration(video.durationSec),
                            fontSize = 9.sp,
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = video.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Text(
                    text = video.authorName,
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "${formatCount(video.viewCount)} 播放",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    )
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
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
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
