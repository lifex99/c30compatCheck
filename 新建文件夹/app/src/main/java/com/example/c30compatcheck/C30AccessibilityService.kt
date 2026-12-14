package com.example.c30compatcheck

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class C30AccessibilityService : AccessibilityService() {
    companion object {
        const val PREFS = "c30_probe"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val root = rootInActiveWindow
        val summary = buildString {
            if (root == null) {
                append("系统未提供窗口节点（可能是受保护/自绘播放器界面）。")
            } else {
                val count = intArrayOf(0)
                collectNodes(root, this, count)
                if (count[0] == 0) append("未发现可读取的文本或常见媒体控件。")
            }
        }

        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString("last_package", pkg)
            .putString("last_class", event.className?.toString() ?: "未知")
            .putString("last_time", SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()))
            .putString("node_summary", summary.take(3500))
            .apply()
    }

    private fun collectNodes(node: AccessibilityNodeInfo, out: StringBuilder, count: IntArray) {
        if (count[0] >= 45) return
        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        val cls = node.className?.toString()?.substringAfterLast('.') ?: "View"
        val interesting = text.isNotEmpty() || desc.isNotEmpty() ||
            cls.contains("SeekBar", true) || cls.contains("ProgressBar", true) ||
            cls.contains("Button", true)
        if (interesting) {
            count[0]++
            out.append("• ").append(cls)
            if (text.isNotEmpty()) out.append(" | 文本: ").append(text.take(70))
            if (desc.isNotEmpty()) out.append(" | 描述: ").append(desc.take(70))
            out.append(" | 可点击: ").append(node.isClickable)
            out.append(" | 可调节: ").append(node.isScrollable)
            out.append('\n')
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectNodes(child, out, count)
            child.recycle()
            if (count[0] >= 45) break
        }
    }

    override fun onInterrupt() = Unit
}
