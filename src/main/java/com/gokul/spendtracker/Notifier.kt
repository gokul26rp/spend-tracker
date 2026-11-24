package com.gokul.spendtracker
import android.app.*
import android.content.Context
import android.content.Intent

object Notifier {
    /** Shows "payment detected" with an inline reply box so the comment (food, bus, rent...) can be typed in one tap. */
    fun ask(c: Context, id: Long, amount: Double, merchant: String) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("cm", "Payment comments", NotificationManager.IMPORTANCE_DEFAULT))
        val ri = RemoteInput.Builder("note").setLabel("Comment (e.g. food)").build()
        val pi = PendingIntent.getBroadcast(c, id.toInt(), Intent(c, CommentReceiver::class.java).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
        @Suppress("DEPRECATION")
        val act = Notification.Action.Builder(android.R.drawable.ic_menu_edit, "Add comment", pi).addRemoteInput(ri).build()
        val who = if (merchant.isEmpty()) "" else " to $merchant"
        nm.notify(id.toInt(), Notification.Builder(c, "cm").setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle("Tracked ₹${amount.toLong()}$who").setContentText("Reply with a comment: food, bus, rent...")
            .setAutoCancel(true).addAction(act).build())
    }
}
