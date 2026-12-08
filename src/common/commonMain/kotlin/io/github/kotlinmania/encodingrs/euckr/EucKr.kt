// port-lint: source euc_kr.rs
package io.github.kotlinmania.encodingrs.euckr

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.asciiCompatibleTwoByteDecoderFunctions
import io.github.kotlinmania.encodingrs.checkedAddOpt
import io.github.kotlinmania.encodingrs.checkedDiv
import io.github.kotlinmania.encodingrs.checkedMul
import io.github.kotlinmania.encodingrs.data.KSX1001_BOX
import io.github.kotlinmania.encodingrs.data.KSX1001_HANGUL
import io.github.kotlinmania.encodingrs.data.KSX1001_HANJA
import io.github.kotlinmania.encodingrs.data.KSX1001_LOWERCASE
import io.github.kotlinmania.encodingrs.data.KSX1001_SYMBOLS
import io.github.kotlinmania.encodingrs.data.KSX1001_UPPERCASE
import io.github.kotlinmania.encodingrs.data.cp949LeftHangulDecode
import io.github.kotlinmania.encodingrs.data.cp949LeftHangulEncode
import io.github.kotlinmania.encodingrs.data.cp949TopHangulDecode
import io.github.kotlinmania.encodingrs.data.cp949TopHangulEncode
import io.github.kotlinmania.encodingrs.data.ksx1001OtherDecode
import io.github.kotlinmania.encodingrs.data.ksx1001OtherEncode
import io.github.kotlinmania.encodingrs.data.mul94
import io.github.kotlinmania.encodingrs.data.position
import io.github.kotlinmania.encodingrs.handles.ByteDestination
import io.github.kotlinmania.encodingrs.handles.Utf16Source
import io.github.kotlinmania.encodingrs.handles.Utf8Source
import io.github.kotlinmania.encodingrs.inInclusiveRange16
import io.github.kotlinmania.encodingrs.inRange16
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.rustlang.core.mem.binarySearch
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.wrappingSub
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.slice.binarySearch

