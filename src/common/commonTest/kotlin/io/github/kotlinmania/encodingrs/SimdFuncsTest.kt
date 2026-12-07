// port-lint: tests simd_funcs.rs
package io.github.kotlinmania.encodingrs

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SimdFuncsTest {
    @Test
    fun testUnpack() {
        val ascii =
            byteArrayOf(
                0x61,
                0x62,
                0x63,
                0x64,
                0x65,
                0x66,
                0x67,
                0x68,
                0x69,
                0x70,
                0x71,
                0x72,
                0x73,
                0x74,
                0x75,
                0x76,
            )
        val expectedFirst =
            charArrayOf(
                0x61.toChar(),
                0x62.toChar(),
                0x63.toChar(),
                0x64.toChar(),
                0x65.toChar(),
                0x66.toChar(),
                0x67.toChar(),
                0x68.toChar(),
            )
        val expectedSecond =
            charArrayOf(
                0x69.toChar(),
                0x70.toChar(),
                0x71.toChar(),
                0x72.toChar(),
                0x73.toChar(),
                0x74.toChar(),
                0x75.toChar(),
                0x76.toChar(),
            )
        val loaded = SimdFuncs.load16Unaligned(ascii)
        val (first, second) = SimdFuncs.simdUnpack(loaded)
        assertContentEquals(expectedFirst, first)
        assertContentEquals(expectedSecond, second)
        assertContentEquals(ascii, SimdFuncs.simdPack(first, second))
    }

    @Test
    fun testSimdIsBasicLatinSuccess() {
        val basicLatin =
            charArrayOf(
                0x61.toChar(),
                0x62.toChar(),
                0x63.toChar(),
                0x64.toChar(),
                0x65.toChar(),
                0x66.toChar(),
                0x67.toChar(),
                0x68.toChar(),
            )
        assertTrue(SimdFuncs.simdIsBasicLatin(SimdFuncs.load8Unaligned(basicLatin)))
    }

    @Test
    fun testSimdIsBasicLatinC0() {
        val input =
            charArrayOf(
                0x61.toChar(),
                0x62.toChar(),
                0x63.toChar(),
                0x81.toChar(),
                0x65.toChar(),
                0x66.toChar(),
                0x67.toChar(),
                0x68.toChar(),
            )
        assertFalse(SimdFuncs.simdIsBasicLatin(SimdFuncs.load8Unaligned(input)))
    }

    @Test
    fun testSimdIsBasicLatin0fff() {
        val input =
            charArrayOf(
                0x61.toChar(),
                0x62.toChar(),
                0x63.toChar(),
                0x0FFF.toChar(),
                0x65.toChar(),
                0x66.toChar(),
                0x67.toChar(),
                0x68.toChar(),
            )
        assertFalse(SimdFuncs.simdIsBasicLatin(SimdFuncs.load8Unaligned(input)))
    }

    @Test
    fun testSimdIsBasicLatinFfff() {
        val input =
            charArrayOf(
                0x61.toChar(),
                0x62.toChar(),
                0x63.toChar(),
                0xFFFF.toChar(),
                0x65.toChar(),
                0x66.toChar(),
                0x67.toChar(),
                0x68.toChar(),
            )
        assertFalse(SimdFuncs.simdIsBasicLatin(SimdFuncs.load8Unaligned(input)))
    }

    @Test
    fun testSimdIsAsciiSuccess() {
        val ascii =
            byteArrayOf(
                0x61,
                0x62,
                0x63,
                0x64,
                0x65,
                0x66,
                0x67,
                0x68,
                0x69,
                0x70,
                0x71,
                0x72,
                0x73,
                0x74,
                0x75,
                0x76,
            )
        assertTrue(SimdFuncs.simdIsAscii(SimdFuncs.load16Unaligned(ascii)))
    }

    @Test
    fun testSimdIsAsciiFailure() {
        val input =
            byteArrayOf(
                0x61,
                0x62,
                0x63,
                0x64,
                0x81.toByte(),
                0x66,
                0x67,
                0x68,
                0x69,
                0x70,
                0x71,
                0x72,
                0x73,
                0x74,
                0x75,
                0x76,
            )
        assertFalse(SimdFuncs.simdIsAscii(SimdFuncs.load16Unaligned(input)))
    }

    @Test
    fun testCheckAscii() {
        val input =
            byteArrayOf(
                0x61,
                0x62,
                0x63,
                0x64,
                0x81.toByte(),
                0x66,
                0x67,
                0x68,
                0x69,
                0x70,
                0x71,
                0x72,
                0x73,
                0x74,
                0x75,
                0x76,
            )
        val mask = SimdFuncs.maskAscii(SimdFuncs.load16Unaligned(input))
        assertEquals(1 shl 4, mask)
        assertEquals(4, mask.countTrailingZeroBits())
    }

    @Test
    fun testAlu() {
        val input =
            byteArrayOf(
                0x61,
                0x62,
                0x63,
                0x64,
                0x81.toByte(),
                0x66,
                0x67,
                0x68,
                0x69,
                0x70,
                0x71,
                0x72,
                0x73,
                0x74,
                0x75,
                0x76,
            )
        val nonAsciiMask = SimdFuncs.maskAscii(input.copyOfRange(0, 8))
        assertNotEquals(0, nonAsciiMask)
        assertEquals(16, nonAsciiMask)
        assertTrue(SimdFuncs.simdIsLatin1(charArrayOf('\u0000', '\u007F', '\u00FF')))
        assertFalse(SimdFuncs.simdIsLatin1(charArrayOf('\u0000', '\u0100')))
        assertTrue(SimdFuncs.containsSurrogates(charArrayOf('a', '\uD800')))
        assertFalse(SimdFuncs.containsSurrogates(charArrayOf('a', 'b')))
    }
}
