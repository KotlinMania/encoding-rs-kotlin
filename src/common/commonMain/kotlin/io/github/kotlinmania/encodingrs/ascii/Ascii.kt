// port-lint: source ascii.rs
package io.github.kotlinmania.encodingrs.ascii

import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.num.trailingZeros
import io.github.kotlinmania.rustlang.core.num.wrappingAdd
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.ptr.constptr.add
import io.github.kotlinmania.rustlang.core.ptr.constptr.wrappingAdd
import io.github.kotlinmania.rustlang.core.ptr.mutptr.add
import io.github.kotlinmania.rustlang.core.ptr.mutptr.wrappingAdd
import io.github.kotlinmania.rustlang.core.slice.asPtr

internal fun unlikely(b: Boolean): Boolean = b

internal fun likely(b: Boolean): Boolean = b

// Safety invariants for masks: data & mask = 0 for valid ASCII or basic latin utf-16
// `as` truncates, so works on 32-bit, too.
public val ASCII_MASK: Int = 0x8080808080808080uL.toInt()

// `as` truncates, so works on 32-bit, too.
public val BASIC_LATIN_MASK: Int = 0xFF80FF80FF80FF80uL.toInt()

// Aligned ALU word, little-endian, 64-bit

/**
 * Safety invariant: this is the amount of bytes consumed by
 * unpackAlu. This will be twice the pointer width, as it consumes two usizes.
 * This is also the number of bytes produced by packAlu.
 * This is also the number of u16 code units produced/consumed by unpackAlu/packAlu respectively.
 */
public val ALU_STRIDE_SIZE: Int = 16

public val MAX_STRIDE_SIZE: Int = 16

// Safety invariant: this is the pointer width in bytes
public val ALU_ALIGNMENT: Int = 8

// Safety invariant: this is a mask for getting the bits of a pointer not aligned to ALU_ALIGNMENT
public val ALU_ALIGNMENT_MASK: Int = 7

/**
 * Safety: dst must point to valid space for writing four `Int`s
 */
internal fun unpackAlu(word: Int, secondWord: Int, dst: MutPtr) {
    val dst1 = dst
    val first = ((0x00000000FF000000 and word) shl 24) or ((0x0000000000FF0000 and word) shl 16) or ((0x000000000000FF00 and word) shl 8) or (0x00000000000000FF and word)
    val second = ((0xFF00000000000000 and word) shr 8) or ((0x00FF000000000000 and word) shr 16) or ((0x0000FF0000000000 and word) shr 24) or ((0x000000FF00000000 and word) shr 32)
    val third = ((0x00000000FF000000 and secondWord) shl 24) or ((0x0000000000FF0000 and secondWord) shl 16) or ((0x000000000000FF00 and secondWord) shl 8) or (0x00000000000000FF and secondWord)
    val fourth = ((0xFF00000000000000 and secondWord) shr 8) or ((0x00FF000000000000 and secondWord) shr 16) or ((0x0000FF0000000000 and secondWord) shr 24) or ((0x000000FF00000000 and secondWord) shr 32)
    // Safety: fn invariant used here
    (PrimitiveLayouts.I32).writeNative((dst1).rawAddress, first)
    (PrimitiveLayouts.I32).writeNative(((dst1.add(1, PrimitiveLayouts.I32))).rawAddress, second)
    (PrimitiveLayouts.I32).writeNative(((dst1.add(2, PrimitiveLayouts.I32))).rawAddress, third)
    (PrimitiveLayouts.I32).writeNative(((dst1.add(3, PrimitiveLayouts.I32))).rawAddress, fourth)
}

/**
 * Safety: dst must point to valid space for writing two `Int`s
 */
internal fun packAlu(first: Int, second: Int, third: Int, fourth: Int, dst: MutPtr) {
    val dst1 = dst
    val word = ((0x00FF000000000000 and second) shl 8) or ((0x000000FF00000000 and second) shl 16) or ((0x0000000000FF0000 and second) shl 24) or ((0x00000000000000FF and second) shl 32) or ((0x00FF000000000000 and first) shr 24) or ((0x000000FF00000000 and first) shr 16) or ((0x0000000000FF0000 and first) shr 8) or (0x00000000000000FF and first)
    val secondWord = ((0x00FF000000000000 and fourth) shl 8) or ((0x000000FF00000000 and fourth) shl 16) or ((0x0000000000FF0000 and fourth) shl 24) or ((0x00000000000000FF and fourth) shl 32) or ((0x00FF000000000000 and third) shr 24) or ((0x000000FF00000000 and third) shr 16) or ((0x0000000000FF0000 and third) shr 8) or (0x00000000000000FF and third)
    // Safety: fn invariant used here
    (PrimitiveLayouts.I32).writeNative((dst1).rawAddress, word)
    (PrimitiveLayouts.I32).writeNative(((dst1.add(1, PrimitiveLayouts.I32))).rawAddress, secondWord)
}

