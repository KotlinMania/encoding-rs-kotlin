// port-lint: source euc_jp.rs
package io.github.kotlinmania.encodingrs.eucjp

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.checkedAddOpt
import io.github.kotlinmania.encodingrs.checkedDiv
import io.github.kotlinmania.encodingrs.checkedMul
import io.github.kotlinmania.encodingrs.data.IBM_KANJI
import io.github.kotlinmania.encodingrs.data.JIS0208_LEVEL1_KANJI
import io.github.kotlinmania.encodingrs.data.JIS0208_LEVEL2_AND_ADDITIONAL_KANJI
import io.github.kotlinmania.encodingrs.data.JIS0212_KANJI
import io.github.kotlinmania.encodingrs.data.ibmSymbolEncode
import io.github.kotlinmania.encodingrs.data.jis0208Level1KanjiEucJpEncode
import io.github.kotlinmania.encodingrs.data.jis0208Level2AndAdditionalKanjiEncode
import io.github.kotlinmania.encodingrs.data.jis0208RangeDecode
import io.github.kotlinmania.encodingrs.data.jis0208RangeEncode
import io.github.kotlinmania.encodingrs.data.jis0208SymbolDecode
import io.github.kotlinmania.encodingrs.data.jis0208SymbolEncode
import io.github.kotlinmania.encodingrs.data.jis0212AccentedDecode
import io.github.kotlinmania.encodingrs.data.mul94
import io.github.kotlinmania.encodingrs.data.position
import io.github.kotlinmania.encodingrs.handles.ByteDestination
import io.github.kotlinmania.encodingrs.handles.ByteSource
import io.github.kotlinmania.encodingrs.handles.Utf16Destination
import io.github.kotlinmania.encodingrs.handles.Utf16Source
import io.github.kotlinmania.encodingrs.handles.Utf8Destination
import io.github.kotlinmania.encodingrs.handles.Utf8Source
import io.github.kotlinmania.encodingrs.inInclusiveRange16
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.wrappingSub

public sealed class EucJpPending {
    public data object None : EucJpPending()
    public data class Jis0208Lead(public var value: UByte) : EucJpPending()
    public data object Jis0212Shift : EucJpPending()
    public data class Jis0212Lead(public var value: UByte) : EucJpPending()
    public data object HalfWidthKatakana : EucJpPending()

    public open fun isNone(): Boolean =
        when (this) {
            EucJpPending.None -> true
            else -> false
        }

    public open fun count(): Int =
        when (this) {
            EucJpPending.None -> 0
            is EucJpPending.Jis0208Lead -> 1
            EucJpPending.Jis0212Shift -> 1
            EucJpPending.HalfWidthKatakana -> 1
            is EucJpPending.Jis0212Lead -> 2
        }
}

