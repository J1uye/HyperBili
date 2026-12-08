package com.j1uye.hyperbili.ui.transition

/**
 * Compatibility bridge for the ITGSA SharedView Kit (金标联盟一镜到底系统级转场标准).
 *
 * Probes whether the device ROM provides the OEM system facade
 * (`com.androidex.animation.sharedview.ViewAnimationManager`).
 * When an official `sharedview-kit-*.aar` is placed in `app/libs/`, it can be bound here
 * while gracefully falling back to our Compose SharedView physics engine on unsupported ROMs.
 */
object SharedViewKitCompat {
    private const val SYSTEM_FACADE_CLASS = "com.androidex.animation.sharedview.ViewAnimationManager"

    val isSystemFacadeAvailable: Boolean by lazy {
        runCatching {
            Class.forName(SYSTEM_FACADE_CLASS)
            true
        }.getOrDefault(false)
    }

    fun statusSummary(): String = if (isSystemFacadeAvailable) {
        "已检测到系统级 SharedView Kit Facade（已启用双层协同）"
    } else {
        "当前 ROM 未推送系统 Facade（已自动启用 Compose SharedView 物理引擎）"
    }
}
