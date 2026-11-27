package mz.megas

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class UssdService : AccessibilityService() {
    private var lastAction = 0L

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        if (!Ussd.active) return
        val pkg = e.packageName?.toString() ?: return
        if (!pkg.contains("phone") && !pkg.contains("telecom")) return
        val now = System.currentTimeMillis()
        if (now - lastAction < 1500) return
        val root = rootInActiveWindow ?: return

        val texts = mutableListOf<String>()
        val inputs = mutableListOf<AccessibilityNodeInfo>()
        val buttons = mutableListOf<AccessibilityNodeInfo>()
        walk(root, texts, inputs, buttons)
        val msg = texts.joinToString("\n").trim()
        if (msg.isEmpty()) return
        lastAction = now

        if (Ussd.replies.isNotEmpty() && inputs.isNotEmpty()) {
            val r = Ussd.replies.removeAt(0)
            val args = Bundle()
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, r)
            inputs[0].performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            find(buttons, listOf("send", "enviar", "ok", "responder"))?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        } else {
            Ussd.active = false
            find(buttons, listOf("ok", "cancel", "cancelar", "fechar"))?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            Ussd.onResult?.invoke(msg)
        }
    }

    private fun find(list: List<AccessibilityNodeInfo>, names: List<String>) =
        list.firstOrNull { (it.text?.toString()?.trim()?.lowercase() ?: "") in names }

    private fun walk(n: AccessibilityNodeInfo?, t: MutableList<String>, i: MutableList<AccessibilityNodeInfo>, b: MutableList<AccessibilityNodeInfo>) {
        if (n == null) return
        val cls = n.className?.toString() ?: ""
        when {
            cls.contains("EditText") -> i.add(n)
            cls.contains("Button") -> b.add(n)
            cls.contains("TextView") && !n.text.isNullOrBlank() -> t.add(n.text.toString())
        }
        for (k in 0 until n.childCount) walk(n.getChild(k), t, i, b)
    }

    override fun onInterrupt() {}
}UssdService.kt
