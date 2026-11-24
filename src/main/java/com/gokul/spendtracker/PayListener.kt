package com.gokul.spendtracker
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class PayListener : NotificationListenerService() {
    private val apps = mapOf("com.google.android.apps.nbu.paisa.user" to "Google Pay", "com.phonepe.app" to "PhonePe")
    override fun onNotificationPosted(s: StatusBarNotification) {
        val pkg = s.packageName
        // super.money package id is a guess (contains "super"); check yours with: adb shell pm list packages | grep super
        val acct = apps[pkg] ?: if (pkg.contains("super", true)) "super.money" else return
        val e = s.notification.extras
        val text = listOfNotNull(e.getCharSequence("android.title"), e.getCharSequence("android.text"), e.getCharSequence("android.bigText")).joinToString(". ")
        val r = TxParser.parse(text) ?: return
        val id = Store.add(this, r.amount, r.merchant, r.note, acct, ref = r.ref) ?: return
        Notifier.ask(this, id, r.amount, r.merchant)
    }
}
