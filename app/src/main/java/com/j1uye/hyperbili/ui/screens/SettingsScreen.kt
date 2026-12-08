package com.j1uye.hyperbili.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.j1uye.hyperbili.BuildConfig
import com.j1uye.hyperbili.data.local.AppSettingsState
import com.j1uye.hyperbili.ui.theme.SeedColorPreset
import com.j1uye.hyperbili.ui.theme.ThemeMode
import com.j1uye.hyperbili.ui.transition.SharedViewKitCompat
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    onSelectThemeMode: (String) -> Unit,
    onSelectSeedColor: (String) -> Unit,
    onSelectHazeStrength: (Float) -> Unit,
    onSelectQuality: (Int) -> Unit,
    onToggleDanmaku: (Boolean) -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Standalone secondary top bar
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
                text = "设置与偏好",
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
            // Account card
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!settings.isLoggedIn) onOpenLogin() }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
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
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.isLoggedIn) {
                                    settings.uname.ifBlank { "UID ${settings.dedeUserId}" }
                                } else {
                                    "扫码登录 B 站账号"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (settings.isLoggedIn) {
                                    "已同步本地 Cookie · 支持点赞/投币/收藏"
                                } else {
                                    "点击生成二维码，扫码解锁个性化推荐与互动"
                                },
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }

                        if (settings.isLoggedIn) {
                            Text(
                                text = "退出",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE53935),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onLogout)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Visual Appearance
            item {
                SmallTitle(text = "外观与澎湃视觉")
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Theme Mode
                        Column {
                            Text(
                                text = "深浅色模式",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = settings.themeMode == mode.key
                                    ChoiceChip(
                                        label = mode.label,
                                        selected = selected,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onSelectThemeMode(mode.key) }
                                    )
                                }
                            }
                        }

                        // 4 Seed Colors
                        Column {
                            Text(
                                text = "主题种子色",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SeedColorPreset.entries.forEach { preset ->
                                    val selected = settings.seedColorKey == preset.key
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectSeedColor(preset.key) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(preset.color)
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(
                                                            width = 2.5.dp,
                                                            color = MiuixTheme.colorScheme.onSurface,
                                                            shape = CircleShape
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = preset.label,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = preset.label,
                                            fontSize = 11.sp,
                                            color = if (selected) {
                                                MiuixTheme.colorScheme.primary
                                            } else {
                                                MiuixTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Haze Blur Strength
                        Column {
                            Text(
                                text = "Haze 液态玻璃模糊强度",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val presets = listOf(
                                0f to "关闭",
                                0.35f to "柔和",
                                0.75f to "标准",
                                1.0f to "浓郁"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { (value, label) ->
                                    val selected = kotlin.math.abs(settings.hazeStrength - value) < 0.1f
                                    ChoiceChip(
                                        label = label,
                                        selected = selected,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onSelectHazeStrength(value) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Playback Preferences
            item {
                SmallTitle(text = "播放与弹幕")
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SwitchPreference(
                            title = "默认开启弹幕",
                            summary = "进入播放页时自动加载并显示滚动弹幕",
                            checked = settings.danmakuEnabled,
                            onCheckedChange = onToggleDanmaku
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "默认清晰度偏好",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val qualities = listOf(
                                80 to "1080P 高清",
                                64 to "720P 清晰",
                                32 to "480P 流畅"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                qualities.forEach { (qn, label) ->
                                    ChoiceChip(
                                        label = label,
                                        selected = settings.preferredQuality == qn,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onSelectQuality(qn) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SharedView & About
            item {
                SmallTitle(text = "转场与关于")
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ArrowPreference(
                            title = "SharedView 一镜到底能力探测",
                            summary = SharedViewKitCompat.statusSummary(),
                            onClick = onOpenAbout
                        )
                        ArrowPreference(
                            title = "关于 HyperBili",
                            summary = "版本 v${BuildConfig.VERSION_NAME} · 查看开源库与致谢清单",
                            onClick = onOpenAbout
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.surface
    }
    val textColor = if (selected) {
        MiuixTheme.colorScheme.onPrimary
    } else {
        MiuixTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            maxLines = 1
        )
    }
}
