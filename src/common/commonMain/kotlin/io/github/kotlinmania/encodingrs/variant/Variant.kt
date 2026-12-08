// port-lint: source variant.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.variant

import io.github.kotlinmania.big5.*
import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.big5.Big5Decoder
import io.github.kotlinmania.encodingrs.big5.Big5Encoder
import io.github.kotlinmania.encodingrs.eucjp.EucJpDecoder
import io.github.kotlinmania.encodingrs.eucjp.EucJpEncoder
import io.github.kotlinmania.encodingrs.euckr.EucKrDecoder
import io.github.kotlinmania.encodingrs.euckr.EucKrEncoder
import io.github.kotlinmania.encodingrs.gb18030.Gb18030Decoder
import io.github.kotlinmania.encodingrs.gb18030.Gb18030Encoder
import io.github.kotlinmania.encodingrs.iso2022jp.Iso2022JpDecoder
import io.github.kotlinmania.encodingrs.iso2022jp.Iso2022JpEncoder
import io.github.kotlinmania.encodingrs.replacement.ReplacementDecoder
import io.github.kotlinmania.encodingrs.shiftjis.ShiftJisDecoder
import io.github.kotlinmania.encodingrs.shiftjis.ShiftJisEncoder
import io.github.kotlinmania.encodingrs.singlebyte.SingleByteDecoder
import io.github.kotlinmania.encodingrs.singlebyte.SingleByteEncoder
import io.github.kotlinmania.encodingrs.utf16.Utf16Decoder
import io.github.kotlinmania.encodingrs.utf8.Utf8Decoder
import io.github.kotlinmania.encodingrs.utf8.Utf8Encoder
import io.github.kotlinmania.encodingrs.xuserdefined.UserDefinedDecoder
import io.github.kotlinmania.encodingrs.xuserdefined.UserDefinedEncoder
import io.github.kotlinmania.eucjp.*
import io.github.kotlinmania.euckr.*
import io.github.kotlinmania.gb18030.*
import io.github.kotlinmania.iso2022jp.*
import io.github.kotlinmania.replacement.*
import io.github.kotlinmania.shiftjis.*
import io.github.kotlinmania.singlebyte.*
import io.github.kotlinmania.utf16.*
import io.github.kotlinmania.utf8.*
import io.github.kotlinmania.xuserdefined.*

// This module provides enums that wrap the various decoders and encoders.
// The purpose is to make `Decoder` and `Encoder` `Sized` by writing the
// dispatch explicitly for a finite set of specialized decoders and encoders.
// Unfortunately, this means the compiler doesn't generate the dispatch code
// and it has to be written here instead.
//
// The purpose of making `Decoder` and `Encoder` `Sized` is to allow stack
// allocation in Rust code, including the convenience methods on `Encoding`.

public sealed class VariantDecoder {
    public data class SingleByte(public var value: SingleByteDecoder) : VariantDecoder()
    public data class Utf8(public var value: Utf8Decoder) : VariantDecoder()
    public data class Gb18030(public var value: Gb18030Decoder) : VariantDecoder()
    public data class Big5(public var value: Big5Decoder) : VariantDecoder()
    public data class EucJp(public var value: EucJpDecoder) : VariantDecoder()
    public data class Iso2022Jp(public var value: Iso2022JpDecoder) : VariantDecoder()
    public data class ShiftJis(public var value: ShiftJisDecoder) : VariantDecoder()
    public data class EucKr(public var value: EucKrDecoder) : VariantDecoder()
    public data class Replacement(public var value: ReplacementDecoder) : VariantDecoder()
    public data class UserDefined(public var value: UserDefinedDecoder) : VariantDecoder()
    public data class Utf16(public var value: Utf16Decoder) : VariantDecoder()

