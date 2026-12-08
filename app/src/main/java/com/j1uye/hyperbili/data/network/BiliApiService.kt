package com.j1uye.hyperbili.data.network

import com.j1uye.hyperbili.data.local.UserPreferences
import com.j1uye.hyperbili.data.model.ActionResult
import com.j1uye.hyperbili.data.model.DanmakuItem
import com.j1uye.hyperbili.data.model.DemoFeedFixtures
import com.j1uye.hyperbili.data.model.FeedResult
import com.j1uye.hyperbili.data.model.HotKeyword
import com.j1uye.hyperbili.data.model.PlayStreamInfo
import com.j1uye.hyperbili.data.model.QrPollResult
import com.j1uye.hyperbili.data.model.QrPollStatus
import com.j1uye.hyperbili.data.model.QrSession
import com.j1uye.hyperbili.data.model.ReplyItem
import com.j1uye.hyperbili.data.model.UserAccountInfo
import com.j1uye.hyperbili.data.model.VideoCardItem
import com.j1uye.hyperbili.data.model.VideoDetail
import com.j1uye.hyperbili.data.model.normalizeHttpsUrl
import com.j1uye.hyperbili.data.model.stripHtmlTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.util.zip.Inflater

class BiliApiService(
    private val httpClient: BiliHttpClient,
    private val userPreferences: UserPreferences
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    private var cachedImgKey: String = ""

    @Volatile
    private var cachedSubKey: String = ""

    @Volatile
    private var wbiKeysFetchedAtMs: Long = 0L

    private fun JsonObject.obj(key: String): JsonObject? =
        (this[key] as? JsonObject)

    private fun JsonObject.arr(key: String): JsonArray? =
        (this[key] as? JsonArray)

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

    private fun JsonObject.int(key: String, default: Int = 0): Int =
        (this[key] as? JsonPrimitive)?.intOrNull ?: default

    private fun JsonObject.long(key: String, default: Long = 0L): Long =
        (this[key] as? JsonPrimitive)?.longOrNull ?: default

    private suspend fun getJson(url: String, queryParams: Map<String, String> = emptyMap()): JsonObject? =
        withContext(Dispatchers.IO) {
            httpClient.awaitInitialCookies()
            val urlBuilder = url.toHttpUrl().newBuilder()
            queryParams.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }
            val request = Request.Builder().url(urlBuilder.build()).get().build()
            httpClient.okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful || body.isBlank()) return@withContext null
                runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            }
        }

    private suspend fun postFormJson(url: String, formParams: Map<String, String>): JsonObject? =
        withContext(Dispatchers.IO) {
            httpClient.awaitInitialCookies()
            val bodyBuilder = FormBody.Builder()
            formParams.forEach { (k, v) -> bodyBuilder.add(k, v) }
            val request = Request.Builder()
                .url(url)
                .post(bodyBuilder.build())
                .build()
            httpClient.okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful || body.isBlank()) return@withContext null
                runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            }
        }

    suspend fun ensureBuvid() {
        val current = userPreferences.currentSettings()
        if (current.buvid3.isNotBlank() && current.buvid4.isNotBlank()) {
            httpClient.putBuvid(current.buvid3, current.buvid4)
            return
        }
        runCatching {
            val root = getJson("https://api.bilibili.com/x/frontend/finger/spi") ?: return
            val data = root.obj("data") ?: return
            val b3 = data.str("b_3")
            val b4 = data.str("b_4")
            if (b3.isNotBlank() || b4.isNotBlank()) {
                httpClient.putBuvid(b3, b4)
                userPreferences.updateAuthCookies(buvid3 = b3, buvid4 = b4)
            }
        }
    }

    suspend fun fetchWbiKeys(forceRefresh: Boolean = false): Pair<String, String>? {
        val now = System.currentTimeMillis()
        if (!forceRefresh &&
            cachedImgKey.isNotBlank() &&
            cachedSubKey.isNotBlank() &&
            now - wbiKeysFetchedAtMs < 30 * 60 * 1000L
        ) {
            return cachedImgKey to cachedSubKey
        }
        return runCatching {
            val root = getJson("https://api.bilibili.com/x/web-interface/nav") ?: return null
            val data = root.obj("data") ?: return null

            // Sync user profile if logged in
            val isLogin = (data["isLogin"] as? JsonPrimitive)?.contentOrNull == "true"
            if (isLogin) {
                val uname = data.str("uname")
                val face = normalizeHttpsUrl(data.str("face"))
                if (uname.isNotBlank()) {
                    userPreferences.updateUserProfile(uname, face)
                }
            }

            val wbiImg = data.obj("wbi_img") ?: return null
            val imgKey = extractWbiKey(wbiImg.str("img_url"))
            val subKey = extractWbiKey(wbiImg.str("sub_url"))
            if (imgKey.isNotBlank() && subKey.isNotBlank()) {
                cachedImgKey = imgKey
                cachedSubKey = subKey
                wbiKeysFetchedAtMs = now
                imgKey to subKey
            } else {
                null
            }
        }.getOrNull()
    }

    private fun extractWbiKey(url: String): String {
        val fileName = url.substringAfterLast('/')
        return fileName.substringBefore('.')
    }

    suspend fun fetchCurrentUser(): UserAccountInfo? {
        return runCatching {
            val root = getJson("https://api.bilibili.com/x/web-interface/nav") ?: return null
            val data = root.obj("data") ?: return null
            val isLogin = (data["isLogin"] as? JsonPrimitive)?.contentOrNull == "true"
            if (!isLogin) return null
            val mid = data.long("mid")
            val uname = data.str("uname")
            val face = normalizeHttpsUrl(data.str("face"))
            if (uname.isNotBlank()) {
                userPreferences.updateUserProfile(uname, face)
            }
            UserAccountInfo(mid = mid, uname = uname, faceUrl = face)
        }.getOrNull()
    }

    suspend fun fetchHomeFeed(freshIdx: Int = 1): FeedResult {
        ensureBuvid()
        val result = runCatching {
            val keys = fetchWbiKeys()
            val baseParams = mapOf(
                "ps" to "14",
                "fresh_idx" to freshIdx.toString(),
                "fresh_idx_1h" to freshIdx.toString(),
                "feed_version" to "V8",
                "y_num" to "4",
                "fresh_type" to "4",
                "brush" to "1",
                "fetch_row" to "1"
            )
            val signedParams = if (keys != null) {
                WbiSigner.signParams(baseParams, keys.first, keys.second)
            } else {
                baseParams
            }
            val root = getJson(
                "https://api.bilibili.com/x/web-interface/wbi/index/top/feed/rcmd",
                signedParams
            ) ?: return@runCatching null

            if (root.int("code", -1) != 0) return@runCatching null
            val list = root.obj("data")?.arr("item") ?: return@runCatching null

            val videos = list.mapNotNull { elem ->
                val item = elem as? JsonObject ?: return@mapNotNull null
                val bvid = item.str("bvid")
                val title = item.str("title")
                if (bvid.isBlank() || title.isBlank()) return@mapNotNull null
                val owner = item.obj("owner")
                val stat = item.obj("stat")
                VideoCardItem(
                    bvid = bvid,
                    aid = item.long("id"),
                    cid = item.long("cid"),
                    title = title,
                    coverUrl = normalizeHttpsUrl(item.str("pic")),
                    authorName = owner?.str("name").orEmpty().ifBlank { "UP主" },
                    authorFace = normalizeHttpsUrl(owner?.str("face")),
                    durationSec = item.int("duration"),
                    viewCount = stat?.long("view") ?: 0L,
                    danmakuCount = stat?.long("danmaku") ?: 0L
                )
            }.distinctBy { it.bvid }
            videos.takeIf { it.isNotEmpty() }
        }.getOrNull()

        return if (result != null) {
            FeedResult(items = result, isDemoFallback = false)
        } else {
            FeedResult(
                items = DemoFeedFixtures.demoVideos,
                isDemoFallback = true,
                notice = "当前展示离线/兜底演示流（可在「我的」扫码登录或下拉重试 B 站推荐）"
            )
        }
    }

    private fun parseStandardVideoItem(item: JsonObject): VideoCardItem? {
        val bvid = item.str("bvid")
        val title = item.str("title")
        if (bvid.isBlank() || title.isBlank()) return null
        val owner = item.obj("owner")
        val stat = item.obj("stat")
        return VideoCardItem(
            bvid = bvid,
            aid = item.long("aid").takeIf { it > 0L } ?: item.long("id"),
            cid = item.long("cid"),
            title = title,
            coverUrl = normalizeHttpsUrl(item.str("pic")),
            authorName = owner?.str("name").orEmpty().ifBlank { "UP主" },
            authorFace = normalizeHttpsUrl(owner?.str("face")),
            durationSec = item.int("duration"),
            viewCount = stat?.long("view") ?: 0L,
            danmakuCount = stat?.long("danmaku") ?: 0L
        )
    }

    suspend fun fetchPopularFeed(page: Int = 1): FeedResult {
        ensureBuvid()
        val result = runCatching {
            val root = getJson(
                "https://api.bilibili.com/x/web-interface/popular",
                mapOf("pn" to page.toString(), "ps" to "20")
            ) ?: return@runCatching null
            if (root.int("code", -1) != 0) return@runCatching null
            val list = root.obj("data")?.arr("list") ?: return@runCatching null
            val videos = list.mapNotNull { elem ->
                (elem as? JsonObject)?.let(::parseStandardVideoItem)
            }.distinctBy { it.bvid }
            videos.takeIf { it.isNotEmpty() }
        }.getOrNull()

        return if (result != null) {
            FeedResult(items = result, isDemoFallback = false)
        } else {
            FeedResult(
                items = DemoFeedFixtures.demoVideos.reversed(),
                isDemoFallback = true,
                notice = "热门列表暂不可用，当前展示演示内容"
            )
        }
    }

    suspend fun fetchRankingFeed(): FeedResult {
        ensureBuvid()
        val result = runCatching {
            val keys = fetchWbiKeys()
            val baseParams = mapOf("rid" to "0", "type" to "all")
            val signedParams = if (keys != null) {
                WbiSigner.signParams(baseParams, keys.first, keys.second)
            } else {
                baseParams
            }
            val root = getJson(
                "https://api.bilibili.com/x/web-interface/ranking/v2",
                signedParams
            ) ?: return@runCatching null
            if (root.int("code", -1) != 0) return@runCatching null
            val list = root.obj("data")?.arr("list") ?: return@runCatching null
            val videos = list.mapNotNull { elem ->
                (elem as? JsonObject)?.let(::parseStandardVideoItem)
            }.distinctBy { it.bvid }
            videos.takeIf { it.isNotEmpty() }
        }.getOrNull()

        return if (result != null) {
            FeedResult(items = result, isDemoFallback = false)
        } else {
            FeedResult(
                items = DemoFeedFixtures.demoVideos,
                isDemoFallback = true,
                notice = "全站排行榜暂不可用，当前展示演示内容"
            )
        }
    }

    suspend fun fetchRelatedVideos(bvid: String): List<VideoCardItem> {
        if (bvid.startsWith("DEMO")) {
            return DemoFeedFixtures.demoVideos.filter { it.bvid != bvid }
        }
        return runCatching {
            val root = getJson(
                "https://api.bilibili.com/x/web-interface/archive/related",
                mapOf("bvid" to bvid)
            ) ?: return emptyList()
            if (root.int("code", -1) != 0) return emptyList()
            val list = root.arr("data") ?: return emptyList()
            list.mapNotNull { elem ->
                (elem as? JsonObject)?.let(::parseStandardVideoItem)
            }.distinctBy { it.bvid }.take(15)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchVideoDetail(bvid: String): VideoDetail? {
        if (bvid.startsWith("DEMO")) {
            val demo = DemoFeedFixtures.demoVideos.firstOrNull { it.bvid == bvid } ?: return null
            return VideoDetail(
                bvid = demo.bvid,
                aid = demo.aid,
                cid = demo.cid,
                title = demo.title,
                description = "HyperBili v0.1.0 演示模式视频：支持一镜到底展开、全屏横竖屏切换与滚动弹幕预览。",
                coverUrl = demo.coverUrl,
                authorName = demo.authorName,
                authorFace = demo.authorFace,
                viewCount = demo.viewCount,
                danmakuCount = demo.danmakuCount,
                likeCount = 3_420L,
                coinCount = 1_180L,
                favoriteCount = 2_050L,
                durationSec = demo.durationSec
            )
        }
        return runCatching {
            val root = getJson(
                "https://api.bilibili.com/x/web-interface/view",
                mapOf("bvid" to bvid)
            ) ?: return null
            if (root.int("code", -1) != 0) return null
            val data = root.obj("data") ?: return null
            val owner = data.obj("owner")
            val stat = data.obj("stat")
            VideoDetail(
                bvid = data.str("bvid").ifBlank { bvid },
                aid = data.long("aid"),
                cid = data.long("cid"),
                title = data.str("title"),
                description = data.str("desc"),
                coverUrl = normalizeHttpsUrl(data.str("pic")),
                authorName = owner?.str("name").orEmpty().ifBlank { "UP主" },
                authorFace = normalizeHttpsUrl(owner?.str("face")),
                viewCount = stat?.long("view") ?: 0L,
                danmakuCount = stat?.long("danmaku") ?: 0L,
                likeCount = stat?.long("like") ?: 0L,
                coinCount = stat?.long("coin") ?: 0L,
                favoriteCount = stat?.long("favorite") ?: 0L,
                durationSec = data.int("duration")
            )
        }.getOrNull()
    }

    suspend fun fetchPlayUrl(
        bvid: String,
        cid: Long,
        qn: Int = 80,
        demoStreamUrl: String = ""
    ): PlayStreamInfo? {
        if (bvid.startsWith("DEMO") && demoStreamUrl.isNotBlank()) {
            return PlayStreamInfo(videoUrl = demoStreamUrl, audioUrl = null, quality = qn, isDash = false)
        }
        ensureBuvid()
        val keys = fetchWbiKeys()

        // 1. Try DASH (fnval = 16)
        val dashStream = runCatching {
            val baseParams = mapOf(
                "bvid" to bvid,
                "cid" to cid.toString(),
                "qn" to qn.toString(),
                "fnval" to "16",
                "fnver" to "0",
                "fourk" to "1"
            )
            val params = if (keys != null) {
                WbiSigner.signParams(baseParams, keys.first, keys.second)
            } else {
                baseParams
            }
            val root = getJson("https://api.bilibili.com/x/player/wbi/playurl", params)
                ?: return@runCatching null
            if (root.int("code", -1) != 0) return@runCatching null
            val data = root.obj("data") ?: return@runCatching null
            val dash = data.obj("dash") ?: return@runCatching null
            val videos = dash.arr("video")?.mapNotNull { it as? JsonObject }.orEmpty()
            val audios = dash.arr("audio")?.mapNotNull { it as? JsonObject }.orEmpty()

            val eligibleVideos = videos.filter { it.int("id") <= qn }
            val targetId = eligibleVideos.maxOfOrNull { it.int("id") } ?: videos.maxOfOrNull { it.int("id") }
            val sameQualityVideos = if (targetId != null) {
                videos.filter { it.int("id") == targetId }
            } else {
                videos
            }
            // Prefer AVC (7) then HEVC (12) over AV1 (13) for wide Android hardware decode compatibility
            val chosenVideo = sameQualityVideos.firstOrNull { it.int("codecid") == 7 }
                ?: sameQualityVideos.firstOrNull { it.int("codecid") == 12 }
                ?: sameQualityVideos.firstOrNull()
                ?: videos.firstOrNull()
            val chosenAudio = audios.firstOrNull()
            val vUrl = normalizeHttpsUrl(chosenVideo?.str("baseUrl")?.ifBlank { chosenVideo.str("base_url") })
            val aUrl = normalizeHttpsUrl(chosenAudio?.str("baseUrl")?.ifBlank { chosenAudio.str("base_url") })

            if (vUrl.isNotBlank() && aUrl.isNotBlank()) {
                PlayStreamInfo(
                    videoUrl = vUrl,
                    audioUrl = aUrl,
                    quality = chosenVideo?.int("id") ?: qn,
                    isDash = true
                )
            } else {
                null
            }
        }.getOrNull()

        if (dashStream != null) return dashStream

        // 2. Fallback to progressive MP4 (fnval = 1)
        return runCatching {
            val baseParams = mapOf(
                "bvid" to bvid,
                "cid" to cid.toString(),
                "qn" to qn.toString(),
                "fnval" to "1",
                "fnver" to "0",
                "platform" to "html5"
            )
            val params = if (keys != null) {
                WbiSigner.signParams(baseParams, keys.first, keys.second)
            } else {
                baseParams
            }
            val root = getJson("https://api.bilibili.com/x/player/wbi/playurl", params)
                ?: return@runCatching null
            if (root.int("code", -1) != 0) return@runCatching null
            val data = root.obj("data") ?: return@runCatching null
            val durl = data.arr("durl")?.firstOrNull() as? JsonObject ?: return@runCatching null
            val url = normalizeHttpsUrl(durl.str("url"))
            if (url.isNotBlank()) {
                PlayStreamInfo(videoUrl = url, audioUrl = null, quality = data.int("quality", qn), isDash = false)
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun fetchDanmaku(cid: Long, isDemo: Boolean = false): List<DanmakuItem> {
        if (isDemo || cid <= 0L) return DemoFeedFixtures.demoDanmaku
        return withContext(Dispatchers.IO) {
            httpClient.awaitInitialCookies()
            runCatching {
                val request = Request.Builder()
                    .url("https://api.bilibili.com/x/v1/dm/list.so?oid=$cid")
                    .get()
                    .build()
                val rawBytes = httpClient.okHttpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext emptyList()
                    resp.body?.bytes() ?: return@withContext emptyList()
                }
                val xmlString = inflateRawDeflate(rawBytes)
                parseDanmakuXml(xmlString)
            }.getOrDefault(emptyList())
        }
    }

    private fun inflateRawDeflate(compressed: ByteArray): String {
        val inflater = Inflater(true) // RFC-1951 raw deflate (nowrap = true)
        return try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream(compressed.size * 2)
            val buffer = ByteArray(4096)
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count > 0) {
                    out.write(buffer, 0, count)
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    break
                }
            }
            out.toString(Charsets.UTF_8.name())
        } catch (_: Exception) {
            String(compressed, Charsets.UTF_8)
        } finally {
            inflater.end()
        }
    }

    private fun parseDanmakuXml(xml: String): List<DanmakuItem> {
        if (xml.isBlank()) return emptyList()
        val result = ArrayList<DanmakuItem>()
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "d") {
                val pAttr = parser.getAttributeValue(null, "p").orEmpty()
                val text = runCatching { parser.nextText() }.getOrDefault("").trim()
                if (text.isNotEmpty() && pAttr.isNotEmpty()) {
                    val parts = pAttr.split(',')
                    val timeSec = parts.getOrNull(0)?.toFloatOrNull() ?: 0f
                    val mode = parts.getOrNull(1)?.toIntOrNull() ?: 1
                    val colorInt = parts.getOrNull(3)?.toIntOrNull() ?: 0xFFFFFF
                    result.add(
                        DanmakuItem(
                            timeSec = timeSec,
                            mode = mode,
                            colorInt = colorInt,
                            text = text
                        )
                    )
                }
            }
            eventType = parser.next()
        }
        return result.sortedBy { it.timeSec }
    }

    suspend fun fetchReplies(aid: Long, isDemo: Boolean = false): List<ReplyItem> {
        if (isDemo || aid <= 0L) return DemoFeedFixtures.demoReplies
        return runCatching {
            val root = getJson(
                "https://api.bilibili.com/x/v2/reply",
                mapOf(
                    "type" to "1",
                    "oid" to aid.toString(),
                    "sort" to "2",
                    "ps" to "20",
                    "pn" to "1"
                )
            ) ?: return emptyList()
            if (root.int("code", -1) != 0) return emptyList()
            val replies = root.obj("data")?.arr("replies") ?: return emptyList()
            replies.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val member = obj.obj("member")
                val content = obj.obj("content")
                val msg = content?.str("message").orEmpty().trim()
                if (msg.isBlank()) return@mapNotNull null
                ReplyItem(
                    rpid = obj.long("rpid"),
                    uname = member?.str("uname").orEmpty().ifBlank { "B站用户" },
                    avatarUrl = normalizeHttpsUrl(member?.str("avatar")),
                    message = msg,
                    likeCount = obj.long("like"),
                    ctimeSec = obj.long("ctime")
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchHotSearch(): List<HotKeyword> {
        return runCatching {
            val root = getJson(
                "https://api.bilibili.com/x/web-interface/search/square",
                mapOf("limit" to "12")
            ) ?: return emptyList()
            if (root.int("code", -1) != 0) return emptyList()
            val list = root.obj("data")?.obj("trending")?.arr("list") ?: return emptyList()
            list.mapNotNull { elem ->
                val item = elem as? JsonObject ?: return@mapNotNull null
                val keyword = item.str("keyword")
                val showName = item.str("show_name").ifBlank { keyword }
                if (keyword.isBlank()) return@mapNotNull null
                HotKeyword(
                    keyword = keyword,
                    showName = showName,
                    iconUrl = normalizeHttpsUrl(item.str("icon"))
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun searchVideos(keyword: String, page: Int = 1): List<VideoCardItem> {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return emptyList()
        ensureBuvid()
        return runCatching {
            val keys = fetchWbiKeys()
            val baseParams = mapOf(
                "search_type" to "video",
                "keyword" to trimmed,
                "page" to page.toString()
            )
            val params = if (keys != null) {
                WbiSigner.signParams(baseParams, keys.first, keys.second)
            } else {
                baseParams
            }
            val root = getJson(
                "https://api.bilibili.com/x/web-interface/wbi/search/type",
                params
            ) ?: return emptyList()
            if (root.int("code", -1) != 0) return emptyList()
            val results = root.obj("data")?.arr("result") ?: return emptyList()
            results.mapNotNull { elem ->
                val item = elem as? JsonObject ?: return@mapNotNull null
                val bvid = item.str("bvid")
                val title = stripHtmlTags(item.str("title"))
                if (bvid.isBlank() || title.isBlank()) return@mapNotNull null
                VideoCardItem(
                    bvid = bvid,
                    aid = item.long("aid"),
                    cid = 0L,
                    title = title,
                    coverUrl = normalizeHttpsUrl(item.str("pic")),
                    authorName = item.str("author").ifBlank { "UP主" },
                    durationSec = parseDurationText(item.str("duration")),
                    viewCount = item.long("play"),
                    danmakuCount = item.long("video_review")
                )
            }.distinctBy { it.bvid }
        }.getOrDefault(emptyList())
    }

    private fun parseDurationText(text: String): Int {
        val parts = text.split(':').mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }

    suspend fun generateQrCode(): QrSession? {
        return runCatching {
            val root = getJson(
                "https://passport.bilibili.com/x/passport-login/web/qrcode/generate"
            ) ?: return null
            if (root.int("code", -1) != 0) return null
            val data = root.obj("data") ?: return null
            val url = data.str("url")
            val key = data.str("qrcode_key")
            if (url.isNotBlank() && key.isNotBlank()) {
                QrSession(url = url, qrcodeKey = key)
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun pollQrCode(qrcodeKey: String): QrPollResult {
        return runCatching {
            val root = getJson(
                "https://passport.bilibili.com/x/passport-login/web/qrcode/poll",
                mapOf("qrcode_key" to qrcodeKey)
            ) ?: return QrPollResult(QrPollStatus.ERROR, "网络请求失败")
            val data = root.obj("data")
                ?: return QrPollResult(QrPollStatus.ERROR, "响应数据异常")
            val statusCode = data.int("code", -1)
            val msg = data.str("message")
            when (statusCode) {
                86101 -> QrPollResult(QrPollStatus.WAITING_SCAN, "请使用哔哩哔哩 App 扫码")
                86090 -> QrPollResult(QrPollStatus.SCANNED_UNCONFIRMED, "已扫码，请在手机上确认登录")
                86038 -> QrPollResult(QrPollStatus.EXPIRED, "二维码已失效，请点击刷新")
                0 -> {
                    // Cookies are automatically captured by BiliHttpClient CookieJar from Set-Cookie
                    // Also parse URL query parameters as a fallback if present
                    val loginUrl = data.str("url")
                    if (loginUrl.isNotBlank()) {
                        runCatching {
                            val parsed = loginUrl.toHttpUrl()
                            val sessdata = parsed.queryParameter("SESSDATA")
                            val biliJct = parsed.queryParameter("bili_jct")
                            val dedeUserId = parsed.queryParameter("DedeUserID")
                            httpClient.putAuthCookies(
                                sessdata = sessdata,
                                biliJct = biliJct,
                                dedeUserId = dedeUserId
                            )
                            userPreferences.updateAuthCookies(
                                sessdata = sessdata,
                                biliJct = biliJct,
                                dedeUserId = dedeUserId
                            )
                        }
                    }
                    fetchCurrentUser()
                    QrPollResult(QrPollStatus.SUCCESS, "登录成功")
                }
                else -> QrPollResult(QrPollStatus.ERROR, msg.ifBlank { "未知状态 ($statusCode)" })
            }
        }.getOrElse {
            QrPollResult(QrPollStatus.ERROR, "轮询异常：${it.message ?: "请检查网络"}")
        }
    }

    private suspend fun requireCsrf(): String? {
        val prefs = userPreferences.currentSettings()
        if (!prefs.isLoggedIn) return null
        return prefs.biliJct.ifBlank { httpClient.getCookieValue("bili_jct") }
            .takeIf { it.isNotBlank() }
    }

    suspend fun likeVideo(aid: Long, like: Boolean = true): ActionResult {
        val csrf = requireCsrf() ?: return ActionResult(false, "请先扫码登录")
        return runCatching {
            val root = postFormJson(
                "https://api.bilibili.com/x/web-interface/archive/like",
                mapOf(
                    "aid" to aid.toString(),
                    "like" to if (like) "1" else "2",
                    "csrf" to csrf
                )
            ) ?: return ActionResult(false, "网络错误")
            val code = root.int("code", -1)
            when (code) {
                0 -> ActionResult(true, if (like) "点赞成功" else "已取消点赞")
                65006 -> ActionResult(true, "已经点过赞啦")
                else -> ActionResult(false, root.str("message").ifBlank { "操作失败 ($code)" })
            }
        }.getOrElse { ActionResult(false, "点赞失败") }
    }

    suspend fun coinVideo(aid: Long, multiply: Int = 1): ActionResult {
        val csrf = requireCsrf() ?: return ActionResult(false, "请先扫码登录")
        return runCatching {
            val root = postFormJson(
                "https://api.bilibili.com/x/web-interface/coin/add",
                mapOf(
                    "aid" to aid.toString(),
                    "multiply" to multiply.coerceIn(1, 2).toString(),
                    "select_like" to "1",
                    "csrf" to csrf
                )
            ) ?: return ActionResult(false, "网络错误")
            val code = root.int("code", -1)
            when (code) {
                0 -> ActionResult(true, "投币成功")
                34005 -> ActionResult(true, "已达到投币上限")
                else -> ActionResult(false, root.str("message").ifBlank { "投币失败 ($code)" })
            }
        }.getOrElse { ActionResult(false, "投币失败") }
    }

    suspend fun favVideo(aid: Long): ActionResult {
        val csrf = requireCsrf() ?: return ActionResult(false, "请先扫码登录")
        val prefs = userPreferences.currentSettings()
        val mid = prefs.dedeUserId.ifBlank { httpClient.getCookieValue("DedeUserID") }
        if (mid.isBlank()) return ActionResult(false, "请先扫码登录")

        return runCatching {
            // Find user's default favorite folder ID
            val folderRoot = getJson(
                "https://api.bilibili.com/x/v3/fav/folder/created/list-all",
                mapOf("up_mid" to mid)
            ) ?: return ActionResult(false, "无法获取默认收藏夹")
            val firstFolder = folderRoot.obj("data")?.arr("list")?.firstOrNull() as? JsonObject
            val mediaId = firstFolder?.long("id") ?: 0L
            if (mediaId <= 0L) return ActionResult(false, "未找到默认收藏夹")

            val root = postFormJson(
                "https://api.bilibili.com/x/v3/fav/resource/deal",
                mapOf(
                    "rid" to aid.toString(),
                    "type" to "2",
                    "add_media_ids" to mediaId.toString(),
                    "csrf" to csrf
                )
            ) ?: return ActionResult(false, "网络错误")
            val code = root.int("code", -1)
            if (code == 0) {
                ActionResult(true, "已加入默认收藏夹")
            } else {
                ActionResult(false, root.str("message").ifBlank { "收藏失败 ($code)" })
            }
        }.getOrElse { ActionResult(false, "收藏失败") }
    }
}