public open class EucKrDecoder(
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
        // worst case: 2 to 3
        val len = this.plusOneIfLead(byteLength)
        return checkedAdd(2, checkedAddOpt(len, checkedDiv(checkedAdd(1, len), 2)))
    }

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = checkedMul(3, this.plusOneIfLead(byteLength))

    init {
        asciiCompatibleTwoByteDecoderFunctions(run {
            // If lead is between 0x81 and 0xFE, inclusive,
            // subtract offset 0x81.
            val nonAsciiMinusOffset = nonAscii.wrappingSub(0x81)
            if (nonAsciiMinusOffset > (0xFE - 0x81)) {
                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), source.consumed(), handle.written())
            }
            nonAsciiMinusOffset
        }, if (leadMinusOffset >= 0x20) {
            // Not the extension range above KS X 1001
            val trailMinusOffset = byte.wrappingSub(0xA1)
            if (trailMinusOffset <= (0xFE - 0xA1)) {
                // KS X 1001
                val ksxPointer = mul94((leadMinusOffset - 0x20u.toUByte()).toUByte()) + trailMinusOffset.toInt()
                val hangulPointer = ksxPointer.wrappingSub(((0x2F - 0x20) * 94).toInt())
                if (hangulPointer < KSX1001_HANGUL.size) {
                    val upperBmp = KSX1001_HANGUL[hangulPointer]
                    handle.writeUpperBmp(upperBmp)
                } else if (ksxPointer < KSX1001_SYMBOLS.size) {
                    val bmp = KSX1001_SYMBOLS[ksxPointer]
                    handle.writeBmpExclAscii(bmp)
                } else {
                    val hanjaPointer = ksxPointer.wrappingSub(((0x49 - 0x20) * 94).toInt())
                    if (hanjaPointer < KSX1001_HANJA.size) {
                        handle.writeUpperBmp(upperBmp)
                    } else if ((leadMinusOffset == 0x27) && ((trailMinusOffset.toInt()) < KSX1001_UPPERCASE.size)) {
                        val midBmp = KSX1001_UPPERCASE[trailMinusOffset.toInt()]
                        if (midBmp == 0u.toUShort()) {
                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                        }
                        handle.writeMidBmp(midBmp)
                    } else if ((leadMinusOffset == 0x28) && ((trailMinusOffset.toInt()) < KSX1001_LOWERCASE.size)) {
                        handle.writeMidBmp(midBmp)
                    } else if ((leadMinusOffset == 0x25) && ((trailMinusOffset.toInt()) < KSX1001_BOX.size)) {
                        handle.writeUpperBmp(upperBmp)
                    } else {
                        val otherPointer = ksxPointer.wrappingSub((2 * 94).toInt())
                        if (otherPointer < 0x039F) {
                            ksx1001OtherDecode(otherPointer.toUShort())
                            // ASCII range means unassigned
                            if (bmp < 0x80) {
                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                            }
                            handle.writeBmpExclAscii(bmp)
                        } else {
                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                        }
                    }
                }
            } else {
                // Extension range to the left of
                // KS X 1001
                val leftLead = leadMinusOffset - 0x20
                val leftTrail =
                    if (byte.wrappingSub(0x40 + 0x41) < (0x60 - 0x40)) {
                        byte - (12 + 0x41)
                    } else if (byte.wrappingSub(0x20 + 0x41) < (0x3A - 0x20)) {
                        byte - (6 + 0x41)
                    } else if (byte.wrappingSub(0x41) < 0x1A) {
                        byte - 0x41
                    } else {
                        if (byte < 0x80) {
                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                        }
                        return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                    }
                val leftPointer = ((leftLead.toInt()) * (190 - 94 - 12)) + leftTrail.toInt()
                if (leftPointer < (0x45 - 0x20) * (190 - 94 - 12) + 0x12) {
                    cp949LeftHangulDecode(leftPointer.toUShort())
                    handle.writeUpperBmp(upperBmp)
                } else {
                    if (byte < 0x80) {
                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                    }
                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                }
            }
        } else {
            // Extension range above KS X 1001
            val topTrail =
                if (byte.wrappingSub(0x40 + 0x41) < (0xBE - 0x40)) {
                    byte - (12 + 0x41)
                } else if (byte.wrappingSub(0x20 + 0x41) < (0x3A - 0x20)) {
                    byte - (6 + 0x41)
                } else if (byte.wrappingSub(0x41) < 0x1A) {
                    byte - 0x41
                } else {
                    if (byte < 0x80) {
                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                    }
                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                }
            val topPointer = ((leadMinusOffset.toInt()) * (190 - 12)) + topTrail.toInt()
            cp949TopHangulDecode(topPointer.toUShort())
            handle.writeUpperBmp(upperBmp)
        }, this, nonAscii, byte, leadMinusOffset, unreadHandleTrail, source, handle, outermost, copyAsciiFromCheckSpaceBmp, checkSpaceBmp, true)
    }

    public companion object {
        public fun new(): VariantDecoder = VariantDecoder.EucKr(EucKrDecoder(lead = null))
    }
}

