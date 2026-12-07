package io.github.kotlinmania.encodingrs

import io.github.kotlinmania.serde.SerdeError
import io.github.kotlinmania.serde.SerdeResult
import io.github.kotlinmania.serdecore.de.Deserialize
import io.github.kotlinmania.serdecore.de.Deserializer
import io.github.kotlinmania.serdecore.de.Visitor
import io.github.kotlinmania.serdecore.ser.Serialize
import io.github.kotlinmania.serdecore.ser.Serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EncodingTest {
    private fun sniffToUtf16(
        initialEncoding: Encoding,
        expectedEncoding: Encoding,
        bytes: ByteArray,
        expect: CharArray,
        breaks: IntArray,
    ) {
        val decoder = initialEncoding.newDecoder()
        val capacity = decoder.maxUtf16BufferLength(bytes.size) ?: bytes.size
        val dest = CharArray(capacity)

        var totalWritten = 0
        var start = 0
        for (br in breaks) {
            val slice = bytes.copyOfRange(start, br)
            val subDest = CharArray(dest.size - totalWritten)
            val res = decoder.decodeToUtf16(slice, subDest, false)
            subDest.copyInto(dest, destinationOffset = totalWritten, startIndex = 0, endIndex = res.written)
            totalWritten += res.written
            assertEquals(br - start, res.read)
            assertEquals(CoderResult.InputEmpty, res.result)
            start = br
        }
        val slice = bytes.copyOfRange(start, bytes.size)
        val subDest = CharArray(dest.size - totalWritten)
        val res = decoder.decodeToUtf16(slice, subDest, true)
        subDest.copyInto(dest, destinationOffset = totalWritten, startIndex = 0, endIndex = res.written)
        totalWritten += res.written
        assertEquals(CoderResult.InputEmpty, res.result)
        assertEquals(bytes.size - start, res.read)
        assertEquals(expect.size, totalWritten)
        val actualChars = dest.copyOf(totalWritten)
        assertTrue(expect.contentEquals(actualChars))
        assertEquals(expectedEncoding, decoder.encoding())
    }

    @Test
    fun testBomSniffing() {
        // ASCII
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(),
        )
        // UTF-8
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(1),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(2),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(3),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(4),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(2, 3),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(1, 2),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(1, 3),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61, 0x62),
            charArrayOf('a', 'b'),
            intArrayOf(1, 2, 3, 4),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_8,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()),
            charArrayOf(),
            intArrayOf(),
        )
        // Not UTF-8
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0x61, 0x62),
            charArrayOf(0x00EF.toChar(), 0x00BB.toChar(), 'a', 'b'),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0x61, 0x62),
            charArrayOf(0x00EF.toChar(), 0x00BB.toChar(), 'a', 'b'),
            intArrayOf(1),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xEF.toByte(), 0x61, 0x62),
            charArrayOf(0x00EF.toChar(), 'a', 'b'),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xEF.toByte(), 0x61, 0x62),
            charArrayOf(0x00EF.toChar(), 'a', 'b'),
            intArrayOf(1),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte()),
            charArrayOf(0x00EF.toChar(), 0x00BB.toChar()),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xEF.toByte(), 0xBB.toByte()),
            charArrayOf(0x00EF.toChar(), 0x00BB.toChar()),
            intArrayOf(1),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xEF.toByte()),
            charArrayOf(0x00EF.toChar()),
            intArrayOf(),
        )
        // Not UTF-16
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xFE.toByte(), 0x61, 0x62),
            charArrayOf(0x00FE.toChar(), 'a', 'b'),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xFE.toByte(), 0x61, 0x62),
            charArrayOf(0x00FE.toChar(), 'a', 'b'),
            intArrayOf(1),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xFE.toByte()),
            charArrayOf(0x00FE.toChar()),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xFF.toByte(), 0x61, 0x62),
            charArrayOf(0x00FF.toChar(), 'a', 'b'),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xFF.toByte(), 0x61, 0x62),
            charArrayOf(0x00FF.toChar(), 'a', 'b'),
            intArrayOf(1),
        )
        sniffToUtf16(
            WINDOWS_1252,
            WINDOWS_1252,
            byteArrayOf(0xFF.toByte()),
            charArrayOf(0x00FF.toChar()),
            intArrayOf(),
        )
        // UTF-16
        sniffToUtf16(
            WINDOWS_1252,
            UTF_16BE,
            byteArrayOf(0xFE.toByte(), 0xFF.toByte()),
            charArrayOf(),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_16BE,
            byteArrayOf(0xFE.toByte(), 0xFF.toByte()),
            charArrayOf(),
            intArrayOf(1),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_16LE,
            byteArrayOf(0xFF.toByte(), 0xFE.toByte()),
            charArrayOf(),
            intArrayOf(),
        )
        sniffToUtf16(
            WINDOWS_1252,
            UTF_16LE,
            byteArrayOf(0xFF.toByte(), 0xFE.toByte()),
            charArrayOf(),
            intArrayOf(1),
        )
    }

    @Test
    fun testOutputEncoding() {
        assertEquals(UTF_8, REPLACEMENT.outputEncoding())
        assertEquals(UTF_8, UTF_16BE.outputEncoding())
        assertEquals(UTF_8, UTF_16LE.outputEncoding())
        assertEquals(UTF_8, UTF_8.outputEncoding())
        assertEquals(WINDOWS_1252, WINDOWS_1252.outputEncoding())
        assertEquals(UTF_8, REPLACEMENT.newEncoder().encoding())
        assertEquals(UTF_8, UTF_16BE.newEncoder().encoding())
        assertEquals(UTF_8, UTF_16LE.newEncoder().encoding())
        assertEquals(UTF_8, UTF_8.newEncoder().encoding())
        assertEquals(WINDOWS_1252, WINDOWS_1252.newEncoder().encoding())
    }

    @Test
    fun testLabelResolution() {
        assertEquals(UTF_8, Encoding.forLabel("utf-8".encodeToByteArray()))
        assertEquals(UTF_8, Encoding.forLabel("UTF-8".encodeToByteArray()))
        assertEquals(
            UTF_8,
            Encoding.forLabel(" \t \n \u000C \n utf-8 \r \n \t \u000C ".encodeToByteArray()),
        )
        assertNull(Encoding.forLabel("utf-8 _".encodeToByteArray()))
        assertNull(Encoding.forLabel("bogus".encodeToByteArray()))
        assertNull(Encoding.forLabel("bogusbogusbogusbogus".encodeToByteArray()))
    }

    @Test
    fun testDecodeValidWindows1257ToCow() {
        val (str, encoding, hadErrors) = WINDOWS_1257.decode(byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xE4.toByte()))
        assertEquals("abc\u20AC\u00E4", str)
        assertEquals(WINDOWS_1257, encoding)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeInvalidWindows1257ToCow() {
        val (str, encoding, hadErrors) = WINDOWS_1257.decode(byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xA1.toByte(), 0xE4.toByte()))
        assertEquals("abc\u20AC\uFFFD\u00E4", str)
        assertEquals(WINDOWS_1257, encoding)
        assertTrue(hadErrors)
    }

    @Test
    fun testDecodeAsciiOnlyWindows1257ToCow() {
        val (str, encoding, hadErrors) = WINDOWS_1257.decode(byteArrayOf(0x61, 0x62, 0x63))
        assertEquals("abc", str)
        assertEquals(WINDOWS_1257, encoding)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeBomfulValidUtf8AsWindows1257ToCow() {
        val (str, encoding, hadErrors) =
            WINDOWS_1257.decode(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0xC3.toByte(), 0xA4.toByte()))
        assertEquals("\u20AC\u00E4", str)
        assertEquals(UTF_8, encoding)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeBomfulInvalidUtf8AsWindows1257ToCow() {
        val (str, encoding, hadErrors) =
            WINDOWS_1257.decode(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0x80.toByte(), 0xC3.toByte(), 0xA4.toByte()))
        assertEquals("\u20AC\uFFFD\u00E4", str)
        assertEquals(UTF_8, encoding)
        assertTrue(hadErrors)
    }

    @Test
    fun testDecodeBomfulValidUtf8AsUtf8ToCow() {
        val (str, encoding, hadErrors) =
            UTF_8.decode(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0xC3.toByte(), 0xA4.toByte()))
        assertEquals("\u20AC\u00E4", str)
        assertEquals(UTF_8, encoding)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeBomfulInvalidUtf8AsUtf8ToCow() {
        val (str, encoding, hadErrors) =
            UTF_8.decode(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0x80.toByte(), 0xC3.toByte(), 0xA4.toByte()))
        assertEquals("\u20AC\uFFFD\u00E4", str)
        assertEquals(UTF_8, encoding)
        assertTrue(hadErrors)
    }

    @Test
    fun testDecodeBomfulValidUtf8AsUtf8ToCowWithBomRemoval() {
        val (str, hadErrors) =
            UTF_8.decodeWithBomRemoval(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0xC3.toByte(), 0xA4.toByte()))
        assertEquals("\u20AC\u00E4", str)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeBomfulValidUtf8AsWindows1257ToCowWithBomRemoval() {
        val (str, hadErrors) =
            WINDOWS_1257.decodeWithBomRemoval(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0xC3.toByte(), 0xA4.toByte()))
        assertEquals("\u013C\u00BB\u00E6\u0101\u201A\u00AC\u0106\u00A4", str)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeValidWindows1257ToCowWithBomRemoval() {
        val (str, hadErrors) =
            WINDOWS_1257.decodeWithBomRemoval(byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xE4.toByte()))
        assertEquals("abc\u20AC\u00E4", str)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeInvalidWindows1257ToCowWithBomRemoval() {
        val (str, hadErrors) =
            WINDOWS_1257.decodeWithBomRemoval(byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xA1.toByte(), 0xE4.toByte()))
        assertEquals("abc\u20AC\uFFFD\u00E4", str)
        assertTrue(hadErrors)
    }

    @Test
    fun testDecodeAsciiOnlyWindows1257ToCowWithBomRemoval() {
        val (str, hadErrors) =
            WINDOWS_1257.decodeWithBomRemoval(byteArrayOf(0x61, 0x62, 0x63))
        assertEquals("abc", str)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeBomfulValidUtf8ToCowWithoutBomHandling() {
        val (str, hadErrors) =
            UTF_8.decodeWithoutBomHandling(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0xC3.toByte(), 0xA4.toByte()))
        assertEquals("\uFEFF\u20AC\u00E4", str)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeBomfulInvalidUtf8ToCowWithoutBomHandling() {
        val (str, hadErrors) =
            UTF_8.decodeWithoutBomHandling(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0x80.toByte(), 0xC3.toByte(), 0xA4.toByte()))
        assertEquals("\uFEFF\u20AC\uFFFD\u00E4", str)
        assertTrue(hadErrors)
    }

    @Test
    fun testDecodeValidWindows1257ToCowWithoutBomHandling() {
        val (str, hadErrors) =
            WINDOWS_1257.decodeWithoutBomHandling(byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xE4.toByte()))
        assertEquals("abc\u20AC\u00E4", str)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeInvalidWindows1257ToCowWithoutBomHandling() {
        val (str, hadErrors) =
            WINDOWS_1257.decodeWithoutBomHandling(byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xA1.toByte(), 0xE4.toByte()))
        assertEquals("abc\u20AC\uFFFD\u00E4", str)
        assertTrue(hadErrors)
    }

    @Test
    fun testDecodeAsciiOnlyWindows1257ToCowWithoutBomHandling() {
        val (str, hadErrors) =
            WINDOWS_1257.decodeWithoutBomHandling(byteArrayOf(0x61, 0x62, 0x63))
        assertEquals("abc", str)
        assertFalse(hadErrors)
    }

    @Test
    fun testDecodeBomfulValidUtf8ToCowWithoutBomHandlingAndWithoutReplacement() {
        val res =
            UTF_8.decodeWithoutBomHandlingAndWithoutReplacement(
                byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0xC3.toByte(), 0xA4.toByte()),
            )
        assertEquals("\uFEFF\u20AC\u00E4", res)
    }

    @Test
    fun testDecodeBomfulInvalidUtf8ToCowWithoutBomHandlingAndWithoutReplacement() {
        val res =
            UTF_8.decodeWithoutBomHandlingAndWithoutReplacement(
                byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0xE2.toByte(), 0x82.toByte(), 0xAC.toByte(), 0x80.toByte(), 0xC3.toByte(), 0xA4.toByte()),
            )
        assertNull(res)
    }

    @Test
    fun testDecodeValidWindows1257ToCowWithoutBomHandlingAndWithoutReplacement() {
        val res =
            WINDOWS_1257.decodeWithoutBomHandlingAndWithoutReplacement(
                byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xE4.toByte()),
            )
        assertEquals("abc\u20AC\u00E4", res)
    }

    @Test
    fun testDecodeInvalidWindows1257ToCowWithoutBomHandlingAndWithoutReplacement() {
        val res =
            WINDOWS_1257.decodeWithoutBomHandlingAndWithoutReplacement(
                byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xA1.toByte(), 0xE4.toByte()),
            )
        assertNull(res)
    }

    @Test
    fun testDecodeAsciiOnlyWindows1257ToCowWithoutBomHandlingAndWithoutReplacement() {
        val res =
            WINDOWS_1257.decodeWithoutBomHandlingAndWithoutReplacement(
                byteArrayOf(0x61, 0x62, 0x63),
            )
        assertEquals("abc", res)
    }

    @Test
    fun testEncodeAsciiOnlyWindows1257ToCow() {
        val (bytes, encoding, hadErrors) = WINDOWS_1257.encode("abc")
        assertTrue(byteArrayOf(0x61, 0x62, 0x63).contentEquals(bytes))
        assertEquals(WINDOWS_1257, encoding)
        assertFalse(hadErrors)
    }

    @Test
    fun testEncodeValidWindows1257ToCow() {
        val (bytes, encoding, hadErrors) = WINDOWS_1257.encode("abc\u20AC\u00E4")
        assertTrue(byteArrayOf(0x61, 0x62, 0x63, 0x80.toByte(), 0xE4.toByte()).contentEquals(bytes))
        assertEquals(WINDOWS_1257, encoding)
        assertFalse(hadErrors)
    }

    @Test
    fun testUtf16SpaceWithOneBomByte() {
        val decoder = UTF_16LE.newDecoder()
        val needed = decoder.maxUtf16BufferLength(1)!!
        val sub1 = CharArray(needed)
        val res1 = decoder.decodeToUtf16(byteArrayOf(0xFF.toByte()), sub1, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val res2 = decoder.decodeToUtf16(byteArrayOf(0xFF.toByte()), sub1, true)
        assertEquals(CoderResult.InputEmpty, res2.result)
    }

    @Test
    fun testUtf8SpaceWithOneBomByte() {
        val decoder = UTF_8.newDecoder()
        val needed = decoder.maxUtf16BufferLength(1)!!
        val sub1 = CharArray(needed)
        val res1 = decoder.decodeToUtf16(byteArrayOf(0xFF.toByte()), sub1, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val res2 = decoder.decodeToUtf16(byteArrayOf(0xFF.toByte()), sub1, true)
        assertEquals(CoderResult.InputEmpty, res2.result)
    }

    @Test
    fun testUtf16SpaceWithTwoBomBytes() {
        val decoder = UTF_16LE.newDecoder()
        val needed = decoder.maxUtf16BufferLength(1)!!
        val sub = CharArray(needed)
        val res1 = decoder.decodeToUtf16(byteArrayOf(0xEF.toByte()), sub, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val res2 = decoder.decodeToUtf16(byteArrayOf(0xBB.toByte()), sub, false)
        assertEquals(CoderResult.InputEmpty, res2.result)

        val res3 = decoder.decodeToUtf16(byteArrayOf(0xFF.toByte()), sub, true)
        assertEquals(CoderResult.InputEmpty, res3.result)
    }

    @Test
    fun testUtf8SpaceWithTwoBomBytes() {
        val decoder = UTF_8.newDecoder()
        val needed = decoder.maxUtf16BufferLength(1)!!
        val sub = CharArray(needed)
        val res1 = decoder.decodeToUtf16(byteArrayOf(0xEF.toByte()), sub, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val res2 = decoder.decodeToUtf16(byteArrayOf(0xBB.toByte()), sub, false)
        assertEquals(CoderResult.InputEmpty, res2.result)

        val res3 = decoder.decodeToUtf16(byteArrayOf(0xFF.toByte()), sub, true)
        assertEquals(CoderResult.InputEmpty, res3.result)
    }

    @Test
    fun testUtf16SpaceWithOneBomByteAndASecondByteInSameCall() {
        val decoder = UTF_16LE.newDecoder()
        val needed = decoder.maxUtf16BufferLength(2)!!
        val dst = CharArray(needed)
        val res = decoder.decodeToUtf16(byteArrayOf(0xFF.toByte(), 0xFF.toByte()), dst, true)
        assertEquals(CoderResult.InputEmpty, res.result)
    }

    @Test
    fun testTooShortBufferWithIso2022JpAsciiFromUtf8() {
        val dst = ByteArray(8)
        val encoder = ISO_2022_JP.newEncoder()
        val res1 = encoder.encodeFromUtf8("", dst, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val res2 = encoder.encodeFromUtf8("", dst, true)
        assertEquals(CoderResult.InputEmpty, res2.result)
    }

    @Test
    fun testTooShortBufferWithIso2022JpRomanFromUtf8() {
        val dst = ByteArray(16)
        val encoder = ISO_2022_JP.newEncoder()
        val res1 = encoder.encodeFromUtf8("\u00A5", dst, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val res2 = encoder.encodeFromUtf8("", dst.copyOfRange(0, 8), false)
        assertEquals(CoderResult.InputEmpty, res2.result)

        val res3 = encoder.encodeFromUtf8("", dst.copyOfRange(0, 8), true)
        assertEquals(CoderResult.OutputFull, res3.result)
    }

    @Test
    fun testBufferEndIso2022JpFromUtf8() {
        val dst = ByteArray(18)
        val encoder1 = ISO_2022_JP.newEncoder()
        val res1 = encoder1.encodeFromUtf8("\u00A5\uD83D\uDCA9", dst, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val encoder2 = ISO_2022_JP.newEncoder()
        val res2 = encoder2.encodeFromUtf8("\u00A5\uD83D\uDCA9", dst, true)
        assertEquals(CoderResult.OutputFull, res2.result)

        val encoder3 = ISO_2022_JP.newEncoder()
        val res3 = encoder3.encodeFromUtf8("\uD83D\uDCA9", dst.copyOfRange(0, 13), false)
        assertEquals(CoderResult.InputEmpty, res3.result)

        val encoder4 = ISO_2022_JP.newEncoder()
        val res4 = encoder4.encodeFromUtf8("\uD83D\uDCA9", dst.copyOfRange(0, 13), true)
        assertEquals(CoderResult.InputEmpty, res4.result)
    }

    @Test
    fun testTooShortBufferWithIso2022JpAsciiFromUtf16() {
        val dst = ByteArray(8)
        val encoder = ISO_2022_JP.newEncoder()
        val res1 = encoder.encodeFromUtf16(charArrayOf(), dst, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val res2 = encoder.encodeFromUtf16(charArrayOf(), dst, true)
        assertEquals(CoderResult.InputEmpty, res2.result)
    }

    @Test
    fun testTooShortBufferWithIso2022JpRomanFromUtf16() {
        val dst = ByteArray(16)
        val encoder = ISO_2022_JP.newEncoder()
        val res1 = encoder.encodeFromUtf16(charArrayOf(0x00A5.toChar()), dst, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val res2 = encoder.encodeFromUtf16(charArrayOf(), dst.copyOfRange(0, 8), false)
        assertEquals(CoderResult.InputEmpty, res2.result)

        val res3 = encoder.encodeFromUtf16(charArrayOf(), dst.copyOfRange(0, 8), true)
        assertEquals(CoderResult.OutputFull, res3.result)
    }

    @Test
    fun testBufferEndIso2022JpFromUtf16() {
        val dst = ByteArray(18)
        val encoder1 = ISO_2022_JP.newEncoder()
        val res1 = encoder1.encodeFromUtf16(charArrayOf(0x00A5.toChar(), 0xD83D.toChar(), 0xDCA9.toChar()), dst, false)
        assertEquals(CoderResult.InputEmpty, res1.result)

        val encoder2 = ISO_2022_JP.newEncoder()
        val res2 = encoder2.encodeFromUtf16(charArrayOf(0x00A5.toChar(), 0xD83D.toChar(), 0xDCA9.toChar()), dst, true)
        assertEquals(CoderResult.OutputFull, res2.result)

        val encoder3 = ISO_2022_JP.newEncoder()
        val res3 = encoder3.encodeFromUtf16(charArrayOf(0xD83D.toChar(), 0xDCA9.toChar()), dst.copyOfRange(0, 13), false)
        assertEquals(CoderResult.InputEmpty, res3.result)

        val encoder4 = ISO_2022_JP.newEncoder()
        val res4 = encoder4.encodeFromUtf16(charArrayOf(0xD83D.toChar(), 0xDCA9.toChar()), dst.copyOfRange(0, 13), true)
        assertEquals(CoderResult.InputEmpty, res4.result)
    }

    @Test
    fun testBufferEndUtf16be() {
        val decoder = UTF_16BE.newDecoderWithoutBomHandling()
        val dest = ByteArray(4)
        val res = decoder.decodeToUtf8(byteArrayOf(0xD8.toByte(), 0x00), dest, false)
        assertEquals(DecodeResult(CoderResult.InputEmpty, 2, 0, false), res)

        decoder.decodeToUtf8(byteArrayOf(0xD8.toByte(), 0x00), dest, true)
    }

    @Test
    fun testHash() {
        val encodings = mutableSetOf<Encoding>()
        encodings.add(UTF_8)
        encodings.add(ISO_2022_JP)
        assertTrue(encodings.contains(UTF_8))
        assertTrue(encodings.contains(ISO_2022_JP))
        assertFalse(encodings.contains(WINDOWS_1252))
        encodings.remove(ISO_2022_JP)
        assertFalse(encodings.contains(ISO_2022_JP))
    }

    @Test
    fun testIso2022JpNcrExtraFromUtf16() {
        val dst = ByteArray(17)
        val encoder = ISO_2022_JP.newEncoder()
        val outcome =
            encoder.encodeFromUtf16(charArrayOf(0x3041.toChar(), 0xFFFF.toChar()), dst, true)
        assertEquals(CoderResult.OutputFull, outcome.result)
    }

    @Test
    fun testIso2022JpNcrExtraFromUtf8() {
        val dst = ByteArray(17)
        val encoder = ISO_2022_JP.newEncoder()
        val outcome =
            encoder.encodeFromUtf8("\u3041\uFFFF", dst, true)
        assertEquals(CoderResult.OutputFull, outcome.result)
    }

    @Test
    fun testSerde() {
        val demo =
            Demo(
                num = 42u,
                name = "foo",
                enc = UTF_8,
            )

        val serialized =
            io.github.kotlinmania.serdejson
                .toStr(demo)
                .getOrThrow()
        val deserialized =
            io.github.kotlinmania.serdejson
                .fromStr(serialized, Demo)
                .getOrThrow()
        assertEquals(demo, deserialized)

        // bincode roundtrip unported: bincode-kotlin has no Maven Central publication yet
    }

    @Test
    fun testMaxLengthWithBomToUtf8() {
        val decoder = REPLACEMENT.newDecoder()
        val input = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 'A'.code.toByte())
        val needed = decoder.maxUtf8BufferLengthWithoutReplacement(input.size)!!
        val subOutput = ByteArray(needed)
        val (result, read, written) = decoder.decodeToUtf8WithoutReplacement(input, subOutput, true)
        assertEquals(DecoderResult.InputEmpty, result)
        assertEquals(input.size, read)
        assertEquals(1, written)
        assertEquals('A'.code.toByte(), subOutput[0])
    }

    @Test
    fun testIsSingleByte() {
        assertFalse(BIG5.isSingleByte())
        assertFalse(EUC_JP.isSingleByte())
        assertFalse(EUC_KR.isSingleByte())
        assertFalse(GB18030.isSingleByte())
        assertFalse(GBK.isSingleByte())
        assertFalse(REPLACEMENT.isSingleByte())
        assertFalse(SHIFT_JIS.isSingleByte())
        assertFalse(UTF_8.isSingleByte())
        assertFalse(UTF_16BE.isSingleByte())
        assertFalse(UTF_16LE.isSingleByte())
        assertFalse(ISO_2022_JP.isSingleByte())

        assertTrue(IBM866.isSingleByte())
        assertTrue(ISO_8859_2.isSingleByte())
        assertTrue(ISO_8859_3.isSingleByte())
        assertTrue(ISO_8859_4.isSingleByte())
        assertTrue(ISO_8859_5.isSingleByte())
        assertTrue(ISO_8859_6.isSingleByte())
        assertTrue(ISO_8859_7.isSingleByte())
        assertTrue(ISO_8859_8.isSingleByte())
        assertTrue(ISO_8859_10.isSingleByte())
        assertTrue(ISO_8859_13.isSingleByte())
        assertTrue(ISO_8859_14.isSingleByte())
        assertTrue(ISO_8859_15.isSingleByte())
        assertTrue(ISO_8859_16.isSingleByte())
        assertTrue(ISO_8859_8_I.isSingleByte())
        assertTrue(KOI8_R.isSingleByte())
        assertTrue(KOI8_U.isSingleByte())
        assertTrue(MACINTOSH.isSingleByte())
        assertTrue(WINDOWS_874.isSingleByte())
        assertTrue(WINDOWS_1250.isSingleByte())
        assertTrue(WINDOWS_1251.isSingleByte())
        assertTrue(WINDOWS_1252.isSingleByte())
        assertTrue(WINDOWS_1253.isSingleByte())
        assertTrue(WINDOWS_1254.isSingleByte())
        assertTrue(WINDOWS_1255.isSingleByte())
        assertTrue(WINDOWS_1256.isSingleByte())
        assertTrue(WINDOWS_1257.isSingleByte())
        assertTrue(WINDOWS_1258.isSingleByte())
        assertTrue(X_MAC_CYRILLIC.isSingleByte())
        assertTrue(X_USER_DEFINED.isSingleByte())
    }

    @Test
    fun testLatin1ByteCompatibleUpTo() {
        val buffer = byteArrayOf('a'.code.toByte(), 0x81.toByte(), 0xB6.toByte(), 0xF6.toByte(), 0xF0.toByte(), 0x82.toByte(), 0xB4.toByte())
        assertEquals(1, BIG5.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, EUC_JP.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, EUC_KR.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, GB18030.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, GBK.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertNull(REPLACEMENT.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, SHIFT_JIS.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, UTF_8.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertNull(UTF_16BE.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertNull(UTF_16LE.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, ISO_2022_JP.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))

        assertEquals(1, IBM866.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(2, ISO_8859_2.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(2, ISO_8859_3.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(2, ISO_8859_4.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(2, ISO_8859_5.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(2, ISO_8859_6.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(2, ISO_8859_7.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(3, ISO_8859_8.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(2, ISO_8859_10.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(4, ISO_8859_13.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(4, ISO_8859_14.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(6, ISO_8859_15.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(4, ISO_8859_16.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(3, ISO_8859_8_I.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, KOI8_R.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, KOI8_U.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, MACINTOSH.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(2, WINDOWS_874.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(4, WINDOWS_1250.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, WINDOWS_1251.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(5, WINDOWS_1252.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(3, WINDOWS_1253.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(4, WINDOWS_1254.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(3, WINDOWS_1255.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, WINDOWS_1256.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(4, WINDOWS_1257.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(4, WINDOWS_1258.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, X_MAC_CYRILLIC.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))
        assertEquals(1, X_USER_DEFINED.newDecoderWithoutBomHandling().latin1ByteCompatibleUpTo(buffer))

        assertNull(UTF_8.newDecoder().latin1ByteCompatibleUpTo(buffer))

        val decoder = UTF_8.newDecoder()
        val output = CharArray(4)
        decoder.decodeToUtf16(byteArrayOf(0xEF.toByte()), output, false)
        assertNull(decoder.latin1ByteCompatibleUpTo(buffer))
        decoder.decodeToUtf16(byteArrayOf(0xBB.toByte(), 0xBF.toByte()), output, false)
        assertEquals(1, decoder.latin1ByteCompatibleUpTo(buffer))
        decoder.decodeToUtf16(byteArrayOf(0xEF.toByte()), output, false)
        assertNull(decoder.latin1ByteCompatibleUpTo(buffer))
    }

    @Test
    fun testInitStaticsAndBorrowableMetadata() {
        val pairs =
            listOf(
                BIG5_INIT to BIG5,
                EUC_JP_INIT to EUC_JP,
                EUC_KR_INIT to EUC_KR,
                GB18030_INIT to GB18030,
                GBK_INIT to GBK,
                IBM866_INIT to IBM866,
                ISO_2022_JP_INIT to ISO_2022_JP,
                ISO_8859_10_INIT to ISO_8859_10,
                ISO_8859_13_INIT to ISO_8859_13,
                ISO_8859_14_INIT to ISO_8859_14,
                ISO_8859_15_INIT to ISO_8859_15,
                ISO_8859_16_INIT to ISO_8859_16,
                ISO_8859_2_INIT to ISO_8859_2,
                ISO_8859_3_INIT to ISO_8859_3,
                ISO_8859_4_INIT to ISO_8859_4,
                ISO_8859_5_INIT to ISO_8859_5,
                ISO_8859_6_INIT to ISO_8859_6,
                ISO_8859_7_INIT to ISO_8859_7,
                ISO_8859_8_INIT to ISO_8859_8,
                ISO_8859_8_I_INIT to ISO_8859_8_I,
                KOI8_R_INIT to KOI8_R,
                KOI8_U_INIT to KOI8_U,
                MACINTOSH_INIT to MACINTOSH,
                REPLACEMENT_INIT to REPLACEMENT,
                SHIFT_JIS_INIT to SHIFT_JIS,
                UTF_16BE_INIT to UTF_16BE,
                UTF_16LE_INIT to UTF_16LE,
                UTF_8_INIT to UTF_8,
                WINDOWS_1250_INIT to WINDOWS_1250,
                WINDOWS_1251_INIT to WINDOWS_1251,
                WINDOWS_1252_INIT to WINDOWS_1252,
                WINDOWS_1253_INIT to WINDOWS_1253,
                WINDOWS_1254_INIT to WINDOWS_1254,
                WINDOWS_1255_INIT to WINDOWS_1255,
                WINDOWS_1256_INIT to WINDOWS_1256,
                WINDOWS_1257_INIT to WINDOWS_1257,
                WINDOWS_1258_INIT to WINDOWS_1258,
                WINDOWS_874_INIT to WINDOWS_874,
                X_MAC_CYRILLIC_INIT to X_MAC_CYRILLIC,
                X_USER_DEFINED_INIT to X_USER_DEFINED,
            )
        assertEquals(40, pairs.size)
        for ((initStatic, refStatic) in pairs) {
            assertEquals(initStatic, refStatic)
            assertEquals(refStatic.name, refStatic.serialize())
            assertEquals(refStatic, refStatic.deserialize(refStatic.serialize()))
        }
        assertTrue(ISO_2022_JP.isPotentiallyBorrowable())
        assertFalse(REPLACEMENT.isPotentiallyBorrowable())
        assertFalse(UTF_16BE.isPotentiallyBorrowable())
        assertFalse(UTF_16LE.isPotentiallyBorrowable())
    }
}

private data class Demo(
    val num: UInt,
    val name: String,
    val enc: Encoding,
) : Serialize {
    override fun <Ok> serialize(serializer: Serializer<Ok>): SerdeResult<Ok> {
        val struct = serializer.serializeStruct("Demo", 3).getOrElse { return SerdeResult.failure(it) }
        struct.serializeField("num", SerdeUInt(num)).getOrElse { return SerdeResult.failure(it) }
        struct.serializeField("name", SerdeString(name)).getOrElse { return SerdeResult.failure(it) }
        struct.serializeField("enc", enc).getOrElse { return SerdeResult.failure(it) }
        return struct.end()
    }

    companion object : Deserialize<Demo> {
        override fun <D> deserialize(deserializer: D): SerdeResult<Demo>
            where D : Deserializer =
            deserializer.deserializeStruct("Demo", listOf("num", "name", "enc"), DemoVisitor)
    }
}

private class SerdeUInt(
    private val value: UInt,
) : Serialize {
    override fun <Ok> serialize(serializer: Serializer<Ok>): SerdeResult<Ok> = serializer.serializeU32(value)
}

private class SerdeString(
    private val value: String,
) : Serialize {
    override fun <Ok> serialize(serializer: Serializer<Ok>): SerdeResult<Ok> = serializer.serializeStr(value)
}

private object DemoVisitor : Visitor<Demo> {
    override fun expecting(): String = "struct Demo"

    override fun <A> visitMap(access: A): SerdeResult<Demo>
        where A : io.github.kotlinmania.serdecore.de.MapAccess {
        var num: UInt? = null
        var name: String? = null
        var enc: Encoding? = null
        while (true) {
            val key = access.nextKeySeed(DemoFieldSeed).getOrElse { return SerdeResult.failure(it) } ?: break
            when (key) {
                DemoField.Num -> num = access.nextValueSeed(UIntSeed).getOrElse { return SerdeResult.failure(it) }
                DemoField.Name -> name = access.nextValueSeed(StringSeed).getOrElse { return SerdeResult.failure(it) }
                DemoField.Enc -> enc = access.nextValueSeed(EncodingSeed).getOrElse { return SerdeResult.failure(it) }
            }
        }
        if (num == null) return SerdeResult.failure(SerdeError.missingField("num"))
        if (name == null) return SerdeResult.failure(SerdeError.missingField("name"))
        if (enc == null) return SerdeResult.failure(SerdeError.missingField("enc"))
        return SerdeResult.success(Demo(num, name, enc))
    }
}

private enum class DemoField { Num, Name, Enc }

private object DemoFieldSeed : io.github.kotlinmania.serdecore.de.DeserializeSeed<DemoField> {
    override fun <D> deserialize(deserializer: D): SerdeResult<DemoField>
        where D : Deserializer =
        deserializer.deserializeIdentifier(DemoFieldVisitor)
}

private object DemoFieldVisitor : Visitor<DemoField> {
    override fun expecting(): String = "field identifier"

    override fun visitStr(v: String): SerdeResult<DemoField> =
        when (v) {
            "num" -> SerdeResult.success(DemoField.Num)
            "name" -> SerdeResult.success(DemoField.Name)
            "enc" -> SerdeResult.success(DemoField.Enc)
            else -> SerdeResult.failure(SerdeError.unknownField(v, listOf("num", "name", "enc")))
        }
}

private object UIntSeed : io.github.kotlinmania.serdecore.de.DeserializeSeed<UInt> {
    override fun <D> deserialize(deserializer: D): SerdeResult<UInt>
        where D : Deserializer =
        deserializer.deserializeU32(UIntVisitor)
}

private object UIntVisitor : Visitor<UInt> {
    override fun expecting(): String = "an unsigned 32-bit integer"

    override fun visitU32(v: UInt): SerdeResult<UInt> = SerdeResult.success(v)

    override fun visitU64(v: ULong): SerdeResult<UInt> =
        if (v <= UInt.MAX_VALUE.toULong()) {
            SerdeResult.success(v.toUInt())
        } else {
            SerdeResult.failure(SerdeError.custom("u32 out of range: $v"))
        }

    override fun visitI64(v: Long): SerdeResult<UInt> =
        if (v in 0L..UInt.MAX_VALUE.toLong()) {
            SerdeResult.success(v.toUInt())
        } else {
            SerdeResult.failure(SerdeError.custom("u32 out of range: $v"))
        }
}

private object StringSeed : io.github.kotlinmania.serdecore.de.DeserializeSeed<String> {
    override fun <D> deserialize(deserializer: D): SerdeResult<String>
        where D : Deserializer =
        deserializer.deserializeStr(StringVisitor)
}

private object StringVisitor : Visitor<String> {
    override fun expecting(): String = "a string"

    override fun visitStr(v: String): SerdeResult<String> = SerdeResult.success(v)
}

private object EncodingSeed : io.github.kotlinmania.serdecore.de.DeserializeSeed<Encoding> {
    override fun <D> deserialize(deserializer: D): SerdeResult<Encoding>
        where D : Deserializer =
        Encoding.deserialize(deserializer)
}
