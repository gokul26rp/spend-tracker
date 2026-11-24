package com.gokul.spendtracker
import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Reads ONLY the payment-details screen of super.money / PhonePe / Google Pay: Note, UPI Transaction Id, Paid to, amount. */
class PayScreenReader : AccessibilityService() {
    private var last = 0L
    private val done = HashSet<String>()
    private val rupee = Regex("""₹\s*([\d,]+(?:\.\d+)?)""")

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        if (!(pkg.contains("super", true) || pkg.contains("phonepe", true) || pkg.contains("paisa", true))) return
        val now = System.currentTimeMillis(); if (now - last < 1200) return; last = now
        val t = ArrayList<String>(); walk(rootInActiveWindow, t)
        val i = t.indexOfFirst { it.equals("UPI Transaction Id", true) }
        if (i < 0 || i + 1 >= t.size) return
        val ref = t[i + 1].filter { it.isDigit() }; if (ref.length < 9) return
        val ni = t.indexOfFirst { it.equals("Note", true) }
        val note = if (ni >= 0 && ni + 1 < t.size && !t[ni + 1].equals("UPI Transaction Id", true)) t[ni + 1].trim() else ""
        if (note.isEmpty() || !done.add("$ref|$note")) return
        val pi = t.indexOfFirst { it.equals("Paid to", true) }
        val merchant = if (pi >= 0 && pi + 1 < t.size) t[pi + 1] else ""
        val amt = t.firstNotNullOfOrNull { rupee.find(it)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() }
        if (!Store.noteByRef(this, ref, note) && amt != null)
            Store.add(this, amt, merchant, note, "super.money", ref = ref)
    }

    private fun walk(n: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (n == null) return
        (n.text ?: n.contentDescription)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
        for (i in 0 until n.childCount) walk(n.getChild(i), out)
    }

    override fun onInterrupt() {}
}
