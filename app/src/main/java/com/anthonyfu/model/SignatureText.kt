package com.anthonyfu.model

/** 落款的文字只有一串，以斜線分成第一行與第二行。 */
object SignatureText {
    private const val BREAK = "/"

    /** 沒有斜線時全部是第一行。 */
    fun split(text: String): List<String> =
        listOf(text.substringBefore(BREAK), text.substringAfter(BREAK, "").replace(BREAK, ""))

    fun join(lines: List<String>): String =
        lines.map { it.replace(BREAK, "").trim() }.dropLastWhile { it.isEmpty() }.joinToString(BREAK)

    /** 每一行的字數；沒有開啟落款時為空清單。 */
    fun lengths(text: String, settings: GridSettings): List<Int> = when {
        !settings.hasSignature -> emptyList()
        settings.signatureLines == SignatureLines.TWO -> split(text)
        else -> listOf(text)
    }.map { splitHan(it).size }
}
