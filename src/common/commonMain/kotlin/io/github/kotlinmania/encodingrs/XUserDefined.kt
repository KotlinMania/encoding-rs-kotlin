// port-lint: source x_user_defined.rs
package io.github.kotlinmania.encodingrs

public class UserDefinedDecoder {
    public fun maxUtf16BufferLength(byteLength: Int): Int? = byteLength

    public fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? =
        if (byteLength > Int.MAX_VALUE / 3) null else byteLength * 3

    public fun maxUtf8BufferLength(byteLength: Int): Int? =
        if (byteLength > Int.MAX_VALUE / 3) null else byteLength * 3

    public fun decodeToUtf16Raw(
        src: ByteArray,
        dst: CharArray,
        last: Boolean = false,
    ): Triple<DecoderResult, Int, Int> {
        if (last) Unit
        val (pending, length) =
            if (dst.size < src.size) {
                Pair(DecoderResult.OutputFull, dst.size)
            } else {
                Pair(DecoderResult.InputEmpty, src.size)
            }
        for (i in 0 until length) {
            val unit = src[i].toInt() and 0xFF
            dst[i] =
                if (unit < 0x80) {
                    unit.toChar()
                } else {
                    (unit + 0xF700).toChar()
                }
        }
        return Triple(pending, length, length)
    }

    public fun decodeToUtf8Raw(
        src: ByteArray,
        dst: ByteArray,
        last: Boolean = false,
    ): Triple<DecoderResult, Int, Int> {
        if (last) Unit
        var srcPos = 0
        var dstPos = 0
        while (srcPos < src.size) {
            val b = src[srcPos].toInt() and 0xFF
            if (b < 0x80) {
                if (dstPos >= dst.size) {
                    return Triple(DecoderResult.OutputFull, srcPos, dstPos)
                }
                dst[dstPos++] = b.toByte()
                srcPos++
            } else {
                if (dstPos + 3 > dst.size) {
                    return Triple(DecoderResult.OutputFull, srcPos, dstPos)
                }
                val codePoint = b + 0xF700
                dst[dstPos++] = (0xE0 or (codePoint shr 12)).toByte()
                dst[dstPos++] = (0x80 or ((codePoint shr 6) and 0x3F)).toByte()
                dst[dstPos++] = (0x80 or (codePoint and 0x3F)).toByte()
                srcPos++
            }
        }
        return Triple(DecoderResult.InputEmpty, srcPos, dstPos)
    }

    public companion object {
        public fun new(): UserDefinedDecoder = UserDefinedDecoder()
    }
}

public class UserDefinedEncoder {
    public fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? = u16Length

    public fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? = byteLength

    public fun encodeFromUtf16Raw(
        src: CharArray,
        dst: ByteArray,
        last: Boolean = false,
    ): Triple<EncoderResult, Int, Int> {
        if (last) Unit
        var srcPos = 0
        var dstPos = 0
        while (srcPos < src.size) {
            if (dstPos >= dst.size) {
                return Triple(EncoderResult.OutputFull, srcPos, dstPos)
            }
            val c = src[srcPos]
            if (c <= '\u007F') {
                dst[dstPos++] = c.code.toByte()
                srcPos++
                continue
            }
            if (c.isHighSurrogate()) {
                if (srcPos + 1 < src.size) {
                    val next = src[srcPos + 1]
                    if (next.isLowSurrogate()) {
                        val astral = ((c.code - 0xD800) shl 10) + (next.code - 0xDC00) + 0x10000
                        return Triple(EncoderResult.Unmappable(astral), srcPos + 2, dstPos)
                    }
                }
                return Triple(EncoderResult.Unmappable(0xFFFD), srcPos + 1, dstPos)
            }
            if (c.isLowSurrogate()) {
                return Triple(EncoderResult.Unmappable(0xFFFD), srcPos + 1, dstPos)
            }
            if (c < '\uF780' || c > '\uF7FF') {
                return Triple(EncoderResult.Unmappable(c), srcPos + 1, dstPos)
            }
            dst[dstPos++] = (c.code - 0xF700).toByte()
            srcPos++
        }
        return Triple(EncoderResult.InputEmpty, srcPos, dstPos)
    }

    public fun encodeFromUtf8Raw(
        src: String,
        dst: ByteArray,
        last: Boolean = false,
    ): Triple<EncoderResult, Int, Int> {
        val (result, read, written) = encodeFromUtf16Raw(src.toCharArray(), dst, last)
        return Triple(result, src.substring(0, read).encodeToByteArray().size, written)
    }

    public companion object {
        public fun new(): UserDefinedEncoder = UserDefinedEncoder()

        public fun new(encoding: Encoding): Encoder =
            Encoder(encoding, VariantEncoder.UserDefined(UserDefinedEncoder()))
    }
}
