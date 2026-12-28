package com.ariexpense.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {
    @Test
    fun formatInr_usesIndianGrouping() {
        assertEquals("₹5,04,710", CurrencyFormatter.formatInr(504710.0))
        assertEquals("₹1,42,397.65", CurrencyFormatter.formatInr(142397.65, showDecimals = true))
        assertEquals("₹1,00,00,000", CurrencyFormatter.formatInr(10000000.0))
    }

    @Test
    fun formatCompact_usesIndianSuffixes() {
        assertEquals("₹19.5K", CurrencyFormatter.formatCompact(19500.0))
        assertEquals("₹5.25 L", CurrencyFormatter.formatCompact(525000.0))
        assertEquals("₹1.25 Cr", CurrencyFormatter.formatCompact(12500000.0))
        assertEquals("₹850", CurrencyFormatter.formatCompact(850.0))
    }
}
