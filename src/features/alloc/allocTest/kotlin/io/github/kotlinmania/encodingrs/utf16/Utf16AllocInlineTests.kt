// port-lint: tests utf_16.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.utf16

import io.github.kotlinmania.encodingrs.CoderResult
import io.github.kotlinmania.encodingrs.UTF_16BE
import io.github.kotlinmania.encodingrs.UTF_16LE
import io.github.kotlinmania.encodingrs.UTF_8
import io.github.kotlinmania.encodingrs.testing.decodeWithoutPadding
import io.github.kotlinmania.encodingrs.testing.encode
import io.github.kotlinmania.rustlang.core.mem.chunks

internal fun decodeUtf16le(bytes: List<UByte>, expect: String) {
    decodeWithoutPadding(UTF_16LE, bytes, expect)
}

internal fun decodeUtf16be(bytes: List<UByte>, expect: String) {
    decodeWithoutPadding(UTF_16BE, bytes, expect)
}

internal fun encodeUtf16le(string: String, expect: List<UByte>) {
    encode(UTF_16LE, string, expect)
}

internal fun encodeUtf16be(string: String, expect: List<UByte>) {
    encode(UTF_16BE, string, expect)
}

public class Utf16AllocInlineTests {
    @kotlin.test.Test
    public fun testUtf16Decode() {
        decodeUtf16le("".encodeToByteArray().map { it.toUByte() }, "")
        decodeUtf16be("".encodeToByteArray().map { it.toUByte() }, "")
        decodeUtf16le("a\u0000b\u0000".encodeToByteArray().map { it.toUByte() }, "ab")
        decodeUtf16be("\u0000a\u0000b".encodeToByteArray().map { it.toUByte() }, "ab")
        decodeUtf16le("þÿ\u0000a\u0000b".encodeToByteArray().map { it.toUByte() }, "ab")
        decodeUtf16be("ÿþa\u0000b\u0000".encodeToByteArray().map { it.toUByte() }, "ab")
        decodeUtf16le("a\u0000b".encodeToByteArray().map { it.toUByte() }, "a�")
        decodeUtf16be("\u0000a\u0000".encodeToByteArray().map { it.toUByte() }, "a�")
        decodeUtf16le("=Ø©".encodeToByteArray().map { it.toUByte() }, "�")
        decodeUtf16be("Ø=Ü".encodeToByteArray().map { it.toUByte() }, "�")
        decodeUtf16le("=Ø©Ü\u0003&".encodeToByteArray().map { it.toUByte() }, "💩☃")
        decodeUtf16be("Ø=Ü©&\u0003".encodeToByteArray().map { it.toUByte() }, "💩☃")
        decodeUtf16le("©Ü\u0003&".encodeToByteArray().map { it.toUByte() }, "�☃")
        decodeUtf16be("Ü©&\u0003".encodeToByteArray().map { it.toUByte() }, "�☃")
        decodeUtf16le("=Ø\u0003&".encodeToByteArray().map { it.toUByte() }, "�☃")
        decodeUtf16be("Ø=&\u0003".encodeToByteArray().map { it.toUByte() }, "�☃")
        // The \xFF makes sure that the parts before and after have different alignment
        val longLe = "\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000=Ø©Ü\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000=Ø\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000©Ü\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000=Øÿ\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000=Ø©Ü\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000=Ø\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000©Ü\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000=Ø".encodeToByteArray()
        val longBe = "\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000Ø=Ü©\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000Ø=\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000Ü©\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000Ø=ÿ\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000Ø=Ü©\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000Ø=\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000Ü©\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000Ø=".encodeToByteArray()
        val longExpect = "\u0000\u0000\u0000\u0000💩\u0000\u0000\u0000\u0000�\u0000\u0000\u0000\u0000�\u0000\u0000\u0000\u0000\u0000\u0000\u0000\u0000�"
        decodeUtf16le(((longLe).sliceArray(0 until longLe.size / 2)), longExpect)
        decodeUtf16be(((longBe).sliceArray(0 until longBe.size / 2)), longExpect)
        decodeUtf16le(((longLe).sliceArray(longLe.size / 2 + 1 until longLe.size)), longExpect)
        decodeUtf16be(((longBe).sliceArray(longBe.size / 2 + 1 until longBe.size)), longExpect)
    }

