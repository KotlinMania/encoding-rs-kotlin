// port-lint: source shift_jis.rs
package io.github.kotlinmania.encodingrs.shiftjis

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.asciiCompatibleTwoByteDecoderFunctions
import io.github.kotlinmania.encodingrs.checkedMul
import io.github.kotlinmania.encodingrs.data.IBM_KANJI
import io.github.kotlinmania.encodingrs.data.JIS0208_LEVEL1_KANJI
import io.github.kotlinmania.encodingrs.data.JIS0208_LEVEL2_AND_ADDITIONAL_KANJI
import io.github.kotlinmania.encodingrs.data.jis0208Level1KanjiShiftJisEncode
import io.github.kotlinmania.encodingrs.data.jis0208Level2AndAdditionalKanjiEncode
import io.github.kotlinmania.encodingrs.data.jis0208RangeDecode
import io.github.kotlinmania.encodingrs.data.jis0208RangeEncode
import io.github.kotlinmania.encodingrs.data.jis0208SymbolDecode
import io.github.kotlinmania.encodingrs.data.jis0208SymbolEncode
import io.github.kotlinmania.encodingrs.data.position
import io.github.kotlinmania.encodingrs.handles.ByteDestination
import io.github.kotlinmania.encodingrs.handles.Utf16Source
import io.github.kotlinmania.encodingrs.handles.Utf8Source
import io.github.kotlinmania.encodingrs.inInclusiveRange
import io.github.kotlinmania.encodingrs.inInclusiveRange16
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.wrappingSub

