package com.j1uye.hyperbili.data.model

import java.util.Locale

fun normalizeHttpsUrl(url: String?): String {
    val trimmed = url?.trim().orEmpty()
    if (trimmed.isEmpty()) return ""
    return when {
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
        trimmed.startsWith("//") -> "https:$trimmed"
        else -> trimmed
    }
}

fun stripHtmlTags(raw: String): String {
    return raw
        .replace(Regex("<[^>]*>"), "")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .trim()
}

fun formatCount(count: Long): String {
    return when {
        count >= 100_000_000L -> String.format(Locale.US, "%.1f亿", count / 100_000_000.0)
        count >= 10_000L -> String.format(Locale.US, "%.1f万", count / 10_000.0)
        else -> count.toString()
    }
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

data class VideoCardItem(
    val bvid: String,
    val aid: Long = 0L,
    val cid: Long = 0L,
    val title: String,
    val coverUrl: String,
    val authorName: String,
    val authorFace: String = "",
    val durationSec: Int = 0,
    val viewCount: Long = 0L,
    val danmakuCount: Long = 0L,
    val isDemo: Boolean = false,
    val demoStreamUrl: String = ""
)

data class FeedResult(
    val items: List<VideoCardItem>,
    val isDemoFallback: Boolean = false,
    val notice: String? = null
)

data class VideoDetail(
    val bvid: String,
    val aid: Long,
    val cid: Long,
    val title: String,
    val description: String,
    val coverUrl: String,
    val authorName: String,
    val authorFace: String,
    val viewCount: Long,
    val danmakuCount: Long,
    val likeCount: Long,
    val coinCount: Long,
    val favoriteCount: Long,
    val durationSec: Int
)

data class PlayStreamInfo(
    val videoUrl: String,
    val audioUrl: String? = null,
    val quality: Int = 80,
    val isDash: Boolean = false
)

data class HotKeyword(
    val keyword: String,
    val showName: String,
    val iconUrl: String = ""
)

data class ReplyItem(
    val rpid: Long,
    val uname: String,
    val avatarUrl: String,
    val message: String,
    val likeCount: Long,
    val ctimeSec: Long
)

data class DanmakuItem(
    val timeSec: Float,
    val mode: Int,
    val colorInt: Int,
    val text: String
)

data class QrSession(
    val url: String,
    val qrcodeKey: String
)

enum class QrPollStatus {
    WAITING_SCAN,
    SCANNED_UNCONFIRMED,
    EXPIRED,
    SUCCESS,
    ERROR
}

data class QrPollResult(
    val status: QrPollStatus,
    val message: String
)

data class UserAccountInfo(
    val mid: Long,
    val uname: String,
    val faceUrl: String
)

data class ActionResult(
    val success: Boolean,
    val message: String
)
