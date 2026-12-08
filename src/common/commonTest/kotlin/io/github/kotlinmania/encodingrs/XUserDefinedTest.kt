// port-lint: tests x_user_defined.rs
package io.github.kotlinmania.encodingrs

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class XUserDefinedTest {
    private fun decodeXUserDefined(bytes: ByteArray, expect: String) {
        Testing.decode(X_USER_DEFINED, bytes, expect)
    }

    private fun encodeXUserDefined(string: String, expect: ByteArray) {
        Testing.encode(X_USER_DEFINED, string, expect)
    }

    @Test
    fun testXUserDefinedDecode() {
        // Empty
        decodeXUserDefined(byteArrayOf(), "")

        // ASCII
        decodeXUserDefined(byteArrayOf(0x61, 0x62), "\u0061\u0062")

        decodeXUserDefined(byteArrayOf(0x80.toByte(), 0xFF.toByte()), "\uF780\uF7FF")
        decodeXUserDefined(
            byteArrayOf(
                0x80.toByte(),
                0xFF.toByte(),
                0x61,
                0x62,
                0x80.toByte(),
                0xFF.toByte(),
                0x61,
                0x62,
                0x80.toByte(),
                0xFF.toByte(),
                0x61,
                0x62,
                0x80.toByte(),
                0xFF.toByte(),
                0x61,
                0x62,
                0x80.toByte(),
                0xFF.toByte(),
                0x61,
                0x62,
            ),
            "\uF780\uF7FF\u0061\u0062\uF780\uF7FF\u0061\u0062\uF780\uF7FF\u0061\u0062\uF780\uF7FF\u0061\u0062\uF780\uF7FF\u0061\u0062",
        )
    }

    @Test
    fun testXUserDefinedEncode() {
        // Empty
        encodeXUserDefined("", byteArrayOf())

        // ASCII
        encodeXUserDefined("\u0061\u0062", byteArrayOf(0x61, 0x62))

        encodeXUserDefined("\uF780\uF7FF", byteArrayOf(0x80.toByte(), 0xFF.toByte()))
        encodeXUserDefined("\uF77F\uF800", "&#63359;&#63488;".encodeToByteArray())
    }

    @Test
    fun testXUserDefinedFromTwoLowSurrogates() {
        val expectation = "&#65533;&#65533;".encodeToByteArray()
        val output = ByteArray(40)
        val encoder = X_USER_DEFINED.newEncoder()
        val outcome = encoder.encodeFromUtf16(charArrayOf(0xDC00.toChar(), 0xDEDE.toChar()), output, true)
        assertEquals(CoderResult.InputEmpty, outcome.result)
        assertEquals(2, outcome.read)
        assertEquals(expectation.size, outcome.written)
        assertTrue(outcome.hadErrors)
        assertContentEquals(expectation, output.copyOfRange(0, outcome.written))
    }
}
