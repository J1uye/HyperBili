package com.j1uye.hyperbili.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.j1uye.hyperbili.BuildConfig
import com.j1uye.hyperbili.R
import com.j1uye.hyperbili.ui.transition.SharedViewKitCompat
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class OpenSourceCredit(
    val name: String,
    val description: String,
    val url: String
)

private val USED_OPEN_SOURCE_LIBS = listOf(
    OpenSourceCredit(
        name = "compose-miuix-ui/miuix",
        description = "HyperOS 澎湃 UI 组件与偏好设置库（v0.9.3）",
        url = "https://github.com/compose-miuix-ui/miuix"
    ),
    OpenSourceCredit(
        name = "chrisbanes/haze",
        description = "实时背景渐进模糊与液态玻璃材质（v2.2.0）",
        url = "https://github.com/chrisbanes/haze"
    ),
    OpenSourceCredit(
        name = "androidx/media",
        description = "AndroidX Media3 (ExoPlayer) 音画播放与 DASH 支持",
        url = "https://github.com/androidx/media"
    ),
    OpenSourceCredit(
        name = "coil-kt/coil",
        description = "Coil 3 异步图片加载与 OkHttp 缓存管线",
        url = "https://github.com/coil-kt/coil"
    ),
    OpenSourceCredit(
        name = "square/okhttp",
        description = "OkHttp 5 网络传输与 Cookie/Header 拦截管理",
        url = "https://github.com/square/okhttp"
    ),
    OpenSourceCredit(
        name = "Kotlin/kotlinx.serialization & coroutines",
        description = "Kotlinx JSON 序列化与协程异步调度框架",
        url = "https://github.com/Kotlin/kotlinx.serialization"
    ),
    OpenSourceCredit(
        name = "zxing/zxing",
        description = "本地扫码登录二维码生成核心库",
        url = "https://github.com/zxing/zxing"
    )
)

private val REFERENCE_CREDITS = listOf(
    OpenSourceCredit(
        name = "jay3-yy/BiliPai",
        description = "一镜到底交互体验、纯净界面分布与液态玻璃灵感参考",
        url = "https://github.com/jay3-yy/BiliPai"
    ),
    OpenSourceCredit(
        name = "bggRGjQaUbCoE/PiliPlus",
        description = "功能设计与部分接口思路参考",
        url = "https://github.com/bggRGjQaUbCoE/PiliPlus"
    ),
    OpenSourceCredit(
        name = "SocialSisterYi/bilibili-API-collect",
        description = "B 站公开接口与 WBI 签名规范文档",
        url = "https://github.com/SocialSisterYi/bilibili-API-collect"
    ),
    OpenSourceCredit(
        name = "itgsa_sharedviewkit/SharedViewDemo",
        description = "金标联盟 SharedView Kit 一镜到底动画规范与兼容标准参考",
        url = "https://gitee.com/itgsa_sharedviewkit/SharedViewDemo"
    )
)

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "关于 HyperBili",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_art),
                                contentDescription = "HyperBili",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "HyperBili",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · Android 原生 Jetpack Compose",
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "澎湃设计语言 · 液态玻璃模糊 · SharedView 一镜到底",
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = SharedViewKitCompat.statusSummary(),
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            item {
                SmallTitle(text = "使用的核心开源库")
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        USED_OPEN_SOURCE_LIBS.forEach { credit ->
                            ArrowPreference(
                                title = credit.name,
                                summary = credit.description,
                                onClick = { openExternalUrl(context, credit.url) }
                            )
                        }
                    }
                }
            }

            item {
                SmallTitle(text = "参考项目与开源致谢")
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        REFERENCE_CREDITS.forEach { credit ->
                            ArrowPreference(
                                title = credit.name,
                                summary = credit.description,
                                onClick = { openExternalUrl(context, credit.url) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}
