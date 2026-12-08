// port-lint: source iso_2022_jp.rs
package io.github.kotlinmania.encodingrs.iso2022jp

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.checkedAddOpt
import io.github.kotlinmania.encodingrs.checkedDiv
import io.github.kotlinmania.encodingrs.checkedMul
import io.github.kotlinmania.encodingrs.data.IBM_KANJI
import io.github.kotlinmania.encodingrs.data.ISO_2022_JP_HALF_WIDTH_TRAIL
import io.github.kotlinmania.encodingrs.data.JIS0208_LEVEL1_KANJI
import io.github.kotlinmania.encodingrs.data.JIS0208_LEVEL2_AND_ADDITIONAL_KANJI
import io.github.kotlinmania.encodingrs.data.ibmSymbolEncode
import io.github.kotlinmania.encodingrs.data.jis0208Level1KanjiIso2022JpEncode
import io.github.kotlinmania.encodingrs.data.jis0208Level1KanjiShiftJisEncode
import io.github.kotlinmania.encodingrs.data.jis0208Level2AndAdditionalKanjiEncode
import io.github.kotlinmania.encodingrs.data.jis0208RangeDecode
import io.github.kotlinmania.encodingrs.data.jis0208RangeEncode
import io.github.kotlinmania.encodingrs.data.jis0208SymbolDecode
import io.github.kotlinmania.encodingrs.data.jis0208SymbolEncode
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

public sealed class Iso2022JpDecoderState {
    public data object Ascii : Iso2022JpDecoderState()
    public data object Roman : Iso2022JpDecoderState()
    public data object Katakana : Iso2022JpDecoderState()
    public data object LeadByte : Iso2022JpDecoderState()
    public data object TrailByte : Iso2022JpDecoderState()
    public data object EscapeStart : Iso2022JpDecoderState()
    public data object Escape : Iso2022JpDecoderState()

    public fun rustEquals(other: Iso2022JpDecoderState): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        Ascii -> 0
        Roman -> 1
        Katakana -> 2
        LeadByte -> 3
        TrailByte -> 4
        EscapeStart -> 5
        Escape -> 6
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}