internal fun countZeros(word: Int): UInt = word.trailingZeros()

// Safety-usable invariant: returns byte index of first non-ascii byte
internal fun findNonAscii(word: Int, secondWord: Int): Int? {
    val wordMasked = word and ASCII_MASK
    val secondMasked = secondWord and ASCII_MASK
    if ((wordMasked or secondMasked) == 0) {
        // Both are ascii, invariant upheld
        return null
    }
    if (wordMasked != 0) {
        val zeros = countZeros(wordMasked)
        // `zeros` now contains 0 to 7 (for the seven bits of masked ASCII in little endian,
        // or up to 7 bits of non-ASCII in big endian if the first byte is non-ASCII)
        // plus 8 times the number of ASCII in text order before the
        // non-ASCII byte in the little-endian case or 8 times the number of ASCII in
        // text order before the non-ASCII byte in the big-endian case.
        val numAscii = (zeros shr 3).toInt()
        // Safety-usable invariant upheld here
        return numAscii
    }
    val zeros1 = countZeros(secondMasked)
    // `zeros` now contains 0 to 7 (for the seven bits of masked ASCII in little endian,
    // or up to 7 bits of non-ASCII in big endian if the first byte is non-ASCII)
    // plus 8 times the number of ASCII in text order before the
    // non-ASCII byte in the little-endian case or 8 times the number of ASCII in
    // text order before the non-ASCII byte in the big-endian case.
    val numAscii1 = (zeros1 shr 3).toInt()
    // Safety-usable invariant upheld here
    return ALU_ALIGNMENT + numAscii1
}

/**
 * Safety: `src` must be valid for the reads of two `Int`s
 *
 * Safety-usable invariant: will return byte index of first non-ascii byte
 */
internal fun validateAsciiStride(src: ConstPtr): Int? {
    val word = (PrimitiveLayouts.USIZE32).readNative((src).rawAddress)
    val secondWord = (PrimitiveLayouts.USIZE32).readNative(((src.add(1, PrimitiveLayouts.USIZE32))).rawAddress)
    return findNonAscii(word, secondWord)
}

/**
 * Safety-usable invariant: will return Some() when it encounters non-ASCII, with the first element in the Some being
 * guaranteed to be non-ASCII (> 127), and the second being the offset where it is found
 */
