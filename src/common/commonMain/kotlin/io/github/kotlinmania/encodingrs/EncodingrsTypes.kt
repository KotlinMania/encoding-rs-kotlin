package io.github.kotlinmania.encodingrs

import io.github.kotlinmania.rustlang.core.char.fromU32

/**
 * Tracks the life cycle of a decoder from BOM sniffing to conversion to end.
 */
public sealed class DecoderLifeCycle {
    /**
     * The decoder has seen no input yet.
     */
    public data object AtStart : DecoderLifeCycle()
    /**
     * The decoder has seen no input yet but expects UTF-8.
     */
    public data object AtUtf8Start : DecoderLifeCycle()
    /**
     * The decoder has seen no input yet but expects UTF-16BE.
     */
    public data object AtUtf16BeStart : DecoderLifeCycle()
    /**
     * The decoder has seen no input yet but expects UTF-16LE.
     */
    public data object AtUtf16LeStart : DecoderLifeCycle()
    /**
     * The decoder has seen EF.
     */
    public data object SeenUtf8First : DecoderLifeCycle()
    /**
     * The decoder has seen EF, BB.
     */
    public data object SeenUtf8Second : DecoderLifeCycle()
    /**
     * The decoder has seen FE.
     */
    public data object SeenUtf16BeFirst : DecoderLifeCycle()
    /**
     * The decoder has seen FF.
     */
    public data object SeenUtf16LeFirst : DecoderLifeCycle()
    /**
     * Saw EF, BB but not BF, there was a buffer boundary after BB and the
     * underlying decoder reported EF as an error, so we need to remember to
     * push BB before the next buffer.
     */
    public data object ConvertingWithPendingBB : DecoderLifeCycle()
    /**
     * No longer looking for a BOM and EOF not yet seen.
     */
    public data object Converting : DecoderLifeCycle()
    /**
     * EOF has been seen.
     */
    public data object Finished : DecoderLifeCycle()

    public fun rustEquals(other: DecoderLifeCycle): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        AtStart -> 0
        AtUtf8Start -> 1
        AtUtf16BeStart -> 2
        AtUtf16LeStart -> 3
        SeenUtf8First -> 4
        SeenUtf8Second -> 5
        SeenUtf16BeFirst -> 6
        SeenUtf16LeFirst -> 7
        ConvertingWithPendingBB -> 8
        Converting -> 9
        Finished -> 10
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

/**
 * Communicate the BOM handling mode.
 */
public sealed class BomHandling {
    /**
     * Don't handle the BOM
     */
    public data object Off : BomHandling()
    /**
     * Sniff for UTF-8, UTF-16BE or UTF-16LE BOM
     */
    public data object Sniff : BomHandling()
    /**
     * Remove the BOM only if it's the BOM for this encoding
     */
    public data object Remove : BomHandling()

    private fun kmDiscriminant(): Int =
        when (this) {
        Off -> 0
        Sniff -> 1
        Remove -> 2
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

/**
 * Result of a (potentially partial) decode or encode operation with
 * replacement.
 */
public sealed class CoderResult {
    /**
     * The input was exhausted.
     *
     * If this result was returned from a call where `last` was `true`, the
     * conversion process has completed. Otherwise, the caller should call a
     * decode or encode method again with more input.
     */
    public data object InputEmpty : CoderResult()
    /**
     * The converter cannot produce another unit of output, because the output
     * buffer does not have enough space left.
     *
     * The caller must provide more output space upon the next call and re-push
     * the remaining input to the converter.
     */
    public data object OutputFull : CoderResult()

    public fun rustEquals(other: CoderResult): Boolean = this == other

    private fun kmDiscriminant(): Int =
        when (this) {
        InputEmpty -> 0
        OutputFull -> 1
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

/**
 * Result of a (potentially partial) decode operation without replacement.
 */
public sealed class DecoderResult {
    /**
     * The input was exhausted.
     *
     * If this result was returned from a call where `last` was `true`, the
     * decoding process has completed. Otherwise, the caller should call a
     * decode method again with more input.
     */
    public data object InputEmpty : DecoderResult()
    /**
     * The decoder cannot produce another unit of output, because the output
     * buffer does not have enough space left.
     *
     * The caller must provide more output space upon the next call and re-push
     * the remaining input to the decoder.
     */
    public data object OutputFull : DecoderResult()
    /**
     * The decoder encountered a malformed byte sequence.
     *
     * The caller must either treat this as a fatal error or must append one
     * REPLACEMENT CHARACTER (U+FFFD) to the output and then re-push the
     * the remaining input to the decoder.
     *
     * The first wrapped integer indicates the length of the malformed byte
     * sequence. The second wrapped integer indicates the number of bytes
     * that were consumed after the malformed sequence. If the second
     * integer is zero, the last byte that was consumed is the last byte of
     * the malformed sequence. Note that the malformed bytes may have been part
     * of an earlier input buffer.
     *
     * The first wrapped integer can have values 1, 2, 3 or 4. The second
     * wrapped integer can have values 0, 1, 2 or 3. The worst-case sum
     * of the two is 6, which happens with ISO-2022-JP.
     */
    public data class Malformed(public var field0: UByte, public var field1: UByte) : DecoderResult()

    public fun rustEquals(other: DecoderResult): Boolean = this == other
}

/**
 * Result of a (potentially partial) encode operation without replacement.
 */
public sealed class EncoderResult {
    /**
     * The input was exhausted.
     *
     * If this result was returned from a call where `last` was `true`, the
     * decoding process has completed. Otherwise, the caller should call a
     * decode method again with more input.
     */
    public data object InputEmpty : EncoderResult()
    /**
     * The encoder cannot produce another unit of output, because the output
     * buffer does not have enough space left.
     *
     * The caller must provide more output space upon the next call and re-push
     * the remaining input to the decoder.
     */
    public data object OutputFull : EncoderResult()
    /**
     * The encoder encountered an unmappable character.
     *
     * The caller must either treat this as a fatal error or must append
     * a Note to the output and then re-push the remaining input to the
     * encoder.
     */
    public data class Unmappable(public var value: Char) : EncoderResult()

    public fun rustEquals(other: EncoderResult): Boolean = this == other

    public companion object {
        public fun unmappableFromBmp(bmp: UShort): EncoderResult = EncoderResult.Unmappable(fromU32(bmp.toUInt())!!)
    }
}
