// port-lint: source utf_8.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.encodingrs.utf8

import io.github.kotlinmania.encodingrs.DecoderResult
import io.github.kotlinmania.encodingrs.Encoder
import io.github.kotlinmania.encodingrs.EncoderResult
import io.github.kotlinmania.encodingrs.Encoding
import io.github.kotlinmania.encodingrs.ascii.asciiToBasicLatin
import io.github.kotlinmania.encodingrs.ascii.basicLatinToAscii
import io.github.kotlinmania.encodingrs.ascii.validateAscii
import io.github.kotlinmania.encodingrs.checkedMul
import io.github.kotlinmania.encodingrs.handles.ByteSource
import io.github.kotlinmania.encodingrs.handles.Utf16Destination
import io.github.kotlinmania.encodingrs.handles.Utf8Destination
import io.github.kotlinmania.encodingrs.inInclusiveRange16
import io.github.kotlinmania.encodingrs.inInclusiveRange8
import io.github.kotlinmania.encodingrs.mem.convertUtf16ToUtf8Partial
import io.github.kotlinmania.encodingrs.variant.VariantDecoder
import io.github.kotlinmania.encodingrs.variant.VariantEncoder
import io.github.kotlinmania.rustlang.core.cmp.min
import io.github.kotlinmania.rustlang.core.convert.num.from
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.num.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.constptr.read
import io.github.kotlinmania.rustlang.core.ptr.constptr.wrappingSub
import io.github.kotlinmania.rustlang.core.ptr.mutptr.read
import io.github.kotlinmania.rustlang.core.ptr.mutptr.wrappingSub
import io.github.kotlinmania.rustlang.core.slice.asMutPtr
import io.github.kotlinmania.rustlang.core.slice.asPtr

internal fun unlikely(b: Boolean): Boolean = b

internal fun likely(b: Boolean): Boolean = b

// Align to cache lines
public open class Utf8Data(
    public var table: UByteArray,
) {
    public companion object
}

// BEGIN GENERATED CODE. PLEASE DO NOT EDIT.
// Instead, please regenerate using generate-encoding-data.py
public var UTF8_DATA: Utf8Data = Utf8Data(table = ubyteArrayOf(252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 84u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 148u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 164u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 252u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 16u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 32u.toUByte(), 8u.toUByte(), 8u.toUByte(), 64u.toUByte(), 8u.toUByte(), 8u.toUByte(), 8u.toUByte(), 128u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte(), 4u.toUByte()))

