// port-lint: tests replacement.rs
package io.github.kotlinmania.encodingrs

import kotlin.test.Test
import kotlin.test.assertEquals

class ReplacementTest {
    private fun decodeReplacement(bytes: ByteArray, expect: String) {
        Testing.decodeWithoutPadding(REPLACEMENT, bytes, expect)
    }

    private fun encodeReplacement(string: String, expect: ByteArray) {
        Testing.encode(REPLACEMENT, string, expect)
    }

    @Test
    fun testReplacementDecode() {
        decodeReplacement(byteArrayOf(), "")
        decodeReplacement(byteArrayOf('A'.code.toByte()), "\uFFFD")
        decodeReplacement(byteArrayOf('A'.code.toByte(), 'B'.code.toByte()), "\uFFFD")
    }

    @Test
    fun testReplacementEncode() {
        // Empty
        encodeReplacement("", byteArrayOf())

        assertEquals(UTF_8, REPLACEMENT.newEncoder().encoding())
        encodeReplacement("\uD83D\uDCA9\u2603", "\uD83D\uDCA9\u2603".encodeToByteArray())
    }

    @Test
    fun testReplacementOutputFull() {
        val decoder16 = ReplacementDecoder.new()
        val (res16, read16, written16) = decoder16.decodeToUtf16Raw(byteArrayOf(0x41), CharArray(0))
        assertEquals(DecoderResult.OutputFull, res16)
        assertEquals(0, read16)
        assertEquals(0, written16)

        val decoder8 = ReplacementDecoder.new()
        val (res8, read8, written8) = decoder8.decodeToUtf8Raw(byteArrayOf(0x41), ByteArray(2))
        assertEquals(DecoderResult.OutputFull, res8)
        assertEquals(0, read8)
        assertEquals(0, written8)
    }
}