internal fun ksx1001EncodeMisc(bmp: UShort): Pair<Int, Int>? {
    if (inInclusiveRange16(bmp, 0x3000u.toUShort(), 0x3015u.toUShort())) {
        when (val matchVal = position(((KSX1001_SYMBOLS).sliceArray(0 until (0xAB - 0x60))).asList(), bmp)) {
            null -> {}
            else -> {
                val pos = matchVal
                return Pair(0xA1, pos + 0xA1)
            }
        }
    }
    when (val matchVal1 = ksx1001OtherEncode(bmp)) {
        null -> {}
        else -> {
            val otherPointer = matchVal1
            val otherLead = ((otherPointer.toInt()) / 94) + (0x81 + 0x22)
            val otherTrail = ((otherPointer.toInt()) % 94) + 0xA1
            return Pair(otherLead, otherTrail)
        }
    }
    if (inRange16(bmp, 0x00AAu.toUShort(), 0x0168u.toUShort())) {
        // Latin
        when (val matchVal2 = position(KSX1001_LOWERCASE.asList(), bmp)) {
            null -> {}
            else -> {
                val pos1 = matchVal2
                return Pair(0x81 + 0x28, 0xA1 + pos1)
            }
        }
        when (val matchVal3 = position(KSX1001_UPPERCASE.asList(), bmp)) {
            null -> {}
            else -> {
                val pos2 = matchVal3
                return Pair(0x81 + 0x27, 0xA1 + pos2)
            }
        }
    } else if (inRange16(bmp, 0x2500u.toUShort(), 0x254Cu.toUShort())) {
        when (val matchVal4 = position(KSX1001_BOX.asList(), bmp)) {
            null -> {}
            else -> {
                val pos3 = matchVal4
                return Pair(0x81 + 0x25, 0xA1 + pos3)
            }
        }
    }
    if (inInclusiveRange16(bmp, 0x2015u.toUShort(), 0x266Du.toUShort()) || inInclusiveRange16(bmp, 0x321Cu.toUShort(), 0x33D8u.toUShort()) || inInclusiveRange16(bmp, 0xFF3Cu.toUShort(), 0xFFE5u.toUShort()) || inInclusiveRange16(bmp, 0x00A1u.toUShort(), 0x00F7u.toUShort()) || inInclusiveRange16(bmp, 0x02C7u.toUShort(), 0x02DDu.toUShort())) {
        when (val matchVal5 = position(((KSX1001_SYMBOLS).sliceArray(3 until KSX1001_SYMBOLS.size)).asList(), bmp)) {
            null -> {}
            else -> {
                val pos4 = matchVal5
                if (pos4 < (94 - 3)) {
                    return Pair(0xA1, pos4 + 0xA1 + 3)
                }
                return Pair(0xA2, pos4 - (94 - 3) + 0xA1)
            }
        }
    }
    return null
}

internal fun ksx1001EncodeHangul(bmp: UShort, arg1: UShort): Pair<UByte, UByte> =
    run {
        val matchVal = KSX1001_HANGUL.binarySearch(bmp)
        when (matchVal) { is Result.Ok -> {
            val ksxHangulPointer = matchVal.okValue()
            val ksxHangulLead = (ksxHangulPointer / 94) + (0x81 + 0x2F)
            val ksxHangulTrail = (ksxHangulPointer % 94) + 0xA1
            Pair(ksxHangulLead.toUByte(), ksxHangulTrail.toUByte())
        }; is Result.Err -> {
            val (lead, cp949Trail) =
                if (bmp < 0xC8A5u.toUShort()) {
                    // Above KS X 1001
                    val topPointer = cp949TopHangulEncode(bmp).toInt()
                    val topLead = (topPointer / (190 - 12)) + 0x81
                    val topTrail = topPointer % (190 - 12)
                    Pair(topLead.toUByte(), topTrail.toUByte())
                } else {
                    // To the left of KS X 1001
                    val leftPointer = cp949LeftHangulEncode(bmp).toInt()
                    val leftLead = (leftPointer / (190 - 94 - 12)) + (0x81 + 0x20)
                    val leftTrail = leftPointer % (190 - 94 - 12)
                    Pair(leftLead.toUByte(), leftTrail.toUByte())
                }
            val offset =
                if (cp949Trail >= (0x40u.toUByte() - 12u.toUByte())) {
                    0x41 + 12
                } else if (cp949Trail >= (0x20u.toUByte() - 6u.toUByte())) {
                    0x41 + 6
                } else {
                    0x41
                }
            Pair(lead, (cp949Trail + offset))
        } }
    }

internal fun ksx1001EncodeHanja(bmp: UShort): Pair<UByte, UByte>? =
    when (val matchVal = position(KSX1001_HANJA.asList(), bmp)) {
        null -> {
            null
        }
        else -> {
            val hanjaPointer = matchVal
            val hanjaLead = (hanjaPointer / 94) + (0x81 + 0x49)
            val hanjaTrail = (hanjaPointer % 94) + 0xA1
            Pair(hanjaLead.toUByte(), hanjaTrail.toUByte())
        }
    }

