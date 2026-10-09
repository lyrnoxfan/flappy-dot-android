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

Android 内嵌的 app/src/main/assets/www/index.html 已同步自网页仓库
[xxxooooxxx/flappy-dot](https://github.com/xxxooooxxx/flappy-dot)，源码快照对应网页仓库提交
[7097efd](https://github.com/xxxooooxxx/flappy-dot/commit/7097efd84b2b4debfc30f837f864dd5b0631e994)。

已同步的内容包括新版首页视觉、成绩结算卡片、最近成绩显示、逐步加速、短屏幕适配、输入事件修复和减少动态效果偏好支持。

资源状态：
- head.png、phone.png、grass.png、flap.mp3 与网页源仓库的文件一致。
- hand-top.png 和 hand-bottom.png 仍为 Android 仓库现有版本；网页仓库中的这两张 PNG 已更新，但本次未能安全取得完整的新版二进制文件。因此这两处手形墙素材暂时存在视觉差异，游戏仍可离线正常加载。

## 构建

在具备 Android SDK、JDK 17、Gradle 9.7.1 以及项目约定的 keystore 的环境中执行：

    export GRADLE_USER_HOME=/home/hatch/.gradle
    export _JAVA_OPTIONS="-Djava.net.preferIPv4Stack=true"
    export JAVA_HOME=~/workspace/apk-build/jdk-17.0.20.1+1
    export ANDROID_HOME=~/workspace/apk-build/android-sdk
    ~/workspace/apk-build/gradle-9.7.1/bin/gradle assembleDebug

签名使用固定 keystore ~/workspace/apk-build/lyrnox-debug.keystore（与其他自家 App 同一签名，可覆盖安装）。

当前版本：5.3.0（versionCode 8）。
