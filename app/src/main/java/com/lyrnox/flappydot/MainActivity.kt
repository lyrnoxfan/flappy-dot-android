package com.lyrnox.flappydot

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val crashFile = File(filesDir, "last_crash.txt")
        // 上次崩溃过：直接展示堆栈，不进游戏
        if (crashFile.exists()) {
            showCrashReport(crashFile)
            return
        }
        installCrashHandler(crashFile)
        setContentView(GameView(this))
    }

    /** 捕获未处理异常写文件，下次启动展示 */
    private fun installCrashHandler(crashFile: File) {
        val default = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                crashFile.writeText(Log.getStackTraceString(e))
            } catch (_: Exception) { }
            default?.uncaughtException(t, e)
        }
    }

    private fun showCrashReport(crashFile: File) {
        val trace = try { crashFile.readText() } catch (_: Exception) { "(读取失败)" }
        val title = TextView(this).apply {
            text = "上次启动崩溃了，堆栈如下："
            textSize = 16f
            setPadding(24, 32, 24, 8)
        }
        val traceView = TextView(this).apply {
            text = trace
            textSize = 11f
            setTextIsSelectable(true)
            setPadding(24, 8, 24, 24)
        }
        val copyBtn = Button(this).apply {
            text = "复制堆栈发给开发者"
            setOnClickListener {
                val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("crash", trace))
                text = "已复制，去粘贴吧"
            }
        }
        val clearBtn = Button(this).apply {
            text = "清除并进入游戏"
            setOnClickListener {
                crashFile.delete()
                recreate()
            }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(title)
            addView(copyBtn)
            addView(clearBtn)
            addView(ScrollView(this@MainActivity).apply { addView(traceView) })
        }
        setContentView(layout)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                it.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
        }
    }
}
