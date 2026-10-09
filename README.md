# 老雅快跳 · Android 版

整蛊小游戏「老雅快跳」的 Android 实现。

## 技术方案（v1.1.0 起）

WebView 加载本地打包的网站版同一套代码（`app/src/main/assets/www/`，与
https://github.com/xxxooooxxx/flappy-dot 仓库的 `index.html` + `assets/` 一致），
玩法、手感、画面与网页版像素级一致。曾用纯原生 Canvas 实现（GameView.kt，
v1.0.x），手感与网站版有差距且出过闪退 bug，已按用户要求整体替换为 WebView 方案。

- **纯离线**：HTML/图片/音频全打包在 APK 内，不申请任何权限，无网络请求
- 最佳成绩存 WebView localStorage（`domStorageEnabled`）
- 跳跃音效 `mediaPlaybackRequiresUserGesture = false`，跟手
- 禁长按菜单、禁缩放，沉浸式全屏

包名 `com.lyrnox.flappydot`，仓库与 APK 保持私有（含朋友肖像素材）。

## 构建

```bash
export GRADLE_USER_HOME=/home/hatch/.gradle
export _JAVA_OPTIONS="-Djava.net.preferIPv4Stack=true"
export JAVA_HOME=~/workspace/apk-build/jdk-17.0.20.1+1
export ANDROID_HOME=~/workspace/apk-build/android-sdk
~/workspace/apk-build/gradle-9.7.1/bin/gradle assembleDebug
```

签名用固定 keystore `~/workspace/apk-build/lyrnox-debug.keystore`（与其他自家 App 同一签名，可覆盖安装）。

## 同步网站版更新

网站版有更新时，把新版 `index.html` 和 `assets/` 拷进 `app/src/main/assets/www/` 即可。
