// port-lint: source utf_16.rs
package io.github.kotlinmania.encodingrs.utf16

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.checkedAdd
import io.github.kotlinmania.encodingrs.checkedDiv
import io.github.kotlinmania.encodingrs.checkedMul
import io.github.kotlinmania.encodingrs.handles.BigEndian
import io.github.kotlinmania.encodingrs.handles.ByteSource
import io.github.kotlinmania.encodingrs.handles.LittleEndian
import io.github.kotlinmania.encodingrs.handles.Utf16Destination
import io.github.kotlinmania.encodingrs.handles.Utf8Destination
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.num.checkedAdd

public open class Utf16Decoder(
    public var leadSurrogate: UShort,
    // If non-zero and pendingBmp == false, a pending lead surrogate
    public var leadByte: UByte?,
    public var be: Boolean,
    public var pendingBmp: Boolean,
) {
    public open fun additionalFromState(): Int =
        1 +
            if (this.leadByte != null) {
                1
            } else {
                0
            } +
            if (this.leadSurrogate == 0u.toUShort()) {
                0
            } else {
                2
            }

    public open fun maxUtf16BufferLength(byteLength: Int): Int? = checkedAdd(1, checkedDiv(byteLength.checkedAdd(this.additionalFromState()), 2))

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? = checkedAdd(1, checkedMul(3, checkedDiv(byteLength.checkedAdd(this.additionalFromState()), 2)))

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = checkedAdd(1, checkedMul(3, checkedDiv(byteLength.checkedAdd(this.additionalFromState()), 2)))

    public open fun decodeToUtf8Raw(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf8Destination.new(dst)
        while (true) {
            if (this.pendingBmp) {
                when (val matchVal = dest.checkSpaceBmp()) {
                    is Space.Full -> {
                        return Triple(DecoderResult.OutputFull, 0, 0)
                    }
                    is Space.Available -> {
                        val (destinationHandle) = matchVal
                        destinationHandle.writeBmp(this.leadSurrogate)
                        this.pendingBmp = false
                        this.leadSurrogate = 0u.toUShort()
                    }
                }
            }
            while (true) {
                if (this.leadByte == null && this.leadSurrogate == 0u.toUShort()) {
                    when (val matchVal1 = if (this.be) {
                        dest.copyUtf16From<BigEndian>(source, BigEndian.OPPOSITE_ENDIAN)
                    } else {
                        dest.copyUtf16From<LittleEndian>(source, LittleEndian.OPPOSITE_ENDIAN)
                    }) {
                        null -> {}
                        else -> {
                            val read = matchVal1.first
                            val written = matchVal1.second
                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), read, written)
                        }
                    }
                }
                when (val matchVal2 = source.checkAvailable()) {
                    is Space.Full -> {
                        val (srcConsumed) = matchVal2
                        if (last) {
                            run {
                                check(!this.pendingBmp)
                                if (this.leadSurrogate != 0u.toUShort() || this.leadByte != null) {
                                    // We need to check space without intent to write in order to
                                    // make sure that there is space for the replacement character.
                                    when (dest.checkSpaceBmp()) {
                                        is Space.Full -> {
                                            return Triple(DecoderResult.OutputFull, 0, 0)
                                        }
                                        is Space.Available -> {
                                            if (this.leadSurrogate != 0u.toUShort()) {
                                                this.leadSurrogate = 0u.toUShort()
                                                when (this.leadByte) {
                                                    null -> {
                                                        return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                                                    }
                                                    else -> {
                                                        this.leadByte = null
                                                        return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                                                    }
                                                }
                                            }
                                            check(this.leadByte != null)
                                            this.leadByte = null
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                                        }
                                    }
                                }
                            }
                        }
                        return Triple(DecoderResult.InputEmpty, srcConsumed, dest.written())
                    }
                    is Space.Available -> {
                        val (sourceHandle) = matchVal2
                        when (val matchVal5 = dest.checkSpaceAstral()) {
                            is Space.Full -> {
                                val (dstWritten) = matchVal5
                                return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                            }
                            is Space.Available -> {
                                val (destinationHandle1) = matchVal5
                                val (b, unreadHandle) = sourceHandle.read()
                                when (val matchVal6 = this.leadByte) {
                                    null -> {
                                        this.leadByte = b
                                        continue
                                    }
                                    else -> {
                                        val lead = matchVal6
                                        this.leadByte = null
                                        val codeUnit =
                                            if (this.be) {
                                                (lead.toUShort().toUInt() shl 8).toUShort() or UShort.from(b)
                                            } else {
                                                (UShort.from(b).toUInt() shl 8).toUShort() or lead.toUShort()
                                            }
                                        val highBits = codeUnit and 0xFC00u.toUShort()
                                        if (highBits == 0xD800u.toUShort()) {
                                            // high surrogate
                                            if (this.leadSurrogate != 0u.toUShort()) {
                                                // The previous high surrogate was in
                                                // error and this one becomes the new
                                                // pending one.
                                                this.leadSurrogate = codeUnit.toUShort()
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 2u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                            }
                                            this.leadSurrogate = codeUnit
                                            continue
                                        }
                                        if (highBits == 0xDC00u.toUShort()) {
                                            // low surrogate
                                            if (this.leadSurrogate == 0u.toUShort()) {
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                            }
                                            destinationHandle1.writeSurrogatePair(this.leadSurrogate, codeUnit)
                                            this.leadSurrogate = 0u.toUShort()
                                            continue
                                        }
                                        // bmp
                                        if (this.leadSurrogate != 0u.toUShort()) {
                                            // The previous high surrogate was in
                                            // error and this code unit becomes a
                                            // pending BMP character.
                                            this.leadSurrogate = codeUnit
                                            this.pendingBmp = true
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 2u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                        }
                                        destinationHandle1.writeBmp(codeUnit)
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

    public open fun decodeToUtf16Raw(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf16Destination.new(dst)
        while (true) {
            if (this.pendingBmp) {
                when (val matchVal = dest.checkSpaceBmp()) {
                    is Space.Full -> {
                        return Triple(DecoderResult.OutputFull, 0, 0)
                    }
                    is Space.Available -> {
                        val (destinationHandle) = matchVal
                        destinationHandle.writeBmp(this.leadSurrogate)
                        this.pendingBmp = false
                        this.leadSurrogate = 0u.toUShort()
                    }
                }
            }
            while (true) {
                if (this.leadByte == null && this.leadSurrogate == 0u.toUShort()) {
                    when (val matchVal1 = if (this.be) {
                        dest.copyUtf16From<BigEndian>(source, BigEndian.OPPOSITE_ENDIAN)
                    } else {
                        dest.copyUtf16From<LittleEndian>(source, LittleEndian.OPPOSITE_ENDIAN)
                    }) {
                        null -> {}
                        else -> {
                            val read = matchVal1.first
                            val written = matchVal1.second
                            return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), read, written)
                        }
                    }
                }
                when (val matchVal2 = source.checkAvailable()) {
                    is Space.Full -> {
                        val (srcConsumed) = matchVal2
                        if (last) {
                            run {
                                check(!this.pendingBmp)
                                if (this.leadSurrogate != 0u.toUShort() || this.leadByte != null) {
                                    when (dest.checkSpaceBmp()) {
                                        is Space.Full -> {
                                            return Triple(DecoderResult.OutputFull, 0, 0)
                                        }
                                        is Space.Available -> {
                                            if (this.leadSurrogate != 0u.toUShort()) {
                                                this.leadSurrogate = 0u.toUShort()
                                                when (this.leadByte) {
                                                    null -> {
                                                        return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                                                    }
                                                    else -> {
                                                        this.leadByte = null
                                                        return Triple(DecoderResult.Malformed(3u.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                                                    }
                                                }
                                            }
                                            check(this.leadByte != null)
                                            this.leadByte = null
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), srcConsumed, dest.written())
                                        }
                                    }
                                }
                            }
                        }
                        return Triple(DecoderResult.InputEmpty, srcConsumed, dest.written())
                    }
                    is Space.Available -> {
                        val (sourceHandle) = matchVal2
                        when (val matchVal5 = dest.checkSpaceAstral()) {
                            is Space.Full -> {
                                val (dstWritten) = matchVal5
                                return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                            }
                            is Space.Available -> {
                                val (destinationHandle1) = matchVal5
                                val (b, unreadHandle) = sourceHandle.read()
                                when (val matchVal6 = this.leadByte) {
                                    null -> {
                                        this.leadByte = b
                                        continue
                                    }
                                    else -> {
                                        val lead = matchVal6
                                        this.leadByte = null
                                        val codeUnit =
                                            if (this.be) {
                                                (lead.toUShort().toUInt() shl 8).toUShort() or UShort.from(b)
                                            } else {
                                                (UShort.from(b).toUInt() shl 8).toUShort() or lead.toUShort()
                                            }
                                        val highBits = codeUnit and 0xFC00u.toUShort()
                                        if (highBits == 0xD800u.toUShort()) {
                                            if (this.leadSurrogate != 0u.toUShort()) {
                                                this.leadSurrogate = codeUnit.toUShort()
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 2u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                            }
                                            this.leadSurrogate = codeUnit
                                            continue
                                        }
                                        if (highBits == 0xDC00u.toUShort()) {
                                            if (this.leadSurrogate == 0u.toUShort()) {
                                                return Triple(DecoderResult.Malformed(2u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                            }
                                            destinationHandle1.writeSurrogatePair(this.leadSurrogate, codeUnit)
                                            this.leadSurrogate = 0u.toUShort()
                                            continue
                                        }
                                        if (this.leadSurrogate != 0u.toUShort()) {
                                            this.leadSurrogate = codeUnit
                                            this.pendingBmp = true
                                            return Triple(DecoderResult.Malformed(2u.toUByte(), 2u.toUByte()), unreadHandle.consumed(), destinationHandle1.written())
                                        }
                                        destinationHandle1.writeBmp(codeUnit)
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

    public companion object {
        public fun new(bigEndian: Boolean): VariantDecoder = VariantDecoder.Utf16(Utf16Decoder(leadSurrogate = 0u.toUShort(), leadByte = null, be = bigEndian, pendingBmp = false))
    }
}
