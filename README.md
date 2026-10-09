# 老雅快跳 · Android 原生版

整蛊小游戏「老雅快跳」的原生 Android 实现，玩法与网页版一致：

- 点按屏幕 / 上扑，大头受重力下落
- 两只手从右向左滚动，穿过缝隙 +1
- 碰手 / 落地即死，结算显示逃脱次数与本地最佳（SharedPreferences）
- 右侧粉色手机纯装饰：自己飞，不跟跳，无碰撞
- 云 + 樱花花瓣背景，跟随系统深浅色切换主题
- 跳跃音效：哒哒哒（SoundPool）
- **纯离线**：所有素材打包在 APK 内，不申请任何权限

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