    public open fun maxUtf16BufferLength(byteLength: Int): Int? =
        when (this) {
            is VariantDecoder.SingleByte -> {
                val (v) = this
                v.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.Utf8 -> {
                val (v1) = this
                v1.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.Gb18030 -> {
                val (v2) = this
                v2.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.Big5 -> {
                val (v3) = this
                v3.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.EucJp -> {
                val (v4) = this
                v4.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.Iso2022Jp -> {
                val (v5) = this
                v5.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.ShiftJis -> {
                val (v6) = this
                v6.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.EucKr -> {
                val (v7) = this
                v7.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.Replacement -> {
                val (v8) = this
                v8.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.UserDefined -> {
                val (v9) = this
                v9.maxUtf16BufferLength(byteLength)
            }
            is VariantDecoder.Utf16 -> {
                val (v10) = this
                v10.maxUtf16BufferLength(byteLength)
            }
        }

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? =
        when (this) {
            is VariantDecoder.SingleByte -> {
                val (v) = this
                v.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.Utf8 -> {
                val (v1) = this
                v1.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.Gb18030 -> {
                val (v2) = this
                v2.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.Big5 -> {
                val (v3) = this
                v3.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.EucJp -> {
                val (v4) = this
                v4.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.Iso2022Jp -> {
                val (v5) = this
                v5.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.ShiftJis -> {
                val (v6) = this
                v6.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.EucKr -> {
                val (v7) = this
                v7.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.Replacement -> {
                val (v8) = this
                v8.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.UserDefined -> {
                val (v9) = this
                v9.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
            is VariantDecoder.Utf16 -> {
                val (v10) = this
                v10.maxUtf8BufferLengthWithoutReplacement(byteLength)
            }
        }

    public open fun maxUtf8BufferLength(byteLength: Int): Int? =
        when (this) {
            is VariantDecoder.SingleByte -> {
                val (v) = this
                v.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.Utf8 -> {
                val (v1) = this
                v1.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.Gb18030 -> {
                val (v2) = this
                v2.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.Big5 -> {
                val (v3) = this
                v3.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.EucJp -> {
                val (v4) = this
                v4.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.Iso2022Jp -> {
                val (v5) = this
                v5.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.ShiftJis -> {
                val (v6) = this
                v6.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.EucKr -> {
                val (v7) = this
                v7.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.Replacement -> {
                val (v8) = this
                v8.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.UserDefined -> {
                val (v9) = this
                v9.maxUtf8BufferLength(byteLength)
            }
            is VariantDecoder.Utf16 -> {
                val (v10) = this
                v10.maxUtf8BufferLength(byteLength)
            }
        }

    public open fun decodeToUtf16Raw(src: List<UByte>, dst: MutableList<UShort>, last: Boolean): Triple<DecoderResult, Int, Int> =
        when (this) {
            is VariantDecoder.SingleByte -> {
                val (v) = this
                v.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.Utf8 -> {
                val (v1) = this
                v1.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.Gb18030 -> {
                val (v2) = this
                v2.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.Big5 -> {
                val (v3) = this
                v3.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.EucJp -> {
                val (v4) = this
                v4.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.Iso2022Jp -> {
                val (v5) = this
                v5.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.ShiftJis -> {
                val (v6) = this
                v6.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.EucKr -> {
                val (v7) = this
                v7.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.Replacement -> {
                val (v8) = this
                v8.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.UserDefined -> {
                val (v9) = this
                v9.decodeToUtf16Raw(src, dst, last)
            }
            is VariantDecoder.Utf16 -> {
                val (v10) = this
                v10.decodeToUtf16Raw(src, dst, last)
            }
        }

    public open fun decodeToUtf8Raw(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> =
        when (this) {
            is VariantDecoder.SingleByte -> {
                val (v) = this
                v.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.Utf8 -> {
                val (v1) = this
                v1.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.Gb18030 -> {
                val (v2) = this
                v2.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.Big5 -> {
                val (v3) = this
                v3.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.EucJp -> {
                val (v4) = this
                v4.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.Iso2022Jp -> {
                val (v5) = this
                v5.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.ShiftJis -> {
                val (v6) = this
                v6.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.EucKr -> {
                val (v7) = this
                v7.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.Replacement -> {
                val (v8) = this
                v8.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.UserDefined -> {
                val (v9) = this
                v9.decodeToUtf8Raw(src, dst, last)
            }
            is VariantDecoder.Utf16 -> {
                val (v10) = this
                v10.decodeToUtf8Raw(src, dst, last)
            }
        }

    public open fun latin1ByteCompatibleUpTo(buffer: List<UByte>): Int? {
        when (this) {
            is VariantDecoder.SingleByte -> {
                val (v) = this
                return v.latin1ByteCompatibleUpTo(buffer)
            }
            is VariantDecoder.Utf8 -> {
                val (v1) = this
                if (!v1.inNeutralState()) {
                    return null
                }
            }
            is VariantDecoder.Gb18030 -> {
                val (v2) = this
                if (!v2.inNeutralState()) {
                    return null
                }
            }
            is VariantDecoder.Big5 -> {
                val (v3) = this
                if (!v3.inNeutralState()) {
                    return null
                }
            }
            is VariantDecoder.EucJp -> {
                val (v4) = this
                if (!v4.inNeutralState()) {
                    return null
                }
            }
            is VariantDecoder.Iso2022Jp -> {
                val (v5) = this
                if (v5.inNeutralState()) {
                    return Encoding.iso2022JpAsciiValidUpTo(buffer)
                }
                return null
            }
            is VariantDecoder.ShiftJis -> {
                val (v6) = this
                if (!v6.inNeutralState()) {
                    return null
                }
            }
            is VariantDecoder.EucKr -> {
                val (v7) = this
                if (!v7.inNeutralState()) {
                    return null
                }
            }
            is VariantDecoder.UserDefined -> {}
            is VariantDecoder.Replacement -> {
                return null
            }
            is VariantDecoder.Utf16 -> {
                return null
            }
        }
        return Encoding.asciiValidUpTo(buffer)
    }
}

public sealed class VariantEncoder {
    public data class SingleByte(public var value: SingleByteEncoder) : VariantEncoder()
    public data class Utf8(public var value: Utf8Encoder) : VariantEncoder()
    public data class Gb18030(public var value: Gb18030Encoder) : VariantEncoder()
    public data class Big5(public var value: Big5Encoder) : VariantEncoder()
    public data class EucJp(public var value: EucJpEncoder) : VariantEncoder()
    public data class Iso2022Jp(public var value: Iso2022JpEncoder) : VariantEncoder()
    public data class ShiftJis(public var value: ShiftJisEncoder) : VariantEncoder()
    public data class EucKr(public var value: EucKrEncoder) : VariantEncoder()
    public data class UserDefined(public var value: UserDefinedEncoder) : VariantEncoder()

    public open fun hasPendingState(): Boolean =
        when (this) {
            is VariantEncoder.Iso2022Jp -> {
                val (v) = this
                v.hasPendingState()
            }
            else -> false
        }

    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? =
        when (this) {
            is VariantEncoder.SingleByte -> {
                val (v) = this
                v.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
            is VariantEncoder.Utf8 -> {
                val (v1) = this
                v1.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
            is VariantEncoder.Gb18030 -> {
                val (v2) = this
                v2.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
            is VariantEncoder.Big5 -> {
                val (v3) = this
                v3.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
            is VariantEncoder.EucJp -> {
                val (v4) = this
                v4.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
            is VariantEncoder.Iso2022Jp -> {
                val (v5) = this
                v5.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
            is VariantEncoder.ShiftJis -> {
                val (v6) = this
                v6.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
            is VariantEncoder.EucKr -> {
                val (v7) = this
                v7.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
            is VariantEncoder.UserDefined -> {
                val (v8) = this
                v8.maxBufferLengthFromUtf16WithoutReplacement(u16Length)
            }
        }

    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? =
        when (this) {
            is VariantEncoder.SingleByte -> {
                val (v) = this
                v.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
            is VariantEncoder.Utf8 -> {
                val (v1) = this
                v1.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
            is VariantEncoder.Gb18030 -> {
                val (v2) = this
                v2.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
            is VariantEncoder.Big5 -> {
                val (v3) = this
                v3.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
            is VariantEncoder.EucJp -> {
                val (v4) = this
                v4.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
            is VariantEncoder.Iso2022Jp -> {
                val (v5) = this
                v5.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
            is VariantEncoder.ShiftJis -> {
                val (v6) = this
                v6.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
            is VariantEncoder.EucKr -> {
                val (v7) = this
                v7.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
            is VariantEncoder.UserDefined -> {
                val (v8) = this
                v8.maxBufferLengthFromUtf8WithoutReplacement(byteLength)
            }
        }

    public open fun encodeFromUtf16Raw(src: List<UShort>, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> =
        when (this) {
            is VariantEncoder.SingleByte -> {
                val (v) = this
                v.encodeFromUtf16Raw(src, dst, last)
            }
            is VariantEncoder.Utf8 -> {
                val (v1) = this
                v1.encodeFromUtf16Raw(src, dst, last)
            }
            is VariantEncoder.Gb18030 -> {
                val (v2) = this
                v2.encodeFromUtf16Raw(src, dst, last)
            }
            is VariantEncoder.Big5 -> {
                val (v3) = this
                v3.encodeFromUtf16Raw(src, dst, last)
            }
            is VariantEncoder.EucJp -> {
                val (v4) = this
                v4.encodeFromUtf16Raw(src, dst, last)
            }
            is VariantEncoder.Iso2022Jp -> {
                val (v5) = this
                v5.encodeFromUtf16Raw(src, dst, last)
            }
            is VariantEncoder.ShiftJis -> {
                val (v6) = this
                v6.encodeFromUtf16Raw(src, dst, last)
            }
            is VariantEncoder.EucKr -> {
                val (v7) = this
                v7.encodeFromUtf16Raw(src, dst, last)
            }
            is VariantEncoder.UserDefined -> {
                val (v8) = this
                v8.encodeFromUtf16Raw(src, dst, last)
            }
        }

    public open fun encodeFromUtf8Raw(src: String, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> =
        when (this) {
            is VariantEncoder.SingleByte -> {
                val (v) = this
                v.encodeFromUtf8Raw(src, dst, last)
            }
            is VariantEncoder.Utf8 -> {
                val (v1) = this
                v1.encodeFromUtf8Raw(src, dst, last)
            }
            is VariantEncoder.Gb18030 -> {
                val (v2) = this
                v2.encodeFromUtf8Raw(src, dst, last)
            }
            is VariantEncoder.Big5 -> {
                val (v3) = this
                v3.encodeFromUtf8Raw(src, dst, last)
            }
            is VariantEncoder.EucJp -> {
                val (v4) = this
                v4.encodeFromUtf8Raw(src, dst, last)
            }
            is VariantEncoder.Iso2022Jp -> {
                val (v5) = this
                v5.encodeFromUtf8Raw(src, dst, last)
            }
            is VariantEncoder.ShiftJis -> {
                val (v6) = this
                v6.encodeFromUtf8Raw(src, dst, last)
            }
            is VariantEncoder.EucKr -> {
                val (v7) = this
                v7.encodeFromUtf8Raw(src, dst, last)
            }
            is VariantEncoder.UserDefined -> {
                val (v8) = this
                v8.encodeFromUtf8Raw(src, dst, last)
            }
        }
}

public sealed class VariantEncoding {
    public data class SingleByte(public var field0: UShortArray, public var field1: UShort, public var field2: UByte, public var field3: UByte) : VariantEncoding()
    public data object Utf8 : VariantEncoding()
    public data object Gbk : VariantEncoding()
    public data object Gb18030 : VariantEncoding()
    public data object Big5 : VariantEncoding()
    public data object EucJp : VariantEncoding()
    public data object Iso2022Jp : VariantEncoding()
    public data object ShiftJis : VariantEncoding()
    public data object EucKr : VariantEncoding()
    public data object Replacement : VariantEncoding()
    public data object Utf16Be : VariantEncoding()
    public data object Utf16Le : VariantEncoding()
    public data object UserDefined : VariantEncoding()

    public open fun newVariantDecoder(): VariantDecoder =
        when (this) {
            is VariantEncoding.SingleByte -> {
                val (table, _, _, _) = this
                SingleByteDecoder.new(table)
            }
            VariantEncoding.Utf8 -> Utf8Decoder.new()
            VariantEncoding.Gbk, VariantEncoding.Gb18030 -> Gb18030Decoder.new()
            VariantEncoding.Big5 -> Big5Decoder.new()
            VariantEncoding.EucJp -> EucJpDecoder.new()
            VariantEncoding.Iso2022Jp -> Iso2022JpDecoder.new()
            VariantEncoding.ShiftJis -> ShiftJisDecoder.new()
            VariantEncoding.EucKr -> EucKrDecoder.new()
            VariantEncoding.Replacement -> ReplacementDecoder.new()
            VariantEncoding.UserDefined -> UserDefinedDecoder.new()
            VariantEncoding.Utf16Be -> Utf16Decoder.new(true)
            VariantEncoding.Utf16Le -> Utf16Decoder.new(false)
        }

    public open fun newEncoder(encoding: Encoding): Encoder =
        when (this) {
            is VariantEncoding.SingleByte -> {
                val (table, runBmpOffset, runByteOffset, runLength) = this
                SingleByteEncoder.new(encoding, table, runBmpOffset, runByteOffset, runLength)
            }
            VariantEncoding.Utf8 -> Utf8Encoder.new(encoding)
            VariantEncoding.Gbk -> Gb18030Encoder.new(encoding, false)
            VariantEncoding.Gb18030 -> Gb18030Encoder.new(encoding, true)
            VariantEncoding.Big5 -> Big5Encoder.new(encoding)
            VariantEncoding.EucJp -> EucJpEncoder.new(encoding)
            VariantEncoding.Iso2022Jp -> Iso2022JpEncoder.new(encoding)
            VariantEncoding.ShiftJis -> ShiftJisEncoder.new(encoding)
            VariantEncoding.EucKr -> EucKrEncoder.new(encoding)
            VariantEncoding.UserDefined -> UserDefinedEncoder.new(encoding)
            VariantEncoding.Utf16Be, VariantEncoding.Replacement, VariantEncoding.Utf16Le -> {
                error("unreachable")
            }
        }

    public open fun isSingleByte(): Boolean =
        when (this) {
            is VariantEncoding.SingleByte -> true
            VariantEncoding.UserDefined -> true
            else -> false
        }
}
