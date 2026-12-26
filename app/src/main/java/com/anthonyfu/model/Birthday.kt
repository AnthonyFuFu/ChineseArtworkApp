package com.anthonyfu.model

import java.time.DateTimeException
import java.time.LocalDate

private const val OLDEST = 120L
private val DIGITS = Regex("""(\d{4})(\d{2})(\d{2})""")
private val SEPARATED = Regex("""(\d{4})[-/. ](\d{1,2})[-/. ](\d{1,2})""")

/** 讀出輸入的生日（19900520 或 1990/5/20）；不是存在的日期、還沒到或超過 120 年時為 null。 */
fun parseBirthday(text: String, today: LocalDate = LocalDate.now()): LocalDate? {
    val match = DIGITS.matchEntire(text.trim()) ?: SEPARATED.matchEntire(text.trim()) ?: return null
    val (year, month, day) = match.groupValues.drop(1).map { it.toInt() }
    return try {
        LocalDate.of(year, month, day).takeIf { it in today.minusYears(OLDEST)..today }
    } catch (_: DateTimeException) {
        null
    }
}