public open class EucJpDecoder(
    public var pending: EucJpPending,
) {
    public open fun inNeutralState(): Boolean = this.pending.isNone()

    public open fun plusOneIfLead(byteLength: Int): Int? =
        byteLength.checkedAdd((if (this.pending.isNone()) {
            0
        } else {
            1
        }).toInt())

    public open fun maxUtf16BufferLength(byteLength: Int): Int? = this.plusOneIfLead(byteLength)

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? {
        // worst case: 2 to 3
        val len = this.plusOneIfLead(byteLength)
        return checkedAdd(2, checkedAddOpt(len, checkedDiv(checkedAdd(1, len), 2)))
    }

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = checkedMul(3, this.plusOneIfLead(byteLength))

    public open fun decodeToUtf8Raw(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf8Destination.new(dst)
        while (!this.pending.isNone()) {
            when (val matchVal = source.checkAvailable()) {
                is Space.Full -> {
                    val (srcConsumed) = matchVal
                    if (last) {
                        val count = this.pending.count()
                        this.pending = EucJpPending.None
                        return Triple(DecoderResult.Malformed(count.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                    }
                    return Triple(DecoderResult.InputEmpty, srcConsumed, dest.written())
                }
                is Space.Available -> {
                    val (sourceHandle) = matchVal
                    when (val matchVal1 = dest.checkSpaceBmp()) {
                        is Space.Full -> {
                            val (dstWritten) = matchVal1
                            return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                        }
                        is Space.Available -> {
                            val (handle) = matchVal1
                            val (byte, unreadHandleTrail) = sourceHandle.read()
                            when (val matchVal2 = this.pending) {
                                is EucJpPending.Jis0208Lead -> {
                                    val (jis0208LeadMinusOffset) = matchVal2
                                    this.pending = EucJpPending.None
                                    run {
                                        val trailMinusOffset = byte.wrappingSub(0xA1)
                                        // Fast-track Hiragana (60% according to Lunde)
                                        // and Katakana (10% acconding to Lunde).
                                        if (jis0208LeadMinusOffset == 0x03u.toUByte() && trailMinusOffset < 0x53) {
                                            // Hiragana
                                            handle.writeUpperBmp(0x3041u.toUShort() + UShort.from(trailMinusOffset))
                                        } else if (jis0208LeadMinusOffset == 0x04u.toUByte() && trailMinusOffset < 0x56) {
                                            // Katakana
                                            handle.writeUpperBmp(0x30A1u.toUShort() + UShort.from(trailMinusOffset))
                                        } else if (trailMinusOffset > (0xFE - 0xA1)) {
                                            if (byte < 0x80) {
                                                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                                            }
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                        } else {
                                            val pointer = mul94(jis0208LeadMinusOffset) + Int.from(trailMinusOffset)
                                            val level1Pointer = pointer.wrappingSub(1410)
                                            if (level1Pointer < JIS0208_LEVEL1_KANJI.size) {
                                                handle.writeUpperBmp(JIS0208_LEVEL1_KANJI[level1Pointer])
                                            } else {
                                                val level2Pointer = pointer.wrappingSub(4418)
                                                if (level2Pointer < JIS0208_LEVEL2_AND_ADDITIONAL_KANJI.size) {
                                                    handle.writeUpperBmp(JIS0208_LEVEL2_AND_ADDITIONAL_KANJI[level2Pointer])
                                                } else {
                                                    val ibmPointer = pointer.wrappingSub(8272)
                                                    if (ibmPointer < IBM_KANJI.size) {
                                                        handle.writeUpperBmp(IBM_KANJI[ibmPointer])
                                                    } else when (val matchVal4 = jis0208SymbolDecode(pointer)) {
                                                        null -> {
                                                            when (val matchVal3 = jis0208RangeDecode(pointer)) {
                                                                null -> {
                                                                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                                                }
                                                                else -> {
                                                                    val bmp = matchVal3
                                                                    handle.writeBmpExclAscii(bmp)
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            val bmp1 = matchVal4
                                                            handle.writeBmpExclAscii(bmp1)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                EucJpPending.Jis0212Shift -> {
                                    this.pending = EucJpPending.None
                                    val lead = byte
                                    val unreadHandleJis0212 = unreadHandleTrail
                                    val jis0212LeadMinusOffset1 = run {
                                        // If lead is between 0xA1 and 0xFE, inclusive,
                                        // subtract 0xA1.
                                        val jis0212LeadMinusOffset = lead.wrappingSub(0xA1)
                                        if (jis0212LeadMinusOffset > (0xFE - 0xA1)) {
                                            if (lead < 0x80) {
                                                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleJis0212.unread(), handle.written())
                                            }
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleJis0212.consumed(), handle.written())
                                        }
                                        jis0212LeadMinusOffset
                                    }
                                    this.pending = EucJpPending.Jis0212Lead(jis0212LeadMinusOffset1)
                                    handle.commit()
                                }
                                is EucJpPending.Jis0212Lead -> {
                                    val (jis0212LeadMinusOffset2) = matchVal2
                                    this.pending = EucJpPending.None
                                    run {
                                        // If trail is between 0xA1 and 0xFE, inclusive,
                                        // subtract 0xA1.
                                        val trailMinusOffset1 = byte.wrappingSub(0xA1)
                                        if (trailMinusOffset1 > (0xFE - 0xA1)) {
                                            if (byte < 0x80) {
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                                            }
                                            return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                        }
                                        val pointer1 = mul94(jis0212LeadMinusOffset2) + Int.from(trailMinusOffset1)
                                        val pointerMinusKanji = pointer1.wrappingSub(1410)
                                        if (pointerMinusKanji < JIS0212_KANJI.size) {
                                            handle.writeUpperBmp(JIS0212_KANJI[pointerMinusKanji])
                                        } else when (val matchVal5 = jis0212AccentedDecode(pointer1)) {
                                            null -> {
                                                val pointerMinusUpperCyrillic = pointer1.wrappingSub(597)
                                                if (pointerMinusUpperCyrillic <= (607 - 597)) {
                                                    handle.writeMidBmp(0x0402u.toUShort() + pointerMinusUpperCyrillic.toUShort())
                                                } else {
                                                    val pointerMinusLowerCyrillic = pointer1.wrappingSub(645)
                                                    if (pointerMinusLowerCyrillic <= (655 - 645)) {
                                                        handle.writeMidBmp(0x0452u.toUShort() + pointerMinusLowerCyrillic.toUShort())
                                                    } else {
                                                        return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                                    }
                                                }
                                            }
                                            else -> {
                                                val bmp2 = matchVal5
                                                handle.writeBmpExclAscii(bmp2)
                                            }
                                        }
                                    }
                                }
                                EucJpPending.HalfWidthKatakana -> {
                                    this.pending = EucJpPending.None
                                    run {
                                        // If trail is between 0xA1 and 0xDF, inclusive,
                                        // subtract 0xA1 and map to half-width Katakana.
                                        val trailMinusOffset2 = byte.wrappingSub(0xA1)
                                        if (trailMinusOffset2 > (0xDF - 0xA1)) {
                                            if (byte < 0x80) {
                                                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                                            }
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                        }
                                        handle.writeUpperBmp(0xFF61u.toUShort() + UShort.from(trailMinusOffset2))
                                    }
                                }
                                EucJpPending.None -> error("Checked in loop condition")
                            }
                        }
                    }
                }
            }
        }
        while (true) {
            when (val matchVal6 = dest.copyAsciiFromCheckSpaceBmp(source)) {
                is CopyAsciiResult.Stop -> {
                    val (ret) = matchVal6
                    return ret
                }
                is CopyAsciiResult.GoOn -> {
                    var nonAscii = matchVal6.value.first
                    var handle1 = matchVal6.value.second
                    while (true) {
                        val destAgain = run {
                            val jis0208LeadMinusOffset1 = nonAscii.wrappingSub(0xA1)
                            if (jis0208LeadMinusOffset1 <= (0xFE - 0xA1)) {
                                when (val matchVal7 = source.checkAvailable()) {
                                    is Space.Full -> {
                                        val (srcConsumedTrail) = matchVal7
                                        if (last) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumedTrail, handle1.written())
                                        }
                                        this.pending = EucJpPending.Jis0208Lead(jis0208LeadMinusOffset1)
                                        return Triple(DecoderResult.InputEmpty, srcConsumedTrail, handle1.written())
                                    }
                                    is Space.Available -> {
                                        val (sourceHandleTrail) = matchVal7
                                        val (byte1, unreadHandleTrail1) = sourceHandleTrail.read()
                                        run {
                                            val trailMinusOffset3 = byte1.wrappingSub(0xA1)
                                            if (jis0208LeadMinusOffset1 == 0x03 && trailMinusOffset3 < 0x53) {
                                                handle1.writeUpperBmp(0x3041u.toUShort() + UShort.from(trailMinusOffset3))
                                            } else if (jis0208LeadMinusOffset1 == 0x04 && trailMinusOffset3 < 0x56) {
                                                handle1.writeUpperBmp(0x30A1u.toUShort() + UShort.from(trailMinusOffset3))
                                            } else if (trailMinusOffset3 > (0xFE - 0xA1)) {
                                                if (byte1 < 0x80) {
                                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail1.unread(), handle1.written())
                                                }
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail1.consumed(), handle1.written())
                                            } else {
                                                val pointer2 = mul94(jis0208LeadMinusOffset1) + Int.from(trailMinusOffset3)
                                                val level1Pointer1 = pointer2.wrappingSub(1410)
                                                if (level1Pointer1 < JIS0208_LEVEL1_KANJI.size) {
                                                    handle1.writeUpperBmp(JIS0208_LEVEL1_KANJI[level1Pointer1])
                                                } else {
                                                    val level2Pointer1 = pointer2.wrappingSub(4418)
                                                    if (level2Pointer1 < JIS0208_LEVEL2_AND_ADDITIONAL_KANJI.size) {
                                                        handle1.writeUpperBmp(JIS0208_LEVEL2_AND_ADDITIONAL_KANJI[level2Pointer1])
                                                    } else {
                                                        val ibmPointer1 = pointer2.wrappingSub(8272)
                                                        if (ibmPointer1 < IBM_KANJI.size) {
                                                            handle1.writeUpperBmp(IBM_KANJI[ibmPointer1])
                                                        } else when (val matchVal9 = jis0208SymbolDecode(pointer2)) {
                                                            null -> {
                                                                when (val matchVal8 = jis0208RangeDecode(pointer2)) {
                                                                    null -> {
                                                                        return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail1.consumed(), handle1.written())
                                                                    }
                                                                    else -> {
                                                                        val bmp3 = matchVal8
                                                                        handle1.writeBmpExclAscii(bmp3)
                                                                    }
                                                                }
                                                            }
                                                            else -> {
                                                                val bmp4 = matchVal9
                                                                handle1.writeBmpExclAscii(bmp4)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (nonAscii == 0x8F) {
                                when (val matchVal10 = source.checkAvailable()) {
                                    is Space.Full -> {
                                        val (srcConsumedJis0212) = matchVal10
                                        if (last) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumedJis0212, handle1.written())
                                        }
                                        this.pending = EucJpPending.Jis0212Shift
                                        return Triple(DecoderResult.InputEmpty, srcConsumedJis0212, handle1.written())
                                    }
                                    is Space.Available -> {
                                        val (sourceHandleJis0212) = matchVal10
                                        val (lead1, unreadHandleJis02121) = sourceHandleJis0212.read()
                                        val jis0212LeadMinusOffset4 = run {
                                            val jis0212LeadMinusOffset3 = lead1.wrappingSub(0xA1)
                                            if (jis0212LeadMinusOffset3 > (0xFE - 0xA1)) {
                                                if (lead1 < 0x80) {
                                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleJis02121.unread(), handle1.written())
                                                }
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleJis02121.consumed(), handle1.written())
                                            }
                                            jis0212LeadMinusOffset3
                                        }
                                        when (val matchVal11 = unreadHandleJis02121.commit().checkAvailable()) {
                                            is Space.Full -> {
                                                val (srcConsumedTrail1) = matchVal11
                                                if (last) {
                                                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), srcConsumedTrail1, handle1.written())
                                                }
                                                this.pending = EucJpPending.Jis0212Lead(jis0212LeadMinusOffset4)
                                                return Triple(DecoderResult.InputEmpty, srcConsumedTrail1, handle1.written())
                                            }
                                            is Space.Available -> {
                                                val (sourceHandleTrail1) = matchVal11
                                                val (byte2, unreadHandleTrail2) = sourceHandleTrail1.read()
                                                run {
                                                    val trailMinusOffset4 = byte2.wrappingSub(0xA1)
                                                    if (trailMinusOffset4 > (0xFE - 0xA1)) {
                                                        if (byte2 < 0x80) {
                                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail2.unread(), handle1.written())
                                                        }
                                                        return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), unreadHandleTrail2.consumed(), handle1.written())
                                                    }
                                                    val pointer3 = mul94(jis0212LeadMinusOffset4) + Int.from(trailMinusOffset4)
                                                    val pointerMinusKanji1 = pointer3.wrappingSub(1410)
                                                    if (pointerMinusKanji1 < JIS0212_KANJI.size) {
                                                        handle1.writeUpperBmp(JIS0212_KANJI[pointerMinusKanji1])
                                                    } else when (val matchVal12 = jis0212AccentedDecode(pointer3)) {
                                                        null -> {
                                                            val pointerMinusUpperCyrillic1 = pointer3.wrappingSub(597)
                                                            if (pointerMinusUpperCyrillic1 <= (607 - 597)) {
                                                                handle1.writeMidBmp(0x0402u.toUShort() + pointerMinusUpperCyrillic1.toUShort())
                                                            } else {
                                                                val pointerMinusLowerCyrillic1 = pointer3.wrappingSub(645)
                                                                if (pointerMinusLowerCyrillic1 <= (655 - 645)) {
                                                                    handle1.writeMidBmp(0x0452u.toUShort() + pointerMinusLowerCyrillic1.toUShort())
                                                                } else {
                                                                    return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), unreadHandleTrail2.consumed(), handle1.written())
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            val bmp5 = matchVal12
                                                            handle1.writeBmpExclAscii(bmp5)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (nonAscii == 0x8E) {
                                when (val matchVal13 = source.checkAvailable()) {
                                    is Space.Full -> {
                                        val (srcConsumedTrail2) = matchVal13
                                        if (last) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumedTrail2, handle1.written())
                                        }
                                        this.pending = EucJpPending.HalfWidthKatakana
                                        return Triple(DecoderResult.InputEmpty, srcConsumedTrail2, handle1.written())
                                    }
                                    is Space.Available -> {
                                        val (sourceHandleTrail2) = matchVal13
                                        val (byte3, unreadHandleTrail3) = sourceHandleTrail2.read()
                                        run {
                                            val trailMinusOffset5 = byte3.wrappingSub(0xA1)
                                            if (trailMinusOffset5 > (0xDF - 0xA1)) {
                                                if (byte3 < 0x80) {
                                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail3.unread(), handle1.written())
                                                }
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail3.consumed(), handle1.written())
                                            }
                                            handle1.writeUpperBmp(0xFF61u.toUShort() + UShort.from(trailMinusOffset5))
                                        }
                                    }
                                }
                            } else {
                                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), source.consumed(), handle1.written())
                            }
                        }
                        when (val matchVal14 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed1) = matchVal14
                                return Triple(DecoderResult.InputEmpty, srcConsumed1, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle1) = matchVal14
                                when (val matchVal15 = destAgain.checkSpaceBmp()) {
                                    is Space.Full -> {
                                        val (dstWritten1) = matchVal15
                                        return Triple(DecoderResult.OutputFull, sourceHandle1.consumed(), dstWritten1)
                                    }
                                    is Space.Available -> {
                                        val (destinationHandle) = matchVal15
                                        val (b, _) = sourceHandle1.read()
                                        while (true) {
                                            if (b > 127) {
                                                nonAscii = b
                                                handle1 = destinationHandle
                                                continue
                                            }
                                            destinationHandle.writeAscii(b)
                                            continue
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

    public open fun decodeToUtf16Raw(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf16Destination.new(dst)
        while (!this.pending.isNone()) {
            when (val matchVal = source.checkAvailable()) {
                is Space.Full -> {
                    val (srcConsumed) = matchVal
                    if (last) {
                        val count = this.pending.count()
                        this.pending = EucJpPending.None
                        return Triple(DecoderResult.Malformed(count.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                    }
                    return Triple(DecoderResult.InputEmpty, srcConsumed, dest.written())
                }
                is Space.Available -> {
                    val (sourceHandle) = matchVal
                    when (val matchVal1 = dest.checkSpaceBmp()) {
                        is Space.Full -> {
                            val (dstWritten) = matchVal1
                            return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                        }
                        is Space.Available -> {
                            val (handle) = matchVal1
                            val (byte, unreadHandleTrail) = sourceHandle.read()
                            when (val matchVal2 = this.pending) {
                                is EucJpPending.Jis0208Lead -> {
                                    val (jis0208LeadMinusOffset) = matchVal2
                                    this.pending = EucJpPending.None
                                    run {
                                        val trailMinusOffset = byte.wrappingSub(0xA1)
                                        if (jis0208LeadMinusOffset == 0x03u.toUByte() && trailMinusOffset < 0x53) {
                                            handle.writeUpperBmp(0x3041u.toUShort() + UShort.from(trailMinusOffset))
                                        } else if (jis0208LeadMinusOffset == 0x04u.toUByte() && trailMinusOffset < 0x56) {
                                            handle.writeUpperBmp(0x30A1u.toUShort() + UShort.from(trailMinusOffset))
                                        } else if (trailMinusOffset > (0xFE - 0xA1)) {
                                            if (byte < 0x80) {
                                                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                                            }
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                        } else {
                                            val pointer = mul94(jis0208LeadMinusOffset) + Int.from(trailMinusOffset)
                                            val level1Pointer = pointer.wrappingSub(1410)
                                            if (level1Pointer < JIS0208_LEVEL1_KANJI.size) {
                                                handle.writeUpperBmp(JIS0208_LEVEL1_KANJI[level1Pointer])
                                            } else {
                                                val level2Pointer = pointer.wrappingSub(4418)
                                                if (level2Pointer < JIS0208_LEVEL2_AND_ADDITIONAL_KANJI.size) {
                                                    handle.writeUpperBmp(JIS0208_LEVEL2_AND_ADDITIONAL_KANJI[level2Pointer])
                                                } else {
                                                    val ibmPointer = pointer.wrappingSub(8272)
                                                    if (ibmPointer < IBM_KANJI.size) {
                                                        handle.writeUpperBmp(IBM_KANJI[ibmPointer])
                                                    } else when (val matchVal4 = jis0208SymbolDecode(pointer)) {
                                                        null -> {
                                                            when (val matchVal3 = jis0208RangeDecode(pointer)) {
                                                                null -> {
                                                                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                                                }
                                                                else -> {
                                                                    val bmp = matchVal3
                                                                    handle.writeBmpExclAscii(bmp)
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            val bmp1 = matchVal4
                                                            handle.writeBmpExclAscii(bmp1)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                EucJpPending.Jis0212Shift -> {
                                    this.pending = EucJpPending.None
                                    val lead = byte
                                    val unreadHandleJis0212 = unreadHandleTrail
                                    val jis0212LeadMinusOffset1 = run {
                                        val jis0212LeadMinusOffset = lead.wrappingSub(0xA1)
                                        if (jis0212LeadMinusOffset > (0xFE - 0xA1)) {
                                            if (lead < 0x80) {
                                                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleJis0212.unread(), handle.written())
                                            }
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleJis0212.consumed(), handle.written())
                                        }
                                        jis0212LeadMinusOffset
                                    }
                                    this.pending = EucJpPending.Jis0212Lead(jis0212LeadMinusOffset1)
                                    handle.commit()
                                }
                                is EucJpPending.Jis0212Lead -> {
                                    val (jis0212LeadMinusOffset2) = matchVal2
                                    this.pending = EucJpPending.None
                                    run {
                                        val trailMinusOffset1 = byte.wrappingSub(0xA1)
                                        if (trailMinusOffset1 > (0xFE - 0xA1)) {
                                            if (byte < 0x80) {
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                                            }
                                            return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                        }
                                        val pointer1 = mul94(jis0212LeadMinusOffset2) + Int.from(trailMinusOffset1)
                                        val pointerMinusKanji = pointer1.wrappingSub(1410)
                                        if (pointerMinusKanji < JIS0212_KANJI.size) {
                                            handle.writeUpperBmp(JIS0212_KANJI[pointerMinusKanji])
                                        } else when (val matchVal5 = jis0212AccentedDecode(pointer1)) {
                                            null -> {
                                                val pointerMinusUpperCyrillic = pointer1.wrappingSub(597)
                                                if (pointerMinusUpperCyrillic <= (607 - 597)) {
                                                    handle.writeMidBmp(0x0402u.toUShort() + pointerMinusUpperCyrillic.toUShort())
                                                } else {
                                                    val pointerMinusLowerCyrillic = pointer1.wrappingSub(645)
                                                    if (pointerMinusLowerCyrillic <= (655 - 645)) {
                                                        handle.writeMidBmp(0x0452u.toUShort() + pointerMinusLowerCyrillic.toUShort())
                                                    } else {
                                                        return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                                    }
                                                }
                                            }
                                            else -> {
                                                val bmp2 = matchVal5
                                                handle.writeBmpExclAscii(bmp2)
                                            }
                                        }
                                    }
                                }
                                EucJpPending.HalfWidthKatakana -> {
                                    this.pending = EucJpPending.None
                                    run {
                                        val trailMinusOffset2 = byte.wrappingSub(0xA1)
                                        if (trailMinusOffset2 > (0xDF - 0xA1)) {
                                            if (byte < 0x80) {
                                                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail.unread(), handle.written())
                                            }
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail.consumed(), handle.written())
                                        }
                                        handle.writeUpperBmp(0xFF61u.toUShort() + UShort.from(trailMinusOffset2))
                                    }
                                }
                                EucJpPending.None -> error("Checked in loop condition")
                            }
                        }
                    }
                }
            }
        }
        while (true) {
            when (val matchVal6 = dest.copyAsciiFromCheckSpaceBmp(source)) {
                is CopyAsciiResult.Stop -> {
                    val (ret) = matchVal6
                    return ret
                }
                is CopyAsciiResult.GoOn -> {
                    var nonAscii = matchVal6.value.first
                    var handle1 = matchVal6.value.second
                    while (true) {
                        val destAgain = run {
                            val jis0208LeadMinusOffset1 = nonAscii.wrappingSub(0xA1)
                            if (jis0208LeadMinusOffset1 <= (0xFE - 0xA1)) {
                                when (val matchVal7 = source.checkAvailable()) {
                                    is Space.Full -> {
                                        val (srcConsumedTrail) = matchVal7
                                        if (last) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumedTrail, handle1.written())
                                        }
                                        this.pending = EucJpPending.Jis0208Lead(jis0208LeadMinusOffset1)
                                        return Triple(DecoderResult.InputEmpty, srcConsumedTrail, handle1.written())
                                    }
                                    is Space.Available -> {
                                        val (sourceHandleTrail) = matchVal7
                                        val (byte1, unreadHandleTrail1) = sourceHandleTrail.read()
                                        run {
                                            val trailMinusOffset3 = byte1.wrappingSub(0xA1)
                                            if (jis0208LeadMinusOffset1 == 0x03 && trailMinusOffset3 < 0x53) {
                                                handle1.writeUpperBmp(0x3041u.toUShort() + UShort.from(trailMinusOffset3))
                                            } else if (jis0208LeadMinusOffset1 == 0x04 && trailMinusOffset3 < 0x56) {
                                                handle1.writeUpperBmp(0x30A1u.toUShort() + UShort.from(trailMinusOffset3))
                                            } else if (trailMinusOffset3 > (0xFE - 0xA1)) {
                                                if (byte1 < 0x80) {
                                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail1.unread(), handle1.written())
                                                }
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail1.consumed(), handle1.written())
                                            } else {
                                                val pointer2 = mul94(jis0208LeadMinusOffset1) + Int.from(trailMinusOffset3)
                                                val level1Pointer1 = pointer2.wrappingSub(1410)
                                                if (level1Pointer1 < JIS0208_LEVEL1_KANJI.size) {
                                                    handle1.writeUpperBmp(JIS0208_LEVEL1_KANJI[level1Pointer1])
                                                } else {
                                                    val level2Pointer1 = pointer2.wrappingSub(4418)
                                                    if (level2Pointer1 < JIS0208_LEVEL2_AND_ADDITIONAL_KANJI.size) {
                                                        handle1.writeUpperBmp(JIS0208_LEVEL2_AND_ADDITIONAL_KANJI[level2Pointer1])
                                                    } else {
                                                        val ibmPointer1 = pointer2.wrappingSub(8272)
                                                        if (ibmPointer1 < IBM_KANJI.size) {
                                                            handle1.writeUpperBmp(IBM_KANJI[ibmPointer1])
                                                        } else when (val matchVal9 = jis0208SymbolDecode(pointer2)) {
                                                            null -> {
                                                                when (val matchVal8 = jis0208RangeDecode(pointer2)) {
                                                                    null -> {
                                                                        return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail1.consumed(), handle1.written())
                                                                    }
                                                                    else -> {
                                                                        val bmp3 = matchVal8
                                                                        handle1.writeBmpExclAscii(bmp3)
                                                                    }
                                                                }
                                                            }
                                                            else -> {
                                                                val bmp4 = matchVal9
                                                                handle1.writeBmpExclAscii(bmp4)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (nonAscii == 0x8F) {
                                when (val matchVal10 = source.checkAvailable()) {
                                    is Space.Full -> {
                                        val (srcConsumedJis0212) = matchVal10
                                        if (last) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumedJis0212, handle1.written())
                                        }
                                        this.pending = EucJpPending.Jis0212Shift
                                        return Triple(DecoderResult.InputEmpty, srcConsumedJis0212, handle1.written())
                                    }
                                    is Space.Available -> {
                                        val (sourceHandleJis0212) = matchVal10
                                        val (lead1, unreadHandleJis02121) = sourceHandleJis0212.read()
                                        val jis0212LeadMinusOffset4 = run {
                                            val jis0212LeadMinusOffset3 = lead1.wrappingSub(0xA1)
                                            if (jis0212LeadMinusOffset3 > (0xFE - 0xA1)) {
                                                if (lead1 < 0x80) {
                                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleJis02121.unread(), handle1.written())
                                                }
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleJis02121.consumed(), handle1.written())
                                            }
                                            jis0212LeadMinusOffset3
                                        }
                                        when (val matchVal11 = unreadHandleJis02121.commit().checkAvailable()) {
                                            is Space.Full -> {
                                                val (srcConsumedTrail1) = matchVal11
                                                if (last) {
                                                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), srcConsumedTrail1, handle1.written())
                                                }
                                                this.pending = EucJpPending.Jis0212Lead(jis0212LeadMinusOffset4)
                                                return Triple(DecoderResult.InputEmpty, srcConsumedTrail1, handle1.written())
                                            }
                                            is Space.Available -> {
                                                val (sourceHandleTrail1) = matchVal11
                                                val (byte2, unreadHandleTrail2) = sourceHandleTrail1.read()
                                                run {
                                                    val trailMinusOffset4 = byte2.wrappingSub(0xA1)
                                                    if (trailMinusOffset4 > (0xFE - 0xA1)) {
                                                        if (byte2 < 0x80) {
                                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail2.unread(), handle1.written())
                                                        }
                                                        return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), unreadHandleTrail2.consumed(), handle1.written())
                                                    }
                                                    val pointer3 = mul94(jis0212LeadMinusOffset4) + Int.from(trailMinusOffset4)
                                                    val pointerMinusKanji1 = pointer3.wrappingSub(1410)
                                                    if (pointerMinusKanji1 < JIS0212_KANJI.size) {
                                                        handle1.writeUpperBmp(JIS0212_KANJI[pointerMinusKanji1])
                                                    } else when (val matchVal12 = jis0212AccentedDecode(pointer3)) {
                                                        null -> {
                                                            val pointerMinusUpperCyrillic1 = pointer3.wrappingSub(597)
                                                            if (pointerMinusUpperCyrillic1 <= (607 - 597)) {
                                                                handle1.writeMidBmp(0x0402u.toUShort() + pointerMinusUpperCyrillic1.toUShort())
                                                            } else {
                                                                val pointerMinusLowerCyrillic1 = pointer3.wrappingSub(645)
                                                                if (pointerMinusLowerCyrillic1 <= (655 - 645)) {
                                                                    handle1.writeMidBmp(0x0452u.toUShort() + pointerMinusLowerCyrillic1.toUShort())
                                                                } else {
                                                                    return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), unreadHandleTrail2.consumed(), handle1.written())
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            val bmp5 = matchVal12
                                                            handle1.writeBmpExclAscii(bmp5)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (nonAscii == 0x8E) {
                                when (val matchVal13 = source.checkAvailable()) {
                                    is Space.Full -> {
                                        val (srcConsumedTrail2) = matchVal13
                                        if (last) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumedTrail2, handle1.written())
                                        }
                                        this.pending = EucJpPending.HalfWidthKatakana
                                        return Triple(DecoderResult.InputEmpty, srcConsumedTrail2, handle1.written())
                                    }
                                    is Space.Available -> {
                                        val (sourceHandleTrail2) = matchVal13
                                        val (byte3, unreadHandleTrail3) = sourceHandleTrail2.read()
                                        run {
                                            val trailMinusOffset5 = byte3.wrappingSub(0xA1)
                                            if (trailMinusOffset5 > (0xDF - 0xA1)) {
                                                if (byte3 < 0x80) {
                                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandleTrail3.unread(), handle1.written())
                                                }
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandleTrail3.consumed(), handle1.written())
                                            }
                                            handle1.writeUpperBmp(0xFF61u.toUShort() + UShort.from(trailMinusOffset5))
                                        }
                                    }
                                }
                            } else {
                                return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), source.consumed(), handle1.written())
                            }
                        }
                        when (val matchVal14 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed1) = matchVal14
                                return Triple(DecoderResult.InputEmpty, srcConsumed1, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle1) = matchVal14
                                when (val matchVal15 = destAgain.checkSpaceBmp()) {
                                    is Space.Full -> {
                                        val (dstWritten1) = matchVal15
                                        return Triple(DecoderResult.OutputFull, sourceHandle1.consumed(), dstWritten1)
                                    }
                                    is Space.Available -> {
                                        val (destinationHandle) = matchVal15
                                        val (b, _) = sourceHandle1.read()
                                        while (true) {
                                            if (b > 127) {
                                                nonAscii = b
                                                handle1 = destinationHandle
                                                continue
                                            }
                                            destinationHandle.writeAscii(b)
                                            continue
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
        public fun new(): VariantDecoder = VariantDecoder.EucJp(EucJpDecoder(pending = EucJpPending.None))
    }
}

internal fun encodeKanji(bmp: UShort): Pair<UByte, UByte>? =
    if (0x4EDDu.toUShort() == bmp) {
        // Ideograph on the symbol row!
        Pair(0xA1, 0xB8)
    } else when (val matchVal2 = jis0208Level1KanjiEucJpEncode(bmp)) {
        null -> {
            when (val matchVal1 = jis0208Level2AndAdditionalKanjiEncode(bmp)) {
                null -> {
                    when (val matchVal = position(IBM_KANJI.asList(), bmp)) {
                        null -> {
                            null
                        }
                        else -> {
                            val pos = matchVal
                            val lead = (pos / 94) + 0xF9
                            val trail = (pos % 94) + 0xA1
                            Pair((lead.toUByte()).toInt(), (trail.toUByte()).toInt())
                        }
                    }
                }
                else -> {
                    val pos1 = matchVal1
                    val lead1 = (pos1 / 94) + 0xD0
                    val trail1 = (pos1 % 94) + 0xA1
                    Pair((lead1.toUByte()).toInt(), (trail1.toUByte()).toInt())
                }
            }
        }
        else -> {
            val lead2 = matchVal2.first
            val trail2 = matchVal2.second
            Pair(lead2.toInt(), trail2.toInt())
        }
    }

public open class EucJpEncoder {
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
                                            handle.writeTwo(0xA4, 0xA1u.toUByte() + bmpMinusHiragana.toUByte())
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
                                                handle.writeTwo(0xA5, 0xA1u.toUByte() + bmpMinusKatakana.toUByte())
                                            } else {
                                                val bmpMinusSpace = bmp.wrappingSub(0x3000u.toUShort())
                                                if (bmpMinusSpace < 3u.toUShort()) {
                                                    // fast-track common punctuation
                                                    handle.writeTwo(0xA1, 0xA1u.toUByte() + bmpMinusSpace.toUByte())
                                                } else if (bmp == 0xA5u.toUShort()) {
                                                    handle.writeOne(0x5Cu.toUByte())
                                                } else if (bmp == 0x203Eu.toUShort()) {
                                                    handle.writeOne(0x7Eu.toUByte())
                                                } else if (inInclusiveRange16(bmp, 0xFF61u.toUShort(), 0xFF9Fu.toUShort())) {
                                                    handle.writeTwo(0x8Eu.toUByte(), (bmp - (0xFF61u.toUShort() - 0xA1u.toUShort())).toUByte())
                                                } else if (bmp == 0x2212u.toUShort()) {
                                                    handle.writeTwo(0xA1u.toUByte(), 0xDDu.toUByte())
                                                } else when (val matchVal4 = jis0208RangeEncode(bmp)) {
                                                    null -> {
                                                        if (inInclusiveRange16(bmp, 0xFA0Eu.toUShort(), 0xFA2Du.toUShort()) || bmp == 0xF929u.toUShort() || bmp == 0xF9DCu.toUShort()) {
                                                            // Guaranteed to be found in IBM_KANJI
                                                            val pos = position(IBM_KANJI.asList(), bmp)!!
                                                            val lead1 = (pos / 94) + 0xF9
                                                            val trail1 = (pos % 94) + 0xA1
                                                            handle.writeTwo(lead1.toUByte(), trail1.toUByte())
                                                        } else when (val matchVal3 = ibmSymbolEncode(bmp)) {
                                                            null -> {
                                                                when (val matchVal2 = jis0208SymbolEncode(bmp)) {
                                                                    null -> {
                                                                        return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                                    }
                                                                    else -> {
                                                                        val pointer = matchVal2
                                                                        val lead2 = (pointer / 94) + 0xA1
                                                                        val trail2 = (pointer % 94) + 0xA1
                                                                        handle.writeTwo(lead2.toUByte(), trail2.toUByte())
                                                                    }
                                                                }
                                                            }
                                                            else -> {
                                                                val pointer1 = matchVal3
                                                                val lead3 = (pointer1 / 94) + 0xA1
                                                                val trail3 = (pointer1 % 94) + 0xA1
                                                                handle.writeTwo(lead3.toUByte(), trail3.toUByte())
                                                            }
                                                        }
                                                    }
                                                    else -> {
                                                        val pointer2 = matchVal4
                                                        val lead4 = (pointer2 / 94) + 0xA1
                                                        val trail4 = (pointer2 % 94) + 0xA1
                                                        handle.writeTwo(lead4.toUByte(), trail4.toUByte())
                                                    }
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
                                    run {
                                        val bmpMinusHiragana = bmp.wrappingSub(0x3041u.toUShort())
                                        if (bmpMinusHiragana < 0x53u.toUShort()) {
                                            handle.writeTwo(0xA4, 0xA1u.toUByte() + bmpMinusHiragana.toUByte())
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
                                                handle.writeTwo(0xA5, 0xA1u.toUByte() + bmpMinusKatakana.toUByte())
                                            } else {
                                                val bmpMinusSpace = bmp.wrappingSub(0x3000u.toUShort())
                                                if (bmpMinusSpace < 3u.toUShort()) {
                                                    handle.writeTwo(0xA1, 0xA1u.toUByte() + bmpMinusSpace.toUByte())
                                                } else if (bmp == 0xA5u.toUShort()) {
                                                    handle.writeOne(0x5Cu.toUByte())
                                                } else if (bmp == 0x203Eu.toUShort()) {
                                                    handle.writeOne(0x7Eu.toUByte())
                                                } else if (inInclusiveRange16(bmp, 0xFF61u.toUShort(), 0xFF9Fu.toUShort())) {
                                                    handle.writeTwo(0x8Eu.toUByte(), (bmp - (0xFF61u.toUShort() - 0xA1u.toUShort())).toUByte())
                                                } else if (bmp == 0x2212u.toUShort()) {
                                                    handle.writeTwo(0xA1u.toUByte(), 0xDDu.toUByte())
                                                } else when (val matchVal4 = jis0208RangeEncode(bmp)) {
                                                    null -> {
                                                        if (inInclusiveRange16(bmp, 0xFA0Eu.toUShort(), 0xFA2Du.toUShort()) || bmp == 0xF929u.toUShort() || bmp == 0xF9DCu.toUShort()) {
                                                            val pos = position(IBM_KANJI.asList(), bmp)!!
                                                            val lead1 = (pos / 94) + 0xF9
                                                            val trail1 = (pos % 94) + 0xA1
                                                            handle.writeTwo(lead1.toUByte(), trail1.toUByte())
                                                        } else when (val matchVal3 = ibmSymbolEncode(bmp)) {
                                                            null -> {
                                                                when (val matchVal2 = jis0208SymbolEncode(bmp)) {
                                                                    null -> {
                                                                        return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                                                    }
                                                                    else -> {
                                                                        val pointer = matchVal2
                                                                        val lead2 = (pointer / 94) + 0xA1
                                                                        val trail2 = (pointer % 94) + 0xA1
                                                                        handle.writeTwo(lead2.toUByte(), trail2.toUByte())
                                                                    }
                                                                }
                                                            }
                                                            else -> {
                                                                val pointer1 = matchVal3
                                                                val lead3 = (pointer1 / 94) + 0xA1
                                                                val trail3 = (pointer1 % 94) + 0xA1
                                                                handle.writeTwo(lead3.toUByte(), trail3.toUByte())
                                                            }
                                                        }
                                                    }
                                                    else -> {
                                                        val pointer2 = matchVal4
                                                        val lead4 = (pointer2 / 94) + 0xA1
                                                        val trail4 = (pointer2 % 94) + 0xA1
                                                        handle.writeTwo(lead4.toUByte(), trail4.toUByte())
                                                    }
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
        public fun new(encoding: Encoding): Encoder = Encoder.new(encoding, VariantEncoder.EucJp(EucJpEncoder()))
    }
}