    @kotlin.test.Test
    public fun testUtf16Encode() {
        // Empty
        encodeUtf16be("", "".encodeToByteArray().map { it.toUByte() })
        encodeUtf16le("", "".encodeToByteArray().map { it.toUByte() })
        // Encodes as UTF-8
        check(UTF_16LE.newEncoder().encoding() == UTF_8)
        check(UTF_16BE.newEncoder().encoding() == UTF_8)
        encodeUtf16le("💩☃", ("💩☃").encodeToByteArray().map { it.toUByte() })
        encodeUtf16be("💩☃", ("💩☃").encodeToByteArray().map { it.toUByte() })
    }

    @kotlin.test.Test
    public fun testUtf16beDecodeOneByOne() {
        val input = "\u0000a\u0000ä&\u0003Ø=Ü©".encodeToByteArray()
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_16BE.newDecoder()
        for (b in input.chunks(1)) {
            check(b.size == 1)
            val needed = decoder.maxUtf16BufferLength(b.size)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16(b, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(!hadErrors)
        }
    }

    @kotlin.test.Test
    public fun testUtf16leDecodeOneByOne() {
        val input = "a\u0000ä\u0000\u0003&=Ø©Ü".encodeToByteArray()
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_16LE.newDecoder()
        for (b in input.chunks(1)) {
            check(b.size == 1)
            val needed = decoder.maxUtf16BufferLength(b.size)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16(b, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(!hadErrors)
        }
    }

    @kotlin.test.Test
    public fun testUtf16beDecodeThreeAtATime() {
        val input = "\u0000ä&\u0003Ø=Ü©\u0000a\u0000ä".encodeToByteArray()
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_16BE.newDecoder()
        for (b in input.chunks(3)) {
            check(b.size == 3)
            val needed = decoder.maxUtf16BufferLength(b.size)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16(b, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == b.size)
            check(!hadErrors)
        }
    }

    @kotlin.test.Test
    public fun testUtf16leDecodeThreeAtATime() {
        val input = "ä\u0000\u0003&=Ø©Üa\u0000ä\u0000".encodeToByteArray()
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_16LE.newDecoder()
        for (b in input.chunks(3)) {
            check(b.size == 3)
            val needed = decoder.maxUtf16BufferLength(b.size)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16(b, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == b.size)
            check(!hadErrors)
        }
    }

    @kotlin.test.Test
    public fun testUtf16leDecodeBomPrefixedSplitBytePair() {
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_16LE.newDecoder()
        run {
            val needed = decoder.maxUtf16BufferLength(1)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16("ÿ".encodeToByteArray().map { it.toUByte() }, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 0)
            check(!hadErrors)
        }
        run {
            val needed1 = decoder.maxUtf16BufferLength(1)!!
            val tupleVal1 = run { val subSlice1 = output.sliceArray(0 until needed1); try { decoder.decodeToUtf16("ý".encodeToByteArray().map { it.toUByte() }, subSlice1, true) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result1 = tupleVal1[0] as CoderResult
            val read1 = tupleVal1[1] as Int
            val written1 = tupleVal1[2] as Int
            val hadErrors1 = tupleVal1[3] as Boolean
            check(result1 == CoderResult.InputEmpty)
            check(read1 == 1)
            check(written1 == 1)
            check(!hadErrors1)
            check(output[0] == 0xFDFFu.toUShort())
        }
    }

    @kotlin.test.Test
    public fun testUtf16beDecodeBomPrefixedSplitBytePair() {
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_16BE.newDecoder()
        run {
            val needed = decoder.maxUtf16BufferLength(1)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16("þ".encodeToByteArray().map { it.toUByte() }, subSlice1, false) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 0)
            check(!hadErrors)
        }
        run {
            val needed1 = decoder.maxUtf16BufferLength(1)!!
            val tupleVal1 = run { val subSlice1 = output.sliceArray(0 until needed1); try { decoder.decodeToUtf16("ý".encodeToByteArray().map { it.toUByte() }, subSlice1, true) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result1 = tupleVal1[0] as CoderResult
            val read1 = tupleVal1[1] as Int
            val written1 = tupleVal1[2] as Int
            val hadErrors1 = tupleVal1[3] as Boolean
            check(result1 == CoderResult.InputEmpty)
            check(read1 == 1)
            check(written1 == 1)
            check(!hadErrors1)
            check(output[0] == 0xFEFDu.toUShort())
        }
    }

    @kotlin.test.Test
    public fun testUtf16leDecodeBomPrefix() {
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_16LE.newDecoder()
        run {
            val needed = decoder.maxUtf16BufferLength(1)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16("ÿ".encodeToByteArray().map { it.toUByte() }, subSlice1, true) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 1)
            check(hadErrors)
            check(output[0] == 0xFFFDu.toUShort())
        }
    }

    @kotlin.test.Test
    public fun testUtf16beDecodeBomPrefix() {
        val output = UShortArray(20) { 0u.toUShort() }
        val decoder = UTF_16BE.newDecoder()
        run {
            val needed = decoder.maxUtf16BufferLength(1)!!
            val tupleVal = run { val subSlice1 = output.sliceArray(0 until needed); try { decoder.decodeToUtf16("þ".encodeToByteArray().map { it.toUByte() }, subSlice1, true) } finally { subSlice1.copyInto(output, destinationOffset = 0) } }
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 1)
            check(hadErrors)
            check(output[0] == 0xFFFDu.toUShort())
        }
    }

    @kotlin.test.Test
    public fun testUtf16leDecodeNearEnd() {
        val output = UByteArray(4) { 0u.toUByte() }
        val decoder = UTF_16LE.newDecoder()
        run {
            val tupleVal = decoder.decodeToUtf8(listOf(0x03u.toUByte()), output.toMutableList(), false)
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 0)
            check(!hadErrors)
            check(output[0] == 0x0u.toUByte())
        }
        run {
            val tupleVal1 = decoder.decodeToUtf8(listOf(0x26u.toUByte(), 0x03u.toUByte(), 0x26u.toUByte()), output.toMutableList(), false)
            val result1 = tupleVal1[0] as CoderResult
            val read1 = tupleVal1[1] as Int
            val written1 = tupleVal1[2] as Int
            val hadErrors1 = tupleVal1[3] as Boolean
            check(result1 == CoderResult.OutputFull)
            check(read1 == 1)
            check(written1 == 3)
            check(!hadErrors1)
            check(output[0] == 0xE2u.toUByte())
            check(output[1] == 0x98u.toUByte())
            check(output[2] == 0x83u.toUByte())
            check(output[3] == 0x00u.toUByte())
        }
    }

    @kotlin.test.Test
    public fun testUtf16beDecodeNearEnd() {
        val output = UByteArray(4) { 0u.toUByte() }
        val decoder = UTF_16BE.newDecoder()
        run {
            val tupleVal = decoder.decodeToUtf8(listOf(0x26u.toUByte()), output.toMutableList(), false)
            val result = tupleVal[0] as CoderResult
            val read = tupleVal[1] as Int
            val written = tupleVal[2] as Int
            val hadErrors = tupleVal[3] as Boolean
            check(result == CoderResult.InputEmpty)
            check(read == 1)
            check(written == 0)
            check(!hadErrors)
            check(output[0] == 0x0u.toUByte())
        }
        run {
            val tupleVal1 = decoder.decodeToUtf8(listOf(0x03u.toUByte(), 0x26u.toUByte(), 0x03u.toUByte()), output.toMutableList(), false)
            val result1 = tupleVal1[0] as CoderResult
            val read1 = tupleVal1[1] as Int
            val written1 = tupleVal1[2] as Int
            val hadErrors1 = tupleVal1[3] as Boolean
            check(result1 == CoderResult.OutputFull)
            check(read1 == 1)
            check(written1 == 3)
            check(!hadErrors1)
            check(output[0] == 0xE2u.toUByte())
            check(output[1] == 0x98u.toUByte())
            check(output[2] == 0x83u.toUByte())
            check(output[3] == 0x00u.toUByte())
        }
    }
}