public open class Iso2022JpDecoder(
    public var decoderState: Iso2022JpDecoderState,
    public var outputState: Iso2022JpDecoderState,
    // only takes 1 of first 4 values
    public var lead: UByte,
    public var outputFlag: Boolean,
    public var pendingPrepended: Boolean,
) {
    public open fun inNeutralState(): Boolean = this.decoderState == Iso2022JpDecoderState.Ascii && this.outputState == Iso2022JpDecoderState.Ascii && this.lead == 0u.toUByte() && !this.outputFlag && !this.pendingPrepended

    public open fun extraToInputFromState(byteLength: Int): Int? =
        byteLength.checkedAdd((if (this.lead == 0u.toUByte() || this.pendingPrepended) {
            0
        } else {
            1
        } +
            when (this.decoderState) {
                Iso2022JpDecoderState.Escape, Iso2022JpDecoderState.EscapeStart -> 1
                else -> 0
            }).toInt())

    public open fun extraToOutputFromState(): Int =
        if (this.lead != 0u.toUByte() && this.pendingPrepended) {
            1 + (if (this.outputFlag) 1 else 0)
        } else {
            (if (this.outputFlag) 1 else 0)
        }

    public open fun maxUtf16BufferLength(byteLength: Int): Int? = checkedAdd(this.extraToOutputFromState(), this.extraToInputFromState(byteLength))

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? {
        // worst case: 1 to 3 (half-width katakana)
        return this.maxUtf8BufferLength(byteLength)
    }

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = checkedMul(3, checkedAdd(this.extraToOutputFromState(), this.extraToInputFromState(byteLength)))

    public open fun decodeToUtf8Raw(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf8Destination.new(dst)
        while (true) {
            if (this.pendingPrepended) {
                // lead was set in EscapeStart and "prepended"
                // in Escape.
                check(this.lead == 0x24u.toUByte() || this.lead == 0x28u.toUByte())
                when (val matchVal = dest.checkSpaceBmp()) {
                    is Space.Full -> {
                        return Triple(DecoderResult.OutputFull, 0, 0)
                    }
                    is Space.Available -> {
                        val (destinationHandle) = matchVal
                        this.pendingPrepended = false
                        this.outputFlag = false
                        when (this.decoderState) {
                            Iso2022JpDecoderState.Ascii, Iso2022JpDecoderState.Roman -> {
                                destinationHandle.writeAscii(this.lead)
                                this.lead = 0x0u.toUByte()
                            }
                            Iso2022JpDecoderState.Katakana -> {
                                destinationHandle.writeUpperBmp(((this.lead.toUShort() - 0x21u.toUShort()).toUShort() + 0xFF61u.toUShort()).toUShort())
                                this.lead = 0x0u.toUByte()
                            }
                            Iso2022JpDecoderState.LeadByte -> {
                                this.decoderState = Iso2022JpDecoderState.TrailByte
                            }
                            else -> error("unreachable")
                        }
                    }
                }
            }
            while (true) {
                when (val matchVal1 = source.checkAvailable()) {
                    is Space.Full -> {
                        val (srcConsumed) = matchVal1
                        if (last) {
                            when (this.decoderState) {
                                Iso2022JpDecoderState.TrailByte, Iso2022JpDecoderState.EscapeStart -> {
                                    this.decoderState = this.outputState
                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                                }
                                Iso2022JpDecoderState.Escape -> {
                                    this.pendingPrepended = true
                                    this.decoderState = this.outputState
                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 1u.toUByte()), srcConsumed, dest.written())
                                }
                                else -> {}
                            }
                        }
                        return Triple(DecoderResult.InputEmpty, srcConsumed, dest.written())
                    }
                    is Space.Available -> {
                        val (sourceHandle) = matchVal1
                        when (val matchVal2 = dest.checkSpaceBmp()) {
                            is Space.Full -> {
                                val (dstWritten) = matchVal2
                                return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                            }
                            is Space.Available -> {
                                val (destinationHandle1) = matchVal2
                                val (b, unreadHandle) = sourceHandle.read()
                                when (this.decoderState) {
                                    Iso2022JpDecoderState.Ascii -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            continue
                                        }
                                        this.outputFlag = false
                                        if (b > 0x7Fu.toUByte() || b == 0x0Eu.toUByte() || b == 0x0Fu.toUByte()) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                        }
                                        destinationHandle1.writeAscii(b)
                                        continue
                                    }
                                    Iso2022JpDecoderState.Roman -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            continue
                                        }
                                        this.outputFlag = false
                                        if (b == 0x5Cu.toUByte()) {
                                            destinationHandle1.writeMidBmp(0x00A5u.toUShort())
                                            continue
                                        }
                                        if (b == 0x7Eu.toUByte()) {
                                            destinationHandle1.writeUpperBmp(0x203Eu.toUShort())
                                            continue
                                        }
                                        if (b > 0x7Fu.toUByte() || b == 0x0Eu.toUByte() || b == 0x0Fu.toUByte()) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                        }
                                        destinationHandle1.writeAscii(b)
                                        continue
                                    }
                                    Iso2022JpDecoderState.Katakana -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            continue
                                        }
                                        this.outputFlag = false
                                        if (b >= 0x21u.toUByte() && b <= 0x5Fu.toUByte()) {
                                            destinationHandle1.writeUpperBmp(((UShort.from(b) - 0x21u.toUShort()).toUShort() + 0xFF61u.toUShort()).toUShort())
                                            continue
                                        }
                                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    Iso2022JpDecoderState.LeadByte -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            continue
                                        }
                                        this.outputFlag = false
                                        if (b >= 0x21u.toUByte() && b <= 0x7Eu.toUByte()) {
                                            this.lead = b
                                            this.decoderState = Iso2022JpDecoderState.TrailByte
                                            continue
                                        }
                                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    Iso2022JpDecoderState.TrailByte -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            // The byte in error is the previous
                                            // lead byte.
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 1u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                        }
                                        this.decoderState = Iso2022JpDecoderState.LeadByte
                                        val jis0208LeadMinusOffset = this.lead - 0x21u.toUByte()
                                        val byte = b
                                        val handle = destinationHandle1
                                        // The code below uses else after continue in
                                        // order to retain the structure seen in EUC-JP.
                                        val trailMinusOffset = byte.wrappingSub(0x21)
                                        // Fast-track Hiragana (60% according to Lunde)
                                        // and Katakana (10% acconding to Lunde).
                                        if (jis0208LeadMinusOffset == 0x03u.toUByte() && trailMinusOffset < 0x53) {
                                            // Hiragana
                                            handle.writeUpperBmp(0x3041u.toUShort() + UShort.from(trailMinusOffset))
                                            continue
                                        } else if (jis0208LeadMinusOffset == 0x04u.toUByte() && trailMinusOffset < 0x56) {
                                            // Katakana
                                            handle.writeUpperBmp(0x30A1u.toUShort() + UShort.from(trailMinusOffset))
                                            continue
                                        } else if (trailMinusOffset > (0xFE - 0xA1)) {
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), handle.written())
                                        } else {
                                            val pointer = mul94(jis0208LeadMinusOffset) + trailMinusOffset.toInt()
                                            val level1Pointer = pointer.wrappingSub(1410)
                                            if (level1Pointer < JIS0208_LEVEL1_KANJI.size) {
                                                handle.writeUpperBmp(JIS0208_LEVEL1_KANJI[level1Pointer])
                                                continue
                                            } else {
                                                val level2Pointer = pointer.wrappingSub(4418)
                                                if (level2Pointer < JIS0208_LEVEL2_AND_ADDITIONAL_KANJI.size) {
                                                    handle.writeUpperBmp(JIS0208_LEVEL2_AND_ADDITIONAL_KANJI[level2Pointer])
                                                    continue
                                                } else {
                                                    val ibmPointer = pointer.wrappingSub(8272)
                                                    if (ibmPointer < IBM_KANJI.size) {
                                                        handle.writeUpperBmp(IBM_KANJI[ibmPointer])
                                                        continue
                                                    } else when (val matchVal4 = jis0208SymbolDecode(pointer)) {
                                                        null -> {
                                                            when (val matchVal3 = jis0208RangeDecode(pointer)) {
                                                                null -> {
                                                                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), handle.written())
                                                                }
                                                                else -> {
                                                                    val bmp = matchVal3
                                                                    handle.writeBmpExclAscii(bmp)
                                                                    continue
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            val bmp1 = matchVal4
                                                            handle.writeBmpExclAscii(bmp1)
                                                            continue
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Iso2022JpDecoderState.EscapeStart -> {
                                        if (b == 0x24u.toUByte() || b == 0x28u.toUByte()) {
                                            this.lead = b
                                            this.decoderState = Iso2022JpDecoderState.Escape
                                            continue
                                        }
                                        this.outputFlag = false
                                        this.decoderState = this.outputState
                                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.unread(), destinationHandle1.written())
                                    }
                                    Iso2022JpDecoderState.Escape -> {
                                        var state: Iso2022JpDecoderState? = null
                                        if (this.lead == 0x28u.toUByte() && b == 0x42u.toUByte()) {
                                            state = Iso2022JpDecoderState.Ascii
                                        } else if (this.lead == 0x28u.toUByte() && b == 0x4Au.toUByte()) {
                                            state = Iso2022JpDecoderState.Roman
                                        } else if (this.lead == 0x28u.toUByte() && b == 0x49u.toUByte()) {
                                            state = Iso2022JpDecoderState.Katakana
                                        } else if (this.lead == 0x24u.toUByte() && (b == 0x40u.toUByte() || b == 0x42u.toUByte())) {
                                            state = Iso2022JpDecoderState.LeadByte
                                        }
                                        when (state) {
                                            null -> {
                                                // self.lead is still the previous
                                                // byte. It will be processed in
                                                // the preabmle upon next call.
                                                this.pendingPrepended = true
                                                this.outputFlag = false
                                                this.decoderState = this.outputState
                                                // The byte in error is not the
                                                // current or the previous byte but
                                                // the one before those (lone 0x1B).
                                                return Triple(DecoderResult.Malformed(1u.toUByte(), 1u.toUByte()), unreadHandle.unread(), destinationHandle1.written())
                                            }
                                            else -> {
                                                val s = state
                                                this.lead = 0x0u.toUByte()
                                                this.decoderState = s
                                                this.outputState = s
                                                val flag = this.outputFlag
                                                this.outputFlag = true
                                                if (flag) {
                                                    // We had an escape sequence
                                                    // immediately following another
                                                    // escape sequence. Therefore,
                                                    // the first one of these was
                                                    // useless.
                                                    return Triple(DecoderResult.Malformed(3u.toUByte(), 3u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                                }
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
    }

    public open fun decodeToUtf16Raw(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf16Destination.new(dst)
        while (true) {
            if (this.pendingPrepended) {
                check(this.lead == 0x24u.toUByte() || this.lead == 0x28u.toUByte())
                when (val matchVal = dest.checkSpaceBmp()) {
                    is Space.Full -> {
                        return Triple(DecoderResult.OutputFull, 0, 0)
                    }
                    is Space.Available -> {
                        val (destinationHandle) = matchVal
                        this.pendingPrepended = false
                        this.outputFlag = false
                        when (this.decoderState) {
                            Iso2022JpDecoderState.Ascii, Iso2022JpDecoderState.Roman -> {
                                destinationHandle.writeAscii(this.lead)
                                this.lead = 0x0u.toUByte()
                            }
                            Iso2022JpDecoderState.Katakana -> {
                                destinationHandle.writeUpperBmp(((this.lead.toUShort() - 0x21u.toUShort()).toUShort() + 0xFF61u.toUShort()).toUShort())
                                this.lead = 0x0u.toUByte()
                            }
                            Iso2022JpDecoderState.LeadByte -> {
                                this.decoderState = Iso2022JpDecoderState.TrailByte
                            }
                            else -> error("unreachable")
                        }
                    }
                }
            }
            while (true) {
                when (val matchVal1 = source.checkAvailable()) {
                    is Space.Full -> {
                        val (srcConsumed) = matchVal1
                        if (last) {
                            when (this.decoderState) {
                                Iso2022JpDecoderState.TrailByte, Iso2022JpDecoderState.EscapeStart -> {
                                    this.decoderState = this.outputState
                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                                }
                                Iso2022JpDecoderState.Escape -> {
                                    this.pendingPrepended = true
                                    this.decoderState = this.outputState
                                    return Triple(DecoderResult.Malformed(1u.toUByte(), 1u.toUByte()), srcConsumed, dest.written())
                                }
                                else -> {}
                            }
                        }
                        return Triple(DecoderResult.InputEmpty, srcConsumed, dest.written())
                    }
                    is Space.Available -> {
                        val (sourceHandle) = matchVal1
                        when (val matchVal2 = dest.checkSpaceBmp()) {
                            is Space.Full -> {
                                val (dstWritten) = matchVal2
                                return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                            }
                            is Space.Available -> {
                                val (destinationHandle1) = matchVal2
                                val (b, unreadHandle) = sourceHandle.read()
                                when (this.decoderState) {
                                    Iso2022JpDecoderState.Ascii -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            continue
                                        }
                                        this.outputFlag = false
                                        if (b > 0x7Fu.toUByte() || b == 0x0Eu.toUByte() || b == 0x0Fu.toUByte()) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                        }
                                        destinationHandle1.writeAscii(b)
                                        continue
                                    }
                                    Iso2022JpDecoderState.Roman -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            continue
                                        }
                                        this.outputFlag = false
                                        if (b == 0x5Cu.toUByte()) {
                                            destinationHandle1.writeMidBmp(0x00A5u.toUShort())
                                            continue
                                        }
                                        if (b == 0x7Eu.toUByte()) {
                                            destinationHandle1.writeUpperBmp(0x203Eu.toUShort())
                                            continue
                                        }
                                        if (b > 0x7Fu.toUByte() || b == 0x0Eu.toUByte() || b == 0x0Fu.toUByte()) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                        }
                                        destinationHandle1.writeAscii(b)
                                        continue
                                    }
                                    Iso2022JpDecoderState.Katakana -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            continue
                                        }
                                        this.outputFlag = false
                                        if (b >= 0x21u.toUByte() && b <= 0x5Fu.toUByte()) {
                                            destinationHandle1.writeUpperBmp(((UShort.from(b) - 0x21u.toUShort()).toUShort() + 0xFF61u.toUShort()).toUShort())
                                            continue
                                        }
                                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    Iso2022JpDecoderState.LeadByte -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            continue
                                        }
                                        this.outputFlag = false
                                        if (b >= 0x21u.toUByte() && b <= 0x7Eu.toUByte()) {
                                            this.lead = b
                                            this.decoderState = Iso2022JpDecoderState.TrailByte
                                            continue
                                        }
                                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    Iso2022JpDecoderState.TrailByte -> {
                                        if (b == 0x1Bu.toUByte()) {
                                            this.decoderState = Iso2022JpDecoderState.EscapeStart
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 1u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                        }
                                        this.decoderState = Iso2022JpDecoderState.LeadByte
                                        val jis0208LeadMinusOffset = this.lead - 0x21u.toUByte()
                                        val byte = b
                                        val handle = destinationHandle1
                                        val trailMinusOffset = byte.wrappingSub(0x21)
                                        if (jis0208LeadMinusOffset == 0x03u.toUByte() && trailMinusOffset < 0x53) {
                                            handle.writeUpperBmp(0x3041u.toUShort() + UShort.from(trailMinusOffset))
                                            continue
                                        } else if (jis0208LeadMinusOffset == 0x04u.toUByte() && trailMinusOffset < 0x56) {
                                            handle.writeUpperBmp(0x30A1u.toUShort() + UShort.from(trailMinusOffset))
                                            continue
                                        } else if (trailMinusOffset > (0xFE - 0xA1)) {
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), handle.written())
                                        } else {
                                            val pointer = mul94(jis0208LeadMinusOffset) + trailMinusOffset.toInt()
                                            val level1Pointer = pointer.wrappingSub(1410)
                                            if (level1Pointer < JIS0208_LEVEL1_KANJI.size) {
                                                handle.writeUpperBmp(JIS0208_LEVEL1_KANJI[level1Pointer])
                                                continue
                                            } else {
                                                val level2Pointer = pointer.wrappingSub(4418)
                                                if (level2Pointer < JIS0208_LEVEL2_AND_ADDITIONAL_KANJI.size) {
                                                    handle.writeUpperBmp(JIS0208_LEVEL2_AND_ADDITIONAL_KANJI[level2Pointer])
                                                    continue
                                                } else {
                                                    val ibmPointer = pointer.wrappingSub(8272)
                                                    if (ibmPointer < IBM_KANJI.size) {
                                                        handle.writeUpperBmp(IBM_KANJI[ibmPointer])
                                                        continue
                                                    } else when (val matchVal4 = jis0208SymbolDecode(pointer)) {
                                                        null -> {
                                                            when (val matchVal3 = jis0208RangeDecode(pointer)) {
                                                                null -> {
                                                                    return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), handle.written())
                                                                }
                                                                else -> {
                                                                    val bmp = matchVal3
                                                                    handle.writeBmpExclAscii(bmp)
                                                                    continue
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            val bmp1 = matchVal4
                                                            handle.writeBmpExclAscii(bmp1)
                                                            continue
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Iso2022JpDecoderState.EscapeStart -> {
                                        if (b == 0x24u.toUByte() || b == 0x28u.toUByte()) {
                                            this.lead = b
                                            this.decoderState = Iso2022JpDecoderState.Escape
                                            continue
                                        }
                                        this.outputFlag = false
                                        this.decoderState = this.outputState
                                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.unread(), destinationHandle1.written())
                                    }
                                    Iso2022JpDecoderState.Escape -> {
                                        var state: Iso2022JpDecoderState? = null
                                        if (this.lead == 0x28u.toUByte() && b == 0x42u.toUByte()) {
                                            state = Iso2022JpDecoderState.Ascii
                                        } else if (this.lead == 0x28u.toUByte() && b == 0x4Au.toUByte()) {
                                            state = Iso2022JpDecoderState.Roman
                                        } else if (this.lead == 0x28u.toUByte() && b == 0x49u.toUByte()) {
                                            state = Iso2022JpDecoderState.Katakana
                                        } else if (this.lead == 0x24u.toUByte() && (b == 0x40u.toUByte() || b == 0x42u.toUByte())) {
                                            state = Iso2022JpDecoderState.LeadByte
                                        }
                                        when (state) {
                                            null -> {
                                                this.pendingPrepended = true
                                                this.outputFlag = false
                                                this.decoderState = this.outputState
                                                return Triple(DecoderResult.Malformed(1u.toUByte(), 1u.toUByte()), unreadHandle.unread(), destinationHandle1.written())
                                            }
                                            else -> {
                                                val s = state
                                                this.lead = 0x0u.toUByte()
                                                this.decoderState = s
                                                this.outputState = s
                                                val flag = this.outputFlag
                                                this.outputFlag = true
                                                if (flag) {
                                                    return Triple(DecoderResult.Malformed(3u.toUByte(), 3u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                                }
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
    }

    public companion object {
        public fun new(): VariantDecoder = VariantDecoder.Iso2022Jp(Iso2022JpDecoder(decoderState = Iso2022JpDecoderState.Ascii, outputState = Iso2022JpDecoderState.Ascii, lead = 0u.toUByte(), outputFlag = false, pendingPrepended = false))
    }
}

internal fun isKanjiMapped(bmp: UShort): Boolean =
    if (0x4EDDu.toUShort() == bmp) {
        true
    } else when (val matchVal2 = jis0208Level1KanjiShiftJisEncode(bmp)) {
        null -> {
            when (val matchVal1 = jis0208Level2AndAdditionalKanjiEncode(bmp)) {
                null -> {
                    when (val matchVal = position(IBM_KANJI.asList(), bmp)) {
                        null -> {
                            false
                        }
                        else -> {
                            true
                        }
                    }
                }
                else -> {
                    true
                }
            }
        }
        else -> {
            // Use the shiftJis variant, because we don't care about the
            // byte values here.
            true
        }
    }

internal fun isMappedForTwoByteEncode(bmp: UShort): Boolean {
    // The code below uses else after return to
    // keep the same structure as in EUC-JP.
    // Lunde says 60% Hiragana, 30% Kanji, 10% Katakana
    val bmpMinusHiragana = bmp.wrappingSub(0x3041u.toUShort())
    return if (bmpMinusHiragana < 0x53u.toUShort()) {
        true
    } else if (inInclusiveRange16(bmp, 0x4E00u.toUShort(), 0x9FA0u.toUShort())) {
        isKanjiMapped(bmp)
    } else {
        val bmpMinusKatakana = bmp.wrappingSub(0x30A1u.toUShort())
        if (bmpMinusKatakana < 0x56u.toUShort()) {
            true
        } else {
            val bmpMinusSpace = bmp.wrappingSub(0x3000u.toUShort())
            if (bmpMinusSpace < 3u.toUShort()) {
                // fast-track common punctuation
                true
            } else if (inInclusiveRange16(bmp, 0xFF61u.toUShort(), 0xFF9Fu.toUShort())) {
                true
            } else if (bmp == 0x2212u.toUShort()) {
                true
            } else when (val matchVal2 = jis0208RangeEncode(bmp)) {
                null -> {
                    if (inInclusiveRange16(bmp, 0xFA0Eu.toUShort(), 0xFA2Du.toUShort()) || bmp == 0xF929u.toUShort() || bmp == 0xF9DCu.toUShort()) {
                        true
                    } else when (val matchVal1 = ibmSymbolEncode(bmp)) {
                        null -> {
                            when (val matchVal = jis0208SymbolEncode(bmp)) {
                                null -> {
                                    false
                                }
                                else -> {
                                    true
                                }
                            }
                        }
                        else -> {
                            true
                        }
                    }
                }
                else -> {
                    true
                }
            }
        }
    }
}

internal fun encodeKanji(bmp: UShort): Pair<UByte, UByte>? =
    if (0x4EDDu.toUShort() == bmp) {
        // Ideograph on the symbol row!
        Pair(0x21, 0xB8 - 0x80)
    } else when (val matchVal2 = jis0208Level1KanjiIso2022JpEncode(bmp)) {
        null -> {
            when (val matchVal1 = jis0208Level2AndAdditionalKanjiEncode(bmp)) {
                null -> {
                    when (val matchVal = position(IBM_KANJI.asList(), bmp)) {
                        null -> {
                            null
                        }
                        else -> {
                            val pos = matchVal
                            val lead = (pos / 94) + (0xF9 - 0x80)
                            val trail = (pos % 94) + 0x21
                            Pair((lead.toUByte()).toInt(), trail.toUByte())
                        }
                    }
                }
                else -> {
                    val pos1 = matchVal1
                    val lead1 = (pos1 / 94) + (0xD0 - 0x80)
                    val trail1 = (pos1 % 94) + 0x21
                    Pair((lead1.toUByte()).toInt(), trail1.toUByte())
                }
            }
        }
        else -> {
            val lead2 = matchVal2.first
            val trail2 = matchVal2.second
            Pair(lead2.toInt(), trail2)
        }
    }

public sealed class Iso2022JpEncoderState {
    public data object Ascii : Iso2022JpEncoderState()
    public data object Roman : Iso2022JpEncoderState()
    public data object Jis0208 : Iso2022JpEncoderState()

    private fun kmDiscriminant(): Int =
        when (this) {
        Ascii -> 0
        Roman -> 1
        Jis0208 -> 2
        }

    public fun toByte(): Byte = kmDiscriminant().toByte()

    public fun toUByte(): UByte = kmDiscriminant().toUByte()

    public fun toShort(): Short = kmDiscriminant().toShort()

    public fun toUShort(): UShort = kmDiscriminant().toUShort()

    public fun toInt(): Int = kmDiscriminant()

    public fun toUInt(): UInt = kmDiscriminant().toUInt()

    public fun toLong(): Long = kmDiscriminant().toLong()

    public fun toULong(): ULong = kmDiscriminant().toULong()
}

public open class Iso2022JpEncoder(
    public var state: Iso2022JpEncoderState,
) {
    public open fun hasPendingState(): Boolean =
        when (this.state) {
            Iso2022JpEncoderState.Ascii -> false
            else -> true
        }

    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? {
        // Worst case: every other character is ASCII/Roman and every other
        // JIS0208.
        // Two UTF-16 input units:
        // Transition to Roman: 3
        // Roman/ASCII: 1
        // Transition to JIS0208: 3
        // JIS0208: 2
        // End transition: 3
        return checkedAddOpt(checkedAdd(3, u16Length.checkedMul(4)), checkedDiv(u16Length.checkedAdd(1), 2))
    }

    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? {
        // Worst case: every other character is ASCII/Roman and every other
        // JIS0208.
        // Three UTF-8 input units: 1 ASCII, 2 JIS0208
        // Transition to ASCII: 3
        // Roman/ASCII: 1
        // Transition to JIS0208: 3
        // JIS0208: 2
        // End transition: 3
        return checkedAdd(3, byteLength.checkedMul(3))
    }

    public open fun encodeFromUtf8Raw(src: String, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val source = Utf8Source.new(src)
        val dest = ByteDestination.new(dst)
        while (true) {
            when (val matchVal = source.checkAvailable()) {
                is Space.Full -> {
                    val (srcConsumed) = matchVal
                    if (last) {
                        when (this.state) {
                            Iso2022JpEncoderState.Ascii -> {}
                            else -> when (val matchVal1 = dest.checkSpaceThree()) {
                                is Space.Full -> {
                                    val (dstWritten) = matchVal1
                                    return Triple(EncoderResult.OutputFull, srcConsumed, dstWritten)
                                }
                                is Space.Available -> {
                                    val (destinationHandle) = matchVal1
                                    this.state = Iso2022JpEncoderState.Ascii
                                    destinationHandle.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte())
                                }
                            }
                        }
                    }
                    return Triple(EncoderResult.InputEmpty, srcConsumed, dest.written())
                }
                is Space.Available -> {
                    val (sourceHandle) = matchVal
                    when (val matchVal2 = dest.checkSpaceThree()) {
                        is Space.Full -> {
                            val (dstWritten1) = matchVal2
                            return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten1)
                        }
                        is Space.Available -> {
                            val (destinationHandle1) = matchVal2
                            val (c, unreadHandle) = sourceHandle.read()
                            when (this.state) {
                                Iso2022JpEncoderState.Ascii -> {
                                    if (c == '\u000e' || c == '\u000f' || c == '\u001b') {
                                        return Triple(EncoderResult.Unmappable('\ufffd'), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    if (c <= '\u007f') {
                                        destinationHandle1.writeOne(c.toUByte())
                                        continue
                                    }
                                    if (c == '\u00a5' || c == '\u203e') {
                                        this.state = Iso2022JpEncoderState.Roman
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x4Au.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    if (c > '\uffff') {
                                        return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    // Yes, if c is in index, we'll search
                                    // again in the Jis0208 state, but this
                                    // encoder is not worth optimizing.
                                    if (isMappedForTwoByteEncode(c.toUShort())) {
                                        this.state = Iso2022JpEncoderState.Jis0208
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x24u.toUByte(), 0x42u.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.written())
                                }
                                Iso2022JpEncoderState.Roman -> {
                                    if (c == '\u000e' || c == '\u000f' || c == '\u001b') {
                                        return Triple(EncoderResult.Unmappable('\ufffd'), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    if (c == '\\' || c == '~') {
                                        this.state = Iso2022JpEncoderState.Ascii
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    if (c <= '\u007f') {
                                        destinationHandle1.writeOne(c.toUByte())
                                        continue
                                    }
                                    if (c == '\u00a5') {
                                        destinationHandle1.writeOne(0x5Cu.toUByte())
                                        continue
                                    }
                                    if (c == '\u203e') {
                                        destinationHandle1.writeOne(0x7Eu.toUByte())
                                        continue
                                    }
                                    if (c > '\uffff') {
                                        return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    // Yes, if c is in index, we'll search
                                    // again in the Jis0208 state, but this
                                    // encoder is not worth optimizing.
                                    if (isMappedForTwoByteEncode(c.toUShort())) {
                                        this.state = Iso2022JpEncoderState.Jis0208
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x24u.toUByte(), 0x42u.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.written())
                                }
                                Iso2022JpEncoderState.Jis0208 -> {
                                    if (c <= '\u007f') {
                                        this.state = Iso2022JpEncoderState.Ascii
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    if (c == '\u00a5' || c == '\u203e') {
                                        this.state = Iso2022JpEncoderState.Roman
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x4Au.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    if (c > '\uffff') {
                                        // Transition to ASCII here in order
                                        // not to make it the responsibility
                                        // of the caller.
                                        this.state = Iso2022JpEncoderState.Ascii
                                        return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.writeThreeReturnWritten(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte()))
                                    }
                                    val bmp = c.toUShort()
                                    val handle = destinationHandle1
                                    // The code below uses else after continue to
                                    // keep the same structure as in EUC-JP.
                                    // Lunde says 60% Hiragana, 30% Kanji, 10% Katakana
                                    val bmpMinusHiragana = bmp.wrappingSub(0x3041u.toUShort())
                                    if (bmpMinusHiragana < 0x53u.toUShort()) {
                                        handle.writeTwo(0x24, 0x21u.toUByte() + bmpMinusHiragana.toUByte())
                                        continue
                                    } else if (inInclusiveRange16(bmp, 0x4E00u.toUShort(), 0x9FA0u.toUShort())) {
                                        when (val matchVal3 = encodeKanji(bmp)) {
                                            null -> {
                                                this.state = Iso2022JpEncoderState.Ascii
                                                return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), handle.writeThreeReturnWritten(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte()))
                                            }
                                            else -> {
                                                val lead = matchVal3.first
                                                val trail = matchVal3.second
                                                handle.writeTwo(lead, trail)
                                                continue
                                            }
                                        }
                                    } else {
                                        val bmpMinusKatakana = bmp.wrappingSub(0x30A1u.toUShort())
                                        if (bmpMinusKatakana < 0x56u.toUShort()) {
                                            handle.writeTwo(0x25, 0x21u.toUByte() + bmpMinusKatakana.toUByte())
                                            continue
                                        } else {
                                            val bmpMinusSpace = bmp.wrappingSub(0x3000u.toUShort())
                                            if (bmpMinusSpace < 3u.toUShort()) {
                                                // fast-track common punctuation
                                                handle.writeTwo(0x21, 0x21u.toUByte() + bmpMinusSpace.toUByte())
                                                continue
                                            }
                                            val bmpMinusHalfWidth = bmp.wrappingSub(0xFF61u.toUShort())
                                            if (bmpMinusHalfWidth <= (0xFF9Fu.toUShort() - 0xFF61u.toUShort())) {
                                                // We have half-width katakana. The lead is either
                                                // row 1 or 5 of JIS X 0208, so the lookup table
                                                // only stores the trail.
                                                val lead1 =
                                                    if (bmp != 0xFF70u.toUShort() && inInclusiveRange16(bmp, 0xFF66u.toUShort(), 0xFF9Du.toUShort())) {
                                                        0x25u.toUByte()
                                                    } else {
                                                        0x21u.toUByte()
                                                    }
                                                val trail1 = ISO_2022_JP_HALF_WIDTH_TRAIL[bmpMinusHalfWidth.toInt()]
                                                handle.writeTwo(lead1, trail1)
                                                continue
                                            } else if (bmp == 0x2212u.toUShort()) {
                                                handle.writeTwo(0x21, 0x5D)
                                                continue
                                            } else when (val matchVal6 = jis0208RangeEncode(bmp)) {
                                                null -> {
                                                    if (inInclusiveRange16(bmp, 0xFA0Eu.toUShort(), 0xFA2Du.toUShort()) || bmp == 0xF929u.toUShort() || bmp == 0xF9DCu.toUShort()) {
                                                        // Guaranteed to be found in IBM_KANJI
                                                        val pos = position(IBM_KANJI.asList(), bmp)!!
                                                        val lead2 = (pos / 94) + (0xF9 - 0x80)
                                                        val trail2 = (pos % 94) + 0x21
                                                        handle.writeTwo(lead2.toUByte(), trail2.toUByte())
                                                        continue
                                                    } else when (val matchVal5 = ibmSymbolEncode(bmp)) {
                                                        null -> {
                                                            when (val matchVal4 = jis0208SymbolEncode(bmp)) {
                                                                null -> {
                                                                    this.state = Iso2022JpEncoderState.Ascii
                                                                    return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), handle.writeThreeReturnWritten(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte()))
                                                                }
                                                                else -> {
                                                                    val pointer = matchVal4
                                                                    val lead3 = (pointer / 94) + 0x21
                                                                    val trail3 = (pointer % 94) + 0x21
                                                                    handle.writeTwo(lead3.toUByte(), trail3.toUByte())
                                                                    continue
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            val pointer1 = matchVal5
                                                            val lead4 = (pointer1 / 94) + 0x21
                                                            val trail4 = (pointer1 % 94) + 0x21
                                                            handle.writeTwo(lead4.toUByte(), trail4.toUByte())
                                                            continue
                                                        }
                                                    }
                                                }
                                                else -> {
                                                    val pointer2 = matchVal6
                                                    val lead5 = (pointer2 / 94) + 0x21
                                                    val trail5 = (pointer2 % 94) + 0x21
                                                    handle.writeTwo(lead5.toUByte(), trail5.toUByte())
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
        }
    }

    public open fun encodeFromUtf16Raw(src: List<UShort>, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val source = Utf16Source.new(src)
        val dest = ByteDestination.new(dst)
        while (true) {
            when (val matchVal = source.checkAvailable()) {
                is Space.Full -> {
                    val (srcConsumed) = matchVal
                    if (last) {
                        when (this.state) {
                            Iso2022JpEncoderState.Ascii -> {}
                            else -> when (val matchVal1 = dest.checkSpaceThree()) {
                                is Space.Full -> {
                                    val (dstWritten) = matchVal1
                                    return Triple(EncoderResult.OutputFull, srcConsumed, dstWritten)
                                }
                                is Space.Available -> {
                                    val (destinationHandle) = matchVal1
                                    this.state = Iso2022JpEncoderState.Ascii
                                    destinationHandle.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte())
                                }
                            }
                        }
                    }
                    return Triple(EncoderResult.InputEmpty, srcConsumed, dest.written())
                }
                is Space.Available -> {
                    val (sourceHandle) = matchVal
                    when (val matchVal2 = dest.checkSpaceThree()) {
                        is Space.Full -> {
                            val (dstWritten1) = matchVal2
                            return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten1)
                        }
                        is Space.Available -> {
                            val (destinationHandle1) = matchVal2
                            val (c, unreadHandle) = sourceHandle.read()
                            when (this.state) {
                                Iso2022JpEncoderState.Ascii -> {
                                    if (c == '\u000e' || c == '\u000f' || c == '\u001b') {
                                        return Triple(EncoderResult.Unmappable('\ufffd'), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    if (c <= '\u007f') {
                                        destinationHandle1.writeOne(c.toUByte())
                                        continue
                                    }
                                    if (c == '\u00a5' || c == '\u203e') {
                                        this.state = Iso2022JpEncoderState.Roman
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x4Au.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    if (c > '\uffff') {
                                        return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    if (isMappedForTwoByteEncode(c.toUShort())) {
                                        this.state = Iso2022JpEncoderState.Jis0208
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x24u.toUByte(), 0x42u.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.written())
                                }
                                Iso2022JpEncoderState.Roman -> {
                                    if (c == '\u000e' || c == '\u000f' || c == '\u001b') {
                                        return Triple(EncoderResult.Unmappable('\ufffd'), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    if (c == '\\' || c == '~') {
                                        this.state = Iso2022JpEncoderState.Ascii
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    if (c <= '\u007f') {
                                        destinationHandle1.writeOne(c.toUByte())
                                        continue
                                    }
                                    if (c == '\u00a5') {
                                        destinationHandle1.writeOne(0x5Cu.toUByte())
                                        continue
                                    }
                                    if (c == '\u203e') {
                                        destinationHandle1.writeOne(0x7Eu.toUByte())
                                        continue
                                    }
                                    if (c > '\uffff') {
                                        return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.written())
                                    }
                                    if (isMappedForTwoByteEncode(c.toUShort())) {
                                        this.state = Iso2022JpEncoderState.Jis0208
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x24u.toUByte(), 0x42u.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.written())
                                }
                                Iso2022JpEncoderState.Jis0208 -> {
                                    if (c <= '\u007f') {
                                        this.state = Iso2022JpEncoderState.Ascii
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    if (c == '\u00a5' || c == '\u203e') {
                                        this.state = Iso2022JpEncoderState.Roman
                                        destinationHandle1.writeThree(0x1Bu.toUByte(), 0x28u.toUByte(), 0x4Au.toUByte())
                                        unreadHandle.unread()
                                        continue
                                    }
                                    if (c > '\uffff') {
                                        this.state = Iso2022JpEncoderState.Ascii
                                        return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle1.writeThreeReturnWritten(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte()))
                                    }
                                    val bmp = c.toUShort()
                                    val handle = destinationHandle1
                                    val bmpMinusHiragana = bmp.wrappingSub(0x3041u.toUShort())
                                    if (bmpMinusHiragana < 0x53u.toUShort()) {
                                        handle.writeTwo(0x24, 0x21u.toUByte() + bmpMinusHiragana.toUByte())
                                        continue
                                    } else if (inInclusiveRange16(bmp, 0x4E00u.toUShort(), 0x9FA0u.toUShort())) {
                                        when (val matchVal3 = encodeKanji(bmp)) {
                                            null -> {
                                                this.state = Iso2022JpEncoderState.Ascii
                                                return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), handle.writeThreeReturnWritten(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte()))
                                            }
                                            else -> {
                                                val lead = matchVal3.first
                                                val trail = matchVal3.second
                                                handle.writeTwo(lead, trail)
                                                continue
                                            }
                                        }
                                    } else {
                                        val bmpMinusKatakana = bmp.wrappingSub(0x30A1u.toUShort())
                                        if (bmpMinusKatakana < 0x56u.toUShort()) {
                                            handle.writeTwo(0x25, 0x21u.toUByte() + bmpMinusKatakana.toUByte())
                                            continue
                                        } else {
                                            val bmpMinusSpace = bmp.wrappingSub(0x3000u.toUShort())
                                            if (bmpMinusSpace < 3u.toUShort()) {
                                                handle.writeTwo(0x21, 0x21u.toUByte() + bmpMinusSpace.toUByte())
                                                continue
                                            }
                                            val bmpMinusHalfWidth = bmp.wrappingSub(0xFF61u.toUShort())
                                            if (bmpMinusHalfWidth <= (0xFF9Fu.toUShort() - 0xFF61u.toUShort())) {
                                                val lead1 =
                                                    if (bmp != 0xFF70u.toUShort() && inInclusiveRange16(bmp, 0xFF66u.toUShort(), 0xFF9Du.toUShort())) {
                                                        0x25u.toUByte()
                                                    } else {
                                                        0x21u.toUByte()
                                                    }
                                                val trail1 = ISO_2022_JP_HALF_WIDTH_TRAIL[bmpMinusHalfWidth.toInt()]
                                                handle.writeTwo(lead1, trail1)
                                                continue
                                            } else if (bmp == 0x2212u.toUShort()) {
                                                handle.writeTwo(0x21, 0x5D)
                                                continue
                                            } else when (val matchVal6 = jis0208RangeEncode(bmp)) {
                                                null -> {
                                                    if (inInclusiveRange16(bmp, 0xFA0Eu.toUShort(), 0xFA2Du.toUShort()) || bmp == 0xF929u.toUShort() || bmp == 0xF9DCu.toUShort()) {
                                                        val pos = position(IBM_KANJI.asList(), bmp)!!
                                                        val lead2 = (pos / 94) + (0xF9 - 0x80)
                                                        val trail2 = (pos % 94) + 0x21
                                                        handle.writeTwo(lead2.toUByte(), trail2.toUByte())
                                                        continue
                                                    } else when (val matchVal5 = ibmSymbolEncode(bmp)) {
                                                        null -> {
                                                            when (val matchVal4 = jis0208SymbolEncode(bmp)) {
                                                                null -> {
                                                                    this.state = Iso2022JpEncoderState.Ascii
                                                                    return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), handle.writeThreeReturnWritten(0x1Bu.toUByte(), 0x28u.toUByte(), 0x42u.toUByte()))
                                                                }
                                                                else -> {
                                                                    val pointer = matchVal4
                                                                    val lead3 = (pointer / 94) + 0x21
                                                                    val trail3 = (pointer % 94) + 0x21
                                                                    handle.writeTwo(lead3.toUByte(), trail3.toUByte())
                                                                    continue
                                                                }
                                                            }
                                                        }
                                                        else -> {
                                                            val pointer1 = matchVal5
                                                            val lead4 = (pointer1 / 94) + 0x21
                                                            val trail4 = (pointer1 % 94) + 0x21
                                                            handle.writeTwo(lead4.toUByte(), trail4.toUByte())
                                                            continue
                                                        }
                                                    }
                                                }
                                                else -> {
                                                    val pointer2 = matchVal6
                                                    val lead5 = (pointer2 / 94) + 0x21
                                                    val trail5 = (pointer2 % 94) + 0x21
                                                    handle.writeTwo(lead5.toUByte(), trail5.toUByte())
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
        }
    }

    public companion object {
        public fun new(encoding: Encoding): Encoder = Encoder.new(encoding, VariantEncoder.Iso2022Jp(Iso2022JpEncoder(state = Iso2022JpEncoderState.Ascii)))
    }
}