public fun validateAscii(slice: List<UByte>): Pair<UByte, Int>? {
    val src = slice.asPtr()
    val len = slice.size
    var offset = 0
    var untilAlignment = (ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
    // Safety: If this check fails we're valid to read `untilAlignment + ALU_STRIDE_SIZE` elements
    if (untilAlignment + ALU_STRIDE_SIZE <= len) {
        while (untilAlignment != 0) {
            val codeUnit = slice[offset]
            if (codeUnit > 127u.toUByte()) {
                // Safety-usable invairant upheld here
                return Pair(codeUnit, offset)
            }
            offset += 1
            untilAlignment -= 1
        }
        // Safety: At this point we have read untilAlignment elements and
        // are valid for `ALU_STRIDE_SIZE` more.
        val lenMinusStride = len - ALU_STRIDE_SIZE
        while (true) {
            // Safety: we were valid for this read
            val ptr = (src.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }
            when (val matchVal = validateAsciiStride(ptr)) {
                null -> {}
                else -> {
                    val numAscii = matchVal
                    offset += numAscii
                    // Safety-usable invairant upheld here using the invariant from validateAsciiStride()
                    return Pair((PrimitiveLayouts.U8).readNative(((src.add(offset, PrimitiveLayouts.U8))).rawAddress), offset)
                }
            }
            offset += ALU_STRIDE_SIZE
            // Safety: This is `offset> ALU_STRIDE_SIZE` which means we always have at least `2 * ALU_STRIDE_SIZE` elements to munch next time.
            if (offset > lenMinusStride) {
                break
            }
        }
    }
    while (offset < len) {
        val codeUnit1 = slice[offset]
        if (codeUnit1 > 127u.toUByte()) {
            // Safety-usable invairant upheld here
            return Pair(codeUnit1, offset)
        }
        offset += 1
    }
    return null
}

// Safety: src points to two valid `Int`s, dst points to four valid `Int`s
internal fun unpackLatin1StrideAlu(src: ConstPtr, dst: MutPtr) {
    // Safety: src safety invariant used here
    val word = (PrimitiveLayouts.USIZE32).readNative((src).rawAddress)
    val secondWord = (PrimitiveLayouts.USIZE32).readNative(((src.add(1, PrimitiveLayouts.USIZE32))).rawAddress)
    // Safety: dst safety invariant passed down
    unpackAlu(word, secondWord, dst)
}

// Safety: src points to four valid `Int`s, dst points to two valid `Int`s
internal fun packLatin1StrideAlu(src: ConstPtr, dst: MutPtr) {
    // Safety: src safety invariant used here
    val first = (PrimitiveLayouts.USIZE32).readNative((src).rawAddress)
    val second = (PrimitiveLayouts.USIZE32).readNative(((src.add(1, PrimitiveLayouts.USIZE32))).rawAddress)
    val third = (PrimitiveLayouts.USIZE32).readNative(((src.add(2, PrimitiveLayouts.USIZE32))).rawAddress)
    val fourth = (PrimitiveLayouts.USIZE32).readNative(((src.add(3, PrimitiveLayouts.USIZE32))).rawAddress)
    // Safety: dst safety invariant passed down
    packAlu(first, second, third, fourth, dst)
}

// Safety: src points to two valid `Int`s, dst points to four valid `Int`s
internal fun asciiToBasicLatinStrideAlu(src: ConstPtr, dst: MutPtr): Boolean {
    // Safety: src safety invariant used here
    val word = (PrimitiveLayouts.USIZE32).readNative((src).rawAddress)
    val secondWord = (PrimitiveLayouts.USIZE32).readNative(((src.add(1, PrimitiveLayouts.USIZE32))).rawAddress)
    // Check if the words contains non-ASCII
    if ((word and ASCII_MASK) or (secondWord and ASCII_MASK) != 0) {
        return false
    }
    // Safety: dst safety invariant passed down
    unpackAlu(word, secondWord, dst)
    return true
}

// Safety: src points four valid `Int`s, dst points to two valid `Int`s
internal fun basicLatinToAsciiStrideAlu(src: ConstPtr, dst: MutPtr): Boolean {
    // Safety: src safety invariant used here
    val first = (PrimitiveLayouts.USIZE32).readNative((src).rawAddress)
    val second = (PrimitiveLayouts.USIZE32).readNative(((src.add(1, PrimitiveLayouts.USIZE32))).rawAddress)
    val third = (PrimitiveLayouts.USIZE32).readNative(((src.add(2, PrimitiveLayouts.USIZE32))).rawAddress)
    val fourth = (PrimitiveLayouts.USIZE32).readNative(((src.add(3, PrimitiveLayouts.USIZE32))).rawAddress)
    if ((first and BASIC_LATIN_MASK) or (second and BASIC_LATIN_MASK) or (third and BASIC_LATIN_MASK) or (fourth and BASIC_LATIN_MASK) != 0) {
        return false
    }
    // Safety: dst safety invariant passed down
    packAlu(first, second, third, fourth, dst)
    return true
}

// Safety: src, dst both point to two valid `Int`s each
// Safety-usable invariant: Will return byte index of first non-ascii byte.
internal fun asciiToAsciiStride(src: ConstPtr, dst: MutPtr): Int? {
    val dst1 = dst
    // Safety: src safety invariant used here
    val word = (PrimitiveLayouts.USIZE32).readNative((src).rawAddress)
    val secondWord = (PrimitiveLayouts.USIZE32).readNative(((src.add(1, PrimitiveLayouts.USIZE32))).rawAddress)
    // Safety: src safety invariant used here
    (PrimitiveLayouts.I32).writeNative((dst1).rawAddress, word)
    (PrimitiveLayouts.I32).writeNative(((dst1.add(1, PrimitiveLayouts.I32))).rawAddress, secondWord)
    // Relies on safety-usable invariant here
    return findNonAscii(word, secondWord)
}

// Safety invariant upheld: asciiToAsciiStride will return byte index of first non-ascii if found

/**
 * Safety: src and dst must have len elements, src is valid for read, dst is valid for
 * write
 * Safety-usable invariant: will return Some() when it fails
 * to convert. The first value will be a u8 that is > 127.
 */
public fun asciiToBasicLatin(src: ConstPtr, dst: MutPtr, len: Int): Pair<UByte, Int>? {
    var offset = 0
    while (true) {
        var untilAlignment = if (sizeOf<UByte>(typeLayoutT = PrimitiveLayouts.U8) < sizeOf<UShort>(typeLayoutT = PrimitiveLayouts.U16)) {
            val srcUntilAlignment = (ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
            if ((dst.wrappingAdd(srcUntilAlignment, PrimitiveLayouts.U16).rawAddress.toInt()) and ALU_ALIGNMENT_MASK != 0) {
                break
            }
            srcUntilAlignment
        } else {
            val dstUntilAlignment = (ALU_ALIGNMENT - ((dst.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
            if ((src.wrappingAdd(dstUntilAlignment, PrimitiveLayouts.U8).rawAddress.toInt()) and ALU_ALIGNMENT_MASK != 0) {
                break
            }
            dstUntilAlignment
        }
        if (untilAlignment + ALU_STRIDE_SIZE <= len) {
            while (untilAlignment != 0) {
                val codeUnit = (PrimitiveLayouts.U8).readNative(((src.add(offset, PrimitiveLayouts.U8))).rawAddress)
                if (codeUnit > 127u.toUByte()) {
                    return Pair(codeUnit, offset)
                }
                (PrimitiveLayouts.U16).writeNative(((dst.add(offset, PrimitiveLayouts.U16))).rawAddress, codeUnit.toUShort())
                offset += 1
                untilAlignment -= 1
            }
            val lenMinusStride = len - ALU_STRIDE_SIZE
            while (true) {
                if (!asciiToBasicLatinStrideAlu((src.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, (dst.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })) {
                    break
                }
                offset += ALU_STRIDE_SIZE
                if (offset > lenMinusStride) {
                    break
                }
            }
        }
        break
    }
    while (offset < len) {
        val codeUnit1 = (PrimitiveLayouts.U8).readNative(((src.add(offset, PrimitiveLayouts.U8))).rawAddress)
        if (codeUnit1 > 127u.toUByte()) {
            return Pair(codeUnit1, offset)
        }
        (PrimitiveLayouts.U16).writeNative(((dst.add(offset, PrimitiveLayouts.U16))).rawAddress, codeUnit1.toUShort())
        offset += 1
    }
    return null
}

/**
 * Safety: src and dst must have len elements, src is valid for read, dst is valid for
 * write
 * Safety-usable invariant: will return Some() when it fails
 * to convert. The first value will be a u8 that is > 127.
 */
public fun basicLatinToAscii(src: ConstPtr, dst: MutPtr, len: Int): Pair<UShort, Int>? {
    var offset = 0
    while (true) {
        var untilAlignment = if (sizeOf<UShort>(typeLayoutT = PrimitiveLayouts.U16) < sizeOf<UByte>(typeLayoutT = PrimitiveLayouts.U8)) {
            val srcUntilAlignment = (ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
            if ((dst.wrappingAdd(srcUntilAlignment, PrimitiveLayouts.U8).rawAddress.toInt()) and ALU_ALIGNMENT_MASK != 0) {
                break
            }
            srcUntilAlignment
        } else {
            val dstUntilAlignment = (ALU_ALIGNMENT - ((dst.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
            if ((src.wrappingAdd(dstUntilAlignment, PrimitiveLayouts.U16).rawAddress.toInt()) and ALU_ALIGNMENT_MASK != 0) {
                break
            }
            dstUntilAlignment
        }
        if (untilAlignment + ALU_STRIDE_SIZE <= len) {
            while (untilAlignment != 0) {
                val codeUnit = (PrimitiveLayouts.U16).readNative(((src.add(offset, PrimitiveLayouts.U16))).rawAddress)
                if (codeUnit > 127u.toUShort()) {
                    return Pair(codeUnit, offset)
                }
                (PrimitiveLayouts.U8).writeNative(((dst.add(offset, PrimitiveLayouts.U8))).rawAddress, codeUnit.toUByte())
                offset += 1
                untilAlignment -= 1
            }
            val lenMinusStride = len - ALU_STRIDE_SIZE
            while (true) {
                if (!basicLatinToAsciiStrideAlu((src.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, (dst.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })) {
                    break
                }
                offset += ALU_STRIDE_SIZE
                if (offset > lenMinusStride) {
                    break
                }
            }
        }
        break
    }
    while (offset < len) {
        val codeUnit1 = (PrimitiveLayouts.U16).readNative(((src.add(offset, PrimitiveLayouts.U16))).rawAddress)
        if (codeUnit1 > 127u.toUShort()) {
            return Pair(codeUnit1, offset)
        }
        (PrimitiveLayouts.U8).writeNative(((dst.add(offset, PrimitiveLayouts.U8))).rawAddress, codeUnit1.toUByte())
        offset += 1
    }
    return null
}

/**
 * Safety: src and dst must have len elements, src is valid for read, dst is valid for
 * write
 */
public fun unpackLatin1(src: ConstPtr, dst: MutPtr, len: Int) {
    var offset = 0
    while (true) {
        var untilAlignment = if (sizeOf<UByte>(typeLayoutT = PrimitiveLayouts.U8) < sizeOf<UShort>(typeLayoutT = PrimitiveLayouts.U16)) {
            val srcUntilAlignment = (ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
            if ((dst.wrappingAdd(srcUntilAlignment, PrimitiveLayouts.U16).rawAddress.toInt()) and ALU_ALIGNMENT_MASK != 0) {
                break
            }
            srcUntilAlignment
        } else {
            val dstUntilAlignment = (ALU_ALIGNMENT - ((dst.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
            if ((src.wrappingAdd(dstUntilAlignment, PrimitiveLayouts.U8).rawAddress.toInt()) and ALU_ALIGNMENT_MASK != 0) {
                break
            }
            dstUntilAlignment
        }
        if (untilAlignment + ALU_STRIDE_SIZE <= len) {
            while (untilAlignment != 0) {
                val codeUnit = (PrimitiveLayouts.U8).readNative(((src.add(offset, PrimitiveLayouts.U8))).rawAddress)
                (PrimitiveLayouts.U16).writeNative(((dst.add(offset, PrimitiveLayouts.U16))).rawAddress, codeUnit.toUShort())
                offset += 1
                untilAlignment -= 1
            }
            val lenMinusStride = len - ALU_STRIDE_SIZE
            while (true) {
                unpackLatin1StrideAlu((src.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, (dst.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })
                offset += ALU_STRIDE_SIZE
                if (offset > lenMinusStride) {
                    break
                }
            }
        }
        break
    }
    while (offset < len) {
        val codeUnit1 = (PrimitiveLayouts.U8).readNative(((src.add(offset, PrimitiveLayouts.U8))).rawAddress)
        (PrimitiveLayouts.U16).writeNative(((dst.add(offset, PrimitiveLayouts.U16))).rawAddress, codeUnit1.toUShort())
        offset += 1
    }
}

/**
 * Safety: src and dst must have len elements, src is valid for read, dst is valid for
 * write
 */
public fun packLatin1(src: ConstPtr, dst: MutPtr, len: Int) {
    var offset = 0
    while (true) {
        var untilAlignment = if (sizeOf<UShort>(typeLayoutT = PrimitiveLayouts.U16) < sizeOf<UByte>(typeLayoutT = PrimitiveLayouts.U8)) {
            val srcUntilAlignment = (ALU_ALIGNMENT - ((src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
            if ((dst.wrappingAdd(srcUntilAlignment, PrimitiveLayouts.U8).rawAddress.toInt()) and ALU_ALIGNMENT_MASK != 0) {
                break
            }
            srcUntilAlignment
        } else {
            val dstUntilAlignment = (ALU_ALIGNMENT - ((dst.rawAddress.toInt()) and ALU_ALIGNMENT_MASK)) and ALU_ALIGNMENT_MASK
            if ((src.wrappingAdd(dstUntilAlignment, PrimitiveLayouts.U16).rawAddress.toInt()) and ALU_ALIGNMENT_MASK != 0) {
                break
            }
            dstUntilAlignment
        }
        if (untilAlignment + ALU_STRIDE_SIZE <= len) {
            while (untilAlignment != 0) {
                val codeUnit = (PrimitiveLayouts.U16).readNative(((src.add(offset, PrimitiveLayouts.U16))).rawAddress)
                (PrimitiveLayouts.U8).writeNative(((dst.add(offset, PrimitiveLayouts.U8))).rawAddress, codeUnit.toUByte())
                offset += 1
                untilAlignment -= 1
            }
            val lenMinusStride = len - ALU_STRIDE_SIZE
            while (true) {
                packLatin1StrideAlu((src.add(offset, PrimitiveLayouts.U16)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, (dst.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })
                offset += ALU_STRIDE_SIZE
                if (offset > lenMinusStride) {
                    break
                }
            }
        }
        break
    }
    while (offset < len) {
        val codeUnit1 = (PrimitiveLayouts.U16).readNative(((src.add(offset, PrimitiveLayouts.U16))).rawAddress)
        (PrimitiveLayouts.U8).writeNative(((dst.add(offset, PrimitiveLayouts.U8))).rawAddress, codeUnit1.toUByte())
        offset += 1
    }
}

/**
 * Safety: src and dst must have len elements, src is valid for read, dst is valid for
 * write
 * Safety-usable invariant: will return Some() when it fails
 * to convert. The first value will be a u8 that is > 127.
 */
public fun asciiToAscii(src: ConstPtr, dst: MutPtr, len: Int): Pair<UByte, Int>? {
    var offset = 0
    while (true) {
        var untilAlignment = run {
            val srcAlignment = (src.rawAddress.toInt()) and ALU_ALIGNMENT_MASK
            val dstAlignment = (dst.rawAddress.toInt()) and ALU_ALIGNMENT_MASK
            if (srcAlignment != dstAlignment) {
                break
            }
            (ALU_ALIGNMENT - srcAlignment) and ALU_ALIGNMENT_MASK
        }
        if (untilAlignment + ALU_STRIDE_SIZE <= len) {
            while (untilAlignment != 0) {
                val codeUnit = (PrimitiveLayouts.U8).readNative(((src.add(offset, PrimitiveLayouts.U8))).rawAddress)
                if (codeUnit > 127u.toUByte()) {
                    return Pair(codeUnit, offset)
                }
                (PrimitiveLayouts.U8).writeNative(((dst.add(offset, PrimitiveLayouts.U8))).rawAddress, codeUnit)
                offset += 1
                untilAlignment -= 1
            }
            val lenMinusStride = len - ALU_STRIDE_SIZE
            while (true) {
                when (val matchVal = asciiToAsciiStride((src.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> ConstPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) }, (dst.add(offset, PrimitiveLayouts.U8)).let { ptrSrc -> MutPtr(ptrSrc.rawAddress, ptrSrc.rawMeta) })) {
                    null -> {}
                    else -> {
                        val numAscii = matchVal
                        offset += numAscii
                        return Pair((PrimitiveLayouts.U8).readNative(((src.add(offset, PrimitiveLayouts.U8))).rawAddress), offset)
                    }
                }
                offset += ALU_STRIDE_SIZE
                if (offset > lenMinusStride) {
                    break
                }
            }
        }
        break
    }
    while (offset < len) {
        val codeUnit1 = (PrimitiveLayouts.U8).readNative(((src.add(offset, PrimitiveLayouts.U8))).rawAddress)
        if (codeUnit1 > 127u.toUByte()) {
            return Pair(codeUnit1, offset)
        }
        (PrimitiveLayouts.U8).writeNative(((dst.add(offset, PrimitiveLayouts.U8))).rawAddress, codeUnit1)
        offset += 1
    }
    return null
}

public fun asciiValidUpTo(bytes: List<UByte>): Int =
    when (val matchVal = validateAscii(bytes)) {
        null -> bytes.size
        else -> {
            val numValid = matchVal.second
            numValid
        }
    }

public fun iso2022JpAsciiValidUpTo(bytes: List<UByte>): Int {
    for ((i, bRef) in bytes.mapIndexed { index, item -> Pair(index, item) }) {
        val b = bRef
        if (b >= 0x80u.toUByte() || b == 0x1Bu.toUByte() || b == 0x0Eu.toUByte() || b == 0x0Fu.toUByte()) {
            return i
        }
    }
    return bytes.size
}