public open class EucKrEncoder {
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
                                        val bmpMinusHangulStart = bmp.wrappingSub(0xAC00u.toUShort())
                                        val (lead1, trail1) =
                                            if (bmpMinusHangulStart < (0xD7A4u.toUShort() - 0xAC00u.toUShort())) {
                                                // Hangul
                                                ksx1001EncodeHangul(bmp, bmpMinusHangulStart)
                                            } else if (inRange16(bmp, 0x33DEu.toUShort(), 0xFF01u.toUShort())) {
                                                // Vast range that includes no other
                                                // mappables except Hangul (already
                                                // processed) and Hanja.
                                                // Narrow the range further to Unified and
                                                // Compatibility ranges of Hanja.
                                                if (inRange16(bmp, 0x4E00u.toUShort(), 0x9F9Du.toUShort()) || inRange16(bmp, 0xF900u.toUShort(), 0xFA0Cu.toUShort())) {
                                                    when (val matchVal1 = ksx1001EncodeHanja(bmp)) {
                                                        null -> {
                                                            return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                        }
                                                        else -> {
                                                            val hanjaLead = matchVal1.first
                                                            val hanjaTrail = matchVal1.second
                                                            Pair(hanjaLead, hanjaTrail)
                                                        }
                                                    }
                                                } else {
                                                    return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                }
                                            } else when (val matchVal2 = ksx1001EncodeMisc(bmp)) {
                                                null -> {
                                                    return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                }
                                                else -> {
                                                    val lead = matchVal2.first
                                                    val trail = matchVal2.second
                                                    Pair(lead.toUByte(), trail.toUByte())
                                                }
                                            }
                                        handle.writeTwo(lead1, trail1)
                                    }
                                }
                                is NonAscii.Astral -> {
                                    val (astral) = nonAscii
                                    run {
                                        return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                    }
                                }
                            }
                        when (val matchVal3 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal3
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal3
                                when (val matchVal4 = destAgain.checkSpaceTwo()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal4
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal4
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
                                                if (true && ascii < 60) {
                                                    when (val matchVal5 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal5
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal5
                                                            when (val matchVal6 = destAgainAgain.checkSpaceTwo()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal6
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal6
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
                                                                                    matchVal4.value = destinationHandle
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
                                        val bmpMinusHangulStart = bmp.wrappingSub(0xAC00u.toUShort())
                                        val (lead1, trail1) =
                                            if (bmpMinusHangulStart < (0xD7A4u.toUShort() - 0xAC00u.toUShort())) {
                                                ksx1001EncodeHangul(bmp, bmpMinusHangulStart)
                                            } else if (inRange16(bmp, 0x33DEu.toUShort(), 0xFF01u.toUShort())) {
                                                if (inRange16(bmp, 0x4E00u.toUShort(), 0x9F9Du.toUShort()) || inRange16(bmp, 0xF900u.toUShort(), 0xFA0Cu.toUShort())) {
                                                    when (val matchVal1 = ksx1001EncodeHanja(bmp)) {
                                                        null -> {
                                                            return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                        }
                                                        else -> {
                                                            val hanjaLead = matchVal1.first
                                                            val hanjaTrail = matchVal1.second
                                                            Pair(hanjaLead, hanjaTrail)
                                                        }
                                                    }
                                                } else {
                                                    return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                }
                                            } else when (val matchVal2 = ksx1001EncodeMisc(bmp)) {
                                                null -> {
                                                    return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                }
                                                else -> {
                                                    val lead = matchVal2.first
                                                    val trail = matchVal2.second
                                                    Pair(lead.toUByte(), trail.toUByte())
                                                }
                                            }
                                        handle.writeTwo(lead1, trail1)
                                    }
                                }
                                is NonAscii.Astral -> {
                                    val (astral) = nonAscii
                                    run {
                                        return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                    }
                                }
                            }
                        when (val matchVal3 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal3
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal3
                                when (val matchVal4 = destAgain.checkSpaceTwo()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal4
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal4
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
                                                if (true && ascii < 60) {
                                                    when (val matchVal5 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal5
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal5
                                                            when (val matchVal6 = destAgainAgain.checkSpaceTwo()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal6
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal6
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
                                                                                    matchVal4.value = destinationHandle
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
        public fun new(encoding: Encoding): Encoder = Encoder.new(encoding, VariantEncoder.EucKr(EucKrEncoder()))
    }
}
