# 老雅快跳 · Android 版

整蛊小游戏「老雅快跳」的 Android 实现。

## 技术方案

Android 使用 WebView 加载本地打包的网页代码，游戏无需网络即可运行。

- **离线可玩**：HTML、图片和音频都打包进 APK，不需要网络权限
- 最佳成绩和最近 5 局成绩保存在 WebView 的 localStorage
- 跳跃音效跟手播放
- 禁长按菜单、禁缩放、沉浸式全屏
- 包名：com.lyrnox.flappydot

## 网页同步记录（2026-10-09）

Android 内嵌的 `app/src/main/assets/www/index.html` 已同步自网页仓库
[xxxooooxxx/flappy-dot](https://github.com/xxxooooxxx/flappy-dot)，源码快照对应网页仓库提交
[7097efd](https://github.com/xxxooooxxx/flappy-dot/commit/7097efd84b2b4debfc30f837f864dd5b0631e994)。

新版首页视觉、成绩结算卡片、最近成绩显示、逐步加速、短屏幕适配和输入事件修复均已同步。
构建工作流会从网页仓库同步最新的 `hand-top.png` 与 `hand-bottom.png`，并将更新提交回 Android 仓库。

## 构建

GitHub Actions 会在推送到 `main` 后自动构建 Debug APK，并将 APK 保存为工作流 artifact；也可以在 Actions 页面手动触发构建。

本地构建环境需要 JDK 17、Android SDK（API 36）和 Gradle 9.7.1：

    gradle assembleDebug

当前应用版本：5.2.0（versionCode 8）。
