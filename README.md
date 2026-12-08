# HyperBili

Android 原生 Kotlin + Jetpack Compose 第三方 B 站客户端，基于 **Miuix** 澎湃设计语言、**Haze 2.x** 实时渐进模糊与 Compose 原生 **`SharedTransitionLayout` 一镜到底**转场体验打造。

## ✨ 核心特性（v0.1.0）
- **澎湃视觉底座**：基于 `Miuix` 0.9.3 与 `miuix-squircle` 超椭圆卡片，支持跟随系统 / 浅色 / 深色模式与 4 套种子色（澎湃蓝 / 哔哩粉 / 松石绿 / 星夜紫）。
- **实时渐进模糊**：基于 `Haze` 2.2.0 实现顶栏垂直渐进模糊与底部悬浮胶囊导航栏磨砂效果，支持在设置中自由调节强度。
- **原生一镜到底播放**：首页双列推荐流与搜索结果卡片点击后通过 `SharedTransitionLayout` 无缝展开进入播放页，返回时精准缩回原卡片位置。
- **Media3 视频播放与弹幕**：接入 AndroidX Media3（ExoPlayer + OkHttpDataSource），支持 DASH 音画合并（`MergingMediaSource`）与 MP4 兜底、进度拖拽、横竖屏全屏切换及 Canvas 滚动弹幕渲染。
- **搜索、扫码登录与互动**：支持全站热搜、WBI 签名视频搜索、本地 ZXing 生成登录二维码与自动轮询，以及登录后的点赞 / 投币 / 收藏。
- **零本地环境云端打包**：内置 GitHub Actions 工作流，使用 GitHub Desktop 推送代码即可自动编译 Debug / Release APK 并支持一键发版。

## 🚀 使用 GitHub Desktop 提交与云端打包指南
1. 打开 **GitHub Desktop**，将本地 `HyperBili` 文件夹发布/推送至你的 GitHub 仓库（`main` 分支）。
2. 进入 GitHub 仓库的 **Actions → Build HyperBili Android APK**，点击 **Run workflow**：
   - 留空 `tag`：仅打包并在本轮构建页的 **Artifacts** 中下载 `HyperBili-APKs`。
   - 填写 `tag`（如 `v0.1.0`）：自动打包并发布到仓库 **Releases** 页面。
3. **（可选）配置永久正式签名 Secrets**：
   在仓库 **Settings → Secrets and variables → Actions** 中新增以下 4 项 Repository Secrets：
   - `SIGN_KEYSTORE_BASE64`：你的 `.jks` 签名文件 Base64 编码字符串
   - `KEYSTORE_PASSWORD`：Keystore 密码
   - `KEY_ALIAS`：密钥别名
   - `KEY_PASSWORD`：密钥密码

   > 未配置上述 4 项 Secrets 时，`assembleRelease` 会自动兜底使用调试签名，确保首次打包开箱即用。

## 🙏 开源合规与致谢
本项目在设计、组件与接口协议上参考并使用了以下优秀开源项目，特此致谢：
- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)（HyperOS 澎湃 UI 组件库）
- [chrisbanes/haze](https://github.com/chrisbanes/haze)（实时背景渐进模糊与磨砂材质）
- [bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect)（B 站公开接口文档）
- [jay3-yy/BiliPai](https://github.com/jay3-yy/BiliPai)（一镜到底交互体验与纯净客户端灵感参考）
- [bggRGjQaUbCoE/PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus)（功能设计与部分接口思路参考）
