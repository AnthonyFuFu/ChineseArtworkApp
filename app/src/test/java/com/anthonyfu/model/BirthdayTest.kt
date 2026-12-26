package com.anthonyfu.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class BirthdayTest {
    private val today = LocalDate.of(2026, 12, 26)

    @Test
    fun acceptsDigitsAndSeparators() {
        val expected = LocalDate.of(1990, 5, 20)
        for (text in listOf("19900520", "1990/5/20", "1990-05-20", " 1990.5.20 ")) assertEquals(expected, parseBirthday(text, today))
    }

    @Test
    fun rejectsImpossibleDates() {
        for (text in listOf("", "1990520", "19900230", "19901301", "20261227", "18000101", "790520")) assertNull(text, parseBirthday(text, today))
    }
}