public open class ShiftJisDecoder(
    public var lead: UByte?,
) {
    public open fun inNeutralState(): Boolean = this.lead == null

    public open fun plusOneIfLead(byteLength: Int): Int? =
        byteLength.checkedAdd((when (this.lead) {
            null -> 0
            else -> 1
        }).toInt())

    public open fun maxUtf16BufferLength(byteLength: Int): Int? = this.plusOneIfLead(byteLength)

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? {
        // worst case: 1 to 3 (half-width katakana)
        return this.maxUtf8BufferLength(byteLength)
    }

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = checkedMul(3, this.plusOneIfLead(byteLength))

    init {
        asciiCompatibleTwoByteDecoderFunctions(run {
            // If lead is between 0x81 and 0x9F, inclusive,
            // subtract offset 0x81. Else if lead is
            // between 0xE0 and 0xFC, inclusive, subtract
            // offset 0xC1. Else if lead is between
            // 0xA1 and 0xDF, inclusive, map to half-width
            // Katakana. Else if lead is 0x80, pass through.
            var nonAsciiMinusOffset = nonAscii.wrappingSub(0x81)
            if (nonAsciiMinusOffset > (0x9F - 0x81)) {
                val nonAsciiMinusRangeStart = nonAscii.wrappingSub(0xE0)
                if (nonAsciiMinusRangeStart > (0xFC - 0xE0)) {
                    val nonAsciiMinusHalfWithKatakanaStart = nonAscii.wrappingSub(0xA1)
                    if (nonAsciiMinusHalfWithKatakanaStart > (0xDF - 0xA1)) {
                        if (nonAscii == 0x80) {
                            handle.writeMidBmp(0x80)
                            // Not caring about optimizing subsequent non-ASCII
                            continue
                        }
                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), source.consumed(), handle.written())
                    }
                    handle.writeUpperBmp(0xFF61u.toUShort() + UShort.from(nonAsciiMinusHalfWithKatakanaStart))
                    // Not caring about optimizing subsequent non-ASCII
                    continue
                }
                nonAsciiMinusOffset = nonAscii - 0xC1
            }
            nonAsciiMinusOffset
        }, run {
            // If trail is between 0x40 and 0x7E, inclusive,
            // subtract offset 0x40. Else if trail is
            // between 0x80 and 0xFC, inclusive, subtract
            // offset 0x41.
            // Fast-track Hiragana (60% according to Lunde)
            // and Katakana (10% acconding to Lunde).
            // Hiragana doesn't cross 0x7F, but Katakana does.
            // We can check for Hiragana before normalizing
            // trail.
            val trailMinusHiragana = byte.wrappingSub(0x9F)
            if (leadMinusOffset == 0x01 && trailMinusHiragana < 0x53) {
                // Hiragana
                handle.writeUpperBmp(0x3041u.toUShort() + UShort.from(trailMinusHiragana))
            } else {
                var trailMinusOffset = byte.wrappingSub(0x40)
                if (trailMinusOffset > (0x7E - 0x40)) {
                    val trailMinusRangeStart = byte.wrappingSub(0x80)
                    if (trailMinusRangeStart > (0xFC - 0x80)) {
                        if (byte < 0x80) {
                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                        }
                        return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                    }
                    trailMinusOffset = byte - 0x41
                }
                if (leadMinusOffset == 0x02 && trailMinusOffset < 0x56) {
                    // Katakana
                    handle.writeUpperBmp(0x30A1u.toUShort() + UShort.from(trailMinusOffset))
                } else {
                    val pointer = leadMinusOffset.toInt() * 188 + trailMinusOffset.toInt()
                    val level1Pointer = pointer.wrappingSub(1410)
                    if (level1Pointer < JIS0208_LEVEL1_KANJI.size) {
                        handle.writeUpperBmp(JIS0208_LEVEL1_KANJI[level1Pointer])
                    } else {
                        val level2Pointer = pointer.wrappingSub(4418)
                        if (level2Pointer < JIS0208_LEVEL2_AND_ADDITIONAL_KANJI.size) {
                            handle.writeUpperBmp(JIS0208_LEVEL2_AND_ADDITIONAL_KANJI[level2Pointer])
                        } else {
                            val upperIbmPointer = pointer.wrappingSub(10744)
                            if (upperIbmPointer < IBM_KANJI.size) {
                                handle.writeUpperBmp(IBM_KANJI[upperIbmPointer])
                            } else {
                                val lowerIbmPointer = pointer.wrappingSub(8272)
                                if (lowerIbmPointer < IBM_KANJI.size) {
                                    handle.writeUpperBmp(IBM_KANJI[lowerIbmPointer])
                                } else if (inInclusiveRange(pointer, 8836, 10715)) {
                                    handle.writeUpperBmp((0xE000 - 8836 + pointer).toUShort())
                                } else when (val matchVal1 = jis0208SymbolDecode(pointer)) {
                                    null -> {
                                        when (val matchVal = jis0208RangeDecode(pointer)) {
                                            null -> {
                                                if (byte < 0x80) {
                                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                                                }
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                            }
                                            else -> {
                                                val bmp = matchVal!!
                                                handle.writeBmpExclAscii(bmp)
                                            }
                                        }
                                    }
                                    else -> {
                                        handle.writeBmpExclAscii(bmp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }, this, nonAscii, byte, leadMinusOffset, unreadHandleTrail, source, handle, outermost, copyAsciiFromCheckSpaceBmp, checkSpaceBmp, false)
    }

    public companion object {
        public fun new(): VariantDecoder = VariantDecoder.ShiftJis(ShiftJisDecoder(lead = null))
    }
}

internal fun encodeKanji(bmp: UShort): Pair<UByte, UByte>? {
    when (val matchVal = jis0208Level1KanjiShiftJisEncode(bmp)) {
        null -> {}
        else -> {
            val lead = matchVal.first
            val trail = matchVal.second
            return Pair(lead, trail)
        }
    }
    val pointer =
        if (0x4EDDu.toUShort() == bmp) {
            // Ideograph on the symbol row!
            23
        } else when (val matchVal2 = jis0208Level2AndAdditionalKanjiEncode(bmp)) {
            null -> {
                when (val matchVal1 = position(IBM_KANJI.asList(), bmp)) {
                    null -> {
                        return null
                    }
                    else -> {
                        val pos = matchVal1
                        10744 + pos
                    }
                }
            }
            else -> {
                val pos1 = matchVal2
                4418 + pos1
            }
        }
    val lead1 = pointer / 188
    val leadOffset =
        if (lead1 < 0x1F) {
            0x81
        } else {
            0xC1
        }
    val trail1 = pointer % 188
    val trailOffset =
        if (trail1 < 0x3F) {
            0x40
        } else {
            0x41
        }
    return Pair((lead1 + leadOffset).toUByte(), (trail1 + trailOffset).toUByte())
}

public open class ShiftJisEncoder {
    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? = u16Length.checkedMul(2)

    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? = byteLength.checkedAdd(1)

    public open fun encodeFromUtf8Raw(src: String, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val source = Utf8Source.new(src)
        val dest = ByteDestination.new(dst)
        while (true) {
            when (val matchVal = source.copyAsciiToCheckSpaceTwo(dest)) {
                is CopyAsciiResult.Stop -> {
                    val (ret) = matchVal
                    return ret
                }
                is CopyAsciiResult.GoOn -> {
                    var nonAscii = matchVal.value.first
                    var handle = matchVal.value.second
                    while (true) {
                        val destAgain =
                            when (nonAscii) {
                                is NonAscii.BmpExclAscii -> {
                                    val (bmp) = nonAscii
                                    run {
                                        // Lunde says 60% Hiragana, 30% Kanji, 10% Katakana
                                        val bmpMinusHiragana = bmp.wrappingSub(0x3041u.toUShort())
                                        if (bmpMinusHiragana < 0x53u.toUShort()) {
                                            handle.writeTwo(0x82, 0x9Fu.toUByte() + bmpMinusHiragana.toUByte())
                                        } else if (inInclusiveRange16(bmp, 0x4E00u.toUShort(), 0x9FA0u.toUShort())) {
                                            when (val matchVal1 = encodeKanji(bmp)) {
                                                null -> {
                                                    return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                }
                                                else -> {
                                                    val lead = matchVal1.first
                                                    val trail = matchVal1.second
                                                    handle.writeTwo(lead, trail)
                                                }
                                            }
                                        } else {
                                            val bmpMinusKatakana = bmp.wrappingSub(0x30A1u.toUShort())
                                            if (bmpMinusKatakana < 0x56u.toUShort()) {
                                                val trailOffset: UShort =
                                                    if (bmpMinusKatakana < 0x3Fu.toUShort()) {
                                                        0x40u.toUShort()
                                                    } else {
                                                        0x41u.toUShort()
                                                    }
                                                handle.writeTwo(0x83, ((trailOffset + bmpMinusKatakana).toUShort()).toUByte())
                                            } else {
                                                val bmpMinusSpace = bmp.wrappingSub(0x3000u.toUShort())
                                                if (bmpMinusSpace < 3u.toUShort()) {
                                                    // fast-track common punctuation
                                                    handle.writeTwo(0x81, 0x40u.toUByte() + bmpMinusSpace.toUByte())
                                                } else if (bmp == 0xA5u.toUShort()) {
                                                    handle.writeOne(0x5Cu.toUByte())
                                                } else if (bmp == 0x80u.toUShort()) {
                                                    handle.writeOne(0x80u.toUByte())
                                                } else if (bmp == 0x203Eu.toUShort()) {
                                                    handle.writeOne(0x7Eu.toUByte())
                                                } else if (inInclusiveRange16(bmp, 0xFF61u.toUShort(), 0xFF9Fu.toUShort())) {
                                                    handle.writeOne((bmp - (0xFF61u.toUShort() - 0xA1u.toUShort())).toUByte())
                                                } else if (bmp == 0x2212u.toUShort()) {
                                                    handle.writeTwo(0x81u.toUByte(), 0x7Cu.toUByte())
                                                } else {
                                                    val bmpMinusRoman = bmp.wrappingSub(0x2170u.toUShort())
                                                    val pointer2 =
                                                        if (bmpMinusRoman <= (0x2179u.toUShort() - 0x2170u.toUShort())) {
                                                            10716 + bmpMinusRoman.toInt()
                                                        } else when (val matchVal3 = jis0208RangeEncode(bmp)) {
                                                            null -> {
                                                                if (inInclusiveRange16(bmp, 0xFA0Eu.toUShort(), 0xFA2Du.toUShort()) || bmp == 0xF929u.toUShort() || bmp == 0xF9DCu.toUShort()) {
                                                                    // Guaranteed to be found in IBM_KANJI
                                                                    val pos = position(IBM_KANJI.asList(), bmp)!!
                                                                    10744 + pos
                                                                } else when (val matchVal2 = jis0208SymbolEncode(bmp)) {
                                                                    null -> {
                                                                        return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                                    }
                                                                    else -> {
                                                                        val pointer = matchVal2
                                                                        pointer
                                                                    }
                                                                }
                                                            }
                                                            else -> {
                                                                val pointer1 = matchVal3
                                                                pointer1
                                                            }
                                                        }
                                                    val lead1 = pointer2 / 188
                                                    val leadOffset =
                                                        if (lead1 < 0x1F) {
                                                            0x81
                                                        } else {
                                                            0xC1
                                                        }
                                                    val trail1 = pointer2 % 188
                                                    val trailOffset1 =
                                                        if (trail1 < 0x3F) {
                                                            0x40
                                                        } else {
                                                            0x41
                                                        }
                                                    handle.writeTwo((lead1 + leadOffset).toUByte(), (trail1 + trailOffset1).toUByte())
                                                }
                                            }
                                        }
                                    }
                                }
                                is NonAscii.Astral -> {
                                    val (astral) = nonAscii
                                    run {
                                        return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                    }
                                }
                            }
                        when (val matchVal4 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal4
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal4
                                when (val matchVal5 = destAgain.checkSpaceTwo()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal5
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal5
                                        try {
                                            var (c, unreadHandle) = sourceHandle.readEnum()
                                            val sourceAgain = unreadHandle.commit()
                                            while (true) {
                                                val ascii =
                                                    when (c) {
                                                        is Unicode.NonAscii -> {
                                                            val (nonAsciiAgain) = c
                                                            nonAscii = nonAsciiAgain
                                                            handle = destinationHandle
                                                            continue
                                                        }
                                                        is Unicode.Ascii -> {
                                                            val (a) = c
                                                            a
                                                        }
                                                    }
                                                val destAgainAgain = destinationHandle.writeOne(ascii)
                                                if (false && ascii < 60) {
                                                    when (val matchVal6 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal6
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal6
                                                            when (val matchVal7 = destAgainAgain.checkSpaceTwo()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal7
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal7
                                                                    run {
                                                                        val (cAgain, unreadHandleAgain) = sourceHandleAgain.readEnum()
                                                                        c = cAgain
                                                                        destinationHandle = destinationHandleAgain
                                                                        continue
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                continue
                                            }
                                        } finally {
                                                                                    matchVal5.value = destinationHandle
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public open fun encodeFromUtf16Raw(src: List<UShort>, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val source = Utf16Source.new(src)
        val dest = ByteDestination.new(dst)
        while (true) {
            when (val matchVal = source.copyAsciiToCheckSpaceTwo(dest)) {
                is CopyAsciiResult.Stop -> {
                    val (ret) = matchVal
                    return ret
                }
                is CopyAsciiResult.GoOn -> {
                    var nonAscii = matchVal.value.first
                    var handle = matchVal.value.second
                    while (true) {
                        val destAgain =
                            when (nonAscii) {
                                is NonAscii.BmpExclAscii -> {
                                    val (bmp) = nonAscii
                                    run {
                                        val bmpMinusHiragana = bmp.wrappingSub(0x3041u.toUShort())
                                        if (bmpMinusHiragana < 0x53u.toUShort()) {
                                            handle.writeTwo(0x82, 0x9Fu.toUByte() + bmpMinusHiragana.toUByte())
                                        } else if (inInclusiveRange16(bmp, 0x4E00u.toUShort(), 0x9FA0u.toUShort())) {
                                            when (val matchVal1 = encodeKanji(bmp)) {
                                                null -> {
                                                    return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                }
                                                else -> {
                                                    val lead = matchVal1.first
                                                    val trail = matchVal1.second
                                                    handle.writeTwo(lead, trail)
                                                }
                                            }
                                        } else {
                                            val bmpMinusKatakana = bmp.wrappingSub(0x30A1u.toUShort())
                                            if (bmpMinusKatakana < 0x56u.toUShort()) {
                                                val trailOffset: UShort =
                                                    if (bmpMinusKatakana < 0x3Fu.toUShort()) {
                                                        0x40u.toUShort()
                                                    } else {
                                                        0x41u.toUShort()
                                                    }
                                                handle.writeTwo(0x83, ((trailOffset + bmpMinusKatakana).toUShort()).toUByte())
                                            } else {
                                                val bmpMinusSpace = bmp.wrappingSub(0x3000u.toUShort())
                                                if (bmpMinusSpace < 3u.toUShort()) {
                                                    handle.writeTwo(0x81, 0x40u.toUByte() + bmpMinusSpace.toUByte())
                                                } else if (bmp == 0xA5u.toUShort()) {
                                                    handle.writeOne(0x5Cu.toUByte())
                                                } else if (bmp == 0x80u.toUShort()) {
                                                    handle.writeOne(0x80u.toUByte())
                                                } else if (bmp == 0x203Eu.toUShort()) {
                                                    handle.writeOne(0x7Eu.toUByte())
                                                } else if (inInclusiveRange16(bmp, 0xFF61u.toUShort(), 0xFF9Fu.toUShort())) {
                                                    handle.writeOne((bmp - (0xFF61u.toUShort() - 0xA1u.toUShort())).toUByte())
                                                } else if (bmp == 0x2212u.toUShort()) {
                                                    handle.writeTwo(0x81u.toUByte(), 0x7Cu.toUByte())
                                                } else {
                                                    val bmpMinusRoman = bmp.wrappingSub(0x2170u.toUShort())
                                                    val pointer2 =
                                                        if (bmpMinusRoman <= (0x2179u.toUShort() - 0x2170u.toUShort())) {
                                                            10716 + bmpMinusRoman.toInt()
                                                        } else when (val matchVal3 = jis0208RangeEncode(bmp)) {
                                                            null -> {
                                                                if (inInclusiveRange16(bmp, 0xFA0Eu.toUShort(), 0xFA2Du.toUShort()) || bmp == 0xF929u.toUShort() || bmp == 0xF9DCu.toUShort()) {
                                                                    val pos = position(IBM_KANJI.asList(), bmp)!!
                                                                    10744 + pos
                                                                } else when (val matchVal2 = jis0208SymbolEncode(bmp)) {
                                                                    null -> {
                                                                        return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                                    }
                                                                    else -> {
                                                                        val pointer = matchVal2
                                                                        pointer
                                                                    }
                                                                }
                                                            }
                                                            else -> {
                                                                val pointer1 = matchVal3
                                                                pointer1
                                                            }
                                                        }
                                                    val lead1 = pointer2 / 188
                                                    val leadOffset =
                                                        if (lead1 < 0x1F) {
                                                            0x81
                                                        } else {
                                                            0xC1
                                                        }
                                                    val trail1 = pointer2 % 188
                                                    val trailOffset1 =
                                                        if (trail1 < 0x3F) {
                                                            0x40
                                                        } else {
                                                            0x41
                                                        }
                                                    handle.writeTwo((lead1 + leadOffset).toUByte(), (trail1 + trailOffset1).toUByte())
                                                }
                                            }
                                        }
                                    }
                                }
                                is NonAscii.Astral -> {
                                    val (astral) = nonAscii
                                    run {
                                        return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                    }
                                }
                            }
                        when (val matchVal4 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal4
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal4
                                when (val matchVal5 = destAgain.checkSpaceTwo()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal5
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal5
                                        try {
                                            var (c, unreadHandle) = sourceHandle.readEnum()
                                            val sourceAgain = unreadHandle.commit()
                                            while (true) {
                                                val ascii =
                                                    when (c) {
                                                        is Unicode.NonAscii -> {
                                                            val (nonAsciiAgain) = c
                                                            nonAscii = nonAsciiAgain
                                                            handle = destinationHandle
                                                            continue
                                                        }
                                                        is Unicode.Ascii -> {
                                                            val (a) = c
                                                            a
                                                        }
                                                    }
                                                val destAgainAgain = destinationHandle.writeOne(ascii)
                                                if (false && ascii < 60) {
                                                    when (val matchVal6 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal6
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal6
                                                            when (val matchVal7 = destAgainAgain.checkSpaceTwo()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal7
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal7
                                                                    run {
                                                                        val (cAgain, unreadHandleAgain) = sourceHandleAgain.readEnum()
                                                                        c = cAgain
                                                                        destinationHandle = destinationHandleAgain
                                                                        continue
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                continue
                                            }
                                        } finally {
                                                                                    matchVal5.value = destinationHandle
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public companion object {
        public fun new(encoding: Encoding): Encoder = Encoder.new(encoding, VariantEncoder.ShiftJis(ShiftJisEncoder()))
    }
}
