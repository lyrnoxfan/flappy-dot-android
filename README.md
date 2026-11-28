<div align="center">

# 老雅快跳 · Android

原生 Android 整蛊小游戏，离线可玩。

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![minSdk](https://img.shields.io/badge/minSdk-28%20(Android%209%2B)-informational)](https://developer.android.com/)
[![Version](https://img.shields.io/badge/version-5.2.3-blue)](https://github.com/lyrnoxfan/flappy-dot-android)
[![Offline](https://img.shields.io/badge/offline-yes-success)](https://github.com/lyrnoxfan/flappy-dot-android)

</div>

## 简介

「老雅快跳」是一款轻量的整蛊向跳跃小游戏：点击屏幕让角色向上飞，穿过一道道墙缝，飞得越远、逃脱次数越多。本仓库是其 **Android 版本**，用原生 `WebView` 承载与网页版同源的本地游戏代码，玩法、手感与画面保持一致。

所有 HTML、图片与音频资源都打包进 APK，**完全离线运行、不申请任何权限**，装到手机即可开玩。

## ✨ 功能特性

- **离线可玩**：游戏资源随 APK 打包，无需联网，无网络等权限。
- **点击即玩**：点按屏幕控制起跳，穿过墙缝得分，撞墙即结算。
- **成绩记录**：最佳成绩（BEST）通过 `localStorage` 本地持久化，重开不丢。
- **跟手音效**：跳跃音效即时播放（已关闭“需用户手势”限制），并支持静音开关记忆。
- **深浅色自适应**：白天 / 黑夜两套主题，跟随系统深浅色自动切换。
- **沉浸式体验**：竖屏锁定、全屏沉浸、禁长按菜单、禁缩放，纯游戏画面。
- **可换皮**：角色、墙面、配色与文案集中在源码「换皮区」，方便二次定制。

## 🧱 技术栈 / 架构

- **语言 / 构建**：Kotlin + Gradle（Kotlin DSL），Android Gradle Plugin 9.4.0，Java 17。
- **SDK**：`compileSdk` / `targetSdk` 36，`minSdk` 28（Android 9 起）。
- **界面载体**：单个 `MainActivity` 内嵌 `WebView`，加载 `file:///android_asset/www/index.html`。
- **游戏实现**：Canvas 2D 渲染 + `requestAnimationFrame` 主循环，纯前端 JS，无需服务端。
- **数据存储**：`localStorage` 保存最佳成绩与静音状态。
- **包名**：`com.lyrnox.flappydot`，当前版本 `5.2.3`（versionCode 11）。

## 🚀 快速开始 / 构建

**方式一：CI 自动构建（推荐）**

推送到 `main` 分支会触发 GitHub Actions（`.github/workflows/android-build.yml`）自动构建 Debug APK，产物见该工作流运行的 Artifacts；也可在 Actions 页面手动触发（workflow_dispatch）。

**方式二：本地构建**

前置环境：JDK 17、Android SDK（platform 36 与 build-tools 36.0.0）、Gradle 9.7.1（仓库未自带 wrapper，使用系统 Gradle）。

```bash
# 编译 Debug APK（产物位于 app/build/outputs/apk/debug/）
gradle assembleDebug

# 可选：安装到已连接设备
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> 构建前请在 Android SDK 中安装 `platforms;android-36` 与 `build-tools;36.0.0`，并按需配置 `ANDROID_HOME`。

## 📂 目录结构

```text
flappy-dot-android/
├─ app/
│  ├─ src/main/
│  │  ├─ AndroidManifest.xml        # 应用清单（无权限声明）
│  │  ├─ java/com/lyrnox/flappydot/ # MainActivity（WebView 载体）
│  │  ├─ assets/www/               # 内嵌网页游戏：index.html + assets 图片/音频
│  │  └─ res/                      # 图标、主题、颜色
│  └─ build.gradle.kts             # 模块构建配置
├─ gradle/libs.versions.toml       # 依赖版本（AGP）
├─ .github/workflows/android-build.yml
├─ build.gradle.kts
└─ settings.gradle.kts
```

## 📄 许可 / 致谢

- 本仓库目前**未包含开源许可证文件**；版权归作者所有，使用与分发前请与仓库维护者确认。
- 内嵌网页游戏与墙面素材同步自网页版仓库 [xxxooooxxx/flappy-dot](https://github.com/xxxooooxxx/flappy-dot)，构建工作流会拉取最新的 `hand-top.png` 与 `hand-bottom.png`，在此致谢。
- 本项目为整蛊娱乐用途，仅供学习交流。
