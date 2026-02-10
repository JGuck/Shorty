package de.shorty.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ShortIdTests {
    @Test
    fun encodeShortIdShouldProduceUrlSafeAlphabetAndLength() {
        val samples = listOf(0, 1, -1, Int.MIN_VALUE, Int.MAX_VALUE, 123456789)
        for (value in samples) {
            val encoded = encodeShortIdToBase64(value)
            val trimmed = encoded.trimEnd('=')
            assertEquals(6, trimmed.length)
            assertTrue(trimmed.all { it in "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_" })
        }
    }

    @Test
    fun encodeShortIdShouldMatchKnownVectors() {
        val encodedZero = encodeShortIdToBase64(0)
        assertTrue(encodedZero == "AAAAAA" || encodedZero == "AAAAAA==")
    }

    @Test
    fun decodeShortIdShouldRoundTripValues() {
        val samples = listOf(0, 1, -1, Int.MIN_VALUE, Int.MAX_VALUE, 987654321)
        for (value in samples) {
            val encoded = encodeShortIdToBase64(value)
            val decoded = decodeShortIdFromBase64(encoded)
            assertEquals(value, decoded)
        }
    }

    @Test
    fun decodeShortIdShouldHandlePaddingVariants() {
        val encoded = encodeShortIdToBase64(42)
        val withPadding = if (encoded.endsWith("==")) encoded else "${encoded}=="
        val withoutPadding = encoded.trimEnd('=')
        assertEquals(42, decodeShortIdFromBase64(withPadding))
        assertEquals(42, decodeShortIdFromBase64(withoutPadding))
    }

    @Test
    fun decodeShortIdShouldRejectInvalidLength() {
        assertFailsWith<IllegalArgumentException> {
            decodeShortIdFromBase64("AAAAA")
        }
    }

    @Test
    fun decodeShortIdShouldRejectInvalidCharacters() {
        assertFailsWith<IllegalArgumentException> {
            decodeShortIdFromBase64("AAAAA*")
        }
    }
}