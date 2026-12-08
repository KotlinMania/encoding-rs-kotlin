// port-lint: source big5.rs
package io.github.kotlinmania.encodingrs.big5

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.asciiCompatibleTwoByteDecoderFunctions
import io.github.kotlinmania.encodingrs.checkedMul
import io.github.kotlinmania.encodingrs.data.big5AstralEncode
import io.github.kotlinmania.encodingrs.data.big5BoxEncode
import io.github.kotlinmania.encodingrs.data.big5IsAstral
import io.github.kotlinmania.encodingrs.data.big5Level1HanziEncode
import io.github.kotlinmania.encodingrs.data.big5LowBits
import io.github.kotlinmania.encodingrs.data.big5OtherEncode
import io.github.kotlinmania.encodingrs.handles.ByteDestination
import io.github.kotlinmania.encodingrs.handles.Utf16Source
import io.github.kotlinmania.encodingrs.handles.Utf8Source
import io.github.kotlinmania.encodingrs.inInclusiveRange32
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.wrappingSub

public open class Big5Decoder(
    public var lead: UByte?,
) {
    public open fun inNeutralState(): Boolean = this.lead == null

    public open fun plusOneIfLead(byteLength: Int): Int? =
        byteLength.checkedAdd((when (this.lead) {
            null -> 0
            else -> 1
        }).toInt())

    public open fun maxUtf16BufferLength(byteLength: Int): Int? {
        // If there is a lead but the next byte isn't a valid trail, an
        // error is generated for the lead (+1). Then another iteration checks
        // space, which needs +1 to account for the possibility of astral
        // output or combining pair.
        return checkedAdd(1, this.plusOneIfLead(byteLength))
    }

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? {
        // No need to account for REPLACEMENT CHARACTERS.
        // Cases:
        // ASCII: 1 to 1
        // Valid pair: 2 to 2, 2 to 3 or 2 to 4, i.e. worst case 2 to 4
        // lead set and first byte is trail: 1 to 4 worst case
        //
        // When checking for space for the last byte:
        // no lead: the last byte must be ASCII (or fatal error): 1 to 1
        // lead set: space for 4 bytes was already checked when reading the
        // lead, hence the last lead and the last trail together are worst
        // case 2 to 4.
        //
        // If lead set and the input is a single trail byte, the worst-case
        // output is 4, so we need to add one before multiplying if lead is
        // set.
        //
        // Finally, add two so that if input is non-zero, the output is at
        // least 4.
        return checkedAdd(2, checkedMul(2, this.plusOneIfLead(byteLength)))
    }

    public open fun maxUtf8BufferLength(byteLength: Int): Int? {
        // If there is a lead but the next byte isn't a valid trail, an
        // error is generated for the lead (+(1*3)). Then another iteration
        // checks space, which needs +3 to account for the possibility of astral
        // output or combining pair. In between start and end, the worst case
        // is that every byte is bad: *3.
        return checkedAdd(3, checkedMul(3, this.plusOneIfLead(byteLength)))
    }

    init {
        asciiCompatibleTwoByteDecoderFunctions(run {
            // If lead is between 0x81 and 0xFE, inclusive,
            // subtract offset 0x81.
            val nonAsciiMinusOffset = nonAscii.wrappingSub(0x81)
            if (nonAsciiMinusOffset > (0xFE - 0x81)) {
                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), source.consumed(), handle.written())
            }
            nonAsciiMinusOffset
        }, run {
            // If trail is between 0x40 and 0x7E, inclusive,
            // subtract offset 0x40. Else if trail is
            // between 0xA1 and 0xFE, inclusive, subtract
            // offset 0x62.
            // Note: Find out which range is more probable.
            var trailMinusOffset = byte.wrappingSub(0x40)
            if (trailMinusOffset > (0x7E - 0x40)) {
                val trailMinusRangeStart = byte.wrappingSub(0xA1)
                if (trailMinusRangeStart > (0xFE - 0xA1)) {
                    if (byte < 0x80) {
                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                    }
                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                }
                trailMinusOffset = byte - 0x62
            }
            val pointer = leadMinusOffset.toInt() * 157 + trailMinusOffset.toInt()
            val rebasedPointer = pointer.wrappingSub(942)
            val lowBits = big5LowBits(rebasedPointer)
            if (lowBits == 0u.toUShort()) {
                when (pointer) {
                    1133 -> {
                        handle.writeBig5Combination(0x00CAu.toUShort(), 0x0304u.toUShort())
                    }
                    1135 -> {
                        handle.writeBig5Combination(0x00CAu.toUShort(), 0x030Cu.toUShort())
                    }
                    1164 -> {
                        handle.writeBig5Combination(0x00EAu.toUShort(), 0x0304u.toUShort())
                    }
                    1166 -> {
                        handle.writeBig5Combination(0x00EAu.toUShort(), 0x030Cu.toUShort())
                    }
                    else -> {
                        if (byte < 0x80) {
                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                        }
                        return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                    }
                }
            } else if (big5IsAstral(rebasedPointer)) {
                handle.writeAstral(lowBits.toUInt() or 0x20000u)
            } else {
                handle.writeBmpExclAscii(lowBits)
            }
        }, this, nonAscii, byte, leadMinusOffset, unreadHandleTrail, source, handle, outermost, copyAsciiFromCheckSpaceAstral, checkSpaceAstral, false)
    }

    public companion object {
        public fun new(): VariantDecoder = VariantDecoder.Big5(Big5Decoder(lead = null))
    }
}

