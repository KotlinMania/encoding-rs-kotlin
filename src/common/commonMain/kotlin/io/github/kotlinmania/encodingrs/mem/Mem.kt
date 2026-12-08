// port-lint: source mem.rs
package io.github.kotlinmania.encodingrs.mem

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.ascii.ALU_ALIGNMENT
import io.github.kotlinmania.encodingrs.ascii.ALU_ALIGNMENT_MASK
import io.github.kotlinmania.encodingrs.ascii.ASCII_MASK
import io.github.kotlinmania.encodingrs.ascii.BASIC_LATIN_MASK
import io.github.kotlinmania.encodingrs.ascii.MAX_STRIDE_SIZE
import io.github.kotlinmania.encodingrs.ascii.asciiToAscii
import io.github.kotlinmania.encodingrs.ascii.asciiToBasicLatin
import io.github.kotlinmania.encodingrs.ascii.asciiValidUpTo
import io.github.kotlinmania.encodingrs.ascii.basicLatinToAscii
import io.github.kotlinmania.encodingrs.ascii.packLatin1
import io.github.kotlinmania.encodingrs.ascii.unpackLatin1
import io.github.kotlinmania.encodingrs.ascii.validateAscii
import io.github.kotlinmania.encodingrs.inInclusiveRange16
import io.github.kotlinmania.encodingrs.inInclusiveRange32
import io.github.kotlinmania.encodingrs.inInclusiveRange8
import io.github.kotlinmania.encodingrs.inRange16
import io.github.kotlinmania.encodingrs.inRange32
import io.github.kotlinmania.encodingrs.utf8.UTF8_DATA
import io.github.kotlinmania.encodingrs.utf8.Utf8Decoder
import io.github.kotlinmania.encodingrs.utf8.convertUtf16ToUtf8PartialInner
import io.github.kotlinmania.encodingrs.utf8.convertUtf16ToUtf8PartialTail
import io.github.kotlinmania.encodingrs.utf8.convertUtf8ToUtf16UpToInvalid
import io.github.kotlinmania.rustlang.alloc.string.RustAllocString
import io.github.kotlinmania.rustlang.alloc.vec.Vec
import io.github.kotlinmania.rustlang.alloc.vec.withCapacity
import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.constptr.add
import io.github.kotlinmania.rustlang.core.ptr.constptr.len
import io.github.kotlinmania.rustlang.core.ptr.constptr.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.mutptr.add
import io.github.kotlinmania.rustlang.core.ptr.mutptr.len
import io.github.kotlinmania.rustlang.core.ptr.mutptr.wrappingSub
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr
import io.github.kotlinmania.rustlang.core.slice.len
import io.github.kotlinmania.rustlang.core.slice.splitAt
import io.github.kotlinmania.rustlang.core.str.fromUtf8Unchecked
import io.github.kotlinmania.rustlang.core.str.len

// Functions for converting between different in-RAM representations of text
// and for quickly checking if the Unicode Bidirectional Algorithm can be
// avoided.
//
// By using slices for output, the functions here seek to enable by-register
// (ALU register or SIMD register as available) operations in order to
// outperform iterator-based conversions available in the Rust standard
// library.
//
// _Note:_ "Latin1" in this module refers to the Unicode range from U+0000 to
// U+00FF, inclusive, and does not refer to the windows-1252 range. This
// in-memory encoding is sometimes used as a storage optimization of text
// when UTF-16 indexing and length semantics are exposed.
//
// The FFI binding for this module are in the
// [encodingCMem crate](https://github.com/hsivonen/encodingCMem).

internal fun likely(b: Boolean): Boolean = b

internal fun unlikely(b: Boolean): Boolean = b

/**
 * Classification of text as Latin1 (all code points are below U+0100),
 * left-to-right with some non-Latin1 characters or as containing at least
 * some right-to-left characters.
 */
public sealed class Latin1Bidi(
    public val value: Int,
) {
    /**
     * Every character is below U+0100.
     */
    public data object Latin1 : Latin1Bidi(0)
    /**
     * There is at least one character that's U+0100 or higher, but there
     * are no right-to-left characters.
     */
    public data object LeftToRight : Latin1Bidi(1)
    /**
     * There is at least one right-to-left character.
     */
    public data object Bidi : Latin1Bidi(2)

    public fun rustEquals(other: Latin1Bidi): Boolean = this == other

    public fun toByte(): Byte = value.toByte()

    public fun toUByte(): UByte = value.toUByte()

    public fun toShort(): Short = value.toShort()

    public fun toUShort(): UShort = value.toUShort()

    public fun toInt(): Int = value

    public fun toUInt(): UInt = value.toUInt()

    public fun toLong(): Long = value.toLong()

    public fun toULong(): ULong = value.toULong()
}

// `as` truncates, so works on 32-bit, too.
public val LATIN1_MASK: Int = 0xFF00FF00FF00FF00uL.toInt()

