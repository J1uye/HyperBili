package com.j1uye.hyperbili.data.network

import com.j1uye.hyperbili.data.local.UserPreferences
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class BiliHttpClient(
    private val userPreferences: UserPreferences
) {
    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        const val BILI_REFERER = "https://www.bilibili.com/"
        const val BILI_ORIGIN = "https://www.bilibili.com"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cookieStore = ConcurrentHashMap<String, String>()
    private val initialCookiesLoaded = CompletableDeferred<Unit>()

    init {
        scope.launch {
            userPreferences.settingsFlow.collect { state ->
                // Only populate non-blank values from DataStore so an in-flight stale snapshot
                // can never wipe freshly captured login cookies; explicit logout uses clearAuthCookies().
                putIfNotBlank("SESSDATA", state.sessdata)
                putIfNotBlank("bili_jct", state.biliJct)
                putIfNotBlank("DedeUserID", state.dedeUserId)
                putIfNotBlank("buvid3", state.buvid3)
                putIfNotBlank("buvid4", state.buvid4)
                if (!initialCookiesLoaded.isCompleted) {
                    initialCookiesLoaded.complete(Unit)
                }
            }
        }
    }

    suspend fun awaitInitialCookies() {
        initialCookiesLoaded.await()
    }

    private fun putIfNotBlank(name: String, value: String?) {
        if (!value.isNullOrBlank()) {
            cookieStore[name] = value
        }
    }

    fun getCookieValue(name: String): String = cookieStore[name].orEmpty()

    fun clearAuthCookies() {
        cookieStore.remove("SESSDATA")
        cookieStore.remove("bili_jct")
        cookieStore.remove("DedeUserID")
    }

    fun putAuthCookies(
        sessdata: String? = null,
        biliJct: String? = null,
        dedeUserId: String? = null
    ) {
        putIfNotBlank("SESSDATA", sessdata)
        putIfNotBlank("bili_jct", biliJct)
        putIfNotBlank("DedeUserID", dedeUserId)
    }

    fun putBuvid(buvid3: String, buvid4: String) {
        putIfNotBlank("buvid3", buvid3)
        putIfNotBlank("buvid4", buvid4)
    }

    private fun isHostMatching(host: String, domain: String): Boolean =
        host.equals(domain, ignoreCase = true) || host.endsWith(".$domain", ignoreCase = true)

    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            if (!isHostMatching(url.host, "bilibili.com")) return
            var sessdata: String? = null
            var biliJct: String? = null
            var dedeUserId: String? = null
            var buvid3: String? = null
            var buvid4: String? = null

            for (cookie in cookies) {
                if (cookie.value.isNotBlank()) {
                    cookieStore[cookie.name] = cookie.value
                    when (cookie.name) {
                        "SESSDATA" -> sessdata = cookie.value
                        "bili_jct" -> biliJct = cookie.value
                        "DedeUserID" -> dedeUserId = cookie.value
                        "buvid3" -> buvid3 = cookie.value
                        "buvid4" -> buvid4 = cookie.value
                    }
                }
            }

            if (sessdata != null || biliJct != null || dedeUserId != null || buvid3 != null || buvid4 != null) {
                scope.launch {
                    userPreferences.updateAuthCookies(
                        sessdata = sessdata,
                        biliJct = biliJct,
                        dedeUserId = dedeUserId,
                        buvid3 = buvid3,
                        buvid4 = buvid4
                    )
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            if (!isHostMatching(url.host, "bilibili.com") && !isHostMatching(url.host, "bilivideo.com")) {
                return emptyList()
            }
            return cookieStore.entries.mapNotNull { (name, value) ->
                if (value.isBlank()) {
                    null
                } else {
                    Cookie.Builder()
                        .domain("bilibili.com")
                        .path("/")
                        .name(name)
                        .value(value)
                        .build()
                }
            }
        }
    }

    private val headerInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
        if (original.header("User-Agent") == null) {
            builder.header("User-Agent", DESKTOP_USER_AGENT)
        }
        if (original.header("Referer") == null) {
            builder.header("Referer", BILI_REFERER)
        }
        if (original.header("Origin") == null && original.method.equals("POST", ignoreCase = true)) {
            builder.header("Origin", BILI_ORIGIN)
        }
        chain.proceed(builder.build())
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .addInterceptor(headerInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
}