// END GENERATED CODE
public fun utf8ValidUpTo(src: List<UByte>): Int {
    var read = 0
    while (true) {
        var byte = run {
            val srcRemaining = ((src).subList(read, (src).size))
            when (val matchVal = validateAscii(srcRemaining)) {
                null -> {
                    return src.size
                }
                else -> {
                    val nonAscii = matchVal.first
                    val consumed = matchVal.second
                    read += consumed
                    nonAscii
                }
            }
        }
        // Check for the longest sequence to avoid checking twice for the
        // multi-byte sequences. This can't overflow with 64-bit address space,
        // because full 64 bits aren't in use. In the 32-bit PAE case, for this
        // to overflow would mean that the source slice would be so large that
        // the address space of the process would not have space for any code.
        // Therefore, the slice cannot be so long that this would overflow.
        if (likely(read + 4 <= src.size)) {
            while (true) {
                // At this point, `byte` is not included in `read`, because we
                // don't yet know that a) the UTF-8 sequence is valid and b) that there
                // is output space if it is an astral sequence.
                // Inspecting the lead byte directly is faster than what the
                // std lib does!
                if (likely(inInclusiveRange8(byte, 0xC2u.toUByte(), 0xDFu.toUByte()))) {
                    // Two-byte
                    val second = (src[read + 1])
                    if (!inInclusiveRange8(second, 0x80u.toUByte(), 0xBFu.toUByte())) {
                        break
                    }
                    read += 2
                    // Next lead (manually inlined)
                    if (likely(read + 4 <= src.size)) {
                        byte = (src[read])
                        if (byte < 0x80) {
                            read += 1
                            continue
                        }
                        continue
                    }
                    break
                }
                if (likely(byte < 0xF0)) {
                    while (true) {
                        // Three-byte
                        val second1 = (src[read + 1])
                        val third = (src[read + 2])
                        if (((UTF8_DATA.table[second1.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                            break
                        }
                        read += 3
                        // Next lead (manually inlined)
                        if (likely(read + 4 <= src.size)) {
                            byte = (src[read])
                            if (inInclusiveRange8(byte, 0xE0u.toUByte(), 0xEFu.toUByte())) {
                                continue
                            }
                            if (likely(byte < 0x80)) {
                                read += 1
                                continue
                            }
                            continue
                        }
                        break
                    }
                }
                // Four-byte
                val second2 = (src[read + 1])
                val third1 = (src[read + 2])
                val fourth = (src[read + 3])
                if (((UTF8_DATA.table[second2.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])).toUShort() or ((third1.toUInt() shr 6).toUByte()).toUShort() or (((fourth and 0xC0u.toUByte()).toUShort().toUInt() shl 2).toUShort())) != 0x202u.toUShort()) {
                    break
                }
                read += 4
                // Next lead
                if (likely(read + 4 <= src.size)) {
                    byte = (src[read])
                    if (byte < 0x80) {
                        read += 1
                        continue
                    }
                    continue
                }
                break
            }
        }
        // We can't have a complete 4-byte sequence, but we could still have
        // one to three shorter sequences.
        while (true) {
            // >= is better for bound check elision than ==
            if (read >= src.size) {
                break
            }
            byte = src[read]
            // At this point, `byte` is not included in `read`, because we
            // don't yet know that a) the UTF-8 sequence is valid and b) that there
            // is output space if it is an astral sequence.
            // Inspecting the lead byte directly is faster than what the
            // std lib does!
            if (byte < 0x80) {
                read += 1
                continue
            }
            if (inInclusiveRange8(byte, 0xC2u.toUByte(), 0xDFu.toUByte())) {
                // Two-byte
                val newRead = read + 2
                if (newRead > src.size) {
                    break
                }
                val second3 = src[read + 1]
                if (!inInclusiveRange8(second3, 0x80u.toUByte(), 0xBFu.toUByte())) {
                    break
                }
                read += 2
                continue
            }
            // We need to exclude valid four byte lead bytes, because
            // `UTF8_DATA.secondMask` covers
            if (byte < 0xF0) {
                // Three-byte
                val newRead1 = read + 3
                if (newRead1 > src.size) {
                    break
                }
                val second4 = src[read + 1]
                val third2 = src[read + 2]
                if (((UTF8_DATA.table[second4.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third2.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                    break
                }
                read += 3
                // `tail` handles sequences shorter than 4, so
                // there can't be another sequence after this one.
                break
            }
            break
        }
    }
    return read
}

public fun convertUtf8ToUtf16UpToInvalid(src: List<UByte>, dst: MutableList<UShort>): Pair<Int, Int> {
    var read = 0
    var written = 0
    while (true) {
        var byte = run {
            val srcRemaining = ((src).subList(read, (src).size))
            val dstRemaining = dst.subList(written, dst.size)
            val length = min(srcRemaining.size, dstRemaining.size)
            when (val matchVal = asciiToBasicLatin(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    read += length
                    written += length
                    break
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
        // Check for the longest sequence to avoid checking twice for the
        // multi-byte sequences. This can't overflow with 64-bit address space,
        // because full 64 bits aren't in use. In the 32-bit PAE case, for this
        // to overflow would mean that the source slice would be so large that
        // the address space of the process would not have space for any code.
        // Therefore, the slice cannot be so long that this would overflow.
        if (likely(read + 4 <= src.size)) {
            while (true) {
                // At this point, `byte` is not included in `read`, because we
                // don't yet know that a) the UTF-8 sequence is valid and b) that there
                // is output space if it is an astral sequence.
                // We know, thanks to `asciiToBasicLatin` that there is output
                // space for at least one UTF-16 code unit, so no need to check
                // for output space in the BMP cases.
                // Inspecting the lead byte directly is faster than what the
                // std lib does!
                if (likely(inInclusiveRange8(byte, 0xC2u.toUByte(), 0xDFu.toUByte()))) {
                    // Two-byte
                    val second = (src[read + 1])
                    if (!inInclusiveRange8(second, 0x80u.toUByte(), 0xBFu.toUByte())) {
                        break
                    }
                    (dst[written]) = (((UShort.from(byte) and 0x1Fu.toUShort()).toUInt() shl 6).toUShort()) or (second.toUShort() and 0x3Fu.toUShort())
                    read += 2
                    written += 1
                    // Next lead (manually inlined)
                    if (written == dst.size) {
                        break
                    }
                    if (likely(read + 4 <= src.size)) {
                        byte = (src[read])
                        if (byte < 0x80) {
                            (dst[written]) = UShort.from(byte)
                            read += 1
                            written += 1
                            continue
                        }
                        continue
                    }
                    break
                }
                if (likely(byte < 0xF0)) {
                    while (true) {
                        // Three-byte
                        val second1 = (src[read + 1])
                        val third = (src[read + 2])
                        if (((UTF8_DATA.table[second1.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                            break
                        }
                        val point = (((UShort.from(byte) and 0xFu.toUShort()).toUInt() shl 12).toUShort()) or (((second1.toUShort() and 0x3Fu.toUShort()).toUInt() shl 6).toUShort()) or (third.toUShort() and 0x3Fu.toUShort())
                        (dst[written]) = point
                        read += 3
                        written += 1
                        // Next lead (manually inlined)
                        if (written == dst.size) {
                            break
                        }
                        if (likely(read + 4 <= src.size)) {
                            byte = (src[read])
                            if (inInclusiveRange8(byte, 0xE0u.toUByte(), 0xEFu.toUByte())) {
                                continue
                            }
                            if (likely(byte < 0x80)) {
                                (dst[written]) = UShort.from(byte)
                                read += 1
                                written += 1
                                continue
                            }
                            continue
                        }
                        break
                    }
                }
                // Four-byte
                if (written + 1 == dst.size) {
                    break
                }
                val second2 = (src[read + 1])
                val third1 = (src[read + 2])
                val fourth = (src[read + 3])
                if (((UTF8_DATA.table[second2.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])).toUShort() or ((third1.toUInt() shr 6).toUByte()).toUShort() or (((fourth and 0xC0u.toUByte()).toUShort().toUInt() shl 2).toUShort())) != 0x202u.toUShort()) {
                    break
                }
                val point1 = ((UInt.from(byte) and 0x7u) shl 18) or ((second2.toUInt() and 0x3Fu) shl 12) or ((third1.toUInt() and 0x3Fu) shl 6) or (fourth.toUInt() and 0x3Fu)
                (dst[written]) = (0xD7C0u + (point1 shr 10)).toUShort()
                (dst[written + 1]) = (0xDC00u + (point1 and 0x3FFu)).toUShort()
                read += 4
                written += 2
                // Next lead
                if (written == dst.size) {
                    break
                }
                if (likely(read + 4 <= src.size)) {
                    byte = (src[read])
                    if (byte < 0x80) {
                        (dst[written]) = UShort.from(byte)
                        read += 1
                        written += 1
                        continue
                    }
                    continue
                }
                break
            }
        }
        // We can't have a complete 4-byte sequence, but we could still have
        // one to three shorter sequences.
        while (true) {
            // >= is better for bound check elision than ==
            if (read >= src.size || written >= dst.size) {
                break
            }
            byte = src[read]
            // At this point, `byte` is not included in `read`, because we
            // don't yet know that a) the UTF-8 sequence is valid and b) that there
            // is output space if it is an astral sequence.
            // Inspecting the lead byte directly is faster than what the
            // std lib does!
            if (byte < 0x80) {
                dst[written] = UShort.from(byte)
                read += 1
                written += 1
                continue
            }
            if (inInclusiveRange8(byte, 0xC2u.toUByte(), 0xDFu.toUByte())) {
                // Two-byte
                val newRead = read + 2
                if (newRead > src.size) {
                    break
                }
                val second3 = src[read + 1]
                if (!inInclusiveRange8(second3, 0x80u.toUByte(), 0xBFu.toUByte())) {
                    break
                }
                dst[written] = (((UShort.from(byte) and 0x1Fu.toUShort()).toUInt() shl 6).toUShort()) or (second3.toUShort() and 0x3Fu.toUShort())
                read += 2
                written += 1
                continue
            }
            // We need to exclude valid four byte lead bytes, because
            // `UTF8_DATA.secondMask` covers
            if (byte < 0xF0) {
                // Three-byte
                val newRead1 = read + 3
                if (newRead1 > src.size) {
                    break
                }
                val second4 = src[read + 1]
                val third2 = src[read + 2]
                if (((UTF8_DATA.table[second4.toInt()] and (UTF8_DATA.table[byte.toInt() + 0x80])) or ((third2.toUInt() shr 6).toUByte())) != 2u.toUByte()) {
                    break
                }
                val point2 = (((UShort.from(byte) and 0xFu.toUShort()).toUInt() shl 12).toUShort()) or (((second4.toUShort() and 0x3Fu.toUShort()).toUInt() shl 6).toUShort()) or (third2.toUShort() and 0x3Fu.toUShort())
                dst[written] = point2
                read += 3
                written += 1
                // `tail` handles sequences shorter than 4, so
                // there can't be another sequence after this one.
                break
            }
            break
        }
    }
    return Pair(read, written)
}

public open class Utf8Decoder(
    public var codePoint: UInt,
    public var bytesSeen: Int,
    // 1, 2 or 3: counts continuations only
    public var bytesNeeded: Int,
    // 1, 2 or 3: counts continuations only
    public var lowerBoundary: UByte,
    public var upperBoundary: UByte,
) {
    public open fun inNeutralState(): Boolean = this.bytesNeeded == 0

    public open fun extraFromState(): Int =
        if (this.bytesNeeded == 0) {
            0
        } else {
            this.bytesSeen + 1
        }

    public open fun maxUtf16BufferLength(byteLength: Int): Int? = byteLength.checkedAdd(1 + this.extraFromState())

    public open fun maxUtf8BufferLengthWithoutReplacement(byteLength: Int): Int? = byteLength.checkedAdd(3 + this.extraFromState())

    public open fun maxUtf8BufferLength(byteLength: Int): Int? = checkedAdd(3, checkedMul(3, byteLength.checkedAdd(this.extraFromState())))

    public open fun decodeToUtf8Raw(src: List<UByte>, dst: MutableList<UByte>, last: Boolean): Triple<DecoderResult, Int, Int> {
        val source = ByteSource.new(src)
        val dest = Utf8Destination.new(dst)
        while (true) {
            while (true) {
                if (this.bytesNeeded == 0) {
                    dest.copyUtf8UpToInvalidFrom(source)
                }
                when (val matchVal = source.checkAvailable()) {
                    is Space.Full -> {
                        val (srcConsumed) = matchVal
                        if (last) {
                            if (this.bytesNeeded != 0) {
                                val badBytes = (this.bytesSeen + 1).toUByte()
                                this.codePoint = 0u
                                this.bytesNeeded = 0
                                this.bytesSeen = 0
                                return Triple(DecoderResult.Malformed(badBytes, 0u.toUByte()), srcConsumed, dest.written())
                            }
                        }
                        return Triple(DecoderResult.InputEmpty, srcConsumed, dest.written())
                    }
                    is Space.Available -> {
                        val (sourceHandle) = matchVal
                        when (val matchVal1 = dest.checkSpaceAstral()) {
                            is Space.Full -> {
                                val (dstWritten) = matchVal1
                                return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                            }
                            is Space.Available -> {
                                val (destinationHandle) = matchVal1
                                val (b, unreadHandle) = sourceHandle.read()
                                run {
                                    if (this.bytesNeeded == 0) {
                                        if (b < 0x80u.toUByte()) {
                                            destinationHandle.writeAscii(b)
                                            continue
                                        }
                                        if (b < 0xC2u.toUByte()) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle.written())
                                        }
                                        if (b < 0xE0u.toUByte()) {
                                            this.bytesNeeded = 1
                                            this.codePoint = UInt.from(b) and 0x1Fu
                                            continue
                                        }
                                        if (b < 0xF0u.toUByte()) {
                                            if (b == 0xE0u.toUByte()) {
                                                this.lowerBoundary = 0xA0u.toUByte()
                                            } else if (b == 0xEDu.toUByte()) {
                                                this.upperBoundary = 0x9Fu.toUByte()
                                            }
                                            this.bytesNeeded = 2
                                            this.codePoint = UInt.from(b) and 0xFu
                                            continue
                                        }
                                        if (b < 0xF5u.toUByte()) {
                                            if (b == 0xF0u.toUByte()) {
                                                this.lowerBoundary = 0x90u.toUByte()
                                            } else if (b == 0xF4u.toUByte()) {
                                                this.upperBoundary = 0x8Fu.toUByte()
                                            }
                                            this.bytesNeeded = 3
                                            this.codePoint = UInt.from(b) and 0x7u
                                            continue
                                        }
                                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle.written())
                                    }
                                    // self.bytesNeeded != 0
                                    if (!(b >= this.lowerBoundary && b <= this.upperBoundary)) {
                                        val badBytes1 = (this.bytesSeen + 1).toUByte()
                                        this.codePoint = 0u
                                        this.bytesNeeded = 0
                                        this.bytesSeen = 0
                                        this.lowerBoundary = 0x80u.toUByte()
                                        this.upperBoundary = 0xBFu.toUByte()
                                        return Triple(DecoderResult.Malformed(badBytes1, 0u.toUByte()), unreadHandle.unread(), destinationHandle.written())
                                    }
                                    this.lowerBoundary = 0x80u.toUByte()
                                    this.upperBoundary = 0xBFu.toUByte()
                                    this.codePoint = (this.codePoint shl 6) or (UInt.from(b) and 0x3Fu)
                                    this.bytesSeen += 1
                                    if (this.bytesSeen != this.bytesNeeded) {
                                        continue
                                    }
                                    if (this.bytesNeeded == 3) {
                                        destinationHandle.writeAstral(this.codePoint)
                                    } else {
                                        destinationHandle.writeBmpExclAscii(this.codePoint.toUShort())
                                    }
                                    this.codePoint = 0u
                                    this.bytesNeeded = 0
                                    this.bytesSeen = 0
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
        val source = ByteSource.new(src)
        val dest = Utf16Destination.new(dst)
        while (true) {
            while (true) {
                if (this.bytesNeeded == 0) {
                    dest.copyUtf8UpToInvalidFrom(source)
                }
                when (val matchVal = source.checkAvailable()) {
                    is Space.Full -> {
                        val (srcConsumed) = matchVal
                        if (last) {
                            if (this.bytesNeeded != 0) {
                                val badBytes = (this.bytesSeen + 1).toUByte()
                                this.codePoint = 0u
                                this.bytesNeeded = 0
                                this.bytesSeen = 0
                                return Triple(DecoderResult.Malformed(badBytes, 0u.toUByte()), srcConsumed, dest.written())
                            }
                        }
                        return Triple(DecoderResult.InputEmpty, srcConsumed, dest.written())
                    }
                    is Space.Available -> {
                        val (sourceHandle) = matchVal
                        when (val matchVal1 = dest.checkSpaceAstral()) {
                            is Space.Full -> {
                                val (dstWritten) = matchVal1
                                return Triple(DecoderResult.OutputFull, sourceHandle.consumed(), dstWritten)
                            }
                            is Space.Available -> {
                                val (destinationHandle) = matchVal1
                                val (b, unreadHandle) = sourceHandle.read()
                                run {
                                    if (this.bytesNeeded == 0) {
                                        if (b < 0x80u.toUByte()) {
                                            destinationHandle.writeAscii(b)
                                            continue
                                        }
                                        if (b < 0xC2u.toUByte()) {
                                            return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle.written())
                                        }
                                        if (b < 0xE0u.toUByte()) {
                                            this.bytesNeeded = 1
                                            this.codePoint = UInt.from(b) and 0x1Fu
                                            continue
                                        }
                                        if (b < 0xF0u.toUByte()) {
                                            if (b == 0xE0u.toUByte()) {
                                                this.lowerBoundary = 0xA0u.toUByte()
                                            } else if (b == 0xEDu.toUByte()) {
                                                this.upperBoundary = 0x9Fu.toUByte()
                                            }
                                            this.bytesNeeded = 2
                                            this.codePoint = UInt.from(b) and 0xFu
                                            continue
                                        }
                                        if (b < 0xF5u.toUByte()) {
                                            if (b == 0xF0u.toUByte()) {
                                                this.lowerBoundary = 0x90u.toUByte()
                                            } else if (b == 0xF4u.toUByte()) {
                                                this.upperBoundary = 0x8Fu.toUByte()
                                            }
                                            this.bytesNeeded = 3
                                            this.codePoint = UInt.from(b) and 0x7u
                                            continue
                                        }
                                        return Triple(DecoderResult.Malformed(1u.toUByte(), 0u.toUByte()), unreadHandle.consumed(), destinationHandle.written())
                                    }
                                    if (!(b >= this.lowerBoundary && b <= this.upperBoundary)) {
                                        val badBytes1 = (this.bytesSeen + 1).toUByte()
                                        this.codePoint = 0u
                                        this.bytesNeeded = 0
                                        this.bytesSeen = 0
                                        this.lowerBoundary = 0x80u.toUByte()
                                        this.upperBoundary = 0xBFu.toUByte()
                                        return Triple(DecoderResult.Malformed(badBytes1, 0u.toUByte()), unreadHandle.unread(), destinationHandle.written())
                                    }
                                    this.lowerBoundary = 0x80u.toUByte()
                                    this.upperBoundary = 0xBFu.toUByte()
                                    this.codePoint = (this.codePoint shl 6) or (UInt.from(b) and 0x3Fu)
                                    this.bytesSeen += 1
                                    if (this.bytesSeen != this.bytesNeeded) {
                                        continue
                                    }
                                    if (this.bytesNeeded == 3) {
                                        destinationHandle.writeAstral(this.codePoint)
                                    } else {
                                        destinationHandle.writeBmpExclAscii(this.codePoint.toUShort())
                                    }
                                    this.codePoint = 0u
                                    this.bytesNeeded = 0
                                    this.bytesSeen = 0
                                    continue
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public companion object {
        public fun newInner(): Utf8Decoder = Utf8Decoder(codePoint = 0u, bytesSeen = 0, bytesNeeded = 0, lowerBoundary = 0x80u.toUByte(), upperBoundary = 0xBFu.toUByte())

        public fun new(): VariantDecoder = VariantDecoder.Utf8(Utf8Decoder.newInner())
    }
}

public fun convertUtf16ToUtf8PartialInner(src: List<UShort>, dst: MutableList<UByte>): Pair<Int, Int> {
    var read = 0
    var written = 0
    while (true) {
        var unit = run {
            val srcRemaining = ((src).subList(read, (src).size))
            val dstRemaining = dst.subList(written, dst.size)
            val length =
                if (dstRemaining.size < srcRemaining.size) {
                    dstRemaining.size
                } else {
                    srcRemaining.size
                }
            when (val matchVal = basicLatinToAscii(srcRemaining.asPtr(), dstRemaining.asMutPtr(), length)) {
                null -> {
                    read += length
                    written += length
                    return Pair(read, written)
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
            // The following loop is only broken out of as a goto forward.
            while (true) {
                // Unfortunately, this check isn't enough for the compiler to elide
                // the bound checks on writes to dst, which is why they are manually
                // elided, which makes a measurable difference.
                if (written.checkedAdd(4)!! > dst.size) {
                    return Pair(read, written)
                }
                read += 1
                if (unit < 0x800) {
                    run {
                        (dst[written]) = (unit shr 6).toUByte() or 0xC0u.toUByte()
                        written += 1
                        (dst[written]) = (unit and 0x3F).toUByte() or 0x80u.toUByte()
                        written += 1
                    }
                    break
                }
                val unitMinusSurrogateStart = unit.wrappingSub(0xD800)
                if (likely(unitMinusSurrogateStart > (0xDFFF - 0xD800))) {
                    run {
                        (dst[written]) = (unit shr 12).toUByte() or 0xE0u.toUByte()
                        written += 1
                        (dst[written]) = ((unit and 0xFC0) shr 6).toUByte() or 0x80u.toUByte()
                        written += 1
                        (dst[written]) = (unit and 0x3F).toUByte() or 0x80u.toUByte()
                        written += 1
                    }
                    break
                }
                if (likely(unitMinusSurrogateStart <= (0xDBFF - 0xD800))) {
                    // high surrogate
                    // read > src.len() is impossible, but using
                    // >= instead of == allows the compiler to elide a bound check.
                    if (read >= src.size) {
                        check(read == src.size)
                        // Unpaired surrogate at the end of the buffer.
                        run {
                            (dst[written]) = 0xEFu.toUByte()
                            written += 1
                            (dst[written]) = 0xBFu.toUByte()
                            written += 1
                            (dst[written]) = 0xBDu.toUByte()
                            written += 1
                        }
                        return Pair(read, written)
                    }
                    val second = src[read]
                    val secondMinusLowSurrogateStart = second.wrappingSub(0xDC00u.toUShort())
                    if (likely(secondMinusLowSurrogateStart <= (0xDFFFu.toUShort() - 0xDC00u.toUShort()))) {
                        // The next code unit is a low surrogate. Advance position.
                        read += 1
                        val astral = (UInt.from(unit) shl 10) + second.toUInt() - (((0xD800u shl 10) - 0x10000u) + 0xDC00u)
                        run {
                            (dst[written]) = (astral shr 18).toUByte() or 0xF0u.toUByte()
                            written += 1
                            (dst[written]) = ((astral and 0x3F000u) shr 12).toUByte() or 0x80u.toUByte()
                            written += 1
                            (dst[written]) = ((astral and 0xFC0u) shr 6).toUByte() or 0x80u.toUByte()
                            written += 1
                            (dst[written]) = (astral and 0x3Fu).toUByte() or 0x80u.toUByte()
                            written += 1
                        }
                        break
                    }
                    // The next code unit is not a low surrogate. Don't advance
                    // position and treat the high surrogate as unpaired.
                    // Fall through
                }
                // Unpaired low surrogate
                run {
                    (dst[written]) = 0xEFu.toUByte()
                    written += 1
                    (dst[written]) = 0xBFu.toUByte()
                    written += 1
                    (dst[written]) = 0xBDu.toUByte()
                    written += 1
                }
                break
            }
            // Now see if the next unit is Basic Latin
            // read > src.len() is impossible, but using
            // >= instead of == allows the compiler to elide a bound check.
            if (read >= src.size) {
                check(read == src.size)
                return Pair(read, written)
            }
            unit = src[read]
            if (unlikely(unit < 0x80)) {
                // written > dst.len() is impossible, but using
                // >= instead of == allows the compiler to elide a bound check.
                if (written >= dst.size) {
                    check(written == dst.size)
                    return Pair(read, written)
                }
                dst[written] = unit.toUByte()
                read += 1
                written += 1
                // Mysteriously, adding a punctuation check here makes
                // the expected benificiary cases *slower*!
                continue
            }
            continue
        }
    }
}

public fun convertUtf16ToUtf8PartialTail(src: List<UShort>, dst: MutableList<UByte>): Pair<Int, Int> {
    // Everything below is cold code!
    var read = 0
    var written = 0
    var unit = src[read]
    // We now have up to 3 output slots, so an astral character
    // will not fit.
    if (unit < 0x800u.toUShort()) {
        while (true) {
            if (unit < 0x80u.toUShort()) {
                if (written >= dst.size) {
                    return Pair(read, written)
                }
                read += 1
                dst[written] = unit.toUByte()
                written += 1
            } else if (unit < 0x800u.toUShort()) {
                if (written + 2 > dst.size) {
                    return Pair(read, written)
                }
                read += 1
                dst[written] = ((unit.toUInt() shr 6).toUShort()).toUByte() or 0xC0u.toUByte()
                written += 1
                dst[written] = (unit and 0x3Fu.toUShort()).toUByte() or 0x80u.toUByte()
                written += 1
            } else {
                return Pair(read, written)
            }
            // read > src.len() is impossible, but using
            // >= instead of == allows the compiler to elide a bound check.
            if (read >= src.size) {
                check(read == src.size)
                return Pair(read, written)
            }
            unit = src[read]
        }
    }
    // Could be an unpaired surrogate, but we'll need 3 output
    // slots in any case.
    if (written + 3 > dst.size) {
        return Pair(read, written)
    }
    read += 1
    val unitMinusSurrogateStart = unit.wrappingSub(0xD800u.toUShort())
    if (unitMinusSurrogateStart <= (0xDFFFu.toUShort() - 0xD800u.toUShort())) {
        // Got surrogate
        if (unitMinusSurrogateStart <= (0xDBFFu.toUShort() - 0xD800u.toUShort())) {
            // Got high surrogate
            if (read >= src.size) {
                // Unpaired high surrogate
                unit = 0xFFFDu.toUShort()
            } else {
                val second = src[read]
                if (inInclusiveRange16(second, 0xDC00u.toUShort(), 0xDFFFu.toUShort())) {
                    // Valid surrogate pair, but we know it won't fit.
                    read -= 1
                    return Pair(read, written)
                }
                // Unpaired high
                unit = 0xFFFDu.toUShort()
            }
        } else {
            // Unpaired low
            unit = 0xFFFDu.toUShort()
        }
    }
    dst[written] = ((unit.toUInt() shr 12).toUShort()).toUByte() or 0xE0u.toUByte()
    written += 1
    dst[written] = (((unit and 0xFC0u.toUShort()).toUInt() shr 6).toUShort()).toUByte() or 0x80u.toUByte()
    written += 1
    dst[written] = (unit and 0x3Fu.toUShort()).toUByte() or 0x80u.toUByte()
    written += 1
    check(written == dst.size)
    return Pair(read, written)
}

public open class Utf8Encoder {
    public open fun maxBufferLengthFromUtf16WithoutReplacement(u16Length: Int): Int? = u16Length.checkedMul(3)

    public open fun maxBufferLengthFromUtf8WithoutReplacement(byteLength: Int): Int? = byteLength

    public open fun encodeFromUtf16Raw(src: List<UShort>, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val (read, written) = convertUtf16ToUtf8Partial(src, dst)
        return Triple(if (read == src.size) {
            EncoderResult.InputEmpty
        } else {
            EncoderResult.OutputFull
        }, read, written)
    }

    public open fun encodeFromUtf8Raw(src: String, dst: MutableList<UByte>, last: Boolean): Triple<EncoderResult, Int, Int> {
        val bytes = src.encodeToByteArray().map { it.toUByte() }
        var toWrite = bytes.size
        if (toWrite <= dst.size) {
            run { val dstTmp0 = dst; val srcTmp0 = bytes; for (idxTmp0 in srcTmp0.indices) dstTmp0[idxTmp0] = srcTmp0[idxTmp0] }
            return Triple(EncoderResult.InputEmpty, toWrite, toWrite)
        }
        toWrite = dst.size
        // Move back until we find a UTF-8 sequence boundary.
        while ((bytes[toWrite] and 0xC0u.toUByte()) == 0x80u.toUByte()) {
            toWrite -= 1
        }
        run { val dstTmp1 = dst; val srcTmp1 = ((bytes).subList(0, toWrite)); for (idxTmp1 in srcTmp1.indices) dstTmp1[idxTmp1] = srcTmp1[idxTmp1] }
        return Triple(EncoderResult.OutputFull, toWrite, toWrite)
    }

    public companion object {
        public fun new(encoding: Encoding): Encoder = Encoder.new(encoding, VariantEncoder.Utf8(Utf8Encoder()))
    }
}
