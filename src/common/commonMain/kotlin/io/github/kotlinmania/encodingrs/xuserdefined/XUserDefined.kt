// port-lint: source x_user_defined.rs
package io.github.kotlinmania.encodingrs.xuserdefined

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.handles.ByteDestination
import io.github.kotlinmania.encodingrs.handles.ByteSource
import io.github.kotlinmania.encodingrs.handles.Utf16Source
import io.github.kotlinmania.encodingrs.handles.Utf8Destination
import io.github.kotlinmania.encodingrs.handles.Utf8Source
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.num.checkedMul

public open class UserDefinedDecoder {
    public open fun maxUtf16BufferLength(byteLength: Int): Int? = byteLength

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? = byteLength.checkedMul(3)

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = byteLength.checkedMul(3)

    public open fun decodeToUtf8Raw(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf8Destination.new(dst)
        while (true) {
            while (true) {
                when (val matchVal = source.checkAvailable()) {
                    is Space.Full -> {
                        val (srcConsumed) = matchVal
                        if (last) {}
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
                                val (destinationHandle) = matchVal1
                                val (b, unreadHandle) = sourceHandle.read()
                                run {
                                    if (b < 0x80) {
                                        // ASCII run not optimized, because binary data expected
                                        destinationHandle.writeAscii(b)
                                        continue
                                    }
                                    destinationHandle.writeUpperBmp(UShort.from(b) + 0xF700u.toUShort())
                                    continue
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public open fun decodeToUtf16Raw(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val (pending, length) =
            if (dst.size < src.size) {
                Pair(DecoderResult.OutputFull, dst.size)
            } else {
                Pair(DecoderResult.InputEmpty, src.size)
            }
        val srcTrim = ((src).subList(0, length))
        val dstTrim = dst.subList(0, length)
        for (i in 0 until minOf(srcTrim.size, dstTrim.size)) {
            val from = srcTrim[i]
            dstTrim[i] = run {
                val unit = from
                if (unit < 0x80) {
                    UShort.from(unit)
                } else {
                    UShort.from(unit) + 0xF700u.toUShort()
                }
            }
        }
        return Triple(pending, length, length)
    }

    public companion object {
        public fun new(): VariantDecoder = VariantDecoder.UserDefined(UserDefinedDecoder())
    }
}

public open class UserDefinedEncoder {
    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? = u16Length

    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? = byteLength

    public open fun encodeFromUtf8Raw(src: String, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val source = Utf8Source.new(src)
        val dest = ByteDestination.new(dst)
        while (true) {
            when (val matchVal = source.checkAvailable()) {
                is Space.Full -> {
                    val (srcConsumed) = matchVal
                    if (last) {}
                    return Triple(EncoderResult.InputEmpty, srcConsumed, dest.written())
                }
                is Space.Available -> {
                    val (sourceHandle) = matchVal
                    when (val matchVal1 = dest.checkSpaceOne()) {
                        is Space.Full -> {
                            val (dstWritten) = matchVal1
                            return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                        }
                        is Space.Available -> {
                            val (destinationHandle) = matchVal1
                            val (c, unreadHandle) = sourceHandle.read()
                            run {
                                if (c <= '\u007f') {
                                    // Note optimize ASCII run
                                    destinationHandle.writeOne(c.toUByte())
                                    continue
                                }
                                if (c < '\uf780' || c > '\uf7ff') {
                                    return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle.written())
                                }
                                destinationHandle.writeOne((UInt.from(c) - 0xF700u).toUByte())
                                continue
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
                    if (last) {}
                    return Triple(EncoderResult.InputEmpty, srcConsumed, dest.written())
                }
                is Space.Available -> {
                    val (sourceHandle) = matchVal
                    when (val matchVal1 = dest.checkSpaceOne()) {
                        is Space.Full -> {
                            val (dstWritten) = matchVal1
                            return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                        }
                        is Space.Available -> {
                            val (destinationHandle) = matchVal1
                            val (c, unreadHandle) = sourceHandle.read()
                            run {
                                if (c <= '\u007f') {
                                    destinationHandle.writeOne(c.toUByte())
                                    continue
                                }
                                if (c < '\uf780' || c > '\uf7ff') {
                                    return Triple(EncoderResult.Unmappable(c), unreadHandle.consumed(), destinationHandle.written())
                                }
                                destinationHandle.writeOne((UInt.from(c) - 0xF700u).toUByte())
                                continue
                            }
                        }
                    }
                }
            }
        }
    }

    public companion object {
        public fun new(encoding: Encoding): Encoder = Encoder.new(encoding, VariantEncoder.UserDefined(UserDefinedEncoder()))
    }
}
