package com.max.kira

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class KiraAccessibilityService : AccessibilityService() {
    companion object { @Volatile var instance: KiraAccessibilityService? = null }
    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* Screen content is never stored or sent anywhere. */ }
    override fun onInterrupt() {}
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }

    fun back() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun home() = performGlobalAction(GLOBAL_ACTION_HOME)
    fun recents() = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun scroll(down: Boolean): Boolean {
        val root = rootInActiveWindow ?: return swipe(down)
        val action = if (down) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        return findScrollable(root)?.performAction(action) ?: swipe(down)
    }
    private fun findScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) node.getChild(i)?.let { findScrollable(it)?.let { f -> return f } }
        return null
    }
    private fun swipe(down: Boolean): Boolean {
        val m = resources.displayMetrics
        val x = m.widthPixels / 2f
        val y1 = m.heightPixels * if (down) 0.75f else 0.30f
        val y2 = m.heightPixels * if (down) 0.30f else 0.75f
        val path = Path().apply { moveTo(x, y1); lineTo(x, y2) }
        return dispatchGesture(GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 350)).build(), null, null)
    }

    /** Tap a visible element whose text/description matches. Sensitive labels are refused. */
    fun tapText(target: String): Boolean {
        val t = target.trim().lowercase()
        if (t.isEmpty() || listOf("pay","send","delete","password","otp","confirm payment","buy").any { t.contains(it) }) return false
        val root = rootInActiveWindow ?: return false
        val nodes = root.findAccessibilityNodeInfosByText(target)
        for (n in nodes) {
            var cur: AccessibilityNodeInfo? = n
            while (cur != null) {
                if (cur.isClickable && cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                cur = cur.parent
            }
        }
        return false
    }
}
