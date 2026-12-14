package com.example.c30compatcheck

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 32, 28, 24)
        }
        val title = TextView(this).apply {
            text = "C30 云课堂兼容性检测 0.1"
            textSize = 22f
        }
        status = TextView(this).apply {
            textSize = 15f
            setPadding(0, 24, 0, 24)
        }
        root.addView(title)
        root.addView(status)

        root.addView(makeButton("开启无障碍检测服务") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(makeButton("开启悬浮窗权限") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                ))
            } else {
                status.text = "悬浮窗权限已开启。"
            }
        })
        root.addView(makeButton("显示测试悬浮窗") {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, OverlayService::class.java))
            } else {
                status.text = "请先开启悬浮窗权限。"
            }
        })
        root.addView(makeButton("刷新检测结果") { refreshStatus() })
        root.addView(makeButton("停止测试悬浮窗") {
            stopService(Intent(this, OverlayService::class.java))
        })

        val note = TextView(this).apply {
            text = "\n使用步骤：\n1. 开启无障碍检测服务。\n2. 打开 C30 云课堂并进入视频播放页。\n3. 播放约 10 秒，再返回本工具点击“刷新检测结果”。\n4. 将检测结果截图发回。\n\n本版本只读取界面结构并测试悬浮窗，不会点击课程、不改变播放速度，也不会伪造学习进度。"
            textSize = 14f
            setPadding(0, 24, 0, 0)
        }
        root.addView(note)

        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshStatus()
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun refreshStatus() {
        val prefs = getSharedPreferences(C30AccessibilityService.PREFS, MODE_PRIVATE)
        val pkg = prefs.getString("last_package", "尚未捕获前台应用") ?: "未知"
        val cls = prefs.getString("last_class", "—") ?: "—"
        val time = prefs.getString("last_time", "—") ?: "—"
        val nodes = prefs.getString("node_summary", "尚无控件数据") ?: "尚无控件数据"
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true

        status.text = "无障碍服务状态：${if (enabled) "可能已启用（请在系统设置确认）" else "未检测到启用记录"}\n\n最近前台包名：$pkg\n界面类名：$cls\n捕获时间：$time\n\n可见控件摘要：\n$nodes"
    }
}
