package com.j1uye.hyperbili.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.j1uye.hyperbili.BuildConfig
import com.j1uye.hyperbili.data.local.AppSettingsState
import com.j1uye.hyperbili.ui.theme.SeedColorPreset
import com.j1uye.hyperbili.ui.transition.SharedViewKitCompat
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ProfileScreen(
    settings: AppSettingsState,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var profileNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profileNotice) {
        if (!profileNotice.isNullOrBlank()) {
            delay(2000)
            profileNotice = null
        }
    }

    val activeSeed = SeedColorPreset.fromKey(settings.seedColorKey)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = topContentPadding + 8.dp,
                bottom = bottomContentPadding + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // BiliPai-style hero account card
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!settings.isLoggedIn) onOpenLogin() }
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)),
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
                                    imageVector = if (settings.isLoggedIn) Icons.Rounded.Person else Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.isLoggedIn) {
                                    settings.uname.ifBlank { "UID ${settings.dedeUserId}" }
                                } else {
                                    "点击扫码登录 B 站"
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (settings.isLoggedIn) {
                                    "UID ${settings.dedeUserId} · 已同步本地 Cookie"
                                } else {
                                    "登录后解锁个性化推荐与一键三连互动"
                                },
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }

                        if (settings.isLoggedIn) {
                            Text(
                                text = "退出",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFE53935),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFE53935).copy(alpha = 0.1f))
                                    .clickable(onClick = onLogout)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        } else {
                            Text(
                                text = "扫码",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
                                    .clickable(onClick = onOpenLogin)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 4-tile quick access grid
            item {
                SmallTitle(text = "常用功能")
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileQuickTile(
                            icon = Icons.Rounded.History,
                            label = "历史记录",
                            onClick = {
                                profileNotice = if (settings.isLoggedIn) {
                                    "观看历史模块将在下一版本接入"
                                } else {
                                    "请先扫码登录以同步云端历史记录"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickTile(
                            icon = Icons.Rounded.BookmarkBorder,
                            label = "我的收藏",
                            onClick = {
                                profileNotice = if (settings.isLoggedIn) {
                                    "默认收藏夹已与播放页联动，详情列表即将上线"
                                } else {
                                    "请先扫码登录以查看个人收藏夹"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickTile(
                            icon = Icons.Rounded.WatchLater,
                            label = "稍后再看",
                            onClick = {
                                profileNotice = "稍后再看队列将在下阶段接入"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickTile(
                            icon = Icons.Rounded.Download,
                            label = "离线缓存",
                            onClick = {
                                profileNotice = "本地离线缓存功能规划中"
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Visual & system status summary
            item {
                SmallTitle(text = "个性化与系统")
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ArrowPreference(
                            title = "外观、模糊与播放设置",
                            summary = "当前种子色：${activeSeed.label} · 偏好 ${qualityDisplayName(settings.preferredQuality)}",
                            onClick = onOpenSettings
                        )
                        ArrowPreference(
                            title = "一镜到底转场引擎",
                            summary = SharedViewKitCompat.statusSummary(),
                            onClick = onOpenAbout
                        )
                        ArrowPreference(
                            title = "关于 HyperBili",
                            summary = "v${BuildConfig.VERSION_NAME} · 开源组件与参考致谢清单",
                            onClick = onOpenAbout
                        )
                    }
                }
            }
        }

        if (!profileNotice.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomContentPadding + 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.88f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = profileNotice.orEmpty(),
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.surface
                )
            }
        }
    }
}

@Composable
private fun ProfileQuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

private fun qualityDisplayName(qn: Int): String = when (qn) {
    80 -> "1080P"
    64 -> "720P"
    else -> "480P"
}
