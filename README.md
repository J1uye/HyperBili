# HyperBili

一款基于 **Android 原生 Kotlin + Jetpack Compose** 构建的纯净第三方哔哩哔哩（B 站）客户端。围绕 **HyperOS 澎湃设计语言（Miuix）**、**Haze 液态玻璃渐进模糊** 与 **SharedView 一镜到底无缝转场** 打造，注重视觉通透感、轻盈动效与日常流畅刷番看视频体验。

---

## ✨ 设计亮点与功能（`v0.2.0`）

- **纯净信息分布（参考 BiliPai 架构）**：
  - **三主 Tab 悬浮液态玻璃底栏**：底部精简为 `首页` / `热门` / `我的`，采用 Haze 实时背景模糊 + 半透明高光描边，悬浮轻盈。
  - **顶部渐进模糊搜索导航**：左侧圆形头像入口（一键扫码/直达个人中心）、中间圆角热搜胶囊、右侧刷新按钮，下方联动 `推荐` / `热门` / `排行榜` 频道切换。
  - **双列超椭圆卡片与长按快捷菜单**：`16:10` 封面底部渐变压播放量、弹幕数与时长角标；长按任意卡片支持立即播放或一键复制 BV 号。
- **SharedView 一镜到底动效（按 SharedViewDemo 规范重制）**：
  - 采用双层 `sharedBounds` + `sharedElement` 与临界弹簧物理参数（`dampingRatio = 0.86f, stiffness = 420f`），卡片圆角平滑形变展开为播放页，返回时精准落回原滚动位置。
  - 支持竖屏播放区域**跟手下拉缩放退场**与 Android 14/15 **预测性侧滑返回**预览，并内置金标联盟 `SharedView Kit` 系统 Facade 运行时探测与双层兼容桥接。
- **上下双 Tab 播放页与 Media3 引擎**：
  - 上半屏接入 AndroidX Media3（ExoPlayer + OkHttpDataSource），支持 DASH 音画合并（`MergingMediaSource`）与 MP4 兜底、横竖屏全屏切换、进度拖拽及 Canvas 滚动弹幕渲染。
  - 下半屏分栏为 **「简介」**（UP 主信息、可展开简介、紧凑点赞/投币/收藏/复制 BV 与相关推荐切播）和 **「评论」** 独立视图。
- **个人中心与澎湃分组设置**：
  - 独立「我的」个人中心（扫码登录、4 宫格快捷入口、主题与引擎概览），联动二级 **Miuix 分组设置**（跟随系统 / 浅色 / 深色模式、澎湃蓝 / 哔哩粉 / 松石绿 / 星夜紫 4 套种子色、Haze 模糊强度、清晰度与弹幕偏好）。

---

## 📦 使用的 GitHub 开源库

以下为本项目直接集成使用的开源依赖库（版本统一定义于 [gradle/libs.versions.toml](gradle/libs.versions.toml)）：

| 开源库 | GitHub 仓库 | 本项目用途 |
| --- | --- | --- |
| **Miuix** (`0.9.3`) | [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) | HyperOS 澎湃设计主题（`MiuixTheme` / `ThemeController`）、`Card`、分组偏好组件与 `miuix-squircle` 超椭圆几何形状 |
| **Haze** (`2.2.0`) | [chrisbanes/haze](https://github.com/chrisbanes/haze) | 硬件加速实时背景模糊（`haze` / `haze-blur` / `haze-glass`）、顶栏垂直渐进模糊与悬浮底栏液态玻璃质感 |
| **AndroidX Media3** (`1.11.1`) | [androidx/media](https://github.com/androidx/media) | ExoPlayer 音视频播放、OkHttp 自定义请求头数据源及 DASH 音画合并播放管线 |
| **Coil 3** (`3.6.3`) | [coil-kt/coil](https://github.com/coil-kt/coil) | Compose 异步图片加载、B 站封面防盗链请求头注入与磁盘/内存缓存 |
| **OkHttp** (`5.5.1`) | [square/okhttp](https://github.com/square/okhttp) | 高性能 HTTP/HTTPS 网络栈、Cookie 持久化拦截与请求头管理 |
| **Kotlin & Compiler Plugins** (`2.4.21`) | [JetBrains/kotlin](https://github.com/JetBrains/kotlin) | Kotlin 语言工具链、Compose Compiler 插件与 Serialization 编译期插件 |
| **Kotlinx Serialization** (`1.13.0`) | [Kotlin/kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | 零反射 JSON 解析（WBI 接口、推荐流、详情、评论与扫码数据） |
| **Kotlinx Coroutines** (`1.10.2`) | [Kotlin/kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | 异步网络请求、扫码轮询与弹幕时钟协程调度 |
| **ZXing Core** (`3.5.4`) | [zxing/zxing](https://github.com/zxing/zxing) | 本地生成 B 站登录二维码位图，无需依赖外部二维码图片接口 |
| **AndroidX Jetpack** | [androidx/androidx](https://github.com/androidx/androidx) | Jetpack Compose BOM (`2026.08.00`)、`SharedTransitionLayout`、Navigation Compose、DataStore Preferences、Activity Compose (`PredictiveBackHandler`) 与 Lifecycle |

---

## 🙏 设计参考与开源致谢

`HyperBili` 为独立原创工程，在界面交互、视觉质感、转场标准与 B 站协议接入上深度受益于以下开源项目，特此致谢：

- [jay3-yy/BiliPai](https://github.com/jay3-yy/BiliPai) —— 纯净客户端架构、液态玻璃界面分布与一镜到底交互灵感参考
- [bggRGjQaUbCoE/PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus) —— 功能设计与部分 B 站接口调用思路参考
- [SocialSisterYi/bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect) —— B 站 Web 端公开接口、WBI 签名算法与扫码登录协议文档
- [itgsa_sharedviewkit/SharedViewDemo](https://gitee.com/itgsa_sharedviewkit/SharedViewDemo)（Gitee）—— 金标联盟 SharedView Kit 一镜到底无缝转场动画规范与系统能力探测标准参考
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) & [chrisbanes/haze](https://github.com/chrisbanes/haze) —— 澎湃风格底座与实时磨砂玻璃核心渲染支持

> **可选扩展**：如需在支持金标联盟的机型上叠加官方二进制 AAR，可将 `sharedview-kit-*.aar` 放入 `app/libs/` 目录（`app/build.gradle.kts` 已预置自动加载）。

---

## 🚀 使用 GitHub Desktop 提交与云端打包

本项目专为**零本地 Android 环境**优化，依赖 GitHub Actions 自动编译（AGP `9.5.0` + Gradle `9.6.0` + JDK 21）：

1. 打开 **GitHub Desktop**，在 `Changes` 面板确认改动，填写 Commit 标题后点击 **Commit to main**，再点右上角 **Push origin**。
2. 打开 GitHub 仓库网页 → **Actions → Build HyperBili Android APK**：
   - 每次推送到 `main` 会自动构建并在构建页底部 **Artifacts** 输出 `HyperBili-APKs`；
   - 点击 **Run workflow** 并填写 `tag`（如 `v0.2.0`），或直接推送 `v*` 标签，会自动创建 **GitHub Release** 并附上正式签名的 `app-release.apk`。
3. **正式签名 Secrets**（位于仓库 **Settings → Secrets and variables → Actions**）：
   - `SIGN_KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`
   - 未配置上述 4 项时，`assembleRelease` 会自动使用调试签名兜底，保证开箱即编。
