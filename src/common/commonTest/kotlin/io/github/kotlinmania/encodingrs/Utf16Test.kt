// port-lint: tests utf_16.rs
package io.github.kotlinmania.encodingrs

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class Utf16Test {
    private fun decodeUtf16le(bytes: ByteArray, expect: String) {
        val (decoded, _) = Encoding.UTF_16LE.decodeWithoutBomHandling(bytes)
        assertEquals(expect, decoded)
    }

    private fun decodeUtf16be(bytes: ByteArray, expect: String) {
        val (decoded, _) = Encoding.UTF_16BE.decodeWithoutBomHandling(bytes)
        assertEquals(expect, decoded)
    }

    private fun encodeUtf16le(string: String, expect: ByteArray) {
        // UTF_16LE.encode() outputs UTF-8 per WHATWG Encoding Standard (outputEncoding == UTF_8)
        val (bytes, outputEncoding, hadErrors) = Encoding.UTF_16LE.encode(string)
        assertEquals(Encoding.UTF_8, outputEncoding)
        assertEquals(false, hadErrors)
        assertContentEquals(expect, bytes)
    }

    private fun encodeUtf16be(string: String, expect: ByteArray) {
        // UTF_16BE.encode() outputs UTF-8 per WHATWG Encoding Standard (outputEncoding == UTF_8)
        val (bytes, outputEncoding, hadErrors) = Encoding.UTF_16BE.encode(string)
        assertEquals(Encoding.UTF_8, outputEncoding)
        assertEquals(false, hadErrors)
        assertContentEquals(expect, bytes)
    }

    @Test
    fun testUtf16Decode() {
        decodeUtf16le(byteArrayOf(), "")
        decodeUtf16be(byteArrayOf(), "")

        decodeUtf16le(byteArrayOf(0x61, 0x00, 0x62, 0x00), "\u0061\u0062")
        decodeUtf16be(byteArrayOf(0x00, 0x61, 0x00, 0x62), "\u0061\u0062")

        // BMP, astral surrogate pair, lone surrogates, and odd trailing byte
        decodeUtf16le(
            byteArrayOf(0xE4.toByte(), 0x00, 0x03, 0x26, 0x3D, 0xD8.toByte(), 0xA9.toByte(), 0xDC.toByte()),
            "\u00E4\u2603\uD83D\uDCA9",
        )
        decodeUtf16be(
            byteArrayOf(0x00, 0xE4.toByte(), 0x26, 0x03, 0xD8.toByte(), 0x3D, 0xDC.toByte(), 0xA9.toByte()),
            "\u00E4\u2603\uD83D\uDCA9",
        )
        // Lone high surrogate followed by ASCII
        decodeUtf16le(byteArrayOf(0x3D, 0xD8.toByte(), 0x61, 0x00), "\uFFFDa")
        decodeUtf16be(byteArrayOf(0xD8.toByte(), 0x3D, 0x00, 0x61), "\uFFFDa")
        // Lone low surrogate
        decodeUtf16le(byteArrayOf(0xA9.toByte(), 0xDC.toByte()), "\uFFFD")
        decodeUtf16be(byteArrayOf(0xDC.toByte(), 0xA9.toByte()), "\uFFFD")
        // Odd trailing byte
        decodeUtf16le(byteArrayOf(0x61, 0x00, 0x62), "a\uFFFD")
        decodeUtf16be(byteArrayOf(0x00, 0x61, 0x00), "a\uFFFD")
    }

    @Test
    fun testUtf16Encode() {
        encodeUtf16be("", byteArrayOf())
        encodeUtf16le("", byteArrayOf())
        encodeUtf16be("ab\u00E4\u2603\uD83D\uDCA9", "ab\u00E4\u2603\uD83D\uDCA9".encodeToByteArray())
        encodeUtf16le("ab\u00E4\u2603\uD83D\uDCA9", "ab\u00E4\u2603\uD83D\uDCA9".encodeToByteArray())
    }

    @Test
    fun testUtf16beDecodeOneByOne() {
        val input = byteArrayOf(0x00, 0x61, 0x00, 0xE4.toByte(), 0x26, 0x03, 0xD8.toByte(), 0x3D, 0xDC.toByte(), 0xA9.toByte())
        val output = CharArray(20)
        val collected = StringBuilder()
        val decoder = Utf16Decoder.new(true)
        for (i in input.indices) {
            val b = byteArrayOf(input[i])
            val (result, read, written) = decoder.decodeToUtf16Raw(b, output, i == input.lastIndex)
            assertEquals(DecoderResult.InputEmpty, result)
            assertEquals(1, read)
            collected.append(output.concatToString(0, written))
        }
        assertEquals("a\u00E4\u2603\uD83D\uDCA9", collected.toString())
    }

    @Test
    fun testUtf16leDecodeOneByOne() {
        val input = byteArrayOf(0x61, 0x00, 0xE4.toByte(), 0x00, 0x03, 0x26, 0x3D, 0xD8.toByte(), 0xA9.toByte(), 0xDC.toByte())
        val output = CharArray(20)
        val collected = StringBuilder()
        val decoder = Utf16Decoder.new(false)
        for (i in input.indices) {
            val b = byteArrayOf(input[i])
            val (result, read, written) = decoder.decodeToUtf16Raw(b, output, i == input.lastIndex)
            assertEquals(DecoderResult.InputEmpty, result)
            assertEquals(1, read)
            collected.append(output.concatToString(0, written))
        }
        assertEquals("a\u00E4\u2603\uD83D\uDCA9", collected.toString())
    }

    @Test
    fun testUtf16beDecodeThreeAtATime() {
        val input = byteArrayOf(0x00, 0xE4.toByte(), 0x26, 0x03, 0xD8.toByte(), 0x3D, 0xDC.toByte(), 0xA9.toByte(), 0x00, 0x61, 0x00, 0xE4.toByte())
        val output = CharArray(20)
        val collected = StringBuilder()
        val decoder = Utf16Decoder.new(true)
        var i = 0
        while (i < input.size) {
            val chunkLen = minOf(3, input.size - i)
            val chunk = input.copyOfRange(i, i + chunkLen)
            val isLast = i + chunkLen == input.size
            val (result, read, written) = decoder.decodeToUtf16Raw(chunk, output, isLast)
            assertEquals(DecoderResult.InputEmpty, result)
            assertEquals(chunkLen, read)
            collected.append(output.concatToString(0, written))
            i += chunkLen
        }
        assertEquals("\u00E4\u2603\uD83D\uDCA9a\u00E4", collected.toString())
    }

    @Test
    fun testUtf16leDecodeThreeAtATime() {
        val input = byteArrayOf(0xE4.toByte(), 0x00, 0x03, 0x26, 0x3D, 0xD8.toByte(), 0xA9.toByte(), 0xDC.toByte(), 0x61, 0x00, 0xE4.toByte(), 0x00)
        val output = CharArray(20)
        val collected = StringBuilder()
        val decoder = Utf16Decoder.new(false)
        var i = 0
        while (i < input.size) {
            val chunkLen = minOf(3, input.size - i)
            val chunk = input.copyOfRange(i, i + chunkLen)
            val isLast = i + chunkLen == input.size
            val (result, read, written) = decoder.decodeToUtf16Raw(chunk, output, isLast)
            assertEquals(DecoderResult.InputEmpty, result)
            assertEquals(chunkLen, read)
            collected.append(output.concatToString(0, written))
            i += chunkLen
        }
        assertEquals("\u00E4\u2603\uD83D\uDCA9a\u00E4", collected.toString())
    }

    @Test
    fun testUtf16leDecodeBomPrefixedSplitBytePair() {
        val output = CharArray(20)
        val decoder = Utf16Decoder.new(false)
        val (res1, read1, written1) = decoder.decodeToUtf16Raw(byteArrayOf(0xFF.toByte()), output, false)
        assertEquals(DecoderResult.InputEmpty, res1)
        assertEquals(1, read1)
        assertEquals(0, written1)

        val (res2, read2, written2) = decoder.decodeToUtf16Raw(byteArrayOf(0xFD.toByte()), output, true)
        assertEquals(DecoderResult.InputEmpty, res2)
        assertEquals(1, read2)
        assertEquals(1, written2)
        assertEquals(0xFDFF.toChar(), output[0])
    }

    @Test
    fun testUtf16beDecodeBomPrefixedSplitBytePair() {
        val output = CharArray(20)
        val decoder = Utf16Decoder.new(true)
        val (res1, read1, written1) = decoder.decodeToUtf16Raw(byteArrayOf(0xFE.toByte()), output, false)
        assertEquals(DecoderResult.InputEmpty, res1)
        assertEquals(1, read1)
        assertEquals(0, written1)

        val (res2, read2, written2) = decoder.decodeToUtf16Raw(byteArrayOf(0xFD.toByte()), output, true)
        assertEquals(DecoderResult.InputEmpty, res2)
        assertEquals(1, read2)
        assertEquals(1, written2)
        assertEquals(0xFEFD.toChar(), output[0])
    }

    @Test
    fun testUtf16leDecodeBomPrefix() {
        val output = CharArray(20)
        val decoder = Utf16Decoder.new(false)
        val (res, read, written) = decoder.decodeToUtf16Raw(byteArrayOf(0xFF.toByte()), output, true)
        assertEquals(DecoderResult.Malformed(1u, 0u), res)
        assertEquals(1, read)
        assertEquals(0, written)
    }

    @Test
    fun testUtf16beDecodeBomPrefix() {
        val output = CharArray(20)
        val decoder = Utf16Decoder.new(true)
        val (res, read, written) = decoder.decodeToUtf16Raw(byteArrayOf(0xFE.toByte()), output, true)
        assertEquals(DecoderResult.Malformed(1u, 0u), res)
        assertEquals(1, read)
        assertEquals(0, written)
    }

    @Test
    fun testUtf16leDecodeNearEnd() {
        val output = ByteArray(4)
        val decoder = Utf16Decoder.new(false)
        val (res1, read1, written1) = decoder.decodeToUtf8Raw(byteArrayOf(0x03), output, false)
        assertEquals(DecoderResult.InputEmpty, res1)
        assertEquals(1, read1)
        assertEquals(0, written1)

        val (res2, read2, written2) = decoder.decodeToUtf8Raw(byteArrayOf(0x26, 0x03, 0x26), output, false)
        assertEquals(DecoderResult.OutputFull, res2)
        assertEquals(1, read2)
        assertEquals(3, written2)
        assertEquals(0xE2.toByte(), output[0])
        assertEquals(0x98.toByte(), output[1])
        assertEquals(0x83.toByte(), output[2])
    }

    @Test
    fun testUtf16beDecodeNearEnd() {
        val output = ByteArray(4)
        val decoder = Utf16Decoder.new(true)
        val (res1, read1, written1) = decoder.decodeToUtf8Raw(byteArrayOf(0x26), output, false)
        assertEquals(DecoderResult.InputEmpty, res1)
        assertEquals(1, read1)
        assertEquals(0, written1)

        val (res2, read2, written2) = decoder.decodeToUtf8Raw(byteArrayOf(0x03, 0x26, 0x03), output, false)
        assertEquals(DecoderResult.OutputFull, res2)
        assertEquals(1, read2)
        assertEquals(3, written2)
        assertEquals(0xE2.toByte(), output[0])
        assertEquals(0x98.toByte(), output[1])
        assertEquals(0x83.toByte(), output[2])
    }
}
