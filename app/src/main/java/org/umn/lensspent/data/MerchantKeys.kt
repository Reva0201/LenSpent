package org.umn.lensspent.data

import java.util.Locale

/**
 * The key a merchant name is compared and remembered under.
 *
 * OCR is inconsistent about case and spacing in a way a human reading the same receipt is not:
 * "ALFAMART", "Alfamart " and "alfamart  serpong" can all come off three photos of the same shop. Two
 * features need one answer to "is this the same merchant": duplicate detection, which must not warn
 * about a shop it merely spelled differently, and remembered corrections, whose whole point is to be
 * found again on the next scan.
 *
 * Deliberately conservative: case and whitespace only. Stripping punctuation or dropping words would
 * merge "Alfamart" with "Alfamart Express" and "Toko A" with "Toko B", which is a worse error than
 * missing a match - the duplicate warning is advisory either way, and a correction filed under the
 * wrong shop would follow the user around silently.
 */
fun normalizeMerchant(raw: String): String = raw
    .trim()
    .lowercase(Locale.ROOT)
    // Collapse every run of whitespace, including the newlines OCR sometimes inserts where a receipt
    // wrapped, into a single space.
    .replace(Regex("\\s+"), " ")
