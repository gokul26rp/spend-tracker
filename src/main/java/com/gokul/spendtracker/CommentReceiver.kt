package com.gokul.spendtracker
import android.app.NotificationManager
import android.app.RemoteInput
import android.content.*

class CommentReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val t = RemoteInput.getResultsFromIntent(i)?.getCharSequence("note")?.toString() ?: return
        val id = i.getLongExtra("id", 0)
        Store.setNote(c, id, t.trim())
        c.getSystemService(NotificationManager::class.java).cancel(id.toInt())
    }
}
