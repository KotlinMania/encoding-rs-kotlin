package io.github.kotlinmania.encodingrs

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhaseBRegressionTest {
    @Test
    fun testDataFastEncodeHelpersMatchDecoders() {
        // cp949HangulEncode: U+AC00 ('가') -> B0 A1, U+AC01 ('각') -> B0 A2, U+AC02 ('갂') -> 81 41
        assertEquals(Pair(0xB0.toByte(), 0xA1.toByte()), cp949HangulEncode(0xAC00 - 0xAC00))
        assertEquals(Pair(0xB0.toByte(), 0xA2.toByte()), cp949HangulEncode(0xAC01 - 0xAC00))
        assertEquals(Pair(0x81.toByte(), 0x41.toByte()), cp949HangulEncode(0xAC02 - 0xAC00))

        // ksx1001UnifiedHangulEncode / ksx1001CompatibilityHangulEncode (roundtrip via EUC_KR)
        val hanja = ksx1001UnifiedHangulEncode(0x4F3D)
        assertEquals(Pair(0xCA.toByte(), 0xA1.toByte()), hanja)
        assertEquals("\u4F3D", EUC_KR.decodeWithoutBomHandling(byteArrayOf(hanja!!.first, hanja.second)).first)
        assertNull(ksx1001UnifiedHangulEncode(0x4E02))
        val compat = ksx1001CompatibilityHangulEncode(0xF900)
        assertEquals("\uF900", EUC_KR.decodeWithoutBomHandling(byteArrayOf(compat.first, compat.second)).first)

        // gbkHanziEncode: U+4E00 ('一') -> D2 BB, U+4E02 -> 81 40
        assertEquals(Pair(0xD2.toByte(), 0xBB.toByte()), gbkHanziEncode(0x4E00 - 0x4E00))
        assertEquals(Pair(0x81.toByte(), 0x40.toByte()), gbkHanziEncode(0x4E02 - 0x4E00))

        // jis0208Kanji{ShiftJis,EucJp,Iso2022Jp}Encode: U+4E9C ('亜') level 1 + IBM kanji U+7E8A (index 0)
        assertEquals(Pair(0x88.toByte(), 0x9F.toByte()), jis0208KanjiShiftJisEncode(0x4E9C))
        assertEquals(Pair(0xB0.toByte(), 0xA1.toByte()), jis0208KanjiEucJpEncode(0x4E9C))
        assertEquals(Pair(0x30.toByte(), 0x21.toByte()), jis0208KanjiIso2022JpEncode(0x4E9C))
        // IBM Kanji index 0 (U+7E8A): Shift-JIS FA 5C, EUC-JP F9 A1, ISO-2022-JP 79 21
        assertEquals(Pair(0xFA.toByte(), 0x5C.toByte()), jis0208KanjiShiftJisEncode(0x7E8A))
        assertEquals(Pair(0xF9.toByte(), 0xA1.toByte()), jis0208KanjiEucJpEncode(0x7E8A))
        assertEquals(Pair(0x79.toByte(), 0x21.toByte()), jis0208KanjiIso2022JpEncode(0x7E8A))
        assertNull(jis0208KanjiShiftJisEncode(0x4E02))
    }

    @Test
    fun testCjkDecodeToUtf8SmallBufferPreservesAllChars() {
        val text = "\u6F22\u5B57\u30C6\u30B9\u30C8abc\u6F22\u5B57"
        val encodings = listOf(SHIFT_JIS, EUC_JP, GB18030, BIG5, EUC_KR, ISO_2022_JP)
        for (enc in encodings) {
            val sample = if (enc == EUC_KR) "\uAC00\uB098\uB2E4abc\uAC00\uB098" else text
            val (encoded, _, hadEncodeErrors) = enc.encode(sample)
            assertFalse(hadEncodeErrors, "encode failed for ${enc.name}")

            // Stream into tiny 4-byte UTF-8 destination buffer (forces repeated OutputFull)
            val decoder = enc.newDecoderWithoutBomHandling()
            val out = mutableListOf<Byte>()
            val dst = ByteArray(4)
            var srcPos = 0
            while (true) {
                val slice = encoded.copyOfRange(srcPos, encoded.size)
                val res = decoder.decodeToUtf8(slice, dst, last = true)
                for (i in 0 until res.written) {
                    out.add(dst[i])
                }
                srcPos += res.read
                if (res.result == CoderResult.InputEmpty) {
                    break
                }
                assertTrue(res.read > 0 || res.written > 0, "no progress for ${enc.name}")
            }
            assertEquals(sample, out.toByteArray().decodeToString(), "mismatch for ${enc.name}")
        }
    }

    @Test
    fun testGb18030FourByteOutputFullPreservesLeadState() {
        // U+1F4A9 ('💩') in GB18030 is 4 bytes: 94 39 FC 39
        val (encoded, _, hadErrors) = GB18030.encode("\uD83D\uDCA9")
        assertFalse(hadErrors)
        assertEquals(4, encoded.size)

        val decoder = GB18030.newDecoderWithoutBomHandling()
        // Feed first 3 bytes -> InputEmpty, 0 written
        val dst0 = CharArray(0)
        val (r1, read1, written1) = decoder.decodeToUtf16Raw(encoded.copyOfRange(0, 3), dst0, last = false)
        assertEquals(DecoderResult.InputEmpty, r1)
        assertEquals(3, read1)
        assertEquals(0, written1)

        // Feed 4th byte with 0-len dst -> OutputFull, 0 read, lead state MUST remain intact!
        val (r2, read2, written2) = decoder.decodeToUtf16Raw(encoded.copyOfRange(3, 4), dst0, last = true)
        assertEquals(DecoderResult.OutputFull, r2)
        assertEquals(0, read2)
        assertEquals(0, written2)

        // Now provide 2-char dst -> decodes full astral pair cleanly!
        val dst2 = CharArray(2)
        val (r3, read3, written3) = decoder.decodeToUtf16Raw(encoded.copyOfRange(3, 4), dst2, last = true)
        assertEquals(DecoderResult.InputEmpty, r3)
        assertEquals(1, read3)
        assertEquals(2, written3)
        assertEquals("\uD83D\uDCA9", dst2.concatToString())
    }

    @Test
    fun testUtf8DecoderChunkedOutputFullNeverReturnsNegativeRead() {
        // 4-byte UTF-8 astral char U+1F4A9 split across chunks with undersized dst
        val bytes = "\uD83D\uDCA9".encodeToByteArray()
        assertEquals(4, bytes.size)

        val decoder = Utf8Decoder.new()
        val (r1, read1, written1) = decoder.decodeToUtf16Raw(bytes.copyOfRange(0, 3), CharArray(1), last = false)
        assertEquals(DecoderResult.InputEmpty, r1)
        assertEquals(3, read1)
        assertEquals(0, written1)

        // 1-char buffer cannot fit 2-char surrogate pair -> OutputFull with read == 0 (NOT negative!)
        val (r2, read2, written2) = decoder.decodeToUtf16Raw(bytes.copyOfRange(3, 4), CharArray(1), last = true)
        assertEquals(DecoderResult.OutputFull, r2)
        assertEquals(0, read2)
        assertEquals(0, written2)

        // Now give 2-char buffer -> decodes cleanly with clean preserved state
        val dst2 = CharArray(2)
        val (r3, read3, written3) = decoder.decodeToUtf16Raw(bytes.copyOfRange(3, 4), dst2, last = true)
        assertEquals(DecoderResult.InputEmpty, r3)
        assertEquals(1, read3)
        assertEquals(2, written3)
        assertEquals("\uD83D\uDCA9", dst2.concatToString())

        // Same for decodeToUtf8Raw with tiny 3-byte dst
        val u8Decoder = Utf8Decoder.new()
        val (u1, ur1, uw1) = u8Decoder.decodeToUtf8Raw(bytes.copyOfRange(0, 3), ByteArray(3), last = false)
        assertEquals(DecoderResult.InputEmpty, u1)
        assertEquals(3, ur1)
        assertEquals(0, uw1)
        val (u2, ur2, uw2) = u8Decoder.decodeToUtf8Raw(bytes.copyOfRange(3, 4), ByteArray(3), last = true)
        assertEquals(DecoderResult.OutputFull, u2)
        assertEquals(0, ur2)
        assertEquals(0, uw2)
        val u8Dst = ByteArray(4)
        val (u3, ur3, uw3) = u8Decoder.decodeToUtf8Raw(bytes.copyOfRange(3, 4), u8Dst, last = true)
        assertEquals(DecoderResult.InputEmpty, u3)
        assertEquals(1, ur3)
        assertEquals(4, uw3)
        assertContentEquals(bytes, u8Dst)
    }

    @Test
    fun testDecoderMalformedOutputFullEmitsReplacementOnResume() {
        // 1 valid ASCII byte followed by 1 invalid UTF-8 byte into 1-char UTF-16 dst
        val src = byteArrayOf('a'.code.toByte(), 0xFF.toByte(), 'b'.code.toByte())
        val d16 = UTF_8.newDecoderWithoutBomHandling()
        val out16 = StringBuilder()
        val buf16 = CharArray(1)
        var pos = 0
        while (true) {
            val res = d16.decodeToUtf16(src.copyOfRange(pos, src.size), buf16, last = true)
            out16.append(buf16.concatToString(0, res.written))
            pos += res.read
            if (res.result == CoderResult.InputEmpty) break
        }
        assertEquals("a\uFFFDb", out16.toString())

        // Same for decodeToUtf8 into 3-byte dst (1 ASCII + malformed needs 3 bytes -> OutputFull -> resume emits U+FFFD!)
        val d8 = UTF_8.newDecoderWithoutBomHandling()
        val out8 = mutableListOf<Byte>()
        val buf8 = ByteArray(3)
        pos = 0
        while (true) {
            val res = d8.decodeToUtf8(src.copyOfRange(pos, src.size), buf8, last = true)
            for (i in 0 until res.written) out8.add(buf8[i])
            pos += res.read
            if (res.result == CoderResult.InputEmpty) break
        }
        assertEquals("a\uFFFDb", out8.toByteArray().decodeToString())
    }

    @Test
    fun testDecodeWithoutBomHandlingFlushesTrailingIso2022JpEscape() {
        val (decoded, hadErrors) = ISO_2022_JP.decodeWithoutBomHandling(byteArrayOf('a'.code.toByte(), 0x1B))
        assertTrue(hadErrors)
        assertEquals("a\uFFFD", decoded)
    }

    @Test
    fun testEncodeFromUtf8ToVecHandlesMultiByteUtf8Length() {
        val input = "\uD83D\uDCA9".repeat(16) // 32 UTF-16 chars, 64 UTF-8 bytes
        val dst = mutableListOf<Byte>()
        val (res, read, hadErrors) = UTF_8.newEncoder().encodeFromUtf8ToVec(input, dst, last = true)
        assertEquals(CoderResult.InputEmpty, res)
        assertEquals(64, read)
        assertFalse(hadErrors)
        assertEquals(input, dst.toByteArray().decodeToString())
    }

    @Test
    fun testHandlesEndianUnalignedU16SliceAndAstral() {
        assertTrue(BigEndian.oppositeEndian)
        assertFalse(LittleEndian.oppositeEndian)

        val raw = ByteArray(8)
        val slice = UnalignedU16Slice(raw, 0, 4)
        val copied = slice.copyUtf16From(charArrayOf('A', 'B', '\uD83D', '\uDCA9'))
        assertEquals(4, copied)

        val asciiDst = ByteArray(4)
        val stop = slice.copyUnalignedBasicLatinToAscii(asciiDst)
        assertEquals(Pair('\uD83D', 2), stop)
        assertEquals('A'.code.toByte(), asciiDst[0])
        assertEquals('B'.code.toByte(), asciiDst[1])

        val utf8Dst = ByteArray(10)
        val (u16Read, u8Written) = slice.convertUnalignedUtf16ToUtf8(utf8Dst)
        assertEquals(4, u16Read)
        assertEquals(6, u8Written)
        assertEquals("AB\uD83D\uDCA9", utf8Dst.decodeToString(0, u8Written))

        val u8Src = Utf8Source("Hi\uD83D\uDCA9!".encodeToByteArray())
        val byteDst = ByteDestination(ByteArray(16))
        val step = u8Src.copyAsciiToCheckSpaceFour(byteDst)
        assertTrue(step is CopyAsciiResult.GoOn)
        assertEquals(NonAscii.Astral(0x1F4A9), step.value.first)
    }

    @Test
    fun testSingleByteEncodeFromUtf8AdvancesOnInvalidBytes() {
        val encoder = SingleByteEncoder(Data.windows1252, 0, 0, 0)
        val invalid = byteArrayOf(0xFF.toByte(), 0xE0.toByte(), 0x80.toByte(), 0xAF.toByte(), 0xED.toByte(), 0xA0.toByte(), 0x80.toByte(), 'a'.code.toByte())
        val dst = ByteArray(16)
        var pos = 0
        var unmappables = 0
        while (pos < invalid.size) {
            val (res, read, _) = encoder.encodeFromUtf8Raw(invalid.copyOfRange(pos, invalid.size), dst, last = true)
            assertTrue(read > 0, "SingleByteEncoder.encodeFromUtf8Raw failed to advance at pos=$pos")
            pos += read
            if (res is EncoderResult.Unmappable) {
                unmappables++
            }
        }
        assertTrue(unmappables >= 3)
    }

    @Test
    fun testIsUtf8BidiRejectsOverlongSurrogateAndAboveMax() {
        // Overlong 3-byte NUL (E0 80 80)
        assertTrue(Mem.isUtf8Bidi(byteArrayOf(0xE0.toByte(), 0x80.toByte(), 0x80.toByte())))
        // UTF-8 encoded surrogate U+D800 (ED A0 80)
        assertTrue(Mem.isUtf8Bidi(byteArrayOf(0xED.toByte(), 0xA0.toByte(), 0x80.toByte())))
        // Overlong 4-byte (F0 80 80 80)
        assertTrue(Mem.isUtf8Bidi(byteArrayOf(0xF0.toByte(), 0x80.toByte(), 0x80.toByte(), 0x80.toByte())))
        // > U+10FFFF (F4 90 80 80)
        assertTrue(Mem.isUtf8Bidi(byteArrayOf(0xF4.toByte(), 0x90.toByte(), 0x80.toByte(), 0x80.toByte())))
        // Valid non-bidi 3-byte & 4-byte UTF-8 still return false
        assertFalse(Mem.isUtf8Bidi("\u2603\uD83D\uDCA9".encodeToByteArray()))
    }

    @Test
    fun testMaxBufferLengthReturnsNullOnIntOverflow() {
        assertNull(Big5Decoder().maxUtf16BufferLength(Int.MAX_VALUE))
        assertNull(Gb18030Decoder().maxUtf16BufferLength(Int.MAX_VALUE))
        assertNull(Utf8Decoder.new().maxUtf16BufferLength(Int.MAX_VALUE))
        assertNull(Utf8Decoder.new().maxUtf8BufferLength(Int.MAX_VALUE))
        assertNull(Utf8Decoder.new().maxUtf8BufferLengthWithoutReplacement(Int.MAX_VALUE))
        assertNull(Utf16Decoder.new(false).maxUtf16BufferLength(Int.MAX_VALUE))
        assertNull(Utf16Decoder.new(false).maxUtf8BufferLength(Int.MAX_VALUE))
        assertNull(EucKrDecoder().maxUtf8BufferLengthWithoutReplacement(Int.MAX_VALUE))
    }

    @Test
    fun testIso88593AndIso88598TablesMatchUpstream() {
        assertEquals(128, Data.iso88598.size)
        assertEquals("\u05D0\u05EA", ISO_8859_8.decodeWithoutBomHandling(byteArrayOf(0xE0.toByte(), 0xFA.toByte())).first)
        assertEquals("\u00D1", ISO_8859_3.decodeWithoutBomHandling(byteArrayOf(0xD1.toByte())).first)
    }
}
