package org.umn.lensspent.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * The key merchant names are compared and remembered under.
 *
 * Both features rest on this one function: a duplicate warning that fires because OCR capitalised a
 * shop differently is noise, and a remembered correction that cannot be found on the next scan is
 * useless. What it must *not* do is merge shops that are genuinely different, so the cases below pin
 * both halves.
 */
class MerchantKeyTest {

    @Test
    fun `case and surrounding whitespace collapse to one key`() {
        val key = normalizeMerchant("Alfamart Serpong")

        assertEquals(key, normalizeMerchant("ALFAMART SERPONG"))
        assertEquals(key, normalizeMerchant("  alfamart serpong  "))
        assertEquals(key, normalizeMerchant("Alfamart\tSerpong"))
    }

    /** OCR wraps receipt headers, so a newline between two words is the same shop. */
    @Test
    fun `internal whitespace runs collapse`() {
        assertEquals(normalizeMerchant("Kopi Kenangan"), normalizeMerchant("Kopi   Kenangan"))
        assertEquals(normalizeMerchant("Kopi Kenangan"), normalizeMerchant("Kopi\nKenangan"))
    }

    /** Two different shops must stay different, or a correction would follow the wrong one. */
    @Test
    fun `distinct merchants keep distinct keys`() {
        assertNotEquals(normalizeMerchant("Alfamart"), normalizeMerchant("Alfamart Express"))
        assertNotEquals(normalizeMerchant("Toko A"), normalizeMerchant("Toko B"))
    }

    @Test
    fun `a blank name has a blank key`() {
        assertEquals("", normalizeMerchant(""))
        assertEquals("", normalizeMerchant("   "))
        assertEquals("", normalizeMerchant("\n\t"))
    }
}
