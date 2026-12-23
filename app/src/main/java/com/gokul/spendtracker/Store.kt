package com.gokul.spendtracker
import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

object Store {
    private fun p(c: Context) = c.getSharedPreferences("st", 0)
    fun all(c: Context): String = p(c).getString("tx", "[]")!!
    private fun put(c: Context, a: JSONArray) = p(c).edit().putString("tx", a.toString()).apply()

    private fun takePending(c: Context, ref: String): String {
        val pn = JSONObject(p(c).getString("pn", "{}")!!)
        val n = pn.optString(ref); pn.remove(ref)
        p(c).edit().putString("pn", pn.toString()).apply(); return n
    }

    /** Returns new id, or null if this payment is already stored (same UPI ref, or same amount within 5 min). */
    @Synchronized fun add(c: Context, amount: Double, merchant: String, note: String, acct: String,
                          ts: Long = System.currentTimeMillis(), dedupe: Boolean = true, ref: String = ""): Long? {
        val arr = JSONArray(all(c)); val ids = HashSet<Long>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i); ids.add(o.getLong("id"))
            if (ref.isNotEmpty() && o.optString("ref") == ref) return null
            if (o.getLong("ts") == ts && o.getDouble("amount") == amount) return null
            if (dedupe && o.getDouble("amount") == amount && Math.abs(ts - o.getLong("ts")) < 300000) {
                if (o.getString("merchant").isEmpty() && merchant.isNotEmpty()) o.put("merchant", merchant)
                if (ref.isNotEmpty() && o.optString("ref").isEmpty()) o.put("ref", ref)
                put(c, arr); return null
            }
        }
        var n = note
        if (ref.isNotEmpty()) { val pend = takePending(c, ref); if (n.isEmpty()) n = pend }
        var nid = ts; while (ids.contains(nid)) nid++
        arr.put(JSONObject().put("id", nid).put("ts", ts).put("date", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts)))
            .put("amount", amount).put("merchant", merchant).put("note", n).put("acct", acct).put("ref", ref))
        put(c, arr); return nid
    }

    fun hasNote(c: Context, id: Long): Boolean {
        val arr = JSONArray(all(c))
        for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); if (o.getLong("id") == id) return o.getString("note").isNotEmpty() }
        return false
    }

    @Synchronized fun setNote(c: Context, id: Long, note: String) {
        val arr = JSONArray(all(c))
        for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); if (o.getLong("id") == id) o.put("note", note) }
        put(c, arr)
    }

    /** Note read from the payment app screen. Attaches to the payment with the same UPI ref, or waits for its SMS. */
    @Synchronized fun noteByRef(c: Context, ref: String, note: String): Boolean {
        val arr = JSONArray(all(c))
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("ref") == ref) { o.put("note", note); put(c, arr); return true }
        }
        val pn = JSONObject(p(c).getString("pn", "{}")!!).put(ref, note)
        p(c).edit().putString("pn", pn.toString()).apply(); return false
    }

    /** Reads debit SMS from the inbox (last 90 days). Returns a JSON summary shown in the app. */
    fun scan(c: Context): String {
        var scanned = 0; var like = 0; var parsed = 0; var sample = ""
        val since = System.currentTimeMillis() - 90L * 24 * 3600 * 1000
        val look = Regex("debit|paid|sent|spent", RegexOption.IGNORE_CASE)
        try {
            c.contentResolver.query(Uri.parse("content://sms/inbox"), arrayOf("body", "date"), "date>=?", arrayOf(since.toString()), "date ASC")?.use { cur ->
                while (cur.moveToNext()) {
                    scanned++
                    val b = cur.getString(0) ?: ""
                    if (!look.containsMatchIn(b)) continue
                    like++
                    val r = TxParser.parse(b)
                    if (r != null) { parsed++; add(c, r.amount, r.merchant, r.note, "Bank SMS", cur.getLong(1), false, r.ref) }
                    else if (sample.isEmpty()) sample = b.take(140)
                }
            }
        } catch (e: SecurityException) { return JSONObject().put("error", "SMS permission is not granted. Tap Open app permissions.").toString() }
        p(c).edit().putBoolean("bf", true).apply()
        return JSONObject().put("scanned", scanned).put("like", like).put("parsed", parsed).put("sample", sample).toString()
    }

    fun backfill(c: Context) { if (!p(c).getBoolean("bf", false)) scan(c) }
}