internal fun isAsciiImpl(buffer: List<UByte>): Boolean {
    var offset = 0
    var accu = 0
    val unitSize = sizeOf<UByte>(typeLayoutT = PrimitiveLayouts.U8)
    val len = buffer.size
    if (len >= ALU_ALIGNMENT / unitSize) {
        if (buffer[0] >= 0x80u.toUByte()) {
            return false
        }
        val src = buffer.asPtr()
        var untilAlignment = ((ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK) / unitSize
        if (untilAlignment + ALU_ALIGNMENT / unitSize <= len) {
            if (untilAlignment != 0) {
                accu = accu or (buffer[offset].toInt())
                offset += 1
                untilAlignment -= 1
                while (untilAlignment != 0) {
                    accu = accu or (buffer[offset].toInt())
                    offset += 1
                    untilAlignment -= 1
                }
                if (accu >= 0x80) {
                    return false
                }
            }
            val lenMinusStride = len - ALU_ALIGNMENT / unitSize
            if (offset + (4 * (ALU_ALIGNMENT / unitSize)) <= len) {
                val lenMinusUnroll = len - (4 * (ALU_ALIGNMENT / unitSize))
                while (true) {
                    val unrollAccu = (PrimitiveLayouts.USIZE32).readNative((((src.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (ALU_ALIGNMENT / unitSize), PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (2 * (ALU_ALIGNMENT / unitSize)), PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (3 * (ALU_ALIGNMENT / unitSize)), PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress)
                    if (unrollAccu and ASCII_MASK != 0) {
                        return false
                    }
                    offset += 4 * (ALU_ALIGNMENT / unitSize)
                    if (offset > lenMinusUnroll) {
                        break
                    }
                }
            }
            while (offset <= lenMinusStride) {
                accu = accu or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress)
                offset += ALU_ALIGNMENT / unitSize
            }
        }
    }
    for (unit in ((buffer).subList(offset, (buffer).size))) {
        accu = accu or (unit.toInt())
    }
    return accu and ASCII_MASK == 0
}

internal fun isBasicLatinImpl(buffer: List<UShort>): Boolean {
    var offset = 0
    var accu = 0
    val unitSize = sizeOf<UShort>(typeLayoutT = PrimitiveLayouts.U16)
    val len = buffer.size
    if (len >= ALU_ALIGNMENT / unitSize) {
        if (buffer[0] >= 0x80u.toUShort()) {
            return false
        }
        val src = buffer.asPtr()
        var untilAlignment = ((ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK) / unitSize
        if (untilAlignment + ALU_ALIGNMENT / unitSize <= len) {
            if (untilAlignment != 0) {
                accu = accu or (buffer[offset].toInt())
                offset += 1
                untilAlignment -= 1
                while (untilAlignment != 0) {
                    accu = accu or (buffer[offset].toInt())
                    offset += 1
                    untilAlignment -= 1
                }
                if (accu >= 0x80) {
                    return false
                }
            }
            val lenMinusStride = len - ALU_ALIGNMENT / unitSize
            if (offset + (4 * (ALU_ALIGNMENT / unitSize)) <= len) {
                val lenMinusUnroll = len - (4 * (ALU_ALIGNMENT / unitSize))
                while (true) {
                    val unrollAccu = (PrimitiveLayouts.USIZE32).readNative((((src.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (ALU_ALIGNMENT / unitSize), PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (2 * (ALU_ALIGNMENT / unitSize)), PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (3 * (ALU_ALIGNMENT / unitSize)), PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress)
                    if (unrollAccu and BASIC_LATIN_MASK != 0) {
                        return false
                    }
                    offset += 4 * (ALU_ALIGNMENT / unitSize)
                    if (offset > lenMinusUnroll) {
                        break
                    }
                }
            }
            while (offset <= lenMinusStride) {
                accu = accu or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress)
                offset += ALU_ALIGNMENT / unitSize
            }
        }
    }
    for (unit in ((buffer).subList(offset, (buffer).size))) {
        accu = accu or (unit.toInt())
    }
    return accu and BASIC_LATIN_MASK == 0
}

internal fun isUtf16Latin1Impl(buffer: List<UShort>): Boolean {
    var offset = 0
    var accu = 0
    val unitSize = sizeOf<UShort>(typeLayoutT = PrimitiveLayouts.U16)
    val len = buffer.size
    if (len >= ALU_ALIGNMENT / unitSize) {
        if (buffer[0] >= 0x100u.toUShort()) {
            return false
        }
        val src = buffer.asPtr()
        var untilAlignment = ((ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK) / unitSize
        if (untilAlignment + ALU_ALIGNMENT / unitSize <= len) {
            if (untilAlignment != 0) {
                accu = accu or (buffer[offset].toInt())
                offset += 1
                untilAlignment -= 1
                while (untilAlignment != 0) {
                    accu = accu or (buffer[offset].toInt())
                    offset += 1
                    untilAlignment -= 1
                }
                if (accu >= 0x100) {
                    return false
                }
            }
            val lenMinusStride = len - ALU_ALIGNMENT / unitSize
            if (offset + (4 * (ALU_ALIGNMENT / unitSize)) <= len) {
                val lenMinusUnroll = len - (4 * (ALU_ALIGNMENT / unitSize))
                while (true) {
                    val unrollAccu = (PrimitiveLayouts.USIZE32).readNative((((src.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (ALU_ALIGNMENT / unitSize), PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (2 * (ALU_ALIGNMENT / unitSize)), PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset + (3 * (ALU_ALIGNMENT / unitSize)), PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress)
                    if (unrollAccu and LATIN1_MASK != 0) {
                        return false
                    }
                    offset += 4 * (ALU_ALIGNMENT / unitSize)
                    if (offset > lenMinusUnroll) {
                        break
                    }
                }
            }
            while (offset <= lenMinusStride) {
                accu = accu or (PrimitiveLayouts.USIZE32).readNative((((src.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress)
                offset += ALU_ALIGNMENT / unitSize
            }
        }
    }
    for (unit in ((buffer).subList(offset, (buffer).size))) {
        accu = accu or (unit.toInt())
    }
    return accu and LATIN1_MASK == 0
}

internal fun utf16ValidUpToImpl(buffer: List<UShort>): Int {
    val (upTo, _) = utf16ValidUpToAlu(buffer)
    return upTo
}

/**
 * The second return value is true iff the last code unit of the slice was
 * reached and turned out to be a low surrogate that is part of a valid pair.
 */
internal fun utf16ValidUpToAlu(buffer: List<UShort>): Pair<Int, Boolean> {
    val len = buffer.size
    if (len == 0) {
        return Pair(0, false)
    }
    var offset = 0
    while (true) {
        val unit = buffer[offset]
        val next = offset + 1
        val unitMinusSurrogateStart = unit.wrappingSub(0xD800u.toUShort())
        if (unitMinusSurrogateStart > (0xDFFFu.toUShort() - 0xD800u.toUShort())) {
            // Not a surrogate
            offset = next
            if (offset == len) {
                return Pair(offset, false)
            }
            continue
        }
        if (unitMinusSurrogateStart <= (0xDBFFu.toUShort() - 0xD800u.toUShort())) {
            // high surrogate
            if (next < len) {
                val second = buffer[next]
                val secondMinusLowSurrogateStart = second.wrappingSub(0xDC00u.toUShort())
                if (secondMinusLowSurrogateStart <= (0xDFFFu.toUShort() - 0xDC00u.toUShort())) {
                    // The next code unit is a low surrogate. Advance position.
                    offset = next + 1
                    if (offset == len) {
                        return Pair(offset, true)
                    }
                    continue
                }
                // The next code unit is not a low surrogate. Don't advance
                // position and treat the high surrogate as unpaired.
                // fall through
            }
            // Unpaired, fall through
        }
        // Unpaired surrogate
        return Pair(offset, false)
    }
}

internal fun isStrLatin1Impl(buffer: String): Int? {
    var bytes = buffer.encodeToByteArray().map { it.toUByte() }
    var total = 0
    while (true) {
        when (val matchVal = validateAscii(bytes)) {
            null -> {
                return null
            }
            else -> {
                val byte = matchVal.first
                val offset = matchVal.second
                total += offset
                if (byte > 0xC3u.toUByte()) {
                    return total
                }
                bytes = ((bytes).subList(offset + 2, (bytes).size))
                total += 2
            }
        }
    }
}

internal fun isUtf8Latin1Impl(buffer: List<UByte>): Int? {
    var bytes = buffer
    var total = 0
    while (true) {
        when (val matchVal = validateAscii(bytes)) {
            null -> {
                return null
            }
            else -> {
                val byte = matchVal.first
                val offset = matchVal.second
                total += offset
                if (inInclusiveRange8(byte, 0xC2u.toUByte(), 0xC3u.toUByte())) {
                    val next = offset + 1
                    if (next == bytes.size) {
                        return total
                    }
                    if (bytes[next] and 0xC0u.toUByte() != 0x80u.toUByte()) {
                        return total
                    }
                    bytes = ((bytes).subList(offset + 2, (bytes).size))
                    total += 2
                } else {
                    return total
                }
            }
        }
    }
}

internal fun isUtf16BidiImpl(buffer: List<UShort>): Boolean {
    for (u in buffer) {
        if (isUtf16CodeUnitBidi(u)) {
            return true
        }
    }
    return false
}

internal fun checkUtf16ForLatin1AndBidiImpl(buffer: List<UShort>): Latin1Bidi {
    var offset = 0
    val len = buffer.size
    if (len >= ALU_ALIGNMENT / 2) {
        val src = buffer.asPtr()
        var untilAlignment = ((ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK) / 2
        if (untilAlignment + ALU_ALIGNMENT / 2 <= len) {
            while (untilAlignment != 0) {
                if (buffer[offset] > 0xFFu.toUShort()) {
                    if (isUtf16BidiImpl(((buffer).subList(offset, (buffer).size)))) {
                        return Latin1Bidi.Bidi
                    }
                    return Latin1Bidi.LeftToRight
                }
                offset += 1
                untilAlignment -= 1
            }
            val lenMinusStride = len - ALU_ALIGNMENT / 2
            while (true) {
                if ((PrimitiveLayouts.USIZE32).readNative((((src.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })).rawAddress) and LATIN1_MASK != 0) {
                    if (isUtf16BidiImpl(((buffer).subList(offset, (buffer).size)))) {
                        return Latin1Bidi.Bidi
                    }
                    return Latin1Bidi.LeftToRight
                }
                offset += ALU_ALIGNMENT / 2
                if (offset > lenMinusStride) {
                    break
                }
            }
        }
    }
    val iter = ArrayDeque((((buffer).subList(offset, (buffer).size))))
    while (true) {
        when (val matchVal = iter.removeFirstOrNull()) {
            null -> {
                return Latin1Bidi.Latin1
            }
            else -> {
                val u = matchVal
                if (u > 0xFFu.toUShort()) {
                    var innerU = u
                    while (true) {
                        if (isUtf16CodeUnitBidi(innerU)) {
                            return Latin1Bidi.Bidi
                        }
                        when (val matchVal1 = iter.removeFirstOrNull()) {
                            null -> {
                                return Latin1Bidi.LeftToRight
                            }
                            else -> {
                                val codeUnit = matchVal1
                                innerU = codeUnit
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Checks whether the buffer is all-ASCII.
 *
 * May read the entire buffer even if it isn't all-ASCII. (I.e. the function
 * is not guaranteed to fail fast.)
 */
public fun isAscii(buffer: List<UByte>): Boolean = isAsciiImpl(buffer)

/**
 * Checks whether the buffer is all-Basic Latin (i.e. UTF-16 representing
 * only ASCII characters).
 *
 * May read the entire buffer even if it isn't all-ASCII. (I.e. the function
 * is not guaranteed to fail fast.)
 */
public fun isBasicLatin(buffer: List<UShort>): Boolean = isBasicLatinImpl(buffer)

/**
 * Checks whether the buffer is valid UTF-8 representing only code points
 * less than or equal to U+00FF.
 *
 * Fails fast. (I.e. returns before having read the whole buffer if UTF-8
 * invalidity or code points above U+00FF are discovered.
 */
public fun isUtf8Latin1(buffer: List<UByte>): Boolean = isUtf8Latin1Impl(buffer) == null

/**
 * Checks whether the buffer represents only code points less than or equal
 * to U+00FF.
 *
 * Fails fast. (I.e. returns before having read the whole buffer if code
 * points above U+00FF are discovered.
 */
public fun isStrLatin1(buffer: String): Boolean = isStrLatin1Impl(buffer.asStr()) == null

/**
 * Checks whether the buffer represents only code point less than or equal
 * to U+00FF.
 *
 * May read the entire buffer even if it isn't all-Latin1. (I.e. the function
 * is not guaranteed to fail fast.)
 */
public fun isUtf16Latin1(buffer: List<UShort>): Boolean = isUtf16Latin1Impl(buffer)

/**
 * Checks whether a potentially-invalid UTF-8 buffer contains code points
 * that trigger right-to-left processing.
 *
 * The check is done on a Unicode block basis without regard to assigned
 * vs. unassigned code points in the block. Hebrew presentation forms in
 * the Alphabetic Presentation Forms block are treated as if they formed
 * a block on their own (i.e. it treated as right-to-left). Additionally,
 * the four RIGHT-TO-LEFT FOO controls in General Punctuation are checked
 * for. Control characters that are technically bidi controls but do not
 * cause right-to-left behavior without the presence of right-to-left
 * characters or right-to-left controls are not checked for. As a special
 * case, U+FEFF is excluded from Arabic Presentation Forms-B.
 *
 * Returns `true` if the input is invalid UTF-8 or the input contains an
 * RTL character. Returns `false` if the input is valid UTF-8 and contains
 * no RTL characters.
 */
public fun isUtf8Bidi(buffer: List<UByte>): Boolean {
    // As of rustc 1.25.0-nightly (73ac5d6a8 2018-01-11), this is faster
    // than UTF-8 validation followed by `isStrBidi()` for German,
    // Russian and Japanese. However, this is considerably slower for Thai.
    // Chances are that the compiler makes some branch predictions that are
    // unfortunate for Thai. Not spending the time to manually optimize
    // further at this time, since it's unclear if this variant even has
    // use cases. However, this is worth revisiting once Rust gets the
    // ability to annotate relative priorities of match arms.
    // U+058F: D6 8F
    // U+0590: D6 90
    // U+08FF: E0 A3 BF
    // U+0900: E0 A4 80
    //
    // U+200F: E2 80 8F
    // U+202B: E2 80 AB
    // U+202E: E2 80 AE
    // U+2067: E2 81 A7
    //
    // U+FB1C: EF AC 9C
    // U+FB1D: EF AC 9D
    // U+FDFF: EF B7 BF
    // U+FE00: EF B8 80
    //
    // U+FE6F: EF B9 AF
    // U+FE70: EF B9 B0
    // U+FEFE: EF BB BE
    // U+FEFF: EF BB BF
    //
    // U+107FF: F0 90 9F BF
    // U+10800: F0 90 A0 80
    // U+10FFF: F0 90 BF BF
    // U+11000: F0 91 80 80
    //
    // U+1E7FF: F0 9E 9F BF
    // U+1E800: F0 9E A0 80
    // U+1EFFF: F0 9E BF BF
    // U+1F000: F0 9F 80 80
    var src = buffer
    while (true) {
        when (val matchVal = validateAscii(src)) {
            null -> {
                return false
            }
            else -> {
                var byte = matchVal.first
                var read = matchVal.second
                // Check for the longest sequence to avoid checking twice for the
                // multi-byte sequences.
                if (read + 4 <= src.size) {
                    while (true) {
                        // At this point, `byte` is not included in `read`.
                        when (byte) {
                            in 0u.toUByte()..0x7Fu.toUByte() -> {
                                // ASCII: go back to SIMD.
                                read += 1
                                src = ((src).subList(read, (src).size))
                                continue
                            }
                            in 0xC2u.toUByte()..0xD5u.toUByte() -> {
                                // Two-byte
                                val second = (src[read + 1])
                                if (!inInclusiveRange8(second, 0x80u.toUByte(), 0xBFu.toUByte())) {
                                    return true
                                }
                                read += 2
                            }
                            0xD6u.toUByte() -> {
                                // Two-byte
                                val second1 = (src[read + 1])
                                if (!inInclusiveRange8(second1, 0x80u.toUByte(), 0xBFu.toUByte())) {
                                    return true
                                }
                                // Note consider folding the above and below checks
                                if (second1 > 0x8Fu.toUByte()) {
                                    return true
                                }
                                read += 2
                            }
                            // two-byte starting with 0xD7 and above is bidi
                            0xE1u.toUByte(), in 0xE3u.toUByte()..0xECu.toUByte(), 0xEEu.toUByte() -> {
                                // Three-byte normal
                                val second2 = (src[read + 1])
                                val third = (src[read + 2])
                                if (((UTF8_DATA.table[second2.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                                    return true
                                }
                                read += 3
                            }
                            0xE2u.toUByte() -> {
                                // Three-byte normal, potentially bidi
                                val second3 = (src[read + 1])
                                val third1 = (src[read + 2])
                                if (((UTF8_DATA.table[second3.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third1.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                                    return true
                                }
                                if (second3 == 0x80u.toUByte()) {
                                    if (third1 == 0x8Fu.toUByte() || third1 == 0xABu.toUByte() || third1 == 0xAEu.toUByte()) {
                                        return true
                                    }
                                } else if (second3 == 0x81u.toUByte()) {
                                    if (third1 == 0xA7u.toUByte()) {
                                        return true
                                    }
                                }
                                read += 3
                            }
                            0xEFu.toUByte() -> {
                                // Three-byte normal, potentially bidi
                                val second4 = (src[read + 1])
                                val third2 = (src[read + 2])
                                if (((UTF8_DATA.table[second4.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third2.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                                    return true
                                }
                                if (inInclusiveRange8(second4, 0xACu.toUByte(), 0xB7u.toUByte())) {
                                    if (second4 == 0xACu.toUByte()) {
                                        if (third2 > 0x9Cu.toUByte()) {
                                            return true
                                        }
                                    } else {
                                        return true
                                    }
                                } else if (inInclusiveRange8(second4, 0xB9u.toUByte(), 0xBBu.toUByte())) {
                                    if (second4 == 0xB9u.toUByte()) {
                                        if (third2 > 0xAFu.toUByte()) {
                                            return true
                                        }
                                    } else if (second4 == 0xBBu.toUByte()) {
                                        if (third2 != 0xBFu.toUByte()) {
                                            return true
                                        }
                                    } else {
                                        return true
                                    }
                                }
                                read += 3
                            }
                            0xE0u.toUByte() -> {
                                // Three-byte special lower bound, potentially bidi
                                val second5 = (src[read + 1])
                                val third3 = (src[read + 2])
                                if (((UTF8_DATA.table[second5.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third3.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                                    return true
                                }
                                // Note can this be folded into the above validity check
                                if (second5 < 0xA4u.toUByte()) {
                                    return true
                                }
                                read += 3
                            }
                            0xEDu.toUByte() -> {
                                // Three-byte special upper bound
                                val second6 = (src[read + 1])
                                val third4 = (src[read + 2])
                                if (((UTF8_DATA.table[second6.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third4.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                                    return true
                                }
                                read += 3
                            }
                            in 0xF1u.toUByte()..0xF4u.toUByte() -> {
                                // Four-byte normal
                                val second7 = (src[read + 1])
                                val third5 = (src[read + 2])
                                val fourth = (src[read + 3])
                                if (((UTF8_DATA.table[second7.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])).toUShort() or ((third5.toUInt() shr 6).toUByte()).toUShort() or (((fourth and 0xC0u.toUByte()).toUShort().toUInt() shl 2).toUShort())) != 0x202u.toUShort()) {
                                    return true
                                }
                                read += 4
                            }
                            0xF0u.toUByte() -> {
                                // Four-byte special lower bound, potentially bidi
                                val second8 = (src[read + 1])
                                val third6 = (src[read + 2])
                                val fourth1 = (src[read + 3])
                                if (((UTF8_DATA.table[second8.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])).toUShort() or ((third6.toUInt() shr 6).toUByte()).toUShort() or (((fourth1 and 0xC0u.toUByte()).toUShort().toUInt() shl 2).toUShort())) != 0x202u.toUShort()) {
                                    return true
                                }
                                if (unlikely(second8 == 0x90u.toUByte() || second8 == 0x9Eu.toUByte())) {
                                    val third7 = src[read + 2]
                                    if (third7 >= 0xA0u.toUByte()) {
                                        return true
                                    }
                                }
                                read += 4
                            }
                            else -> {
                                // Invalid lead or bidi-only lead
                                return true
                            }
                        }
                        if (read + 4 > src.size) {
                            if (read == src.size) {
                                return false
                            }
                            byte = src[read]
                            break
                        }
                        byte = src[read]
                        continue
                    }
                }
                // We can't have a complete 4-byte sequence, but we could still have
                // a complete shorter sequence.
                // At this point, `byte` is not included in `read`.
                when (byte) {
                    in 0u.toUByte()..0x7Fu.toUByte() -> {
                        // ASCII: go back to SIMD.
                        read += 1
                        src = ((src).subList(read, (src).size))
                        continue
                    }
                    in 0xC2u.toUByte()..0xD5u.toUByte() -> {
                        // Two-byte
                        val newRead = read + 2
                        if (newRead > src.size) {
                            return true
                        }
                        val second9 = (src[read + 1])
                        if (!inInclusiveRange8(second9, 0x80u.toUByte(), 0xBFu.toUByte())) {
                            return true
                        }
                        read = newRead
                        // We need to deal with the case where we came here with 3 bytes
                        // left, so we need to take a look at the last one.
                        src = ((src).subList(read, (src).size))
                        continue
                    }
                    0xD6u.toUByte() -> {
                        // Two-byte, potentially bidi
                        val newRead1 = read + 2
                        if (newRead1 > src.size) {
                            return true
                        }
                        val second10 = (src[read + 1])
                        if (!inInclusiveRange8(second10, 0x80u.toUByte(), 0xBFu.toUByte())) {
                            return true
                        }
                        // Note consider folding the above and below checks
                        if (second10 > 0x8Fu.toUByte()) {
                            return true
                        }
                        read = newRead1
                        // We need to deal with the case where we came here with 3 bytes
                        // left, so we need to take a look at the last one.
                        src = ((src).subList(read, (src).size))
                        continue
                    }
                    // two-byte starting with 0xD7 and above is bidi
                    0xE1u.toUByte(), in 0xE3u.toUByte()..0xECu.toUByte(), 0xEEu.toUByte() -> {
                        // Three-byte normal
                        val newRead2 = read + 3
                        if (newRead2 > src.size) {
                            return true
                        }
                        val second11 = (src[read + 1])
                        val third8 = (src[read + 2])
                        if (((UTF8_DATA.table[second11.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third8.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                            return true
                        }
                    }
                    0xE2u.toUByte() -> {
                        // Three-byte normal, potentially bidi
                        val newRead3 = read + 3
                        if (newRead3 > src.size) {
                            return true
                        }
                        val second12 = (src[read + 1])
                        val third9 = (src[read + 2])
                        if (((UTF8_DATA.table[second12.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third9.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                            return true
                        }
                        if (second12 == 0x80u.toUByte()) {
                            if (third9 == 0x8Fu.toUByte() || third9 == 0xABu.toUByte() || third9 == 0xAEu.toUByte()) {
                                return true
                            }
                        } else if (second12 == 0x81u.toUByte()) {
                            if (third9 == 0xA7u.toUByte()) {
                                return true
                            }
                        }
                    }
                    0xEFu.toUByte() -> {
                        // Three-byte normal, potentially bidi
                        val newRead4 = read + 3
                        if (newRead4 > src.size) {
                            return true
                        }
                        val second13 = (src[read + 1])
                        val third10 = (src[read + 2])
                        if (((UTF8_DATA.table[second13.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third10.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                            return true
                        }
                        if (inInclusiveRange8(second13, 0xACu.toUByte(), 0xB7u.toUByte())) {
                            if (second13 == 0xACu.toUByte()) {
                                if (third10 > 0x9Cu.toUByte()) {
                                    return true
                                }
                            } else {
                                return true
                            }
                        } else if (inInclusiveRange8(second13, 0xB9u.toUByte(), 0xBBu.toUByte())) {
                            if (second13 == 0xB9u.toUByte()) {
                                if (third10 > 0xAFu.toUByte()) {
                                    return true
                                }
                            } else if (second13 == 0xBBu.toUByte()) {
                                if (third10 != 0xBFu.toUByte()) {
                                    return true
                                }
                            } else {
                                return true
                            }
                        }
                    }
                    0xE0u.toUByte() -> {
                        // Three-byte special lower bound, potentially bidi
                        val newRead5 = read + 3
                        if (newRead5 > src.size) {
                            return true
                        }
                        val second14 = (src[read + 1])
                        val third11 = (src[read + 2])
                        if (((UTF8_DATA.table[second14.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third11.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                            return true
                        }
                        // Note can this be folded into the above validity check
                        if (second14 < 0xA4u.toUByte()) {
                            return true
                        }
                    }
                    0xEDu.toUByte() -> {
                        // Three-byte special upper bound
                        val newRead6 = read + 3
                        if (newRead6 > src.size) {
                            return true
                        }
                        val second15 = (src[read + 1])
                        val third12 = (src[read + 2])
                        if (((UTF8_DATA.table[second15.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third12.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                            return true
                        }
                    }
                    else -> {
                        // Invalid lead, 4-byte lead or 2-byte bidi-only lead
                        return true
                    }
                }
                return false
            }
        }
    }
}

/**
 * Checks whether a valid UTF-8 buffer contains code points that trigger
 * right-to-left processing.
 *
 * The check is done on a Unicode block basis without regard to assigned
 * vs. unassigned code points in the block. Hebrew presentation forms in
 * the Alphabetic Presentation Forms block are treated as if they formed
 * a block on their own (i.e. it treated as right-to-left). Additionally,
 * the four RIGHT-TO-LEFT FOO controls in General Punctuation are checked
 * for. Control characters that are technically bidi controls but do not
 * cause right-to-left behavior without the presence of right-to-left
 * characters or right-to-left controls are not checked for. As a special
 * case, U+FEFF is excluded from Arabic Presentation Forms-B.
 */
public fun isStrBidi(buffer: String): Boolean {
    // U+058F: D6 8F
    // U+0590: D6 90
    // U+08FF: E0 A3 BF
    // U+0900: E0 A4 80
    //
    // U+200F: E2 80 8F
    // U+202B: E2 80 AB
    // U+202E: E2 80 AE
    // U+2067: E2 81 A7
    //
    // U+FB1C: EF AC 9C
    // U+FB1D: EF AC 9D
    // U+FDFF: EF B7 BF
    // U+FE00: EF B8 80
    //
    // U+FE6F: EF B9 AF
    // U+FE70: EF B9 B0
    // U+FEFE: EF BB BE
    // U+FEFF: EF BB BF
    //
    // U+107FF: F0 90 9F BF
    // U+10800: F0 90 A0 80
    // U+10FFF: F0 90 BF BF
    // U+11000: F0 91 80 80
    //
    // U+1E7FF: F0 9E 9F BF
    // U+1E800: F0 9E A0 80
    // U+1EFFF: F0 9E BF BF
    // U+1F000: F0 9F 80 80
    var bytes = buffer.encodeToByteArray().map { it.toUByte() }
    while (true) {
        // Note: Instead of just validating ASCII using SIMD, use SIMD
        // to check for non-ASCII lead bytes, too, to quickly conclude
        // that the vector consist entirely of CJK and below-Hebrew
        // code points.
        // Unfortunately, scripts above Arabic but below CJK share
        // lead bytes with RTL.
        when (val matchVal = validateAscii(bytes)) {
            null -> {
                return false
            }
            else -> {
                var byte = matchVal.first
                var read = matchVal.second
                while (true) {
                    // At this point, `byte` is not included in `read`.
                    if (byte < 0xE0u.toUByte()) {
                        if (byte >= 0x80u.toUByte()) {
                            // Two-byte
                            // Adding `unlikely` here improved throughput on
                            // Russian plain text by 33%!
                            if (unlikely(byte >= 0xD6u.toUByte())) {
                                if (byte == 0xD6u.toUByte()) {
                                    val second = bytes[read + 1]
                                    if (second > 0x8Fu.toUByte()) {
                                        return true
                                    }
                                } else {
                                    return true
                                }
                            }
                            read += 2
                        } else {
                            // ASCII: write and go back to SIMD.
                            read += 1
                            // Intuitively, we should go back to the outer loop only
                            // if byte is 0x30 or above, so as to avoid trashing on
                            // ASCII space, comma and period in non-Latin context.
                            // However, the extra branch seems to cost more than it's
                            // worth.
                            bytes = ((bytes).subList(read, (bytes).size))
                            continue
                        }
                    } else if (byte < 0xF0u.toUByte()) {
                        // Three-byte
                        if (unlikely(!inInclusiveRange8(byte, 0xE3u.toUByte(), 0xEEu.toUByte()) && byte != 0xE1u.toUByte())) {
                            val second1 = bytes[read + 1]
                            if (byte == 0xE0u.toUByte()) {
                                if (second1 < 0xA4u.toUByte()) {
                                    return true
                                }
                            } else if (byte == 0xE2u.toUByte()) {
                                val third = bytes[read + 2]
                                if (second1 == 0x80u.toUByte()) {
                                    if (third == 0x8Fu.toUByte() || third == 0xABu.toUByte() || third == 0xAEu.toUByte()) {
                                        return true
                                    }
                                } else if (second1 == 0x81u.toUByte()) {
                                    if (third == 0xA7u.toUByte()) {
                                        return true
                                    }
                                }
                            } else {
                                check(byte == 0xEFu.toUByte())
                                if (inInclusiveRange8(second1, 0xACu.toUByte(), 0xB7u.toUByte())) {
                                    if (second1 == 0xACu.toUByte()) {
                                        val third1 = bytes[read + 2]
                                        if (third1 > 0x9Cu.toUByte()) {
                                            return true
                                        }
                                    } else {
                                        return true
                                    }
                                } else if (inInclusiveRange8(second1, 0xB9u.toUByte(), 0xBBu.toUByte())) {
                                    if (second1 == 0xB9u.toUByte()) {
                                        val third2 = bytes[read + 2]
                                        if (third2 > 0xAFu.toUByte()) {
                                            return true
                                        }
                                    } else if (second1 == 0xBBu.toUByte()) {
                                        val third3 = bytes[read + 2]
                                        if (third3 != 0xBFu.toUByte()) {
                                            return true
                                        }
                                    } else {
                                        return true
                                    }
                                }
                            }
                        }
                        read += 3
                    } else {
                        // Four-byte
                        val second2 = bytes[read + 1]
                        if (unlikely(byte == 0xF0u.toUByte() && (second2 == 0x90u.toUByte() || second2 == 0x9Eu.toUByte()))) {
                            val third4 = bytes[read + 2]
                            if (third4 >= 0xA0u.toUByte()) {
                                return true
                            }
                        }
                        read += 4
                    }
                    // The comparison is always < or == and never >, but including
                    // > here to let the compiler assume that < is true if this
                    // comparison is false.
                    if (read >= bytes.size) {
                        return false
                    }
                    byte = bytes[read]
                    continue
                }
            }
        }
    }
}

/**
 * Checks whether a UTF-16 buffer contains code points that trigger
 * right-to-left processing.
 *
 * The check is done on a Unicode block basis without regard to assigned
 * vs. unassigned code points in the block. Hebrew presentation forms in
 * the Alphabetic Presentation Forms block are treated as if they formed
 * a block on their own (i.e. it treated as right-to-left). Additionally,
 * the four RIGHT-TO-LEFT FOO controls in General Punctuation are checked
 * for. Control characters that are technically bidi controls but do not
 * cause right-to-left behavior without the presence of right-to-left
 * characters or right-to-left controls are not checked for. As a special
 * case, U+FEFF is excluded from Arabic Presentation Forms-B.
 *
 * Returns `true` if the input contains an RTL character or an unpaired
 * high surrogate that could be the high half of an RTL character.
 * Returns `false` if the input contains neither RTL characters nor
 * unpaired high surrogates that could be higher halves of RTL characters.
 */
public fun isUtf16Bidi(buffer: List<UShort>): Boolean = isUtf16BidiImpl(buffer)

/**
 * Checks whether a scalar value triggers right-to-left processing.
 *
 * The check is done on a Unicode block basis without regard to assigned
 * vs. unassigned code points in the block. Hebrew presentation forms in
 * the Alphabetic Presentation Forms block are treated as if they formed
 * a block on their own (i.e. it treated as right-to-left). Additionally,
 * the four RIGHT-TO-LEFT FOO controls in General Punctuation are checked
 * for. Control characters that are technically bidi controls but do not
 * cause right-to-left behavior without the presence of right-to-left
 * characters or right-to-left controls are not checked for. As a special
 * case, U+FEFF is excluded from Arabic Presentation Forms-B.
 */
public fun isCharBidi(c: Char): Boolean {
    // Controls:
    // Every control with RIGHT-TO-LEFT in its name in
    // https://www.unicode.org/charts/PDF/U2000.pdf
    // U+200F RLM
    // U+202B RLE
    // U+202E RLO
    // U+2067 RLI
    //
    // BMP RTL:
    // https://www.unicode.org/roadmaps/bmp/
    // U+0590...U+08FF
    // U+FB1D...U+FDFF Hebrew presentation forms and
    // Arabic Presentation Forms A
    // U+FE70...U+FEFE Arabic Presentation Forms B (excl. BOM)
    //
    // Supplementary RTL:
    // https://www.unicode.org/roadmaps/smp/
    // U+10800...U+10FFF (Lead surrogate U+D802 or U+D803)
    // U+1E800...U+1EFFF (Lead surrogate U+D83A or U+D83B)
    val codePoint = UInt.from(c)
    if (codePoint < 0x0590u) {
        // Below Hebrew
        return false
    }
    if (inRange32(codePoint, 0x0900u, 0xFB1Du)) {
        // Above Arabic Extended-A and below Hebrew presentation forms
        if (inInclusiveRange32(codePoint, 0x200Fu, 0x2067u)) {
            // In the range that contains the RTL controls
            return codePoint == 0x200Fu || codePoint == 0x202Bu || codePoint == 0x202Eu || codePoint == 0x2067u
        }
        return false
    }
    if (codePoint > 0x1EFFFu) {
        // Above second astral RTL. (Emoji is here.)
        return false
    }
    if (inRange32(codePoint, 0x11000u, 0x1E800u)) {
        // Between astral RTL blocks
        return false
    }
    if (inRange32(codePoint, 0xFEFFu, 0x10800u)) {
        // Above Arabic Presentations Forms B (excl. BOM) and below first
        // astral RTL
        return false
    }
    if (inRange32(codePoint, 0xFE00u, 0xFE70u)) {
        // Between Arabic Presentations Forms
        return false
    }
    return true
}

/**
 * Checks whether a UTF-16 code unit triggers right-to-left processing.
 *
 * The check is done on a Unicode block basis without regard to assigned
 * vs. unassigned code points in the block. Hebrew presentation forms in
 * the Alphabetic Presentation Forms block are treated as if they formed
 * a block on their own (i.e. it treated as right-to-left). Additionally,
 * the four RIGHT-TO-LEFT FOO controls in General Punctuation are checked
 * for. Control characters that are technically bidi controls but do not
 * cause right-to-left behavior without the presence of right-to-left
 * characters or right-to-left controls are not checked for. As a special
 * case, U+FEFF is excluded from Arabic Presentation Forms-B.
 *
 * Since supplementary-plane right-to-left blocks are identifiable from the
 * high surrogate without examining the low surrogate, this function returns
 * `true` for such high surrogates making the function suitable for handling
 * supplementary-plane text without decoding surrogate pairs to scalar
 * values. Obviously, such high surrogates are then reported as right-to-left
 * even if actually unpaired.
 */
public fun isUtf16CodeUnitBidi(u: UShort): Boolean {
    if (u < 0x0590u.toUShort()) {
        // Below Hebrew
        return false
    }
    if (inRange16(u, 0x0900u.toUShort(), 0xD802u.toUShort())) {
        // Above Arabic Extended-A and below first RTL surrogate
        if (inInclusiveRange16(u, 0x200Fu.toUShort(), 0x2067u.toUShort())) {
            // In the range that contains the RTL controls
            return u == 0x200Fu.toUShort() || u == 0x202Bu.toUShort() || u == 0x202Eu.toUShort() || u == 0x2067u.toUShort()
        }
        return false
    }
    if (inRange16(u, 0xD83Cu.toUShort(), 0xFB1Du.toUShort())) {
        // Between astral RTL high surrogates and Hebrew presentation forms
        // (Emoji is here)
        return false
    }
    if (inRange16(u, 0xD804u.toUShort(), 0xD83Au.toUShort())) {
        // Between RTL high surragates
        return false
    }
    if (u > 0xFEFEu.toUShort()) {
        // Above Arabic Presentation Forms (excl. BOM)
        return false
    }
    if (inRange16(u, 0xFE00u.toUShort(), 0xFE70u.toUShort())) {
        // Between Arabic Presentations Forms
        return false
    }
    return true
}

/**
 * Checks whether a potentially invalid UTF-8 buffer contains code points
 * that trigger right-to-left processing or is all-Latin1.
 *
 * Possibly more efficient than performing the checks separately.
 *
 * Returns `Latin1Bidi.Latin1` if `isUtf8Latin1()` would return `true`.
 * Otherwise, returns `Latin1Bidi.Bidi` if `isUtf8Bidi()` would return
 * `true`. Otherwise, returns `Latin1Bidi.LeftToRight`.
 */
public fun checkUtf8ForLatin1AndBidi(buffer: List<UByte>): Latin1Bidi =
    when (val matchVal = isUtf8Latin1Impl(buffer)) {
        null -> {
            Latin1Bidi.Latin1
        }
        else -> {
            val offset = matchVal
            if (isUtf8Bidi(((buffer).subList(offset, (buffer).size)))) {
                Latin1Bidi.Bidi
            } else {
                Latin1Bidi.LeftToRight
            }
        }
    }

/**
 * Checks whether a valid UTF-8 buffer contains code points
 * that trigger right-to-left processing or is all-Latin1.
 *
 * Possibly more efficient than performing the checks separately.
 *
 * Returns `Latin1Bidi.Latin1` if `isStrLatin1()` would return `true`.
 * Otherwise, returns `Latin1Bidi.Bidi` if `isStrBidi()` would return
 * `true`. Otherwise, returns `Latin1Bidi.LeftToRight`.
 */
public fun checkStrForLatin1AndBidi(buffer: String): Latin1Bidi {
    // The transition from the latin1 check to the bidi check isn't
    // optimal but not tweaking it to perfection today.
    return when (val matchVal = isStrLatin1Impl(buffer.asStr())) {
        null -> {
            Latin1Bidi.Latin1
        }
        else -> {
            val offset = matchVal
            if (isStrBidi(buffer.substring(offset).asStr())) {
                Latin1Bidi.Bidi
            } else {
                Latin1Bidi.LeftToRight
            }
        }
    }
}

/**
 * Checks whether a potentially invalid UTF-16 buffer contains code points
 * that trigger right-to-left processing or is all-Latin1.
 *
 * Possibly more efficient than performing the checks separately.
 *
 * Returns `Latin1Bidi.Latin1` if `isUtf16Latin1()` would return `true`.
 * Otherwise, returns `Latin1Bidi.Bidi` if `isUtf16Bidi()` would return
 * `true`. Otherwise, returns `Latin1Bidi.LeftToRight`.
 */
public fun checkUtf16ForLatin1AndBidi(buffer: List<UShort>): Latin1Bidi = checkUtf16ForLatin1AndBidiImpl(buffer)

/**
 * Converts potentially-invalid UTF-8 to valid UTF-16 with errors replaced
 * with the REPLACEMENT CHARACTER.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer _plus one_.
 *
 * Returns the number of `UShort`s written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun convertUtf8ToUtf16(src: List<UByte>, dst: MutableList<UShort>): Int {
    // Note: Can the requirement for dst to be at least one unit longer
    // be eliminated?
    check(dst.size > src.size)
    val decoder = Utf8Decoder.newInner()
    var totalRead = 0
    var totalWritten = 0
    while (true) {
        val (result, read, written) = decoder.decodeToUtf16Raw(((src).subList(totalRead, (src).size)), dst.subList(totalWritten, dst.size), true)
        totalRead += read
        totalWritten += written
        when (result) {
            DecoderResult.InputEmpty -> {
                return totalWritten
            }
            DecoderResult.OutputFull -> {
                error("The assert at the top of the function should have caught this.")
            }
            is DecoderResult.Malformed -> {
                // There should always be space for the U+FFFD, because
                // otherwise we'd have gotten OutputFull already.
                dst[totalWritten] = 0xFFFDu.toUShort()
                totalWritten += 1
            }
        }
    }
}

/**
 * Converts valid UTF-8 to valid UTF-16.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer.
 *
 * Returns the number of `UShort`s written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun convertStrToUtf16(src: String, dst: MutableList<UShort>): Int {
    check(dst.size >= src.length) { "Destination must not be shorter than the source." }
    val bytes = src.encodeToByteArray().map { it.toUByte() }
    var read = 0
    var written = 0
    while (true) {
        var byte = run {
            val srcRemaining = ((bytes).subList(read, (bytes).size))
            val dstRemaining = dst.subList(written, dst.size)
            val length = srcRemaining.size
            when (val matchVal = asciiToBasicLatin(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    written += length
                    return written
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    read += consumed
                    written += consumed
                    nonAscii
                }
            }
        }
        while (true) {
            // At this point, `byte` is not included in `read`.
            if (byte < 0xE0) {
                if (byte >= 0x80) {
                    // Two-byte
                    val second = (bytes[read + 1])
                    val point = (((UShort.from(byte) and 0x1Fu.toUShort()).toUInt() shl 6).toUShort()) or (second.toUShort() and 0x3Fu.toUShort())
                    (dst[written]) = point
                    read += 2
                    written += 1
                } else {
                    // ASCII: write and go back to SIMD.
                    (dst[written]) = UShort.from(byte)
                    read += 1
                    written += 1
                    // Intuitively, we should go back to the outer loop only
                    // if byte is 0x30 or above, so as to avoid trashing on
                    // ASCII space, comma and period in non-Latin context.
                    // However, the extra branch seems to cost more than it's
                    // worth.
                    continue
                }
            } else if (byte < 0xF0) {
                // Three-byte
                val second1 = (bytes[read + 1])
                val third = (bytes[read + 2])
                val point1 = (((UShort.from(byte) and 0xFu.toUShort()).toUInt() shl 12).toUShort()) or (((second1.toUShort() and 0x3Fu.toUShort()).toUInt() shl 6).toUShort()) or (third.toUShort() and 0x3Fu.toUShort())
                (dst[written]) = point1
                read += 3
                written += 1
            } else {
                // Four-byte
                val second2 = (bytes[read + 1])
                val third1 = (bytes[read + 2])
                val fourth = (bytes[read + 3])
                val point2 = ((UInt.from(byte) and 0x7u) shl 18) or ((second2.toUInt() and 0x3Fu) shl 12) or ((third1.toUInt() and 0x3Fu) shl 6) or (fourth.toUInt() and 0x3Fu)
                (dst[written]) = (0xD7C0u + (point2 shr 10)).toUShort()
                (dst[written + 1]) = (0xDC00u + (point2 and 0x3FFu)).toUShort()
                read += 4
                written += 2
            }
            // The comparison is always < or == and never >, but including
            // > here to let the compiler assume that < is true if this
            // comparison is false.
            if (read >= src.length) {
                return written
            }
            byte = bytes[read]
            continue
        }
    }
}

/**
 * Converts potentially-invalid UTF-8 to valid UTF-16 signaling on error.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer.
 *
 * Returns the number of `UShort`s written or `None` if the input was invalid.
 *
 * When the input was invalid, some output may have been written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun convertUtf8ToUtf16WithoutReplacement(src: List<UByte>, dst: MutableList<UShort>): Int? {
    check(dst.size >= src.size) { "Destination must not be shorter than the source." }
    val (read, written) = convertUtf8ToUtf16UpToInvalid(src, dst)
    if (read == src.size) {
        return written
    }
    return null
}

/**
 * Converts potentially-invalid UTF-16 to valid UTF-8 with errors replaced
 * with the REPLACEMENT CHARACTER with potentially insufficient output
 * space.
 *
 * Returns the number of code units read and the number of bytes written.
 *
 * Guarantees that the bytes in the destination beyond the number of
 * bytes claimed as written by the second item of the return tuple
 * are left unmodified.
 *
 * Not all code units are read if there isn't enough output space.
 *
 * Note  that this method isn't designed for general streamability but for
 * not allocating memory for the worst case up front. Specifically,
 * if the input starts with or ends with an unpaired surrogate, those are
 * replaced with the REPLACEMENT CHARACTER.
 *
 * Matches the semantics of `TextEncoder.encodeInto()` from the
 * Encoding Standard.
 *
 * # Safety
 *
 * If you want to convert into a `String`, use
 * `convertUtf16ToStrPartial()` instead of using this function
 * together with the `unchecked` method `asBytesMut()` on `String`.
 */
public fun convertUtf16ToUtf8Partial(src: List<UShort>, dst: MutableList<UByte>): Pair<Int, Int> {
    // The two functions called below are marked `inline(never)` to make
    // transitions from the hot part (first function) into the cold part
    // (second function) go through a return and another call to discouge
    // the CPU from speculating from the hot code into the cold code.
    // Letting the transitions be mere intra-function jumps, even to
    // basic blocks out-of-lined to the end of the function would wipe
    // away a quarter of Arabic encode performance on Haswell!
    val (read, written) = convertUtf16ToUtf8PartialInner(src, dst)
    if (likely(read == src.size)) {
        return Pair(read, written)
    }
    val (tailRead, tailWritten) = convertUtf16ToUtf8PartialTail(((src).subList(read, (src).size)), dst.subList(written, dst.size))
    return Pair(read + tailRead, written + tailWritten)
}

/**
 * Converts potentially-invalid UTF-16 to valid UTF-8 with errors replaced
 * with the REPLACEMENT CHARACTER.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer times three.
 *
 * Returns the number of bytes written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 *
 * # Safety
 *
 * If you want to convert into a `String`, use `convertUtf16ToStr()`
 * instead of using this function together with the `unchecked` method
 * `asBytesMut()` on `String`.
 */
public fun convertUtf16ToUtf8(src: List<UShort>, dst: MutableList<UByte>): Int {
    check(dst.size >= src.size * 3)
    val (read, written) = convertUtf16ToUtf8Partial(src, dst)
    check(read == src.size)
    return written
}

/**
 * Converts potentially-invalid UTF-16 to valid UTF-8 with errors replaced
 * with the REPLACEMENT CHARACTER such that the validity of the output is
 * signaled using the Rust type system with potentially insufficient output
 * space.
 *
 * Returns the number of code units read and the number of bytes written.
 *
 * Not all code units are read if there isn't enough output space.
 *
 * Note  that this method isn't designed for general streamability but for
 * not allocating memory for the worst case up front. Specifically,
 * if the input starts with or ends with an unpaired surrogate, those are
 * replaced with the REPLACEMENT CHARACTER.
 */
public fun convertUtf16ToStrPartial(src: List<UShort>, dst: String): Pair<Int, Int> {
    val bytes: MutableList<UByte> = dst.asBytesMut()
    val (read, written) = convertUtf16ToUtf8Partial(src, bytes)
    val len = bytes.size
    var trail = written
    while (trail < len && ((bytes[trail] and 0xC0u.toUByte()) == 0x80u.toUByte())) {
        bytes[trail] = 0u.toUByte()
        trail += 1
    }
    return Pair(read, written)
}

/**
 * Converts potentially-invalid UTF-16 to valid UTF-8 with errors replaced
 * with the REPLACEMENT CHARACTER such that the validity of the output is
 * signaled using the Rust type system.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer times three.
 *
 * Returns the number of bytes written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun convertUtf16ToStr(src: List<UShort>, dst: String): Int {
    check(dst.length >= src.size * 3)
    val (read, written) = convertUtf16ToStrPartial(src, dst.asStr())
    check(read == src.size)
    return written
}

/**
 * Converts bytes whose unsigned value is interpreted as Unicode code point
 * (i.e. U+0000 to U+00FF, inclusive) to UTF-16.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer.
 *
 * The number of `UShort`s written equals the length of the source buffer.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun convertLatin1ToUtf16(src: List<UByte>, dst: MutableList<UShort>) {
    check(dst.size >= src.size) { "Destination must not be shorter than the source." }
    // Note: On aarch64, the safe version autovectorizes to the same unpacking
    // instructions and this code, but, yet, the autovectorized version is
    // faster.
    run {
        unpackLatin1(src.asPtr(), dst.asMutPtr(), src.size)
    }
}

/**
 * Converts bytes whose unsigned value is interpreted as Unicode code point
 * (i.e. U+0000 to U+00FF, inclusive) to UTF-8 with potentially insufficient
 * output space.
 *
 * Returns the number of bytes read and the number of bytes written.
 *
 * If the output isn't large enough, not all input is consumed.
 *
 * # Safety
 *
 * If you want to convert into a `String`, use
 * `convertUtf16ToStrPartial()` instead of using this function
 * together with the `unchecked` method `asBytesMut()` on `String`.
 */
public fun convertLatin1ToUtf8Partial(src: List<UByte>, dst: MutableList<UByte>): Pair<Int, Int> {
    val srcLen = src.size
    val srcPtr = src.asPtr()
    val dstPtr = dst.asMutPtr()
    val dstLen = dst.size
    var totalRead = 0
    var totalWritten = 0
    while (true) {
        // src can't advance more than dst
        val srcLeft = srcLen - totalRead
        val dstLeft = dstLen - totalWritten
        val minLeft = min(srcLeft, dstLeft)
        when (val matchVal = asciiToAscii(srcPtr.add(totalRead, PrimitiveLayouts.U8), dstPtr.add(totalWritten, PrimitiveLayouts.U8), minLeft)) {
            null -> {}
            else -> {
                val nonAscii = matchVal.first
                val consumed = matchVal.second
                totalRead += consumed
                totalWritten += consumed
                if (totalWritten.checkedAdd(2)!! > dstLen) {
                    return Pair(totalRead, totalWritten)
                }
                totalRead += 1
                // consume `nonAscii`
                dst[totalWritten] = (((nonAscii.toUInt() shr 6).toUByte()) or 0xC0u.toUByte()).toUByte()
                totalWritten += 1
                dst[totalWritten] = ((nonAscii and 0x3Fu.toUByte()) or 0x80u.toUByte()).toUByte()
                totalWritten += 1
                continue
            }
        }
        return Pair(totalRead + minLeft, totalWritten + minLeft)
    }
}

/**
 * Converts bytes whose unsigned value is interpreted as Unicode code point
 * (i.e. U+0000 to U+00FF, inclusive) to UTF-8.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer times two.
 *
 * Returns the number of bytes written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 *
 * # Safety
 *
 * Note that this function may write garbage beyond the number of bytes
 * indicated by the return value, so using a `String` interpreted as
 * `[UByte]` as the destination is not safe. If you want to convert into
 * a `String`, use `convertUtf16ToStr()` instead of this function.
 */
public fun convertLatin1ToUtf8(src: List<UByte>, dst: MutableList<UByte>): Int {
    check(dst.size >= src.size * 2) { "Destination must not be shorter than the source times two." }
    val (read, written) = convertLatin1ToUtf8Partial(src, dst)
    check(read == src.size)
    return written
}

/**
 * Converts bytes whose unsigned value is interpreted as Unicode code point
 * (i.e. U+0000 to U+00FF, inclusive) to UTF-8 such that the validity of the
 * output is signaled using the Rust type system with potentially insufficient
 * output space.
 *
 * Returns the number of bytes read and the number of bytes written.
 *
 * If the output isn't large enough, not all input is consumed.
 */
public fun convertLatin1ToStrPartial(src: List<UByte>, dst: String): Pair<Int, Int> {
    val bytes: MutableList<UByte> = dst.asBytesMut()
    val (read, written) = convertLatin1ToUtf8Partial(src, bytes)
    val len = bytes.size
    var trail = written
    val max = min(len, trail + MAX_STRIDE_SIZE)
    while (trail < max) {
        bytes[trail] = 0u.toUByte()
        trail += 1
    }
    while (trail < len && ((bytes[trail] and 0xC0u.toUByte()) == 0x80u.toUByte())) {
        bytes[trail] = 0u.toUByte()
        trail += 1
    }
    return Pair(read, written)
}

/**
 * Converts bytes whose unsigned value is interpreted as Unicode code point
 * (i.e. U+0000 to U+00FF, inclusive) to UTF-8 such that the validity of the
 * output is signaled using the Rust type system.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer times two.
 *
 * Returns the number of bytes written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun convertLatin1ToStr(src: List<UByte>, dst: String): Int {
    check(dst.length >= src.size * 2) { "Destination must not be shorter than the source times two." }
    val (read, written) = convertLatin1ToStrPartial(src, dst.asStr())
    check(read == src.size)
    return written
}

/**
 * If the input is valid UTF-8 representing only Unicode code points from
 * U+0000 to U+00FF, inclusive, converts the input into output that
 * represents the value of each code point as the unsigned byte value of
 * each output byte.
 *
 * If the input does not fulfill the condition stated above, this function
 * panics if debug assertions are enabled (and fuzzing isn't) and otherwise
 * does something that is memory-safe without any promises about any
 * properties of the output. In particular, callers shouldn't assume the
 * output to be the same across crate versions or CPU architectures and
 * should not assume that non-ASCII input can't map to ASCII output.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer.
 *
 * Returns the number of bytes written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 *
 * If debug assertions are enabled (and not fuzzing) and the input is
 * not in the range U+0000 to U+00FF, inclusive.
 */
public fun convertUtf8ToLatin1Lossy(src: List<UByte>, dst: MutableList<UByte>): Int {
    check(dst.size >= src.size) { "Destination must not be shorter than the source." }
    if (!false) {
        check(isUtf8Latin1(src))
    }
    val srcLen = src.size
    val srcPtr = src.asPtr()
    val dstPtr = dst.asMutPtr()
    var totalRead = 0
    var totalWritten = 0
    while (true) {
        // dst can't advance more than src
        val srcLeft = srcLen - totalRead
        when (val matchVal = asciiToAscii(srcPtr.add(totalRead, PrimitiveLayouts.U8), dstPtr.add(totalWritten, PrimitiveLayouts.U8), srcLeft)) {
            null -> {}
            else -> {
                val nonAscii = matchVal.first
                val consumed = matchVal.second
                totalRead += consumed + 1
                totalWritten += consumed
                if (totalRead == srcLen) {
                    return totalWritten
                }
                val trail = src[totalRead]
                totalRead += 1
                dst[totalWritten] = (((nonAscii and 0x1Fu.toUByte()).toUInt() shl 6).toUByte()) or (trail and 0x3Fu.toUByte())
                totalWritten += 1
                continue
            }
        }
        return totalWritten + srcLeft
    }
}

/**
 * If the input is valid UTF-16 representing only Unicode code points from
 * U+0000 to U+00FF, inclusive, converts the input into output that
 * represents the value of each code point as the unsigned byte value of
 * each output byte.
 *
 * If the input does not fulfill the condition stated above, does something
 * that is memory-safe without any promises about any properties of the
 * output and will probably assert in debug builds in future versions.
 * In particular, callers shouldn't assume the output to be the same across
 * crate versions or CPU architectures and should not assume that non-ASCII
 * input can't map to ASCII output.
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer.
 *
 * The number of bytes written equals the length of the source buffer.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 *
 * (Probably in future versions if debug assertions are enabled (and not
 * fuzzing) and the input is not in the range U+0000 to U+00FF, inclusive.)
 */
public fun convertUtf16ToLatin1Lossy(src: List<UShort>, dst: MutableList<UByte>) {
    check(dst.size >= src.size) { "Destination must not be shorter than the source." }
    // nonFuzzDebugAssert(isUtf16Latin1(src));
    run {
        packLatin1(src.asPtr(), dst.asMutPtr(), src.size)
    }
}

/**
 * Converts bytes whose unsigned value is interpreted as Unicode code point
 * (i.e. U+0000 to U+00FF, inclusive) to UTF-8.
 *
 * Borrows if input is ASCII-only. Performs a single heap allocation
 * otherwise.
 *
 * Only available if the `alloc` feature is enabled (enabled by default).
 */
public fun decodeLatin1(bytes: List<UByte>): String {
    val upTo = asciiValidUpTo(bytes)
    // >= makes later things optimize better than ==
    if (upTo >= bytes.size) {
        check(upTo == bytes.size)
        val s: String = fromUtf8Unchecked(bytes)
        return s.asStr()
    }
    val (head, tail) = bytes.splitAt(upTo)
    val capacity = head.size + tail.size * 2
    val vec = Vec.withCapacity<UByte>(capacity)
    run {
        vec.setLen(capacity)
    }
    run { val dstTmp0 = vec; val srcTmp0 = head; for (idxTmp0 in srcTmp0.indices) dstTmp0[idxTmp0] = srcTmp0[idxTmp0] }
    val written = run { val subSlice1 = vec.asSlice().subList(upTo, vec.len()).toMutableList(); try { convertLatin1ToUtf8(tail, subSlice1) } finally { for (subIdx1 in subSlice1.indices) vec.set((upTo) + subIdx1, subSlice1[subIdx1]) } }
    vec.truncate(upTo + written)
    return RustAllocString.fromUtf8Unchecked(vec)
}

/**
 * If the input is valid UTF-8 representing only Unicode code points from
 * U+0000 to U+00FF, inclusive, converts the input into output that
 * represents the value of each code point as the unsigned byte value of
 * each output byte.
 *
 * If the input does not fulfill the condition stated above, this function
 * panics if debug assertions are enabled (and fuzzing isn't) and otherwise
 * does something that is memory-safe without any promises about any
 * properties of the output. In particular, callers shouldn't assume the
 * output to be the same across crate versions or CPU architectures and
 * should not assume that non-ASCII input can't map to ASCII output.
 *
 * Borrows if input is ASCII-only. Performs a single heap allocation
 * otherwise.
 *
 * Only available if the `alloc` feature is enabled (enabled by default).
 */
public fun encodeLatin1Lossy(string: String): List<UByte> {
    val bytes = string.encodeToByteArray().map { it.toUByte() }
    val upTo = asciiValidUpTo(bytes)
    // >= makes later things optimize better than ==
    if (upTo >= bytes.size) {
        check(upTo == bytes.size)
        return bytes
    }
    val (head, tail) = bytes.splitAt(upTo)
    val capacity = bytes.size
    val vec = Vec.withCapacity<UByte>(capacity)
    run {
        vec.setLen(capacity)
    }
    run { val dstTmp1 = vec; val srcTmp1 = head; for (idxTmp1 in srcTmp1.indices) dstTmp1[idxTmp1] = srcTmp1[idxTmp1] }
    val written = run { val subSlice1 = vec.asSlice().subList(upTo, vec.len()).toMutableList(); try { convertUtf8ToLatin1Lossy(tail, subSlice1) } finally { for (subIdx1 in subSlice1.indices) vec.set((upTo) + subIdx1, subSlice1[subIdx1]) } }
    vec.truncate(upTo + written)
    return vec
}

/**
 * Returns the index of the first unpaired surrogate or, if the input is
 * valid UTF-16 in its entirety, the length of the input.
 */
public fun utf16ValidUpTo(buffer: List<UShort>): Int = utf16ValidUpToImpl(buffer)

/**
 * Returns the index of first byte that starts an invalid byte
 * sequence or a non-Latin1 byte sequence, or the length of the
 * string if there are neither.
 */
public fun utf8Latin1UpTo(buffer: List<UByte>): Int = run { val optRecv2 = isUtf8Latin1Impl(buffer); val optDefault2 = buffer.size; optRecv2 ?: optDefault2 }

/**
 * Returns the index of first byte that starts a non-Latin1 byte
 * sequence, or the length of the string if there are none.
 */
public fun strLatin1UpTo(buffer: String): Int = (isStrLatin1Impl(buffer.asStr()) ?: buffer.length)

/**
 * Replaces unpaired surrogates in the input with the REPLACEMENT CHARACTER.
 */
public fun ensureUtf16Validity(buffer: MutableList<UShort>) {
    var offset = 0
    while (true) {
        offset += utf16ValidUpTo(((buffer).subList(offset, (buffer).size)))
        if (offset == buffer.size) {
            return
        }
        buffer[offset] = 0xFFFDu.toUShort()
        offset += 1
    }
}

/**
 * Copies ASCII from source to destination up to the first non-ASCII byte
 * (or the end of the input if it is ASCII in its entirety).
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer.
 *
 * Returns the number of bytes written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun copyAsciiToAscii(src: List<UByte>, dst: MutableList<UByte>): Int {
    check(dst.size >= src.size) { "Destination must not be shorter than the source." }
    return when (val matchVal = asciiToAscii(src.asPtr(), dst.asMutPtr(), src.size)) {
        null -> {
            src.size
        }
        else -> {
            val consumed = matchVal.second
            consumed
        }
    }
}

/**
 * Copies ASCII from source to destination zero-extending it to UTF-16 up to
 * the first non-ASCII byte (or the end of the input if it is ASCII in its
 * entirety).
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer.
 *
 * Returns the number of `UShort`s written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun copyAsciiToBasicLatin(src: List<UByte>, dst: MutableList<UShort>): Int {
    check(dst.size >= src.size) { "Destination must not be shorter than the source." }
    return when (val matchVal = asciiToBasicLatin(src.asPtr(), dst.asMutPtr(), src.size)) {
        null -> {
            src.size
        }
        else -> {
            val consumed = matchVal.second
            consumed
        }
    }
}

/**
 * Copies Basic Latin from source to destination narrowing it to ASCII up to
 * the first non-Basic Latin code unit (or the end of the input if it is
 * Basic Latin in its entirety).
 *
 * The length of the destination buffer must be at least the length of the
 * source buffer.
 *
 * Returns the number of bytes written.
 *
 * # Panics
 *
 * Panics if the destination buffer is shorter than stated above.
 */
public fun copyBasicLatinToAscii(src: List<UShort>, dst: MutableList<UByte>): Int {
    check(dst.size >= src.size) { "Destination must not be shorter than the source." }
    return when (val matchVal = basicLatinToAscii(src.asPtr(), dst.asMutPtr(), src.size)) {
        null -> {
            src.size
        }
        else -> {
            val consumed = matchVal.second
            consumed
        }
    }
}
