package com.gokul.spendtracker

data class Parsed(val amount: Double, val merchant: String, val note: String)

object TxParser {
    private val I = RegexOption.IGNORE_CASE
    private val amt = Regex("""(?:rs\.?|inr|₹)\s*([\d,]+(?:\.\d+)?)""", I)
    private val to = Regex("""(?:\bto|\bat)\s+([A-Za-z0-9@._& -]{2,30}?)(?=\s+(?:on|ref|upi|via|using|from)\b|[.,;]|$)""", I)
    private val note = Regex("""(?:remarks?|note|msg|message|comment)\s*[:\-]\s*(.+?)(?=\s+ref\b|\.\s|$)""", I)
    private val debit = Regex("""debited|\bpaid\b|\bsent\b|\bspent\b|payment (?:successful|of)""", I)
    private val skip = Regex("""credited|received|refund|requested|failed|declined""", I)

    fun parse(text: String): Parsed? {
        if (!debit.containsMatchIn(text) || skip.containsMatchIn(text)) return null
        val a = amt.find(text)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: return null
        return Parsed(a, to.find(text)?.groupValues?.get(1)?.trim() ?: "", note.find(text)?.groupValues?.get(1)?.trim() ?: "")
    }
}
