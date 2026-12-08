package com.j1uye.hyperbili.data.model

object DemoFeedFixtures {

    private const val SAMPLE_MP4_1 =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    private const val SAMPLE_MP4_2 =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4"
    private const val SAMPLE_MP4_3 =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
    private const val SAMPLE_MP4_4 =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"

    val demoVideos: List<VideoCardItem> = listOf(
        VideoCardItem(
            bvid = "DEMO000001",
            aid = 10001L,
            cid = 20001L,
            title = "HyperOS 澎湃动效与 Jetpack Compose 一镜到底体验演示",
            coverUrl = "https://images.unsplash.com/photo-1518770660439-4636190af475?w=800",
            authorName = "HyperBili 实验室",
            durationSec = 596,
            viewCount = 128_400L,
            danmakuCount = 2_410L,
            isDemo = true,
            demoStreamUrl = SAMPLE_MP4_1
        ),
        VideoCardItem(
            bvid = "DEMO000002",
            aid = 10002L,
            cid = 20002L,
            title = "实时渐进模糊 Haze 2.2 + Miuix 超椭圆卡片美学解析",
            coverUrl = "https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=800",
            authorName = "设计工坊",
            durationSec = 653,
            viewCount = 86_900L,
            danmakuCount = 1_120L,
            isDemo = true,
            demoStreamUrl = SAMPLE_MP4_2
        ),
        VideoCardItem(
            bvid = "DEMO000003",
            aid = 10003L,
            cid = 20003L,
            title = "Android Media3 ExoPlayer DASH 音画合并播放实战",
            coverUrl = "https://images.unsplash.com/photo-1526374965328-7f61d4dc18c5?w=800",
            authorName = "音视频架构师",
            durationSec = 15,
            viewCount = 54_200L,
            danmakuCount = 640L,
            isDemo = true,
            demoStreamUrl = SAMPLE_MP4_3
        ),
        VideoCardItem(
            bvid = "DEMO000004",
            aid = 10004L,
            cid = 20004L,
            title = "夜间模式与多套主题种子色动态切换体验",
            coverUrl = "https://images.unsplash.com/photo-1506744038136-46273834b3fb?w=800",
            authorName = "像素漫游",
            durationSec = 15,
            viewCount = 41_300L,
            danmakuCount = 398L,
            isDemo = true,
            demoStreamUrl = SAMPLE_MP4_4
        )
    )

    val demoDanmaku: List<DanmakuItem> = listOf(
        DanmakuItem(timeSec = 1.0f, mode = 1, colorInt = 0xFFFFFF, text = "一镜到底展开好丝滑！"),
        DanmakuItem(timeSec = 2.8f, mode = 1, colorInt = 0x66CCFF, text = "Miuix + Haze 质感拉满"),
        DanmakuItem(timeSec = 4.5f, mode = 1, colorInt = 0xFB7299, text = "HyperBili v0.1.0 打卡"),
        DanmakuItem(timeSec = 6.2f, mode = 1, colorInt = 0xFFFFFF, text = "前排围观 Jetpack Compose 原生播放页"),
        DanmakuItem(timeSec = 8.0f, mode = 1, colorInt = 0x00E5B0, text = "演示模式也能流畅体验弹幕和全屏切换")
    )

    val demoReplies: List<ReplyItem> = listOf(
        ReplyItem(
            rpid = 1L,
            uname = "澎湃探索者",
            avatarUrl = "",
            message = "离线或接口受限时自动切换到演示内容，卡片展开动画和播放器都能直接体验！",
            likeCount = 128L,
            ctimeSec = 1735689600L
        ),
        ReplyItem(
            rpid = 2L,
            uname = "Compose 爱好者",
            avatarUrl = "",
            message = "可以去「设置」里扫码登录 B 站账号，登录后解锁推荐流和点赞/投币/收藏。",
            likeCount = 64L,
            ctimeSec = 1735693200L
        )
    )
}
