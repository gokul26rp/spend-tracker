package com.gokul.spendtracker
import android.content.*
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val body = Telephony.Sms.Intents.getMessagesFromIntent(i).joinToString("") { it.messageBody ?: "" }
        val r = TxParser.parse(body) ?: return
        val id = Store.add(c, r.amount, r.merchant, r.note, "Bank SMS", ref = r.ref) ?: return
        if (!Store.hasNote(c, id)) Notifier.ask(c, id, r.amount, r.merchant)
    }
}
