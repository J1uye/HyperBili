package com.j1uye.hyperbili.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.j1uye.hyperbili.data.local.AppSettingsState
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

enum class SeedColorPreset(
    val key: String,
    val label: String,
    val color: Color
) {
    HYPER_BLUE(AppSettingsState.SEED_HYPER_BLUE, "澎湃蓝", Color(0xFF3482FF)),
    BILI_PINK(AppSettingsState.SEED_BILI_PINK, "哔哩粉", Color(0xFFFB7299)),
    TEAL_MINT(AppSettingsState.SEED_TEAL_MINT, "松石绿", Color(0xFF00BFA5)),
    STAR_PURPLE(AppSettingsState.SEED_STAR_PURPLE, "星夜紫", Color(0xFF7C4DFF));

    companion object {
        fun fromKey(key: String): SeedColorPreset =
            entries.firstOrNull { it.key == key } ?: HYPER_BLUE
    }
}

enum class ThemeMode(
    val key: String,
    val label: String
) {
    SYSTEM(AppSettingsState.THEME_SYSTEM, "跟随系统"),
    LIGHT(AppSettingsState.THEME_LIGHT, "浅色模式"),
    DARK(AppSettingsState.THEME_DARK, "深色模式");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

@Composable
fun HyperBiliTheme(
    themeModeKey: String,
    seedColorKey: String,
    content: @Composable () -> Unit
) {
    val themeMode = ThemeMode.fromKey(themeModeKey)
    val seedPreset = SeedColorPreset.fromKey(seedColorKey)

    val colorSchemeMode = when (themeMode) {
        ThemeMode.SYSTEM -> ColorSchemeMode.MonetSystem
        ThemeMode.LIGHT -> ColorSchemeMode.MonetLight
        ThemeMode.DARK -> ColorSchemeMode.MonetDark
    }

    val controller = remember(colorSchemeMode, seedPreset) {
        ThemeController(
            colorSchemeMode = colorSchemeMode,
            keyColor = seedPreset.color
        )
    }

    MiuixTheme(
        controller = controller,
        content = content
    )
}
