package com.gokul.spendtracker

data class Parsed(val amount: Double, val merchant: String, val note: String, val ref: String = "")

object TxParser {
    private val I = RegexOption.IGNORE_CASE
    private val amtA = Regex("""(?:debited|paid|sent|spent|withdrawn)\s+(?:by|of|for|with)?\s*(?:rs\.?|inr|₹)?\s*([\d,]+(?:\.\d+)?)""", I)
    private val amtB = Regex("""(?:rs\.?|inr|₹)\s*([\d,]+(?:\.\d+)?)\s+(?:has been\s+|is\s+)?(?:debited|paid|sent|spent)""", I)
    private val amtC = Regex("""(?:rs\.?|inr|₹)\s*([\d,]+(?:\.\d+)?)""", I)
    private val to = Regex("""(?:\bto|\bat)\s+([A-Za-z0-9@._& -]{2,30}?)(?=\s+(?:on|ref\w*|upi|via|using|from|if)\b|[.,;]|$)""", I)
    private val note = Regex("""(?:remarks?|note|msg|message|comment)\s*[:\-]\s*(.+?)(?=\s+ref\w*\b|\.\s|$)""", I)
    private val ref = Regex("""\bref(?:\s*no)?\.?\s*:?\s*(\d{9,12})""", I)
    private val debit = Regex("""debited|\bpaid\b|\bsent\b|\bspent\b|withdrawn|payment (?:successful|of)""", I)
    private val skip = Regex("""credited|received|refund|requested|failed|declined""", I)

    fun parse(text: String): Parsed? {
        if (!debit.containsMatchIn(text) || skip.containsMatchIn(text)) return null
        val m = amtA.find(text) ?: amtB.find(text) ?: amtC.find(text) ?: return null
        val a = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        return Parsed(a, to.find(text)?.groupValues?.get(1)?.trim() ?: "", note.find(text)?.groupValues?.get(1)?.trim() ?: "",
            ref.find(text)?.groupValues?.get(1) ?: "")
    }
}