public open class Big5Encoder {
    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? {
        // Astral: 2 to 2
        // ASCII: 1 to 1
        // Other: 1 to 2
        return u16Length.checkedMul(2)
    }

    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? {
        // Astral: 4 to 2
        // Upper BMP: 3 to 2
        // Lower BMP: 2 to 2
        // ASCII: 1 to 1
        return byteLength.checkedAdd(1)
    }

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
                                    when (val matchVal3 = big5Level1HanziEncode(bmp)) {
                                        null -> {
                                            val pointer2 =
                                                when (val matchVal2 = big5BoxEncode(bmp)) {
                                                    null -> {
                                                        when (val matchVal1 = big5OtherEncode(bmp)) {
                                                            null -> {
                                                                return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                            }
                                                            else -> {
                                                                val pointer = matchVal1
                                                                pointer
                                                            }
                                                        }
                                                    }
                                                    else -> {
                                                        val pointer1 = matchVal2
                                                        pointer1
                                                    }
                                                }
                                            val lead = pointer2 / 157 + 0x81
                                            val remainder = pointer2 % 157
                                            val trail =
                                                if (remainder < 0x3F) {
                                                    remainder + 0x40
                                                } else {
                                                    remainder + 0x62
                                                }
                                            handle.writeTwo(lead.toUByte(), trail.toUByte())
                                        }
                                        else -> {
                                            val lead1 = matchVal3.first
                                            val trail1 = matchVal3.second
                                            handle.writeTwo(lead1, trail1)
                                        }
                                    }
                                }
                                is NonAscii.Astral -> {
                                    val (astral) = nonAscii
                                    if (inInclusiveRange32(astral.code.toUInt(), 0x2008Au, 0x2F8A6u)) {
                                        when (val matchVal4 = big5AstralEncode(astral.code.toUShort())) {
                                            null -> {
                                                return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                            }
                                            else -> {
                                                val rebasedPointer = matchVal4
                                                // big5AstralEncode returns rebased pointer,
                                                // so adding 0x87 instead of 0x81.
                                                val lead2 = rebasedPointer / 157 + 0x87
                                                val remainder1 = rebasedPointer % 157
                                                val trail2 =
                                                    if (remainder1 < 0x3F) {
                                                        remainder1 + 0x40
                                                    } else {
                                                        remainder1 + 0x62
                                                    }
                                                handle.writeTwo(lead2.toUByte(), trail2.toUByte())
                                            }
                                        }
                                    } else {
                                        return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                    }
                                }
                            }
                        when (val matchVal5 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal5
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal5
                                when (val matchVal6 = destAgain.checkSpaceTwo()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal6
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal6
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
                                                    when (val matchVal7 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal7
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal7
                                                            when (val matchVal8 = destAgainAgain.checkSpaceTwo()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal8
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal8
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
                                                                                    matchVal6.value = destinationHandle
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
                                    when (val matchVal3 = big5Level1HanziEncode(bmp)) {
                                        null -> {
                                            val pointer2 =
                                                when (val matchVal2 = big5BoxEncode(bmp)) {
                                                    null -> {
                                                        when (val matchVal1 = big5OtherEncode(bmp)) {
                                                            null -> {
                                                                return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                            }
                                                            else -> {
                                                                val pointer = matchVal1
                                                                pointer
                                                            }
                                                        }
                                                    }
                                                    else -> {
                                                        val pointer1 = matchVal2
                                                        pointer1
                                                    }
                                                }
                                            val lead = pointer2 / 157 + 0x81
                                            val remainder = pointer2 % 157
                                            val trail =
                                                if (remainder < 0x3F) {
                                                    remainder + 0x40
                                                } else {
                                                    remainder + 0x62
                                                }
                                            handle.writeTwo(lead.toUByte(), trail.toUByte())
                                        }
                                        else -> {
                                            val lead1 = matchVal3.first
                                            val trail1 = matchVal3.second
                                            handle.writeTwo(lead1, trail1)
                                        }
                                    }
                                }
                                is NonAscii.Astral -> {
                                    val (astral) = nonAscii
                                    if (inInclusiveRange32(astral.code.toUInt(), 0x2008Au, 0x2F8A6u)) {
                                        when (val matchVal4 = big5AstralEncode(astral.code.toUShort())) {
                                            null -> {
                                                return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                            }
                                            else -> {
                                                val rebasedPointer = matchVal4
                                                val lead2 = rebasedPointer / 157 + 0x87
                                                val remainder1 = rebasedPointer % 157
                                                val trail2 =
                                                    if (remainder1 < 0x3F) {
                                                        remainder1 + 0x40
                                                    } else {
                                                        remainder1 + 0x62
                                                    }
                                                handle.writeTwo(lead2.toUByte(), trail2.toUByte())
                                            }
                                        }
                                    } else {
                                        return Triple(EncoderResult.Unmappable(astral), source.consumed(), handle.written())
                                    }
                                }
                            }
                        when (val matchVal5 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal5
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal5
                                when (val matchVal6 = destAgain.checkSpaceTwo()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal6
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal6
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
                                                    when (val matchVal7 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal7
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal7
                                                            when (val matchVal8 = destAgainAgain.checkSpaceTwo()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal8
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal8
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
                                                                                    matchVal6.value = destinationHandle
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
        public fun new(encoding: Encoding): Encoder = Encoder.new(encoding, VariantEncoder.Big5(Big5Encoder()))
    }
}
