# HyperBili 项目架构蓝图（Android 原生 Jetpack Compose）

## 1. 项目定位与基本规范
- **应用名称**：`HyperBili`
- **Android 包名**：`com.j1uye.hyperbili`
- **项目根目录**：`D:\githubku\HyperBili`（独立原创工程，与 `D:\githubku\PiliYe` 完全隔离）
- **用户定位**：编程小白，本地不要求预装 Android Studio，依赖 **GitHub Desktop 提交 + GitHub Actions 云端自动构建 Release APK**。
- **版本号基线**：从 `v0.1.0` 起步，遵循语义化版本规范（`v主版本.次版本.修订号`）。

---

## 2. 核心技术栈与已验证依赖坐标
- **语言与构建**：Kotlin + Jetpack Compose + Gradle Kotlin DSL（Android MinSDK 26 / TargetSDK 35）
- **UI 组件与澎湃设计语言**（`compose-miuix-ui/miuix`）：
  - `top.yukonga.miuix.kmp:miuix-ui:0.9.3`
  - `top.yukonga.miuix.kmp:miuix-preference:0.9.3`
  - `top.yukonga.miuix.kmp:miuix-icons:0.9.3`
  - `top.yukonga.miuix.kmp:miuix-shapes:0.9.3`
- **实时渐进模糊与磨砂材质**（`chrisbanes/haze`）：
  - `dev.chrisbanes.haze:haze:2.2.0`
  - `dev.chrisbanes.haze:haze-blur:2.2.0`
  - `dev.chrisbanes.haze:haze-glass:2.2.0`
- **真·一镜到底共享元素转场**：Compose 原生 `SharedTransitionLayout` + `AnimatedContent` / Navigation Compose 共享元素
- **媒体播放与弹幕**：AndroidX **Media3 (`androidx.media3:media3-exoplayer` / `media3-ui`)**
- **图片加载与缓存**：Coil 3（`io.coil-kt.coil3:coil-compose` + `coil-network-okhttp`）
- **网络与签名**：OkHttp + Kotlinx Serialization（B 站 WBI 签名、Cookie 持久化 DataStore）

---

## 3. 第一期（`v0.1.0`）MVP 功能范围
1. **工程骨架与云端打包基建**：
   - 完整标准 Gradle Android 工程（含 `gradlew` / `gradle/wrapper/gradle-wrapper.properties` 与 `.gitignore`）；
   - `.github/workflows/build.yml`：支持手动触发 `workflow_dispatch`（可选填 `tag` 自动发布到 GitHub Releases，并兼容读取 `SIGN_KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD` 四项永久签名 Secrets）。
2. **Miuix + Haze 视觉底座**：
   - `MiuixTheme` 浅色/深色主题与多套种子色切换（澎湃蓝 / 哔哩粉 / 松石绿 / 星夜紫）；
   - 首页顶栏与悬浮胶囊底栏接入 `Haze` 实时渐进式模糊（`hazeSource` / `hazeEffect`）。
3. **首页推荐流 + 原生一镜到底进播放页**：
   - 双列超椭圆卡片推荐流（支持下拉刷新与分页加载）；
   - 点击视频卡片触发原生 `SharedTransitionLayout` **一镜到底无缝展开**进入播放页，返回时精准缩回原卡片位置。
4. **Media3 视频播放与基础互动**：
   - 流畅播放 B 站视频流（支持横竖屏切换、进度条拖拽、播放/暂停、弹幕渲染）；
   - 展示视频标题、UP 主、点赞/投币/收藏快捷按钮及评论列表。
5. **搜索与扫码登录**：
   - 搜索热词、关键词搜索视频；
   - B 站 TV/Web 二维码扫码登录与 Cookie 本地持久化，支持登录后点赞/投币/收藏。
6. **Miuix 分组设置页与关于页**：
   - 主题深浅模式、种子色、Haze 模糊强度、清晰度偏好与 `HyperBili` 关于页（含开源致谢）。

---

## 4. 开源合规与致谢清单
必须在 `README.md` 与应用「关于」页面中注明以下致谢与来源：
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)（HyperOS 澎湃 UI 组件库）
- [chrisbanes/haze](https://github.com/chrisbanes/haze)（实时背景渐进模糊与磨砂材质）
- [bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect)（B 站公开接口文档）
- [jay3-yy/BiliPai](https://github.com/jay3-yy/BiliPai)（一镜到底交互体验与纯净客户端灵感参考）
- [bggRGjQaUbCoE/PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus)（功能设计与部分接口思路参考）
