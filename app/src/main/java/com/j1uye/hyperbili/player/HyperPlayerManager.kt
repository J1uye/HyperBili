package com.j1uye.hyperbili.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Paint
import android.graphics.Typeface
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.j1uye.hyperbili.data.model.DanmakuItem
import com.j1uye.hyperbili.data.model.PlayStreamInfo
import com.j1uye.hyperbili.data.model.formatDuration
import com.j1uye.hyperbili.data.network.BiliHttpClient
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(UnstableApi::class)
class HyperPlayerManager(
    context: Context,
    httpClient: BiliHttpClient
) {
    private val dataSourceFactory = OkHttpDataSource.Factory(httpClient.okHttpClient)
        .setDefaultRequestProperties(
            mapOf(
                "User-Agent" to BiliHttpClient.DESKTOP_USER_AGENT,
                "Referer" to BiliHttpClient.BILI_REFERER
            )
        )

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()

    fun loadStream(stream: PlayStreamInfo, autoPlay: Boolean = true) {
        val progressiveFactory = ProgressiveMediaSource.Factory(dataSourceFactory)
        if (stream.isDash && !stream.audioUrl.isNullOrBlank()) {
            val videoSource = progressiveFactory.createMediaSource(MediaItem.fromUri(stream.videoUrl))
            val audioSource = progressiveFactory.createMediaSource(MediaItem.fromUri(stream.audioUrl))
            exoPlayer.setMediaSource(MergingMediaSource(videoSource, audioSource))
        } else {
            val source = progressiveFactory.createMediaSource(MediaItem.fromUri(stream.videoUrl))
            exoPlayer.setMediaSource(source)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay
    }

    fun release() {
        exoPlayer.release()
    }
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun setSystemBarsVisible(activity: Activity?, visible: Boolean) {
    val window = activity?.window ?: return
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (visible) {
        controller.show(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerView(
    playerManager: HyperPlayerManager,
    title: String,
    posterUrl: String,
    showPoster: Boolean,
    danmakuList: List<DanmakuItem>,
    danmakuEnabled: Boolean,
    onToggleDanmaku: () -> Unit,
    isFullscreen: Boolean,
    onToggleFullscreen: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val exoPlayer = playerManager.exoPlayer
    val accentColor = MiuixTheme.colorScheme.primary

    var isPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }
    var hasRenderedFirstFrame by remember(exoPlayer) { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    // Apply orientation and system bar visibility for fullscreen mode
    LaunchedEffect(isFullscreen) {
        if (isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            setSystemBarsVisible(activity, visible = false)
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            setSystemBarsVisible(activity, visible = true)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            setSystemBarsVisible(activity, visible = true)
        }
    }

    // Poll playback position smoothly for progress bar & danmaku
    LaunchedEffect(exoPlayer) {
        while (true) {
            if (!isDraggingSeek) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            delay(50L)
        }
    }

    // Auto-hide controls after 3.5 seconds while playing
    LaunchedEffect(showControls, isPlaying, isDraggingSeek) {
        if (showControls && isPlaying && !isDraggingSeek) {
            delay(3500L)
            showControls = false
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showControls = !showControls
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Cover poster visible during shared-element transition and initial buffering
        if ((showPoster || !hasRenderedFirstFrame) && posterUrl.isNotBlank()) {
            AsyncImage(
                model = posterUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Scrolling Danmaku Canvas Overlay
        if (danmakuEnabled && danmakuList.isNotEmpty()) {
            DanmakuOverlay(
                danmakuList = danmakuList,
                currentTimeSec = currentPosMs / 1000f,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = if (isFullscreen) 16.dp else 8.dp)
            )
        }

        // Controls Overlay
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top gradient & bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                        .then(if (isFullscreen) Modifier.padding(horizontal = 16.dp, vertical = 12.dp) else Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (isFullscreen) onToggleFullscreen(false) else onBack()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleDanmaku),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (danmakuEnabled) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                            contentDescription = "弹幕开关",
                            tint = if (danmakuEnabled) accentColor else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Center Play / Pause button
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Bottom seekbar & fullscreen bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    val progress = if (isDraggingSeek) {
                        dragFraction
                    } else if (durationMs > 0L) {
                        (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val displayPosSec = if (isDraggingSeek && durationMs > 0L) {
                            ((dragFraction * durationMs) / 1000L).toInt()
                        } else {
                            (currentPosMs / 1000L).toInt()
                        }
                        Text(
                            text = formatDuration(displayPosSec),
                            color = Color.White,
                            fontSize = 11.sp
                        )

                        SeekTrackBar(
                            fraction = progress,
                            activeColor = accentColor,
                            onDragStart = { frac ->
                                isDraggingSeek = true
                                dragFraction = frac
                            },
                            onDrag = { frac ->
                                dragFraction = frac
                            },
                            onDragEnd = { frac ->
                                isDraggingSeek = false
                                if (durationMs > 0L) {
                                    val targetMs = (frac * durationMs).toLong()
                                    exoPlayer.seekTo(targetMs)
                                    currentPosMs = targetMs
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(24.dp)
                        )

                        Text(
                            text = formatDuration((durationMs / 1000L).toInt()),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { onToggleFullscreen(!isFullscreen) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) {
                                    Icons.Rounded.FullscreenExit
                                } else {
                                    Icons.Rounded.Fullscreen
                                },
                                contentDescription = "全屏切换",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeekTrackBar(
    fraction: Float,
    activeColor: Color,
    onDragStart: (Float) -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var currentFrac by remember { mutableFloatStateOf(fraction) }
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDrag by rememberUpdatedState(onDrag)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    Canvas(
        modifier = modifier
            .onSizeChanged { size ->
                widthPx = size.width.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / widthPx).coerceIn(0f, 1f)
                    currentFrac = f
                    latestOnDragEnd(f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val f = (offset.x / widthPx).coerceIn(0f, 1f)
                        currentFrac = f
                        latestOnDragStart(f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val f = (change.position.x / widthPx).coerceIn(0f, 1f)
                        currentFrac = f
                        latestOnDrag(f)
                    },
                    onDragEnd = {
                        latestOnDragEnd(currentFrac)
                    },
                    onDragCancel = {
                        latestOnDragEnd(currentFrac)
                    }
                )
            }
    ) {
        val barHeight = 3.5.dp.toPx()
        val cy = size.height / 2f
        val top = cy - barHeight / 2f
        val clamped = fraction.coerceIn(0f, 1f)

        drawRoundRect(
            color = Color.White.copy(alpha = 0.32f),
            topLeft = Offset(0f, top),
            size = Size(size.width, barHeight),
            cornerRadius = CornerRadius(barHeight, barHeight)
        )
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(0f, top),
            size = Size(size.width * clamped, barHeight),
            cornerRadius = CornerRadius(barHeight, barHeight)
        )
        drawCircle(
            color = Color.White,
            radius = 6.dp.toPx(),
            center = Offset(size.width * clamped, cy)
        )
    }
}

@Composable
private fun DanmakuOverlay(
    danmakuList: List<DanmakuItem>,
    currentTimeSec: Float,
    modifier: Modifier = Modifier
) {
    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(4f, 1.5f, 1.5f, android.graphics.Color.BLACK)
        }
    }

    val durationWindowSec = 7.5f
    val laneCount = 6

    Canvas(modifier = modifier) {
        val textSizePx = 14.sp.toPx()
        textPaint.textSize = textSizePx
        val laneHeight = textSizePx * 1.45f
        val maxLanes = ((size.height * 0.65f) / laneHeight).toInt().coerceIn(2, laneCount)

        for (index in danmakuList.indices) {
            val item = danmakuList[index]
            val elapsed = currentTimeSec - item.timeSec
            if (elapsed < 0f || elapsed > durationWindowSec) continue

            val progress = elapsed / durationWindowSec
            val textWidth = textPaint.measureText(item.text)
            val x = size.width - progress * (size.width + textWidth)
            val lane = index % maxLanes
            val y = (lane + 1) * laneHeight

            textPaint.color = (0xFF000000.toInt() or (item.colorInt and 0x00FFFFFF))
            drawContext.canvas.nativeCanvas.drawText(item.text, x, y, textPaint)
        }
    }
}
