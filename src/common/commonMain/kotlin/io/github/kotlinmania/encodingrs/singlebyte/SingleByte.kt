// port-lint: source single_byte.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.singlebyte

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.ascii.asciiToBasicLatin
import io.github.kotlinmania.encodingrs.ascii.basicLatinToAscii
import io.github.kotlinmania.encodingrs.ascii.validateAscii
import io.github.kotlinmania.encodingrs.data.position
import io.github.kotlinmania.encodingrs.handles.ByteDestination
import io.github.kotlinmania.encodingrs.handles.ByteSource
import io.github.kotlinmania.encodingrs.handles.Utf8Destination
import io.github.kotlinmania.encodingrs.handles.Utf8Source
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.rustlang.core.char.fromU32Unchecked
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.constptr.add
import io.github.kotlinmania.rustlang.core.ptr.constptr.read
import io.github.kotlinmania.rustlang.core.ptr.constptr.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.mutptr.add
import io.github.kotlinmania.rustlang.core.ptr.mutptr.read
import io.github.kotlinmania.rustlang.core.ptr.mutptr.wrappingSub
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr

public open class SingleByteDecoder(
    public var table: UShortArray,
) {
    public open fun maxUtf16BufferLength(byteLength: Int): Int? = byteLength

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? = byteLength.checkedMul(3)

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = byteLength.checkedMul(3)

    public open fun decodeToUtf8Raw(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf8Destination.new(dst)
        while (true) {
            when (val matchVal = dest.copyAsciiFromCheckSpaceBmp(source)) {
                is CopyAsciiResult.Stop -> {
                    val (ret) = matchVal
                    return ret
                }
                is CopyAsciiResult.GoOn -> {
                    var nonAscii = matchVal.value.first
                    var handle = matchVal.value.second
                    while (true) {
                        // Start non-boilerplate
                        //
                        // Since the non-ASCIIness of `nonAscii` is hidden from
                        // the optimizer, it can't figure out that it's OK to
                        // statically omit the bound check when accessing
                        // `[UShort; 128]` with an index
                        // `nonAscii as Int - 0x80usize`.
                        //
                        // Safety: `nonAscii` is a u8 byte >=0x80, from the invariants
                        // on Utf8Destination.copyAsciiFromCheckSpaceBmp()
                        val mapped = (this.table[nonAscii.toInt() - 0x80])
                        // let mapped = self.table[nonAscii as Int - 0x80usize];
                        if (mapped == 0u.toUShort()) {
                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), source.consumed(), handle.written())
                        }
                        val destAgain = handle.writeBmpExclAscii(mapped)
                        // End non-boilerplate
                        when (val matchVal1 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal1
                                return Triple(DecoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal1
                                when (val matchVal2 = destAgain.checkSpaceBmp()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal2
                                        return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal2
                                        try {
                                            var (b, unreadHandle) = sourceHandle.read()
                                            val sourceAgain = unreadHandle.commit()
                                            while (true) {
                                                if (b > 127) {
                                                    nonAscii = b
                                                    handle = destinationHandle
                                                    continue
                                                }
                                                // Testing on Haswell says that we should write the
                                                // byte unconditionally instead of trying to unread it
                                                // to make it part of the next SIMD stride.
                                                val destAgainAgain = destinationHandle.writeAscii(b)
                                                if (b < 60) {
                                                    // We've got punctuation
                                                    when (val matchVal3 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal3
                                                            return Triple(DecoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal3
                                                            when (val matchVal4 = destAgainAgain.checkSpaceBmp()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal4
                                                                    return Triple(DecoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal4
                                                                    val (bAgain, unreadHandleAgain) = sourceHandleAgain.read()
                                                                    b = bAgain
                                                                    destinationHandle = destinationHandleAgain
                                                                    continue
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                // We've got markup or ASCII text
                                                continue
                                            }
                                        } finally {
                                                                                    matchVal2.value = destinationHandle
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
        val (pending, length) =
            if (dst.size < src.size) {
                Pair(DecoderResult.OutputFull, dst.size)
            } else {
                Pair(DecoderResult.InputEmpty, src.size)
            }
        // Safety invariant: converted <= length. Quite often we have `converted<length`
        // which will be separately marked.
        var converted = 0
        while (true) {
            when (val matchVal = asciiToBasicLatin(src.asPtr().add(converted, PrimitiveLayouts.U8), dst.asMutPtr().add(converted, PrimitiveLayouts.U16), length - converted)) {
                null -> {
                    return Triple(pending, length, length)
                }
                else -> {
                    var nonAscii = matchVal.first
                    val consumed = matchVal.second
                    // Safety invariant: `converted <= length` upheld, since this can only consume
                    // up to `length - converted` bytes.
                    //
                    // Furthermore, in this context,
                    // we can assume `converted<length` since this branch is only ever hit when
                    // asciiToBasicLatin fails to consume the entire slice
                    converted += consumed
                    while (true) {
                        // `converted` doesn't count the reading of `nonAscii` yet.
                        // Since the non-ASCIIness of `nonAscii` is hidden from
                        // the optimizer, it can't figure out that it's OK to
                        // statically omit the bound check when accessing
                        // `[UShort; 128]` with an index
                        // `nonAscii as Int - 0x80usize`.
                        //
                        // Safety: We can rely on `nonAscii` being between `0x80` and `0xFF` due to
                        // the invariants of `asciiToBasicLatin()`, and our table has enough space for that.
                        val mapped = (this.table[nonAscii.toInt() - 0x80])
                        // let mapped = self.table[nonAscii as Int - 0x80usize];
                        if (mapped == 0u.toUShort()) {
                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), converted + 1, converted)
                        }
                        run {
                            // Safety: As mentioned above, `converted<length`
                            (dst[converted]) = mapped
                        }
                        // Safety: `converted <= length` upheld, since `converted<length` before this
                        converted += 1
                        // Next, handle ASCII punctuation and non-ASCII without
                        // going back to ASCII acceleration. Non-ASCII scripts
                        // use ASCII punctuation, so this avoid going to
                        // acceleration just for punctuation/space and then
                        // failing. This is a significant boost to non-ASCII
                        // scripts.
                        // Note: Split out Latin converters without this part
                        // this stuff makes Latin script-conversion slower.
                        if (converted == length) {
                            return Triple(pending, length, length)
                        }
                        // Safety: We are back to `converted<length` because of the == above
                        // and can perform this check.
                        var b = (src[converted])
                        // Safety: `converted<length` is upheld for this loop
                        while (true) {
                            if (b > 127u.toUByte()) {
                                nonAscii = b
                                continue
                            }
                            // Testing on Haswell says that we should write the
                            // byte unconditionally instead of trying to unread it
                            // to make it part of the next SIMD stride.
                            run {
                                // Safety: `converted<length` is true for this loop
                                (dst[converted]) = b.toUShort()
                            }
                            // Safety: We are now at `converted <= length`. We should *not* `continue`
                            // the loop without reverifying
                            converted += 1
                            if (b < 60u.toUByte()) {
                                // We've got punctuation
                                if (converted == length) {
                                    return Triple(pending, length, length)
                                }
                                // Safety: we're back to `converted <= length` because of the == above
                                b = (src[converted])
                                // Safety: The loop continues as `converted<length`
                                continue
                            }
                            // We've got markup or ASCII text
                            continue
                        }
                    }
                }
            }
        }
    }

    public open fun latin1ByteCompatibleUpTo(buffer: List<UByte>): Int {
        var bytes = buffer
        var total = 0
        while (true) {
            when (val matchVal = validateAscii(bytes)) {
                null -> {
                    return total
                }
                else -> {
                    val nonAscii = matchVal.first
                    val offset = matchVal.second
                    total += offset
                    // Safety: We can rely on `nonAscii` being between `0x80` and `0xFF` due to
                    // the invariants of `asciiToBasicLatin()`, and our table has enough space for that.
                    val mapped = (this.table[nonAscii.toInt() - 0x80])
                    if (mapped != nonAscii.toUShort()) {
                        return total
                    }
                    total += 1
                    bytes = ((bytes).subList(offset + 1, (bytes).size))
                }
            }
        }
    }

    public companion object {
        public fun new(data: UShortArray): VariantDecoder = VariantDecoder.SingleByte(SingleByteDecoder(table = data))
    }
}

public open class SingleByteEncoder(
    public var table: UShortArray,
    public var runBmpOffset: Int,
    public var runByteOffset: Int,
    public var runLength: Int,
) {
    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? = u16Length

    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? = byteLength

    public open fun encodeU16(codeUnit: UShort): UByte? {
        // First, we see if the code unit falls into a run of consecutive
        // code units that can be mapped by offset. This is very efficient
        // for most non-Latin encodings as well as Latin1-ish encodings.
        //
        // For encodings that don't fit this pattern, the run (which may
        // have the length of just one) just establishes the starting point
        // for the next rule.
        //
        // Next, we do a forward linear search in the part of the index
        // after the run. Even in non-Latin1-ish Latin encodings (except
        // macintosh), the lower case letters are here.
        //
        // Next, we search the third quadrant up to the start of the run
        // (upper case letters in Latin encodings except macintosh, in
        // Greek and in KOI encodings) and then the second quadrant,
        // except if the run stared before the third quadrant, we search
        // the second quadrant up to the run.
        //
        // Last, we search the first quadrant, which has unused controls
        // or punctuation in most encodings. This is bad for macintosh
        // and IBM866, but those are rare.
        // Run of consecutive units
        val unitAsUsize = codeUnit.toInt()
        val offset = unitAsUsize.wrappingSub(this.runBmpOffset)
        if (offset < this.runLength) {
            return (128 + this.runByteOffset + offset).toUByte()
        }
        // Search after the run
        val tailStart = this.runByteOffset + this.runLength
        when (val matchVal = position(((this.table).sliceArray(tailStart until this.table.size)).asList(), codeUnit)) {
            null -> {}
            else -> {
                val pos = matchVal
                return (128 + tailStart + pos).toUByte()
            }
        }
        if (this.runByteOffset >= 64) {
            // Search third quadrant before the run
            when (val matchVal1 = position(((this.table).sliceArray(64 until this.runByteOffset)).asList(), codeUnit)) {
                null -> {}
                else -> {
                    val pos1 = matchVal1
                    return ((128 + 64) + pos1).toUByte()
                }
            }
            // Search second quadrant
            when (val matchVal2 = position(((this.table).sliceArray(32 until 64)).asList(), codeUnit)) {
                null -> {}
                else -> {
                    val pos2 = matchVal2
                    return ((128 + 32) + pos2).toUByte()
                }
            }
        } else when (val matchVal3 = position(((this.table).sliceArray(32 until this.runByteOffset)).asList(), codeUnit)) {
            null -> {}
            else -> {
                val pos3 = matchVal3
                // windows-1252, windows-874, ISO-8859-15 and ISO-8859-5
                // Search second quadrant before the run
                return ((128 + 32) + pos3).toUByte()
            }
        }
        // Search first quadrant
        when (val matchVal4 = position(((this.table).sliceArray(0 until 32)).asList(), codeUnit)) {
            null -> {}
            else -> {
                val pos4 = matchVal4
                return (128 + pos4).toUByte()
            }
        }
        return null
    }

    public open fun encodeFromUtf8Raw(src: String, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val source = Utf8Source.new(src)
        val dest = ByteDestination.new(dst)
        while (true) {
            when (val matchVal = source.copyAsciiToCheckSpaceOne(dest)) {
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
                                    when (val matchVal1 = this.encodeU16(bmp)) {
                                        null -> {
                                            return Triple(EncoderResult.unmappableFromBmp(bmp), source.consumed(), handle.written())
                                        }
                                        else -> {
                                            val byte = matchVal1
                                            handle.writeOne(byte)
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
                        when (val matchVal2 = source.checkAvailable()) {
                            is Space.Full -> {
                                val (srcConsumed) = matchVal2
                                return Triple(EncoderResult.InputEmpty, srcConsumed, destAgain.written())
                            }
                            is Space.Available -> {
                                val (sourceHandle) = matchVal2
                                when (val matchVal3 = destAgain.checkSpaceOne()) {
                                    is Space.Full -> {
                                        val (dstWritten) = matchVal3
                                        return Triple(EncoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                                    }
                                    is Space.Available -> {
                                        var (destinationHandle) = matchVal3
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
                                                    when (val matchVal4 = sourceAgain.checkAvailable()) {
                                                        is Space.Full -> {
                                                            val (srcConsumedAgain) = matchVal4
                                                            return Triple(EncoderResult.InputEmpty, srcConsumedAgain, destAgainAgain.written())
                                                        }
                                                        is Space.Available -> {
                                                            val (sourceHandleAgain) = matchVal4
                                                            when (val matchVal5 = destAgainAgain.checkSpaceOne()) {
                                                                is Space.Full -> {
                                                                    val (dstWrittenAgain) = matchVal5
                                                                    return Triple(EncoderResult.OutputFull, sourceHandleAgain.consumed(), dstWrittenAgain)
                                                                }
                                                                is Space.Available -> {
                                                                    val (destinationHandleAgain) = matchVal5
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
                                                                                    matchVal3.value = destinationHandle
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
        val (pending, length) =
            if (dst.size < src.size) {
                Pair(EncoderResult.OutputFull, dst.size)
            } else {
                Pair(EncoderResult.InputEmpty, src.size)
            }
        // Safety invariant: converted <= length. Quite often we have `converted<length`
        // which will be separately marked.
        var converted = 0
        while (true) {
            when (val matchVal = basicLatinToAscii(src.asPtr().add(converted, PrimitiveLayouts.U16), dst.asMutPtr().add(converted, PrimitiveLayouts.U8), length - converted)) {
                null -> {
                    return Triple(pending, length, length)
                }
                else -> {
                    var nonAscii = matchVal.first
                    val consumed = matchVal.second
                    // Safety invariant: `converted <= length` upheld, since this can only consume
                    // up to `length - converted` bytes.
                    //
                    // Furthermore, in this context,
                    // we can assume `converted<length` since this branch is only ever hit when
                    // asciiToBasicLatin fails to consume the entire slice
                    converted += consumed
                    while (true) {
                        // `converted` doesn't count the reading of `nonAscii` yet.
                        when (val matchVal1 = this.encodeU16(nonAscii)) {
                            null -> {
                                // At this point, we need to know if we
                                // have a surrogate.
                                val highBits = nonAscii and 0xFC00u.toUShort()
                                if (highBits == 0xD800u.toUShort()) {
                                    // high surrogate
                                    if (converted + 1 == length) {
                                        // End of buffer. This surrogate is unpaired.
                                        return Triple(EncoderResult.Unmappable('\ufffd'), converted + 1, converted)
                                    }
                                    // Safety: convered < length from outside the match, and `converted + 1 != length`,
                                    // So `converted + 1<length` as well. We're in bounds
                                    val second = (src[converted + 1]).toUInt()
                                    if (second and 0xFC00u != 0xDC00u) {
                                        return Triple(EncoderResult.Unmappable('\ufffd'), converted + 1, converted)
                                    }
                                    // The next code unit is a low surrogate.
                                    val astral: Char = fromU32Unchecked((UInt.from(nonAscii) shl 10) + second - (((0xD800u shl 10) - 0x10000u) + 0xDC00u))
                                    return Triple(EncoderResult.Unmappable(astral), converted + 2, converted)
                                }
                                if (highBits == 0xDC00u.toUShort()) {
                                    // Unpaired low surrogate
                                    return Triple(EncoderResult.Unmappable('\ufffd'), converted + 1, converted)
                                }
                                return Triple(EncoderResult.unmappableFromBmp(nonAscii), converted + 1, converted)
                                // Safety: This branch diverges, so no need to uphold invariants on `converted`
                            }
                            else -> {
                                val byte = matchVal1
                                run {
                                    // Safety: we're allowed this access since `converted<length`
                                    (dst[converted]) = byte
                                }
                                converted += 1
                            }
                        }
                        // Next, handle ASCII punctuation and non-ASCII without
                        // going back to ASCII acceleration. Non-ASCII scripts
                        // use ASCII punctuation, so this avoid going to
                        // acceleration just for punctuation/space and then
                        // failing. This is a significant boost to non-ASCII
                        // scripts.
                        // Note: Split out Latin converters without this part
                        // this stuff makes Latin script-conversion slower.
                        if (converted == length) {
                            return Triple(pending, length, length)
                        }
                        // Safety: we're back to `converted<length` due to the == above and can perform
                        // the unchecked read
                        var unit = (src[converted])
                        while (true) {
                            // Safety: This loop always begins with `converted<length`, see
                            // the invariant outside and the comment on the continue below
                            if (unit > 127u.toUShort()) {
                                nonAscii = unit
                                continue
                            }
                            // Testing on Haswell says that we should write the
                            // byte unconditionally instead of trying to unread it
                            // to make it part of the next SIMD stride.
                            run {
                                // Safety: Can rely on converted < length
                                (dst[converted]) = unit.toUByte()
                            }
                            converted += 1
                            // `converted <= length` here
                            if (unit < 60u.toUShort()) {
                                // We've got punctuation
                                if (converted == length) {
                                    return Triple(pending, length, length)
                                }
                                // Safety: `converted<length` due to the == above. The read is safe.
                                unit = (src[converted])
                                // Safety: This only happens if `converted<length`, maintaining it
                                continue
                            }
                            // We've got markup or ASCII text
                            continue
                            // Safety: All other routes to here diverge so the continue is the only
                            // way to run the innermost loop.
                        }
                    }
                }
            }
        }
    }

    public companion object {
        public fun new(encoding: Encoding, data: UShortArray, runBmpOffset: UShort, runByteOffset: UByte, runLength: UByte): Encoder = Encoder.new(encoding, VariantEncoder.SingleByte(SingleByteEncoder(table = data, runBmpOffset = runBmpOffset.toInt(), runByteOffset = runByteOffset.toInt(), runLength = runLength.toInt())))
    }
}
