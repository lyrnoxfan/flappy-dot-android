plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.lyrnox.flappydot"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lyrnox.flappydot"
        minSdk = 28 // Android 9 起，覆盖用户要求的 9–17
        targetSdk = 36
        versionCode = 11
        versionName = "5.2.3"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    signingConfigs {
        getByName("debug") {
            val ks = file("/home/hatch/workspace/apk-build/lyrnox-debug.keystore")
            if (ks.exists()) {
                storeFile = ks
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
